//! Bounded in-memory indicators from the failed game's own stdout/stderr.
//! Not a root-cause detector, repair permission, log reader or compatibility solver.
//! Store only pattern positions/bits, never log text, paths, names or tokens.
use serde::Serialize;

const PATTERNS: [&[u8]; 10] = [
    b"glfw_error: 0x10009",
    b"vk_error_initialization_failed",
    b"failed to allocate vkbuffer",
    b"java.lang.outofmemoryerror: java heap space",
    b"java.lang.outofmemoryerror: gc overhead limit exceeded",
    b"incompatible mods found!",
    b"unsupportedclassversionerror",
    b"java.io.ioexception: no space left on device",
    b"there is not enough space on the disk",
    b"failed to create backend opengl",
];
#[derive(Default)]
struct Scanner { positions:[usize;10], found:[bool;10] }
impl Scanner {
    fn observe(&mut self,bytes:&[u8]) {
        for raw in bytes {
            let byte=raw.to_ascii_lowercase();
            for (index,pattern) in PATTERNS.iter().enumerate() {
                if self.found[index] {continue;}
                let mut pos=self.positions[index];
                while pos>0 && pattern[pos]!=byte {
                    // Prefix fallback depends only on the fixed pattern, not input text.
                    pos=(1..pos).rev().find(|&len|pattern[..pos].ends_with(&pattern[..len])).unwrap_or(0);
                }
                if pattern[pos]==byte {pos+=1;}
                if pos==pattern.len() {self.found[index]=true;pos=0;}
                self.positions[index]=pos;
            }
        }
    }
}
#[derive(Clone,Copy)]
pub enum Stream { Stdout, Stderr }
#[derive(Default)]
pub struct Signals { streams:[Scanner;2], started:bool }
#[derive(Debug,Serialize)]
pub struct Hint {pub code:&'static str,pub title:&'static str,pub advice:&'static str}
impl Signals {
    pub fn started(&mut self) {self.started=true;}
    pub fn observe(&mut self,stream:Stream,bytes:&[u8]) {
        if self.started {self.streams[match stream {Stream::Stdout=>0,Stream::Stderr=>1}].observe(bytes);}
    }
    /// Indicators are useful only after an unsuccessful, non-user-stopped game.
    pub fn hints(&self,failed:bool,user_stopped:bool)->Vec<Hint> {
        if !self.started || !failed || user_stopped {return vec![];}
        let found=|i|self.streams.iter().any(|s|s.found[i]);
        let mut hints=vec![];
        if found(0)||found(1)||found(2)||found(9) {hints.push(Hint{code:"graphics_initialization",title:"Grafikinitialisierung prüfen",advice:"Die Spielausgabe enthält einen Grafikfehlerhinweis (OpenGL/Vulkan). Grafiktreiber und Unterstützung der echten GPU bzw. VM prüfen; unter macOS auf unterstützter echter Grafik gegenprüfen. Mehr Java-RAM oder Neuinstallation der Mods ist dafür keine belegte Lösung."});}
        if found(3)||found(4) {hints.push(Hint{code:"java_heap",title:"Java-Heap prüfen",advice:"Die Spielausgabe nennt erschöpften Java-Heap. RAM-Einstellung und freien Systemspeicher prüfen; nicht den gesamten Arbeitsspeicher zuweisen. Keine automatische RAM-Änderung."});}
        if found(5) {hints.push(Hint{code:"fabric_loading",title:"Fabric-Ladefehler prüfen",advice:"Fabric meldet inkompatible Mods. Originalmeldung im Protokoll und Offline-Abhängigkeitsdiagnose der ausgewählten Spielinstanz prüfen. Keine automatische Modentfernung oder Kompatibilitätsfreigabe."});}
        if found(6) {hints.push(Hint{code:"java_version",title:"Java-Zielversion prüfen",advice:"Die Spielausgabe nennt eine nicht unterstützte Java-Klassenversion. Minecraft 26.2 benötigt hier Java 25; einen eigenen Java-Pfad und die Java-Anforderungen zusätzlicher Mods prüfen."});}
        if found(7)||found(8) {hints.push(Hint{code:"storage_space",title:"Freien Speicherplatz prüfen",advice:"Die Spielausgabe enthält einen Hinweis auf fehlenden Datenträgerspeicher. Freien Platz auf Daten- und temporärem Laufwerk prüfen. Keine automatische Bereinigung oder Löschung von Welten."});}
        hints
    }
    /// Only static advice is returned. Original error/exit status stays with the caller.
    pub fn message(&self,failed:bool,user_stopped:bool)->Option<String> {
        let hints=self.hints(failed,user_stopped);
        if hints.is_empty() {return None;}
        Some(format!("Startfehler-Hinweise (Ausgabeindikatoren, keine gesicherte Ursache; nichts automatisch verändert): {}",hints.iter().map(|h|format!("[{}] {}: {}",h.code,h.title,h.advice)).collect::<Vec<_>>().join(" ")))
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    fn signals(bytes:&[u8])->Signals {let mut s=Signals::default();s.started();s.observe(Stream::Stderr,bytes);s}
    #[test] fn every_marker_survives_every_chunk_boundary_and_single_byte_delivery() {
        for marker in PATTERNS {for split in 0..=marker.len() {
            let mut s=Signals::default();s.started();s.observe(Stream::Stderr,&marker[..split]);s.observe(Stream::Stderr,&marker[split..]);assert_eq!(s.hints(true,false).len(),1);
        }
        let mut s=Signals::default();s.started();for byte in marker {s.observe(Stream::Stdout,&[*byte]);}assert_eq!(s.hints(true,false).len(),1);}
    }
    #[test] fn streams_never_manufacture_a_marker_by_joining_unrelated_output() {
        let marker=PATTERNS[0];let split=marker.len()/2;let mut s=Signals::default();s.started();s.observe(Stream::Stdout,&marker[..split]);s.observe(Stream::Stderr,&marker[split..]);assert!(s.hints(true,false).is_empty());
    }
    #[test] fn successful_stopped_or_unstarted_games_never_get_failure_advice() {
        let s=signals(PATTERNS[0]);assert!(s.hints(false,false).is_empty());assert!(s.hints(true,true).is_empty());
        let mut s=Signals::default();s.observe(Stream::Stderr,PATTERNS[0]);s.started();assert!(s.hints(true,false).is_empty());
    }
    #[test] fn graphics_signals_deduplicate_and_do_not_claim_a_fix_or_mod_incompatibility() {
        let s=signals(b"GLFW_ERROR: 0x10009\nVK_ERROR_INITIALIZATION_FAILED: Failed to allocate VkBuffer");
        let hints=s.hints(true,false);assert_eq!(hints.len(),1);assert_eq!(hints[0].code,"graphics_initialization");
        assert!(s.message(true,false).unwrap().contains("keine gesicherte Ursache"));assert!(hints[0].advice.contains("keine belegte Lösung"));
    }
    #[test] fn independent_indicators_have_stable_order_and_only_static_serialized_output() {
        let mut s=Signals::default();s.started();s.observe(Stream::Stderr,b"sensitive-token-123 user-path java.lang.OutOfMemoryError: Java heap space\nIncompatible mods found!\nUnsupportedClassVersionError\nThere is not enough space on the disk\nGLFW_ERROR: 0x10009");
        assert_eq!(s.hints(true,false).iter().map(|h|h.code).collect::<Vec<_>>(),vec!["graphics_initialization","java_heap","fabric_loading","java_version","storage_space"]);
        let output=serde_json::to_string(&s.hints(true,false)).unwrap();assert!(!output.contains("sensitive-token") && !output.contains("user-path"));
    }
    #[test] fn unrelated_errors_prefixes_and_non_ascii_bytes_do_not_invent_diagnoses() {
        for bytes in [b"OutOfMemoryError: Direct buffer memory".as_slice(),b"java.io.IOException: permission denied",b"fabric-loader 0.19.3",b"GLFW_ERROR: 0x1000",b"\xff\xfe Vulkan initialized"] {assert!(signals(bytes).hints(true,false).is_empty());}
    }
    #[test] fn matcher_recovers_from_overlapping_prefixes_and_large_unrelated_output() {
        let mut s=Signals::default();s.started();for _ in 0..2048 {s.observe(Stream::Stdout,&[b'v';1024]);}
        s.observe(Stream::Stdout,b"vvvk_error_initialization_failed");assert_eq!(s.hints(true,false)[0].code,"graphics_initialization");
        assert!(std::mem::size_of::<Signals>()<512);
    }
}
