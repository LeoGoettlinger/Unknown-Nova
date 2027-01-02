//! DEBUG-only bridge: unpublished local bundle transport, real install/play IPC and JVM.
//! No new shipped command, release bypass, arbitrary remote host or production mod exception.
use anyhow::{ensure, Context, Result};
use std::{fs, path::PathBuf, sync::{Arc, atomic::{AtomicBool, Ordering}}, time::Duration};
use tauri::{Listener, Manager};
use unknown_nova_core as core;

const OWNER: &[u8] = b"Unknown Nova disposable distribution-to-world CI v1\n";
pub fn active() -> bool {
    std::env::var_os("NOVA_NATIVE_SMOKE_DIR").is_some()
        && std::env::var("NOVA_NATIVE_SMOKE_PHASE").is_ok_and(|p| matches!(p.as_str(), "distribution-create" | "distribution-restart"))
}
fn fixture() -> Result<PathBuf> {
    ensure!(active(), "Distribution probe not enabled");
    let root = super::root()?;
    ensure!(root.is_absolute(), "Absolute disposable root required");
    ensure!(core::local_files::read_regular_limited(&root.join("distribution-owned.txt"), 128)? == OWNER, "Missing disposable ownership");
    Ok(root)
}
pub fn manifest() -> Result<core::Manifest> {
    let root = fixture()?;
    let value:core::Manifest = serde_json::from_slice(&core::local_files::read_regular_limited(&root.join("bundle/unknown-nova-release.json"), 1024*1024)?)?;
    ensure!(value.target()? == super::selected_target()?, "Bundle target mismatch");
    Ok(value)
}
pub async fn install(root:&std::path::Path, repair:bool) -> Result<core::Installed> {
    ensure!(fixture()? == root, "Wrong installer root");
    ensure!(!repair && std::env::var("NOVA_NATIVE_SMOKE_PHASE")? == "distribution-create", "No repair/restart install override");
    let initial = manifest()?;
    let bundle = if let Some(old) = core::read_installed(root)? {
        ensure!(old.manifest_sha256 == initial.digest()?, "Only one explicit fixture update allowed");
        let next:core::Manifest = serde_json::from_slice(&core::local_files::read_regular_limited(&root.join("bundle-update/unknown-nova-release.json"),1024*1024)?)?;
        ensure!(next.target()? == initial.target()? && next.sequence == initial.sequence.checked_add(1).context("Sequence overflow")?, "Wrong fixture update target/sequence");
        root.join("bundle-update")
    } else { root.join("bundle") };
    core::install_ci_bundle(root,&bundle).await
}
pub fn launch_arguments(root:&std::path::Path, installed:&core::Installed) -> Result<(PathBuf,Vec<String>)> {
    ensure!(fixture()? == root, "Wrong game probe root");
    let phase=std::env::var("NOVA_NATIVE_SMOKE_PHASE")?;
    let proof=root.join("instances/default").join(format!("{phase}.json"));
    ensure!(!proof.try_exists()?, "Stale JVM proof");
    let probe=root.join("probe/nova-launcher-probe.jar");
    let bytes=core::local_files::read_regular_limited(&probe, 2*1024*1024)?;
    let pin=core::local_files::read_regular_limited(&root.join("probe/sha256.txt"),64)?;
    ensure!(core::sha256(&bytes).as_bytes()==pin, "Probe changed since fixture preparation");
    let client=installed.manifest.files.iter().find(|f|f.name=="unknown-nova.jar").context("Client missing")?;
    // fabric.addMods remains assembled by production play(); this is a distinct DEBUG-only
    // test-mod input, not a relaxation of the target's normal pack/mod directory guards.
    Ok((probe,vec![
        "-Dfabric.client.gametest".into(), "-Dfabric.client.gametest.modid=nova-launcher-probe".into(),
        "-Dfabric.loader.disableErrorGui=true".into(),
        format!("-Dnova.probe.phase={phase}"),
        format!("-Dnova.probe.minecraft={}",installed.manifest.minecraft),
        format!("-Dnova.probe.loader={}",installed.manifest.fabric_loader),
        format!("-Dnova.probe.client={}",core::release_dir(root,installed)?.join("unknown-nova.jar").display()),
        format!("-Dnova.probe.sha256={}",client.sha256),
        format!("-Dnova.probe.manifest={}",installed.manifest_sha256)]))
}
pub fn setup(app:&mut tauri::App, phase:&str) -> Result<()> {
    let root=fixture()?;
    let marker=root.join(format!("native-{phase}.json"));
    ensure!(!marker.try_exists()?, "Stale native probe result");
    let started=Arc::new(AtomicBool::new(false));let flag=started.clone();
    app.listen("nova-running",move|_|{flag.store(true,Ordering::SeqCst);});
    let handle=app.handle().clone();let expected=phase.to_owned();let output=marker.clone();let data=root.clone();
    app.listen("nova-distribution-game", move |event| {
        let Ok(value)=serde_json::from_str::<serde_json::Value>(event.payload()) else{return;};
        if value["phase"]!=expected{return;}
        let validate=|| -> Result<()> {
            ensure!(value["error"].is_null(), "Native IPC probe failed: {}",value["error"]);
            ensure!(started.load(Ordering::SeqCst) && value["launched"]==true, "No real JVM start/completion");
            let proof:serde_json::Value=serde_json::from_slice(&core::local_files::read_regular_limited(&data.join("instances/default").join(format!("{expected}.json")), 16384)?)?;
            ensure!(proof["phase"]==expected && proof["world_pass"]==true && proof["minecraft"]==super::selected_target()?.minecraft(), "Missing real-world JVM proof");
            ensure!(value["played"]["manifest"]["files"].as_array().is_some_and(|files|files.iter().any(|f| f["name"]=="unknown-nova.jar" && f["sha256"]==proof["client_sha256"])), "Wrong executed client");
            ensure!(proof["manifest_sha256"]==value["played"]["manifest_sha256"], "Wrong executed manifest");
            core::verify(&data,&core::read_installed(&data)?.context("Missing installed pointer")?)?;
            Ok(())
        };
        let result=validate();
        let evidence=serde_json::json!({"ipc":value,"native_validation_error":result.as_ref().err().map(|e|format!("{e:#}"))});
        let _=fs::write(&output,serde_json::to_vec_pretty(&evidence).unwrap());
        handle.exit(if result.is_ok(){0}else{3});
    });
    let script=format!("({})({});",include_str!("distribution-game-smoke.js"),serde_json::to_string(phase)?);
    let handle=app.handle().clone();
    std::thread::spawn(move||{for _ in 0..1200{std::thread::sleep(Duration::from_secs(1));if marker.exists(){return;}if let Some(window)=handle.get_webview_window("main"){let _=window.eval(&script);}}handle.exit(2);});
    Ok(())
}
