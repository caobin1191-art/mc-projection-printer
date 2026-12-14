package net.optifine.util.render.client.printer;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.optifine.util.core.reference.Paths;
import net.optifine.util.core.reference.SilentLogger;
import net.optifine.util.render.OptiFineRenderExt;
import net.optifine.util.render.client.world.SchematicWorld;
import net.optifine.util.render.proxy.ClientProxy;

/**
 * Multi-Bot Same-Machine Cluster Coordinator (Supports up to 20 concurrent MC instances on ports 18766..18785)
 * - Real-time file-backed heartbeat discovery in the "cluster" subdirectory of the configured data home (see Paths)
 * - Cooperative building of the SAME projection (Automatic sector/stripe partitioning + target mutex + teammate collision avoidance)
 * - Independent building of MULTIPLE different projections (Per-instance blueprint & position control from a single web console)
 * - Cross-instance shared Supply Zone chest memory index (1 bot indexes a chest -> all bots on the machine know its contents immediately!)
 */
public class ClusterCoordinator {
    private static final File d = Paths.clusterDir();
    private static final File g = new File(d, "shared_chests.tsv");

    // Role Modes for Multi-Bot Cooperative Division of Labor
    public static final int ROLE_ALL = 0;        // Full pipeline (Blocks + Water + Hoe + Plant)
    public static final int ROLE_BUILD_WATER = 1;// Base Infrastructure & Water trenches only (No hoe/plant)
    public static final int ROLE_FARM_PLANT = 2; // Farming (Hoe + Plant crops) only

    public static volatile int roleMode = ROLE_ALL;
    // Partitioning: 0 = Auto-partition among same-blueprint peers; >0 = Manual slice (1..manualPartitionTotal)
    public static volatile int manualPartitionIndex = 0; // 0 = auto, 1..N = manual 1-based index
    public static volatile int manualPartitionTotal = 0; // 0 = auto, N = total slices
    public static volatile boolean coopPartitionEnabled = true;

    private static long h = 0L;
    private static long j = 0L;
    private static long l = 0L;
    private static final Map<Integer, PeerNode> m = new ConcurrentHashMap<>();

    public static class PeerNode {
        public int port;
        public String playerName = "";
        public boolean inWorld;
        public double px, py, pz;
        public boolean loaded;
        public String blueprintName = "";
        public int baseX, baseY, baseZ;
        public int width, height, length;
        public boolean printing;
        public boolean hasTarget;
        public int targetX, targetY, targetZ;
        public int restockState;
        public String restockStatus = "";
        public boolean hasActiveChest;
        public int chestX, chestY, chestZ;
        public boolean hasSupplyPos;
        public int supplyX, supplyY, supplyZ, supplyRadius;
        public int stallTicks;
        public String stallReason = "";
        public boolean captchaAlert;
        public String captchaTitle = "";
        public int roleMode;
        public int squadIndex;
        public int squadTotal;
        public long timestamp;
    }

    public static void tickClusterHeartbeat(World world, EntityPlayerSP player) {
        long now = System.currentTimeMillis();
        if (now - h < 450L) {
            return;
        }
        h = now;
        try {
            if (!d.exists()) {
                d.mkdirs();
            }
            q(now);
            u(now);
            v(now);
        } catch (Throwable ignored) {}
    }

    private static String o(Minecraft mc) {
        if (mc != null && mc.field_71439_g != null && mc.field_71439_g.func_70005_c_() != null) {
            return mc.field_71439_g.func_70005_c_();
        }
        if (mc != null && mc.func_110432_I() != null && mc.func_110432_I().func_111285_a() != null) {
            return mc.func_110432_I().func_111285_a();
        }
        return "Bot-" + OptiFineRenderExt.activeWebPort;
    }

    private static void q(long now) {
        int myPort = OptiFineRenderExt.activeWebPort;
        if (myPort <= 0) return;

        Minecraft mc = Minecraft.func_71410_x();
        SchematicWorld sw = ClientProxy.schematic;
        SchematicPrinter pr = SchematicPrinter.INSTANCE;
        boolean inWorld = (mc != null && mc.field_71439_g != null && mc.field_71441_e != null);

        Properties p = new Properties();
        p.setProperty("port", String.valueOf(myPort));
        p.setProperty("playerName", o(mc));
        p.setProperty("inWorld", String.valueOf(inWorld));
        p.setProperty("px", String.format(java.util.Locale.ROOT, "%.2f", inWorld ? mc.field_71439_g.field_70165_t : 0.0D));
        p.setProperty("py", String.format(java.util.Locale.ROOT, "%.2f", inWorld ? mc.field_71439_g.field_70163_u : 0.0D));
        p.setProperty("pz", String.format(java.util.Locale.ROOT, "%.2f", inWorld ? mc.field_71439_g.field_70161_v : 0.0D));

        boolean loaded = (sw != null);
        p.setProperty("loaded", String.valueOf(loaded));
        p.setProperty("blueprintName", loaded ? OptiFineRenderExt.currentBlueprintName : "");
        p.setProperty("baseX", String.valueOf(loaded ? sw.position.field_177962_a : 0));
        p.setProperty("baseY", String.valueOf(loaded ? sw.position.field_177960_b : 0));
        p.setProperty("baseZ", String.valueOf(loaded ? sw.position.field_177961_c : 0));
        p.setProperty("width", String.valueOf(loaded ? sw.getWidth() : 0));
        p.setProperty("height", String.valueOf(loaded ? sw.func_72800_K() : 0));
        p.setProperty("length", String.valueOf(loaded ? sw.getLength() : 0));

        p.setProperty("printing", String.valueOf(pr != null && pr.isPrinting()));
        BlockPos t = SchematicPrinter.currentTargetPos;
        p.setProperty("hasTarget", String.valueOf(t != null));
        p.setProperty("targetX", String.valueOf(t != null ? t.func_177958_n() : 0));
        p.setProperty("targetY", String.valueOf(t != null ? t.func_177956_o() : 0));
        p.setProperty("targetZ", String.valueOf(t != null ? t.func_177952_p() : 0));

        p.setProperty("restockState", String.valueOf(SchematicPrinter.restockState));
        p.setProperty("restockStatus", SchematicPrinter.restockStatus != null ? SchematicPrinter.restockStatus : "");
        BlockPos c = (pr != null) ? pr.getCurrentTargetChest() : null;
        p.setProperty("hasActiveChest", String.valueOf(c != null && SchematicPrinter.restockState != SchematicPrinter.RESTOCK_IDLE));
        p.setProperty("chestX", String.valueOf(c != null ? c.func_177958_n() : 0));
        p.setProperty("chestY", String.valueOf(c != null ? c.func_177956_o() : 0));
        p.setProperty("chestZ", String.valueOf(c != null ? c.func_177952_p() : 0));

        p.setProperty("hasSupplyPos", String.valueOf(SchematicPrinter.hasSupplyPos));
        p.setProperty("supplyX", String.valueOf(SchematicPrinter.supplyX));
        p.setProperty("supplyY", String.valueOf(SchematicPrinter.supplyY));
        p.setProperty("supplyZ", String.valueOf(SchematicPrinter.supplyZ));
        p.setProperty("supplyRadius", String.valueOf(SchematicPrinter.supplyRadius));

        p.setProperty("stallTicks", String.valueOf(SchematicPrinter.stallTicks));
        p.setProperty("stallReason", SchematicPrinter.stallReason != null ? SchematicPrinter.stallReason : "");
        p.setProperty("captchaAlert", String.valueOf(SchematicPrinter.captchaAlertActive));
        p.setProperty("captchaTitle", SchematicPrinter.captchaAlertTitle != null ? SchematicPrinter.captchaAlertTitle : "");
        p.setProperty("roleMode", String.valueOf(roleMode));
        int[] sq = getMyCoopSquadAssignment();
        p.setProperty("squadIndex", String.valueOf(sq[0]));
        p.setProperty("squadTotal", String.valueOf(sq[1]));
        p.setProperty("timestamp", String.valueOf(now));

        File tmp = new File(d, "node_" + myPort + ".tmp");
        File dst = new File(d, "node_" + myPort + ".properties");
        try (OutputStreamWriter w = new OutputStreamWriter(new FileOutputStream(tmp), StandardCharsets.UTF_8)) {
            p.store(w, null);
        } catch (Throwable ignored) {}
        if (dst.exists()) {
            dst.delete();
        }
        tmp.renameTo(dst);
    }

    private static void u(long now) {
        File[] files = d.listFiles();
        if (files == null) return;
        List<Integer> seenPorts = new ArrayList<>();
        for (File f : files) {
            String name = f.getName();
            if (!name.startsWith("node_") || !name.endsWith(".properties")) continue;
            if (now - f.lastModified() > 5000L) {
                f.delete();
                continue;
            }
            Properties p = new Properties();
            try (InputStreamReader r = new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8)) {
                p.load(r);
                long ts = Long.parseLong(p.getProperty("timestamp", "0"));
                if (now - ts > 5000L) {
                    continue;
                }
                PeerNode node = new PeerNode();
                node.port = Integer.parseInt(p.getProperty("port", "0"));
                if (node.port <= 0) continue;
                node.playerName = p.getProperty("playerName", "Bot-" + node.port);
                node.inWorld = Boolean.parseBoolean(p.getProperty("inWorld", "false"));
                node.px = Double.parseDouble(p.getProperty("px", "0"));
                node.py = Double.parseDouble(p.getProperty("py", "0"));
                node.pz = Double.parseDouble(p.getProperty("pz", "0"));
                node.loaded = Boolean.parseBoolean(p.getProperty("loaded", "false"));
                node.blueprintName = p.getProperty("blueprintName", "");
                node.baseX = Integer.parseInt(p.getProperty("baseX", "0"));
                node.baseY = Integer.parseInt(p.getProperty("baseY", "0"));
                node.baseZ = Integer.parseInt(p.getProperty("baseZ", "0"));
                node.width = Integer.parseInt(p.getProperty("width", "0"));
                node.height = Integer.parseInt(p.getProperty("height", "0"));
                node.length = Integer.parseInt(p.getProperty("length", "0"));
                node.printing = Boolean.parseBoolean(p.getProperty("printing", "false"));
                node.hasTarget = Boolean.parseBoolean(p.getProperty("hasTarget", "false"));
                node.targetX = Integer.parseInt(p.getProperty("targetX", "0"));
                node.targetY = Integer.parseInt(p.getProperty("targetY", "0"));
                node.targetZ = Integer.parseInt(p.getProperty("targetZ", "0"));
                node.restockState = Integer.parseInt(p.getProperty("restockState", "0"));
                node.restockStatus = p.getProperty("restockStatus", "");
                node.hasActiveChest = Boolean.parseBoolean(p.getProperty("hasActiveChest", "false"));
                node.chestX = Integer.parseInt(p.getProperty("chestX", "0"));
                node.chestY = Integer.parseInt(p.getProperty("chestY", "0"));
                node.chestZ = Integer.parseInt(p.getProperty("chestZ", "0"));
                node.hasSupplyPos = Boolean.parseBoolean(p.getProperty("hasSupplyPos", "false"));
                node.supplyX = Integer.parseInt(p.getProperty("supplyX", "0"));
                node.supplyY = Integer.parseInt(p.getProperty("supplyY", "0"));
                node.supplyZ = Integer.parseInt(p.getProperty("supplyZ", "0"));
                node.supplyRadius = Integer.parseInt(p.getProperty("supplyRadius", "6"));
                node.stallTicks = Integer.parseInt(p.getProperty("stallTicks", "0"));
                node.stallReason = p.getProperty("stallReason", "");
                node.captchaAlert = Boolean.parseBoolean(p.getProperty("captchaAlert", "false"));
                node.captchaTitle = p.getProperty("captchaTitle", "");
                node.roleMode = Integer.parseInt(p.getProperty("roleMode", "0"));
                node.squadIndex = Integer.parseInt(p.getProperty("squadIndex", "0"));
                node.squadTotal = Integer.parseInt(p.getProperty("squadTotal", "1"));
                node.timestamp = ts;
                m.put(node.port, node);
                seenPorts.add(node.port);
            } catch (Throwable ignored) {}
        }
        for (Integer k : new ArrayList<>(m.keySet())) {
            if (!seenPorts.contains(k)) {
                m.remove(k);
            }
        }
    }

    public static List<PeerNode> getAllClusterNodesSorted() {
        long now = System.currentTimeMillis();
        if (now - h >= 400L) {
            try {
                if (!d.exists()) d.mkdirs();
                q(now);
                u(now);
            } catch (Throwable ignored) {}
            h = now;
        }
        List<PeerNode> list = new ArrayList<>(m.values());
        Collections.sort(list, new Comparator<PeerNode>() {
            @Override
            public int compare(PeerNode a, PeerNode b) {
                return Integer.compare(a.port, b.port);
            }
        });
        return list;
    }

    public static List<PeerNode> getSameBlueprintCoopPeers(boolean includeSelf) {
        List<PeerNode> result = new ArrayList<>();
        SchematicWorld sw = ClientProxy.schematic;
        if (sw == null) return result;
        int myPort = OptiFineRenderExt.activeWebPort;
        String myBp = OptiFineRenderExt.currentBlueprintName;
        int bx = sw.position.field_177962_a;
        int by = sw.position.field_177960_b;
        int bz = sw.position.field_177961_c;

        for (PeerNode node : m.values()) {
            if (!includeSelf && node.port == myPort) continue;
            if (node.loaded && node.blueprintName.equals(myBp)
                    && node.baseX == bx && node.baseY == by && node.baseZ == bz) {
                result.add(node);
            }
        }
        Collections.sort(result, new Comparator<PeerNode>() {
            @Override
            public int compare(PeerNode a, PeerNode b) {
                return Integer.compare(a.port, b.port);
            }
        });
        return result;
    }

    /**
     * Returns [0-based squadIndex, squadTotal] for the current instance among all bots building the same blueprint at the same coordinates.
     */
    public static int[] getMyCoopSquadAssignment() {
        if (!coopPartitionEnabled) {
            return new int[]{0, 1};
        }
        if (manualPartitionTotal > 1 && manualPartitionIndex >= 1 && manualPartitionIndex <= manualPartitionTotal) {
            return new int[]{manualPartitionIndex - 1, manualPartitionTotal};
        }
        List<PeerNode> squad = getSameBlueprintCoopPeers(true);
        if (squad.size() <= 1) {
            return new int[]{0, 1};
        }
        int myPort = OptiFineRenderExt.activeWebPort;
        for (int i = 0; i < squad.size(); i++) {
            if (squad.get(i).port == myPort) {
                return new int[]{i, squad.size()};
            }
        }
        return new int[]{0, squad.size()};
    }

    /**
     * Calculates cooperative score adjustment for `realPos` (wx, wy, wz):
     * - Returns >= 50000.0D if `realPos` is currently locked/targeted by another peer so we never fight for the same block!
     * - Adds +3500.0D if `realPos` is outside our assigned sector slice (so we finish our own sector slice first, then automatically help teammates!).
     * - Adds gentle spatial repulsion from teammates so bots naturally spread out.
     */
    public static double getCoopTaskScorePenalty(BlockPos realPos, int wx, int wz, int width, int length) {
        List<PeerNode> peers = getSameBlueprintCoopPeers(false);
        if (peers.isEmpty()) {
            return 0.0D;
        }
        double penalty = 0.0D;
        int rx = realPos.func_177958_n();
        int ry = realPos.func_177956_o();
        int rz = realPos.func_177952_p();

        // 1. Check if any peer is already targeting this exact block (or within 1 block horizontally on the same layer)
        for (PeerNode peer : peers) {
            if (peer.hasTarget && peer.targetY == ry) {
                int dx = Math.abs(peer.targetX - rx);
                int dz = Math.abs(peer.targetZ - rz);
                if (dx == 0 && dz == 0) {
                    return 80000.0D; // Hard claim by teammate
                }
                if (dx <= 1 && dz <= 1) {
                    penalty += 1200.0D; // Adjacent to teammate's active target
                }
            }
            // Gentle distance repulsion from peer's current body position so bots don't crowd together
            if (peer.inWorld) {
                double dSq = (peer.px - rx) * (peer.px - rx) + (peer.pz - rz) * (peer.pz - rz);
                if (dSq < 16.0D) {
                    penalty += (16.0D - dSq) * 18.0D;
                }
            }
        }

        // 2. Sector / Stripe Partitioning (along the longer horizontal axis of the blueprint)
        int[] sq = getMyCoopSquadAssignment();
        int myIdx = sq[0];
        int total = sq[1];
        if (total > 1) {
            int coord = (width >= length) ? wx : wz;
            int span = Math.max(1, (width >= length) ? width : length);
            int sliceIndex = Math.min(total - 1, (coord * total) / span);
            if (sliceIndex != myIdx) {
                // Soft sector boundary: build our own slice first, and once our slice on this layer is done, seamlessly assist other slices!
                penalty += 3500.0D + Math.abs(sliceIndex - myIdx) * 400.0D;
            }
        }
        return penalty;
    }

    public static boolean isBlockClaimedByTeammate(BlockPos realPos) {
        List<PeerNode> peers = getSameBlueprintCoopPeers(false);
        if (peers.isEmpty()) return false;
        for (PeerNode peer : peers) {
            if (peer.hasTarget && peer.targetX == realPos.func_177958_n()
                    && peer.targetY == realPos.func_177956_o()
                    && peer.targetZ == realPos.func_177952_p()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Prevents placing a block on top of ANY teammate or other player entity in the world!
     */
    public static boolean intersectsAnyTeammateOrOtherPlayer(World world, EntityPlayerSP self, BlockPos pos) {
        int bx = pos.func_177958_n();
        int by = pos.func_177956_o();
        int bz = pos.func_177952_p();

        // 1. Check live peer coordinates from cluster heartbeat
        int myPort = OptiFineRenderExt.activeWebPort;
        for (PeerNode peer : m.values()) {
            if (peer.port == myPort || !peer.inWorld) continue;
            if ((peer.px + 0.45D > bx && peer.px - 0.45D < bx + 1.0D)
                    && (peer.py + 1.90D > by && peer.py - 0.05D < by + 1.0D)
                    && (peer.pz + 0.45D > bz && peer.pz - 0.45D < bz + 1.0D)) {
                return true;
            }
        }

        // 2. Check actual EntityPlayer instances in the client world
        if (world != null && world.field_73010_i != null) {
            for (EntityPlayer ep : world.field_73010_i) {
                if (ep == null || ep == self || ep.field_70128_L) continue;
                if ((ep.field_70165_t + 0.45D > bx && ep.field_70165_t - 0.45D < bx + 1.0D)
                        && (ep.field_70163_u + 1.90D > by && ep.field_70163_u - 0.05D < by + 1.0D)
                        && (ep.field_70161_v + 0.45D > bz && ep.field_70161_v - 0.45D < bz + 1.0D)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Checks if a Supply Zone chest (or its double-chest partner) is currently being accessed by another bot on this machine.
     */
    public static boolean isChestBusyByTeammate(BlockPos chestPos) {
        if (chestPos == null) return false;
        int myPort = OptiFineRenderExt.activeWebPort;
        for (PeerNode peer : m.values()) {
            if (peer.port == myPort || !peer.hasActiveChest) continue;
            int dx = Math.abs(peer.chestX - chestPos.func_177958_n());
            int dy = Math.abs(peer.chestY - chestPos.func_177956_o());
            int dz = Math.abs(peer.chestZ - chestPos.func_177952_p());
            if (dy == 0 && (dx + dz) <= 1) {
                return true;
            }
        }
        return false;
    }

    // =========================================================================
    // Shared Supply Zone Chest Memory Index across all bots on the same machine
    // =========================================================================
    public static void publishSharedChestMemory(Map<BlockPos, Map<String, Integer>> localMemory) {
        if (localMemory == null || localMemory.isEmpty()) return;
        try {
            if (!d.exists()) d.mkdirs();
            Map<BlockPos, Map<String, Integer>> merged = new HashMap<>();
            if (g.exists()) {
                x(merged);
            }
            merged.putAll(localMemory);

            File tmp = new File(d, "shared_chests.tmp");
            try (OutputStreamWriter w = new OutputStreamWriter(new FileOutputStream(tmp), StandardCharsets.UTF_8)) {
                for (Map.Entry<BlockPos, Map<String, Integer>> e : merged.entrySet()) {
                    BlockPos p = e.getKey();
                    Map<String, Integer> items = e.getValue();
                    if (p == null || items == null) continue;
                    StringBuilder sb = new StringBuilder();
                    sb.append(p.func_177958_n()).append(",").append(p.func_177956_o()).append(",").append(p.func_177952_p()).append("\t");
                    boolean first = true;
                    for (Map.Entry<String, Integer> ie : items.entrySet()) {
                        if (ie.getValue() == null || ie.getValue().intValue() <= 0) continue;
                        if (!first) sb.append(";");
                        first = false;
                        sb.append(ie.getKey()).append("=").append(ie.getValue().intValue());
                    }
                    sb.append("\n");
                    w.write(sb.toString());
                }
            }
            if (g.exists()) {
                g.delete();
            }
            tmp.renameTo(g);
            l = g.lastModified();
        } catch (Throwable ignored) {}
    }

    private static void v(long now) {
        if (now - j < 1500L) return;
        j = now;
        try {
            if (!g.exists()) return;
            long mod = g.lastModified();
            if (mod <= l) return;
            l = mod;
            x(SchematicPrinter.chestContentMemory);
        } catch (Throwable ignored) {}
    }

    private static void x(Map<BlockPos, Map<String, Integer>> targetMap) {
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(g), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                int tab = line.indexOf('\t');
                String coordPart = (tab >= 0) ? line.substring(0, tab) : line;
                String itemsPart = (tab >= 0 && tab + 1 < line.length()) ? line.substring(tab + 1) : "";
                String[] xyz = coordPart.split(",");
                if (xyz.length != 3) continue;
                BlockPos pos = new BlockPos(Integer.parseInt(xyz[0]), Integer.parseInt(xyz[1]), Integer.parseInt(xyz[2]));
                Map<String, Integer> map = new HashMap<>();
                if (!itemsPart.isEmpty()) {
                    for (String kv : itemsPart.split(";")) {
                        int eq = kv.indexOf('=');
                        if (eq > 0) {
                            map.put(kv.substring(0, eq), Integer.parseInt(kv.substring(eq + 1)));
                        }
                    }
                }
                if (!targetMap.containsKey(pos)) {
                    targetMap.put(pos, map);
                }
            }
        } catch (Throwable ignored) {}
    }

    // =========================================================================
    // Cross-Port Cluster Action Dispatcher (Control all bots from a single web page!)
    // =========================================================================
    public static String forwardActionToPort(int port, String queryString) {
        try {
            // When a web token is configured (-Dmcproj.web.token), peer instances on this
            // machine share it, so forward it along to keep cluster dispatch working.
            String token = System.getProperty("mcproj.web.token");
            String extra = (token != null && !token.isEmpty())
                ? "&token=" + URLEncoder.encode(token, "UTF-8") : "";
            URL url = new URL("http://127.0.0.1:" + port + "/action?" + queryString + extra);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(1200);
            conn.setReadTimeout(2000);
            int code = conn.getResponseCode();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
                return sb.toString();
            }
        } catch (Throwable t) {
            return "{\"ok\":false,\"port\":" + port + ",\"error\":\"" + t.getMessage() + "\"}";
        }
    }

    public static String dispatchClusterAction(String targetSpec, String actionQuery) {
        List<PeerNode> nodes = getAllClusterNodesSorted();
        List<Integer> targetPorts = new ArrayList<>();
        if ("all".equalsIgnoreCase(targetSpec) || "*".equals(targetSpec)) {
            for (PeerNode n : nodes) targetPorts.add(n.port);
        } else if ("others".equalsIgnoreCase(targetSpec)) {
            for (PeerNode n : nodes) {
                if (n.port != OptiFineRenderExt.activeWebPort) targetPorts.add(n.port);
            }
        } else {
            for (String part : targetSpec.split(",")) {
                try {
                    targetPorts.add(Integer.parseInt(part.trim()));
                } catch (Throwable ignored) {}
            }
        }

        StringBuilder sb = new StringBuilder("{\"ok\":true,\"dispatched\":[");
        boolean first = true;
        for (int port : targetPorts) {
            if (!first) sb.append(",");
            first = false;
            String res = forwardActionToPort(port, actionQuery);
            sb.append("{\"port\":").append(port).append(",\"result\":").append(res != null && res.startsWith("{") ? res : "\"ok\"").append("}");
        }
        sb.append("]}");
        return sb.toString();
    }

    /**
     * One-click Cooperative Sync: Broadcasts the current bot's loaded blueprint name, exact world (X,Y,Z),
     * and Supply Zone coordinates to all other online bots on this machine so they immediately join cooperative building!
     */
    public static String syncCurrentBlueprintAndSupplyToAllPeers(boolean autoStartPrinting) {
        SchematicWorld sw = ClientProxy.schematic;
        if (sw == null || OptiFineRenderExt.currentBlueprintName == null || OptiFineRenderExt.currentBlueprintName.isEmpty()) {
            return "{\"ok\":false,\"reason\":\"当前主控号尚未加载任何蓝图\"}";
        }
        try {
            String encFile = URLEncoder.encode(OptiFineRenderExt.currentBlueprintName, "UTF-8");
            int bx = sw.position.field_177962_a;
            int by = sw.position.field_177960_b;
            int bz = sw.position.field_177961_c;

            List<PeerNode> nodes = getAllClusterNodesSorted();
            int myPort = OptiFineRenderExt.activeWebPort;
            int synced = 0;
            for (PeerNode n : nodes) {
                if (n.port == myPort) continue;
                forwardActionToPort(n.port, "cmd=load_at&file=" + encFile + "&x=" + bx + "&y=" + by + "&z=" + bz);
                if (SchematicPrinter.hasSupplyPos) {
                    forwardActionToPort(n.port, "cmd=set_supply&x=" + SchematicPrinter.supplyX + "&y=" + SchematicPrinter.supplyY + "&z=" + SchematicPrinter.supplyZ + "&r=" + SchematicPrinter.supplyRadius);
                }
                if (autoStartPrinting) {
                    forwardActionToPort(n.port, "cmd=printer_on");
                }
                synced++;
            }
            if (autoStartPrinting) {
                SchematicPrinter.INSTANCE.setPrinting(true);
            }
            SilentLogger.extLog("[Cluster] Synced blueprint " + OptiFineRenderExt.currentBlueprintName + " at (" + bx + "," + by + "," + bz + ") to " + synced + " peer bots");
            return "{\"ok\":true,\"syncedPeers\":" + synced + ",\"blueprint\":\"" + OptiFineRenderExt.currentBlueprintName.replace("\"", "\\\"") + "\"}";
        } catch (Throwable t) {
            return "{\"ok\":false,\"reason\":\"" + t.getMessage() + "\"}";
        }
    }
}
