//! Offline Modrinth index adapter with separate explicitly consented CDN transfers.
//! JAR-only adoption stays separate from isolated, explicitly chosen ZIP data seeds.
pub mod download;
pub mod overrides;
pub mod data;
use super::{ModFile, Modpack};
use anyhow::{ensure, Context, Result};
use serde::{Deserialize, Serialize};
use sha2::{Digest, Sha512};
use std::{collections::{HashMap, HashSet}, fs, io::Read, path::Path};

pub const MAX_INDEX: usize = 512 * 1024;
#[derive(Debug, Deserialize)]
#[serde(rename_all = "camelCase")]
struct Index {
    format_version: u32, game: String, version_id: String, name: String,
    dependencies: HashMap<String, String>, files: Vec<File>,
}
#[derive(Debug, Deserialize)]
#[serde(rename_all = "camelCase")]
struct File {
    path: String, hashes: HashMap<String, String>, file_size: u64,
    downloads: Vec<String>, env: Option<Environment>,
}
#[derive(Debug, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "lowercase")]
enum Support { Required, Optional, Unsupported }
#[derive(Debug, Deserialize)]
struct Environment { client: Support, server: Support }
#[derive(Debug, Serialize)]
pub struct Row {
    pub file: String, pub required: bool, pub artifact: Option<ModFile>, pub issue: Option<String>,
    pub downloadable: bool, pub download_size: u64, pub download_origin: Option<String>,
}
#[derive(Debug, Serialize)]
pub struct Preview {
    pub name: String, pub version: String, pub files: Vec<Row>, pub data_files: Vec<Row>, pub server_only: usize,
    pub blocked: bool, pub warnings: Vec<String>, pub has_overrides: bool, pub source_sha256: String,
}
fn text(value: &str, max: usize) -> bool {
    !value.trim().is_empty() && value.len() <= max && !value.chars().any(char::is_control)
}
fn safe_path(value: &str) -> Result<()> {
    ensure!(text(value, 240) && !value.contains(['\\', ':']) && !value.starts_with('/')
        && value.split('/').all(|part| !part.is_empty() && part != "." && part != ".."), "Ungültiger Pfad im Modrinth-Index");
    Ok(())
}
/// Requires caller's instance lock. Does not write any selection or file.
pub fn preview(root: &Path, bytes: &[u8], archive_names: &[String]) -> Result<Preview> {
    ensure!(bytes.len() <= MAX_INDEX, "Modrinth-Index zu groß");
    let index: Index = serde_json::from_slice(bytes).context("Ungültiger Modrinth-Index")?;
    ensure!(index.format_version == 1 && index.game == "minecraft", "Nur Modrinth-Format 1 / Minecraft unterstützt");
    ensure!(text(&index.name, 64) && text(&index.version_id, 64), "Ungültiger Modpackname/Versionsbezeichner");
    ensure!(index.dependencies.len() == 2
        && index.dependencies.get("minecraft").map(String::as_str) == Some("26.2")
        && index.dependencies.get("fabric-loader").map(String::as_str) == Some("0.19.3"),
        "Modpack benötigt exakt Minecraft 26.2 / Fabric Loader 0.19.3; keine weiteren Loader unterstützt");
    ensure!(index.files.len() <= super::MAX_MODS, "Zu viele Modpackdateien (maximal 128)");
    let mut names = HashSet::new();
    let mut files = vec![]; let mut data_files = vec![]; let mut data_total=0u64; let mut data_hashes=HashMap::new(); let mut server_only = 0;
    for file in index.files {
        safe_path(&file.path)?;
        ensure!(names.insert(file.path.to_ascii_lowercase()), "Doppelter/mehrdeutiger Modpackpfad");
        ensure!(file.file_size > 0 && file.file_size <= super::MAX_FILE, "Ungültige Modpackdateigröße");
        let hash = file.hashes.get("sha512").context("SHA-512 im Modrinth-Index erforderlich")?;
        ensure!(hash.len() == 128 && hash.bytes().all(|b| b.is_ascii_digit() || (b'a'..=b'f').contains(&b)), "Ungültiger SHA-512");
        ensure!(!file.downloads.is_empty() && file.downloads.len() <= 8, "Ungültige Downloadliste");
        for value in &file.downloads {
            ensure!(value.len() <= 2048 && !value.chars().any(char::is_control), "Ungültige Downloadadresse");
            let url = reqwest::Url::parse(value)?;
            ensure!(url.scheme() == "https" && url.host_str().is_some() && url.username().is_empty()
                && url.password().is_none() && url.fragment().is_none(), "Nur HTTPS-Downloadmetadaten ohne Zugangsdaten erlaubt");
        }
        // Environment is interpreted even though server-side files are never installed.
        let required = match file.env {
            Some(Environment { client: Support::Unsupported, server: _server }) => { server_only += 1; continue; },
            Some(Environment { client: Support::Optional, server: _server }) => false,
            _ => true,
        };
        if !file.path.starts_with("mods/") {
            data_total+=file.file_size;ensure!(data_total<=512*1024*1024,"ZIP-Indexdaten überschreiten 512 MiB");
            if let Some(size)=data_hashes.insert(hash.clone(),file.file_size) {ensure!(size==file.file_size,"Widersprüchliche ZIP-Größen für denselben Hash");}
            data_files.push(data::row(root, &file.path, hash, file.file_size, &file.downloads, required)?);
            continue;
        }
        let name = file.path.strip_prefix("mods/").context("Nur JARs direkt unter mods/ unterstützt; keine Konfigurationen/Ressourcen übernehmen")?;
        super::filename(name)?;
        let path = super::directory(root).join(name);
        let checked = (|| -> Result<ModFile> {
            let artifact = super::inspect(&path, name)?;
            ensure!(artifact.size == file.file_size, "Dateigröße stimmt nicht überein");
            // Streaming and bounded, including growth after the initial size check.
            let mut input = fs::File::open(&path)?;
            let mut digest = Sha512::new(); let mut count = 0u64; let mut buffer = [0u8; 65536];
            loop {
                let n = input.read(&mut buffer)?; if n == 0 { break; }
                count += n as u64; ensure!(count <= super::MAX_FILE, "Moddatei während Prüfung gewachsen");
                digest.update(&buffer[..n]);
            }
            ensure!(count == file.file_size && base16ct::lower::encode_string(&digest.finalize()) == *hash, "SHA-512 stimmt nicht überein");
            Ok(artifact)
        })();
        let (artifact, issue) = match checked {
            Ok(artifact) => (Some(artifact), None),
            Err(_) => (None, Some("JAR fehlt, ist nicht regulär oder Größe/SHA-512 stimmen nicht überein".into())),
        };
        let approved = file.downloads.iter().any(|url| download::approved_url(url).is_ok());
        let absent = download::target_available(root, name).is_ok();
        files.push(Row { file: name.into(), required, artifact, issue,
            downloadable: approved && absent, download_size: file.file_size,
            download_origin: approved.then(|| "https://cdn.modrinth.com".into()),
        });
    }
    for name in archive_names {
        safe_path(name.strip_suffix('/').unwrap_or(name))?;
        ensure!(name == "modrinth.index.json" || ["overrides/", "client-overrides/", "server-overrides/"].iter().any(|prefix| name.starts_with(prefix)),
            "Nicht unterstützter Archiveintrag; keine teilweise Modpackübernahme");
    }
    let overrides = archive_names.iter().any(|name| {
        !name.ends_with('/') && (name.starts_with("overrides/") || name.starts_with("client-overrides/"))
    });
    let mut warnings = vec!["Vorschau ist offline. Downloads nur separat nach Zustimmung; keine Extraktion und keine vollständige Modpackinstallation.".into()];
    if overrides { warnings.push("Archiv enthält Client-/gemeinsame Overrides. Übernahme gesperrt, damit Konfigurationen oder eingebettete Mods nicht still fehlen.".into()); }
    if !data_files.is_empty() { warnings.push("Index enthält Ressourcen-/Shader-ZIPs: nur vollständig geprüfte isolierte Instanz, keine JAR-only-Übernahme.".into()); }
    let blocked = overrides || !data_files.is_empty() || files.iter().any(|row| row.required && row.artifact.is_none());
    // Reuse the canonical target/name validation without committing a selection.
    super::validate(&Modpack { name: index.name.clone(), ..Modpack::default() })?;
    let mut source = sha2::Sha256::new();
    source.update((bytes.len() as u64).to_le_bytes()); source.update(bytes); source.update(serde_json::to_vec(archive_names)?);
    Ok(Preview { name: index.name, version: index.version_id, files, data_files, server_only, blocked, warnings,
        has_overrides: overrides, source_sha256: base16ct::lower::encode_string(&source.finalize()) })
}

#[cfg(test)]
mod tests {
    use super::*;
    use serde_json::{json, Value};
    fn root() -> tempfile::TempDir { tempfile::tempdir_in(std::env::temp_dir().canonicalize().unwrap()).unwrap() }
    fn index() -> Value { json!({"formatVersion":1,"game":"minecraft","versionId":"v1","name":"Lokales Pack","dependencies":{"minecraft":"26.2","fabric-loader":"0.19.3"},"files":[{"path":"mods/Extra.jar","hashes":{"sha512":base16ct::lower::encode_string(&Sha512::digest(b"fixture"))},"fileSize":7,"downloads":["https://cdn.modrinth.com/example.jar"]}]}) }
    fn run(root: &Path, index: &Value) -> Result<Preview> { preview(root, &serde_json::to_vec(index)?, &[]) }
    fn jar(root: &Path) { fs::create_dir_all(super::super::directory(root)).unwrap(); fs::write(super::super::directory(root).join("Extra.jar"), b"fixture").unwrap(); }
    #[test]
    fn local_match_translates_sha512_to_nova_sha256_without_writing_or_fetching() {
        let root = root(); jar(root.path());
        let value = run(root.path(), &index()).unwrap();
        assert!(!value.blocked); assert_eq!(value.files.len(), 1);
        assert_eq!(value.files[0].artifact.as_ref().unwrap().sha256, crate::sha256(b"fixture"));
        assert!(!root.path().join("active-modpack.json").exists());
        assert!(!root.path().join("modpacks").exists());
    }
    #[test]
    fn required_missing_modified_and_size_mismatch_are_blocked_not_silently_omitted() {
        let root = root(); assert!(run(root.path(), &index()).unwrap().blocked);
        jar(root.path()); let mut value = index(); value["files"][0]["hashes"]["sha512"] = json!("a".repeat(128));
        assert!(run(root.path(), &value).unwrap().blocked);
        value = index(); value["files"][0]["fileSize"] = json!(6);
        assert!(run(root.path(), &value).unwrap().blocked);
    }
    #[test]
    fn optional_and_server_only_files_have_explicit_environment_semantics() {
        let root = root(); let mut value = index();
        value["files"][0]["env"] = json!({"client":"optional","server":"required"});
        let result = run(root.path(), &value).unwrap(); assert!(!result.blocked); assert!(!result.files[0].required);
        value["files"][0]["env"]["client"] = json!("unsupported");
        let result = run(root.path(), &value).unwrap(); assert!(!result.blocked); assert_eq!(result.server_only, 1); assert!(result.files.is_empty());
        value["files"][0]["env"]["client"] = json!("guess"); assert!(run(root.path(), &value).is_err());
    }
    #[test]
    fn incompatible_targets_duplicate_paths_and_unsafe_metadata_are_rejected() {
        let root = root();
        for path in ["../Escape.jar", "mods/../Escape.jar", "/mods/A.jar", "mods\\A.jar", "mods/CON.jar", "mods/Sub/A.jar", "config/test.json"] {
            let mut value = index(); value["files"][0]["path"] = json!(path); assert!(run(root.path(), &value).is_err(), "{path}");
        }
        for (key, val) in [("minecraft", "26.3"), ("fabric-loader", "0.19.2"), ("neoforge", "1")] {
            let mut value = index(); value["dependencies"][key] = json!(val); assert!(run(root.path(), &value).is_err());
        }
        let mut value = index(); let mut duplicate = value["files"][0].clone(); duplicate["path"] = json!("mods/extra.jar"); value["files"].as_array_mut().unwrap().push(duplicate);
        assert!(run(root.path(), &value).is_err());
        for url in ["file:///secret", "http://example.org/x", "https://user:pass@example.org/a", "https://example.org/a#b"] {
            let mut value = index(); value["files"][0]["downloads"] = json!([url]); assert!(run(root.path(), &value).is_err());
        }
        let mut value = index(); value["files"][0]["hashes"]["sha512"] = json!("f".repeat(127)); assert!(run(root.path(), &value).is_err());
        assert!(preview(root.path(), &vec![b' '; MAX_INDEX + 1], &[]).is_err());
    }
    #[test]
    fn overrides_block_partial_adoption_but_no_entries_are_ever_extracted() {
        let root = root(); jar(root.path());
        for path in ["overrides/config/test.json", "client-overrides/mods/Hidden.jar"] {
            let result = preview(root.path(), &serde_json::to_vec(&index()).unwrap(), &[path.into()]).unwrap();
            assert!(result.blocked); assert_eq!(result.warnings.len(), 2);
            assert!(!root.path().join("config").exists());
        }
    }
    #[cfg(unix)]
    #[test]
    fn symlink_and_fifo_jars_are_not_opened() {
        let root = root(); jar(root.path()); let path = super::super::directory(root.path()).join("Extra.jar");
        let original = root.path().join("original"); fs::rename(&path, &original).unwrap();
        std::os::unix::fs::symlink(&original, &path).unwrap();
        assert!(run(root.path(), &index()).unwrap().blocked); fs::remove_file(&path).unwrap();
        assert!(std::process::Command::new("mkfifo").arg(&path).status().unwrap().success());
        let base = root.path().to_owned(); let (tx, rx) = std::sync::mpsc::channel();
        std::thread::spawn(move || { let _ = tx.send(run(&base, &index()).unwrap().blocked); });
        assert!(rx.recv_timeout(std::time::Duration::from_secs(2)).expect("FIFO must not block"));
    }
}
