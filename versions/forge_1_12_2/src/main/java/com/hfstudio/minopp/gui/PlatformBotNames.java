package com.hfstudio.minopp.gui;

import java.util.function.Supplier;

import com.hfstudio.minopp.entity.TableBot;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.NBTTagCompound;

public class PlatformBotNames {
    private PlatformBotNames() {
    }

    public static Supplier<BotNameFields> source(NBTTagCompound config) {
        var entity = Minecraft.getMinecraft().world.getEntityByID(config.getInteger("entity"));
        if (entity instanceof TableBot bot)
            return () -> new BotNameFields(bot.hasCustomName() ? bot.getCustomNameTag() : "", bot.getSkin());
        BotNameFields initial = new BotNameFields(config.getString("Name"), config.getString("Skin"));
        return () -> initial;
    }
}
