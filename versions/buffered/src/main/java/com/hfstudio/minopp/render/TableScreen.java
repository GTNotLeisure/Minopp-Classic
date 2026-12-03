package com.hfstudio.minopp.render;

import com.hfstudio.minopp.gui.RuleScreen;
import com.hfstudio.minopp.gui.TableClick;

import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import org.lwjgl.glfw.GLFW;

public class TableScreen extends ContainerScreen {

    public TableScreen(ChestMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void slotClicked(Slot slot, int index, int button, ClickType input) {
        if (index == 48 && slot != null) {
            Screen settings = RuleScreen.create(slot.getItem());
            if (settings != null) {
                minecraft.player.closeContainer();
                minecraft.setScreen(settings);
                return;
            }
        }
        long window = minecraft.getWindow().getWindow();
        boolean control = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT_CONTROL) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT_CONTROL) == GLFW.GLFW_PRESS;
        if (slot != null && index >= 0 && index < 54 && (input == ClickType.PICKUP || input == ClickType.QUICK_MOVE)) {
            TableClick.send(menu.containerId, index, slot.getItem(), control);
        }
    }
}
