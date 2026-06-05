package com.inf1nlty.customnpcstradetable;

import com.inf1nlty.customnpcstradetable.block.TradeTableBlock;
import com.inf1nlty.customnpcstradetable.block.tileentity.TradeTableBlockEntity;
import com.inf1nlty.customnpcstradetable.item.SupplyListItem;
import com.inf1nlty.customnpcstradetable.menu.TradeTableMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import noppes.npcs.CustomTabs;

public final class ModRegistry {

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, CustomNpcsTradeTableMod.MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, CustomNpcsTradeTableMod.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, CustomNpcsTradeTableMod.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, CustomNpcsTradeTableMod.MODID);

    public static final RegistryObject<TradeTableBlock> TRADE_TABLE_BLOCK = BLOCKS.register("trade_table",
            () -> new TradeTableBlock(BlockBehaviour.Properties.copy(Blocks.LECTERN).noOcclusion()));

    public static final RegistryObject<Item> TRADE_TABLE = ITEMS.register("trade_table",
            () -> new BlockItem(TRADE_TABLE_BLOCK.get(), new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> SUPPLY_LIST = ITEMS.register("supply_list",
            () -> new SupplyListItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<BlockEntityType<TradeTableBlockEntity>> TRADE_TABLE_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("trade_table",
                    () -> buildWithoutDataFixer(BlockEntityType.Builder.of(TradeTableBlockEntity::new, TRADE_TABLE_BLOCK.get())));

    public static final RegistryObject<MenuType<TradeTableMenu>> TRADE_TABLE_MENU =
            MENUS.register("trade_table", () -> IForgeMenuType.create(TradeTableMenu::new));

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
    }

    public static void addCreativeTabItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS || event.getTab() == CustomTabs.CNPCS.get()) {
            event.accept(TRADE_TABLE);
            event.accept(SUPPLY_LIST);
        }
    }

    @SuppressWarnings({"ConstantConditions", "DataFlowIssue"})
    private static <T extends BlockEntity> BlockEntityType<T> buildWithoutDataFixer(BlockEntityType.Builder<T> builder) {
        return builder.build(null);
    }
}
