package com.woodsplitter.event;

import com.woodsplitter.item.SplittingAxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.GrindstoneEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Sharpening a splitting axe on a grindstone: one damaged axe in an empty grindstone
 * gives a sharper axe with 25% of its durability restored. Enchantments stay.
 */
public final class GrindstoneHandler {
    private static final float SHARPEN_FRACTION = 0.25F;

    private GrindstoneHandler() {
    }

    @SubscribeEvent
    public static void onPlaceItem(GrindstoneEvent.OnPlaceItem event) {
        ItemStack top = event.getTopItem();
        ItemStack bottom = event.getBottomItem();
        if (!top.isEmpty() && !bottom.isEmpty()) {
            return;
        }
        ItemStack axe = top.isEmpty() ? bottom : top;
        if (!canSharpen(axe)) {
            return;
        }
        event.setOutput(sharpened(axe));
        event.setXp(0);
    }

    @SubscribeEvent
    public static void onTakeItem(GrindstoneEvent.OnTakeItem event) {
        ItemStack top = event.getTopItem();
        ItemStack bottom = event.getBottomItem();
        if (!top.isEmpty() && !bottom.isEmpty()) {
            return;
        }
        ItemStack axe = top.isEmpty() ? bottom : top;
        if (!canSharpen(axe)) {
            return;
        }
        // Our sharpened result consumed the axe.
        event.setNewTopItem(ItemStack.EMPTY);
        event.setNewBottomItem(ItemStack.EMPTY);
    }

    private static boolean canSharpen(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof SplittingAxeItem && stack.isDamaged();
    }

    private static ItemStack sharpened(ItemStack axe) {
        ItemStack result = axe.copy();
        int max = result.getMaxDamage();
        int repair = Math.max(1, Math.round(max * SHARPEN_FRACTION));
        result.setDamageValue(Math.max(0, result.getDamageValue() - repair));
        return result;
    }
}
