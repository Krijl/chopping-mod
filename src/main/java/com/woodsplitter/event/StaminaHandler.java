package com.woodsplitter.event;

import com.woodsplitter.stamina.StaminaManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class StaminaHandler {
    private StaminaHandler() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (event.player instanceof ServerPlayer player
                && !player.isCreative() && !player.isSpectator()) {
            // Creative and spectator players have no stamina bar and no stamina limits.
            StaminaManager.tick(player);
        }
    }
}
