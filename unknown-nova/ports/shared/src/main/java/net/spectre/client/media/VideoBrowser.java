package net.spectre.client.media;

import java.awt.Rectangle;
import java.nio.ByteBuffer;
import java.util.concurrent.atomic.AtomicReference;
import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.*;
import net.dimaskama.mcef.impl.MCEFBrowserImpl;
import org.cef.CefClient;
import org.cef.browser.*;
import org.lwjgl.system.MemoryUtil;

/** Coalesces Chromium paints: at most one pending native frame, uploaded on the game thread. */
final class VideoBrowser extends MCEFBrowserImpl {
    private record Frame(ByteBuffer bytes,int width,int height){}
    private final AtomicReference<Frame> pending=new AtomicReference<>();
    private volatile boolean closed;
    private GpuTexture texture;
    private GpuTextureView view;
    VideoBrowser(CefClient client,String url,CefRequestContext context){super(client,url,false,context,null);}
    @Override public synchronized void onPaint(CefBrowser browser,boolean popup,Rectangle[] dirty,ByteBuffer bytes,int width,int height){
        if(closed||popup||dirty.length==0||width<1||height<1||width>1920||height>1080)return;
        int size=MediaPixels.byteSize(width,height);
        if(bytes.remaining()<size)return;
        var copy=MemoryUtil.memAlloc(size);
        try { MediaPixels.bgraToRgba(bytes,copy,width,height); }
        catch (Throwable error) { MemoryUtil.memFree(copy); throw error; }
        var previous=pending.getAndSet(new Frame(copy,width,height));if(previous!=null)MemoryUtil.memFree(previous.bytes());
    }
    synchronized void upload(){
        var frame=pending.getAndSet(null);if(frame==null)return;
        try{
            if(closed)return;
            if(texture==null||texture.getWidth(0)!=frame.width()||texture.getHeight(0)!=frame.height()){
                releaseTexture();texture=RenderSystem.getDevice().createTexture("Unknown Nova media",GpuTexture.USAGE_COPY_DST|GpuTexture.USAGE_TEXTURE_BINDING,GpuFormat.RGBA8_UNORM,frame.width(),frame.height(),1,1);
                view=RenderSystem.getDevice().createTextureView(texture);
            }
            // Same exact-target public upload contract as the source-built MCEF backend.
            // The encoder snapshots CPU data; submit the upload before freeing our coalesced frame.
            var encoder=RenderSystem.getDevice().createCommandEncoder();
            encoder.writeToTexture(texture,frame.bytes(),0,0,0,0,frame.width(),frame.height());
            encoder.submit();
        }finally{MemoryUtil.memFree(frame.bytes());}
    }
    @Override public GpuTexture getTexture(){return texture;}
    @Override public GpuTextureView getTextureView(){return view;}
    private void releaseTexture(){if(view!=null){view.close();view=null;}if(texture!=null){texture.close();texture=null;}}
    @Override public synchronized void close(){
        if(closed)return;closed=true;
        var frame=pending.getAndSet(null);if(frame!=null)MemoryUtil.memFree(frame.bytes());
        releaseTexture();super.close();
    }
}
