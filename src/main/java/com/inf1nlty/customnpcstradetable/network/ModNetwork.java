package com.inf1nlty.customnpcstradetable.network;

import com.inf1nlty.customnpcstradetable.CustomNpcsTradeTableMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetwork {

    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(CustomNpcsTradeTableMod.MODID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals);

    private ModNetwork() {
    }

    public static void register() {
        int id = 0;
        CHANNEL.messageBuilder(BuySupplyListPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(BuySupplyListPacket::encode)
                .decoder(BuySupplyListPacket::decode)
                .consumerMainThread(BuySupplyListPacket::handle)
                .add();
    }
}
