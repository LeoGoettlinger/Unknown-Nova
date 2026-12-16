//! Native helper tests use isolated paths, never process-wide app-data/env overrides.
use super::*;
fn root() -> tempfile::TempDir {tempfile::tempdir_in(std::env::temp_dir().canonicalize().unwrap()).unwrap()}

#[test]
fn settings_missing_is_default_but_corruption_or_wrong_type_is_an_error() {
    let root=root();let path=root.path().join("settings.json");
    assert_eq!(read_settings(&path).unwrap().memory_mb,4096);assert!(!path.exists());
    for bytes in [b"".as_slice(),b"{",b"{\"offline_mode\":\"false\"}",b"{\"unexpected\":true}"] {
        fs::write(&path,bytes).unwrap();assert!(read_settings(&path).is_err());assert_eq!(fs::read(&path).unwrap(),bytes);
    }
    fs::remove_file(&path).unwrap();fs::create_dir(&path).unwrap();assert!(read_settings(&path).is_err());assert!(path.is_dir());
}
#[test]
fn settings_preserve_strict_size_boundary_and_effective_values_without_rewriting() {
    let root=root();let path=root.path().join("settings.json");
    let mut bytes=br#"{"memory_mb":6144,"offline_mode":true,"auto_update":false,"java_path":"/custom/java"}"#.to_vec();
    bytes.resize(16383,b' ');fs::write(&path,&bytes).unwrap();
    let value=read_settings(&path).unwrap();assert_eq!(value.memory_mb,6144);assert!(value.offline_mode);assert!(!value.auto_update);assert_eq!(value.java_path,"/custom/java");
    assert_eq!(fs::read(&path).unwrap(),bytes);
    bytes.push(b' ');fs::write(&path,&bytes).unwrap();assert!(read_settings(&path).is_err());assert_eq!(fs::read(&path).unwrap(),bytes);
}
#[cfg(unix)]
#[test]
fn settings_fifo_does_not_block_and_dangling_symlink_is_not_a_missing_default() {
    use std::{os::unix::fs::symlink,sync::mpsc,time::Duration};
    let root=root();let pipe=root.path().join("settings.json");
    assert!(std::process::Command::new("mkfifo").arg(&pipe).status().unwrap().success());
    let dangling=root.path().join("dangling.json");symlink(root.path().join("missing"),&dangling).unwrap();
    assert!(read_settings(&dangling).is_err());assert!(fs::symlink_metadata(&dangling).unwrap().file_type().is_symlink());
    let (send,receive)=mpsc::channel();std::thread::spawn(move || {let result=read_settings(&pipe).is_err();let _=send.send(result);drop(root);});
    assert!(receive.recv_timeout(Duration::from_secs(2)).expect("Settings FIFO must not block startup"));
}
