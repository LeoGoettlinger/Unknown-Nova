package net.spectre.client.module.impl.misc.sound;

import com.google.gson.JsonParser;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SoundPolicyTest {
    private static final String UUID="3dd6b8f8-69ea-46c3-a779-d57715b370ac";
    @Test void policyRoundTripRetainsRulesZonesTrustAndProfilesButNeverEvidenceOrEnabledState() {
        var state=new SoundDetectorSettings();state.enabled=true;state.rules.add(new SoundDetectorSettings.Rule());
        var zone=new SoundDetectorSettings.Zone();zone.dimension="minecraft:overworld";zone.x=123.5;state.zones.add(zone);state.trustedUuids.add(UUID);state.saveProfile("EXAMPLE.ORG:25565");
        String encoded=SoundPolicy.snapshot(state).toString();assertFalse(JsonParser.parseString(encoded).getAsJsonObject().has("enabled"));
        var restored=new SoundDetectorSettings();SoundPolicy.restore(restored,encoded);
        assertFalse(restored.enabled);assertEquals(1,restored.rules.size());assertEquals(123.5,restored.zones.getFirst().x);
        assertEquals(List.of(UUID),restored.trustedUuids);assertEquals(1,restored.profiles.size());assertTrue(restored.profiles.get("example.org:25565").settings.profiles.isEmpty());
    }
    @Test void malformedOrUnrelatedPolicyLeavesExistingPolicyAndTogglesIntact() {
        var state=new SoundDetectorSettings();state.enabled=true;var rule=new SoundDetectorSettings.Rule();rule.name="Keep this";state.rules.add(rule);
        String original=SoundPolicy.snapshot(state).toString();
        for(String invalid:List.of("[1]","{","{\"enabled\":false}","{\"trustedUuids\":[\"not-a-uuid\"]}","{\"rules\":false}")) {
            assertThrows(RuntimeException.class,()->SoundPolicy.restore(state,invalid));
            assertEquals(original,SoundPolicy.snapshot(state).toString());assertTrue(state.enabled);
        }
    }
    @Test void inputLimitsRejectLargeAndDeepJsonBeforeDeserialization() {
        var state=new SoundDetectorSettings();
        assertThrows(IllegalArgumentException.class,()->SoundPolicy.restore(state," ".repeat(SoundPolicy.MAX_TEXT+1)));
        assertThrows(IllegalArgumentException.class,()->SoundPolicy.restore(state,"[".repeat(33)+"]".repeat(33)));
        assertThrows(IllegalArgumentException.class,()->SoundPolicy.restore(state,null));
        SoundPolicy.restore(state,"{\"rules\":[{\"name\":\"{{{{{{{{{{ escaped \\\" quote\"}]}");
        assertEquals(1,state.rules.size());
    }
    @Test void policySnapshotsHaveNoSharedMutableRuleObjects() {
        var first=new SoundDetectorSettings();first.rules.add(new SoundDetectorSettings.Rule());
        var second=new SoundDetectorSettings();SoundPolicy.restore(second,SoundPolicy.snapshot(first).toString());
        second.rules.getFirst().name="Changed";assertEquals("Custom rule",first.rules.getFirst().name);
    }
    @Test void importedRuleZoneAndProfileCountsAreSanitized() {
        var state=new SoundDetectorSettings();var json=new com.google.gson.JsonObject();var rules=new com.google.gson.JsonArray();var zones=new com.google.gson.JsonArray();
        for(int i=0;i<100;i++){rules.add(new com.google.gson.JsonObject());zones.add(new com.google.gson.JsonObject());}
        json.add("rules",rules);json.add("zones",zones);SoundPolicy.restore(state,json.toString());
        assertEquals(64,state.rules.size());assertEquals(64,state.zones.size());
    }
    @Test void uuidValidationDoesNotBindNamesOrTruncatedJavaUuidForms() {
        assertTrue(SoundPolicy.validUuid(UUID));assertFalse(SoundPolicy.validUuid("Alex"));assertFalse(SoundPolicy.validUuid("1-1-1-1-1"));assertFalse(SoundPolicy.validUuid(null));
    }
    private SoundIncident incident() {
        var event=new SoundObservation(100,SoundObservation.Route.ENTITY_SOUND,"minecraft:block.chest.open","containers","container.open","Chest opened","minecraft:chest",1234,64,-9876,42,UUID,"PrivatePlayer",SoundObservation.Actor.PLAYER,1,1,1,0,0,false,50);
        return new SoundIncident(1,"container.open","Chest opened","containers","minecraft:chest",event.soundId(),event.x(),event.y(),event.z(),UUID,"PrivatePlayer",event.actor(),false,1,50,SoundIncident.Priority.WARNING,"Event identifies a remote player",100,100,false,List.of(event));
    }
    @Test void hiddenHistoryOmitsIdentityCoordinatesAndRawEvidence() {
        String exported=SoundPolicy.history(List.of(incident()),true,true,7);
        assertFalse(exported.contains(UUID));assertFalse(exported.contains("PrivatePlayer"));assertFalse(exported.contains("1234"));assertFalse(exported.contains("-9876"));assertFalse(exported.contains("evidence"));assertTrue(exported.contains("droppedObservations"));
    }
    @Test void explicitUnredactedHistoryKeepsObservedFieldsButNeverRawEvidence() {
        String exported=SoundPolicy.history(List.of(incident()),false,false,0);
        assertTrue(exported.contains(UUID));assertTrue(exported.contains("PrivatePlayer"));assertTrue(exported.contains("1234"));assertFalse(exported.contains("evidence"));
    }
    @Test void presentationCannotRevealIdentityViaActorTemplateWhenPrivacyActive() {
        var state=new SoundDetectorSettings();state.titleTemplate="{actor}: {event}";state.detailTemplate="{actor} {coordinates}";state.hideCoordinates=true;
        String lines=String.join(" ",SoundPresentation.lines(state,incident(),true,0,64,0,100));
        assertTrue(lines.contains("Identified player"));assertFalse(lines.contains("PrivatePlayer"));assertFalse(lines.contains(UUID));assertFalse(lines.contains("1234"));
    }
    @Test void presentationIncludesCoordinatesOnlyWhenBothVisibilityControlsPermitThem() {
        var state=new SoundDetectorSettings();state.detailTemplate="{coordinates}";state.compact=true;state.showCoordinates=true;state.hideCoordinates=false;
        assertTrue(SoundPresentation.lines(state,incident(),false,0,64,0,100)[1].contains("1234"));
        state.hideCoordinates=true;assertFalse(SoundPresentation.lines(state,incident(),false,0,64,0,100)[1].contains("1234"));
    }
    @Test void loadingServerProfilePreservesEnabledStateAndDoesNotShareMutableRules() {
        var state=new SoundDetectorSettings();state.enabled=true;state.rules.add(new SoundDetectorSettings.Rule());state.range=50;state.saveProfile("EXAMPLE.ORG");
        state.rules.clear();state.range=200;assertTrue(state.loadProfile("example.org"));assertTrue(state.enabled);assertEquals(50,state.range);assertEquals(1,state.rules.size());
        state.rules.getFirst().name="Changed";assertTrue(state.loadProfile("example.org"));assertEquals("Custom rule",state.rules.getFirst().name);
    }
}
