package com.woodsplitter.item;

import com.woodsplitter.config.ModConfig;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;

/** Base class of all splitting axes. Tiers only differ in head color, durability and mining level. */
public class SplittingAxeItem extends AxeItem {
    public SplittingAxeItem(Tier tier, float attackDamage, float attackSpeed, Properties properties) {
        super(tier, attackDamage, attackSpeed, properties);
    }

    @Override
    public int getMaxDamage(ItemStack stack) {
        int base = super.getMaxDamage(stack);
        try {
            double multiplier = ModConfig.AXE_DURABILITY_MULTIPLIER.get();
            return Math.max(1, (int) Math.round(base * multiplier));
        } catch (IllegalStateException exception) {
            // Config is not loaded yet: use the normal durability.
            return base;
        }
    }
}
