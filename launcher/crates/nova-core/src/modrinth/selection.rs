//! Explicitly selected dependency sets. No recursive network traversal/version solver.
use super::*;
use std::collections::HashSet;
const MAX: usize = 16;
const FABRIC_API: &str = "P7dR8mSH";
#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
#[serde(deny_unknown_fields)]
pub struct Choice { pub project_id: String, pub version_id: String, pub source_sha256: String }
pub struct Draft { pub bytes: Vec<u8>, pub source_sha256: String, pub managed_dependencies: Vec<String> }
pub(super) fn choices(choices: &[Choice]) -> Result<()> {
    ensure!(!choices.is_empty() && choices.len() <= MAX, "Modrinth-Sammlung: 1 bis 16 ausdrücklich gewählte Projekte erforderlich");
    let mut projects = HashSet::new();
    for choice in choices {
        id(&choice.project_id)?; id(&choice.version_id)?; crate::checksum(&choice.source_sha256)?;
        ensure!(projects.insert(&choice.project_id), "Projekt doppelt in Sammlung; erst alte Version entfernen");
        ensure!(choice.project_id != FABRIC_API, "Fabric API wird von Nova verwaltet und darf nicht als Zusatzmod ersetzt werden");
    }
    Ok(())
}
pub async fn prepare(selections: Vec<Choice>) -> Result<Draft> {
    choices(&selections)?;
    tokio::time::timeout(Duration::from_secs(120), async {
        let mut versions = Vec::new();
        for choice in selections { versions.push(selected(&choice.project_id, &choice.version_id, &choice.source_sha256).await?); }
        assemble(versions)
    }).await.context("Modrinth-Sammlungsprüfung nach 120 Sekunden abgebrochen; kein Entwurf erstellt")?
}
fn matches(dep: &Dependency, version: &Version) -> bool {
    (dep.project_id.is_some() || dep.version_id.is_some())
        && dep.project_id.as_ref().is_none_or(|p| *p == version.project_id)
        && dep.version_id.as_ref().is_none_or(|v| *v == version.id)
}
fn assemble(mut versions: Vec<Version>) -> Result<Draft> {
    // Recheck structure here too: pure graph tests never bypass collection limits.
    choices(&versions.iter().cloned().map(Version::pin).collect::<Result<Vec<_>>>()?.into_iter()
        .map(|p| Choice { project_id: p.version.project_id, version_id: p.version.id, source_sha256: p.source_sha256 }).collect::<Vec<_>>())?;
    versions.sort_by(|a,b| a.project_id.cmp(&b.project_id));
    let mut managed = false; let mut total = 0u64;
    for version in &versions {
        total = total.checked_add(version.size).context("Sammlungsgröße übergelaufen")?;
        ensure!(total <= 512 * 1024 * 1024, "Sammlung überschreitet 512 MiB; kleinere Auswahl treffen");
        for dep in &version.dependencies {
            let known = dep.project_id.is_some() || dep.version_id.is_some();
            let provided = dep.project_id.as_deref() == Some(FABRIC_API);
            match dep.kind.as_str() {
                "required" if provided && dep.version_id.is_none() => { managed = true; },
                "required" => ensure!(known && versions.iter().any(|v| matches(dep, v)), "Erforderliche Abhängigkeit von {} fehlt oder hat eine andere Version (Projekt {}, Version {}); bewusst in Sammlung aufnehmen", version.project_id, dep.project_id.as_deref().unwrap_or("unbekannt"), dep.version_id.as_deref().unwrap_or("nicht festgelegt")),
                // For the managed API, an exact incompatible ID cannot be proven
                // absent from our own JAR; fail conservatively rather than guess.
                "incompatible" => ensure!(known && !provided && !versions.iter().any(|v| matches(dep, v)), "Inkompatible/unklare Abhängigkeit von {}; Sammlung nicht vorbereitet", version.project_id),
                "embedded" => ensure!(!provided && !versions.iter().any(|v| dep.project_id.as_ref().is_some_and(|p| *p == v.project_id) || matches(dep, v)), "Eingebettete Abhängigkeit von {} zusätzlich gewählt; Doppelinstallation vermeiden", version.project_id),
                "optional" => {
                    if let Some(project) = &dep.project_id {
                        if let Some(chosen) = versions.iter().find(|v| v.project_id == *project) {
                            ensure!(matches(dep, chosen), "Optionale Abhängigkeit von {} ist gewählt, aber mit anderer exakter Version", version.project_id);
                        }
                    }
                },
                _ => anyhow::bail!("Unbekannte Abhängigkeitsart"),
            }
        }
    }
    let source_sha256 = crate::sha256(&serde_json::to_vec(&versions)?);
    let files: Vec<_> = versions.iter().map(|v| json!({"path":format!("mods/mr-{}-{}.jar",v.project_id,v.id),"fileSize":v.size,"hashes":{"sha512":v.sha512},"downloads":[v.url]})).collect();
    let bytes = serde_json::to_vec(&json!({"formatVersion":1,"game":"minecraft","versionId":format!("set-{}",&source_sha256[..16]),
        "name":"Modrinth-Sammlung", "dependencies":{"minecraft":"26.2","fabric-loader":"0.19.3"},"files":files}))?;
    ensure!(bytes.len() <= crate::modpacks::mrpack::MAX_INDEX, "Sammlungsindex zu groß");
    Ok(Draft { bytes, source_sha256, managed_dependencies: if managed { vec!["Fabric API (Nova-verwaltet; Versionsbereiche prüft Fabric beim Start)".into()] } else { Vec::new() } })
}
#[cfg(test)]
mod tests {
    use super::*;
    fn version(project: &str, version: &str) -> Version {
        Version { project_id: project.into(), id: version.into(), number: "v1".into(), published: "2026".into(), file: "test.jar".into(), url: format!("https://cdn.modrinth.com/data/{project}/versions/{version}/test.jar"), size: 7, sha512: "a".repeat(128), dependencies: vec![] }
    }
    fn dep(kind: &str, project: Option<&str>, version: Option<&str>) -> Dependency { Dependency {kind: kind.into(),project_id:project.map(str::to_owned),version_id:version.map(str::to_owned)} }
    #[test] fn required_graph_is_explicit_exact_and_transitive() {
        let mut a=version("ProjectA","VersionA"); let mut b=version("ProjectB","VersionB"); let c=version("ProjectC","VersionC");
        a.dependencies=vec![dep("required",Some("ProjectB"),Some("VersionB"))];
        b.dependencies=vec![dep("required",None,Some("VersionC"))];
        assert!(assemble(vec![a.clone()]).is_err()); assert!(assemble(vec![a.clone(),b.clone()]).is_err());
        assert!(assemble(vec![a.clone(),b.clone(),c.clone()]).is_ok());
        b.id="WrongVer".into(); assert!(assemble(vec![a,b,c]).is_err());
    }
    #[test] fn graph_order_is_canonical_and_cycles_do_not_trigger_network_recursion() {
        let mut a=version("ProjectA","VersionA"); let mut b=version("ProjectB","VersionB");
        a.dependencies=vec![dep("required",Some("ProjectB"),None)]; b.dependencies=vec![dep("required",Some("ProjectA"),None)];
        let one=assemble(vec![a.clone(),b.clone()]).unwrap(); let two=assemble(vec![b,a]).unwrap();
        assert_eq!(one.source_sha256,two.source_sha256); assert_eq!(one.bytes,two.bytes);
    }
    #[test] fn conflicts_embedded_duplicates_and_unidentified_required_are_blocked() {
        for kind in ["incompatible","embedded"] {
            let mut a=version("ProjectA","VersionA"); a.dependencies=vec![dep(kind,Some("ProjectB"),None)];
            assert!(assemble(vec![a,version("ProjectB","VersionB")]).is_err());
        }
        let mut embedded=version("ProjectA","VersionA"); embedded.dependencies=vec![dep("embedded",Some("ProjectB"),Some("OlderVer"))];
        assert!(assemble(vec![embedded,version("ProjectB","VersionB")]).is_err());
        let mut optional=version("ProjectA","VersionA"); optional.dependencies=vec![dep("optional",Some("ProjectB"),Some("OlderVer"))];
        assert!(assemble(vec![optional,version("ProjectB","VersionB")]).is_err());
        let a=version("ProjectA","VersionA"); assert!(assemble(vec![a.clone(),a.clone()]).is_err());
        for kind in ["required","incompatible"] { let mut a=a.clone(); a.dependencies=vec![dep(kind,None,None)]; assert!(assemble(vec![a]).is_err()); }
    }
    #[test] fn managed_api_is_not_duplicated_and_exact_api_claims_are_not_invented() {
        let mut a=version("ProjectA","VersionA"); a.dependencies=vec![dep("required",Some(FABRIC_API),None)];
        let result=assemble(vec![a.clone()]).unwrap(); assert_eq!(result.managed_dependencies.len(),1);
        assert_eq!(serde_json::from_slice::<serde_json::Value>(&result.bytes).unwrap()["files"].as_array().unwrap().len(),1);
        a.dependencies[0].version_id=Some("VersionF".into()); assert!(assemble(vec![a]).is_err());
        assert!(assemble(vec![version(FABRIC_API,"VersionF")]).is_err());
    }
    #[test] fn limits_optional_no_implicit_install_and_preview_uses_existing_safety_path() {
        assert!(assemble(vec![]).is_err());
        let mut a=version("ProjectA","VersionA"); a.dependencies=vec![dep("optional",Some("ProjectB"),None)];
        let draft=assemble(vec![a.clone()]).unwrap();
        let root=tempfile::tempdir_in(std::env::temp_dir().canonicalize().unwrap()).unwrap();
        let preview=crate::modpacks::mrpack::preview(root.path(),&draft.bytes,&["modrinth.index.json".into()]).unwrap();
        assert!(preview.blocked); assert_eq!(preview.files.len(),1); assert!(preview.files[0].downloadable);
        assert!(!root.path().join("custom-mods").exists());
        assert!(assemble((0..17).map(|i|version(&format!("Proj{i:04}"),&format!("Vers{i:04}"))).collect()).is_err());
        a.size=512*1024*1024; assert!(assemble(vec![a,version("ProjectB","VersionB")]).is_err());
    }
}
