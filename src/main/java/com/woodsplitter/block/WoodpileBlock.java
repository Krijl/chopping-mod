package com.woodsplitter.block;

import com.woodsplitter.event.FuelHandler;
import com.woodsplitter.stats.PlayerStats;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Woodpile: stores chunks and firewood. Right-click with fuel to store, empty hand to take. */
public class WoodpileBlock extends Block implements EntityBlock {
    public WoodpileBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WoodpileBlockEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level.getBlockEntity(pos) instanceof WoodpileBlockEntity woodpile)) {
            return InteractionResult.PASS;
        }
        if (FuelHandler.isOurFuel(stack)) {
            if (!level.isClientSide) {
                ItemStack left = woodpile.addFuel(stack);
                if (left.getCount() != stack.getCount()) {
                    player.setItemInHand(hand, left);
                    level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1.0F, 1.1F);
                    if (player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel serverLevel) {
                        PlayerStats.award(serverLevel, serverPlayer, "woodpile", "store");
                    }
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (stack.isEmpty()) {
            if (!level.isClientSide) {
                ItemStack taken = woodpile.takeStack();
                if (!taken.isEmpty() && !player.getInventory().add(taken)) {
                    player.drop(taken, false);
                }
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.5F, 1.2F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof WoodpileBlockEntity woodpile) {
            for (ItemStack stack : woodpile.removeAll()) {
                Block.popResource(level, pos, stack);
            }
        }
        super.playerWillDestroy(level, pos, state, player);
    }
}
