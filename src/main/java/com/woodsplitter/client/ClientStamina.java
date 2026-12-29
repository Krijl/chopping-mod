package com.woodsplitter.client;

import com.woodsplitter.stamina.StaminaManager;

/** Client copy of the player's stamina, filled by StaminaSyncPacket. */
public final class ClientStamina {
    public static volatile float stamina = StaminaManager.MAX;
    public static volatile boolean locked = false;

    private ClientStamina() {
    }

    public static void set(float value, boolean lockedValue) {
        stamina = value;
        locked = lockedValue;
    }
}
