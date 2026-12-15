//! Non-secret profile preference. Microsoft tokens remain exclusively in the OS store.
use anyhow::{ensure, Result};
use serde::{Deserialize, Serialize};
use std::path::Path;

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
#[serde(tag = "kind", rename_all = "lowercase", deny_unknown_fields)]
pub enum Selection { None, Microsoft, Offline { name: String } }
#[derive(Serialize, Deserialize)]
#[serde(deny_unknown_fields)]
struct Preference { schema: u32, profile: Selection }

pub fn validate_name(name: &str) -> Result<()> {
    ensure!((3..=16).contains(&name.len()) && name.bytes().all(|b| b.is_ascii_alphanumeric() || b == b'_'),
        "Lokaler Spielername: 3–16 Zeichen, nur A–Z, a–z, 0–9 und Unterstrich");
    Ok(())
}
fn validate(profile: &Selection) -> Result<()> {
    if let Selection::Offline { name } = profile { validate_name(name)?; }
    Ok(())
}
/// None (no preference file) preserves the legacy opt-in Microsoft-store restore behavior.
pub fn read(root: &Path) -> Result<Option<Selection>> {
    let path = root.join("profile-selection.json"); crate::regular_path(&path)?;
    if !path.try_exists()? { return Ok(None); }
    let bytes = crate::local_files::read_regular_limited(&path, 4096)?;
    let value: Preference = serde_json::from_slice(&bytes)?;
    ensure!(value.schema == 1, "Unsupported profile preference"); validate(&value.profile)?;
    Ok(Some(value.profile))
}
/// Caller retains the instance lock. Never writes tokens or an arbitrary UUID.
pub fn select(root: &Path, profile: Selection) -> Result<()> {
    validate(&profile)?;
    crate::atomic_json(&root.join("profile-selection.json"), &Preference { schema: 1, profile })
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::fs;
    #[test] fn names_are_strict_and_never_paths_or_arguments() {
        for name in ["Nova", "SampleCraft_123", "1234567890123456"] { validate_name(name).unwrap(); }
        for name in ["", "ab", "12345678901234567", "../player", "a b", "--user", "Növa", "a\nB", "a\0b", "a/b", "a\\b"] { assert!(validate_name(name).is_err(), "{name:?}"); }
    }
    #[test] fn preference_replaces_name_with_none_without_tokens_or_foreign_changes() {
        let dir = tempfile::tempdir_in(std::env::temp_dir().canonicalize().unwrap()).unwrap();
        let root = dir.path(); let _lock = crate::acquire(root).unwrap();
        fs::write(root.join("foreign.txt"), b"keep").unwrap();
        assert_eq!(read(root).unwrap(), None);
        select(root, Selection::Offline { name: "Local_Nova".into() }).unwrap();
        assert_eq!(read(root).unwrap(), Some(Selection::Offline { name: "Local_Nova".into() }));
        let before = fs::read(root.join("profile-selection.json")).unwrap();
        assert!(select(root, Selection::Offline { name: "../invalid".into() }).is_err());
        assert_eq!(fs::read(root.join("profile-selection.json")).unwrap(), before);
        select(root, Selection::None).unwrap();
        let value = fs::read_to_string(root.join("profile-selection.json")).unwrap();
        assert!(!value.contains("Local_Nova") && !value.contains("token"));
        assert_eq!(read(root).unwrap(), Some(Selection::None));
        select(root, Selection::Microsoft).unwrap();
        assert_eq!(read(root).unwrap(), Some(Selection::Microsoft));
        assert_eq!(fs::read(root.join("foreign.txt")).unwrap(), b"keep");
    }
    #[test] fn corrupt_or_extended_preferences_fail_closed() {
        let dir = tempfile::tempdir_in(std::env::temp_dir().canonicalize().unwrap()).unwrap();
        for value in [r#"{"schema":2,"profile":{"kind":"none"}}"#,
            r#"{"schema":1,"profile":{"kind":"offline","name":"valid","token":"bad"}}"#,
            r#"{"schema":1,"profile":{"kind":"offline","name":"../x"}}"#] {
            fs::write(dir.path().join("profile-selection.json"), value).unwrap();
            assert!(read(dir.path()).is_err());
        }
    }
    #[test] fn preference_size_boundary_is_preserved_and_invalid_files_never_become_legacy_restore() {
        let dir = tempfile::tempdir_in(std::env::temp_dir().canonicalize().unwrap()).unwrap();let path=dir.path().join("profile-selection.json");
        let mut bytes=br#"{"schema":1,"profile":{"kind":"none"}}"#.to_vec();bytes.resize(4096,b' ');
        fs::write(&path,&bytes).unwrap();assert_eq!(read(dir.path()).unwrap(),Some(Selection::None));assert_eq!(fs::read(&path).unwrap(),bytes);
        bytes.push(b' ');fs::write(&path,&bytes).unwrap();assert!(read(dir.path()).is_err());assert_eq!(fs::read(&path).unwrap(),bytes);
        fs::write(&path,b"").unwrap();assert!(read(dir.path()).is_err());assert_eq!(fs::read(&path).unwrap(),b"");
        fs::remove_file(&path).unwrap();fs::create_dir(&path).unwrap();assert!(read(dir.path()).is_err());assert!(path.is_dir());
    }
    #[cfg(unix)] #[test] fn dangling_startup_preferences_and_pointer_links_are_rejected() {
        let dir=tempfile::tempdir_in(std::env::temp_dir().canonicalize().unwrap()).unwrap();
        for name in ["profile-selection.json","installed.json"] {std::os::unix::fs::symlink(dir.path().join("absent"),dir.path().join(name)).unwrap();}
        assert!(read(dir.path()).is_err());assert!(crate::read_installed(dir.path()).is_err());
        for name in ["profile-selection.json","installed.json"] {assert!(fs::symlink_metadata(dir.path().join(name)).unwrap().file_type().is_symlink());}
    }

}
