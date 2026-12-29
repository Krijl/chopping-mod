package com.woodsplitter.menu;

import com.woodsplitter.block.StoveBlockEntity;
import com.woodsplitter.event.FuelHandler;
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

public class StoveMenu extends AbstractContainerMenu {
    private static final int STOVE_SLOTS = StoveBlockEntity.SIZE;

    private final StoveBlockEntity stove;
    private final ContainerData data;

    public StoveMenu(int id, Inventory inventory, FriendlyByteBuf buf) {
        this(id, inventory, resolve(inventory, buf));
    }

    private static StoveBlockEntity resolve(Inventory inventory, FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        BlockEntity be = inventory.player.level().getBlockEntity(pos);
        if (be instanceof StoveBlockEntity found) {
            return found;
        }
        return new StoveBlockEntity(pos, ModBlocks.STOVE.get().defaultBlockState());
    }

    public StoveMenu(int id, Inventory inventory, StoveBlockEntity stove) {
        super(ModMenus.STOVE.get(), id);
        this.stove = stove;
        this.data = stove.createDataAccess();

        for (int i = 0; i < StoveBlockEntity.INPUT_SLOTS; i++) {
            this.addSlot(new Slot(stove, i, 30, 14 + 18 * i) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return !FuelHandler.isOurFuel(stack);
                }
            });
        }
        for (int i = 0; i < StoveBlockEntity.INPUT_SLOTS; i++) {
            this.addSlot(new Slot(stove, StoveBlockEntity.OUTPUT_START + i, 120, 14 + 18 * i) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }
        this.addSlot(new Slot(stove, StoveBlockEntity.FUEL_SLOT, 92, 74) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return FuelHandler.isOurFuel(stack);
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, 9 + row * 9 + col, 8 + col * 18, 106 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, 8 + col * 18, 164));
        }
        this.addDataSlots(this.data);
    }

    public int getLitTime() {
        return data.get(0);
    }

    public int getLitDuration() {
        return data.get(1);
    }

    public int getProgress(int index) {
        return data.get(2 + index);
    }

    public boolean isLit() {
        return data.get(5) > 0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            if (index < STOVE_SLOTS) {
                if (!this.moveItemStackTo(stack, STOVE_SLOTS, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(stack, 0, STOVE_SLOTS, false)) {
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
        return stove.stillValid(player);
    }
}
