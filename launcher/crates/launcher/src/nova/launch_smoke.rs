//! Debug-only bridge to the REAL nova_play IPC path; no alternate game launcher.
use anyhow::{ensure, Context, Result};
use std::{fs, sync::{Arc, atomic::{AtomicBool, Ordering}}, time::Duration};
use tauri::{Listener, Manager};

pub fn setup(app: &mut tauri::App, phase: &str) -> Result<()> {
    ensure!(["game-create", "game-restore"].contains(&phase), "Invalid launcher game phase");
    let base = super::root()?.canonicalize()?;
    ensure!(base.join("launcher-smoke-owned.txt").is_file(), "Missing disposable data ownership marker");
    let marker = base.join(format!("native-smoke-{phase}.json"));
    ensure!(!marker.exists(), "Refusing stale launcher result");
    let source = fs::read_to_string(base.join("launcher-smoke-source.txt"))?;
    ensure!(["fixture", "public"].contains(&source.as_str()), "Unknown smoke input source");
    if phase == "game-create" && source == "public" {
        ensure!(super::preview_channel(), "Public preview acceptance requires the explicit preview build channel");
        ensure!(!base.join("installed.json").exists() && !base.join("releases").exists(), "Public download test must start uninstalled");
    }
    if phase == "game-create" && source == "fixture" {
        ensure!(!base.join("installed.json").exists(), "Refusing existing installation");
        let input = base.join("fixture-release");
        let manifest: unknown_nova_core::Manifest = serde_json::from_slice(&fs::read(input.join("unknown-nova-release.json"))?)?;
        manifest.validate()?;
        let installed = unknown_nova_core::Installed { manifest_sha256: manifest.digest()?, manifest };
        let release = unknown_nova_core::release_dir(&base, &installed)?;
        fs::create_dir_all(&release)?;
        for file in &installed.manifest.files { fs::copy(input.join(&file.name), release.join(&file.name))?; }
        unknown_nova_core::verify(&base, &installed)?;
        fs::write(base.join("installed.json"), serde_json::to_vec(&installed)?)?;
    }
    if source == "fixture" || phase == "game-restore" {
        let installed = unknown_nova_core::read_installed(&base)?.context("Missing smoke installation")?;
        unknown_nova_core::verify(&base, &installed)?;
    }
    let started = Arc::new(AtomicBool::new(false));
    let flag = started.clone();
    app.listen("nova-running", move |_| { flag.store(true, Ordering::SeqCst); });
    let expected_phase = phase.to_owned();
    let handle = app.handle().clone();
    let expected = base.clone();
    let result_path = marker.clone();
    app.listen("nova-launch-smoke", move |event| {
        let Ok(value) = serde_json::from_str::<serde_json::Value>(event.payload()) else { return; };
        if value["phase"] != expected_phase { return; }
        if value["error"].is_string() {
            let _ = fs::write(expected.join("native-smoke-error.json"), event.payload());
            handle.exit(3); return;
        }
        let game_phase = expected_phase.strip_prefix("game-").unwrap();
        let status = &value["status"];
        if started.load(Ordering::SeqCst) && value["launched"] == true
            && status["account"]["name"] == "Local_Nova" && status["account"]["microsoft"] == false
            && !status["installed"].is_null()
            && expected.join(format!("instances/default/launcher-world-{game_phase}-pass.txt")).is_file()
            && expected.join("instances/default/saves/nova-launcher-disposable/level.dat").is_file() {
            if fs::write(&result_path, event.payload()).is_ok() { handle.exit(0); }
        } else { handle.exit(4); }
    });
    let handle = app.handle().clone();
    let script = format!("({})({}, {});", include_str!("launch-smoke.js"), serde_json::to_string(phase)?, serde_json::to_string(&source)?);
    std::thread::spawn(move || {
        for _ in 0..1800 {
            std::thread::sleep(Duration::from_millis(500));
            if marker.exists() { return; }
            if let Some(window) = handle.get_webview_window("main") { let _ = window.eval(&script); }
        }
        eprintln!("Launcher-to-world smoke timed out"); handle.exit(2);
    });
    Ok(())
}
