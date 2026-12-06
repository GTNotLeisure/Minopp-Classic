package com.hfstudio.minopp.item;

import java.util.List;

import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.item.HandBinding.RenderBinding;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class ItemTooltips {

    private ItemTooltips() {
    }

    public static void append(ItemStack stack, Player viewer, List<Component> tooltip) {
        int index = Math.min(1, tooltip.size());
        if (stack.is(Mino.COUPON.get())) {
            tooltip.add(index, Component.translatable("item.minopp.coupon.description"));
            return;
        }
        RenderBinding binding = HandBinding.renderBinding(stack);
        if (binding == null) return;
        tooltip.add(index++, Component.literal("Table: " + binding.table().pos().toShortString()));
        if (viewer != null && !binding.bearer().equals(viewer.getUUID()))
            tooltip.add(index, Component.literal("NOT YOUR CARD!").withStyle(ChatFormatting.RED));
    }
}
