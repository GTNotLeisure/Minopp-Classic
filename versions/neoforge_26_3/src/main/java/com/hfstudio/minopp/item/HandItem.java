package com.hfstudio.minopp.item;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class HandItem extends Item {

    public HandItem(Properties properties) {
        super(properties.stacksTo(1));
    }


    public static int selectedSlot(Player player) {
        return player.getInventory().getSelectedSlot();
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) HandBinding.use(stack, serverPlayer);
        return InteractionResult.SUCCESS;
    }
}
