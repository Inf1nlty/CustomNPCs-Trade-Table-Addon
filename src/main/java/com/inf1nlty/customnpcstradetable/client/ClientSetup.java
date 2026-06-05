package com.inf1nlty.customnpcstradetable.client;

import com.inf1nlty.customnpcstradetable.ModRegistry;
import com.inf1nlty.customnpcstradetable.client.renderer.TradeTableBlockEntityRenderer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public final class ClientSetup {

    public static void init(IEventBus modBus) {
        modBus.addListener(ClientSetup::clientSetup);
        MinecraftForge.EVENT_BUS.register(new ClientEvents());
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(ModRegistry.TRADE_TABLE_MENU.get(), TradeTableScreen::new);
            BlockEntityRenderers.register(ModRegistry.TRADE_TABLE_BLOCK_ENTITY.get(), TradeTableBlockEntityRenderer::new);
        });
    }
}
