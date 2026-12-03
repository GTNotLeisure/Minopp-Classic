package com.hfstudio.minopp.gui;

import java.util.Locale;

import com.hfstudio.minopp.data.GameData;
import com.hfstudio.minopp.data.StackData;
import com.hfstudio.minopp.game.CardPack;
import com.hfstudio.minopp.game.GameRules;
import com.hfstudio.minopp.game.GameRules.Category;
import com.hfstudio.minopp.game.GameRules.Rule;
import com.hfstudio.minopp.game.TableConfig;

import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.controller.BooleanControllerBuilder;
import dev.isxander.yacl3.api.controller.IntegerFieldControllerBuilder;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.YetAnotherConfigLib;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class RuleScreen {

    private RuleScreen() {
    }

    public static Screen create(ItemStack book) {
        if (!(StackData.get(book, "tableSettings") instanceof CompoundTag tag)) return null;
        GameData snapshot = new GameData(tag);
        TableConfig draft = new TableConfig();
        draft.fromTag(snapshot);
        var builder = YetAnotherConfigLib.createBuilder().title(Component.translatable("gui.minopp.settings.title"));
        for (Category category : Category.values()) {
            var group = ConfigCategory.createBuilder().name(Component.translatable("gui.minopp.rule_category."
                    + category.name().toLowerCase(Locale.ROOT)));
            for (Rule rule : GameRules.byCategory(category)) {
                Component label = Component.translatable(rule.langKey());
                if (rule.bool()) {
                    group.option(Option.<Boolean>createBuilder().name(label).binding(rule.defaultValue() != 0,
                                    () -> draft.getBool(rule.id()), value -> draft.set(rule.id(), value ? 1 : 0))
                            .controller(BooleanControllerBuilder::create).build());
                } else {
                    group.option(Option.<Integer>createBuilder().name(label).binding(rule.defaultValue(),
                                    () -> draft.getInt(rule.id()), value -> draft.set(rule.id(), value))
                            .controller(option -> IntegerFieldControllerBuilder.create(option).range(rule.min(), rule.max())).build());
                }
            }
            builder.category(group.build());
        }
        var packs = ConfigCategory.createBuilder().name(Component.translatable("gui.minopp.settings.tab.packs"));
        for (CardPack pack : CardPack.all()) {
            if (!pack.backSideOnly)
                packs.option(Option.<Boolean>createBuilder().name(Component.translatable(pack.langKey()))
                        .binding(pack.id.equals(CardPack.CLASSIC), () -> draft.isPackEnabled(pack.id),
                                enabled -> draft.setPackEnabled(pack.id, enabled)).controller(BooleanControllerBuilder::create).build());
        }
        return builder.category(packs.build()).save(() -> SettingsNetwork.send(new TableSettings(
                        BlockPos.of(snapshot.getLong("pos")), snapshot.getLong("revision"), draft.toTag().tag())))
                .build().generateScreen(null);
    }
}
