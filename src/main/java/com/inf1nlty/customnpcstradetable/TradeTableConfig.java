package com.inf1nlty.customnpcstradetable;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

public final class TradeTableConfig {

    public static final ForgeConfigSpec COMMON_SPEC;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> CURRENCY_ITEMS;
    public static final ForgeConfigSpec.IntValue TRADE_INTERVAL_TICKS;
    public static final ForgeConfigSpec.BooleanValue ENABLE_DIRECT_SUPPLY_LIST_PURCHASE;
    public static final ForgeConfigSpec.IntValue DIRECT_SUPPLY_LIST_PRICE;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        CURRENCY_ITEMS = builder
                .comment("Item ids accepted by optional direct supply list purchase. Trade table automation uses the original CustomNPCs trade costs instead.")
                .defineListAllowEmpty("currency_items",
                        List::of,
                        value -> value instanceof String id && id.contains(":"));

        builder.push("trade_table");
        TRADE_INTERVAL_TICKS = builder
                .comment("Number of ticks between automatic purchase attempts. 20 ticks = 1 second.")
                .defineInRange("trade_interval_ticks", 10, 1, 72000);
        builder.pop();

        builder.push("supply_list_purchase");
        ENABLE_DIRECT_SUPPLY_LIST_PURCHASE = builder
                .comment("When enabled, players can right-click a CustomNPCs trader while holding a configured payment item to buy that NPC's supply list.")
                .define("enable_direct_purchase", false);
        DIRECT_SUPPLY_LIST_PRICE = builder
                .comment("Number of items consumed from the held stack when direct supply list purchase is enabled.")
                .defineInRange("price", 64, 1, 64);
        builder.pop();

        COMMON_SPEC = builder.build();
    }

    public static boolean isCurrencyItem(ItemStack stack) {
        ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (itemId == null) {
            return false;
        }

        for (String configuredId : CURRENCY_ITEMS.get()) {
            ResourceLocation id = ResourceLocation.tryParse(configuredId);
            if (itemId.equals(id)) {
                return true;
            }
        }
        return false;
    }
}
