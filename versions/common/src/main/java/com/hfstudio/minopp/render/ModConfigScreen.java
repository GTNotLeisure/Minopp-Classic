package com.hfstudio.minopp.render;

import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

import com.hfstudio.minopp.config.GameplayConfig;
import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.YetAnotherConfigLib;
import dev.isxander.yacl3.api.controller.BooleanControllerBuilder;
import dev.isxander.yacl3.api.controller.IntegerFieldControllerBuilder;
import dev.isxander.yacl3.api.controller.StringControllerBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ModConfigScreen {

    private ModConfigScreen() {
    }

    public static Screen create(Screen parent) {
        DisplayConfig display = DisplayConfig.FILE.instance();
        GameplayConfig gameplay = GameplayConfig.FILE.instance();
        var client = ConfigCategory.createBuilder().name(Component.translatable("minopp.gui.config.display"))
                .option(integer("gui.minopp.pref.hudX", 1, -10000, 10000,
                        () -> display.guiXPosition, value -> display.guiXPosition = value))
                .option(integer("gui.minopp.pref.hudY", 30, -10000, 10000,
                        () -> display.guiYPosition, value -> display.guiYPosition = value))
                .option(bool("gui.minopp.pref.classicInteraction", false,
                        () -> display.classicInteraction, value -> display.classicInteraction = value))
                .option(bool("gui.minopp.pref.showGameInfo", true,
                        () -> display.enableGameHistoryGUI, value -> display.enableGameHistoryGUI = value))
                .option(Option.<String>createBuilder()
                        .name(Component.translatable("minopp.gui.config.display.cardtheme"))
                        .description(description("minopp.gui.config.display.cardtheme"))
                        .binding("classic", () -> display.themeId.isEmpty()
                                        ? display.cardTheme.name().toLowerCase(Locale.ROOT) : display.themeId,
                                value -> display.themeId = value)
                        .controller(StringControllerBuilder::create).build())
                .option(bool("gui.minopp.pref.showOthersThemes", true,
                        () -> display.showOthersThemes, value -> display.showOthersThemes = value))
                .option(integer("gui.minopp.pref.hudScale", 100, 50, 200,
                        () -> display.guiScale, value -> display.guiScale = value))
                .option(integer("gui.minopp.pref.handScale", 100, 70, 150,
                        () -> display.handScale, value -> display.handScale = value))
                .option(bool("gui.minopp.pref.cardInfo", true,
                        () -> display.cardInfo, value -> display.cardInfo = value))
                .option(Option.<String>createBuilder().name(Component.translatable("gui.minopp.sound.packs"))
                        .binding("", () -> display.soundPacks, value -> display.soundPacks = value)
                        .controller(StringControllerBuilder::create).build())
                .option(bool("gui.minopp.pref.tableEffects", true,
                        () -> display.tableEffects, value -> display.tableEffects = value));
        var server = ConfigCategory.createBuilder().name(Component.translatable("minopp.gui.config.gameplay"))
                .option(bool("minopp.gui.config.gameplay.allowpeeking", true,
                        () -> gameplay.allowPeeking, value -> gameplay.allowPeeking = value))
                .option(bool("minopp.gui.config.gameplay.everyonecanmanagebots", false,
                        () -> gameplay.everyoneCanManageBots, value -> gameplay.everyoneCanManageBots = value));
        return YetAnotherConfigLib.createBuilder().title(Component.translatable("gui.minopp.settings.title"))
                .category(client.build()).category(server.build()).save(() -> {
                    DisplayConfig.FILE.save();
                    GameplayConfig.FILE.save();
                }).build().generateScreen(parent);
    }

    private static Option<Boolean> bool(String key, boolean initial, BooleanSupplier getter, Consumer<Boolean> setter) {
        return Option.<Boolean>createBuilder().name(Component.translatable(key)).description(description(key))
                .binding(initial, getter::getAsBoolean, setter).controller(BooleanControllerBuilder::create).build();
    }

    private static Option<Integer> integer(String key, int initial, int min, int max, IntSupplier getter, IntConsumer setter) {
        return Option.<Integer>createBuilder().name(Component.translatable(key)).description(description(key))
                .binding(initial, getter::getAsInt, setter::accept)
                .controller(option -> IntegerFieldControllerBuilder.create(option).range(min, max)).build();
    }

    private static OptionDescription description(String key) {
        String suffix = key.startsWith("gui.minopp.pref.") ? ".desc" : ".tooltip";
        return OptionDescription.of(Component.translatable(key + suffix));
    }
}
