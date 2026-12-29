package com.woodsplitter.block;

import com.woodsplitter.menu.SawmillMenu;
import com.woodsplitter.registry.ModBlockEntities;
import com.woodsplitter.wood.WoodSpecies;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Sawmill: turns one log at a time into planks, one input and one output, without fuel. */
public class SawmillBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    public static final int SIZE = 2;
    public static final int INPUT_SLOTS = 1;
    public static final int OUTPUT_START = 1;
    public static final int SAW_TIME = 40;
    public static final int PLANKS_PER_LOG = 6;

    private static final int[] SLOTS_UP = {0};
    private static final int[] SLOTS_DOWN = {1};
    private static final int[] SLOTS_SIDE = {0};

    private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private final int[] progress = new int[INPUT_SLOTS];

    public SawmillBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SAWMILL.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SawmillBlockEntity sawmill) {
        boolean changed = false;
        for (int i = 0; i < INPUT_SLOTS; i++) {
            ItemStack in = sawmill.items.get(i);
            Block planks = in.isEmpty() ? null : planksFor(in);
            if (planks == null) {
                sawmill.progress[i] = 0;
                continue;
            }
            ItemStack result = new ItemStack(planks.asItem(), PLANKS_PER_LOG);
            if (!sawmill.canAccept(i, result)) {
                continue;
            }
            sawmill.progress[i]++;
            if (sawmill.progress[i] >= SAW_TIME) {
                sawmill.progress[i] = 0;
                in.shrink(1);
                sawmill.addResult(i, result);
                changed = true;
            }
        }
        if (changed) {
            sawmill.setChanged();
        }
    }

    /** Planks block for a log stack, or null if the stack is not a log. */
    public static Block planksFor(ItemStack stack) {
        if (!stack.is(ItemTags.LOGS) || !(stack.getItem() instanceof BlockItem blockItem)) {
            return null;
        }
        return planksFor(blockItem.getBlock());
    }

    public static Block planksFor(Block log) {
        WoodSpecies species = WoodSpecies.fromBlock(log);
        if (species != null) {
            return species.getPlanks();
        }
        if (log == Blocks.CRIMSON_STEM || log == Blocks.CRIMSON_HYPHAE
                || log == Blocks.STRIPPED_CRIMSON_STEM || log == Blocks.STRIPPED_CRIMSON_HYPHAE) {
            return Blocks.CRIMSON_PLANKS;
        }
        if (log == Blocks.WARPED_STEM || log == Blocks.WARPED_HYPHAE
                || log == Blocks.STRIPPED_WARPED_STEM || log == Blocks.STRIPPED_WARPED_HYPHAE) {
            return Blocks.WARPED_PLANKS;
        }
        return Blocks.OAK_PLANKS;
    }

    private boolean canAccept(int inputSlot, ItemStack result) {
        ItemStack out = items.get(OUTPUT_START + inputSlot);
        if (out.isEmpty()) {
            return true;
        }
        return ItemStack.isSameItemSameTags(out, result)
                && out.getCount() + result.getCount() <= out.getMaxStackSize();
    }

    private void addResult(int inputSlot, ItemStack result) {
        int slot = OUTPUT_START + inputSlot;
        ItemStack out = items.get(slot);
        if (out.isEmpty()) {
            items.set(slot, result.copy());
        } else {
            out.grow(result.getCount());
        }
    }

    public ContainerData createDataAccess() {
        return new ContainerData() {
            @Override
            public int get(int index) {
                return index >= 0 && index < INPUT_SLOTS ? progress[index] : 0;
            }

            @Override
            public void set(int index, int value) {
                if (index >= 0 && index < INPUT_SLOTS) {
                    progress[index] = value;
                }
            }

            @Override
            public int getCount() {
                return INPUT_SLOTS;
            }
        };
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.woodsplitter.sawmill");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new SawmillMenu(id, inventory, this);
    }

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack result = ContainerHelper.removeItem(items, slot, amount);
        if (!result.isEmpty()) {
            setChanged();
        }
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        setChanged();
    }

    @Override
    public void clearContent() {
        items.clear();
        setChanged();
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot < INPUT_SLOTS && stack.is(ItemTags.LOGS) && planksFor(stack) != null;
    }

    @Override
    public boolean stillValid(Player player) {
        return level != null && level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D,
                worldPosition.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        if (side == Direction.UP) {
            return SLOTS_UP;
        }
        if (side == Direction.DOWN) {
            return SLOTS_DOWN;
        }
        return SLOTS_SIDE;
    }

    @Override
    public boolean canPlaceItemThroughFace(int index, ItemStack stack, Direction direction) {
        return direction != Direction.DOWN && canPlaceItem(index, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
        return direction == Direction.DOWN && index >= OUTPUT_START;
    }

    /** Removes all items from the sawmill, for dropping on break. */
    public java.util.List<ItemStack> removeAllItems() {
        java.util.List<ItemStack> list = new java.util.ArrayList<>();
        for (int i = 0; i < SIZE; i++) {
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
        ContainerHelper.saveAllItems(tag, items);
        tag.putIntArray("Progress", progress);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items);
        int[] saved = tag.getIntArray("Progress");
        for (int i = 0; i < INPUT_SLOTS; i++) {
            progress[i] = i < saved.length ? saved[i] : 0;
        }
    }
}
