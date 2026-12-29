package com.woodsplitter.block;

import com.woodsplitter.ash.AshStore;
import com.woodsplitter.event.FuelHandler;
import com.woodsplitter.menu.StoveMenu;
import com.woodsplitter.registry.ModBlockEntities;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;

/** Stove: smelts three items at once and burns only our chunks and firewood. */
public class StoveBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    public static final int SIZE = 7;
    public static final int INPUT_SLOTS = 3;
    public static final int OUTPUT_START = 3;
    public static final int FUEL_SLOT = 6;
    public static final int COOK_TIME = 100;

    private static final int[] SLOTS_UP = {0, 1, 2};
    private static final int[] SLOTS_DOWN = {3, 4, 5};
    private static final int[] SLOTS_SIDE = {0, 1, 2, 6};

    private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private int litTime;
    private int litDuration;
    private boolean burning;
    private final int[] progress = new int[INPUT_SLOTS];

    public StoveBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STOVE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, StoveBlockEntity stove) {
        boolean wasLit = state.hasProperty(StoveBlock.LIT) && state.getValue(StoveBlock.LIT);
        boolean changed = false;
        if (stove.litTime > 0) {
            stove.litTime--;
        }
        boolean ashFull = AshStore.isFull(stove);

        if (stove.litTime <= 0 && !ashFull && stove.hasCookable(level)) {
            ItemStack fuel = stove.items.get(FUEL_SLOT);
            int burn = ForgeHooks.getBurnTime(fuel, RecipeType.SMELTING);
            if (burn > 0) {
                ItemStack remainder = fuel.hasCraftingRemainingItem()
                        ? fuel.getCraftingRemainingItem() : ItemStack.EMPTY;
                fuel.shrink(1);
                if (fuel.isEmpty()) {
                    stove.items.set(FUEL_SLOT, remainder);
                }
                stove.litTime = burn;
                stove.litDuration = burn;
                changed = true;
            }
        }

        boolean cooking = stove.litTime > 0 && !ashFull;
        for (int i = 0; i < INPUT_SLOTS; i++) {
            ItemStack in = stove.items.get(i);
            if (in.isEmpty()) {
                stove.progress[i] = 0;
                continue;
            }
            AbstractCookingRecipe recipe = stove.findRecipe(level, in);
            if (recipe == null) {
                stove.progress[i] = 0;
                continue;
            }
            ItemStack result = recipe.getResultItem(level.registryAccess());
            if (!cooking || !stove.canAccept(i, result)) {
                continue;
            }
            stove.progress[i]++;
            if (stove.progress[i] >= COOK_TIME) {
                stove.progress[i] = 0;
                in.shrink(1);
                stove.addResult(i, result);
                AshStore.addAsh(stove, 1);
                changed = true;
                if (AshStore.isFull(stove)) {
                    cooking = false;
                    stove.litTime = 0;
                }
            }
        }

        boolean isLit = stove.litTime > 0 && !ashFull && stove.hasCookable(level);
        stove.burning = isLit;
        if (isLit != wasLit && state.hasProperty(StoveBlock.LIT)) {
            level.setBlock(pos, state.setValue(StoveBlock.LIT, isLit), 3);
        }
        if (changed || isLit != wasLit) {
            stove.setChanged();
        }
    }

    private AbstractCookingRecipe findRecipe(Level level, ItemStack stack) {
        Optional<SmeltingRecipe> recipe = level.getRecipeManager()
                .getRecipeFor(RecipeType.SMELTING, new SimpleContainer(stack), level);
        return recipe.map(r -> (AbstractCookingRecipe) r).orElse(null);
    }

    private boolean hasCookable(Level level) {
        for (int i = 0; i < INPUT_SLOTS; i++) {
            ItemStack in = items.get(i);
            if (in.isEmpty()) {
                continue;
            }
            AbstractCookingRecipe recipe = findRecipe(level, in);
            if (recipe != null && canAccept(i, recipe.getResultItem(level.registryAccess()))) {
                return true;
            }
        }
        return false;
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
                return switch (index) {
                    case 0 -> litTime;
                    case 1 -> litDuration;
                    case 2 -> progress[0];
                    case 3 -> progress[1];
                    case 4 -> progress[2];
                    case 5 -> burning ? 1 : 0;
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {
                switch (index) {
                    case 0 -> litTime = value;
                    case 1 -> litDuration = value;
                    case 2 -> progress[0] = value;
                    case 3 -> progress[1] = value;
                    case 4 -> progress[2] = value;
                    case 5 -> burning = value > 0;
                    default -> {
                    }
                }
            }

            @Override
            public int getCount() {
                return 6;
            }
        };
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.woodsplitter.stove");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new StoveMenu(id, inventory, this);
    }

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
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
        if (slot == FUEL_SLOT) {
            return FuelHandler.isOurFuel(stack);
        }
        // Our fuel goes only to the fuel slot, not to the smelting slots.
        return slot < INPUT_SLOTS && !FuelHandler.isOurFuel(stack);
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
        return direction == Direction.DOWN && index >= OUTPUT_START && index < OUTPUT_START + INPUT_SLOTS;
    }

    /** Removes all items from the stove, for dropping on break. */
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
        tag.putInt("LitTime", litTime);
        tag.putInt("LitDuration", litDuration);
        tag.putIntArray("Progress", progress);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items);
        litTime = tag.getInt("LitTime");
        litDuration = tag.getInt("LitDuration");
        int[] saved = tag.getIntArray("Progress");
        for (int i = 0; i < INPUT_SLOTS; i++) {
            progress[i] = i < saved.length ? saved[i] : 0;
        }
    }
}
