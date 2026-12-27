package org.confluence.better_experience.config;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.common.ModConfigSpec;

@OnlyIn(Dist.CLIENT)
public class ClientConfig {

    public static ModConfigSpec.ConfigValue<Boolean> SHOW_OUTLINES;
    public static ModConfigSpec SPEC;

    public static ModConfigSpec init() {
        final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

        SHOW_OUTLINES = BUILDER.translation("better_experience.configuration.show_outlines")
            .define("show_outlines", true);


        SPEC = BUILDER.build();
        return SPEC;
    }

}
