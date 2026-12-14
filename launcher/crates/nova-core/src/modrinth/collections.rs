//! Offline snapshots of explicit API metadata pins. Not trusted API responses,
//! licenses, resolved dependencies, download consent or active mod selections.
use super::selection::{self, Choice};
use anyhow::{ensure, Context, Result};
use serde::{Deserialize, Serialize};
use std::{fs, io::{Read, Write}, path::{Path, PathBuf}};
const MAX_BYTES:u64=16*1024;
const LIMIT:usize=64;
#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
#[serde(deny_unknown_fields)]
pub struct Saved {pub schema:u32,pub name:String,pub selections:Vec<Choice>}
#[derive(Serialize)]
pub struct Entry {pub id:String,pub name:Option<String>,pub count:Option<usize>,pub issue:Option<String>}
fn folder(root:&Path)->PathBuf {root.join("modrinth-collections")}
fn path(root:&Path,id:&str)->Result<PathBuf> {crate::checksum(id)?;Ok(folder(root).join(format!("{id}.json")))}
fn canonical(mut saved:Saved)->Result<Saved> {
    ensure!(saved.schema==1,"Unbekanntes Sammlungsschema");
    ensure!(!saved.name.trim().is_empty() && saved.name.len()<=64 && !saved.name.chars().any(char::is_control),"Sammlungsname: 1 bis 64 Bytes ohne Steuerzeichen");
    selection::choices(&saved.selections)?;
    saved.selections.sort_by(|a,b|a.project_id.cmp(&b.project_id));Ok(saved)
}
fn ids(root:&Path)->Result<Vec<String>> {
    let dir=folder(root);crate::regular_path(&dir)?;if !dir.try_exists()? {return Ok(vec![]);}
    let mut ids=vec![];
    for (count,entry) in fs::read_dir(dir)?.take(129).enumerate() {
        ensure!(count<128,"Zu viele Dateieinträge im Sammlungsordner; manuell prüfen");
        let name=entry?.file_name();let Some(name)=name.to_str() else {continue;};
        if let Some(id)=name.strip_suffix(".json").filter(|id|crate::checksum(id).is_ok()) {
            ensure!(ids.len()<LIMIT,"Mehr als 64 gespeicherte Sammlungen; manuell prüfen");ids.push(id.to_owned());
        }
    }
    ids.sort();Ok(ids)
}
pub fn read(root:&Path,id:&str)->Result<Saved> {
    let path=path(root,id)?;crate::regular_path(&path)?;let meta=fs::symlink_metadata(&path)?;
    ensure!(meta.is_file() && meta.len()<=MAX_BYTES,"Keine reguläre/zu große Sammlung");
    let mut bytes=vec![];fs::File::open(path)?.take(MAX_BYTES+1).read_to_end(&mut bytes)?;
    ensure!(bytes.len() as u64<=MAX_BYTES,"Sammlung während Prüfung gewachsen");
    let saved=canonical(serde_json::from_slice(&bytes)?)?;
    ensure!(crate::sha256(&serde_json::to_vec(&saved)?)==id,"Sammlung verändert; Inhaltspin stimmt nicht");Ok(saved)
}
pub fn list(root:&Path)->Result<Vec<Entry>> {
    Ok(ids(root)?.into_iter().map(|id|match read(root,&id) {
        Ok(saved)=>Entry{id,name:Some(saved.name),count:Some(saved.selections.len()),issue:None},
        Err(_)=>Entry{id,name:None,count:None,issue:Some("Sammlung beschädigt, verändert oder nicht sicher lesbar".into())},
    }).collect())
}
pub fn save(root:&Path,name:String,selections:Vec<Choice>,confirmed:bool)->Result<String> {
    ensure!(confirmed,"Lokales Speichern ausdrücklich bestätigen");
    let saved=canonical(Saved{schema:1,name,selections})?;let bytes=serde_json::to_vec(&saved)?;
    ensure!(bytes.len() as u64<=MAX_BYTES,"Sammlung zu groß");
    let id=crate::sha256(&bytes);let target=path(root,&id)?;crate::regular_path(&target)?;
    if target.try_exists()? {ensure!(read(root,&id)?==saved,"Vorhandene Sammlung abweichend");return Ok(id);}
    ensure!(ids(root)?.len()<LIMIT,"Sammlungsbibliothek voll (64)");
    fs::create_dir_all(folder(root))?;let mut file=tempfile::NamedTempFile::new_in(folder(root))?;
    file.write_all(&bytes)?;file.flush()?;file.as_file().sync_all()?;
    file.persist_noclobber(target).map_err(|e|e.error).context("Sammlung konnte nicht exklusiv gespeichert werden")?;Ok(id)
}
/// Only the one regular metadata file; never follows links or edits live choices.
pub fn remove(root:&Path,id:&str,confirmed:bool)->Result<()> {
    ensure!(confirmed,"Sammlung entfernen ausdrücklich bestätigen");let path=path(root,id)?;crate::regular_path(&path)?;
    ensure!(fs::symlink_metadata(&path)?.is_file(),"Keine reguläre Sammlungsdatei");fs::remove_file(path)?;Ok(())
}
#[cfg(test)]
mod tests {
    use super::*;
    fn root()->tempfile::TempDir {tempfile::tempdir_in(std::env::temp_dir().canonicalize().unwrap()).unwrap()}
    fn choice(p:&str)->Choice {Choice{project_id:p.into(),version_id:"Version1".into(),source_sha256:"a".repeat(64)}}
    #[test] fn canonical_immutable_pins_survive_restart_without_network_or_active_changes() {
        let r=root();let a=choice("ProjectA");let b=choice("ProjectB");
        let id=save(r.path(),"Meine Auswahl".into(),vec![b.clone(),a.clone()],true).unwrap();
        assert_eq!(save(r.path(),"Meine Auswahl".into(),vec![a.clone(),b.clone()],true).unwrap(),id);
        assert_eq!(read(r.path(),&id).unwrap().selections,vec![a,b]);assert_eq!(list(r.path()).unwrap().len(),1);
        assert!(!r.path().join("active-modpack.json").exists());assert!(!r.path().join("custom-mods").exists());assert!(!r.path().join("modrinth-packs").exists());
    }
    #[test] fn names_pins_duplicates_protected_projects_and_consent_fail_before_writes() {
        let r=root();for name in [""," ","bad\nname",&"x".repeat(65)] {assert!(save(r.path(),name.into(),vec![choice("ProjectA")],true).is_err());}
        for choices in [vec![],vec![choice("P7dR8mSH")],vec![choice("ProjectA"),choice("ProjectA")],vec![choice("../bad")]] {assert!(save(r.path(),"Name".into(),choices,true).is_err());}
        assert!(save(r.path(),"Name".into(),vec![choice("ProjectA")],false).is_err());assert!(!folder(r.path()).exists());
    }
    #[test] fn damaged_entries_remain_visible_never_overwritten_and_can_be_explicitly_removed() {
        let r=root();let id=save(r.path(),"Name".into(),vec![choice("ProjectA")],true).unwrap();
        fs::write(path(r.path(),&id).unwrap(),b"broken").unwrap();assert!(list(r.path()).unwrap()[0].issue.is_some());
        assert!(save(r.path(),"Name".into(),vec![choice("ProjectA")],true).is_err());assert!(read(r.path(),&id).is_err());assert!(remove(r.path(),&id,false).is_err());
        assert_eq!(fs::read(path(r.path(),&id).unwrap()).unwrap(),b"broken");remove(r.path(),&id,true).unwrap();assert!(list(r.path()).unwrap().is_empty());
    }
    #[test] fn strict_schema_identity_bounds_and_capacity() {
        let r=root();let id=save(r.path(),"Name".into(),vec![choice("ProjectA")],true).unwrap();let file=path(r.path(),&id).unwrap();
        let mut value:serde_json::Value=serde_json::from_slice(&fs::read(&file).unwrap()).unwrap();value["consent"]=true.into();fs::write(&file,serde_json::to_vec(&value).unwrap()).unwrap();assert!(read(r.path(),&id).is_err());
        fs::write(&file,vec![b' ';MAX_BYTES as usize+1]).unwrap();assert!(read(r.path(),&id).is_err());
        for n in 1..64 {fs::write(folder(r.path()).join(format!("{n:064x}.json")),b"broken").unwrap();}
        assert_eq!(list(r.path()).unwrap().len(),64);assert!(save(r.path(),"New".into(),vec![choice("ProjectA")],true).is_err());assert!(read(r.path(),"../escape").is_err());
    }
    #[cfg(unix)] #[test] fn links_are_not_read_overwritten_or_removed() {
        let r=root();let out=root();fs::write(out.path().join("keep"),b"keep").unwrap();fs::create_dir(folder(r.path())).unwrap();
        let id="0".repeat(64);std::os::unix::fs::symlink(out.path().join("keep"),path(r.path(),&id).unwrap()).unwrap();
        assert!(read(r.path(),&id).is_err());assert!(remove(r.path(),&id,true).is_err());assert!(list(r.path()).unwrap()[0].issue.is_some());assert_eq!(fs::read(out.path().join("keep")).unwrap(),b"keep");
    }
}
