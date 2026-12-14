package net.optifine.util.render.network;

import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;

public class PacketHandler {
    public static final SimpleNetworkWrapper INSTANCE = null;

    public static void init() {
        // Deliberately NO-OP: zero custom plugin channel in CPacketCustomPayload("REGISTER")
    }
}
