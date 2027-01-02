package net.spectre.client.module.impl.misc.staff;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StaffRosterDataTest {
    private static final String A="c458951b-707e-486b-a35a-d46ddf1411da",B="b10213f0-7439-48d0-8f57-524065af2fb9";
    @Test void usernameAloneCannotProduceAWatchedIdentity() {
        var state=new StaffDetectorSettings();assertTrue(state.add("Example.Org","KnownStaff"));
        assertNull(state.roster("example.org").getFirst().id());
        assertFalse(StaffRosterData.bind(state,"other.example",A,"KnownStaff"));
        assertNull(state.roster("example.org").getFirst().id());
        assertTrue(StaffRosterData.bind(state,"EXAMPLE.ORG",A,"knownstaff"));
        assertEquals(UUID.fromString(A),state.roster("example.org").getFirst().id());
    }
    @Test void aReusedNameNeverRebindsAnObservedUuid() {
        var state=new StaffDetectorSettings();state.add("s","KnownStaff");StaffRosterData.bind(state,"s",A,"KnownStaff");
        assertFalse(StaffRosterData.bind(state,"s",B,"KnownStaff"));
        assertEquals(A,state.roster("s").getFirst().uuid);
        assertTrue(StaffRosterData.bind(state,"s",A,"RenamedStaff"));assertEquals("RenamedStaff",state.roster("s").getFirst().name);
    }
    @Test void exactUuidCanAcquireAnObservedNameWithoutAnyLookup() {
        var state=new StaffDetectorSettings();state.add("s",A);
        assertTrue(StaffRosterData.bind(state,"s",A,"KnownStaff"));assertEquals("KnownStaff",state.roster("s").getFirst().name);
        assertFalse(StaffRosterData.bind(state,"s","1-1-1-1-1","Other"));assertFalse(StaffRosterData.bind(state,"s",A,"not a name"));
    }
    @Test void rostersRoundTripPrivatelyWithoutControlsOrEnabledFlags() {
        var state=new StaffDetectorSettings();state.enabled=true;state.completionChecks=true;state.add("Example.Org",A);state.add("Other.Server","OtherStaff");
        String text=StaffRosterData.snapshot(state).toString();assertFalse(text.contains("completionChecks"));assertFalse(text.contains("enabled"));
        var restored=new StaffDetectorSettings();StaffRosterData.restore(restored,text);
        assertEquals(2,restored.rosters.size());assertEquals(A,restored.roster("example.org").getFirst().uuid);
        assertFalse(restored.enabled||restored.completionChecks);
        restored.roster("other.server").getFirst().name="Changed";assertEquals("OtherStaff",state.roster("other.server").getFirst().name);
    }
    @Test void malformedImportsPreserveAllExistingServersAndControls() {
        var state=new StaffDetectorSettings();state.enabled=true;state.add("keep",A);String before=StaffRosterData.snapshot(state).toString();
        for(String invalid:List.of("[]","{","{\"s\":false}","{\"s\":[false]}","{\"s\":[{\"uuid\":\"bad\",\"name\":\"ValidName\"}]}","{\"s\":[{\"name\":4}]}","{\"s\":[{\"enabled\":true}]}")) {
            assertThrows(RuntimeException.class,()->StaffRosterData.restore(state,invalid));
            assertEquals(before,StaffRosterData.snapshot(state).toString());assertTrue(state.enabled);
        }
    }
    @Test void sizeAndNestingLimitsAreCheckedBeforeJsonParsing() {
        var state=new StaffDetectorSettings();
        assertThrows(IllegalArgumentException.class,()->StaffRosterData.restore(state," ".repeat(StaffRosterData.MAX_TEXT+1)));
        assertThrows(IllegalArgumentException.class,()->StaffRosterData.restore(state,"[".repeat(9)+"]".repeat(9)));
        assertThrows(IllegalArgumentException.class,()->StaffRosterData.restore(state,null));
    }
    @Test void serverAndMemberLimitsAndDuplicateRemovalRemainBounded() {
        var state=new StaffDetectorSettings();
        for(int i=0;i<StaffDetectorSettings.MAX_SERVERS;i++)assertTrue(state.add("s"+i,"Member"));
        assertThrows(IllegalArgumentException.class,()->state.add("overflow","Member"));
        for(int i=0;i<127;i++)assertTrue(state.add("s0","Staff"+i));
        assertThrows(IllegalArgumentException.class,()->state.add("s0","Overflow"));
        assertFalse(state.add("s0","member"));
        state.remove("s1",state.roster("s1").getFirst());assertFalse(state.rosters.containsKey("s1"));
    }
    @Test void malformedSavedMembersAreSanitizedAndNeverBindToShortUuidForms() {
        var state=new StaffDetectorSettings();var members=new ArrayList<StaffDetectorSettings.Member>();
        members.add(null);members.add(new StaffDetectorSettings.Member("1-1-1-1-1",""));members.add(new StaffDetectorSettings.Member(A,"KnownStaff"));members.add(new StaffDetectorSettings.Member(A,"Duplicate"));
        state.rosters.put("S",members);state.sanitize();assertEquals(1,state.roster("s").size());assertEquals(A,state.roster("s").getFirst().uuid);
    }
    private StaffDetectorEngine.View view(boolean online,boolean listed,boolean spectator,boolean nearby,boolean invisible,boolean possible,boolean removed,boolean recent) {
        return new StaffDetectorEngine.View(UUID.fromString(A),"KnownStaff",online,listed,spectator,nearby,invisible,nearby?12:Double.NaN,possible,removed,0,recent);
    }
    @Test void hudDoesNotTurnAbsenceOrUnlistedProfilesIntoDefiniteVanishOrWatchingClaims() {
        assertEquals("PRESENCE UNKNOWN",StaffRosterPresentation.status(view(false,false,false,false,false,false,false,false)));
        assertEquals("UNLISTED · PRESENCE UNCERTAIN",StaffRosterPresentation.status(view(true,false,false,false,false,false,false,false)));
        assertEquals("ROSTER REMOVED · UNKNOWN",StaffRosterPresentation.status(view(false,false,false,false,false,false,true,false)));
        for(boolean spectator:List.of(false,true))assertFalse(StaffRosterPresentation.status(view(true,false,spectator,false,false,false,false,false)).contains("WATCH"));
    }
    @Test void onlyObservedNearbyBodiesProduceDistanceLabels() {
        assertEquals("INVISIBLE NEARBY · 12m",StaffRosterPresentation.status(view(false,false,false,true,true,false,false,false)));
        assertFalse(StaffRosterPresentation.status(view(true,true,true,false,false,false,false,false)).contains("m"));
        assertEquals("RECENT SPECTATOR REPORT",StaffRosterPresentation.status(view(false,false,false,false,false,false,false,true)));
    }
}
