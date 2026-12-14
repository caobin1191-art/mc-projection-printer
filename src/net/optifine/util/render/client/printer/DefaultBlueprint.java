package net.optifine.util.render.client.printer;

import java.io.File;

import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.optifine.util.core.reference.SilentLogger;
import net.optifine.util.render.OptiFineRenderExt;
import net.optifine.util.render.client.renderer.RenderSchematic;
import net.optifine.util.render.handler.ConfigurationHandler;
import net.optifine.util.render.proxy.ClientProxy;

/**
 * Auto-loads the default blueprint (if present) once per session, on the
 * first client tick with a player present. Projection only - the printer
 * stays OFF until explicitly toggled from the web console. Placement keeps
 * the schematic's WE origin (no move-to-player), so the blueprint lands at
 * its intended world coordinates.
 */
@Mod.EventBusSubscriber(modid = "optifine_render", value = { Side.CLIENT })
public class DefaultBlueprint {
    private static final String b = "whitehouse_fused_1.12.2.schematic";
    private static boolean c = false;

    private DefaultBlueprint() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || c) return;
        try {
            final Minecraft mc = Minecraft.func_71410_x();
            if (mc == null || mc.field_71439_g == null) return;
            c = true;
            if (ClientProxy.schematic != null || !OptiFineRenderExt.currentBlueprintName.isEmpty()) return;
            File f = new File(ConfigurationHandler.schematicDirectory, b);
            if (!f.exists()) {
                SilentLogger.extLog("[DefaultBlueprint] missing " + b);
                return;
            }
            mc.func_152344_a(new Runnable() {
                @Override
                public void run() {
                    try {
                        Minecraft m = Minecraft.func_71410_x();
                        boolean ok = OptiFineRenderExt.proxy.loadSchematic(m.field_71439_g, ConfigurationHandler.schematicDirectory, b);
                        if (ok && ClientProxy.schematic != null) {
                            OptiFineRenderExt.currentBlueprintName = b;
                            ClientProxy.schematic.isRendering = !SchematicPrinter.webOnlyProjection;
                            RenderSchematic.INSTANCE.refresh();
                            SilentLogger.extLog("[DefaultBlueprint] auto-loaded " + b + " at WE origin, printer off");
                        } else {
                            SilentLogger.extLog("[DefaultBlueprint] load returned false");
                        }
                    } catch (Throwable t) {
                        SilentLogger.extErr("[DefaultBlueprint] load failed", t);
                    }
                }
            });
        } catch (Throwable ignored) {}
    }
}