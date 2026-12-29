package com.woodsplitter.block;

import com.woodsplitter.registry.ModItems;
import com.woodsplitter.wood.WoodSpecies;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ChoppingBlock extends Block implements EntityBlock {
    public static final EnumProperty<ChopPiece> PIECE = EnumProperty.create("piece", ChopPiece.class);

    private static final VoxelShape BASE = Block.box(0, 0, 0, 16, 10, 16);
    private static final VoxelShape SHAPE_EMPTY = BASE;
    private static final VoxelShape SHAPE_LOG = Shapes.or(BASE, Block.box(3.5, 10, 3.5, 12.5, 19, 12.5));
    private static final VoxelShape SHAPE_HALF = Shapes.or(BASE, Block.box(3, 10, 3.5, 13, 16.5, 12.5));

    public ChoppingBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(PIECE, ChopPiece.NONE));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ChoppingBlockEntity(pos, state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PIECE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(PIECE)) {
            case NONE -> SHAPE_EMPTY;
            case LOG -> SHAPE_LOG;
            case HALF -> SHAPE_HALF;
        };
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return Block.isFaceFull(level.getBlockState(below).getCollisionShape(level, below), Direction.UP);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.canSurvive(this.defaultBlockState(), context.getLevel(), context.getClickedPos())
                ? this.defaultBlockState() : null;
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                  LevelAccessor accessor, BlockPos pos, BlockPos neighborPos) {
        if (direction == Direction.DOWN && !state.canSurvive(accessor, pos)) {
            // The support is gone: drop the piece on the block. The stuck axe is only a visual
            // copy (the player still holds the real axe), so it is just cleared.
            if (accessor instanceof ServerLevel serverLevel
                    && serverLevel.getBlockEntity(pos) instanceof ChoppingBlockEntity blockEntity) {
                if (state.getValue(PIECE) != ChopPiece.NONE) {
                    Block.popResource(serverLevel, pos, ModItems.chunkStack(blockEntity.getSpecies(), 1));
                }
                blockEntity.setStuckAxe(ItemStack.EMPTY);
            }
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, accessor, pos, neighborPos);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (state.getValue(PIECE) != ChopPiece.NONE || !stack.is(ItemTags.LOGS)) {
            return InteractionResult.PASS;
        }
        if (level.getBlockEntity(pos) instanceof ChoppingBlockEntity blockEntity
                && !blockEntity.getStuckAxe().isEmpty()) {
            // An axe is stuck in the block: pull it out first.
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            WoodSpecies species = stack.getItem() instanceof BlockItem blockItem
                    ? WoodSpecies.fromBlock(blockItem.getBlock()) : null;
            if (level.getBlockEntity(pos) instanceof ChoppingBlockEntity blockEntity) {
                blockEntity.setSpecies(species);
            }
            level.setBlock(pos, state.setValue(PIECE, ChopPiece.LOG), 3);
            stack.shrink(1);
            level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1.0F, 0.9F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide) {
            ChopPiece piece = state.getValue(PIECE);
            if (level.getBlockEntity(pos) instanceof ChoppingBlockEntity blockEntity) {
                if (piece != ChopPiece.NONE) {
                    Block.popResource(level, pos, ModItems.chunkStack(blockEntity.getSpecies(), 1));
                }
                // The stuck axe is only a visual copy: never drop it, the player still has the real one.
                blockEntity.setStuckAxe(ItemStack.EMPTY);
            }
        }
        super.playerWillDestroy(level, pos, state, player);
    }
}
