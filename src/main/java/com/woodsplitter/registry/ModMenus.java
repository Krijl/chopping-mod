package com.woodsplitter.registry;

import com.woodsplitter.WoodsplitterMod;
import com.woodsplitter.menu.SawmillMenu;
import com.woodsplitter.menu.StoveMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, WoodsplitterMod.MODID);

    public static final RegistryObject<MenuType<StoveMenu>> STOVE =
            MENUS.register("stove", () -> IForgeMenuType.create(StoveMenu::new));

    public static final RegistryObject<MenuType<SawmillMenu>> SAWMILL =
            MENUS.register("sawmill", () -> IForgeMenuType.create(SawmillMenu::new));

    private ModMenus() {
    }

    public static void register(IEventBus bus) {
        MENUS.register(bus);
    }
}
