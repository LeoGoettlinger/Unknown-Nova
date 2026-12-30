"""Source boundaries only; executable fake-clock/native/world evidence is separate."""
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[2]
CORE=ROOT/'core/src/main/java/dev/unknownnova/core/features/timers/CountdownTimers.java'
UI=ROOT/'fabric/src/main/java/dev/unknownnova/fabric/TimerScreen.java'
class TimerToolsContracts(unittest.TestCase):
    def test_remaining_is_bounded_and_does_not_start_or_change_duration(self):
        model=CORE.read_text().split('public boolean adjustRemainingSeconds(')[1].split('public record CopyTarget')[0]
        for token in ['delta < -MAX_SECONDS','delta > MAX_SECONDS','Math.max(0,Math.min(durations[index]*1000L','if(after==0)running[index]=false','else if(running[index])']:self.assertIn(token,model)
        for forbidden in ['start(index)', 'durations[index]=', 'completed(index)']:self.assertNotIn(forbidden,model)
    def test_copy_has_opaque_owner_revision_and_paused_targets(self):
        model=CORE.read_text()
        for token in ['private DurationCopy(', 'java.util.List.copyOf(targets)', 'plan.owner!=this','tick();if(!plan.current())return false','if(running[i])throw new IllegalStateException','revision++;return true']:self.assertIn(token,model)
        apply=model.split('public boolean apply(DurationCopy plan)')[1].split('public void tick()')[0]
        for forbidden in ['start(', 'reset(', 'clearCompletions(', 'running[target.timer()]=true']:self.assertNotIn(forbidden,apply)
    def test_bounded_immutable_ram_history_and_world_cleanup(self):
        model=CORE.read_text()
        for token in ['COMPLETION_LIMIT=16','java.util.List.copyOf(completions)','completions.removeFirst()','running[index] = false; revision++;completed(index)']:self.assertIn(token,model)
        client=(ROOT/'fabric/src/main/java/dev/unknownnova/fabric/NovaClient.java').read_text()
        self.assertIn('timers.timers().pauseAll(); timers.timers().clearCompletions();',client)
        ui=UI.read_text()
        for token in ['Kopie bestätigen','Leeren bestätigen','contextLevel==minecraft.level','contextConnection==minecraft.getConnection()','contextRevision==modules.revision()','minecraft.isWindowActive()','pending!=captured','confirm!=b','clear!=b','generation!=viewGeneration','void removed(){discard()','void onClose(){discard()']:self.assertIn(token,ui)
        for forbidden in ['Files.', 'sendCommand', '.save(', '.setClipboard(']:self.assertNotIn(forbidden,ui)
    def test_real_native_and_world_probes_are_present_without_forcing_registry_ticks(self):
        core=(ROOT/'core/src/test/java/dev/unknownnova/core/TimerContracts.java').read_text()
        for token in ['remainingCorrections();durationCopies();completionHistory();','!timers.apply(stale)','timers.completions().equals(entries)','Integer.MIN_VALUE']:self.assertIn(token,core)
        native=(ROOT/'fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        world=(ROOT/'fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        self.assertIn('UNKNOWN_NOVA_TIMER_TOOLS_SCREEN_PASS',native)
        for token in ['testTimerTools();','UNKNOWN_NOVA_TIMER_TOOLS_WORLD_PASS','copy rejects changed-and-restored revision ABA before tick','actual dimension boundary pauses timers and clears expiration history','real expirations append once and retain newest sixteen']:self.assertIn(token,world)
        self.assertNotIn('modules().tick()',world)
