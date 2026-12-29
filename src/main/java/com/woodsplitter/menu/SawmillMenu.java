package com.woodsplitter.menu;

import com.woodsplitter.block.SawmillBlockEntity;
import com.woodsplitter.registry.ModBlocks;
import com.woodsplitter.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

public class SawmillMenu extends AbstractContainerMenu {
    private static final int SAWMILL_SLOTS = SawmillBlockEntity.SIZE;

    private final SawmillBlockEntity sawmill;
    private final ContainerData data;

    public SawmillMenu(int id, Inventory inventory, FriendlyByteBuf buf) {
        this(id, inventory, resolve(inventory, buf));
    }

    private static SawmillBlockEntity resolve(Inventory inventory, FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        BlockEntity be = inventory.player.level().getBlockEntity(pos);
        if (be instanceof SawmillBlockEntity found) {
            return found;
        }
        return new SawmillBlockEntity(pos, ModBlocks.SAWMILL.get().defaultBlockState());
    }

    public SawmillMenu(int id, Inventory inventory, SawmillBlockEntity sawmill) {
        super(ModMenus.SAWMILL.get(), id);
        this.sawmill = sawmill;
        this.data = sawmill.createDataAccess();

        this.addSlot(new Slot(sawmill, 0, 56, 35) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return SawmillBlockEntity.planksFor(stack) != null;
            }
        });
        this.addSlot(new Slot(sawmill, SawmillBlockEntity.OUTPUT_START, 116, 35) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, 9 + row * 9 + col, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        }
        this.addDataSlots(this.data);
    }

    public int getProgress(int index) {
        return data.get(index);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            if (index < SAWMILL_SLOTS) {
                if (!this.moveItemStackTo(stack, SAWMILL_SLOTS, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(stack, 0, SawmillBlockEntity.INPUT_SLOTS, false)) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return result;
    }

    @Override
    public boolean stillValid(Player player) {
        return sawmill.stillValid(player);
    }
}
