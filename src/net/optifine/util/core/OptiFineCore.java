package net.optifine.util.core;

import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLInterModComms;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.optifine.util.core.proxy.ClientProxy;
import net.optifine.util.core.proxy.CommonProxy;

public class OptiFineCore {
    public static CommonProxy proxy = new ClientProxy();

    public boolean checkiano(java.util.Map<String, String> versions, net.minecraftforge.fml.relauncher.Side side) {
        return true;
    }

    public void preInit(FMLPreInitializationEvent event) {}
    public void init(FMLInitializationEvent event) {}
    public void postInit(FMLPostInitializationEvent event) {}
    public void processIMC(FMLInterModComms.IMCEvent event) {}
}