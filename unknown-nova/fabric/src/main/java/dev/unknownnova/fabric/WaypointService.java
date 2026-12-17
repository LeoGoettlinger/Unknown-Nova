package dev.unknownnova.fabric;

import dev.unknownnova.core.features.combined.WaypointBook;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;

/** One client-lifecycle owner of a RAM-only book, not another module/config/network framework.
 * Fabric PLAY connection boundaries (not dimension/ClientLevel changes) delimit the session.
 */
final class WaypointService {
    private static WaypointService current;
    private final Minecraft mc=Minecraft.getInstance();
    private final WaypointBook book=new WaypointBook();
    private ClientPacketListener connection;
    WaypointService(){
        current=this;
        ClientPlayConnectionEvents.JOIN.register((handler,sender,client)->{book.clear();connection=handler;});
        ClientPlayConnectionEvents.DISCONNECT.register((handler,client)->{if(connection==handler)reset();});
        // Vanilla local teardown may stop ticking the old listener before Fabric delivers
        // its disconnect callback. Observe the transport, never transient player/level
        // replacement: dimension travel must not discard this connection's points.
        ClientTickEvents.END_CLIENT_TICK.register(client->{if(connection!=null && !connection.getConnection().isConnected())reset();});
    }
    static WaypointService current(){return java.util.Objects.requireNonNull(current,"Nova navigation not initialized");}
    WaypointBook book(){return book;}
    boolean ready(){return connection!=null && mc.getConnection()==connection && mc.level!=null && mc.player!=null;}
    String dimension(){return ready()?mc.level.dimension().identifier().toString():"";}
    void mark(String label){
        if(!ready() || !mc.player.isAlive())throw new IllegalArgumentException("Lebender Welt beitreten, dann Position ausdrücklich markieren");
        var pos=mc.player.blockPosition();var point=book.add(label,dimension(),pos.getX(),pos.getY(),pos.getZ());book.select(point.id());
    }
    List<String> hud(){
        var selected=book.selected();if(selected.isEmpty() || !ready())return List.of();
        var point=selected.get();
        if(!point.dimension().equals(dimension()))return List.of("NOVA / ZIEL: "+point.name(),"Andere Dimension: "+point.dimension());
        var p=mc.player;
        try{return List.of("NOVA / ZIEL: "+point.name(),WaypointBook.routeText(WaypointBook.route(point,dimension(),p.getX(),p.getY(),p.getZ(),p.getYRot())));}
        catch(IllegalArgumentException invalid){return List.of("NOVA / ZIEL: "+point.name(),"Lokale Position außerhalb Navigationsgrenzen");}
    }
    private void reset(){book.clear();connection=null;}
    void close(){reset();if(current==this)current=null;}
}
