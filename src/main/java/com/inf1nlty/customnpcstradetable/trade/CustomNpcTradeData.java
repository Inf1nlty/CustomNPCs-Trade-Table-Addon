package com.inf1nlty.customnpcstradetable.trade;

import com.inf1nlty.customnpcstradetable.CustomNpcsTradeTableMod;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.ForgeRegistries;
import noppes.npcs.util.NBTJsonUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

public final class CustomNpcTradeData {

    private static final Logger LOGGER = LoggerFactory.getLogger(CustomNpcsTradeTableMod.MODID);
    private static final ResourceLocation TRADE_TABLE_ID = ResourceLocation.fromNamespaceAndPath(CustomNpcsTradeTableMod.MODID, "trade_table");
    private static final ResourceLocation SUPPLY_LIST_ID = ResourceLocation.fromNamespaceAndPath(CustomNpcsTradeTableMod.MODID, "supply_list");
    private static final int NPC_TRADE_SLOTS = 18;
    private static final int NPC_CURRENCY_TWO_OFFSET = 18;

    private static Map<String, MerchantTradeList> merchants = Map.of();
    private static Map<String, MerchantTradeList> merchantsByName = Map.of();

    public static void reloadAndClean() {
        Path clonesRoot = clonesRoot();
        if (!Files.isDirectory(clonesRoot)) {
            merchants = Map.of();
            merchantsByName = Map.of();
            LOGGER.info("CustomNPCs clones directory was not found: {}", clonesRoot);
            return;
        }

        int cleaned = 0;
        for (Path file : cloneFiles(clonesRoot)) {
            try {
                CompoundTag tag = readNpcTag(file);
                if (removeAddonUtilityTrades(tag)) {
                    writeNpcTag(file, tag);
                    cleaned++;
                }
            } catch (Exception exception) {
                LOGGER.warn("Failed to clean CustomNPCs trader file {}", file, exception);
            }
        }

        reload();
        if (cleaned > 0) {
            LOGGER.info("Removed add-on utility trades from {} CustomNPCs clone files", cleaned);
        }
    }

    public static void reload() {
        Path clonesRoot = clonesRoot();
        if (!Files.isDirectory(clonesRoot)) {
            merchants = Map.of();
            merchantsByName = Map.of();
            LOGGER.info("CustomNPCs clones directory was not found: {}", clonesRoot);
            return;
        }

        Map<String, MerchantTradeList> loaded = new LinkedHashMap<>();
        Map<String, MerchantTradeList> byName = new HashMap<>();

        for (Path file : cloneFiles(clonesRoot)) {
            try {
                CompoundTag tag = readNpcTag(file);
                Optional<MerchantTradeList> merchant = parseMerchant(clonesRoot, file, tag);
                merchant.ifPresent(value -> {
                    loaded.put(value.id(), value);
                    if (!value.nameKey().isBlank()) {
                        byName.put(value.nameKey(), value);
                    }
                });
            } catch (Exception exception) {
                LOGGER.warn("Failed to read CustomNPCs trader file {}", file, exception);
            }
        }

        merchants = Map.copyOf(loaded);
        merchantsByName = Map.copyOf(byName);
        LOGGER.info("Loaded {} CustomNPCs merchant trade lists", merchants.size());
    }

    public static Optional<MerchantTradeList> getMerchant(String merchantId) {
        return Optional.ofNullable(merchants.get(merchantId));
    }

    public static Optional<MerchantTradeList> findByNpcName(String npcName) {
        if (npcName == null || npcName.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(merchantsByName.get(npcName));
    }

    private static Optional<MerchantTradeList> parseMerchant(Path clonesRoot, Path file, CompoundTag tag) {
        if (!tag.contains("TraderSold") || !tag.contains("TraderCurrency")) {
            return Optional.empty();
        }

        Map<Integer, ItemStack> sold = readInventory(tag.getCompound("TraderSold"));
        Map<Integer, ItemStack> currency = readInventory(tag.getCompound("TraderCurrency"));
        List<TradeOffer> offers = new ArrayList<>();

        for (int slot = 0; slot < NPC_TRADE_SLOTS; slot++) {
            ItemStack result = sold.getOrDefault(slot, ItemStack.EMPTY);
            if (result.isEmpty() || isAddonUtilityItem(result)) {
                continue;
            }

            ItemStack costOne = currency.getOrDefault(slot, ItemStack.EMPTY);
            ItemStack costTwo = currency.getOrDefault(slot + NPC_CURRENCY_TWO_OFFSET, ItemStack.EMPTY);
            if (costOne.isEmpty() && !costTwo.isEmpty()) {
                costOne = costTwo;
                costTwo = ItemStack.EMPTY;
            }
            offers.add(new TradeOffer(slot, costOne.copy(), costTwo.copy(), result.copy()));
        }

        if (offers.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(new MerchantTradeList(merchantId(clonesRoot, file), tag.getString("Name"), List.copyOf(offers)));
    }

    private static boolean removeAddonUtilityTrades(CompoundTag tag) {
        if (!tag.contains("TraderSold") || !tag.contains("TraderCurrency")) {
            return false;
        }

        List<Integer> utilitySlots = addonUtilitySlots(tag.getCompound("TraderSold"));
        if (utilitySlots.isEmpty()) {
            return false;
        }

        ListTag sold = getInventoryList(tag.getCompound("TraderSold"));
        ListTag currency = getInventoryList(tag.getCompound("TraderCurrency"));
        for (int slot : utilitySlots) {
            removeSlot(sold, slot);
            removeSlot(currency, slot);
            removeSlot(currency, slot + NPC_CURRENCY_TWO_OFFSET);
        }
        return true;
    }

    private static List<Integer> addonUtilitySlots(CompoundTag soldTag) {
        List<Integer> slots = new ArrayList<>();
        for (Tag tag : getInventoryList(soldTag)) {
            if (!(tag instanceof CompoundTag compound) || !compound.contains("Slot")) {
                continue;
            }

            ItemStack stack = ItemStack.of(compound.copy());
            if (!stack.isEmpty() && isAddonUtilityItem(stack)) {
                slots.add(compound.getByte("Slot") & 255);
            }
        }
        return slots;
    }

    private static void removeSlot(ListTag list, int slot) {
        for (int index = list.size() - 1; index >= 0; index--) {
            Tag tag = list.get(index);
            if (tag instanceof CompoundTag compound && compound.contains("Slot")
                    && (compound.getByte("Slot") & 255) == slot) {
                list.remove(index);
            }
        }
    }

    private static Map<Integer, ItemStack> readInventory(CompoundTag inventoryTag) {
        Map<Integer, ItemStack> stacks = new HashMap<>();
        ListTag list = getInventoryList(inventoryTag);
        for (Tag tag : list) {
            if (!(tag instanceof CompoundTag compound) || !compound.contains("Slot")) {
                continue;
            }
            ItemStack stack = ItemStack.of(compound.copy());
            if (!stack.isEmpty()) {
                stacks.put(compound.getByte("Slot") & 255, stack);
            }
        }
        return stacks;
    }

    private static ListTag getInventoryList(CompoundTag inventoryTag) {
        if (!inventoryTag.contains("NpcMiscInv", Tag.TAG_LIST)) {
            inventoryTag.put("NpcMiscInv", new ListTag());
        }
        return inventoryTag.getList("NpcMiscInv", Tag.TAG_COMPOUND);
    }

    private static boolean isAddonUtilityItem(ItemStack stack) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return TRADE_TABLE_ID.equals(id) || SUPPLY_LIST_ID.equals(id);
    }

    private static Path clonesRoot() {
        return FMLPaths.GAMEDIR.get().resolve("customnpcs").resolve("clones");
    }

    private static List<Path> cloneFiles(Path clonesRoot) {
        if (!Files.isDirectory(clonesRoot)) {
            return List.of();
        }

        try (Stream<Path> stream = Files.walk(clonesRoot)) {
            return stream.filter(path -> Files.isRegularFile(path) && path.getFileName().toString().endsWith(".json"))
                    .sorted(Comparator.comparing(Path::toString))
                    .toList();
        } catch (IOException exception) {
            LOGGER.warn("Failed to list CustomNPCs clone files in {}", clonesRoot, exception);
            return List.of();
        }
    }

    private static String merchantId(Path clonesRoot, Path file) {
        return clonesRoot.relativize(file).toString().replace('\\', '/');
    }

    private static CompoundTag readNpcTag(Path file) throws Exception {
        return NBTJsonUtil.LoadFile(file.toFile());
    }

    private static void writeNpcTag(Path file, CompoundTag tag) throws Exception {
        NBTJsonUtil.SaveFile(file.toFile(), tag);
    }

}
