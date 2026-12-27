package com.github.edg_thexu.better_experience.config;

import net.minecraftforge.common.ForgeConfigSpec;

public class ClientConfig {

    public static ForgeConfigSpec.ConfigValue<Boolean> SHOW_OUTLINES;
    public static ForgeConfigSpec SPEC;

    public static ForgeConfigSpec init(ForgeConfigSpec.Builder BUILDER){

        SHOW_OUTLINES = BUILDER.translation("better_experience.configuration.show_outlines")
            .define("show_outlines", true);


        SPEC = BUILDER.build();
        return SPEC;
    }

}
