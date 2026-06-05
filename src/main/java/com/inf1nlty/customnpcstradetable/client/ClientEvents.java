package com.inf1nlty.customnpcstradetable.client;

import com.inf1nlty.customnpcstradetable.SupplyListPurchaseService;
import com.inf1nlty.customnpcstradetable.TradeTableConfig;
import com.inf1nlty.customnpcstradetable.network.BuySupplyListPacket;
import com.inf1nlty.customnpcstradetable.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import noppes.npcs.entity.EntityNPCInterface;

public final class ClientEvents {

    private boolean confirmationPending;

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        handleNpcSupplyListPurchase(event, event.getTarget());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        handleNpcSupplyListPurchase(event, event.getTarget());
    }

    private void handleNpcSupplyListPurchase(PlayerInteractEvent event, Entity target) {
        if (!event.getEntity().level().isClientSide()) {
            return;
        }
        if (!(target instanceof EntityNPCInterface npc)) {
            return;
        }

        ItemStack payment = event.getItemStack();
        if (SupplyListPurchaseService.cannotOfferPurchase(payment)) {
            return;
        }

        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
        if (!confirmationPending) {
            confirmationPending = true;
            openConfirmScreen(npc.getId(), npc.getName(), event.getHand());
        }
    }

    private void openConfirmScreen(int npcId, Component npcName, InteractionHand hand) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.execute(() -> {
            if (minecraft.screen != null) {
                confirmationPending = false;
                return;
            }

            Component title = Component.translatable("screen.customnpcs_trade_table.confirm_supply_list.title");
            Component message = Component.translatable("screen.customnpcs_trade_table.confirm_supply_list.message",
                    TradeTableConfig.DIRECT_SUPPLY_LIST_PRICE.get(), npcName);
            minecraft.setScreen(new ConfirmScreen(confirmed -> {
                confirmationPending = false;
                minecraft.setScreen(null);
                if (confirmed) {
                    ModNetwork.CHANNEL.sendToServer(new BuySupplyListPacket(npcId, hand));
                }
            }, title, message,
                    Component.translatable("screen.customnpcs_trade_table.confirm_supply_list.confirm"),
                    CommonComponents.GUI_CANCEL));
        });
    }
}
