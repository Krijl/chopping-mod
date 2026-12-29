package com.woodsplitter.config;

import net.minecraftforge.common.ForgeConfigSpec;

/** Common config: chop chance, axe durability and fuel burn times. */
public final class ModConfig {
    public static final ForgeConfigSpec COMMON_SPEC;
    public static final ForgeConfigSpec.DoubleValue CHOP_CHANCE_WARM;
    public static final ForgeConfigSpec.DoubleValue CHOP_CHANCE_COLD;
    public static final ForgeConfigSpec.DoubleValue AXE_DURABILITY_MULTIPLIER;
    public static final ForgeConfigSpec.IntValue CHUNK_BURN_TICKS;
    public static final ForgeConfigSpec.IntValue FIREWOOD_BURN_TICKS;
    public static final ForgeConfigSpec.IntValue CONIFEROUS_FIREWOOD_BURN_TICKS;
    public static final ForgeConfigSpec.IntValue BARK_BURN_TICKS;
    public static final ForgeConfigSpec.IntValue BARK_BLOCK_BURN_TICKS;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.comment("Chopping settings").push("chopping");
        CHOP_CHANCE_WARM = builder
                .comment("Chance to split a log in one hit in a warm biome (0..1)")
                .defineInRange("chopChanceWarm", 0.65D, 0.0D, 1.0D);
        CHOP_CHANCE_COLD = builder
                .comment("Chance to split a log in one hit in a cold biome (0..1)")
                .defineInRange("chopChanceCold", 0.90D, 0.0D, 1.0D);
        AXE_DURABILITY_MULTIPLIER = builder
                .comment("Durability multiplier for all splitting axes")
                .defineInRange("axeDurabilityMultiplier", 1.0D, 0.1D, 10.0D);
        builder.pop();

        builder.comment("Fuel settings").push("fuel");
        CHUNK_BURN_TICKS = builder
                .comment("Burn time of one log chunk in ticks")
                .defineInRange("chunkBurnTicks", 300, 0, 200000);
        FIREWOOD_BURN_TICKS = builder
                .comment("Burn time of one firewood in ticks")
                .defineInRange("firewoodBurnTicks", 900, 0, 200000);
        CONIFEROUS_FIREWOOD_BURN_TICKS = builder
                .comment("Burn time of coniferous (spruce) firewood in ticks")
                .defineInRange("coniferousFirewoodBurnTicks", 1200, 0, 200000);
        BARK_BURN_TICKS = builder
                .comment("Burn time of one bark in ticks (weaker than a chunk)")
                .defineInRange("barkBurnTicks", 100, 0, 200000);
        BARK_BLOCK_BURN_TICKS = builder
                .comment("Burn time of one bark block in ticks (weaker than firewood)")
                .defineInRange("barkBlockBurnTicks", 600, 0, 200000);
        builder.pop();

        COMMON_SPEC = builder.build();
    }

    private ModConfig() {
    }
}
