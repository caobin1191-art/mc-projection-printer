package net.optifine.util.render.reference;

import net.optifine.util.core.reference.SilentLogger;
import org.apache.logging.log4j.Logger;

public class Reference {
    public static final String MODID = "optifine_render";
    public static final String NAME = "OptiFineRender";
    public static final String VERSION = "1.8.0.169";
    public static final String FORGE = "14.23.0.2512";
    public static final String MINECRAFT = "1.12.2";
    public static final String PROXY_SERVER = "net.optifine.util.render.proxy.ServerProxy";
    public static final String PROXY_CLIENT = "net.optifine.util.render.proxy.ClientProxy";
    public static final String GUI_FACTORY = "net.optifine.util.render.client.gui.config.GuiFactory";
    public static Logger logger = SilentLogger.INSTANCE;
}