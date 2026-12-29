package com.woodsplitter.block;

import com.woodsplitter.registry.ModBlockEntities;
import com.woodsplitter.wood.WoodSpecies;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Keeps the stuck axe and the wood species of the log on the chopping block. */
public class ChoppingBlockEntity extends BlockEntity {
    private static final String TAG_STUCK_AXE = "StuckAxe";
    private static final String TAG_SPECIES = "Species";

    private ItemStack stuckAxe = ItemStack.EMPTY;
    private WoodSpecies species;

    public ChoppingBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CHOPPING_BLOCK.get(), pos, state);
    }

    public ItemStack getStuckAxe() {
        return stuckAxe;
    }

    public void setStuckAxe(ItemStack stack) {
        this.stuckAxe = stack;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    /** Species of the log placed on the block, or null for generic wood. */
    public WoodSpecies getSpecies() {
        return species;
    }

    public void setSpecies(WoodSpecies species) {
        this.species = species;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!stuckAxe.isEmpty()) {
            tag.put(TAG_STUCK_AXE, stuckAxe.save(new CompoundTag()));
        }
        if (species != null) {
            tag.putString(TAG_SPECIES, species.getId());
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        stuckAxe = tag.contains(TAG_STUCK_AXE)
                ? ItemStack.of(tag.getCompound(TAG_STUCK_AXE)) : ItemStack.EMPTY;
        species = null;
        if (tag.contains(TAG_SPECIES)) {
            String id = tag.getString(TAG_SPECIES);
            for (WoodSpecies value : WoodSpecies.values()) {
                if (value.getId().equals(id)) {
                    species = value;
                    break;
                }
            }
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection net, ClientboundBlockEntityDataPacket packet) {
        super.onDataPacket(net, packet);
        load(packet.getTag());
    }
}
