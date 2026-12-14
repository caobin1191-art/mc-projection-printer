package net.optifine.util.render.world.schematic;

import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.GZIPOutputStream;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.common.MinecraftForge;
import net.optifine.util.render.api.ISchematic;
import net.optifine.util.render.api.event.PostSchematicCaptureEvent;

public abstract class SchematicFormat {
    public static final Map<String, SchematicFormat> FORMATS = new LinkedHashMap<>();
    public static String FORMAT_DEFAULT;

    public abstract ISchematic readFromNBT(NBTTagCompound tagCompound);
    public abstract boolean writeToNBT(NBTTagCompound tagCompound, ISchematic schematic);
    public abstract String getName();
    public abstract String getExtension();

    public static ISchematic readFromFile(File file) {
        try {
            NBTTagCompound tagCompound = SchematicUtil.readTagCompoundFromFile(file);
            SchematicFormat schematicFormat;
            if (tagCompound.func_74764_b("Regions") || file.getName().toLowerCase().endsWith(".litematic")) {
                schematicFormat = FORMATS.get("Litematica");
            } else if (tagCompound.func_74764_b("Materials")) {
                String format = tagCompound.func_74779_i("Materials");
                schematicFormat = FORMATS.get(format);
                if (schematicFormat == null) {
                    throw new UnsupportedFormatException(format);
                }
            } else {
                schematicFormat = FORMATS.get("Structure");
            }
            return schematicFormat.readFromNBT(tagCompound);
        } catch (Exception ex) {
            return null;
        }
    }

    public static ISchematic readFromFile(File directory, String filename) {
        return readFromFile(new File(directory, filename));
    }

    public static boolean writeToFile(File file, String format, ISchematic schematic) {
        try {
            if (format == null) {
                format = FORMAT_DEFAULT;
            }
            if (!FORMATS.containsKey(format)) {
                throw new UnsupportedFormatException(format);
            }
            PostSchematicCaptureEvent event = new PostSchematicCaptureEvent(schematic);
            MinecraftForge.EVENT_BUS.post(event);

            NBTTagCompound tagCompound = new NBTTagCompound();
            FORMATS.get(format).writeToNBT(tagCompound, schematic);

            DataOutputStream dataOutputStream = new DataOutputStream(new GZIPOutputStream(new FileOutputStream(file)));
            try {
                NBTTagCompound.func_150298_a("Schematic", tagCompound, dataOutputStream);
            } finally {
                dataOutputStream.close();
            }
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    public static boolean writeToFile(File directory, String filename, String format, ISchematic schematic) {
        return writeToFile(new File(directory, filename), format, schematic);
    }

    public static void writeToFileAndNotify(File file, String format, ISchematic schematic, EntityPlayer player) {
        boolean success = writeToFile(file, format, schematic);
        String message = success ? "optifine.render.command.save.saveSucceeded" : "optifine.render.command.save.saveFailed";
        player.func_145747_a(new TextComponentTranslation(message, new Object[] { file.getName() }));
    }

    public static String getFormatName(String format) {
        if (!FORMATS.containsKey(format)) {
            return "optifine.render.format.invalid";
        }
        return FORMATS.get(format).getName();
    }

    public static String getExtension(String format) {
        if (format == null || !FORMATS.containsKey(format)) {
            format = FORMAT_DEFAULT;
        }
        return FORMATS.get(format).getExtension();
    }

    static {
        FORMATS.put("Alpha", new SchematicAlpha());
        FORMATS.put("Structure", new SchematicStructure());
        FORMATS.put("Litematica", new SchematicLitematica());
        FORMAT_DEFAULT = "Alpha";
    }
}
