//! Bounded, content-addressed local modpack snapshots. No JAR copying or download.
use super::{Modpack, MAX_PACK};
use anyhow::{ensure, Context, Result};
use serde::Serialize;
use std::{fs, io::{Read, Write}, path::{Path, PathBuf}};

const LIMIT: usize = 64;
#[derive(Debug, Serialize)]
pub struct Entry {
    pub id: String,
    pub name: Option<String>,
    pub mod_count: Option<usize>,
    pub active: bool,
    pub error: Option<String>,
}
fn directory(root: &Path) -> PathBuf { root.join("modpacks") }
fn path(root: &Path, id: &str) -> Result<PathBuf> {
    crate::checksum(id)?;
    Ok(directory(root).join(format!("{id}.json")))
}
pub fn identity(pack: &Modpack) -> Result<String> {
    super::validate(pack)?;
    Ok(crate::sha256(&serde_json::to_vec(pack)?))
}
/// Caller holds the root operation lock. The ID identifies parsed manifest content,
/// so harmless JSON whitespace does not change identity; field validation still applies.
pub fn read(root: &Path, id: &str) -> Result<Modpack> {
    let path = path(root, id)?; crate::regular_path(&path)?;
    ensure!(fs::symlink_metadata(&path)?.file_type().is_file(), "Bibliothekseintrag ist keine normale Datei");
    let mut bytes = Vec::new();
    fs::File::open(path)?.take(MAX_PACK + 1).read_to_end(&mut bytes)?;
    let pack = super::parse(std::str::from_utf8(&bytes)?)?;
    ensure!(identity(&pack)? == id, "Inhalt des Bibliothekseintrags verändert");
    Ok(pack)
}
fn ids(root: &Path) -> Result<Vec<String>> {
    let directory = directory(root); crate::regular_path(&directory)?;
    if !directory.try_exists()? { return Ok(vec![]); }
    let mut result = vec![];
    for entry in fs::read_dir(directory)? {
        let name = entry?.file_name().to_string_lossy().into_owned();
        let Some(id) = name.strip_suffix(".json") else { continue; };
        if crate::checksum(id).is_err() { continue; }
        ensure!(result.len() < LIMIT, "Mehr als 64 Modpack-Einträge; Bibliotheksordner manuell prüfen");
        result.push(id.to_owned());
    }
    result.sort(); Ok(result)
}
pub fn list(root: &Path, active: &Modpack) -> Result<Vec<Entry>> {
    let active = identity(active)?;
    Ok(ids(root)?.into_iter().map(|id| {
        match read(root, &id) {
            Ok(pack) => Entry { active: id == active, id, name: Some(pack.name), mod_count: Some(pack.mods.len()), error: None },
            // One damaged manifest must not hide other snapshots. Do not return its
            // content or filesystem error details to the UI as a pretend valid pack.
            Err(_) => Entry { id, name: None, mod_count: None, active: false, error: Some("Eintrag beschädigt, verändert oder kein reguläres Nova-Modpack".into()) },
        }
    }).collect())
}
/// Stores only the known selection, even if a referenced JAR was subsequently removed.
/// Activation is separate and must revalidate every referenced file and Fabric metadata.
pub fn save(root: &Path, pack: &Modpack) -> Result<String> {
    let id = identity(pack)?;
    let target = path(root, &id)?; crate::regular_path(&target)?;
    if target.try_exists()? {
        ensure!(read(root, &id)? == *pack, "Vorhandener Bibliothekseintrag stimmt nicht überein");
        return Ok(id);
    }
    ensure!(ids(root)?.len() < LIMIT, "Bibliothek voll (64 Einträge); zuerst eine gespeicherte Auswahl entfernen");
    let directory = directory(root); fs::create_dir_all(&directory)?;
    let bytes = serde_json::to_vec(pack)?;
    ensure!(bytes.len() as u64 <= MAX_PACK, "Modpackmanifest zu groß");
    let mut temporary = tempfile::NamedTempFile::new_in(directory)?;
    temporary.write_all(&bytes)?; temporary.flush()?; temporary.as_file().sync_all()?;
    // Unlike the active pointer, snapshots are immutable and never overwritten.
    temporary.persist_noclobber(target).map_err(|e| e.error).context("Bibliothekseintrag konnte nicht exklusiv gespeichert werden")?;
    Ok(id)
}
/// Explicit removal affects this one metadata file only. Even removing the active
/// snapshot does not change active-modpack.json, JARs, settings or saved worlds.
pub fn remove(root: &Path, id: &str) -> Result<()> {
    let target = path(root, id)?; crate::regular_path(&target)?;
    ensure!(fs::symlink_metadata(&target)?.file_type().is_file(), "Kein regulärer Bibliothekseintrag");
    fs::remove_file(target)?; Ok(())
}

#[cfg(test)]
mod tests {
    use super::*;
    fn root() -> tempfile::TempDir { tempfile::tempdir_in(std::env::temp_dir().canonicalize().unwrap()).unwrap() }
    #[test]
    fn immutable_named_selections_survive_restart_without_affecting_active_pack() {
        let root = root(); let active = Modpack::default();
        let first = save(root.path(), &active).unwrap();
        let second = save(root.path(), &Modpack { name: "Andere Auswahl".into(), ..active.clone() }).unwrap();
        assert_ne!(first, second);
        assert_eq!(save(root.path(), &active).unwrap(), first);
        assert_eq!(list(root.path(), &active).unwrap().len(), 2);
        assert!(list(root.path(), &active).unwrap().iter().find(|p| p.id == first).unwrap().active);
        assert_eq!(read(root.path(), &second).unwrap().name, "Andere Auswahl");
        assert!(!root.path().join("active-modpack.json").exists());
    }
    #[test]
    fn modified_snapshot_never_overwrites_or_activates_and_other_entries_remain_visible() {
        let root = root(); let pack = Modpack::default(); let id = save(root.path(), &pack).unwrap();
        let second = save(root.path(), &Modpack { name: "Zweiter".into(), ..pack.clone() }).unwrap();
        let modified = br#"{"schema":1,"name":"external edit","minecraft":"26.2","loader":"fabric","mods":[]}"#;
        fs::write(path(root.path(), &id).unwrap(), modified).unwrap();
        assert!(read(root.path(), &id).is_err()); assert!(save(root.path(), &pack).is_err());
        let rows = list(root.path(), &pack).unwrap();
        assert!(rows.iter().find(|p| p.id == id).unwrap().error.is_some());
        assert!(rows.iter().find(|p| p.id == second).unwrap().error.is_none());
        assert_eq!(fs::read(path(root.path(), &id).unwrap()).unwrap(), modified);
    }
    #[test]
    fn removal_only_deletes_confirmed_metadata_never_active_selection_or_user_files() {
        let root = root(); let pack = Modpack::default();
        super::super::apply(root.path(), &pack).unwrap();
        let before = fs::read(root.path().join("active-modpack.json")).unwrap();
        let id = save(root.path(), &pack).unwrap();
        fs::write(directory(root.path()).join("notes.json"), b"foreign").unwrap();
        fs::write(root.path().join("world-sentinel"), b"keep").unwrap();
        for invalid in ["../active-modpack", "../world-sentinel", "abc", "/tmp/test", &"A".repeat(64)] {
            assert!(remove(root.path(), invalid).is_err()); assert!(read(root.path(), invalid).is_err());
        }
        remove(root.path(), &id).unwrap(); assert!(list(root.path(), &pack).unwrap().is_empty());
        assert_eq!(fs::read(root.path().join("active-modpack.json")).unwrap(), before);
        assert_eq!(fs::read(directory(root.path()).join("notes.json")).unwrap(), b"foreign");
        assert_eq!(fs::read(root.path().join("world-sentinel")).unwrap(), b"keep");
    }
    #[test]
    fn missing_jar_does_not_destroy_saved_manifest_and_activation_still_fails() {
        let root = root(); let pack = Modpack { mods: vec![super::super::ModFile { file: "Absent.jar".into(), sha256: "a".repeat(64), size: 10 }], ..Modpack::default() };
        let id = save(root.path(), &pack).unwrap();
        assert_eq!(read(root.path(), &id).unwrap(), pack);
        assert!(super::super::apply(root.path(), &read(root.path(), &id).unwrap()).is_err());
        assert!(!root.path().join("active-modpack.json").exists());
    }
    #[test]
    fn capacity_and_bounded_reads_never_replace_previous_snapshots() {
        let root = root();
        for i in 0..LIMIT { save(root.path(), &Modpack { name: format!("Pack {i}"), ..Modpack::default() }).unwrap(); }
        assert!(save(root.path(), &Modpack::default()).is_err());
        let existing = Modpack { name: "Pack 0".into(), ..Modpack::default() };
        let id = save(root.path(), &existing).unwrap();
        assert_eq!(list(root.path(), &existing).unwrap().len(), LIMIT);
        fs::write(path(root.path(), &id).unwrap(), vec![b' '; MAX_PACK as usize + 1]).unwrap();
        assert!(read(root.path(), &id).is_err());
    }
    #[cfg(unix)]
    #[test]
    fn symlinks_and_fifos_are_rejected_without_following_or_waiting() {
        use std::os::unix::fs::symlink;
        let root = root(); let id = save(root.path(), &Modpack::default()).unwrap();
        let target = path(root.path(), &id).unwrap();
        let original = root.path().join("original"); fs::rename(&target, &original).unwrap();
        symlink(&original, &target).unwrap();
        assert!(read(root.path(), &id).is_err()); assert!(remove(root.path(), &id).is_err());
        fs::remove_file(&target).unwrap();
        assert!(std::process::Command::new("mkfifo").arg(&target).status().unwrap().success());
        let base = root.path().to_owned();
        let (send, receive) = std::sync::mpsc::channel();
        std::thread::spawn(move || { let _ = send.send(read(&base, &id).is_err()); });
        assert!(receive.recv_timeout(std::time::Duration::from_secs(2)).expect("No blocking FIFO open"));
        assert!(original.is_file());
    }
}
