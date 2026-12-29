package com.woodsplitter;

import com.mojang.logging.LogUtils;
import com.woodsplitter.config.ModConfig;
import com.woodsplitter.event.AshHandler;
import com.woodsplitter.event.ChopHandler;
import com.woodsplitter.event.CommandHandler;
import com.woodsplitter.event.FuelHandler;
import com.woodsplitter.event.GrindstoneHandler;
import com.woodsplitter.event.StaminaHandler;
import com.woodsplitter.network.ModNetwork;
import com.woodsplitter.registry.ModBlockEntities;
import com.woodsplitter.registry.ModBlocks;
import com.woodsplitter.registry.ModCreativeTabs;
import com.woodsplitter.registry.ModItems;
import com.woodsplitter.registry.ModMenus;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig.Type;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod("woodsplitter")
public class WoodsplitterMod {
    public static final String MODID = "woodsplitter";
    public static final Logger LOGGER = LogUtils.getLogger();

    public WoodsplitterMod() {
        ModLoadingContext.get().registerConfig(Type.COMMON, ModConfig.COMMON_SPEC);
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModMenus.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
        ModNetwork.register();
        MinecraftForge.EVENT_BUS.register(ChopHandler.class);
        MinecraftForge.EVENT_BUS.register(FuelHandler.class);
        MinecraftForge.EVENT_BUS.register(StaminaHandler.class);
        MinecraftForge.EVENT_BUS.register(GrindstoneHandler.class);
        MinecraftForge.EVENT_BUS.register(AshHandler.class);
        MinecraftForge.EVENT_BUS.register(CommandHandler.class);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            MinecraftForge.EVENT_BUS.register(com.woodsplitter.client.StaminaHud.class);
            com.woodsplitter.client.ClientSetup.register(modEventBus);
        });
        LOGGER.info("Woodsplitter loaded");
    }
}
