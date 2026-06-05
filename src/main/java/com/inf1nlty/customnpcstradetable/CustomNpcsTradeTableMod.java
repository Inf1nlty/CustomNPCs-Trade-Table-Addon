package com.inf1nlty.customnpcstradetable;

import com.inf1nlty.customnpcstradetable.client.ClientSetup;
import com.inf1nlty.customnpcstradetable.network.ModNetwork;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(CustomNpcsTradeTableMod.MODID)
public class CustomNpcsTradeTableMod {

    public static final String MODID = "customnpcs_trade_table";

    public CustomNpcsTradeTableMod(FMLJavaModLoadingContext context) {
        var modBus = context.getModEventBus();
        ModRegistry.register(modBus);
        ModNetwork.register();
        context.registerConfig(ModConfig.Type.COMMON, TradeTableConfig.COMMON_SPEC);
        modBus.addListener(ModRegistry::addCreativeTabItems);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientSetup.init(modBus));
        MinecraftForge.EVENT_BUS.register(new CommonEvents());
    }
}
