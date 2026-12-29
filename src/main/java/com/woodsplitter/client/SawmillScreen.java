package com.woodsplitter.client;

import com.woodsplitter.block.SawmillBlockEntity;
import com.woodsplitter.menu.SawmillMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class SawmillScreen extends AbstractContainerScreen<SawmillMenu> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation("woodsplitter", "textures/gui/sawmill.png");
    private static final int ARROW_X = 79;
    private static final int ARROW_Y = 35;

    public SawmillScreen(SawmillMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        guiGraphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        int progress = this.menu.getProgress(0);
        if (progress > 0) {
            int width = Math.max(1, (int) (24.0F * progress / SawmillBlockEntity.SAW_TIME));
            guiGraphics.blit(TEXTURE, this.leftPos + ARROW_X, this.topPos + ARROW_Y,
                    176, 14, width, 16);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0x404040, false);
        guiGraphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX,
                this.inventoryLabelY, 0x404040, false);
    }
}
