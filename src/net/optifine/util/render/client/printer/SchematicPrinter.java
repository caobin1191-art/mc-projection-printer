package net.optifine.util.render.client.printer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.Set;
import net.optifine.util.core.reference.SilentLogger;
import net.minecraft.block.Block;
import net.minecraft.block.BlockChest;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockDirectional;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.BlockLog;
import net.minecraft.block.BlockObserver;
import net.minecraft.block.BlockQuartz;
import net.minecraft.block.BlockShulkerBox;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.inventory.GuiChest;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBucket;
import net.minecraft.item.ItemHoe;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.client.CPacketEntityAction;
import net.minecraft.network.play.client.CPacketPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fluids.BlockFluidBase;
import net.optifine.util.core.util.math.BlockPosHelper;
import net.optifine.util.core.util.math.MBlockPos;
import net.optifine.util.render.block.state.BlockStateHelper;
import net.optifine.util.render.client.printer.nbtsync.NBTSync;
import net.optifine.util.render.client.printer.nbtsync.SyncRegistry;
import net.optifine.util.render.client.printer.registry.PlacementData;
import net.optifine.util.render.client.printer.registry.PlacementRegistry;
import net.optifine.util.render.client.util.BlockStateToItemStack;
import net.optifine.util.render.client.world.SchematicWorld;
import net.optifine.util.render.handler.ConfigurationHandler;
import net.optifine.util.render.proxy.ClientProxy;

public class SchematicPrinter {
    public static final SchematicPrinter INSTANCE = new SchematicPrinter();

    private final Minecraft minecraft = Minecraft.func_71410_x();
    private final Random c = new Random();

    private boolean isEnabled = true;
    private boolean isPrinting = false;
    private boolean isSneaking = false;

    // Anti-cheat & survival farm automation switches (configurable via :18766 web console)
    public static volatile boolean silentRotation = true;
    public static volatile boolean autoRotateDirectional = true;
    public static volatile boolean autoHoe = true;
    public static volatile boolean autoPlant = true;
    public static volatile boolean autoWater = true;
    public static volatile boolean autoWalk = true;
    public static volatile boolean autoBridge = true;

    // Web-only projection switch: when true, client-side 3D rendering is completely hidden while web projection & printer continue working
    public static volatile boolean webOnlyProjection = false;

    // Supply Zone (补充区) automatic restock configuration & state machine
    public static volatile boolean autoRestock = true;
    public static volatile boolean hasSupplyPos = false;
    public static volatile int supplyX = 0;
    public static volatile int supplyY = 64;
    public static volatile int supplyZ = 0;
    public static volatile int supplyRadius = 6;

    public static final int RESTOCK_IDLE = 0;
    public static final int RESTOCK_TO_SUPPLY = 1;
    public static final int RESTOCK_LOOTING = 2;
    public static final int RESTOCK_RETURNING = 3;

    public static volatile int restockState = RESTOCK_IDLE;
    public static volatile String restockStatus = "待命 (可在网页设补充区)";
    public static volatile BlockPos currentTargetPos = null;

    // Server Anti-Cheat Chest Captcha ("请选择 任意物品 完成验证") 0ms Emergency Fuse & Alert
    public static volatile boolean captchaAlertActive = false;
    public static volatile String captchaAlertTitle = "";
    public static volatile int captchaTriggerCount = 0;
    private long h = 0L;
    private int j = 0;
    private int l = 0;
    private boolean m = false;

    // Built-in Stall Watchdog & 3D A* Pathfinding / Unstick State (BUG-06, BUG-07, BUG-08)
    public static volatile int stallTicks = 0;
    public static volatile String stallReason = "正常";
    public volatile String navStatus = "待命";
    public static volatile long lastProgressTimeMs = System.currentTimeMillis();
    private double n = 0.0D;
    private double q = 0.0D;
    private double u = 0.0D;
    private int v = 0;
    private float w = 0.0F;
    private static volatile int aa = 0;
    private BlockPos ab = null;
    private final Map<BlockPos, Integer> ac = new HashMap<>();
    private final Map<BlockPos, Integer> ad = new HashMap<>();
    private List<BlockPos> ae = new ArrayList<>();
    private BlockPos af = null;
    private int ag = 0;
    private BlockPos ah = null;
    private static volatile int ai = 0;
    private BlockPos aj = null;
    private BlockPos ak = null;
    private int al = 0;
    private int am = 0;
    private int ao = 0;

    private BlockPos ap = null;
    // Persistent Chest Content Memory Index: BlockPos -> (MaterialKey -> RemainingCount)
    public static final Map<BlockPos, Map<String, Integer>> chestContentMemory = new java.util.concurrent.ConcurrentHashMap<>();
    // Per-trip visited chests and O(1) smart quota ledger (MaterialKey -> RemainingItemsToFetchThisTrip)
    private final Set<BlockPos> aq = new HashSet<>();
    private final Map<String, Integer> ar = new HashMap<>();
    private String au = "";
    private boolean av = false;
    private BlockPos currentTargetChest = null;
    private int aw = 0;
    private int ax = 0;
    private int ay = 0;
    private String az = "";

    private SchematicWorld schematic = null;
    private byte[][][] timeout = null;
    private HashMap<BlockPos, Integer> syncBlacklist = new HashMap<>();

    public boolean isEnabled() {
        return this.isEnabled;
    }

    public void setEnabled(boolean isEnabled) {
        this.isEnabled = isEnabled;
    }

    public boolean togglePrinting() {
        this.isPrinting = !this.isPrinting && this.schematic != null;
        if (this.isPrinting) {
            clearCaptchaAlert();
        } else {
            dk(this.minecraft.field_71439_g, false);
            restockState = RESTOCK_IDLE;
        }
        return this.isPrinting;
    }

    public boolean isPrinting() {
        return this.isPrinting;
    }

    public void setPrinting(boolean isPrinting) {
        this.isPrinting = isPrinting;
        if (this.isPrinting) {
            clearCaptchaAlert();
        } else {
            dk(this.minecraft.field_71439_g, false);
            restockState = RESTOCK_IDLE;
        }
    }

    public boolean isContainerGuiOpen(EntityPlayerSP player) {
        if (this.minecraft.field_71462_r instanceof GuiContainer) {
            return true;
        }
        return player != null && player.field_71070_bA != null && player.field_71070_bA != player.field_71069_bz;
    }

    public static void clearCaptchaAlert() {
        captchaAlertActive = false;
        captchaAlertTitle = "";
        if (restockStatus != null && restockStatus.startsWith("🚨")) {
            restockStatus = hasSupplyPos
                ? String.format("已解除验证警报 | 补充区 (%d, %d, %d)", supplyX, supplyY, supplyZ)
                : "已解除验证警报，可恢复建造";
        }
    }

    // =========================================================================
    // Server Chest Captcha ("请选择 任意物品 完成验证") 0ms Detector & Emergency Fuse
    // =========================================================================
    public boolean checkServerCaptchaAndGuiGuard(WorldClient world, EntityPlayerSP player) {
        if (player == null) return false;
        Container open = player.field_71070_bA;
        boolean isChestGui = (this.minecraft.field_71462_r instanceof GuiChest) || (open instanceof ContainerChest);

        if (isChestGui) {
            String rawTitle = "";
            int containerSlots = 0;
            boolean allContainerSlotsEmpty = true;
            try {
                if (open instanceof ContainerChest) {
                    IInventory lower = ((ContainerChest) open).func_85151_d();
                    if (lower != null) {
                        if (lower.func_145748_c_() != null) {
                            rawTitle = lower.func_145748_c_().func_150260_c();
                        }
                        if ((rawTitle == null || rawTitle.isEmpty()) && lower.func_70005_c_() != null) {
                            rawTitle = lower.func_70005_c_();
                        }
                    }
                } else if (this.minecraft.field_71462_r instanceof GuiChest) {
                    GuiChest gc = (GuiChest) this.minecraft.field_71462_r;
                    if (gc.field_147015_w != null && gc.field_147015_w.func_145748_c_() != null) {
                        rawTitle = gc.field_147015_w.func_145748_c_().func_150260_c();
                    }
                }
                if (open != null && open != player.field_71069_bz) {
                    containerSlots = Math.max(0, open.field_75151_b.size() - 36);
                    for (int i = 0; i < containerSlots; i++) {
                        Slot s = open.func_75139_a(i);
                        if (s != null && s.func_75216_d() && !s.func_75211_c().func_190926_b()) {
                            allContainerSlotsEmpty = false;
                            break;
                        }
                    }
                }
            } catch (Throwable ignored) {}

            String cleanTitle = (rawTitle != null) ? rawTitle.replaceAll("§.", "").trim() : "";

            if (!m) {
                long now = System.currentTimeMillis();
                if (now - h <= 8000L) {
                    j++;
                } else {
                    j = 1;
                }
                h = now;
                l = 0;
                m = true;
            }
            l++;

            // Rule 1: Title matches a server captcha chest - 0ms instant fuse!
            boolean titleMatch = cleanTitle.contains("请选择")
                || cleanTitle.contains("完成验证")
                || cleanTitle.contains("任意物品")
                || cleanTitle.contains("人机")
                || cleanTitle.contains("验证");

            // Rule 2: Rapid server-forced reopen (>= 3 times within 8s) of a 27-slot chest that remains completely empty
            // even after 10 ticks (0.5s) of waiting for SPacketWindowItems sync! (Never triggers on ShulkerBox or normal chests!)
            boolean isShulker = (open != null && open.getClass().getSimpleName().contains("Shulker"))
                || cleanTitle.contains("潜影盒") || cleanTitle.toLowerCase().contains("shulker");
            boolean rapidEmptyMatch = (!isShulker
                && l >= 10
                && containerSlots == 27
                && allContainerSlotsEmpty
                && j >= 3);

            if (titleMatch || rapidEmptyMatch) {
                if (!captchaAlertActive) {
                    captchaTriggerCount++;
                    SilentLogger.extLog("[CaptchaFuse] Triggered! title='" + cleanTitle + "' titleMatch=" + titleMatch + " rapidEmptyMatch=" + rapidEmptyMatch);
                }
                captchaAlertActive = true;
                captchaAlertTitle = cleanTitle.isEmpty() ? "请选择 任意物品 完成验证" : cleanTitle;
                this.isPrinting = false;
                restockState = RESTOCK_IDLE;
                currentTargetChest = null;
                dk(player, false);
                // Immediately freeze horizontal velocity so server doesn't reset the captcha window due to player movement!
                player.field_70159_w = 0.0D;
                player.field_70179_y = 0.0D;
                restockStatus = String.format("🚨 紧急熔断：检测到人机验证箱【%s】！已停止一切自动操作，请切回游戏手动放1件物品进箱子！", captchaAlertTitle);
                return true;
            }
        } else {
            m = false;
            l = 0;
        }

        return captchaAlertActive;
    }

    public SchematicWorld getSchematic() {
        return this.schematic;
    }

    public void setSchematic(SchematicWorld schematic) {
        this.isPrinting = false;
        this.schematic = schematic;
        restockState = RESTOCK_IDLE;
        currentTargetPos = null;
        refresh();
    }

    public void refresh() {
        if (this.schematic != null) {
            this.timeout = new byte[this.schematic.getWidth()][this.schematic.func_72800_K()][this.schematic.getLength()];
        } else {
            this.timeout = null;
        }
        this.syncBlacklist.clear();
    }

    public static void setSupplyZone(int x, int y, int z, int radius) {
        if (supplyX != x || supplyY != y || supplyZ != z || supplyRadius != radius) {
            chestContentMemory.clear();
        }
        supplyX = x;
        supplyY = y;
        supplyZ = z;
        supplyRadius = MathHelper.func_76125_a(radius, 2, 16);
        hasSupplyPos = true;
        restockStatus = String.format("已设补充区 (%d, %d, %d) 半径%d格 (已启用箱子记忆索引)", supplyX, supplyY, supplyZ, supplyRadius);
    }

    public void startManualRestock(EntityPlayerSP player) {
        if (!hasSupplyPos || player == null) {
            restockStatus = "请先设置补充区坐标！";
            return;
        }
        ap = new BlockPos(player.field_70165_t, player.field_70163_u, player.field_70161_v);
        aq.clear();
        currentTargetChest = null;
        av = false;
        aw = 0;
        ax = 0;
        am = 0;
        ao = 0;
        v = 0;
        ae.clear();
        ce(this.minecraft.field_71441_e, player, "");
        restockState = RESTOCK_TO_SUPPLY;
        restockStatus = String.format("手动触发：正在前往补充区 (%d, %d, %d) (已缓存%d个箱子索引)...", supplyX, supplyY, supplyZ, chestContentMemory.size());
        SilentLogger.extLog("[Restock] Manual restock started towards (" + supplyX + "," + supplyY + "," + supplyZ + ")");
    }

    public void cancelRestock(EntityPlayerSP player) {
        cancelRestockWithReason(player, "已取消补货 (手动中止)");
    }

    public void cancelRestockWithReason(EntityPlayerSP player, String reasonMsg) {
        if (player != null && player.field_71070_bA != null && player.field_71070_bA != player.field_71069_bz) {
            player.func_71053_j();
        }
        restockState = RESTOCK_IDLE;
        am = 0;
        ao = 0;
        v = 0;
        ae.clear();
        aq.clear();
        ar.clear();
        currentTargetChest = null;
        restockStatus = (reasonMsg != null && !reasonMsg.isEmpty())
            ? reasonMsg
            : (hasSupplyPos
                ? String.format("已取消补货 | 补充区 (%d, %d, %d) [已索引%d箱]", supplyX, supplyY, supplyZ, chestContentMemory.size())
                : "已取消补货 (未设补充区)");
        SilentLogger.extLog("[Restock] Cancelled: " + restockStatus);
    }

    private void ba(BlockPos pos) {
        if (pos == null) return;
        int fails = ad.getOrDefault(pos, 0) + 1;
        ad.put(pos, fails);
        // 1st failure: cool down 15s (300t); 2nd+ failure: dead-corner block, skip for 20 min (24000t) so it never blocks floor promotion!
        int cd = (fails >= 2) ? 24000 : 300;
        ac.put(pos, cd);
        ai = 0;
        al = 0;
    }

    public static void recordProgress(String actionDesc) {
        stallTicks = 0;
        aa = 0;
        ai = 0;
        stallReason = "正常 (" + actionDesc + ")";
        lastProgressTimeMs = System.currentTimeMillis();
    }

    private void bb(EntityPlayerSP player, String missingItemDesc) {
        if (!autoRestock || !hasSupplyPos || player == null) {
            return;
        }
        if (restockState != RESTOCK_IDLE || ay > 0) {
            return;
        }
        ap = new BlockPos(player.field_70165_t, player.field_70163_u, player.field_70161_v);
        aq.clear();
        currentTargetChest = null;
        av = false;
        aw = 0;
        ax = 0;
        am = 0;
        ao = 0;
        v = 0;
        ae.clear();
        az = missingItemDesc != null ? missingItemDesc : "建造材料";
        ce(this.minecraft.field_71441_e, player, au);
        restockState = RESTOCK_TO_SUPPLY;
        restockStatus = String.format("缺[%s] -> 直奔补充区 (%d, %d, %d) [记忆表已索引%d箱]...", az, supplyX, supplyY, supplyZ, chestContentMemory.size());
        SilentLogger.extLog("[Restock] Auto-triggered for missing [" + az + "] key=" + au);
    }

    // =========================================================================
    // Auto-Walk 3D A* Pathfinding, Water Escape, Watchdog & Restock State Machine
    // =========================================================================
    public BlockPos getCurrentTargetChest() {
        return this.currentTargetChest;
    }

    public void tickAutoWalk(WorldClient world, EntityPlayerSP player) {
        ClusterCoordinator.tickClusterHeartbeat(world, player);
        if (ay > 0) {
            ay--;
        }
        if (ag > 0) {
            ag--;
        }
        if (ai > 0) {
            ai--;
        }
        if (al > 0) {
            al--;
        }
        if (!ac.isEmpty()) {
            Iterator<Map.Entry<BlockPos, Integer>> it = ac.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<BlockPos, Integer> e = it.next();
                int rem = e.getValue().intValue() - 1;
                if (rem <= 0) it.remove();
                else e.setValue(rem);
            }
        }
        if (world == null || player == null) {
            return;
        }
        // 0ms check for server anti-cheat chest captcha ("请选择 任意物品 完成验证")
        if (checkServerCaptchaAndGuiGuard(world, player)) {
            stallReason = "触发服务器箱子人机验证";
            return;
        }
        if (this.schematic == null) {
            return;
        }

        // Built-in Stall Watchdog & Self-Healing Recovery (BUG-08)
        if (this.isPrinting || restockState != RESTOCK_IDLE) {
            if (isContainerGuiOpen(player) && restockState == RESTOCK_IDLE) {
                // Player manually opened inventory/shulker/chest: pause watchdog timer so it never auto-stops!
                stallReason = "玩家手动打开容器界面中，暂停等待";
            } else {
                stallTicks++;
            }
            if (stallTicks >= 80 && stallTicks % 20 == 0) {
                if (bc(world, player)) {
                    stallReason = "涉水脱困上浮中";
                } else if (restockState != RESTOCK_IDLE) {
                    stallReason = "补货途中 (" + restockStatus + ")";
                } else {
                    String miss = cf(world, player);
                    if (miss != null) {
                        stallReason = "缺材料[" + miss + "]" + (hasSupplyPos ? " (准备前往补充区)" : " (未设置补充区)");
                    } else if (v > 10) {
                        stallReason = "寻路绕障脱困中 (stuckTicks=" + v + ")";
                    } else {
                        stallReason = "正在寻路接近下一个建造点";
                    }
                }
            }
            // Self-healing recovery after 400 ticks (20s) of zero block placement:
            // Instead of permanently shutting off isPrinting, blacklist current unreachable target, reset A*, or trigger restock!
            if (stallTicks >= 400) {
                SilentLogger.extLog("[Watchdog] Self-healing recovery after 400 stall ticks: reason=" + stallReason + " target=" + currentTargetPos);
                ae.clear();
                ag = 0;
                v = 0;
                if (currentTargetPos != null && restockState == RESTOCK_IDLE) {
                    ba(currentTargetPos);
                }
                if (restockState != RESTOCK_IDLE && ao > 900) {
                    cancelRestockWithReason(player, "⚠️ 补货超时自愈：已重置补货路径，稍后自动重试");
                    ay = 60;
                }
                stallTicks = 0;
                stallReason = "看门狗自愈切换目标中";
            }
        } else {
            stallTicks = 0;
            stallReason = "待命";
        }

        // Allow manual restock to run even if printer is paused, or automatic restock while printing
        if (restockState != RESTOCK_IDLE) {
            if (player.field_70138_W < 1.0F) {
                player.field_70138_W = 1.05F;
            }
            bt(world, player);
            return;
        }

        if (!this.isPrinting) {
            return;
        }
        // Only pause when an actual Container GUI (Inventory, Chest, ShulkerBox) is open!
        // Do NOT pause when GuiIngameMenu (ESC pause screen when alt-tabbed to the browser) or GuiChat is open!
        if (isContainerGuiOpen(player)) {
            return;
        }

        // Enable 1.25-block smooth step-up so player effortlessly climbs full blocks, slabs, stairs, and 1.0625-block farmland ledges!
        if (player.field_70138_W < 1.25F) {
            player.field_70138_W = 1.25F;
        }
        // If player is manually holding WASD movement keys, yield to manual control for this tick
        if (player.field_71158_b != null && (Math.abs(player.field_71158_b.field_192832_b) > 0.01F || Math.abs(player.field_71158_b.field_78902_a) > 0.01F)) {
            v = 0;
            return;
        }

        // Always help player swim & climb out if currently submerged in a water trench (BUG-06)
        if (bc(world, player)) {
            bd(world, player);
        }

        // Check if we are out of the material required by the nearest pending task
        if (autoRestock && hasSupplyPos && ay <= 0) {
            String missing = cf(world, player);
            if (missing != null) {
                bb(player, missing);
                if (restockState != RESTOCK_IDLE) {
                    return;
                }
            }
        }

        if (!autoWalk) {
            return;
        }

        BlockPos target = cm(world, player);
        currentTargetPos = target;
        if (target == null) {
            return;
        }

        // Critical Anti-Self-Trap Logic: If the player is currently standing INSIDE the target block's space,
        // move the player 1.8 blocks away to an adjacent safe block so the target block can be placed!
        if (cq(player, target) || cr(world, player, target)) {
            BlockPos stepAway = bf(world, player, target);
            if (stepAway != null) {
                bs(world, player, stepAway, 0.35D, false);
                return;
            }
        }

        bs(world, player, target, 1.8D, false);
    }

    // =========================================================================
    // Smart 3D A* Pathfinding + Water Climb-Out + 3-Tier Unstick Engine
    // =========================================================================
    private boolean bc(World world, EntityPlayerSP player) {
        if (player.func_70090_H() || player.func_180799_ab()) {
            return true;
        }
        if (world == null) return false;
        BlockPos p0 = new BlockPos(player.field_70165_t, player.field_70163_u + 0.1D, player.field_70161_v);
        Block b0 = world.func_180495_p(p0).func_177230_c();
        return (b0 instanceof BlockLiquid) || (b0 instanceof BlockFluidBase);
    }

    private void bd(WorldClient world, EntityPlayerSP player) {
        player.field_70138_W = 1.25F;
        // Continuous buoyancy + extra boost when touching trench wall so player effortlessly steps onto farmland/stone bank!
        if (player.field_70123_F) {
            player.field_70181_x = 0.42D;
        } else if (player.field_70181_x < 0.28D) {
            player.field_70181_x = 0.28D;
        }
    }

    private BlockPos bf(WorldClient world, EntityPlayerSP player, BlockPos target) {
        BlockPos best = null;
        double bestScore = Double.MAX_VALUE;
        for (int dy = 0; dy <= 1; dy++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dx = -2; dx <= 2; dx++) {
                    if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1 && (dx == 0 && dz == 0)) continue;
                    BlockPos cand = target.func_177982_a(dx, dy, dz);
                    if (cand.equals(target) || cand.equals(target.func_177984_a())) continue;
                    double distToTargetSq = cand.func_177951_i(target);
                    if (distToTargetSq < 1.8D || distToTargetSq > 9.0D) continue;
                    if (!bo(world, cand)) continue;
                    if (bg(world, cand, target)) continue;
                    double score = player.func_174831_c(cand) + (bl(world, cand) ? 8.0D : 0.0D);
                    if (score < bestScore) {
                        bestScore = score;
                        best = cand;
                    }
                }
            }
        }
        return best != null ? best : target.func_177982_a(2, 0, 0);
    }

    // =========================================================================
    // Projected Target Under-Column Guard & Staircase Climbing Support
    // Rule: Player IS allowed to walk/pass through any passable Y level under the building,
    //       but MUST NEVER choose a position directly underneath an unplaced projected target block as a destination goal!
    // =========================================================================
    private boolean bg(World world, BlockPos standPos, BlockPos currentTarget) {
        if (this.schematic == null || standPos == null || currentTarget == null) return false;
        int x = standPos.func_177958_n();
        int y = standPos.func_177956_o();
        int z = standPos.func_177952_p();
        int targetX = currentTarget.func_177958_n();
        int targetY = currentTarget.func_177956_o();
        int targetZ = currentTarget.func_177952_p();

        // Only positions strictly BELOW the target block's Y level can be "underneath the projected target"!
        if (y >= targetY) {
            return false;
        }

        // 1. If target is on the SAME working floor (height diff <= 2, e.g. player at Y=72/73 placing Y=73/74),
        //     ONLY forbid standing in the exact (targetX, targetZ) column directly under `currentTarget`!
        if (targetY - y <= 2) {
            return (x == targetX && z == targetZ);
        }

        // 2. If target is on a HIGHER floor (height diff >= 3, e.g. player at Y=72/74 and target at Y=78),
        //    forbid choosing a destination within 2 blocks horizontally directly below `currentTarget`!
        if (Math.abs(x - targetX) <= 2 && Math.abs(z - targetZ) <= 2) {
            return true;
        }
        return false;
    }

    private BlockPos bh(World world, EntityPlayerSP player) {
        int px = MathHelper.func_76128_c(player.field_70165_t);
        int py = MathHelper.func_76128_c(player.field_70163_u + 0.08D);
        int pz = MathHelper.func_76128_c(player.field_70161_v);
        BlockPos floorPos = new BlockPos(px, py, pz);
        IBlockState st = world.func_180495_p(floorPos);
        Block b = st.func_177230_c();
        // If the block at floorPos is a supporting half-block/stair/farmland/chest/solid block (e.g. player standing on bottom slab at Y+0.5 or farmland at Y+0.9375),
        // the normalized StandNode (the space above the supporting block) is floorPos.up()!
        if (b == Blocks.field_150458_ak || b == Blocks.field_150425_aM || b instanceof BlockChest
                || b instanceof BlockStairs || b instanceof BlockSlab
                || (!world.func_175623_d(floorPos) && !(b instanceof BlockCrops) && b != Blocks.field_150469_bN
                    && b != Blocks.field_150388_bm && !(b instanceof BlockLiquid) && !(b instanceof BlockFluidBase)
                    && st.func_185904_a().func_76230_c())) {
            return floorPos.func_177984_a();
        }
        return floorPos;
    }

    private boolean bi(int layerTotalBlocks, int maxLayerBlocks) {
        // In multi-deck farms like tudou1.schematic (where main farm layers have 704..4160 blocks,
        // while intermediate stone wall rings at wy=3,4,8,9,13,14,18,19 have only 64 blocks),
        // any sparse layer with < 12% of the main deck block count is an intermediate wall/pillar strut, NOT a separate floor!
        return maxLayerBlocks >= 200 && layerTotalBlocks > 0 && layerTotalBlocks < (int) (maxLayerBlocks * 0.12D);
    }

    private BlockPos bj(WorldClient world, EntityPlayerSP player, BlockPos targetBlock) {
        if (targetBlock == null || this.schematic == null) return targetBlock;
        if (targetBlock.equals(aj) && al > 0 && ak != null) {
            return ak;
        }
        aj = targetBlock;
        al = 14;

        BlockPos playerStand = bh(world, player);
        int playerFootY = playerStand.func_177956_o();
        int targetY = targetBlock.func_177956_o();

        // 1. When targetBlock is on an UPPER major farm deck (targetY - playerFootY >= 3, e.g. player on Deck 1 Y=74 and target on Deck 2 Y=77/78/79),
        //    pick a real passable stand node on that upper deck (candY >= targetY)
        if (targetY - playerFootY >= 3) {
            BlockPos best = null;
            double bestScore = Double.MAX_VALUE;
            int[] radii = new int[]{3, 8, 20, 42};
            for (int radius : radii) {
                int step = (radius > 10) ? 2 : 1;
                for (int dy = 0; dy <= 2; dy++) {
                    int candY = targetY + dy;
                    if (candY < playerFootY + 3) continue;
                    for (int dz = -radius; dz <= radius; dz += step) {
                        for (int dx = -radius; dx <= radius; dx += step) {
                            BlockPos cand = new BlockPos(targetBlock.func_177958_n() + dx, candY, targetBlock.func_177952_p() + dz);
                            if (cand.equals(targetBlock)) continue;
                            if (!bo(world, cand)) continue;
                            double score = cand.func_177951_i(targetBlock) * 3.0D + player.func_174831_c(cand);
                            if (score < bestScore) {
                                bestScore = score;
                                best = cand;
                            }
                        }
                    }
                }
                if (best != null) {
                    ak = best;
                    return best;
                }
            }
            ak = targetBlock.func_177984_a();
            return ak;
        }

        // 2. When targetBlock is on a LOWER major farm deck (playerFootY - targetY >= 3), pick a real passable stand node on that lower floor!
        if (playerFootY - targetY >= 3) {
            BlockPos best = null;
            double bestScore = Double.MAX_VALUE;
            int[] radii = new int[]{3, 8, 18};
            for (int radius : radii) {
                int step = (radius > 10) ? 2 : 1;
                for (int dy = 0; dy <= 2; dy++) {
                    int candY = targetY + dy;
                    for (int dz = -radius; dz <= radius; dz += step) {
                        for (int dx = -radius; dx <= radius; dx += step) {
                            BlockPos cand = new BlockPos(targetBlock.func_177958_n() + dx, candY, targetBlock.func_177952_p() + dz);
                            if (cand.equals(targetBlock)) continue;
                            if (!bo(world, cand)) continue;
                            double score = cand.func_177951_i(targetBlock) * 3.0D + player.func_174831_c(cand);
                            if (score < bestScore) {
                                bestScore = score;
                                best = cand;
                            }
                        }
                    }
                }
                if (best != null) {
                    ak = best;
                    return best;
                }
            }
        }

        ak = targetBlock;
        return targetBlock;
    }

    private boolean bk(World world, BlockPos footPos) {
        BlockPos below = footPos.func_177977_b();
        Block b = world.func_180495_p(below).func_177230_c();
        if (b instanceof BlockStairs || b instanceof BlockSlab) return true;
        Block b0 = world.func_180495_p(footPos).func_177230_c();
        return (b0 instanceof BlockStairs) || (b0 instanceof BlockSlab);
    }

    private boolean bl(World world, BlockPos pos) {
        Block b = world.func_180495_p(pos).func_177230_c();
        return (b instanceof BlockLiquid) || (b instanceof BlockFluidBase);
    }

    private boolean bm(World world, BlockPos pos) {
        if (world.func_175623_d(pos)) return true;
        IBlockState st = world.func_180495_p(pos);
        Block b = st.func_177230_c();
        if (b instanceof BlockCrops || b == Blocks.field_150469_bN || b == Blocks.field_150388_bm) return true;
        if (b instanceof BlockLiquid || b instanceof BlockFluidBase) return true;
        // Never treat stairs/slabs as empty air in body checks! A StandNode on a stair/slab at Y is always at Y+1 (with below = Y).
        if (b instanceof BlockStairs || b instanceof BlockSlab) return false;
        return !st.func_185904_a().func_76230_c();
    }

    private boolean bn(World world, BlockPos pos) {
        if (world.func_175623_d(pos)) return true;
        IBlockState st = world.func_180495_p(pos);
        Block b = st.func_177230_c();
        if (b instanceof BlockCrops || b == Blocks.field_150469_bN || b == Blocks.field_150388_bm) return true;
        if (b instanceof BlockLiquid || b instanceof BlockFluidBase) return true;
        if (b instanceof BlockStairs || b instanceof BlockSlab) return false;
        return !st.func_185904_a().func_76230_c();
    }

    private boolean bo(World world, BlockPos footPos) {
        // Unified StandNode Coordinate System:
        // `footPos = (x, y, z)` is ALWAYS the 2-block air/passable column above a supporting block `below = (x, y - 1, z)`.
        // When standing on a BlockStairs or BlockSlab placed at Y=72, `below` is Y=72 and `footPos` is uniquely Y=73!
        if (!bm(world, footPos) || !bn(world, footPos.func_177984_a())) {
            return false;
        }
        BlockPos below = footPos.func_177977_b();
        IBlockState belowState = world.func_180495_p(below);
        Block belowBlock = belowState.func_177230_c();
        if (belowBlock == Blocks.field_150458_ak || belowBlock == Blocks.field_150425_aM || belowBlock instanceof BlockChest
                || belowBlock instanceof BlockStairs || belowBlock instanceof BlockSlab) {
            return true;
        }
        if (belowState.func_185904_a().func_76230_c()) {
            return true;
        }
        // Water trench with solid floor 1 block below is traversable (with higher A* cost)
        if (bl(world, footPos) || bl(world, below)) {
            return world.func_180495_p(below.func_177977_b()).func_185904_a().func_76230_c()
                || belowState.func_185904_a().func_76230_c();
        }
        return false;
    }

    private static class AStarNode implements Comparable<AStarNode> {
        final BlockPos pos;
        final AStarNode parent;
        final double g;
        final double f;

        AStarNode(BlockPos pos, AStarNode parent, double g, double f) {
            this.pos = pos;
            this.parent = parent;
            this.g = g;
            this.f = f;
        }

        @Override
        public int compareTo(AStarNode o) {
            return Double.compare(this.f, o.f);
        }
    }

    // =========================================================================
    // Bidirectional Floor-Transition Staircase Router (Climb UP & Climb DOWN)
    // Uses zero-horizontal-bias full-floor breadth expansion (6500 nodes) so staircases anywhere around
    // the 65x64 farm (even in the opposite direction of `goal`) are 100% discovered and climbed!
    // =========================================================================
    private List<BlockPos> bp(WorldClient world, BlockPos start, int goalY, BlockPos goal, boolean climbUp) {
        List<BlockPos> result = new ArrayList<>();
        int startY = start.func_177956_o();
        PriorityQueue<AStarNode> open = new PriorityQueue<>();
        Map<BlockPos, Double> bestG = new HashMap<>();
        Set<BlockPos> closed = new HashSet<>();

        AStarNode startNode = new AStarNode(start, null, 0.0D, 0.0D);
        open.add(startNode);
        bestG.put(start, 0.0D);

        AStarNode bestTransitionNode = null;
        double bestTransitionScore = Double.MAX_VALUE;

        int[][] dirs = new int[][]{
            {1, 0}, {-1, 0}, {0, 1}, {0, -1},
            {1, 1}, {1, -1}, {-1, 1}, {-1, -1}
        };

        int expanded = 0;
        while (!open.isEmpty() && expanded < 6500) {
            AStarNode cur = open.poll();
            if (closed.contains(cur.pos)) continue;
            closed.add(cur.pos);
            expanded++;

            int curY = cur.pos.func_177956_o();
            double distToGoal = (goal != null) ? Math.sqrt(cur.pos.func_177951_i(goal)) : 0.0D;

            if (climbUp) {
                // True upward staircase: must climb at least 2 blocks above startY (or reach goalY),
                // which 100% filters out 1-block chests, perimeter walls, and water trench banks!
                int targetClimbY = Math.min(goalY, startY + 2);
                if (curY >= targetClimbY && curY <= goalY + 1) {
                    double score = Math.abs(goalY - curY) * 80.0D + cur.g * 0.5D + distToGoal * 0.8D;
                    if (score < bestTransitionScore) {
                        bestTransitionScore = score;
                        bestTransitionNode = cur;
                    }
                    if (curY >= goalY && distToGoal <= 4.0D) {
                        bestTransitionNode = cur;
                        break;
                    }
                }
            } else {
                // True downward staircase / safe drop: must descend at least 2 blocks below startY (or reach goalY)!
                int targetDescendY = Math.max(goalY, startY - 2);
                if (curY <= targetDescendY && curY >= goalY - 1) {
                    double score = Math.abs(curY - goalY) * 80.0D + cur.g * 0.5D + distToGoal * 0.8D;
                    if (score < bestTransitionScore) {
                        bestTransitionScore = score;
                        bestTransitionNode = cur;
                    }
                    if (curY <= goalY + 1 && distToGoal <= 4.0D) {
                        bestTransitionNode = cur;
                        break;
                    }
                }
            }

            for (int[] d : dirs) {
                int dx = d[0];
                int dz = d[1];
                boolean diag = (dx != 0 && dz != 0);
                if (diag) {
                    BlockPos sideA = cur.pos.func_177982_a(dx, 0, 0);
                    BlockPos sideB = cur.pos.func_177982_a(0, 0, dz);
                    if (!bm(world, sideA) || !bn(world, sideA.func_177984_a())
                            || !bm(world, sideB) || !bn(world, sideB.func_177984_a())) {
                        continue;
                    }
                }

                // Allow dy = -2 (safe 2-block drop when descending), -1, 0, +1
                int minDy = (!diag && !climbUp) ? -2 : -1;
                for (int dy = minDy; dy <= 1; dy++) {
                    if (diag && dy != 0) continue;
                    BlockPos next = cur.pos.func_177982_a(dx, dy, dz);
                    if (closed.contains(next)) continue;
                    if (next.func_177951_i(start) > 8100.0D) continue; // 90-block full-farm radius
                    if (dy == 1 && !bn(world, cur.pos.func_177981_b(2))) continue;
                    if (dy == -1 && !bn(world, next.func_177981_b(2))) continue;
                    if (dy == -2 && (!bn(world, next.func_177981_b(2)) || !bn(world, next.func_177981_b(3)))) continue;
                    if (!bo(world, next)) continue;

                    double stepCost = diag ? 1.414D : 1.0D;
                    if (climbUp && dy > 0) {
                        stepCost = 0.45D; // Strongly reward climbing upward steps!
                    } else if (!climbUp && dy < 0) {
                        stepCost = (dy == -1) ? 0.45D : 1.25D; // Prefer 1-block stairs, allow 2-block safe drop!
                    } else if (dy != 0) {
                        stepCost += 1.2D;
                    }
                    if (bl(world, next) || bl(world, next.func_177977_b())) {
                        stepCost += 3.0D;
                    }

                    double ng = cur.g + stepCost;
                    Double prevG = bestG.get(next);
                    if (prevG == null || ng < prevG.doubleValue()) {
                        bestG.put(next, ng);
                        // Priority queue ordered purely by vertical progress + path length (zero horizontal bias so opposite-side stairs are found fast!)
                        double verticalGap = climbUp ? Math.max(0, goalY - next.func_177956_o()) : Math.max(0, next.func_177956_o() - goalY);
                        open.add(new AStarNode(next, cur, ng, ng + verticalGap * 3.5D));
                    }
                }
            }
        }

        AStarNode trace = bestTransitionNode;
        while (trace != null && trace.parent != null) {
            result.add(0, trace.pos);
            trace = trace.parent;
        }
        return result;
    }

    private List<BlockPos> bq(WorldClient world, EntityPlayerSP player, BlockPos start, BlockPos goal, BlockPos rawTargetBlock) {
        List<BlockPos> result = new ArrayList<>();
        if (start == null || goal == null) return result;

        int startY = start.func_177956_o();
        int goalY = goal.func_177956_o();
        boolean needsClimbUp = (goalY - startY >= 2);
        boolean needsClimbDown = (startY - goalY >= 2);

        PriorityQueue<AStarNode> open = new PriorityQueue<>();
        Map<BlockPos, Double> bestG = new HashMap<>();
        Set<BlockPos> closed = new HashSet<>();

        double h0 = Math.sqrt(start.func_177951_i(goal));
        AStarNode startNode = new AStarNode(start, null, 0.0D, h0);
        open.add(startNode);
        bestG.put(start, 0.0D);

        AStarNode bestPartial = startNode;
        double bestPartialScore = h0 + Math.abs(goalY - startY) * 18.0D;
        AStarNode bestVerticalTransitionNode = null;
        double bestVerticalTransitionScore = Double.MAX_VALUE;

        int[][] dirs = new int[][]{
            {1, 0}, {-1, 0}, {0, 1}, {0, -1},
            {1, 1}, {1, -1}, {-1, 1}, {-1, -1}
        };

        int expanded = 0;
        int maxBudget = (needsClimbUp || needsClimbDown) ? 4000 : 2500;
        while (!open.isEmpty() && expanded < maxBudget) {
            AStarNode cur = open.poll();
            if (closed.contains(cur.pos)) continue;
            closed.add(cur.pos);
            expanded++;

            double distToGoalSq = cur.pos.func_177951_i(goal);
            double curH = Math.sqrt(distToGoalSq);
            int curY = cur.pos.func_177956_o();

            boolean directlyUnderActiveTarget = (rawTargetBlock != null)
                && bg(world, cur.pos, rawTargetBlock);

            if (!directlyUnderActiveTarget && cur != startNode) {
                double yDiffPenalty = (needsClimbUp || needsClimbDown)
                    ? (Math.abs(goalY - curY) * 20.0D)
                    : (Math.abs(goalY - curY) * 3.0D);
                double partialScore = curH + yDiffPenalty;
                if (partialScore < bestPartialScore) {
                    bestPartialScore = partialScore;
                    bestPartial = cur;
                }
                if (needsClimbUp && curY >= Math.min(goalY, startY + 2) && curY <= goalY + 1) {
                    double vScore = Math.abs(goalY - curY) * 65.0D + curH;
                    if (vScore < bestVerticalTransitionScore) {
                        bestVerticalTransitionScore = vScore;
                        bestVerticalTransitionNode = cur;
                    }
                } else if (needsClimbDown && curY <= Math.max(goalY, startY - 2) && curY >= goalY - 1) {
                    double vScore = Math.abs(curY - goalY) * 65.0D + curH;
                    if (vScore < bestVerticalTransitionScore) {
                        bestVerticalTransitionScore = vScore;
                        bestVerticalTransitionNode = cur;
                    }
                }
                if (distToGoalSq <= 2.25D && Math.abs(goalY - curY) <= 1) {
                    bestPartial = cur;
                    bestVerticalTransitionNode = cur;
                    break;
                }
            }

            for (int[] d : dirs) {
                int dx = d[0];
                int dz = d[1];
                boolean diag = (dx != 0 && dz != 0);
                // Prevent diagonal corner clipping against walls or chests!
                if (diag) {
                    BlockPos sideA = cur.pos.func_177982_a(dx, 0, 0);
                    BlockPos sideB = cur.pos.func_177982_a(0, 0, dz);
                    if (!bm(world, sideA) || !bn(world, sideA.func_177984_a())
                            || !bm(world, sideB) || !bn(world, sideB.func_177984_a())) {
                        continue;
                    }
                }

                int minDy = (!diag && needsClimbDown) ? -2 : -1;
                for (int dy = minDy; dy <= 1; dy++) {
                    if (diag && dy != 0) continue; // Only step up/down orthogonally
                    BlockPos next = cur.pos.func_177982_a(dx, dy, dz);
                    if (closed.contains(next)) continue;
                    if (next.func_177951_i(start) > 6400.0D) continue; // 80-block multi-floor search horizon
                    if (dy == 1 && !bn(world, cur.pos.func_177981_b(2))) continue;
                    if (dy == -1 && !bn(world, next.func_177981_b(2))) continue;
                    if (dy == -2 && (!bn(world, next.func_177981_b(2)) || !bn(world, next.func_177981_b(3)))) continue;
                    if (!bo(world, next)) continue;

                    double stepCost = diag ? 1.414D : 1.0D;
                    if (dy != 0) {
                        boolean movesTowardsGoalY = (dy > 0 && curY < goalY) || (dy < 0 && curY > goalY);
                        stepCost += (dy == -2) ? 1.25D : (movesTowardsGoalY ? 0.08D : 0.70D);
                    }
                    if (bk(world, next)) {
                        stepCost = Math.max(0.35D, stepCost - 0.45D);
                    }
                    // Penalize water trenches so A* prefers walking on dry land / sea lanterns / banks!
                    if (bl(world, next) || bl(world, next.func_177977_b())) {
                        stepCost += 3.2D;
                    }
                    double ng = cur.g + stepCost;
                    Double prevG = bestG.get(next);
                    if (prevG == null || ng < prevG.doubleValue()) {
                        bestG.put(next, ng);
                        double nh = Math.sqrt(next.func_177951_i(goal)) + ((needsClimbUp || needsClimbDown) ? Math.abs(goalY - next.func_177956_o()) * 5.0D : 0.0D);
                        open.add(new AStarNode(next, cur, ng, ng + nh * 1.15D));
                    }
                }
            }
        }

        // 1. If we needed to climb UP to a higher floor (goalY - startY >= 2) and bestPartial hasn't climbed yet:
        if (needsClimbUp && bestPartial.pos.func_177956_o() <= startY + 1) {
            if (bestVerticalTransitionNode != null) {
                bestPartial = bestVerticalTransitionNode;
            } else {
                List<BlockPos> stairPath = bp(world, start, goalY, goal, true);
                if (!stairPath.isEmpty()) {
                    return stairPath;
                }
            }
        }

        // 2. If we needed to climb DOWN to a lower floor (startY - goalY >= 2, e.g. descending to ground supply zone!) and bestPartial hasn't descended yet:
        if (needsClimbDown && bestPartial.pos.func_177956_o() >= startY - 1) {
            if (bestVerticalTransitionNode != null) {
                bestPartial = bestVerticalTransitionNode;
            } else {
                List<BlockPos> stairPath = bp(world, start, goalY, goal, false);
                if (!stairPath.isEmpty()) {
                    return stairPath;
                }
            }
        }

        AStarNode trace = bestPartial;
        while (trace != null && trace.parent != null) {
            result.add(0, trace.pos);
            trace = trace.parent;
        }
        return result;
    }

    private float br(WorldClient world, EntityPlayerSP player) {
        BlockPos pPos = new BlockPos(player.field_70165_t, Math.round(player.field_70163_u), player.field_70161_v);
        float bestYaw = player.field_70177_z + 110.0F;
        double bestScore = -999.0D;
        for (int i = 0; i < 8; i++) {
            float candYaw = i * 45.0F;
            double rad = Math.toRadians(candYaw);
            double dirX = -Math.sin(rad);
            double dirZ = Math.cos(rad);
            double score = 0.0D;
            for (int step = 1; step <= 3; step++) {
                BlockPos check = new BlockPos(
                    player.field_70165_t + dirX * step,
                    pPos.func_177956_o(),
                    player.field_70161_v + dirZ * step
                );
                if (bm(world, check) && bm(world, check.func_177984_a())) {
                    score += 2.0D;
                    if (!bl(world, check)) score += 1.0D;
                } else if (bm(world, check.func_177984_a()) && bm(world, check.func_177981_b(2))) {
                    score += 0.8D; // 1-block step up is possible
                } else {
                    score -= 3.0D;
                    break;
                }
            }
            if (score > bestScore) {
                bestScore = score;
                bestYaw = candYaw;
            }
        }
        return bestYaw;
    }

    private void bs(WorldClient world, EntityPlayerSP player, BlockPos rawGoalBlock, double stopHorizDist, boolean isRestockNav) {
        if (rawGoalBlock == null) return;

        BlockPos playerBlock = bh(world, player);
        int playerFootY = playerBlock.func_177956_o();
        int rawTargetY = rawGoalBlock.func_177956_o();

        // Unified Major-Floor-Difference Rule:
        // In a 5-deck farm (where each deck is 5 blocks tall: base wy+0, farmland wy+1, crops wy+2, and intermediate wall rings wy+3, wy+4),
        // blocks at playerFootY + 1 and playerFootY + 2 (such as the intermediate stone walls at wy=3,4 when standing on Deck 1 at Y=74)
        // are built directly from the current deck! Only targets >= playerFootY + 3 (e.g. Deck 2 starting at Y=77 when on Deck 1 Y=74) require climbing UP to the next major deck!
        boolean needClimbUpFloor = (rawTargetY >= playerFootY + 3);
        boolean needClimbDownFloor = (playerFootY >= rawTargetY + 3);
        boolean onDifferentFloor = needClimbUpFloor || needClimbDownFloor;

        // Resolve a valid destination stand position on the target floor!
        BlockPos goalBlock = bj(world, player, rawGoalBlock);

        double goalX = goalBlock.func_177958_n() + 0.5D;
        double goalY = goalBlock.func_177956_o();
        double goalZ = goalBlock.func_177952_p() + 0.5D;

        double totalDx = (rawGoalBlock.func_177958_n() + 0.5D) - player.field_70165_t;
        double totalDy = (rawGoalBlock.func_177956_o() + 1.0D) - player.field_70163_u;
        double totalDz = (rawGoalBlock.func_177952_p() + 0.5D) - player.field_70161_v;
        double totalHorizDist = Math.sqrt(totalDx * totalDx + totalDz * totalDz);
        double totalDistSq = totalDx * totalDx + totalDy * totalDy + totalDz * totalDz;

        if (isRestockNav) {
            navStatus = needClimbDownFloor
                ? String.format("⬇️ 正在下楼前往补充区 (Y=%d -> Y=%d)", playerFootY, rawTargetY)
                : (needClimbUpFloor
                    ? String.format("⬆️ 正在上楼返回建造区 (Y=%d -> Y=%d)", playerFootY, rawTargetY)
                    : String.format("📦 正在前往物资箱 (%d,%d,%d)", rawGoalBlock.func_177958_n(), rawTargetY, rawGoalBlock.func_177952_p()));
        } else if (needClimbUpFloor) {
            navStatus = String.format("⬆️ 正在寻楼梯上楼 (当前Y=%d -> 目标层Y=%d)", playerFootY, rawTargetY);
        } else if (needClimbDownFloor) {
            navStatus = String.format("⬇️ 正在寻楼梯下楼 (当前Y=%d -> 目标层Y=%d)", playerFootY, rawTargetY);
        } else {
            navStatus = String.format("🔨 正在同层施工 Y=%d (%d,%d)", rawTargetY, rawGoalBlock.func_177958_n(), rawGoalBlock.func_177952_p());
        }

        boolean inFluid = bc(world, player);
        if (inFluid) {
            bd(world, player);
        }

        boolean standingUnderTarget = (!isRestockNav) && bg(world, playerBlock, rawGoalBlock);

        // NEVER stop early if `onDifferentFloor` is true! We must keep walking up/down the stairs until we reach the target floor!
        if (!onDifferentFloor && !standingUnderTarget && totalHorizDist <= stopHorizDist && totalDistSq <= 11.0D && !inFluid) {
            if (!isRestockNav) {
                if (rawGoalBlock.equals(ab)) {
                    aa++;
                } else {
                    ab = rawGoalBlock;
                    aa = 1;
                }
                if (aa >= 36) {
                    SilentLogger.extLog("[Pathfinder] Stand-still deadlock guard triggered at " + rawGoalBlock + " after 36 ticks, switching to next task");
                    ba(rawGoalBlock);
                    ba(goalBlock);
                    aa = 0;
                    ae.clear();
                    return;
                }
                if (aa >= 18) {
                    BlockPos altPos = bf(world, player, rawGoalBlock);
                    if (altPos != null && !altPos.equals(playerBlock)) {
                        goalBlock = altPos;
                        goalX = goalBlock.func_177958_n() + 0.5D;
                        goalY = goalBlock.func_177956_o();
                        goalZ = goalBlock.func_177952_p() + 0.5D;
                    }
                } else {
                    v = 0;
                    return;
                }
            } else {
                v = 0;
                return;
            }
        }

        // Measure actual physical movement since last tick
        double movedHoriz = Math.hypot(player.field_70165_t - n, player.field_70161_v - u);
        double movedVert = Math.abs(player.field_70163_u - q);
        n = player.field_70165_t;
        q = player.field_70163_u;
        u = player.field_70161_v;

        if (movedHoriz < 0.025D && movedVert < 0.05D) {
            v++;
        } else if (movedHoriz > 0.06D || movedVert > 0.08D) {
            v = Math.max(0, v - 2);
        }

        // -----------------------------------------------------------------
        // 3-Tier Stuck Escape Escalation (Never stays stuck!)
        // -----------------------------------------------------------------
        // Tier 1 (6 ticks = 0.3s): Force A* recalculation + hop/swim boost over 1-block ledge
        if (v == 6 || player.field_70123_F) {
            ag = 0;
            if (inFluid) {
                player.field_70181_x = 0.44D;
            } else if (player.field_70122_E && (v >= 6 || totalDy > 0.35D)) {
                player.field_70181_x = 0.42D;
            }
        }

        // Tier 2 (12..28 ticks = 0.6s..1.4s): Smart Strafe Escape along the most open surrounding direction
        if (v == 12) {
            w = br(world, player);
            SilentLogger.extLog("[Pathfinder] Tier-2 Strafe Unstick triggered at (" + (int)player.field_70165_t + "," + (int)player.field_70163_u + "," + (int)player.field_70161_v + ") -> yaw=" + w);
        }
        if (v >= 12 && v < 28) {
            double rad = Math.toRadians(w);
            double spd = inFluid ? 0.22D : 0.19D;
            player.field_70159_w = -Math.sin(rad) * spd;
            player.field_70179_y = Math.cos(rad) * spd;
            if (inFluid || (player.field_70122_E && player.field_70123_F)) {
                player.field_70181_x = 0.42D;
            }
            return;
        }

        // Tier 3 (>= 34 ticks = 1.7s): Target is unreachable from current angle -> blacklist & switch target immediately!
        if (v >= 34) {
            v = 0;
            ae.clear();
            if (isRestockNav) {
                if (currentTargetChest != null) {
                    SilentLogger.extLog("[Pathfinder] Tier-3 Restock chest unreachable: " + currentTargetChest + ", skipping to next chest");
                    bw(world, currentTargetChest);
                    currentTargetChest = null;
                }
            } else {
                SilentLogger.extLog("[Pathfinder] Tier-3 Build target unreachable: " + rawGoalBlock + ", cooling down and switching");
                ba(rawGoalBlock);
                ba(goalBlock);
            }
            return;
        }

        // -----------------------------------------------------------------
        // Compute or follow 3D Multi-Floor A* Waypoint
        // -----------------------------------------------------------------
        if (!goalBlock.equals(af) || ag <= 0 || ae.isEmpty()) {
            af = goalBlock;
            ae = bq(world, player, playerBlock, goalBlock, isRestockNav ? null : rawGoalBlock);
            // Keep multi-floor staircase paths stable for 20 ticks (1.0s) so the bot walks all the way to distant stairs without rubber-banding!
            ag = onDifferentFloor ? 20 : 10;
        }

        // Prune waypoints already reached (using normalized vertical tolerance <= 1.15 so half-slabs & stairs prune cleanly!)
        while (!ae.isEmpty()) {
            BlockPos wp = ae.get(0);
            double wpDx = (wp.func_177958_n() + 0.5D) - player.field_70165_t;
            double wpDy = wp.func_177956_o() - (player.field_70163_u + 0.15D);
            double wpDz = (wp.func_177952_p() + 0.5D) - player.field_70161_v;
            if (wpDx * wpDx + wpDz * wpDz <= 0.60D && Math.abs(wpDy) <= 1.15D) {
                ae.remove(0);
            } else {
                break;
            }
        }

        double stepTx = goalX;
        double stepTy = goalY;
        double stepTz = goalZ;
        if (!ae.isEmpty()) {
            BlockPos wp = ae.get(0);
            stepTx = wp.func_177958_n() + 0.5D;
            stepTy = wp.func_177956_o();
            stepTz = wp.func_177952_p() + 0.5D;
        }

        double dx = stepTx - player.field_70165_t;
        double dy = stepTy - player.field_70163_u;
        double dz = stepTz - player.field_70161_v;
        double horizDist = Math.sqrt(dx * dx + dz * dz);

        if (player.field_71075_bZ.field_75101_c && !player.field_71075_bZ.field_75100_b && (Math.abs(totalDy) > 2.2D || totalHorizDist > 5.0D)) {
            player.field_71075_bZ.field_75100_b = true;
            player.func_71016_p();
        }

        double speed = player.field_71075_bZ.field_75100_b ? 0.30D : (inFluid ? 0.21D : 0.205D);
        if (horizDist > 0.06D) {
            // Keep full walking speed while traversing multi-node A* paths or climbing/descending stairs!
            double effectiveSpeed = (onDifferentFloor || ae.size() > 1)
                ? speed
                : Math.min(speed, Math.max(0.12D, totalHorizDist * 0.42D));
            player.field_70159_w = (dx / horizDist) * effectiveSpeed;
            player.field_70179_y = (dz / horizDist) * effectiveSpeed;
        }
        // Assist climbing up 1-block steps/stairs or jumping out of farmland/water trenches!
        if (!player.field_71075_bZ.field_75100_b && dy > 0.35D && (player.field_70123_F || inFluid || horizDist < 0.95D)) {
            if (player.field_70122_E || inFluid) {
                player.field_70181_x = 0.42D;
            }
        }
        if (player.field_71075_bZ.field_75100_b) {
            double desiredY = goalY + 1.2D;
            double vDiff = desiredY - player.field_70163_u;
            if (Math.abs(vDiff) > 0.35D) {
                player.field_70181_x = MathHelper.func_151237_a(vDiff * 0.25D, -0.24D, 0.24D);
            } else {
                player.field_70181_x *= 0.5D;
            }
        }
    }

    private void bt(WorldClient world, EntityPlayerSP player) {
        BlockPos supplyCenter = new BlockPos(supplyX, supplyY, supplyZ);
        am++;
        ao++;

        // BUG-07 Fix: Hard timeout & automatic rollback if restock trip gets blocked or supply zone is unreachable!
        // Note: For large 65x64 farms, walking from the far corner to the supply zone can take 18~25 seconds (360~500 ticks).
        // Only abort RESTOCK_TO_SUPPLY early if v is high, or after 650 ticks (32.5s)!
        if (ao > 1200 || (restockState == RESTOCK_TO_SUPPLY && am > 650)) {
            ay = 200;
            String reason = (restockState == RESTOCK_TO_SUPPLY)
                ? String.format("⚠️ 补货超时回退：32秒未能到达补充区 (%d,%d,%d)，请检查路径或补充区坐标", supplyX, supplyY, supplyZ)
                : "⚠️ 补货超时回退：本趟补货超过60秒未完成，已自动回退";
            cancelRestockWithReason(player, reason);
            if (cf(world, player) != null) {
                this.isPrinting = false;
            }
            return;
        }

        if (restockState == RESTOCK_TO_SUPPLY) {
            // If chest memory already knows the exact chest containing our primary missing material, walk directly towards that chest!
            BlockPos directChest = bv(world, player);
            BlockPos navTarget = (directChest != null) ? directChest : supplyCenter;
            currentTargetChest = directChest;
            currentTargetPos = navTarget;
            double distSq = player.func_174831_c(navTarget);
            if (distSq <= 13.0D) {
                restockState = RESTOCK_LOOTING;
                am = 0;
                aw = 2;
                restockStatus = (directChest != null)
                    ? String.format("已直达目标物资箱 (%d, %d, %d)...", directChest.func_177958_n(), directChest.func_177956_o(), directChest.func_177952_p())
                    : "已到达补充区，正在按索引提取材料...";
                return;
            }
            bs(world, player, navTarget, 1.5D, true);
            return;
        }

        if (restockState == RESTOCK_LOOTING) {
            if (aw > 0) {
                aw--;
                return;
            }

            // 1. If a chest/container GUI is currently open, O(1) lookup against ar & update chestContentMemory!
            Container open = player.field_71070_bA;
            if (open != null && open != player.field_71069_bz) {
                ax = 0;
                int totalSlots = open.field_75151_b.size();
                int containerSlots = Math.max(0, totalSlots - 36);

                // Always snapshot what's inside this chest into chestContentMemory so we never blindly guess again!
                bu(world, currentTargetChest, open, containerSlots);

                for (int i = 0; i < containerSlots; i++) {
                    Slot s = open.func_75139_a(i);
                    if (s == null || !s.func_75216_d()) {
                        continue;
                    }
                    ItemStack st = s.func_75211_c();
                    if (st.func_190926_b()) {
                        continue;
                    }
                    String key = cb(st);
                    Integer quotaRemaining = ar.get(key);
                    if (quotaRemaining != null && quotaRemaining.intValue() > 0 && ch(player.field_71071_by, st)) {
                        int taken = st.func_190916_E();
                        this.minecraft.field_71442_b.func_187098_a(open.field_75152_c, i, 0, ClickType.QUICK_MOVE, player);
                        int newRem = Math.max(0, quotaRemaining.intValue() - taken);
                        ar.put(key, newRem);
                        // Also deduct from chestContentMemory immediately
                        bu(world, currentTargetChest, open, containerSlots);
                        recordProgress("提取物资:" + st.func_82833_r());
                        restockStatus = String.format("按配额提取: %s (本趟配额还需 %d)", st.func_82833_r(), newRem);
                        aw = 2;
                        return;
                    }
                }

                // Snapshot final remaining contents before closing chest
                bu(world, currentTargetChest, open, containerSlots);
                player.func_71053_j();
                currentTargetChest = null;
                aw = 3;
                return;
            }

            if (ax > 0) {
                ax--;
                return;
            }

            // 2. Check if our O(1) ar still has any unfulfilled quota and inventory isn't full
            boolean hasRemainingQuota = false;
            for (Integer val : ar.values()) {
                if (val != null && val.intValue() > 0) {
                    hasRemainingQuota = true;
                    break;
                }
            }
            boolean invFull = ci(player.field_71071_by);

            // Check if there are dropped item entities in the supply zone matching our ar
            EntityItem dropped = ca(world, player, ar);
            if (dropped != null && !invFull && hasRemainingQuota) {
                restockStatus = "正在补充区拾取地面材料: " + dropped.func_92059_d().func_82833_r();
                bs(world, player, new BlockPos(dropped.field_70165_t, dropped.field_70163_u, dropped.field_70161_v), 0.5D, true);
                return;
            }

            // 3. Find the best chest using 3-tier index (1: Memory Index Hit -> 2: ItemFrame Sign Hit -> 3: Unindexed New Chest)
            if (hasRemainingQuota && !invFull) {
                BlockPos nextChest = bv(world, player);
                if (nextChest == null && !av && cf(world, player) != null) {
                    // All chests were indexed in previous trips, but the primary missing item was not found in cached memory
                    // (e.g. user just refilled an empty chest). Refresh memory once to re-verify!
                    av = true;
                    chestContentMemory.clear();
                    aq.clear();
                    nextChest = bv(world, player);
                }
                if (nextChest != null) {
                    if (!nextChest.equals(currentTargetChest)) {
                        currentTargetChest = nextChest;
                        am = 0;
                    }
                    currentTargetPos = nextChest;
                    if (am > 120) {
                        SilentLogger.extLog("[Restock] Approaching chest " + nextChest + " timed out after 120 ticks, skipping to next chest");
                        bw(world, nextChest);
                        currentTargetChest = null;
                        am = 0;
                        return;
                    }
                    double distSq = player.func_174831_c(nextChest);
                    if (distSq > 13.5D) {
                        boolean isKnownHit = chestContentMemory.containsKey(nextChest);
                        restockStatus = String.format("正在%s箱子 (%d, %d, %d)...",
                            isKnownHit ? "直奔记忆命中" : "建立索引探测",
                            nextChest.func_177958_n(), nextChest.func_177956_o(), nextChest.func_177952_p());
                        bs(world, player, nextChest, 1.6D, true);
                        return;
                    }
                    bw(world, nextChest);
                    dk(player, false);
                    float hx = nextChest.func_177958_n() + 0.5F;
                    float hy = nextChest.func_177956_o() + 0.5F;
                    float hz = nextChest.func_177952_p() + 0.5F;
                    if (silentRotation) {
                        di(player, hx, hy, hz, EnumFacing.UP, null);
                    }
                    this.minecraft.field_71442_b.func_187099_a(player, world, nextChest, EnumFacing.UP, new Vec3d(hx, hy, hz), EnumHand.MAIN_HAND);
                    player.func_184609_a(EnumHand.MAIN_HAND);
                    ax = 16;
                    restockStatus = String.format("已打开箱子 (%d, %d, %d)，正在更新索引并按配额提取...", nextChest.func_177958_n(), nextChest.func_177956_o(), nextChest.func_177952_p());
                    return;
                }
            }

            // 4. Finished quota or all relevant chests visited -> immediately resume normal multi-floor building navigation!
            String stillMissing = cf(world, player);
            if (stillMissing != null) {
                ay = 180;
                restockStatus = String.format("补充区箱子中暂无[%s]，返回建造区继续其他任务...", stillMissing);
            } else {
                restockStatus = String.format("按配额补货完毕 (已记忆%d个箱子)！自动寻路返回建造层...", chestContentMemory.size());
            }
            restockState = RESTOCK_IDLE;
            am = 0;
            ai = 0;
            al = 0;
            ae.clear();
            ag = 0;
            recordProgress("补货完毕恢复建造");
            return;
        }

        if (restockState == RESTOCK_RETURNING) {
            if (ap == null || am > 500) {
                restockState = RESTOCK_IDLE;
                recordProgress("返回建造区");
                restockStatus = String.format("正常建造中 | 补充区 (%d, %d, %d) [已索引%d箱]", supplyX, supplyY, supplyZ, chestContentMemory.size());
                return;
            }
            currentTargetPos = ap;
            double distSq = player.func_174831_c(ap);
            if (distSq <= 6.25D) {
                restockState = RESTOCK_IDLE;
                recordProgress("返回建造断点");
                restockStatus = String.format("已返回建造断点，继续自动建造 | [已索引%d箱]", chestContentMemory.size());
                return;
            }
            bs(world, player, ap, 1.4D, false);
        }
    }

    private void bu(WorldClient world, BlockPos chestPos, Container open, int containerSlots) {
        if (chestPos == null || open == null) return;
        Map<String, Integer> contents = new HashMap<>();
        for (int i = 0; i < containerSlots; i++) {
            Slot s = open.func_75139_a(i);
            if (s != null && s.func_75216_d()) {
                ItemStack st = s.func_75211_c();
                if (!st.func_190926_b()) {
                    String k = cb(st);
                    contents.put(k, contents.getOrDefault(k, 0) + st.func_190916_E());
                }
            }
        }
        chestContentMemory.put(chestPos, contents);
        Block b = world.func_180495_p(chestPos).func_177230_c();
        if (b instanceof BlockChest) {
            for (EnumFacing f : EnumFacing.Plane.HORIZONTAL.func_179516_a()) {
                BlockPos adj = chestPos.func_177972_a(f);
                if (world.func_180495_p(adj).func_177230_c() == b) {
                    chestContentMemory.put(adj, contents);
                }
            }
        }
        ClusterCoordinator.publishSharedChestMemory(chestContentMemory);
    }

    // =========================================================================
    // 3-Tier Non-Exhaustive Chest Selector:
    // Tier 1: O(1) Memory Index Hit (goes directly to the chest known to hold our needed item!)
    // Tier 2: ItemFrame Preview Hit (reads EntityItemFrame attached to chest without opening it!)
    // Tier 3: Unindexed New Chest Discovery (skips all indexed empty/irrelevant chests!)
    // =========================================================================
    private BlockPos bv(WorldClient world, EntityPlayerSP player) {
        int r = Math.max(2, supplyRadius);

        // Pre-scan any EntityItemFrame attached to chests in the supply zone so we can index them without even opening!
        Map<BlockPos, String> itemFrameHints = new HashMap<>();
        double rFrame = r + 2.0D;
        for (Entity e : world.field_72996_f) {
            if (e instanceof EntityItemFrame && !e.field_70128_L) {
                if (Math.abs(e.field_70165_t - supplyX) <= rFrame && Math.abs(e.field_70163_u - supplyY) <= 5.0D && Math.abs(e.field_70161_v - supplyZ) <= rFrame) {
                    EntityItemFrame frame = (EntityItemFrame) e;
                    ItemStack displayed = frame.func_82335_i();
                    if (displayed != null && !displayed.func_190926_b() && frame.field_174860_b != null) {
                        BlockPos attachedChest = frame.func_174857_n().func_177972_a(frame.field_174860_b.func_176734_d());
                        itemFrameHints.put(attachedChest, cb(displayed));
                    }
                }
            }
        }

        BlockPos bestMemoryHit = null;
        double bestMemoryScore = -1.0D;

        BlockPos bestFrameHit = null;
        double bestFrameDist = Double.MAX_VALUE;

        BlockPos bestUnknownChest = null;
        double bestUnknownDist = Double.MAX_VALUE;

        for (int dy = -3; dy <= 4; dy++) {
            for (int dz = -r; dz <= r; dz++) {
                for (int dx = -r; dx <= r; dx++) {
                    BlockPos p = new BlockPos(supplyX + dx, supplyY + dy, supplyZ + dz);
                    if (aq.contains(p)) {
                        continue;
                    }
                    Block b = world.func_180495_p(p).func_177230_c();
                    TileEntity te = world.func_175625_s(p);
                    if (!(b instanceof BlockChest || b instanceof BlockShulkerBox || te instanceof IInventory)) {
                        continue;
                    }

                    double dist = Math.sqrt(player.func_174831_c(p));
                    // Multi-bot chest de-confliction: if another bot on this machine is currently opening this chest, prefer another chest!
                    if (ClusterCoordinator.isChestBusyByTeammate(p)) {
                        dist += 450.0D;
                    }

                    // Tier 1: Check persistent chestContentMemory
                    if (chestContentMemory.containsKey(p)) {
                        Map<String, Integer> cached = chestContentMemory.get(p);
                        int usefulItems = 0;
                        boolean hasPrimary = false;
                        if (cached != null) {
                            for (Map.Entry<String, Integer> entry : ar.entrySet()) {
                                int want = entry.getValue() != null ? entry.getValue().intValue() : 0;
                                if (want <= 0) continue;
                                int avail = cached.getOrDefault(entry.getKey(), 0);
                                if (avail > 0) {
                                    usefulItems += Math.min(want, avail);
                                    if (entry.getKey().equals(au)) {
                                        hasPrimary = true;
                                    }
                                }
                            }
                        }
                        if (usefulItems > 0) {
                            // High score for having primary missing item + high useful count - small distance penalty
                            double score = (hasPrimary ? 100000.0D : 0.0D) + usefulItems * 10.0D - dist;
                            if (score > bestMemoryScore) {
                                bestMemoryScore = score;
                                bestMemoryHit = p;
                            }
                        }
                        // If cached memory says usefulItems == 0, we COMPLETELY SKIP this chest! Zero exhaustive opening!
                        continue;
                    }

                    // Tier 2: Check ItemFrame hint on unindexed chest
                    String hintedKey = itemFrameHints.get(p);
                    if (hintedKey != null && ar.getOrDefault(hintedKey, 0) > 0) {
                        double scoreDist = hintedKey.equals(au) ? (dist - 1000.0D) : dist;
                        if (scoreDist < bestFrameDist) {
                            bestFrameDist = scoreDist;
                            bestFrameHit = p;
                        }
                        continue;
                    }

                    // Tier 3: Unindexed new chest (only visited once ever to build its index!)
                    if (dist < bestUnknownDist) {
                        bestUnknownDist = dist;
                        bestUnknownChest = p;
                    }
                }
            }
        }

        if (bestMemoryHit != null) return bestMemoryHit;
        if (bestFrameHit != null) return bestFrameHit;
        return bestUnknownChest;
    }

    private void bw(WorldClient world, BlockPos chestPos) {
        aq.add(chestPos);
        Block b = world.func_180495_p(chestPos).func_177230_c();
        if (b instanceof BlockChest) {
            for (EnumFacing f : EnumFacing.Plane.HORIZONTAL.func_179516_a()) {
                BlockPos adj = chestPos.func_177972_a(f);
                if (world.func_180495_p(adj).func_177230_c() == b) {
                    aq.add(adj);
                }
            }
        }
    }

    private EntityItem ca(WorldClient world, EntityPlayerSP player, Map<String, Integer> quotas) {
        double r = Math.max(3, supplyRadius) + 1.5D;
        EntityItem best = null;
        double bestDist = Double.MAX_VALUE;
        for (Entity e : world.field_72996_f) {
            if (e instanceof EntityItem && !e.field_70128_L) {
                if (Math.abs(e.field_70165_t - supplyX) <= r && Math.abs(e.field_70163_u - supplyY) <= 4.0D && Math.abs(e.field_70161_v - supplyZ) <= r) {
                    ItemStack st = ((EntityItem) e).func_92059_d();
                    if (!st.func_190926_b()) {
                        String key = cb(st);
                        Integer needed = quotas.get(key);
                        if (needed != null && needed.intValue() > 0) {
                            double d = player.func_70068_e(e);
                            if (d < bestDist) {
                                bestDist = d;
                                best = (EntityItem) e;
                            }
                        }
                    }
                }
            }
        }
        return best;
    }

    // =========================================================================
    // Universal Material Key & Smart Balanced Inventory Quota Calculator
    // (Adapts to ANY blueprint block automatically; distributes slots proportionally so 1 material never clogs the 36-slot inventory!)
    // =========================================================================
    private String cb(ItemStack stack) {
        if (stack == null || stack.func_190926_b()) return "";
        Item item = stack.func_77973_b();
        if (item instanceof ItemHoe) return "TOOL:HOE";
        if (item == Items.field_151131_as) return "FLUID:WATER_BUCKET";
        if (item == Items.field_151133_ar) return "TOOL:EMPTY_BUCKET";
        Block b = Block.func_149634_a(item);
        if (b == Blocks.field_150346_d || b == Blocks.field_150349_c) {
            return "BLOCK:DIRT";
        }
        int meta = stack.func_77984_f() ? 0 : stack.func_77952_i();
        return "ITEM:" + Item.func_150891_b(item) + ":" + meta;
    }

    private ItemStack cc(IBlockState state, Block block, MBlockPos sPos, EntityPlayerSP player) {
        if (block == Blocks.field_150458_ak || block == Blocks.field_150346_d || block == Blocks.field_150349_c) {
            return new ItemStack(Blocks.field_150346_d, 1, 0);
        }
        if (block == Blocks.field_150469_bN) {
            return new ItemStack(Items.field_151174_bG, 1, 0);
        }
        return BlockStateToItemStack.getItemStack(state, new RayTraceResult(player), this.schematic, sPos, player);
    }

    private void ce(WorldClient world, EntityPlayerSP player, String urgentKey) {
        ar.clear();
        if (this.schematic == null || world == null || player == null) {
            return;
        }
        int minY = 0;
        int maxY = this.schematic.func_72800_K() - 1;
        if (this.schematic.layerMode == SchematicWorld.LayerMode.SINGLE_LAYER) {
            minY = maxY = this.schematic.renderingLayer;
        } else if (this.schematic.layerMode == SchematicWorld.LayerMode.ALL_BELOW) {
            maxY = Math.min(maxY, this.schematic.renderingLayer);
        }
        int width = this.schematic.getWidth();
        int length = this.schematic.getLength();

        Map<String, Integer> rawMissing = new HashMap<>();
        boolean needsHoe = false;
        boolean needsWater = false;

        // Scan pending tasks once per restock trip (prioritizing lower layers first)
        int scannedTasks = 0;
        MBlockPos sPos = new MBlockPos();
        for (int wy = minY; wy <= maxY && scannedTasks < 25000; wy++) {
            for (int wz = 0; wz < length; wz++) {
                for (int wx = 0; wx < width; wx++) {
                    sPos.set(wx, wy, wz);
                    IBlockState state = this.schematic.func_180495_p(sPos);
                    Block block = state.func_177230_c();
                    if (block == Blocks.field_150350_a) continue;

                    BlockPos realPos = new BlockPos(
                        this.schematic.position.field_177962_a + wx,
                        this.schematic.position.field_177960_b + wy,
                        this.schematic.position.field_177961_c + wz
                    );
                    IBlockState mcState = world.func_180495_p(realPos);
                    Block mcBlock = mcState.func_177230_c();

                    if (block == Blocks.field_150458_ak) {
                        if (mcBlock != Blocks.field_150458_ak) {
                            needsHoe = true;
                            if (mcBlock != Blocks.field_150346_d && mcBlock != Blocks.field_150349_c) {
                                rawMissing.put("BLOCK:DIRT", rawMissing.getOrDefault("BLOCK:DIRT", 0) + 1);
                                scannedTasks++;
                            }
                        }
                    } else if (block == Blocks.field_150355_j || block == Blocks.field_150358_i) {
                        if (!cs(world, realPos)) {
                            needsWater = true;
                        }
                    } else if (!BlockStateHelper.areBlockStatesEqual(state, mcState) && mcBlock != block) {
                        ItemStack req = cc(state, block, sPos, player);
                        if (!req.func_190926_b()) {
                            String k = cb(req);
                            rawMissing.put(k, rawMissing.getOrDefault(k, 0) + 1);
                            scannedTasks++;
                        }
                    }
                }
            }
        }

        // Count what player currently holds in inventory and how many free slots exist
        Map<String, Integer> invCounts = new HashMap<>();
        int freeSlots = 0;
        for (int i = 0; i < player.field_71071_by.field_70462_a.size(); i++) {
            ItemStack st = player.field_71071_by.field_70462_a.get(i);
            if (st.func_190926_b()) {
                freeSlots++;
            } else {
                String k = cb(st);
                invCounts.put(k, invCounts.getOrDefault(k, 0) + st.func_190916_E());
            }
        }

        // 1. Reserve smart tool quotas (1 Hoe, up to 2 Water Buckets) so tools never get crowded out!
        if (needsHoe && autoHoe) {
            int haveHoe = invCounts.getOrDefault("TOOL:HOE", 0);
            if (haveHoe < 1) {
                ar.put("TOOL:HOE", 1 - haveHoe);
                freeSlots = Math.max(0, freeSlots - 1);
            }
        }
        if (needsWater && autoWater) {
            // Only count ACTUAL filled WATER_BUCKETs! Never count empty buckets as filled water buckets,
            // otherwise when 2 water buckets become 2 empty buckets, restock would allocate 0 quota for water buckets!
            int haveWaterBuckets = invCounts.getOrDefault("FLUID:WATER_BUCKET", 0);
            if (haveWaterBuckets < 2) {
                ar.put("FLUID:WATER_BUCKET", 2 - haveWaterBuckets);
                freeSlots = Math.max(0, freeSlots - (2 - haveWaterBuckets));
            }
        }

        // 2. Distribute remaining free inventory slots proportionally across all needed building materials!
        // This prevents the first chest (e.g. 54 stacks of Dirt) from filling all 36 slots and starving Potatoes/Sea Lanterns/Stone!
        List<String> neededMatKeys = new ArrayList<>();
        int totalMatMissing = 0;
        for (Map.Entry<String, Integer> e : rawMissing.entrySet()) {
            int netNeed = e.getValue() - invCounts.getOrDefault(e.getKey(), 0);
            if (netNeed > 0) {
                neededMatKeys.add(e.getKey());
                totalMatMissing += netNeed;
            }
        }

        if (neededMatKeys.isEmpty() || freeSlots <= 0) {
            return;
        }

        int numTypes = neededMatKeys.size();
        for (String k : neededMatKeys) {
            int netNeed = rawMissing.get(k) - invCounts.getOrDefault(k, 0);
            int allocatedSlots;
            if (numTypes == 1) {
                allocatedSlots = freeSlots;
            } else {
                // Proportional share with guaranteed minimum of 2 slots and cap so other materials always get room
                double ratio = (double) netNeed / (double) Math.max(1, totalMatMissing);
                int proportional = (int) Math.round(freeSlots * ratio);
                int minSlots = Math.min(3, Math.max(1, freeSlots / (numTypes * 2)));
                int maxSlots = Math.max(minSlots + 2, freeSlots - (numTypes - 1) * 2);
                allocatedSlots = MathHelper.func_76125_a(proportional, minSlots, maxSlots);
            }
            int maxItemsToFetch = Math.min(netNeed, allocatedSlots * 64);
            if (maxItemsToFetch > 0) {
                ar.put(k, maxItemsToFetch);
            }
        }

        if (urgentKey != null && !urgentKey.isEmpty() && !ar.containsKey(urgentKey)) {
            ar.put(urgentKey, 64);
        }
    }

    private String cf(WorldClient world, EntityPlayerSP player) {
        BlockPos taskPos = cm(world, player);
        if (taskPos == null) return null;
        MBlockPos sPos = new MBlockPos(
            taskPos.func_177958_n() - this.schematic.position.field_177962_a,
            taskPos.func_177956_o() - this.schematic.position.field_177960_b,
            taskPos.func_177952_p() - this.schematic.position.field_177961_c
        );
        if (!this.schematic.isInside(sPos)) return null;
        IBlockState state = this.schematic.func_180495_p(sPos);
        Block block = state.func_177230_c();
        Block mcBlock = world.func_180495_p(taskPos).func_177230_c();

        if (block == Blocks.field_150458_ak) {
            if (mcBlock == Blocks.field_150346_d || mcBlock == Blocks.field_150349_c) {
                if (autoHoe && !cg(player.field_71071_by)) {
                    au = "TOOL:HOE";
                    return "锄头";
                }
            } else if (mcBlock != Blocks.field_150458_ak) {
                ItemStack dirtReq = new ItemStack(Blocks.field_150346_d, 1, 0);
                if (dm(player.field_71071_by, dirtReq) < 0) {
                    au = "BLOCK:DIRT";
                    return "泥土";
                }
            }
            return null;
        }
        if (block == Blocks.field_150355_j || block == Blocks.field_150358_i) {
            boolean hasWaterBucket = dm(player.field_71071_by, new ItemStack(Items.field_151131_as)) >= 0;
            boolean canScoopNearbyInfiniteWater = cw(player.field_71071_by) && (ck(world, player) != null);
            if (autoWater && !hasWaterBucket && !canScoopNearbyInfiniteWater) {
                au = "FLUID:WATER_BUCKET";
                return "水桶";
            }
            return null;
        }
        ItemStack req = cc(state, block, sPos, player);
        if (!req.func_190926_b() && dm(player.field_71071_by, req) < 0) {
            au = cb(req);
            return req.func_82833_r();
        }
        return null;
    }

    private boolean cg(InventoryPlayer inv) {
        for (int i = 0; i < inv.field_70462_a.size(); i++) {
            ItemStack s = inv.field_70462_a.get(i);
            if (!s.func_190926_b() && s.func_77973_b() instanceof ItemHoe) {
                return true;
            }
        }
        return false;
    }

    private boolean ch(InventoryPlayer inv, ItemStack stack) {
        for (int i = 0; i < inv.field_70462_a.size(); i++) {
            ItemStack s = inv.field_70462_a.get(i);
            if (s.func_190926_b()) return true;
            if (s.func_77969_a(stack) && s.func_190916_E() < s.func_77976_d()) return true;
        }
        return false;
    }

    private boolean ci(InventoryPlayer inv) {
        for (int i = 0; i < inv.field_70462_a.size(); i++) {
            if (inv.field_70462_a.get(i).func_190926_b()) return false;
        }
        return true;
    }

    // =========================================================================
    // Smart Connected Task Finder (Prioritizes tasks attached to existing solid neighbors!)
    // =========================================================================
    // =========================================================================
    // Smart Farming Pipeline:
    // 1. Place Dirt base & Trench walls first
    // 2. Fill Water trenches BEFORE tilling dirt into farmland (so farmland is hydrated immediately and never decays back to dirt!)
    // 3. Till hydrated dirt into farmland -> IMMEDIATELY plant crops (potatoes) on top!
    // =========================================================================
    private boolean cj(WorldClient world, BlockPos dirtRealPos, BlockPos dirtSchemPos) {
        if (!autoWater || this.schematic == null) {
            return true;
        }
        boolean blueprintHasNearbyWater = false;
        for (int dy = 0; dy <= 1; dy++) {
            for (int dz = -4; dz <= 4; dz++) {
                for (int dx = -4; dx <= 4; dx++) {
                    BlockPos sCheck = dirtSchemPos.func_177982_a(dx, dy, dz);
                    if (!this.schematic.isInside(sCheck)) continue;
                    if (ct(sCheck)) {
                        blueprintHasNearbyWater = true;
                        BlockPos rCheck = dirtRealPos.func_177982_a(dx, dy, dz);
                        Block rb = world.func_180495_p(rCheck).func_177230_c();
                        if (rb == Blocks.field_150355_j || rb == Blocks.field_150358_i) {
                            return true; // Hydrated! Water is already present within 4 blocks!
                        }
                    }
                }
            }
        }
        // If blueprint has no water within 4 blocks of this farmland, allow tilling;
        // otherwise wait until the nearby water trench is filled first!
        return !blueprintHasNearbyWater;
    }

    private BlockPos ck(WorldClient world, EntityPlayerSP player) {
        if (world == null || player == null) return null;
        BlockPos pPos = new BlockPos(player.field_70165_t, player.field_70163_u, player.field_70161_v);
        BlockPos best = null;
        double bestDistSq = Double.MAX_VALUE;
        for (int dy = -3; dy <= 3; dy++) {
            for (int dz = -24; dz <= 24; dz++) {
                for (int dx = -24; dx <= 24; dx++) {
                    BlockPos cand = pPos.func_177982_a(dx, dy, dz);
                    if (!cs(world, cand)) continue;
                    if (cu(world, cand) >= 2) {
                        double dSq = player.func_174831_c(cand);
                        if (dSq < bestDistSq) {
                            bestDistSq = dSq;
                            best = cand;
                        }
                    }
                }
            }
        }
        return best;
    }

    private boolean cl(WorldClient world, BlockPos realPos) {
        int ty = realPos.func_177956_o();
        for (int dy = 0; dy <= 1; dy++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dx = -2; dx <= 2; dx++) {
                    if (dx == 0 && dz == 0) continue;
                    BlockPos cand = new BlockPos(realPos.func_177958_n() + dx, ty + dy, realPos.func_177952_p() + dz);
                    if (bo(world, cand)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private BlockPos cm(WorldClient world, EntityPlayerSP player) {
        // 1. O(1) Tick Cache: While walking between placements, reuse cached target for 10 ticks (0.5s)
        //    so we never scan the schematic twice per tick or on every single render frame!
        if (ai > 0 && ah != null && !ac.containsKey(ah)) {
            return ah;
        }
        ai = 10;

        int minY = 0;
        int maxY = this.schematic.func_72800_K() - 1;
        if (this.schematic.layerMode == SchematicWorld.LayerMode.SINGLE_LAYER) {
            minY = maxY = this.schematic.renderingLayer;
        } else if (this.schematic.layerMode == SchematicWorld.LayerMode.ALL_BELOW) {
            maxY = Math.min(maxY, this.schematic.renderingLayer);
        }

        boolean hasWaterBucket = dm(player.field_71071_by, new ItemStack(Items.field_151131_as)) >= 0;
        boolean hasEmptyBkt = cw(player.field_71071_by);
        BlockPos nearestInfiniteWater = (!hasWaterBucket && hasEmptyBkt) ? ck(world, player) : null;
        boolean canExecuteWaterTask = hasWaterBucket || (nearestInfiniteWater != null);

        int width = this.schematic.getWidth();
        int length = this.schematic.getLength();
        int height = this.schematic.func_72800_K();
        int bx = this.schematic.position.field_177962_a;
        int by = this.schematic.position.field_177960_b;
        int bz = this.schematic.position.field_177961_c;
        int playerFootY = bh(world, player).func_177956_o();

        // -----------------------------------------------------------------
        // Major Farm Deck Grouping (Solves intermediate stone wall layers wy=3,4,8,9,13,14,18,19!):
        // In a 5-deck farm (23 layers total), there are only 5 major farm decks (every 5 Y-levels: 0..4, 5..9, 10..14, 15..19, 20..22).
        // The intermediate 64-block stone wall rings (wy=3,4 etc.) belong to their major farm deck and must NEVER be treated as a separate floor!
        // When a major farm deck's main layers (or overall deck) reach >= 96% completion, the ENTIRE deck (including its intermediate wall rings!)
        // promotes together so the bot immediately climbs stairs to the next major farm deck!
        // -----------------------------------------------------------------
        BlockPos bestAnchoredPos = null;
        double bestAnchoredScore = Double.MAX_VALUE;
        BlockPos bestBridgeablePos = null;
        double bestBridgeableScore = Double.MAX_VALUE;

        MBlockPos sPos = new MBlockPos();
        int totalDecks = (height + 4) / 5;
        for (int deckIdx = 0; deckIdx < totalDecks; deckIdx++) {
            int deckStartY = Math.max(minY, deckIdx * 5);
            int deckEndY = Math.min(maxY, deckIdx * 5 + 4);
            if (deckStartY > deckEndY) continue;

            // Early-Deck Exit Optimization:
            // If we already found a non-deferred build task on the current major farm deck, NEVER scan upper farm decks!
            if (bestAnchoredPos != null && bestAnchoredScore < (deckIdx * 5) * 100000.0D) {
                break;
            }

            // Calculate completion of this Major Farm Deck (and its main farming layers wy = deckIdx*5 .. deckIdx*5+2)
            int deckMainTot = 0;
            int deckMainDn = 0;
            int[] layerTot = new int[height];
            int[] layerDn = new int[height];
            int maxLayerInDeck = 0;

            for (int wy = deckStartY; wy <= deckEndY; wy++) {
                int tot = 0;
                int dn = 0;
                for (int wz = 0; wz < length; wz++) {
                    for (int wx = 0; wx < width; wx++) {
                        sPos.set(wx, wy, wz);
                        Block b = this.schematic.func_180495_p(sPos).func_177230_c();
                        if (b == Blocks.field_150350_a) continue;
                        tot++;
                        Block mcB = world.func_180495_p(new BlockPos(bx + wx, by + wy, bz + wz)).func_177230_c();
                        if (mcB == b || (b == Blocks.field_150355_j && mcB == Blocks.field_150358_i)) {
                            dn++;
                        }
                    }
                }
                layerTot[wy] = tot;
                layerDn[wy] = dn;
                if (tot > maxLayerInDeck) maxLayerInDeck = tot;
                if (wy <= deckIdx * 5 + 2) {
                    deckMainTot += tot;
                    deckMainDn += dn;
                }
            }

            // A Major Farm Deck is nearly finished once its main farm layers (base + farmland + water + crops) reach >= 96% completion!
            // Once `deckMainNearlyFinished` is true, even the intermediate 64-block stone walls (wy=3,4) that aren't within immediate 4.5-block reach
            // are deferred together with the deck so the bot immediately climbs stairs to the next major farm deck!
            boolean deckMainNearlyFinished = (deckMainTot >= 100) && (deckMainDn >= (int) (deckMainTot * 0.96D));

            for (int wy = deckStartY; wy <= deckEndY; wy++) {
                if (layerTot[wy] == 0 || layerDn[wy] == layerTot[wy]) {
                    continue;
                }
                boolean isMinorWallLayer = bi(layerTot[wy], maxLayerInDeck);
                boolean layerNearlyFinished = deckMainNearlyFinished
                    || ((layerTot[wy] >= 30) && (layerDn[wy] >= (int) (layerTot[wy] * 0.96D)));
                int subLayerOffset = wy - (deckIdx * 5);

                for (int wz = 0; wz < length; wz++) {
                    for (int wx = 0; wx < width; wx++) {
                        sPos.set(wx, wy, wz);
                        IBlockState state = this.schematic.func_180495_p(sPos);
                        Block block = state.func_177230_c();
                        if (block == Blocks.field_150350_a) {
                            continue;
                        }

                        BlockPos realPos = new BlockPos(bx + wx, by + wy, bz + wz);
                        if (ac.containsKey(realPos)) {
                            continue;
                        }
                        double distSqToPlayer = player.func_174831_c(realPos);
                        // If the main farm deck is >= 96% finished (or this specific layer is >= 96% finished),
                        // defer any straggler or distant intermediate stone wall block (> 4.5 blocks away) so we immediately climb up to the next major farm deck!
                        double stragglerDeferPenalty = (layerNearlyFinished && (distSqToPlayer > 20.25D || ad.getOrDefault(realPos, 0) > 0))
                            ? 3000000.0D
                            : 0.0D;

                        // Unified Major-Deck Base Score:
                        // All sub-layers within the SAME major farm deck (base wy+0, farmland/water wy+1, crops wy+2, wall rings wy+3,4)
                        // share the same major deck base score (`deckIdx * 500000.0D`)!
                        // Why? Because on upper floors (2F..5F), the sea-lantern trench bottoms (wy+0) are spaced 7 blocks apart with void air between them,
                        // and can ONLY be reached by continuously extending the dirt/farmland bridge layer (wy+1) outward from the player's feet!
                        // If wy+0 had a -100,000 lower score than wy+1, the bot would target an unreachable wy+0 block across a 13-block void instead of placing wy+1 dirt at its feet!
                        double deckBaseScore = deckIdx * 500000.0D;

                        IBlockState mcState = world.func_180495_p(realPos);
                        Block mcBlock = mcState.func_177230_c();

                        // 1. Water Trench Filling
                        if (block == Blocks.field_150355_j || block == Blocks.field_150358_i) {
                            Integer reqLevel = (Integer) state.func_177229_b(BlockLiquid.field_176367_b);
                            if (reqLevel != null && reqLevel.intValue() != 0) {
                                continue;
                            }
                            if (autoWater && canExecuteWaterTask && !cs(world, realPos)) {
                                double score = distSqToPlayer + deckBaseScore - 30.0D + stragglerDeferPenalty;
                                if (score < bestAnchoredScore && !cv(world, player, realPos, sPos, 4096.0D)) {
                                    BlockPos effectiveWaterNavPos = (!hasWaterBucket && nearestInfiniteWater != null && player.func_174831_c(nearestInfiniteWater) > 16.0D)
                                        ? nearestInfiniteWater
                                        : realPos;
                                    bestAnchoredScore = score;
                                    bestAnchoredPos = effectiveWaterNavPos;
                                }
                            }
                            continue;
                        }

                        boolean needsWork = false;
                        boolean requiresSolidAnchor = false;
                        double priorityBonus = isMinorWallLayer ? 35.0D : (subLayerOffset == 0 ? -25.0D : 0.0D);
                        boolean needsHydrationCheck = false;

                        if (block == Blocks.field_150458_ak) {
                            if (mcBlock == Blocks.field_150346_d || mcBlock == Blocks.field_150349_c) {
                                if (ClusterCoordinator.roleMode == ClusterCoordinator.ROLE_BUILD_WATER) {
                                    continue;
                                }
                                Block upBlock = world.func_180495_p(realPos.func_177984_a()).func_177230_c();
                                needsWork = autoHoe && (world.func_175623_d(realPos.func_177984_a()) || upBlock instanceof BlockLiquid || upBlock instanceof BlockFluidBase);
                                needsHydrationCheck = true;
                            } else if (mcBlock != Blocks.field_150458_ak) {
                                if (ClusterCoordinator.roleMode == ClusterCoordinator.ROLE_FARM_PLANT) {
                                    continue;
                                }
                                needsWork = world.func_175623_d(realPos) || (mcBlock instanceof BlockLiquid) || (mcBlock instanceof BlockFluidBase) || mcBlock.func_176200_f(world, realPos);
                                requiresSolidAnchor = true;
                                priorityBonus = -18.0D; // Prioritize extending the dirt walking deck outward from player's feet!
                            }
                        } else if (block == Blocks.field_150469_bN || block instanceof BlockCrops || block == Blocks.field_150388_bm) {
                            if (ClusterCoordinator.roleMode == ClusterCoordinator.ROLE_BUILD_WATER) {
                                continue;
                            }
                            Block soilBlock = world.func_180495_p(realPos.func_177977_b()).func_177230_c();
                            boolean validSoil = (block == Blocks.field_150388_bm)
                                ? (soilBlock == Blocks.field_150425_aM)
                                : (soilBlock == Blocks.field_150458_ak);
                            needsWork = autoPlant && (mcBlock != block) && validSoil && world.func_175623_d(realPos);
                            priorityBonus = -45.0D;
                        } else {
                            if (ClusterCoordinator.roleMode == ClusterCoordinator.ROLE_FARM_PLANT) {
                                continue;
                            }
                            needsWork = !BlockStateHelper.areBlockStatesEqual(state, mcState)
                                && (world.func_175623_d(realPos) || (mcBlock instanceof BlockLiquid) || (mcBlock instanceof BlockFluidBase) || mcBlock.func_176200_f(world, realPos));
                            requiresSolidAnchor = true;
                        }

                        if (needsWork) {
                            boolean isUpperMajorDeck = (!isMinorWallLayer) && (realPos.func_177956_o() >= playerFootY + 3);
                            double optimisticScore = distSqToPlayer + deckBaseScore - (isUpperMajorDeck ? 15000.0D : 45.0D) + stragglerDeferPenalty;
                            if (optimisticScore >= bestAnchoredScore && optimisticScore >= bestBridgeableScore) {
                                continue;
                            }

                            boolean hasAnchor = !requiresSolidAnchor || hasSolidNeighbor(world, realPos);
                            if (!hasAnchor && optimisticScore >= bestBridgeableScore) {
                                continue;
                            }

                            if (requiresSolidAnchor && ClusterCoordinator.intersectsAnyTeammateOrOtherPlayer(world, player, realPos)) {
                                continue;
                            }
                            if (needsHydrationCheck) {
                                priorityBonus = cj(world, realPos, sPos) ? -15.0D : 350.0D;
                            }
                            // Anti-Void-Island Penalty on Upper Decks (deckIdx >= 1):
                            // If a task on an upper deck is > 4.5 blocks away (`distSqToPlayer > 20.25D`) and has NO passable stand node within 2 blocks on that deck
                            // (e.g., an isolated wall/lantern block resting on the lower floor's west wall across an unbuilt void gap),
                            // add +60,000 penalty so we ALWAYS extend the connected dirt deck from our feet first!
                            double disconnectedVoidIslandPenalty = 0.0D;
                            if (deckIdx >= 1 && !isUpperMajorDeck && distSqToPlayer > 20.25D && hasAnchor && !cl(world, realPos)) {
                                disconnectedVoidIslandPenalty = 60000.0D;
                            }
                            double upperFrontierBonus = (isUpperMajorDeck && hasAnchor && cl(world, realPos))
                                ? -15000.0D
                                : 0.0D;
                            double coopPenalty = ClusterCoordinator.getCoopTaskScorePenalty(realPos, wx, wz, width, length);
                            double score = distSqToPlayer + deckBaseScore + priorityBonus + upperFrontierBonus + disconnectedVoidIslandPenalty + coopPenalty + stragglerDeferPenalty;
                            if (requiresSolidAnchor && (cq(player, realPos) || cr(world, player, realPos))) {
                                score += 500.0D;
                            }
                            if (hasAnchor) {
                                if (score < bestAnchoredScore) {
                                    bestAnchoredScore = score;
                                    bestAnchoredPos = realPos;
                                }
                            } else if (score < bestBridgeableScore) {
                                bestBridgeableScore = score;
                                bestBridgeablePos = realPos;
                            }
                        }
                    }
                }
            }
        }
        ah = (bestAnchoredPos != null) ? bestAnchoredPos : bestBridgeablePos;
        return ah;
    }

    // =========================================================================
    // Main Printing Execution (Strictly NO mid-air placement; nearest-first connected extension)
    // =========================================================================
    public boolean print(WorldClient world, EntityPlayerSP player) {
        if (checkServerCaptchaAndGuiGuard(world, player)) {
            return false;
        }
        if (restockState != RESTOCK_IDLE) {
            return false;
        }
        // Pause background placement ONLY when an actual Container GUI (Inventory, Chest, ShulkerBox) is open!
        // When alt-tabbed to the browser (GuiIngameMenu) or chatting (GuiChat), keep building seamlessly in background!
        if (isContainerGuiOpen(player)) {
            return false;
        }

        double dX = ClientProxy.playerPosition.x - this.schematic.position.field_177962_a;
        double dY = ClientProxy.playerPosition.y - this.schematic.position.field_177960_b;
        double dZ = ClientProxy.playerPosition.z - this.schematic.position.field_177961_c;
        int x = (int) Math.floor(dX);
        int y = (int) Math.floor(dY);
        int z = (int) Math.floor(dZ);
        int range = ConfigurationHandler.placeDistance;

        int minX = Math.max(0, x - range);
        int maxX = Math.min(this.schematic.getWidth() - 1, x + range);
        int minY = Math.max(0, y - range);
        int maxY = Math.min(this.schematic.func_72800_K() - 1, y + range);
        int minZ = Math.max(0, z - range);
        int maxZ = Math.min(this.schematic.getLength() - 1, z + range);

        if (minX > maxX || minY > maxY || minZ > maxZ) {
            return false;
        }

        int slot = player.field_71071_by.field_70461_c;
        boolean isSneaking = player.func_70093_af();

        switch (this.schematic.layerMode) {
            case ALL:
                break;
            case SINGLE_LAYER:
                if (this.schematic.renderingLayer < minY || this.schematic.renderingLayer > maxY) {
                    return false;
                }
                minY = maxY = this.schematic.renderingLayer;
                break;
            case ALL_BELOW:
                if (this.schematic.renderingLayer < minY) {
                    return false;
                }
                maxY = Math.min(maxY, this.schematic.renderingLayer);
                break;
        }

        final double blockReachDistance = this.minecraft.field_71442_b.func_78757_d() - 0.1D;
        final double blockReachDistanceSq = blockReachDistance * blockReachDistance;

        // Never place blocks or re-trigger restock while a restock trip is currently in progress!
        if (restockState != RESTOCK_IDLE) {
            return false;
        }
        // Step 0: If autoWater is ON and we have an Empty Bucket (Items.BUCKET) in inventory, scoop nearby infinite water
        if (autoWater && cw(player.field_71071_by)) {
            if (cx(world, player)) {
                player.field_71071_by.field_70461_c = slot;
                dj();
                return true;
            }
        }

        // Collect all in-reach candidate schematic positions and sort them by Y ascending, then distance to player ascending!
        // This guarantees we ALWAYS build outward from the blocks closest to the player (connected to the ground), NEVER jumping to mid-air!
        List<BlockPos> candidates = new ArrayList<>();
        for (MBlockPos pos : BlockPosHelper.getAllInBoxXZY(minX, minY, minZ, maxX, maxY, maxZ)) {
            if (!this.schematic.isInside(pos)) {
                continue;
            }
            BlockPos realPos = new BlockPos(
                this.schematic.position.field_177962_a + pos.func_177958_n(),
                this.schematic.position.field_177960_b + pos.func_177956_o(),
                this.schematic.position.field_177961_c + pos.func_177952_p()
            );
            if (player.func_174831_c(realPos) <= blockReachDistanceSq) {
                candidates.add(new BlockPos(pos.func_177958_n(), pos.func_177956_o(), pos.func_177952_p()));
            }
        }

        final int sx = this.schematic.position.field_177962_a;
        final int sy = this.schematic.position.field_177960_b;
        final int sz = this.schematic.position.field_177961_c;
        // Sort in-reach candidates so that:
        // 1. Water trench filling & planting crops on existing farmland happen FIRST on the same deck level!
        // 2. Lower layers are built before higher layers (with crops at wy bound to their farmland at wy-1).
        Collections.sort(candidates, new Comparator<BlockPos>() {
            private int cn(BlockPos p) {
                Block b = SchematicPrinter.this.schematic.func_180495_p(p).func_177230_c();
                if (b == Blocks.field_150469_bN || b instanceof BlockCrops || b == Blocks.field_150388_bm) {
                    return Math.max(0, p.func_177956_o() - 1);
                }
                return p.func_177956_o();
            }

            private int co(BlockPos p) {
                Block b = SchematicPrinter.this.schematic.func_180495_p(p).func_177230_c();
                // Order 0: Fill enclosed water trenches FIRST so surrounding farmland will be hydrated!
                if (b == Blocks.field_150355_j || b == Blocks.field_150358_i) return 0;
                // Order 1: Plant crops IMMEDIATELY on any already-tilled farmland!
                if (b == Blocks.field_150469_bN || b instanceof BlockCrops || b == Blocks.field_150388_bm) return 1;
                // Order 2: Place solid blocks / dirt & till hydrated dirt
                return 2;
            }

            @Override
            public int compare(BlockPos a, BlockPos b) {
                int la = cn(a);
                int lb = cn(b);
                if (la != lb) {
                    return Integer.compare(la, lb);
                }
                int oa = co(a);
                int ob = co(b);
                if (oa != ob) {
                    return Integer.compare(oa, ob);
                }
                double da = player.func_174818_b(new BlockPos(sx + a.func_177958_n(), sy + a.func_177956_o(), sz + a.func_177952_p()));
                double db = player.func_174818_b(new BlockPos(sx + b.func_177958_n(), sy + b.func_177956_o(), sz + b.func_177952_p()));
                return Double.compare(da, db);
            }
        });

        List<BlockPos> unanchoredSolidTargets = new ArrayList<>();

        int playerFootY = bh(world, player).func_177956_o();
        boolean navigatingToUpperFloor = (currentTargetPos != null && currentTargetPos.func_177956_o() >= playerFootY + 3);
        for (int pass = 0; pass < 1; pass++) {
            for (BlockPos pos : candidates) {
                int wx = pos.func_177958_n();
                int wy = pos.func_177956_o();
                int wz = pos.func_177952_p();
                BlockPos realPos = new BlockPos(sx + wx, sy + wy, sz + wz);

                // While we are still on the lower major deck walking to the stairs to climb up (`navigatingToUpperFloor`),
                // do NOT place upper-deck ceiling blocks (>= playerFootY + 3) from underneath!
                // Note: Intermediate stone walls at playerFootY + 1 and playerFootY + 2 (wy=3,4) ARE allowed to be placed directly!
                if (navigatingToUpperFloor && realPos.func_177956_o() >= playerFootY + 3) {
                    continue;
                }

                IBlockState state = this.schematic.func_180495_p(pos);
                IBlockState mcState = world.func_180495_p(realPos);
                Block block = state.func_177230_c();
                Block mcBlock = mcState.func_177230_c();

                boolean isWaterTask = (block == Blocks.field_150355_j || block == Blocks.field_150358_i);

                if (this.timeout[wx][wy][wz] > 0) {
                    this.timeout[wx][wy][wz] = (byte) (this.timeout[wx][wy][wz] - 1);
                    continue;
                }
                if (ClusterCoordinator.isBlockClaimedByTeammate(realPos)) {
                    continue;
                }

                // -----------------------------------------------------------------
                // Special Survival Pipeline 1: Farmland (耕地: 先放泥土围好水沟 -> 等水沟补水完毕 -> 锄成湿耕地)
                // -----------------------------------------------------------------
                if (block == Blocks.field_150458_ak) {
                    if (mcBlock == Blocks.field_150458_ak) {
                        continue;
                    }
                    if (mcBlock == Blocks.field_150346_d || mcBlock == Blocks.field_150349_c) {
                        if (ClusterCoordinator.roleMode == ClusterCoordinator.ROLE_BUILD_WATER) {
                            continue;
                        }
                        BlockPos upPos = realPos.func_177984_a();
                        Block upBlock = world.func_180495_p(upPos).func_177230_c();
                        if ((upBlock instanceof BlockLiquid || upBlock instanceof BlockFluidBase) && cs(world, upPos)) {
                            dk(player, true);
                            if (dh(world, player, upPos, Blocks.field_150346_d.func_176223_P(), new ItemStack(Blocks.field_150346_d, 1, 0))) {
                                this.minecraft.field_71442_b.func_180511_b(upPos, EnumFacing.DOWN);
                                if (!ConfigurationHandler.placeInstantly) {
                                    player.field_71071_by.field_70461_c = slot;
                                    dk(player, isSneaking);
                                    dj();
                                    return true;
                                }
                            }
                        }
                        if (autoHoe && world.func_175623_d(upPos)) {
                            dk(player, false);
                            if (cy(world, player, realPos)) {
                                currentTargetPos = realPos;
                                this.timeout[wx][wy][wz] = (byte) Math.min(10, ConfigurationHandler.timeout);
                                if (!ConfigurationHandler.placeInstantly) {
                                    player.field_71071_by.field_70461_c = slot;
                                    dj();
                                    return true;
                                }
                            } else {
                                au = "TOOL:HOE";
                                bb(player, "锄头");
                            }
                        }
                        continue;
                    }
                    if (!world.func_175623_d(realPos) && !(mcBlock instanceof BlockLiquid) && !(mcBlock instanceof BlockFluidBase) && !mcBlock.func_176200_f(world, realPos)) {
                        continue;
                    }
                    // Strictly forbid mid-air placement: must have at least one solid adjacent neighbor!
                    if (!hasSolidNeighbor(world, realPos)) {
                        unanchoredSolidTargets.add(realPos);
                        continue;
                    }
                    dk(player, true);
                    ItemStack dirtStack = new ItemStack(Blocks.field_150346_d, 1, 0);
                    if (dh(world, player, realPos, Blocks.field_150346_d.func_176223_P(), dirtStack)) {
                        currentTargetPos = realPos;
                        this.timeout[wx][wy][wz] = (byte) Math.min(6, ConfigurationHandler.timeout);
                        if (!ConfigurationHandler.placeInstantly) {
                            player.field_71071_by.field_70461_c = slot;
                            dk(player, isSneaking);
                            dj();
                            return true;
                        }
                    } else if (dm(player.field_71071_by, dirtStack) < 0) {
                        au = "BLOCK:DIRT";
                        bb(player, "泥土");
                    }
                    continue;
                }

                // -----------------------------------------------------------------
                // Special Survival Pipeline 2: Crops / Potatoes (土豆苗/农作物: 等下方变耕地后自动切土豆右键播种)
                // -----------------------------------------------------------------
                if (block == Blocks.field_150469_bN || block instanceof BlockCrops || block == Blocks.field_150388_bm) {
                    if (!autoPlant || mcBlock == block) {
                        continue;
                    }
                    BlockPos soilPos = realPos.func_177977_b();
                    Block soilBlock = world.func_180495_p(soilPos).func_177230_c();
                    boolean validSoil = (block == Blocks.field_150388_bm)
                        ? (soilBlock == Blocks.field_150425_aM)
                        : (soilBlock == Blocks.field_150458_ak);
                    if (!validSoil || !world.func_175623_d(realPos)) {
                        continue;
                    }
                    ItemStack seedStack;
                    if (block == Blocks.field_150469_bN) {
                        seedStack = new ItemStack(Items.field_151174_bG);
                    } else {
                        seedStack = BlockStateToItemStack.getItemStack(state, new RayTraceResult(player), this.schematic, pos, player);
                    }
                    dk(player, false);
                    if (cz(world, player, soilPos, seedStack)) {
                        currentTargetPos = realPos;
                        this.timeout[wx][wy][wz] = (byte) Math.min(12, ConfigurationHandler.timeout);
                        if (!ConfigurationHandler.placeInstantly) {
                            player.field_71071_by.field_70461_c = slot;
                            dj();
                            return true;
                        }
                    } else if (dm(player.field_71071_by, seedStack) < 0) {
                        au = cb(seedStack);
                        bb(player, "土豆/种子");
                    }
                    continue;
                }

                // -----------------------------------------------------------------
                // Special Survival Pipeline 3: Water Source (挡水墙先成型校验 + 隔格无限水跃迁合成 + 自动水桶放水)
                // -----------------------------------------------------------------
                if (isWaterTask) {
                    if (!autoWater) {
                        continue;
                    }
                    Integer reqLevel = (Integer) state.func_177229_b(BlockLiquid.field_176367_b);
                    if (reqLevel != null && reqLevel.intValue() != 0) {
                        continue;
                    }
                    if (cs(world, realPos)) {
                        continue;
                    }
                    if (cv(world, player, realPos, pos, blockReachDistanceSq)) {
                        continue;
                    }
                    dk(player, false);
                    if (dc(world, player, realPos)) {
                        currentTargetPos = realPos;
                        this.timeout[wx][wy][wz] = 20;
                        if (!ConfigurationHandler.placeInstantly) {
                            player.field_71071_by.field_70461_c = slot;
                            dj();
                            return true;
                        }
                    } else if (dm(player.field_71071_by, new ItemStack(Items.field_151131_as)) < 0
                            && (!cw(player.field_71071_by) || ck(world, player) == null)) {
                        au = "FLUID:WATER_BUCKET";
                        bb(player, "水桶");
                    }
                    continue;
                }

                // -----------------------------------------------------------------
                // Standard BlockDestroy / Sync / Solid BlockPlacement Pipeline
                // -----------------------------------------------------------------
                if (ConfigurationHandler.destroyBlocks) {
                    if (!world.func_175623_d(realPos) && this.schematic.func_175623_d(pos)) {
                        this.minecraft.field_71442_b.func_180511_b(realPos, EnumFacing.DOWN);
                        this.timeout[wx][wy][wz] = (byte) ConfigurationHandler.timeout;
                        if (!ConfigurationHandler.destroyInstantly) {
                            dk(player, isSneaking);
                            return true;
                        }
                    }
                }

                if (this.schematic.func_175623_d(pos)) {
                    continue;
                }

                if (BlockStateHelper.areBlockStatesEqual(state, mcState)) {
                    NBTSync handler = SyncRegistry.INSTANCE.getHandler(block);
                    if (handler != null) {
                        this.timeout[wx][wy][wz] = (byte) ConfigurationHandler.timeout;
                        Integer tries = this.syncBlacklist.get(realPos);
                        if (tries == null) {
                            tries = 0;
                        } else if (tries >= 10) {
                            continue;
                        }
                        this.syncBlacklist.put(realPos, tries + 1);
                        if (handler.execute(player, this.schematic, pos, world, realPos)) {
                            dk(player, isSneaking);
                            return true;
                        }
                    }
                    continue;
                }

                if (!world.func_175623_d(realPos) && !(mcBlock instanceof BlockLiquid) && !(mcBlock instanceof BlockFluidBase) && !mcBlock.func_176200_f(world, realPos)) {
                    continue;
                }

                // Strictly forbid mid-air placement: must have at least one solid adjacent neighbor!
                if (!hasSolidNeighbor(world, realPos)) {
                    unanchoredSolidTargets.add(realPos);
                    continue;
                }

                ItemStack stack = BlockStateToItemStack.getItemStack(state, new RayTraceResult(player), this.schematic, pos, player);
                if (stack.func_190926_b()) {
                    continue;
                }

                dk(player, true);
                if (dh(world, player, realPos, state, stack)) {
                    currentTargetPos = realPos;
                    this.timeout[wx][wy][wz] = (byte) ConfigurationHandler.timeout;
                    if (!ConfigurationHandler.placeInstantly) {
                        player.field_71071_by.field_70461_c = slot;
                        dk(player, isSneaking);
                        dj();
                        return true;
                    }
                } else if (dm(player.field_71071_by, stack) < 0) {
                    au = cb(stack);
                    bb(player, stack.func_82833_r());
                }
            }

            // End of Pass 0: If no directly-anchored block could be placed, but there is an unanchored target block
            // (e.g. diagonal Sea Lantern at Y-1 or across a 1-block water trench), place 1 real physical bridge block attached to an existing solid face!
            // BUG-06 Fix: Do NOT place scaffolding bridge blocks while player is submerged in water!
            if (pass == 0 && autoBridge && !unanchoredSolidTargets.isEmpty() && !bc(world, player)) {
                if (cp(world, player, unanchoredSolidTargets, blockReachDistanceSq)) {
                    recordProgress("物理垫脚搭桥");
                    player.field_71071_by.field_70461_c = slot;
                    dk(player, isSneaking);
                    dj();
                    return true;
                }
            }
        }

        player.field_71071_by.field_70461_c = slot;
        dk(player, isSneaking);
        dj();
        return false;
    }

    // =========================================================================
    // Real Physical Scaffolding Bridge (100% attached to existing solid faces, ZERO mid-air clicks)
    // =========================================================================
    private boolean cp(WorldClient world, EntityPlayerSP player, List<BlockPos> unanchoredTargets, double reachSq) {
        ItemStack bridgeStack = new ItemStack(Blocks.field_150346_d, 1, 0);
        if (dm(player.field_71071_by, bridgeStack) < 0 && !dd()) {
            bridgeStack = new ItemStack(Blocks.field_150348_b, 1, 0);
        }
        EnumFacing[] bridgeSearchOrder = new EnumFacing[]{
            EnumFacing.DOWN, EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.WEST, EnumFacing.EAST, EnumFacing.UP
        };

        // Pass A: Direct 1-step neighbor of an unanchored target that already touches an existing solid block
        // (Prefer positions outside water trenches, such as underneath farmland at Y-1)
        for (int allowWaterTrench = 0; allowWaterTrench <= 1; allowWaterTrench++) {
            for (BlockPos target : unanchoredTargets) {
                for (EnumFacing dir : bridgeSearchOrder) {
                    BlockPos bridgePos = target.func_177972_a(dir);
                    if (player.func_174831_c(bridgePos) > reachSq) {
                        continue;
                    }
                    if (!world.func_175623_d(bridgePos) && !world.func_180495_p(bridgePos).func_177230_c().func_176200_f(world, bridgePos)) {
                        continue;
                    }
                    if (cq(player, bridgePos)) {
                        continue;
                    }
                    BlockPos sBridge = new BlockPos(
                        bridgePos.func_177958_n() - this.schematic.position.field_177962_a,
                        bridgePos.func_177956_o() - this.schematic.position.field_177960_b,
                        bridgePos.func_177952_p() - this.schematic.position.field_177961_c
                    );
                    if (allowWaterTrench == 0 && ct(sBridge)) {
                        continue;
                    }
                    if (hasSolidNeighbor(world, bridgePos)) {
                        dk(player, true);
                        if (dh(world, player, bridgePos, Blocks.field_150346_d.func_176223_P(), bridgeStack)) {
                            currentTargetPos = bridgePos;
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    private boolean cq(EntityPlayerSP player, BlockPos pos) {
        double px = player.field_70165_t;
        double py = player.field_70163_u;
        double pz = player.field_70161_v;
        return (px + 0.42D > pos.func_177958_n() && px - 0.42D < pos.func_177958_n() + 1.0D)
            && (py + 1.90D > pos.func_177956_o() && py - 0.05D < pos.func_177956_o() + 1.0D)
            && (pz + 0.42D > pos.func_177952_p() && pz - 0.42D < pos.func_177952_p() + 1.0D);
    }

    private boolean cr(WorldClient world, EntityPlayerSP player, BlockPos pos) {
        if (world == null || player == null || pos == null) return false;
        // Never place blocks right next to or above the player while player is in water!
        if (bc(world, player)) {
            if (player.func_174831_c(pos) <= 3.2D && pos.func_177956_o() >= MathHelper.func_76128_c(player.field_70163_u)) {
                return true;
            }
        }
        BlockPos pFoot = new BlockPos(player.field_70165_t, Math.floor(player.field_70163_u + 0.1D), player.field_70161_v);
        if (pos.equals(pFoot) || pos.equals(pFoot.func_177984_a())) {
            return true;
        }
        // Only check surrounding exits if pos is adjacent to player's body or head
        if (pos.func_177951_i(pFoot) > 3.0D) {
            return false;
        }
        int remainingOpenExits = 0;
        for (EnumFacing f : EnumFacing.Plane.HORIZONTAL.func_179516_a()) {
            BlockPos adjFoot = pFoot.func_177972_a(f);
            BlockPos adjHead = adjFoot.func_177984_a();
            boolean footClear = !adjFoot.equals(pos) && bm(world, adjFoot);
            boolean headClear = !adjHead.equals(pos) && bm(world, adjHead);
            if (footClear && headClear) {
                remainingOpenExits++;
            }
        }
        // Never allow placing a block that seals the player's last remaining horizontal escape route!
        return remainingOpenExits == 0;
    }

    private boolean cs(World world, BlockPos pos) {
        if (world == null || pos == null) return false;
        IBlockState s = world.func_180495_p(pos);
        Block b = s.func_177230_c();
        if (b != Blocks.field_150355_j && b != Blocks.field_150358_i) {
            return false;
        }
        Integer lvl = (Integer) s.func_177229_b(BlockLiquid.field_176367_b);
        return lvl != null && lvl.intValue() == 0;
    }

    private boolean ct(BlockPos sPos) {
        if (this.schematic == null || !this.schematic.isInside(sPos)) return false;
        Block b = this.schematic.func_180495_p(sPos).func_177230_c();
        return b == Blocks.field_150355_j || b == Blocks.field_150358_i;
    }

    private int cu(World world, BlockPos pos) {
        int count = 0;
        for (EnumFacing f : EnumFacing.Plane.HORIZONTAL.func_179516_a()) {
            if (cs(world, pos.func_177972_a(f))) {
                count++;
            }
        }
        return count;
    }

    private boolean cv(WorldClient world, EntityPlayerSP player, BlockPos realPos, BlockPos schemPos, double reachSq) {
        BlockPos downReal = realPos.func_177977_b();
        Block downBlock = world.func_180495_p(downReal).func_177230_c();
        if (world.func_175623_d(downReal) || downBlock instanceof BlockLiquid || downBlock instanceof BlockFluidBase) {
            return true;
        }

        for (EnumFacing f : EnumFacing.Plane.HORIZONTAL.func_179516_a()) {
            BlockPos nSchem = schemPos.func_177972_a(f);
            if (this.schematic != null && this.schematic.isInside(nSchem)) {
                Block sb = this.schematic.func_180495_p(nSchem).func_177230_c();
                if (sb != Blocks.field_150350_a && sb != Blocks.field_150355_j && sb != Blocks.field_150358_i && !(sb instanceof BlockCrops)) {
                    BlockPos nReal = realPos.func_177972_a(f);
                    Block rb = world.func_180495_p(nReal).func_177230_c();
                    if (world.func_175623_d(nReal) || rb instanceof BlockLiquid || rb instanceof BlockFluidBase) {
                        return true;
                    }
                }
            }
        }

        int adjSources = cu(world, realPos);
        if (adjSources >= 2) {
            return true;
        }
        if (adjSources == 1) {
            for (EnumFacing f : EnumFacing.Plane.HORIZONTAL.func_179516_a()) {
                if (cs(world, realPos.func_177972_a(f))) {
                    EnumFacing opp = f.func_176734_d();
                    BlockPos nextReal = realPos.func_177972_a(opp);
                    BlockPos nextSchem = schemPos.func_177972_a(opp);
                    if (ct(nextSchem) && !cs(world, nextReal) && player.func_174831_c(nextReal) <= reachSq) {
                        Block nextDown = world.func_180495_p(nextReal.func_177977_b()).func_177230_c();
                        if (!world.func_175623_d(nextReal.func_177977_b()) && !(nextDown instanceof BlockLiquid)) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    private boolean cw(InventoryPlayer inventory) {
        return dm(inventory, new ItemStack(Items.field_151133_ar)) >= 0;
    }

    private boolean cx(WorldClient world, EntityPlayerSP player) {
        Vec3d eyes = player.func_174824_e(1.0F);
        BlockPos playerBlock = new BlockPos(player.field_70165_t, player.field_70163_u, player.field_70161_v);
        for (int dy = -2; dy <= 2; dy++) {
            for (int dz = -4; dz <= 4; dz++) {
                for (int dx = -4; dx <= 4; dx++) {
                    BlockPos candidate = playerBlock.func_177982_a(dx, dy, dz);
                    if (!cs(world, candidate)) {
                        continue;
                    }
                    BlockPos sCand = new BlockPos(
                        candidate.func_177958_n() - this.schematic.position.field_177962_a,
                        candidate.func_177956_o() - this.schematic.position.field_177960_b,
                        candidate.func_177952_p() - this.schematic.position.field_177961_c
                    );
                    boolean isStrayWater = this.schematic.isInside(sCand) && !ct(sCand);
                    if (!isStrayWater && cu(world, candidate) < 2) {
                        continue;
                    }
                    double hx = candidate.func_177958_n() + 0.5D;
                    double hy = candidate.func_177956_o() + 0.85D;
                    double hz = candidate.func_177952_p() + 0.5D;
                    double vx = hx - eyes.field_72450_a;
                    double vy = hy - eyes.field_72448_b;
                    double vz = hz - eyes.field_72449_c;
                    double dist = Math.sqrt(vx * vx + vy * vy + vz * vz);
                    if (dist > 4.6D || dist < 0.2D) {
                        continue;
                    }
                    float yaw = (float) (MathHelper.func_181159_b(vz, vx) * (180D / Math.PI)) - 90.0F;
                    float pitch = (float) (-(MathHelper.func_181159_b(vy, Math.sqrt(vx * vx + vz * vz)) * (180D / Math.PI)));

                    float f2 = MathHelper.func_76134_b(-yaw * 0.017453292F - (float) Math.PI);
                    float f3 = MathHelper.func_76126_a(-yaw * 0.017453292F - (float) Math.PI);
                    float f4 = -MathHelper.func_76134_b(-pitch * 0.017453292F);
                    float f5 = MathHelper.func_76126_a(-pitch * 0.017453292F);
                    Vec3d lookEnd = eyes.func_72441_c((double) (f3 * f4) * 5.0D, (double) f5 * 5.0D, (double) (f2 * f4) * 5.0D);
                    RayTraceResult rtr = world.func_147447_a(eyes, lookEnd, true, false, false);
                    if (rtr == null || rtr.field_72313_a != RayTraceResult.Type.BLOCK || !rtr.func_178782_a().equals(candidate)) {
                        continue;
                    }

                    if (!dl(player.field_71071_by, new ItemStack(Items.field_151133_ar))) {
                        return false;
                    }
                    dj();

                    float oldYaw = player.field_70177_z;
                    float oldPitch = player.field_70125_A;
                    player.field_70177_z = yaw;
                    player.field_70125_A = pitch;
                    player.field_71174_a.func_147297_a(new CPacketPlayer.Rotation(yaw, pitch, player.field_70122_E));
                    EnumActionResult res = this.minecraft.field_71442_b.func_187101_a(player, world, EnumHand.MAIN_HAND);
                    player.field_70177_z = oldYaw;
                    player.field_70125_A = oldPitch;
                    if (res == EnumActionResult.SUCCESS) {
                        player.func_184609_a(EnumHand.MAIN_HAND);
                        recordProgress("舀取无限水");
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean cy(WorldClient world, EntityPlayerSP player, BlockPos dirtPos) {
        if (!df(player.field_71071_by)) {
            return false;
        }
        dj();
        float hx = dirtPos.func_177958_n() + 0.5F + (c.nextFloat() - 0.5F) * 0.08F;
        float hy = dirtPos.func_177956_o() + 1.0F;
        float hz = dirtPos.func_177952_p() + 0.5F + (c.nextFloat() - 0.5F) * 0.08F;
        if (silentRotation) {
            di(player, hx, hy, hz, null, null);
        }
        Vec3d hitVec = new Vec3d(hx, hy, hz);
        EnumActionResult res = this.minecraft.field_71442_b.func_187099_a(player, world, dirtPos, EnumFacing.UP, hitVec, EnumHand.MAIN_HAND);
        if (res == EnumActionResult.SUCCESS) {
            player.func_184609_a(EnumHand.MAIN_HAND);
            recordProgress("锄头耕地");
            return true;
        }
        return false;
    }

    private boolean cz(WorldClient world, EntityPlayerSP player, BlockPos soilPos, ItemStack seedStack) {
        if (seedStack == null || seedStack.func_190926_b()) {
            return false;
        }
        if (!dl(player.field_71071_by, seedStack)) {
            return false;
        }
        dj();
        float hx = soilPos.func_177958_n() + 0.5F + (c.nextFloat() - 0.5F) * 0.08F;
        float hy = soilPos.func_177956_o() + 0.9375F;
        float hz = soilPos.func_177952_p() + 0.5F + (c.nextFloat() - 0.5F) * 0.08F;
        if (silentRotation) {
            di(player, hx, hy, hz, null, null);
        }
        Vec3d hitVec = new Vec3d(hx, hy, hz);
        EnumActionResult res = this.minecraft.field_71442_b.func_187099_a(player, world, soilPos, EnumFacing.UP, hitVec, EnumHand.MAIN_HAND);
        if (res == EnumActionResult.SUCCESS) {
            player.func_184609_a(EnumHand.MAIN_HAND);
            recordProgress("播种农作物");
            return true;
        }
        return false;
    }

    private boolean dc(WorldClient world, EntityPlayerSP player, BlockPos waterPos) {
        EnumFacing[] order = new EnumFacing[]{
            EnumFacing.DOWN, EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.WEST, EnumFacing.EAST, EnumFacing.UP
        };
        Vec3d eyes = player.func_174824_e(1.0F);
        for (EnumFacing dir : order) {
            BlockPos neighbor = waterPos.func_177972_a(dir);
            EnumFacing hitSide = dir.func_176734_d();
            IBlockState nState = world.func_180495_p(neighbor);
            Block nBlock = nState.func_177230_c();
            if (world.func_175623_d(neighbor) || nBlock instanceof BlockLiquid || nBlock instanceof BlockFluidBase) {
                continue;
            }
            double hx = neighbor.func_177958_n() + 0.5D + hitSide.func_82601_c() * 0.49D;
            double hy = neighbor.func_177956_o() + 0.5D + hitSide.func_96559_d() * 0.49D;
            double hz = neighbor.func_177952_p() + 0.5D + hitSide.func_82599_e() * 0.49D;
            double dx = hx - eyes.field_72450_a;
            double dy = hy - eyes.field_72448_b;
            double dz = hz - eyes.field_72449_c;
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (dist > 4.8D || dist < 0.1D) {
                continue;
            }
            float yaw = (float) (MathHelper.func_181159_b(dz, dx) * (180D / Math.PI)) - 90.0F;
            float pitch = (float) (-(MathHelper.func_181159_b(dy, Math.sqrt(dx * dx + dz * dz)) * (180D / Math.PI)));

            float f2 = MathHelper.func_76134_b(-yaw * 0.017453292F - (float) Math.PI);
            float f3 = MathHelper.func_76126_a(-yaw * 0.017453292F - (float) Math.PI);
            float f4 = -MathHelper.func_76134_b(-pitch * 0.017453292F);
            float f5 = MathHelper.func_76126_a(-pitch * 0.017453292F);
            Vec3d lookEnd = eyes.func_72441_c((double) (f3 * f4) * 5.0D, (double) f5 * 5.0D, (double) (f2 * f4) * 5.0D);
            RayTraceResult rtr = world.func_147447_a(eyes, lookEnd, false, true, false);
            if (rtr == null || rtr.field_72313_a != RayTraceResult.Type.BLOCK) {
                continue;
            }
            if (!rtr.func_178782_a().equals(neighbor) || rtr.field_178784_b != hitSide) {
                continue;
            }

            if (!dl(player.field_71071_by, new ItemStack(Items.field_151131_as))) {
                return false;
            }
            dj();

            float oldYaw = player.field_70177_z;
            float oldPitch = player.field_70125_A;
            player.field_70177_z = yaw;
            player.field_70125_A = pitch;
            player.field_71174_a.func_147297_a(new CPacketPlayer.Rotation(yaw, pitch, player.field_70122_E));
            EnumActionResult res = this.minecraft.field_71442_b.func_187101_a(player, world, EnumHand.MAIN_HAND);
            player.field_70177_z = oldYaw;
            player.field_70125_A = oldPitch;
            if (res == EnumActionResult.SUCCESS) {
                player.func_184609_a(EnumHand.MAIN_HAND);
                recordProgress("放置水源");
                return true;
            }
        }
        return false;
    }

    private boolean dd() {
        // When Supply Zone auto-restock is configured and active, do NOT conjure items out of thin air even in Creative mode,
        // so that Supply Zone chest restocking works identically in both Survival and Creative testing!
        if (hasSupplyPos && autoRestock) {
            return false;
        }
        return this.minecraft.field_71442_b.func_78758_h();
    }

    private boolean df(InventoryPlayer inventory) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = inventory.func_70301_a(i);
            if (!stack.func_190926_b() && stack.func_77973_b() instanceof ItemHoe) {
                inventory.field_70461_c = i;
                return true;
            }
        }
        if (ConfigurationHandler.swapSlotsQueue.size() > 0) {
            for (int i = 9; i < 36; i++) {
                ItemStack stack = inventory.func_70301_a(i);
                if (!stack.func_190926_b() && stack.func_77973_b() instanceof ItemHoe) {
                    int hotbarSlot = dp();
                    if (swapSlots(i, hotbarSlot)) {
                        inventory.field_70461_c = hotbarSlot;
                        return true;
                    }
                }
            }
        }
        if (dd()) {
            return dl(inventory, new ItemStack(Items.field_151012_L));
        }
        return false;
    }

    public boolean isSolid(World world, BlockPos pos, EnumFacing side) {
        IBlockState state = world.func_180495_p(pos);
        Block block = state.func_177230_c();
        if (world.func_175623_d(pos) || block instanceof BlockLiquid || block instanceof BlockFluidBase || block instanceof BlockCrops) {
            return false;
        }
        if (block == Blocks.field_150458_ak || block == Blocks.field_150426_aN || block == Blocks.field_180397_cI) {
            return true;
        }
        return !block.func_176200_f(world, pos) && !state.func_185904_a().func_76222_j();
    }

    public boolean hasSolidNeighbor(World world, BlockPos pos) {
        for (EnumFacing side : EnumFacing.field_82609_l) {
            if (isSolid(world, pos.func_177972_a(side), side.func_176734_d())) {
                return true;
            }
        }
        return false;
    }

    private List<EnumFacing> dg(World world, BlockPos pos) {
        List<EnumFacing> list = new ArrayList<>();
        for (EnumFacing side : EnumFacing.field_82609_l) {
            if (isSolid(world, pos.func_177972_a(side), side.func_176734_d())) {
                list.add(side);
            }
        }
        return list;
    }

    private boolean dh(WorldClient world, EntityPlayerSP player, BlockPos pos, IBlockState state, ItemStack itemStack) {
        if (itemStack.func_77973_b() instanceof ItemBucket) {
            return false;
        }
        // BUG-06 + Multi-Bot Coop Fix: Strictly prevent placing any solid block inside our own OR any teammate's bounding box!
        if (cq(player, pos) || cr(world, player, pos)
                || ClusterCoordinator.intersectsAnyTeammateOrOtherPlayer(world, player, pos)) {
            return false;
        }

        PlacementData data = PlacementRegistry.INSTANCE.getPlacementData(state, itemStack);
        if (data != null && !data.isValidPlayerFacing(state, player, pos, world)) {
            if (!autoRotateDirectional) {
                return false;
            }
        }

        List<EnumFacing> solidSides = dg(world, pos);
        if (solidSides.isEmpty()) {
            return false;
        }

        EnumFacing direction;
        float offsetX;
        float offsetY;
        float offsetZ;
        int extraClicks;

        if (data != null) {
            List<EnumFacing> validDirections = data.getValidBlockFacings(solidSides, state);
            if (validDirections.isEmpty()) {
                return false;
            }
            direction = validDirections.get(0);
            offsetX = data.getOffsetX(state);
            offsetY = data.getOffsetY(state);
            offsetZ = data.getOffsetZ(state);
            extraClicks = data.getExtraClicks(state);
        } else {
            direction = solidSides.get(0);
            offsetX = 0.5f;
            offsetY = 0.5f;
            offsetZ = 0.5f;
            extraClicks = 0;
        }

        if (!dl(player.field_71071_by, itemStack)) {
            return false;
        }

        if (silentRotation || autoRotateDirectional) {
            BlockPos neighbor = pos.func_177972_a(direction);
            EnumFacing side = direction.func_176734_d();
            di(player, neighbor.func_177958_n() + offsetX, neighbor.func_177956_o() + offsetY, neighbor.func_177952_p() + offsetZ, side, state);
        }

        float jitterX = (c.nextFloat() - 0.5f) * 0.04f;
        float jitterZ = (c.nextFloat() - 0.5f) * 0.04f;
        return dh(world, player, pos, direction, MathHelper.func_76131_a(offsetX + jitterX, 0.05f, 0.95f), offsetY, MathHelper.func_76131_a(offsetZ + jitterZ, 0.05f, 0.95f), extraClicks);
    }

    private void di(EntityPlayerSP player, double targetX, double targetY, double targetZ, EnumFacing clickSide, IBlockState schematicState) {
        try {
            double eyeX = player.field_70165_t;
            double eyeY = player.field_70163_u + player.func_70047_e();
            double eyeZ = player.field_70161_v;
            double dx = targetX - eyeX;
            double dy = targetY - eyeY;
            double dz = targetZ - eyeZ;
            double distHoriz = Math.sqrt(dx * dx + dz * dz);

            float yaw = (float) (MathHelper.func_181159_b(dz, dx) * (180D / Math.PI)) - 90.0F;
            float pitch = (float) (-(MathHelper.func_181159_b(dy, distHoriz) * (180D / Math.PI)));

            if (autoRotateDirectional && schematicState != null) {
                EnumFacing desiredFacing = getDesiredBlockFacing(schematicState);
                if (desiredFacing != null) {
                    Block block = schematicState.func_177230_c();
                    boolean opposite = !(block instanceof BlockStairs);
                    if (block instanceof BlockObserver) {
                        opposite = false;
                    }
                    EnumFacing lookDir = opposite ? desiredFacing.func_176734_d() : desiredFacing;
                    if (lookDir.func_176740_k().func_176722_c()) {
                        yaw = lookDir.func_185119_l();
                    } else if (lookDir == EnumFacing.UP) {
                        pitch = -90.0F;
                    } else if (lookDir == EnumFacing.DOWN) {
                        pitch = 90.0F;
                    }
                }
            }

            yaw += (c.nextFloat() - 0.5F) * 0.6F;
            pitch = MathHelper.func_76131_a(pitch + (c.nextFloat() - 0.5F) * 0.4F, -90.0F, 90.0F);
            player.field_71174_a.func_147297_a(new CPacketPlayer.Rotation(yaw, pitch, player.field_70122_E));
        } catch (Throwable ignored) {}
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private EnumFacing getDesiredBlockFacing(IBlockState state) {
        try {
            for (IProperty prop : state.func_177228_b().keySet()) {
                if (prop == BlockHorizontal.field_185512_D || prop == BlockDirectional.field_176387_N || "facing".equals(prop.func_177701_a())) {
                    Comparable val = state.func_177229_b(prop);
                    if (val instanceof EnumFacing) {
                        return (EnumFacing) val;
                    }
                }
                if (prop == BlockLog.field_176299_a || prop == BlockQuartz.field_176335_a) {
                    return null;
                }
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private boolean dh(WorldClient world, EntityPlayerSP player, BlockPos pos, EnumFacing direction, float offsetX, float offsetY, float offsetZ, int extraClicks) {
        EnumHand hand = EnumHand.MAIN_HAND;
        ItemStack itemStack = player.func_184586_b(hand);
        boolean success = false;

        if (!this.minecraft.field_71442_b.func_78758_h() && !itemStack.func_190926_b() && itemStack.func_190916_E() <= extraClicks) {
            return false;
        }

        BlockPos offset = pos.func_177972_a(direction);
        EnumFacing side = direction.func_176734_d();
        Vec3d hitVec = new Vec3d(offset.func_177958_n() + offsetX, offset.func_177956_o() + offsetY, offset.func_177952_p() + offsetZ);

        success = dh(world, player, itemStack, offset, side, hitVec, hand);
        for (int i = 0; success && i < extraClicks; i++) {
            success = dh(world, player, itemStack, pos, side, hitVec, hand);
        }

        if (itemStack.func_190916_E() == 0 && success) {
            player.field_71071_by.field_70462_a.set(player.field_71071_by.field_70461_c, ItemStack.field_190927_a);
        }

        return success;
    }

    private boolean dh(WorldClient world, EntityPlayerSP player, ItemStack itemStack, BlockPos pos, EnumFacing side, Vec3d hitVec, EnumHand hand) {
        // Strictly require the clicked neighbor 'pos' to be a real existing solid block! Never click air cells directly!
        if (!isSolid(world, pos, side)) {
            return false;
        }
        EnumActionResult result = this.minecraft.field_71442_b.func_187099_a(player, world, pos, side, hitVec, hand);
        if (result != EnumActionResult.SUCCESS) {
            return false;
        }
        player.func_184609_a(hand);
        recordProgress("放置方块");
        return true;
    }

    private void dj() {
        this.minecraft.field_71442_b.func_78765_e();
    }

    private void dk(EntityPlayerSP player, boolean isSneaking) {
        if (player == null || player.field_71174_a == null) {
            this.isSneaking = false;
            return;
        }
        if (this.isSneaking != isSneaking) {
            player.func_70095_a(isSneaking);
            player.field_71174_a.func_147297_a(new CPacketEntityAction(player, isSneaking ? CPacketEntityAction.Action.START_SNEAKING : CPacketEntityAction.Action.STOP_SNEAKING));
            this.isSneaking = isSneaking;
        }
    }

    private boolean dl(InventoryPlayer inventory, ItemStack itemStack) {
        return dl(inventory, itemStack, true);
    }

    private boolean dl(InventoryPlayer inventory, ItemStack itemStack, boolean swapSlots) {
        int slot = dm(inventory, itemStack);
        if (dd() && (slot < 0 || slot >= 9) && ConfigurationHandler.swapSlotsQueue.size() > 0) {
            inventory.field_70461_c = dp();
            inventory.func_70299_a(inventory.field_70461_c, itemStack.func_77946_l());
            this.minecraft.field_71442_b.func_78761_a(inventory.func_70301_a(inventory.field_70461_c), 36 + inventory.field_70461_c);
            return true;
        }
        if (slot >= 0 && slot < 9) {
            inventory.field_70461_c = slot;
            return true;
        }
        if (swapSlots && slot >= 9 && slot < 36 && swapSlots(inventory, slot)) {
            return dl(inventory, itemStack, false);
        }
        return false;
    }

    private int dm(InventoryPlayer inventory, ItemStack itemStack) {
        for (int i = 0; i < inventory.field_70462_a.size(); i++) {
            if (inventory.field_70462_a.get(i).func_77969_a(itemStack)) {
                return i;
            }
        }
        return -1;
    }

    private boolean swapSlots(InventoryPlayer inventory, int from) {
        if (ConfigurationHandler.swapSlotsQueue.size() > 0) {
            int slot = dp();
            swapSlots(from, slot);
            return true;
        }
        return false;
    }

    private int dp() {
        int slot = ConfigurationHandler.swapSlotsQueue.poll() % 9;
        ConfigurationHandler.swapSlotsQueue.offer(slot);
        return slot;
    }

    private boolean swapSlots(int from, int to) {
        return this.minecraft.field_71442_b.func_187098_a(this.minecraft.field_71439_g.field_71069_bz.field_75152_c, from, to, ClickType.SWAP, this.minecraft.field_71439_g) == ItemStack.field_190927_a;
    }
}
