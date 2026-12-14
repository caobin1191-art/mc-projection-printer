package net.optifine.util.render.handler;

import java.io.File;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.optifine.util.core.reference.Paths;
import net.optifine.util.render.OptiFineRenderExt;

public class ConfigurationHandler {
    public static final ConfigurationHandler INSTANCE = new ConfigurationHandler();
    public static final String VERSION = "1";
    public static Configuration configuration;

    public static final boolean DUMP_BLOCK_LIST_DEFAULT = false;
    public static final boolean SHOW_DEBUG_INFO_DEFAULT = false;
    public static final boolean ENABLE_ALPHA_DEFAULT = false;
    public static final double ALPHA_DEFAULT = 1.0;
    public static final boolean HIGHLIGHT_DEFAULT = true;
    public static final boolean HIGHLIGHT_AIR_DEFAULT = true;
    public static final double BLOCK_DELTA_DEFAULT = 0.005;
    public static final int RENDER_DISTANCE_DEFAULT = 8;
    public static final int PLACE_DELAY_DEFAULT = 2;
    public static final int TIMEOUT_DEFAULT = 10;
    public static final int PLACE_DISTANCE_DEFAULT = 4;
    public static final boolean PLACE_INSTANTLY_DEFAULT = false;
    public static final boolean DESTROY_BLOCKS_DEFAULT = false;
    public static final boolean DESTROY_INSTANTLY_DEFAULT = false;
    public static final boolean PLACE_ADJACENT_DEFAULT = true;
    public static final boolean[] SWAP_SLOTS_DEFAULT = new boolean[] { false, false, false, false, false, true, true, true, true };
    public static final String SCHEMATIC_DIRECTORY_STR = Paths.blueprints().getPath();
    public static final File SCHEMATIC_DIRECTORY_DEFAULT = Paths.blueprints();
    public static final String[] EXTRA_AIR_BLOCKS_DEFAULT = new String[0];
    public static final String SORT_TYPE_DEFAULT = "";
    public static final boolean PRINTER_ENABLED_DEFAULT = true;
    public static final boolean SAVE_ENABLED_DEFAULT = true;
    public static final boolean LOAD_ENABLED_DEFAULT = true;
    public static final int PLAYER_QUOTA_KILOBYTES_DEFAULT = 8192;

    public static boolean dumpBlockList = DUMP_BLOCK_LIST_DEFAULT;
    public static boolean showDebugInfo = SHOW_DEBUG_INFO_DEFAULT;
    public static boolean enableAlpha = ENABLE_ALPHA_DEFAULT;
    public static float alpha = (float) ALPHA_DEFAULT;
    public static boolean highlight = HIGHLIGHT_DEFAULT;
    public static boolean highlightAir = HIGHLIGHT_AIR_DEFAULT;
    public static double blockDelta = BLOCK_DELTA_DEFAULT;
    public static int renderDistance = RENDER_DISTANCE_DEFAULT;
    public static int placeDelay = PLACE_DELAY_DEFAULT;
    public static int timeout = TIMEOUT_DEFAULT;
    public static int placeDistance = PLACE_DISTANCE_DEFAULT;
    public static boolean placeInstantly = PLACE_INSTANTLY_DEFAULT;
    public static boolean destroyBlocks = DESTROY_BLOCKS_DEFAULT;
    public static boolean destroyInstantly = DESTROY_INSTANTLY_DEFAULT;
    public static boolean placeAdjacent = PLACE_ADJACENT_DEFAULT;
    public static boolean[] swapSlots = Arrays.copyOf(SWAP_SLOTS_DEFAULT, SWAP_SLOTS_DEFAULT.length);
    public static final Queue<Integer> swapSlotsQueue = new ArrayDeque<>();
    public static File schematicDirectory = SCHEMATIC_DIRECTORY_DEFAULT;
    public static String[] extraAirBlocks = Arrays.copyOf(EXTRA_AIR_BLOCKS_DEFAULT, EXTRA_AIR_BLOCKS_DEFAULT.length);
    public static String sortType = SORT_TYPE_DEFAULT;
    public static boolean printerEnabled = PRINTER_ENABLED_DEFAULT;
    public static boolean saveEnabled = SAVE_ENABLED_DEFAULT;
    public static boolean loadEnabled = LOAD_ENABLED_DEFAULT;
    public static int playerQuotaKilobytes = PLAYER_QUOTA_KILOBYTES_DEFAULT;

    public static Property propDumpBlockList = null;
    public static Property propShowDebugInfo = null;
    public static Property propEnableAlpha = null;
    public static Property propAlpha = null;
    public static Property propHighlight = null;
    public static Property propHighlightAir = null;
    public static Property propBlockDelta = null;
    public static Property propRenderDistance = null;
    public static Property propPlaceDelay = null;
    public static Property propTimeout = null;
    public static Property propPlaceDistance = null;
    public static Property propPlaceInstantly = null;
    public static Property propDestroyBlocks = null;
    public static Property propDestroyInstantly = null;
    public static Property propPlaceAdjacent = null;
    public static Property[] propSwapSlots = new Property[SWAP_SLOTS_DEFAULT.length];
    public static Property propSchematicDirectory = null;
    public static Property propExtraAirBlocks = null;
    public static Property propSortType = null;
    public static Property propPrinterEnabled = null;
    public static Property propSaveEnabled = null;
    public static Property propLoadEnabled = null;
    public static Property propPlayerQuotaKilobytes = null;

    private static final Set<Block> a = new HashSet<>();

    private ConfigurationHandler() {}

    public static void init(File configFile) {
        if (configuration == null) {
            File externalCfg = Paths.configFile();
            externalCfg.getParentFile().mkdirs();
            configuration = new Configuration(externalCfg, VERSION);
            loadConfiguration();
        }
    }

    public static void loadConfiguration() {
        propDumpBlockList = configuration.get("debug", "dumpBlockList", DUMP_BLOCK_LIST_DEFAULT, "Dump block states");
        dumpBlockList = false;
        propShowDebugInfo = configuration.get("debug", "showDebugInfo", SHOW_DEBUG_INFO_DEFAULT, "Show debug info");
        showDebugInfo = false;

        propEnableAlpha = configuration.get("render", "alphaEnabled", ENABLE_ALPHA_DEFAULT, "Enable transparent textures.");
        propEnableAlpha.setLanguageKey("optifine.render.config.alphaEnabled");
        enableAlpha = propEnableAlpha.getBoolean(ENABLE_ALPHA_DEFAULT);

        propAlpha = configuration.get("render", "alpha", ALPHA_DEFAULT, "Alpha value", 0.0, 1.0);
        propAlpha.setLanguageKey("optifine.render.config.alpha");
        alpha = (float) propAlpha.getDouble(ALPHA_DEFAULT);

        propHighlight = configuration.get("render", "highlight", HIGHLIGHT_DEFAULT, "Highlight blocks");
        propHighlight.setLanguageKey("optifine.render.config.highlight");
        highlight = propHighlight.getBoolean(HIGHLIGHT_DEFAULT);

        propHighlightAir = configuration.get("render", "highlightAir", HIGHLIGHT_AIR_DEFAULT, "Highlight air");
        propHighlightAir.setLanguageKey("optifine.render.config.highlightAir");
        highlightAir = propHighlightAir.getBoolean(HIGHLIGHT_AIR_DEFAULT);

        propBlockDelta = configuration.get("render", "blockDelta", BLOCK_DELTA_DEFAULT, "Block delta", 0.0, 0.2);
        propBlockDelta.setLanguageKey("optifine.render.config.blockDelta");
        blockDelta = propBlockDelta.getDouble(BLOCK_DELTA_DEFAULT);

        propRenderDistance = configuration.get("render", "renderDistance", RENDER_DISTANCE_DEFAULT, "Render distance", 2, 16);
        propRenderDistance.setLanguageKey("optifine.render.config.renderDistance");
        renderDistance = propRenderDistance.getInt(RENDER_DISTANCE_DEFAULT);

        propPlaceDelay = configuration.get("printer", "placeDelay", PLACE_DELAY_DEFAULT, "Placement delay (ticks)", 0, 20);
        propPlaceDelay.setLanguageKey("optifine.render.config.placeDelay");
        placeDelay = propPlaceDelay.getInt(PLACE_DELAY_DEFAULT);

        propTimeout = configuration.get("printer", "timeout", TIMEOUT_DEFAULT, "Timeout", 0, 100);
        propTimeout.setLanguageKey("optifine.render.config.timeout");
        timeout = propTimeout.getInt(TIMEOUT_DEFAULT);

        propPlaceDistance = configuration.get("printer", "placeDistance", PLACE_DISTANCE_DEFAULT, "Placement distance", 1, 5);
        propPlaceDistance.setLanguageKey("optifine.render.config.placeDistance");
        placeDistance = propPlaceDistance.getInt(PLACE_DISTANCE_DEFAULT);

        propPlaceInstantly = configuration.get("printer", "placeInstantly", PLACE_INSTANTLY_DEFAULT, "Place instantly");
        propPlaceInstantly.setLanguageKey("optifine.render.config.placeInstantly");
        placeInstantly = propPlaceInstantly.getBoolean(PLACE_INSTANTLY_DEFAULT);

        propDestroyBlocks = configuration.get("printer", "destroyBlocks", DESTROY_BLOCKS_DEFAULT, "Destroy blocks");
        propDestroyBlocks.setLanguageKey("optifine.render.config.destroyBlocks");
        destroyBlocks = propDestroyBlocks.getBoolean(DESTROY_BLOCKS_DEFAULT);

        propDestroyInstantly = configuration.get("printer", "destroyInstantly", DESTROY_INSTANTLY_DEFAULT, "Destroy instantly");
        propDestroyInstantly.setLanguageKey("optifine.render.config.destroyInstantly");
        destroyInstantly = propDestroyInstantly.getBoolean(DESTROY_INSTANTLY_DEFAULT);

        propPlaceAdjacent = configuration.get("printer", "placeAdjacent", PLACE_ADJACENT_DEFAULT, "Place adjacent");
        propPlaceAdjacent.setLanguageKey("optifine.render.config.placeAdjacent");
        placeAdjacent = propPlaceAdjacent.getBoolean(PLACE_ADJACENT_DEFAULT);

        swapSlotsQueue.clear();
        for (int i = 0; i < SWAP_SLOTS_DEFAULT.length; i++) {
            propSwapSlots[i] = configuration.get("printer.swapslots", "swapSlot" + i, SWAP_SLOTS_DEFAULT[i], "Allow hotbar slot");
            propSwapSlots[i].setLanguageKey("optifine.render.config.swapSlot" + i);
            swapSlots[i] = propSwapSlots[i].getBoolean(SWAP_SLOTS_DEFAULT[i]);
            if (swapSlots[i]) {
                swapSlotsQueue.offer(i);
            }
        }

        propSchematicDirectory = configuration.get("general", "schematicDirectory", SCHEMATIC_DIRECTORY_STR, "Blueprint directory");
        propSchematicDirectory.setLanguageKey("optifine.render.config.schematicDirectory");
        String dirStr = propSchematicDirectory.getString();
        if (dirStr == null || dirStr.isEmpty() || dirStr.contains(".minecraft") || dirStr.startsWith(".")) {
            dirStr = SCHEMATIC_DIRECTORY_STR;
            propSchematicDirectory.set(dirStr);
        }
        schematicDirectory = new File(dirStr);
        if (!schematicDirectory.exists()) {
            schematicDirectory.mkdirs();
        }
        try {
            schematicDirectory = schematicDirectory.getCanonicalFile();
        } catch (IOException ignored) {}

        propExtraAirBlocks = configuration.get("general", "extraAirBlocks", EXTRA_AIR_BLOCKS_DEFAULT, "Extra air blocks");
        extraAirBlocks = propExtraAirBlocks.getStringList();

        propSortType = configuration.get("general", "sortType", SORT_TYPE_DEFAULT, "Sort type");
        propSortType.setShowInGui(false);
        sortType = propSortType.getString();

        propPrinterEnabled = configuration.get("server", "printerEnabled", PRINTER_ENABLED_DEFAULT, "Allow printer");
        printerEnabled = propPrinterEnabled.getBoolean(PRINTER_ENABLED_DEFAULT);
        propSaveEnabled = configuration.get("server", "saveEnabled", SAVE_ENABLED_DEFAULT, "Allow saving");
        saveEnabled = propSaveEnabled.getBoolean(SAVE_ENABLED_DEFAULT);
        propLoadEnabled = configuration.get("server", "loadEnabled", LOAD_ENABLED_DEFAULT, "Allow loading");
        loadEnabled = propLoadEnabled.getBoolean(LOAD_ENABLED_DEFAULT);
        propPlayerQuotaKilobytes = configuration.get("server", "playerQuotaKilobytes", PLAYER_QUOTA_KILOBYTES_DEFAULT, "Quota");
        playerQuotaKilobytes = propPlayerQuotaKilobytes.getInt(PLAYER_QUOTA_KILOBYTES_DEFAULT);

        if (OptiFineRenderExt.proxy != null) {
            OptiFineRenderExt.proxy.createFolders();
        }
        b();
        if (configuration.hasChanged()) {
            configuration.save();
        }
    }

    private static void b() {
        a.clear();
        for (String name : extraAirBlocks) {
            Block block = Block.field_149771_c.func_82594_a(new ResourceLocation(name));
            if (block != null && block != Blocks.field_150350_a) {
                a.add(block);
            }
        }
    }

    @SubscribeEvent
    public void onConfigurationChangedEvent(ConfigChangedEvent.OnConfigChangedEvent event) {
        if ("optifine_render".equalsIgnoreCase(event.getModID())) {
            loadConfiguration();
        }
    }

    public static boolean isExtraAirBlock(Block block) {
        return a.contains(block);
    }
}
