package com.inf1nlty.customnpcstradetable.item;

import com.inf1nlty.customnpcstradetable.ModRegistry;
import com.inf1nlty.customnpcstradetable.trade.MerchantTradeList;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

public class SupplyListItem extends Item {

    public static final String MERCHANT_ID_TAG = "MerchantId";
    public static final String MERCHANT_NAME_TAG = "MerchantName";
    private static final int BOUND_MODEL_DATA = 1;

    public SupplyListItem(Properties properties) {
        super(properties);
    }

    public static ItemStack create(MerchantTradeList merchant) {
        return create(merchant.id(), merchant.nameKey());
    }

    public static ItemStack create(String merchantId, String merchantName) {
        ItemStack stack = new ItemStack(ModRegistry.SUPPLY_LIST.get());
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString(MERCHANT_ID_TAG, merchantId);
        tag.putString(MERCHANT_NAME_TAG, merchantName);
        tag.putInt("CustomModelData", BOUND_MODEL_DATA);
        return stack;
    }

    public static String merchantId(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? "" : tag.getString(MERCHANT_ID_TAG);
    }

    public static Component merchantName(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(MERCHANT_NAME_TAG)) {
            return Component.translatable("tooltip.customnpcs_trade_table.unknown_merchant");
        }

        String name = tag.getString(MERCHANT_NAME_TAG);
        if (name.startsWith("npc.") || name.startsWith("entity.") || name.startsWith("item.") || name.startsWith("block.")) {
            return Component.translatable(name);
        }
        return Component.literal(name);
    }

    @Override
    @Nonnull
    public Component getName(@Nonnull ItemStack stack) {
        if (merchantId(stack).isEmpty()) {
            return super.getName(stack);
        }
        return Component.translatable("item.customnpcs_trade_table.supply_list.named", merchantName(stack));
    }

    @Override
    public void appendHoverText(@Nonnull ItemStack stack, @Nullable Level level, @Nonnull List<Component> tooltip, @Nonnull TooltipFlag flag) {
        if (!merchantId(stack).isEmpty()) {
            tooltip.add(Component.translatable("tooltip.customnpcs_trade_table.bound_to", merchantName(stack))
                    .withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("tooltip.customnpcs_trade_table.supply_list").withStyle(ChatFormatting.DARK_GRAY));
    }
}
