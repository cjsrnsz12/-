import java.nio.file.*;
import java.util.jar.*;
import java.io.*;
import org.objectweb.asm.*;

/** dex2jar v2.4 emits JVM classes without stack map frames; repair test jars only. */
public final class SelectionReframe {
    public static void main(String[] args)throws Exception {
        try(JarFile in=new JarFile(args[0]);JarOutputStream out=new JarOutputStream(Files.newOutputStream(Path.of(args[1])))){
            for(JarEntry e:java.util.Collections.list(in.entries())){
                if(!e.getName().matches("kr/abyss/helper/(Engine|SkillSlotTimer|AbyssEntryVision|AbyssDifficultyVision|AbyssDestinations|Season3Entry|Season3Selection|FrameColors)(\\$[^/]*)?\\.class"))continue;
                byte[] bytes=in.getInputStream(e).readAllBytes();
                ClassReader reader=new ClassReader(bytes);
                ClassWriter writer=new ClassWriter(ClassWriter.COMPUTE_FRAMES|ClassWriter.COMPUTE_MAXS);
                reader.accept(writer,ClassReader.SKIP_FRAMES);
                out.putNextEntry(new JarEntry(e.getName()));out.write(writer.toByteArray());out.closeEntry();
            }
        }
    }
}
