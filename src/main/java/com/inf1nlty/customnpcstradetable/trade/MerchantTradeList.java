package com.inf1nlty.customnpcstradetable.trade;

import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Optional;

public record MerchantTradeList(String id, String nameKey, List<TradeOffer> offers) {

    public Optional<TradeOffer> findOfferFor(ItemStack requested) {
        if (requested.isEmpty()) {
            return Optional.empty();
        }

        return offers.stream()
                .filter(offer -> ItemStack.isSameItemSameTags(requested, offer.result()))
                .findFirst();
    }

    public Optional<TradeOffer> findOfferBySlot(int slot) {
        return offers.stream()
                .filter(offer -> offer.slot() == slot)
                .findFirst();
    }
}
