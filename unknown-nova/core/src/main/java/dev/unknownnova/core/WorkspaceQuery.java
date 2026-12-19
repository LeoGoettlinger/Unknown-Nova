package dev.unknownnova.core;

import java.util.*;

/** Metadata-only search plus explicit state view and deterministic ordering. Never changes modules. */
public final class WorkspaceQuery {
    private WorkspaceQuery(){}
    public enum Filter { ALL,ENABLED,DISABLED,FAULTED }
    public enum Sort { REGISTRY,NAME,FAVORITES }
    public static List<ModuleDefinition> find(List<ModuleDefinition> source,String query,Category category,boolean favoritesOnly,Set<String> favorites,Map<String,ModuleRegistry.State> states,Filter filter,Sort sort){
        Objects.requireNonNull(favorites);Objects.requireNonNull(states);Objects.requireNonNull(filter);Objects.requireNonNull(sort);
        if(source.size()>1024)throw new IllegalArgumentException("Registry view too large");
        for(var definition:source)Objects.requireNonNull(states.get(definition.id()),"Missing module state");
        var found=ModuleSearch.find(source,query,category).stream().filter(d->!favoritesOnly || favorites.contains(d.id())).filter(d->switch(filter){
            case ALL->true;case ENABLED->states.get(d.id())==ModuleRegistry.State.ENABLED;case DISABLED->states.get(d.id())==ModuleRegistry.State.DISABLED;case FAULTED->states.get(d.id())==ModuleRegistry.State.FAULTED;
        });
        Comparator<ModuleDefinition> byName=Comparator.comparing((ModuleDefinition d)->d.title().toLowerCase(Locale.ROOT)).thenComparing(ModuleDefinition::id);
        if(sort==Sort.NAME)found=found.sorted(byName);
        else if(sort==Sort.FAVORITES)found=found.sorted(Comparator.comparing((ModuleDefinition d)->!favorites.contains(d.id())).thenComparing(byName));
        return found.toList();
    }
}
