//! Explicit local-only pack installation. Caller holds the root lease.
//! Seeds are copied once; game data may subsequently change. Never edits default.
use super::{mrpack::overrides, Modpack};
use anyhow::{ensure, Context, Result};
use serde::{Deserialize, Serialize};
use std::{collections::HashSet, fs, io::{Read, Write}, path::{Path, PathBuf}};

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
#[serde(deny_unknown_fields)]
pub struct Plan {
    pub schema: u32,
    pub overrides: overrides::Preview,
    pub pack: Modpack,
    #[serde(default, skip_serializing_if="Vec::is_empty")]
    pub data_files: Vec<super::mrpack::data::Seed>,
}
#[derive(Serialize)]
pub struct Entry { pub id: String, pub name: String, pub directory: String }
#[derive(Serialize)]
pub struct Catalog {
    pub selected: Option<String>, pub entries: Vec<Entry>,
    pub selection_error: Option<String>, pub issues: Vec<CatalogIssue>,
    pub archived: Vec<Entry>, pub archive_issues: Vec<CatalogIssue>,
}
#[derive(Serialize)]
pub struct CatalogIssue { pub id: Option<String>, pub message: String }
fn issue(id:Option<String>,message:&str)->CatalogIssue {CatalogIssue{id,message:message.into()}}
fn base(root: &Path) -> PathBuf { root.join("pack-instances") }
fn archive_base(root: &Path) -> PathBuf { root.join("archived-pack-instances") }
fn target(root: &Path, id: &str) -> Result<PathBuf> { crate::checksum(id)?; Ok(base(root).join(id)) }
fn identity(plan: &Plan) -> Result<String> { Ok(crate::sha256(&serde_json::to_vec(plan)?)) }
fn read_bytes(path: &Path, limit: u64) -> Result<Vec<u8>> {
    crate::regular_path(path)?;
    let meta=fs::symlink_metadata(path)?;
    ensure!(meta.is_file() && meta.len()<=limit,"Keine reguläre/zu große Instanzdatei");
    let mut data=Vec::new();fs::File::open(path)?.take(limit+1).read_to_end(&mut data)?;
    ensure!(data.len() as u64<=limit,"Instanzdatei gewachsen");Ok(data)
}
fn write_new(path: &Path, data: &[u8]) -> Result<()> {
    crate::regular_path(path)?;fs::create_dir_all(path.parent().context("Instanzziel fehlt")?)?;
    let mut file=fs::OpenOptions::new().write(true).create_new(true).open(path)?;
    file.write_all(data)?;file.sync_all()?;Ok(())
}
/// Full-content inspection remains usable when required JARs are missing.
/// The legacy JAR-only adoption result stays blocked for override-containing packs.
#[derive(Serialize)]
pub struct Sources {pub overrides: overrides::Preview, pub mods: super::mrpack::Preview}
pub fn sources(root:&Path,index:&[u8],payloads:&[overrides::Payload])->Result<Sources> {
    let overrides=overrides::pack_preview(root,index,payloads)?;
    let mods=super::mrpack::preview(root,index,&payloads.iter().map(|p|p.name.clone()).collect::<Vec<_>>())?;
    Ok(Sources {overrides, mods})
}
/// Backward-compatible required-only plan. Existing installed descriptors keep
/// their schema and identity; unselected optional entries never become implicit.
pub fn preview(root:&Path,index:&[u8],payloads:&[overrides::Payload])->Result<Plan> {
    preview_with_options(root,index,payloads,&[])
}
fn preview_with_options(root:&Path,index:&[u8],payloads:&[overrides::Payload],optional:&[String])->Result<Plan> {
    ensure!(optional.len()<=128,"Zu viele optionale Mods");
    let Sources {overrides, mods: rows}=sources(root,index,payloads)?;
    let mut selected=HashSet::new();
    for name in optional {
        if name.contains('/') {super::mrpack::data::validate_path(name)?;} else {super::filename(name)?;}
        ensure!(selected.insert(name.as_str()),"Doppelte optionale Modauswahl");
        ensure!(rows.files.iter().chain(&rows.data_files).any(|r|!r.required && r.file==*name),"Unbekannte/nicht optionale Clientmod ausgewählt");
    }
    let mut mods=Vec::new();let mut total=0u64;
    for row in rows.files.into_iter().filter(|r|r.required || selected.contains(r.file.as_str())) {
        let artifact=row.artifact.context("Erforderliche/gewählte JAR fehlt oder stimmt nicht mit Index überein; keine Teilinstallation")?;
        total+=artifact.size;ensure!(total<=512*1024*1024,"Instanzmods überschreiten 512 MiB");mods.push(artifact);
    }
    let mut data_files=vec![];
    for row in rows.data_files.iter().filter(|r|r.required || selected.contains(r.file.as_str())) {
        ensure!(row.artifact.is_some(),"Erforderliche/gewählte Ressourcen-/Shader-ZIP fehlt; keine Teilinstallation");
        ensure!(!overrides.files.iter().any(|f|f.path.eq_ignore_ascii_case(&row.file)),"Index-ZIP und Override beanspruchen dasselbe Ziel; keine mehrdeutige Übernahme");
        let seed=super::mrpack::data::seed(root,index,&row.file)?;
        total+=seed.size;ensure!(total<=512*1024*1024,"Instanzquellen überschreiten 512 MiB");data_files.push(seed);
    }
    let pack=Modpack {name:rows.name,mods,..Modpack::default()};
    super::checked_paths(root,&pack)?;
    Ok(Plan {schema:1,overrides,pack,data_files})
}
/// The plan pin binds exact required+optional artifacts, not just archive bytes.
#[derive(Serialize)]
pub struct Choice {pub plan:Plan, pub plan_sha256:String, pub optional_files:Vec<String>}
pub fn preview_options(root:&Path,index:&[u8],payloads:&[overrides::Payload],optional:&[String])->Result<Choice> {
    let plan=preview_with_options(root,index,payloads,optional)?;
    let plan_sha256=identity(&plan)?;
    let mut optional_files=optional.to_vec();optional_files.sort();
    Ok(Choice {plan,plan_sha256,optional_files})
}
pub fn install_options(root:&Path,index:&[u8],payloads:&[overrides::Payload],pin:&str,plan_pin:&str,optional:&[String],confirmed:bool)->Result<Entry> {
    ensure!(confirmed,"Isolierte Packinstallation ausdrücklich bestätigen");crate::checksum(pin)?;crate::checksum(plan_pin)?;
    let choice=preview_options(root,index,payloads,optional)?;
    ensure!(choice.plan.overrides.source_sha256==pin,"Packinhalt seit Vorschau verändert");
    ensure!(choice.plan_sha256==plan_pin,"Modauswahl seit Vorschau verändert; erneut prüfen und bestätigen");
    install_plan(root,choice.plan,payloads)
}
/// Creates a new isolated tree, descriptor LAST. No overwrite/repair/activation.
pub fn install(root:&Path,index:&[u8],payloads:&[overrides::Payload],pin:&str,confirmed:bool)->Result<Entry> {
    ensure!(confirmed,"Isolierte Packinstallation ausdrücklich bestätigen");crate::checksum(pin)?;
    let plan=preview(root,index,payloads)?;
    ensure!(plan.overrides.source_sha256==pin,"Packinhalt seit Vorschau verändert");
    install_plan(root,plan,payloads)
}
fn install_plan(root:&Path,plan:Plan,payloads:&[overrides::Payload])->Result<Entry> {
    let id=identity(&plan)?;let dir=target(root,&id)?;crate::regular_path(&dir)?;
    ensure!(!dir.try_exists()?,"Instanz bereits vorhanden/unvollständig; niemals überschrieben");
    let parent=base(root);crate::regular_path(&parent)?;fs::create_dir_all(&parent)?;
    ensure!(fs::read_dir(&parent)?.take(17).count()<16,"Maximal 16 isolierte Packinstanzen");
    // Revalidate all source hashes before the first destination write.
    let paths=super::checked_paths(root,&plan.pack)?;
    for seed in &plan.data_files {super::mrpack::data::bytes(root,seed)?;}
    fs::create_dir(&dir)?;
    fs::create_dir(dir.join("game"))?;
    for (artifact,source) in plan.pack.mods.iter().zip(paths) {
        let bytes=read_bytes(&source,128*1024*1024)?;
        ensure!(bytes.len() as u64==artifact.size && crate::sha256(&bytes)==artifact.sha256,"Modquelle verändert");
        write_new(&super::directory(&dir).join(&artifact.file),&bytes)?;
    }
    for file in &plan.overrides.files {
        let payload=payloads.iter().find(|p|p.name==file.source).context("Seedquelle fehlt")?;
        write_new(&dir.join("game").join(&file.path),&payload.bytes)?;
    }
    for seed in &plan.data_files {
        let bytes=super::mrpack::data::bytes(root,seed)?;
        write_new(&dir.join("game").join(&seed.file),&bytes)?;
    }
    super::checked_paths(&dir,&plan.pack)?;
    write_new(&dir.join("installation.json"),&serde_json::to_vec(&plan)?)?;
    Ok(Entry {id,name:plan.pack.name,directory:dir.join("game").display().to_string()})
}
fn read(root:&Path,id:&str)->Result<(PathBuf,Plan)> {
    read_at(&base(root),id)
}
fn read_at(parent:&Path,id:&str)->Result<(PathBuf,Plan)> {
    crate::checksum(id)?;let dir=parent.join(id);let bytes=read_bytes(&dir.join("installation.json"),512*1024)?;
    let plan:Plan=serde_json::from_slice(&bytes)?;
    ensure!(plan.schema==1 && identity(&plan)?==id,"Instanzmanifest verändert/ungültig");
    crate::checksum(&plan.overrides.source_sha256)?;
    for seed in &plan.data_files {super::mrpack::data::validate_seed(seed)?;}
    crate::regular_path(&dir.join("game"))?;
    ensure!(fs::symlink_metadata(dir.join("game"))?.is_dir(),"Instanzspielverzeichnis fehlt");
    super::checked_paths(&dir,&plan.pack)?;
    Ok((dir,plan))
}
fn selection(root:&Path)->PathBuf {root.join("selected-pack-instance.json")}
pub fn selected(root:&Path)->Result<Option<String>> {
    let path=selection(root);crate::regular_path(&path)?;
    if !path.try_exists()? {return Ok(None);}
    let id:Option<String>=serde_json::from_slice(&read_bytes(&path,256)?)?;
    if let Some(id)=&id {crate::checksum(id)?;}Ok(id)
}
/// Read-only diagnosis: an incomplete unrelated tree must not hide healthy packs.
/// Never interpret a corrupt pointer as permission to launch the default instance.
pub fn catalog(root:&Path)->Result<Catalog> {
    crate::regular_path(root)?;
    let (selected,mut selection_error)=match selected(root) {
        Ok(id)=>(id,None),
        Err(_)=>(None,Some("Gespeicherte Instanzauswahl ist ungültig oder nicht sicher lesbar. Bitte ausdrücklich neu auswählen.".into())),
    };
    let (entries,issues)=scan(&base(root));
    let (archived,archive_issues)=scan(&archive_base(root));
    if selected.as_ref().is_some_and(|id|!entries.iter().any(|e|&e.id==id)) {
        selection_error=Some("Ausgewählte Instanz fehlt oder ist nicht geprüft startbar. Kein automatischer Wechsel; bitte ausdrücklich neu auswählen.".into());
    }
    Ok(Catalog{selected,entries,selection_error,issues,archived,archive_issues})
}
fn scan(parent:&Path)->(Vec<Entry>,Vec<CatalogIssue>) {
    let mut entries=vec![];let mut issues=vec![];
    let inspected=(||->Result<()> {
        crate::regular_path(parent)?;
        if !parent.try_exists()? {return Ok(());}
        for (count,entry) in fs::read_dir(&parent)?.take(17).enumerate() {
            if count==16 {issues.push(issue(None,"Mehr als 16 Instanzeinträge; Liste begrenzt. Verzeichnis manuell prüfen, es wird nichts entfernt."));break;}
            let entry=entry?;
            let id=entry.file_name().into_string().ok().filter(|id|crate::checksum(id).is_ok());
            let Some(id)=id else {issues.push(issue(None,"Ungültiger Eintrag im Instanzverzeichnis; nicht geöffnet oder verändert."));continue;};
            match read_at(parent,&id) {
                Ok((dir,plan))=>entries.push(Entry{id,name:plan.pack.name,directory:dir.join("game").display().to_string()}),
                Err(_)=>issues.push(issue(Some(id),"Instanz unvollständig, verändert oder nicht sicher lesbar; nicht startbar. Daten bleiben unverändert.")),
            }
        }
        Ok(())
    })();
    if inspected.is_err() {issues.push(issue(None,"Instanzverzeichnis nicht vollständig sicher lesbar. Keine automatische Reparatur oder Löschung."));}
    entries.sort_by(|a,b|a.id.cmp(&b.id));issues.sort_by(|a,b|a.id.cmp(&b.id));
    (entries,issues)
}
/// Whole-directory rename, never a recursive copy/delete. Mutable game data stay
/// byte-for-byte in the same tree; callers hold the shared root/game lease.
pub fn archive(root:&Path,id:&str,confirmed:bool)->Result<Entry> {
    ensure!(confirmed,"Archivierung ausdrücklich bestätigen");crate::checksum(id)?;
    ensure!(selected(root)?.as_deref()!=Some(id),"Ausgewählte Instanz nicht archivieren; zuerst ausdrücklich wechseln");
    move_instance(&base(root),&archive_base(root),id)
}
pub fn restore(root:&Path,id:&str,confirmed:bool)->Result<Entry> {
    ensure!(confirmed,"Wiederherstellung ausdrücklich bestätigen");crate::checksum(id)?;
    // A corrupt pointer must be resolved explicitly, not repaired as a side effect.
    ensure!(selected(root)?.as_deref()!=Some(id),"Auswahl verweist auf archivierte Instanz; zuerst ausdrücklich wechseln");
    move_instance(&archive_base(root),&base(root),id)
}
fn move_instance(from:&Path,to:&Path,id:&str)->Result<Entry> {
    let (source,plan)=read_at(from,id)?;
    let destination=to.join(id);crate::regular_path(&destination)?;
    ensure!(!destination.try_exists()?,"Ziel bereits vorhanden/unvollständig; niemals überschrieben");
    if to.try_exists()? {ensure!(fs::read_dir(to)?.take(17).count()<16,"Maximal 16 Einträge im Ziel; nichts entfernt");}
    fs::create_dir_all(to)?;
    fs::rename(&source,&destination).context("Instanz konnte nicht verschoben werden; keine Kopier-/Löschreparatur")?;
    Ok(Entry{id:id.into(),name:plan.pack.name,directory:destination.join("game").display().to_string()})
}
pub fn select(root:&Path,id:Option<&str>)->Result<()> {
    if let Some(id)=id {read(root,id)?;}
    crate::atomic_json(&selection(root),&id)
}
/// Shared source selection for verification, launch and explicit diagnostics.
/// Paths are derived only from the validated pointer/descriptor, never UI paths.
#[derive(Debug,PartialEq,Eq)]
pub struct Resolved {
    pub instance_id:Option<String>, pub mod_root:PathBuf, pub game_directory:PathBuf, pub pack:Modpack,
}
pub fn resolve_standard(root:&Path)->Result<Resolved> {
    let game_directory=root.join("instances/default");crate::regular_path(&game_directory)?;
    Ok(Resolved{instance_id:None,mod_root:root.into(),game_directory,pack:super::read(root)?})
}
pub fn resolve(root:&Path)->Result<Resolved> {
    if let Some(id)=selected(root)? {
        let (dir,plan)=read(root,&id)?;
        Ok(Resolved{instance_id:Some(id),game_directory:dir.join("game"),mod_root:dir,pack:plan.pack})
    } else {resolve_standard(root)}
}
pub fn resolve_expected(root:&Path,expected:Option<&str>)->Result<Resolved> {
    let resolved=resolve(root)?;
    ensure!(resolved.instance_id.as_deref()==expected,"Spielinstanzauswahl seit Anzeige verändert; Liste erneut prüfen");Ok(resolved)
}
/// Config, resource packs, logs and worlds remain user/game-owned after seeding.
pub fn launch(root:&Path)->Result<(PathBuf,Vec<PathBuf>)> {
    let resolved=resolve(root)?;
    Ok((resolved.game_directory,super::checked_paths(&resolved.mod_root,&resolved.pack)?))
}

#[cfg(test)]
mod tests {
    use super::*;
    use sha2::{Digest,Sha512};
    fn fixture()->(tempfile::TempDir,Vec<u8>,Vec<overrides::Payload>) {
        let root=tempfile::tempdir_in(std::env::temp_dir().canonicalize().unwrap()).unwrap();
        fs::create_dir_all(super::super::directory(root.path())).unwrap();
        fs::write(super::super::directory(root.path()).join("Extra.jar"),b"fixture").unwrap();
        let index=serde_json::to_vec(&serde_json::json!({"formatVersion":1,"game":"minecraft","versionId":"1","name":"Isolated pack","dependencies":{"minecraft":"26.2","fabric-loader":"0.19.3"},"files":[{"path":"mods/Extra.jar","fileSize":7,"hashes":{"sha512":base16ct::lower::encode_string(&Sha512::digest(b"fixture"))},"downloads":["https://cdn.modrinth.com/data/P/versions/V/Extra.jar"]}]})).unwrap();
        let payloads=vec![overrides::Payload{name:"modrinth.index.json".into(),bytes:index.clone()},overrides::Payload{name:"overrides/config/test.json".into(),bytes:b"{}".to_vec()}];
        (root,index,payloads)
    }
    #[test] fn install_never_selects_and_launch_isolated_with_copied_mods_and_mutable_worlds() {
        let (r,i,p)=fixture();let root=r.path();let pin=preview(root,&i,&p).unwrap().overrides.source_sha256;
        let e=install(root,&i,&p,&pin,true).unwrap();assert_eq!(selected(root).unwrap(),None);
        assert!(install(root,&i,&p,&pin,true).is_err());
        assert!(launch(root).unwrap().0.ends_with("instances/default"));assert!(!root.join("active-modpack.json").exists());
        assert_eq!(fs::read(Path::new(&e.directory).join("config/test.json")).unwrap(),b"{}");
        select(root,Some(&e.id)).unwrap();let (game,mods)=launch(root).unwrap();assert_eq!(game,Path::new(&e.directory));
        fs::write(super::super::directory(root).join("Extra.jar"),b"changed shared source").unwrap();
        assert_eq!(fs::read(&mods[0]).unwrap(),b"fixture");
        fs::write(game.join("config/test.json"),b"user config").unwrap();fs::create_dir_all(game.join("saves/world")).unwrap();
        assert!(launch(root).is_ok());assert!(install(root,&i,&p,&pin,true).is_err());
        select(root,None).unwrap();assert!(launch(root).unwrap().0.ends_with("instances/default"));
        assert_eq!(fs::read(game.join("config/test.json")).unwrap(),b"user config");
    }
    #[test] fn diagnostic_resolver_matches_launch_and_uses_copied_mods_not_standard_sources() {
        let (r,i,p)=fixture();let root=r.path();let pin=preview(root,&i,&p).unwrap().overrides.source_sha256;
        let entry=install(root,&i,&p,&pin,true).unwrap();
        let default=resolve_expected(root,None).unwrap();assert!(default.pack.mods.is_empty());assert_eq!(default.game_directory,launch(root).unwrap().0);
        select(root,Some(&entry.id)).unwrap();let resolved=resolve_expected(root,Some(&entry.id)).unwrap();
        assert_eq!(resolved.game_directory,launch(root).unwrap().0);assert_eq!(resolved.pack.mods.len(),1);assert_eq!(resolved.mod_root,target(root,&entry.id).unwrap());
        assert!(resolve_expected(root,None).is_err());assert!(resolve_expected(root,Some(&"f".repeat(64))).is_err());
        fs::write(super::super::directory(root).join("Extra.jar"),b"changed shared source").unwrap();assert_eq!(resolve(root).unwrap(),resolved);
        fs::write(resolved.game_directory.join("config/test.json"),b"mutable user data").unwrap();assert_eq!(resolve(root).unwrap(),resolved);
        fs::write(super::super::directory(&resolved.mod_root).join("Extra.jar"),b"changed copied mod").unwrap();assert!(resolve(root).is_err());
        assert_eq!(selected(root).unwrap().as_deref(),Some(entry.id.as_str()));
    }
    #[test] fn diagnostic_resolver_does_not_fall_back_for_corrupt_missing_or_archived_pointer() {
        let (r,i,p)=fixture();let root=r.path();let pin=preview(root,&i,&p).unwrap().overrides.source_sha256;let entry=install(root,&i,&p,&pin,true).unwrap();
        archive(root,&entry.id,true).unwrap();fs::write(selection(root),serde_json::to_vec(&Some(&entry.id)).unwrap()).unwrap();assert!(resolve(root).is_err());
        assert!(resolve_standard(root).unwrap().pack.mods.is_empty());
        fs::write(selection(root),b"broken").unwrap();assert!(resolve(root).is_err());assert_eq!(fs::read(selection(root)).unwrap(),b"broken");
    }
    #[test] fn stale_missing_required_consent_corrupt_descriptor_and_mods_fail_closed() {
        let (r,i,p)=fixture();let root=r.path();let pin=preview(root,&i,&p).unwrap().overrides.source_sha256;
        assert!(install(root,&i,&p,&pin,false).is_err());assert!(install(root,&i,&p,&"0".repeat(64),true).is_err());assert!(!base(root).exists());
        let e=install(root,&i,&p,&pin,true).unwrap();select(root,Some(&e.id)).unwrap();
        let dir=target(root,&e.id).unwrap();fs::write(super::super::directory(&dir).join("Extra.jar"),b"bad").unwrap();
        assert!(launch(root).is_err());assert!(select(root,Some(&e.id)).is_err());
        fs::write(dir.join("installation.json"),b"{}").unwrap();assert!(launch(root).is_err());
        select(root,None).unwrap();fs::remove_file(super::super::directory(root).join("Extra.jar")).unwrap();assert!(preview(root,&i,&p).is_err());
        assert!(select(root,Some("../default")).is_err());
    }
    #[test] fn incomplete_or_changed_selection_never_falls_back_and_default_can_be_restored() {
        let (r,i,p)=fixture();let root=r.path();let plan=preview(root,&i,&p).unwrap();let id=identity(&plan).unwrap();
        fs::create_dir_all(target(root,&id).unwrap()).unwrap();
        assert!(install(root,&i,&p,&plan.overrides.source_sha256,true).is_err());
        assert!(select(root,Some(&id)).is_err());
        fs::write(selection(root),serde_json::to_vec(&Some(&id)).unwrap()).unwrap();assert!(launch(root).is_err());
        select(root,None).unwrap();assert!(launch(root).is_ok());
        fs::write(selection(root),b"not JSON").unwrap();assert!(launch(root).is_err());
    }
    fn optional_fixture()->(tempfile::TempDir,Vec<u8>,Vec<overrides::Payload>) {
        let (root,index,_)=fixture();let mut value:serde_json::Value=serde_json::from_slice(&index).unwrap();
        let mut optional=value["files"][0].clone();optional["path"]=serde_json::json!("mods/Optional.jar");optional["env"]=serde_json::json!({"client":"optional","server":"unsupported"});
        let mut server=optional.clone();server["path"]=serde_json::json!("mods/Server.jar");server["env"]=serde_json::json!({"client":"unsupported","server":"required"});
        value["files"].as_array_mut().unwrap().extend([optional,server]);
        let index=serde_json::to_vec(&value).unwrap();
        let payloads=vec![overrides::Payload{name:"modrinth.index.json".into(),bytes:index.clone()},overrides::Payload{name:"overrides/config/test.json".into(),bytes:b"{}".to_vec()}];
        (root,index,payloads)
    }
    #[test] fn optional_defaults_missing_selected_and_wrong_client_names_fail_closed() {
        let (r,i,p)=optional_fixture();let root=r.path();
        let default=preview_options(root,&i,&p,&[]).unwrap();assert!(default.optional_files.is_empty());assert_eq!(default.plan.pack.mods.len(),1);
        assert_eq!(default.plan,preview(root,&i,&p).unwrap());assert_eq!(default.plan_sha256,identity(&default.plan).unwrap());
        for names in [vec!["Optional.jar".into()],vec!["Server.jar".into()],vec!["Extra.jar".into()],vec!["unknown.jar".into()],vec!["../escape.jar".into()],vec!["optional.jar".into()],vec!["Optional.jar".into(),"Optional.jar".into()]] {
            assert!(preview_options(root,&i,&p,&names).is_err());
        }
        assert!(!base(root).exists());assert_eq!(selected(root).unwrap(),None);
    }
    #[test] fn optional_choice_plan_pin_binds_selection_and_install_preserves_required_only_descriptor() {
        let (r,i,p)=optional_fixture();let root=r.path();fs::write(super::super::directory(root).join("Optional.jar"),b"fixture").unwrap();
        let default=preview_options(root,&i,&p,&[]).unwrap();let names=vec!["Optional.jar".into()];let choice=preview_options(root,&i,&p,&names).unwrap();
        assert_eq!(choice.plan.pack.mods.len(),2);assert_ne!(choice.plan_sha256,default.plan_sha256);
        let pin=&choice.plan.overrides.source_sha256;
        assert!(install_options(root,&i,&p,pin,&default.plan_sha256,&names,true).is_err());
        assert!(install_options(root,&i,&p,pin,&choice.plan_sha256,&[],true).is_err());
        assert!(install_options(root,&i,&p,pin,&choice.plan_sha256,&names,false).is_err());assert!(!base(root).exists());
        let required=install(root,&i,&p,pin,true).unwrap();let entry=install_options(root,&i,&p,pin,&choice.plan_sha256,&names,true).unwrap();
        assert_eq!(required.id,default.plan_sha256);assert_eq!(entry.id,choice.plan_sha256);assert_ne!(required.id,entry.id);assert_eq!(selected(root).unwrap(),None);
        select(root,Some(&entry.id)).unwrap();assert_eq!(launch(root).unwrap().1.len(),2);
        select(root,Some(&required.id)).unwrap();assert_eq!(launch(root).unwrap().1.len(),1);
        assert!(install_options(root,&i,&p,pin,&choice.plan_sha256,&names,true).is_err());
        fs::write(super::super::directory(root).join("Optional.jar"),b"changed").unwrap();assert!(preview_options(root,&i,&p,&names).is_err());
        assert!(preview(root,&i,&p).is_ok());assert_eq!(launch(root).unwrap().1.len(),1);
    }
    #[test] fn optional_order_does_not_change_plan_but_missing_required_still_blocks() {
        let (r,i,mut p)=optional_fixture();let root=r.path();let mut value:serde_json::Value=serde_json::from_slice(&i).unwrap();
        let mut second=value["files"][1].clone();second["path"]=serde_json::json!("mods/Second.jar");value["files"].as_array_mut().unwrap().push(second);
        let i=serde_json::to_vec(&value).unwrap();p[0].bytes=i.clone();
        for name in ["Optional.jar","Second.jar"] {fs::write(super::super::directory(root).join(name),b"fixture").unwrap();}
        let forward=preview_options(root,&i,&p,&["Optional.jar".into(),"Second.jar".into()]).unwrap();
        let backward=preview_options(root,&i,&p,&["Second.jar".into(),"Optional.jar".into()]).unwrap();
        assert_eq!(forward.plan,backward.plan);assert_eq!(forward.plan_sha256,backward.plan_sha256);assert_eq!(forward.optional_files,backward.optional_files);
        fs::remove_file(super::super::directory(root).join("Extra.jar")).unwrap();
        assert!(preview_options(root,&i,&p,&forward.optional_files).is_err());assert!(!base(root).exists());
    }
    #[test] fn index_only_pack_installs_an_empty_game_directory_but_quarantine_stays_nonempty() {
        let (r,i,mut p)=fixture();let root=r.path();p.retain(|p|p.name=="modrinth.index.json");
        let sources=sources(root,&i,&p).unwrap();assert!(sources.overrides.files.is_empty());assert!(!sources.mods.has_overrides);
        assert_ne!(sources.mods.source_sha256,sources.overrides.source_sha256);
        assert!(overrides::preview(root,&i,&p).is_err());
        assert!(overrides::prepare(root,&i,&p,&sources.overrides.source_sha256,true).is_err());assert!(!root.join("pack-preparations").exists());
        let choice=preview_options(root,&i,&p,&[]).unwrap();
        assert!(install_options(root,&i,&p,&sources.mods.source_sha256,&choice.plan_sha256,&[],true).is_err());assert!(!base(root).exists());
        let entry=install_options(root,&i,&p,&sources.overrides.source_sha256,&choice.plan_sha256,&[],true).unwrap();
        let game=Path::new(&entry.directory);assert!(game.is_dir());assert_eq!(fs::read_dir(game).unwrap().count(),0);
        assert_eq!(selected(root).unwrap(),None);select(root,Some(&entry.id)).unwrap();
        let (resolved,mods)=launch(root).unwrap();assert_eq!(resolved,game);assert_eq!(mods.len(),1);assert_eq!(fs::read(&mods[0]).unwrap(),b"fixture");
        assert!(install_options(root,&i,&p,&sources.overrides.source_sha256,&choice.plan_sha256,&[],true).is_err());
        select(root,None).unwrap();assert!(launch(root).unwrap().0.ends_with("instances/default"));
    }
    #[test] fn directory_only_seeds_and_unselected_optional_mods_allow_empty_plan() {
        let (r,i,_)=fixture();let root=r.path();let mut value:serde_json::Value=serde_json::from_slice(&i).unwrap();
        value["files"][0]["env"]=serde_json::json!({"client":"optional","server":"unsupported"});
        let i=serde_json::to_vec(&value).unwrap();
        let p=vec![overrides::Payload{name:"modrinth.index.json".into(),bytes:i.clone()},overrides::Payload{name:"overrides/config/".into(),bytes:vec![]}];
        fs::remove_file(super::super::directory(root).join("Extra.jar")).unwrap();
        let choice=preview_options(root,&i,&p,&[]).unwrap();assert!(choice.plan.pack.mods.is_empty());assert!(choice.plan.overrides.files.is_empty());
        assert!(preview_options(root,&i,&p,&["Extra.jar".into()]).is_err());assert!(overrides::preview(root,&i,&p).is_err());
        let entry=install_options(root,&i,&p,&choice.plan.overrides.source_sha256,&choice.plan_sha256,&[],true).unwrap();
        assert_eq!(fs::read_dir(&entry.directory).unwrap().count(),0);select(root,Some(&entry.id)).unwrap();assert!(launch(root).unwrap().1.is_empty());
        assert_eq!(catalog(root).unwrap().entries.len(),1);
    }
    #[test] fn server_only_payloads_are_bound_but_not_seeded_and_unsafe_client_data_still_rejects() {
        let (r,i,mut p)=fixture();let root=r.path();p.retain(|p|p.name=="modrinth.index.json");
        let plain=preview_options(root,&i,&p,&[]).unwrap();
        p.push(overrides::Payload{name:"server-overrides/config/server.json".into(),bytes:b"{}".to_vec()});
        let server=preview_options(root,&i,&p,&[]).unwrap();assert_eq!(server.plan.overrides.server_files,1);assert!(server.plan.overrides.files.is_empty());
        assert_ne!(plain.plan.overrides.source_sha256,server.plan.overrides.source_sha256);
        assert!(install_options(root,&i,&p,&plain.plan.overrides.source_sha256,&plain.plan_sha256,&[],true).is_err());assert!(!base(root).exists());
        p.push(overrides::Payload{name:"overrides/config/script.js".into(),bytes:b"never execute".to_vec()});assert!(sources(root,&i,&p).is_err());assert!(!base(root).exists());p.pop();
        let entry=install_options(root,&i,&p,&server.plan.overrides.source_sha256,&server.plan_sha256,&[],true).unwrap();assert_eq!(fs::read_dir(&entry.directory).unwrap().count(),0);
    }
    #[test] fn archive_restore_preserve_mutable_worlds_mods_manifest_and_selection() {
        let (r,i,p)=fixture();let root=r.path();let plan=preview(root,&i,&p).unwrap();let entry=install(root,&i,&p,&plan.overrides.source_sha256,true).unwrap();
        let game=Path::new(&entry.directory);fs::create_dir_all(game.join("saves/world")).unwrap();fs::write(game.join("saves/world/level.dat"),b"world bytes").unwrap();fs::write(game.join("config/test.json"),b"user config").unwrap();
        let manifest=fs::read(target(root,&entry.id).unwrap().join("installation.json")).unwrap();
        assert!(archive(root,&entry.id,false).is_err());assert!(!archive_base(root).exists());
        select(root,Some(&entry.id)).unwrap();assert!(archive(root,&entry.id,true).is_err());select(root,None).unwrap();let pointer=fs::read(selection(root)).unwrap();
        let saved=archive(root,&entry.id,true).unwrap();assert!(!target(root,&entry.id).unwrap().exists());assert!(Path::new(&saved.directory).starts_with(archive_base(root)));
        let view=catalog(root).unwrap();assert!(view.entries.is_empty());assert_eq!(view.archived.len(),1);assert!(view.archive_issues.is_empty());
        assert!(select(root,Some(&entry.id)).is_err());assert!(archive(root,&entry.id,true).is_err());assert!(restore(root,&entry.id,false).is_err());
        let restored=restore(root,&entry.id,true).unwrap();assert_eq!(restored.directory,entry.directory);assert_eq!(fs::read(selection(root)).unwrap(),pointer);
        assert_eq!(fs::read(game.join("saves/world/level.dat")).unwrap(),b"world bytes");assert_eq!(fs::read(game.join("config/test.json")).unwrap(),b"user config");
        assert_eq!(fs::read(target(root,&entry.id).unwrap().join("installation.json")).unwrap(),manifest);assert!(catalog(root).unwrap().archived.is_empty());
        select(root,Some(&entry.id)).unwrap();assert_eq!(fs::read(&launch(root).unwrap().1[0]).unwrap(),b"fixture");
    }
    #[test] fn archive_restore_no_clobber_corrupt_pointer_stale_selection_and_capacity_guards() {
        let (r,i,p)=fixture();let root=r.path();let plan=preview(root,&i,&p).unwrap();let e=install(root,&i,&p,&plan.overrides.source_sha256,true).unwrap();
        fs::create_dir_all(archive_base(root).join(&e.id)).unwrap();assert!(archive(root,&e.id,true).is_err());fs::remove_dir(archive_base(root).join(&e.id)).unwrap();
        fs::write(selection(root),b"corrupt").unwrap();assert!(archive(root,&e.id,true).is_err());select(root,None).unwrap();archive(root,&e.id,true).unwrap();
        fs::write(selection(root),serde_json::to_vec(&Some(&e.id)).unwrap()).unwrap();assert!(restore(root,&e.id,true).is_err());assert!(launch(root).is_err());select(root,None).unwrap();
        fs::create_dir_all(target(root,&e.id).unwrap()).unwrap();assert!(restore(root,&e.id,true).is_err());fs::remove_dir(target(root,&e.id).unwrap()).unwrap();
        for n in 0..16 {fs::write(base(root).join(format!("foreign-{n}")),b"keep").unwrap();}assert!(restore(root,&e.id,true).is_err());
        assert!(read_at(&archive_base(root),&e.id).is_ok());assert_eq!(catalog(root).unwrap().archived.len(),1);
        for bad in ["../default","", "default"] {assert!(archive(root,bad,true).is_err());assert!(restore(root,bad,true).is_err());}
    }
    #[test] fn damaged_archives_are_diagnosed_but_never_repaired_or_restored() {
        let (r,i,p)=fixture();let root=r.path();let plan=preview(root,&i,&p).unwrap();let e=install(root,&i,&p,&plan.overrides.source_sha256,true).unwrap();archive(root,&e.id,true).unwrap();
        let source=archive_base(root).join(&e.id);fs::write(source.join("custom-mods/26.2/Extra.jar"),b"changed").unwrap();
        assert!(restore(root,&e.id,true).is_err());let view=catalog(root).unwrap();assert!(view.archived.is_empty());assert_eq!(view.archive_issues.len(),1);assert!(!target(root,&e.id).unwrap().exists());
        assert_eq!(fs::read(source.join("custom-mods/26.2/Extra.jar")).unwrap(),b"changed");
    }
    #[cfg(unix)] #[test] fn archive_and_restore_never_follow_linked_destination_or_source() {
        let (r,i,p)=fixture();let root=r.path();let outside=tempfile::tempdir().unwrap();let plan=preview(root,&i,&p).unwrap();let e=install(root,&i,&p,&plan.overrides.source_sha256,true).unwrap();
        std::os::unix::fs::symlink(outside.path(),archive_base(root)).unwrap();assert!(archive(root,&e.id,true).is_err());assert!(target(root,&e.id).unwrap().exists());assert_eq!(fs::read_dir(outside.path()).unwrap().count(),0);
        fs::remove_file(archive_base(root)).unwrap();archive(root,&e.id,true).unwrap();fs::remove_dir(base(root)).unwrap();std::os::unix::fs::symlink(outside.path(),base(root)).unwrap();assert!(restore(root,&e.id,true).is_err());assert_eq!(fs::read_dir(outside.path()).unwrap().count(),0);
    }
    #[test] fn damaged_unrelated_entry_never_hides_healthy_pack_or_changes_data() {
        let (r,i,p)=fixture();let root=r.path();let plan=preview(root,&i,&p).unwrap();
        let entry=install(root,&i,&p,&plan.overrides.source_sha256,true).unwrap();
        let broken=base(root).join("0".repeat(64));fs::create_dir(&broken).unwrap();fs::write(broken.join("keep.txt"),b"unfinished").unwrap();
        let view=catalog(root).unwrap();assert_eq!(view.entries.len(),1);assert_eq!(view.issues.len(),1);assert!(view.selection_error.is_none());assert_eq!(view.issues[0].id,Some("0".repeat(64)));
        assert_eq!(fs::read(broken.join("keep.txt")).unwrap(),b"unfinished");assert!(!selection(root).exists());
        select(root,Some(&entry.id)).unwrap();assert!(catalog(root).unwrap().selection_error.is_none());assert_eq!(launch(root).unwrap().1.len(),1);
        assert!(select(root,Some(&"0".repeat(64))).is_err());assert_eq!(selected(root).unwrap(),Some(entry.id));
    }
    #[test] fn invalid_pointer_is_diagnosed_without_default_fallback_or_implicit_write() {
        let (r,_,_)=fixture();let root=r.path();fs::write(selection(root),b"broken json").unwrap();
        let view=catalog(root).unwrap();assert!(view.selected.is_none());assert!(view.selection_error.is_some());assert!(launch(root).is_err());
        assert_eq!(fs::read(selection(root)).unwrap(),b"broken json");
        assert!(select(root,Some("../escape")).is_err());assert_eq!(fs::read(selection(root)).unwrap(),b"broken json");
        select(root,None).unwrap();assert!(catalog(root).unwrap().selection_error.is_none());assert!(launch(root).unwrap().0.ends_with("instances/default"));
    }
    #[test] fn missing_or_changed_selected_pack_stays_blocked_until_explicit_healthy_selection() {
        let (r,i,p)=fixture();let root=r.path();let plan=preview(root,&i,&p).unwrap();let good=install(root,&i,&p,&plan.overrides.source_sha256,true).unwrap();
        let missing="1".repeat(64);fs::write(selection(root),serde_json::to_vec(&Some(&missing)).unwrap()).unwrap();
        let view=catalog(root).unwrap();assert_eq!(view.selected,Some(missing.clone()));assert!(view.selection_error.is_some());assert_eq!(view.entries.len(),1);assert!(launch(root).is_err());
        select(root,Some(&good.id)).unwrap();fs::write(target(root,&good.id).unwrap().join("custom-mods/26.2/Extra.jar"),b"changed").unwrap();
        let pointer=fs::read(selection(root)).unwrap();let view=catalog(root).unwrap();assert!(view.entries.is_empty());assert_eq!(view.issues.len(),1);assert!(view.selection_error.is_some());assert!(launch(root).is_err());
        assert_eq!(fs::read(selection(root)).unwrap(),pointer);select(root,None).unwrap();assert!(launch(root).is_ok());
    }
    #[test] fn invalid_names_and_catalog_overflow_are_visible_readonly_and_bounded() {
        let (r,_,_)=fixture();let root=r.path();fs::create_dir_all(base(root)).unwrap();
        for n in 0..20 {fs::write(base(root).join(format!("foreign-{n}")),b"keep").unwrap();}
        let view=catalog(root).unwrap();assert!(view.entries.is_empty());assert_eq!(view.issues.len(),17);assert!(view.issues.iter().any(|i|i.message.contains("Mehr als 16")));
        assert_eq!(fs::read_dir(base(root)).unwrap().count(),20);assert!(!selection(root).exists());
    }
    #[cfg(unix)] #[test] fn linked_catalog_or_pointer_are_reported_and_never_followed_or_repaired() {
        let (r,_,_)=fixture();let root=r.path();let outside=tempfile::tempdir().unwrap();fs::write(outside.path().join("sentinel"),b"keep").unwrap();
        std::os::unix::fs::symlink(outside.path(),base(root)).unwrap();let view=catalog(root).unwrap();assert!(view.entries.is_empty());assert_eq!(view.issues.len(),1);
        std::os::unix::fs::symlink(outside.path().join("sentinel"),selection(root)).unwrap();assert!(catalog(root).unwrap().selection_error.is_some());assert!(select(root,None).is_err());assert!(launch(root).is_err());
        assert_eq!(fs::read(outside.path().join("sentinel")).unwrap(),b"keep");assert!(fs::symlink_metadata(selection(root)).unwrap().file_type().is_symlink());
    }
    #[cfg(unix)] #[test] fn symlink_instance_parent_never_writes_outside_root() {
        let (r,i,p)=fixture();let foreign=tempfile::tempdir().unwrap();
        std::os::unix::fs::symlink(foreign.path(),base(r.path())).unwrap();
        let pin=preview(r.path(),&i,&p).unwrap().overrides.source_sha256;
        assert!(install(r.path(),&i,&p,&pin,true).is_err());assert_eq!(fs::read_dir(foreign.path()).unwrap().count(),0);
    }
}

#[cfg(test)]
mod indexed_data_tests {
    use super::*;
    use sha2::{Digest,Sha512};
    fn fixture()->(tempfile::TempDir,Vec<u8>,Vec<overrides::Payload>) {
        let root=tempfile::tempdir_in(std::env::temp_dir().canonicalize().unwrap()).unwrap();let mut bytes=b"PK\x05\x06".to_vec();bytes.resize(22,0);
        let hash=base16ct::lower::encode_string(&Sha512::digest(&bytes));fs::create_dir(root.path().join("pack-data-cache")).unwrap();fs::write(root.path().join("pack-data-cache").join(&hash),bytes).unwrap();
        let files=[("resourcepacks/Pack.zip",true),("shaderpacks/Shader.zip",false)].map(|(path,required)|serde_json::json!({"path":path,"fileSize":22,"hashes":{"sha512":hash},"downloads":[format!("https://cdn.modrinth.com/data/P/versions/V/{}",path.split('/').last().unwrap())],"env":{"client":if required{"required"}else{"optional"},"server":"unsupported"}}));
        let index=serde_json::to_vec(&serde_json::json!({"formatVersion":1,"game":"minecraft","name":"ZIP pack","versionId":"1","dependencies":{"minecraft":"26.2","fabric-loader":"0.19.3"},"files":files})).unwrap();
        let payloads=vec![overrides::Payload{name:"modrinth.index.json".into(),bytes:index.clone()}];(root,index,payloads)
    }
    #[test] fn seeds_copy_only_after_confirmation_remain_unselected_and_survive_archive_restart() {
        let (root,index,payloads)=fixture();let r=root.path();let sources=sources(r,&index,&payloads).unwrap();assert!(sources.mods.blocked);assert_eq!(sources.mods.data_files.len(),2);assert!(sources.mods.files.is_empty());
        let default=preview_options(r,&index,&payloads,&[]).unwrap();assert_eq!(default.plan.data_files.len(),1);
        let chosen=vec!["shaderpacks/Shader.zip".into()];let choice=preview_options(r,&index,&payloads,&chosen).unwrap();assert_eq!(choice.plan.data_files.len(),2);assert_ne!(default.plan_sha256,choice.plan_sha256);
        let pin=&choice.plan.overrides.source_sha256;
        assert!(install_options(r,&index,&payloads,pin,&choice.plan_sha256,&chosen,false).is_err());assert!(!base(r).exists());
        assert!(install_options(r,&index,&payloads,pin,&default.plan_sha256,&chosen,true).is_err());assert!(!base(r).exists());
        let entry=install_options(r,&index,&payloads,pin,&choice.plan_sha256,&chosen,true).unwrap();assert_eq!(selected(r).unwrap(),None);
        assert!(!r.join("instances/default").exists());let game=PathBuf::from(&entry.directory);assert!(game.join("resourcepacks/Pack.zip").is_file());assert!(game.join("shaderpacks/Shader.zip").is_file());
        fs::write(game.join("shaderpacks/Shader.zip"),b"game-owned changed seed").unwrap();
        archive(r,&entry.id,true).unwrap();restore(r,&entry.id,true).unwrap();select(r,Some(&entry.id)).unwrap();assert_eq!(launch(r).unwrap().0,game);
        assert_eq!(fs::read(game.join("shaderpacks/Shader.zip")).unwrap(),b"game-owned changed seed");
        assert!(install_options(r,&index,&payloads,pin,&choice.plan_sha256,&chosen,true).is_err());
    }
    #[test] fn missing_changed_sources_or_override_collision_block_the_complete_install() {
        let (root,index,mut payloads)=fixture();let r=root.path();let plan=preview(r,&index,&payloads).unwrap();
        payloads.push(overrides::Payload{name:"overrides/resourcepacks/pack.zip".into(),bytes:b"data".to_vec()});assert!(preview(r,&index,&payloads).is_err());payloads.pop();
        let source=r.join("pack-data-cache").join(&plan.data_files[0].sha512);fs::write(&source,b"changed").unwrap();assert!(preview(r,&index,&payloads).is_err());assert!(!base(r).exists());
        fs::remove_file(&source).unwrap();assert!(preview(r,&index,&payloads).is_err());assert!(!base(r).exists());
    }
    #[test] fn same_hash_download_is_deduplicated_and_pinned_to_full_archive() {
        let (root,index,payloads)=fixture();let r=root.path();for entry in fs::read_dir(r.join("pack-data-cache")).unwrap(){fs::remove_file(entry.unwrap().path()).unwrap();}
        let sources=sources(r,&index,&payloads).unwrap();let selected=vec!["resourcepacks/Pack.zip".into(),"shaderpacks/Shader.zip".into()];
        let plan=super::super::mrpack::download::instance_transfers(r,&index,&payloads,&sources.overrides.source_sha256,&selected).unwrap();assert_eq!(plan.data.len(),1);assert!(plan.mods.is_empty());
        assert!(super::super::mrpack::download::instance_transfers(r,&index,&payloads,&sources.mods.source_sha256,&selected).is_err());
        assert!(super::super::mrpack::download::plan(r,&index,&[],&sources.mods.source_sha256,&selected).is_err());
        assert!(preview_options(r,&index,&payloads,&["resourcepacks/Pack.zip".into()]).is_err());
    }
    #[test] fn empty_data_field_preserves_existing_descriptor_identity() {
        let (root,index,_)=fixture();let mut raw:serde_json::Value=serde_json::from_slice(&index).unwrap();raw["files"]=serde_json::json!([]);let index=serde_json::to_vec(&raw).unwrap();let payloads=vec![overrides::Payload{name:"modrinth.index.json".into(),bytes:index.clone()}];
        let plan=preview(root.path(),&index,&payloads).unwrap();let bytes=serde_json::to_vec(&plan).unwrap();assert!(!String::from_utf8_lossy(&bytes).contains("data_files"));let restored:Plan=serde_json::from_slice(&bytes).unwrap();assert_eq!(identity(&restored).unwrap(),identity(&plan).unwrap());
    }
}
