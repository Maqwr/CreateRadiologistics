package com.radiologistics.create.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public class RadiologisticsClientConfig {
    public static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.ConfigValue<String> COBALT_INSTANCE_URL;
    public static final ModConfigSpec.ConfigValue<String> COBALT_API_KEY;

    static {
        BUILDER.push("audio");
        COBALT_INSTANCE_URL = BUILDER
            .comment("Custom Cobalt API instance URL for audio streaming")
            .define("cobaltInstanceUrl", "");
        COBALT_API_KEY = BUILDER
            .comment("API Key or JWT Token for Cobalt instance if authentication is required")
            .define("cobaltApiKey", "");
        BUILDER.pop();
        SPEC = BUILDER.build();
    }
}
