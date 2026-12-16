package dev.unknownnova.core.profiles;

import dev.unknownnova.core.*;
import dev.unknownnova.core.features.timers.*;
import java.io.IOException;
import java.util.*;

/** One explicit snapshot format for Nova settings/favorites/durations. No enabled state,
 * running clocks, remaining time, input bindings, account data or donor config trees.
 */
public final class ProfileManager {
    private final ModuleRegistry modules;
    private final ProgressTimerModule timers;
    private final Set<String> favorites;
    private final ProfileStore store;
    private static final List<String> TIMER_KEYS=List.of("timer.duration-a","timer.duration-b","timer.duration-c");
    public ProfileManager(ModuleRegistry modules,ProgressTimerModule timers,Set<String> favorites,ProfileStore store){
        this.modules=Objects.requireNonNull(modules);this.timers=Objects.requireNonNull(timers);this.favorites=Objects.requireNonNull(favorites);this.store=Objects.requireNonNull(store);
    }
    public List<String> list()throws IOException{modules.definitions();return store.list();}
    private Map<String,Setting<?>> settings(){
        var result=new TreeMap<String,Setting<?>>();
        for(var module:modules.definitions())for(var setting:module.settings())result.put("setting."+module.id()+"."+setting.id(),setting);
        return result;
    }
    private static String encode(Object value){
        if(value instanceof Boolean)return "b:"+value;
        if(value instanceof Integer)return "i:"+value;
        if(value instanceof Double number && Double.isFinite(number))return "d:"+value;
        throw new IllegalArgumentException("Nicht unterstützter Setting-Typ");
    }
    public byte[] snapshot(){
        var result=new TreeMap<String,String>();settings().forEach((key,setting)->result.put(key,encode(setting.value())));
        for(var definition:modules.definitions())result.put("favorite."+definition.id(),"b:"+favorites.contains(definition.id()));
        for(int i=0;i<CountdownTimers.COUNT;i++)result.put(TIMER_KEYS.get(i),"i:"+timers.timers().durationSeconds(i));
        return ProfileCodec.encode(result);
    }
    private static Object parse(String text,Object current){
        if(current instanceof Boolean){if(text.equals("b:true"))return true;if(text.equals("b:false"))return false;}
        else if(current instanceof Integer && text.matches("i:-?(?:0|[1-9][0-9]*)"))return Integer.valueOf(text.substring(2));
        else if(current instanceof Double && text.startsWith("d:")){
            double number=Double.parseDouble(text.substring(2));if(Double.isFinite(number))return number;
        }
        throw new IllegalArgumentException("Profiltyp/-wert passt nicht zur installierten Nova-Version");
    }
    @SuppressWarnings("unchecked") private static <T> Runnable prepare(Setting<T> setting,Object value){
        T candidate=(T)value;setting.validate(candidate);return ()->setting.set(candidate);
    }
    public void apply(byte[] bytes){
        // Decode, exact-key/type/range validation and safety checks finish BEFORE any setting changes.
        var incoming=ProfileCodec.decode(bytes);var expected=ProfileCodec.decode(snapshot());
        if(!incoming.keySet().equals(expected.keySet()))throw new IllegalArgumentException("Profil passt nicht zu diesen Nova-Settings");
        var changes=new ArrayList<Runnable>();
        for(var entry:settings().entrySet())changes.add(prepare(entry.getValue(),parse(incoming.get(entry.getKey()),entry.getValue().value())));
        var nextFavorites=new HashSet<String>();
        for(var definition:modules.definitions())if((Boolean)parse(incoming.get("favorite."+definition.id()),false))nextFavorites.add(definition.id());
        int[] durations=new int[CountdownTimers.COUNT];
        for(int i=0;i<durations.length;i++){
            durations[i]=(Integer)parse(incoming.get(TIMER_KEYS.get(i)),0);
            if(durations[i]<1 || durations[i]>CountdownTimers.MAX_SECONDS)throw new IllegalArgumentException("Ungültige Timerdauer");
        }
        for(var definition:modules.definitions())if(modules.state(definition.id())!=ModuleRegistry.State.DISABLED)
            throw new IllegalStateException("Vor dem Laden alle Module ausschalten und Fehler explizit zurücksetzen");
        for(int i=0;i<durations.length;i++)if(timers.timers().running(i))throw new IllegalStateException("Vor dem Laden Timer pausieren");
        changes.forEach(Runnable::run);
        for(int i=0;i<durations.length;i++)timers.timers().setDurationSeconds(i,durations[i]);
        favorites.clear();favorites.addAll(nextFavorites);
    }
    public void save(String name,boolean replace)throws IOException{store.save(name,snapshot(),replace);}
    public void load(String name)throws IOException{modules.definitions();apply(store.read(name));}
    public void delete(String name)throws IOException{modules.definitions();store.delete(name);}
    public void disableAll(){for(var definition:modules.definitions())if(modules.state(definition.id())==ModuleRegistry.State.ENABLED)modules.disable(definition.id());}
}
