package com.woodsplitter.block;

import com.woodsplitter.registry.ModBlockEntities;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Storage of chunks and firewood. */
public class WoodpileBlockEntity extends BlockEntity {
    public static final int SLOTS = 18;
    private static final String TAG_ITEMS = "Items";

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);

    public WoodpileBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WOODPILE.get(), pos, state);
    }

    /** Adds as much of the stack as fits. Returns the left-over stack. */
    public ItemStack addFuel(ItemStack stack) {
        ItemStack left = stack.copy();
        for (int i = 0; i < SLOTS && !left.isEmpty(); i++) {
            ItemStack slot = items.get(i);
            if (slot.isEmpty()) {
                int move = Math.min(left.getCount(), left.getMaxStackSize());
                items.set(i, left.split(move));
            } else if (ItemStack.isSameItemSameTags(slot, left) && slot.getCount() < slot.getMaxStackSize()) {
                int room = Math.min(slot.getMaxStackSize() - slot.getCount(), left.getCount());
                slot.grow(room);
                left.shrink(room);
            }
        }
        setChanged();
        return left;
    }

    /** Removes the last filled stack, or an empty stack when the pile is empty. */
    public ItemStack takeStack() {
        for (int i = SLOTS - 1; i >= 0; i--) {
            ItemStack slot = items.get(i);
            if (!slot.isEmpty()) {
                items.set(i, ItemStack.EMPTY);
                setChanged();
                return slot;
            }
        }
        return ItemStack.EMPTY;
    }

    public int getStoredCount() {
        int count = 0;
        for (ItemStack stack : items) {
            count += stack.getCount();
        }
        return count;
    }

    public List<ItemStack> removeAll() {
        List<ItemStack> list = new ArrayList<>();
        for (int i = 0; i < SLOTS; i++) {
            if (!items.get(i).isEmpty()) {
                list.add(items.get(i));
                items.set(i, ItemStack.EMPTY);
            }
        }
        setChanged();
        return list;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        CompoundTag list = new CompoundTag();
        for (int i = 0; i < SLOTS; i++) {
            if (!items.get(i).isEmpty()) {
                list.put(Integer.toString(i), items.get(i).save(new CompoundTag()));
            }
        }
        tag.put(TAG_ITEMS, list);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        for (int i = 0; i < SLOTS; i++) {
            items.set(i, ItemStack.EMPTY);
        }
        CompoundTag list = tag.getCompound(TAG_ITEMS);
        for (int i = 0; i < SLOTS; i++) {
            String key = Integer.toString(i);
            if (list.contains(key)) {
                items.set(i, ItemStack.of(list.getCompound(key)));
            }
        }
    }
}
