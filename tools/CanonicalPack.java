import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.CRC32;

/** JDK-only build tool. Identical headers to package_visual_pack.py; no Gradle script codec. */
public final class CanonicalPack {
    private static void le(OutputStream out,long value,int bytes)throws IOException {
        for(int index=0;index<bytes;index++)out.write((int)((value>>>(index*8))&255));
    }
    private static String name(Path base,Path file){return base.relativize(file).toString().replace('\\','/');}
    public static void main(String[] args)throws Exception {
        if(args.length!=2)throw new IllegalArgumentException("Usage: CanonicalPack <prepared-assets> <zip>");
        Path base=Path.of(args[0]).toAbsolutePath().normalize(),zip=Path.of(args[1]).toAbsolutePath().normalize();
        if(zip.startsWith(base))throw new IllegalArgumentException("ZIP output must be outside asset inputs");
        List<Path> files;
        try(var walk=Files.walk(base)){files=walk.filter(Files::isRegularFile).sorted(Comparator.comparing(file->name(base,file))).toList();}
        if(files.size()>65535)throw new IllegalArgumentException("Too many entries");
        Files.createDirectories(zip.getParent());
        var directory=new ByteArrayOutputStream();long position=0;
        try(var out=new BufferedOutputStream(Files.newOutputStream(zip))){
            for(Path file:files){
                String path=name(base,file);
                if(!path.matches("[A-Za-z0-9_./-]+")||Files.isSymbolicLink(file))throw new IllegalArgumentException("Invalid asset: "+path);
                byte[] data=Files.readAllBytes(file);
                if(path.endsWith(".json")||path.endsWith(".mcmeta")){
                    String text=new String(data,StandardCharsets.UTF_8).replace("\r\n","\n");
                    if(text.startsWith("\uFEFF"))text=text.substring(1);
                    data=text.getBytes(StandardCharsets.UTF_8);
                }
                byte[] name=path.getBytes(StandardCharsets.UTF_8);var crc=new CRC32();crc.update(data);
                le(out,0x04034b50,4);for(int value:new int[]{20,0x800,0,0,33})le(out,value,2);
                for(long value:new long[]{crc.getValue(),data.length,data.length})le(out,value,4);
                le(out,name.length,2);le(out,0,2);out.write(name);out.write(data);
                le(directory,0x02014b50,4);for(int value:new int[]{20,20,0x800,0,0,33})le(directory,value,2);
                for(long value:new long[]{crc.getValue(),data.length,data.length})le(directory,value,4);
                for(int value:new int[]{name.length,0,0,0,0})le(directory,value,2);
                le(directory,0,4);le(directory,position,4);directory.write(name);
                position+=30+name.length+data.length;
                if(position>0xffff_ffffL)throw new IllegalArgumentException("ZIP64 is not supported");
            }
            directory.writeTo(out);le(out,0x06054b50,4);
            for(int value:new int[]{0,0,files.size(),files.size()})le(out,value,2);
            le(out,directory.size(),4);le(out,position,4);le(out,0,2);
        }
        String hash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(Files.readAllBytes(zip)));
        Path hashFile=zip.resolveSibling(zip.getFileName().toString().replaceFirst("\\.zip$",".sha1"));
        Files.writeString(hashFile,hash+"\n",StandardCharsets.US_ASCII);
        System.out.println("Resource pack: "+hash+" ("+Files.size(zip)+" bytes)");
    }
}

