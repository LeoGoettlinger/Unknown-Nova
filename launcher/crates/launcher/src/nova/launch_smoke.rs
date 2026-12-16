//! Debug-only bridge to the REAL nova_play IPC path; no alternate game launcher.
use anyhow::{ensure, Context, Result};
use std::{fs, sync::{Arc, atomic::{AtomicBool, Ordering}}, time::Duration};
use tauri::{Listener, Manager};

static CATALOG_AUTH: std::sync::OnceLock<reqwest::header::HeaderValue> = std::sync::OnceLock::new();
pub fn catalog_authorization() -> Option<&'static reqwest::header::HeaderValue> { CATALOG_AUTH.get() }
fn authorization(token: &str) -> Result<reqwest::header::HeaderValue> {
    ensure!((16..=4096).contains(&token.len()) && {
        let body = token.trim_end_matches('=');
        !body.is_empty() && body.bytes().all(|b| b.is_ascii_alphanumeric() || b"-._~+/".contains(&b))
    }, "Invalid CI catalog authorization input");
    let mut header = reqwest::header::HeaderValue::from_str(&format!("Bearer {token}"))?;
    header.set_sensitive(true); Ok(header)
}

// No seed files are needed by production installation. The disposable harness
// alone needs a phase marker, initialized AFTER install but BEFORE spawning Java.
fn phase_marker(game:&std::path::Path,phase:&str,allow_empty_fixture:bool)->Result<()> {
    use std::io::Write;
    ensure!(["create","restore"].contains(&phase),"Invalid game fixture phase");
    let marker=game.join("launcher-game-phase.txt");unknown_nova_core::regular_path(&marker)?;
    if marker.try_exists()? {
        let meta=fs::symlink_metadata(&marker)?;
        ensure!(meta.is_file() && meta.len()<=16 && fs::read_to_string(&marker)?==phase,"Unexpected game phase marker; never overwritten");
    } else {
        ensure!(allow_empty_fixture && phase=="create" && fs::read_dir(game)?.next().is_none(),"Only a new empty disposable fixture may receive a phase marker");
        let mut file=fs::OpenOptions::new().write(true).create_new(true).open(marker)?;
        file.write_all(phase.as_bytes())?;file.sync_all()?;
    }
    Ok(())
}
pub fn prepare_phase(base:&std::path::Path,game:&std::path::Path)->Result<()> {
    ensure!(super::root()?==base,"Wrong disposable fixture root");
    ensure!(fs::read(base.join("launcher-smoke-owned.txt"))?==b"Unknown Nova disposable launcher-to-world CI data v1\n","Invalid fixture ownership");
    let phase=std::env::var("NOVA_NATIVE_SMOKE_PHASE")?;
    let phase=phase.strip_prefix("game-").context("Invalid fixture phase")?;
    let (resolved,_)=unknown_nova_core::modpacks::instances::launch(base)?;
    ensure!(resolved==game,"Fixture does not match actual selected game");
    let source=fs::read_to_string(base.join("launcher-smoke-source.txt"))?;
    ensure!(["fixture","public"].contains(&source.as_str()),"Unknown fixture source");
    phase_marker(game,phase,source=="fixture" && unknown_nova_core::modpacks::instances::selected(base)?.is_some())
}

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
    if std::env::var_os("NOVA_CATALOG_CI_AUTH").is_some() {
        ensure!(std::env::var("NOVA_CATALOG_CI_AUTH").as_deref() == Ok("stdin")
            && std::env::var("GITHUB_ACTIONS").as_deref() == Ok("true")
            && phase == "game-create" && source == "public", "CI catalog authorization only allowed for public CI create");
        ensure!(fs::read(base.join("launcher-smoke-owned.txt"))? == b"Unknown Nova disposable launcher-to-world CI data v1\n", "Invalid CI data ownership");
        use std::io::Read;
        let mut token = String::new();
        std::io::stdin().take(4097).read_to_string(&mut token)?;
        let header = authorization(&token)?;
        ensure!(CATALOG_AUTH.set(header).is_ok(), "CI catalog authorization already initialized");
        eprintln!("CI catalog authorization enabled via stdin; fixed API request only, not release assets or game environment");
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
        let Ok((game, _)) = unknown_nova_core::modpacks::instances::launch(&expected) else {handle.exit(4);return;};
        let selected = unknown_nova_core::modpacks::instances::selected(&expected).ok().flatten();
        let fixture = fs::read_to_string(expected.join("launcher-smoke-source.txt")).is_ok_and(|s|s=="fixture");
        let selection_ok = if fixture {selected.as_deref().is_some_and(|id|value["instance_id"].as_str()==Some(id))} else {selected.is_none() && value["instance_id"].is_null()};
        let status = &value["status"];
        if selection_ok && started.load(Ordering::SeqCst) && value["launched"] == true
            && status["account"]["name"] == "Local_Nova" && status["account"]["microsoft"] == false
            && !status["installed"].is_null()
            && game.join(format!("launcher-world-{game_phase}-pass.txt")).is_file()
            && game.join("saves/nova-launcher-disposable/level.dat").is_file() {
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

#[cfg(test)]
mod tests {
    #[test] fn phase_marker_only_initializes_empty_fixture_and_never_overwrites() {
        let dir=tempfile::tempdir().unwrap();let game=dir.path().canonicalize().unwrap();
        assert!(super::phase_marker(&game,"create",false).is_err());
        assert!(super::phase_marker(&game,"restore",true).is_err());
        std::fs::write(game.join("foreign.txt"),b"keep").unwrap();assert!(super::phase_marker(&game,"create",true).is_err());
        std::fs::remove_file(game.join("foreign.txt")).unwrap();super::phase_marker(&game,"create",true).unwrap();
        assert_eq!(std::fs::read(game.join("launcher-game-phase.txt")).unwrap(),b"create");
        super::phase_marker(&game,"create",false).unwrap();assert!(super::phase_marker(&game,"restore",true).is_err());
        assert_eq!(std::fs::read(game.join("launcher-game-phase.txt")).unwrap(),b"create");
    }
    #[test] fn ci_header_is_sensitive_and_never_accepts_controls_or_arbitrary_headers() {
        let header = super::authorization("test_only_fake_token_123").unwrap();
        assert!(super::authorization("test_only.fake-token~123+/==").is_ok());
        assert!(super::authorization(&"x".repeat(4097)).is_err());
        assert!(header.is_sensitive()); assert!(!format!("{header:?}").contains("test_only"));
        for bad in ["short", "test_only_fake_token\n", "Bearer test_only_fake", "test_only_fake_token:other"] { assert!(super::authorization(bad).is_err()); }
    }
}
