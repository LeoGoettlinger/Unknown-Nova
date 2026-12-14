//! Modrinth search/version selection adapted from LiquidLauncher's modrinth.rs.
//! Original concept: CCBlueX and contributors, GPL-3.0-or-later; Nova: GPL-3.0-only.
//! No account, hash lookup, automatic version choices, download or activation.
pub mod selection;
pub mod collections;
pub mod updates;
pub mod replacement;
use anyhow::{ensure, Context, Result};
use serde::{Deserialize, Serialize};
use serde_json::json;
use std::time::Duration;

const API: &str = "https://api.modrinth.com/v2/";
const MAX_RESPONSE: usize = 2 * 1024 * 1024;
pub fn id(value: &str) -> Result<()> {
    ensure!(value.len() == 8 && value.bytes().all(|b| b.is_ascii_alphanumeric()), "Modrinth-ID muss aus acht Buchstaben/Ziffern bestehen"); Ok(())
}
fn text(value: &str, limit: usize) -> String { value.chars().filter(|c| !c.is_control()).take(limit).collect() }
fn endpoint(path: &str, params: &[(&str, &str)]) -> Result<reqwest::Url> { Ok(reqwest::Url::parse_with_params(&format!("{API}{path}"), params)?) }
fn client() -> Result<reqwest::Client> {
    Ok(reqwest::Client::builder().https_only(true).redirect(reqwest::redirect::Policy::none())
        .user_agent("UnknownNovaLauncher/0.1.0 (github.com/LeoGoettlinger/Unknown-Nova)")
        .connect_timeout(Duration::from_secs(15)).timeout(Duration::from_secs(45)).build()?)
}
async fn get<T: serde::de::DeserializeOwned>(client: &reqwest::Client, url: reqwest::Url) -> Result<T> {
    ensure!(url.scheme() == "https" && url.host_str() == Some("api.modrinth.com") && url.path().starts_with("/v2/"), "Ungültiger Modrinth-API-Endpunkt");
    let mut response = client.get(url).send().await.context("Modrinth-API nicht erreichbar")?;
    ensure!(response.status() == reqwest::StatusCode::OK, "Modrinth-API antwortet mit HTTP {}; keine Weiterleitung", response.status().as_u16());
    ensure!(response.content_length().is_none_or(|n| n <= MAX_RESPONSE as u64), "Modrinth-Antwort zu groß");
    let mut bytes = Vec::new();
    while let Some(chunk) = response.chunk().await? { ensure!(bytes.len() + chunk.len() <= MAX_RESPONSE, "Modrinth-Antwort zu groß"); bytes.extend_from_slice(&chunk); }
    Ok(serde_json::from_slice(&bytes).context("Ungültige Modrinth-Metadaten")?)
}
#[derive(Debug, Serialize)]
pub struct Hit { pub project_id: String, pub title: String, pub description: String, pub author: String, pub downloads: u64 }
#[derive(Deserialize)]
struct RawHit { project_id: String, title: String, description: String, author: String, downloads: u64, project_type: String, versions: Vec<String>, client_side: Option<String> }
#[derive(Deserialize)]
struct Search { hits: Vec<RawHit> }
fn search_url(query: &str) -> Result<reqwest::Url> {
    ensure!(query.len() <= 256 && !query.chars().any(char::is_control), "Suchtext zu lang oder ungültig");
    endpoint("search", &[("query", query.trim()), ("index", if query.trim().is_empty() { "downloads" } else { "relevance" }),
        ("facets", r#"[["versions:26.2"],["categories:fabric"],["project_type:mod"]]"#), ("limit", "20")])
}
fn hits(response: Search) -> Result<Vec<Hit>> {
    ensure!(response.hits.len() <= 20, "Zu viele Modrinth-Suchergebnisse");
    Ok(response.hits.into_iter().filter(|h| id(&h.project_id).is_ok() && h.project_type == "mod" && h.versions.iter().any(|v| v == "26.2") && h.client_side.as_deref() != Some("unsupported"))
        .map(|h| Hit { project_id: h.project_id, title: text(&h.title, 128), description: text(&h.description, 512), author: text(&h.author, 64), downloads: h.downloads }).collect())
}
pub async fn search(query: &str) -> Result<Vec<Hit>> { hits(get(&client()?, search_url(query)?).await?) }

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct Dependency { pub kind: String, pub project_id: Option<String>, pub version_id: Option<String> }
#[derive(Debug, Clone, Serialize)]
pub struct Version {
    pub project_id: String, pub id: String, pub number: String, pub published: String,
    pub file: String, pub url: String, pub size: u64, pub sha512: String, pub dependencies: Vec<Dependency>,
}
#[derive(Debug, Serialize)]
pub struct PinnedVersion { pub version: Version, pub source_sha256: String }
impl Version {
    pub fn pin(self) -> Result<PinnedVersion> { let source_sha256 = crate::sha256(&serde_json::to_vec(&self)?); Ok(PinnedVersion { version: self, source_sha256 }) }
}
#[derive(Deserialize)]
struct RawFile { filename: String, primary: bool, url: String, size: u64, hashes: std::collections::HashMap<String, String> }
#[derive(Deserialize)]
struct RawDependency { dependency_type: String, project_id: Option<String>, version_id: Option<String> }
#[derive(Deserialize)]
struct RawVersion { id: String, project_id: String, version_number: String, date_published: String, version_type: String, game_versions: Vec<String>, loaders: Vec<String>, files: Vec<RawFile>, dependencies: Vec<RawDependency> }
fn normalize(raw: RawVersion, project: &str) -> Result<Version> {
    id(project)?; id(&raw.id)?;
    ensure!(raw.project_id == project && raw.version_type == "release" && raw.game_versions.iter().any(|v| v == "26.2") && raw.loaders.iter().any(|v| v == "fabric"), "Keine stabile Fabric-26.2-Version dieses Projekts");
    ensure!(raw.files.len() <= 32 && raw.dependencies.len() <= 128, "Zu viele Versionsdateien/Abhängigkeiten");
    let mut primary = raw.files.into_iter().filter(|f| f.primary && f.filename.ends_with(".jar"));
    let file = primary.next().context("Keine primäre JAR in dieser Version")?;
    ensure!(primary.next().is_none(), "Mehrdeutige primäre Versionsdatei");
    crate::modpacks::filename(&file.filename)?;
    let url = crate::modpacks::mrpack::download::approved_url(&file.url)?;
    let parts: Vec<_> = url.path().split('/').collect();
    ensure!(parts[2] == project && parts[4] == raw.id, "CDN-Projekt/Version stimmen nicht mit API-Metadaten überein");
    ensure!(file.size > 0 && file.size <= 128 * 1024 * 1024, "Versionsdatei zu groß/leer");
    let sha512 = file.hashes.get("sha512").context("Versions-SHA-512 fehlt")?.to_owned();
    ensure!(sha512.len() == 128 && sha512.bytes().all(|b| b.is_ascii_digit() || (b'a'..=b'f').contains(&b)), "Ungültiger Versions-SHA-512");
    let mut dependencies = Vec::new();
    for dep in raw.dependencies {
        ensure!(["required", "optional", "incompatible", "embedded"].contains(&dep.dependency_type.as_str()), "Unbekannte Abhängigkeitsart");
        if let Some(p) = &dep.project_id { id(p)?; } if let Some(v) = &dep.version_id { id(v)?; }
        dependencies.push(Dependency { kind: dep.dependency_type, project_id: dep.project_id, version_id: dep.version_id });
    }
    Ok(Version { project_id: project.into(), id: raw.id, number: text(&raw.version_number, 128), published: text(&raw.date_published, 64),
        file: file.filename, url: url.into(), size: file.size, sha512, dependencies })
}
#[derive(Deserialize)]
struct License { id: String, name: String }
#[derive(Deserialize)]
struct Project { id: String, title: String, project_type: String, client_side: String, license: License }
#[derive(Serialize)]
pub struct Versions { pub project_id: String, pub title: String, pub license: String, pub versions: Vec<PinnedVersion>, pub omitted: usize }
pub async fn versions(project: &str) -> Result<Versions> { version_choices(Some(project), None).await }
/// Explicit dependency navigation can name an exact version even when its project
/// is absent or the version is older than the normal 20-entry listing.
pub async fn version_choices(project: Option<&str>, version: Option<&str>) -> Result<Versions> {
    ensure!(project.is_some() || version.is_some(), "Projekt oder genaue Abhängigkeitsversion erforderlich");
    if let Some(p) = project { id(p)?; } if let Some(v) = version { id(v)?; }
    let client = client()?;
    let exact: Option<RawVersion> = if let Some(v) = version { Some(get(&client, endpoint(&format!("version/{v}"), &[])?).await?) } else { None };
    let project = project.map(str::to_owned).or_else(|| exact.as_ref().map(|v| v.project_id.clone())).context("Projekt fehlt")?;
    id(&project)?;
    let info: Project = get(&client, endpoint(&format!("project/{project}"), &[])?).await?;
    ensure!(info.id == project && info.project_type == "mod" && ["required", "optional"].contains(&info.client_side.as_str()), "Kein clientfähiges Modrinth-Modprojekt");
    let versions = if let Some(raw) = exact {
        ensure!(Some(raw.id.as_str()) == version, "API liefert andere Abhängigkeitsversion");
        vec![normalize(raw, &project)?]
    } else {
        let raw: Vec<RawVersion> = get(&client, endpoint(&format!("project/{project}/version"), &[("loaders", "[\"fabric\"]"), ("game_versions", "[\"26.2\"]")])?).await?;
        ensure!(raw.len() <= 512, "Zu viele Modrinth-Versionen");
        // Count omitted entries below, including unsupported/beta versions.
        let count = raw.len();
        let mut supported: Vec<_> = raw.into_iter().filter_map(|v| normalize(v, &project).ok()).collect();
        supported.sort_by(|a,b| b.published.cmp(&a.published).then_with(|| b.id.cmp(&a.id)));
        supported.truncate(20);
        let omitted = count - supported.len();
        return Ok(Versions { project_id: project.into(), title: text(&info.title, 128), license: format!("{} · {}", text(&info.license.id, 64), text(&info.license.name, 128)),
            versions: supported.into_iter().map(Version::pin).collect::<Result<_>>()?, omitted });
    };
    Ok(Versions { project_id: project.into(), title: text(&info.title, 128), license: format!("{} · {}", text(&info.license.id, 64), text(&info.license.name, 128)),
        versions: versions.into_iter().map(Version::pin).collect::<Result<_>>()?, omitted: 0 })
}
pub async fn selected(project: &str, version: &str, fingerprint: &str) -> Result<Version> {
    id(project)?; id(version)?; crate::checksum(fingerprint)?;
    let raw: RawVersion = get(&client()?, endpoint(&format!("version/{version}"), &[])?).await?;
    ensure!(raw.id == version, "API liefert andere ausgewählte Version");
    let pinned = normalize(raw, project)?.pin()?;
    ensure!(pinned.source_sha256 == fingerprint, "Versionsmetadaten seit Auswahl verändert; Versionen erneut laden");
    Ok(pinned.version)
}
/// A one-mod archive draft, NOT a dependency resolver, installation or activation.
pub fn index(version: &Version, acknowledge_dependencies: bool) -> Result<String> {
    ensure!(acknowledge_dependencies || !version.dependencies.iter().any(|d| d.kind == "required" || d.kind == "incompatible"), "Abhängigkeiten/Konflikte ausdrücklich zur Kenntnis nehmen");
    Ok(serde_json::to_string(&json!({"formatVersion":1,"game":"minecraft","versionId":version.id,
        "name":format!("Modrinth {}", version.project_id), "dependencies":{"minecraft":"26.2","fabric-loader":"0.19.3"},
        "files":[{"path":format!("mods/mr-{}-{}.jar", version.project_id, version.id),"fileSize":version.size,
        "hashes":{"sha512":version.sha512},"downloads":[version.url]}]}))?)
}

#[cfg(test)]
mod tests {
    use super::*;
    fn raw() -> serde_json::Value { json!({"id":"Version1","project_id":"Proj1234","version_number":"v1","date_published":"2026-01-01","version_type":"release","game_versions":["26.2"],"loaders":["fabric"],"files":[{"filename":"Example+26.2.jar","primary":true,"size":7,"hashes":{"sha512":"a".repeat(128)},"url":"https://cdn.modrinth.com/data/Proj1234/versions/Version1/Example%2B26.2.jar"}],"dependencies":[]}) }
    fn version(value: serde_json::Value) -> Result<Version> { normalize(serde_json::from_value(value)?, "Proj1234") }
    #[test] fn endpoints_are_fixed_and_query_is_encoded_not_a_url() {
        let url = search_url("sodium &limit=100 https://evil.test").unwrap(); assert_eq!(url.host_str(), Some("api.modrinth.com"));
        assert_eq!(url.query_pairs().filter(|(k,_)| k == "limit").count(), 1);
        assert!(search_url("bad\nquery").is_err()); assert!(search_url(&"x".repeat(257)).is_err());
        for bad in ["../other", "proj/123", "slug", "1234567_"] { assert!(id(bad).is_err()); }
    }
    #[test] fn search_hits_are_bounded_filtered_and_plain_text() {
        let mut value = json!({"project_id":"Proj1234","project_type":"mod","title":"Test\u{0000}","description":"Text","author":"Author","downloads":1,"versions":["26.2"],"client_side":"optional"});
        let result = hits(serde_json::from_value(json!({"hits":[value.clone()]})).unwrap()).unwrap(); assert_eq!(result[0].title, "Test");
        value["client_side"] = json!("unsupported"); assert!(hits(serde_json::from_value(json!({"hits":[value]})).unwrap()).unwrap().is_empty());
    }
    #[test] fn stable_version_becomes_hash_pinned_single_mod_index_without_account_fields() {
        let pinned = version(raw()).unwrap().pin().unwrap(); assert_eq!(pinned.source_sha256.len(), 64);
        let index = index(&pinned.version, false).unwrap(); assert!(index.contains("mods/mr-Proj1234-Version1.jar"));
        assert!(!index.contains("account")); assert!(!index.contains("token"));
        let root = tempfile::tempdir_in(std::env::temp_dir().canonicalize().unwrap()).unwrap();
        assert!(crate::modpacks::mrpack::preview(root.path(), index.as_bytes(), &["modrinth.index.json".into()]).unwrap().files[0].downloadable);
    }
    #[test] fn wrong_target_project_cdn_hash_or_primary_is_rejected() {
        for (field,val) in [("project_id",json!("Other123")),("version_type",json!("beta")),("game_versions",json!(["26.3"])),("loaders",json!(["neoforge"]))] { let mut v=raw(); v[field]=val; assert!(version(v).is_err()); }
        let mut v=raw(); v["files"][0]["url"]=json!("https://evil.test/a.jar"); assert!(version(v).is_err());
        let mut v=raw(); v["files"][0]["hashes"]["sha512"]=json!("bad"); assert!(version(v).is_err());
        let mut v=raw(); let file=v["files"][0].clone(); v["files"].as_array_mut().unwrap().push(file); assert!(version(v).is_err());
    }
    #[test] fn dependencies_require_acknowledgement_and_change_the_pin() {
        let original=version(raw()).unwrap().pin().unwrap(); let mut v=raw(); v["dependencies"]=json!([{"dependency_type":"required","project_id":"Dep12345","version_id":null}]);
        let pinned=version(v).unwrap().pin().unwrap(); assert_ne!(original.source_sha256,pinned.source_sha256);
        assert!(index(&pinned.version,false).is_err()); assert!(index(&pinned.version,true).is_ok());
    }
}
