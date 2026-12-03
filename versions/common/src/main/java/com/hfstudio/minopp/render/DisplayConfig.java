package com.hfstudio.minopp.render;

import com.hfstudio.minopp.config.PlatformConfig;

import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.controller.BooleanControllerBuilder;
import dev.isxander.yacl3.api.controller.EnumControllerBuilder;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.YetAnotherConfigLib;
import dev.isxander.yacl3.config.v2.api.ConfigClassHandler;
import dev.isxander.yacl3.config.v2.api.SerialEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class DisplayConfig {

    public enum Theme {
        CLASSIC, WINTER, NOIR
    }

    public static final ConfigClassHandler<DisplayConfig> FILE = PlatformConfig.handler("client", DisplayConfig.class);

    @SerialEntry
    public Theme cardTheme = Theme.CLASSIC;

    @SerialEntry
    public boolean tableEffects = true;

    public static Screen screen(Screen parent) {
        DisplayConfig config = FILE.instance();
        var category = ConfigCategory.createBuilder().name(Component.translatable("minopp.gui.config.display"))
                .option(Option.<Theme>createBuilder().name(Component.translatable("minopp.gui.config.display.cardtheme"))
                        .binding(Theme.CLASSIC, () -> config.cardTheme, value -> config.cardTheme = value)
                        .controller(option -> EnumControllerBuilder.create(option).enumClass(Theme.class)).build())
                .option(Option.<Boolean>createBuilder().name(Component.translatable("gui.minopp.pref.tableEffects"))
                        .binding(true, () -> config.tableEffects, value -> config.tableEffects = value)
                        .controller(BooleanControllerBuilder::create).build());
        return YetAnotherConfigLib.createBuilder().title(Component.translatable("gui.minopp.settings.title"))
                .category(category.build()).save(FILE::save).build().generateScreen(parent);
    }
}
