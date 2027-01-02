package net.spectre.client.module.impl.render.ore;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class PredictionScratchTest {
    @TempDir Path temp;
    @Test void eachGenerationOwnsOnlyItsUniqueDirectory()throws Exception {
        var first=PredictionScratch.create(temp.resolve("cache"));var second=PredictionScratch.create(temp.resolve("cache"));
        assertNotEquals(first.path(),second.path());Files.writeString(first.path().resolve("own.dat"),"synthetic");Files.writeString(second.path().resolve("other.dat"),"keep");
        first.close();first.close();assertFalse(Files.exists(first.path()));assertTrue(Files.exists(second.path().resolve("other.dat")));second.close();assertTrue(Files.isDirectory(temp.resolve("cache")));
    }
    @Test void cleanupNeverFollowsLinksToUnrelatedFiles()throws Exception {
        var scratch=PredictionScratch.create(temp.resolve("cache"));Path outside=temp.resolve("outside");Files.createDirectory(outside);Path keep=Files.writeString(outside.resolve("keep"),"keep");
        Files.createSymbolicLink(scratch.path().resolve("link"),outside);scratch.close();assertEquals("keep",Files.readString(keep));assertTrue(Files.isDirectory(outside));
    }
    @Test void generationParentCannotBeALinkToAnotherDirectory()throws Exception {
        Path outside=Files.createDirectory(temp.resolve("outside")),link=temp.resolve("linked-cache");Files.createSymbolicLink(link,outside);
        assertThrows(java.io.IOException.class,()->PredictionScratch.create(link));try(var files=Files.list(outside)){assertEquals(0,files.count());}
    }
    @Test void deletingSyntheticPredictionWorldDoesNotTouchSiblingSavedWorlds()throws Exception {
        Path saved=Files.createDirectories(temp.resolve("saves/ExistingWorld"));Files.writeString(saved.resolve("level.dat"),"existing");
        var scratch=PredictionScratch.create(temp.resolve("nova-cache"));Files.createDirectories(scratch.path().resolve("prediction/region"));Files.writeString(scratch.path().resolve("prediction/region/r.0.0.mca"),"generated");scratch.close();assertEquals("existing",Files.readString(saved.resolve("level.dat")));
    }
}
