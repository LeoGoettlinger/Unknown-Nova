package dev.unknownnova.fabric;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import com.google.gson.Gson;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;

/** Separate test-only companion. The actual Nova JAR must remain the unmodified release build. */
public final class LauncherDistributionProbe implements FabricClientGameTest {
    private static String property(String name) {
        var value=System.getProperty("nova.probe."+name);
        if(value==null || value.isBlank())throw new AssertionError("Missing launcher probe property: "+name);
        return value;
    }
    private static void require(boolean value,String message){if(!value)throw new AssertionError(message);}
    @Override public void runTest(ClientGameTestContext context) {
        try {
            var loader=FabricLoader.getInstance();
            var phase=property("phase");
            require(phase.equals("distribution-create") || phase.equals("distribution-restart"),"Unexpected probe phase");
            var target=property("minecraft");
            require(target.equals("26.2") || target.equals("26.3"),"Unsupported target");
            var nova=loader.getModContainer("unknown-nova").orElseThrow();
            var expected=Path.of(property("client")).toRealPath();
            require(nova.getOrigin().getPaths().size()==1,"Expected one production Nova source");
            require(nova.getOrigin().getPaths().getFirst().toRealPath().equals(expected),"Loader executed wrong Nova JAR");
            require(Path.of(NovaClient.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(expected),"NovaClient code source is not production JAR");
            var actualHash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(expected)));
            require(actualHash.equals(property("sha256")),"Actual loaded client digest differs");
            require(loader.getModContainer("minecraft").orElseThrow().getMetadata().getVersion().getFriendlyString().equals(target),"Wrong real game version");
            require(loader.getModContainer("fabricloader").orElseThrow().getMetadata().getVersion().getFriendlyString().equals(property("loader")),"Wrong real loader version");
            require(Runtime.version().feature()==25,"Real JVM must be Java 25");
            var java=Path.of(System.getProperty("java.home")).toRealPath();
            require(java.startsWith(loader.getGameDir().toRealPath().getParent().getParent().resolve("minecraft-cache/runtimes").toRealPath()),"Launcher did not use its managed runtime");
            // Reuse the exact existing real-world test, not a second implementation of its assertions.
            new WorldInventorySmoke().runTest(context);
            var evidence=new LinkedHashMap<String,Object>();
            evidence.put("phase",phase);evidence.put("minecraft",target);evidence.put("fabric_loader",property("loader"));
            evidence.put("client_sha256",actualHash);evidence.put("client_path",expected.toString());
            evidence.put("manifest_sha256",property("manifest"));evidence.put("java_major",Runtime.version().feature());
            evidence.put("java_home",java.toString());evidence.put("world_pass",true);
            evidence.put("scope","real native launcher IPC to unchanged production client JAR and disposable singleplayer world; test-only companion; not Microsoft/physical hardware/external server/production release acceptance");
            Files.writeString(loader.getGameDir().resolve(phase+".json"),new Gson().toJson(evidence),StandardOpenOption.CREATE_NEW);
            System.out.println("UNKNOWN_NOVA_LAUNCHER_DISTRIBUTION_WORLD_PASS: "+phase+" "+target+" "+actualHash);
        } catch(Throwable error) {
            System.err.println("UNKNOWN_NOVA_LAUNCHER_DISTRIBUTION_WORLD_FAIL: "+error);
            throw new AssertionError("Actual launcher-to-world probe failed",error);
        }
    }
}
