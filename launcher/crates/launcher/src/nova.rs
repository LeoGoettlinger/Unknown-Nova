//! Unknown Nova shell. Reuses LiquidLauncher's Minecraft installer, not its LiquidBounce API.
use anyhow::{ensure, Context, Result};
use liquidlauncher_minecraft::{auth::MinecraftAccount, java::{DistributionSelection, JavaPackage}, launcher::{self, JavaRequirement, LauncherData, MinecraftInstallationOptions, StartParameter}, version::VersionProfile, HTTP_CLIENT};
use minecraft_auth::{java::JavaAuthManager, msa::constants::JAVA_TITLE_ID};
use serde::{Deserialize, Serialize};
use std::{fs, path::PathBuf, sync::{atomic::{AtomicBool, Ordering}, Arc, Mutex}, io::Write};
use tauri::{Emitter, Manager, State, Window};
use tokio::sync::oneshot;
use unknown_nova_core as core;
use core::profiles::Selection;

#[cfg(test)]
mod local_files_tests;
mod persistent_account;

#[cfg(debug_assertions)]
mod live_replacement_smoke;
#[cfg(debug_assertions)]
mod replacement_smoke;
#[cfg(debug_assertions)]
mod collection_smoke;
#[cfg(debug_assertions)]
mod cdn_smoke;
#[cfg(debug_assertions)]
mod native_smoke;
#[cfg(debug_assertions)]
mod target_smoke;
#[cfg(debug_assertions)]
mod distribution_game_smoke;
#[cfg(debug_assertions)]
mod launch_smoke;

fn preview_channel() -> bool { option_env!("NOVA_RELEASE_CHANNEL") == Some("preview") }
async fn latest_client(client: &reqwest::Client) -> Result<core::Manifest> {
    #[cfg(debug_assertions)]
    if distribution_game_smoke::active() { return distribution_game_smoke::manifest(); }
    #[cfg(debug_assertions)]
    if let Some(authorization) = launch_smoke::catalog_authorization() {
        return core::latest_for_target_for_ci(client, preview_channel(), selected_target()?, authorization).await;
    }
    core::latest_for_target(client, preview_channel(), selected_target()?).await
}
const CREDENTIAL_SERVICE: &str = "net.unknownnova.launcher";
fn credential_service()->Result<&'static str>{Ok(match selected_target()?{core::targets::Target::Mc26_2=>CREDENTIAL_SERVICE,core::targets::Target::Mc26_3=>"net.unknownnova.launcher.26.3"})}
fn selected_target()->Result<core::targets::Target>{core::targets::Target::from_arguments(std::env::args().skip(1))}
fn root() -> Result<PathBuf> {
    let target=selected_target()?;
    #[cfg(debug_assertions)]
    if let Some(path)=std::env::var_os("NOVA_NATIVE_SMOKE_DIR"){return Ok(target.workspace(&PathBuf::from(path)));}
    Ok(target.workspace(&dirs::data_local_dir().context("Kein Benutzerdatenverzeichnis")?.join("UnknownNovaLauncher")))
}
fn require_pack_target()->Result<(),String>{
    if selected_target().map_err(error)?!=core::targets::Target::Mc26_2{return Err("Zusatzmods/Modpacks derzeit nur im getrennten 26.2-Launcherpfad; kein 26.2-Pack in 26.3 installieren".into());}Ok(())
}
fn checked_installed(path:&std::path::Path)->Result<Option<core::Installed>>{
    let installed=core::read_installed(path)?;
    if let Some(value)=&installed{ensure!(value.manifest.target()?==selected_target()?,"Installierte Distribution gehört zu einem anderen Minecraft-Ziel; kein Fallback");}Ok(installed)
}
fn game_content(path:&std::path::Path)->Result<(PathBuf,Vec<PathBuf>)>{
    match selected_target()?{
        core::targets::Target::Mc26_2=>core::modpacks::instances::launch(path),
        core::targets::Target::Mc26_3=>Ok((core::targets::standalone_game(path)?,Vec::new())),
    }
}
struct NovaState { busy: AtomicBool, account: Mutex<Option<MinecraftAccount>>, remember: AtomicBool, cancel_login: Mutex<Option<oneshot::Sender<()>>>, cancel_work: Mutex<Option<oneshot::Sender<()>>>, stop: Mutex<Option<oneshot::Sender<()>>> }
impl Default for NovaState { fn default() -> Self { Self { busy: AtomicBool::new(false), account: Mutex::new(None), remember: AtomicBool::new(false), cancel_login: Mutex::new(None), cancel_work: Mutex::new(None), stop: Mutex::new(None) } } }
struct Busy<'a>(&'a AtomicBool);
impl<'a> Busy<'a> {
    fn enter(state: &'a NovaState) -> Result<Self> {
        ensure!(state.busy.compare_exchange(false, true, Ordering::SeqCst, Ordering::SeqCst).is_ok(), "Ein Vorgang läuft bereits"); Ok(Self(&state.busy))
    }
}
impl Drop for Busy<'_> { fn drop(&mut self) { self.0.store(false, Ordering::SeqCst); } }
fn error(e: anyhow::Error) -> String { format!("{e:#}") }
#[derive(Clone, Serialize, Deserialize)]
#[serde(default, deny_unknown_fields)]
struct Settings { memory_mb: u64, java_path: String, auto_update: bool, offline_mode: bool }
impl Default for Settings { fn default() -> Self { Self { memory_mb: 4096, java_path: String::new(), auto_update: true, offline_mode: false } } }
fn offline_mode() -> Result<bool> { Ok(settings()?.offline_mode || std::env::args().any(|a| a == "--offline")) }
fn require_network() -> Result<()> { ensure!(!offline_mode()?, "Offline-Modus aktiv: Online-Aktionen in den Einstellungen wieder freigeben (ohne --offline starten)."); Ok(()) }
fn settings() -> Result<Settings> {
    read_settings(&root()?.join("settings.json"))
}
fn read_settings(path: &std::path::Path) -> Result<Settings> {
    core::regular_path(path)?;
    if !path.try_exists()? { return Ok(Settings::default()); }
    let bytes = core::local_files::read_regular_limited(path, 16383).context("Einstellungen nicht lesbar")?;
    Ok(serde_json::from_slice(&bytes)?)
}
// Adapted LiquidLauncher custom-mod selection; intentionally no clear_mods,
// LiquidBounce manifest/API tokens, Modrinth hash lookup or remote execution.
async fn check_extra_mods(paths: &[PathBuf]) -> Result<()> {
    let mut seen = std::collections::HashSet::new();
    for path in paths {
        let file = tokio::fs::File::open(path).await?;
        let metadata = liquidlauncher_minecraft::utils::zip_entry_limited(file, "fabric.mod.json", 256 * 1024)
            .await.with_context(|| format!("Ungültige Fabric-Zusatzmod: {}", path.file_name().unwrap_or_default().to_string_lossy()))?;
        core::modpacks::validate_metadata(&serde_json::from_slice(&metadata)?, &mut seen)?;
    }
    Ok(())
}
#[tauri::command]
async fn nova_modpack_status(state: State<'_, NovaState>) -> Result<core::modpacks::Catalog, String> {
    require_pack_target()?;
    let _busy = Busy::enter(&state).map_err(error)?;
    let path = root().map_err(error)?;
    tokio::task::spawn_blocking(move || -> Result<_> {
        let _lock = core::acquire(&path)?; core::modpacks::catalog(&path)
    }).await.map_err(|_| "Modliste konnte nicht gelesen werden".to_owned())?.map_err(error)
}
// All metadata connections are explicit, cancellable, and subject to the same
// persistent/CLI offline gate as downloads. No request on search-field edits.
async fn modrinth_action<T>(state: &NovaState, consent: bool, task: impl std::future::Future<Output = Result<T>>) -> Result<T, String> {
    require_network().map_err(error)?;
    let _busy = Busy::enter(state).map_err(error)?;
    if !consent { return Err("Modrinth-Datenverbindung benötigt ausdrückliche Zustimmung".into()); }
    #[cfg(debug_assertions)]
    if std::env::var_os("NOVA_NATIVE_SMOKE_DIR").is_some() && !(cdn_smoke::download_allowed().map_err(error)? || live_replacement_smoke::download_allowed().map_err(error)? || collection_smoke::metadata_allowed().map_err(error)?) { return Err("Native smoke test: Modrinth API disabled".into()); }
    let (sender, cancelled) = oneshot::channel(); *state.cancel_work.lock().unwrap() = Some(sender);
    let result = tokio::select! {
        result = task => result.map_err(error),
        _ = cancelled => Err("Modrinth-Abfrage abgebrochen. Aktive Auswahl und JARs unverändert.".into()),
    };
    *state.cancel_work.lock().unwrap() = None; result
}
// Local pin snapshots are not API responses or network permission.
/// Caller holds Busy; retain root lease across scope selection, snapshot reads and revalidation.
async fn diagnose_dependencies(path:PathBuf,selected:bool,expected:Option<String>)->Result<(core::modpacks::dependencies::Report,Option<String>)> {
    use tokio::io::AsyncReadExt;
    async {
        let initial_root=path.clone();let initial_expected=expected.clone();
        let (lock,resolved,paths)=tokio::task::spawn_blocking(move || -> Result<_> {
            let lock=core::acquire(&initial_root)?;
            let resolved=if selected {core::modpacks::instances::resolve_expected(&initial_root,initial_expected.as_deref())?} else {core::modpacks::instances::resolve_standard(&initial_root)?};
            let pack=&resolved.pack;
            let total=pack.mods.iter().try_fold(0u64,|sum,m|sum.checked_add(m.size).context("Auswahlgröße übergelaufen"))?;
            ensure!(total<=512*1024*1024,"Diagnose maximal 512 MiB gespeicherte Zusatzmods");
            let paths=core::modpacks::checked_paths(&resolved.mod_root,pack)?;Ok((lock,resolved,paths))
        }).await.context("Gespeicherte Zusatzmods nicht lesbar")??;
        let mut metadata=Vec::new();
        for (artifact,file_path) in resolved.pack.mods.iter().zip(paths) {
            let file=tokio::fs::File::open(file_path).await?;
            let mut bytes=Vec::new();file.take(128*1024*1024+1).read_to_end(&mut bytes).await?;
            ensure!(bytes.len() as u64==artifact.size && core::sha256(&bytes)==artifact.sha256,"Zusatzmod seit Auswahl verändert: {}",artifact.file);
            let raw=liquidlauncher_minecraft::utils::zip_entry_limited(std::io::Cursor::new(bytes),"fabric.mod.json",256*1024).await?;
            metadata.push(core::modpacks::dependencies::Metadata{artifact:artifact.clone(),value:serde_json::from_slice(&raw)?});
        }
        tokio::task::spawn_blocking(move || -> Result<_> {
            let _lock=lock;
            let fresh=if selected {core::modpacks::instances::resolve_expected(&path,expected.as_deref())?} else {core::modpacks::instances::resolve_standard(&path)?};
            ensure!(fresh==resolved,"Spielinstanz oder gespeicherte Auswahl während Diagnose verändert; erneut prüfen");
            core::modpacks::checked_paths(&resolved.mod_root,&resolved.pack)?;
            Ok((core::modpacks::dependencies::analyze(&resolved.pack,&metadata)?,resolved.instance_id))
        }).await.context("Abhängigkeitsdiagnose fehlgeschlagen")?
    }.await
}
#[tauri::command]
async fn nova_modpack_dependencies(state:State<'_,NovaState>)->Result<core::modpacks::dependencies::Report,String> {
    require_pack_target()?;
    let _busy=Busy::enter(&state).map_err(error)?;
    diagnose_dependencies(root().map_err(error)?,false,None).await.map(|(report,_)|report).map_err(error)
}
#[tauri::command]
async fn nova_instance_dependencies(state:State<'_,NovaState>,expected_instance_id:Option<String>)->Result<core::modpacks::dependencies::ContextReport,String> {
    require_pack_target()?;
    let _busy=Busy::enter(&state).map_err(error)?;
    let (report,id)=diagnose_dependencies(root().map_err(error)?,true,expected_instance_id).await.map_err(error)?;
    core::modpacks::dependencies::contextualize(report,id).map_err(error)
}
#[tauri::command]
async fn nova_modrinth_collection_list(state:State<'_,NovaState>)->Result<Vec<core::modrinth::collections::Entry>,String> {
    require_pack_target()?;
    let _busy=Busy::enter(&state).map_err(error)?;let path=root().map_err(error)?;
    tokio::task::spawn_blocking(move || {let _lock=core::acquire(&path)?;core::modrinth::collections::list(&path)}).await.map_err(|_|"Sammlungsbibliothek nicht lesbar".to_owned())?.map_err(error)
}
#[tauri::command]
async fn nova_modrinth_collection_save(state:State<'_,NovaState>,name:String,selections:Vec<core::modrinth::selection::Choice>,confirmed:bool)->Result<String,String> {
    require_pack_target()?;
    let _busy=Busy::enter(&state).map_err(error)?;let path=root().map_err(error)?;
    tokio::task::spawn_blocking(move || {let _lock=core::acquire(&path)?;core::modrinth::collections::save(&path,name,selections,confirmed)}).await.map_err(|_|"Sammlung nicht gespeichert".to_owned())?.map_err(error)
}
#[tauri::command]
async fn nova_modrinth_collection_load(state:State<'_,NovaState>,id:String)->Result<core::modrinth::collections::Saved,String> {
    require_pack_target()?;
    let _busy=Busy::enter(&state).map_err(error)?;let path=root().map_err(error)?;
    tokio::task::spawn_blocking(move || {let _lock=core::acquire(&path)?;core::modrinth::collections::read(&path,&id)}).await.map_err(|_|"Sammlung nicht geladen".to_owned())?.map_err(error)
}
#[tauri::command]
async fn nova_modrinth_collection_remove(state:State<'_,NovaState>,id:String,confirmed:bool)->Result<(),String> {
    require_pack_target()?;
    let _busy=Busy::enter(&state).map_err(error)?;let path=root().map_err(error)?;
    tokio::task::spawn_blocking(move || {let _lock=core::acquire(&path)?;core::modrinth::collections::remove(&path,&id,confirmed)}).await.map_err(|_|"Sammlung nicht entfernt".to_owned())?.map_err(error)
}
#[tauri::command]
async fn nova_modrinth_collection_import_preview(state:State<'_,NovaState>,text:String)->Result<core::modrinth::collections::ImportPreview,String> {
    require_pack_target()?;
    let _busy=Busy::enter(&state).map_err(error)?;
    core::modrinth::collections::preview_import(&text).map_err(error)
}
#[tauri::command]
async fn nova_modrinth_collection_import(state:State<'_,NovaState>,text:String,expected_id:String,confirmed:bool)->Result<String,String> {
    require_pack_target()?;
    let _busy=Busy::enter(&state).map_err(error)?;let path=root().map_err(error)?;
    tokio::task::spawn_blocking(move || {let _lock=core::acquire(&path)?;core::modrinth::collections::import(&path,&text,&expected_id,confirmed)}).await.map_err(|_|"Sammlung nicht importiert".to_owned())?.map_err(error)
}
#[tauri::command]
async fn nova_modrinth_search(state: State<'_, NovaState>, query: String, consent: bool) -> Result<Vec<core::modrinth::Hit>, String> {
    require_pack_target()?;
    modrinth_action(&state, consent, core::modrinth::search(&query)).await
}
#[tauri::command]
async fn nova_modrinth_versions(state: State<'_, NovaState>, project_id: Option<String>, version_id: Option<String>, consent: bool) -> Result<core::modrinth::Versions, String> {
    require_pack_target()?;
    modrinth_action(&state, consent, core::modrinth::version_choices(project_id.as_deref(), version_id.as_deref())).await
}
#[tauri::command]
async fn nova_modrinth_local(state: State<'_, NovaState>) -> Result<Vec<core::modrinth::updates::Local>, String> {
    require_pack_target()?;
    let _busy = Busy::enter(&state).map_err(error)?; let path = root().map_err(error)?;
    tokio::task::spawn_blocking(move || -> Result<_> {
        let _lock = core::acquire(&path)?; core::modrinth::updates::local(&path)
    }).await.context("Lokale Herkunft konnte nicht geprüft werden").map_err(error)?.map_err(error)
}
#[tauri::command]
async fn nova_modrinth_updates(state: State<'_, NovaState>, files: Vec<String>, consent: bool) -> Result<Vec<core::modrinth::updates::Update>, String> {
    require_pack_target()?;
    modrinth_action(&state, consent, async {
        let path = root()?;
        let (lock, receipts) = tokio::task::spawn_blocking(move || -> Result<_> {
            let lock = core::acquire(&path)?; let receipts = core::modrinth::updates::selected(&path, &files)?; Ok((lock, receipts))
        }).await.context("Lokale Herkunftsvorprüfung fehlgeschlagen")??;
        let _lock = lock;
        core::modrinth::updates::check(receipts).await
    }).await
}
// Entirely offline: no receipt is treated as a signed API identity. Primary Fabric
// IDs and the FULL proposed selection are checked under one instance lease.
async fn inspect_replacement(path: PathBuf, old_file: String, new_file: String) -> Result<(fs::File, core::modrinth::replacement::Preview)> {
    let base = path.clone();
    let (lock, preview) = tokio::task::spawn_blocking(move || -> Result<_> {
        let lock = core::acquire(&base)?;
        Ok((lock, core::modrinth::replacement::preview(&base, &old_file, &new_file)?))
    }).await.context("Versionswechsel konnte nicht geprüft werden")??;
    let mut metadata = Vec::new();
    for artifact in [&preview.old, &preview.new] {
        let file = tokio::fs::File::open(core::modpacks::directory(&path).join(&artifact.file)).await?;
        let bytes = liquidlauncher_minecraft::utils::zip_entry_limited(file, "fabric.mod.json", 256 * 1024).await?;
        metadata.push(serde_json::from_slice::<serde_json::Value>(&bytes)?);
    }
    core::modrinth::replacement::same_identity(&metadata[0], &metadata[1])?;
    let paths = preview.after.mods.iter().map(|m| core::modpacks::directory(&path).join(&m.file)).collect::<Vec<_>>();
    check_extra_mods(&paths).await?;
    Ok((lock, preview))
}
#[tauri::command]
async fn nova_modrinth_replacement_preview(state: State<'_, NovaState>, old_file: String, new_file: String) -> Result<core::modrinth::replacement::Preview, String> {
    require_pack_target()?;
    let _busy = Busy::enter(&state).map_err(error)?;
    let (_lock, preview) = inspect_replacement(root().map_err(error)?, old_file, new_file).await.map_err(error)?;
    Ok(preview)
}
#[derive(Serialize)]
struct ReplacedMod { backup_id: String, catalog: core::modpacks::Catalog }
#[tauri::command]
async fn nova_modrinth_replacement_apply(state: State<'_, NovaState>, old_file: String, new_file: String, source_sha256: String, confirmed: bool) -> Result<ReplacedMod, String> {
    require_pack_target()?;
    let _busy = Busy::enter(&state).map_err(error)?;
    if !confirmed { return Err("Versionswechsel ausdrücklich bestätigen".into()); }
    let path = root().map_err(error)?;
    let (lock, _) = inspect_replacement(path.clone(), old_file.clone(), new_file.clone()).await.map_err(error)?;
    tokio::task::spawn_blocking(move || -> Result<_> {
        let _lock = lock;
        let backup_id = core::modrinth::replacement::commit(&path, &old_file, &new_file, &source_sha256, confirmed)?;
        Ok(ReplacedMod {backup_id, catalog: core::modpacks::catalog(&path)?})
    }).await.context("Versionswechsel konnte nicht gespeichert werden").map_err(error)?.map_err(error)
}
#[derive(Serialize)]
struct PreparedModrinth { archive_path: String, preview: core::modpacks::mrpack::Preview, managed_dependencies: Vec<String> }
#[tauri::command]
async fn nova_modrinth_prepare(state: State<'_, NovaState>, project_id: String, version_id: String, source_sha256: String, acknowledge_dependencies: bool, consent: bool) -> Result<PreparedModrinth, String> {
    require_pack_target()?;
    modrinth_action(&state, consent, async {
        let version = core::modrinth::selected(&project_id, &version_id, &source_sha256).await?;
        let bytes = core::modrinth::index(&version, acknowledge_dependencies)?.into_bytes();
        prepare_modrinth_archive(bytes, format!("{project_id}-{version_id}-{source_sha256}.mrpack"), Vec::new()).await
    }).await
}
#[tauri::command]
async fn nova_modrinth_prepare_set(state: State<'_, NovaState>, selections: Vec<core::modrinth::selection::Choice>, consent: bool) -> Result<PreparedModrinth, String> {
    require_pack_target()?;
    modrinth_action(&state, consent, async {
        let draft = core::modrinth::selection::prepare(selections).await?;
        prepare_modrinth_archive(draft.bytes, format!("selection-{}.mrpack", draft.source_sha256), draft.managed_dependencies).await
    }).await
}
async fn prepare_modrinth_archive(bytes: Vec<u8>, filename: String, managed_dependencies: Vec<String>) -> Result<PreparedModrinth> {
    ensure!(filename.len() <= 128 && filename.ends_with(".mrpack") && filename.bytes().all(|b| b.is_ascii_alphanumeric() || b"-.".contains(&b)), "Ungültiger Entwurfsname");
        let path = root()?; let lock_path = path.clone();
        let (lock, target) = tokio::task::spawn_blocking(move || -> Result<_> {
            let lock = core::acquire(&lock_path)?;
            let directory = lock_path.join("modrinth-packs"); core::regular_path(&directory)?; fs::create_dir_all(&directory)?;
            let target = directory.join(filename); core::regular_path(&target)?;
            if !target.try_exists()? { ensure!(fs::read_dir(&directory)?.take(65).count() < 64, "Maximal 64 vorbereitete Modrinth-Archive; Ordner manuell prüfen"); }
            Ok((lock, target))
        }).await.context("Modrinth-Entwurf konnte nicht vorbereitet werden")??;
        let _lock = lock;
        if target.try_exists()? {
            let metadata = fs::symlink_metadata(&target)?;
            ensure!(metadata.is_file() && metadata.len() <= 64 * 1024 * 1024, "Vorbereiteter Entwurf ist keine reguläre begrenzte Datei");
            let (old, names) = liquidlauncher_minecraft::utils::zip_index_with_names(tokio::fs::File::open(&target).await?, "modrinth.index.json", core::modpacks::mrpack::MAX_INDEX).await?;
            ensure!(old == bytes && names == ["modrinth.index.json"], "Vorbereiteter Entwurf verändert; nicht überschrieben");
        } else {
            let temporary = tempfile::NamedTempFile::new_in(target.parent().context("Fehlender Entwurfsordner")?)?;
            liquidlauncher_minecraft::utils::write_modrinth_index(tokio::fs::File::from_std(temporary.reopen()?), &bytes).await?;
            temporary.as_file().sync_all()?;
            temporary.persist_noclobber(&target).map_err(|e| e.error)?;
        }
        let archive_path = target.display().to_string();
        tokio::task::spawn_blocking(move || -> Result<_> {
            let _lock = _lock;
            Ok(PreparedModrinth { archive_path, managed_dependencies, preview: core::modpacks::mrpack::preview(&path, &bytes, &["modrinth.index.json".into()])? })
        }).await.context("Modrinth-Entwurf konnte nicht geprüft werden")?
}

// The same bounded archive read and root lease serve preview and download. A
// download always rereads/revalidates the archive rather than trusting the UI.
async fn mrpack_open(path: PathBuf, archive_path: String) -> Result<(fs::File, fs::File)> {
    tokio::task::spawn_blocking(move || -> Result<_> {
        let lock = core::acquire(&path)?;
        ensure!(!archive_path.is_empty() && archive_path.len() <= 4096 && !archive_path.chars().any(char::is_control), "Ungültiger Archivpfad");
        let archive = PathBuf::from(archive_path);
        ensure!(archive.is_absolute() && archive.extension().is_some_and(|e| e == "mrpack"), "Absoluten Pfad zu einer .mrpack-Datei angeben");
        core::regular_path(&archive)?;
        let metadata = fs::symlink_metadata(&archive)?;
        ensure!(metadata.is_file() && metadata.len() <= 64 * 1024 * 1024, "Nur reguläre .mrpack-Dateien bis 64 MiB unterstützt");
        let file = fs::File::open(archive)?;
        ensure!(file.metadata()?.is_file() && file.metadata()?.len() <= 64 * 1024 * 1024, "Ungültiges Archiv");
        Ok((lock, file))
    }).await.context("Archivprüfung fehlgeschlagen")?
}
async fn mrpack_input(path: PathBuf, archive_path: String) -> Result<(fs::File, Vec<u8>, Vec<String>)> {
    let (lock, file) = mrpack_open(path, archive_path).await?;
    let (bytes, names) = liquidlauncher_minecraft::utils::zip_index_with_names(
        tokio::fs::File::from_std(file), "modrinth.index.json", core::modpacks::mrpack::MAX_INDEX).await?;
    Ok((lock, bytes, names))
}
#[tauri::command]
async fn nova_mrpack_preview(state: State<'_, NovaState>, archive_path: String) -> Result<core::modpacks::mrpack::Preview, String> {
    require_pack_target()?;
    let _busy = Busy::enter(&state).map_err(error)?;
    let path = root().map_err(error)?;
    async {
        let (lock, bytes, names) = mrpack_input(path.clone(), archive_path).await?;
        tokio::task::spawn_blocking(move || {
            let _lock = lock;
            core::modpacks::mrpack::preview(&path, &bytes, &names)
        }).await.context("Lokale Modpackprüfung fehlgeschlagen")?
    }.await.map_err(error)
}
async fn override_input(path: PathBuf, archive: String) -> Result<(fs::File, Vec<u8>, Vec<core::modpacks::mrpack::overrides::Payload>)> {
    let (lock, file) = mrpack_open(path, archive).await?;
    let entries = tokio::time::timeout(std::time::Duration::from_secs(60), liquidlauncher_minecraft::utils::zip_payloads_limited(tokio::fs::File::from_std(file))).await.context("Override-Archivprüfung nach 60 Sekunden abgebrochen")??;
    let index = entries.iter().find(|p| p.name == "modrinth.index.json").context("Modrinth-Index fehlt")?.bytes.clone();
    ensure!(index.len() <= core::modpacks::mrpack::MAX_INDEX, "Modrinth-Index zu groß");
    let payloads = entries.into_iter().map(|p| core::modpacks::mrpack::overrides::Payload {name:p.name,bytes:p.bytes}).collect();
    Ok((lock,index,payloads))
}
#[tauri::command]
async fn nova_mrpack_overrides_preview(state: State<'_, NovaState>, archive_path: String) -> Result<core::modpacks::mrpack::overrides::Preview, String> {
    require_pack_target()?;
    let _busy = Busy::enter(&state).map_err(error)?; let path = root().map_err(error)?;
    async {
        let (lock,index,payloads) = override_input(path.clone(),archive_path).await?;
        tokio::task::spawn_blocking(move || {let _lock=lock;core::modpacks::mrpack::overrides::preview(&path,&index,&payloads)}).await.context("Override-Vorschau fehlgeschlagen")?
    }.await.map_err(error)
}
#[tauri::command]
async fn nova_mrpack_overrides_prepare(state: State<'_, NovaState>, archive_path: String, source_sha256: String, confirmed: bool) -> Result<core::modpacks::mrpack::overrides::Prepared, String> {
    require_pack_target()?;
    let _busy = Busy::enter(&state).map_err(error)?;
    if !confirmed {return Err("Isolierte Override-Vorbereitung ausdrücklich bestätigen".into());}
    let path = root().map_err(error)?;
    async {
        let (lock,index,payloads) = override_input(path.clone(),archive_path).await?;
        tokio::task::spawn_blocking(move || {let _lock=lock;core::modpacks::mrpack::overrides::prepare(&path,&index,&payloads,&source_sha256,confirmed)}).await.context("Override-Vorbereitung fehlgeschlagen")?
    }.await.map_err(error)
}
// Pack instances have independent mod copies and game directories. All mutation
// commands share Busy/root lease with launch and do not imply network permission.
#[tauri::command]
async fn nova_pack_instances(state: State<'_, NovaState>) -> Result<core::modpacks::instances::Catalog, String> {
    require_pack_target()?;
    let _busy=Busy::enter(&state).map_err(error)?;
    let path=root().map_err(error)?;
    tokio::task::spawn_blocking(move || {let _lock=core::acquire(&path)?;core::modpacks::instances::catalog(&path)}).await.map_err(|_| "Instanzliste fehlgeschlagen".to_owned())?.map_err(error)
}
#[tauri::command]
async fn nova_pack_instance_select(state: State<'_, NovaState>, id: Option<String>) -> Result<(), String> {
    require_pack_target()?;
    let _busy=Busy::enter(&state).map_err(error)?;
    let path=root().map_err(error)?;
    tokio::task::spawn_blocking(move || {let _lock=core::acquire(&path)?;core::modpacks::instances::select(&path,id.as_deref())}).await.map_err(|_| "Instanzauswahl fehlgeschlagen".to_owned())?.map_err(error)
}
#[tauri::command]
async fn nova_pack_instance_archive(state: State<'_, NovaState>, id: String, confirmed: bool) -> Result<core::modpacks::instances::Entry, String> {
    require_pack_target()?;
    let _busy=Busy::enter(&state).map_err(error)?;let path=root().map_err(error)?;
    tokio::task::spawn_blocking(move || {let _lock=core::acquire(&path)?;core::modpacks::instances::archive(&path,&id,confirmed)}).await.map_err(|_| "Archivierung fehlgeschlagen".to_owned())?.map_err(error)
}
#[tauri::command]
async fn nova_pack_instance_restore(state: State<'_, NovaState>, id: String, confirmed: bool) -> Result<core::modpacks::instances::Entry, String> {
    require_pack_target()?;
    let _busy=Busy::enter(&state).map_err(error)?;let path=root().map_err(error)?;
    tokio::task::spawn_blocking(move || {let _lock=core::acquire(&path)?;core::modpacks::instances::restore(&path,&id,confirmed)}).await.map_err(|_| "Wiederherstellung fehlgeschlagen".to_owned())?.map_err(error)
}
#[tauri::command]
async fn nova_pack_instance_sources(state: State<'_, NovaState>, archive_path: String) -> Result<core::modpacks::instances::Sources, String> {
    require_pack_target()?;
    let _busy=Busy::enter(&state).map_err(error)?;
    let path=root().map_err(error)?;
    async {
        let (lock,index,payloads)=override_input(path.clone(),archive_path).await?;
        tokio::task::spawn_blocking(move || {let _lock=lock;core::modpacks::instances::sources(&path,&index,&payloads)}).await.context("Packquellenprüfung fehlgeschlagen")?
    }.await.map_err(error)
}
#[tauri::command]
async fn nova_pack_instance_download(window: Window, state: State<'_, NovaState>, archive_path: String, source_sha256: String, files: Vec<String>, consent: bool) -> Result<core::modpacks::instances::Sources, String> {
    require_pack_target()?;
    require_network().map_err(error)?;
    let _busy=Busy::enter(&state).map_err(error)?;
    if !consent {return Err("Download benötigt ausdrückliche Zustimmung zur Modrinth-Datenverbindung".into());}
    let path=root().map_err(error)?;
    let (sender,cancelled)=oneshot::channel();*state.cancel_work.lock().unwrap()=Some(sender);
    let result=tokio::select! {
        result=async {
            let (lock,index,payloads)=override_input(path.clone(),archive_path).await?;
            let check_root=path.clone();
            let (lock,index,payloads,transfers)=tokio::task::spawn_blocking(move || -> Result<_> {
                let transfers=core::modpacks::mrpack::download::instance_transfers(&check_root,&index,&payloads,&source_sha256,&files)?;
                Ok((lock,index,payloads,transfers))
            }).await.context("Packdownload-Vorprüfung fehlgeschlagen")??;
            let _lock=lock;
            #[cfg(debug_assertions)]
            if std::env::var_os("NOVA_NATIVE_SMOKE_DIR").is_some() && !cdn_smoke::download_allowed()? {anyhow::bail!("Native smoke test: Modrinth network disabled");}
            let client=core::modpacks::mrpack::download::client()?;
            for transfer in transfers.mods {
                let _=window.emit("nova-log",format!("Packquelle herunterladen und prüfen: {} (keine Installation/Auswahl)",transfer.file));
                let staged=core::modpacks::mrpack::download::stage(&path,&client,&transfer).await?;
                check_extra_mods(&[staged.path().to_owned()]).await?;
                staged.publish(&path)?;
            }
            for transfer in transfers.data {
                let _=window.emit("nova-log",format!("Pack-ZIP nur in inaktiven Cache laden und hashen: {}",transfer.file));
                core::modpacks::mrpack::data::stage(&path,&client,&transfer).await?;
            }
            tokio::task::spawn_blocking(move || {let _lock=_lock;core::modpacks::instances::sources(&path,&index,&payloads)}).await.context("Packdownload-Nachprüfung fehlgeschlagen")?
        } => result.map_err(error),
        _=cancelled => Err("Download abgebrochen. Bereits vollständig geprüfte JARs/ZIPs bleiben deaktiviert; laufende Teildatei wird verworfen. Keine Packinstallation/Auswahl.".into()),
    };
    *state.cancel_work.lock().unwrap()=None;result
}
#[tauri::command]
async fn nova_pack_instance_options_preview(state: State<'_, NovaState>, archive_path: String, optional_files: Vec<String>) -> Result<core::modpacks::instances::Choice, String> {
    require_pack_target()?;
    let _busy=Busy::enter(&state).map_err(error)?;
    let path=root().map_err(error)?;
    async {
        let (lock,index,payloads)=override_input(path.clone(),archive_path).await?;
        tokio::task::spawn_blocking(move || {let _lock=lock;core::modpacks::instances::preview_options(&path,&index,&payloads,&optional_files)}).await.context("Optionale Instanzvorschau fehlgeschlagen")?
    }.await.map_err(error)
}
#[tauri::command]
async fn nova_pack_instance_options_install(state: State<'_, NovaState>, archive_path: String, source_sha256: String, plan_sha256: String, optional_files: Vec<String>, confirmed: bool) -> Result<core::modpacks::instances::Entry, String> {
    require_pack_target()?;
    let _busy=Busy::enter(&state).map_err(error)?;
    if !confirmed {return Err("Isolierte Packinstallation ausdrücklich bestätigen".into());}
    let path=root().map_err(error)?;
    async {
        let (lock,index,payloads)=override_input(path.clone(),archive_path).await?;
        let check_root=path.clone();
        let (lock,index,payloads,paths,optional_files,source_sha256,plan_sha256)=tokio::task::spawn_blocking(move || -> Result<_> {
            let choice=core::modpacks::instances::preview_options(&check_root,&index,&payloads,&optional_files)?;
            ensure!(choice.plan.overrides.source_sha256==source_sha256 && choice.plan_sha256==plan_sha256,"Packinhalt/Modauswahl seit Vorschau verändert");
            let paths=core::modpacks::checked_paths(&check_root,&choice.plan.pack)?;
            Ok((lock,index,payloads,paths,optional_files,source_sha256,plan_sha256))
        }).await??;
        check_extra_mods(&paths).await?;
        tokio::task::spawn_blocking(move || {let _lock=lock;core::modpacks::instances::install_options(&path,&index,&payloads,&source_sha256,&plan_sha256,&optional_files,true)}).await.context("Optionale Instanzinstallation fehlgeschlagen")?
    }.await.map_err(error)
}
#[tauri::command]
async fn nova_pack_instance_preview(state: State<'_, NovaState>, archive_path: String) -> Result<core::modpacks::instances::Plan, String> {
    require_pack_target()?;
    let _busy=Busy::enter(&state).map_err(error)?;
    let path=root().map_err(error)?;
    async {
        let (lock,index,payloads)=override_input(path.clone(),archive_path).await?;
        tokio::task::spawn_blocking(move || {let _lock=lock;core::modpacks::instances::preview(&path,&index,&payloads)}).await.context("Instanzvorschau fehlgeschlagen")?
    }.await.map_err(error)
}
#[tauri::command]
async fn nova_pack_instance_install(state: State<'_, NovaState>, archive_path: String, source_sha256: String, confirmed: bool) -> Result<core::modpacks::instances::Entry, String> {
    require_pack_target()?;
    let _busy=Busy::enter(&state).map_err(error)?;
    let path=root().map_err(error)?;
    async {
        let (lock,index,payloads)=override_input(path.clone(),archive_path).await?;
        let check_root=path.clone();
        let (lock,index,payloads,paths)=tokio::task::spawn_blocking(move || -> Result<_> {
            let plan=core::modpacks::instances::preview(&check_root,&index,&payloads)?;
            let paths=core::modpacks::checked_paths(&check_root,&plan.pack)?;
            Ok((lock,index,payloads,paths))
        }).await??;
        check_extra_mods(&paths).await?;
        tokio::task::spawn_blocking(move || {let _lock=lock;core::modpacks::instances::install(&path,&index,&payloads,&source_sha256,confirmed)}).await.context("Instanzinstallation fehlgeschlagen")?
    }.await.map_err(error)
}
#[tauri::command]
async fn nova_mrpack_download(window: Window, state: State<'_, NovaState>, archive_path: String, source_sha256: String, files: Vec<String>, consent: bool) -> Result<core::modpacks::mrpack::Preview, String> {
    require_pack_target()?;
    require_network().map_err(error)?;
    let _busy = Busy::enter(&state).map_err(error)?;
    if !consent { return Err("Download benötigt ausdrückliche Zustimmung zur Modrinth-Datenverbindung".into()); }
    let path = root().map_err(error)?;
    let (sender, cancelled) = oneshot::channel(); *state.cancel_work.lock().unwrap() = Some(sender);
    let result = tokio::select! {
        result = async {
            let (lock, bytes, names) = mrpack_input(path.clone(), archive_path).await?;
            let plan_root = path.clone();
            let (lock, bytes, names, transfers) = tokio::task::spawn_blocking(move || -> Result<_> {
                let transfers = core::modpacks::mrpack::download::plan(&plan_root, &bytes, &names, &source_sha256, &files)?;
                Ok((lock, bytes, names, transfers))
            }).await.context("Downloadvorprüfung fehlgeschlagen")??;
            let _lock = lock;
            #[cfg(debug_assertions)]
            if std::env::var_os("NOVA_NATIVE_SMOKE_DIR").is_some() && !(cdn_smoke::download_allowed()? || live_replacement_smoke::download_allowed()?) { anyhow::bail!("Native smoke test: Modrinth network disabled"); }
            let client = core::modpacks::mrpack::download::client()?;
            for transfer in transfers {
                let _ = window.emit("nova-log", format!("Modrinth-Download prüfen: {} (bleibt deaktiviert)", transfer.file));
                let staged = core::modpacks::mrpack::download::stage(&path, &client, &transfer).await?;
                check_extra_mods(&[staged.path().to_owned()]).await?;
                staged.publish(&path)?;
            }
            // Keep the OS lease through the final scan, including on cancellation.
            tokio::task::spawn_blocking(move || {
                let _lock = _lock;
                core::modpacks::mrpack::preview(&path, &bytes, &names)
            }).await.context("Downloadnachprüfung fehlgeschlagen")?
        } => result.map_err(error),
        _ = cancelled => Err("Download abgebrochen. Vollständig geprüfte Dateien bleiben deaktiviert erhalten; laufende Teildatei wird verworfen. Aktive Auswahl unverändert.".into()),
    };
    *state.cancel_work.lock().unwrap() = None;
    result
}
enum ModpackInput { Json(String), Saved(String) }
async fn activate_modpack(path: PathBuf, input: ModpackInput) -> Result<core::modpacks::Catalog> {
    let lock_path = path.clone();
    let (_lock, pack, paths) = tokio::task::spawn_blocking(move || -> Result<_> {
        let lock = core::acquire(&lock_path)?;
        let pack = match input {
            ModpackInput::Json(text) => core::modpacks::parse(&text)?,
            ModpackInput::Saved(id) => core::modpacks::library::read(&lock_path, &id)?,
        };
        let paths = core::modpacks::checked_paths(&lock_path, &pack)?; Ok((lock, pack, paths))
    }).await.context("Modprüfung fehlgeschlagen")??;
    check_extra_mods(&paths).await?;
    tokio::task::spawn_blocking(move || -> Result<_> {
        // The File lock is retained across snapshot read, hash/metadata checks and commit.
        let _lock = _lock;
        core::modpacks::apply(&path, &pack)?; core::modpacks::catalog(&path)
    }).await.context("Modpack konnte nicht gespeichert werden")?
}
#[tauri::command]
async fn nova_modpack_apply(state: State<'_, NovaState>, manifest: String) -> Result<core::modpacks::Catalog, String> {
    require_pack_target()?;
    let _busy = Busy::enter(&state).map_err(error)?;
    activate_modpack(root().map_err(error)?, ModpackInput::Json(manifest)).await.map_err(error)
}
#[tauri::command]
async fn nova_modpack_library_load(state: State<'_, NovaState>, id: String) -> Result<core::modpacks::Catalog, String> {
    require_pack_target()?;
    let _busy = Busy::enter(&state).map_err(error)?;
    activate_modpack(root().map_err(error)?, ModpackInput::Saved(id)).await.map_err(error)
}
#[tauri::command]
async fn nova_modpack_library_save(state: State<'_, NovaState>) -> Result<core::modpacks::Catalog, String> {
    require_pack_target()?;
    let _busy = Busy::enter(&state).map_err(error)?;
    let path = root().map_err(error)?;
    tokio::task::spawn_blocking(move || -> Result<_> {
        let _lock = core::acquire(&path)?;
        core::modpacks::library::save(&path, &core::modpacks::read(&path)?)?;
        core::modpacks::catalog(&path)
    }).await.map_err(|_| "Bibliothek konnte nicht gespeichert werden".to_owned())?.map_err(error)
}
#[tauri::command]
async fn nova_modpack_library_export(state: State<'_, NovaState>, id: String) -> Result<String, String> {
    require_pack_target()?;
    let _busy = Busy::enter(&state).map_err(error)?;
    let path = root().map_err(error)?;
    tokio::task::spawn_blocking(move || -> Result<_> {
        let _lock = core::acquire(&path)?;
        Ok(serde_json::to_string_pretty(&core::modpacks::library::read(&path, &id)?)?)
    }).await.map_err(|_| "Bibliothek konnte nicht gelesen werden".to_owned())?.map_err(error)
}
#[tauri::command]
async fn nova_modpack_library_remove(state: State<'_, NovaState>, id: String, confirmed: bool) -> Result<core::modpacks::Catalog, String> {
    require_pack_target()?;
    let _busy = Busy::enter(&state).map_err(error)?;
    if !confirmed { return Err("Entfernen des Bibliothekseintrags muss ausdrücklich bestätigt werden".into()); }
    let path = root().map_err(error)?;
    tokio::task::spawn_blocking(move || -> Result<_> {
        let _lock = core::acquire(&path)?;
        core::modpacks::library::remove(&path, &id)?;
        core::modpacks::catalog(&path)
    }).await.map_err(|_| "Bibliothekseintrag konnte nicht entfernt werden".to_owned())?.map_err(error)
}
#[tauri::command]
fn nova_modpack_folder(state: State<NovaState>) -> Result<(), String> {
    require_pack_target()?;
    (|| -> Result<()> {
        let _busy = Busy::enter(&state)?; let path = root()?; let _lock = core::acquire(&path)?;
        let dir = core::modpacks::directory(&path); core::regular_path(&dir)?; fs::create_dir_all(&dir)?;
        tauri_plugin_opener::open_path(dir.display().to_string(), None::<&str>)?; Ok(())
    })().map_err(error)
}

#[tauri::command]
fn nova_system_memory() -> Result<u64, String> {
    liquidlauncher_minecraft::utils::sys_memory().map(|bytes| (bytes/(1024*1024)).min(32768)).map_err(error)
}
#[tauri::command]
fn nova_open_project() -> Result<(), String> {
    tauri_plugin_opener::open_url("https://github.com/LeoGoettlinger/Unknown-Nova", None::<&str>).map_err(|_| "Project page could not be opened".to_owned())
}

#[derive(Serialize)]
struct Summary { name: String, microsoft: bool }
fn summary(account: &MinecraftAccount) -> Summary {
    Summary { name: account.get_username().to_owned(), microsoft: matches!(account, MinecraftAccount::MsaAccount { .. }) }
}
#[derive(Serialize)]
struct Status { minecraft:String, fabric_loader:String, modpacks_supported:bool, launcher_version: String, data_path: String, installed: Option<core::Installed>, account: Option<Summary>, settings: Settings, self_update_configured: bool, preview_channel: bool }
#[tauri::command]
fn nova_status(state: State<NovaState>) -> Result<Status, String> {
    (|| -> Result<_> {
        let path = root()?;
        let mut current_settings = settings()?;
        current_settings.offline_mode = offline_mode()?;
        Ok(Status { minecraft:selected_target()?.minecraft().into(),fabric_loader:selected_target()?.loader().into(),modpacks_supported:selected_target()?==core::targets::Target::Mc26_2,preview_channel: preview_channel(), launcher_version: crate::LAUNCHER_VERSION.into(), data_path: path.display().to_string(), installed: checked_installed(&path)?, account: state.account.lock().unwrap().as_ref().map(summary), settings: current_settings, self_update_configured: option_env!("NOVA_UPDATER_PUBLIC_KEY").is_some_and(|s| !s.is_empty()) })
    })().map_err(error)
}
#[tauri::command]
fn nova_settings(value: Settings, state: State<NovaState>) -> Result<(), String> {
    (|| -> Result<()> {
        let _busy = Busy::enter(&state)?; let path = root()?; let _lock = core::acquire(&path)?;
        ensure!((2048..=32768).contains(&value.memory_mb), "RAM muss zwischen 2048 und 32768 MiB liegen");
        ensure!(value.java_path.len() <= 4096 && !value.java_path.contains(['\0', '\n', '\r']), "Ungültiger Java-Pfad");
        let target = path.join("settings.json"); core::regular_path(&target)?;
        let mut temp = tempfile::NamedTempFile::new_in(&path)?;
        serde_json::to_writer(&mut temp, &value)?; temp.flush()?; temp.as_file().sync_all()?;
        temp.persist(target).map_err(|e| e.error)?; Ok(())
    })().map_err(error)
}
#[tauri::command]
async fn nova_restore_account(state: State<'_, NovaState>) -> Result<Option<Summary>, String> {
    let _busy = Busy::enter(&state).map_err(error)?;
    let selection = core::profiles::read(&root().map_err(error)?).map_err(error)?;
    let required = matches!(&selection, Some(Selection::Microsoft));
    match selection {
        Some(Selection::None) => {
            *state.account.lock().unwrap() = None; state.remember.store(false, Ordering::SeqCst);
            return Ok(None);
        },
        Some(Selection::Offline { name }) => {
            let account = MinecraftAccount::auth_offline(name);
            let value = summary(&account);
            *state.account.lock().unwrap() = Some(account);
            state.remember.store(false, Ordering::SeqCst);
            return Ok(Some(value));
        },
        Some(Selection::Microsoft) | None => {},
    }
    #[cfg(debug_assertions)]
    if std::env::var_os("NOVA_NATIVE_SMOKE_DIR").is_some() { return Ok(None); }
    let value = tokio::task::spawn_blocking(|| -> Result<Option<String>> {
        match keyring::Entry::new(credential_service()?, "minecraft")?.get_password() {
            Ok(value) => Ok(Some(value)), Err(keyring::Error::NoEntry) => Ok(None), Err(e) => Err(e.into()),
        }
    }).await.map_err(|_| "Kontospeicher nicht erreichbar".to_owned())?.map_err(|_| "OS-Kontospeicher nicht verfügbar. Vorhandenes Konto und Auswahl bleiben unverändert; kein Sitzungs-Fallback.".to_owned())?;
    if let Some(value) = value {
        let account: MinecraftAccount = serde_json::from_str(&value).map_err(|_| "Gespeichertes Konto ungültig; bitte erneut anmelden".to_owned())?;
        let result = summary(&account); *state.account.lock().unwrap() = Some(account); state.remember.store(true, Ordering::SeqCst); return Ok(Some(result));
    }
    if required { return Err("Das ausgewählte Microsoft-Konto fehlt im OS-Kontospeicher; vorhandene Daten unverändert. Bitte Speicher entsperren oder ausdrücklich neu anmelden.".into()); }
    *state.account.lock().unwrap() = None; state.remember.store(false, Ordering::SeqCst);
    Ok(None)
}
#[tauri::command]
async fn nova_offline_profile(state: State<'_, NovaState>, name: String, remember: bool) -> Result<Summary, String> {
    let _busy = Busy::enter(&state).map_err(error)?;
    core::profiles::validate_name(&name).map_err(error)?;
    let path = root().map_err(error)?; let _lock = core::acquire(&path).map_err(error)?;
    // An explicit None preference prevents an older Microsoft session unexpectedly restoring
    // after a deliberately ephemeral local profile. It contains no name or tokens.
    let selection = if remember { Selection::Offline { name: name.clone() } } else { Selection::None };
    core::profiles::select(&path, selection).map_err(error)?;
    let account = MinecraftAccount::auth_offline(name);
    let value = summary(&account); *state.account.lock().unwrap() = Some(account);
    state.remember.store(false, Ordering::SeqCst);
    Ok(value)
}
struct AccountVault(keyring::Entry);
impl persistent_account::Vault for AccountVault {
    fn read(&self) -> Result<Option<String>> {
        match self.0.get_password() { Ok(value) => Ok(Some(value)), Err(keyring::Error::NoEntry) => Ok(None), Err(e) => Err(e.into()) }
    }
    fn write(&self, value: &str) -> Result<()> { self.0.set_password(value)?; Ok(()) }
    fn remove(&self) -> Result<()> {
        match self.0.delete_credential() { Ok(()) | Err(keyring::Error::NoEntry) => Ok(()), Err(e) => Err(e.into()) }
    }
}
async fn persist_account(account: &MinecraftAccount, selection_root: Option<PathBuf>) -> Result<()> {
    let value = serde_json::to_string(account)?;
    tokio::task::spawn_blocking(move || -> Result<()> {
        let vault = AccountVault(keyring::Entry::new(credential_service()?, "minecraft")?);
        persistent_account::commit(&vault, &value, || {
            if let Some(path) = selection_root { core::profiles::select(&path, Selection::Microsoft)?; }
            Ok(())
        })
    }).await.map_err(|_| anyhow::anyhow!("OS-Kontospeicher nicht erreichbar; kein neues Konto aktiviert"))??;
    Ok(())
}
async fn save_account(account: &MinecraftAccount) -> Result<()> { persist_account(account, None).await }
#[tauri::command]
async fn nova_login(window: Window, state: State<'_, NovaState>, remember: bool) -> Result<Summary, String> {
    require_network().map_err(error)?;
    if !remember { return Err("Microsoft-Konten müssen im OS-Kontospeicher bleiben; Anmeldung nur für eine Sitzung wird nicht unterstützt.".into()); }
    let _busy = Busy::enter(&state).map_err(error)?;
    let (cancel, cancelled) = oneshot::channel(); *state.cancel_login.lock().unwrap() = Some(cancel);
    let login = MinecraftAccount::auth_msa_device_code(move |code| {
        let _ = window.emit("nova-device-code", serde_json::json!({ "code": code.user_code, "url": code.verification_uri }));
    });
    let result = tokio::select! { value = login => value.map_err(|_| "Microsoft-Anmeldung fehlgeschlagen oder abgelaufen. Bitte erneut versuchen; keine Passwörter im Launcher eingeben.".to_owned()), _ = cancelled => Err("Anmeldung abgebrochen".to_owned()) };
    *state.cancel_login.lock().unwrap() = None;
    let account = result?;
    let path = root().map_err(error)?; let _lock = core::acquire(&path).map_err(error)?;
    // Persist first; a vault/profile failure must preserve the previous live account and selection.
    persist_account(&account, Some(path)).await.map_err(error)?;
    let result = summary(&account);
    *state.account.lock().unwrap() = Some(account);
    state.remember.store(true, Ordering::SeqCst);
    Ok(result)
}
#[tauri::command]
fn nova_cancel_login(state: State<NovaState>) { if let Some(cancel) = state.cancel_login.lock().unwrap().take() { let _ = cancel.send(()); } }
#[tauri::command]
async fn nova_logout(state: State<'_, NovaState>) -> Result<(), String> {
    let _busy = Busy::enter(&state).map_err(error)?;
    let path = root().map_err(error)?; let _lock = core::acquire(&path).map_err(error)?;
    core::profiles::select(&path, Selection::None).map_err(error)?;
    *state.account.lock().unwrap() = None;
    state.remember.store(false, Ordering::SeqCst);
    #[cfg(debug_assertions)]
    if std::env::var_os("NOVA_NATIVE_SMOKE_DIR").is_some() { return Ok(()); }
    tokio::task::spawn_blocking(|| -> Result<()> {
        match keyring::Entry::new(credential_service()?, "minecraft")?.delete_credential() { Ok(()) | Err(keyring::Error::NoEntry) => Ok(()), Err(e) => Err(e.into()) }
    }).await.map_err(|_| "OS-Kontospeicherfehler".to_owned())?.map_err(|_| "Sitzung beendet. OS-Kontospeicher konnte nicht bereinigt werden; bitte dort den Minecraft-Eintrag entfernen.".to_owned())
}
#[tauri::command]
async fn nova_latest() -> Result<core::Manifest, String> {
    require_network().map_err(error)?;
    #[cfg(debug_assertions)]
    if std::env::var_os("NOVA_NATIVE_SMOKE_DIR").is_some() { return Err("Native smoke test: release network disabled".into()); }
    latest_client(&core::http().map_err(error)?).await.map_err(error)
}
#[tauri::command]
async fn nova_install(window: Window, state: State<'_, NovaState>) -> Result<core::Installed, String> {
    install_client(window, state, false).await
}
#[tauri::command]
async fn nova_repair(window: Window, state: State<'_, NovaState>) -> Result<core::Installed, String> {
    install_client(window, state, true).await
}
async fn install_client(window: Window, state: State<'_, NovaState>, repair: bool) -> Result<core::Installed, String> {
    require_network().map_err(error)?;
    let _busy = Busy::enter(&state).map_err(error)?;
    let path = root().map_err(error)?; let _lock = core::acquire(&path).map_err(error)?;
    let http = core::http().map_err(error)?;
    let (sender, cancelled) = oneshot::channel(); *state.cancel_work.lock().unwrap() = Some(sender);
    let result = tokio::select! {
        result = async {
            #[cfg(debug_assertions)]
            if distribution_game_smoke::active() { return distribution_game_smoke::install(&path,repair).await; }
            let manifest = if repair {
                checked_installed(&path)?.context("Noch keine installierte Version für Reparatur")?.manifest
            } else { latest_client(&http).await? };
            core::install(&path, manifest, &http, |s| { let _ = window.emit("nova-log", s); }).await
        } => result.map_err(error),
        _ = cancelled => Err("Installation abgebrochen. Vorheriger aktiver Stand bleibt erhalten.".into()),
    };
    *state.cancel_work.lock().unwrap() = None;
    result
}
#[derive(Serialize)]
struct FileVerification { managed_files: usize, additional_mods: usize }
#[tauri::command]
async fn nova_verify_files(state: State<'_, NovaState>) -> Result<FileVerification, String> {
    let _busy = Busy::enter(&state).map_err(error)?;
    let path = root().map_err(error)?;
    let (_lock, count, extras) = tokio::task::spawn_blocking(move || -> Result<_> {
        let lock = core::acquire(&path)?;
        let installed = checked_installed(&path)?.context("Noch keine Version installiert")?;
        core::verify(&path, &installed)?;
        let (_, extras) = game_content(&path)?;
        Ok((lock, installed.manifest.files.len(), extras))
    }).await.map_err(|_| "Dateiprüfung fehlgeschlagen".to_owned())?.map_err(error)?;
    check_extra_mods(&extras).await.map_err(error)?;
    Ok(FileVerification { managed_files: count, additional_mods: extras.len() })
}
#[derive(Clone)]
struct Output { window: Window, token: String, signals: Arc<Mutex<core::launch_failure::Signals>> }
impl Output {
    fn log(&self, value: &str) {
        let value = if self.token.len() > 4 { value.replace(&self.token, "[REDACTED]") } else { value.to_owned() };
        let line: String = value.chars().take(8192).collect();
        #[cfg(debug_assertions)]
        if std::env::var_os("NOVA_NATIVE_SMOKE_DIR").is_some()
            && std::env::var("NOVA_NATIVE_SMOKE_PHASE").is_ok_and(|p| (p.starts_with("game-") || p.starts_with("distribution-"))) {
            // Headless CI has no person reading the WebView log; preserve the already
            // redacted output in the isolated test driver's captured stderr as well.
            eprintln!("[game] {line}");
        }
        let _ = self.window.emit("nova-log", line);
    }
}
async fn play(window: Window, state: &NovaState, offline: bool) -> Result<()> {
    let path = root()?; let _lock = core::acquire(&path)?; let preferences = settings()?;
    let offline = offline || offline_mode()?;
    ensure!((2048..=32768).contains(&preferences.memory_mb), "Ungültige RAM-Einstellung");
    let http = core::http()?;
    let installed = if !offline && preferences.auto_update {
        let latest = latest_client(&http).await.context("Updateprüfung fehlgeschlagen. Für die installierte Version ausdrücklich Offline-Start wählen.")?;
        core::install(&path, latest, &http, |s| { let _ = window.emit("nova-log", s); }).await?
    } else { checked_installed(&path)?.context("Noch keine Version installiert")? };
    core::verify(&path, &installed)?;
    let release = core::release_dir(&path, &installed)?;
    let pack_root = path.clone();
    let (game, extra_mods) = tokio::task::spawn_blocking(move || {
        game_content(&pack_root)
    }).await??;
    check_extra_mods(&extra_mods).await?;
    let fabric_bytes=fs::read(release.join("fabric-profile.json"))?;
    let parent_bytes=fs::read(release.join("minecraft-profile.json"))?;
    core::targets::validate_profiles(&installed.manifest,&serde_json::from_slice(&fabric_bytes)?,&serde_json::from_slice(&parent_bytes)?)?;
    let mut profile:VersionProfile=serde_json::from_slice(&fabric_bytes)?;
    profile.merge(serde_json::from_slice(&parent_bytes)?)?;
    let account: MinecraftAccount = {
        let guard = state.account.lock().unwrap();
        serde_json::from_value(serde_json::to_value(guard.as_ref().context("Bitte ein Microsoft-Konto oder lokales Offline-Profil auswählen")?)?)?
    };
    let user_type = if matches!(&account, MinecraftAccount::OfflineAccount { .. }) { "legacy" } else { "msa" };
    let (name, uuid, access_token) = match account {
        MinecraftAccount::MsaAccount { state: auth_state, name, id } => {
            ensure!(state.remember.load(Ordering::SeqCst), "Microsoft-Konto ist nicht dauerhaft gesichert; bitte OS-Kontospeicher entsperren und neu anmelden");
            if offline { (name, id.to_string(), "-".to_owned()) }
            else {
                let manager = JavaAuthManager::from_json(HTTP_CLIENT.clone(), &auth_state).map_err(|_| anyhow::anyhow!("Kontositzung ungültig; bitte neu anmelden"))?;
                let token = manager.minecraft_token().await.map_err(|_| anyhow::anyhow!("Minecraft-Sitzung konnte nicht erneuert werden; bitte neu anmelden"))?;
                let updated = MinecraftAccount::MsaAccount { state: manager.to_json().await?, name: name.clone(), id };
                // Never launch on a refreshed token that failed durable storage.
                save_account(&updated).await.context("Erneuerte Sitzung konnte nicht dauerhaft gespeichert werden; Start abgebrochen, vorheriges Konto unverändert")?;
                *state.account.lock().unwrap() = Some(updated);
                (name, id.to_string(), token.access_token)
            }
        },
        MinecraftAccount::OfflineAccount { name, id } => {
            core::profiles::validate_name(&name)?;
            (name, id.to_string(), "-".to_owned())
        },
    };
    let java_distribution = if preferences.java_path.trim().is_empty() { DistributionSelection::default() } else {
        DistributionSelection::Custom(preferences.java_path.clone())
    };
    // Keep the cached runtime's lease alive, even when offline bypasses background JRE updates.
    let offline_java = if offline && preferences.java_path.trim().is_empty() {
        Some(liquidlauncher_minecraft::java::find_any_java(&path.join("minecraft-cache/runtimes"), 25).await.context("Offline: Java 25 noch nicht installiert")?)
    } else { None };
    let java_distribution = if let Some(java) = &offline_java {
        DistributionSelection::Custom(java.path().to_string_lossy().to_string())
    } else { java_distribution };
    let _offline_guard = offline.then(liquidlauncher_minecraft::utils::OfflineGuard::new);
    let packages: Vec<JavaPackage> = serde_json::from_value(serde_json::to_value(&installed.manifest.java_packages)?)?;
    let separator = if cfg!(windows) { ";" } else { ":" };
    let mods = [release.join("unknown-nova.jar"), release.join("fabric-api.jar")].into_iter()
        .chain(extra_mods).map(|p| p.to_string_lossy().to_string()).collect::<Vec<_>>().join(separator);
    let (sender, receiver) = oneshot::channel(); *state.stop.lock().unwrap() = Some(sender);
    let signals = Arc::new(Mutex::new(core::launch_failure::Signals::default()));
    let output = Output { window, token: access_token.clone(), signals: signals.clone() };
    let jvm_args = vec![format!("-Dfabric.addMods={mods}")];
    #[cfg(debug_assertions)]
    let jvm_args = {
        let mut args = jvm_args;
        if distribution_game_smoke::active() {
            let (probe,more)=distribution_game_smoke::launch_arguments(&path,&installed)?;
            args[0].push_str(separator);args[0].push_str(&probe.to_string_lossy());args.extend(more);
        }
        if std::env::var_os("NOVA_NATIVE_SMOKE_DIR").is_some()
            && std::env::var("NOVA_NATIVE_SMOKE_PHASE").is_ok_and(|p| p == "game-create" || p == "game-restore") {
            ensure!(path.join("launcher-smoke-owned.txt").is_file(), "Missing disposable smoke ownership marker");
            launch_smoke::prepare_phase(&path,&game)?;
            #[cfg(windows)]
            if let Some(opengl) = std::env::var_os("NOVA_SMOKE_OPENGL") {
                let library = PathBuf::from(opengl).canonicalize()?;
                ensure!(library.is_file() && library.file_name().is_some_and(|n| n == "opengl32.dll"), "Invalid CI-only Mesa library");
                args.push(format!("-Dorg.lwjgl.opengl.libname={}", library.display()));
            }
            args.push("-Dorg.lwjgl.util.Debug=true".into());
            args.extend(["-Dunknownnova.launcherSmoke=true".into(), "-Dfabric.development=false".into(),
                "-Dfabric.loader.disableErrorGui=true".into(),
                format!("-Dunknownnova.expectedJar={}", release.join("unknown-nova.jar").display()),
                format!("-Dunknownnova.expectedSha256={}", installed.manifest.files.iter().find(|f| f.name == "unknown-nova.jar").context("Missing Nova artifact")?.sha256)]);
        }
        args
    };
    let parameters = StartParameter {
            window_size: None, launcher_name: "UnknownNovaLauncher", launcher_version: crate::LAUNCHER_VERSION, java_distribution, jvm_args, memory: preferences.memory_mb, auth_player_name: name, auth_uuid: uuid, auth_access_token: access_token, auth_xuid: String::new(), clientid: JAVA_TITLE_ID.to_string(), user_type: user_type.into(), keep_launcher_open: true, concurrent_downloads: 8, vanilla_integration: MinecraftInstallationOptions::default(), language: "de_de".into() };
    let data = LauncherData { on_stdout: |o: &Output, bytes| { o.signals.lock().unwrap().observe(core::launch_failure::Stream::Stdout, bytes); o.log(&String::from_utf8_lossy(bytes)); Ok(()) }, on_stderr: |o: &Output, bytes| { o.signals.lock().unwrap().observe(core::launch_failure::Stream::Stderr, bytes); o.log(&String::from_utf8_lossy(bytes)); Ok(()) }, on_log: |o: &Output, text| { o.log(text); Ok(()) }, on_progress: |o: &Output, update| { let _ = o.window.emit("nova-progress", update); Ok(()) }, on_start: |o: &Output, pid| { o.signals.lock().unwrap().started(); let _ = o.window.emit("nova-running", pid); }, hide_window: |_| {}, data: Box::new(output), terminator: receiver };
    core::regular_path(&game)?;
    // Retain LiquidLauncher's byte counter/sampler for the active Nova UI too.
    let _speed_meter = data.start_speed_meter();
    let result = launcher::launch(&path.join("minecraft-cache"), &game, JavaRequirement { major: 25, preferred: None, packages: &packages }, profile, parameters, data).await;
    drop(offline_java);
    // nova_stop takes this sender; preparation cancellation drops this future instead.
    // Preserve the original error/exit status, enrich only failed, non-user-stopped games.
    let user_stopped = state.stop.lock().unwrap().is_none();
    let hint = signals.lock().unwrap().message(result.is_err(), user_stopped);
    match hint { Some(hint) => result.map_err(|error| error.context(hint)), None => result }
}
#[tauri::command]
async fn nova_play(window: Window, state: State<'_, NovaState>, offline: bool) -> Result<(), String> {
    let _busy = Busy::enter(&state).map_err(error)?;
    let (sender, cancelled) = oneshot::channel(); *state.cancel_work.lock().unwrap() = Some(sender);
    let result = tokio::select! {
        result = play(window, &state, offline) => result.map_err(error),
        _ = cancelled => Err("Spielvorbereitung abgebrochen; bei bereits gestartetem Spiel wird der Kindprozess beendet.".into()),
    };
    *state.cancel_work.lock().unwrap() = None;
    *state.stop.lock().unwrap() = None; result
}
#[tauri::command]
fn nova_cancel_work(state: State<NovaState>) { if let Some(cancel) = state.cancel_work.lock().unwrap().take() { let _ = cancel.send(()); } }
#[tauri::command]
fn nova_stop(state: State<NovaState>) { if let Some(stop) = state.stop.lock().unwrap().take() { let _ = stop.send(()); } }
#[tauri::command]
fn nova_open_microsoft(url: String) -> Result<(), String> {
    let parsed = reqwest::Url::parse(&url).map_err(|_| "Ungültige Microsoft-URL".to_owned())?;
    if parsed.scheme() != "https" || ![Some("www.microsoft.com"), Some("microsoft.com"), Some("login.live.com"), Some("microsoft.com")].contains(&parsed.host_str()) { return Err("Nur offizielle Microsoft-Anmelde-URLs erlaubt".into()); }
    tauri_plugin_opener::open_url(url, None::<&str>).map_err(|_| "Browser konnte nicht geöffnet werden".into())
}
#[tauri::command]
async fn nova_update_launcher(app: tauri::AppHandle, state: State<'_, NovaState>) -> Result<String, String> {
    require_network().map_err(error)?;
    use tauri_plugin_updater::UpdaterExt;
    let _busy = Busy::enter(&state).map_err(error)?;
    if !option_env!("NOVA_UPDATER_PUBLIC_KEY").is_some_and(|s| !s.is_empty()) { return Err("Launcher-Selbstupdate ist in diesem Build nicht signiert konfiguriert. Kein unsicheres Update wird installiert.".into()); }
    let update = app.updater().map_err(|e| e.to_string())?.check().await.map_err(|e| e.to_string())?;
    let Some(update) = update else { return Ok("Launcher ist aktuell".into()); };
    update.download_and_install(|_, _| {}, || {}).await.map_err(|e| e.to_string())?;
    app.restart()
}
pub fn run() {
    let mut builder = tauri::Builder::default().plugin(tauri_plugin_opener::init()).manage(NovaState::default());
    if let Some(key) = option_env!("NOVA_UPDATER_PUBLIC_KEY").filter(|s| !s.is_empty()) {
        builder = builder.plugin(tauri_plugin_updater::Builder::new().pubkey(key).build());
    }
    builder.setup(|app| {
        #[cfg(debug_assertions)]
        native_smoke::setup(app)?;
        Ok(())
    }).on_window_event(|window, event| {
        if let tauri::WindowEvent::CloseRequested { api, .. } = event {
            if window.state::<NovaState>().busy.load(Ordering::SeqCst) { api.prevent_close(); let _ = window.emit("nova-log", "Bitte den laufenden Vorgang abschließen bzw. das Spiel beenden, bevor der Launcher geschlossen wird."); }
        }
    }).invoke_handler(tauri::generate_handler![nova_system_memory, nova_open_project, nova_instance_dependencies, nova_modpack_dependencies, nova_modrinth_collection_import_preview, nova_modrinth_collection_import, nova_modrinth_collection_list, nova_modrinth_collection_save, nova_modrinth_collection_load, nova_modrinth_collection_remove, nova_pack_instance_archive, nova_pack_instance_restore, nova_pack_instance_options_preview, nova_pack_instance_options_install, nova_pack_instance_sources, nova_pack_instance_download, nova_pack_instances, nova_pack_instance_select, nova_pack_instance_preview, nova_pack_instance_install, nova_mrpack_overrides_preview, nova_mrpack_overrides_prepare, nova_modrinth_replacement_preview, nova_modrinth_replacement_apply, nova_modrinth_local, nova_modrinth_updates, nova_modrinth_prepare_set, nova_modrinth_search, nova_modrinth_versions, nova_modrinth_prepare, nova_mrpack_download, nova_mrpack_preview, nova_modpack_library_load, nova_modpack_library_save, nova_modpack_library_export, nova_modpack_library_remove, nova_repair, nova_verify_files, nova_modpack_status, nova_modpack_apply, nova_modpack_folder, nova_status, nova_settings, nova_restore_account, nova_login, nova_offline_profile, nova_cancel_login, nova_logout, nova_latest, nova_install, nova_play, nova_cancel_work, nova_stop, nova_open_microsoft, nova_update_launcher]).run(tauri::generate_context!()).expect("Unknown Nova launcher failed");
}
