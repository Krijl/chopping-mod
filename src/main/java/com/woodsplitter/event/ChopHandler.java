package com.woodsplitter.event;

import com.woodsplitter.block.ChopPiece;
import com.woodsplitter.block.ChoppingBlock;
import com.woodsplitter.config.ModConfig;
import com.woodsplitter.stats.PlayerStats;
import com.woodsplitter.block.ChoppingBlockEntity;
import com.woodsplitter.item.SplittingAxeItem;
import com.woodsplitter.registry.ModItems;
import com.woodsplitter.stamina.StaminaManager;
import com.woodsplitter.wood.WoodSpecies;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class ChopHandler {
    /** At or below this biome temperature the wood is "cold" and splits easier. */
    private static final float COLD_TEMPERATURE = 0.15F;
    /** Player pitch (degrees down) needed for a correct hit. */
    private static final float MIN_DOWN_ANGLE = 55.0F;
    /** Player pitch (degrees down) for a steep downward chop: faster and cheaper. */
    private static final float STEEP_DOWN_ANGLE = 75.0F;
    /** Stamina discount for a steep downward chop. */
    private static final float STEEP_STAMINA_MULTIPLIER = 0.5F;
    /** Chance that the axe gets stuck in the chopping block after a good split. */
    private static final float STUCK_CHANCE = 0.35F;
    /** Max logs of one tree that a single chop can fell. */
    private static final int MAX_FELL_LOGS = 64;

    private static final String NEXT_HIT_TAG = "woodsplitter.nextHit";
    private static final int ANGLE_FAIL_COOLDOWN = 20;
    private static final int MISS_COOLDOWN = 10;
    private static final int MISS_STEEP_COOLDOWN = 5;
    private static final int SUCCESS_COOLDOWN = 4;
    private static final int SUCCESS_STEEP_COOLDOWN = 2;

    private ChopHandler() {
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START) {
            return;
        }
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);

        // A stuck axe is pulled out with the next click, even with an empty hand.
        if (state.getBlock() instanceof ChoppingBlock
                && level.getBlockEntity(pos) instanceof ChoppingBlockEntity blockEntity
                && !blockEntity.getStuckAxe().isEmpty()) {
            event.setCanceled(true);
            if (level instanceof ServerLevel serverLevel && event.getEntity() instanceof ServerPlayer player) {
                pullOutAxe(serverLevel, player, pos, blockEntity);
            }
            return;
        }

        boolean onBlock = state.getBlock() instanceof ChoppingBlock
                && state.getValue(ChoppingBlock.PIECE) != ChopPiece.NONE;
        boolean onLog = state.is(BlockTags.LOGS);
        if (!onBlock && !onLog) {
            return;
        }
        if (!(event.getEntity().getMainHandItem().getItem() instanceof SplittingAxeItem)) {
            return;
        }
        event.setCanceled(true);
        if (level instanceof ServerLevel serverLevel && event.getEntity() instanceof ServerPlayer player) {
            chop(serverLevel, player, pos, state, onLog);
        }
    }

    private static void pullOutAxe(ServerLevel level, ServerPlayer player, BlockPos pos, ChoppingBlockEntity blockEntity) {
        if (blockEntity.getStuckAxe().isEmpty()) {
            return;
        }
        // Only the visual copy in the wood is removed: the axe never left the player's hand.
        blockEntity.setStuckAxe(ItemStack.EMPTY);
        player.swing(InteractionHand.MAIN_HAND, true);
        level.playSound(null, pos, SoundEvents.FENCE_GATE_OPEN, SoundSource.BLOCKS, 0.6F, 1.3F);
        level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.5F, 1.4F);
        level.sendParticles(ParticleTypes.CRIT, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D,
                6, 0.2D, 0.2D, 0.2D, 0.05D);
    }

    private static void chop(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state, boolean onGround) {
        ItemStack axe = player.getMainHandItem();
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();
        if (now < data.getLong(NEXT_HIT_TAG)) {
            return;
        }
        data.putLong(NEXT_HIT_TAG, now);

        float pitch = player.getXRot();
        boolean steep = pitch >= STEEP_DOWN_ANGLE;

        // No chop while stamina is locked at zero. A steep downward chop costs less.
        float staminaCost = onGround ? StaminaManager.CHOP_COST_GROUND : StaminaManager.CHOP_COST_BLOCK;
        if (steep) {
            staminaCost *= STEEP_STAMINA_MULTIPLIER;
        }
        // Creative and spectator players have no stamina bar, so stamina never stops their chop.
        boolean freeChop = player.isCreative() || player.isSpectator();
        if (!freeChop && !StaminaManager.spendForChop(player, staminaCost)) {
            return;
        }

        // Arm swing for the chop animation.
        player.swing(InteractionHand.MAIN_HAND, true);

        float temperature = level.getBiome(pos).value().getBaseTemperature();
        boolean cold = temperature <= COLD_TEMPERATURE;

        // On the chopping block the log lies right in front of the player, so any view angle works:
        // the player already aims at the block. Only a log on the ground needs a downward chop.
        if (onGround && pitch < MIN_DOWN_ANGLE) {
            // Wrong angle: no split, dull sound, extra durability loss and a delay.
            hurtAxe(axe, 2, player);
            data.putLong(NEXT_HIT_TAG, now + ANGLE_FAIL_COOLDOWN);
            level.playSound(null, pos, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 1.0F, 0.5F);
            return;
        }

        float chance = cold ? ModConfig.CHOP_CHANCE_COLD.get().floatValue()
                : ModConfig.CHOP_CHANCE_WARM.get().floatValue();
        if (level.getRandom().nextFloat() > chance) {
            // Correct angle, but the piece did not split.
            hurtAxe(axe, 1, player);
            data.putLong(NEXT_HIT_TAG, now + (steep ? MISS_STEEP_COOLDOWN : MISS_COOLDOWN));
            level.playSound(null, pos, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 1.0F, 0.6F);
            return;
        }

        // Cold wood is softer: sometimes the axe takes no damage.
        int cost = (cold && level.getRandom().nextBoolean()) ? 0 : 1;
        hurtAxe(axe, cost, player);
        data.putLong(NEXT_HIT_TAG, now + (steep ? SUCCESS_STEEP_COOLDOWN : SUCCESS_COOLDOWN));

        double x = pos.getX() + 0.5D;
        double y = pos.getY() + (onGround ? 0.6D : 1.15D);
        double z = pos.getZ() + 0.5D;
        // Wood chips fly out of the split.
        ItemStack chipSource = onGround ? new ItemStack(state.getBlock()) : new ItemStack(Blocks.OAK_PLANKS);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, chipSource),
                x, y, z, 18, 0.3D, 0.25D, 0.3D, 0.1D);
        level.sendParticles(ParticleTypes.CRIT, x, y, z, 8, 0.3D, 0.2D, 0.3D, 0.1D);

        if (onGround) {
            // A log on the ground splits into two chunks and sheds its bark.
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            level.playSound(null, pos, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 1.0F, 0.9F);
            WoodSpecies groundSpecies = WoodSpecies.fromBlock(state.getBlock());
            Block.popResource(level, pos, ModItems.chunkStack(groundSpecies, 2));
            Block.popResource(level, pos, ModItems.barkStack(groundSpecies, 1));
            if (level.getRandom().nextBoolean()) {
                Block.popResource(level, pos, new ItemStack(ModItems.CHIPS.get(), 1));
            }
            PlayerStats.onSplit(level, player, 2);
            fellTree(level, player, pos, state);
            return;
        }

        ChopPiece piece = state.getValue(ChoppingBlock.PIECE);
        if (piece == ChopPiece.LOG) {
            // The log splits into two halves on the block. Nothing drops yet:
            // the drops come out only when the wood is gone from the block.
            level.setBlock(pos, state.setValue(ChoppingBlock.PIECE, ChopPiece.HALF), 3);
            level.playSound(null, pos, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 1.0F, 1.0F);
        } else {
            // The final split: the wood disappears from the block, then the drops appear.
            // Firewood is not dropped here: it is made in the crafting grid.
            WoodSpecies species = level.getBlockEntity(pos) instanceof ChoppingBlockEntity blockEntity
                    ? blockEntity.getSpecies() : null;
            level.setBlock(pos, state.setValue(ChoppingBlock.PIECE, ChopPiece.NONE), 3);
            level.playSound(null, pos, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 1.0F, 1.25F);
            Block.popResource(level, pos.above(), ModItems.chunkStack(species, 2));
            Block.popResource(level, pos.above(), ModItems.barkStack(species, 1));
            if (level.getRandom().nextBoolean()) {
                Block.popResource(level, pos.above(), new ItemStack(ModItems.CHIPS.get(), 1));
            }
            PlayerStats.onSplit(level, player, 2);
        }

        // Sometimes the axe gets stuck in the wood. A copy is shown in the log and the real axe
        // stays in the player's hand. The next click on the block pulls the copy out.
        if (!axe.isEmpty() && level.getRandom().nextFloat() < STUCK_CHANCE
                && level.getBlockEntity(pos) instanceof ChoppingBlockEntity blockEntity
                && blockEntity.getStuckAxe().isEmpty()) {
            blockEntity.setStuckAxe(axe.copyWithCount(1));
            level.playSound(null, pos, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 1.0F, 0.7F);
        }
    }

    /** Fell the trunk of a tree above the chopped log. */
    private static void fellTree(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState baseState) {
        Block log = baseState.getBlock();
        WoodSpecies species = WoodSpecies.fromBlock(log);
        int felled = 0;
        BlockPos.MutableBlockPos cursor = pos.above().mutable();
        while (felled < MAX_FELL_LOGS && level.getBlockState(cursor).is(log)) {
            level.setBlock(cursor, Blocks.AIR.defaultBlockState(), 3);
            Block.popResource(level, cursor, ModItems.chunkStack(species, 2));
            Block.popResource(level, cursor, ModItems.barkStack(species, 1));
            if (level.getRandom().nextBoolean()) {
                Block.popResource(level, cursor, new ItemStack(ModItems.CHIPS.get(), 1));
            }
            felled++;
            cursor.move(0, 1, 0);
        }
        if (felled > 0) {
            level.playSound(null, pos.above(), SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 1.0F, 0.7F);
            PlayerStats.onTreeFelled(player);
            PlayerStats.onChunks(level, player, felled * 2);
            PlayerStats.award(level, player, "lumberjack", "fell_tree");
        }
    }

    private static void hurtAxe(ItemStack axe, int amount, ServerPlayer player) {
        if (amount <= 0) {
            return;
        }
        axe.hurtAndBreak(amount, player, p -> p.broadcastBreakEvent(InteractionHand.MAIN_HAND));
    }
}
