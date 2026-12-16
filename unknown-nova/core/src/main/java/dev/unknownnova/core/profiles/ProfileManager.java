package dev.unknownnova.core.profiles;

import dev.unknownnova.core.*;
import dev.unknownnova.core.features.timers.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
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
    private record Plan(List<Runnable> changes,Set<String> favorites,int[] durations) {}
    private Plan validate(byte[] bytes){
        // The same pure planner protects load, clipboard transfers and stored-profile copies.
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
        return new Plan(changes,nextFavorites,durations);
    }
    public void apply(byte[] bytes){
        var plan=validate(bytes);var durations=plan.durations();
        for(var definition:modules.definitions())if(modules.state(definition.id())!=ModuleRegistry.State.DISABLED)
            throw new IllegalStateException("Vor dem Laden alle Module ausschalten und Fehler explizit zurücksetzen");
        for(int i=0;i<durations.length;i++)if(timers.timers().running(i))throw new IllegalStateException("Vor dem Laden Timer pausieren");
        plan.changes().forEach(Runnable::run);
        for(int i=0;i<durations.length;i++)timers.timers().setDurationSeconds(i,durations[i]);
        favorites.clear();favorites.addAll(plan.favorites());
    }
    /** Immutable staged bytes, never a live reference to the clipboard/file or a load request. */
    public static final class Transfer {
        private final byte[] bytes;
        private final int entries;
        private Transfer(byte[] bytes){this.bytes=bytes.clone();entries=ProfileCodec.decode(bytes).size();}
        public int size(){return bytes.length;}
        public int entries(){return entries;}
    }
    private Transfer transfer(byte[] bytes){validate(bytes);return new Transfer(ProfileCodec.encode(ProfileCodec.decode(bytes)));}
    public Transfer prepareImport(String text){
        modules.definitions();
        if(text==null || text.length()>ProfileCodec.MAX_BYTES)throw new IllegalArgumentException("Profiltext zu groß/fehlend");
        // Never silently replace non-ASCII characters (including unpaired surrogates) on conversion.
        for(int i=0;i<text.length();i++)if(text.charAt(i)>127)throw new IllegalArgumentException("Nur Nova-ASCII-Profiltext");
        return transfer(text.getBytes(StandardCharsets.US_ASCII));
    }
    public Transfer prepareCopy(String source)throws IOException{modules.definitions();return transfer(store.read(source));}
    public String exportText(String source)throws IOException{return new String(prepareCopy(source).bytes,StandardCharsets.US_ASCII);}
    /** Create only; a destination created since preview must also fail, never be replaced. No apply. */
    public void writeTransfer(String target,Transfer staged)throws IOException{
        modules.definitions();ProfileCodec.name(target);Objects.requireNonNull(staged);validate(staged.bytes);
        store.save(target,staged.bytes,false);
    }
    public void save(String name,boolean replace)throws IOException{store.save(name,snapshot(),replace);}
    public void load(String name)throws IOException{modules.definitions();apply(store.read(name));}
    public void delete(String name)throws IOException{modules.definitions();store.delete(name);}
    public void disableAll(){for(var definition:modules.definitions())if(modules.state(definition.id())==ModuleRegistry.State.ENABLED)modules.disable(definition.id());}
}
