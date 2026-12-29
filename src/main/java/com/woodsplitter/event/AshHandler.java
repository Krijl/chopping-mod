package com.woodsplitter.event;

import com.woodsplitter.ash.AshStore;
import com.woodsplitter.block.StoveBlock;
import com.woodsplitter.registry.ModItems;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

/**
 * Ash in furnaces, smokers, campfires and stoves.
 * Ash builds up while smelting. Sneak + empty hand takes it out.
 * When the ash stack is full (64), the block stops smelting.
 */
public final class AshHandler {
    private static final String TAG_OPEN_POS = "wsOpenFurnacePos";
    private static final String TAG_OPEN_DIM = "wsOpenFurnaceDim";
    private static final String TAG_TOTAL = "wsAshTotal";

    /**
     * Furnaces and smokers that are stopped because their ash is full.
     * Key: dimension, then block position, then the fuel stack before the current tick.
     * A furnace keeps its fuel in the slot; one item can be burnt in a tick, so it is put back.
     */
    private static final Map<ResourceKey<Level>, Map<BlockPos, ItemStack>> CHOKED_FURNACES = new HashMap<>();

    private static Field recipesUsedField;
    private static Field litTimeField;
    private static Field cookProgressField;

    static {
        try {
            recipesUsedField = ObfuscationReflectionHelper.findField(AbstractFurnaceBlockEntity.class, "f_58320_");
            recipesUsedField.setAccessible(true);
            litTimeField = ObfuscationReflectionHelper.findField(AbstractFurnaceBlockEntity.class, "f_58316_");
            litTimeField.setAccessible(true);
            cookProgressField = ObfuscationReflectionHelper.findField(AbstractFurnaceBlockEntity.class, "f_58318_");
            cookProgressField.setAccessible(true);
        } catch (RuntimeException exception) {
            recipesUsedField = null;
            litTimeField = null;
            cookProgressField = null;
        }
    }

    private AshHandler() {
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        Level level = event.getLevel();
        if (!(level instanceof ServerLevel serverLevel) || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        BlockPos pos = event.getPos();
        BlockState state = serverLevel.getBlockState(pos);
        Block block = state.getBlock();
        boolean isCampfire = block == Blocks.CAMPFIRE || block == Blocks.SOUL_CAMPFIRE;
        boolean isMachine = block instanceof AbstractFurnaceBlock || block instanceof StoveBlock;
        if (!isCampfire && !isMachine) {
            return;
        }
        BlockEntity be = serverLevel.getBlockEntity(pos);
        if (be == null) {
            return;
        }
        ItemStack stack = event.getItemStack();

        // Sneak + empty hand takes the ash out. With no ash the normal action goes on.
        if (stack.isEmpty() && player.isShiftKeyDown() && AshStore.getAsh(be) > 0) {
            takeAsh(serverLevel, player, pos, be);
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
        }

        if (isMachine) {
            if (AshStore.isFull(be)) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.FAIL);
                player.displayClientMessage(Component.translatable("message.woodsplitter.ash_full"), true);
                serverLevel.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4F, 0.8F);
                return;
            }
            if (be instanceof AbstractFurnaceBlockEntity) {
                CompoundTag data = player.getPersistentData();
                data.putLong(TAG_OPEN_POS, pos.asLong());
                data.putString(TAG_OPEN_DIM, serverLevel.dimension().location().toString());
            }
            return;
        }

        // Campfire: do not add more food while the ash stack is full.
        if (AshStore.isFull(be) && !stack.isEmpty()) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            player.displayClientMessage(Component.translatable("message.woodsplitter.ash_full"), true);
            return;
        }
        // Campfire: taking cooked food out with an empty hand gives ash.
        if (stack.isEmpty() && be instanceof CampfireBlockEntity campfire
                && !campfire.getItems().stream().allMatch(ItemStack::isEmpty)) {
            List<ItemStack> before = copyItems(campfire.getItems());
            serverLevel.getServer().tell(new TickTask(serverLevel.getServer().getTickCount() + 1, () -> {
                if (serverLevel.getBlockEntity(pos) instanceof CampfireBlockEntity after) {
                    int removed = countRemoved(before, after.getItems());
                    if (removed > 0) {
                        int ash = AshStore.addAsh(after, removed);
                        if (ash >= AshStore.MAX_ASH) {
                            BlockState current = serverLevel.getBlockState(pos);
                            if (current.hasProperty(CampfireBlock.LIT) && current.getValue(CampfireBlock.LIT)) {
                                serverLevel.setBlock(pos, current.setValue(CampfireBlock.LIT, false), 3);
                            }
                        }
                    }
                }
            }));
        }
    }

    @SubscribeEvent
    public static void onContainerClose(PlayerContainerEvent.Close event) {
        if (!(event.getContainer() instanceof AbstractFurnaceMenu)
                || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        if (!data.contains(TAG_OPEN_POS)) {
            return;
        }
        BlockPos pos = BlockPos.of(data.getLong(TAG_OPEN_POS));
        String dimension = data.getString(TAG_OPEN_DIM);
        data.remove(TAG_OPEN_POS);
        data.remove(TAG_OPEN_DIM);
        if (!serverLevel.dimension().location().toString().equals(dimension)) {
            return;
        }
        if (!(serverLevel.getBlockEntity(pos) instanceof AbstractFurnaceBlockEntity furnace)) {
            return;
        }
        int total = totalSmelts(furnace);
        int last = furnace.getPersistentData().getInt(TAG_TOTAL);
        if (total <= last) {
            furnace.getPersistentData().putInt(TAG_TOTAL, total);
            return;
        }
        int delta = total - last;
        furnace.getPersistentData().putInt(TAG_TOTAL, total);
        int ash = AshStore.addAsh(furnace, delta);
        if (ash >= AshStore.MAX_ASH) {
            extinguish(serverLevel, pos, furnace);
            markChoked(serverLevel, pos);
        }
    }

    /** Keeps a furnace or smoker with full ash from burning fuel and smelting. */
    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (!(event.level instanceof ServerLevel level)) {
            return;
        }
        Map<BlockPos, ItemStack> choked = CHOKED_FURNACES.get(level.dimension());
        if (choked == null || choked.isEmpty()) {
            return;
        }
        if (event.phase == TickEvent.Phase.START) {
            Iterator<Map.Entry<BlockPos, ItemStack>> iterator = choked.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<BlockPos, ItemStack> entry = iterator.next();
                BlockPos pos = entry.getKey();
                if (!level.isLoaded(pos)) {
                    // Chunk is unloaded: keep the entry and try again when it loads.
                    continue;
                }
                if (!(level.getBlockEntity(pos) instanceof AbstractFurnaceBlockEntity furnace)
                        || !AshStore.isFull(furnace)) {
                    iterator.remove();
                    continue;
                }
                entry.setValue(furnace.getItem(1).copy());
                stopFurnace(level, pos, furnace);
            }
            if (choked.isEmpty()) {
                CHOKED_FURNACES.remove(level.dimension());
            }
            return;
        }
        // END: the furnace could light up and burn one fuel item in this tick. Put it back and stop again.
        for (Map.Entry<BlockPos, ItemStack> entry : choked.entrySet()) {
            BlockPos pos = entry.getKey();
            if (!level.isLoaded(pos)) {
                continue;
            }
            if (!(level.getBlockEntity(pos) instanceof AbstractFurnaceBlockEntity furnace)
                    || !AshStore.isFull(furnace)) {
                continue;
            }
            if (litTime(furnace) <= 0) {
                continue;
            }
            refundFuel(level, furnace, entry.getValue());
            stopFurnace(level, pos, furnace);
            furnace.setChanged();
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        CHOKED_FURNACES.clear();
    }

    private static void markChoked(ServerLevel level, BlockPos pos) {
        if (litTimeField == null || cookProgressField == null) {
            return;
        }
        CHOKED_FURNACES.computeIfAbsent(level.dimension(), key -> new HashMap<>())
                .putIfAbsent(pos.immutable(), ItemStack.EMPTY);
    }

    private static int litTime(AbstractFurnaceBlockEntity furnace) {
        if (litTimeField == null) {
            return 0;
        }
        try {
            return litTimeField.getInt(furnace);
        } catch (IllegalAccessException ignored) {
            return 0;
        }
    }

    private static void stopFurnace(ServerLevel level, BlockPos pos, AbstractFurnaceBlockEntity furnace) {
        if (litTimeField != null && cookProgressField != null) {
            try {
                litTimeField.setInt(furnace, 0);
                cookProgressField.setInt(furnace, 0);
            } catch (IllegalAccessException ignored) {
                // The block state below still hides the flame.
            }
        }
        BlockState state = level.getBlockState(pos);
        if (state.hasProperty(AbstractFurnaceBlock.LIT) && state.getValue(AbstractFurnaceBlock.LIT)) {
            level.setBlock(pos, state.setValue(AbstractFurnaceBlock.LIT, false), 3);
        }
    }

    /** Puts back the one fuel item the furnace burnt in this tick. */
    private static void refundFuel(ServerLevel level, AbstractFurnaceBlockEntity furnace, ItemStack saved) {
        if (saved.isEmpty()) {
            return;
        }
        ItemStack refund = saved.copyWithCount(1);
        ItemStack current = furnace.getItem(1);
        if (current.isEmpty()) {
            furnace.setItem(1, refund);
        } else if (ItemStack.isSameItemSameTags(current, refund) && current.getCount() < current.getMaxStackSize()) {
            current.grow(1);
        } else {
            Block.popResource(level, furnace.getBlockPos(), refund);
        }
    }

    private static int totalSmelts(AbstractFurnaceBlockEntity furnace) {
        if (recipesUsedField == null) {
            return 0;
        }
        try {
            Object value = recipesUsedField.get(furnace);
            if (value instanceof it.unimi.dsi.fastutil.objects.Object2IntMap<?> map) {
                int total = 0;
                for (int count : map.values().toIntArray()) {
                    total += count;
                }
                return total;
            }
        } catch (IllegalAccessException ignored) {
            // No ash counting when the field cannot be read.
        }
        return 0;
    }

    private static void extinguish(ServerLevel level, BlockPos pos, AbstractFurnaceBlockEntity furnace) {
        stopFurnace(level, pos, furnace);
        furnace.setChanged();
    }

    private static void takeAsh(ServerLevel level, ServerPlayer player, BlockPos pos, BlockEntity be) {
        int ash = AshStore.getAsh(be);
        if (ash <= 0) {
            return;
        }
        AshStore.setAsh(be, 0);
        ItemStack stack = new ItemStack(ModItems.ASH.get(), ash);
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6F, 1.0F);
        player.displayClientMessage(Component.translatable("message.woodsplitter.ash_taken", ash), true);
    }

    private static List<ItemStack> copyItems(List<ItemStack> items) {
        return items.stream().map(ItemStack::copy).toList();
    }

    private static int countRemoved(List<ItemStack> before, List<ItemStack> after) {
        int removed = 0;
        for (int i = 0; i < before.size() && i < after.size(); i++) {
            ItemStack old = before.get(i);
            if (old.isEmpty()) {
                continue;
            }
            ItemStack now = after.get(i);
            int left = now.isEmpty() ? 0 : now.getCount();
            if (left < old.getCount()) {
                removed += old.getCount() - left;
            }
        }
        return removed;
    }
}
