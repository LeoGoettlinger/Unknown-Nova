//! Unknown Nova distribution and transactional managed installation.
//! GPL-3.0-only. Minecraft execution is provided by the retained LiquidLauncher core.
mod github_catalog;
pub mod targets;
use targets::Target;
pub mod modrinth;
pub mod profiles;
pub mod modpacks;
pub mod injection;
pub mod launch_failure;
pub mod local_files;
use anyhow::{ensure, Context, Result};
use serde::{Deserialize, Serialize};
use sha2::{Digest, Sha256};
use std::{collections::HashSet, fs::{self, File, OpenOptions}, io::Write, path::{Path, PathBuf}, time::Duration};

pub const REPOSITORY: &str = "LeoGoettlinger/Unknown-Nova";
pub const CATALOG: &str = "https://api.github.com/repos/LeoGoettlinger/Unknown-Nova/releases?per_page=100";
pub const MANIFEST_NAME: &str = "unknown-nova-release.json";
const MAX_MANIFEST: usize = 1024 * 1024;
const NAMES: [&str; 4] = ["unknown-nova.jar", "fabric-api.jar", "fabric-profile.json", "minecraft-profile.json"];

#[derive(Clone, Debug, Serialize, Deserialize)]
#[serde(deny_unknown_fields)]
pub struct Artifact { pub name: String, pub sha256: String, pub size: u64, pub url: String }
#[derive(Clone, Debug, Serialize, Deserialize)]
#[serde(deny_unknown_fields)]
pub struct Manifest {
    pub schema: u32, pub version: String, pub sequence: u64,
    pub minecraft: String, pub fabric_loader: String, pub java_major: u32,
    pub files: Vec<Artifact>,
    pub java_packages: Vec<JavaPackage>,
}
#[derive(Clone, Debug, Serialize, Deserialize)]
#[serde(deny_unknown_fields)]
pub struct JavaPackage {
    pub vendor: String, pub os: String, pub arch: String, pub archive: String,
    pub major: u32, pub version: String, pub url: String, pub sha256: String,
}
#[derive(Clone, Debug, Serialize, Deserialize)]
#[serde(deny_unknown_fields)]
pub struct Installed { pub manifest_sha256: String, pub manifest: Manifest }
impl Manifest {
    pub fn validate(&self) -> Result<()> {
        ensure!(self.schema == 2 && self.fabric_loader == Target::parse(&self.minecraft)?.loader() && self.java_major == 25, "Nur neue unabhängige Nova-Distribution (Schema 2) erlaubt; alte Clientbasis wird nicht gestartet/installiert");
        ensure!(!self.version.is_empty() && self.version.len() <= 64 && self.version.bytes().all(|b| b.is_ascii_alphanumeric() || b".-+".contains(&b)) && self.version.as_bytes()[0].is_ascii_digit(), "Invalid release version");
        ensure!(self.sequence > 0 && self.files.len() == NAMES.len(), "Invalid sequence/file count");
        let mut names = HashSet::new();
        for file in &self.files {
            ensure!(NAMES.contains(&file.name.as_str()) && names.insert(&file.name), "Unknown/duplicate managed file");
            checksum(&file.sha256)?;
            let limit = if file.name.ends_with(".json") { 4 * 1024 * 1024 } else { 128 * 1024 * 1024 };
            ensure!(file.size > 0 && file.size <= limit, "Invalid managed file size");
            let expected = format!("https://github.com/{REPOSITORY}/releases/download/client-v{}/{}", self.version, file.name);
            ensure!(file.url == expected, "Managed files must belong to this repository/release");
        }
        ensure!(!self.java_packages.is_empty() && self.java_packages.len() <= 12, "Missing/oversized Java catalog");
        let mut platforms = HashSet::new();
        for java in &self.java_packages {
            checksum(&java.sha256)?;
            ensure!(java.vendor == "temurin" && java.major == 25 && java.version.starts_with("25") && java.version.len() < 64, "Invalid Java package");
            ensure!(["windows", "linux", "osx"].contains(&java.os.as_str()) && ["x64", "aarch64"].contains(&java.arch.as_str()), "Unsupported Java platform");
            ensure!(java.archive == if java.os == "windows" { "zip" } else { "tar.gz" }, "Invalid Java archive type");
            ensure!(platforms.insert((&java.os, &java.arch)), "Duplicate Java platform");
            let url = reqwest::Url::parse(&java.url)?;
            ensure!(url.scheme() == "https" && url.host_str() == Some("github.com") && url.path().starts_with("/adoptium/temurin25-binaries/releases/download/") && url.query().is_none() && url.fragment().is_none() && url.username().is_empty() && url.password().is_none(), "Java must come from the pinned Temurin repository");
        }
        Ok(())
    }
    pub fn target(&self)->Result<Target>{self.validate()?;Target::parse(&self.minecraft)}
    pub fn digest(&self) -> Result<String> { Ok(sha256(&serde_json::to_vec(self)?)) }
}
pub fn sha256(bytes: &[u8]) -> String { base16ct::lower::encode_string(&Sha256::digest(bytes)) }
fn checksum(text: &str) -> Result<()> {
    ensure!(text.len() == 64 && text.bytes().all(|b| b.is_ascii_digit() || (b'a'..=b'f').contains(&b)), "Invalid SHA-256"); Ok(())
}
pub fn http() -> Result<reqwest::Client> {
    Ok(reqwest::Client::builder().user_agent("UnknownNovaLauncher/0.1.0").https_only(true).connect_timeout(Duration::from_secs(15)).timeout(Duration::from_secs(300)).redirect(reqwest::redirect::Policy::limited(5)).build()?)
}
async fn bounded(client: &reqwest::Client, url: &str, max: usize) -> Result<Vec<u8>> {
    let mut response = client.get(url).send().await?.error_for_status()?;
    ensure!(response.content_length().unwrap_or(0) <= max as u64, "Download exceeds limit");
    let mut bytes = Vec::new();
    while let Some(chunk) = response.chunk().await? {
        ensure!(bytes.len() + chunk.len() <= max, "Download exceeds limit"); bytes.extend_from_slice(&chunk);
    }
    Ok(bytes)
}
#[derive(Deserialize)]
struct Release { tag_name: String, draft: bool, prerelease: bool, assets: Vec<ReleaseAsset> }
#[derive(Deserialize)]
struct ReleaseAsset { name: String, browser_download_url: String, digest: Option<String>, size: u64 }
/// The highest sequence among published stable client releases in the bounded GitHub catalog.
pub async fn latest(client: &reqwest::Client) -> Result<Manifest> {
    latest_in_channel(client, false).await
}
/// Preview inclusion is explicit; stable launchers never silently opt into previews.
pub async fn latest_in_channel(client: &reqwest::Client, include_previews: bool) -> Result<Manifest> {
    latest_for_target(client, include_previews, Target::Mc26_2).await
}
/// Debug-only CI job authorization; never used by the shipped launcher.
#[cfg(debug_assertions)]
pub async fn latest_in_channel_for_ci(client: &reqwest::Client, include_previews: bool, authorization: &reqwest::header::HeaderValue) -> Result<Manifest> {
    latest_for_target_for_ci(client, include_previews, Target::Mc26_2, authorization).await
}
pub async fn latest_for_target(client:&reqwest::Client,include_previews:bool,target:Target)->Result<Manifest>{
    manifest_from_catalog(client,include_previews,target,github_catalog::fetch().await?).await
}
#[cfg(debug_assertions)]
pub async fn latest_for_target_for_ci(client:&reqwest::Client,include_previews:bool,target:Target,authorization:&reqwest::header::HeaderValue)->Result<Manifest>{
    manifest_from_catalog(client,include_previews,target,github_catalog::fetch_for_ci(authorization).await?).await
}
async fn manifest_from_catalog(client: &reqwest::Client, include_previews: bool, target:Target, releases: Vec<Release>) -> Result<Manifest> {
    let mut latest: Option<Manifest> = None;
    for release in releases.into_iter().filter(|r| eligible_release(r, include_previews)) {
        if let Some(asset) = release.assets.iter().find(|a| a.name == MANIFEST_NAME) {
            ensure!(asset.size > 0 && asset.size <= MAX_MANIFEST as u64, "Invalid release manifest size");
            let url = format!("https://github.com/{REPOSITORY}/releases/download/{}/{MANIFEST_NAME}", release.tag_name);
            ensure!(asset.browser_download_url == url, "Unexpected manifest origin");
            let expected = asset.digest.as_deref().and_then(|s| s.strip_prefix("sha256:")).context("GitHub release asset has no SHA-256 digest")?;
            checksum(expected)?;
            let bytes = bounded(client, &url, MAX_MANIFEST).await?;
            ensure!(bytes.len() as u64 == asset.size && sha256(&bytes) == expected, "Release manifest integrity check failed");
            let manifest: Manifest = serde_json::from_slice(&bytes)?;
            // A verified historical descriptor is never installable, but must not
            // mask a later independent release merely by sharing this catalog.
            if manifest.schema == 1 { continue; }
            manifest.validate()?;
            ensure!(release.tag_name == format!("client-v{}", manifest.version), "Release tag mismatch");
            if manifest.target()? != target { continue; }
            if let Some(old)=&latest {ensure!(old.sequence!=manifest.sequence || old.digest()?==manifest.digest()?,"Conflicting release sequence for selected target");}
            if latest.as_ref().is_none_or(|old| manifest.sequence > old.sequence) { latest = Some(manifest); }
        }
    }
    latest.context(if include_previews { "No published Unknown Nova client release in the preview channel. CI artifacts are not releases." } else { "No published stable Unknown Nova client release. CI artifacts are not releases." })
}
fn eligible_release(release: &Release, include_previews: bool) -> bool {
    !release.draft && (!release.prerelease || include_previews) && release.tag_name.starts_with("client-v")
}
#[cfg(test)]
mod channel_tests {
    use super::*;
    #[test]
    fn stable_never_takes_preview_and_no_channel_takes_drafts_or_launcher_releases() {
        for (tag, draft, prerelease, stable, preview) in [
            ("client-v0.1.0", false, false, true, true),
            ("client-v0.1.0-preview.1", false, true, false, true),
            ("client-v0.1.0", true, false, false, false),
            ("client-v0.1.0-preview.1", true, true, false, false),
            ("launcher-v0.1.0", false, false, false, false),
        ] {
            let release = Release { tag_name: tag.into(), draft, prerelease, assets: vec![] };
            assert_eq!(eligible_release(&release, false), stable);
            assert_eq!(eligible_release(&release, true), preview);
        }
    }
}
/// Reject symlinks on existing path components. Not an adversarial filesystem sandbox.
pub fn regular_path(path: &Path) -> Result<()> {
    for component in path.ancestors() {
        match fs::symlink_metadata(component) {
            Ok(meta) => ensure!(!meta.file_type().is_symlink(), "Symlink paths are not managed"),
            Err(e) if e.kind() == std::io::ErrorKind::NotFound => {},
            Err(e) => return Err(e.into()),
        }
    }
    Ok(())
}
pub fn acquire(root: &Path) -> Result<File> {
    regular_path(root)?; fs::create_dir_all(root)?;
    let path = root.join("operation.lock"); regular_path(&path)?;
    let file = OpenOptions::new().create(true).truncate(false).read(true).write(true).open(path)?;
    file.try_lock().context("Another launcher operation or game is using this instance")?;
    Ok(file)
}
fn atomic_json(path: &Path, value: &impl Serialize) -> Result<()> {
    regular_path(path)?;
    let mut temporary = tempfile::NamedTempFile::new_in(path.parent().context("No parent")?)?;
    serde_json::to_writer(&mut temporary, value)?; temporary.flush()?; temporary.as_file().sync_all()?;
    temporary.persist(path).map_err(|e| e.error)?; Ok(())
}
pub fn read_installed(root: &Path) -> Result<Option<Installed>> {
    let path = root.join("installed.json"); regular_path(&path)?;
    if !path.try_exists()? { return Ok(None); }
    let bytes = local_files::read_regular_limited(&path, MAX_MANIFEST as u64).context("Installationszeiger nicht lesbar")?;
    let installed: Installed = serde_json::from_slice(&bytes)?;
    installed.manifest.validate()?; checksum(&installed.manifest_sha256)?;
    ensure!(installed.manifest.digest()? == installed.manifest_sha256, "Installed pointer hash mismatch");
    Ok(Some(installed))
}
pub fn release_dir(root: &Path, installed: &Installed) -> Result<PathBuf> {
    checksum(&installed.manifest_sha256)?; Ok(root.join("releases").join(&installed.manifest_sha256))
}
pub fn verify(root: &Path, installed: &Installed) -> Result<()> {
    installed.manifest.validate()?;
    ensure!(installed.manifest.digest()? == installed.manifest_sha256, "Manifest hash mismatch");
    let dir = release_dir(root, installed)?;
    for file in &installed.manifest.files {
        let path = dir.join(&file.name); regular_path(&path)?;
        ensure!(fs::metadata(&path)?.is_file() && fs::metadata(&path)?.len() == file.size, "Missing/changed managed file {}", file.name);
        ensure!(sha256(&fs::read(&path)?) == file.sha256, "Corrupted managed file {}", file.name);
    }
    Ok(())
}
/// Caller must retain `acquire(root)` through installation/launch. No foreign mods are removed.
pub async fn install(root: &Path, manifest: Manifest, client: &reqwest::Client, log: impl Fn(&str)) -> Result<Installed> {
    let log = &log;
    install_from(root, manifest, |artifact| {
        let client = client.clone(); let artifact = artifact.clone();
        async move { log(&format!("Download und Prüfung: {}", artifact.name)); bounded(&client, &artifact.url, artifact.size as usize).await }
    }).await
}
async fn install_from<F, Fut>(root: &Path, manifest: Manifest, fetch: F) -> Result<Installed>
where F: Fn(&Artifact) -> Fut, Fut: std::future::Future<Output = Result<Vec<u8>>> {
    manifest.validate()?;
    if let Some(old) = read_installed(root)? {
        ensure!(manifest.target()? == old.manifest.target()?, "Minecraft-Zielwechsel benötigt getrenntes Datenverzeichnis");
        ensure!(manifest.sequence >= old.manifest.sequence, "Refusing automatic downgrade");
        ensure!(manifest.sequence != old.manifest.sequence || manifest.digest()? == old.manifest_sha256, "Release sequence was reused with different content");
    }
    let installed = Installed { manifest_sha256: manifest.digest()?, manifest };
    let dir = release_dir(root, &installed)?; regular_path(&dir)?;
    if verify(root, &installed).is_err() {
        let parent = root.join("releases"); regular_path(&parent)?; fs::create_dir_all(&parent)?;
        let stage = tempfile::tempdir_in(&parent)?;
        for artifact in &installed.manifest.files {
            let bytes = fetch(artifact).await?;
            ensure!(bytes.len() as u64 == artifact.size && sha256(&bytes) == artifact.sha256, "Integrity check failed: {}", artifact.name);
            let path = stage.path().join(&artifact.name);
            let mut file = File::create(path)?; file.write_all(&bytes)?; file.sync_all()?;
        }
        if dir.try_exists()? {
            // Preserve the entire damaged managed release, including any unexpected user files.
            regular_path(&dir)?;
            ensure!(fs::metadata(&dir)?.is_dir(), "Managed release path is not a directory");
            let recovery = root.join("recovery"); regular_path(&recovery)?; fs::create_dir_all(&recovery)?;
            let backup = tempfile::tempdir_in(&recovery)?.keep().join("release");
            fs::rename(&dir, &backup)?;
            if let Err(error) = fs::rename(stage.path(), &dir) {
                fs::rename(&backup, &dir).context("Repair failed; original retained in recovery but could not be restored")?;
                return Err(error.into());
            }
        } else {
            fs::rename(stage.path(), &dir)?;
        }
    }
    verify(root, &installed)?;
    atomic_json(&root.join("installed.json"), &installed)?;
    Ok(installed)
}

/// Debug-only real-artifact installer probe, never a shipped IPC/import path.
/// Caller owns an isolated root and holds acquire(root), just like the production caller.
#[cfg(debug_assertions)]
pub async fn install_ci_bundle(root:&Path,bundle:&Path)->Result<Installed>{
    let bytes=local_files::read_regular_limited(&bundle.join(MANIFEST_NAME),MAX_MANIFEST as u64)?;
    let manifest:Manifest=serde_json::from_slice(&bytes)?;
    install_from(root,manifest,|artifact|std::future::ready(local_files::read_regular_limited(&bundle.join(&artifact.name),artifact.size))).await
}

#[cfg(test)]
mod tests {
    use super::*;
    fn manifest() -> Manifest {
        Manifest { schema: 2, version: "0.1.0".into(), sequence: 1, minecraft: "26.2".into(), fabric_loader: "0.19.3".into(), java_major: 25,
            files: NAMES.iter().map(|n| Artifact { name: n.to_string(), size: 1, sha256: sha256(b"a"), url: format!("https://github.com/{REPOSITORY}/releases/download/client-v0.1.0/{n}") }).collect(),
            java_packages: vec![JavaPackage { vendor: "temurin".into(), os: "linux".into(), arch: "x64".into(), archive: "tar.gz".into(), major: 25, version: "25.0.1+8".into(), url: "https://github.com/adoptium/temurin25-binaries/releases/download/jdk-25.0.1%2B8/jre.tar.gz".into(), sha256: sha256(b"jre") }] }
    }
    #[test] fn legacy_client_distribution_is_not_accepted_after_foundation_reset() {
        let mut old = manifest(); old.schema = 1;
        assert!(old.validate().is_err());
        let root = tempfile::tempdir_in(std::env::temp_dir().canonicalize().unwrap()).unwrap();
        let installed = Installed { manifest_sha256: old.digest().unwrap(), manifest: old };
        atomic_json(&root.path().join("installed.json"), &installed).unwrap();
        let before = fs::read(root.path().join("installed.json")).unwrap();
        assert!(read_installed(root.path()).is_err());
        assert_eq!(fs::read(root.path().join("installed.json")).unwrap(), before);
    }
    #[test] fn target_origin_and_traversal() {
        let valid = manifest(); valid.validate().unwrap();
        for name in ["../x.jar", "C:\\x.jar", "/x.jar", "unknown.jar"] { let mut m = valid.clone(); m.files[0].name = name.into(); assert!(m.validate().is_err()); }
        for url in ["http://github.com/x", "https://evil.test/x", "https://github.com/Other/Repo/a"] { let mut m = valid.clone(); m.files[0].url = url.into(); assert!(m.validate().is_err()); }
        let mut m = valid.clone(); m.files[1] = m.files[0].clone(); assert!(m.validate().is_err());
        let mut m = valid.clone(); m.minecraft = "26.3".into(); assert!(m.validate().is_err());
        let mut m = valid.clone(); m.java_packages[0].url = "https://github.com.evil.test/adoptium/temurin25-binaries/releases/download/a".into(); assert!(m.validate().is_err());
    }
    #[test] fn exact_target_loader_pairs_only(){
        for target in [Target::Mc26_2,Target::Mc26_3]{
            let mut m=manifest();m.minecraft=target.minecraft().into();m.fabric_loader=target.loader().into();
            assert_eq!(m.target().unwrap(),target);
            m.fabric_loader="0.1.0".into();assert!(m.validate().is_err());
        }
    }
    #[tokio::test] async fn target_switch_rejected_before_fetch_and_existing_world_retained(){
        let root=tempfile::tempdir_in(std::env::temp_dir().canonicalize().unwrap()).unwrap();let first=install_from(root.path(),manifest(),|_|async{Ok(b"a".to_vec())}).await.unwrap();
        let pointer=fs::read(root.path().join("installed.json")).unwrap();let mut other=manifest();other.minecraft="26.3".into();other.fabric_loader="0.20.1".into();other.sequence=2;
        assert!(install_from(root.path(),other.clone(),|_|async{panic!("No cross-target download")}).await.is_err());
        assert_eq!(fs::read(root.path().join("installed.json")).unwrap(),pointer);verify(root.path(),&first).unwrap();
        let isolated=Target::Mc26_3.workspace(root.path());fs::create_dir_all(&isolated).unwrap();
        let installed=install_from(&isolated,other,|_|async{Ok(b"a".to_vec())}).await.unwrap();verify(&isolated,&installed).unwrap();
        assert_eq!(fs::read(root.path().join("installed.json")).unwrap(),pointer);
    }
    #[test] fn lock_and_integrity_and_pointer() {
        let root = tempfile::tempdir_in(std::env::temp_dir().canonicalize().unwrap()).unwrap(); let _lock = acquire(root.path()).unwrap(); assert!(acquire(root.path()).is_err());
        assert!(read_installed(root.path()).unwrap().is_none());
        let m = manifest(); let installed = Installed { manifest_sha256: m.digest().unwrap(), manifest: m };
        let dir = release_dir(root.path(), &installed).unwrap(); fs::create_dir_all(&dir).unwrap();
        for name in NAMES { fs::write(dir.join(name), b"a").unwrap(); }
        verify(root.path(), &installed).unwrap(); atomic_json(&root.path().join("installed.json"), &installed).unwrap();
        assert_eq!(read_installed(root.path()).unwrap().unwrap().manifest_sha256, installed.manifest_sha256);
        fs::write(dir.join(NAMES[0]), b"b").unwrap(); assert!(verify(root.path(), &installed).is_err());
        fs::write(root.path().join("installed.json"), b"{}").unwrap(); assert!(read_installed(root.path()).is_err());
    }
    #[tokio::test] async fn staged_failure_and_success_never_touch_foreign_data() {
        let root = tempfile::tempdir_in(std::env::temp_dir().canonicalize().unwrap()).unwrap(); let _lock = acquire(root.path()).unwrap();
        let foreign = root.path().join("instances/default/mods/foreign.jar"); fs::create_dir_all(foreign.parent().unwrap()).unwrap(); fs::write(&foreign, b"foreign").unwrap();
        let failed = install_from(root.path(), manifest(), |_| async { Ok(b"wrong".to_vec()) }).await;
        assert!(failed.is_err()); assert!(read_installed(root.path()).unwrap().is_none());
        assert_eq!(fs::read(&foreign).unwrap(), b"foreign");
        let first = install_from(root.path(), manifest(), |_| async { Ok(b"a".to_vec()) }).await.unwrap();
        verify(root.path(), &first).unwrap();
        let pointer = fs::read(root.path().join("installed.json")).unwrap();
        let mut next = manifest(); next.sequence = 2;
        assert!(install_from(root.path(), next.clone(), |_| async { anyhow::bail!("simulated interruption") }).await.is_err());
        assert_eq!(fs::read(root.path().join("installed.json")).unwrap(), pointer);
        verify(root.path(), &first).unwrap();
        let second = install_from(root.path(), next, |_| async { Ok(b"a".to_vec()) }).await.unwrap();
        assert_eq!(second.manifest.sequence, 2);
        assert!(install_from(root.path(), manifest(), |_| async { Ok(b"a".to_vec()) }).await.is_err());
        assert_eq!(fs::read(&foreign).unwrap(), b"foreign");
        let mut conflict = second.manifest.clone(); conflict.files[0].sha256 = sha256(b"b");
        assert!(install_from(root.path(), conflict, |_| async { Ok(b"b".to_vec()) }).await.is_err());
    }
    #[tokio::test] async fn repair_preserves_corruption_and_unknown_files_until_verified() {
        let root = tempfile::tempdir_in(std::env::temp_dir().canonicalize().unwrap()).unwrap();
        let _lock = acquire(root.path()).unwrap();
        let installed = install_from(root.path(), manifest(), |_| async { Ok(b"a".to_vec()) }).await.unwrap();
        let dir = release_dir(root.path(), &installed).unwrap();
        fs::write(dir.join("unknown-nova.jar"), b"corrupt").unwrap();
        fs::write(dir.join("user-notes.txt"), b"retain me").unwrap();
        assert!(install_from(root.path(), manifest(), |_| async { anyhow::bail!("offline") }).await.is_err());
        assert_eq!(fs::read(dir.join("unknown-nova.jar")).unwrap(), b"corrupt");
        let repaired = install_from(root.path(), manifest(), |_| async { Ok(b"a".to_vec()) }).await.unwrap();
        verify(root.path(), &repaired).unwrap();
        let backup = fs::read_dir(root.path().join("recovery")).unwrap().next().unwrap().unwrap().path().join("release");
        assert_eq!(fs::read(backup.join("unknown-nova.jar")).unwrap(), b"corrupt");
        assert_eq!(fs::read(backup.join("user-notes.txt")).unwrap(), b"retain me");
        assert_eq!(read_installed(root.path()).unwrap().unwrap().manifest_sha256, installed.manifest_sha256);
    }
    #[cfg(unix)] #[test] fn symlinks_rejected() {
        let root = tempfile::tempdir_in(std::env::temp_dir().canonicalize().unwrap()).unwrap(); let foreign = tempfile::tempdir_in(std::env::temp_dir().canonicalize().unwrap()).unwrap();
        std::os::unix::fs::symlink(foreign.path(), root.path().join("linked")).unwrap();
        assert!(acquire(&root.path().join("linked")).is_err());
        assert!(foreign.path().read_dir().unwrap().next().is_none());
    }
    #[test] fn installed_pointer_reads_are_bounded_and_fail_closed_without_repair() {
        let root = tempfile::tempdir_in(std::env::temp_dir().canonicalize().unwrap()).unwrap();
        let path = root.path().join("installed.json");
        let manifest = manifest(); let installed = Installed { manifest_sha256: manifest.digest().unwrap(), manifest };
        let mut bytes = serde_json::to_vec(&installed).unwrap(); bytes.resize(MAX_MANIFEST, b' ');
        fs::write(&path, &bytes).unwrap();
        assert_eq!(read_installed(root.path()).unwrap().unwrap().manifest_sha256, installed.manifest_sha256);
        assert_eq!(fs::read(&path).unwrap(), bytes);
        bytes.push(b' '); fs::write(&path, &bytes).unwrap(); assert!(read_installed(root.path()).is_err());
        assert_eq!(fs::read(&path).unwrap(), bytes);
        fs::write(&path, b"{").unwrap(); assert!(read_installed(root.path()).is_err()); assert_eq!(fs::read(&path).unwrap(), b"{");
        fs::remove_file(&path).unwrap(); fs::create_dir(&path).unwrap(); assert!(read_installed(root.path()).is_err()); assert!(path.is_dir());
    }
    #[cfg(unix)] #[test] fn startup_pointer_and_profile_fifos_do_not_block_or_become_defaults() {
        use std::{sync::mpsc, time::Duration};
        let root = tempfile::tempdir_in(std::env::temp_dir().canonicalize().unwrap()).unwrap();
        let pointer = root.path().join("installed.json"); let profile = root.path().join("profile-selection.json");
        assert!(std::process::Command::new("mkfifo").arg(&pointer).arg(&profile).status().unwrap().success());
        let (send, receive) = mpsc::channel();
        std::thread::spawn(move || { let result = read_installed(root.path()).is_err() && profiles::read(root.path()).is_err(); let _ = send.send(result); });
        assert!(receive.recv_timeout(Duration::from_secs(2)).expect("Startup FIFO must not block"));
    }
    #[test] fn strict_schema_and_checksum() {
        assert!(serde_json::from_str::<Manifest>("{\"schema\":99}").is_err());
        assert_eq!(sha256(b"abc"), "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
        assert!(checksum(&"A".repeat(64)).is_err());
    }
}
