//! Read-only classification. Does not attach agents, write memory, kill or restart processes.
use serde::Serialize;
#[derive(Debug, Serialize)]
pub struct Candidate { pub pid: u32, pub reported_version: String, pub loader: &'static str, pub version_verified_for_nova: bool, pub live_injection_available: bool }

pub fn classify(pid: u32, executable: &str, args: &[String]) -> Option<Candidate> {
    let name = executable.rsplit(['/', '\\']).next()?.to_ascii_lowercase();
    if !["java", "javaw", "java.exe", "javaw.exe"].contains(&name.as_str()) { return None; }
    let fabric = args.iter().any(|a| a == "net.fabricmc.loader.impl.launch.knot.KnotClient");
    let vanilla = args.iter().any(|a| a == "net.minecraft.client.main.Main");
    let dev = args.iter().any(|a| a == "net.fabricmc.devlaunchinjector.Main");
    if !fabric && !vanilla && !dev { return None; }
    let mut versions = Vec::new();
    for (i, arg) in args.iter().enumerate() {
        let value = if arg == "--version" { args.get(i + 1).map(String::as_str) }
            else { arg.strip_prefix("-Dfabric.gameVersion=").or_else(|| arg.strip_prefix("-Dminecraft.version=")) };
        if let Some(value) = value {
            let value = value.strip_prefix("fabric-loader-").and_then(|s| s.rsplit_once('-').map(|(_, v)| v)).unwrap_or(value);
            if ["26.2", "26.3"].contains(&value) && !versions.contains(&value) { versions.push(value); }
        }
    }
    let version = if versions.len() == 1 { versions[0] } else { "unbekannt" };
    Some(Candidate { pid, reported_version: version.to_owned(), loader: if fabric { "Fabric" } else if dev { "Fabric-Entwicklung" } else { "Vanilla" },
        version_verified_for_nova: version == "26.2", live_injection_available: false })
}
#[cfg(test)] mod tests {
    use super::*;
    fn args(values: &[&str]) -> Vec<String> { values.iter().map(|s| s.to_string()).collect() }
    #[test] fn recognizes_only_client_entrypoints_without_exporting_secrets() {
        let a = args(&["net.fabricmc.loader.impl.launch.knot.KnotClient", "--version", "fabric-loader-0.19.3-26.2", "--accessToken", "PRIVATE_TOKEN", "--username", "PRIVATE_NAME"]);
        let candidate = classify(42, "C:\\Java\\javaw.exe", &a).unwrap();
        assert_eq!(candidate.reported_version, "26.2"); assert!(candidate.version_verified_for_nova);
        let json = serde_json::to_string(&candidate).unwrap();
        assert!(!json.contains("PRIVATE") && !json.contains("accessToken") && !candidate.live_injection_available);
        assert!(classify(1, "java", &args(&["net.minecraft.server.Main"])).is_none());
        assert!(classify(1, "other", &a).is_none());
    }
    #[test] fn unknown_and_conflicting_versions_never_claim_support() {
        for a in [args(&["net.minecraft.client.main.Main", "--version", "26.3"]), args(&["net.minecraft.client.main.Main", "--version", "SECRET"]),
            args(&["net.minecraft.client.main.Main", "--version", "26.2", "-Dfabric.gameVersion=26.3"])] {
            let c = classify(1, "/usr/bin/java", &a).unwrap();
            assert!(!c.version_verified_for_nova && !c.live_injection_available);
            assert!(!serde_json::to_string(&c).unwrap().contains("SECRET"));
        }
    }
}
