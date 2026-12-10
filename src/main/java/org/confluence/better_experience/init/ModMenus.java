package org.confluence.better_experience.init;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.confluence.better_experience.Better_experience;
import org.confluence.better_experience.client.event.ClientModEvent;
import org.confluence.better_experience.menu.*;

import java.util.function.Supplier;


/**
 * 注册屏幕: {@link ClientModEvent#registerMenuScreens})}
 */
public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> TYPES = DeferredRegister.create(BuiltInRegistries.MENU, Better_experience.MODID);
    public static final Supplier<MenuType<ShimmerMenu>> SHIMMER = TYPES.register("shimmer",
        () -> new MenuType<>(ShimmerMenu::new, FeatureFlags.VANILLA_SET));


    public static final Supplier<MenuType<WoodenArrowMenu>> WOODEN_ARROW_MENU = TYPES.register("wooden_arrow_table",
        () -> new MenuType<>(WoodenArrowMenu::new, FeatureFlags.VANILLA_SET));

    public static final Supplier<MenuType<AutoFishMenu>> AUTO_FISH_MENU = TYPES.register("auto_fish", () -> new MenuType<>(AutoFishMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<AmmoChainMenu>> AMMO_CHAIN_MENU = TYPES.register("ammo_chain", () -> IMenuTypeExtension.create((id, inventory, buffer) -> new AmmoChainMenu(id, inventory, buffer.readVarInt())));
    public static final Supplier<MenuType<PotionBagMenu>> POTION_BAG_MENU = TYPES.register("potion_bag", () -> IMenuTypeExtension.create((id, inventory, buffer) -> new PotionBagMenu(id, inventory, buffer.readVarInt())));


}
