package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.block.TableEntity;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;

public class PlatformTableMenu extends TableMenu {

    public PlatformTableMenu(int id, Inventory inventory, TableEntity table) {
        super(id, inventory, table);
    }

    @Override
    public void clicked(int slot, int button, ContainerInput input, Player player) {
        // Display slots are operated through versioned table clicks.
    }

    @Override
    protected void label(ItemStack stack, Component label) {
        stack.set(DataComponents.CUSTOM_NAME, label);
    }
}
