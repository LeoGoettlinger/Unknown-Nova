package dev.unknownnova.fabric;

import dev.unknownnova.core.Category;
import dev.unknownnova.core.ModuleDefinition;
import dev.unknownnova.core.ModuleRegistry;
import dev.unknownnova.core.WorkspaceQuery;
import dev.unknownnova.core.WorkspaceLayout;
import dev.unknownnova.core.features.timers.ProgressTimerModule;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** New Nova ClickGUI. Floating workspace, horizontal categories, adaptive card grid and inspector.
 * Native widgets keep keyboard navigation, hit testing and narration. No third-party GUI framework.
 */
final class NovaScreen extends Screen {
    private final ModuleRegistry modules;
    private final ProgressTimerModule timers;
    private final SoundDetectorModule sounds;
    private final ObservationModules observations;
    private final dev.unknownnova.core.profiles.ProfileManager profiles;
    private static final java.util.Set<String> favorites=new dev.unknownnova.core.RevisionSet<>();
    static java.util.Set<String> favoriteState(){return favorites;}
    private final List<Button> dynamic=new ArrayList<>();
    private final java.util.Map<Button,Category> categoryButtons=new java.util.LinkedHashMap<>();
    private EditBox search;
    private Button previous,next,filterButton,sortButton,allButton,favoritesButton;
    private Category category;
    private boolean favoritesOnly;
    private int page,resultCount;
    private String query="",selectedId,notice="[-] Öffnen · Tab navigiert · ESC schließt";
    private List<ModuleDefinition> cards=List.of();
    private WorkspaceQuery.Filter stateFilter=WorkspaceQuery.Filter.ALL;
    private WorkspaceQuery.Sort sort=WorkspaceQuery.Sort.REGISTRY;
    private java.util.Map<String,ModuleRegistry.State> shownStates=java.util.Map.of();
    private java.util.Set<String> shownFavorites=java.util.Set.of();
    private WorkspaceLayout layout(){return WorkspaceLayout.of(Math.max(320,width),Math.max(240,height));}
    private String filterTitle(){return "Status: "+new String[]{"alle","an","aus","Fehler"}[stateFilter.ordinal()];}
    private String sortTitle(){return "Sort: "+new String[]{"Liste","Name","★ zuerst"}[sort.ordinal()];}
    private java.util.Map<String,ModuleRegistry.State> states(){var values=new java.util.LinkedHashMap<String,ModuleRegistry.State>();for(var d:modules.definitions())values.put(d.id(),modules.state(d.id()));return java.util.Map.copyOf(values);}
    private void sync(){if(!shownStates.equals(states()) || !shownFavorites.equals(favorites))refreshRows();}
    NovaScreen(ModuleRegistry modules){this(modules,null);}
    NovaScreen(ModuleRegistry modules,ProgressTimerModule timers){this(modules,timers,null);}
    NovaScreen(ModuleRegistry modules,ProgressTimerModule timers,dev.unknownnova.core.profiles.ProfileManager profiles){this(modules,timers,profiles,null);}
    NovaScreen(ModuleRegistry modules,ProgressTimerModule timers,dev.unknownnova.core.profiles.ProfileManager profiles,SoundDetectorModule sounds){this(modules,timers,profiles,sounds,null);}
    NovaScreen(ModuleRegistry modules,ProgressTimerModule timers,dev.unknownnova.core.profiles.ProfileManager profiles,SoundDetectorModule sounds,ObservationModules observations){super(Component.literal("Unknown Nova ClickGUI"));this.modules=modules;this.timers=timers;this.profiles=profiles;this.sounds=sounds;this.observations=observations;}
    private Button button(String title,int x,int y,int w,int h,Button.OnPress action){return addRenderableWidget(Button.builder(Component.literal(title),action).bounds(x,y,w,h).build());}
    @Override protected void init(){
        dynamic.clear();categoryButtons.clear();var l=layout();
        int toolbar=l.y()+38,searchWidth=l.width()-192;
        search=addRenderableWidget(new EditBox(font,l.x()+14,toolbar,searchWidth,18,Component.literal("Module durchsuchen")));
        search.setMaxLength(128);search.setValue(query);search.setHint(Component.literal("Module / Einstellungen suchen …"));
        search.setResponder(value->{query=value;page=0;refreshRows();});
        filterButton=button(filterTitle(),l.x()+l.width()-172,toolbar,76,18,b->{stateFilter=WorkspaceQuery.Filter.values()[(stateFilter.ordinal()+1)%WorkspaceQuery.Filter.values().length];page=0;refreshRows();});
        sortButton=button(sortTitle(),l.x()+l.width()-92,toolbar,78,18,b->{sort=WorkspaceQuery.Sort.values()[(sort.ordinal()+1)%WorkspaceQuery.Sort.values().length];page=0;refreshRows();});
        int count=Category.values().length+2,cell=(l.width()-28-(count-1)*3)/count,tabY=l.y()+64;
        allButton=button("Alle Module",l.x()+14,tabY,cell,18,b->{category=null;favoritesOnly=false;stateFilter=WorkspaceQuery.Filter.ALL;page=0;refreshRows();});
        favoritesButton=button("★ Favoriten",l.x()+17+cell,tabY,cell,18,b->{favoritesOnly=!favoritesOnly;page=0;refreshRows();});
        int index=2;
        for(var item:Category.values()){
            var tab=button(item.name(),l.x()+14+index++*(cell+3),tabY,cell,18,b->{category=item;page=0;refreshRows();});categoryButtons.put(tab,item);
        }
        int navY=l.y()+l.height()-55;
        previous=button("Zurück",l.gridX(),navY,56,18,b->{if(page>0)page--;refreshRows();});
        next=button("Weiter",l.gridX()+l.gridWidth()-56,navY,56,18,b->{page++;refreshRows();});
        int utilityWidth=(l.width()-40)/4,footer=l.footerY();
        button("Wegpunkte",l.x()+14,footer,utilityWidth,18,b->minecraft.gui.setScreen(new WaypointScreen(this,WaypointService.current())));
        button("HUD Layout",l.x()+18+utilityWidth,footer,utilityWidth,18,b->minecraft.gui.setScreen(new HudLayoutScreen(this,modules)));
        var profileButton=button("Profile",l.x()+22+utilityWidth*2,footer,utilityWidth,18,b->{if(profiles!=null)minecraft.gui.setScreen(new ProfileScreen(this,profiles));});profileButton.active=profiles!=null;
        button("Modul-Tasten",l.x()+26+utilityWidth*3,footer,utilityWidth,18,b->minecraft.gui.setScreen(new ModuleBindingsScreen(this,modules)));
        refreshRows();setInitialFocus(search);
    }
    private ModuleDefinition selected(){return selectedId==null?null:modules.definitions().stream().filter(d->d.id().equals(selectedId)).findFirst().orElse(null);}
    private void toggle(ModuleDefinition d){
        if(modules.state(d.id())==ModuleRegistry.State.FAULTED){notice="Modulfehler: expliziten Reset in den Einstellungen prüfen";return;}
        if(modules.state(d.id())==ModuleRegistry.State.ENABLED)modules.disable(d.id());else modules.enable(d.id());refreshRows();
    }
    private void settings(ModuleDefinition d){minecraft.gui.setScreen(timers!=null && d.id().equals(ProgressTimerModule.ID)?new TimerScreen(modules,timers,this):new ModuleSettingsScreen(this,modules,d,sounds,observations));}
    private void favorite(ModuleDefinition d){if(!favorites.add(d.id()))favorites.remove(d.id());refreshRows();}
    private Button dynamic(String title,int x,int y,int w,int h,Button.OnPress action){var b=button(title,x,y,w,h,action);dynamic.add(b);return b;}
    private void refreshRows(){
        if(search==null || previous==null || next==null)return;
        for(var row:dynamic)removeWidget(row);dynamic.clear();
        filterButton.setMessage(Component.literal(filterTitle()));sortButton.setMessage(Component.literal(sortTitle()));
        shownStates=states();shownFavorites=java.util.Set.copyOf(favorites);
        var found=WorkspaceQuery.find(modules.definitions(),search.getValue(),category,favoritesOnly,shownFavorites,shownStates,stateFilter,sort);
        var l=layout();int size=l.capacity();resultCount=found.size();page=Math.max(0,Math.min(page,Math.max(0,(resultCount-1)/size)));
        cards=List.copyOf(found.subList(page*size,Math.min(resultCount,(page+1)*size)));
        if(found.stream().noneMatch(d->d.id().equals(selectedId)))selectedId=cards.isEmpty()?null:cards.getFirst().id();
        for(int i=0;i<cards.size();i++){
            var d=cards.get(i);int x=l.cardX(i),y=l.cardY(i),w=l.cardWidth();
            dynamic(d.title()+" · "+modules.state(d.id()),x+6,y+6,w-12,21,b->toggle(d));
            dynamic(favorites.contains(d.id())?"★":"☆",x+w-30,y+39,24,18,b->favorite(d));
            dynamic("Details",x+6,y+39,65,18,b->{selectedId=d.id();if(l.inspectorWidth()==0)settings(d);else refreshRows();});
        }
        var d=selected();
        if(l.inspectorWidth()>0 && d!=null){
            int x=l.inspectorX()+10,w=l.inspectorWidth()-20,bottom=l.y()+l.height()-85;
            dynamic(modules.state(d.id())==ModuleRegistry.State.ENABLED?"Ausschalten":"Einschalten",x,bottom,w,20,b->toggle(d));
            dynamic("Alle Einstellungen",x,bottom-25,w,20,b->settings(d));
            dynamic(favorites.contains(d.id())?"★ Favorit entfernen":"☆ Als Favorit merken",x,bottom-50,w,20,b->favorite(d));
        }
        previous.active=page>0;next.active=(page+1)*size<resultCount;
    }
    private void tabAccent(GuiGraphicsExtractor g,Button b,boolean active){if(active)NovaTheme.rounded(g,b.getX(),b.getY()+b.getHeight()+1,b.getWidth(),2,1,NovaTheme.ACCENT);}
    @Override public void extractRenderState(GuiGraphicsExtractor graphics,int mouseX,int mouseY,float delta){
        sync();var l=layout();
        graphics.fill(0,0,width,height,0x99090710);
        NovaTheme.rounded(graphics,l.x()-1,l.y()-1,l.width()+2,l.height()+2,11,NovaTheme.EDGE);
        NovaTheme.rounded(graphics,l.x(),l.y(),l.width(),l.height(),10,0xfc130d1d);
        NovaTheme.rounded(graphics,l.x()+12,l.y()+10,25,22,6,0xff53376e);
        graphics.text(font,"N✦",l.x()+17,l.y()+17,0xffead5ff);
        graphics.text(font,"UNKNOWN NOVA",l.x()+44,l.y()+13,NovaTheme.TEXT);
        graphics.text(font,"MODULE WORKSPACE",l.x()+44,l.y()+25,NovaTheme.MUTED);
        int enabled=(int)shownStates.values().stream().filter(s->s==ModuleRegistry.State.ENABLED).count();
        graphics.text(font,enabled+" AN / "+modules.definitions().size(),l.x()+l.width()-90,l.y()+18,NovaTheme.ACCENT);
        for(int i=0;i<cards.size();i++){
            var d=cards.get(i);int x=l.cardX(i),y=l.cardY(i),w=l.cardWidth();
            int edge=d.id().equals(selectedId)?NovaTheme.ACCENT:modules.state(d.id())==ModuleRegistry.State.ENABLED?0xff765595:NovaTheme.EDGE;
            NovaTheme.rounded(graphics,x,y,w,64,7,edge);NovaTheme.rounded(graphics,x+1,y+1,w-2,62,6,NovaTheme.CARD);
            graphics.text(font,font.plainSubstrByWidth(d.category().name()+" · "+d.settings().size()+" Optionen",Math.max(1,w-86)),x+78,y+44,NovaTheme.MUTED);
        }
        if(l.inspectorWidth()>0){
            int x=l.inspectorX(),y=l.gridY(),w=l.inspectorWidth();
            NovaTheme.rounded(graphics,x,y,w,l.height()-151,8,0xff21162d);
            var d=selected();
            if(d!=null){
                graphics.text(font,"MODULDETAILS",x+10,y+10,NovaTheme.ACCENT);
                graphics.text(font,font.plainSubstrByWidth(d.title(),w-20),x+10,y+27,NovaTheme.TEXT);
                graphics.text(font,d.category().name()+" / "+modules.state(d.id()),x+10,y+42,NovaTheme.MUTED);
                int textY=y+60,limit=l.y()+l.height()-165;
                for(var line:font.split(Component.literal(d.description()),w-20)){if(textY+9>limit)break;graphics.text(font,line,x+10,textY,NovaTheme.MUTED);textY+=11;}
            }else graphics.text(font,"Kein Modul ausgewählt",x+10,y+14,NovaTheme.MUTED);
        }
        if(resultCount==0)graphics.text(font,"Keine passenden Module.",l.gridX()+8,l.gridY()+16,NovaTheme.MUTED);
        String count=(page+1)+" / "+Math.max(1,(resultCount+l.capacity()-1)/l.capacity())+" · "+resultCount;
        graphics.text(font,count,l.gridX()+(l.gridWidth()-font.width(count))/2,l.y()+l.height()-49,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(graphics,mouseX,mouseY,delta);NovaTheme.buttons(graphics,font,children());
        tabAccent(graphics,allButton,category==null);tabAccent(graphics,favoritesButton,favoritesOnly);
        for(var entry:categoryButtons.entrySet())tabAccent(graphics,entry.getKey(),entry.getValue()==category);
    }
    @Override public boolean isPauseScreen(){return false;}
}
