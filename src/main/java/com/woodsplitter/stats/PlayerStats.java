package com.woodsplitter.stats;

import net.minecraft.advancements.Advancement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Per-player counters of splitting work and advancement awards. */
public final class PlayerStats {
    private static final String TAG_CHOPS = "wsStatChops";
    private static final String TAG_CHUNKS = "wsStatChunks";
    private static final String TAG_TREES = "wsStatTrees";

    private PlayerStats() {
    }

    /** Counts one successful split that gave the given number of chunks. */
    public static void onSplit(ServerLevel level, ServerPlayer player, int chunks) {
        var data = player.getPersistentData();
        int chops = data.getInt(TAG_CHOPS) + 1;
        data.putInt(TAG_CHOPS, chops);
        onChunks(level, player, chunks);
        if (chops == 1) {
            award(level, player, "first_split", "split");
        }
    }

    /** Counts chunks obtained without a split of their own, for example from a felled tree. */
    public static void onChunks(ServerLevel level, ServerPlayer player, int chunks) {
        var data = player.getPersistentData();
        int total = data.getInt(TAG_CHUNKS) + chunks;
        data.putInt(TAG_CHUNKS, total);
        if (total >= 100) {
            award(level, player, "hundred_chunks", "chunks");
        }
    }

    public static void onTreeFelled(ServerPlayer player) {
        var data = player.getPersistentData();
        data.putInt(TAG_TREES, data.getInt(TAG_TREES) + 1);
    }

    public static int chops(ServerPlayer player) {
        return player.getPersistentData().getInt(TAG_CHOPS);
    }

    public static int chunks(ServerPlayer player) {
        return player.getPersistentData().getInt(TAG_CHUNKS);
    }

    public static int trees(ServerPlayer player) {
        return player.getPersistentData().getInt(TAG_TREES);
    }

    public static void award(ServerLevel level, ServerPlayer player, String path, String criterion) {
        Advancement advancement = level.getServer().getAdvancements()
                .getAdvancement(new ResourceLocation("woodsplitter", path));
        if (advancement != null) {
            player.getAdvancements().award(advancement, criterion);
        }
    }
}
