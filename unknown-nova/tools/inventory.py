"""Deterministic source inventory, not a Java/Kotlin compiler or a port validator.

Run from any directory with Python 3.11+. --check rejects stale generated files.
Raw setting declarations and imports deliberately preserve unresolved expressions;
matching names NEVER means equivalent behavior, API compatibility or a working port.
"""
import argparse
from collections import Counter, defaultdict
import hashlib
import json
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "unknown-nova/integration"
SOURCES = {
    "unknown-nova": (ROOT / "unknown-nova", "0.1.0-dev+mc26.2", "26.2", "GPL-3.0-only"),
    "donut": (ROOT / "upstream/donut-client-main", "4.0", "1.21.11", "MIT"),
    "meteor": (ROOT / "upstream/meteor-client-master", "bundled source snapshot", "26.3", "GPL-3.0"),
    "liquidbounce": (ROOT / "upstream/LiquidBounce-7be2a92c2c79b4ce33b9d1dc87e9049940bdf335", "0.43.0 / 7be2a92c2c79b4ce33b9d1dc87e9049940bdf335", "26.3", "GPL-3.0-or-later"),
}
PARTIAL_METEOR = {"AutoRespawn": "auto-respawn", "AirJump": "air-jump", "Parkour": "auto-jump", "AntiVoid": "anti-void", "FastClimb": "fast-climb", "AntiAFK": "anti-afk"}
DECLARATIONS = re.compile(
    r'new\s+(?:[\w.]+\.)?\w*Setting(?:\s*<[^;\n]*?>)?\s*\('
    r'|\.name\(\s*"[^"\n]+"\s*\)'
    r'|\b(?:val|var)\s+\w+\s+by\s+\w+\('
    r'|\b(?:public|private|protected)\s+(?:(?:static|final|transient|volatile)\s+)*(?:boolean|int|float|double|String|[\w]+Settings)\s+\w+\s*='
)


def rel(path):
    return path.relative_to(ROOT).as_posix()


def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def norm(name):
    return re.sub(r"[^a-z0-9]", "", name.lower())


def declarations(text):
    result = []
    for match in DECLARATIONS.finditer(text):
        line = text.count("\n", 0, match.start()) + 1
        # Source line, rather than a guessed/evaluated default or a lost expression.
        result.append({"line": line, "declaration": text.splitlines()[line - 1].strip()})
    return result


def registered_modules():
    reference = json.loads((ROOT / "unknown-nova/docs/modules.json").read_text(encoding="utf-8"))
    return {"unknown-nova/" + m["source"]: m for m in reference["modules"]}


def build():
    registered = registered_modules()
    by_name = {norm(m["name"]): m["id"] for m in registered.values()}
    units, mixins, projects = [], [], {}
    for project, (base, version, minecraft, license_id) in SOURCES.items():
        manifests = [base / name for name in ("build.gradle", "build.gradle.kts", "gradle.properties", "gradle/libs.versions.toml", "Spectre-26.2/build.gradle", "buildSrc/build.gradle.kts")]
        projects[project] = {"path": rel(base), "version": version, "minecraft": minecraft, "license": license_id,
                             "dependency_manifests": [{"path": rel(p), "sha256": sha(p)} for p in sorted(manifests) if p.is_file()]}
        # Never scan local caches, generated build output or downloaded tooling.
        source_roots = [base / name for name in ("src/main", "src/client", "Spectre-26.2/src/main")]
        source_files = sorted(p for source_root in source_roots if source_root.is_dir() for p in source_root.rglob("*") if p.suffix in {".java", ".kt"} and p.is_file())
        for path in source_files:
            text = path.read_text(encoding="utf-8")
            name = path.stem
            for match in re.finditer(r"@Mixin\s*\(([^)]*)\)", text, re.S):
                mixins.append({"project": project, "path": rel(path), "line": text.count("\n", 0, match.start()) + 1, "target_expression": " ".join(match[1].split())})
            in_modules = any(part in {"modules", "module"} for part in path.parts)
            in_donut_config = project == "donut" and path.parent.name == "config"
            if not in_modules and not in_donut_config:
                continue
            registered_entry = registered.get(rel(path))
            is_module = bool(registered_entry) or bool(re.search(r"\bclass\s+\w+\s+extends\s+(?:Module|\w+Module)\b|\b(?:object|class)\s+Module\w+\s*:\s*ClientModule", text))
            if re.search(r"\babstract\s+class\s+" + re.escape(name) + r"\b", text):
                is_module = False
            if project == "donut":
                is_module = False  # Settings groups are not registered module classes.
            display = registered_entry["name"] if registered_entry else name.removeprefix("Module").removesuffix("Settings")
            kind = "module" if is_module else "settings-group" if in_donut_config and name.endswith("Settings") else "support"
            equivalent = registered_entry["id"] if registered_entry else by_name.get(norm(display)) if kind != "support" else None
            status = "base-registered-unverified" if registered_entry else "unregistered-source" if project == "unknown-nova" else "not-ported"
            difference = "Behavior and settings not compared; name matches are review candidates only."
            if project == "meteor" and name in PARTIAL_METEOR:
                equivalent = PARTIAL_METEOR[name]
                status = "partial-port-unverified"
                difference = {"AutoRespawn": "No death waypoint. Optional LiquidBounce tick delay and guarded one-shot request adapted; see integration/AUTO-RESPAWN.md.", "AirJump": "Free mode and Maintain Level adapted; safety guards differ.", "Parkour": "At Edge option in Auto Jump; not a separate module.", "AntiVoid": "Jump only, now descending/airborne and guarded; Flight missing; no guaranteed protection. See integration/ANTI-VOID.md for bounded tests.", "FastClimb": "Velocity and timer modes adapted; one shared Speed/Fast Climb timer hook, climb takes priority without stacking. Guard/range behavior differs; see integration/FAST-CLIMB.md.", "AntiAFK": "Jump/swing and opt-in client spin adapted; guard/timing behavior differs. Server-only rotation, sneak, strafe, hotbar switching and messages not ported. See integration/ANTI-AFK.md for scope/tests."}[name]
            if project == "meteor" and name == "Zoom":
                equivalent, status = "zoom", "partial-port-unverified"
                difference = "Configurable scroll-sensitivity concept adapted into existing Zoom: Legacy default preserves sign-only steps, optional Scaled uses exponential wheel magnitude, sensitivity 0 releases input. Existing FOV/smoothing/cinematic/hold defaults retained. No hide-HUD/show-hands or full camera/lifecycle port. See integration/ZOOM-SCROLL.md."
            if project == "liquidbounce" and name == "ModuleAirJump":
                equivalent, status = "air-jump", "partial-port-unverified"
                difference = "DoubleJump adapted into existing module. Mid-air enabling grants no jump; GhostBlock missing."
            if project == "liquidbounce" and name == "ModuleAutoRespawn":
                equivalent, status = "auto-respawn", "partial-port-unverified"
                difference = "0..20 client-tick delay adapted into existing Auto Respawn. POST polling with life/screen identity and guard cancellation differs; see integration/AUTO-RESPAWN.md."
            if project == "liquidbounce" and name == "ModuleCustomAmbience":
                equivalent, status = "time-changer", "partial-port-unverified"
                difference = "Six time presets/Server passthrough in Time Changer and visual-only Server/Clear/Rain/Snow precipitation in existing Spectre Sky; No Render wins, Overworld/current-level scope. No global weather/thunder/fog/lightmap/particle port. See integration/TIME-CHANGER.md and PRECIPITATION.md."
            if project == "donut" and name == "FullbrightSettings":
                equivalent, status = "fullbright", "partial-port-unverified"
                difference = "Donut gamma 1000 preset adapted into existing Fullbright, Custom 8 default retained. Lightmap-only, saved brightness/player effects untouched; existing Xray priority and explicit release upload. No complete Donut UI/pixel/platform parity. See integration/FULLBRIGHT.md."
            if project == "donut" and name in {"ProgressBarSettings", "ProgressTimerSettings"}:
                equivalent, status = "progress-hud", "partial-port-unverified"
                difference = "Milestones/manual bases counter and three monotonic countdowns adapted into Nova Progress HUD. ImGui rendering and action controls differ; explicit local paused snapshots added, not automatic remaining-time persistence. Shaders and drag editor not ported. See integration/PROGRESS-HUD.md."
            units.append({"project": project, "kind": kind, "class": name, "name": display, "path": rel(path), "sha256": sha(path),
                          "candidate_equivalent": equivalent, "port_status": status, "test_status": "see-VALIDATION.md" if registered_entry and registered_entry["id"] in {"air-jump", "anti-afk", "fast-climb", "speed", "anti-void", "auto-respawn", "progress-hud", "fullbright", "zoom"} else "not-game-tested",
                          "differences": difference,
                          "imports": re.findall(r"^import\s+([^;\n]+)", text, re.M),
                          "setting_declarations": declarations(text),
                          "keybind_declarations": [{"line": i, "source": line.strip()} for i, line in enumerate(text.splitlines(), 1) if re.search(r"setKeybind\(|\bkeybind\(|KeybindSetting|keyBind\s*=", line)],
                          **({"registered_id": registered_entry["id"], "registered_settings": registered_entry["settings"], "default_key": registered_entry["key"]} if registered_entry else {})})
    inventory = {"schema": 1, "coverage": "Static source units under module trees and Donut config. Includes helpers, not just modules. Setting declarations are syntactic candidates, not resolved runtime settings. Inherited/dynamic settings, transitive dependencies, event ordering and registration require manual/runtime review.",
                 "projects": projects, "units": units, "mixins": mixins}
    report = ["# Integrationsinventar (generiert)", "", "Erzeugen: `python3 unknown-nova/tools/inventory.py`; Aktualität: `--check`.", "", "**Kein Portierungs- oder Funktionsnachweis.** Klassen, Einstellungsdeklarationen, Imports, Quellhashes, Build-Manifeste und Mixin-Zielausdrücke stehen in `inventory.json`. Gleichnamige Funktionen sind nur Vergleichskandidaten. Helper werden nicht als Module gezählt. Donut nutzt Settings/Controller statt derselben Modularchitektur. Dynamische und geerbte Einstellungen sowie indirekte Abhängigkeiten bleiben manuell zu prüfen.", "", "## Quellenumfang", "", f"Unknown Nova registriert {len(registered)} Module. Statisch erkannte, aber unregistrierte Quellklassen sind keine zusätzlichen nutzbaren Funktionen.", "", "| Quelle | MC | Module (statisch erkannt) | Settings-Gruppen | Support-Dateien |", "|---|---|---:|---:|---:|"]
    for project, metadata in projects.items():
        counts = Counter(u["kind"] for u in units if u["project"] == project)
        report.append(f'| {project} | {metadata["minecraft"]} | {counts["module"]} | {counts["settings-group"]} | {counts["support"]} |')
    report += ["", "## Vergleichskandidaten und Portierungsstand", "", "`not-ported` bedeutet ausdrücklich: nicht integriert, auch bei vorhandenem Namensäquivalent. Begrenzte Spieltests sind separat in VALIDATION.md dokumentiert; keine vollständige Funktionsabnahme.", "", "| Quelle | Klasse/Settings-Gruppe | Kandidat in Nova | Portstatus |", "|---|---|---|---|"]
    for unit in units:
        if unit["kind"] == "support":
            continue
        report.append(f'| {unit["project"]} | `{unit["class"]}` | {unit["candidate_equivalent"] or "—"} | {unit["port_status"]} |')
    report += ["", "## Konfliktregeln", "", "- Nur `BuiltinModuleProvider` registriert die Client-Basis. Upstream-Quellbäume sind keine Build-Eingaben; keine fremden Entrypoints/Registries/Mixins werden parallel geladen.", "- Ein Namensmatch erlaubt kein automatisches Zusammenführen. Modi, Defaults, Paketverhalten und Deaktivierungs-/Restore-Verhalten zuerst vergleichen. IDs und existierende Einstellungs-IDs stabil halten.", "- Right Shift öffnet die Oberfläche; H öffnet Hive Map; C ist Zoom. Alle weiteren Modul-Keys ungebunden lassen, bis individuelle Konflikte geprüft sind. Benutzerdefinierte Mehrfachbelegungen bleiben möglich und sind nicht automatisch aufgelöst.", "- Air Jump: ein Modul mit Free/Double Jump statt separatem LiquidBounce-Modul. Maintain Level nur Free; Fly/Freecam/Fliegen/Gleiten/Fahrzeuge/Spectator sperren Sprünge. Anti Void/Spider/Fast Climb bleiben gesondert im Zusammenspiel zu testen.", "- Donut 1.21.11, Meteor/LiquidBounce 26.3: fremde Mixin-Signaturen nie unverändert für 26.2 aktivieren. Zielausdrücke im JSON dienen nur zur Prüfung, nicht als Aussage über gleiches Injektionsverhalten.", "- Interne Java-/Ressourcen-/Profilformatnamen bleiben vorerst kompatibel. Fabric blockiert paralleles Spectre ausdrücklich; keine Kompatibilitätszusage durch getrennte Config-Pfade.", "", "## Identische Mixin-Zielausdrücke über Quellen hinweg", "", "Syntaktische Kandidaten; importierte Kurzklassennamen sind nicht semantisch aufgelöst.", ""]
    grouped = defaultdict(list)
    for mixin in mixins:
        grouped[mixin["target_expression"]].append(mixin)
    for target, group in sorted(grouped.items()):
        if len({m["project"] for m in group}) > 1:
            escaped = target.replace('|', '\\|')
            report.append(f'- `{escaped}`: ' + ', '.join(f'{m["project"]}: `{Path(m["path"]).name}`' for m in group))
    return {OUT / "inventory.json": json.dumps(inventory, ensure_ascii=False, indent=2) + "\n", OUT / "INVENTORY.md": "\n".join(report) + "\n"}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    stale = []
    for path, contents in build().items():
        if args.check:
            if not path.exists() or path.read_text(encoding="utf-8") != contents:
                stale.append(rel(path))
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(contents, encoding="utf-8")
    if stale:
        parser.exit(1, "Stale inventory: " + ", ".join(stale) + "\n")
    print("Inventory up to date." if args.check else "Inventory generated.")


if __name__ == "__main__":
    main()
