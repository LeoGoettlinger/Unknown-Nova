//! Debug-only, isolated native IPC acceptance hook. Never compiled into release builds.
use anyhow::{ensure, Result};
use std::time::Duration;
use tauri::{Listener, Manager};

pub fn setup(app: &mut tauri::App) -> Result<()> {
    if std::env::var_os("NOVA_NATIVE_SMOKE_DIR").is_none() { return Ok(()); }
    let phase = std::env::var("NOVA_NATIVE_SMOKE_PHASE")?;
    if super::distribution_game_smoke::active() {return super::distribution_game_smoke::setup(app,&phase);}
    if phase=="target-26.3-fresh" || phase=="target-26.3-restore" {return super::target_smoke::setup(app,&phase);}
    if phase.starts_with("live-replacement-") { return super::live_replacement_smoke::setup(app, &phase); }
    if phase.starts_with("replacement-") { return super::replacement_smoke::setup(app, &phase); }
    if phase == "collection-fetch" || phase == "collection-restore" { return super::collection_smoke::setup(app, &phase); }
    if phase == "cdn-fetch" || phase == "cdn-restore" { return super::cdn_smoke::setup(app, &phase); }
    if phase == "game-create" || phase == "game-restore" { return super::launch_smoke::setup(app, &phase); }
    ensure!(["fresh", "restore", "cli"].contains(&phase.as_str()), "Unknown native smoke phase");
    let base = super::root()?;
    ensure!(base.is_absolute(), "Native smoke data path must be absolute");
    std::fs::create_dir_all(&base)?;
    let marker = base.join(format!("native-smoke-{phase}.json"));
    ensure!(!marker.exists(), "Refusing stale smoke marker");
    let handle = app.handle().clone(); let expected = base.clone(); let expected_phase = phase.clone();
    let result_path = marker.clone();
    app.listen("nova-native-smoke", move |event| {
        if let Ok(value) = serde_json::from_str::<serde_json::Value>(event.payload()) {
            if value["phase"].as_str() != Some(expected_phase.as_str()) { return; }
            if value["error"].is_string() {
                eprintln!("Native smoke failed: {}", value["error"]);
                let _ = std::fs::write(expected.join("native-smoke-error.json"), event.payload());
                handle.exit(3); return;
            }
            let account = &value["status"]["account"];
            let profile_ok = match expected_phase.as_str() {
                "fresh" => account["name"] == "Local_Nova" && account["microsoft"] == false,
                "restore" => account["name"] == "SessionOnly" && account["microsoft"] == false,
                "cli" => account.is_null(),
                _ => false,
            };
            if value["status"]["data_path"].as_str() == Some(expected.to_string_lossy().as_ref())
                && profile_ok && value["status"]["installed"].is_null() {
                if std::fs::write(&result_path, event.payload()).is_ok() { handle.exit(0); }
            }
        }
    });
    let handle = app.handle().clone();
    let script = format!("({})({});", include_str!("native-smoke.js"), serde_json::to_string(&phase)?);
    std::thread::spawn(move || {
        for _ in 0..90 {
            std::thread::sleep(Duration::from_millis(500));
            if marker.exists() { return; }
            if let Some(window) = handle.get_webview_window("main") { let _ = window.eval(&script); }
        }
        eprintln!("Native smoke timed out waiting for rendered UI and real IPC");
        handle.exit(2);
    });
    Ok(())
}
