//! Local modpack selections, adapting LiquidLauncher's custom_mods/modStates concept.
//! Original concept: LiquidLauncher, Copyright CCBlueX and contributors, GPL-3.0-or-later.
//! Nova implementation: GPL-3.0-only. No remote catalog, deletion, extraction or implicit enable.
pub mod library;
pub mod dependencies;
pub mod instances;
pub mod mrpack;
use anyhow::{ensure, Context, Result};
use serde::{Deserialize, Serialize};
use sha2::{Digest, Sha256};
use std::{collections::HashSet, fs, io::Read, path::{Path, PathBuf}};

const MAX_FILE: u64 = 128 * 1024 * 1024;
const MAX_PACK: u64 = 64 * 1024;
const MAX_MODS: usize = 128;

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
#[serde(deny_unknown_fields)]
pub struct ModFile { pub file: String, pub sha256: String, pub size: u64 }
#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
#[serde(deny_unknown_fields)]
pub struct Modpack {
    pub schema: u32, pub name: String, pub minecraft: String, pub loader: String,
    pub mods: Vec<ModFile>,
}
impl Default for Modpack {
    fn default() -> Self { Self { schema: 1, name: "Meine Nova-Mods".into(), minecraft: "26.2".into(), loader: "fabric".into(), mods: vec![] } }
}
#[derive(Debug, Serialize)]
pub struct Row { pub artifact: ModFile, pub enabled: bool, pub present: bool, pub changed: bool }
#[derive(Debug, Serialize)]
pub struct Catalog { pub pack: Modpack, pub directory: String, pub files: Vec<Row>, pub library: Vec<library::Entry> }

pub fn directory(root: &Path) -> PathBuf { root.join("custom-mods").join("26.2") }
fn preference(root: &Path) -> PathBuf { root.join("active-modpack.json") }
pub(crate) fn filename(name: &str) -> Result<()> {
    ensure!(name.len() > 4 && name.len() <= 160 && name.ends_with(".jar")
        && name.bytes().all(|b| b.is_ascii_alphanumeric() || b"-_.+".contains(&b))
        && !name.starts_with(['.', '-']) && !name.contains(".."), "Moddateiname: nur einfacher .jar-Name ohne Pfad/Trennzeichen");
    let stem = name.split('.').next().unwrap_or_default().to_ascii_uppercase();
    ensure!(!["CON", "PRN", "AUX", "NUL", "COM1", "COM2", "COM3", "COM4", "COM5", "COM6", "COM7", "COM8", "COM9", "LPT1", "LPT2", "LPT3", "LPT4", "LPT5", "LPT6", "LPT7", "LPT8", "LPT9"].contains(&stem.as_str()), "Reservierter Dateiname");
    Ok(())
}
fn validate(pack: &Modpack) -> Result<()> {
    ensure!(pack.schema == 1 && pack.minecraft == "26.2" && pack.loader == "fabric", "Nur Nova-Modpack-Schema 1 / Minecraft 26.2 / Fabric unterstützt");
    ensure!(!pack.name.trim().is_empty() && pack.name.len() <= 64 && !pack.name.chars().any(char::is_control), "Ungültiger Modpackname");
    ensure!(pack.mods.len() <= MAX_MODS, "Zu viele zusätzliche Mods");
    let mut names = HashSet::new();
    for artifact in &pack.mods {
        filename(&artifact.file)?;
        ensure!(names.insert(artifact.file.to_ascii_lowercase()), "Doppelter Moddateiname");
        crate::checksum(&artifact.sha256)?;
        ensure!(artifact.size > 0 && artifact.size <= MAX_FILE, "Ungültige Modgröße");
    }
    Ok(())
}
pub fn parse(text: &str) -> Result<Modpack> {
    ensure!(text.len() as u64 <= MAX_PACK, "Modpackmanifest zu groß");
    let pack: Modpack = serde_json::from_str(text)?; validate(&pack)?; Ok(pack)
}
pub fn read(root: &Path) -> Result<Modpack> {
    let path = preference(root); crate::regular_path(&path)?;
    if !path.try_exists()? { return Ok(Modpack::default()); }
    ensure!(fs::symlink_metadata(&path)?.file_type().is_file(), "Modpackmanifest ist keine normale Datei");
    let mut bytes = Vec::new();
    fs::File::open(path)?.take(MAX_PACK + 1).read_to_end(&mut bytes)?;
    parse(std::str::from_utf8(&bytes)?)
}
fn inspect(path: &Path, name: &str) -> Result<ModFile> {
    filename(name)?; crate::regular_path(path)?;
    // Opening a FIFO first would block a local scan indefinitely, before metadata().
    ensure!(fs::symlink_metadata(path)?.file_type().is_file(), "Keine normale Moddatei");
    let mut input = fs::File::open(path)?;
    ensure!(input.metadata()?.is_file(), "Keine normale Moddatei");
    ensure!(input.metadata()?.len() > 0 && input.metadata()?.len() <= MAX_FILE, "Moddatei zu groß/leer");
    let mut hash = Sha256::new(); let mut size = 0u64; let mut buffer = [0u8; 65536];
    loop {
        let n = input.read(&mut buffer)?; if n == 0 { break; }
        size += n as u64; ensure!(size <= MAX_FILE, "Moddatei während Prüfung gewachsen");
        hash.update(&buffer[..n]);
    }
    Ok(ModFile { file: name.into(), sha256: base16ct::lower::encode_string(&hash.finalize()), size })
}
/// Unknown files stay on disk; valid new JAR names are listed but never implicitly enabled.
pub fn catalog(root: &Path) -> Result<Catalog> {
    let pack = read(root)?; let dir = directory(root); crate::regular_path(&dir)?;
    let mut files = vec![]; let mut names = HashSet::new();
    if dir.try_exists()? {
        for entry in fs::read_dir(&dir)? {
            let entry = entry?; let name = entry.file_name().to_string_lossy().into_owned();
            if !name.ends_with(".jar") { continue; }
            filename(&name)?;
            ensure!(names.insert(name.to_ascii_lowercase()), "Mehrdeutige Groß-/Kleinschreibung bei Moddateien");
            ensure!(files.len() < MAX_MODS, "Zu viele zusätzliche Mods im Ordner");
            let artifact = inspect(&entry.path(), &name)?;
            let selected = pack.mods.iter().find(|m| m.file == name);
            let changed = selected.is_some_and(|m| m != &artifact);
            files.push(Row { artifact, enabled: selected.is_some(), present: true, changed });
        }
    }
    for artifact in &pack.mods {
        if !files.iter().any(|f| f.artifact.file == artifact.file) {
            files.push(Row { artifact: artifact.clone(), enabled: true, present: false, changed: true });
        }
    }
    files.sort_by_key(|f| f.artifact.file.to_ascii_lowercase());
    let library = library::list(root, &pack)?;
    Ok(Catalog { pack, directory: dir.display().to_string(), files, library })
}
/// Caller keeps the instance lock. Metadata/dependencies are checked by the caller/Fabric.
pub fn checked_paths(root: &Path, pack: &Modpack) -> Result<Vec<PathBuf>> {
    validate(pack)?;
    pack.mods.iter().map(|artifact| {
        let path = directory(root).join(&artifact.file);
        let actual = inspect(&path, &artifact.file).with_context(|| format!("Zusatzmod fehlt/ist ungültig: {}", artifact.file))?;
        ensure!(actual == *artifact, "Zusatzmod verändert: {}. Auswahl ausdrücklich neu prüfen/speichern", artifact.file);
        Ok(path)
    }).collect()
}
pub fn apply(root: &Path, pack: &Modpack) -> Result<()> {
    checked_paths(root, pack)?;
    crate::atomic_json(&preference(root), pack)
}

/// Basic Fabric identity checks, not a dependency resolver or compatibility certificate.
pub fn validate_metadata(value: &serde_json::Value, seen: &mut HashSet<String>) -> Result<()> {
    ensure!(value.get("schemaVersion").and_then(|v| v.as_u64()) == Some(1), "Fabric-Metadatenschema 1 erforderlich");
    let id = value.get("id").and_then(|v| v.as_str()).context("Fabric-Mod-ID fehlt")?;
    let version = value.get("version").and_then(|v| v.as_str()).context("Fabric-Modversion fehlt")?;
    ensure!(!version.is_empty() && version.len() <= 128 && !version.chars().any(char::is_control), "Ungültige Modversion");
    let environment = value.get("environment").and_then(|v| v.as_str()).unwrap_or("*");
    ensure!(["*", "client"].contains(&environment), "Keine clientfähige Fabric-Mod");
    let mut ids = vec![id];
    if let Some(provides) = value.get("provides") {
        for alias in provides.as_array().context("Ungültige Fabric-Aliasse")? {
            ids.push(alias.as_str().context("Ungültiger Fabric-Alias")?);
        }
    }
    for id in ids {
        ensure!((2..=64).contains(&id.len()) && id.as_bytes()[0].is_ascii_lowercase()
            && id.bytes().all(|b| b.is_ascii_lowercase() || b.is_ascii_digit() || b"_-".contains(&b)), "Ungültige Fabric-Mod-ID");
        ensure!(!["unknown-nova", "spectre", "fabric-api", "fabricloader", "minecraft", "java", "mcef-modern"].contains(&id), "Zusatzmod ersetzt geschützte Nova-/Fabric-Komponente: {id}");
        ensure!(seen.insert(id.to_owned()), "Doppelte zusätzliche Fabric-Mod-ID/Alias: {id}");
    }
    Ok(())
}

#[cfg(test)]
mod tests {
    use super::*;
    fn setup() -> (tempfile::TempDir, Modpack) {
        let dir = tempfile::tempdir_in(std::env::temp_dir().canonicalize().unwrap()).unwrap();
        fs::create_dir_all(directory(dir.path())).unwrap();
        fs::write(directory(dir.path()).join("Example-1.0.jar"), b"example mod bytes").unwrap();
        let artifact = inspect(&directory(dir.path()).join("Example-1.0.jar"), "Example-1.0.jar").unwrap();
        let pack = Modpack { mods: vec![artifact], ..Modpack::default() }; (dir, pack)
    }
    #[test] fn discovery_never_enables_and_selection_survives_restart() {
        let (dir, pack) = setup(); let root = dir.path();
        assert!(!catalog(root).unwrap().files[0].enabled);
        apply(root, &pack).unwrap(); assert_eq!(read(root).unwrap(), pack);
        assert!(catalog(root).unwrap().files[0].enabled);
        assert_eq!(checked_paths(root, &read(root).unwrap()).unwrap().len(), 1);
        fs::write(directory(root).join("Other.jar"), b"other").unwrap();
        assert!(!catalog(root).unwrap().files.iter().find(|f| f.artifact.file == "Other.jar").unwrap().enabled);
    }
    #[test] fn import_is_portable_strict_and_transactional() {
        let (dir, pack) = setup(); let root = dir.path();
        apply(root, &pack).unwrap();
        let json = serde_json::to_string(&pack).unwrap();
        assert!(!json.contains(&root.display().to_string()));
        assert_eq!(parse(&json).unwrap(), pack);
        let before = fs::read(preference(root)).unwrap();
        let mut wrong = pack.clone(); wrong.mods[0].sha256 = "0".repeat(64);
        assert!(apply(root, &wrong).is_err()); assert_eq!(fs::read(preference(root)).unwrap(), before);
        assert!(parse(&json.replace("\"schema\":1", "\"schema\":1,\"url\":\"https://example.invalid\"")).is_err());
        assert!(parse(&" ".repeat(MAX_PACK as usize + 1)).is_err());
    }
    #[test] fn changed_missing_and_unselected_files_are_preserved() {
        let (dir, pack) = setup(); let root = dir.path(); apply(root, &pack).unwrap();
        fs::write(root.join("foreign-world"), b"keep").unwrap();
        fs::write(directory(root).join("notes.txt"), b"keep too").unwrap();
        let jar = directory(root).join("Example-1.0.jar"); fs::write(&jar, b"changed").unwrap();
        assert!(checked_paths(root, &pack).is_err()); assert!(catalog(root).unwrap().files[0].changed);
        fs::remove_file(&jar).unwrap();
        assert!(!catalog(root).unwrap().files[0].present); assert!(checked_paths(root, &pack).is_err());
        apply(root, &Modpack::default()).unwrap();
        assert_eq!(fs::read(root.join("foreign-world")).unwrap(), b"keep");
        assert_eq!(fs::read(directory(root).join("notes.txt")).unwrap(), b"keep too");
    }
    #[test] fn paths_arguments_reserved_names_and_case_duplicates_are_rejected() {
        let (_dir, pack) = setup();
        for name in ["../mod.jar", "/mod.jar", "C:mod.jar", "a;b.jar", "a,b.jar", "a\\b.jar", "-Dfoo.jar", ".hidden.jar", "CON.jar", "mod.jar\n", "a..jar"] {
            let mut bad = pack.clone(); bad.mods[0].file = name.into();
            assert!(validate(&bad).is_err(), "{name}");
        }
        let mut duplicate = pack.clone(); let mut other = pack.mods[0].clone(); other.file = other.file.to_ascii_lowercase(); duplicate.mods.push(other);
        assert!(validate(&duplicate).is_err());
        let mut wrong = pack.clone(); wrong.minecraft = "26.3".into(); assert!(validate(&wrong).is_err());
        wrong = pack; wrong.name = "bad\nname".into(); assert!(validate(&wrong).is_err());
    }
    #[test] fn metadata_rejects_core_replacement_server_mods_and_duplicate_aliases() {
        let valid = serde_json::json!({"schemaVersion":1,"id":"example_mod","version":"1.0","environment":"client"});
        let mut seen = HashSet::new(); validate_metadata(&valid, &mut seen).unwrap();
        assert!(validate_metadata(&valid, &mut seen).is_err());
        for patch in [serde_json::json!({"id":"unknown-nova"}), serde_json::json!({"environment":"server"}),
            serde_json::json!({"schemaVersion":2}), serde_json::json!({"id":"../path"}),
            serde_json::json!({"provides":["fabric-api"]}), serde_json::json!({"provides":["example_mod"]})] {
            let mut value = valid.clone(); value.as_object_mut().unwrap().extend(patch.as_object().unwrap().clone());
            assert!(validate_metadata(&value, &mut HashSet::new()).is_err());
        }
    }
    #[cfg(unix)]
    #[test] fn fifo_files_are_rejected_before_a_blocking_open() {
        let (dir, _pack) = setup();
        let jar = directory(dir.path()).join("Pipe.jar");
        let preference = preference(dir.path());
        assert!(std::process::Command::new("mkfifo").arg(&jar).arg(&preference).status().unwrap().success());
        let (send, receive) = std::sync::mpsc::channel();
        std::thread::spawn(move || {
            let result = inspect(&jar, "Pipe.jar").is_err() && read(dir.path()).is_err();
            let _ = send.send(result);
        });
        assert!(receive.recv_timeout(std::time::Duration::from_secs(2)).expect("FIFO must not block a scan"));
    }
    #[cfg(unix)]
    #[test] fn symlinked_jars_and_directories_are_never_followed() {
        use std::os::unix::fs::symlink;
        let (dir, pack) = setup(); let root = dir.path();
        let jar = directory(root).join("Example-1.0.jar"); fs::rename(&jar, root.join("original")).unwrap();
        symlink(root.join("original"), &jar).unwrap(); assert!(checked_paths(root, &pack).is_err());
        assert!(catalog(root).is_err()); fs::remove_file(&jar).unwrap();
        fs::remove_dir(directory(root)).unwrap(); symlink(root, directory(root)).unwrap();
        assert!(catalog(root).is_err());
    }
}
