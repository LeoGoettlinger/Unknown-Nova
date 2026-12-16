//! Offline fixture-only native acceptance. No API/CDN exceptions and never game execution.
use anyhow::{ensure, Result};
use std::time::Duration;
use tauri::{Listener, Manager};
pub fn setup(app: &mut tauri::App, phase: &str) -> Result<()> {
    ensure!(std::env::var("NOVA_REPLACEMENT_SMOKE").ok().as_deref() == Some("1"), "Replacement smoke opt-in missing");
    ensure!(["replacement-forward", "replacement-rollback", "replacement-restore"].contains(&phase), "Unknown replacement phase");
    let base = super::root()?; unknown_nova_core::regular_path(&base)?;
    ensure!(base.is_absolute() && std::fs::read(base.join("replacement-smoke-owned.txt"))? == b"Unknown Nova disposable offline replacement fixture v1\n", "Unowned replacement root");
    let marker = base.join(format!("native-smoke-{phase}.json")); ensure!(!marker.try_exists()?, "Stale replacement marker");
    let expected = phase.to_owned(); let root = base.clone(); let output = marker.clone(); let handle = app.handle().clone();
    app.listen("nova-replacement-smoke", move |event| {
        if let Ok(v) = serde_json::from_str::<serde_json::Value>(event.payload()) {
            if v["phase"] != expected {return;}
            if v["error"].is_string() {let _ = std::fs::write(root.join("replacement-smoke-error.json"), event.payload());handle.exit(3);return;}
            if v["status"]["data_path"].as_str() == Some(root.to_string_lossy().as_ref()) && v["fixture_only"] == true && v["replacement_checked"] == true && v["status"]["account"].is_null() && v["status"]["installed"].is_null() {
                if std::fs::write(&output,event.payload()).is_ok() {handle.exit(0);}
            }
        }
    });
    let script = format!("({})({});",include_str!("replacement-smoke.js"),serde_json::to_string(phase)?);
    let handle=app.handle().clone();
    std::thread::spawn(move || {
        for _ in 0..120 {std::thread::sleep(Duration::from_millis(500));if marker.exists(){return;}if let Some(window)=handle.get_webview_window("main"){let _=window.eval(&script);}}
        eprintln!("Native offline replacement fixture timed out");handle.exit(2);
    });
    Ok(())
}
