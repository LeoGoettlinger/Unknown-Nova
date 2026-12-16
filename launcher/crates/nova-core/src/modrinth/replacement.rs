//! Explicit offline replacement of ONE active mod; no download/deletion or version ordering.
//! Receipts are only local hints. Caller must validate matching primary Fabric IDs
//! and the complete proposed selection's metadata while holding the root lease.
use super::updates;
use crate::modpacks::{self, ModFile, Modpack};
use anyhow::{ensure, Context, Result};
use serde::Serialize;
use std::path::Path;

#[derive(Debug, Serialize)]
pub struct Preview {
    pub source_sha256: String,
    pub project_id: String,
    pub old_version_id: String,
    pub new_version_id: String,
    pub old: ModFile,
    pub new: ModFile,
    pub before: Modpack,
    pub after: Modpack,
}
/// Caller holds instance lease. Rechecks BOTH receipt hashes and every active file.
/// This preview has no writes, network, API identity/compatibility or newer-version claim.
pub fn preview(root: &Path, old_file: &str, new_file: &str) -> Result<Preview> {
    ensure!(!old_file.eq_ignore_ascii_case(new_file), "Zwei verschiedene lokale Dateien wählen");
    let old = updates::selected(root, &[old_file.into()])?.pop().context("Alte Herkunft fehlt")?;
    let new = updates::selected(root, &[new_file.into()])?.pop().context("Neue Herkunft fehlt")?;
    ensure!(old.project_id == new.project_id && old.version_id != new.version_id,
        "Herkunft muss dasselbe Projekt mit zwei verschiedenen Versionen nennen");
    let before = modpacks::read(root)?;
    modpacks::checked_paths(root, &before)?;
    let index = before.mods.iter().position(|m| *m == old.artifact).context("Zu ersetzende Datei ist nicht exakt aktiv")?;
    ensure!(!before.mods.iter().any(|m| m.file.eq_ignore_ascii_case(new_file)), "Zieldatei bereits aktiv");
    let mut after = before.clone();
    after.mods[index] = new.artifact.clone();
    modpacks::checked_paths(root, &after)?;
    let source_sha256 = crate::sha256(&serde_json::to_vec(&(&old, &new, &before, &after))?);
    Ok(Preview {source_sha256, project_id: old.project_id, old_version_id: old.version_id,
        new_version_id: new.version_id, old: old.artifact, new: new.artifact, before, after})
}
/// Rebuild under the SAME lease used for metadata validation. Caller validates Fabric
/// identity and complete selection; pin rejects changes since the user's preview.
/// Snapshot failure blocks activation. A failed pointer write may leave only an unused
/// immutable snapshot, never overwritten/deleted JARs. No claim of filesystem sandboxing.
pub fn commit(root: &Path, old_file: &str, new_file: &str, pin: &str, confirmed: bool) -> Result<String> {
    ensure!(confirmed, "Versionswechsel ausdrücklich bestätigen");
    crate::checksum(pin)?;
    let current = preview(root, old_file, new_file)?;
    ensure!(current.source_sha256 == pin, "Versionswechsel-Vorschau verändert; erneut prüfen und bestätigen");
    let backup_id = modpacks::library::save(root, &current.before)?;
    modpacks::apply(root, &current.after)?;
    Ok(backup_id)
}
/// Primary ID equality, NOT provides-alias equality or receipt-project guessing.
/// Full metadata/alias/protected-ID checks remain mandatory on the proposed pack.
pub fn same_identity(old: &serde_json::Value, new: &serde_json::Value) -> Result<()> {
    for value in [old, new] { modpacks::validate_metadata(value, &mut Default::default())?; }
    ensure!(old["id"].as_str() == new["id"].as_str(), "Versionswechsel benötigt dieselbe primäre Fabric-Mod-ID");
    Ok(())
}

#[cfg(test)]
mod tests {
    use super::*;
    use sha2::{Digest, Sha512};
    use std::fs;
    fn setup() -> (tempfile::TempDir, Modpack) {
        let root = tempfile::tempdir_in(std::env::temp_dir().canonicalize().unwrap()).unwrap();
        fs::create_dir_all(modpacks::directory(root.path())).unwrap();
        let mut artifacts = vec![];
        for (file, version, bytes) in [("Old.jar", "Version1", &b"old"[..]), ("New.jar", "Version2", &b"new"[..]), ("Other.jar", "Version3", &b"other"[..])] {
            fs::write(modpacks::directory(root.path()).join(file), bytes).unwrap();
            let artifact = ModFile {file:file.into(), size:bytes.len() as u64, sha256:crate::sha256(bytes)};
            let receipt = updates::Receipt::from_download(artifact.clone(), &format!("https://cdn.modrinth.com/data/Proj1234/versions/{version}/{file}"), &base16ct::lower::encode_string(&Sha512::digest(bytes))).unwrap().unwrap();
            updates::record(root.path(), &receipt).unwrap(); artifacts.push(artifact);
        }
        let pack = Modpack {mods:vec![artifacts[2].clone(), artifacts[0].clone()], ..Default::default()};
        modpacks::apply(root.path(), &pack).unwrap(); (root, pack)
    }
    #[test] fn preview_is_read_only_replaces_one_slot_and_keeps_name_order_and_other_mods() {
        let (root, before) = setup(); let pointer=fs::read(root.path().join("active-modpack.json")).unwrap();
        let p=preview(root.path(),"Old.jar","New.jar").unwrap();
        assert_eq!(p.before,before); assert_eq!(p.after.name,before.name); assert_eq!(p.after.mods[0],before.mods[0]); assert_eq!(p.after.mods[1].file,"New.jar");
        assert_eq!(fs::read(root.path().join("active-modpack.json")).unwrap(),pointer);
        assert!(!root.path().join("modpacks").exists());
    }
    #[test] fn explicit_commit_snapshots_original_and_supports_deliberate_rollback_without_deleting_files() {
        let (root,before)=setup(); let p=preview(root.path(),"Old.jar","New.jar").unwrap();
        assert!(commit(root.path(),"Old.jar","New.jar",&p.source_sha256,false).is_err());
        assert!(commit(root.path(),"Old.jar","New.jar",&"0".repeat(64),true).is_err());
        assert_eq!(modpacks::read(root.path()).unwrap(),before);
        let backup=commit(root.path(),"Old.jar","New.jar",&p.source_sha256,true).unwrap();
        assert_eq!(modpacks::library::read(root.path(),&backup).unwrap(),before);assert_eq!(modpacks::read(root.path()).unwrap(),p.after);
        assert!(commit(root.path(),"Old.jar","New.jar",&p.source_sha256,true).is_err());
        let back=preview(root.path(),"New.jar","Old.jar").unwrap();commit(root.path(),"New.jar","Old.jar",&back.source_sha256,true).unwrap();
        assert_eq!(modpacks::read(root.path()).unwrap(),before);
        assert_eq!(fs::read_dir(modpacks::directory(root.path())).unwrap().count(),3);
    }
    #[test] fn changed_unrelated_selection_or_file_invalidates_previous_pin() {
        let (root,mut pack)=setup();let p=preview(root.path(),"Old.jar","New.jar").unwrap();
        pack.name="Bewusst anders".into();modpacks::apply(root.path(),&pack).unwrap();
        assert!(commit(root.path(),"Old.jar","New.jar",&p.source_sha256,true).is_err());
        fs::write(modpacks::directory(root.path()).join("Other.jar"),b"bad").unwrap();
        assert!(preview(root.path(),"Old.jar","New.jar").is_err());assert_eq!(modpacks::read(root.path()).unwrap(),pack);
    }
    #[test] fn missing_changed_inactive_same_or_already_active_files_fail_closed() {
        let (root,mut pack)=setup();
        for (a,b) in [("../Old.jar","New.jar"),("New.jar","Old.jar"),("Old.jar","Old.jar"),("Old.jar","Missing.jar")] {assert!(preview(root.path(),a,b).is_err());}
        let p=preview(root.path(),"Old.jar","New.jar").unwrap();pack.mods.push(p.new);modpacks::apply(root.path(),&pack).unwrap();assert!(preview(root.path(),"Old.jar","New.jar").is_err());
        fs::write(modpacks::directory(root.path()).join("New.jar"),b"bad").unwrap();assert!(preview(root.path(),"Old.jar","New.jar").is_err());
    }
    #[test] fn snapshot_corruption_prevents_activation() {
        let (root,before)=setup();let p=preview(root.path(),"Old.jar","New.jar").unwrap();
        let id=modpacks::library::save(root.path(),&before).unwrap();fs::write(root.path().join("modpacks").join(format!("{id}.json")),b"foreign").unwrap();
        assert!(commit(root.path(),"Old.jar","New.jar",&p.source_sha256,true).is_err());assert_eq!(modpacks::read(root.path()).unwrap(),before);
    }
    #[test] fn receipt_different_project_same_version_or_mutation_cannot_authorize_switch() {
        let (root,pack)=setup();let p=preview(root.path(),"Old.jar","New.jar").unwrap();
        let path=root.path().join("modrinth-receipts").join(format!("{}.json",crate::sha256(b"New.jar")));
        let original=fs::read(&path).unwrap();let mut receipt:serde_json::Value=serde_json::from_slice(&original).unwrap();
        for (key,value) in [("project_id","Else1234"),("version_id","Version1")] {
            let mut r=receipt.clone();r[key]=value.into();r["url"]=r["url"].as_str().unwrap().replace(if key=="project_id" {"Proj1234"}else{"Version2"},value).into();fs::write(&path,serde_json::to_vec(&r).unwrap()).unwrap();assert!(preview(root.path(),"Old.jar","New.jar").is_err());
        }
        receipt["url"]="https://cdn.modrinth.com/data/Proj1234/versions/Version2/alias.jar".into();fs::write(&path,serde_json::to_vec(&receipt).unwrap()).unwrap();
        assert!(commit(root.path(),"Old.jar","New.jar",&p.source_sha256,true).is_err());assert_eq!(modpacks::read(root.path()).unwrap(),pack);
    }
    #[test] fn same_primary_fabric_id_is_required_aliases_and_protected_ids_are_not_substitutes() {
        let old=serde_json::json!({"schemaVersion":1,"id":"example","version":"1"});
        let mut new=old.clone();new["version"]="2".into();same_identity(&old,&new).unwrap();
        new["id"]="other".into();new["provides"]=serde_json::json!(["example"]);assert!(same_identity(&old,&new).is_err());
        new=old.clone();new["id"]="fabric-api".into();assert!(same_identity(&old,&new).is_err());
    }
}
