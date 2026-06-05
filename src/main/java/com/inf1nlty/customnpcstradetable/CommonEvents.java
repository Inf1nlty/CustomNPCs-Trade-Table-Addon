package com.inf1nlty.customnpcstradetable;

import com.inf1nlty.customnpcstradetable.trade.CustomNpcTradeData;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import noppes.npcs.entity.EntityNPCInterface;

public final class CommonEvents {

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent event) {
        CustomNpcTradeData.reloadAndClean();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        handleNpcSupplyListPurchase(event, event.getTarget());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        handleNpcSupplyListPurchase(event, event.getTarget());
    }

    private void handleNpcSupplyListPurchase(PlayerInteractEvent event, net.minecraft.world.entity.Entity target) {
        if (!(target instanceof EntityNPCInterface npc)) {
            return;
        }

        ItemStack payment = event.getItemStack();
        if (SupplyListPurchaseService.cannotOfferPurchase(payment)) {
            return;
        }

        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }
}
