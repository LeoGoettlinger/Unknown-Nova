//! Explicitly enabled debug-only live replacement test. Never included in release builds.
use anyhow::{ensure, Result};
use tauri::{Listener, Manager};
const OWNER: &str = "Unknown Nova disposable live Modrinth replacement test v1\n";
fn owned() -> Result<()> {
    let base = super::root()?;
    ensure!(base.is_absolute(), "Live replacement test requires absolute isolated data path");
    unknown_nova_core::regular_path(&base)?;
    let marker = base.join("live-replacement-owned.txt"); unknown_nova_core::regular_path(&marker)?;
    let metadata = std::fs::symlink_metadata(&marker)?;
    ensure!(metadata.is_file() && metadata.len() <= 256, "Invalid Live replacement ownership marker");
    ensure!(std::fs::read_to_string(marker)? == OWNER, "Missing disposable Live replacement test ownership");
    Ok(())
}
pub fn download_allowed() -> Result<bool> {
    if std::env::var("NOVA_MODRINTH_REPLACEMENT_SMOKE").as_deref() != Ok("1")
        || std::env::var("NOVA_NATIVE_SMOKE_PHASE").as_deref() != Ok("live-replacement-forward") { return Ok(false); }
    owned()?; Ok(true)
}
pub fn setup(app: &mut tauri::App, phase: &str) -> Result<()> {
    ensure!(std::env::var("NOVA_MODRINTH_REPLACEMENT_SMOKE").as_deref() == Ok("1"), "Live replacement test not explicitly enabled");
    ensure!(["live-replacement-forward", "live-replacement-rollback", "live-replacement-restore"].contains(&phase), "Unknown live replacement phase");
    owned()?;
    let base = super::root()?;
    let marker = base.join(format!("native-smoke-{phase}.json"));
    ensure!(!marker.exists(), "Refusing stale Live replacement report");
    let expected_phase = phase.to_owned(); let expected = base.clone(); let output = marker.clone(); let handle = app.handle().clone();
    app.listen("nova-live-replacement-smoke", move |event| {
        let Ok(value) = serde_json::from_str::<serde_json::Value>(event.payload()) else { return; };
        if value["phase"].as_str() != Some(expected_phase.as_str()) { return; }
        if value["error"].is_string() {
            eprintln!("Live replacement test failed: {}", value["error"]);
            let _ = std::fs::write(expected.join("live-replacement-error.json"), event.payload()); handle.exit(3); return;
        }
        if value["status"]["data_path"].as_str() == Some(expected.to_string_lossy().as_ref())
            && value["status"]["account"].is_null() && value["status"]["installed"].is_null()
            && value["replacement_checked"] == true && value["live_downloads"] == true {
            if std::fs::write(&output, event.payload()).is_ok() { handle.exit(0); }
        }
    });
    let pin_path = base.join("live-replacement-pin.json"); unknown_nova_core::regular_path(&pin_path)?;
    ensure!(std::fs::metadata(&pin_path)?.len() <= 16384, "Live replacement pin too large");
    let pin: serde_json::Value = serde_json::from_slice(&std::fs::read(pin_path)?)?;
    let script = format!("({})({}, {});", include_str!("live-replacement-smoke.js"), serde_json::to_string(phase)?, serde_json::to_string(&pin)?);
    let handle = app.handle().clone();
    std::thread::spawn(move || {
        for _ in 0..1200 {
            std::thread::sleep(std::time::Duration::from_millis(500));
            if marker.exists() { return; }
            if let Some(window) = handle.get_webview_window("main") { let _ = window.eval(&script); }
        }
        eprintln!("Live replacement test timed out waiting for rendered UI/IPC/download"); handle.exit(2);
    });
    Ok(())
}

#[cfg(test)]
mod tests {
    #[test]
    fn ordinary_smoke_process_cannot_enable_live_replacement_implicitly() {
        // CI runs these tests without any smoke variables; no environment mutation.
        assert!(!super::download_allowed().unwrap());
    }
}
