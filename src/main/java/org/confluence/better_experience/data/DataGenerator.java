package org.confluence.better_experience.data;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import org.confluence.better_experience.Better_experience;
import org.confluence.better_experience.data.gen.ModItemModelProvider;
import org.confluence.better_experience.data.gen.ModLanguageProvider;
import org.confluence.better_experience.data.gen.loot.ModLootTableProvider;
import org.confluence.better_experience.data.gen.recipe.ModRecipeProvider;
import org.confluence.better_experience.data.gen.tag.ModBlockTagsProvider;
import org.confluence.better_experience.data.gen.tag.ModItemTagsProvider;

import java.util.concurrent.CompletableFuture;

@EventBusSubscriber(modid = Better_experience.MODID)
public class DataGenerator {

    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        net.minecraft.data.DataGenerator generator = event.getGenerator();
        PackOutput output = generator.getPackOutput();
        ExistingFileHelper helper = event.getExistingFileHelper();

        CompletableFuture<HolderLookup.Provider> lookup = event.getLookupProvider();
        boolean server = event.includeServer();
        ModBlockTagsProvider blockTagsProvider = new ModBlockTagsProvider(output, lookup, helper);
        generator.addProvider(server, blockTagsProvider);
        generator.addProvider(server, new ModItemTagsProvider(output, lookup, blockTagsProvider.contentsGetter(), helper));
        generator.addProvider(server, new ModRecipeProvider(output, lookup));
        generator.addProvider(server, ModLootTableProvider.getProvider(output, lookup));

        boolean client = event.includeClient();
        generator.addProvider(client, new ModLanguageProvider(output, "zh_cn"));
        generator.addProvider(client, new ModLanguageProvider(output, "en_us"));
        generator.addProvider(client, new ModItemModelProvider(output, helper));

    }
}
