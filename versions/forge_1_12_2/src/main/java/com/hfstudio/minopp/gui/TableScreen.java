package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.util.Chat;
import net.minecraft.client.renderer.GlStateManager;

import java.util.Collections;

import net.minecraft.client.gui.inventory.GuiChest;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import org.lwjgl.input.Keyboard;

public class TableScreen extends GuiChest {
    public TableScreen(EntityPlayer player) {
        super(player.inventory, new InventoryBasic("gui.minopp.seats.title", false, 54));
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int x, int y) {
        super.drawGuiContainerForegroundLayer(x, y);
        GlStateManager.pushMatrix();
        GlStateManager.translate(0, 0, 100);
        GlStateManager.enableBlend();
        for (int i = 0; i < 54; i++) {
            Slot slot = inventorySlots.getSlot(i);
            ItemStack stack = slot.getStack();
            if (stack.hasTagCompound() && stack.getTagCompound().hasKey("face"))
                ClientModels.drawFace(CardFace.fromTag(stack.getTagCompound().getCompoundTag("face")), slot.xPos + 2, slot.yPos);
        }
        GlStateManager.disableBlend();
        GlStateManager.popMatrix();
    }

    @Override
    protected void renderToolTip(ItemStack stack, int x, int y) {
        if (stack.hasTagCompound() && stack.getTagCompound().hasKey("label")) {
            drawHoveringText(Collections.singletonList(Chat.fromJson(stack.getTagCompound().getString("label")).getFormattedText()), x, y);
        } else super.renderToolTip(stack, x, y);
    }

    @Override
    protected void handleMouseClick(Slot slot, int index, int button, ClickType type) {
        if (slot == null || index < 0 || index >= 54 || type != ClickType.PICKUP && type != ClickType.QUICK_MOVE)
            return;
        ItemStack stack = slot.getStack();
        if (stack.hasTagCompound() && stack.getTagCompound().hasKey("view")) {
            boolean ctrl = Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL);
            Mino.NETWORK.sendToServer(new TableClick(inventorySlots.windowId, index, stack.getTagCompound().getLong("view"), ctrl));
        }
    }
}
