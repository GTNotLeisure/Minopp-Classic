package com.hfstudio.minopp.preview;

import java.io.IOException;
import java.io.UncheckedIOException;

import com.hfstudio.minopp.gui.SettingsThemes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public class PreviewWorld {
    private static final String WORLD_NAME = "minopp_preview";

    private PreviewWorld() {
    }

    public static void open(Minecraft minecraft, Screen parent) {
        minecraft.options.pauseOnLostFocus = false;
        String theme = System.getProperty("minopp.previewTheme");
        if (theme != null) SettingsThemes.INSTANCE.select(SettingsThemes.INSTANCE.get(theme));
        if (minecraft.getLevelSource().levelExists(WORLD_NAME)) {
            try (var access = minecraft.getLevelSource().createAccess(WORLD_NAME)) {
                access.deleteLevel();
            } catch (IOException error) {
                throw new UncheckedIOException("Cannot reset development preview world", error);
            }
        }
        LevelSettings settings = new LevelSettings("Mino Preview", GameType.CREATIVE, false, Difficulty.NORMAL, false,
                new GameRules(), WorldDataConfiguration.DEFAULT);
        minecraft.createWorldOpenFlows().createFreshLevel(WORLD_NAME, settings, new WorldOptions(1425, false, false),
                registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), parent);
    }
}
