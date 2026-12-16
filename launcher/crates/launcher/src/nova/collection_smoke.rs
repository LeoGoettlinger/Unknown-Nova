//! Opt-in debug-only metadata collection acceptance. Never permits JAR downloads.
use anyhow::{ensure, Result};
use tauri::{Listener, Manager};
fn owned() -> Result<()> {
    let root = super::root()?;
    ensure!(root.is_absolute(), "Collection smoke requires absolute isolated root");
    let path = root.join("collection-smoke-owned.txt"); unknown_nova_core::regular_path(&path)?;
    let metadata = std::fs::symlink_metadata(&path)?;
    ensure!(metadata.is_file() && metadata.len() <= 256, "Invalid collection ownership marker");
    ensure!(std::fs::read(path)? == b"Unknown Nova disposable Modrinth collection test v1\n", "Missing collection ownership");
    Ok(())
}
pub fn metadata_allowed() -> Result<bool> {
    if std::env::var("NOVA_MODRINTH_COLLECTION_SMOKE").as_deref() != Ok("1")
        || std::env::var("NOVA_NATIVE_SMOKE_PHASE").as_deref() != Ok("collection-fetch") { return Ok(false); }
    owned()?; Ok(true)
}
pub fn setup(app: &mut tauri::App, phase: &str) -> Result<()> {
    ensure!(std::env::var("NOVA_MODRINTH_COLLECTION_SMOKE").as_deref() == Ok("1"), "Collection smoke not explicitly enabled");
    ensure!(["collection-fetch", "collection-restore"].contains(&phase), "Unknown collection phase"); owned()?;
    let base = super::root()?; let marker = base.join(format!("native-smoke-{phase}.json"));
    ensure!(!marker.exists(), "Refusing stale collection result");
    let expected = base.clone(); let expected_phase = phase.to_owned(); let result = marker.clone(); let handle = app.handle().clone();
    app.listen("nova-collection-smoke", move |event| {
        let Ok(value) = serde_json::from_str::<serde_json::Value>(event.payload()) else { return; };
        if value["phase"] != expected_phase { return; }
        if value["error"].is_string() {
            let _ = std::fs::write(expected.join("collection-smoke-error.json"), event.payload()); handle.exit(3); return;
        }
        if value["metadata_only"] == true && value["status"]["data_path"].as_str() == Some(expected.to_string_lossy().as_ref())
            && value["status"]["account"].is_null() && value["status"]["installed"].is_null()
            && std::fs::write(&result, event.payload()).is_ok() { handle.exit(0); }
    });
    let input = base.join("collection-pin.json"); unknown_nova_core::regular_path(&input)?;
    ensure!(std::fs::metadata(&input)?.len() <= 64 * 1024, "Collection pin too large");
    let pin: serde_json::Value = serde_json::from_slice(&std::fs::read(input)?)?;
    let script = format!("({})({}, {});", include_str!("collection-smoke.js"), serde_json::to_string(phase)?, serde_json::to_string(&pin)?);
    let handle = app.handle().clone();
    std::thread::spawn(move || {
        for _ in 0..1200 {
            std::thread::sleep(std::time::Duration::from_millis(500));
            if marker.exists() { return; }
            if let Some(window) = handle.get_webview_window("main") { let _ = window.eval(&script); }
        }
        eprintln!("Native collection smoke timed out"); handle.exit(2);
    }); Ok(())
}
#[cfg(test)]
mod tests {
    #[test] fn ordinary_process_cannot_enable_collection_network() { assert!(!super::metadata_allowed().unwrap()); }
}
