//! Offline data-only quarantine, NOT a pack install or active game configuration.
//! Caller supplies CRC/size/header-validated regular ZIP payloads and holds root lease.
use anyhow::{ensure, Context, Result};
use serde::{Deserialize, Serialize};
use std::{collections::{BTreeMap, HashSet}, fs, io::{Read, Write}, path::{Path, PathBuf}};
const MAX_FILE: usize = 16 * 1024 * 1024;
const MAX_TOTAL: usize = 64 * 1024 * 1024;
const LIMIT: usize = 16;
pub struct Payload {pub name: String, pub bytes: Vec<u8>}
#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
#[serde(deny_unknown_fields)]
pub struct File {pub path: String, pub source: String, pub size: u64, pub sha256: String}
#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
#[serde(deny_unknown_fields)]
pub struct Preview {
    pub source_sha256: String, pub name: String, pub version: String,
    pub files: Vec<File>, pub server_files: usize, pub client_replacements: usize,
}
#[derive(Serialize)]
pub struct Prepared {pub directory: String, pub preview: Preview}
fn portable(path: &str) -> Result<()> {
    ensure!(!path.is_empty() && path.len() <= 200 && path.split('/').count() <= 12, "Overridepfad zu lang/tief/leer");
    for part in path.split('/') {
        ensure!(!part.is_empty() && part.len() <= 80 && !part.starts_with('.') && !part.ends_with(['.', ' '])
            && !part.contains("..") && part.bytes().all(|b| b.is_ascii_alphanumeric() || b"_-.+".contains(&b)), "Nicht portabler Overridepfad");
        let stem=part.split('.').next().unwrap_or_default().to_ascii_uppercase();
        ensure!(!["CON","PRN","AUX","NUL","COM1","COM2","COM3","COM4","COM5","COM6","COM7","COM8","COM9","LPT1","LPT2","LPT3","LPT4","LPT5","LPT6","LPT7","LPT8","LPT9"].contains(&stem.as_str()),"Reservierter Overridepfad");
    } Ok(())
}
pub(super) fn allowed(path: &str) -> Result<()> {
    portable(path)?;
    let lower=path.to_ascii_lowercase();
    let extension=lower.rsplit('.').next().unwrap_or_default();
    ensure!((path.starts_with("config/") && ["json","json5","toml","cfg","properties","txt","yaml","yml","xml"].contains(&extension))
        || ((path.starts_with("resourcepacks/") || path.starts_with("shaderpacks/")) && extension=="zip" && path.split('/').count()==2),
        "Nur Konfigurationsdaten sowie ZIPs direkt in resourcepacks/shaderpacks vorbereitbar; keine eingebetteten Mods, Skripte, Welten oder ausführbaren Dateien"); Ok(())
}
fn directory(root:&Path)->PathBuf {root.join("pack-preparations")}
pub fn preview(root:&Path, index:&[u8], payloads:&[Payload])->Result<Preview> {
    let plan=pack_preview(root,index,payloads)?;
    ensure!(!plan.files.is_empty(),"Mindestens eine vorbereitbare Client-Override-Datei erforderlich");
    Ok(plan)
}
/// Full archive inspection for pack instances: zero client seeds is legitimate.
/// Quarantine preview/prepare above still require real client data.
pub(crate) fn pack_preview(root:&Path, index:&[u8], payloads:&[Payload])->Result<Preview> {
    ensure!(payloads.len()<=4096,"Zu viele ZIP-Einträge");
    let names=payloads.iter().map(|p|p.name.clone()).collect::<Vec<_>>();
    let pack=super::preview(root,index,&names)?;
    let mut seen=HashSet::new();let mut common=BTreeMap::new();let mut client=BTreeMap::new();
    let mut source=Vec::new();let mut total=0usize;let mut server_files=0;let mut index_count=0;let mut files=0;
    for p in payloads {
        portable(p.name.strip_suffix('/').unwrap_or(&p.name))?;
        ensure!(seen.insert(p.name.trim_end_matches('/').to_ascii_lowercase()),"Doppelter/mehrdeutiger ZIP-Pfad");
        ensure!(p.bytes.len()<=MAX_FILE,"Override-Datei überschreitet 16 MiB");total=total.checked_add(p.bytes.len()).context("Overridegröße übergelaufen")?;
        ensure!(total<=MAX_TOTAL,"ZIP-Nutzdaten überschreiten 64 MiB");
        if !p.name.ends_with('/') {files+=1;ensure!(files<=256,"Maximal 256 ZIP-Dateien");}
        source.push((&p.name,p.bytes.len(),crate::sha256(&p.bytes)));
        if p.name=="modrinth.index.json" {index_count+=1;ensure!(p.bytes.as_slice()==index,"Index und Archivinhalt abweichend");continue;}
        if p.name.ends_with('/') {ensure!(p.bytes.is_empty(),"Verzeichniseintrag enthält Daten");continue;}
        if p.name.starts_with("server-overrides/") {server_files+=1;continue;}
        let (target, map)=if let Some(path)=p.name.strip_prefix("client-overrides/") {(path,&mut client)} else if let Some(path)=p.name.strip_prefix("overrides/") {(path,&mut common)} else {anyhow::bail!("Nicht unterstützter Archiveintrag")};
        allowed(target)?;
        let file=File {path:target.into(),source:p.name.clone(),size:p.bytes.len() as u64,sha256:crate::sha256(&p.bytes)};
        ensure!(map.insert(target.to_owned(),file).is_none(),"Doppeltes Overrideziel");
    }
    ensure!(index_count==1,"Ein eindeutiger Index erforderlich");
    source.sort_by(|a,b|a.0.cmp(b.0));
    let mut replacements=0;
    for (path,file) in client {if common.insert(path,file).is_some(){replacements+=1;}}
    ensure!(common.len()<=128,"Maximal 128 vorbereitbare Client-Override-Dateien");
    let paths=common.keys().collect::<Vec<_>>();let mut aliases=HashSet::new();
    for path in &paths {ensure!(aliases.insert(path.to_ascii_lowercase()),"Groß-/Kleinschreibung bei Overridezielen mehrdeutig");
        ensure!(!paths.iter().any(|other|*other!=*path && other.to_ascii_lowercase().starts_with(&(path.to_ascii_lowercase()+"/"))),"Datei-/Verzeichniskollision bei Overridezielen");}
    let files=common.into_values().collect::<Vec<_>>();
    let source_sha256=crate::sha256(&serde_json::to_vec(&(&source,&files,server_files,replacements))?);
    Ok(Preview {source_sha256,name:pack.name,version:pack.version,files,server_files,client_replacements:replacements})
}
fn verify(target:&Path, plan:&Preview)->Result<()> {
    crate::regular_path(target)?;
    ensure!(fs::symlink_metadata(target)?.is_dir(),"Vorbereitung ist kein reguläres Verzeichnis");
    let manifest=target.join("preparation.json");crate::regular_path(&manifest)?;
    ensure!(fs::symlink_metadata(&manifest)?.is_file() && fs::metadata(&manifest)?.len()<=512*1024,"Vorbereitungsmanifest fehlt/zu groß");
    let mut bytes=Vec::new();fs::File::open(&manifest)?.take(512*1024+1).read_to_end(&mut bytes)?;
    ensure!(bytes==serde_json::to_vec(plan)?,"Vorbereitung verändert/unvollständig; nicht überschrieben");
    let mut expected=HashSet::from(["preparation.json".to_owned()]);
    for file in &plan.files {
        let rel=format!("files/{}",file.path);expected.insert(rel.clone());let mut parent=Path::new(&rel).parent();
        while let Some(p)=parent {if p.as_os_str().is_empty(){break;}expected.insert(p.to_string_lossy().replace('\\',"/"));parent=p.parent();}
    }
    let mut pending=vec![target.to_owned()];let mut count=0;
    while let Some(dir)=pending.pop() {for entry in fs::read_dir(&dir)? {
        let path=entry?.path();crate::regular_path(&path)?;let rel=path.strip_prefix(target)?.to_string_lossy().replace('\\',"/");
        ensure!(expected.remove(&rel),"Unerwartete Datei/Verzeichnis in Vorbereitung");count+=1;ensure!(count<=2048,"Vorbereitung enthält zu viele Einträge");
        let meta=fs::symlink_metadata(&path)?;if meta.is_dir(){pending.push(path);}else{
            ensure!(meta.is_file(),"Keine reguläre Vorbereitungsdatei");
            if let Some(file)=plan.files.iter().find(|f|rel==format!("files/{}",f.path)) {
                ensure!(meta.len()==file.size,"Vorbereitete Dateigröße verändert");let mut data=Vec::new();fs::File::open(path)?.take(MAX_FILE as u64+1).read_to_end(&mut data)?;
                ensure!(data.len() as u64==file.size && crate::sha256(&data)==file.sha256,"Vorbereitete Daten verändert");
            }
        }
    }}
    ensure!(expected.is_empty(),"Vorbereitete Datei fehlt");Ok(())
}
fn write_new(path:&Path,bytes:&[u8])->Result<()> {
    crate::regular_path(path)?;fs::create_dir_all(path.parent().context("Ziel fehlt")?)?;
    let mut file=fs::OpenOptions::new().write(true).create_new(true).open(path)?;file.write_all(bytes)?;file.sync_all()?;Ok(())
}
/// Exclusive new directory + completion manifest LAST. Interruption may leave an
/// incomplete quarantine; repeated requests refuse to repair/overwrite it. Never active.
pub fn prepare(root:&Path,index:&[u8],payloads:&[Payload],pin:&str,confirmed:bool)->Result<Prepared> {
    ensure!(confirmed,"Isolierte Override-Vorbereitung ausdrücklich bestätigen");crate::checksum(pin)?;
    let plan=preview(root,index,payloads)?;ensure!(plan.source_sha256==pin,"Override-Inhalt seit Vorschau verändert; erneut prüfen");
    let base=directory(root);crate::regular_path(&base)?;fs::create_dir_all(&base)?;
    let target=base.join(pin);crate::regular_path(&target)?;
    if target.try_exists()? {verify(&target,&plan)?;return Ok(Prepared {directory:target.display().to_string(),preview:plan});}
    ensure!(fs::read_dir(&base)?.take(LIMIT+1).count()<LIMIT,"Maximal 16 Vorbereitungen; isolierten Ordner manuell prüfen");
    fs::create_dir(&target)?;
    for file in &plan.files {
        let payload=payloads.iter().find(|p|p.name==file.source).context("Overridequelle fehlt")?;
        write_new(&target.join("files").join(&file.path),&payload.bytes)?;
    }
    write_new(&target.join("preparation.json"),&serde_json::to_vec(&plan)?)?;verify(&target,&plan)?;
    Ok(Prepared {directory:target.display().to_string(),preview:plan})
}

#[cfg(test)]
mod tests {
    use super::*;
    fn root()->tempfile::TempDir {tempfile::tempdir_in(std::env::temp_dir().canonicalize().unwrap()).unwrap()}
    fn data()->(Vec<u8>,Vec<Payload>) {
        let index=br#"{"formatVersion":1,"game":"minecraft","versionId":"v1","name":"Safe test","dependencies":{"minecraft":"26.2","fabric-loader":"0.19.3"},"files":[]}"#.to_vec();
        let data=vec![Payload{name:"modrinth.index.json".into(),bytes:index.clone()},Payload{name:"overrides/config/test.json".into(),bytes:b"common".to_vec()},Payload{name:"client-overrides/config/test.json".into(),bytes:b"client".to_vec()},Payload{name:"server-overrides/config/server.json".into(),bytes:b"server".to_vec()}];(index,data)
    }
    #[test] fn preview_binds_all_payloads_orders_client_precedence_and_never_writes() {
        let root=root();let (index,mut data)=data();let plan=preview(root.path(),&index,&data).unwrap();
        assert_eq!(plan.files.len(),1);assert_eq!(plan.client_replacements,1);assert_eq!(plan.server_files,1);assert_eq!(plan.files[0].sha256,crate::sha256(b"client"));
        assert!(!directory(root.path()).exists());data.reverse();assert_eq!(preview(root.path(),&index,&data).unwrap(),plan);
        data.iter_mut().find(|p|p.name.starts_with("overrides/")).unwrap().bytes=b"changed".to_vec();assert_ne!(preview(root.path(),&index,&data).unwrap().source_sha256,plan.source_sha256);
    }
    #[test] fn prepare_is_offline_immutable_idempotent_and_never_touches_active_files() {
        let root=root();let (index,data)=data();let plan=preview(root.path(),&index,&data).unwrap();
        let active=serde_json::to_vec(&crate::modpacks::Modpack::default()).unwrap();
        fs::write(root.path().join("active-modpack.json"),&active).unwrap();
        assert!(prepare(root.path(),&index,&data,&plan.source_sha256,false).is_err());assert!(prepare(root.path(),&index,&data,&"0".repeat(64),true).is_err());
        let result=prepare(root.path(),&index,&data,&plan.source_sha256,true).unwrap();let target=Path::new(&result.directory);
        assert_eq!(fs::read(target.join("files/config/test.json")).unwrap(),b"client");assert!(!target.join("files/config/server.json").exists());
        assert!(prepare(root.path(),&index,&data,&plan.source_sha256,true).is_ok());
        assert!(!root.path().join("instances").exists());assert_eq!(fs::read(root.path().join("active-modpack.json")).unwrap(),active);
    }
    #[test] fn changed_or_extra_or_incomplete_preparations_are_never_overwritten() {
        for issue in ["changed","extra","missing"] {
            let root=root();let (index,data)=data();let p=preview(root.path(),&index,&data).unwrap();let result=prepare(root.path(),&index,&data,&p.source_sha256,true).unwrap();let dir=Path::new(&result.directory);
            match issue {"changed"=>fs::write(dir.join("files/config/test.json"),b"foreign").unwrap(),"extra"=>fs::write(dir.join("extra"),b"foreign").unwrap(),_=>fs::remove_file(dir.join("preparation.json")).unwrap()};
            assert!(prepare(root.path(),&index,&data,&p.source_sha256,true).is_err());
        }
    }
    #[test] fn traversal_reserved_aliases_scripts_mods_worlds_and_file_directory_collisions_fail_closed() {
        for bad in ["overrides/config/../bad.json","overrides/config/CON.json","overrides/config/bad.json.","overrides/config/script.js","overrides/mods/Hidden.jar","overrides/saves/world/level.dat","overrides/config/a:b.json","overrides/config/a\\b.json"] {
            let root=root();let (index,mut data)=data();data.push(Payload{name:bad.into(),bytes:vec![1]});assert!(preview(root.path(),&index,&data).is_err(),"{bad}");
        }
        for bad in ["overrides/config/TEST.json","client-overrides/config/TEST.json","overrides/config/test.json/child.json"] {
            let root=root();let (index,mut data)=data();data.push(Payload{name:bad.into(),bytes:vec![1]});assert!(preview(root.path(),&index,&data).is_err(),"{bad}");
        }
    }
    #[test] fn duplicate_index_mismatched_index_and_payload_bounds_fail() {
        let root=root();let (index,mut data)=data();data.push(Payload{name:"modrinth.index.json".into(),bytes:index.clone()});assert!(preview(root.path(),&index,&data).is_err());
        data.pop();data[0].bytes=b"{}".to_vec();assert!(preview(root.path(),&index,&data).is_err());data[0].bytes=index.clone();data[1].bytes=vec![0;MAX_FILE+1];assert!(preview(root.path(),&index,&data).is_err());
    }
    #[test] fn preparation_cap_and_symlinks_fail_without_touching_foreign_files() {
        let root=root();let (index,data)=data();let p=preview(root.path(),&index,&data).unwrap();let base=directory(root.path());fs::create_dir_all(&base).unwrap();
        for i in 0..LIMIT {fs::create_dir(base.join(format!("foreign-{i}"))).unwrap();}
        assert!(prepare(root.path(),&index,&data,&p.source_sha256,true).is_err());
    }
    #[cfg(unix)] #[test] fn symlink_quarantine_and_payloads_are_rejected() {
        let root=root();let (index,data)=data();let p=preview(root.path(),&index,&data).unwrap();let result=prepare(root.path(),&index,&data,&p.source_sha256,true).unwrap();let path=Path::new(&result.directory).join("files/config/test.json");
        fs::remove_file(&path).unwrap();std::os::unix::fs::symlink("/etc/hosts",&path).unwrap();assert!(prepare(root.path(),&index,&data,&p.source_sha256,true).is_err());
    }
}
