package com.hfstudio.minopp.config;

import dev.isxander.yacl3.config.v2.api.ConfigClassHandler;
import dev.isxander.yacl3.config.v2.api.SerialEntry;

public class GameplayConfig {

    public static final ConfigClassHandler<GameplayConfig> FILE = PlatformConfig.handler("server", GameplayConfig.class);

    @SerialEntry
    public boolean allowPeeking = true;

    @SerialEntry
    public boolean everyoneCanManageBots = false;
}
