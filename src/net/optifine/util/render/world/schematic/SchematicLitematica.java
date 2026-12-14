package net.optifine.util.render.world.schematic;

import java.lang.reflect.Field;
import java.util.Set;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagLongArray;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.optifine.util.core.util.math.MBlockPos;
import net.optifine.util.render.api.ISchematic;
import net.optifine.util.render.nbt.NBTHelper;
import net.optifine.util.render.world.storage.Schematic;

public class SchematicLitematica extends SchematicFormat {
    private static Field a;

    static {
        try {
            for (Field f : NBTTagLongArray.class.getDeclaredFields()) {
                if (f.getType() == long[].class) {
                    f.setAccessible(true);
                    a = f;
                    break;
                }
            }
        } catch (Throwable ignored) {}
    }

    private static long[] b(NBTTagLongArray tag) {
        if (tag == null || a == null) return new long[0];
        try {
            return (long[]) a.get(tag);
        } catch (Throwable t) {
            return new long[0];
        }
    }

    private static int c(long[] longArray, int bitsPerEntry, long maxEntryValue, int index) {
        int startOffset = index * bitsPerEntry;
        int startArrIndex = startOffset >> 6;
        int endArrIndex = ((index + 1) * bitsPerEntry - 1) >> 6;
        int startBitOffset = startOffset & 63;
        if (startArrIndex >= longArray.length) return 0;

        if (startArrIndex == endArrIndex) {
            return (int) ((longArray[startArrIndex] >>> startBitOffset) & maxEntryValue);
        } else {
            if (endArrIndex >= longArray.length) return 0;
            int endOffset = 64 - startBitOffset;
            return (int) (((longArray[startArrIndex] >>> startBitOffset) | (longArray[endArrIndex] << endOffset)) & maxEntryValue);
        }
    }

    @Override
    public ISchematic readFromNBT(NBTTagCompound tagCompound) {
        if (!tagCompound.func_74764_b("Regions")) {
            return null;
        }
        NBTTagCompound regionsTag = tagCompound.func_74775_l("Regions");
        Set<String> regionNames = regionsTag.func_150296_c();
        if (regionNames.isEmpty()) {
            return null;
        }

        // First pass: compute global bounding box across all sub-regions
        int globalMinX = Integer.MAX_VALUE, globalMinY = Integer.MAX_VALUE, globalMinZ = Integer.MAX_VALUE;
        int globalMaxX = Integer.MIN_VALUE, globalMaxY = Integer.MIN_VALUE, globalMaxZ = Integer.MIN_VALUE;

        for (String regionName : regionNames) {
            NBTBase base = regionsTag.func_74781_a(regionName);
            if (base == null || base.func_74732_a() != 10) continue;
            NBTTagCompound regionTag = regionsTag.func_74775_l(regionName);
            NBTTagCompound posTag = regionTag.func_74775_l("Position");
            NBTTagCompound sizeTag = regionTag.func_74775_l("Size");
            int px = posTag.func_74762_e("x");
            int py = posTag.func_74762_e("y");
            int pz = posTag.func_74762_e("z");
            int sx = sizeTag.func_74762_e("x");
            int sy = sizeTag.func_74762_e("y");
            int sz = sizeTag.func_74762_e("z");

            int rMinX = sx < 0 ? (px + sx + 1) : px;
            int rMinY = sy < 0 ? (py + sy + 1) : py;
            int rMinZ = sz < 0 ? (pz + sz + 1) : pz;
            int rMaxX = rMinX + Math.abs(sx) - 1;
            int rMaxY = rMinY + Math.abs(sy) - 1;
            int rMaxZ = rMinZ + Math.abs(sz) - 1;

            if (rMinX < globalMinX) globalMinX = rMinX;
            if (rMinY < globalMinY) globalMinY = rMinY;
            if (rMinZ < globalMinZ) globalMinZ = rMinZ;
            if (rMaxX > globalMaxX) globalMaxX = rMaxX;
            if (rMaxY > globalMaxY) globalMaxY = rMaxY;
            if (rMaxZ > globalMaxZ) globalMaxZ = rMaxZ;
        }

        if (globalMinX > globalMaxX) return null;

        int totalW = Math.min(2048, globalMaxX - globalMinX + 1);
        int totalH = Math.min(256, globalMaxY - globalMinY + 1);
        int totalL = Math.min(2048, globalMaxZ - globalMinZ + 1);

        String author = "";
        if (tagCompound.func_74764_b("Metadata")) {
            NBTTagCompound meta = tagCompound.func_74775_l("Metadata");
            if (meta.func_74764_b("Author")) {
                author = meta.func_74779_i("Author");
            }
        }
        ItemStack icon = SchematicUtil.getIconFromNBT(tagCompound);
        Schematic schematic = new Schematic(icon, totalW, totalH, totalL, author);
        MBlockPos localPos = new MBlockPos();
        IBlockState airState = Blocks.field_150350_a.func_176223_P();

        // Second pass: unpack each sub-region's BlockStatePalette, BlockStates, and TileEntities
        for (String regionName : regionNames) {
            NBTBase base = regionsTag.func_74781_a(regionName);
            if (base == null || base.func_74732_a() != 10) continue;
            NBTTagCompound regionTag = regionsTag.func_74775_l(regionName);
            NBTTagCompound posTag = regionTag.func_74775_l("Position");
            NBTTagCompound sizeTag = regionTag.func_74775_l("Size");
            int px = posTag.func_74762_e("x");
            int py = posTag.func_74762_e("y");
            int pz = posTag.func_74762_e("z");
            int sx = sizeTag.func_74762_e("x");
            int sy = sizeTag.func_74762_e("y");
            int sz = sizeTag.func_74762_e("z");

            int absX = Math.abs(sx);
            int absY = Math.abs(sy);
            int absZ = Math.abs(sz);
            if (absX <= 0 || absY <= 0 || absZ <= 0) continue;

            int rMinX = sx < 0 ? (px + sx + 1) : px;
            int rMinY = sy < 0 ? (py + sy + 1) : py;
            int rMinZ = sz < 0 ? (pz + sz + 1) : pz;
            int offsetX = rMinX - globalMinX;
            int offsetY = rMinY - globalMinY;
            int offsetZ = rMinZ - globalMinZ;

            NBTTagList paletteList = regionTag.func_150295_c("BlockStatePalette", 10);
            int paletteSize = paletteList.func_74745_c();
            if (paletteSize <= 0) continue;

            IBlockState[] palette = new IBlockState[paletteSize];
            for (int i = 0; i < paletteSize; i++) {
                IBlockState st = NBTUtil.func_190008_d(paletteList.func_150305_b(i));
                palette[i] = (st != null) ? st : airState;
            }

            NBTBase statesBase = regionTag.func_74781_a("BlockStates");
            if (statesBase instanceof NBTTagLongArray) {
                long[] backingLongs = b((NBTTagLongArray) statesBase);
                int bits = Math.max(2, 32 - Integer.numberOfLeadingZeros(paletteSize - 1));
                long maxEntryValue = (1L << bits) - 1L;
                int layerSize = absX * absZ;

                for (int y = 0; y < absY; y++) {
                    int gy = offsetY + y;
                    if (gy < 0 || gy >= totalH) continue;
                    int yBase = y * layerSize;
                    for (int z = 0; z < absZ; z++) {
                        int gz = offsetZ + z;
                        if (gz < 0 || gz >= totalL) continue;
                        int zBase = yBase + z * absX;
                        for (int x = 0; x < absX; x++) {
                            int gx = offsetX + x;
                            if (gx < 0 || gx >= totalW) continue;
                            int idx = zBase + x;
                            int paletteId = c(backingLongs, bits, maxEntryValue, idx);
                            if (paletteId >= 0 && paletteId < paletteSize) {
                                IBlockState state = palette[paletteId];
                                if (state != null && state != airState) {
                                    localPos.set(gx, gy, gz);
                                    schematic.setBlockState(localPos, state);
                                }
                            }
                        }
                    }
                }
            }

            // Read TileEntities in region
            if (regionTag.func_150297_b("TileEntities", 9)) {
                NBTTagList teList = regionTag.func_150295_c("TileEntities", 10);
                for (int i = 0; i < teList.func_74745_c(); i++) {
                    try {
                        NBTTagCompound teTag = teList.func_150305_b(i).func_74737_b();
                        int tx = teTag.func_74762_e("x") + offsetX;
                        int ty = teTag.func_74762_e("y") + offsetY;
                        int tz = teTag.func_74762_e("z") + offsetZ;
                        teTag.func_74768_a("x", tx);
                        teTag.func_74768_a("y", ty);
                        teTag.func_74768_a("z", tz);
                        TileEntity te = NBTHelper.readTileEntityFromCompound(teTag);
                        if (te != null) {
                            schematic.setTileEntity(te.func_174877_v(), te);
                        }
                    } catch (Exception ignored) {}
                }
            }
        }

        return schematic;
    }

    @Override
    public boolean writeToNBT(NBTTagCompound tagCompound, ISchematic schematic) {
        // Fallback to standard Alpha schematic format when saving
        SchematicFormat alpha = FORMATS.get("Alpha");
        return alpha != null && alpha.writeToNBT(tagCompound, schematic);
    }

    @Override
    public String getName() {
        return "Litematica";
    }

    @Override
    public String getExtension() {
        return ".litematic";
    }
}
