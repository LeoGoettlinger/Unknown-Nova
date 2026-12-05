package net.spectre.client.media;

import java.nio.file.Files;
import java.util.concurrent.CompletableFuture;
import me.friwi.jcefmaven.CefAppBuilder;
import org.cef.CefApp;
import org.cef.CefClient;
import org.cef.browser.CefRequestContext;

/** Lazy, isolated browser profile. No disabled web security or imported browser sessions. */
final class MediaRuntime {
    private static CompletableFuture<CefClient> future;
    private static CefApp app;
    private static boolean stopped;
    static volatile String progress="Preparing browser";
    static synchronized CompletableFuture<CefClient> initialize(){
        if(stopped)return CompletableFuture.failedFuture(new IllegalStateException("Client closed"));
        if(future!=null)return future;
        future=CompletableFuture.supplyAsync(()->{
            try{
                System.setProperty("java.awt.headless","false");
                var directory=net.spectre.client.config.NovaPaths.config().resolve("media").toAbsolutePath();
                Files.createDirectories(directory);
                var builder=new CefAppBuilder();
                builder.setInstallDir(directory.resolve("runtime").toFile());
                builder.getCefSettings().windowless_rendering_enabled=true;
                builder.getCefSettings().root_cache_path=directory.resolve("profile").toString();
                builder.setProgressHandler((stage,percent)->progress=stage.name().replace('_',' ')+(percent>=0?" · "+Math.round(percent)+"%":""));
                var built=builder.build();
                synchronized(MediaRuntime.class){
                    if(stopped){built.dispose();throw new IllegalStateException("Client closed");}
                    app=built;
                    return built.createClient();
                }
            }catch(Exception e){progress="Browser could not start. Reopen the player to see its status.";throw new java.util.concurrent.CompletionException(e);}
        });
        return future;
    }
    static VideoBrowser create(CefClient client,String url){
        var browser=new VideoBrowser(client,url,CefRequestContext.getGlobalContext());
        try{
            browser.setCloseAllowed();browser.createImmediately();return browser;
        }catch(RuntimeException | LinkageError failure){browser.close();throw failure;}
    }
    static synchronized void shutdown(){
        stopped=true;
        if(app!=null){app.dispose();app=null;}
    }
}
