package com.hfstudio.minopp.item;

import java.util.function.Consumer;

import com.hfstudio.minopp.render.HandFanItemRenderer;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class HandItem extends Item {

    public HandItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static int selectedSlot(Player player) {
        return player.getInventory().selected;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new HandFanItemRenderer());
    }


    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) HandBinding.use(stack, serverPlayer);
        return InteractionResultHolder.success(stack);
    }
}
