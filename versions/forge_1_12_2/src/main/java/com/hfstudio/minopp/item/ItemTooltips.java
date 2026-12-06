package com.hfstudio.minopp.item;

import java.util.List;

import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.item.HandItem.RenderBinding;
import com.hfstudio.minopp.util.Chat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextFormatting;

public class ItemTooltips {

    private ItemTooltips() {
    }

    public static void append(ItemStack stack, EntityPlayer viewer, List<String> tooltip) {
        int index = Math.min(1, tooltip.size());
        if (stack.getItem() == Mino.COUPON) {
            tooltip.add(index, Chat.translatable("item.minopp.coupon.description").getFormattedText());
            return;
        }
        RenderBinding binding = HandItem.renderBinding(stack);
        if (binding == null) return;
        BlockPos pos = binding.table();
        tooltip.add(index++, "Table: " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ());
        if (viewer != null && !binding.bearer().equals(viewer.getUniqueID()))
            tooltip.add(index, TextFormatting.RED + "NOT YOUR CARD!");
    }
}
