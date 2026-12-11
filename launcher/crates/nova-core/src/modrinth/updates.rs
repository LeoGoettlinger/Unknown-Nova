//! Local download receipts + explicit stable-release-date update checks.
//! Receipts are untrusted hints: local bytes AND the original API file are rechecked.
use super::*;
use crate::modpacks::{self, ModFile};
use sha2::{Digest, Sha256, Sha512};
use std::{collections::HashSet, fs, io::{Read, Write}, path::{Path, PathBuf}};
const MAX_RECEIPTS: usize = 256;
#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
#[serde(deny_unknown_fields)]
pub struct Receipt {
    pub schema: u32, pub artifact: ModFile, pub project_id: String, pub version_id: String,
    pub url: String, pub sha512: String,
}
fn directory(root: &Path) -> PathBuf { root.join("modrinth-receipts") }
fn path(root: &Path, file: &str) -> Result<PathBuf> {
    modpacks::filename(file)?; Ok(directory(root).join(format!("{}.json", crate::sha256(file.as_bytes()))))
}
impl Receipt {
    fn validate(&self) -> Result<()> {
        ensure!(self.schema == 1, "Unbekanntes Herkunftsschema");
        modpacks::filename(&self.artifact.file)?; crate::checksum(&self.artifact.sha256)?;
        ensure!(self.artifact.size > 0 && self.artifact.size <= 128 * 1024 * 1024, "Ungültige Herkunftsgröße");
        id(&self.project_id)?; id(&self.version_id)?;
        let url = modpacks::mrpack::download::approved_url(&self.url)?;
        let parts: Vec<_> = url.path().split('/').collect();
        ensure!(parts[2] == self.project_id && parts[4] == self.version_id, "Herkunfts-ID und CDN-Pfad stimmen nicht überein");
        ensure!(self.sha512.len() == 128 && self.sha512.bytes().all(|b| b.is_ascii_digit() || (b'a'..=b'f').contains(&b)), "Ungültiger Herkunfts-SHA-512"); Ok(())
    }
    /// Called only after streaming size/hash verification; no filename guessing.
    pub(crate) fn from_download(artifact: ModFile, url: &str, sha512: &str) -> Result<Option<Self>> {
        let parsed = modpacks::mrpack::download::approved_url(url)?;
        let parts: Vec<_> = parsed.path().split('/').collect();
        // Older/foreign mrpack CDN paths can be download-approved but lack exact
        // Modrinth IDs. Do not invent provenance or narrow the old download policy.
        if id(parts[2]).is_err() || id(parts[4]).is_err() { return Ok(None); }
        let result = Self { schema: 1, artifact, project_id: parts[2].into(), version_id: parts[4].into(), url: parsed.to_string(), sha512: sha512.into() };
        result.validate()?; Ok(Some(result))
    }
}
fn read(root: &Path, file: &str) -> Result<Option<Receipt>> {
    let path = path(root, file)?; crate::regular_path(&path)?;
    if !path.try_exists()? { return Ok(None); }
    let meta = fs::symlink_metadata(&path)?;
    ensure!(meta.is_file() && meta.len() <= 16 * 1024, "Herkunftsdatei ist nicht regulär/begrenzt");
    let mut bytes = Vec::new(); fs::File::open(path)?.take(16 * 1024 + 1).read_to_end(&mut bytes)?;
    ensure!(bytes.len() <= 16 * 1024, "Herkunftsdatei gewachsen");
    let value: Receipt = serde_json::from_slice(&bytes)?; value.validate()?;
    ensure!(value.artifact.file == file, "Herkunftsdateiname verändert"); Ok(Some(value))
}
/// Caller holds root lease. Immutable receipt is prepared before no-clobber JAR
/// publish. An interrupted publish can leave an unused receipt, never an active mod.
pub(crate) fn record(root: &Path, receipt: &Receipt) -> Result<()> {
    receipt.validate()?;
    if let Some(old) = read(root, &receipt.artifact.file)? {
        ensure!(old == *receipt, "Bestehende Downloadherkunft verändert/abweichend; nicht überschrieben"); return Ok(());
    }
    let dir = directory(root); crate::regular_path(&dir)?; fs::create_dir_all(&dir)?;
    ensure!(fs::read_dir(&dir)?.take(MAX_RECEIPTS + 1).count() < MAX_RECEIPTS, "Maximal 256 Herkunftseinträge; Ordner modrinth-receipts manuell prüfen");
    let target = path(root, &receipt.artifact.file)?; crate::regular_path(&target)?;
    let mut temporary = tempfile::NamedTempFile::new_in(dir)?;
    serde_json::to_writer(&mut temporary, receipt)?; temporary.flush()?; temporary.as_file().sync_all()?;
    temporary.persist_noclobber(target).map_err(|e| e.error)?; Ok(())
}
#[derive(Serialize)]
pub struct Origin { pub project_id: String, pub version_id: String }
#[derive(Serialize)]
pub struct Local { pub artifact: ModFile, pub enabled: bool, pub source: Option<Origin>, pub issue: Option<String> }
/// Offline inventory only; a receipt is not yet a verified API identity.
pub fn local(root: &Path) -> Result<Vec<Local>> {
    modpacks::catalog(root)?.files.into_iter().map(|row| {
        let source = (|| -> Result<Receipt> {
            ensure!(row.present && !row.changed, "Lokale/aktive Datei fehlt oder wurde verändert");
            let receipt = read(root, &row.artifact.file)?.context("Keine aufgezeichnete Downloadherkunft; keine Zuordnung anhand von Dateinamen/Hash-Uploads")?;
            ensure!(receipt.artifact == row.artifact, "Datei weicht von Downloadherkunft ab"); Ok(receipt)
        })();
        let (source, issue) = match source {
            Ok(r) => (Some(Origin {project_id:r.project_id,version_id:r.version_id}), None),
            Err(e) => (None, Some(format!("{e:#}"))),
        };
        Ok(Local {artifact:row.artifact, enabled:row.enabled, source, issue})
    }).collect()
}
fn verify_local(root: &Path, receipt: &Receipt) -> Result<()> {
    receipt.validate()?;
    let jar = modpacks::directory(root).join(&receipt.artifact.file); crate::regular_path(&jar)?;
    let meta = fs::symlink_metadata(&jar)?;
    ensure!(meta.is_file() && meta.len() == receipt.artifact.size, "Lokale Datei fehlt/ist verändert");
    let mut input = fs::File::open(jar)?;
    let mut sha256 = Sha256::new(); let mut sha512 = Sha512::new(); let mut size = 0u64; let mut buffer = [0u8;65536];
    loop {
        let n=input.read(&mut buffer)?; if n==0 {break;} size+=n as u64;
        ensure!(size<=receipt.artifact.size,"Lokale Datei während Herkunftsprüfung gewachsen");
        sha256.update(&buffer[..n]); sha512.update(&buffer[..n]);
    }
    ensure!(size==receipt.artifact.size && base16ct::lower::encode_string(&sha256.finalize())==receipt.artifact.sha256
        && base16ct::lower::encode_string(&sha512.finalize())==receipt.sha512,"Lokale SHA-256/SHA-512 stimmen nicht mit Herkunft überein"); Ok(())
}
/// All disk verification precedes any network request. No local hash is uploaded.
pub fn selected(root: &Path, files: &[String]) -> Result<Vec<Receipt>> {
    ensure!(!files.is_empty() && files.len()<=16,"1 bis 16 lokale Dateien bewusst wählen");
    let active=modpacks::read(root)?; let mut names=HashSet::new(); let mut projects=HashSet::new(); let mut result=Vec::new();
    for file in files {
        ensure!(names.insert(file),"Datei doppelt gewählt");
        let r=read(root,file)?.context("Keine Downloadherkunft; keine automatische Hash-/Dateinamenszuordnung")?;
        verify_local(root,&r)?;
        if let Some(current)=active.mods.iter().find(|m| m.file==*file) {ensure!(*current==r.artifact,"Aktive Dateireferenz verändert");}
        ensure!(projects.insert(r.project_id.clone()),"Nur eine lokale Version je Projekt gleichzeitig prüfen"); result.push(r);
    } Ok(result)
}
#[derive(Serialize)]
pub struct Update {
    pub file: String, pub project_id: String, pub current_version_id: String, pub current_number: Option<String>,
    pub title: String, pub license: String, pub candidates: Vec<PinnedVersion>, pub omitted: usize, pub issue: Option<String>,
}
fn newer(current: &Version, available: Vec<PinnedVersion>) -> Result<Vec<PinnedVersion>> {
    let published=chrono::DateTime::parse_from_rfc3339(&current.published).context("Aktuelles Veröffentlichungsdatum ungültig")?;
    let mut candidates=Vec::new();
    for entry in available {
        let date=chrono::DateTime::parse_from_rfc3339(&entry.version.published).context("Angebotenes Veröffentlichungsdatum ungültig")?;
        if entry.version.id!=current.id && date>published {candidates.push(entry);}
    }
    candidates.sort_by(|a,b| chrono::DateTime::parse_from_rfc3339(&b.version.published).unwrap().cmp(&chrono::DateTime::parse_from_rfc3339(&a.version.published).unwrap()).then_with(||b.version.id.cmp(&a.version.id)));
    Ok(candidates)
}
fn current_matches(receipt: &Receipt, version: &Version) -> Result<()> {
    ensure!(version.project_id==receipt.project_id && version.id==receipt.version_id && version.url==receipt.url
        && version.size==receipt.artifact.size && version.sha512==receipt.sha512,"API bestätigt die lokal geprüfte Downloadherkunft nicht"); Ok(())
}
pub async fn check(receipts: Vec<Receipt>) -> Result<Vec<Update>> {
    tokio::time::timeout(Duration::from_secs(120), async {
        let mut results=Vec::new();
        for receipt in receipts {
            let mut row=Update {file:receipt.artifact.file.clone(),project_id:receipt.project_id.clone(),current_version_id:receipt.version_id.clone(),
                current_number:None,title:receipt.project_id.clone(),license:String::new(),candidates:Vec::new(),omitted:0,issue:None};
            let result=async {
                let mut old=version_choices(Some(&receipt.project_id),Some(&receipt.version_id)).await?;
                let current=old.versions.pop().context("Aktuelle API-Version fehlt")?.version; current_matches(&receipt,&current)?;
                row.current_number=Some(current.number.clone()); row.title=old.title; row.license=old.license;
                let available=versions(&receipt.project_id).await?;
                row.omitted=available.omitted; row.candidates=newer(&current,available.versions)?; Ok::<_,anyhow::Error>(())
            }.await;
            if let Err(e)=result {row.issue=Some(format!("{e:#}")); row.candidates.clear();}
            results.push(row);
        } Ok(results)
    }).await.context("Updateprüfung nach 120 Sekunden abgebrochen; keine Dateien/Auswahl verändert")?
}
#[cfg(test)]
mod tests {
    use super::*;
    fn root()->tempfile::TempDir {tempfile::tempdir_in(std::env::temp_dir().canonicalize().unwrap()).unwrap()}
    fn receipt()->Receipt {Receipt::from_download(ModFile{file:"Example.jar".into(),size:7,sha256:crate::sha256(b"fixture")},"https://cdn.modrinth.com/data/Proj1234/versions/Version1/mod.jar",&base16ct::lower::encode_string(&Sha512::digest(b"fixture"))).unwrap().unwrap()}
    fn jar(root:&Path) {let path=modpacks::directory(root);fs::create_dir_all(&path).unwrap();fs::write(path.join("Example.jar"),b"fixture").unwrap();}
    #[test] fn receipts_are_immutable_bounded_and_do_not_invent_files_or_active_selection() {
        let root=root();let r=receipt();record(root.path(),&r).unwrap();record(root.path(),&r).unwrap();
        assert!(local(root.path()).unwrap().is_empty());assert!(modpacks::read(root.path()).unwrap().mods.is_empty());
        jar(root.path());assert!(local(root.path()).unwrap()[0].source.is_some());assert!(selected(root.path(),&["Example.jar".into()]).is_ok());
        let mut wrong=r.clone();wrong.version_id="Version2".into();wrong.url=wrong.url.replace("Version1","Version2");assert!(record(root.path(),&wrong).is_err());assert_eq!(read(root.path(),"Example.jar").unwrap().unwrap(),r);
        fs::write(path(root.path(),"Example.jar").unwrap(),vec![b'x';16*1024+1]).unwrap();assert!(read(root.path(),"Example.jar").is_err());
    }
    #[test] fn modified_local_bytes_or_forged_source_hash_cannot_be_queried() {
        let root=root();jar(root.path());let r=receipt();record(root.path(),&r).unwrap();
        fs::write(modpacks::directory(root.path()).join("Example.jar"),b"changed").unwrap();assert!(selected(root.path(),&["Example.jar".into()]).is_err());
        jar(root.path());let mut forged=r.clone();forged.sha512="a".repeat(128);
        fs::write(path(root.path(),"Example.jar").unwrap(),serde_json::to_vec(&forged).unwrap()).unwrap();assert!(selected(root.path(),&["Example.jar".into()]).is_err());
        assert!(selected(root.path(),&["../foreign.jar".into()]).is_err());assert!(selected(root.path(),&[]).is_err());
    }
    #[test] fn no_receipt_means_unknown_not_a_guess_and_no_duplicate_projects() {
        let root=root();jar(root.path());assert!(local(root.path()).unwrap()[0].source.is_none());assert!(selected(root.path(),&["Example.jar".into()]).is_err());
        let r=receipt();record(root.path(),&r).unwrap();assert!(selected(root.path(),&["Example.jar".into(),"Example.jar".into()]).is_err());
        assert!(Receipt::from_download(r.artifact,"https://cdn.modrinth.com/data/short/versions/short/mod.jar",&r.sha512).unwrap().is_none());
    }
    #[test] fn receipt_schema_ids_and_inventory_cap_fail_closed() {
        let root=root();let r=receipt();
        let mut bad=r.clone();bad.schema=2;assert!(record(root.path(),&bad).is_err());
        bad=r.clone();bad.project_id="Else1234".into();assert!(record(root.path(),&bad).is_err());
        bad=r.clone();bad.url.push_str("?token=secret");assert!(record(root.path(),&bad).is_err());
        let dir=directory(root.path());fs::create_dir_all(&dir).unwrap();
        for i in 0..MAX_RECEIPTS {fs::write(dir.join(format!("foreign-{i}")),b"retain").unwrap();}
        assert!(record(root.path(),&r).is_err());assert!(!path(root.path(),"Example.jar").unwrap().exists());
    }
    #[test] fn duplicate_projects_oversized_selection_and_missing_local_file_fail_before_api() {
        let root=root();jar(root.path());let r=receipt();record(root.path(),&r).unwrap();
        assert!(selected(root.path(),&vec!["Example.jar".into();17]).is_err());
        let mut other=r.clone();other.artifact.file="Other.jar".into();record(root.path(),&other).unwrap();
        assert!(selected(root.path(),&["Other.jar".into()]).is_err());
        fs::write(modpacks::directory(root.path()).join("Other.jar"),b"fixture").unwrap();
        assert!(selected(root.path(),&["Example.jar".into(),"Other.jar".into()]).is_err());
    }
    fn version(id:&str,published:&str)->Version {let r=receipt();Version{project_id:r.project_id,id:id.into(),number:id.into(),published:published.into(),file:"mod.jar".into(),url:r.url,size:r.artifact.size,sha512:r.sha512,dependencies:vec![]}}
    #[test] fn api_identity_must_match_local_receipt_not_just_project_or_filename() {
        let r=receipt();let mut v=version("Version1","2026-01-01T00:00:00Z");current_matches(&r,&v).unwrap();v.sha512="b".repeat(128);assert!(current_matches(&r,&v).is_err());
    }
    #[test] fn updates_use_real_timestamps_not_semver_lexical_dates_or_same_version() {
        let current=version("Version1","2026-01-01T00:00:00Z");
        let entries=vec![version("Version2","2026-01-01T00:00:00.000001Z"),version("Version3","2026-01-01T01:00:00+01:00"),version("Version1","2027-01-01T00:00:00Z"),version("Version4","2025-01-01T00:00:00Z")];
        let updates=newer(&current,entries.into_iter().map(|v|v.pin().unwrap()).collect()).unwrap();assert_eq!(updates.len(),1);assert_eq!(updates[0].version.id,"Version2");
        assert!(newer(&version("Version1","invalid"),vec![]).is_err());
    }
    #[cfg(unix)] #[test] fn symlink_receipts_and_local_jars_are_rejected() {
        let root=root();let r=receipt();record(root.path(),&r).unwrap();jar(root.path());let target=modpacks::directory(root.path()).join("Example.jar");fs::remove_file(&target).unwrap();std::os::unix::fs::symlink("/dev/null",target).unwrap();assert!(selected(root.path(),&["Example.jar".into()]).is_err());
        let receipt_path=path(root.path(),"Example.jar").unwrap();fs::remove_file(&receipt_path).unwrap();std::os::unix::fs::symlink("/dev/null",receipt_path).unwrap();assert!(read(root.path(),"Example.jar").is_err());
    }
}
