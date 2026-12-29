package com.woodsplitter.registry;

import com.woodsplitter.WoodsplitterMod;
import com.woodsplitter.wood.WoodSpecies;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, WoodsplitterMod.MODID);

    public static final RegistryObject<CreativeModeTab> WOODSPLITTER = TABS.register("woodsplitter",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.woodsplitter"))
                    .icon(() -> new ItemStack(ModItems.SPLITTING_AXE.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModBlocks.CHOPPING_BLOCK_ITEM.get());
                        output.accept(ModBlocks.BARK_BLOCK_ITEM.get());
                        output.accept(ModItems.STONE_SPLITTING_AXE.get());
                        output.accept(ModItems.COPPER_SPLITTING_AXE.get());
                        output.accept(ModItems.SPLITTING_AXE.get());
                        output.accept(ModItems.DIAMOND_SPLITTING_AXE.get());
                        output.accept(ModItems.NETHERITE_SPLITTING_AXE.get());
                        output.accept(ModItems.LOG_HALF.get());
                        output.accept(ModItems.FIREWOOD.get());
                        output.accept(ModItems.CHIPS.get());
                        output.accept(ModItems.BARK.get());
                        output.accept(ModItems.ASH.get());
                        output.accept(ModBlocks.WOODPILE_ITEM.get());
                        output.accept(ModBlocks.SAWMILL_ITEM.get());
                        output.accept(ModBlocks.STOVE_ITEM.get());
                        for (WoodSpecies species : WoodSpecies.values()) {
                            output.accept(ModItems.WOOD_CHUNKS.get(species).get());
                            output.accept(ModItems.WOOD_FIREWOOD.get(species).get());
                            output.accept(ModItems.WOOD_BARK.get(species).get());
                            output.accept(ModBlocks.WOOD_BARK_BLOCK_ITEMS.get(species).get());
                        }
                    })
                    .build());

    private ModCreativeTabs() {
    }

    public static void register(IEventBus bus) {
        TABS.register(bus);
    }
}
