package com.woodsplitter.stamina;

import com.woodsplitter.network.ModNetwork;
import com.woodsplitter.network.StaminaSyncPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/**
 * Server-side stamina logic. Stamina lives in the player's persistent data.
 */
public final class StaminaManager {
    public static final float MAX = 100.0F;
    /** Stamina spent per tick while sprinting. */
    public static final float SPRINT_DRAIN = 0.1F;
    /** Stamina regained per tick while resting. */
    public static final float REGEN = 0.5F;
    /** Time (ticks) without sprint or chop after stamina hits zero. */
    public static final int LOCK_TICKS = 80;
    /** Stamina cost of one swing on a chopping block. */
    public static final float CHOP_COST_BLOCK = 5.0F;
    /** Stamina cost of one swing on a log on the ground. */
    public static final float CHOP_COST_GROUND = 10.0F;

    private static final String TAG_STAMINA = "wsStamina";
    private static final String TAG_LOCK_UNTIL = "wsLockUntil";
    private static final String TAG_LAST_SYNC = "wsLastSync";

    private StaminaManager() {
    }

    public static float get(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(TAG_STAMINA)) {
            return MAX;
        }
        return data.getFloat(TAG_STAMINA);
    }

    public static boolean isLocked(ServerPlayer player, long now) {
        return now < player.getPersistentData().getLong(TAG_LOCK_UNTIL);
    }

    /**
     * Spend stamina for one chop swing. Returns false when the player is too tired to chop.
     */
    public static boolean spendForChop(ServerPlayer player, float amount) {
        long now = player.level().getGameTime();
        if (isLocked(player, now)) {
            sync(player, now);
            return false;
        }
        float stamina = get(player);
        if (stamina <= 0.0F) {
            lock(player, now);
            sync(player, now);
            return false;
        }
        stamina -= amount;
        if (stamina <= 0.0F) {
            stamina = 0.0F;
            lock(player, now);
        }
        set(player, stamina);
        sync(player, now);
        return true;
    }

    /** Run once per server tick for each player. */
    public static void tick(ServerPlayer player) {
        long now = player.level().getGameTime();
        float stamina = get(player);
        if (isLocked(player, now)) {
            // No sprint and no chop while stamina recovers from zero.
            if (player.isSprinting()) {
                player.setSprinting(false);
            }
        } else if (player.isSprinting()) {
            stamina -= SPRINT_DRAIN;
            if (stamina <= 0.0F) {
                stamina = 0.0F;
                lock(player, now);
            }
            set(player, stamina);
        } else if (stamina < MAX) {
            set(player, Math.min(MAX, stamina + REGEN));
        }
        sync(player, now);
    }

    private static void set(ServerPlayer player, float value) {
        player.getPersistentData().putFloat(TAG_STAMINA, Math.max(0.0F, Math.min(MAX, value)));
    }

    private static void lock(ServerPlayer player, long now) {
        player.getPersistentData().putLong(TAG_LOCK_UNTIL, now + LOCK_TICKS);
    }

    /** Send the stamina to the player's client when the shown value or the lock changes. */
    private static void sync(ServerPlayer player, long now) {
        CompoundTag data = player.getPersistentData();
        float stamina = get(player);
        boolean locked = isLocked(player, now);
        int state = Math.round(stamina) + (locked ? 1000 : 0);
        if (data.getInt(TAG_LAST_SYNC) == state) {
            return;
        }
        data.putInt(TAG_LAST_SYNC, state);
        ModNetwork.sendToPlayer(player, new StaminaSyncPacket(stamina, locked));
    }
}
