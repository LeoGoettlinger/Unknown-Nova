package dev.unknownnova.core.features.timers;

import dev.unknownnova.core.Category;
import dev.unknownnova.core.ClientModule;
import dev.unknownnova.core.ModuleDefinition;
import dev.unknownnova.core.ModuleScope;
import java.util.List;

/** Nova lifecycle adapter; the first isolated Donut feature port, not a donor foundation. */
public final class ProgressTimerModule implements ClientModule {
    public static final String ID = "progress-timers";
    private final CountdownTimers timers;
    private boolean active;
    private final ProgressMilestones milestones = new ProgressMilestones();
    private final ModuleDefinition definition = new ModuleDefinition(ID, "Progress Timers",
        "Drei Echtzeit-Timer, manuelle Stufen/Funde und HUD-Position. Profile nur explizit; keine automatische Erkennung.", Category.INTERFACE, milestones.settings());
    public ProgressTimerModule() { this(new CountdownTimers()); }
    public ProgressTimerModule(CountdownTimers timers) { this.timers = java.util.Objects.requireNonNull(timers); }
    @Override public ModuleDefinition definition() { return definition; }
    public ProgressMilestones milestones() { return milestones; }
    public CountdownTimers timers() { return timers; }
    public boolean active() { return active; }
    public void start(int index) { if (!active) throw new IllegalStateException("Enable module explicitly first"); timers.start(index); }
    @Override public void onEnable(ModuleScope scope) { scope.own(timers::pauseAll); active = true; }
    @Override public void onTick() { timers.tick(); }
    @Override public void onDisable() { active = false; timers.pauseAll(); }
}
