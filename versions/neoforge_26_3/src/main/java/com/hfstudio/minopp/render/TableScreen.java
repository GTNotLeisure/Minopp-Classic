package com.hfstudio.minopp.render;

import com.hfstudio.minopp.gui.RuleScreen;
import com.hfstudio.minopp.gui.TableClick;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

public class TableScreen extends ContainerScreen {

    public TableScreen(ChestMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void slotClicked(Slot slot, int index, int button, ContainerInput input) {
        if (index == 48 && slot != null) {
            Screen settings = RuleScreen.create(slot.getItem());
            if (settings != null) {
                minecraft.player.closeContainer();
                minecraft.setScreenAndShow(settings);
                return;
            }
        }
        boolean control = InputConstants.isKeyDown(InputConstants.KEY_LCONTROL)
                || InputConstants.isKeyDown(InputConstants.KEY_RCONTROL);
        if (slot != null && index >= 0 && index < 54 && (input == ContainerInput.PICKUP || input == ContainerInput.QUICK_MOVE)) {
            TableClick.send(menu.containerId, index, slot.getItem(), control);
        }
    }
}
