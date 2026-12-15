//! Bounded offline declaration diagnostics, NOT a Fabric solver or launch permission.
//! Only selected top-level metadata is inspected; nested JARs are never opened here.
use super::{ModFile, Modpack};
use anyhow::{ensure, Context, Result};
use serde::Serialize;
use serde_json::Value;
use std::collections::{BTreeMap, HashSet};

pub struct Metadata { pub artifact: ModFile, pub value: Value }
#[derive(Debug, Serialize)]
pub struct Mod { pub file:String, pub id:String, pub version:String, pub aliases:Vec<String>, pub nested_jars:usize }
#[derive(Debug, Serialize)]
pub struct Relation {
    pub file:String, pub kind:String, pub target:String, pub requirements:Vec<String>,
    pub presence:String, pub provider_file:Option<String>, pub provider_version:Option<String>,
    pub version_match:String, pub assessment:String,
}
#[derive(Debug, Serialize)]
pub struct Report {
    pub scope:&'static str, pub selection_sha256:String, pub pack_name:String,
    pub target_versions:BTreeMap<String,String>, pub mods:Vec<Mod>, pub relations:Vec<Relation>,
    pub version_mismatches:usize, pub declared_breaks:usize, pub conflict_hints:usize, pub unresolved:usize,
}
/// Pin the selected instance separately: identical mod selections may have distinct worlds/seeds.
#[derive(Debug,Serialize)]
pub struct ContextReport {pub instance_id:Option<String>,pub context_sha256:String,pub report:Report}
pub fn contextualize(mut report:Report,instance_id:Option<String>)->Result<ContextReport> {
    if let Some(id)=&instance_id {crate::checksum(id)?;}
    crate::checksum(&report.selection_sha256)?;
    report.scope="selected_game_selection";
    let context_sha256=crate::sha256(&serde_json::to_vec(&(report.scope,&instance_id,&report.selection_sha256))?);
    Ok(ContextReport{instance_id,context_sha256,report})
}
#[derive(Clone,Copy,Debug,PartialEq,Eq)]
enum Match { Yes, No, Unknown }
fn numeric(s:&str)->Option<Vec<u64>> {
    // Bounded numeric cores only; suffixes are parsed separately below.
    let parts=s.split('.').collect::<Vec<_>>();
    if parts.is_empty() || parts.len()>4 || parts.iter().any(|p|p.is_empty() || p.len()>9 || !p.bytes().all(|b|b.is_ascii_digit()) || (p.len()>1 && p.starts_with('0'))) {return None;}
    parts.into_iter().map(|p|p.parse().ok()).collect()
}
struct Version<'a> { core:Vec<u64>, prerelease:Option<Vec<&'a str>> }
fn identifiers(value:&str)->Option<Vec<&str>> {
    let ids=value.split('.').collect::<Vec<_>>();
    if ids.len()>16 || ids.iter().any(|id|id.is_empty() || id.len()>32 || !id.bytes().all(|b|b.is_ascii_alphanumeric() || b==b'-')) {return None;}
    Some(ids)
}
fn version(value:&str)->Option<Version<'_>> {
    if value.len()>128 {return None;}
    let core_and_pre=if let Some((base,build))=value.split_once('+') {identifiers(build)?;base} else {value};
    let (base,prerelease)=if let Some((base,pre))=core_and_pre.split_once('-') {
        let ids=identifiers(pre)?;
        // Fabric can order some non-SemVer numeric-looking identifiers as text.
        // Keep these explicitly unknown rather than guessing a normalized version.
        if ids.iter().any(|id|id.len()>1 && id.starts_with('0') && id.bytes().all(|b|b.is_ascii_digit())) {return None;}
        (base,Some(ids))
    } else {(core_and_pre,None)};
    let mut core=numeric(base)?;core.resize(4,0);Some(Version{core,prerelease})
}
fn precedence(a:&Version<'_>,b:&Version<'_>)->std::cmp::Ordering {
    use std::cmp::Ordering;
    let core=a.core.cmp(&b.core);if core!=Ordering::Equal {return core;}
    match (&a.prerelease,&b.prerelease) {
        (None,None)=>Ordering::Equal,(None,Some(_))=>Ordering::Greater,(Some(_),None)=>Ordering::Less,
        (Some(a),Some(b))=>{
            for (left,right) in a.iter().zip(b) {
                let ln=left.bytes().all(|c|c.is_ascii_digit());let rn=right.bytes().all(|c|c.is_ascii_digit());
                let cmp=match (ln,rn) {(true,true)=>left.len().cmp(&right.len()).then_with(||left.cmp(right)),(true,false)=>Ordering::Less,(false,true)=>Ordering::Greater,_=>left.cmp(right)};
                if cmp!=Ordering::Equal {return cmp;}
            }
            a.len().cmp(&b.len())
        }
    }
}
// Bounded semantic subset of Fabric Loader 0.19.3, NOT npm SemVer ranges.
// ^ keeps the major even at zero; ~ always keeps major AND minor (so ~1 means ~1.0).
// Only a.x / a.b.x (and repeated trailing wildcards) have unambiguous pinned support.
fn compare(actual:&str, requirement:&str)->Match {
    if requirement.len()>128 || requirement.chars().any(char::is_control) {return Match::Unknown;}
    let terms=requirement.split(' ').filter(|t|!t.is_empty()).collect::<Vec<_>>();
    if terms.is_empty() || terms.len()>16 {return Match::Unknown;}
    let mut satisfied=true;
    for term in terms {
        if term=="*" {continue;}
        let (op,wanted)=[">=","<=",">","<","=","^","~"].iter().find_map(|op|term.strip_prefix(*op).map(|v|(*op,v))).unwrap_or(("=",term));
        let Some(a)=version(actual) else {return Match::Unknown;};
        let core=wanted.split(['-','+']).next().unwrap_or_default();
        let parts=core.split('.').collect::<Vec<_>>();
        if let Some(first)=parts.iter().position(|p|matches!(*p,"x"|"X"|"*")) {
            if wanted.len()!=core.len() || op!="=" || !(1..=2).contains(&first) || parts.len()>4 || !parts[first..].iter().all(|p|matches!(*p,"x"|"X"|"*")) {return Match::Unknown;}
            let Some(prefix)=numeric(&parts[..first].join(".")) else {return Match::Unknown;};
            satisfied &= a.core.starts_with(&prefix);continue;
        }
        let Some(b)=version(wanted) else {return Match::Unknown;};
        let order=precedence(&a,&b);
        satisfied &= match op {">="=>!order.is_lt(),"<="=>!order.is_gt(),">"=>order.is_gt(),"<"=>order.is_lt(),"^"=>!order.is_lt() && a.core[0]==b.core[0],"~"=>!order.is_lt() && a.core[..2]==b.core[..2],_=>order.is_eq()};
    }
    if satisfied {Match::Yes} else {Match::No}
}
fn alternatives(actual:Option<&str>, requirements:&[String])->Match {
    let Some(actual)=actual else {return Match::Unknown;};
    let results=requirements.iter().map(|r|compare(actual,r)).collect::<Vec<_>>();
    if results.contains(&Match::Yes) {Match::Yes} else if results.iter().all(|r|*r==Match::No) {Match::No} else {Match::Unknown}
}
fn identifier(id:&str)->Result<()> {
    ensure!((2..=64).contains(&id.len()) && id.as_bytes()[0].is_ascii_lowercase() && id.bytes().all(|b|b.is_ascii_lowercase() || b.is_ascii_digit() || b"_-".contains(&b)),"Ungültiges Abhängigkeitsziel");Ok(())
}
fn requirements(value:&Value)->Result<Vec<String>> {
    let values=if let Some(value)=value.as_str() {vec![value]} else {
        value.as_array().context("Versionsanforderung muss Text oder ODER-Liste sein")?.iter().map(|v|v.as_str().context("Ungültige Versionsanforderung")).collect::<Result<Vec<_>>>()?
    };
    ensure!(!values.is_empty() && values.len()<=16,"1 bis 16 Versionsalternativen erforderlich");
    values.into_iter().map(|v|{ensure!(!v.trim().is_empty() && v.len()<=128 && !v.chars().any(char::is_control),"Versionsanforderung zu lang/leer/Steuerzeichen");Ok(v.to_owned())}).collect()
}
pub fn analyze(pack:&Modpack, metadata:&[Metadata])->Result<Report> {
    super::validate(pack)?;
    ensure!(metadata.len()==pack.mods.len(),"Metadaten passen nicht zur gespeicherten Auswahl");
    let total=pack.mods.iter().try_fold(0u64,|sum,m|sum.checked_add(m.size).context("Auswahlgröße übergelaufen"))?;
    ensure!(total<=512*1024*1024,"Diagnose maximal 512 MiB gespeicherte Zusatzmods");
    let mut seen=HashSet::new();let mut files=HashSet::new();let mut mods=vec![];
    // Provider version is unknown for aliases; do not assume arbitrary alias ranges.
    let mut providers:BTreeMap<String,(String,Option<String>)>=BTreeMap::new();
    for input in metadata {
        ensure!(pack.mods.contains(&input.artifact) && files.insert(&input.artifact.file),"Abweichende/doppelte Metadatenquelle");
        if let Some(aliases)=input.value.get("provides") {ensure!(aliases.as_array().context("Ungültige Aliasse")?.len()<=128,"Zu viele Aliasse");}
        super::validate_metadata(&input.value,&mut seen)?;
        ensure!(seen.len()<=512,"Zu viele Fabric-Identitäten für Diagnose");
        let id=input.value["id"].as_str().unwrap().to_owned();let version=input.value["version"].as_str().unwrap().to_owned();
        let aliases=input.value.get("provides").and_then(Value::as_array).map(|a|a.iter().map(|v|v.as_str().unwrap().to_owned()).collect::<Vec<_>>()).unwrap_or_default();
        providers.insert(id.clone(),(input.artifact.file.clone(),Some(version.clone())));
        for alias in &aliases {providers.insert(alias.clone(),(input.artifact.file.clone(),None));}
        let nested_jars=match input.value.get("jars") {Some(v)=>{let entries=v.as_array().context("Ungültige verschachtelte JAR-Deklaration")?;ensure!(entries.len()<=128,"Zu viele verschachtelte JAR-Deklarationen");entries.len()},None=>0};
        mods.push(Mod{file:input.artifact.file.clone(),id,version,aliases,nested_jars});
    }
    mods.sort_by(|a,b|a.file.cmp(&b.file));
    let target_versions:BTreeMap<String,String>=BTreeMap::from([("minecraft".into(),"26.2".into()),("fabricloader".into(),"0.19.3".into()),("java".into(),"25".into())]);
    let mut relations=vec![];
    for input in metadata {
        for kind in ["depends","breaks","conflicts","recommends","suggests"] {
            let Some(raw)=input.value.get(kind) else {continue;};
            let entries=raw.as_object().context("Fabric-Abhängigkeiten müssen ein Objekt sein")?;
            ensure!(entries.len()<=128,"Zu viele Abhängigkeitsdeklarationen pro Art");
            for (target,value) in entries {
                ensure!(relations.len()<2048,"Zu viele Abhängigkeitsdeklarationen für Diagnose");identifier(target)?;let requirements=requirements(value)?;
                let (presence,provider_file,provider_version)=if let Some((file,version))=providers.get(target) {("selected",Some(file.clone()),version.clone())}
                    else if let Some(version)=target_versions.get(target) {("target_runtime",None,Some(version.clone()))}
                    else if ["fabric-api","unknown-nova","spectre","mcef-modern"].contains(&target.as_str()) {("managed_unverified",None,None)}
                    else {("not_listed",None,None)};
                let matched=alternatives(provider_version.as_deref(),&requirements);
                let assessment=match (kind,matched) {
                    ("depends",Match::Yes)=>"satisfied_subset",("depends",Match::No)=>"version_mismatch",
                    ("breaks",Match::Yes)=>"declared_break",("conflicts",Match::Yes)=>"conflict_hint",
                    ("breaks"|"conflicts",Match::No)=>"not_triggered_subset",
                    ("recommends"|"suggests",_)=>"advisory",_=>"unresolved",
                };
                relations.push(Relation{file:input.artifact.file.clone(),kind:kind.into(),target:target.clone(),requirements,presence:presence.into(),provider_file,provider_version,
                    version_match:match matched {Match::Yes=>"matches",Match::No=>"does_not_match",Match::Unknown=>"unknown"}.into(),assessment:assessment.into()});
            }
        }
    }
    relations.sort_by(|a,b|(&a.file,&a.kind,&a.target).cmp(&(&b.file,&b.kind,&b.target)));
    Ok(Report{scope:"saved_standard_selection",selection_sha256:crate::sha256(&serde_json::to_vec(pack)?),pack_name:pack.name.clone(),target_versions,mods,
        version_mismatches:relations.iter().filter(|r|r.assessment=="version_mismatch").count(),declared_breaks:relations.iter().filter(|r|r.assessment=="declared_break").count(),
        conflict_hints:relations.iter().filter(|r|r.assessment=="conflict_hint").count(),unresolved:relations.iter().filter(|r|r.version_match=="unknown").count(),relations})
}
#[cfg(test)]
mod tests {
    use super::*;use serde_json::json;
    fn input(file:&str,id:&str,version:&str)->Metadata {Metadata{artifact:ModFile{file:file.into(),sha256:"a".repeat(64),size:7},value:json!({"schemaVersion":1,"id":id,"version":version,"environment":"client"})}}
    fn report(inputs:Vec<Metadata>)->Result<Report> {let pack=Modpack{mods:inputs.iter().map(|i|i.artifact.clone()).collect(),..Modpack::default()};analyze(&pack,&inputs)}
    #[test] fn supported_numeric_subset_is_conservative_about_unsupported_syntax() {
        for (actual,req,expected) in [("1.2.0",">=1.1 <2",Match::Yes),("1.2","=1.2.0",Match::Yes),("1.2",">1.2",Match::No),("1.2","<=1.2",Match::Yes),("1.2","2",Match::No),("1.2","^1",Match::Yes),("1.2","1.x",Match::Yes),("1.2-beta",">=1",Match::Yes),("1.2+build","1.2",Match::Yes),("1.2",">=2 || <2",Match::Unknown),("1.2",">=2 ~1",Match::No),("01","1",Match::Unknown),("name","name",Match::Unknown),("name","*",Match::Yes)] {assert_eq!(compare(actual,req),expected,"{actual} {req}");}
        assert_eq!(alternatives(Some("1.2"),&["2".into(),"*".into()]),Match::Yes);assert_eq!(alternatives(None,&["*".into()]),Match::Unknown);
    }
    #[test] fn pinned_fabric_stable_predicate_vectors() {
        let cases:Value=serde_json::from_str(include_str!("../../tests/fixtures/fabric-stable-predicates.json")).unwrap();
        for case in cases["cases"].as_array().unwrap() {
            let expected=match case["result"].as_str().unwrap() {"matches"=>Match::Yes,"does_not_match"=>Match::No,"unknown"=>Match::Unknown,_=>panic!("bad vector")};
            assert_eq!(compare(case["actual"].as_str().unwrap(),case["requirement"].as_str().unwrap()),expected,"{case}");
        }
    }
    /// Explicit CI-only test: upstream Java output is generated before this test.
    /// Normal offline unit tests neither download source nor require a JDK.
    #[test]
    #[ignore = "requires pinned upstream Java oracle evidence; see tools/fabric-predicate-oracle.py"]
    fn upstream_fabric_predicate_conformance() {
        let path=std::env::var_os("NOVA_FABRIC_ORACLE_EVIDENCE").expect("explicit oracle evidence path required");
        let bytes=std::fs::read(path).expect("read oracle evidence");assert!(bytes.len()<=8*1024*1024,"oracle evidence too large");
        let evidence:Value=serde_json::from_slice(&bytes).expect("parse oracle evidence");
        assert_eq!(evidence["schema"],1);assert_eq!(evidence["loader"],"0.19.3");
        assert_eq!(evidence["upstream_commit"],"35b0b1c0268eb5f9d377322db491b0bb436541a8");
        assert_eq!(evidence["archive_sha256"],"849ae69afd89efb936019275b3900c7b2c91b70116a03b54c0a5efa641f4890f");
        assert_eq!(evidence["source_files"],20);assert_eq!(evidence["case_count"],23154);
        let cases=evidence["cases"].as_array().expect("oracle cases");assert_eq!(cases.len(),23154);
        let mut seen=HashSet::new();let (mut definite,mut unknown)=(0,0);
        for case in cases {
            let actual=case["actual"].as_str().unwrap();let req=case["requirement"].as_str().unwrap();
            assert!(actual.len()<=128 && req.len()<=128);assert!(seen.insert((actual,req)),"duplicate oracle case");
            let upstream=case["upstream_result"].as_str().unwrap();assert!(["matches","does_not_match","error"].contains(&upstream));
            match compare(actual,req) {
                Match::Yes=>{assert_eq!(upstream,"matches","Fabric disagreement: {case}");definite+=1;},
                Match::No=>{assert_eq!(upstream,"does_not_match","Fabric disagreement: {case}");definite+=1;},
                Match::Unknown=>unknown+=1,
            }
        }
        let golden:Value=serde_json::from_str(include_str!("../../tests/fixtures/fabric-stable-predicates.json")).unwrap();
        for case in golden["cases"].as_array().unwrap() {assert!(seen.contains(&(case["actual"].as_str().unwrap(),case["requirement"].as_str().unwrap())),"missing fixed vector");}
        assert!(definite>=10000 && unknown>=1000,"insufficient differential coverage");
        println!("Original Fabric 0.19.3: {definite} definite Nova comparisons agree; {unknown} remain explicitly unknown");
    }
    #[test] fn unsupported_terms_never_disappear_after_false_and_and_unknown_or_remains_conservative() {
        for req in [">2 ^1-beta..1",">2 1.2.3.x",">2 || <1",">2 >=1.x",">2 ~1+bad_qualifier"] {assert_eq!(compare("1",req),Match::Unknown);}
        assert_eq!(alternatives(Some("1"),&[">2".into(),"^1-beta..1".into()]),Match::Unknown);
        assert_eq!(alternatives(Some("1"),&["^1".into(),"^1-beta..1".into()]),Match::Yes);
        assert_eq!(alternatives(None,&["^1".into(),"*".into()]),Match::Unknown);
        assert_eq!(compare("1",&vec!["*";17].join(" ")),Match::Unknown);
    }
    #[test] fn fabric_ranges_preserve_provider_uncertainty_and_relation_kinds() {
        let mut a=input("A.jar","example_a","0.19.3");
        a.value["provides"]=json!(["example_alias"]);
        a.value["depends"]=json!({"example_a":"^0.18","example_alias":"0.x","fabric-api":"~1","missing_mod":"1.*","minecraft":"26.2.*","java":"~25.1"});
        a.value["breaks"]=json!({"example_a":"~0.19"});a.value["conflicts"]=json!({"example_a":"=0.X"});a.value["recommends"]=json!({"example_a":"^1"});
        let r=report(vec![a]).unwrap();assert_eq!((r.version_mismatches,r.declared_breaks,r.conflict_hints,r.unresolved),(1,1,1,3));
        assert_eq!(r.relations.iter().find(|r|r.target=="example_alias").unwrap().version_match,"unknown");
        assert_eq!(r.relations.iter().find(|r|r.kind=="recommends").unwrap().assessment,"advisory");
    }
    #[test] fn prerelease_ordering_is_numeric_lexical_length_then_stable_and_build_is_ignored() {
        let ordered=["1.0-alpha","1.0-alpha.1","1.0-alpha.beta","1.0-beta","1.0-beta.2","1.0-beta.11","1.0-rc.1","1.0"];
        for (i,a) in ordered.iter().enumerate() {for (j,b) in ordered.iter().enumerate() {
            assert_eq!(precedence(&version(a).unwrap(),&version(b).unwrap()),i.cmp(&j),"{a} vs {b}");
        }}
        assert_eq!(compare("1.0-rc.1+build.2","=1.0-rc.1+other"),Match::Yes);
        assert_eq!(compare("1.0-alpha","1.x"),Match::Yes);
        assert_eq!(compare("0.20-beta","^0.19-rc.1"),Match::Yes);
        for invalid in ["1.0-alpha.01","1.0-","1.0+","1.0-a..b","1.0+bad_build","1.0-β","1.0+one+two"] {assert_eq!(compare(invalid,">=1"),Match::Unknown);}
        assert_eq!(compare("1.0-a",&format!("=1.0-{}","x".repeat(33))),Match::Unknown);
        assert_eq!(compare("1.0-a",&format!("=1.0-{}",vec!["a";17].join("."))),Match::Unknown);
    }
    #[test] fn prerelease_reports_do_not_normalize_away_versions_or_resolve_alias_versions() {
        let mut a=input("A.jar","example_a","1.0-rc.2+build.7");a.value["provides"]=json!(["example_alias"]);
        a.value["depends"]=json!({"example_a":">=1.0","example_alias":">=1.0-rc.1"});
        a.value["breaks"]=json!({"example_a":"1.x"});a.value["conflicts"]=json!({"example_a":"=1.0-rc.2+other"});
        a.value["recommends"]=json!({"example_a":">=1.0"});
        let r=report(vec![a]).unwrap();assert_eq!((r.version_mismatches,r.declared_breaks,r.conflict_hints,r.unresolved),(1,1,1,1));
        assert_eq!(r.mods[0].version,"1.0-rc.2+build.7");
        let advisory=r.relations.iter().find(|r|r.kind=="recommends").unwrap();assert_eq!(advisory.assessment,"advisory");assert_eq!(advisory.version_match,"does_not_match");
        let alias=r.relations.iter().find(|r|r.target=="example_alias").unwrap();assert_eq!(alias.version_match,"unknown");
    }
    #[test] fn direct_dependencies_breaks_optional_advice_and_target_versions_are_separate() {
        let mut a=input("A.jar","example_a","1.0");let b=input("B.jar","example_b","2.0");
        a.value["depends"]=json!({"example_b":[">=1 <2","3"],"minecraft":"26.2","fabricloader":">=0.19","java":">=25"});
        a.value["breaks"]=json!({"example_b":">=2"});a.value["conflicts"]=json!({"example_b":"*"});a.value["suggests"]=json!({"absent_mod":"*"});
        let r=report(vec![a,b]).unwrap();assert_eq!(r.version_mismatches,1);assert_eq!(r.declared_breaks,1);assert_eq!(r.conflict_hints,1);assert_eq!(r.unresolved,1);assert_eq!(r.relations.iter().filter(|r|r.assessment=="satisfied_subset").count(),3);
    }
    #[test] fn missing_managed_alias_and_nested_providers_never_become_false_missing_or_compatible() {
        let mut a=input("A.jar","example_a","1.0");a.value["depends"]=json!({"absent_mod":"*","fabric-api":"*","other_alias":">=1"});a.value["jars"]=json!([{"file":"META-INF/nested.jar"}]);
        let mut b=input("B.jar","example_b","2.0");b.value["provides"]=json!(["other_alias"]);
        let r=report(vec![a,b]).unwrap();assert_eq!(r.unresolved,3);assert_eq!(r.mods[0].nested_jars,1);assert_eq!(r.version_mismatches,0);assert_eq!(r.relations.iter().find(|r|r.target=="other_alias").unwrap().provider_file.as_deref(),Some("B.jar"));
    }
    #[test] fn malformed_and_unbounded_declarations_fail_not_silently_disappear() {
        for value in [json!(true),json!([]),json!(["*\n"]),json!([1]),json!([""]),json!("x".repeat(129)),json!(vec!["*";17])] {let mut a=input("A.jar","example_a","1");a.value["depends"]=json!({"example_b":value});assert!(report(vec![a]).is_err());}
        let mut a=input("A.jar","example_a","1");a.value["depends"]=json!({"../bad":"*"});assert!(report(vec![a]).is_err());
    }
    #[test] fn context_pin_binds_default_or_exact_instance_not_just_the_same_mod_set() {
        let a=contextualize(report(vec![]).unwrap(),None).unwrap();let b=contextualize(report(vec![]).unwrap(),Some("a".repeat(64))).unwrap();
        let c=contextualize(report(vec![]).unwrap(),Some("b".repeat(64))).unwrap();
        assert_eq!(a.report.selection_sha256,b.report.selection_sha256);assert_ne!(a.context_sha256,b.context_sha256);assert_ne!(b.context_sha256,c.context_sha256);
        assert_eq!(b.report.scope,"selected_game_selection");assert!(contextualize(report(vec![]).unwrap(),Some("../escape".into())).is_err());
    }
    #[test] fn metadata_must_match_exact_selection_and_unique_fabric_identity() {
        let a=input("A.jar","example_a","1");assert!(analyze(&Modpack::default(),&[a]).is_err());
        assert!(report(vec![input("A.jar","example_a","1"),input("B.jar","example_a","2")]).is_err());assert!(report(vec![input("A.jar","fabric-api","1")]).is_err());
        let r=report(vec![]).unwrap();assert!(r.relations.is_empty());assert!(r.mods.is_empty());
    }
}
