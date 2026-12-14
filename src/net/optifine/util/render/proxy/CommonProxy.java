package net.optifine.util.render.proxy;

import java.io.File;
import java.io.IOException;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.optifine.util.core.reference.Paths;
import net.optifine.util.core.util.math.BlockPosHelper;
import net.optifine.util.core.util.math.MBlockPos;
import net.optifine.util.render.api.ISchematic;
import net.optifine.util.render.api.event.PreSchematicSaveEvent;
import net.optifine.util.render.handler.ConfigurationHandler;
import net.optifine.util.render.handler.QueueTickHandler;
import net.optifine.util.render.nbt.NBTConversionException;
import net.optifine.util.render.nbt.NBTHelper;
import net.optifine.util.render.world.chunk.SchematicContainer;
import net.optifine.util.render.world.schematic.SchematicUtil;
import net.optifine.util.render.world.storage.Schematic;

public abstract class CommonProxy {
    public boolean isSaveEnabled = true;
    public boolean isLoadEnabled = true;

    public void preInit(FMLPreInitializationEvent event) {
        File cacheDir = Paths.home();
        if (!cacheDir.exists()) cacheDir.mkdirs();
        ConfigurationHandler.init(Paths.configFile());
    }

    public void init(FMLInitializationEvent event) {
        // Deliberately NO PacketHandler.init() -> Zero custom plugin channel in REGISTER
        MinecraftForge.EVENT_BUS.register(QueueTickHandler.INSTANCE);
    }

    public void postInit(FMLPostInitializationEvent event) {}

    public void serverStarting(FMLServerStartingEvent event) {
        // Deliberately NO server commands registered
    }

    public void createFolders() {
        if (!ConfigurationHandler.schematicDirectory.exists()) {
            ConfigurationHandler.schematicDirectory.mkdirs();
        }
    }

    public abstract File getDataDirectory();

    public File getDirectory(String directory) {
        File dataDirectory = getDataDirectory();
        File subDirectory = new File(dataDirectory, directory);
        if (!subDirectory.exists()) {
            subDirectory.mkdirs();
        }
        try {
            return subDirectory.getCanonicalFile();
        } catch (IOException e) {
            return subDirectory;
        }
    }

    public void resetSettings() {
        this.isSaveEnabled = true;
        this.isLoadEnabled = true;
    }

    public void unloadSchematic() {}

    public void copyChunkToSchematic(ISchematic schematic, World world, int chunkX, int chunkZ, int minX, int maxX, int minY, int maxY, int minZ, int maxZ) {
        MBlockPos localPos = new MBlockPos();
        int localMinX = minX < (chunkX << 4) ? 0 : (minX & 15);
        int localMaxX = maxX > ((chunkX << 4) + 15) ? 15 : (maxX & 15);
        int localMinZ = minZ < (chunkZ << 4) ? 0 : (minZ & 15);
        int localMaxZ = maxZ > ((chunkZ << 4) + 15) ? 15 : (maxZ & 15);

        for (MBlockPos chunkLocalPos : BlockPosHelper.getAllInBox(localMinX, minY, localMinZ, localMaxX, maxY, localMaxZ)) {
            int x = chunkLocalPos.func_177958_n() | (chunkX << 4);
            int y = chunkLocalPos.func_177956_o();
            int z = chunkLocalPos.func_177952_p() | (chunkZ << 4);
            int sx = x - minX;
            int sy = y - minY;
            int sz = z - minZ;
            localPos.set(sx, sy, sz);
            try {
                BlockPos worldPos = new BlockPos(x, y, z);
                IBlockState blockState = world.func_180495_p(worldPos);
                Block block = blockState.func_177230_c();
                boolean success = schematic.setBlockState(localPos, blockState);
                if (success && block.hasTileEntity(blockState)) {
                    TileEntity tileEntity = world.func_175625_s(worldPos);
                    if (tileEntity != null) {
                        try {
                            TileEntity reloadedTileEntity = NBTHelper.reloadTileEntity(tileEntity, minX, minY, minZ);
                            schematic.setTileEntity(localPos, reloadedTileEntity);
                        } catch (NBTConversionException ignored) {}
                    }
                }
            } catch (Exception ignored) {}
        }

        int minX1 = localMinX | (chunkX << 4);
        int minZ1 = localMinZ | (chunkZ << 4);
        int maxX1 = localMaxX | (chunkX << 4);
        int maxZ1 = localMaxZ | (chunkZ << 4);
        AxisAlignedBB bb = new AxisAlignedBB(minX1, minY, minZ1, maxX1 + 1, maxY + 1, maxZ1 + 1);
        List<Entity> entities = world.func_72872_a(Entity.class, bb);
        for (Entity entity : entities) {
            try {
                Entity reloadedEntity = NBTHelper.reloadEntity(entity, minX, minY, minZ);
                schematic.addEntity(reloadedEntity);
            } catch (NBTConversionException ignored) {}
        }
    }

    public boolean saveSchematic(EntityPlayer player, File directory, String filename, World world, String format, BlockPos from, BlockPos to) {
        try {
            String iconName = "";
            try {
                String[] parts = filename.split(";");
                if (parts.length == 2) {
                    iconName = parts[0];
                    filename = parts[1];
                }
            } catch (Exception ignored) {}

            int minX = Math.min(from.func_177958_n(), to.func_177958_n());
            int maxX = Math.max(from.func_177958_n(), to.func_177958_n());
            int minY = Math.min(from.func_177956_o(), to.func_177956_o());
            int maxY = Math.max(from.func_177956_o(), to.func_177956_o());
            int minZ = Math.min(from.func_177952_p(), to.func_177952_p());
            int maxZ = Math.max(from.func_177952_p(), to.func_177952_p());
            short width = (short) (Math.abs(maxX - minX) + 1);
            short height = (short) (Math.abs(maxY - minY) + 1);
            short length = (short) (Math.abs(maxZ - minZ) + 1);

            ISchematic schematic = new Schematic(SchematicUtil.getIconFromName(iconName), width, height, length, player.func_70005_c_());
            
            

            SchematicContainer container = new SchematicContainer(schematic, player, world, new File(directory, filename), format, minX, maxX, minY, maxY, minZ, maxZ);
            QueueTickHandler.INSTANCE.queueSchematic(container);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public abstract boolean loadSchematic(EntityPlayer player, File directory, String filename);
    public abstract boolean isPlayerQuotaExceeded(EntityPlayer player);
    public abstract File getPlayerSchematicDirectory(EntityPlayer player, boolean expandName);
}
