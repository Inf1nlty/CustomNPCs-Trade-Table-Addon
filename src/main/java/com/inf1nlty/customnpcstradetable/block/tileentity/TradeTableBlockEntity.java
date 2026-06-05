package com.inf1nlty.customnpcstradetable.block.tileentity;

import com.inf1nlty.customnpcstradetable.TradeTableConfig;
import com.inf1nlty.customnpcstradetable.ModRegistry;
import com.inf1nlty.customnpcstradetable.item.SupplyListItem;
import com.inf1nlty.customnpcstradetable.menu.TradeTableMenu;
import com.inf1nlty.customnpcstradetable.trade.CustomNpcTradeData;
import com.inf1nlty.customnpcstradetable.trade.MerchantTradeList;
import com.inf1nlty.customnpcstradetable.trade.TradeOffer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public class TradeTableBlockEntity extends BlockEntity implements MenuProvider {

    public static final int SLOT_SUPPLY_LIST = 0;
    public static final int SLOT_TARGET = 1;
    public static final int PAYMENT_START = 2;
    public static final int PAYMENT_END = 11;
    public static final int OUTPUT_START = 11;
    public static final int OUTPUT_END = 20;
    public static final int SLOT_COUNT = 20;

    private int selectedTradeSlot = -1;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        protected void onContentsChanged(int slot) {
            if (slot == SLOT_SUPPLY_LIST) {
                selectedTradeSlot = -1;
                setStackInSlot(SLOT_TARGET, ItemStack.EMPTY);
            }
            setChanged();
        }

        @Override
        public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
            if (slot == SLOT_SUPPLY_LIST) {
                return stack.is(ModRegistry.SUPPLY_LIST.get());
            }
            if (slot >= PAYMENT_START && slot < PAYMENT_END) {
                return isSelectedTradeCost(stack);
            }
            return false;
        }

        @Override
        public int getSlotLimit(int slot) {
            if (slot == SLOT_SUPPLY_LIST || slot == SLOT_TARGET) {
                return 1;
            }
            return super.getSlotLimit(slot);
        }
    };

    private final LazyOptional<IItemHandler> inputHandler = LazyOptional.of(() ->
            new MappedItemHandler(inventory, range(PAYMENT_START, PAYMENT_END), true, false));

    private final LazyOptional<IItemHandler> outputHandler = LazyOptional.of(() ->
            new MappedItemHandler(inventory, range(OUTPUT_START, OUTPUT_END), false, true));

    private final LazyOptional<IItemHandler> automationHandler = LazyOptional.of(() ->
            new MappedItemHandler(inventory, concat(range(PAYMENT_START, PAYMENT_END), range(OUTPUT_START, OUTPUT_END)), true, true));

    private int openMenus;

    public TradeTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.TRADE_TABLE_BLOCK_ENTITY.get(), pos, state);
    }

    public static void tick(net.minecraft.world.level.Level level, BlockPos pos, BlockState state, TradeTableBlockEntity blockEntity) {
        if (level.getGameTime() % TradeTableConfig.TRADE_INTERVAL_TICKS.get() == 0L) {
            blockEntity.tryPurchase();
        }
    }

    public ItemStackHandler inventory() {
        return inventory;
    }

    public int selectedTradeSlot() {
        return selectedTradeSlot;
    }

    public void syncSelectedTradeSlot(int selectedTradeSlot) {
        this.selectedTradeSlot = selectedTradeSlot;
    }

    public void startManualTrading() {
        openMenus++;
    }

    public void stopManualTrading() {
        openMenus = Math.max(0, openMenus - 1);
    }

    public List<TradeOffer> visibleOffers() {
        MerchantTradeList merchant = currentMerchant();
        if (merchant == null) {
            return List.of();
        }
        return merchant.offers();
    }

    public ItemStack displayedCostStack() {
        TradeOffer offer = selectedOffer();
        if (offer == null || offer.costs().isEmpty()) {
            return ItemStack.EMPTY;
        }
        return offer.costs().get(0).copy();
    }

    public ItemStack displayedResultStack() {
        TradeOffer offer = selectedOffer();
        if (offer == null) {
            return ItemStack.EMPTY;
        }
        return offer.result().copy();
    }

    public ItemStack manualTradeResult() {
        TradeOffer offer = selectedOffer();
        if (offer == null || missingPaymentInSlot(offer.costs(), PAYMENT_START)) {
            return ItemStack.EMPTY;
        }
        return offer.result().copy();
    }

    public boolean canManualTrade() {
        return !manualTradeResult().isEmpty();
    }

    public boolean isSelectedTradeCost(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }

        TradeOffer offer = selectedOffer();
        if (offer == null) {
            return false;
        }
        return offer.costs().stream()
                .anyMatch(cost -> !cost.isEmpty() && ItemStack.isSameItemSameTags(stack, cost));
    }

    public void completeManualTrade() {
        TradeOffer offer = selectedOffer();
        if (offer == null || missingPaymentInSlot(offer.costs(), PAYMENT_START)) {
            return;
        }

        consumePaymentFromSlot(offer.costs(), PAYMENT_START);
        setChanged();
    }

    public void selectDisplaySlot(int displaySlot) {
        List<TradeOffer> offers = visibleOffers();
        if (displaySlot < 0 || displaySlot >= offers.size()) {
            selectedTradeSlot = -1;
            inventory.setStackInSlot(SLOT_TARGET, ItemStack.EMPTY);
            return;
        }

        TradeOffer offer = offers.get(displaySlot);
        selectedTradeSlot = offer.slot();
        ItemStack target = offer.result().copy();
        target.setCount(1);
        inventory.setStackInSlot(SLOT_TARGET, target);
    }

    private void purchaseSelectedToOutput() {
        TradeOffer offer = selectedOffer();
        if (offer == null || offer.costs().isEmpty() || !hasPayment(offer.costs())) {
            return;
        }

        ItemStack result = offer.result().copy();
        if (!canInsertOutput(result)) {
            return;
        }

        consumePayment(offer.costs());
        insertOutput(result);
        setChanged();
    }

    @Override
    @Nonnull
    public Component getDisplayName() {
        return Component.translatable("container.customnpcs_trade_table.trade_table");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, @Nonnull Inventory playerInventory, @Nonnull Player player) {
        return new TradeTableMenu(containerId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(@Nonnull CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Inventory", inventory.serializeNBT());
        tag.putInt("SelectedTradeSlot", selectedTradeSlot);
    }

    @Override
    public void load(@Nonnull CompoundTag tag) {
        super.load(tag);
        inventory.deserializeNBT(tag.getCompound("Inventory"));
        selectedTradeSlot = tag.contains("SelectedTradeSlot") ? tag.getInt("SelectedTradeSlot") : -1;
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    @Nonnull
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    @Nonnull
    public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> capability, @Nullable Direction side) {
        if (capability == ForgeCapabilities.ITEM_HANDLER) {
            if (side == Direction.DOWN) {
                return outputHandler.cast();
            }
            if (side == null) {
                return automationHandler.cast();
            }
            return inputHandler.cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        inputHandler.invalidate();
        outputHandler.invalidate();
        automationHandler.invalidate();
    }

    public void dropContents() {
        if (level == null || level.isClientSide()) {
            return;
        }

        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            if (slot == SLOT_TARGET) {
                continue;
            }
            ItemStack stack = inventory.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
            }
        }
    }

    public int outputSignal() {
        int filled = 0;
        for (int slot = OUTPUT_START; slot < OUTPUT_END; slot++) {
            if (!inventory.getStackInSlot(slot).isEmpty()) {
                filled++;
            }
        }
        return Math.min(15, (int) Math.ceil(filled * 15.0D / (OUTPUT_END - OUTPUT_START)));
    }

    private void tryPurchase() {
        if (openMenus > 0) {
            return;
        }
        purchaseSelectedToOutput();
    }

    private MerchantTradeList currentMerchant() {
        ItemStack supplyList = inventory.getStackInSlot(SLOT_SUPPLY_LIST);
        if (supplyList.isEmpty()) {
            return null;
        }

        String merchantId = SupplyListItem.merchantId(supplyList);
        if (merchantId.isBlank()) {
            return null;
        }

        MerchantTradeList merchant = CustomNpcTradeData.getMerchant(merchantId).orElse(null);
        if (merchant == null) {
            CustomNpcTradeData.reload();
            merchant = CustomNpcTradeData.getMerchant(merchantId).orElse(null);
        }
        return merchant;
    }

    @Nullable
    private TradeOffer selectedOffer() {
        MerchantTradeList merchant = currentMerchant();
        if (merchant == null) {
            return null;
        }

        if (selectedTradeSlot >= 0) {
            TradeOffer selected = merchant.findOfferBySlot(selectedTradeSlot).orElse(null);
            if (selected != null) {
                return selected;
            }
        }

        ItemStack target = inventory.getStackInSlot(SLOT_TARGET);
        if (target.isEmpty()) {
            return null;
        }
        return merchant.findOfferFor(target).orElse(null);
    }

    private boolean hasPayment(List<ItemStack> costs) {
        List<ItemStack> simulated = new ArrayList<>();
        for (int slot = PAYMENT_START; slot < PAYMENT_END; slot++) {
            simulated.add(inventory.getStackInSlot(slot).copy());
        }

        for (ItemStack cost : costs) {
            if (!removeFrom(simulated, cost.copy(), true)) {
                return false;
            }
        }
        return true;
    }

    private boolean missingPaymentInSlot(List<ItemStack> costs, int slot) {
        List<ItemStack> simulated = new ArrayList<>();
        simulated.add(inventory.getStackInSlot(slot).copy());

        for (ItemStack cost : costs) {
            if (!removeFrom(simulated, cost.copy(), true)) {
                return true;
            }
        }
        return false;
    }

    private void consumePayment(List<ItemStack> costs) {
        List<ItemStack> actual = new ArrayList<>();
        for (int slot = PAYMENT_START; slot < PAYMENT_END; slot++) {
            actual.add(inventory.getStackInSlot(slot));
        }

        for (ItemStack cost : costs) {
            removeFrom(actual, cost.copy(), false);
        }
    }

    private void consumePaymentFromSlot(List<ItemStack> costs, int slot) {
        List<ItemStack> actual = new ArrayList<>();
        actual.add(inventory.getStackInSlot(slot));

        for (ItemStack cost : costs) {
            removeFrom(actual, cost.copy(), false);
        }
    }

    private boolean removeFrom(List<ItemStack> stacks, ItemStack cost, boolean simulation) {
        int remaining = cost.getCount();
        for (ItemStack stack : stacks) {
            if (stack.isEmpty() || !ItemStack.isSameItemSameTags(stack, cost)) {
                continue;
            }

            int removed = Math.min(remaining, stack.getCount());
            if (!simulation) {
                stack.shrink(removed);
            } else {
                stack.setCount(stack.getCount() - removed);
            }
            remaining -= removed;
            if (remaining <= 0) {
                return true;
            }
        }
        return false;
    }

    private boolean canInsertOutput(ItemStack stack) {
        return insertOutput(stack.copy(), true).isEmpty();
    }

    private void insertOutput(ItemStack stack) {
        insertOutput(stack, false);
    }

    private ItemStack insertOutput(ItemStack stack, boolean simulate) {
        ItemStack remaining = stack.copy();
        for (int slot = OUTPUT_START; slot < OUTPUT_END; slot++) {
            if (remaining.isEmpty()) {
                return ItemStack.EMPTY;
            }

            ItemStack current = inventory.getStackInSlot(slot);
            int limit = Math.min(inventory.getSlotLimit(slot), remaining.getMaxStackSize());
            if (current.isEmpty()) {
                int moved = Math.min(limit, remaining.getCount());
                if (!simulate) {
                    ItemStack inserted = remaining.copy();
                    inserted.setCount(moved);
                    inventory.setStackInSlot(slot, inserted);
                }
                remaining.shrink(moved);
            } else if (ItemStack.isSameItemSameTags(current, remaining) && current.getCount() < limit) {
                int moved = Math.min(limit - current.getCount(), remaining.getCount());
                if (!simulate) {
                    current.grow(moved);
                }
                remaining.shrink(moved);
            }
        }
        return remaining;
    }

    private static int[] range(int startInclusive, int endExclusive) {
        int[] result = new int[endExclusive - startInclusive];
        for (int index = 0; index < result.length; index++) {
            result[index] = startInclusive + index;
        }
        return result;
    }

    private static int[] concat(int[] first, int[] second) {
        int[] result = new int[first.length + second.length];
        System.arraycopy(first, 0, result, 0, first.length);
        System.arraycopy(second, 0, result, first.length, second.length);
        return result;
    }

    private record MappedItemHandler(ItemStackHandler parent, int[] slots, boolean allowInsert, boolean allowExtract) implements IItemHandler {
        @Override
        public int getSlots() {
            return slots.length;
        }

        @Override
        @Nonnull
        public ItemStack getStackInSlot(int slot) {
            return parent.getStackInSlot(slots[slot]);
        }

        @Override
        @Nonnull
        public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
            if (!allowInsert || slots[slot] >= OUTPUT_START) {
                return stack;
            }
            return parent.insertItem(slots[slot], stack, simulate);
        }

        @Override
        @Nonnull
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (!allowExtract || slots[slot] < OUTPUT_START) {
                return ItemStack.EMPTY;
            }
            return parent.extractItem(slots[slot], amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return parent.getSlotLimit(slots[slot]);
        }

        @Override
        public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
            return allowInsert && slots[slot] < OUTPUT_START && parent.isItemValid(slots[slot], stack);
        }
    }
}
