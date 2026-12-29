package com.woodsplitter.registry;

import com.woodsplitter.WoodsplitterMod;
import com.woodsplitter.block.ChoppingBlock;
import com.woodsplitter.block.SawmillBlock;
import com.woodsplitter.block.StoveBlock;
import com.woodsplitter.block.WoodpileBlock;
import com.woodsplitter.wood.WoodSpecies;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, WoodsplitterMod.MODID);

    public static final RegistryObject<Block> CHOPPING_BLOCK = BLOCKS.register("chopping_block",
            () -> new ChoppingBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)));

    public static final RegistryObject<Item> CHOPPING_BLOCK_ITEM = ModItems.ITEMS.register("chopping_block",
            () -> new BlockItem(CHOPPING_BLOCK.get(), new Item.Properties()));

    public static final RegistryObject<Block> BARK_BLOCK = BLOCKS.register("bark_block",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(1.0F)
                    .sound(SoundType.WOOD)));

    public static final RegistryObject<Item> BARK_BLOCK_ITEM = ModItems.ITEMS.register("bark_block",
            () -> new BlockItem(BARK_BLOCK.get(), new Item.Properties()));

    /** Bark block for each vanilla wood species. */
    public static final Map<WoodSpecies, RegistryObject<Block>> WOOD_BARK_BLOCKS = new EnumMap<>(WoodSpecies.class);
    public static final Map<WoodSpecies, RegistryObject<Item>> WOOD_BARK_BLOCK_ITEMS = new EnumMap<>(WoodSpecies.class);

    static {
        for (WoodSpecies species : WoodSpecies.values()) {
            RegistryObject<Block> block = BLOCKS.register("bark_block_" + species.getId(),
                    () -> new Block(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.WOOD)
                            .strength(1.0F)
                            .sound(SoundType.WOOD)));
            WOOD_BARK_BLOCKS.put(species, block);
            WOOD_BARK_BLOCK_ITEMS.put(species, ModItems.ITEMS.register("bark_block_" + species.getId(),
                    () -> new BlockItem(block.get(), new Item.Properties())));
        }
    }

    public static final RegistryObject<Block> WOODPILE = BLOCKS.register("woodpile",
            () -> new WoodpileBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)));

    public static final RegistryObject<Item> WOODPILE_ITEM = ModItems.ITEMS.register("woodpile",
            () -> new BlockItem(WOODPILE.get(), new Item.Properties()));

    public static final RegistryObject<Block> SAWMILL = BLOCKS.register("sawmill",
            () -> new SawmillBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.5F)
                    .sound(SoundType.WOOD)));

    public static final RegistryObject<Item> SAWMILL_ITEM = ModItems.ITEMS.register("sawmill",
            () -> new BlockItem(SAWMILL.get(), new Item.Properties()));

    public static final RegistryObject<Block> STOVE = BLOCKS.register("stove",
            () -> new StoveBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5F)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> state.getValue(StoveBlock.LIT) ? 13 : 0)));

    public static final RegistryObject<Item> STOVE_ITEM = ModItems.ITEMS.register("stove",
            () -> new BlockItem(STOVE.get(), new Item.Properties()));

    private ModBlocks() {
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
    }
}
