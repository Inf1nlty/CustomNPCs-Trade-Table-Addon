package com.inf1nlty.customnpcstradetable.trade;

import net.minecraft.world.item.ItemStack;

import java.util.List;

public record TradeOffer(int slot, ItemStack costOne, ItemStack costTwo, ItemStack result) {

    public List<ItemStack> costs() {
        if (costOne.isEmpty() && costTwo.isEmpty()) {
            return List.of();
        }
        if (costOne.isEmpty()) {
            return List.of(costTwo.copy());
        }
        if (costTwo.isEmpty()) {
            return List.of(costOne.copy());
        }
        return List.of(costOne.copy(), costTwo.copy());
    }
}
