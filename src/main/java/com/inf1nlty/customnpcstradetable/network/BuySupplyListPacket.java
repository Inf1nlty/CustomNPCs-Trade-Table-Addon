package com.inf1nlty.customnpcstradetable.network;

import com.inf1nlty.customnpcstradetable.SupplyListPurchaseService;
import com.inf1nlty.customnpcstradetable.SupplyListPurchaseResult;
import net.minecraft.network.chat.Component;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;
import noppes.npcs.entity.EntityNPCInterface;

import java.util.function.Supplier;

public record BuySupplyListPacket(int npcId, InteractionHand hand) {

    public static void encode(BuySupplyListPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.npcId);
        buffer.writeEnum(packet.hand);
    }

    public static BuySupplyListPacket decode(FriendlyByteBuf buffer) {
        return new BuySupplyListPacket(buffer.readVarInt(), buffer.readEnum(InteractionHand.class));
    }

    public static void handle(BuySupplyListPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer player = context.getSender();
        if (player != null) {
            Entity entity = player.level().getEntity(packet.npcId);
            if (entity instanceof EntityNPCInterface npc) {
                SupplyListPurchaseResult result = SupplyListPurchaseService.buySupplyListWithResult(player, npc, packet.hand);
                sendResultMessage(player, npc, result);
            } else {
                player.displayClientMessage(Component.translatable("message.customnpcs_trade_table.purchase_failed.missing_npc"), false);
            }
        }
        context.setPacketHandled(true);
    }

    private static void sendResultMessage(ServerPlayer player, EntityNPCInterface npc, SupplyListPurchaseResult result) {
        switch (result) {
            case SUCCESS -> player.displayClientMessage(Component.translatable("message.customnpcs_trade_table.bought_supply_list", npc.getName()), false);
            case TOO_FAR -> player.displayClientMessage(Component.translatable("message.customnpcs_trade_table.purchase_failed.too_far"), false);
            case INVALID_PAYMENT -> player.displayClientMessage(Component.translatable("message.customnpcs_trade_table.purchase_failed.invalid_payment"), false);
            case NO_MERCHANT -> player.displayClientMessage(Component.translatable("message.customnpcs_trade_table.no_trades"), false);
        }
    }
}
