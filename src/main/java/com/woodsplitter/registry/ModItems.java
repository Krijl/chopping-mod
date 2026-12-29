package com.woodsplitter.registry;

import com.woodsplitter.WoodsplitterMod;
import com.woodsplitter.item.ModTiers;
import com.woodsplitter.item.SplittingAxeItem;
import com.woodsplitter.wood.WoodSpecies;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tiers;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, WoodsplitterMod.MODID);

    public static final RegistryObject<Item> STONE_SPLITTING_AXE = ITEMS.register("stone_splitting_axe",
            () -> new SplittingAxeItem(Tiers.STONE, 7.0F, -3.2F, new Item.Properties()));

    public static final RegistryObject<Item> COPPER_SPLITTING_AXE = ITEMS.register("copper_splitting_axe",
            () -> new SplittingAxeItem(ModTiers.COPPER, 6.0F, -3.1F, new Item.Properties()));

    public static final RegistryObject<Item> SPLITTING_AXE = ITEMS.register("splitting_axe",
            () -> new SplittingAxeItem(Tiers.IRON, 6.0F, -3.1F, new Item.Properties()));

    public static final RegistryObject<Item> DIAMOND_SPLITTING_AXE = ITEMS.register("diamond_splitting_axe",
            () -> new SplittingAxeItem(Tiers.DIAMOND, 5.0F, -3.0F, new Item.Properties()));

    public static final RegistryObject<Item> NETHERITE_SPLITTING_AXE = ITEMS.register("netherite_splitting_axe",
            () -> new SplittingAxeItem(Tiers.NETHERITE, 5.0F, -3.0F, new Item.Properties().fireResistant()));

    public static final RegistryObject<Item> LOG_HALF = ITEMS.register("log_half",
            () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> FIREWOOD = ITEMS.register("firewood",
            () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> CHIPS = ITEMS.register("chips",
            () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> BARK = ITEMS.register("bark",
            () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> ASH = ITEMS.register("ash",
            () -> new com.woodsplitter.item.AshItem(new Item.Properties()));

    /** Log chunks and firewood for each vanilla wood species. */
    public static final Map<WoodSpecies, RegistryObject<Item>> WOOD_CHUNKS = new EnumMap<>(WoodSpecies.class);
    public static final Map<WoodSpecies, RegistryObject<Item>> WOOD_FIREWOOD = new EnumMap<>(WoodSpecies.class);
    public static final Map<WoodSpecies, RegistryObject<Item>> WOOD_BARK = new EnumMap<>(WoodSpecies.class);

    static {
        for (WoodSpecies species : WoodSpecies.values()) {
            WOOD_CHUNKS.put(species, ITEMS.register("log_half_" + species.getId(),
                    () -> new Item(new Item.Properties())));
            WOOD_FIREWOOD.put(species, ITEMS.register("firewood_" + species.getId(),
                    () -> new Item(new Item.Properties())));
            WOOD_BARK.put(species, ITEMS.register("bark_" + species.getId(),
                    () -> new Item(new Item.Properties())));
        }
    }

    private ModItems() {
    }

    /** Stack of chunks of the given species. A null species gives the generic chunk. */
    public static ItemStack chunkStack(WoodSpecies species, int count) {
        Item item = species == null ? LOG_HALF.get() : WOOD_CHUNKS.get(species).get();
        return new ItemStack(item, count);
    }

    public static Item firewoodItem(WoodSpecies species) {
        return species == null ? FIREWOOD.get() : WOOD_FIREWOOD.get(species).get();
    }

    /** Stack of bark of the given species. A null species gives the generic bark. */
    public static ItemStack barkStack(WoodSpecies species, int count) {
        Item item = species == null ? BARK.get() : WOOD_BARK.get(species).get();
        return new ItemStack(item, count);
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }
}
