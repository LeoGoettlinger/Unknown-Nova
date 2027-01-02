package dev.unknownnova.core;

import java.util.*;

/** Captured built-in defaults for ONE registered module. No timers, IO or activation. */
public final class SettingsReset {
    private SettingsReset(){}
    public record Difference(String id,String title,String before,String after){}
    public static final class Review {
        private final ModuleRegistry registry;
        private final String id;
        private final long lifecycle;
        private final List<Setting<?>> settings;
        private final List<Long> revisions;
        private final List<Difference> differences;
        private boolean used;
        private Review(ModuleRegistry registry,String id,String settingId){
            this.registry=Objects.requireNonNull(registry);this.id=ModuleDefinition.id(id);
            var all=registry.definitions().stream().filter(d->d.id().equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Unknown module")).settings();
            this.settings=settingId==null?all:List.of(all.stream().filter(s->s.id().equals(settingId)).findFirst().orElseThrow(()->new IllegalArgumentException("Unknown setting")));
            lifecycle=registry.revision();revisions=settings.stream().map(Setting::revision).toList();
            var changes=new ArrayList<Difference>();
            for(var setting:settings)if(!Objects.equals(setting.value(),setting.initialValue()))changes.add(new Difference(setting.id(),setting.title(),setting.value().toString(),setting.initialValue().toString()));
            differences=List.copyOf(changes);
        }
        public List<Difference> differences(){registry.definitions();return differences;}
        public boolean current(){
            registry.definitions();if(!used && (lifecycle!=registry.revision() || !revisions.equals(settings.stream().map(Setting::revision).toList())))used=true;
            return !used;
        }
        public boolean allowed(){return current() && registry.state(id)==ModuleRegistry.State.DISABLED;}
        public boolean apply(){
            registry.definitions();if(!current())return false;used=true;
            if(registry.state(id)!=ModuleRegistry.State.DISABLED)throw new IllegalStateException("Disable/reset module explicitly first");
            // Revalidate ALL typed defaults before the first mutation, including custom predicates.
            for(var setting:settings)validateDefault(setting);
            for(var setting:settings)setting.reset();
            return true;
        }
    }
    private static <T> void validateDefault(Setting<T> setting){setting.validate(setting.initialValue());}
    public static Review prepare(ModuleRegistry registry,String id){return new Review(registry,id,null);}
    public static Review prepare(ModuleRegistry registry,String id,String settingId){return new Review(registry,id,ModuleDefinition.id(settingId));}
}
