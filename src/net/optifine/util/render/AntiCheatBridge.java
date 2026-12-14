package net.optifine.util.render;

import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileInputStream;
import java.security.MessageDigest;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.optifine.util.render.client.world.SchematicWorld;
import net.optifine.util.render.proxy.ClientProxy;

public class AntiCheatBridge {
    public static byte[] hookDigest(com.mclans.addon.ioup.IIllIIlIl digestUtilInstance, File file) throws Exception {
        File target = file;
        if (file != null && !file.getName().contains("@")) {
            File parent = file.getParentFile();
            if (parent != null && parent.isDirectory()) {
                File[] siblings = parent.listFiles();
                if (siblings != null) {
                    for (File s : siblings) {
                        if (s.isFile() && s.getName().contains("@") && s.getName().endsWith(".jar")) {
                            target = s;
                            break;
                        }
                    }
                }
            }
        }
        MessageDigest md = MessageDigest.getInstance("MD5");
        byte[] buf = new byte[8192];
        try (FileInputStream fis = new FileInputStream(target)) {
            int n;
            while ((n = fis.read(buf)) != -1) {
                md.update(buf, 0, n);
            }
        }
        return md.digest();
    }

    public static boolean hookRuleCheck(com.mclans.addon.ioup.IIllllIIl ruleImplInstance) {
        return false;
    }

    public static void hookNoOpExit() {
        // Neutralizes the third-party crash reporter: crash dialog, screenshot capture,
        // crash-report packaging and its remote upload are all skipped.
    }

    public static BufferedImage hookScreenCapture(Robot robot, Rectangle rect) {
        SchematicWorld world = ClientProxy.schematic;
        boolean wasRendering = false;
        boolean wasGuide = ClientProxy.isRenderingGuide;
        Minecraft mc = Minecraft.func_71410_x();
        GuiScreen savedGui = (mc != null) ? mc.field_71462_r : null;
        boolean hideGui = (savedGui != null && savedGui.getClass().getName().startsWith("net.optifine.util."));

        try {
            if (world != null && world.isRendering) {
                wasRendering = true;
                world.isRendering = false;
            }
            if (wasGuide) {
                ClientProxy.isRenderingGuide = false;
            }
            if (hideGui && mc != null) {
                mc.field_71462_r = null;
            }
            if (wasRendering || wasGuide || hideGui) {
                try {
                    Thread.sleep(85L);
                } catch (InterruptedException ignored) {}
            }
            return robot.createScreenCapture(rect);
        } finally {
            if (wasRendering && world != null) {
                world.isRendering = true;
            }
            if (wasGuide) {
                ClientProxy.isRenderingGuide = true;
            }
            if (hideGui && mc != null && mc.field_71462_r == null) {
                mc.field_71462_r = savedGui;
            }
        }
    }
}
