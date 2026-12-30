package dev.unknownnova.fabric;

import dev.unknownnova.core.*;
import dev.unknownnova.core.profiles.ProfileManager;
import java.util.*;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Shared fully wrapped, paginated, frozen value review. Only explicit reviewed actions write. */
final class ValueReviewScreen extends Screen {
    @FunctionalInterface private interface Commit{String run()throws java.io.IOException;}
    private final Screen back;
    private final List<String> source;
    private List<String> lines=List.of();
    private final BooleanSupplier current,allowed;
    private final Commit commit;
    private final String action;
    private final Object level=Minecraft.getInstance().level,connection=Minecraft.getInstance().getConnection();
    private boolean initialized,live=true;
    private int page;
    private Button confirm,previous,next;
    private String notice;
    private ValueReviewScreen(Screen back,String title,List<String> source,String notice,String action,BooleanSupplier current,BooleanSupplier allowed,Commit commit){
        super(Component.literal(title));this.back=back;this.source=List.copyOf(source);this.notice=notice;this.action=action;this.current=current;this.allowed=allowed;this.commit=commit;
    }
    static ValueReviewScreen utilityDetails(Screen back,List<String> captured){
        return new ValueReviewScreen(back,"Nova · Nutzauswertung",captured,"Erfasster Stand · nur lesen · kein Export",null,()->true,()->false,null);
    }
    static ValueReviewScreen utilityLap(Screen back,ModuleRegistry registry,UtilityHudModules tools,dev.unknownnova.core.features.combined.UtilitySessions.Laps.Review plan){
        var mc=Minecraft.getInstance();Object level=mc.level,player=mc.player,connection=mc.getConnection();long lifecycle=registry.revision(),rules=tools.timerRulesRevision();
        var rows=new ArrayList<String>();rows.add(plan.clearing()?"Nur manuelle Runden leeren · Timer bleibt":"Manuelle Runde für die erfasste Modulzeit speichern");
        rows.add("Erfasster Stand: "+dev.unknownnova.core.features.combined.UtilityHudRules.duration(plan.captured()));rows.addAll(tools.laps().lines());
        rows.add("Zeit darf während Prüfung weiterlaufen; gespeichert wird NUR der erfasste Sekundenstand. Andere Runden, Timerneustart, Regeln/ABA oder Lifecycle/Fokus/Welt/Resize/Back verwerfen die Prüfung. Max.8 Runden, kein Undo/Export/Profil und kein Timerreset.");
        return new ValueReviewScreen(back,"Nova · Runde prüfen",rows,"Erfasste Zeit · separat bestätigen",plan.clearing()?"Runden leeren":"Runde speichern",
            ()->UtilityHudModules.forRegistry(registry)==tools && registry.revision()==lifecycle && tools.timerRulesRevision()==rules && mc.level==level && mc.player==player && mc.getConnection()==connection && plan.current(),
            tools::lapAllowed,()->plan.apply()?(plan.clearing()?"Nur Runden geleert · Timer läuft unverändert":"Erfasste Runde gespeichert · nur RAM"):"Stand geändert · erneut prüfen");
    }
    static ValueReviewScreen waypointSet(Screen back,dev.unknownnova.core.features.combined.WaypointSetAnalysis.Snapshot snapshot,dev.unknownnova.core.features.combined.WaypointSetAnalysis.Kind kind){
        return new ValueReviewScreen(back,"Nova · Wegpunktmengen / "+kind.title(),snapshot.lines(kind),"Erfasste Koordinaten · nur lesen · kein Export",null,()->true,()->false,null);
    }
    static ValueReviewScreen adventureDetails(Screen back,List<String> captured){
        return new ValueReviewScreen(back,"Nova · Abenteuerdetails",captured,"Erfasster Stand · nur lesen · kein Export",null,()->true,()->false,null);
    }
    static ValueReviewScreen adventureCheckpoint(Screen back,ModuleRegistry registry,AdventureHudModules tools,dev.unknownnova.core.features.combined.AdventureTools.Checkpoints.Review plan){
        var mc=Minecraft.getInstance();Object level=mc.level,player=mc.player,connection=mc.getConnection();long revision=registry.revision(),step=tools.stepRevision();
        var rows=new ArrayList<String>();rows.add(plan.clearing()?"Nur manuelle Kontrollpunkte leeren":"Manuellen Kontrollpunkt für diesen erfassten Wegstand speichern");
        rows.add("Erfasster Gesamtweg: "+plan.captured().text());rows.addAll(tools.checkpoints().lines());
        rows.add("Höchstens8 Punkte im RAM. Abschnitte seit letztem Punkt; nach Leeren wieder seit Aktivierung. Kein Undo, keine Koordinaten/Zeitstempel, keine Wegpunkte, kein Zurücksetzen des Odometers, keine Profile/Dateien/Automatik.");
        return new ValueReviewScreen(back,"Nova · Kontrollpunkt prüfen",rows,"Erfasster Stand · separat bestätigen",plan.clearing()?"Nur Kontrollpunkte leeren":"Kontrollpunkt speichern",
            ()->AdventureHudModules.forRegistry(registry)==tools && registry.revision()==revision && tools.stepRevision()==step && mc.level==level && mc.player==player && mc.getConnection()==connection && plan.current(),
            tools::checkpointAllowed,()->plan.apply()?(plan.clearing()?"Nur Kontrollpunkte geleert · Gesamtweg bleibt":"Kontrollpunkt gespeichert · nur RAM"):"Stand geändert · erneut prüfen");
    }
    static ValueReviewScreen fieldSession(Screen back,List<String> captured){
        return new ValueReviewScreen(back,"Nova · Sitzungsdaten",captured,"Erfasster Stand · nur lesen · kein Export",null,()->true,()->false,null);
    }
    static ValueReviewScreen hudPosition(Screen back,ModuleRegistry registry,dev.unknownnova.core.features.combined.HudLayoutTools tools,dev.unknownnova.core.features.combined.HudLayoutTools.Review plan){
        long lifecycle=registry.revision();var rows=List.of(
            plan.defaults()?"Nur eingebaute X/Y-Positionsstandards wiederherstellen":"Positionsprozente kopieren · keine Pixel-/Kantenangleichung",
            "Quelle: "+(plan.defaults()?"eingebaute Standards":plan.source()),"Ziel: "+plan.target()+" · Achsen: "+plan.axes(),
            "Vorher: X "+plan.before().x()+" % / Y "+plan.before().y()+" %","Danach: X "+plan.after().x()+" % / Y "+plan.after().y()+" %",
            "Unveränderte Achsen behalten ihren erfassten Wert. Andere Einstellungen/Karten, Modulstatus, Tasten und Profile bleiben unverändert. Kein automatisches Speichern, Skalieren oder Umverteilen.",
            "Quell-/Zielpositionsänderung inklusive ABA oder Lifecycle/Fokus/Welt/Resize/Back verwirft diese einmalige Prüfung. Erfolgreiche Änderung ist im lokalen Layout-Journal rückgängig/wiederholbar.");
        return new ValueReviewScreen(back,"Nova · HUD-Position prüfen",rows,"Nur Position · separat bestätigen","Position übernehmen",()->registry.revision()==lifecycle && plan.current(),()->true,
            ()->tools.apply(plan)?"Position übernommen/geprüft · Profil separat speichern":"Position geändert · erneut prüfen");
    }
    static ValueReviewScreen reset(Screen back,ModuleRegistry registry,String id){
        var plan=SettingsReset.prepare(registry,id);var rows=new ArrayList<String>();
        rows.add("Nur Einstellungen von "+id+" · "+plan.differences().size()+" Änderungen");
        for(var d:plan.differences()){rows.add(d.title()+" ["+d.id()+"]");rows.add(d.before()+" → "+d.after());}
        if(plan.differences().isEmpty())rows.add("Alle Einstellungen bereits auf eingebauten Standardwerten.");
        rows.add("Keine Timerdauer/Restzeit, Favoriten, Tasten, Sessionlisten oder Modulaktivierung ändern.");
        return new ValueReviewScreen(back,"Nova · Standardwerte",rows,"Modul muss aus/fehlerfrei sein · keine Aktivierung","Standards übernehmen",plan::current,plan::allowed,()->plan.apply()?"Standards übernommen · Modul bleibt aus":"Prüfung veraltet · erneut öffnen");
    }
    static ValueReviewScreen settingReset(Screen back,ModuleRegistry registry,ModuleDefinition definition,Setting<?> setting){
        if(registry.definitions().stream().noneMatch(d->d.id().equals(definition.id()) && d.settings().stream().anyMatch(s->s==setting)))throw new IllegalArgumentException("Foreign setting");
        var plan=SettingsReset.prepare(registry,definition.id(),setting.id());
        var rows=List.of(definition.title()+" ["+definition.id()+"]",setting.title()+" ["+setting.id()+"]",setting.value()+" → "+setting.initialValue(),
            "Nur diesen erfassten Wert auf den eingebauten Standard setzen. Andere Werte bleiben, auch wenn sie zwischenzeitlich geändert werden.",
            "Modul muss aus/fehlerfrei sein. Kein automatisches Ausschalten, keine Aktivierung, Timeränderung, Datei oder Profilübernahme.");
        return new ValueReviewScreen(back,"Nova · Einzelwert zurücksetzen",rows,"Ein Wert · Änderung/ABA/Lifecycle verwirft Prüfung","Diesen Wert zurücksetzen",plan::current,plan::allowed,()->plan.apply()?"Einzelwert zurückgesetzt · andere Werte bleiben":"Wert geändert · erneut prüfen");
    }
    static ValueReviewScreen file(Screen back,ProfileManager manager,ProfileManager.FileReview plan){
        var rows=new ArrayList<String>();rows.add("Profil: "+plan.name());
        rows.add(plan.deleting()?"Datei endgültig löschen · keine Papierkorbfunktion":plan.replacing()?"Vorhandene Datei ersetzen":"Neue Datei erstellen");
        rows.add("Erfasste Dateigröße: "+plan.previousBytes()+" Bytes · danach "+plan.nextBytes()+" Bytes");
        rows.add("Exakte Dateirevision wird unter Nova-Schreibsperre erneut geprüft.");
        for(var d:plan.differences()){rows.add(d.key());rows.add(d.before()+" → "+d.after());}
        if(!plan.deleting() && plan.differences().isEmpty())rows.add("Keine darstellbaren Wertunterschiede: neue, gleiche oder nicht aktuell lesbare Nova-Datei. Die obige Dateiaufgabe gilt trotzdem.");
        rows.add("Keine Aktivierung, kein Laden, keine Timeränderung.");
        return new ValueReviewScreen(back,"Nova · Dateiaufgabe prüfen",rows,"Erfasste Daten · geändert = Abbruch",plan.deleting()?"Löschen bestätigen":"Speichern bestätigen",plan::current,()->true,()->manager.commitFileReview(plan)?"Dateiaufgabe abgeschlossen · Sitzung unverändert":"Sitzung geändert · nichts geschrieben/gelöscht");
    }
    static ValueReviewScreen comparison(Screen back,ProfileManager.Comparison comparison){
        var rows=new ArrayList<String>();rows.add("Links: "+comparison.left());rows.add("Rechts: "+comparison.right());rows.add(comparison.differences().size()+" Unterschiede · erfasste Dateien, keine Liveansicht");
        for(var d:comparison.differences()){rows.add(d.key());rows.add(d.before()+" → "+d.after());}
        if(comparison.differences().isEmpty())rows.add("Identische validierte Profilwerte.");
        return new ValueReviewScreen(back,"Nova · Profilvergleich",rows,"Nur lesen · kein Laden, Kopieren oder Speichern",null,()->true,()->false,null);
    }
    static ValueReviewScreen bindingConflicts(Screen back,BindingCatalog.Entry selected,List<BindingCatalog.Entry> peers){
        var rows=new ArrayList<String>();rows.add(selected.title()+" ["+selected.moduleId()+"]");
        rows.add("Taste: "+selected.keyLabel()+" · Token: "+selected.token());
        rows.add(peers.size()+" andere Belegungen mit exakt gleichem Plattform-Token");
        for(var peer:peers){rows.add(peer.title()+" ["+peer.id()+"]");rows.add(peer.keyLabel()+" · "+peer.token());}
        if(peers.isEmpty())rows.add("Kein exakter Konflikt im erfassten Vanilla-Belegungsbestand.");
        rows.add("Erfasste Metadaten, keine Liveansicht. Kontextabhängige Vanilla-Funktionen werden nicht als kompatibel angenommen. Keine automatische Neubelegung.");
        return new ValueReviewScreen(back,"Nova · Tastenkonflikte",rows,"Nur lesen · vollständige Namen umbrechen · keine Optionsänderung",null,()->true,()->false,null);
    }
    static ValueReviewScreen bindingClear(Screen back,ModuleRegistry registry,ModuleBindings bindings,BindingCatalog.Unbind plan){
        var entry=plan.entry();long lifecycle=registry.revision();
        var rows=List.of(entry.title()+" ["+entry.moduleId()+"]",entry.keyLabel()+" ["+entry.token()+"] → Unbelegt",
            "Nur diese Nova-Modul-Taste lösen, keine konkurrierenden oder Vanilla-Belegungen ändern.",
            "Modulstatus und Einstellungen bleiben unverändert. Eingabewarteschlangen und Umschaltfreigaben werden verworfen.",
            "Vanilla options.save speichert die aktuellen Vanilla-Optionen. Kein Nova-Profil, kein automatisches Backup/Undo.");
        return new ValueReviewScreen(back,"Nova · Modul-Taste lösen",rows,"Erfasste Belegung · separat bestätigen","Belegung lösen",()->{
            bindings.snapshot();return plan.current() && lifecycle==registry.revision();
        },()->true,()->bindings.unbind(plan)?"Erfasste Belegung gelöst · Vanilla-Optionen gespeichert":"Belegung geändert · nichts gelöst");
    }
    static ValueReviewScreen watchRemoval(Screen back,dev.unknownnova.core.features.combined.ObservationRules.Watch watch,dev.unknownnova.core.features.combined.ObservationRules.Watch.Removal plan){
        var member=plan.member();var rows=List.of("Explizite Eingabe: "+member.input(),"Empfangener Name: "+member.name(),"Gebundene UUID: "+(member.id()==null?"noch keine":member.id()),
            "Nur diesen Listeneintrag und "+plan.events().size()+" zugehörige Profilereignisse entfernen.","Andere Listeneinträge und deren Verlauf behalten. Kein Rang-/Offline-/Vanish-Beweis, keine Datenbank oder Sicherung.");
        return new ValueReviewScreen(back,"Nova · Beobachtung entfernen",rows,"Erfasster Listeneintrag · kein Undo","Eintrag entfernen",plan::current,()->true,()->watch.remove(plan)?"Erfasster Eintrag entfernt · fremder Verlauf bleibt":"Beobachtungen geändert · erneut prüfen");
    }
    static ValueReviewScreen watchHistory(Screen back,dev.unknownnova.core.features.combined.ObservationRules.Watch watch,dev.unknownnova.core.features.combined.ObservationRules.Watch.HistoryClear plan){
        var rows=new ArrayList<String>();rows.add(plan.events().size()+" erfasste Profilereignisse endgültig aus RAM entfernen");
        for(var event:plan.events()){rows.add(event.name()+" ["+event.id()+"]");rows.add(!event.present()?"Profil nicht mehr empfangen":event.spectator()?"Profil: Spectator":"Profil empfangen");}
        rows.add("Explizite Liste, aktuelle Profilbeobachtungen, Scanner und Modulstatus bleiben unverändert. Neue Ereignisse verwerfen diese Freigabe. Keine Datei oder Zwischenablage.");
        return new ValueReviewScreen(back,"Nova · Profilverlauf leeren",rows,"Nur erfassten RAM-Verlauf leeren · kein Undo","Profilverlauf leeren",plan::current,()->true,()->watch.clearHistory(plan)?"Profilverlauf geleert · Liste und Beobachtungen bleiben":"Verlauf geändert · erneut prüfen");
    }
    static ValueReviewScreen waypointGeometry(Screen back,WaypointService service,WaypointService.Context context,dev.unknownnova.core.features.combined.WaypointGeometry.Plan plan){
        if(plan.result().isEmpty())return new ValueReviewScreen(back,"Nova · Geometrieergebnis",plan.lines(),"Erfasste Koordinaten · nur lesen · kein Export",null,()->true,()->false,null);
        return new ValueReviewScreen(back,"Nova · Geometriekopie prüfen",plan.lines(),"Erfasste Quelle und Ergebnis · separat bestätigen","Geometriepunkt anhängen",
            ()->service.accepts(context) && plan.current(),()->service.accepts(context),()->plan.apply()?"Geometriepunkt angehängt · Originale/Ziel bleiben":"Quelle/Liste geändert · nichts angehängt");
    }
    static ValueReviewScreen waypointDerivation(Screen back,WaypointService service,WaypointService.Context context,dev.unknownnova.core.features.combined.WaypointDerivations.Plan plan){
        var before=plan.source();var after=plan.result();var rows=new ArrayList<String>();
        rows.add("Aktion: "+switch(plan.kind()){case COPY->"Neue identische Koordinatenkopie";case OFFSET->"Neue versetzte Koordinatenkopie";case DIMENSION->"Neue Overworld/Nether-Koordinatenkopie";});
        rows.add("Original #"+before.id()+": "+before.name());rows.add(before.dimension()+" · "+before.x()+" "+before.y()+" "+before.z());
        rows.add("Neue Kopie: "+after.name());rows.add(after.dimension()+" · "+after.x()+" "+after.y()+" "+after.z());
        if(plan.kind()==dev.unknownnova.core.features.combined.WaypointDerivations.Kind.OFFSET)rows.add("Versatz: "+((long)after.x()-before.x())+" "+((long)after.y()-before.y())+" "+((long)after.z()-before.z()));
        if(plan.kind()==dev.unknownnova.core.features.combined.WaypointDerivations.Kind.DIMENSION)rows.add("Nur nominales Vanilla-X/Z-Verhältnis 8:1; bei Division gegen minus unendlich abrunden. Y unverändert, KEINE sichere Höhe oder Vorhersage einer Portalverbindung. Keine Terrain-/Border-/Bauhöhenprüfung.");
        rows.add("Nur einen neuen Sitzungspunkt anhängen. Original, bestehende Zielwahl, Spieler, Module, Timer, Profile und Zwischenablage unverändert. Kein Teleport, Weltzugriff, automatisches Speichern oder Undo.");
        return new ValueReviewScreen(back,"Nova · Wegpunktkopie prüfen",rows,"Erfasste Quelle und Ergebnis · separat bestätigen","Punkt anhängen",()->service.accepts(context) && plan.current(),()->service.accepts(context),()->plan.apply()?"Neue Kopie angehängt · Original/Ziel unverändert":"Liste geändert · nichts angehängt");
    }
    static ValueReviewScreen soundDetails(Screen back,SoundDetectorModule sounds,dev.unknownnova.core.features.combined.SoundHistory.Entry entry){
        var mc=Minecraft.getInstance();var rows=List.of("Erfasste lokale Wiedergabe · keine Liveansicht",entry.id(),
            "Dimension: "+(mc.level==null?"unbekannt":mc.level.dimension().identifier().toString()),
            "Exakte Position: "+entry.x()+" / "+entry.y()+" / "+entry.z(),"Blockposition: "+SoundDetectorModule.coordinateText(entry),
            "Gruppenzähler: "+entry.count()+" (bei999 begrenzt) · Alter beim Öffnen: "+sounds.age(entry)+" s",
            "Gleiche ID und gleicher abgerundeter Block werden bei weniger als250 ms Abstand zum letzten Gruppeneintrag zusammengefasst. Position/Zeit stammen vom letzten Ereignis dieser Gruppe.",
            "Empfangene lokale Audiowiedergabe, auch eigene Geräusche möglich. Kein Verursacher-, Spieler-, Basis-, Rang- oder Serverzustandsnachweis. Kein Weltlookup, Export oder Löschen über diese Leseansicht.");
        return new ValueReviewScreen(back,"Nova · Sound-Ereignis",rows,"Erfasster Stand · kann inzwischen abgelaufen sein",null,()->true,()->false,null);
    }
    static ValueReviewScreen soundHistory(Screen back,SoundDetectorModule sounds,dev.unknownnova.core.features.combined.SoundHistory.Review plan){
        long lifetime=sounds.historyLifetimeRevision();var rows=new ArrayList<String>();
        rows.add(switch(plan.action()){case REMOVE->"Genau einen erfassten Verlaufseintrag entfernen";case CLEAR->"Gesamten erfassten Verlauf leeren, auch vom Suchfilter verdeckte Einträge";case EXPORT->"Erfasste gefilterte Reihenfolge ausdrücklich in die Zwischenablage kopieren";});
        rows.add("Erfasste Gruppen: "+plan.entries().size());
        for(var e:plan.entries()){rows.add(e.id());rows.add(SoundDetectorModule.coordinateText(e)+" · "+e.count()+"× (Gruppenzähler)");}
        if(plan.action()==dev.unknownnova.core.features.combined.SoundHistory.Action.EXPORT){rows.add("Vollständiger erfasster Text (Tabulator als | gezeigt; nur Export, kein Importformat):");rows.addAll(plan.text().lines().map(line->line.replace("\t"," | ")).toList());}
        rows.add("Koordinaten sichtbar. Nur lokale Wiedergabe, keine Akteurs-/Basisattribution. HUD-Beobachtungen, Regeln/Cooldowns, Listener, Modulstatus, Profile und Spieler bleiben unverändert. Neue/gruppierte/abgelaufene Ereignisse oder geänderte Lebensdauer verwerfen die Prüfung. Kein Undo oder automatisches Speichern.");
        String action=switch(plan.action()){case REMOVE->"Ereignis entfernen";case CLEAR->"Historie leeren";case EXPORT->"Ansicht kopieren";};
        return new ValueReviewScreen(back,"Nova · Sound-Verlauf prüfen",rows,"Erfasster Stand · Änderung = erneut prüfen",action,
            ()->lifetime==sounds.historyLifetimeRevision() && plan.current(),()->Minecraft.getInstance().level!=null && Minecraft.getInstance().player!=null,()->{
                var model=sounds.historyModel();return switch(plan.action()){
                    case REMOVE->model.remove(plan)?"Erfasste Gruppe entfernt · andere bleiben":"Verlauf geändert · nichts entfernt";
                    case CLEAR->model.clear(plan)?"Nur Historie geleert · HUD und Regeln bleiben":"Verlauf geändert · nichts geleert";
                    case EXPORT->{var text=model.export(plan);if(text.isEmpty())yield "Verlauf geändert · nichts kopiert";Minecraft.getInstance().keyboardHandler.setClipboard(text.get());yield "Erfasste Ansicht ausdrücklich lokal kopiert";}
                };
            });
    }
    static ValueReviewScreen respawnDetails(Screen back,dev.unknownnova.core.features.combined.RespawnHistory.Attempt entry){
        var rows=respawnRows(List.of(entry));
        rows.add("Eingefrorene lokale Versuchsdaten, keine Liveansicht. Todpunkt-Ergebnis beschreibt nur das optionale Anhängen eines Sitzungspunkts: aus / angelegt / nicht angelegt. Nicht angelegt liefert keinen Beweis für die Ursache. Fehlende Position bleibt ausdrücklich unbekannt.");
        rows.add("Ein lokaler Respawn-Versuch ist keine Serverbestätigung, kein Todesgrund und kein Hardcore-/Serverzustandsnachweis. Keine neue Respawn-Anfrage, Spielerbewegung oder Weltabfrage durch diese Leseansicht.");
        return new ValueReviewScreen(back,"Nova · Respawn-Versuch",rows,"Erfasster Stand · nicht Servererfolg",null,()->true,()->false,null);
    }
    private static ArrayList<String> respawnRows(List<dev.unknownnova.core.features.combined.RespawnHistory.Attempt> entries){
        var rows=new ArrayList<String>();
        for(var e:entries){rows.add("Lokaler Versuch #"+e.id());rows.add("Todpunkt: "+e.waypoint()+" · "+dev.unknownnova.core.features.combined.RespawnHistoryView.outcome(e));var p=e.point();
            if(p==null)rows.add("Position: nicht verfügbar (nicht 0 / 0 / 0)");
            else{rows.add("Name: "+p.name());rows.add("Dimension: "+p.dimension());rows.add("Blockposition: "+p.x()+" / "+p.y()+" / "+p.z());}
        }return rows;
    }
    static ValueReviewScreen respawnHistory(Screen back,dev.unknownnova.core.features.combined.RespawnHistory history,dev.unknownnova.core.features.combined.RespawnHistory.Review plan){
        var rows=new ArrayList<String>();
        rows.add(switch(plan.action()){case REMOVE->"Genau den erfassten lokalen Versuch entfernen";case CLEAR->"Gesamten erfassten Versuchsverlauf leeren, auch filterverdeckte Einträge";case EXPORT->"Erfasste gefilterte Versuche einmalig in die Zwischenablage kopieren";});
        rows.add("Erfasste Versuche: "+plan.entries().size());rows.addAll(respawnRows(plan.entries()));
        if(plan.action()==dev.unknownnova.core.features.combined.RespawnHistory.Action.EXPORT){rows.add("Vollständiger Export (Tabulator als | gezeigt; kein Importformat):");rows.addAll(plan.text().lines().map(line->line.replace("\t"," | ")).toList());}
        rows.add("Lokale Versuche, keine Serverbestätigungen. Koordinaten sichtbar; fehlende Positionen werden als - exportiert. Nur RAM-Historie: bestehende Tod-/Wegpunkte und Zielwahl, Anfragezähler, Auto-Respawn, Modulstatus, Einstellungen und Profile bleiben unverändert. Jede neue Historienrevision verwirft die Prüfung; kein Undo oder automatisches Speichern.");
        String action=switch(plan.action()){case REMOVE->"Versuch entfernen";case CLEAR->"Verlauf bestätigen";case EXPORT->"Versuche kopieren";};
        return new ValueReviewScreen(back,"Nova · Respawn-Verlauf prüfen",rows,"Erfasster Stand · separat bestätigen",action,plan::current,
            ()->Minecraft.getInstance().level!=null && Minecraft.getInstance().player!=null,()->switch(plan.action()){
                case REMOVE->history.remove(plan)?"Erfassten Versuch entfernt · Wegpunkte bleiben":"Verlauf geändert · nichts entfernt";
                case CLEAR->history.clear(plan)?"Nur Versuchsverlauf geleert · Wegpunkte bleiben":"Verlauf geändert · nichts geleert";
                case EXPORT->{var text=history.export(plan);if(text.isEmpty())yield "Verlauf geändert · nichts kopiert";Minecraft.getInstance().keyboardHandler.setClipboard(text.get());yield "Erfasste Versuche ausdrücklich lokal kopiert";}
            });
    }
    List<String> capturedLines(){return source;}
    private int rows(){return Math.max(1,(height-132)/14);}
    private void discard(){live=false;if(confirm!=null)confirm.active=false;}
    private void guard(){
        if(commit==null)return;
        if(live && (!minecraft.isWindowActive() || minecraft.level!=level || minecraft.getConnection()!=connection || !current.getAsBoolean())){discard();notice="Prüfung verworfen · Fokus/Welt/Werte geändert";}
        if(confirm!=null)confirm.active=live && allowed.getAsBoolean();
    }
    @Override protected void init(){
        if(initialized && commit!=null)discard();initialized=true;
        var wrapped=new ArrayList<String>();
        for(String value:source){String rest=value;while(!rest.isEmpty()){String part=font.plainSubstrByWidth(rest,Math.max(1,width-24));if(part.isEmpty())part=rest.substring(0,1);wrapped.add(part);rest=rest.substring(part.length());}}
        lines=List.copyOf(wrapped);
        previous=addRenderableWidget(Button.builder(Component.literal("<"),b->{page--;paging();}).bounds(12,42,36,20).build());
        next=addRenderableWidget(Button.builder(Component.literal(">"),b->{page++;paging();}).bounds(52,42,36,20).build());
        if(commit!=null)confirm=addRenderableWidget(Button.builder(Component.literal(action),b->{
            guard();if(!live || !allowed.getAsBoolean())return;discard();
            try{notice=commit.run();}catch(java.io.IOException failure){notice="Datei geändert/belegt oder IO abgelehnt · neue Prüfung nötig";}
            catch(IllegalStateException | IllegalArgumentException invalid){notice="Nicht ausgeführt · Zustand/Standardwerte unpassend";}
        }).bounds(12,height-54,Math.min(188,width-112),20).build());
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->onClose()).bounds(width-92,height-54,80,20).build());paging();guard();
    }
    private void paging(){page=Math.max(0,Math.min(page,Math.max(0,(lines.size()-1)/rows())));previous.active=page>0;next.active=(page+1)*rows()<lines.size();}
    @Override public void tick(){guard();super.tick();}
    @Override public void removed(){discard();super.removed();}
    @Override public void onClose(){discard();minecraft.gui.setScreen(back);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        guard();g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        g.text(font,font.plainSubstrByWidth(title.getString(),width-24),12,16,NovaTheme.TEXT);
        g.text(font,"Seite "+(page+1)+" / "+Math.max(1,(lines.size()+rows()-1)/rows()),100,48,NovaTheme.MUTED);
        for(int i=page*rows();i<Math.min(lines.size(),(page+1)*rows());i++)g.text(font,lines.get(i),12,74+(i%rows())*14,NovaTheme.TEXT);
        g.text(font,font.plainSubstrByWidth(notice,width-24),12,height-24,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
}
