package com.hfstudio.minopp.item;

import java.util.UUID;

import com.hfstudio.minopp.block.TableEntity;
import com.hfstudio.minopp.data.StackData;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.Mino;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public record HandBinding(GlobalPos table, long game, UUID bearer, UUID token) {

    private static final Codec<HandBinding> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            GlobalPos.CODEC.fieldOf("table").forGetter(HandBinding::table),
            Codec.LONG.fieldOf("game").forGetter(HandBinding::game),
            UUIDUtil.CODEC.fieldOf("bearer").forGetter(HandBinding::bearer),
            UUIDUtil.CODEC.fieldOf("token").forGetter(HandBinding::token)
    ).apply(instance, HandBinding::new));

    private static HandBinding read(ItemStack stack) {
        if (!stack.is(Mino.HAND.get())) return null;
        Tag tag = StackData.get(stack, "binding");
        return tag == null ? null : CODEC.parse(NbtOps.INSTANCE, tag).result().orElse(null);
    }

    private boolean matches(TableEntity entity) {
        if (entity.game() == null || entity.game().id != game) return false;
        CardPlayer seat = entity.game().deAmputate(bearer);
        return seat != null && !seat.eliminated && token.equals(entity.handToken(bearer));
    }

    public static void recover(TableEntity entity, ServerPlayer player) {
        if (entity.game() == null || !entity.inReach(player)) return;
        UUID bearer = player.getUUID();
        CardPlayer seat = entity.game().deAmputate(bearer);
        if (seat == null || seat.eliminated) return;
        GlobalPos pos = GlobalPos.of(player.level().dimension(), entity.getBlockPos());
        HandBinding expected = new HandBinding(pos, entity.game().id, bearer, entity.handToken(bearer));
        if (expected.equals(read(player.containerMenu.getCarried()))) return;
        int targetSlot = player.getInventory().getFreeSlot();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            HandBinding held = read(player.getInventory().getItem(i));
            if (expected.equals(held)) return;
            if (held != null && held.table.equals(pos) && held.bearer.equals(bearer)) targetSlot = i;
        }
        if (targetSlot < 0) {
            player.sendSystemMessage(Component.translatable("game.minopp.play.hand_inventory_full"));
            return;
        }
        HandBinding binding = new HandBinding(pos, expected.game, bearer, entity.renewHandToken(bearer));
        ItemStack stack = new ItemStack(Mino.HAND.get());
        StackData.put(stack, "binding", CODEC.encodeStart(NbtOps.INSTANCE, binding).result().orElseThrow());
        player.getInventory().setItem(targetSlot, stack);
        player.getInventory().setChanged();
    }

    private boolean available(Level level) {
        return table.dimension().equals(level.dimension()) && level.hasChunkAt(table.pos());
    }

    public static TableEntity heldTable(ServerPlayer player) {
        HandBinding binding = read(player.getMainHandItem());
        if (binding == null || !binding.bearer.equals(player.getUUID()) || !binding.available(player.level()))
            return null;
        return player.level().getBlockEntity(binding.table.pos()) instanceof TableEntity entity
                && binding.matches(entity) && entity.inReach(player) ? entity : null;
    }

    public static void use(ItemStack stack, ServerPlayer player) {
        HandBinding binding = read(stack);
        if (binding != null && !binding.available(player.level())) {
            player.sendSystemMessage(Component.translatable("game.minopp.play.hand_return_to_table"));
            return;
        }
        if (binding == null || !(player.level().getBlockEntity(binding.table.pos()) instanceof TableEntity entity)
                || !binding.matches(entity)) {
            stack.shrink(1);
        } else if (binding.bearer.equals(player.getUUID()) && entity.inReach(player)) {
            entity.open(player);
        } else {
            player.sendSystemMessage(Component.translatable("game.minopp.play.hand_return_to_table"));
        }
    }
}
