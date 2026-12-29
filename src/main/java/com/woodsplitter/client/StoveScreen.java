package com.woodsplitter.client;

import com.woodsplitter.block.StoveBlockEntity;
import com.woodsplitter.menu.StoveMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class StoveScreen extends AbstractContainerScreen<StoveMenu> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation("woodsplitter", "textures/gui/stove.png");
    private static final int ARROW_X = 66;
    private static final int ARROW_Y = 14;
    private static final int FLAME_X = 74;
    private static final int FLAME_Y = 75;

    public StoveScreen(StoveMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 188;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        guiGraphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        for (int i = 0; i < StoveBlockEntity.INPUT_SLOTS; i++) {
            int progress = this.menu.getProgress(i);
            if (progress > 0) {
                int width = Math.max(1, (int) (24.0F * progress / StoveBlockEntity.COOK_TIME));
                guiGraphics.blit(TEXTURE, this.leftPos + ARROW_X, this.topPos + ARROW_Y + 18 * i,
                        176, 14, width, 16);
            }
        }

        if (this.menu.isLit()) {
            int duration = this.menu.getLitDuration();
            int lit = duration > 0
                    ? 13 - (int) (13.0F * this.menu.getLitTime() / duration) : 13;
            lit = Math.max(0, Math.min(13, lit));
            // The flame burns down from the top as the fuel runs out.
            guiGraphics.blit(TEXTURE, this.leftPos + FLAME_X, this.topPos + FLAME_Y + lit,
                    176, lit, 14, 14 - lit);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0x404040, false);
        guiGraphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX,
                this.inventoryLabelY, 0x404040, false);
    }
}
