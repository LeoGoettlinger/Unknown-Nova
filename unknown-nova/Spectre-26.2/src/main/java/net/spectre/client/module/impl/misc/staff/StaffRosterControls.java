package net.spectre.client.module.impl.misc.staff;

import com.google.gson.JsonElement;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.spectre.client.module.setting.*;

/** Original Spectre widgets and private module config; no duplicate registry, editor screen or data file. */
public final class StaffRosterControls {
    private final StaffDetectorSettings state;
    private final BiConsumer<String,Setting> register;
    private final Consumer<String> message;
    private final BooleanSupplier visible;
    private final Supplier<String> server;
    private final Runnable reset;
    private final Setting persistent;
    public final ModeSetting section;
    private final StringSetting member;
    private final NumberSetting slot;
    private final BooleanSetting hud,chat,spectator,invisible,vanish,completion,loss;
    private final NumberSetting range,interval,samples,evidence,cooldown,rows;

    public StaffRosterControls(StaffDetectorSettings state,BiConsumer<String,Setting> register,BooleanSupplier visible,Supplier<String> server,Runnable reset,Consumer<String> message) {
        this.state=state;this.register=register;this.visible=visible;this.server=server;this.reset=reset;this.message=message;
        section=add("roster-controls",new ModeSetting("Roster Settings","Members","Members","Detection","Presentation"));section.visibleWhen(visible);
        member=add("roster-member",new StringSetting("Username To Observe / Exact UUID",""));member.privateValue();group(member,"Members");
        slot=add("roster-slot",new NumberSetting("Member Slot (zero based)",0,0,127).step(1));slot.privateValue();group(slot,"Members");
        action("roster-add","Add Member For Current Server","Members",()->mutate(()->{
            if(!state.add(server.get(),member.get()))throw new IllegalArgumentException("Already in this server roster.");
        }));
        action("roster-remove","Remove Selected Member","Members",()->mutate(()->{
            var list=state.roster(server.get());int index=slot.getInt();
            if(index>=list.size())throw new IllegalArgumentException("No member in that slot.");
            state.remove(server.get(),list.get(index));
        }));
        action("roster-list","Current Server Roster Summary","Members",()->{
            List<StaffDetectorSettings.Member> list=state.roster(server.get());
            message.accept("Saved members: "+list.size()+". UUID binding requires a received profile; names alone do not trigger detection.");
            // Names are deliberately not printed here; private roster clipboard export is explicit.
        });
        action("roster-load", "Load Selected Member Into Input", "Members", () -> {
            var list=state.roster(server.get());int index=slot.getInt();
            if(index>=list.size()){message.accept("No member in that slot.");return;}
            var selected=list.get(index);member.set(selected.name.isEmpty()?selected.uuid:selected.name);
            message.accept(selected.id()==null?"Username awaiting a received UUID; not detected by name alone.":"Selected member is bound to a UUID. A reused username cannot change this binding.");
        });
        hud=bool("roster-show-hud","Show Roster In Staff HUD",state.showHud,"Presentation");
        chat=bool("roster-chat","Roster Chat Alerts",state.chatAlerts,"Presentation");
        spectator=bool("roster-spectator","Reported Spectator Alerts",state.spectatorAlerts,"Detection");
        invisible=bool("roster-invisible","Invisible Nearby Alerts",state.invisibilityAlerts,"Detection");
        vanish=bool("roster-unlisted","Possible Tab-Hidden Alerts",state.vanishAlerts,"Detection");
        loss=bool("roster-loss","Roster Removed Alerts (uncertain)",state.rosterAlerts,"Detection");
        completion=bool("roster-completion","Opt-in /msg Completion Requests",false,"Detection");
        range=number("roster-range","Nearby Body Range",state.nearbyRange,8,256,"Detection");
        interval=number("roster-interval","Completion Interval Seconds",state.completionIntervalSeconds,6,120,"Detection");
        samples=number("roster-samples","Required Consecutive Replies",state.requiredSamples,2,10,"Detection");
        evidence=number("roster-evidence","Evidence Lifetime Seconds",state.evidenceSeconds,10,180,"Detection");
        cooldown=number("roster-cooldown","Per-Kind Alert Cooldown Seconds",state.alertCooldownSeconds,10,300,"Presentation");
        rows=number("roster-rows","Maximum Staff HUD Rows",state.maxHudRows,1,8,"Presentation");
        interval.visibleWhen(()->visible.getAsBoolean()&&section.is("Detection")&&completion.get());
        samples.visibleWhen(()->visible.getAsBoolean()&&section.is("Detection")&&completion.get());
        persistent=add("private-staff-rosters",new Setting("Private Server Staff Rosters") {
            @Override public JsonElement serialize(){return StaffRosterData.snapshot(state);}
            @Override protected void deserializeValue(JsonElement element){
                try{StaffRosterData.restore(state,element==null?"{}":element.toString());reset.run();}
                catch(RuntimeException e){message.accept("Invalid staff roster ignored; existing roster preserved.");}
            }
        });persistent.privateValue();persistent.visibleWhen(()->false);
    }
    public void sync() {
        state.showHud=hud.get();state.chatAlerts=chat.get();state.spectatorAlerts=spectator.get();state.invisibilityAlerts=invisible.get();state.vanishAlerts=vanish.get();state.rosterAlerts=loss.get();state.completionChecks=completion.get();
        state.nearbyRange=range.getInt();state.completionIntervalSeconds=interval.getInt();state.requiredSamples=samples.getInt();state.evidenceSeconds=evidence.getInt();state.alertCooldownSeconds=cooldown.getInt();state.maxHudRows=rows.getInt();
    }
    public void touch(){persistent.notifyChanged();}
    public void mutate(Runnable operation) {
        String before=StaffRosterData.snapshot(state).toString();
        try {
            operation.run();state.sanitize();
            if(StaffRosterData.snapshot(state).toString().length()>StaffRosterData.MAX_TEXT)throw new IllegalArgumentException("Roster size limit reached.");
            reset.run();touch();message.accept("Private staff roster updated for this server.");
        }catch(RuntimeException e){StaffRosterData.restore(state,before);message.accept(e instanceof IllegalArgumentException?e.getMessage():"Roster update rejected; old roster preserved.");}
    }
    public void action(String id,String name,String group,Runnable operation){group(add(id,new ActionSetting(name,operation)),group);}
    private <T extends Setting>T add(String id,T setting){register.accept(id,setting);return setting;}
    private void group(Setting setting,String group){setting.visibleWhen(()->visible.getAsBoolean()&&section.is(group));}
    private BooleanSetting bool(String id,String name,boolean value,String group){var setting=add(id,new BooleanSetting(name,value));group(setting,group);return setting;}
    private NumberSetting number(String id,String name,int value,int min,int max,String group){var setting=add(id,new NumberSetting(name,value,min,max).step(1));group(setting,group);return setting;}
}
