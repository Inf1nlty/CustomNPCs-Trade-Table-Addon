package com.inf1nlty.customnpcstradetable;

import com.inf1nlty.customnpcstradetable.item.SupplyListItem;
import com.inf1nlty.customnpcstradetable.trade.CustomNpcTradeData;
import com.inf1nlty.customnpcstradetable.trade.MerchantTradeList;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import noppes.npcs.entity.EntityNPCInterface;

import java.util.Optional;

public final class SupplyListPurchaseService {

    public static boolean cannotOfferPurchase(ItemStack payment) {
        return !TradeTableConfig.ENABLE_DIRECT_SUPPLY_LIST_PURCHASE.get()
                || !TradeTableConfig.isCurrencyItem(payment)
                || payment.getCount() < TradeTableConfig.DIRECT_SUPPLY_LIST_PRICE.get();
    }

    public static SupplyListPurchaseResult buySupplyListWithResult(ServerPlayer player, EntityNPCInterface npc, InteractionHand hand) {
        if (!player.canReach(npc, 0.0D)) {
            return SupplyListPurchaseResult.TOO_FAR;
        }

        ItemStack payment = player.getItemInHand(hand);
        if (cannotOfferPurchase(payment)) {
            return SupplyListPurchaseResult.INVALID_PAYMENT;
        }

        Optional<String> npcNameKey = npcNameKey(npc);
        if (npcNameKey.isEmpty()) {
            return SupplyListPurchaseResult.NO_MERCHANT;
        }

        Optional<MerchantTradeList> merchant = CustomNpcTradeData.findByNpcName(npcNameKey.get());
        if (merchant.isEmpty()) {
            CustomNpcTradeData.reload();
            merchant = CustomNpcTradeData.findByNpcName(npcNameKey.get());
        }
        if (merchant.isEmpty()) {
            return SupplyListPurchaseResult.NO_MERCHANT;
        }

        ItemStack supplyList = SupplyListItem.create(merchant.get());
        if (!player.getInventory().add(supplyList)) {
            player.drop(supplyList, false);
        }
        if (!player.getAbilities().instabuild) {
            payment.shrink(TradeTableConfig.DIRECT_SUPPLY_LIST_PRICE.get());
        }
        return SupplyListPurchaseResult.SUCCESS;
    }

    private static Optional<String> npcNameKey(EntityNPCInterface npc) {
        Component name = npc.getName();
        if (name.getContents() instanceof TranslatableContents translatable) {
            return Optional.of(translatable.getKey());
        }
        return Optional.empty();
    }

}
