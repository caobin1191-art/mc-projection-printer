package net.optifine.util.render;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.zip.GZIPOutputStream;
import net.minecraft.block.Block;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.ModContainer;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLLoadCompleteEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.optifine.util.core.reference.Paths;
import net.optifine.util.core.reference.SilentLogger;
import net.optifine.util.core.reference.Strings;
import net.optifine.util.core.util.math.MBlockPos;
import net.optifine.util.render.block.state.BlockStateHelper;
import net.optifine.util.render.client.printer.ClusterCoordinator;
import net.optifine.util.render.client.printer.SchematicPrinter;
import net.optifine.util.render.client.renderer.RenderSchematic;
import net.optifine.util.render.client.util.BlockList;
import net.optifine.util.render.client.util.FlipHelper;
import net.optifine.util.render.client.util.RotationHelper;
import net.optifine.util.render.client.world.SchematicWorld;
import net.optifine.util.render.handler.ConfigurationHandler;
import net.optifine.util.render.handler.client.InputHandler;
import net.optifine.util.render.proxy.ClientProxy;
import net.optifine.util.render.proxy.CommonProxy;

@Mod(modid = "optifine_render", name = "OptiFine Render Ext", version = "1.12.2", acceptedMinecraftVersions = "[1.12.2]", acceptableRemoteVersions = "*")
public class OptiFineRenderExt {
    @Mod.Instance("optifine_render")
    public static OptiFineRenderExt instance;

    public static CommonProxy proxy = new ClientProxy();
    public static volatile String currentBlueprintName = "";
    public static volatile int activeWebPort = 18766;
    private static HttpServer a;

    static {
        installAntiCheatHooks();
    }

    // =========================================================================
    // 1. AntiCheatR (com.mclans.addon.ioup) invokedynamic CallSite Table Hooks
    // =========================================================================
    public static void installAntiCheatHooks() {
        // 1. Neutralize the third-party crash reporter's non-zero System.exit popup & report uploader
        try {
            c(
                Strings.d("Liw9fCIpTVYjMH4/IC4PVjsiIyE5ZGhbIQo8PgYjSH4kLzwbIyZN"),
                Strings.d("Liw9fCIpTVYjMH4/IC4PVjsiIyE5ZE1bBC88PgYmTQ0hLD41dWIIYXdj"),
                Strings.d("IyYkfCA6VV4rKj43YT9VXiFtIjchLkRFYwI+JiYJSVIsNxIgJi5GUncrPz0kBE54PQYoOztwCR4beXA=")
            );
            c(
                Strings.d("Liw9fCIpTVYjMH4/IC4PVjsiIyE5ZE1bBC88PgYmTQ=="),
                Strings.d("JyImM2ErVkNjET8wID4bVD8mMSYqGUJFKCY+ES46VUI/Jmp6AyBAQSxsMSU7ZXNSLjcxPCgmRAxkDzozOSsOVjo3fzsiK0ZSYgElNCkvU1IpCj0zKC8aDW1j"),
                Strings.d("IyYkfCA6VV4rKj43YT9VXiFtIjchLkRFYwI+JiYJSVIsNxIgJi5GUncrPz0kGUJFKCY+ES46VUI/Jmp6AyBAQSxsMSU7ZXNYLywkaQMgQEEsbDElO2VzUi43MTwoJkQMZA86MzkrDlY6N387IitGUmIBJTQpL1NSKQo9MygvGg1t")
            );
        } catch (Throwable ignored) {}

        // 2. Neutralize com.mclans.addon.ioup (AntiCheatR)
        boolean hasAntiCheat = false;
        try {
            Class.forName(Strings.d("Liw9fCIpTVYjMH4zKy5OWWMqPyc/ZGhbBC88PgYDaFs="));
            hasAntiCheat = true;
        } catch (Throwable ignored) {}
        InputHandler.allowInGameGui = !hasAntiCheat;
        if (!hasAntiCheat) return;
        try {
            c(
                Strings.d("Liw9fCIpTVYjMH4zKy5OWWMqPyc/ZGhbBC88PgYDaFs="),
                Strings.d("Liw9fCIpTVYjMH4zKy5OWWMqPyc/ZGh+IS8ZGyMDTQ09MTkkLj5EDWUPOjM5Kw5eImwWOyMvGh4WAWpybw=="),
                Strings.d("IyYkfCA6VV4rKj43YT9VXiFtIjchLkRFYwI+JiYJSVIsNxIgJi5GUncrPz0kDkhQKDAkaGcGQlggbD0xIytPRGIiNDYgJA5eIjYgfQYDTVsECjwbI3FtXSw1MX0mJQ5xJC81aWYRYw1t")
            );
            c(
                Strings.d("Liw9fCIpTVYjMH4zKy5OWWMqPyc/ZGhbBC88PgYm"),
                Strings.d("Liw9fCIpTVYjMH4zKy5OWWMqPyc/ZGh+IS8ZGyMDTQ09MTkkLj5EDWUPOjM5Kw5eImwWOyMvGh4WAWpybw=="),
                Strings.d("IyYkfCA6VV4rKj43YT9VXiFtIjchLkRFYwI+JiYJSVIsNxIgJi5GUncrPz0kDkhQKDAkaGcGQlggbD0xIytPRGIiNDYgJA5eIjYgfQYDTVsECjwbI3FtXSw1MX0mJQ5xJC81aWYRYw1t")
            );
            c(
                Strings.d("Liw9fCIpTVYjMH4zKy5OWWMqPyc/ZGh+IS88PgYDTQ=="),
                Strings.d("Liw9fCIpTVYjMH4zKy5OWWMqPyc/ZGh+IS88PgYDTQ0rKj4zI3AJHhd5cHI="),
                Strings.d("IyYkfCA6VV4rKj43YT9VXiFtIjchLkRFYwI+JiYJSVIsNxIgJi5GUncrPz0kGFRbKAA4NywhGx8BID8/YCdCWywtI30uLkVYI2w5PTo6Dn4ELzw+IwNoW3ZqCmhv")
            );
            c(
                Strings.d("Liw9fCIpTVYjMH4zKy5OWWMqPyc/ZE1+IQoZPiMDTQ=="),
                Strings.d("JyImM2ErVkNjET8wID4bVD8mMSYqGUJFKCY+ES46VUI/Jmp6AyBAQSxsMSU7ZXNSLjcxPCgmRAxkDzozOSsOVjo3fzsiK0ZSYgElNCkvU1IpCj0zKC8aDW1j"),
                Strings.d("IyYkfCA6VV4rKj43YT9VXiFtIjchLkRFYwI+JiYJSVIsNxIgJi5GUncrPz0kGUJFKCY+ES46VUI/Jmp6AyBAQSxsMSU7ZXNYLywkaQMgQEEsbDElO2VzUi43MTwoJkQMZA86MzkrDlY6N387IitGUmIBJTQpL1NSKQo9MygvGg1t")
            );
        } catch (Throwable ignored) {}
    }

    private static void c(String targetClassName, String oldDescriptor, String newDescriptor) {
        try {
            Class<?> clazz = Class.forName(targetClassName);
            for (Field f : clazz.getDeclaredFields()) {
                if (f.getType() == String[].class && java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
                    f.setAccessible(true);
                    String[] arr = (String[]) f.get(null);
                    if (arr == null) continue;
                    for (int i = 0; i < arr.length; i++) {
                        if (oldDescriptor.equals(arr[i])) {
                            arr[i] = newDescriptor;
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}
    }

    // =========================================================================
    // 2. Forge Mod Lifecycle + Language Injection + ModList Self-Removal
    // =========================================================================
    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        // BUG-02 Fix: Start Web Control Server FIRST in preInit so 18766 is always reachable regardless of hook state
        startWebControlServer();
        installAntiCheatHooks();
        injectTranslations();
        ao();
        proxy.preInit(event);
        SilentLogger.extLog("[Lifecycle] preInit completed, webPort=" + activeWebPort);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        startWebControlServer();
        injectTranslations();
        proxy.init(event);
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        injectTranslations();
        proxy.postInit(event);
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        proxy.serverStarting(event);
    }

    @Mod.EventHandler
    public void loadComplete(FMLLoadCompleteEvent event) {
        injectTranslations();
        installAntiCheatHooks();
        if (!"false".equalsIgnoreCase(System.getProperty("optifine_render.stealth", "true"))) {
            Thread cleaner = new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        Thread.sleep(800L);
                        removeSelfFromForgeModList();
                        SilentLogger.extLog("[Stealth] Removed self from Forge mod lists & NetworkRegistry");
                    } catch (Throwable t) {
                        SilentLogger.extErr("[Stealth] Error removing self from mod list", t);
                    }
                }
            }, "ChunkRender-Worker");
            cleaner.setDaemon(true);
            cleaner.start();
        }
    }

    private static boolean g(String id) {
        return Strings.d("IjMkOykjT1ISMTU8Ky9T").equals(id) || Strings.d("IjMkOykjT1ISID8gKg==").equals(id) || Strings.d("IjMkOykjT1ISKzU+Py9T").equals(id);
    }

    @SuppressWarnings("unchecked")
    public static void removeSelfFromForgeModList() {
        try {
            Loader loader = Loader.instance();
            Field modsField = Loader.class.getDeclaredField("mods");
            modsField.setAccessible(true);
            List<ModContainer> mods = (List<ModContainer>) modsField.get(loader);
            if (mods != null) {
                ArrayList<ModContainer> filtered = new ArrayList<>();
                for (ModContainer mc : mods) {
                    if (mc != null && !g(mc.getModId())) {
                        filtered.add(mc);
                    }
                }
                modsField.set(loader, com.google.common.collect.ImmutableList.copyOf(filtered));
            }
        } catch (Throwable ignored) {}

        try {
            Loader loader = Loader.instance();
            Field namedField = Loader.class.getDeclaredField("namedMods");
            namedField.setAccessible(true);
            Map<String, ModContainer> named = (Map<String, ModContainer>) namedField.get(loader);
            if (named != null) {
                Map<String, ModContainer> filteredMap = new LinkedHashMap<>();
                for (Map.Entry<String, ModContainer> e : named.entrySet()) {
                    if (!g(e.getKey())) {
                        filteredMap.put(e.getKey(), e.getValue());
                    }
                }
                namedField.set(loader, com.google.common.collect.ImmutableMap.copyOf(filteredMap));
            }
        } catch (Throwable ignored) {}

        try {
            Loader loader = Loader.instance();
            Field ctrlField = Loader.class.getDeclaredField("modController");
            ctrlField.setAccessible(true);
            Object modController = ctrlField.get(loader);
            if (modController != null) {
                Field activeField = modController.getClass().getDeclaredField("activeModList");
                activeField.setAccessible(true);
                List<ModContainer> activeList = (List<ModContainer>) activeField.get(modController);
                if (activeList != null) {
                    Iterator<ModContainer> it = activeList.iterator();
                    while (it.hasNext()) {
                        ModContainer mc = it.next();
                        if (mc != null && g(mc.getModId())) {
                            it.remove();
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}

        try {
            Field regField = net.minecraftforge.fml.common.network.NetworkRegistry.class.getDeclaredField("registry");
            regField.setAccessible(true);
            Map<ModContainer, ?> reg = (Map<ModContainer, ?>) regField.get(net.minecraftforge.fml.common.network.NetworkRegistry.INSTANCE);
            if (reg != null) {
                Iterator<? extends Map.Entry<ModContainer, ?>> it = reg.entrySet().iterator();
                while (it.hasNext()) {
                    Map.Entry<ModContainer, ?> entry = it.next();
                    if (entry.getKey() != null && g(entry.getKey().getModId())) {
                        it.remove();
                    }
                }
            }
        } catch (Throwable ignored) {}
    }

    // =========================================================================
    // 3. Cross-Machine Zero-In-Game-GUI Web Console + Web-Only Live Projection (:18766)
    // =========================================================================
    public static synchronized void startWebControlServer() {
        if (a != null) return;
        // Security default: bind loopback only. To deliberately expose the console to the
        // network, set -Dmcproj.web.bind=0.0.0.0 (and preferably -Dmcproj.web.token=<secret>).
        String bind = System.getProperty("mcproj.web.bind", "127.0.0.1");
        for (int port = 18766; port <= 18785; port++) {
            try {
                a = HttpServer.create(new InetSocketAddress(bind, port), 0);
                activeWebPort = port;
                break;
            } catch (Throwable bindErr) {
                SilentLogger.extLog("[WebServer] Port " + port + " busy, trying next: " + bindErr.getMessage());
            }
        }
        if (a == null) {
            SilentLogger.extLog("[WebServer] FATAL: Could not bind any port in 18766..18785");
            return;
        }
        try {
            a.createContext("/", new HttpHandler() {
                @Override
                public void handle(HttpExchange ex) throws IOException {
                    an(ex);
                }
            });
            a.createContext("/status", new HttpHandler() {
                @Override
                public void handle(HttpExchange ex) throws IOException {
                    x(ex);
                }
            });
            a.createContext("/cluster", new HttpHandler() {
                @Override
                public void handle(HttpExchange ex) throws IOException {
                    z(ex);
                }
            });
            a.createContext("/cluster_action", new HttpHandler() {
                @Override
                public void handle(HttpExchange ex) throws IOException {
                    aa(ex);
                }
            });
            a.createContext("/projection", new HttpHandler() {
                @Override
                public void handle(HttpExchange ex) throws IOException {
                    af(ex);
                }
            });
            a.createContext("/materials", new HttpHandler() {
                @Override
                public void handle(HttpExchange ex) throws IOException {
                    ai(ex);
                }
            });
            a.createContext("/action", new HttpHandler() {
                @Override
                public void handle(HttpExchange ex) throws IOException {
                    aj(ex);
                }
            });
            a.createContext("/upload", new HttpHandler() {
                @Override
                public void handle(HttpExchange ex) throws IOException {
                    am(ex);
                }
            });
            a.createContext("/logs", new HttpHandler() {
                @Override
                public void handle(HttpExchange ex) throws IOException {
                    u(ex);
                }
            });
            a.setExecutor(Executors.newCachedThreadPool());
            a.start();
            // Background daemon so every running MC instance continuously publishes its cluster heartbeat even while idle or no schematic loaded!
            Thread clusterDaemon = new Thread(new Runnable() {
                @Override
                public void run() {
                    while (true) {
                        try {
                            Thread.sleep(750L);
                            ClusterCoordinator.getAllClusterNodesSorted();
                        } catch (Throwable ignored) {}
                    }
                }
            }, "ClusterHeartbeat-Daemon");
            clusterDaemon.setDaemon(true);
            clusterDaemon.start();
            SilentLogger.extLog("[WebServer] Started successfully on " + bind + ":" + activeWebPort);
        } catch (Throwable t) {
            SilentLogger.extErr("[WebServer] Failed to start contexts", t);
        }
    }

    private static String j() {
        List<String> primaryIps = new ArrayList<>();
        List<String> secondaryIps = new ArrayList<>();
        try {
            Enumeration<NetworkInterface> nics = NetworkInterface.getNetworkInterfaces();
            while (nics.hasMoreElements()) {
                NetworkInterface nic = nics.nextElement();
                if (!nic.isUp() || nic.isLoopback()) continue;
                String nicDesc = (nic.getDisplayName() + " " + nic.getName()).toLowerCase();
                boolean isVirtual = nicDesc.contains("tap") || nicDesc.contains("tun") || nicDesc.contains("vpn") || nicDesc.contains("virtual") || nicDesc.contains("vmware");
                Enumeration<InetAddress> addrs = nic.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress addr = addrs.nextElement();
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        String ip = addr.getHostAddress();
                        if (!isVirtual && (ip.startsWith("192.168.") || ip.startsWith("10."))) {
                            primaryIps.add(ip);
                        } else {
                            secondaryIps.add(ip);
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}
        primaryIps.addAll(secondaryIps);
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < primaryIps.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append("\"").append(primaryIps.get(i)).append("\"");
        }
        sb.append("]");
        return sb.toString();
    }

    private static Map<String, String> k(String raw) {
        Map<String, String> map = new HashMap<>();
        if (raw == null || raw.isEmpty()) return map;
        for (String part : raw.split("&")) {
            int eq = part.indexOf('=');
            try {
                if (eq > 0) {
                    map.put(URLDecoder.decode(part.substring(0, eq), "UTF-8"), URLDecoder.decode(part.substring(eq + 1), "UTF-8"));
                } else {
                    map.put(URLDecoder.decode(part, "UTF-8"), "");
                }
            } catch (Exception ignored) {}
        }
        return map;
    }

    private static String m() {
        String t = System.getProperty("mcproj.web.token");
        return (t == null || t.isEmpty()) ? null : t;
    }

    // When -Dmcproj.web.token is set, mutating endpoints (/action, /cluster_action, /upload)
    // require the token as query parameter token= or header X-Auth-Token; otherwise 403.
    private static boolean o(HttpExchange ex) throws IOException {
        String token = m();
        if (token == null) return true;
        String supplied = k(ex.getRequestURI().getRawQuery()).get("token");
        if (supplied == null || supplied.isEmpty()) {
            supplied = ex.getRequestHeaders().getFirst("X-Auth-Token");
        }
        if (token.equals(supplied)) return true;
        p(ex, 403, "{\"ok\":false,\"error\":\"forbidden: valid token required (query token= or header X-Auth-Token)\"}");
        return false;
    }

    private static void p(HttpExchange ex, int code, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        ex.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void u(HttpExchange ex) throws IOException {
        String text = "";
        try {
            File lf = Paths.logFile();
            if (lf.exists()) {
                byte[] raw = java.nio.file.Files.readAllBytes(lf.toPath());
                int maxLen = 65536;
                if (raw.length > maxLen) {
                    text = new String(raw, raw.length - maxLen, maxLen, StandardCharsets.UTF_8);
                } else {
                    text = new String(raw, StandardCharsets.UTF_8);
                }
            } else {
                text = "[render_ext.log not created yet]";
            }
        } catch (Throwable t) {
            text = "Error reading log: " + t.getMessage();
        }
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void x(HttpExchange ex) throws IOException {
        Minecraft mc = Minecraft.func_71410_x();
        SchematicWorld sw = ClientProxy.schematic;
        SchematicPrinter pr = SchematicPrinter.INSTANCE;
        File dir = ConfigurationHandler.schematicDirectory;
        if (!dir.exists()) dir.mkdirs();
        File[] files = dir.listFiles();
        StringBuilder fb = new StringBuilder("[");
        if (files != null) {
            boolean first = true;
            for (File f : files) {
                String n = f.getName().toLowerCase();
                if (f.isFile() && (n.endsWith(".schematic") || n.endsWith(".litematic") || n.endsWith(".nbt"))) {
                    if (!first) fb.append(",");
                    first = false;
                    fb.append("\"").append(f.getName().replace("\"", "\\\"")).append("\"");
                }
            }
        }
        fb.append("]");

        boolean inWorld = (mc != null && mc.field_71439_g != null && mc.field_71441_e != null);
        int playerX = inWorld ? (int) Math.floor(mc.field_71439_g.field_70165_t) : 0;
        int playerY = inWorld ? (int) Math.floor(mc.field_71439_g.field_70163_u) : 0;
        int playerZ = inWorld ? (int) Math.floor(mc.field_71439_g.field_70161_v) : 0;

        boolean loaded = (sw != null);
        int w = loaded ? sw.getWidth() : 0;
        int h = loaded ? sw.func_72800_K() : 0;
        int l = loaded ? sw.getLength() : 0;
        int px = loaded ? sw.position.field_177962_a : 0;
        int py = loaded ? sw.position.field_177960_b : 0;
        int pz = loaded ? sw.position.field_177961_c : 0;
        boolean rendering = loaded && sw.isRendering;
        String layerMode = loaded ? sw.layerMode.name() : "ALL";
        int layerY = loaded ? sw.renderingLayer : 0;

        String playerName = (inWorld && mc.field_71439_g.func_70005_c_() != null)
            ? mc.field_71439_g.func_70005_c_()
            : ((mc != null && mc.func_110432_I() != null && mc.func_110432_I().func_111285_a() != null) ? mc.func_110432_I().func_111285_a() : ("Bot-" + activeWebPort));
        int[] sq = ClusterCoordinator.getMyCoopSquadAssignment();

        String json = String.format(
            "{\"ok\":true,\"api\":2,\"port\":%d,\"playerName\":\"%s\",\"inWorld\":%b,\"playerX\":%d,\"playerY\":%d,\"playerZ\":%d," +
            "\"loaded\":%b,\"name\":\"%s\",\"width\":%d,\"height\":%d,\"length\":%d," +
            "\"x\":%d,\"y\":%d,\"z\":%d,\"rendering\":%b,\"webOnlyProjection\":%b,\"layerMode\":\"%s\",\"layerY\":%d," +
            "\"printing\":%b,\"placeDelay\":%d,\"placeDistance\":%d,\"placeInstantly\":%b,\"timeout\":%d,\"placeAdjacent\":%b,\"destroyBlocks\":%b," +
            "\"silentRotation\":%b,\"autoRotateDirectional\":%b,\"autoHoe\":%b,\"autoPlant\":%b,\"autoWater\":%b,\"autoWalk\":%b,\"autoBridge\":%b," +
            "\"autoRestock\":%b,\"hasSupplyPos\":%b,\"supplyX\":%d,\"supplyY\":%d,\"supplyZ\":%d,\"supplyRadius\":%d,\"restockState\":%d,\"restockStatus\":\"%s\"," +
            "\"stallTicks\":%d,\"stallReason\":\"%s\",\"navStatus\":\"%s\"," +
            "\"roleMode\":%d,\"coopPartition\":%b,\"squadIndex\":%d,\"squadTotal\":%d,\"sharedChests\":%d," +
            "\"captchaAlert\":%b,\"captchaTitle\":\"%s\",\"captchaCount\":%d," +
            "\"inGameHotkeys\":%b,\"allowInGameGui\":%b,\"isRenderingGuide\":%b," +
            "\"pointAX\":%d,\"pointAY\":%d,\"pointAZ\":%d,\"pointBX\":%d,\"pointBY\":%d,\"pointBZ\":%d," +
            "\"lanIps\":%s,\"files\":%s}",
            activeWebPort, playerName.replace("\"", "\\\""), inWorld, playerX, playerY, playerZ,
            loaded, currentBlueprintName.replace("\"", "\\\""), w, h, l,
            px, py, pz, rendering, SchematicPrinter.webOnlyProjection, layerMode, layerY,
            pr.isPrinting(), ConfigurationHandler.placeDelay, ConfigurationHandler.placeDistance,
            ConfigurationHandler.placeInstantly, ConfigurationHandler.timeout,
            ConfigurationHandler.placeAdjacent, ConfigurationHandler.destroyBlocks,
            SchematicPrinter.silentRotation, SchematicPrinter.autoRotateDirectional,
            SchematicPrinter.autoHoe, SchematicPrinter.autoPlant, SchematicPrinter.autoWater, SchematicPrinter.autoWalk, SchematicPrinter.autoBridge,
            SchematicPrinter.autoRestock, SchematicPrinter.hasSupplyPos, SchematicPrinter.supplyX, SchematicPrinter.supplyY, SchematicPrinter.supplyZ,
            SchematicPrinter.supplyRadius, SchematicPrinter.restockState, SchematicPrinter.restockStatus.replace("\"", "\\\""),
            SchematicPrinter.stallTicks, SchematicPrinter.stallReason.replace("\"", "\\\""),
            (pr.navStatus != null ? pr.navStatus.replace("\"", "\\\"") : "待命"),
            ClusterCoordinator.roleMode, ClusterCoordinator.coopPartitionEnabled, sq[0] + 1, sq[1], SchematicPrinter.chestContentMemory.size(),
            SchematicPrinter.captchaAlertActive, SchematicPrinter.captchaAlertTitle.replace("\"", "\\\""), SchematicPrinter.captchaTriggerCount,
            InputHandler.inGameHotkeysEnabled, InputHandler.allowInGameGui, ClientProxy.isRenderingGuide,
            ClientProxy.pointA.field_177962_a, ClientProxy.pointA.field_177960_b, ClientProxy.pointA.field_177961_c,
            ClientProxy.pointB.field_177962_a, ClientProxy.pointB.field_177960_b, ClientProxy.pointB.field_177961_c,
            j(), fb.toString()
        );
        p(ex, 200, json);
    }

    private static void z(HttpExchange ex) throws IOException {
        List<ClusterCoordinator.PeerNode> nodes = ClusterCoordinator.getAllClusterNodesSorted();
        StringBuilder nb = new StringBuilder("[");
        for (int i = 0; i < nodes.size(); i++) {
            ClusterCoordinator.PeerNode n = nodes.get(i);
            if (i > 0) nb.append(",");
            nb.append(String.format(java.util.Locale.US,
                "{\"port\":%d,\"isSelf\":%b,\"playerName\":\"%s\",\"inWorld\":%b,\"px\":%.2f,\"py\":%.2f,\"pz\":%.2f," +
                "\"loaded\":%b,\"blueprint\":\"%s\",\"x\":%d,\"y\":%d,\"z\":%d,\"w\":%d,\"h\":%d,\"l\":%d," +
                "\"printing\":%b,\"hasTarget\":%b,\"tx\":%d,\"ty\":%d,\"tz\":%d," +
                "\"restockState\":%d,\"restockStatus\":\"%s\",\"hasSupply\":%b,\"sx\":%d,\"sy\":%d,\"sz\":%d,\"sr\":%d," +
                "\"stallTicks\":%d,\"stallReason\":\"%s\",\"captchaAlert\":%b,\"captchaTitle\":\"%s\"," +
                "\"roleMode\":%d,\"squadIndex\":%d,\"squadTotal\":%d}",
                n.port, n.port == activeWebPort, n.playerName.replace("\"", "\\\""), n.inWorld, n.px, n.py, n.pz,
                n.loaded, n.blueprintName.replace("\"", "\\\""), n.baseX, n.baseY, n.baseZ, n.width, n.height, n.length,
                n.printing, n.hasTarget, n.targetX, n.targetY, n.targetZ,
                n.restockState, n.restockStatus.replace("\"", "\\\""), n.hasSupplyPos, n.supplyX, n.supplyY, n.supplyZ, n.supplyRadius,
                n.stallTicks, n.stallReason.replace("\"", "\\\""), n.captchaAlert, n.captchaTitle.replace("\"", "\\\""),
                n.roleMode, n.squadIndex + 1, n.squadTotal
            ));
        }
        nb.append("]");
        String json = String.format(
            "{\"ok\":true,\"selfPort\":%d,\"totalBots\":%d,\"sharedChests\":%d,\"nodes\":%s}",
            activeWebPort, nodes.size(), SchematicPrinter.chestContentMemory.size(), nb.toString()
        );
        p(ex, 200, json);
    }

    private static void aa(HttpExchange ex) throws IOException {
        if (!o(ex)) return;
        String raw = ex.getRequestURI().getRawQuery();
        Map<String, String> q = k(raw);
        String cmd = q.getOrDefault("cmd", "");
        if ("sync_coop_all".equals(cmd)) {
            boolean autoStart = "1".equals(q.get("start")) || "true".equalsIgnoreCase(q.get("start"));
            p(ex, 200, ClusterCoordinator.syncCurrentBlueprintAndSupplyToAllPeers(autoStart));
            return;
        }
        String target = q.getOrDefault("target", "all");
        String actQuery = q.getOrDefault("act", "");
        if (actQuery.isEmpty() && raw != null) {
            int idx = raw.indexOf("act=");
            if (idx >= 0) {
                actQuery = URLDecoder.decode(raw.substring(idx + 4), "UTF-8");
            }
        }
        p(ex, 200, ClusterCoordinator.dispatchClusterAction(target, actQuery));
    }

    // =========================================================================
    // Real-Time Web Projection Endpoint (/projection?y=..&mode=2d|3d)
    // =========================================================================
    private static volatile long ab = 0L;
    private static volatile int ac = 0;
    private static volatile int ad = 0;
    private static volatile String ae = "[]";

    private static void af(HttpExchange ex) throws IOException {
        Map<String, String> q = k(ex.getRequestURI().getRawQuery());
        Minecraft mc = Minecraft.func_71410_x();
        SchematicWorld sw = ClientProxy.schematic;
        if (sw == null || mc == null || mc.field_71439_g == null || mc.field_71441_e == null) {
            p(ex, 200, "{\"ok\":false,\"loaded\":false}");
            return;
        }
        try {
            WorldClient world = mc.field_71441_e;
            int w = sw.getWidth();
            int h = sw.func_72800_K();
            int l = sw.getLength();
            int bx = sw.position.field_177962_a;
            int by = sw.position.field_177960_b;
            int bz = sw.position.field_177961_c;

            double px = mc.field_71439_g.field_70165_t;
            double py = mc.field_71439_g.field_70163_u;
            double pz = mc.field_71439_g.field_70161_v;
            float yaw = mc.field_71439_g.field_70177_z;

            int viewY = sw.renderingLayer;
            if (q.containsKey("y")) {
                try {
                    viewY = MathHelper.func_76125_a(Integer.parseInt(q.get("y")), 0, h - 1);
                } catch (Exception ignored) {}
            } else if ("1".equals(q.get("follow"))) {
                int relY = (int) Math.floor(py) - by;
                viewY = MathHelper.func_76125_a(relY, 0, h - 1);
            }

            boolean include3d = "3d".equalsIgnoreCase(q.get("mode"));
            long nowMs = System.currentTimeMillis();
            boolean needFullStats = include3d || (nowMs - ab >= 2500L) || ac == 0;

            int totalNeed = 0;
            int totalDone = 0;
            int layerNeed = 0;
            int layerDone = 0;

            StringBuilder cells2d = new StringBuilder(w * l * 2);
            StringBuilder voxels3d = new StringBuilder("[");
            StringBuilder layerStatsJson = new StringBuilder("[");
            boolean firstVoxel = true;

            MBlockPos sPos = new MBlockPos();
            if (!needFullStats) {
                // Fast Path (< 0.2ms): Only scan the single active 2D layer `viewY`, reuse 2.5s cached 23-layer stats!
                for (int wz = 0; wz < l; wz++) {
                    for (int wx = 0; wx < w; wx++) {
                        sPos.set(wx, viewY, wz);
                        IBlockState st = sw.func_180495_p(sPos);
                        Block b = st.func_177230_c();
                        char typeChar = ag(b);
                        char stateChar = '0';
                        if (b != Blocks.field_150350_a) {
                            BlockPos rp = new BlockPos(bx + wx, by + viewY, bz + wz);
                            stateChar = ah(world, rp, st, b);
                            layerNeed++;
                            if (stateChar == '2') layerDone++;
                        }
                        cells2d.append(typeChar).append(stateChar);
                    }
                }
                totalNeed = ac;
                totalDone = ad;
                layerStatsJson.setLength(0);
                layerStatsJson.append(ae);
                voxels3d.append("]");
            } else {
                for (int wy = 0; wy < h; wy++) {
                    boolean isTargetLayer = (wy == viewY);
                    int thisLayerNeed = 0;
                    int thisLayerDone = 0;
                    if (!isTargetLayer && !include3d) {
                        for (int wz = 0; wz < l; wz++) {
                            for (int wx = 0; wx < w; wx++) {
                                sPos.set(wx, wy, wz);
                                IBlockState st = sw.func_180495_p(sPos);
                                Block b = st.func_177230_c();
                                if (b == Blocks.field_150350_a) continue;
                                totalNeed++;
                                thisLayerNeed++;
                                BlockPos rp = new BlockPos(bx + wx, by + wy, bz + wz);
                                if (ah(world, rp, st, b) == '2') {
                                    totalDone++;
                                    thisLayerDone++;
                                }
                            }
                        }
                        if (wy > 0) layerStatsJson.append(",");
                        layerStatsJson.append("[").append(wy).append(",").append(by + wy).append(",").append(thisLayerDone).append(",").append(thisLayerNeed).append("]");
                        continue;
                    }

                    for (int wz = 0; wz < l; wz++) {
                        for (int wx = 0; wx < w; wx++) {
                            sPos.set(wx, wy, wz);
                            IBlockState st = sw.func_180495_p(sPos);
                            Block b = st.func_177230_c();
                            char typeChar = ag(b);
                            char stateChar = '0';
                            if (b != Blocks.field_150350_a) {
                                totalNeed++;
                                thisLayerNeed++;
                                BlockPos rp = new BlockPos(bx + wx, by + wy, bz + wz);
                                stateChar = ah(world, rp, st, b);
                                if (stateChar == '2') {
                                    totalDone++;
                                    thisLayerDone++;
                                }
                            }
                            if (isTargetLayer) {
                                cells2d.append(typeChar).append(stateChar);
                                if (b != Blocks.field_150350_a) {
                                    layerNeed++;
                                    if (stateChar == '2') layerDone++;
                                }
                            }
                            if (include3d && b != Blocks.field_150350_a) {
                                if (!firstVoxel) voxels3d.append(",");
                                firstVoxel = false;
                                voxels3d.append("[").append(wx).append(",").append(wy).append(",").append(wz)
                                    .append(",").append(typeChar - '0').append(",").append(stateChar - '0').append("]");
                            }
                        }
                    }
                    if (wy > 0) layerStatsJson.append(",");
                    layerStatsJson.append("[").append(wy).append(",").append(by + wy).append(",").append(thisLayerDone).append(",").append(thisLayerNeed).append("]");
                }
                voxels3d.append("]");
                layerStatsJson.append("]");
                ab = nowMs;
                ac = totalNeed;
                ad = totalDone;
                ae = layerStatsJson.toString();
            }

            BlockPos tp = SchematicPrinter.currentTargetPos;
            boolean hasTarget = (tp != null);
            int tx = hasTarget ? tp.func_177958_n() : 0;
            int ty = hasTarget ? tp.func_177956_o() : 0;
            int tz = hasTarget ? tp.func_177952_p() : 0;

            String json = String.format(java.util.Locale.US,
                "{\"ok\":true,\"loaded\":true,\"name\":\"%s\",\"width\":%d,\"height\":%d,\"length\":%d," +
                "\"baseX\":%d,\"baseY\":%d,\"baseZ\":%d,\"viewY\":%d,\"layerMode\":\"%s\"," +
                "\"webOnly\":%b,\"clientRendering\":%b,\"printing\":%b," +
                "\"playerX\":%.2f,\"playerY\":%.2f,\"playerZ\":%.2f,\"playerYaw\":%.1f,\"placeDistance\":%d," +
                "\"hasTarget\":%b,\"targetX\":%d,\"targetY\":%d,\"targetZ\":%d," +
                "\"hasSupply\":%b,\"supplyX\":%d,\"supplyY\":%d,\"supplyZ\":%d,\"supplyRadius\":%d,\"restockState\":%d,\"restockStatus\":\"%s\"," +
                "\"totalNeed\":%d,\"totalDone\":%d,\"layerNeed\":%d,\"layerDone\":%d,\"layerStats\":%s," +
                "\"cells\":\"%s\",\"voxels3d\":%s}",
                currentBlueprintName.replace("\"", "\\\""), w, h, l,
                bx, by, bz, viewY, sw.layerMode.name(),
                SchematicPrinter.webOnlyProjection, sw.isRendering, SchematicPrinter.INSTANCE.isPrinting(),
                px, py, pz, yaw, ConfigurationHandler.placeDistance,
                hasTarget, tx, ty, tz,
                SchematicPrinter.hasSupplyPos, SchematicPrinter.supplyX, SchematicPrinter.supplyY, SchematicPrinter.supplyZ,
                SchematicPrinter.supplyRadius, SchematicPrinter.restockState, SchematicPrinter.restockStatus.replace("\"", "\\\""),
                totalNeed, totalDone, layerNeed, layerDone, layerStatsJson.toString(),
                cells2d.toString(), include3d ? voxels3d.toString() : "[]"
            );
            p(ex, 200, json);
        } catch (Throwable t) {
            p(ex, 200, "{\"ok\":false,\"loaded\":false}");
        }
    }

    private static char ag(Block b) {
        if (b == Blocks.field_150350_a) return '0'; // Air
        if (b == Blocks.field_150458_ak || b == Blocks.field_150346_d || b == Blocks.field_150349_c) return '1'; // Farmland / Dirt
        if (b == Blocks.field_150469_bN || b instanceof BlockCrops || b == Blocks.field_150388_bm) return '2'; // Potato / Crop
        if (b == Blocks.field_150409_cd || b == Blocks.field_150426_aN) return '3'; // Sea Lantern / Glowstone
        if (b == Blocks.field_150355_j || b == Blocks.field_150358_i) return '4'; // Water
        if (b == Blocks.field_150348_b || b == Blocks.field_150347_e) return '5'; // Stone / Cobble
        return '6'; // Other solid block
    }

    private static char ah(WorldClient world, BlockPos rp, IBlockState schemState, Block schemBlock) {
        IBlockState mcState = world.func_180495_p(rp);
        Block mcBlock = mcState.func_177230_c();
        if (schemBlock == Blocks.field_150458_ak) {
            if (mcBlock == Blocks.field_150458_ak) return '2'; // Done (Farmland)
            if (mcBlock == Blocks.field_150346_d || mcBlock == Blocks.field_150349_c) return '3'; // Half (Dirt placed, needs Hoe)
            if (world.func_175623_d(rp) || mcBlock instanceof BlockLiquid) return '1'; // Missing
            return '4'; // Wrong block
        }
        if (schemBlock == Blocks.field_150469_bN || schemBlock instanceof BlockCrops) {
            if (mcBlock == schemBlock) return '2'; // Done
            if (world.func_175623_d(rp)) return '1'; // Missing
            return '4';
        }
        if (schemBlock == Blocks.field_150355_j || schemBlock == Blocks.field_150358_i) {
            if (mcBlock == Blocks.field_150355_j || mcBlock == Blocks.field_150358_i) {
                Integer lvl = (Integer) mcState.func_177229_b(BlockLiquid.field_176367_b);
                return (lvl != null && lvl.intValue() == 0) ? '2' : '3'; // 2=Still Water Source, 3=Flowing water
            }
            if (world.func_175623_d(rp)) return '1';
            return '4';
        }
        if (BlockStateHelper.areBlockStatesEqual(schemState, mcState) || mcBlock == schemBlock) {
            return '2';
        }
        if (world.func_175623_d(rp) || mcBlock instanceof BlockLiquid) {
            return '1';
        }
        return '4';
    }

    private static void ai(HttpExchange ex) throws IOException {
        Minecraft mc = Minecraft.func_71410_x();
        SchematicWorld sw = ClientProxy.schematic;
        if (sw == null || mc == null || mc.field_71439_g == null || mc.field_71441_e == null) {
            p(ex, 200, "{\"ok\":true,\"items\":[]}");
            return;
        }
        try {
            List<BlockList.WrappedItemStack> list = new BlockList().getList(mc.field_71439_g, sw, mc.field_71441_e);
            StringBuilder sb = new StringBuilder("{\"ok\":true,\"items\":[");
            boolean first = true;
            for (BlockList.WrappedItemStack wis : list) {
                if (!first) sb.append(",");
                first = false;
                String name = wis.getItemStackDisplayName().replace("\"", "\\\"");
                int missing = Math.max(0, wis.total - (wis.placed + wis.inventory));
                sb.append(String.format("{\"name\":\"%s\",\"total\":%d,\"placed\":%d,\"inventory\":%d,\"missing\":%d}",
                    name, wis.total, wis.placed, wis.inventory, missing));
            }
            sb.append("]}");
            p(ex, 200, sb.toString());
        } catch (Throwable t) {
            p(ex, 200, "{\"ok\":false,\"items\":[]}");
        }
    }

    private static void aj(HttpExchange ex) throws IOException {
        if (!o(ex)) return;
        final Map<String, String> q = k(ex.getRequestURI().getRawQuery());
        final String cmd = q.getOrDefault("cmd", "");
        final Minecraft mc = Minecraft.func_71410_x();

        mc.func_152344_a(new Runnable() {
            @Override
            public void run() {
                try {
                    SchematicWorld sw = ClientProxy.schematic;
                    if ("load".equals(cmd)) {
                        String file = q.getOrDefault("file", "");
                        if (!file.isEmpty()) {
                            boolean ok = proxy.loadSchematic(mc.field_71439_g, ConfigurationHandler.schematicDirectory, file);
                            if (ok && ClientProxy.schematic != null) {
                                currentBlueprintName = file;
                                if (mc.field_71439_g != null) {
                                    ClientProxy.setPlayerData(mc.field_71439_g, 1.0f);
                                    ClientProxy.moveSchematicToPlayer(ClientProxy.schematic);
                                }
                                ClientProxy.schematic.isRendering = !SchematicPrinter.webOnlyProjection;
                                RenderSchematic.INSTANCE.refresh();
                            }
                        }
                    } else if ("load_at".equals(cmd)) {
                        String file = q.getOrDefault("file", "");
                        if (!file.isEmpty()) {
                            boolean needLoad = (ClientProxy.schematic == null || !file.equals(currentBlueprintName));
                            boolean ok = !needLoad || proxy.loadSchematic(mc.field_71439_g, ConfigurationHandler.schematicDirectory, file);
                            if (ok && ClientProxy.schematic != null) {
                                currentBlueprintName = file;
                                if (q.containsKey("x")) ClientProxy.schematic.position.field_177962_a = Integer.parseInt(q.get("x"));
                                if (q.containsKey("y")) ClientProxy.schematic.position.field_177960_b = Integer.parseInt(q.get("y"));
                                if (q.containsKey("z")) ClientProxy.schematic.position.field_177961_c = Integer.parseInt(q.get("z"));
                                ClientProxy.schematic.isRendering = !SchematicPrinter.webOnlyProjection;
                                RenderSchematic.INSTANCE.refresh();
                            }
                        }
                    } else if ("set_coop".equals(cmd)) {
                        if (q.containsKey("role")) ClusterCoordinator.roleMode = MathHelper.func_76125_a(Integer.parseInt(q.get("role")), 0, 2);
                        if (q.containsKey("partition")) ClusterCoordinator.coopPartitionEnabled = Boolean.parseBoolean(q.get("partition"));
                        if (q.containsKey("sliceIdx")) ClusterCoordinator.manualPartitionIndex = Integer.parseInt(q.get("sliceIdx"));
                        if (q.containsKey("sliceTotal")) ClusterCoordinator.manualPartitionTotal = Integer.parseInt(q.get("sliceTotal"));
                    } else if ("unload".equals(cmd)) {
                        proxy.unloadSchematic();
                        currentBlueprintName = "";
                    } else if ("printer_toggle".equals(cmd)) {
                        SchematicPrinter.INSTANCE.togglePrinting();
                    } else if ("printer_on".equals(cmd)) {
                        if (sw != null) SchematicPrinter.INSTANCE.setPrinting(true);
                    } else if ("printer_off".equals(cmd)) {
                        SchematicPrinter.INSTANCE.setPrinting(false);
                    } else if ("render_toggle".equals(cmd)) {
                        if (sw != null) {
                            sw.isRendering = !sw.isRendering;
                            SchematicPrinter.webOnlyProjection = !sw.isRendering;
                            RenderSchematic.INSTANCE.refresh();
                        }
                    } else if ("web_only_toggle".equals(cmd)) {
                        SchematicPrinter.webOnlyProjection = !SchematicPrinter.webOnlyProjection;
                        if (sw != null) {
                            sw.isRendering = !SchematicPrinter.webOnlyProjection;
                            if (SchematicPrinter.webOnlyProjection) {
                                ClientProxy.isRenderingGuide = false;
                            }
                            RenderSchematic.INSTANCE.refresh();
                        }
                    } else if ("supply_here".equals(cmd)) {
                        if (mc.field_71439_g != null) {
                            int sx = (int) Math.floor(mc.field_71439_g.field_70165_t);
                            int sy = (int) Math.floor(mc.field_71439_g.field_70163_u);
                            int sz = (int) Math.floor(mc.field_71439_g.field_70161_v);
                            int r = Integer.parseInt(q.getOrDefault("r", String.valueOf(SchematicPrinter.supplyRadius)));
                            SchematicPrinter.setSupplyZone(sx, sy, sz, r);
                            SchematicPrinter.autoRestock = true;
                        }
                    } else if ("set_supply".equals(cmd)) {
                        int sx = Integer.parseInt(q.getOrDefault("x", String.valueOf(SchematicPrinter.supplyX)));
                        int sy = Integer.parseInt(q.getOrDefault("y", String.valueOf(SchematicPrinter.supplyY)));
                        int sz = Integer.parseInt(q.getOrDefault("z", String.valueOf(SchematicPrinter.supplyZ)));
                        int sr = Integer.parseInt(q.getOrDefault("r", String.valueOf(SchematicPrinter.supplyRadius)));
                        SchematicPrinter.setSupplyZone(sx, sy, sz, sr);
                    } else if ("restock_now".equals(cmd)) {
                        SchematicPrinter.INSTANCE.startManualRestock(mc.field_71439_g);
                    } else if ("restock_cancel".equals(cmd)) {
                        SchematicPrinter.INSTANCE.cancelRestock(mc.field_71439_g);
                    } else if ("clear_captcha".equals(cmd)) {
                        SchematicPrinter.clearCaptchaAlert();
                    } else if ("move_here".equals(cmd)) {
                        if (sw != null && mc.field_71439_g != null) {
                            ClientProxy.setPlayerData(mc.field_71439_g, 1.0f);
                            ClientProxy.moveSchematicToPlayer(sw);
                            RenderSchematic.INSTANCE.refresh();
                        }
                    } else if ("move".equals(cmd)) {
                        if (sw != null) {
                            int dx = Integer.parseInt(q.getOrDefault("dx", "0"));
                            int dy = Integer.parseInt(q.getOrDefault("dy", "0"));
                            int dz = Integer.parseInt(q.getOrDefault("dz", "0"));
                            sw.position.field_177962_a += dx;
                            sw.position.field_177960_b += dy;
                            sw.position.field_177961_c += dz;
                            RenderSchematic.INSTANCE.refresh();
                        }
                    } else if ("set_pos".equals(cmd)) {
                        if (sw != null) {
                            if (q.containsKey("x")) sw.position.field_177962_a = Integer.parseInt(q.get("x"));
                            if (q.containsKey("y")) sw.position.field_177960_b = Integer.parseInt(q.get("y"));
                            if (q.containsKey("z")) sw.position.field_177961_c = Integer.parseInt(q.get("z"));
                            RenderSchematic.INSTANCE.refresh();
                        }
                    } else if ("rotate".equals(cmd)) {
                        if (sw != null) {
                            String axis = q.getOrDefault("axis", "UP");
                            EnumFacing facing = EnumFacing.func_176739_a(axis);
                            if (facing == null) facing = EnumFacing.UP;
                            RotationHelper.INSTANCE.rotate(sw, facing, false);
                            SchematicPrinter.INSTANCE.refresh();
                        }
                    } else if ("flip".equals(cmd)) {
                        if (sw != null) {
                            String axis = q.getOrDefault("axis", "NORTH");
                            EnumFacing facing = EnumFacing.func_176739_a(axis);
                            if (facing == null) facing = EnumFacing.NORTH;
                            FlipHelper.INSTANCE.flip(sw, facing, false);
                            SchematicPrinter.INSTANCE.refresh();
                        }
                    } else if ("layer_mode".equals(cmd)) {
                        if (sw != null) {
                            sw.layerMode = SchematicWorld.LayerMode.next(sw.layerMode);
                            RenderSchematic.INSTANCE.refresh();
                        }
                    } else if ("layer_delta".equals(cmd)) {
                        if (sw != null) {
                            int d = Integer.parseInt(q.getOrDefault("d", "1"));
                            sw.renderingLayer = MathHelper.func_76125_a(sw.renderingLayer + d, 0, sw.func_72800_K() - 1);
                            RenderSchematic.INSTANCE.refresh();
                        }
                    } else if ("layer_set".equals(cmd)) {
                        if (sw != null && q.containsKey("y")) {
                            sw.renderingLayer = MathHelper.func_76125_a(Integer.parseInt(q.get("y")), 0, sw.func_72800_K() - 1);
                            RenderSchematic.INSTANCE.refresh();
                        }
                    } else if ("point_a_here".equals(cmd)) {
                        if (mc.field_71439_g != null) {
                            ClientProxy.setPlayerData(mc.field_71439_g, 1.0f);
                            ClientProxy.movePointToPlayer(ClientProxy.pointA);
                            ClientProxy.updatePoints();
                        }
                    } else if ("point_b_here".equals(cmd)) {
                        if (mc.field_71439_g != null) {
                            ClientProxy.setPlayerData(mc.field_71439_g, 1.0f);
                            ClientProxy.movePointToPlayer(ClientProxy.pointB);
                            ClientProxy.updatePoints();
                        }
                    } else if ("guide_toggle".equals(cmd)) {
                        ClientProxy.isRenderingGuide = !ClientProxy.isRenderingGuide;
                    } else if ("save_selection".equals(cmd)) {
                        if (mc.field_71439_g != null && mc.field_71441_e != null) {
                            String name = q.getOrDefault("name", "saved_" + System.currentTimeMillis() + ".schematic");
                            if (!name.endsWith(".schematic")) name += ".schematic";
                            proxy.saveSchematic(
                                mc.field_71439_g,
                                ConfigurationHandler.schematicDirectory,
                                name,
                                mc.field_71441_e,
                                "Alpha",
                                new BlockPos(ClientProxy.pointMin),
                                new BlockPos(ClientProxy.pointMax)
                            );
                        }
                    } else if ("config".equals(cmd)) {
                        // BUG-05 Fix: Accept both short aliases and full field names so all web UI buttons & scripts work!
                        String v;
                        if ((v = ak(q, "delay", "placeDelay")) != null) ConfigurationHandler.placeDelay = MathHelper.func_76125_a(Integer.parseInt(v), 0, 20);
                        if ((v = ak(q, "dist", "placeDistance")) != null) ConfigurationHandler.placeDistance = MathHelper.func_76125_a(Integer.parseInt(v), 1, 6);
                        if ((v = ak(q, "instantly", "placeInstantly")) != null) ConfigurationHandler.placeInstantly = Boolean.parseBoolean(v);
                        if ((v = ak(q, "timeout", "timeout")) != null) ConfigurationHandler.timeout = MathHelper.func_76125_a(Integer.parseInt(v), 1, 40);
                        if ((v = ak(q, "adjacent", "placeAdjacent")) != null) ConfigurationHandler.placeAdjacent = Boolean.parseBoolean(v);
                        if ((v = ak(q, "destroy", "destroyBlocks")) != null) ConfigurationHandler.destroyBlocks = Boolean.parseBoolean(v);
                        if ((v = ak(q, "silentRot", "silentRotation")) != null) SchematicPrinter.silentRotation = Boolean.parseBoolean(v);
                        if ((v = ak(q, "autoDir", "autoRotateDirectional")) != null) SchematicPrinter.autoRotateDirectional = Boolean.parseBoolean(v);
                        if ((v = ak(q, "hoe", "autoHoe")) != null) SchematicPrinter.autoHoe = Boolean.parseBoolean(v);
                        if ((v = ak(q, "plant", "autoPlant")) != null) SchematicPrinter.autoPlant = Boolean.parseBoolean(v);
                        if ((v = ak(q, "water", "autoWater")) != null) SchematicPrinter.autoWater = Boolean.parseBoolean(v);
                        if ((v = ak(q, "walk", "autoWalk")) != null) SchematicPrinter.autoWalk = Boolean.parseBoolean(v);
                        if ((v = ak(q, "bridge", "autoBridge")) != null) SchematicPrinter.autoBridge = Boolean.parseBoolean(v);
                        if ((v = ak(q, "restock", "autoRestock")) != null) SchematicPrinter.autoRestock = Boolean.parseBoolean(v);
                        if ((v = ak(q, "webOnly", "webOnlyProjection")) != null) {
                            SchematicPrinter.webOnlyProjection = Boolean.parseBoolean(v);
                            if (sw != null) {
                                sw.isRendering = !SchematicPrinter.webOnlyProjection;
                                RenderSchematic.INSTANCE.refresh();
                            }
                        }
                        if ((v = ak(q, "hotkeys", "inGameHotkeys")) != null) InputHandler.inGameHotkeysEnabled = Boolean.parseBoolean(v);
                        if ((v = ak(q, "gui", "allowInGameGui")) != null) InputHandler.allowInGameGui = Boolean.parseBoolean(v);
                    }
                } catch (Throwable t) {
                    SilentLogger.extErr("[Action] Error executing cmd=" + cmd, t);
                }
            }
        });
        // Also apply synchronous config/cancel updates immediately so the returned JSON reflects the new state right away (BUG-12, BUG-16)
        boolean recognized = al(cmd, q);
        if (!recognized) {
            p(ex, 200, "{\"ok\":false,\"cmd\":\"" + cmd.replace("\"", "\\\"") + "\",\"reason\":\"unknown command or config key\"}");
            return;
        }
        String resp = String.format(
            "{\"ok\":true,\"cmd\":\"%s\",\"printing\":%b,\"autoWalk\":%b,\"autoBridge\":%b,\"autoRestock\":%b,\"webOnlyProjection\":%b,\"restockState\":%d,\"restockStatus\":\"%s\"}",
            cmd.replace("\"", "\\\""),
            SchematicPrinter.INSTANCE.isPrinting(),
            SchematicPrinter.autoWalk,
            SchematicPrinter.autoBridge,
            SchematicPrinter.autoRestock,
            SchematicPrinter.webOnlyProjection,
            SchematicPrinter.restockState,
            SchematicPrinter.restockStatus.replace("\"", "\\\"")
        );
        p(ex, 200, resp);
    }

    private static String ak(Map<String, String> q, String shortKey, String fullKey) {
        if (q.containsKey(shortKey)) return q.get(shortKey);
        if (q.containsKey(fullKey)) return q.get(fullKey);
        return null;
    }

    private static boolean al(String cmd, Map<String, String> q) {
        if ("config".equals(cmd)) {
            int appliedCount = 0;
            String v;
            if ((v = ak(q, "delay", "placeDelay")) != null) { ConfigurationHandler.placeDelay = MathHelper.func_76125_a(Integer.parseInt(v), 0, 20); appliedCount++; }
            if ((v = ak(q, "dist", "placeDistance")) != null) { ConfigurationHandler.placeDistance = MathHelper.func_76125_a(Integer.parseInt(v), 1, 6); appliedCount++; }
            if ((v = ak(q, "instantly", "placeInstantly")) != null) { ConfigurationHandler.placeInstantly = Boolean.parseBoolean(v); appliedCount++; }
            if ((v = ak(q, "timeout", "timeout")) != null) { ConfigurationHandler.timeout = MathHelper.func_76125_a(Integer.parseInt(v), 1, 40); appliedCount++; }
            if ((v = ak(q, "adjacent", "placeAdjacent")) != null) { ConfigurationHandler.placeAdjacent = Boolean.parseBoolean(v); appliedCount++; }
            if ((v = ak(q, "destroy", "destroyBlocks")) != null) { ConfigurationHandler.destroyBlocks = Boolean.parseBoolean(v); appliedCount++; }
            if ((v = ak(q, "silentRot", "silentRotation")) != null) { SchematicPrinter.silentRotation = Boolean.parseBoolean(v); appliedCount++; }
            if ((v = ak(q, "autoDir", "autoRotateDirectional")) != null) { SchematicPrinter.autoRotateDirectional = Boolean.parseBoolean(v); appliedCount++; }
            if ((v = ak(q, "hoe", "autoHoe")) != null) { SchematicPrinter.autoHoe = Boolean.parseBoolean(v); appliedCount++; }
            if ((v = ak(q, "plant", "autoPlant")) != null) { SchematicPrinter.autoPlant = Boolean.parseBoolean(v); appliedCount++; }
            if ((v = ak(q, "water", "autoWater")) != null) { SchematicPrinter.autoWater = Boolean.parseBoolean(v); appliedCount++; }
            if ((v = ak(q, "walk", "autoWalk")) != null) { SchematicPrinter.autoWalk = Boolean.parseBoolean(v); appliedCount++; }
            if ((v = ak(q, "bridge", "autoBridge")) != null) { SchematicPrinter.autoBridge = Boolean.parseBoolean(v); appliedCount++; }
            if ((v = ak(q, "restock", "autoRestock")) != null) { SchematicPrinter.autoRestock = Boolean.parseBoolean(v); appliedCount++; }
            if ((v = ak(q, "webOnly", "webOnlyProjection")) != null) { SchematicPrinter.webOnlyProjection = Boolean.parseBoolean(v); appliedCount++; }
            if ((v = ak(q, "hotkeys", "inGameHotkeys")) != null) { InputHandler.inGameHotkeysEnabled = Boolean.parseBoolean(v); appliedCount++; }
            if ((v = ak(q, "gui", "allowInGameGui")) != null) { InputHandler.allowInGameGui = Boolean.parseBoolean(v); appliedCount++; }
            return appliedCount > 0;
        }
        if ("restock_cancel".equals(cmd)) {
            SchematicPrinter.restockState = SchematicPrinter.RESTOCK_IDLE;
            SchematicPrinter.restockStatus = "已取消补货 (手动中止)";
            return true;
        }
        if ("clear_captcha".equals(cmd)) {
            SchematicPrinter.clearCaptchaAlert();
            return true;
        }
        if ("set_coop".equals(cmd)) {
            if (q.containsKey("role")) ClusterCoordinator.roleMode = MathHelper.func_76125_a(Integer.parseInt(q.get("role")), 0, 2);
            if (q.containsKey("partition")) ClusterCoordinator.coopPartitionEnabled = Boolean.parseBoolean(q.get("partition"));
            if (q.containsKey("sliceIdx")) ClusterCoordinator.manualPartitionIndex = Integer.parseInt(q.get("sliceIdx"));
            if (q.containsKey("sliceTotal")) ClusterCoordinator.manualPartitionTotal = Integer.parseInt(q.get("sliceTotal"));
            return true;
        }
        return "load".equals(cmd) || "load_at".equals(cmd) || "unload".equals(cmd) || "printer_toggle".equals(cmd)
            || "printer_on".equals(cmd) || "printer_off".equals(cmd) || "render_toggle".equals(cmd)
            || "web_only_toggle".equals(cmd) || "supply_here".equals(cmd) || "set_supply".equals(cmd)
            || "restock_now".equals(cmd) || "move_here".equals(cmd) || "move".equals(cmd)
            || "set_pos".equals(cmd) || "rotate".equals(cmd) || "flip".equals(cmd)
            || "layer_mode".equals(cmd) || "layer_delta".equals(cmd) || "layer_set".equals(cmd)
            || "point_a_here".equals(cmd) || "point_b_here".equals(cmd) || "guide_toggle".equals(cmd)
            || "save_selection".equals(cmd);
    }

    private static void am(HttpExchange ex) throws IOException {
        if (!o(ex)) return;
        Map<String, String> q = k(ex.getRequestURI().getRawQuery());
        String name = q.getOrDefault("name", "uploaded.schematic").replaceAll("[^a-zA-Z0-9._\\-\\u4e00-\\u9fa5]", "_");
        File out = new File(ConfigurationHandler.schematicDirectory, name);
        out.getParentFile().mkdirs();
        try (InputStream is = ex.getRequestBody();
             FileOutputStream fos = new FileOutputStream(out)) {
            byte[] buf = new byte[8192];
            int r;
            while ((r = is.read(buf)) != -1) fos.write(buf, 0, r);
        }
        p(ex, 200, "{\"ok\":true,\"saved\":\"" + name + "\"}");
    }

    private static void an(HttpExchange ex) throws IOException {
        String html = "<!doctype html><html><head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'>" +
            "<title>MC 1.12.2 全息投影与多号集群建造指挥中心 v3.0</title>" +
            "<style>" +
            ":root{--bg:#070b14;--panel:#0f172a;--card:#1e293b;--border:#334155;--accent:#38bdf8;--green:#22c55e;--amber:#f59e0b;--red:#ef4444;--purp:#a855f7;--txt:#f1f5f9;--muted:#94a3b8}" +
            "*{box-sizing:border-box}body{background:var(--bg);color:var(--txt);font-family:'Segoe UI',system-ui,-apple-system,sans-serif;margin:0;padding:0;font-size:13.5px}" +
            ".topbar{background:linear-gradient(90deg,#090f1d,#131e36);border-bottom:1px solid var(--border);padding:10px 18px;display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:10px;position:sticky;top:0;z-index:50;box-shadow:0 4px 20px rgba(0,0,0,.45)}" +
            ".brand{display:flex;align-items:center;gap:10px;font-size:16px;font-weight:800;color:#fff;letter-spacing:.3px}" +
            ".brand .pill{background:#0284c7;color:#fff;padding:3px 10px;border-radius:99px;font-size:12px;font-weight:700}" +
            ".hud-grid{display:grid;grid-template-columns:repeat(4,1fr);gap:10px;padding:12px 18px;max-width:1620px;margin:0 auto}" +
            "@media(max-width:1100px){.hud-grid{grid-template-columns:repeat(2,1fr)}}" +
            ".kpi{background:linear-gradient(145deg,#131c31,#0f172a);border:1px solid var(--border);border-radius:10px;padding:10px 14px;display:flex;flex-direction:column;justify-content:space-between}" +
            ".kpi-label{color:var(--muted);font-size:11.5px;text-transform:uppercase;letter-spacing:.5px;font-weight:700;margin-bottom:4px;display:flex;justify-content:space-between;align-items:center}" +
            ".kpi-val{font-size:15px;font-weight:800;color:#fff;line-height:1.35;word-break:break-all}" +
            ".kpi-sub{font-size:12px;color:var(--accent);margin-top:4px}" +
            ".main-grid{display:grid;grid-template-columns:56% 44%;gap:14px;padding:0 18px 20px;max-width:1620px;margin:0 auto;align-items:start}" +
            "@media(max-width:1220px){.main-grid{grid-template-columns:1fr}}" +
            ".panel{background:var(--panel);border:1px solid var(--border);border-radius:12px;overflow:hidden;box-shadow:0 8px 24px rgba(0,0,0,.35)}" +
            ".panel-hdr{background:#152038;border-bottom:1px solid var(--border);padding:10px 14px;display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:8px;font-weight:700}" +
            ".panel-body{padding:12px 14px}" +
            "button{background:#2563eb;color:#fff;border:1px solid rgba(255,255,255,.08);border-radius:7px;padding:6px 11px;margin:2px;cursor:pointer;font-weight:600;font-size:12.5px;transition:all .15s}" +
            "button:hover{filter:brightness(1.14);transform:translateY(-1px)}button.on{background:#16a34a}button.warn{background:#dc2626}button.sec{background:#334155}button.purp{background:#7c3aed}button.lg{padding:8px 14px;font-size:13.5px}" +
            "input[type=number],input[type=text],select{background:#090d16;color:#f8fafc;border:1px solid #475569;border-radius:6px;padding:5px 8px;font-size:12.5px}" +
            "input[type=number]{width:64px}" +
            ".tabs{display:flex;background:#0b1120;border-bottom:1px solid var(--border);overflow-x:auto}" +
            ".tab-btn{flex:1;background:transparent;border:none;border-bottom:3px solid transparent;border-radius:0;padding:11px 10px;color:var(--muted);font-weight:700;font-size:13px;cursor:pointer;margin:0;white-space:nowrap}" +
            ".tab-btn:hover{color:#fff;background:rgba(56,189,248,.06);transform:none}" +
            ".tab-btn.active{color:var(--accent);border-bottom-color:var(--accent);background:rgba(56,189,248,.1)}" +
            ".tab-pane{display:none;padding:14px}.tab-pane.active{display:block}" +
            ".section-box{background:var(--card);border:1px solid var(--border);border-radius:9px;padding:11px 13px;margin-bottom:11px}" +
            ".section-title{font-weight:700;color:#38bdf8;margin-bottom:8px;font-size:13px;display:flex;align-items:center;justify-content:space-between}" +
            ".pbar{background:#070b14;border:1px solid var(--border);border-radius:99px;height:12px;width:100%;overflow:hidden;margin:5px 0}" +
            ".pfill{background:linear-gradient(90deg,#16a34a,#38bdf8);height:100%;width:0%;transition:width .25s}" +
            ".viewport-split{display:grid;grid-template-columns:1fr 215px;gap:10px;align-items:start}" +
            "@media(max-width:860px){.viewport-split{grid-template-columns:1fr}}" +
            "canvas{background:#050811;border:1px solid #475569;border-radius:9px;cursor:crosshair;width:100%;height:auto;display:block}" +
            ".ladder{background:#0b1120;border:1px solid var(--border);border-radius:9px;padding:8px;max-height:530px;overflow-y:auto}" +
            ".ladder-item{padding:5px 7px;border-radius:6px;margin-bottom:4px;cursor:pointer;border:1px solid transparent;font-size:11.5px;transition:all .12s}" +
            ".ladder-item:hover{background:#1e293b}.ladder-item.cur{border-color:#facc15;background:rgba(250,204,21,.12)}" +
            ".lbar{height:5px;background:#1e293b;border-radius:99px;overflow:hidden;margin-top:3px}.lfill{height:100%;background:#22c55e}" +
            "table{width:100%;border-collapse:collapse;font-size:12.5px}th,td{border-bottom:1px solid #334155;padding:6px 7px;text-align:left}" +
            "th{color:var(--muted);font-weight:700;background:rgba(15,23,42,.6)}" +
            "code{background:#070b14;padding:2px 6px;border-radius:4px;color:#38bdf8;font-family:Consolas,monospace}" +
            ".badge{padding:2px 8px;border-radius:99px;font-size:11.5px;font-weight:700;display:inline-block}" +
            ".sw-grid{display:grid;grid-template-columns:repeat(2,1fr);gap:6px;margin-top:8px}" +
            ".sw-grid button{text-align:left;padding:7px 10px;margin:0;display:flex;justify-content:space-between;align-items:center}" +
            ".dot{display:inline-block;width:10px;height:10px;border-radius:2px;vertical-align:middle;margin-right:5px}" +
            "pre.logbox{background:#050811;color:#a7f3d0;border:1px solid #334155;border-radius:8px;padding:10px;font-family:Consolas,monospace;font-size:11.5px;max-height:240px;overflow-y:auto;white-space:pre-wrap;margin:6px 0 0}" +
            "</style></head><body>" +

            // 1. TOP COMMAND BAR
            "<div class='topbar'>" +
            "<div class='brand'>🐳 全息投影 & 自动农场集群总控台 <span class='pill' id='topBotBadge'>连接中...</span> <span id='topLanIp' style='font-size:12px;color:#94a3b8;font-weight:400'></span></div>" +
            "<div>" +
            "<button id='btnTopPrint' class='on lg' onclick=\"act('printer_toggle')\">⚡ 启动自动建造</button>" +
            "<button id='btnWebOnly' class='purp lg' onclick=\"act('web_only_toggle')\">🌐 仅网页显示投影</button>" +
            "<button class='sec lg' onclick=\"act('restock_now')\">🏃 立即回补充区补货</button>" +
            "</div></div>" +

            // Emergency Captcha Banner
            "<div id='captchaBanner' style='display:none;background:#7f1d1d;border:2px solid #ef4444;border-radius:10px;padding:12px 18px;margin:12px 18px 0;color:#fef2f2;font-weight:700'>" +
            "🚨 <span id='captchaTxt'>检测到服务器【箱子式人机验证】！已0ms自动紧急熔断停止一切操作！请切回游戏手动拿1件物品放进箱子！</span> " +
            "<button class='on' style='margin-left:10px' onclick=\"act('clear_captcha')\">✅ 已手动完成验证，解除熔断</button></div>" +

            // 2. TOP 4 KPI CARDS
            "<div class='hud-grid'>" +
            "<div class='kpi'><div class='kpi-label'><span>🧠 导航与打印机大脑</span><span id='kpiPrintBadge' class='badge' style='background:#dc2626'>已停止</span></div>" +
            "<div class='kpi-val' id='kpiNavStatus' style='color:#fde047'>等待启动...</div>" +
            "<div class='kpi-sub' id='kpiWatchdog'>看门狗: 正常 (0t)</div></div>" +

            "<div class='kpi'><div class='kpi-label'><span>📍 空间坐标 & 锁定目标</span><span id='kpiFloorDiff' class='badge' style='background:#334155'>同层</span></div>" +
            "<div class='kpi-val' id='kpiPlayerPos'>玩家: (-, -, -)</div>" +
            "<div class='kpi-sub' id='kpiTargetPos'>当前目标: 无 | 蓝图基准: (-, -, -)</div></div>" +

            "<div class='kpi'><div class='kpi-label'><span>📈 总体 & 当前层建造进度</span><span id='kpiPctTxt' style='color:#4ade80;font-size:13px'>0.0%</span></div>" +
            "<div class='kpi-val' id='kpiDoneTxt'>0 / 0 块</div>" +
            "<div class='pbar'><div class='pfill' id='progBar'></div></div>" +
            "<div class='kpi-sub' id='kpiLayerPctTxt'>当前查看层 Y=0: 0 / 0 (0%)</div></div>" +

            "<div class='kpi'><div class='kpi-label'><span>📦 补充区 & 共享箱子库</span><span id='kpiChestCount' class='badge' style='background:#7c3aed'>0 箱已索引</span></div>" +
            "<div class='kpi-val' id='kpiRestockStatus' style='font-size:13.5px;color:#38bdf8'>待命</div>" +
            "<div class='kpi-sub' id='kpiSupplyCoord'>补充区中心: 未设置</div></div>" +
            "</div>" +

            // 3. MAIN SPLIT WORKSPACE (LEFT: HOLOGRAM & FLOOR LADDER | RIGHT: 4 CONTROL TABS)
            "<div class='main-grid'>" +

            // LEFT PANEL: Hologram Viewport + Floor Completion Ladder
            "<div class='panel'>" +
            "<div class='panel-hdr'>" +
            "<div>🖥️ 实时全息投影视口 <span id='bpTitleTag' style='color:#38bdf8;font-size:12.5px;margin-left:6px'></span></div>" +
            "<div>" +
            "<button id='btnView2d' class='on' onclick='setProjMode(\"2d\")'>🗺️ 2D 分层网格</button>" +
            "<button id='btnView3d' class='sec' onclick='setProjMode(\"3d\")'>🧊 3D 立体全息</button>" +
            "<button class='sec' onclick='stepViewY(-1)'>▼ 下一层(-Y)</button>" +
            "<input type='number' id='webViewY' value='0' min='0' max='255' style='width:52px' onchange='onManualViewY()'>" +
            "<button class='sec' onclick='stepViewY(1)'>▲ 上一层(+Y)</button>" +
            "<label style='font-size:12px;margin:0 6px;cursor:pointer'><input type='checkbox' id='chkFollow' checked> 跟随当前层</label>" +
            "<button class='sec' onclick='zoomCanvas(1.22)' title='放大'>🔍+</button>" +
            "<button class='sec' onclick='zoomCanvas(0.82)' title='缩小'>🔍-</button>" +
            "<button class='sec' onclick='resetView()'>重置</button>" +
            "</div></div>" +
            "<div class='panel-body'>" +
            "<div class='viewport-split'>" +
            "<div><canvas id='projCanvas' width='680' height='530'></canvas></div>" +
            "<div class='ladder'>" +
            "<div style='font-weight:700;color:#38bdf8;font-size:12px;margin-bottom:6px;border-bottom:1px solid #334155;padding-bottom:4px'>🏢 五大层农场阶梯 (满96%晋升)</div>" +
            "<div id='layerLadderList'>加载蓝图后显示五大层进度...</div>" +
            "</div></div>" +
            "<div style='display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;margin-top:10px;background:#0b1120;border:1px solid var(--border);border-radius:8px;padding:8px 12px'>" +
            "<div id='hoverInfo' style='color:#38bdf8;font-size:12.5px'>💡 鼠标移至画布格子可查看世界坐标与方块状态；点击右侧【各层完工阶梯】可快速切层。</div>" +
            "<div style='font-size:11.5px;color:#94a3b8'>" +
            "<span class='dot' style='background:#fbbf24;border-radius:50%'></span>自身 " +
            "<span class='dot' style='background:#38bdf8;border-radius:50%'></span>队友 " +
            "<span class='dot' style='border:2px solid #facc15'></span>目标 " +
            "<span class='dot' style='background:#a855f7'></span>补充区 " +
            "<span class='dot' style='background:#16a34a'></span>已建成 " +
            "<span class='dot' style='background:#b45309'></span>待耕泥土 " +
            "<span class='dot' style='background:#2563eb'></span>水源 " +
            "<span class='dot' style='background:#ef4444'></span>错块" +
            "</div></div></div></div>" +

            // RIGHT PANEL: 4 Clean Control Tabs
            "<div class='panel'>" +
            "<div class='tabs'>" +
            "<button class='tab-btn active' onclick='switchTab(0)' id='tbtn0'>🤖 多号集群协同</button>" +
            "<button class='tab-btn' onclick='switchTab(1)' id='tbtn1'>📐 蓝图与定位</button>" +
            "<button class='tab-btn' onclick='switchTab(2)' id='tbtn2'>⚙️ 打印机与补充区</button>" +
            "<button class='tab-btn' onclick='switchTab(3)' id='tbtn3'>📋 材料与实时日志</button>" +
            "</div>" +

            // TAB 0: Multi-Bot Cluster Command Center
            "<div class='tab-pane active' id='tpane0'>" +
            "<div class='section-box'>" +
            "<div class='section-title'><span>🚀 同机多号一键群控 (18766~18785)</span><span id='clusterSummary' style='font-size:11.5px;color:#94a3b8'>扫描中...</span></div>" +
            "<button class='purp' onclick='syncCoopAll(true)'>🚀 同步当前【蓝图+坐标+补充区】给所有号并全员合建</button>" +
            "<button class='on' onclick='syncCoopAll(false)'>🤝 仅同步投影与补充区</button><br>" +
            "<button class='on' onclick=\"clusterAct('all','cmd=printer_on')\">▶️ 全员开始建造</button>" +
            "<button class='warn' onclick=\"clusterAct('all','cmd=printer_off')\">⏸️ 全员暂停建造</button>" +
            "<button class='sec' onclick=\"clusterAct('all','cmd=restock_now')\">📦 全员去补充区补货</button>" +
            "<button class='sec' onclick=\"clusterAct('all','cmd=clear_captcha')\">✅ 全员解除验证熔断</button>" +
            "</div>" +
            "<div class='section-box'>" +
            "<div class='section-title'><span>👥 在线账号状态 & 独立/合建分配表</span></div>" +
            "<div id='clusterTableWrap' style='overflow-x:auto'>正在加载在线节点...</div>" +
            "<div style='font-size:11.5px;color:#94a3b8;margin-top:8px;line-height:1.5'>" +
            "• <b>多号合建同一投影</b>：蓝图与坐标相同的号自动按扇区分片并共享20箱物资记忆，自区建完自动跨区支援。<br>" +
            "• <b>多号分别建多个投影</b>：在表中给不同号选不同蓝图和 (X,Y,Z) 点击「定位加载」即可各自独立施工。</div>" +
            "</div></div>" +

            // TAB 1: Blueprint Library, Upload, Position & Selection Export
            "<div class='tab-pane' id='tpane1'>" +
            "<div class='section-box'>" +
            "<div class='section-title'><span>📂 蓝图库一键加载 & 跨机上传</span><button class='warn' onclick=\"act('unload')\">卸载当前蓝图</button></div>" +
            "<div style='margin-bottom:8px'><input type='file' id='uf' accept='.schematic,.litematic,.nbt'><button class='on' onclick='uploadFile()'>⬆️ 上传到蓝图库</button></div>" +
            "<div id='fl'>正在读取蓝图列表...</div>" +
            "</div>" +
            "<div class='section-box'>" +
            "<div class='section-title'><span>🧭 投影世界坐标定位 & 旋转翻转</span><button class='on' onclick=\"act('move_here')\">📍 移到玩家当前脚下</button></div>" +
            "<div style='margin-bottom:8px'>" +
            "X:<input type='number' id='px'> Y:<input type='number' id='py'> Z:<input type='number' id='pz'> " +
            "<button onclick=\"act('set_pos&x='+document.getElementById('px').value+'&y='+document.getElementById('py').value+'&z='+document.getElementById('pz').value)\">设定坐标</button></div>" +
            "<div style='margin-bottom:8px'>" +
            "<button class='sec' onclick=\"act('move&dx=-1&dy=0&dz=0')\">X-1</button><button class='sec' onclick=\"act('move&dx=1&dy=0&dz=0')\">X+1</button>" +
            "<button class='sec' onclick=\"act('move&dx=0&dy=-1&dz=0')\">Y-1</button><button class='sec' onclick=\"act('move&dx=0&dy=1&dz=0')\">Y+1</button>" +
            "<button class='sec' onclick=\"act('move&dx=0&dy=0&dz=-1')\">Z-1</button><button class='sec' onclick=\"act('move&dx=0&dy=0&dz=1')\">Z+1</button>" +
            "<button onclick=\"act('rotate&axis=UP')\">🔄 旋转90°</button>" +
            "<button class='sec' onclick=\"act('flip&axis=NORTH')\">南北翻转</button>" +
            "<button class='sec' onclick=\"act('flip&axis=EAST')\">东西翻转</button></div>" +
            "<div><b>分层建造模式：</b><button onclick=\"act('layer_mode')\">切换 (全部层 / 单层 / 当前层及以下)</button> " +
            "层Y:<input type='number' id='ly' value='0' style='width:52px'><button class='sec' onclick=\"act('layer_set&y='+document.getElementById('ly').value)\">跳转层</button></div>" +
            "</div>" +
            "<div class='section-box'>" +
            "<div class='section-title'><span>✂️ 远程选区保存为蓝图</span></div>" +
            "<button class='sec' onclick=\"act('point_a_here')\">设当前位置为红点A</button>" +
            "<button class='sec' onclick=\"act('point_b_here')\">设当前位置为蓝点B</button>" +
            "<button class='sec' onclick=\"act('guide_toggle')\">显示/隐藏选区框</button><br>" +
            "<div style='margin-top:6px'>文件名:<input type='text' id='sname' value='my_build.schematic' style='width:155px'> " +
            "<button onclick=\"act('save_selection&name='+encodeURIComponent(document.getElementById('sname').value))\">💾 保存选区</button></div>" +
            "<div id='pts' style='margin-top:5px;font-size:12px;color:#94a3b8'></div>" +
            "</div></div>" +

            // TAB 2: Printer Parameters & Supply Zone
            "<div class='tab-pane' id='tpane2'>" +
            "<div class='section-box'>" +
            "<div class='section-title'><span>📦 补充区 (Supply Zone) 自动补货配置</span></div>" +
            "<button class='on' onclick=\"act('supply_here')\">📍 设当前脚下为补充区中心</button>" +
            "<button class='on' id='btnRestockToggle' onclick=\"toggleCfg('autoRestock')\">🔄 缺材料自动补货: 开启</button>" +
            "<button class='warn' onclick=\"act('restock_cancel')\">⏹️ 中止当前补货返回建造</button>" +
            "<div style='margin-top:8px'>中心 X:<input type='number' id='supX' value='0'> Y:<input type='number' id='supY' value='64'> Z:<input type='number' id='supZ' value='0'> " +
            "半径:<input type='number' id='supR' value='6' min='2' max='16' style='width:48px'> " +
            "<button class='sec' onclick=\"act('set_supply&x='+document.getElementById('supX').value+'&y='+document.getElementById('supY').value+'&z='+document.getElementById('supZ').value+'&r='+document.getElementById('supR').value)\">保存补充区</button></div>" +
            "</div>" +
            "<div class='section-box'>" +
            "<div class='section-title'><span>⚡ 拟人打印机参数与功能开关</span></div>" +
            "<div>放置间隔(tick):<input type='number' id='cfgDelay' min='0' max='20' value='2' style='width:50px'> " +
            "手长半径(1~5格):<input type='number' id='cfgDist' min='1' max='5' value='4' style='width:50px'> " +
            "<button onclick=\"act('config&delay='+document.getElementById('cfgDelay').value+'&dist='+document.getElementById('cfgDist').value)\">应用参数</button></div>" +
            "<div class='sw-grid'>" +
            "<button id='btnWalk' onclick=\"toggleCfg('autoWalk')\">自动寻路上下楼</button>" +
            "<button id='btnWater' onclick=\"toggleCfg('autoWater')\">隔格无限水+空桶取水</button>" +
            "<button id='btnHoe' onclick=\"toggleCfg('autoHoe')\">先补水后切锄头耕地</button>" +
            "<button id='btnPlant' onclick=\"toggleCfg('autoPlant')\">耕完立即切土豆播种</button>" +
            "<button id='btnRot' onclick=\"toggleCfg('silentRot')\">静默服务端转头</button>" +
            "<button id='btnDir' onclick=\"toggleCfg('autoDir')\">方向方块自动朝向</button>" +
            "<button id='btnBridge' onclick=\"toggleCfg('autoBridge')\">斜对角真实物理搭桥</button>" +
            "<button id='btnInst' onclick=\"toggleCfg('instantly')\">单帧多块秒铺模式</button>" +
            "<button id='btnHk' onclick=\"toggleCfg('hotkeys')\">客户端小键盘快捷键</button>" +
            "<button id='btnGui' onclick=\"toggleCfg('gui')\">允许游戏内打开GUI</button>" +
            "</div></div></div>" +

            // TAB 3: Materials List & Embedded Live Logs
            "<div class='tab-pane' id='tpane3'>" +
            "<div class='section-box'>" +
            "<div class='section-title'><span>📊 蓝图实时材料统计表</span><button class='sec' onclick='loadMats()'>🔄 刷新材料表</button></div>" +
            "<div id='mats' style='max-height:220px;overflow-y:auto'>点击右上角「刷新材料表」计算蓝图所需方块与背包差额</div>" +
            "</div>" +
            "<div class='section-box'>" +
            "<div class='section-title'><span>📜 实时后台运行日志 (/logs 寻路/上下楼/补货诊断)</span><button class='sec' onclick='loadLogs()'>🔄 立即刷新日志</button></div>" +
            "<pre class='logbox' id='logView'>正在读取实时日志...</pre>" +
            "</div></div>" +

            "</div></div>" +

            // JAVASCRIPT CONTROLLER
            "<script>let cur={},proj={},cluster={nodes:[]},projMode='2d',viewY=0,zoom=1.0,panX=0,panY=0,rotYaw=0.65,rotPitch=0.55,dragging=false,lastMX=0,lastMY=0,activeTab=0;" +
            "const TOK=new URLSearchParams(location.search).get('token')||'';" +
            "function withTok(u){return TOK?u+(u.indexOf('?')>=0?'&':'?')+'token='+encodeURIComponent(TOK):u;}" +
            "const cv=document.getElementById('projCanvas'),ctx=cv.getContext('2d');" +
            "function switchTab(idx){activeTab=idx;for(let i=0;i<4;i++){document.getElementById('tbtn'+i).className='tab-btn'+(i===idx?' active':'');document.getElementById('tpane'+i).className='tab-pane'+(i===idx?' active':'');}if(idx===3){loadMats();loadLogs();}}" +
            "async function act(c){await fetch(withTok('/action?cmd='+c));setTimeout(()=>{refresh();refreshProj();refreshCluster();},80)}" +
            "async function clusterAct(target,actQuery){await fetch(withTok('/cluster_action?target='+encodeURIComponent(target)+'&act='+encodeURIComponent(actQuery)));setTimeout(()=>{refresh();refreshProj();refreshCluster();},120)}" +
            "async function syncCoopAll(startNow){let r=await fetch(withTok('/cluster_action?cmd=sync_coop_all&start='+(startNow?'1':'0')));let d=await r.json();if(!d.ok)alert(d.reason||'同步失败');setTimeout(()=>{refresh();refreshProj();refreshCluster();},180)}" +
            "function assignBotBp(port){let bp=document.getElementById('cbp_'+port).value,x=document.getElementById('cx_'+port).value,y=document.getElementById('cy_'+port).value,z=document.getElementById('cz_'+port).value;" +
            "clusterAct(String(port),'cmd=load_at&file='+encodeURIComponent(bp)+'&x='+x+'&y='+y+'&z='+z);}" +
            "function setBotRole(port,role){clusterAct(String(port),'cmd=set_coop&role='+role);}" +
            "async function loadLogs(){try{let r=await fetch('/logs');let t=await r.text();let lines=t.trim().split('\\n').slice(-45);let el=document.getElementById('logView');el.textContent=lines.join('\\n')||'暂无日志';el.scrollTop=el.scrollHeight;}catch(e){}}" +
            "async function refreshCluster(){try{let r=await fetch('/cluster');let d=await r.json();if(!d.ok)return;cluster=d;" +
            "document.getElementById('clusterSummary').innerHTML=`在线: <b>${d.totalBots}</b> 号 | 主控: <code>:${d.selfPort}</code> | 共享箱库: <b>${d.sharedChests}</b> 箱`;" +
            "if(document.activeElement&&document.activeElement.id&&document.activeElement.id.startsWith('c'))return;" +
            "let files=(cur.files&&cur.files.length)?cur.files:['tudou1.schematic'];" +
            "let h='<table><tr><th>账号</th><th>位置</th><th>蓝图与坐标 (X,Y,Z)</th><th>协同/分工</th><th>状态</th><th>操作</th></tr>';" +
            "for(let n of (d.nodes||[])){let opts='';for(let f of files){opts+=`<option value=\"${f}\" ${f===n.blueprint?'selected':''}>${f}</option>`;}" +
            "let sameAsMe=(n.loaded&&cur.loaded&&n.blueprint===cur.name&&n.x===cur.x&&n.y===cur.y&&n.z===cur.z);" +
            "let modeBadge=n.loaded?(sameAsMe&&n.squadTotal>1?`<span class='badge' style='background:#0284c7'>扇区 ${n.squadIndex}/${n.squadTotal}</span>`:`<span class='badge' style='background:#475569'>独立</span>`):`<span class='badge' style='background:#334155'>未加载</span>`;" +
            "let roleSel=`<select id='crole_${n.port}' style='padding:2px 4px;width:96px' onchange='setBotRole(${n.port},this.value)'>" +
            "<option value='0' ${n.roleMode===0?'selected':''}>全能</option><option value='1' ${n.roleMode===1?'selected':''}>基建+水</option><option value='2' ${n.roleMode===2?'selected':''}>耕地+种</option></select>`;" +
            "let stTxt=n.captchaAlert?`<span style='color:#ef4444;font-weight:700'>🚨验证!</span>`:`<span class='badge' style='background:${n.printing?'#16a34a':'#dc2626'}'>${n.printing?'建造中':'暂停'}</span>`;" +
            "h+=`<tr style='background:${n.isSelf?'rgba(56,189,248,0.09)':'transparent'}'>" +
            "<td><b>:${n.port}</b><br><span style='color:#fde047;font-size:11.5px'>${n.playerName}</span></td>" +
            "<td style='font-size:11.5px'>${n.inWorld?Math.floor(n.px)+','+Math.floor(n.py)+','+Math.floor(n.pz):'离线'}</td>" +
            "<td><select id='cbp_${n.port}' style='width:110px;margin-bottom:3px'>${opts}</select><br>" +
            "<input type='number' id='cx_${n.port}' value='${n.x}' style='width:46px'> <input type='number' id='cy_${n.port}' value='${n.y}' style='width:38px'> <input type='number' id='cz_${n.port}' value='${n.z}' style='width:46px'> " +
            "<button class='sec' style='padding:3px 6px' onclick='assignBotBp(${n.port})'>定位</button></td>" +
            "<td>${modeBadge}<br>${roleSel}</td>" +
            "<td>${stTxt}</td>" +
            "<td><button class='${n.printing?'warn':'on'}' style='padding:4px 7px' onclick=\"clusterAct('${n.port}','cmd=${n.printing?'printer_off':'printer_on'}')\">${n.printing?'停':'开'}</button>" +
            "<button class='sec' style='padding:4px 6px' onclick=\"clusterAct('${n.port}','cmd=restock_now')\">补</button></td></tr>`;}" +
            "document.getElementById('clusterTableWrap').innerHTML=h+'</table>';}catch(e){}}" +
            "function toggleCfg(k){let map={silentRot:'silentRotation',autoDir:'autoRotateDirectional',autoHoe:'autoHoe',autoPlant:'autoPlant',autoWater:'autoWater',autoWalk:'autoWalk',autoBridge:'autoBridge',autoRestock:'autoRestock',instantly:'placeInstantly',hotkeys:'inGameHotkeys',gui:'allowInGameGui'};" +
            "let val=!cur[map[k]];act('config&'+k+'='+val);}" +
            "function setProjMode(m){projMode=m;document.getElementById('btnView2d').className=(m==='2d'?'on':'sec');document.getElementById('btnView3d').className=(m==='3d'?'on':'sec');refreshProj();}" +
            "function jumpToLayer(y){document.getElementById('chkFollow').checked=false;viewY=y;document.getElementById('webViewY').value=viewY;act('layer_set&y='+viewY);refreshProj();}" +
            "function stepViewY(d){jumpToLayer(Math.max(0,viewY+d));}" +
            "function onManualViewY(){jumpToLayer(parseInt(document.getElementById('webViewY').value)||0);}" +
            "function zoomCanvas(f){zoom=Math.max(0.3,Math.min(4.0,zoom*f));drawProjection();}" +
            "function resetView(){zoom=1.0;panX=0;panY=0;rotYaw=0.65;rotPitch=0.55;drawProjection();}" +
            "cv.addEventListener('mousedown',e=>{dragging=true;lastMX=e.clientX;lastMY=e.clientY;});" +
            "window.addEventListener('mouseup',()=>dragging=false);" +
            "cv.addEventListener('wheel',e=>{e.preventDefault();zoomCanvas(e.deltaY<0?1.12:0.89);});" +
            "cv.addEventListener('mousemove',e=>{let r=cv.getBoundingClientRect(),scaleX=cv.width/r.width,scaleY=cv.height/r.height,mx=(e.clientX-r.left)*scaleX,my=(e.clientY-r.top)*scaleY;" +
            "if(dragging){let dx=e.clientX-lastMX,dy=e.clientY-lastMY;lastMX=e.clientX;lastMY=e.clientY;" +
            "if(projMode==='3d'){rotYaw+=dx*0.01;rotPitch=Math.max(0.15,Math.min(1.45,rotPitch+dy*0.01));}else{panX+=dx;panY+=dy;}drawProjection();return;}" +
            "updateHoverInfo(mx,my);});" +
            "function updateHoverInfo(mx,my){if(!proj||!proj.loaded||projMode!=='2d'||!proj.cells)return;" +
            "let pad=20,cell=Math.min((cv.width-pad*2)/proj.width,(cv.height-pad*2)/proj.length)*zoom;" +
            "let ox=(cv.width-proj.width*cell)/2+panX,oz=(cv.height-proj.length*cell)/2+panY;" +
            "let gx=Math.floor((mx-ox)/cell),gz=Math.floor((my-oz)/cell);" +
            "if(gx>=0&&gx<proj.width&&gz>=0&&gz<proj.length){let idx=(gz*proj.width+gx)*2;let tc=proj.cells[idx],sc=proj.cells[idx+1];" +
            "let tNames={'0':'空气','1':'耕地/泥土','2':'土豆作物','3':'海晶灯','4':'水源','5':'石头外墙','6':'其他方块'};" +
            "let sNames={'0':'无需放置','1':'⏳ 待建造','2':'✅ 已建成','3':'🔨 半成品(待耕地/流动水)','4':'❌ 放错方块'};" +
            "document.getElementById('hoverInfo').innerHTML=`📍 <b>坐标：</b>(${proj.baseX+gx}, ${proj.baseY+proj.viewY}, ${proj.baseZ+gz}) &nbsp;|&nbsp; <b>相对：</b>[${gx}, Y=${proj.viewY}, ${gz}] &nbsp;|&nbsp; <b>方块：</b>${tNames[tc]||'未知'} &nbsp;|&nbsp; <b>状态：</b>${sNames[sc]||''}`;}}" +
            "async function refreshProj(){try{let follow=document.getElementById('chkFollow').checked;" +
            "let url='/projection?mode='+projMode+(follow?'':'&y='+viewY);" +
            "let r=await fetch(url);let d=await r.json();proj=d;if(d.loaded){if(follow){viewY=d.viewY;if(document.activeElement.id!=='webViewY')document.getElementById('webViewY').value=viewY;}" +
            "let pct=d.totalNeed>0?((d.totalDone*100)/d.totalNeed).toFixed(1):'0.0';" +
            "let lpct=d.layerNeed>0?((d.layerDone*100)/d.layerNeed).toFixed(1):'0.0';" +
            "document.getElementById('kpiPctTxt').innerText=pct+'%';" +
            "document.getElementById('kpiDoneTxt').innerText=`${d.totalDone} / ${d.totalNeed} 块`;" +
            "document.getElementById('progBar').style.width=pct+'%';" +
            "document.getElementById('kpiLayerPctTxt').innerText=`当前层 Y=${d.viewY} (世界Y=${d.baseY+d.viewY}): ${d.layerDone}/${d.layerNeed} (${lpct}%)`;" +
            "let pFootY=Math.round(d.playerY);let tY=d.hasTarget?d.targetY:pFootY;" +
            "document.getElementById('kpiTargetPos').innerText=d.hasTarget?`锁定目标: (${d.targetX}, ${d.targetY}, ${d.targetZ}) | 基准: (${d.baseX},${d.baseY},${d.baseZ})`:`当前无锁定目标 | 基准: (${d.baseX},${d.baseY},${d.baseZ})`;" +
            "let fBadge=document.getElementById('kpiFloorDiff');" +
            "if(d.hasTarget&&tY>=pFootY+3){fBadge.innerText='⬆️ 需上大层 (Y'+pFootY+'→Y'+tY+')';fBadge.style.background='#0284c7';}" +
            "else if(d.hasTarget&&pFootY>=tY+3){fBadge.innerText='⬇️ 需下大层 (Y'+pFootY+'→Y'+tY+')';fBadge.style.background='#d97706';}" +
            "else{fBadge.innerText='✅ 同层作业 (Y='+pFootY+')';fBadge.style.background='#16a34a';}" +
            "if(d.layerStats){let lh='';let totalDecks=Math.ceil(d.layerStats.length/5);" +
            "for(let dk=totalDecks-1;dk>=0;dk--){let sIdx=dk*5,eIdx=Math.min(d.layerStats.length-1,dk*5+4);" +
            "let dkDone=0,dkNeed=0,mainDone=0,mainNeed=0,minWy=999,maxWy=0;" +
            "for(let i=sIdx;i<=eIdx;i++){let ls=d.layerStats[i];if(!ls)continue;dkDone+=ls[2];dkNeed+=ls[3];if(i<=sIdx+2){mainDone+=ls[2];mainNeed+=ls[3];}if(ls[1]<minWy)minWy=ls[1];if(ls[1]>maxWy)maxWy=ls[1];}" +
            "if(dkNeed===0)continue;let dp=((dkDone*100)/dkNeed).toFixed(1);let promoted=(mainNeed>0&&mainDone>=Math.floor(mainNeed*0.96));let col=promoted?'#22c55e':(dkDone>0?'#f59e0b':'#64748b');" +
            "let isCurDeck=(d.viewY>=sIdx&&d.viewY<=eIdx);let subBtns='';" +
            "for(let i=sIdx;i<=eIdx;i++){let ls=d.layerStats[i];if(!ls||ls[3]===0)continue;let isWall=(ls[3]<200);let tag=isWall?`围墙Y${ls[0]}`:(i===sIdx?`底Y${ls[0]}`:(i===sIdx+1?`田Y${ls[0]}`:`苗Y${ls[0]}`));" +
            "subBtns+=`<span onclick=\"event.stopPropagation();jumpToLayer(${ls[0]})\" style=\"display:inline-block;padding:1px 5px;margin:2px 2px 0 0;border-radius:4px;font-size:10px;background:${ls[0]===d.viewY?'#0284c7':'#1e293b'};color:#e2e8f0\">${tag}</span>`;}" +
            "lh+=`<div class='ladder-item ${isCurDeck?'cur':''}' onclick='jumpToLayer(${sIdx+1<=eIdx?sIdx+1:sIdx})'>" +
            "<div style='display:flex;justify-content:space-between'><b>第 ${dk+1} 大层农场 (Y=${minWy}..${maxWy})</b><span style='color:${col};font-weight:700'>${promoted?'✅':''}${dp}%</span></div>" +
            "<div style='font-size:10.5px;color:#94a3b8'>${dkDone} / ${dkNeed} 块 (含附属围墙)</div>" +
            "<div class='lbar'><div class='lfill' style='width:${dp}%;background:${col}'></div></div><div>${subBtns}</div></div>`;}" +
            "document.getElementById('layerLadderList').innerHTML=lh||'无有效层';}}" +
            "drawProjection();}catch(e){}}" +
            "function drawProjection(){ctx.clearRect(0,0,cv.width,cv.height);if(!proj||!proj.loaded){ctx.fillStyle='#94a3b8';ctx.font='15px system-ui';ctx.fillText('尚未加载蓝图，请在右侧【📐 蓝图与定位】标签页点击加载 tudou1.schematic',75,260);return;}" +
            "if(projMode==='3d'){draw3D();return;}draw2D();}" +
            "function draw2D(){let pad=20,cell=Math.min((cv.width-pad*2)/proj.width,(cv.height-pad*2)/proj.length)*zoom;" +
            "let ox=(cv.width-proj.width*cell)/2+panX,oz=(cv.height-proj.length*cell)/2+panY;" +
            "for(let gz=0;gz<proj.length;gz++){for(let gx=0;gx<proj.width;gx++){let idx=(gz*proj.width+gx)*2;let tc=proj.cells[idx],sc=proj.cells[idx+1];" +
            "let x=ox+gx*cell,y=oz+gz*cell;if(tc==='0'){ctx.fillStyle='#0a0f1d';ctx.fillRect(x,y,cell-0.5,cell-0.5);continue;}" +
            "if(sc==='2'){ctx.fillStyle=(tc==='1'?'#15803d':tc==='2'?'#22c55e':tc==='3'?'#06b6d4':tc==='4'?'#1d4ed8':tc==='5'?'#94a3b8':'#10b981');ctx.fillRect(x,y,cell-0.5,cell-0.5);}" +
            "else if(sc==='3'){ctx.fillStyle=(tc==='1'?'#b45309':'#38bdf8');ctx.fillRect(x,y,cell-0.5,cell-0.5);}" +
            "else if(sc==='4'){ctx.fillStyle='#ef4444';ctx.fillRect(x,y,cell-0.5,cell-0.5);}" +
            "else{ctx.fillStyle=(tc==='1'?'rgba(146,64,14,0.38)':tc==='2'?'rgba(34,197,94,0.28)':tc==='3'?'rgba(6,182,212,0.35)':tc==='4'?'rgba(37,99,235,0.35)':tc==='5'?'rgba(148,163,184,0.35)':'rgba(56,189,248,0.35)');" +
            "ctx.fillRect(x,y,cell-0.5,cell-0.5);ctx.strokeStyle=(tc==='3'?'#22d3ee':tc==='4'?'#60a5fa':'#f59e0b');ctx.lineWidth=0.8;ctx.strokeRect(x+0.5,y+0.5,Math.max(1,cell-1.5),Math.max(1,cell-1.5));}}}" +
            "if(proj.hasSupply){let sx=ox+(proj.supplyX-proj.baseX+0.5)*cell,sz=oz+(proj.supplyZ-proj.baseZ+0.5)*cell;" +
            "ctx.strokeStyle='#a855f7';ctx.lineWidth=2;ctx.strokeRect(sx-cell*1.2,sz-cell*1.2,cell*2.4,cell*2.4);ctx.fillStyle='#d8b4fe';ctx.font='bold 12px system-ui';ctx.fillText('📦补充区',sx-22,sz-cell*1.4);}" +
            "if(proj.hasTarget){let tx=ox+(proj.targetX-proj.baseX)*cell,tz=oz+(proj.targetZ-proj.baseZ)*cell;" +
            "ctx.strokeStyle='#facc15';ctx.lineWidth=2.4;ctx.strokeRect(tx-1,tz-1,cell+2,cell+2);}" +
            "let px=ox+(proj.playerX-proj.baseX)*cell,pz=oz+(proj.playerZ-proj.baseZ)*cell;" +
            "ctx.beginPath();ctx.arc(px,pz,proj.placeDistance*cell,0,Math.PI*2);ctx.strokeStyle='rgba(251,191,36,0.45)';ctx.lineWidth=1.2;ctx.setLineDash([4,4]);ctx.stroke();ctx.setLineDash([]);" +
            "ctx.beginPath();ctx.arc(px,pz,Math.max(4,cell*0.45),0,Math.PI*2);ctx.fillStyle='#fbbf24';ctx.fill();ctx.strokeStyle='#000';ctx.lineWidth=1.5;ctx.stroke();" +
            "let rad=(proj.playerYaw+90)*Math.PI/180;ctx.beginPath();ctx.moveTo(px,pz);ctx.lineTo(px+Math.cos(rad)*cell*2.2,pz+Math.sin(rad)*cell*2.2);ctx.strokeStyle='#fbbf24';ctx.lineWidth=2.5;ctx.stroke();" +
            "for(let n of (cluster.nodes||[])){if(n.isSelf||!n.inWorld)continue;" +
            "if(n.hasTarget){let ntx=ox+(n.tx-proj.baseX)*cell,ntz=oz+(n.tz-proj.baseZ)*cell;ctx.strokeStyle='#38bdf8';ctx.lineWidth=1.8;ctx.strokeRect(ntx-1,ntz-1,cell+2,cell+2);}" +
            "let npx=ox+(n.px-proj.baseX)*cell,npz=oz+(n.pz-proj.baseZ)*cell;" +
            "ctx.beginPath();ctx.arc(npx,npz,Math.max(4,cell*0.42),0,Math.PI*2);ctx.fillStyle='#38bdf8';ctx.fill();ctx.strokeStyle='#000';ctx.lineWidth=1.5;ctx.stroke();" +
            "ctx.fillStyle='#7dd3fc';ctx.font='bold 11px system-ui';ctx.fillText(n.playerName+'(:'+n.port+')',npx+6,npz+4);}}" +
            "function draw3D(){let vox=proj.voxels3d||[];let cx=cv.width/2+panX,cy=cv.height*0.62+panY,sc=Math.min(cv.width,cv.height)/Math.max(proj.width,proj.length)*0.75*zoom;" +
            "let cosY=Math.cos(rotYaw),sinY=Math.sin(rotYaw),sinP=Math.sin(rotPitch),cosP=Math.cos(rotPitch);" +
            "let hw=proj.width/2,hl=proj.length/2;" +
            "function projPt(x,y,z){let rx=(x-hw)*cosY-(z-hl)*sinY,rz=(x-hw)*sinY+(z-hl)*cosY;return [cx+rx*sc,cy+(rz*sinP-y*cosP)*sc,rz];}" +
            "ctx.fillStyle='#38bdf8';ctx.font='13px system-ui';ctx.fillText('🧊 3D 全息等轴投影 (左键拖拽旋转，滚轮缩放) | 体素: '+vox.length,14,22);" +
            "let step=vox.length>18000?2:1;let list=[];for(let i=0;i<vox.length;i+=step){let v=vox[i];let p=projPt(v[0],v[1],v[2]);list.push([p[0],p[1],p[2],v[3],v[4],v[1]]);}" +
            "list.sort((a,b)=>a[2]-b[2]);let bs=Math.max(2.5,sc*0.65);" +
            "for(let it of list){let x=it[0],y=it[1],tc=it[3],sc2=it[4],vy=it[5];let isCur=(vy===viewY);" +
            "if(sc2===2){ctx.fillStyle=(tc===1?'#16a34a':tc===2?'#4ade80':tc===3?'#06b6d4':tc===4?'#2563eb':'#94a3b8');ctx.fillRect(x-bs/2,y-bs/2,bs,bs);}" +
            "else{ctx.fillStyle=isCur?'rgba(245,158,11,0.55)':'rgba(56,189,248,0.18)';ctx.fillRect(x-bs/2,y-bs/2,bs,bs);}}" +
            "let pp=projPt(proj.playerX-proj.baseX,proj.playerY-proj.baseY,proj.playerZ-proj.baseZ);" +
            "ctx.beginPath();ctx.arc(pp[0],pp[1],7,0,Math.PI*2);ctx.fillStyle='#fbbf24';ctx.fill();ctx.strokeStyle='#000';ctx.lineWidth=2;ctx.stroke();ctx.fillStyle='#fde047';ctx.fillText('★玩家',pp[0]+9,pp[1]+4);}" +
            "async function uploadFile(){let f=document.getElementById('uf').files[0];if(!f)return alert('请先选择本地 .schematic / .litematic / .nbt 文件');" +
            "await fetch(withTok('/upload?name='+encodeURIComponent(f.name)),{method:'POST',body:f});setTimeout(refresh,200);}" +
            "async function loadMats(){let r=await fetch('/materials');let d=await r.json();if(!d.items||!d.items.length){document.getElementById('mats').innerHTML='当前未加载蓝图或不在世界中';return;}" +
            "let h='<table><tr><th>材料名称</th><th>总需</th><th>已放</th><th>背包</th><th>缺口</th></tr>';" +
            "for(let it of d.items){h+=`<tr><td>${it.name}</td><td>${it.total}</td><td style=\"color:#4ade80\">${it.placed}</td><td>${it.inventory}</td><td style=\"color:${it.missing>0?'#f87171':'#4ade80'};font-weight:700\">${it.missing}</td></tr>`;}" +
            "document.getElementById('mats').innerHTML=h+'</table>';}" +
            "function setSwBtn(id,label,on){let el=document.getElementById(id);if(!el)return;el.className=on?'on':'sec';el.innerHTML=`<span>${label}</span><span>${on?'ON':'OFF'}</span>`;}" +
            "async function refresh(){try{let r=await fetch('/status');let s=await r.json();cur=s;" +
            "document.getElementById('topBotBadge').innerText=`🟢 ${s.playerName} (:${s.port})`;" +
            "document.getElementById('topLanIp').innerText=`局域网直连: http://${(s.lanIps&&s.lanIps[0])||location.hostname}:${s.port}/`;" +
            "let bpBtn=document.getElementById('btnTopPrint');bpBtn.innerText=s.printing?'⏸️ 暂停自动建造 (运行中)':'⚡ 启动自动建造';bpBtn.className=s.printing?'warn lg':'on lg';" +
            "let pb=document.getElementById('kpiPrintBadge');pb.innerText=s.printing?'运行中':'已停止';pb.style.background=s.printing?'#16a34a':'#dc2626';" +
            "document.getElementById('kpiNavStatus').innerText=s.printing?(s.navStatus||'正在巡航建造...'):'打印机已暂停';" +
            "document.getElementById('kpiWatchdog').innerText=`看门狗: ${s.stallReason||'正常'} (${s.stallTicks||0}t) | 模式: ${s.layerMode}`;" +
            "document.getElementById('kpiPlayerPos').innerText=s.inWorld?`玩家: (${s.playerX}, ${s.playerY}, ${s.playerZ})`:'玩家: (未进服)';" +
            "document.getElementById('kpiChestCount').innerText=`${s.sharedChests||0} 箱已索引`;" +
            "document.getElementById('kpiRestockStatus').innerText=s.restockStatus||'待命';" +
            "document.getElementById('kpiSupplyCoord').innerText=s.hasSupplyPos?`补充区中心: (${s.supplyX}, ${s.supplyY}, ${s.supplyZ}) 半径:${s.supplyRadius}格`:'补充区中心: 未设置';" +
            "document.getElementById('bpTitleTag').innerText=s.loaded?`[${s.name} | ${s.width}×${s.height}×${s.length}]`:'[未加载蓝图]';" +
            "let cb=document.getElementById('captchaBanner');if(cb){cb.style.display=s.captchaAlert?'block':'none';if(s.captchaAlert)document.getElementById('captchaTxt').innerText=`检测到服务器【箱子式人机验证：${s.captchaTitle||'请选择 任意物品 完成验证'}】(第${s.captchaCount||1}次)！已0ms自动紧急熔断！请切回游戏手动从背包拿1件物品放进箱子！`;}" +
            "document.getElementById('btnWebOnly').innerText=s.webOnlyProjection?'🌐 仅网页显投影 (客户端0渲染)':'🎮 双端显示投影';" +
            "document.getElementById('btnWebOnly').className=s.webOnlyProjection?'on lg':'purp lg';" +
            "document.getElementById('btnRestockToggle').innerText='🔄 缺材料自动补货: '+(s.autoRestock?'开启':'关闭');" +
            "document.getElementById('btnRestockToggle').className=s.autoRestock?'on':'sec';" +
            "if(document.activeElement.tagName!=='INPUT'){document.getElementById('px').value=s.x;document.getElementById('py').value=s.y;document.getElementById('pz').value=s.z;" +
            "document.getElementById('cfgDelay').value=s.placeDelay;document.getElementById('cfgDist').value=s.placeDistance;document.getElementById('ly').value=s.layerY;" +
            "if(s.hasSupplyPos){document.getElementById('supX').value=s.supplyX;document.getElementById('supY').value=s.supplyY;document.getElementById('supZ').value=s.supplyZ;document.getElementById('supR').value=s.supplyRadius;}}" +
            "setSwBtn('btnWalk','自动寻路上下楼',s.autoWalk);" +
            "setSwBtn('btnWater','隔格无限水+空桶取水',s.autoWater);" +
            "setSwBtn('btnHoe','先补水后切锄头耕地',s.autoHoe);" +
            "setSwBtn('btnPlant','耕完立即切土豆播种',s.autoPlant);" +
            "setSwBtn('btnRot','静默服务端转头',s.silentRotation);" +
            "setSwBtn('btnDir','方向方块自动朝向',s.autoRotateDirectional);" +
            "setSwBtn('btnBridge','斜对角真实物理搭桥',s.autoBridge);" +
            "setSwBtn('btnInst','单帧多块秒铺模式',s.placeInstantly);" +
            "setSwBtn('btnHk','客户端小键盘快捷键',s.inGameHotkeys);" +
            "setSwBtn('btnGui','允许游戏内打开GUI',s.allowInGameGui);" +
            "document.getElementById('pts').innerText=`红点A: (${s.pointAX},${s.pointAY},${s.pointAZ}) | 蓝点B: (${s.pointBX},${s.pointBY},${s.pointBZ}) | 辅助框: ${s.isRenderingGuide?'显示':'隐藏'}`;" +
            "let h='';for(let f of s.files){h+=`<button class='${f===s.name?'on':'sec'}' onclick=\"act('load&file='+encodeURIComponent('${f}'))\">📂 ${f}</button>`;}document.getElementById('fl').innerHTML=h||'暂无蓝图';}catch(e){}}" +
            "setInterval(refresh,1000);setInterval(refreshProj,550);setInterval(refreshCluster,1200);setInterval(()=>{if(activeTab===3)loadLogs();},2000);refresh();refreshProj();refreshCluster();</script></body></html>";
        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    // =========================================================================
    // 4. Chinese & English Translation Injection + Sample Blueprints
    // =========================================================================
    @SuppressWarnings("unchecked")
    private static void injectTranslations() {
        Map<String, String> zh = new LinkedHashMap<>();
        zh.put("optifine.render.gui.x", "X:");
        zh.put("optifine.render.gui.y", "Y:");
        zh.put("optifine.render.gui.z", "Z:");
        zh.put("optifine.render.gui.on", "开启");
        zh.put("optifine.render.gui.off", "关闭");
        zh.put("optifine.render.gui.done", "完成");
        zh.put("optifine.render.gui.down", "下");
        zh.put("optifine.render.gui.up", "上");
        zh.put("optifine.render.gui.north", "北");
        zh.put("optifine.render.gui.south", "南");
        zh.put("optifine.render.gui.west", "西");
        zh.put("optifine.render.gui.east", "东");
        zh.put("optifine.render.gui.title", "选择投影蓝图 (.schematic / .litematic / .nbt)");
        zh.put("optifine.render.gui.folderInfo", "(蓝图存放于 " + Paths.blueprints().getPath() + ")");
        zh.put("optifine.render.gui.openFolder", "打开蓝图文件夹");
        zh.put("optifine.render.gui.noschematic", "-- 暂无投影蓝图文件 --");
        zh.put("optifine.render.gui.point.red", "红点(起点)");
        zh.put("optifine.render.gui.point.blue", "蓝点(终点)");
        zh.put("optifine.render.gui.save", "保存");
        zh.put("optifine.render.gui.saveselection", "将选区保存为蓝图文件");
        zh.put("optifine.render.gui.format", "格式: %s");
        zh.put("optifine.render.gui.moveschematic", "移动投影位置");
        zh.put("optifine.render.gui.materials", "材料清单");
        zh.put("optifine.render.gui.printer", "自动打印机");
        zh.put("optifine.render.gui.operations", "投影操作");
        zh.put("optifine.render.gui.unload", "卸载当前蓝图");
        zh.put("optifine.render.gui.all", "全部层");
        zh.put("optifine.render.gui.layers", "单层模式");
        zh.put("optifine.render.gui.below", "当前层及以下");
        zh.put("optifine.render.gui.hide", "隐藏投影");
        zh.put("optifine.render.gui.show", "显示投影");
        zh.put("optifine.render.gui.movehere", "移动到脚下");
        zh.put("optifine.render.gui.flip", "镜像翻转");
        zh.put("optifine.render.gui.rotate", "旋转方向");
        zh.put("optifine.render.gui.materialname", "材料名称");
        zh.put("optifine.render.gui.materialamount", "总数");
        zh.put("optifine.render.gui.materialavailable", "背包已有");
        zh.put("optifine.render.gui.materialmissing", "还缺少");
        zh.put("optifine.render.gui.materialdump", "导出材料表");
        zh.put("optifine.render.message.togglePrinter", "自动建造打印机: %s");
        zh.put("optifine.render.format.classic", "经典 (Classic)");
        zh.put("optifine.render.format.alpha", "标准 (Alpha .schematic)");
        zh.put("optifine.render.format.structure", "结构方块 (.nbt)");
        zh.put("optifine.render.format.invalid", "未知格式");
        zh.put("optifine.render.command.save.saveSucceeded", "蓝图 %s 保存成功！");
        zh.put("optifine.render.command.save.saveFailed", "蓝图 %s 保存失败！");

        try {
            Class<?> lmClass = Class.forName("net.minecraft.util.text.translation.LanguageMap");
            Field instField = null;
            for (Field f : lmClass.getDeclaredFields()) {
                if (f.getType() == lmClass) {
                    f.setAccessible(true);
                    instField = f;
                    break;
                }
            }
            if (instField != null) {
                Object lmInstance = instField.get(null);
                for (Field f : lmClass.getDeclaredFields()) {
                    if (Map.class.isAssignableFrom(f.getType())) {
                        f.setAccessible(true);
                        Map<String, String> map = (Map<String, String>) f.get(lmInstance);
                        if (map != null) {
                            map.putAll(zh);
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}

        try {
            Class<?> i18nClass = Class.forName("net.minecraft.client.resources.I18n");
            for (Field f : i18nClass.getDeclaredFields()) {
                f.setAccessible(true);
                Object localeObj = f.get(null);
                if (localeObj != null) {
                    for (Field lf : localeObj.getClass().getDeclaredFields()) {
                        if (Map.class.isAssignableFrom(lf.getType())) {
                            lf.setAccessible(true);
                            Map<String, String> propMap = (Map<String, String>) lf.get(localeObj);
                            if (propMap != null) {
                                propMap.putAll(zh);
                            }
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}
    }

    private static void ao() {
        try {
            File dir = Paths.blueprints();
            if (!dir.exists()) dir.mkdirs();
            File sample1 = new File(dir, "sample_potato_farm_9x9.schematic");
            if (!sample1.exists()) {
                NBTTagCompound root = new NBTTagCompound();
                root.func_74777_a("Width", (short) 9);
                root.func_74777_a("Height", (short) 1);
                root.func_74777_a("Length", (short) 9);
                root.func_74778_a("Materials", "Alpha");
                byte[] blocks = new byte[81];
                byte[] data = new byte[81];
                for (int i = 0; i < 81; i++) {
                    blocks[i] = (byte) 3;
                    data[i] = 0;
                }
                blocks[40] = (byte) 89;
                root.func_74773_a("Blocks", blocks);
                root.func_74773_a("Data", data);
                root.func_74782_a("Entities", new net.minecraft.nbt.NBTTagList());
                root.func_74782_a("TileEntities", new net.minecraft.nbt.NBTTagList());
                try (DataOutputStream dos = new DataOutputStream(new GZIPOutputStream(new FileOutputStream(sample1)))) {
                    NBTTagCompound.func_150298_a("Schematic", root, dos);
                }
            }
            File sample2 = new File(dir, "sample_cobble_platform_5x5.schematic");
            if (!sample2.exists()) {
                NBTTagCompound root = new NBTTagCompound();
                root.func_74777_a("Width", (short) 5);
                root.func_74777_a("Height", (short) 1);
                root.func_74777_a("Length", (short) 5);
                root.func_74778_a("Materials", "Alpha");
                byte[] blocks = new byte[25];
                byte[] data = new byte[25];
                for (int i = 0; i < 25; i++) {
                    blocks[i] = (byte) 4;
                    data[i] = 0;
                }
                root.func_74773_a("Blocks", blocks);
                root.func_74773_a("Data", data);
                root.func_74782_a("Entities", new net.minecraft.nbt.NBTTagList());
                root.func_74782_a("TileEntities", new net.minecraft.nbt.NBTTagList());
                try (DataOutputStream dos = new DataOutputStream(new GZIPOutputStream(new FileOutputStream(sample2)))) {
                    NBTTagCompound.func_150298_a("Schematic", root, dos);
                }
            }
        } catch (Throwable ignored) {}
    }
}
