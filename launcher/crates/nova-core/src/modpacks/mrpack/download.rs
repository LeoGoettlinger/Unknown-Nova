//! Deliberately narrow Modrinth CDN downloader: no redirects, no overwrite, no activation.
use super::*;
use std::time::Duration;
use tokio::io::AsyncWriteExt;

#[derive(Debug)]
pub struct Transfer { pub file: String, url: reqwest::Url, sha512: String, size: u64 }
pub struct Staged { temporary: tempfile::NamedTempFile, pub artifact: ModFile, receipt: Option<crate::modrinth::updates::Receipt> }
impl Staged {
    pub fn path(&self) -> &Path { self.temporary.path() }
    /// Caller validates Fabric metadata before this commit and holds the instance lock.
    pub fn publish(self, root: &Path) -> Result<ModFile> {
        target_available(root, &self.artifact.file)?;
        let target = super::super::directory(root).join(&self.artifact.file);
        crate::regular_path(&target)?;
        if let Some(receipt) = &self.receipt { crate::modrinth::updates::record(root, receipt)?; }
        // No replace, including a file created after the preflight. The temporary
        // file is on the same filesystem; failed commits remove staging via Drop.
        self.temporary.persist_noclobber(target).map_err(|e| e.error).context("Downloadziel existiert bereits oder konnte nicht angelegt werden")?;
        Ok(self.artifact)
    }
}
/// Preserve both existing files and the promise that a download cannot silently
/// satisfy a previously active but missing JAR reference. Also avoid case aliases.
pub(super) fn target_available(root: &Path, name: &str) -> Result<usize> {
    super::super::filename(name)?;
    ensure!(!super::super::read(root)?.mods.iter().any(|m| m.file.eq_ignore_ascii_case(name)),
        "Dateiname bereits in aktiver Auswahl; zuerst ausdrücklich abwählen");
    let directory = super::super::directory(root); crate::regular_path(&directory)?;
    let mut count = 0;
    if directory.try_exists()? {
        for entry in fs::read_dir(&directory)? {
            let file = entry?.file_name().to_string_lossy().into_owned();
            ensure!(!file.eq_ignore_ascii_case(name), "Download überschreibt keine vorhandene Datei (auch keine Groß-/Kleinschreibungsvariante)");
            if file.ends_with(".jar") { count += 1; }
        }
    }
    ensure!(count < super::super::MAX_MODS, "Zusatzmodordner voll (maximal 128 JARs)");
    Ok(count)
}
/// Only the normal, credential-free Modrinth CDN /data/.../versions/.../*.jar route.
/// Indexes may describe other hosts for offline matching, but we never contact them.
pub fn approved_url(value: &str) -> Result<reqwest::Url> { approved_asset_url(value, false) }
pub(super) fn approved_zip_url(value: &str) -> Result<reqwest::Url> { approved_asset_url(value, true) }
fn approved_asset_url(value: &str, zip: bool) -> Result<reqwest::Url> {
    ensure!(value.len() <= 2048 && !value.chars().any(char::is_control), "Ungültige Downloadadresse");
    let url = reqwest::Url::parse(value)?;
    ensure!(url.scheme() == "https" && url.host_str() == Some("cdn.modrinth.com") && url.port().is_none()
        && url.username().is_empty() && url.password().is_none() && url.query().is_none() && url.fragment().is_none(), "Downloadziel nicht freigegeben");
    let parts: Vec<_> = url.path().split('/').collect();
    let identifier = |s: &str| !s.is_empty() && s.len() <= 64 && s.bytes().all(|b| b.is_ascii_alphanumeric() || b"_-".contains(&b));
    ensure!(parts.len() == 6 && parts[0].is_empty() && parts[1] == "data" && identifier(parts[2])
        && parts[3] == "versions" && identifier(parts[4]), "Kein unterstützter Modrinth-CDN-Pfad");
    // CDN metadata commonly percent-encodes '+' in a versioned JAR name.
    // Decode only the filename, then enforce the same portable leaf-name policy;
    // encoded separators, Unicode and reserved names remain forbidden.
    let mut decoded = Vec::new(); let mut source = parts[5].bytes();
    while let Some(byte) = source.next() {
        if byte == b'%' {
            let high = source.next().and_then(|b| (b as char).to_digit(16)).context("Ungültige URL-Kodierung")?;
            let low = source.next().and_then(|b| (b as char).to_digit(16)).context("Ungültige URL-Kodierung")?;
            decoded.push((high * 16 + low) as u8);
        } else { decoded.push(byte); }
    }
    let name = std::str::from_utf8(&decoded)?;
    if zip {super::data::validate_path(&format!("resourcepacks/{name}"))?;} else {super::super::filename(name)?;}
    Ok(url)
}
pub struct Client(pub(super) reqwest::Client);
pub fn client() -> Result<Client> {
    Ok(Client(reqwest::Client::builder().https_only(true).redirect(reqwest::redirect::Policy::none())
        .user_agent("UnknownNovaLauncher/0.1.0 (explicit modpack download)")
        .connect_timeout(Duration::from_secs(15)).timeout(Duration::from_secs(300)).build()?))
}
/// Re-parse the archive under the caller's instance lock. Never trust UI-supplied
/// URLs, hashes, sizes, an old preview, or a partial override-containing pack.
pub fn plan(root: &Path, bytes: &[u8], names: &[String], source_sha256: &str, selected: &[String]) -> Result<Vec<Transfer>> {
    crate::checksum(source_sha256)?;
    ensure!(!selected.is_empty() && selected.len() <= super::super::MAX_MODS, "Keine oder zu viele Downloaddateien ausgewählt");
    let current = super::preview(root, bytes, names)?;
    ensure!(current.source_sha256 == source_sha256, "Archiv seit Vorschau verändert; erneut prüfen und zustimmen");
    ensure!(current.data_files.is_empty(), "Ressourcen-/Shader-Index nur über isolierte Instanz unterstützen");
    ensure!(!current.has_overrides, "Keine Downloads für Packs mit Client-Overrides; keine teilweise Packinstallation");
    transfers(root, bytes, &current, selected)
}
/// Separate path: validate every override payload before authorizing any network
/// request. The full content pin includes shadowed/client/server bytes and index.
/// This only stages inactive JARs; never installs a partial pack or changes selection.
pub fn instance_plan(root: &Path, bytes: &[u8], payloads: &[super::overrides::Payload], pin: &str, selected: &[String]) -> Result<Vec<Transfer>> {
    crate::checksum(pin)?;
    let sources = crate::modpacks::instances::sources(root, bytes, payloads)?;
    ensure!(sources.overrides.source_sha256 == pin, "Archivinhalt seit Vorschau verändert; erneut prüfen und zustimmen");
    transfers(root, bytes, &sources.mods, selected)
}
pub struct InstanceTransfers {pub mods: Vec<Transfer>, pub data: Vec<super::data::Transfer>}
pub fn instance_transfers(root: &Path, bytes: &[u8], payloads: &[super::overrides::Payload], pin: &str, selected: &[String]) -> Result<InstanceTransfers> {
    crate::checksum(pin)?;
    ensure!(!selected.is_empty() && selected.len()<=128,"Keine oder zu viele Downloaddateien");
    let sources=crate::modpacks::instances::sources(root,bytes,payloads)?;
    ensure!(sources.overrides.source_sha256==pin,"Archivinhalt seit Vorschau verändert");
    let mut seen=HashSet::new();let mut mods=vec![];let mut data=vec![];let mut total=0u64;
    for name in selected {
        ensure!(seen.insert(name),"Doppelte Downloadauswahl");
        let row=sources.mods.files.iter().chain(&sources.mods.data_files).find(|r|r.file==*name).context("Unbekannte Clientdatei")?;
        ensure!(row.downloadable && row.artifact.is_none(),"Datei bereits vorhanden/nicht herunterladbar");
        total+=row.download_size;ensure!(total<=512*1024*1024,"Maximal 512 MiB pro Downloadgruppe");
        if name.contains('/') {data.push(name.clone());} else {mods.push(name.clone());}
    }
    let mods=if mods.is_empty(){vec![]}else{transfers(root,bytes,&sources.mods,&mods)?};
    let data=super::data::transfers(bytes,&data)?;
    Ok(InstanceTransfers{mods,data})
}
fn transfers(root: &Path, bytes: &[u8], current: &Preview, selected: &[String]) -> Result<Vec<Transfer>> {
    ensure!(!selected.is_empty() && selected.len() <= super::super::MAX_MODS, "Keine oder zu viele Downloaddateien ausgewählt");
    let mut chosen: HashSet<String> = HashSet::new();
    for name in selected {
        super::super::filename(name)?;
        ensure!(chosen.insert(name.clone()), "Doppelte Downloadauswahl");
        ensure!(target_available(root, name)? + selected.len() <= super::super::MAX_MODS, "Zusatzmodordner würde mehr als 128 JARs enthalten");
        ensure!(current.files.iter().any(|row| row.file == *name && row.downloadable), "Datei bereits vorhanden, nicht clientfähig oder kein freigegebenes Downloadziel");
    }
    let index: Index = serde_json::from_slice(bytes)?;
    let mut result = Vec::new(); let mut total = 0u64;
    for file in index.files {
        let Some(name) = file.path.strip_prefix("mods/") else { continue; };
        if !chosen.contains(name) { continue; }
        total += file.file_size;
        ensure!(total <= 512 * 1024 * 1024, "Downloadauswahl überschreitet 512 MiB; kleinere Gruppe auswählen");
        let url = file.downloads.iter().find_map(|value| approved_url(value).ok()).context("Downloadziel nicht freigegeben")?;
        result.push(Transfer { file: name.into(), url, size: file.file_size, sha512: file.hashes["sha512"].clone() });
    }
    ensure!(result.len() == selected.len(), "Downloadauswahl passt nicht zum Archiv");
    Ok(result)
}
/// All network traffic is to an approved URL; redirects are rejected before body IO.
pub async fn stage(root: &Path, client: &Client, transfer: &Transfer) -> Result<Staged> {
    approved_url(transfer.url.as_str())?;
    let response = client.0.get(transfer.url.clone()).send().await.context("Modrinth-CDN nicht erreichbar")?;
    stage_response(root, transfer, response).await
}
async fn stage_response(root: &Path, transfer: &Transfer, mut response: reqwest::Response) -> Result<Staged> {
    ensure!(response.status() == reqwest::StatusCode::OK, "Download verweigert (HTTP {}; Weiterleitungen werden nicht verfolgt)", response.status().as_u16());
    ensure!(response.content_length().is_none_or(|n| n == transfer.size), "Downloadgröße stimmt nicht mit Index überein");
    let directory = super::super::directory(root); crate::regular_path(&directory)?; fs::create_dir_all(&directory)?;
    let temporary = tempfile::Builder::new().prefix(".nova-download-").suffix(".part").tempfile_in(&directory)?;
    let mut output = tokio::fs::File::from_std(temporary.reopen()?);
    let mut digest = Sha512::new(); let mut sha256 = sha2::Sha256::new(); let mut size = 0u64;
    while let Some(chunk) = response.chunk().await.context("Download unterbrochen")? {
        size += chunk.len() as u64;
        ensure!(size <= transfer.size, "Download überschreitet Indexgröße");
        digest.update(&chunk); sha256.update(&chunk); output.write_all(&chunk).await?;
    }
    ensure!(size == transfer.size && base16ct::lower::encode_string(&digest.finalize()) == transfer.sha512, "Download unvollständig oder SHA-512 stimmt nicht überein");
    output.flush().await?; output.sync_all().await?; drop(output);
    let artifact = ModFile { file: transfer.file.clone(), sha256: base16ct::lower::encode_string(&sha256.finalize()), size };
    let receipt = crate::modrinth::updates::Receipt::from_download(artifact.clone(), transfer.url.as_str(), &transfer.sha512)?;
    Ok(Staged { temporary, artifact, receipt })
}

#[cfg(test)]
mod tests {
    use super::*;
    use serde_json::json;
    use std::io::{Read, Write};
    const URL: &str = "https://cdn.modrinth.com/data/Proj1234/versions/Vers1234/Extra.jar";
    fn root() -> tempfile::TempDir { tempfile::tempdir_in(std::env::temp_dir().canonicalize().unwrap()).unwrap() }
    fn index() -> Vec<u8> { serde_json::to_vec(&json!({"formatVersion":1,"game":"minecraft","versionId":"v1","name":"Download Test", "dependencies":{"minecraft":"26.2","fabric-loader":"0.19.3"},"files":[{"path":"mods/Extra.jar","hashes":{"sha512":base16ct::lower::encode_string(&Sha512::digest(b"fixture"))},"fileSize":7,"downloads":[URL]}]})).unwrap() }
    fn transfer() -> Transfer { Transfer { file: "Extra.jar".into(), url: approved_url(URL).unwrap(), size: 7, sha512: base16ct::lower::encode_string(&Sha512::digest(b"fixture")) } }
    // Actual loopback HTTP response parsing/streaming. The production client remains
    // HTTPS-only and has no test URL override; this calls the shared body stage only.
    async fn response(status: &str, headers: &str, body: &[u8]) -> reqwest::Response {
        let listener = std::net::TcpListener::bind("127.0.0.1:0").unwrap(); let address = listener.local_addr().unwrap();
        let bytes = [format!("HTTP/1.1 {status}\r\nConnection: close\r\n{headers}\r\n").into_bytes(), body.to_vec()].concat();
        std::thread::spawn(move || { let (mut stream, _) = listener.accept().unwrap(); let mut input = [0u8;4096]; let _ = stream.read(&mut input); let _ = stream.write_all(&bytes); });
        reqwest::Client::builder().no_proxy().redirect(reqwest::redirect::Policy::none()).build().unwrap().get(format!("http://{address}/fixture")).send().await.unwrap()
    }
    fn payloads(index: &[u8]) -> Vec<super::super::overrides::Payload> {
        vec![super::super::overrides::Payload {name:"modrinth.index.json".into(),bytes:index.to_vec()},
            super::super::overrides::Payload {name:"overrides/config/test.json".into(),bytes:b"{}".to_vec()}]
    }
    #[test]
    fn full_content_instance_plan_allows_missing_required_mod_but_legacy_stays_blocked() {
        let root=root();let bytes=index();let data=payloads(&bytes);
        let sources=crate::modpacks::instances::sources(root.path(),&bytes,&data).unwrap();
        assert!(sources.mods.blocked && sources.mods.has_overrides && sources.mods.files[0].downloadable);
        assert!(crate::modpacks::instances::preview(root.path(),&bytes,&data).is_err());
        let names=data.iter().map(|p|p.name.clone()).collect::<Vec<_>>();let selected=vec!["Extra.jar".into()];
        assert!(plan(root.path(),&bytes,&names,&sources.mods.source_sha256,&selected).is_err());
        assert_eq!(instance_plan(root.path(),&bytes,&data,&sources.overrides.source_sha256,&selected).unwrap().len(),1);
        assert!(!super::super::super::directory(root.path()).exists());assert!(!root.path().join("pack-instances").exists());
    }
    #[test]
    fn instance_download_pin_binds_all_payloads_and_rejects_unsafe_archives_before_writes() {
        let root=root();let bytes=index();let mut data=payloads(&bytes);
        data.push(super::super::overrides::Payload{name:"server-overrides/config/server.json".into(),bytes:b"{}".to_vec()});
        let sources=crate::modpacks::instances::sources(root.path(),&bytes,&data).unwrap();let pin=sources.overrides.source_sha256;
        let selected=vec!["Extra.jar".into()];
        assert!(instance_plan(root.path(),&bytes,&data,&sources.mods.source_sha256,&selected).is_err());
        assert!(instance_plan(root.path(),&bytes,&data,&pin,&[]).is_err());
        assert!(instance_plan(root.path(),&bytes,&data,&pin,&["Extra.jar".into(),"Extra.jar".into()]).is_err());
        assert!(instance_plan(root.path(),&bytes,&data,&pin,&["Unknown.jar".into()]).is_err());
        for n in [1,2] {let old=data[n].bytes.clone();data[n].bytes=b"changed".to_vec();assert!(instance_plan(root.path(),&bytes,&data,&pin,&selected).is_err());data[n].bytes=old;}
        data.push(super::super::overrides::Payload{name:"overrides/config/script.js".into(),bytes:b"never execute".to_vec()});
        assert!(instance_plan(root.path(),&bytes,&data,&pin,&selected).is_err());
        assert!(!super::super::super::directory(root.path()).exists());
    }
    #[test]
    fn full_content_plan_preserves_active_missing_references_and_case_alias_targets() {
        let root=root();let bytes=index();let data=payloads(&bytes);
        let pin=crate::modpacks::instances::sources(root.path(),&bytes,&data).unwrap().overrides.source_sha256;
        let selected=vec!["Extra.jar".into()];
        let pack=Modpack{mods:vec![ModFile{file:"Extra.jar".into(),size:7,sha256:crate::sha256(b"fixture")}],..Modpack::default()};
        fs::write(root.path().join("active-modpack.json"),serde_json::to_vec(&pack).unwrap()).unwrap();
        assert!(instance_plan(root.path(),&bytes,&data,&pin,&selected).is_err());
        fs::remove_file(root.path().join("active-modpack.json")).unwrap();fs::create_dir_all(super::super::super::directory(root.path())).unwrap();
        fs::write(super::super::super::directory(root.path()).join("extra.jar"),b"keep").unwrap();
        assert!(instance_plan(root.path(),&bytes,&data,&pin,&selected).is_err());
        assert_eq!(fs::read(super::super::super::directory(root.path()).join("extra.jar")).unwrap(),b"keep");
    }
    #[test]
    fn index_only_full_content_download_plan_uses_distinct_pin_and_preserves_legacy_plain_path() {
        let root=root();let bytes=index();let mut data=vec![super::super::overrides::Payload{name:"modrinth.index.json".into(),bytes:bytes.clone()}];
        let sources=crate::modpacks::instances::sources(root.path(),&bytes,&data).unwrap();
        assert!(sources.overrides.files.is_empty());assert!(!sources.mods.has_overrides);assert!(sources.mods.files[0].downloadable);
        let selected=vec!["Extra.jar".into()];
        assert_eq!(instance_plan(root.path(),&bytes,&data,&sources.overrides.source_sha256,&selected).unwrap().len(),1);
        assert!(instance_plan(root.path(),&bytes,&data,&sources.mods.source_sha256,&selected).is_err());
        assert_eq!(plan(root.path(),&bytes,&["modrinth.index.json".into()],&sources.mods.source_sha256,&selected).unwrap().len(),1);
        data.push(super::super::overrides::Payload{name:"server-overrides/config/a.json".into(),bytes:b"{}".to_vec()});
        assert!(instance_plan(root.path(),&bytes,&data,&sources.overrides.source_sha256,&selected).is_err());
        assert!(!super::super::super::directory(root.path()).exists());
    }
    #[test]
    fn only_expected_cdn_routes_are_approved() {
        assert!(approved_url(URL).is_ok());
        assert!(approved_url("https://cdn.modrinth.com/data/P/versions/V/sodium%2Bmc26.2.jar").is_ok());
        for leaf in ["bad%2Fpath.jar", "bad%5Cpath.jar", "bad%00.jar", "bad%GG.jar", "%43ON.jar", "%252F.jar"] {
            assert!(approved_url(&format!("https://cdn.modrinth.com/data/P/versions/V/{leaf}")).is_err());
        }
        for bad in ["http://cdn.modrinth.com/data/P/versions/V/a.jar", "https://cdn.modrinth.com.evil.org/data/P/versions/V/a.jar", "https://127.0.0.1/data/P/versions/V/a.jar", "https://cdn.modrinth.com:8443/data/P/versions/V/a.jar", "https://u:p@cdn.modrinth.com/data/P/versions/V/a.jar", "https://cdn.modrinth.com/data/P/versions/V/a.jar?key=secret", "https://cdn.modrinth.com/data/P/versions/V/a.jar#f", "https://cdn.modrinth.com/data/P/versions/V/a%2f.jar", "https://github.com/a/b/releases/download/v/a.jar"] { assert!(approved_url(bad).is_err(), "{bad}"); }
    }
    #[test]
    fn stale_conflicting_server_unknown_duplicate_and_override_downloads_fail_preflight() {
        let root = root(); let bytes = index(); let preview = super::super::preview(root.path(), &bytes, &[]).unwrap();
        assert!(preview.files[0].downloadable);
        let selected = vec!["Extra.jar".to_owned()];
        assert_eq!(plan(root.path(), &bytes, &[], &preview.source_sha256, &selected).unwrap().len(), 1);
        assert!(plan(root.path(), &bytes, &[], &"0".repeat(64), &selected).is_err());
        assert!(plan(root.path(), &bytes, &[], &preview.source_sha256, &[]).is_err());
        assert!(plan(root.path(), &bytes, &[], &preview.source_sha256, &["Extra.jar".into(),"Extra.jar".into()]).is_err());
        assert!(plan(root.path(), &bytes, &[], &preview.source_sha256, &["Unknown.jar".into()]).is_err());
        let names = vec!["overrides/config/test.json".into()]; let overrides = super::super::preview(root.path(), &bytes, &names).unwrap();
        assert!(plan(root.path(), &bytes, &names, &overrides.source_sha256, &selected).is_err());
        fs::create_dir_all(super::super::super::directory(root.path())).unwrap(); fs::write(super::super::super::directory(root.path()).join("Extra.jar"), b"keep").unwrap();
        assert!(plan(root.path(), &bytes, &[], &preview.source_sha256, &selected).is_err());
        assert_eq!(fs::read(super::super::super::directory(root.path()).join("Extra.jar")).unwrap(), b"keep");
    }
    #[tokio::test]
    async fn active_missing_references_and_case_aliases_can_never_be_satisfied_by_download() {
        let root = root(); let bytes = index(); let directory = super::super::super::directory(root.path());
        let active = Modpack { mods: vec![ModFile { file: "Extra.jar".into(), size: 7, sha256: crate::sha256(b"fixture") }], ..Modpack::default() };
        fs::write(root.path().join("active-modpack.json"), serde_json::to_vec(&active).unwrap()).unwrap();
        assert!(!super::super::preview(root.path(), &bytes, &[]).unwrap().files[0].downloadable);
        let staged = stage_response(root.path(), &transfer(), response("200 OK", "Content-Length: 7\r\n", b"fixture").await).await.unwrap();
        assert!(staged.publish(root.path()).is_err()); assert!(!directory.join("Extra.jar").exists());
        fs::remove_file(root.path().join("active-modpack.json")).unwrap();
        fs::write(directory.join("extra.jar"), b"keep").unwrap();
        assert!(!super::super::preview(root.path(), &bytes, &[]).unwrap().files[0].downloadable);
        assert_eq!(fs::read(directory.join("extra.jar")).unwrap(), b"keep");
    }
    #[tokio::test]
    async fn production_client_refuses_http_before_connecting() {
        assert!(client().unwrap().0.get("http://127.0.0.1:9/must-not-connect").send().await.is_err());
    }
    #[tokio::test]
    async fn streaming_hashes_then_exclusive_publish_never_enable_or_overwrite() {
        let root = root(); let item = transfer();
        let staged = stage_response(root.path(), &item, response("200 OK", "Content-Length: 7\r\n", b"fixture").await).await.unwrap();
        assert_eq!(staged.artifact.sha256, crate::sha256(b"fixture"));
        let path = staged.path().to_owned(); assert!(path.is_file()); drop(staged); assert!(!path.exists());
        let staged = stage_response(root.path(), &item, response("200 OK", "Content-Length: 7\r\n", b"fixture").await).await.unwrap();
        let artifact = staged.publish(root.path()).unwrap(); assert_eq!(artifact.file, "Extra.jar");
        let origins = crate::modrinth::updates::local(root.path()).unwrap();
        assert_eq!(origins.len(), 1); assert!(!origins[0].enabled);
        assert_eq!(origins[0].source.as_ref().unwrap().project_id, "Proj1234");
        assert_eq!(origins[0].source.as_ref().unwrap().version_id, "Vers1234");
        assert!(crate::modrinth::updates::selected(root.path(), &["Extra.jar".into()]).is_ok());
        let staged = stage_response(root.path(), &item, response("200 OK", "Content-Length: 7\r\n", b"fixture").await).await.unwrap();
        assert!(staged.publish(root.path()).is_err());
        assert!(!root.path().join("active-modpack.json").exists());
        assert_eq!(fs::read(super::super::super::directory(root.path()).join("Extra.jar")).unwrap(), b"fixture");
        assert_eq!(fs::read_dir(super::super::super::directory(root.path())).unwrap().count(), 1);
    }
    #[tokio::test]
    async fn invalid_hash_size_status_truncation_and_redirect_never_leave_files() {
        let root = root(); let item = transfer();
        for (status, headers, body) in [
            ("200 OK", "Content-Length: 7\r\n", &b"corrupt"[..]),
            ("200 OK", "Content-Length: 8\r\n", &b"fixture!"[..]),
            ("200 OK", "Content-Length: 7\r\n", &b"short"[..]),
            ("200 OK", "", &b"fixtureEXCESS"[..]),
            ("302 Found", "Location: http://127.0.0.1/secret\r\nContent-Length: 0\r\n", &b""[..]),
            ("404 Not Found", "Content-Length: 0\r\n", &b""[..]),
        ] {
            assert!(stage_response(root.path(), &item, response(status, headers, body).await).await.is_err());
            let dir = super::super::super::directory(root.path());
            assert!(!dir.exists() || fs::read_dir(dir).unwrap().count() == 0);
        }
    }
    #[tokio::test]
    async fn cancellation_drops_partial_staging_without_touching_active_selection() {
        let root = root(); let directory = super::super::super::directory(root.path());
        fs::write(root.path().join("active-modpack.json"), b"sentinel").unwrap();
        let listener = std::net::TcpListener::bind("127.0.0.1:0").unwrap(); let address = listener.local_addr().unwrap();
        let (finish, hold) = std::sync::mpsc::channel::<()>();
        std::thread::spawn(move || { let (mut stream, _) = listener.accept().unwrap(); let mut input=[0u8;4096]; let _=stream.read(&mut input); stream.write_all(b"HTTP/1.1 200 OK\r\nContent-Length: 7\r\n\r\nfi").unwrap(); let _=hold.recv_timeout(Duration::from_secs(5)); });
        let response = reqwest::Client::builder().no_proxy().build().unwrap().get(format!("http://{address}/fixture")).send().await.unwrap();
        let item = transfer();
        let result = tokio::time::timeout(Duration::from_millis(100), stage_response(root.path(), &item, response)).await;
        assert!(result.is_err()); let _=finish.send(());
        assert_eq!(fs::read_dir(directory).unwrap().count(), 0);
        assert_eq!(fs::read(root.path().join("active-modpack.json")).unwrap(), b"sentinel");
    }
}
