package com.hfstudio.minopp.gui;

import java.util.function.Supplier;

import com.hfstudio.minopp.data.GameData;
import com.hfstudio.minopp.entity.TableBotBase;
import net.minecraft.client.Minecraft;

public class PlatformBotNames {
    private PlatformBotNames() {
    }

    public static Supplier<BotNameFields> source(GameData config) {
        var entity = Minecraft.getInstance().level.getEntity(config.getInt("entity"));
        if (entity instanceof TableBotBase bot)
            return () -> new BotNameFields(bot.hasCustomName() ? bot.getCustomName().getString() : "", bot.getSkin());
        BotNameFields initial = new BotNameFields(config.getString("Name"), config.getString("Skin"));
        return () -> initial;
    }
}
