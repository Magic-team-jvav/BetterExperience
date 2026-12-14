package com.github.edg_thexu.better_experience.config;

import net.minecraftforge.common.ForgeConfigSpec;

public class ClientConfig {

    public static ForgeConfigSpec.ConfigValue<Boolean> SHOW_OUTLINES;
    public static ForgeConfigSpec SPEC;

    public static ForgeConfigSpec init(ForgeConfigSpec.Builder BUILDER){

        SHOW_OUTLINES = BUILDER
            .comment("显示法杖选区轮廓。")
                .define("show_outlines", true);


        SPEC = BUILDER.build();
        return SPEC;
    }

}
