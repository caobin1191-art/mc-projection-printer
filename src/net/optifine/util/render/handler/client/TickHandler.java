package net.optifine.util.render.handler.client;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.optifine.util.render.OptiFineRenderExt;
import net.optifine.util.render.client.printer.SchematicPrinter;
import net.optifine.util.render.client.world.SchematicWorld;
import net.optifine.util.render.handler.ConfigurationHandler;
import net.optifine.util.render.proxy.ClientProxy;

public class TickHandler {
    public static final TickHandler INSTANCE = new TickHandler();
    private final Minecraft minecraft = Minecraft.func_71410_x();
    private int ticks = -1;

    private TickHandler() {}

    @SubscribeEvent
    public void onClientConnect(FMLNetworkEvent.ClientConnectedToServerEvent event) {}

    @SubscribeEvent
    public void onClientDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        ClientProxy.isPendingReset = true;
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (this.minecraft.func_147113_T() || event.phase != TickEvent.Phase.END) {
            return;
        }
        WorldClient world = this.minecraft.field_71441_e;
        EntityPlayerSP player = this.minecraft.field_71439_g;
        SchematicWorld schematic = ClientProxy.schematic;
        if (world != null && player != null && schematic != null) {
            if (SchematicPrinter.webOnlyProjection && schematic.isRendering) {
                schematic.isRendering = false;
                ClientProxy.isRenderingGuide = false;
            }
            if (schematic.isRendering || SchematicPrinter.webOnlyProjection) {
                SchematicPrinter printer = SchematicPrinter.INSTANCE;
                if (printer.isEnabled()) {
                    printer.tickAutoWalk(world, player);
                }
                if (printer.isEnabled() && printer.isPrinting() && this.ticks-- < 0) {
                    boolean placed = printer.print(world, player);
                    if (placed) {
                        int base = Math.max(0, ConfigurationHandler.placeDelay);
                        int jitter = base > 0 ? ThreadLocalRandom.current().nextInt(2) : 0;
                        this.ticks = base + jitter;
                    } else {
                        this.ticks = 1;
                    }
                }
            }
        }
        if (ClientProxy.isPendingReset) {
            OptiFineRenderExt.proxy.resetSettings();
            ClientProxy.isPendingReset = false;
        }
    }
}
