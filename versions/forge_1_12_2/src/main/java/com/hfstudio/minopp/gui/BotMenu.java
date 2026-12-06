package com.hfstudio.minopp.gui;

import java.util.concurrent.ThreadLocalRandom;

import com.hfstudio.minopp.entity.TableBot;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.ClickType;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

public class BotMenu extends ContainerChest {
    private final TableBot bot;
    private final EntityPlayer viewer;
    private final long view = ThreadLocalRandom.current().nextLong();

    public BotMenu(EntityPlayer player, TableBot bot) {
        this(player, bot, new InventoryBasic("gui.minopp.bot_config.title", false, 54));
    }

    private BotMenu(EntityPlayer player, TableBot bot, InventoryBasic display) {
        super(player.inventory, display, player);
        this.bot = bot;
        viewer = player;
        NBTTagCompound config = bot.settings();
        config.setInteger("entity", bot.getEntityId());
        config.setLong("view", view);
        NBTTagCompound data = new NBTTagCompound();
        data.setString("panel", "bot");
        data.setLong("menuView", view);
        data.setTag("botConfig", config);
        ItemStack header = new ItemStack(Items.PAPER);
        header.setTagCompound(data);
        display.setInventorySlotContents(49, header);
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return player == viewer && bot.mayConfigure(player);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public ItemStack slotClick(int slot, int button, ClickType input, EntityPlayer player) {
        return ItemStack.EMPTY;
    }

    public void configure(EntityPlayerMP player, long expectedView, NBTTagCompound config, boolean remove) {
        if (expectedView != view || !canInteractWith(player)) return;
        bot.configure(player, config, remove);
        player.closeScreen();
    }
}
