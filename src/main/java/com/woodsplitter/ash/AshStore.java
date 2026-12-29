package com.woodsplitter.ash;

import net.minecraft.world.level.block.entity.BlockEntity;

/** Ash storage of a furnace, smoker, campfire or stove. Stored in the block entity data. */
public final class AshStore {
    public static final int MAX_ASH = 64;
    private static final String ASH_TAG = "wsAsh";

    private AshStore() {
    }

    public static int getAsh(BlockEntity blockEntity) {
        return blockEntity.getPersistentData().getInt(ASH_TAG);
    }

    public static void setAsh(BlockEntity blockEntity, int amount) {
        blockEntity.getPersistentData().putInt(ASH_TAG, Math.max(0, Math.min(MAX_ASH, amount)));
        blockEntity.setChanged();
    }

    public static int addAsh(BlockEntity blockEntity, int amount) {
        int ash = Math.min(MAX_ASH, getAsh(blockEntity) + amount);
        setAsh(blockEntity, ash);
        return ash;
    }

    public static boolean isFull(BlockEntity blockEntity) {
        return getAsh(blockEntity) >= MAX_ASH;
    }
}
