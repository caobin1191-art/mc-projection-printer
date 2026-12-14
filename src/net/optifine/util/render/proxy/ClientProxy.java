package net.optifine.util.render.proxy;

import java.io.File;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Property;
import net.minecraftforge.fml.client.config.GuiConfigEntries;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.optifine.util.core.reference.Paths;
import net.optifine.util.core.util.math.MBlockPos;
import net.optifine.util.core.util.vector.Vector3d;
import net.optifine.util.render.api.ISchematic;
import net.optifine.util.render.client.printer.SchematicPrinter;
import net.optifine.util.render.client.renderer.RenderSchematic;
import net.optifine.util.render.client.world.SchematicWorld;
import net.optifine.util.render.handler.ConfigurationHandler;
import net.optifine.util.render.handler.client.GuiHandler;
import net.optifine.util.render.handler.client.InputHandler;
import net.optifine.util.render.handler.client.RenderTickHandler;
import net.optifine.util.render.handler.client.TickHandler;
import net.optifine.util.render.handler.client.WorldHandler;
import net.optifine.util.render.world.schematic.SchematicFormat;

public class ClientProxy extends CommonProxy {
    public static boolean isRenderingGuide = false;
    public static boolean isPendingReset = false;
    public static final Vector3d playerPosition = new Vector3d();
    public static EnumFacing orientation = null;
    public static int rotationRender = 0;
    public static SchematicWorld schematic = null;
    public static final MBlockPos pointA = new MBlockPos();
    public static final MBlockPos pointB = new MBlockPos();
    public static final MBlockPos pointMin = new MBlockPos();
    public static final MBlockPos pointMax = new MBlockPos();
    public static EnumFacing axisFlip = EnumFacing.UP;
    public static EnumFacing axisRotation = EnumFacing.UP;
    public static RayTraceResult objectMouseOver = null;
    private static final Minecraft MINECRAFT = Minecraft.func_71410_x();

    public static void setPlayerData(EntityPlayer player, float partialTicks) {
        playerPosition.x = player.field_70142_S + (player.field_70165_t - player.field_70142_S) * partialTicks;
        playerPosition.y = player.field_70137_T + (player.field_70163_u - player.field_70137_T) * partialTicks;
        playerPosition.z = player.field_70136_U + (player.field_70161_v - player.field_70136_U) * partialTicks;
        orientation = a(player);
        rotationRender = MathHelper.func_76141_d(player.field_70177_z / 90.0f) & 3;
    }

    private static EnumFacing a(EntityPlayer player) {
        if (player.field_70125_A > 45.0f) {
            return EnumFacing.DOWN;
        } else if (player.field_70125_A < -45.0f) {
            return EnumFacing.UP;
        } else {
            switch (MathHelper.func_76128_c(player.field_70177_z / 90.0 + 0.5) & 3) {
                case 0: return EnumFacing.SOUTH;
                case 1: return EnumFacing.WEST;
                case 2: return EnumFacing.NORTH;
                case 3: return EnumFacing.EAST;
                default: return null;
            }
        }
    }

    public static void updatePoints() {
        pointMin.field_177962_a = Math.min(pointA.field_177962_a, pointB.field_177962_a);
        pointMin.field_177960_b = Math.min(pointA.field_177960_b, pointB.field_177960_b);
        pointMin.field_177961_c = Math.min(pointA.field_177961_c, pointB.field_177961_c);
        pointMax.field_177962_a = Math.max(pointA.field_177962_a, pointB.field_177962_a);
        pointMax.field_177960_b = Math.max(pointA.field_177960_b, pointB.field_177960_b);
        pointMax.field_177961_c = Math.max(pointA.field_177961_c, pointB.field_177961_c);
    }

    public static void movePointToPlayer(MBlockPos point) {
        point.field_177962_a = (int) Math.floor(playerPosition.x);
        point.field_177960_b = (int) Math.floor(playerPosition.y);
        point.field_177961_c = (int) Math.floor(playerPosition.z);
        switch (rotationRender) {
            case 0: point.field_177962_a -= 1; point.field_177961_c += 1; break;
            case 1: point.field_177962_a -= 1; point.field_177961_c -= 1; break;
            case 2: point.field_177962_a += 1; point.field_177961_c -= 1; break;
            case 3: point.field_177962_a += 1; point.field_177961_c += 1; break;
        }
    }

    public static void moveSchematicToPlayer(SchematicWorld schematic) {
        if (schematic != null) {
            MBlockPos position = schematic.position;
            position.field_177962_a = (int) Math.floor(playerPosition.x);
            position.field_177960_b = (int) Math.floor(playerPosition.y);
            position.field_177961_c = (int) Math.floor(playerPosition.z);
            switch (rotationRender) {
                case 0:
                    position.field_177962_a -= schematic.getWidth();
                    position.field_177961_c += 1;
                    break;
                case 1:
                    position.field_177962_a -= schematic.getWidth();
                    position.field_177961_c -= schematic.getLength();
                    break;
                case 2:
                    position.field_177962_a += 1;
                    position.field_177961_c -= schematic.getLength();
                    break;
                case 3:
                    position.field_177962_a += 1;
                    position.field_177961_c += 1;
                    break;
            }
        }
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        super.preInit(event);
        Property[] sliders = new Property[] {
            ConfigurationHandler.propAlpha,
            ConfigurationHandler.propBlockDelta,
            ConfigurationHandler.propRenderDistance,
            ConfigurationHandler.propPlaceDelay,
            ConfigurationHandler.propTimeout,
            ConfigurationHandler.propPlaceDistance
        };
        for (Property prop : sliders) {
            if (prop != null) {
                prop.setConfigEntryClass(GuiConfigEntries.NumberSliderEntry.class);
            }
        }
        // Deliberately NO ClientRegistry.registerKeyBinding -> Zero options.txt or GameSettings.keyBindings pollution!
    }

    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);
        MinecraftForge.EVENT_BUS.register(InputHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(TickHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(RenderTickHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(ConfigurationHandler.INSTANCE);
        MinecraftForge.EVENT_BUS.register(RenderSchematic.INSTANCE);
        MinecraftForge.EVENT_BUS.register(GuiHandler.INSTANCE);
        // Deliberately NO OverlayHandler (F3 debug screen clean) and NO ClientCommandHandler
        MinecraftForge.EVENT_BUS.register(new WorldHandler());
    }

    @Override
    public void postInit(FMLPostInitializationEvent event) {
        super.postInit(event);
        resetSettings();
    }

    @Override
    public File getDataDirectory() {
        File dir = Paths.home();
        if (!dir.exists()) dir.mkdirs();
        try {
            return dir.getCanonicalFile();
        } catch (IOException e) {
            return dir;
        }
    }

    @Override
    public void resetSettings() {
        super.resetSettings();
        SchematicPrinter.INSTANCE.setEnabled(true);
        unloadSchematic();
        isRenderingGuide = false;
        playerPosition.set(0.0, 0.0, 0.0);
        orientation = null;
        rotationRender = 0;
        pointA.set(0, 0, 0);
        pointB.set(0, 0, 0);
        updatePoints();
    }

    @Override
    public void unloadSchematic() {
        schematic = null;
        RenderSchematic.INSTANCE.setWorldAndLoadRenderers(null);
        SchematicPrinter.INSTANCE.setSchematic(null);
    }

    @Override
    public boolean loadSchematic(EntityPlayer player, File directory, String filename) {
        ISchematic ischematic = SchematicFormat.readFromFile(directory, filename);
        if (ischematic == null) {
            return false;
        }
        SchematicWorld world = new SchematicWorld(ischematic);
        schematic = world;
        RenderSchematic.INSTANCE.setWorldAndLoadRenderers(world);
        SchematicPrinter.INSTANCE.setSchematic(world);
        world.isRendering = !SchematicPrinter.webOnlyProjection;
        return true;
    }

    @Override
    public boolean isPlayerQuotaExceeded(EntityPlayer player) {
        return false;
    }

    @Override
    public File getPlayerSchematicDirectory(EntityPlayer player, boolean expandName) {
        if (!ConfigurationHandler.schematicDirectory.exists()) {
            ConfigurationHandler.schematicDirectory.mkdirs();
        }
        return ConfigurationHandler.schematicDirectory;
    }
}
