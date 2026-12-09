//! Bounded, unauthenticated GitHub catalog reads. Never reuse stale data on error.
//! ETag bytes live only in this process and are reused only after HTTP 304.
use anyhow::{bail, ensure, Context, Result};
use reqwest::{header::{HeaderMap, HeaderValue, ACCEPT, ETAG, IF_NONE_MATCH}, StatusCode};
use std::time::Duration;
use tokio::sync::Mutex;

const MAX: usize = 4 * 1024 * 1024;
const ATTEMPTS: usize = 3;
static CACHE: Mutex<Cache> = Mutex::const_new(Cache { entry: None });
#[derive(Default)]
struct Cache { entry: Option<Entry> }
struct Entry { etag: HeaderValue, bytes: Vec<u8> }
fn client() -> Result<reqwest::Client> {
    Ok(reqwest::Client::builder().https_only(true).redirect(reqwest::redirect::Policy::none())
        .user_agent("UnknownNovaLauncher/0.1.0 (github.com/LeoGoettlinger/Unknown-Nova)")
        .connect_timeout(Duration::from_secs(15)).timeout(Duration::from_secs(45)).build()?)
}
fn number(headers: &HeaderMap, name: &str) -> Option<u64> {
    let value = headers.get(name)?.to_str().ok()?;
    if value.is_empty() || value.len() > 20 || !value.bytes().all(|b| b.is_ascii_digit()) { return None; }
    value.parse().ok()
}
fn request_id(headers: &HeaderMap) -> Option<&str> {
    let value = headers.get("x-github-request-id")?.to_str().ok()?;
    (!value.is_empty() && value.len() <= 80 && value.bytes().all(|b| b.is_ascii_alphanumeric() || b"-:".contains(&b))).then_some(value)
}
fn diagnostic(status: StatusCode, headers: &HeaderMap, attempts: usize) -> String {
    let mut value = format!("GitHub-Releasekatalog HTTP {} nach {} Versuch(en)", status.as_u16(), attempts);
    if number(headers, "x-ratelimit-remaining") == Some(0) {
        value.push_str("; GitHub meldet ausgeschöpftes API-Kontingent");
    } else if status == StatusCode::TOO_MANY_REQUESTS {
        value.push_str("; GitHub begrenzt Anfragen");
    } else if status == StatusCode::FORBIDDEN {
        value.push_str("; Zugriff verweigert, Ursache ohne weitere Belege unbekannt");
    }
    for name in ["x-ratelimit-limit", "x-ratelimit-remaining", "x-ratelimit-reset", "retry-after"] {
        if let Some(n) = number(headers, name) { value.push_str(&format!("; {name}={n}")); }
    }
    if let Some(id) = request_id(headers) { value.push_str(&format!("; x-github-request-id={id}")); }
    value.push_str(". Keine alte Katalogkopie verwendet. Später erneut prüfen oder vorbereiteten Client ausdrücklich offline starten.");
    value
}
fn retry_delay(status: StatusCode, headers: &HeaderMap, attempt: usize) -> Option<Duration> {
    if attempt >= ATTEMPTS { return None; }
    let rate = status == StatusCode::FORBIDDEN || status == StatusCode::TOO_MANY_REQUESTS;
    let transient = matches!(status.as_u16(), 502 | 503 | 504);
    if !rate && !transient { return None; }
    // An exhausted primary quota or a long/invalid/date-shaped Retry-After must
    // not cause immediate retries. No sleeping through a long rate-limit window.
    if number(headers, "x-ratelimit-remaining") == Some(0) { return None; }
    if headers.contains_key("retry-after") {
        return number(headers, "retry-after").filter(|n| *n <= 5).map(Duration::from_secs);
    }
    if rate { return None; }
    Some(Duration::from_secs(attempt as u64))
}
fn etag(headers: &HeaderMap) -> Option<HeaderValue> {
    let value = headers.get(ETAG)?;
    let text = value.to_str().ok()?;
    let tag = text.strip_prefix("W/").unwrap_or(text);
    (text.len() <= 256 && tag.len() >= 2 && tag.starts_with('"') && tag.ends_with('"')
        && tag[1..tag.len()-1].bytes().all(|b| (0x21..=0x7e).contains(&b) && b != b'"')).then(|| value.clone())
}
fn parse(bytes: &[u8]) -> Result<Vec<super::Release>> {
    let releases: Vec<super::Release> = serde_json::from_slice(bytes).context("Ungültiger GitHub-Releasekatalog")?;
    ensure!(releases.len() <= 100, "GitHub-Releasekatalog enthält mehr als 100 Einträge");
    Ok(releases)
}
pub(super) async fn fetch() -> Result<Vec<super::Release>> {
    // Serialize conditional catalog reads. No authentication environment variables are read,
    // persisted or inherited; release-asset downloads use the separate caller client.
    fetch_from(&client()?, super::CATALOG, &CACHE, None).await
}
// CI authorization is deliberately absent from optimized/release builds.
#[cfg(debug_assertions)]
pub(super) async fn fetch_for_ci(authorization: &HeaderValue) -> Result<Vec<super::Release>> {
    static CI_CACHE: Mutex<Cache> = Mutex::const_new(Cache { entry: None });
    ensure!(authorization.is_sensitive(), "CI authorization must be marked sensitive");
    fetch_from(&client()?, super::CATALOG, &CI_CACHE, Some(authorization)).await
}
async fn fetch_from(client: &reqwest::Client, url: &str, cache: &Mutex<Cache>, authorization: Option<&HeaderValue>) -> Result<Vec<super::Release>> {
    let mut cache = cache.lock().await;
    for attempt in 1..=ATTEMPTS {
        let mut request = client.get(url).header(ACCEPT, "application/vnd.github+json").header("X-GitHub-Api-Version", "2022-11-28");
        if let Some(authorization) = authorization { request = request.header(reqwest::header::AUTHORIZATION, authorization.clone()); }
        if let Some(entry) = &cache.entry { request = request.header(IF_NONE_MATCH, entry.etag.clone()); }
        let mut response = match request.send().await {
            Ok(response) => response,
            Err(error) if attempt < ATTEMPTS && (error.is_connect() || error.is_timeout()) => {
                tokio::time::sleep(Duration::from_secs(attempt as u64)).await; continue;
            },
            Err(error) => return Err(error).context("GitHub-Releasekatalog nicht erreichbar; keine alte Katalogkopie verwendet"),
        };
        let status = response.status();
        if status == StatusCode::NOT_MODIFIED {
            let entry = cache.entry.as_ref().context("GitHub antwortet HTTP 304 ohne geprüften Prozesscache")?;
            return parse(&entry.bytes);
        }
        if status != StatusCode::OK {
            let delay = retry_delay(status, response.headers(), attempt);
            let message = diagnostic(status, response.headers(), attempt);
            drop(response);
            if let Some(delay) = delay { tokio::time::sleep(delay).await; continue; }
            bail!(message);
        }
        let next_etag = etag(response.headers());
        ensure!(response.content_length().is_none_or(|n| n <= MAX as u64), "GitHub-Releasekatalog überschreitet 4 MiB");
        let mut bytes = Vec::new();
        while let Some(chunk) = response.chunk().await.context("GitHub-Katalogübertragung fehlgeschlagen; keine alte Katalogkopie verwendet")? {
            ensure!(bytes.len() + chunk.len() <= MAX, "GitHub-Releasekatalog überschreitet 4 MiB");
            bytes.extend_from_slice(&chunk);
        }
        let releases = parse(&bytes)?;
        cache.entry = next_etag.map(|etag| Entry { etag, bytes });
        return Ok(releases);
    }
    unreachable!("bounded catalog retry loop returns on final attempt")
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::{io::{Read, Write}, sync::{Arc, Mutex as StdMutex}};
    fn headers(pairs: &[(&str, &str)]) -> HeaderMap {
        let mut headers = HeaderMap::new();
        for (key, value) in pairs { headers.insert(reqwest::header::HeaderName::from_bytes(key.as_bytes()).unwrap(), HeaderValue::from_str(value).unwrap()); }
        headers
    }
    fn server(replies: Vec<String>) -> (String, Arc<StdMutex<Vec<String>>>, std::thread::JoinHandle<()>) {
        let listener = std::net::TcpListener::bind("127.0.0.1:0").unwrap();
        let url = format!("http://{}/catalog", listener.local_addr().unwrap());
        listener.set_nonblocking(true).unwrap();
        let seen = Arc::new(StdMutex::new(Vec::new())); let requests = seen.clone();
        let handle = std::thread::spawn(move || {
            for reply in replies {
                let deadline = std::time::Instant::now() + Duration::from_secs(10);
                let mut stream = loop {
                    match listener.accept() {
                        Ok((stream, _)) => break stream,
                        Err(e) if e.kind() == std::io::ErrorKind::WouldBlock && std::time::Instant::now() < deadline => std::thread::sleep(Duration::from_millis(5)),
                        Err(e) => panic!("missing catalog test request: {e}"),
                    }
                };
                // Windows may inherit the listener's nonblocking mode. The
                // bounded fixture reader itself deliberately uses blocking I/O.
                stream.set_nonblocking(false).unwrap();
                stream.set_read_timeout(Some(Duration::from_secs(5))).unwrap();
                stream.set_write_timeout(Some(Duration::from_secs(5))).unwrap();
                let mut bytes = Vec::new(); let mut chunk = [0; 4096];
                while !bytes.windows(4).any(|w| w == b"\r\n\r\n") {
                    let n = stream.read(&mut chunk).unwrap(); if n == 0 { break; } bytes.extend_from_slice(&chunk[..n]);
                }
                requests.lock().unwrap().push(String::from_utf8(bytes).unwrap().to_lowercase());
                let _ = stream.write_all(reply.as_bytes());
            }
        });
        (url, seen, handle)
    }
    fn reply(status: &str, headers: &str, body: &str) -> String {
        format!("HTTP/1.1 {status}\r\nConnection: close\r\n{headers}Content-Length: {}\r\n\r\n{body}", body.len())
    }
    fn test_client() -> reqwest::Client { reqwest::Client::builder().no_proxy().redirect(reqwest::redirect::Policy::none()).timeout(Duration::from_secs(3)).build().unwrap() }
    #[test] fn retry_policy_is_bounded_and_never_guesses_unknown_403_or_ignores_long_cooldown() {
        let empty = HeaderMap::new();
        assert!(retry_delay(StatusCode::FORBIDDEN, &empty, 1).is_none());
        assert!(retry_delay(StatusCode::TOO_MANY_REQUESTS, &empty, 1).is_none());
        assert_eq!(retry_delay(StatusCode::SERVICE_UNAVAILABLE, &empty, 1), Some(Duration::from_secs(1)));
        assert!(retry_delay(StatusCode::SERVICE_UNAVAILABLE, &empty, 3).is_none());
        for value in ["60", "invalid", "Thu, 01 Jan 2026 00:00:00 GMT"] {
            assert!(retry_delay(StatusCode::SERVICE_UNAVAILABLE, &headers(&[("retry-after", value)]), 1).is_none());
        }
        assert_eq!(retry_delay(StatusCode::TOO_MANY_REQUESTS, &headers(&[("retry-after", "1")]), 1), Some(Duration::from_secs(1)));
        assert!(retry_delay(StatusCode::FORBIDDEN, &headers(&[("retry-after", "1"), ("x-ratelimit-remaining", "0")]), 1).is_none());
    }
    #[test] fn diagnostics_use_only_bounded_allowlisted_headers_and_do_not_invent_a_cause() {
        let message = diagnostic(StatusCode::FORBIDDEN, &headers(&[("x-ratelimit-remaining", "0"), ("x-ratelimit-reset", "1234"), ("x-github-request-id", "AB:12-CD"), ("authorization", "secret")]), 1);
        assert!(message.contains("ausgeschöpftes API-Kontingent")); assert!(message.contains("x-ratelimit-reset=1234"));
        assert!(message.contains("x-github-request-id=AB:12-CD")); assert!(!message.contains("secret"));
        let unknown = diagnostic(StatusCode::FORBIDDEN, &headers(&[("x-ratelimit-remaining", "bad"), ("x-github-request-id", "unsafe text")]), 1);
        assert!(unknown.contains("Ursache ohne weitere Belege unbekannt")); assert!(!unknown.contains("unsafe"));
    }
    #[tokio::test] async fn etag_is_sent_and_304_reuses_only_validated_process_bytes() {
        let (url, seen, handle) = server(vec![reply("200 OK", "ETag: W/\"catalog-v1\"\r\n", "[]"), reply("304 Not Modified", "", "")]);
        let cache = Mutex::new(Cache::default()); let client = test_client();
        assert!(fetch_from(&client, &url, &cache, None).await.unwrap().is_empty());
        assert!(fetch_from(&client, &url, &cache, None).await.unwrap().is_empty()); handle.join().unwrap();
        let requests = seen.lock().unwrap();
        assert!(!requests[0].contains("if-none-match:")); assert!(requests[1].contains("if-none-match: w/\"catalog-v1\""));
        assert!(requests.iter().all(|r| !r.contains("authorization:")));
    }
    #[tokio::test] async fn errors_never_return_a_previous_catalog_and_304_needs_cache() {
        for status in ["403 Forbidden", "429 Too Many Requests", "302 Found"] {
            let (url, seen, handle) = server(vec![reply("200 OK", "ETag: \"v1\"\r\n", "[]"), reply(status, "Retry-After: 60\r\nLocation: http://127.0.0.1:1/foreign\r\n", "untrusted body not logged")]);
            let cache = Mutex::new(Cache::default()); let client = test_client();
            fetch_from(&client, &url, &cache, None).await.unwrap();
            let error = fetch_from(&client, &url, &cache, None).await.err().unwrap().to_string();
            assert!(error.contains(&status[..3])); assert!(!error.contains("untrusted body")); handle.join().unwrap(); assert_eq!(seen.lock().unwrap().len(), 2);
        }
        let (url, _, handle) = server(vec![reply("304 Not Modified", "", "")]);
        assert!(fetch_from(&test_client(), &url, &Mutex::new(Cache::default()), None).await.is_err()); handle.join().unwrap();
    }
    #[tokio::test] async fn temporary_server_failure_retries_but_stops_after_three_attempts() {
        for recover in [false, true] {
            let failure = reply("503 Service Unavailable", "Retry-After: 0\r\n", "");
            let (url, seen, handle) = server(vec![failure.clone(), failure.clone(), if recover { reply("200 OK", "", "[]") } else { failure }]);
            let result = fetch_from(&test_client(), &url, &Mutex::new(Cache::default()), None).await;
            assert_eq!(result.is_ok(), recover); handle.join().unwrap(); assert_eq!(seen.lock().unwrap().len(), 3);
        }
    }
    #[tokio::test] async fn malformed_or_oversized_200_never_poison_a_valid_cache() {
        for response in [reply("200 OK", "ETag: \"bad\"\r\n", "{}"), format!("HTTP/1.1 200 OK\r\nContent-Length: {}\r\n\r\n", MAX+1)] {
            let (url, seen, handle) = server(vec![reply("200 OK", "ETag: \"good\"\r\n", "[]"), response, reply("304 Not Modified", "", "")]);
            let cache = Mutex::new(Cache::default()); let client = test_client();
            fetch_from(&client, &url, &cache, None).await.unwrap(); assert!(fetch_from(&client, &url, &cache, None).await.is_err());
            fetch_from(&client, &url, &cache, None).await.unwrap(); handle.join().unwrap();
            assert!(seen.lock().unwrap()[2].contains("if-none-match: \"good\""));
        }
    }
    #[tokio::test] async fn streaming_limit_applies_without_content_length_and_unconditional_200_clears_old_etag() {
        let huge = format!("HTTP/1.1 200 OK\r\nConnection: close\r\n\r\n{}", "x".repeat(MAX+1));
        let (url, _, handle) = server(vec![huge]);
        assert!(fetch_from(&test_client(), &url, &Mutex::new(Cache::default()), None).await.is_err()); handle.join().unwrap();
        let (url, seen, handle) = server(vec![reply("200 OK", "ETag: \"old\"\r\n", "[]"), reply("200 OK", "", "[]"), reply("304 Not Modified", "", "")]);
        let cache = Mutex::new(Cache::default()); let client = test_client();
        fetch_from(&client, &url, &cache, None).await.unwrap(); fetch_from(&client, &url, &cache, None).await.unwrap();
        assert!(fetch_from(&client, &url, &cache, None).await.is_err()); handle.join().unwrap();
        assert!(!seen.lock().unwrap()[2].contains("if-none-match:"));
    }
    #[tokio::test] async fn explicit_ci_header_is_request_scoped_and_redirect_is_not_followed() {
        let (url, seen, handle) = server(vec![reply("302 Found", "Location: http://127.0.0.1:1/foreign\r\n", "")]);
        let client = test_client();
        let mut authorization = HeaderValue::from_static("Bearer test_only_not_a_real_token"); authorization.set_sensitive(true);
        assert!(fetch_from(&client, &url, &Mutex::new(Cache::default()), Some(&authorization)).await.is_err());
        handle.join().unwrap(); assert!(seen.lock().unwrap()[0].contains("authorization: bearer test_only_not_a_real_token"));
        // The caller's general-purpose client never received a default auth header.
        let (url, seen, handle) = server(vec![reply("200 OK", "", "[]")]);
        fetch_from(&client, &url, &Mutex::new(Cache::default()), None).await.unwrap();
        handle.join().unwrap(); assert!(!seen.lock().unwrap()[0].contains("authorization:"));
    }
    #[test] fn etag_and_catalog_are_bounded() {
        for value in ["not-quoted", "\"bad tag\"", "\"bad\"tag\""] { assert!(etag(&headers(&[("etag", value)])).is_none()); }
        assert!(etag(&headers(&[("etag", "\"good\"")])).is_some());
        let releases = vec![serde_json::json!({"tag_name":"client-v1","draft":false,"prerelease":false,"assets":[]});101];
        assert!(parse(&serde_json::to_vec(&releases).unwrap()).is_err());
    }
}
