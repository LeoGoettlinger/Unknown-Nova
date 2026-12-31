package net.spectre.client.module.impl.render;

import imgui.ImDrawList;
import java.util.Set;
import java.util.function.LongPredicate;
import net.spectre.client.esp.BlockLayer;
import net.spectre.client.esp.ChunkScanner;
import net.spectre.client.esp.EspStyle;
import net.spectre.client.event.EventHandler;
import net.spectre.client.event.impl.Render3DEvent;
import net.spectre.client.module.ClientModule;
import net.spectre.client.module.ModuleRegistry;
import net.spectre.client.module.HudOverlayProvider;
import net.spectre.client.module.impl.render.ore.*;
import net.spectre.client.module.setting.ModeSetting;
import net.spectre.client.event.impl.TickEvent;
import net.spectre.client.module.ModuleCategory;
import net.spectre.client.module.setting.BlockColorListSetting;
import net.spectre.client.module.setting.BooleanSetting;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

@Environment(EnvType.CLIENT)
public final class BlockEspModule extends ClientModule implements ChunkScanner.Consumer, HudOverlayProvider {
   private final ModeSetting source = this.addSetting("source", new ModeSetting("Block Source", "Received blocks", "Received blocks", "Seed prediction"));
   private final OrePredictionSettings predictionSettings = new OrePredictionSettings();
   private final OrePredictionController prediction = new OrePredictionController(predictionSettings);
   private final OrePredictionControls predictionControls = new OrePredictionControls(predictionSettings, (id, setting) -> addSetting(id, setting), this::predicting, prediction::rescan);
   private final EspStyle style = new EspStyle(this::addSetting, "Outline", 0.2F, 2048.0F);
   private final BooleanSetting sTracers = this.addSetting("tracers", new BooleanSetting("Tracers", false));
   private final BlockColorListSetting sBlockColors = this.addSetting(BlockColorListSetting.createDefault());
   private final BlockLayer layer = new BlockLayer(new BlockLayer.Palette() {
      @Override
      public int color(Object kind) {
         return BlockEspModule.this.sBlockColors.colorArgb((Block)kind);
      }

      @Override
      public int tracerColor(Object kind) {
         return BlockEspModule.this.sBlockColors.tracerColorArgb((Block)kind);
      }
   }, () -> Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.dimension());
   private Set<String> scannedIds = Set.of();

   public BlockEspModule() {
      super("block-esp", "Block ESP", "Highlights received blocks, or predicts original vanilla deepslate ores from a supplied world seed.", ModuleCategory.RENDER);
      this.sBlockColors.onChange(this::rescan);
      this.sBlockColors.visibleWhen(() -> !predicting());
      this.sTracers.visibleWhen(() -> !predicting());
      for (var setting : new net.spectre.client.module.setting.Setting[]{style.shape,style.fillAlpha,style.lineWidth,style.glow,style.fade,style.reveal,style.range}) setting.visibleWhen(() -> !predicting());
      this.style.boxSize.visibleWhen(() -> !predicting() && style.shape.is("Boxes"));
      this.source.onChange(() -> {
         if (!isEnabled()) return;
         ChunkScanner.unregister(this);layer.clear();prediction.disconnect();syncPrediction();
         if (!predicting()) { scannedIds=sBlockColors.enabledIds();ChunkScanner.register(this); }
      });
   }

   private boolean predicting() { return source.is("Seed prediction"); }
   private void syncPrediction() { predictionControls.sync();predictionSettings.enabled=isEnabled() && predicting(); }
   public static void closePrediction() { var module=ModuleRegistry.get(BlockEspModule.class);if(module!=null)module.prediction.close(); }

   @EventHandler
   public void onTick(TickEvent event) { syncPrediction();prediction.tick(Minecraft.getInstance()); }

   @Override public boolean isHudOverlayEnabled() {
      var mc=Minecraft.getInstance();return isEnabled() && predicting() && predictionSettings.showHud && mc.player!=null && !mc.gui.hud.isHidden();
   }
   @Override public void renderHudOverlay(ImDrawList dl,float width,float height) { OrePredictionView.hud(dl,width,height,predictionControls,prediction); }

   private void rescan() {
      if (this.isEnabled() && !predicting()) {
         Set<String> ids = this.sBlockColors.enabledIds();
         if (!ids.equals(this.scannedIds)) {
            boolean removed = !ids.containsAll(this.scannedIds);
            this.scannedIds = ids;
            if (removed) {
               this.layer.clear();
            }

            ChunkScanner.rescan();
         }
      }
   }

   @Override
   protected void onEnable() {
      this.scannedIds = this.sBlockColors.enabledIds();
      syncPrediction();
      if (!predicting()) ChunkScanner.register(this);
   }

   @Override
   protected void onDisable() {
      predictionSettings.enabled=false;prediction.disconnect();
      ChunkScanner.unregister(this);
      this.layer.clear();
   }

   @Override
   public boolean wants(BlockState state) {
      return !predicting() && this.sBlockColors.isEnabled(state.getBlock());
   }

   @Override
   public void found(long pos, BlockState state) {
      if (!predicting()) this.layer.put(pos, state.getBlock());
   }

   @Override
   public void removed(long pos) {
      this.layer.remove(pos);
   }

   @Override
   public void reset() {
      this.layer.clear();
   }

   @Override
   public void chunkScanned(long chunkKey, LongPredicate stillThere) {
      this.layer.retainChunk(chunkKey, stillThere);
   }

   @EventHandler
   public void onRender3D(Render3DEvent event) {
      if (predicting()) { OrePredictionView.world(event,predictionSettings,predictionControls,prediction);return; }
      this.layer.render(event, this.style);
      if (this.sTracers.get() && this.sBlockColors.hasAnyTracerEnabled()) {
         this.layer.renderTracers(this.style);
      }
   }
}
