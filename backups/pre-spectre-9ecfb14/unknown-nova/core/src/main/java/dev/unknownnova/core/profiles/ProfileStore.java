package dev.unknownnova.core.profiles;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributeView;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;
import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static java.nio.file.StandardOpenOption.*;

/** Local-only bounded files. Directory-relative NOFOLLOW operations, advisory writer lock,
 * staged same-directory atomic rename. Fail closed on providers without secure directory handles.
 * No recursive deletion, arbitrary paths, network, donor import or startup/shutdown autosave.
 */
public final class ProfileStore {
    public static final int MAX_PROFILES=32;
    private static final String SUFFIX=".nova-profile";
    private final Path root;
    public ProfileStore(Path root){this.root=Objects.requireNonNull(root).toAbsolutePath().normalize();}
    private SecureDirectoryStream<Path> open()throws IOException{
        Files.createDirectories(root);
        BasicFileAttributes before=Files.readAttributes(root,BasicFileAttributes.class,NOFOLLOW_LINKS);
        if(!before.isDirectory() || before.isSymbolicLink() || before.fileKey()==null)throw new IOException("Unsicherer Profilordner");
        DirectoryStream<Path> stream=Files.newDirectoryStream(root);
        if(!(stream instanceof SecureDirectoryStream<?>)){stream.close();throw new IOException("Sichere Profilordner auf diesem Dateisystem nicht unterstützt");}
        @SuppressWarnings("unchecked") var secure=(SecureDirectoryStream<Path>)stream;
        try{
            var opened=secure.getFileAttributeView(BasicFileAttributeView.class).readAttributes();
            if(!before.fileKey().equals(opened.fileKey()))throw new IOException("Profilordner während Zugriff geändert");
            return secure;
        }catch(IOException | RuntimeException error){secure.close();throw error;}
    }
    private Path file(String name){return Path.of(ProfileCodec.name(name)+SUFFIX);}
    private static boolean exists(SecureDirectoryStream<Path> dir,Path path)throws IOException{
        try{
            var attributes=dir.getFileAttributeView(path,BasicFileAttributeView.class,NOFOLLOW_LINKS).readAttributes();
            if(!attributes.isRegularFile() || attributes.isSymbolicLink())throw new IOException("Kein reguläres Profil");
            return true;
        }catch(NoSuchFileException missing){return false;}
    }
    private static List<String> list(SecureDirectoryStream<Path> dir)throws IOException{
        var names=new ArrayList<String>();int scanned=0;
        for(Path entry:dir){
            if(++scanned>1024)throw new IOException("Zu viele Dateien im Profilordner");
            String name=entry.getFileName().toString();
            if(!name.endsWith(SUFFIX))continue;
            String stem=name.substring(0,name.length()-SUFFIX.length());
            try{ProfileCodec.name(stem);}catch(IllegalArgumentException invalid){continue;}
            if(exists(dir,entry.getFileName()))names.add(stem);
            if(names.size()>MAX_PROFILES)throw new IOException("Zu viele Profile");
        }
        Collections.sort(names);return List.copyOf(names);
    }
    public List<String> list()throws IOException{try(var dir=open()){return list(dir);}}
    public byte[] read(String name)throws IOException{
        Path file=file(name);
        try(var dir=open()){
            if(!exists(dir,file))throw new NoSuchFileException(name);
            try(var channel=dir.newByteChannel(file,Set.of(READ,NOFOLLOW_LINKS))){
                var buffer=ByteBuffer.allocate(ProfileCodec.MAX_BYTES+1);
                while(buffer.hasRemaining() && channel.read(buffer)!=-1){}
                if(buffer.position()>ProfileCodec.MAX_BYTES)throw new IOException("Profil zu groß");
                return Arrays.copyOf(buffer.array(),buffer.position());
            }
        }
    }
    /** Opaque bounded file revision, only usable by its originating store/name. */
    public static final class Captured {
        private final ProfileStore owner;
        private final String name;
        private final BasicFileAttributes attributes;
        private final byte[] bytes;
        private Captured(ProfileStore owner,String name,BasicFileAttributes attributes,byte[] bytes){this.owner=owner;this.name=name;this.attributes=attributes;this.bytes=bytes.clone();}
        public boolean present(){return attributes!=null;}
        public int size(){return bytes.length;}
        byte[] bytes(){return bytes.clone();}
    }
    private static BasicFileAttributes attributes(SecureDirectoryStream<Path> dir,Path path)throws IOException{
        try{
            var result=dir.getFileAttributeView(path,BasicFileAttributeView.class,NOFOLLOW_LINKS).readAttributes();
            if(!result.isRegularFile() || result.isSymbolicLink() || result.fileKey()==null)throw new IOException("Kein sicheres reguläres Profil");
            return result;
        }catch(NoSuchFileException missing){return null;}
    }
    private static boolean same(BasicFileAttributes a,BasicFileAttributes b){
        if(a==null || b==null)return a==b;
        return a.fileKey().equals(b.fileKey()) && a.size()==b.size() && a.lastModifiedTime().equals(b.lastModifiedTime());
    }
    private Captured capture(SecureDirectoryStream<Path> dir,String name)throws IOException{
        var path=file(name);var before=attributes(dir,path);
        if(before==null)return new Captured(this,name,null,new byte[0]);
        byte[] bytes;
        try(var input=dir.newByteChannel(path,Set.of(READ,NOFOLLOW_LINKS))){
            var buffer=ByteBuffer.allocate(ProfileCodec.MAX_BYTES+1);
            while(buffer.hasRemaining() && input.read(buffer)!=-1){}
            if(buffer.position()>ProfileCodec.MAX_BYTES)throw new IOException("Profil zu groß");
            bytes=Arrays.copyOf(buffer.array(),buffer.position());
        }
        if(!same(before,attributes(dir,path)))throw new IOException("Profil während Erfassung geändert");
        return new Captured(this,name,before,bytes);
    }
    public Captured capture(String name)throws IOException{ProfileCodec.name(name);try(var dir=open()){return capture(dir,name);}}
    /** Compare captured identity/mtime/size AND exact bytes under the existing writer lock.
     * Advisory lock coordinates Nova writers, not malicious noncooperating OS processes.
     */
    public void commit(Captured expected,byte[] replacement)throws IOException{
        if(expected==null || expected.owner!=this)throw new IllegalArgumentException("Fremde/fehlende Dateiprüfung");
        byte[] frozen=replacement==null?null:replacement.clone();
        if(frozen!=null)ProfileCodec.decode(frozen);
        try(var dir=open();var channel=lockChannel(dir);var lock=channel.tryLock()){
            if(lock==null)throw new IOException("Profilordner belegt");
            var actual=capture(dir,expected.name);
            if(!same(expected.attributes,actual.attributes) || !Arrays.equals(expected.bytes,actual.bytes))throw new IOException("Profil seit Vorschau geändert");
            if(frozen==null){if(!actual.present())throw new NoSuchFileException(expected.name);dir.deleteFile(file(expected.name));}
            else{
                if(!actual.present() && list(dir).size()>=MAX_PROFILES)throw new IOException("Maximal 32 Profile");
                stage(dir,file(expected.name),frozen);
            }
        }catch(java.nio.channels.OverlappingFileLockException busy){throw new IOException("Profilordner belegt",busy);}
    }
    private static void stage(SecureDirectoryStream<Path> dir,Path destination,byte[] bytes)throws IOException{
        Path temporary=Path.of(".nova-"+UUID.randomUUID()+".tmp");boolean staged=false;
        try{
            try(var output=dir.newByteChannel(temporary,Set.of(CREATE_NEW,WRITE,NOFOLLOW_LINKS))){
                staged=true;var data=ByteBuffer.wrap(bytes);while(data.hasRemaining())output.write(data);
                if(output instanceof FileChannel file)file.force(true);
            }
            dir.move(temporary,dir,destination);
        }finally{if(staged)try{dir.deleteFile(temporary);}catch(NoSuchFileException alreadyMoved){}}
    }
    private static FileChannel lockChannel(SecureDirectoryStream<Path> dir)throws IOException{
        exists(dir,Path.of(".writer-lock")); // Reject pre-existing links/devices/directories before opening.
        SeekableByteChannel channel=dir.newByteChannel(Path.of(".writer-lock"),Set.of(CREATE,WRITE,NOFOLLOW_LINKS));
        if(channel instanceof FileChannel file)return file;
        channel.close();throw new IOException("Sichere Profilsperre nicht unterstützt");
    }
    public void save(String name,byte[] bytes,boolean replace)throws IOException{
        Path destination=file(name);
        if(bytes.length>ProfileCodec.MAX_BYTES)throw new IOException("Profil zu groß");
        ProfileCodec.decode(bytes); // Reject malformed writes before touching an existing file.
        try(var dir=open();var channel=lockChannel(dir);var lock=channel.tryLock()){
            if(lock==null)throw new IOException("Profilordner belegt");
            boolean present=exists(dir,destination);
            if(present && !replace)throw new FileAlreadyExistsException(name);
            if(!present && list(dir).size()>=MAX_PROFILES)throw new IOException("Maximal 32 Profile");
            stage(dir,destination,bytes);
        }catch(java.nio.channels.OverlappingFileLockException busy){throw new IOException("Profilordner belegt",busy);}
    }
    public void delete(String name)throws IOException{
        Path file=file(name);
        try(var dir=open();var channel=lockChannel(dir);var lock=channel.tryLock()){
            if(lock==null)throw new IOException("Profilordner belegt");
            if(!exists(dir,file))throw new NoSuchFileException(name);
            dir.deleteFile(file);
        }catch(java.nio.channels.OverlappingFileLockException busy){throw new IOException("Profilordner belegt",busy);}
    }
}
