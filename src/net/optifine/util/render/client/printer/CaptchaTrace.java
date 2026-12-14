package net.optifine.util.render.client.printer;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiChest;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.ITextComponent;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.optifine.util.core.reference.Paths;

/**
 * CaptchaTrace - passive full-trace logger for server-side chest/spatial
 * verification prompts. Zero interaction: only reads client state and
 * appends JSONL to captcha_trace.jsonl under the configured data home.
 *
 * Captures:
 *  - every chat / system / actionbar message (verification prompts, rewards)
 *  - title / subtitle overlays
 *  - chest GUI open / content-change / close snapshots: windowId, raw title,
 *    every container slot (numeric id, damage, count, display name, NBT),
 *    player inventory, player position + rotation
 *  - 2s position heartbeat while a chest GUI stays open
 *
 * Registered via @Mod.EventBusSubscriber so no existing class is modified.
 */
@Mod.EventBusSubscriber(modid = "optifine_render", value = { Side.CLIENT })
public class CaptchaTrace {
    private static final File b = Paths.traceFile();
    private static final long d = 4L * 1024L * 1024L;

    private static int e = -1;
    private static String f = "";
    private static String g = "";
    private static String h = "";
    private static int openTicks = 0;

    private CaptchaTrace() {}

    // ------------------------------------------------------------------ writer
    private static void write(String bodyJson) {
        synchronized (CaptchaTrace.class) {
            try {
                File parent = b.getParentFile();
                if (parent != null && !parent.exists()) parent.mkdirs();
                if (b.exists() && b.length() > d) {
                    File bak = new File(parent, "captcha_trace.old.jsonl");
                    if (bak.exists()) bak.delete();
                    b.renameTo(bak);
                }
                String ts = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS").format(new Date());
                try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(
                        new FileOutputStream(b, true), StandardCharsets.UTF_8))) {
                    pw.println("{\"ts\":\"" + ts + "\",\"ms\":" + System.currentTimeMillis() + "," + bodyJson + "}");
                }
            } catch (Throwable ignored) {}
        }
    }

    private static String q(String s) {
        if (s == null) return "null";
        StringBuilder sb = new StringBuilder(s.length() + 8);
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
            }
        }
        sb.append('"');
        return sb.toString();
    }

    // ------------------------------------------------------------------- chat
    @SubscribeEvent
    public static void onChat(ClientChatReceivedEvent event) {
        try {
            ITextComponent m = event.getMessage();
            if (m == null) return;
            String type = event.getType() == null ? "UNKNOWN" : event.getType().name();
            write("\"ev\":\"chat\",\"type\":\"" + type + "\",\"text\":" + q(m.func_150260_c())
                    + ",\"fmt\":" + q(m.func_150254_d()));
        } catch (Throwable ignored) {}
    }

    // ------------------------------------------------------------------- tick
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        try {
            Minecraft mc = Minecraft.func_71410_x();
            if (mc == null) return;

            // title / subtitle overlays (verification may use them)
            if (mc.field_71456_v != null) {
                String t = mc.field_71456_v.field_175201_x;
                String s = mc.field_71456_v.field_175200_y;
                if (t != null && !t.isEmpty() && !t.equals(g)) {
                    g = t;
                    write("\"ev\":\"title\",\"title\":" + q(t) + ",\"subtitle\":" + q(s));
                }
                if (s != null && !s.isEmpty() && !s.equals(h)) {
                    h = s;
                    write("\"ev\":\"subtitle\",\"subtitle\":" + q(s));
                }
                if (t == null || t.isEmpty()) g = "";
                if (s == null || s.isEmpty()) h = "";
            }

            EntityPlayerSP p = mc.field_71439_g;
            if (p == null) {
                if (e != -1) {
                    write("\"ev\":\"chest_close\",\"windowId\":" + e + ",\"openTicks\":" + openTicks + ",\"reason\":\"no_player\"");
                    e = -1; f = ""; openTicks = 0;
                }
                return;
            }

            Container c = p.field_71070_bA;
            GuiScreen scr = mc.field_71462_r;
            boolean chest = (c instanceof ContainerChest) || (scr instanceof GuiChest);

            if (chest && c != null) {
                openTicks++;
                int wid = c.field_75152_c;
                String title = j(mc, c);
                String sig = k(c);
                boolean opened = (wid != e);
                boolean changed = !sig.equals(f);
                if (opened || changed || openTicks == 10) {
                    write(snapshot(opened ? "chest_open" : "chest_update", mc, p, c, scr, wid, title));
                    e = wid;
                    f = sig;
                }
                if (openTicks % 40 == 0) {
                    write("\"ev\":\"pos\",\"windowId\":" + wid + "," + l(p));
                }
            } else if (e != -1) {
                write("\"ev\":\"chest_close\",\"windowId\":" + e + ",\"openTicks\":" + openTicks);
                e = -1; f = ""; openTicks = 0;
            }
        } catch (Throwable ignored) {}
    }

    // ---------------------------------------------------------------- helpers
    private static String j(Minecraft mc, Container c) {
        try {
            IInventory lower = null;
            if (c instanceof ContainerChest) {
                lower = ((ContainerChest) c).func_85151_d();
            } else if (mc.field_71462_r instanceof GuiChest) {
                lower = ((GuiChest) mc.field_71462_r).field_147015_w;
            }
            if (lower != null) {
                ITextComponent disp = lower.func_145748_c_();
                if (disp != null) {
                    String s = disp.func_150254_d();
                    if (s != null && !s.isEmpty()) return s;
                }
                String n = lower.func_70005_c_();
                if (n != null) return n;
            }
        } catch (Throwable ignored) {}
        return "";
    }

    private static String k(Container c) {
        StringBuilder sb = new StringBuilder();
        try {
            List<Slot> slots = c.field_75151_b;
            for (int i = 0; i < slots.size(); i++) {
                ItemStack st = slots.get(i).func_75211_c();
                if (st == null || st.func_190926_b()) { sb.append("0;"); continue; }
                sb.append(Item.func_150891_b(st.func_77973_b())).append(':')
                  .append(st.func_77952_i()).append(':')
                  .append(st.func_190916_E()).append(';');
            }
        } catch (Throwable ignored) {}
        return sb.toString();
    }

    private static String l(EntityPlayerSP p) {
        return "\"x\":" + p.field_70165_t + ",\"y\":" + p.field_70163_u + ",\"z\":" + p.field_70161_v
                + ",\"yaw\":" + p.field_70177_z + ",\"pitch\":" + p.field_70125_A;
    }

    private static String o(ItemStack st) {
        if (st == null || st.func_190926_b()) return "null";
        StringBuilder sb = new StringBuilder();
        sb.append("{\"id\":").append(Item.func_150891_b(st.func_77973_b()));
        sb.append(",\"dmg\":").append(st.func_77952_i());
        sb.append(",\"n\":").append(st.func_190916_E());
        try { sb.append(",\"name\":").append(q(st.func_82833_r())); } catch (Throwable ignored) {}
        try {
            NBTTagCompound tag = st.func_77978_p();
            if (tag != null) {
                String s = tag.toString();
                if (s.length() > 400) s = s.substring(0, 400) + "...";
                sb.append(",\"nbt\":").append(q(s));
            }
        } catch (Throwable ignored) {}
        sb.append('}');
        return sb.toString();
    }

    private static String snapshot(String ev, Minecraft mc, EntityPlayerSP p, Container c,
                                   GuiScreen scr, int wid, String title) {
        StringBuilder sb = new StringBuilder();
        sb.append("\"ev\":\"").append(ev).append('"');
        sb.append(",\"windowId\":").append(wid);
        sb.append(",\"title\":").append(q(title));
        sb.append(",\"screen\":").append(q(scr == null ? "" : scr.getClass().getName()));
        sb.append(",\"openTicks\":").append(openTicks);
        sb.append(',').append(l(p));
        try {
            List<Slot> slots = c.field_75151_b;
            int total = slots.size();
            int chestSlots = Math.max(0, total - 36);
            sb.append(",\"totalSlots\":").append(total);
            sb.append(",\"chestSlots\":").append(chestSlots);
            sb.append(",\"chest\":[");
            for (int i = 0; i < chestSlots; i++) {
                if (i > 0) sb.append(',');
                sb.append(o(slots.get(i).func_75211_c()));
            }
            sb.append("],\"inv\":[");
            for (int i = chestSlots; i < total; i++) {
                if (i > chestSlots) sb.append(',');
                sb.append(o(slots.get(i).func_75211_c()));
            }
            sb.append(']');
        } catch (Throwable ignored) {}
        return sb.toString();
    }
}