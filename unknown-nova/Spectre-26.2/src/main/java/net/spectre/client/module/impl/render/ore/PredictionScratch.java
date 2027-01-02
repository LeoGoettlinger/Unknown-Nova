package net.spectre.client.module.impl.render.ore;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.FileVisitResult;
import java.nio.file.attribute.BasicFileAttributes;
import net.spectre.client.security.LocalFiles;

/** Owns only a unique generated directory, never a caller-supplied saved world; traversal does not follow links. */
public final class PredictionScratch implements AutoCloseable {
    private final Path path;
    private boolean closed;
    private PredictionScratch(Path path){this.path=path;}
    public static PredictionScratch create(Path parent) throws IOException {
        return new PredictionScratch(Files.createTempDirectory(LocalFiles.directory(parent),"generation-"));
    }
    public Path path(){return path;}
    @Override public void close() throws IOException {
        if(closed)return;
        if(Files.exists(path,java.nio.file.LinkOption.NOFOLLOW_LINKS))Files.walkFileTree(path,new SimpleFileVisitor<>() {
            @Override public FileVisitResult visitFile(Path file,BasicFileAttributes attributes)throws IOException{Files.delete(file);return FileVisitResult.CONTINUE;}
            @Override public FileVisitResult postVisitDirectory(Path directory,IOException failure)throws IOException{if(failure!=null)throw failure;Files.delete(directory);return FileVisitResult.CONTINUE;}
        });
        closed=true;
    }
}
