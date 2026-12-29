package com.woodsplitter.event;

import com.woodsplitter.config.ModConfig;
import com.woodsplitter.registry.ModBlocks;
import com.woodsplitter.registry.ModItems;
import com.woodsplitter.wood.WoodSpecies;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FuelHandler {
    private FuelHandler() {
    }

    /** True for our chunks and firewood of any species. */
    public static boolean isOurFuel(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.is(ModItems.LOG_HALF.get()) || stack.is(ModItems.FIREWOOD.get())
                || stack.is(ModItems.BARK.get()) || stack.is(ModBlocks.BARK_BLOCK_ITEM.get())) {
            return true;
        }
        for (WoodSpecies species : WoodSpecies.values()) {
            if (stack.is(ModItems.WOOD_CHUNKS.get(species).get())
                    || stack.is(ModItems.WOOD_FIREWOOD.get(species).get())
                    || stack.is(ModItems.WOOD_BARK.get(species).get())
                    || stack.is(ModBlocks.WOOD_BARK_BLOCK_ITEMS.get(species).get())) {
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void onFuelBurnTime(FurnaceFuelBurnTimeEvent event) {
        ItemStack stack = event.getItemStack();
        int chunkTicks = ModConfig.CHUNK_BURN_TICKS.get();
        int firewoodTicks = ModConfig.FIREWOOD_BURN_TICKS.get();
        int coniferousTicks = ModConfig.CONIFEROUS_FIREWOOD_BURN_TICKS.get();
        int barkTicks = ModConfig.BARK_BURN_TICKS.get();
        int barkBlockTicks = ModConfig.BARK_BLOCK_BURN_TICKS.get();

        if (stack.is(ModItems.BARK.get())) {
            event.setBurnTime(barkTicks);
            return;
        }
        if (stack.is(ModBlocks.BARK_BLOCK_ITEM.get())) {
            event.setBurnTime(barkBlockTicks);
            return;
        }

        if (stack.is(ModItems.LOG_HALF.get())) {
            event.setBurnTime(chunkTicks);
            return;
        }
        if (stack.is(ModItems.FIREWOOD.get())) {
            event.setBurnTime(firewoodTicks);
            return;
        }
        for (WoodSpecies species : WoodSpecies.values()) {
            if (stack.is(ModItems.WOOD_CHUNKS.get(species).get())) {
                event.setBurnTime(chunkTicks);
                return;
            }
            if (stack.is(ModItems.WOOD_FIREWOOD.get(species).get())) {
                event.setBurnTime(species.isConiferous() ? coniferousTicks : firewoodTicks);
                return;
            }
            if (stack.is(ModItems.WOOD_BARK.get(species).get())) {
                event.setBurnTime(barkTicks);
                return;
            }
            if (stack.is(ModBlocks.WOOD_BARK_BLOCK_ITEMS.get(species).get())) {
                event.setBurnTime(barkBlockTicks);
                return;
            }
        }
        // Vanilla wood is no longer fuel: only chunks and firewood burn.
        if (stack.is(ItemTags.LOGS) || stack.is(ItemTags.PLANKS)
                || stack.is(ItemTags.WOODEN_STAIRS) || stack.is(ItemTags.WOODEN_SLABS)
                || stack.is(ItemTags.WOODEN_FENCES) || stack.is(ItemTags.FENCE_GATES)
                || stack.is(ItemTags.WOODEN_DOORS) || stack.is(ItemTags.WOODEN_TRAPDOORS)
                || stack.is(ItemTags.WOODEN_PRESSURE_PLATES) || stack.is(ItemTags.WOODEN_BUTTONS)
                || stack.is(ItemTags.BOATS) || stack.is(ItemTags.CHEST_BOATS)
                || stack.is(Items.STICK) || stack.is(Items.BOWL) || stack.is(Items.LADDER)) {
            event.setBurnTime(0);
        }
    }
}
