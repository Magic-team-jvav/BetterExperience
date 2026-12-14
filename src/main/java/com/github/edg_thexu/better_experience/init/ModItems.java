package com.github.edg_thexu.better_experience.init;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.data.component.*;
import com.github.edg_thexu.better_experience.intergration.OptionalMod;
import com.github.edg_thexu.better_experience.intergration.confluence.ConfluenceEvents;
import com.github.edg_thexu.better_experience.item.*;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.data.loading.DatagenModLoader;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(net.minecraftforge.registries.ForgeRegistries.ITEMS, Better_experience.MODID);
    public static final DeferredRegister<Item> TOOLS = DeferredRegister.create(net.minecraftforge.registries.ForgeRegistries.ITEMS, Better_experience.MODID);

    private static final List<ItemName> ITEM_NAMES = new ArrayList<>();
    private static final boolean SHIMMER_ENABLED = OptionalMod.CONFLUENCE.isLoaded() || DatagenModLoader.isRunningDataGen();
    public static final RegistryObject<Item> BOTTLED_SHIP = SHIMMER_ENABLED ? registerTool("bottled_ship", "瓶中船", () -> new Item(new Item.Properties())) : null;
    public static final RegistryObject<ShimmerShip> SHIMMER_SHIP = SHIMMER_ENABLED ? registerTool("shimmer_ship", "瓶中微光船", () -> new ShimmerShip(new Item.Properties())) : null;

    public static final RegistryObject<Item> MAGIC_BOOM_STAFF = registerTool("magic_boom_staff", "法爆魔杖", () -> new MagicBoomStaff(new Item.Properties().stacksTo(1).rarity(OptionalMod.CONFLUENCE.isLoaded() ? ConfluenceEvents.YELLOW : Rarity.COMMON), 5));
    public static final RegistryObject<Item> STAR_BOOM_STAFF = registerTool("star_boom_staff", "星爆魔杖", () -> new MagicBoomStaff(new Item.Properties().stacksTo(1).rarity(OptionalMod.CONFLUENCE.isLoaded() ? ConfluenceEvents.CYAN : Rarity.COMMON), 10, true));
    public static final RegistryObject<Item> SPACE_STAFF = registerTool("space_staff", "空间法杖",
        () -> new SpaceStaff(new Item.Properties().stacksTo(1)
            .component(ModDataComponentTypes.SPACE_STAFF_SETTINGS.get(), SpaceStaffSettings.defaults())));
    public static final RegistryObject<Item> FLUID_STAFF = registerTool("fluid_staff", "液体法杖",
        () -> new FluidStaff(new Item.Properties().stacksTo(1)
            .component(ModDataComponentTypes.SPACE_STAFF_SETTINGS.get(), SpaceStaffSettings.defaults())
            .component(ModDataComponentTypes.FLUID_STAFF_SETTINGS.get(), FluidStaffSettings.defaults())
            .component(ModDataComponentTypes.FLUID_STAFF_STORAGE.get(), FluidStaffStorage.EMPTY)));
    public static final RegistryObject<Item> VOID_STAFF = registerTool("void_staff", "虚空法杖", () -> new VoidStaff(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> AMMO_CHAIN = registerTool("ammo_chain", "弹药链", () -> new AmmoChain(new Item.Properties().stacksTo(1)
        .component(ModDataComponentTypes.AMMO_CHAIN_SETTINGS.get(), AmmoChainSettings.defaults())
        .component(ModDataComponentTypes.AMMO_CHAIN_CURSOR.get(), AmmoChainCursor.DEFAULT)));
    public static final RegistryObject<Item> POTION_BAG = registerTool("potion_bag", "药水袋", () -> new PotionBag(new Item.Properties().stacksTo(1).rarity(OptionalMod.CONFLUENCE.isLoaded() ? ConfluenceEvents.ORANGE : Rarity.COMMON)));

    private ModItems() {
    }

    private static <T extends Item> RegistryObject<T> registerTool(String id, String chinese, Supplier<T> factory) {
        var item = TOOLS.register(id, factory);
        if (DatagenModLoader.isRunningDataGen()) ITEM_NAMES.add(new ItemName(item, chinese));
        return item;
    }

    public static void addTranslations(BiConsumer<Item, String> add, boolean chinese) {
        for (ItemName entry : ITEM_NAMES) {
            add.accept(entry.item().get(), chinese ? entry.chinese() : englishName(entry.item().getId().getPath()));
        }
    }

    private static String englishName(String id) {
        StringBuilder name = new StringBuilder();
        for (String word : id.split("_")) {
            if (word.isEmpty()) continue;
            if (!name.isEmpty()) name.append(' ');
            name.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1).toLowerCase(Locale.ROOT));
        }
        return name.toString();
    }

    private record ItemName(RegistryObject<? extends Item> item, String chinese) {
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        TOOLS.register(bus);
    }

}
