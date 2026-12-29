package com.woodsplitter.client;

import com.woodsplitter.stamina.StaminaManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Draws the stamina bar just above the hunger bar. */
public final class StaminaHud {
    private static final int BAR_WIDTH = 81;
    private static final int BAR_HEIGHT = 5;

    private StaminaHud() {
    }

    @SubscribeEvent
    public static void onRenderOverlay(RenderGuiOverlayEvent.Post event) {
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.FOOD_LEVEL.id())) {
            return;
        }
        // No stamina bar in creative and spectator mode.
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.player.isCreative() || minecraft.player.isSpectator()) {
            return;
        }
        float stamina = ClientStamina.stamina;
        boolean locked = ClientStamina.locked;
        if (stamina >= StaminaManager.MAX && !locked) {
            return;
        }
        GuiGraphics graphics = event.getGuiGraphics();
        int screenWidth = event.getWindow().getGuiScaledWidth();
        int screenHeight = event.getWindow().getGuiScaledHeight();
        int x = screenWidth / 2 + 91 - BAR_WIDTH;
        int y = screenHeight - 39 - 10;

        // Border and background.
        graphics.fill(x - 1, y - 1, x + BAR_WIDTH + 1, y + BAR_HEIGHT + 1, 0xFF000000);
        graphics.fill(x, y, x + BAR_WIDTH, y + BAR_HEIGHT, 0xFF3A3A3A);

        float ratio = Math.max(0.0F, Math.min(1.0F, stamina / StaminaManager.MAX));
        int fillWidth = Math.round(BAR_WIDTH * ratio);
        int color;
        if (locked) {
            color = 0xFFB02020;
        } else if (stamina < 25.0F) {
            color = 0xFFD07020;
        } else {
            color = 0xFF4CAF50;
        }
        if (fillWidth > 0) {
            graphics.fill(x, y, x + fillWidth, y + BAR_HEIGHT, color);
        }
    }
}
