package com.woodsplitter.wood;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Vanilla wood species that have their own log chunks, firewood and planks. */
public enum WoodSpecies {
    OAK("oak", false, Blocks.OAK_PLANKS, Blocks.OAK_LOG, Blocks.OAK_WOOD, Blocks.STRIPPED_OAK_LOG, Blocks.STRIPPED_OAK_WOOD),
    SPRUCE("spruce", true, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_LOG, Blocks.SPRUCE_WOOD, Blocks.STRIPPED_SPRUCE_LOG, Blocks.STRIPPED_SPRUCE_WOOD),
    BIRCH("birch", false, Blocks.BIRCH_PLANKS, Blocks.BIRCH_LOG, Blocks.BIRCH_WOOD, Blocks.STRIPPED_BIRCH_LOG, Blocks.STRIPPED_BIRCH_WOOD),
    JUNGLE("jungle", false, Blocks.JUNGLE_PLANKS, Blocks.JUNGLE_LOG, Blocks.JUNGLE_WOOD, Blocks.STRIPPED_JUNGLE_LOG, Blocks.STRIPPED_JUNGLE_WOOD),
    ACACIA("acacia", false, Blocks.ACACIA_PLANKS, Blocks.ACACIA_LOG, Blocks.ACACIA_WOOD, Blocks.STRIPPED_ACACIA_LOG, Blocks.STRIPPED_ACACIA_WOOD),
    DARK_OAK("dark_oak", false, Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_LOG, Blocks.DARK_OAK_WOOD, Blocks.STRIPPED_DARK_OAK_LOG, Blocks.STRIPPED_DARK_OAK_WOOD),
    MANGROVE("mangrove", false, Blocks.MANGROVE_PLANKS, Blocks.MANGROVE_LOG, Blocks.MANGROVE_WOOD, Blocks.STRIPPED_MANGROVE_LOG, Blocks.STRIPPED_MANGROVE_WOOD),
    CHERRY("cherry", false, Blocks.CHERRY_PLANKS, Blocks.CHERRY_LOG, Blocks.CHERRY_WOOD, Blocks.STRIPPED_CHERRY_LOG, Blocks.STRIPPED_CHERRY_WOOD);

    private final String id;
    private final boolean coniferous;
    private final Block planks;
    private final Block[] logs;

    WoodSpecies(String id, boolean coniferous, Block planks, Block... logs) {
        this.id = id;
        this.coniferous = coniferous;
        this.planks = planks;
        this.logs = logs;
    }

    public String getId() {
        return id;
    }

    /** Resinous wood (spruce): firewood from it burns longer. */
    public boolean isConiferous() {
        return coniferous;
    }

    public Block getPlanks() {
        return planks;
    }

    /** Species of a log block, or null for stems and wood from other mods. */
    public static WoodSpecies fromBlock(Block block) {
        for (WoodSpecies species : values()) {
            for (Block log : species.logs) {
                if (log == block) {
                    return species;
                }
            }
        }
        return null;
    }
}
