package net.optifine.util.render.handler.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.optifine.util.render.client.gui.control.GuiSchematicControl;
import net.optifine.util.render.client.gui.load.GuiSchematicLoad;
import net.optifine.util.render.client.gui.save.GuiSchematicSave;
import net.optifine.util.render.client.printer.SchematicPrinter;
import net.optifine.util.render.client.renderer.RenderSchematic;
import net.optifine.util.render.client.world.SchematicWorld;
import net.optifine.util.render.proxy.ClientProxy;
import org.lwjgl.input.Keyboard;

public class InputHandler {
    public static final InputHandler INSTANCE = new InputHandler();
    public static final KeyBinding[] KEY_BINDINGS = new KeyBinding[0];

    // Can be toggled from the remote web console (:18766). Even when enabled, zero chat/actionbar text is ever shown in-game.
    public static volatile boolean inGameHotkeysEnabled = true;
    public static volatile boolean allowInGameGui = false;

    private final Minecraft minecraft = Minecraft.func_71410_x();
    private final boolean[] a = new boolean[256];

    private InputHandler() {}

    private boolean b(int keyCode) {
        if (keyCode <= 0 || keyCode >= 256) return false;
        boolean down = Keyboard.isKeyDown(keyCode);
        boolean fire = down && !a[keyCode];
        a[keyCode] = down;
        return fire;
    }

    @SubscribeEvent
    public void onKeyInput(InputEvent event) {
        if (!inGameHotkeysEnabled || this.minecraft.field_71462_r != null) {
            return;
        }

        // In-game GUI screens are only opened if allowInGameGui is enabled on the web console (default false for maximum safety on gaming PC!)
        if (allowInGameGui) {
            if (b(Keyboard.KEY_DIVIDE) || b(Keyboard.KEY_F7)) {
                this.minecraft.func_147108_a(new GuiSchematicLoad(this.minecraft.field_71462_r));
            }
            if (b(Keyboard.KEY_SUBTRACT) || b(Keyboard.KEY_F8)) {
                this.minecraft.func_147108_a(new GuiSchematicControl(this.minecraft.field_71462_r));
            }
            if (b(Keyboard.KEY_MULTIPLY) || b(Keyboard.KEY_F9)) {
                this.minecraft.func_147108_a(new GuiSchematicSave(this.minecraft.field_71462_r));
            }
        }

        // Silent Action Hotkeys (zero GUI, zero chat/actionbar text!)
        // Quick Toggle Printer: Numpad + (78)
        if (b(Keyboard.KEY_ADD)) {
            if (ClientProxy.schematic != null) {
                SchematicPrinter.INSTANCE.togglePrinting();
            }
        }

        // Quick Toggle Hologram Rendering (Panic Hide/Show): Numpad 0 (82) or F12 (88)
        if (b(Keyboard.KEY_NUMPAD0) || b(Keyboard.KEY_F12)) {
            SchematicWorld schematic = ClientProxy.schematic;
            if (schematic != null) {
                schematic.isRendering = !schematic.isRendering;
                RenderSchematic.INSTANCE.refresh();
                if (!schematic.isRendering) {
                    SchematicPrinter.INSTANCE.setPrinting(false);
                }
            }
        }

        // Move Schematic Here: Numpad 5 (76)
        if (b(Keyboard.KEY_NUMPAD5)) {
            SchematicWorld schematic = ClientProxy.schematic;
            if (schematic != null) {
                ClientProxy.moveSchematicToPlayer(schematic);
                RenderSchematic.INSTANCE.refresh();
            }
        }

        // Layer Up: PageUp (201)
        if (b(Keyboard.KEY_PRIOR)) {
            SchematicWorld schematic = ClientProxy.schematic;
            if (schematic != null && schematic.layerMode != SchematicWorld.LayerMode.ALL) {
                schematic.renderingLayer = MathHelper.func_76125_a(schematic.renderingLayer + 1, 0, schematic.func_72800_K() - 1);
                RenderSchematic.INSTANCE.refresh();
            }
        }

        // Layer Down: PageDown (209)
        if (b(Keyboard.KEY_NEXT)) {
            SchematicWorld schematic = ClientProxy.schematic;
            if (schematic != null && schematic.layerMode != SchematicWorld.LayerMode.ALL) {
                schematic.renderingLayer = MathHelper.func_76125_a(schematic.renderingLayer - 1, 0, schematic.func_72800_K() - 1);
                RenderSchematic.INSTANCE.refresh();
            }
        }

        // Layer Mode Toggle: Home (199)
        if (b(Keyboard.KEY_HOME)) {
            SchematicWorld schematic = ClientProxy.schematic;
            if (schematic != null) {
                schematic.layerMode = SchematicWorld.LayerMode.next(schematic.layerMode);
                RenderSchematic.INSTANCE.refresh();
            }
        }
    }

    @SuppressWarnings("unused")
    private boolean pickBlock(SchematicWorld schematic, RayTraceResult objectMouseOver) {
        if (objectMouseOver == null || objectMouseOver.field_72313_a == RayTraceResult.Type.MISS) {
            return false;
        }
        EntityPlayerSP player = this.minecraft.field_71439_g;
        if (!ForgeHooks.onPickBlock(objectMouseOver, player, schematic)) {
            return true;
        }
        if (player.field_71075_bZ.field_75098_d) {
            int slot = player.field_71069_bz.field_75151_b.size() - 10 + player.field_71071_by.field_70461_c;
            this.minecraft.field_71442_b.func_78761_a(player.field_71071_by.func_70301_a(player.field_71071_by.field_70461_c), slot);
            return true;
        }
        return false;
    }
}
