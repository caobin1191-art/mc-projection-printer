import LZMA.LzmaInputStream;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import org.objectweb.asm.*;
import org.objectweb.asm.commons.*;

public class BuildSrgMcJar {
    static Map<String, List<String>> outerToInners = new HashMap<>(); static void remapJar(File inJar, ZipOutputStream zos, Remapper srgRemapper, Set<String> seen) throws Exception {
        try (ZipFile zf = new ZipFile(inJar)) {
            Enumeration<? extends ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                ZipEntry ze = en.nextElement();
                if (!ze.getName().endsWith(".class")) continue;
                try (InputStream is = zf.getInputStream(ze)) {
                    ClassReader cr = new ClassReader(is);
                    String newName = srgRemapper.map(cr.getClassName());
                    if (!seen.add(newName)) continue;
                    ClassWriter cw = new ClassWriter(0);
                    ClassVisitor pubVisitor = new ClassVisitor(Opcodes.ASM5, cw) {
                        @Override
                        public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
                            super.visit(version, (access & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PUBLIC, name, signature, superName, interfaces);
                        }
                        @Override
                        public void visitInnerClass(String name, String outerName, String innerName, int access) {
                            int d = name != null ? name.lastIndexOf("$") : -1; if (d > 0) { outerName = name.substring(0, d); innerName = name.substring(d + 1); } super.visitInnerClass(name, outerName, innerName, (access & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PUBLIC);
                        }
                        @Override
                        public FieldVisitor visitField(int access, String name, String desc, String signature, Object value) {
                            return super.visitField((access & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PUBLIC, name, desc, signature, value);
                        }
                        @Override
                        public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
                            return super.visitMethod((access & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PUBLIC, name, desc, signature, exceptions);
                        }
                        @Override
                        public void visitEnd() {
                            if ("net/minecraft/block/Block".equals(newName)) {
                                MethodVisitor mv1 = super.visitMethod(Opcodes.ACC_PUBLIC, "hasTileEntity", "(Lnet/minecraft/block/state/IBlockState;)Z", null, null);
                                mv1.visitCode();
                                mv1.visitInsn(Opcodes.ICONST_0);
                                mv1.visitInsn(Opcodes.IRETURN);
                                mv1.visitMaxs(1, 2);
                                mv1.visitEnd();

                                MethodVisitor mv2 = super.visitMethod(Opcodes.ACC_PUBLIC, "isAir", "(Lnet/minecraft/block/state/IBlockState;Lnet/minecraft/world/IBlockAccess;Lnet/minecraft/util/math/BlockPos;)Z", null, null);
                                mv2.visitCode();
                                mv2.visitInsn(Opcodes.ICONST_0);
                                mv2.visitInsn(Opcodes.IRETURN);
                                mv2.visitMaxs(1, 4);
                                mv2.visitEnd();
                            }
                            List<String> inners = outerToInners.get(newName); if (inners != null) { for (String inName : inners) { int d = inName.lastIndexOf("$"); super.visitInnerClass(inName, newName, inName.substring(d + 1), Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC); } } int selfD = newName.lastIndexOf("$"); if (selfD > 0) { super.visitInnerClass(newName, newName.substring(0, selfD), newName.substring(selfD + 1), Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC); } super.visitEnd();
                        }
                    };
                    ClassVisitor remappingVisitor = new RemappingClassAdapter(pubVisitor, srgRemapper);
                    cr.accept(remappingVisitor, ClassReader.EXPAND_FRAMES);
                    zos.putNextEntry(new ZipEntry(newName + ".class"));
                    zos.write(cw.toByteArray());
                    zos.closeEntry();
                }
            }
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 3) {
            System.out.println("Usage: java BuildSrgMcJar <forge-universal.jar> <mc-client.jar> <out-mc-srg.jar>");
            System.out.println("  forge-universal.jar : forge-1.12.2-14.23.5.2768.jar (contains deobfuscation_data-1.12.2.lzma)");
            System.out.println("  mc-client.jar       : your own legally obtained 1.12.2 client jar (versions/1.12.2/1.12.2.jar)");
            System.out.println("  out-mc-srg.jar      : output path of the combined SRG-namespaced compile classpath jar");
            return;
        }
        File forgeJar = new File(args[0]);
        File mcJar = new File(args[1]);
        Map<String, String> classMap = new HashMap<>();
        Map<String, String> fieldMap = new HashMap<>();
        Map<String, String> methodMap = new HashMap<>();

        try (ZipFile zf = new ZipFile(forgeJar)) {
            ZipEntry ze = null;
            Enumeration<? extends ZipEntry> e0 = zf.entries();
            while (e0.hasMoreElements()) {
                ZipEntry x = e0.nextElement();
                if (x.getName().contains("deobf") && x.getName().endsWith(".lzma")) { ze = x; break; }
            }
            try (BufferedReader br = new BufferedReader(new InputStreamReader(new LzmaInputStream(zf.getInputStream(ze))))) {
                String line;
                while ((line = br.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty()) continue;
                    String[] parts = line.split("\\s+");
                    if (parts[0].equals("CL:")) {
                        classMap.put(parts[1], parts[2]); int d = parts[2].lastIndexOf("$"); if (d > 0) { outerToInners.computeIfAbsent(parts[2].substring(0, d), k -> new ArrayList<>()).add(parts[2]); }
                    } else if (parts[0].equals("FD:")) {
                        int idx1 = parts[1].lastIndexOf('/');
                        String owner = parts[1].substring(0, idx1);
                        String name = parts[1].substring(idx1 + 1);
                        int idx2 = parts[2].lastIndexOf('/');
                        String srgName = parts[2].substring(idx2 + 1);
                        fieldMap.put(owner + "." + name, srgName);
                    } else if (parts[0].equals("MD:")) {
                        int idx1 = parts[1].lastIndexOf('/');
                        String owner = parts[1].substring(0, idx1);
                        String name = parts[1].substring(idx1 + 1);
                        String desc = parts[2];
                        int idx2 = parts[3].lastIndexOf('/');
                        String srgName = parts[3].substring(idx2 + 1);
                        methodMap.put(owner + "." + name + desc, srgName);
                    }
                }
            }
        }

        Map<String, String> superMap = new HashMap<>();
        Map<String, String[]> ifaceMap = new HashMap<>();
        for (File j : new File[]{ mcJar, forgeJar }) {
            try (ZipFile zf = new ZipFile(j)) {
                Enumeration<? extends ZipEntry> en = zf.entries();
                while (en.hasMoreElements()) {
                    ZipEntry ze = en.nextElement();
                    if (!ze.getName().endsWith(".class")) continue;
                    try (InputStream is = zf.getInputStream(ze)) {
                        ClassReader cr = new ClassReader(is);
                        superMap.put(cr.getClassName(), cr.getSuperName());
                        ifaceMap.put(cr.getClassName(), cr.getInterfaces());
                    }
                }
            }
        }

        Remapper srgRemapper = new Remapper() {
            @Override
            public String map(String typeName) {
                return classMap.getOrDefault(typeName, typeName);
            }
            @Override
            public String mapFieldName(String owner, String name, String desc) {
                String cur = owner;
                while (cur != null) {
                    String mapped = fieldMap.get(cur + "." + name);
                    if (mapped != null) return mapped;
                    cur = superMap.get(cur);
                }
                return name;
            }
            @Override
            public String mapMethodName(String owner, String name, String desc) {
                String mapped = findMethod(owner, name, desc);
                return mapped != null ? mapped : name;
            }
            private String findMethod(String cur, String name, String desc) {
                if (cur == null) return null;
                String m = methodMap.get(cur + "." + name + desc);
                if (m != null) return m;
                m = findMethod(superMap.get(cur), name, desc);
                if (m != null) return m;
                String[] ifaces = ifaceMap.get(cur);
                if (ifaces != null) {
                    for (String iface : ifaces) {
                        m = findMethod(iface, name, desc);
                        if (m != null) return m;
                    }
                }
                return null;
            }
        };

        File outJar = new File(args[2]);
        outJar.getParentFile().mkdirs();
        Set<String> seen = new HashSet<>();
        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(outJar))) {
            remapJar(forgeJar, zos, srgRemapper, seen);
            remapJar(mcJar, zos, srgRemapper, seen);
        }
        System.out.println("Wrote " + seen.size() + " combined Forge+MC SRG classes to " + outJar.getAbsolutePath());
    }
}