package com.hfstudio.minopp.gui;

import java.util.concurrent.ThreadLocalRandom;

import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.data.GameData;
import com.hfstudio.minopp.data.StackData;
import com.hfstudio.minopp.entity.TableBotBase;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;

public abstract class BotMenu extends ChestMenu {
    private final TableBotBase bot;
    private final Player viewer;
    private final long view = ThreadLocalRandom.current().nextLong();

    protected BotMenu(int id, Inventory inventory, TableBotBase bot) {
        this(id, inventory, bot, new SimpleContainer(54));
    }

    private BotMenu(int id, Inventory inventory, TableBotBase bot, SimpleContainer display) {
        super(Mino.TABLE_MENU.get(), id, inventory, display, 6);
        this.bot = bot;
        viewer = inventory.player;
        GameData config = bot.settings();
        config.putInt("entity", bot.getId());
        config.putLong("view", view);
        ItemStack header = new ItemStack(Items.PAPER);
        StackData.put(header, "panel", StringTag.valueOf("bot"));
        StackData.put(header, "menuView", LongTag.valueOf(view));
        StackData.put(header, "botConfig", config.tag());
        display.setItem(49, header);
    }

    @Override
    public boolean stillValid(Player player) {
        return player == viewer && player instanceof ServerPlayer server && bot.mayConfigure(server);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }

    public void configure(ServerPlayer player, long expectedView, CompoundTag config, boolean remove) {
        if (expectedView != view || !stillValid(player)) return;
        bot.configure(player, new GameData(config), remove);
        player.closeContainer();
    }
}
