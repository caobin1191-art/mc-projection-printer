import org.objectweb.asm.*;
import org.objectweb.asm.commons.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

public class RemapProjectionJars {
    static class StealthRemapper extends Remapper {
        @Override
        public String map(String typeName) {
            if (typeName == null) return null;
            if (typeName.startsWith("com/github/lunatrius/core/")) {
                String r = "net/optifine/util/core/" + typeName.substring("com/github/lunatrius/core/".length()); return r.replace("/LunatriusCore", "/OptiFineCore");
            }
            if (typeName.equals("com/github/lunatrius/core")) {
                return "net/optifine/util/core";
            }
            if (typeName.startsWith("com/github/lunatrius/schematica/")) {
                String r = "net/optifine/util/render/" + typeName.substring("com/github/lunatrius/schematica/".length()); return r.replace("/Schematica", "/OptiFineRenderExt");
            }
            if (typeName.equals("com/github/lunatrius/schematica")) {
                return "net/optifine/util/render";
            }
            return typeName;
        }

        @Override
        public Object mapValue(Object value) {
            if (value instanceof String) {
                String s = (String) value;
                s = s.replace("com.github.lunatrius.core", "net.optifine.util.core");
                s = s.replace("com.github.lunatrius.schematica", "net.optifine.util.render");
                s = s.replace("com/github/lunatrius/core", "net/optifine/util/core");
                s = s.replace("com/github/lunatrius/schematica", "net/optifine/util/render");
                s = s.replace("schematica.", "optifine.render.");
                s = s.replace("lunatriuscore.", "optifine.core.");
                s = s.replace("schematica:", "optifine_render:");
                s = s.replace("assets/schematica", "assets/optifine_render");
                s = s.replace("assets/core", "assets/optifine_core");
                if (s.equals("schematica")) return "optifine_render";
                if (s.equals("Schematica")) return "OptiFineRender";
                if (s.equals("lunatriuscore")) return "optifine_core";
                if (s.equals("LunatriusCore")) return "OptiFineCore";
                if (s.equals("./schematics")) return new File(System.getProperty("user.home"), ".mc_projection/blueprints").getPath().replace('\\', '/');
                return s;
            }
            return super.mapValue(value);
        }
    }

    public static void processJar(File jarFile, File outDir, Remapper remapper) throws Exception {
        try (ZipFile zf = new ZipFile(jarFile)) {
            Enumeration<? extends ZipEntry> en = zf.entries();
            int count = 0;
            while (en.hasMoreElements()) {
                ZipEntry ze = en.nextElement();
                if (ze.isDirectory() || !ze.getName().endsWith(".class")) continue;
                byte[] bytes;
                try (InputStream is = zf.getInputStream(ze)) {
                    ByteArrayOutputStream bos = new ByteArrayOutputStream();
                    byte[] buf = new byte[4096];
                    int r;
                    while ((r = is.read(buf)) != -1) bos.write(buf, 0, r);
                    bytes = bos.toByteArray();
                }
                ClassReader cr = new ClassReader(bytes);
                ClassWriter cw = new ClassWriter(0);
                ClassVisitor cv = new RemappingClassAdapter(cw, remapper);
                cr.accept(cv, ClassReader.EXPAND_FRAMES);
                String newInternalName = remapper.map(cr.getClassName());
                File outFile = new File(outDir, newInternalName + ".class");
                outFile.getParentFile().mkdirs();
                Files.write(outFile.toPath(), cw.toByteArray());
                count++;
            }
            System.out.println("Remapped " + count + " classes from " + jarFile.getName());
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.out.println("Usage: java RemapProjectionJars <out-classes-dir> <mod-universal.jar> [more jars...]");
            System.out.println("  Remaps LunatriusCore / Schematica universal jars into the net.optifine.util.* namespace.");
            return;
        }
        File outDir = new File(args[0]);
        StealthRemapper remapper = new StealthRemapper();
        for (int i = 1; i < args.length; i++) {
            processJar(new File(args[i]), outDir, remapper);
        }
    }
}