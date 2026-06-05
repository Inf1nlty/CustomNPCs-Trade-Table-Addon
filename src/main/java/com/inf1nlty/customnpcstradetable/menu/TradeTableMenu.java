package com.inf1nlty.customnpcstradetable.menu;

import com.inf1nlty.customnpcstradetable.ModRegistry;
import com.inf1nlty.customnpcstradetable.block.tileentity.TradeTableBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.SlotItemHandler;

import javax.annotation.Nonnull;
import java.util.Objects;

public class TradeTableMenu extends AbstractContainerMenu {

    private static final int MENU_TABLE_SLOTS = 4;
    private static final int MENU_SUPPLY_SLOT = 0;
    private static final int MENU_PAYMENT_SLOT = 2;
    private static final int DATA_SELECTED_TRADE_SLOT = 0;
    private final TradeTableBlockEntity blockEntity;
    private final ContainerLevelAccess access;
    private final DataSlot selectedTradeSlotData;

    public TradeTableMenu(int containerId, Inventory playerInventory, FriendlyByteBuf data) {
        this(containerId, playerInventory, blockEntity(playerInventory, data));
    }

    public TradeTableMenu(int containerId, Inventory playerInventory, TradeTableBlockEntity blockEntity) {
        super(ModRegistry.TRADE_TABLE_MENU.get(), containerId);
        this.blockEntity = blockEntity;
        this.access = createAccess(blockEntity);
        this.selectedTradeSlotData = DataSlot.standalone();
        blockEntity.startManualTrading();

        addTerminalSlots(blockEntity.inventory());
        addPlayerInventory(playerInventory);
        addDataSlot(selectedTradeSlotData);
    }

    public TradeTableBlockEntity blockEntity() {
        return blockEntity;
    }

    @Override
    public void broadcastChanges() {
        selectedTradeSlotData.set(blockEntity.selectedTradeSlot());
        super.broadcastChanges();
    }

    @Override
    public void setData(int id, int data) {
        super.setData(id, data);
        if (id == DATA_SELECTED_TRADE_SLOT) {
            blockEntity.syncSelectedTradeSlot(data);
        }
    }

    @Override
    public boolean stillValid(@Nonnull Player player) {
        return stillValid(access, player, ModRegistry.TRADE_TABLE_BLOCK.get());
    }

    @Override
    public void removed(@Nonnull Player player) {
        super.removed(player);
        blockEntity.stopManualTrading();
    }

    @Override
    @Nonnull
    public ItemStack quickMoveStack(@Nonnull Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return result;
        }

        ItemStack stack = slot.getItem();
        result = stack.copy();

        if (index < MENU_TABLE_SLOTS) {
            if (!moveItemStackTo(stack, MENU_TABLE_SLOTS, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.is(ModRegistry.SUPPLY_LIST.get())) {
            if (!moveItemStackTo(stack, MENU_SUPPLY_SLOT, MENU_SUPPLY_SLOT + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, MENU_PAYMENT_SLOT, MENU_PAYMENT_SLOT + 1, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }

        return result;
    }

    @Override
    public boolean clickMenuButton(@Nonnull Player player, int id) {
        if (id >= 100 && id < 118) {
            blockEntity.selectDisplaySlot(id - 100);
            return true;
        }
        return false;
    }

    private void addTerminalSlots(IItemHandler handler) {
        addSlot(new SupplyListSlot(handler, TradeTableBlockEntity.SLOT_SUPPLY_LIST, 136, 37));
        addSlot(new TargetSlot(handler, TradeTableBlockEntity.SLOT_TARGET, -1000, -1000));
        addSlot(new PaymentSlot(handler, blockEntity, TradeTableBlockEntity.PAYMENT_START, 162, 37));
        addSlot(new TradeResultSlot(blockEntity, 220, 37));
    }

    private void addPlayerInventory(Inventory playerInventory) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(playerInventory, column + row * 9 + 9, 108 + column * 18, 84 + row * 18));
            }
        }

        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(playerInventory, column, 108 + column * 18, 142));
        }
    }

    private static TradeTableBlockEntity blockEntity(Inventory playerInventory, FriendlyByteBuf data) {
        BlockEntity blockEntity = playerInventory.player.level().getBlockEntity(data.readBlockPos());
        if (blockEntity instanceof TradeTableBlockEntity terminal) {
            return terminal;
        }
        throw new IllegalStateException("Trade table block entity is missing");
    }

    private static ContainerLevelAccess createAccess(TradeTableBlockEntity blockEntity) {
        return ContainerLevelAccess.create(Objects.requireNonNull(blockEntity.getLevel(), "Trade table block entity level is missing"),
                blockEntity.getBlockPos());
    }

    private static final class SupplyListSlot extends SlotItemHandler {
        private SupplyListSlot(@Nonnull IItemHandler itemHandler, int index, int xPosition, int yPosition) {
            super(itemHandler, index, xPosition, yPosition);
        }

        @Override
        public boolean mayPlace(@Nonnull ItemStack stack) {
            return stack.is(ModRegistry.SUPPLY_LIST.get());
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }

    private static final class TargetSlot extends SlotItemHandler {
        private TargetSlot(@Nonnull IItemHandler itemHandler, int index, int xPosition, int yPosition) {
            super(itemHandler, index, xPosition, yPosition);
        }

        @Override
        public boolean mayPlace(@Nonnull ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(@Nonnull Player player) {
            return false;
        }
    }

    private static final class PaymentSlot extends SlotItemHandler {
        private final TradeTableBlockEntity blockEntity;

        private PaymentSlot(@Nonnull IItemHandler itemHandler, TradeTableBlockEntity blockEntity, int index, int xPosition, int yPosition) {
            super(itemHandler, index, xPosition, yPosition);
            this.blockEntity = blockEntity;
        }

        @Override
        public boolean mayPlace(@Nonnull ItemStack stack) {
            return blockEntity.isSelectedTradeCost(stack);
        }
    }

    private static final class TradeResultSlot extends Slot {
        private final TradeTableBlockEntity blockEntity;

        private TradeResultSlot(TradeTableBlockEntity blockEntity, int xPosition, int yPosition) {
            super(new net.minecraft.world.SimpleContainer(1), 0, xPosition, yPosition);
            this.blockEntity = blockEntity;
        }

        @Override
        public boolean mayPlace(@Nonnull ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(@Nonnull Player player) {
            return blockEntity.canManualTrade();
        }

        @Override
        @Nonnull
        public ItemStack getItem() {
            return blockEntity.manualTradeResult();
        }

        @Override
        public boolean hasItem() {
            return !getItem().isEmpty();
        }

        @Override
        @Nonnull
        public ItemStack remove(int amount) {
            ItemStack result = getItem();
            return result.isEmpty() ? ItemStack.EMPTY : result.copyWithCount(Math.min(amount, result.getCount()));
        }

        @Override
        public void onTake(@Nonnull Player player, @Nonnull ItemStack stack) {
            blockEntity.completeManualTrade();
            super.onTake(player, stack);
        }
    }
}
