package com.hfstudio.minopp.item;

import java.util.UUID;

import com.hfstudio.minopp.block.TableEntity;
import com.hfstudio.minopp.data.StackData;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.item.HandRecovery.Inventory;
import com.hfstudio.minopp.entity.TableBotBase;
import com.hfstudio.minopp.item.HandRecovery.Notice;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public record HandBinding(GlobalPos table, long game, UUID bearer, UUID token) {

    public record RenderBinding(GlobalPos table, long game, UUID bearer) {
    }

    private static final Codec<RenderBinding> RENDER_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            GlobalPos.CODEC.fieldOf("table").forGetter(RenderBinding::table),
            Codec.LONG.fieldOf("game").forGetter(RenderBinding::game),
            UUIDUtil.CODEC.fieldOf("bearer").forGetter(RenderBinding::bearer)
    ).apply(instance, RenderBinding::new));

    public static RenderBinding renderBinding(ItemStack stack) {
        if (!stack.is(Mino.HAND.get())) return null;
        HandBinding binding = read(stack);
        if (binding != null) return new RenderBinding(binding.table, binding.game, binding.bearer);
        Tag tag = StackData.get(stack, "renderBinding");
        return tag == null ? null : RENDER_CODEC.parse(NbtOps.INSTANCE, tag).result().orElse(null);
    }

    public static ItemStack bindForRender(TableEntity table, UUID bearer) {
        ItemStack stack = new ItemStack(Mino.HAND.get());
        RenderBinding binding = new RenderBinding(GlobalPos.of(table.getLevel().dimension(), table.getBlockPos()), table.game().id, bearer);
        StackData.put(stack, "renderBinding", RENDER_CODEC.encodeStart(NbtOps.INSTANCE, binding).result().orElseThrow());
        return stack;
    }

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

    public static boolean hasItem(TableEntity table, ServerPlayer player) {
        return table.game() != null && HandRecovery.hasItem(new Access(table, player));
    }

    public static void recover(TableEntity table, ServerPlayer player) {
        recover(table, player, true);
    }

    public static boolean recover(TableEntity table, ServerPlayer player, boolean requested) {
        if (table.game() == null || !player.isAlive() || !table.inReach(player)) return false;
        CardPlayer seat = table.game().deAmputate(player.getUUID());
        return seat != null && !seat.eliminated && HandRecovery.recover(new Access(table, player), requested);
    }

    public static void clear(TableEntity table) {
        if (!(table.getLevel() instanceof ServerLevel level)) return;
        GlobalPos origin = GlobalPos.of(level.dimension(), table.getBlockPos());
        for (ServerPlayer player : level.players()) {
            boolean changed = false;
            for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                HandBinding binding = read(player.getInventory().getItem(slot));
                if (binding == null || !binding.table.equals(origin)) continue;
                player.getInventory().setItem(slot, ItemStack.EMPTY);
                changed = true;
            }
            HandBinding cursor = read(player.containerMenu.getCarried());
            if (cursor != null && cursor.table.equals(origin)) {
                player.containerMenu.setCarried(ItemStack.EMPTY);
                changed = true;
            }
            if (changed) new Access(table, player).sync();
        }
        for (var seat : table.lobby().occupied()) {
            if (level.getEntity(seat.player()) instanceof TableBotBase bot) {
                RenderBinding binding = renderBinding(bot.getMainHandItem());
                if (binding != null && binding.table.equals(origin))
                    bot.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            }
        }
    }

    private record Access(TableEntity table, ServerPlayer player) implements Inventory<ItemStack> {
        @Override
        public int size() {
            return 36;
        }

        @Override
        public int selected() {
            return HandItem.selectedSlot(player);
        }

        @Override
        public ItemStack get(int slot) {
            return player.getInventory().getItem(slot);
        }

        @Override
        public void set(int slot, ItemStack stack) {
            player.getInventory().setItem(slot, stack);
        }

        @Override
        public ItemStack cursor() {
            return player.containerMenu.getCarried();
        }

        @Override
        public void cursor(ItemStack stack) {
            player.containerMenu.setCarried(stack);
        }

        @Override
        public ItemStack empty() {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean isEmpty(ItemStack stack) {
            return stack.isEmpty();
        }

        @Override
        public int count(ItemStack stack) {
            return stack.getCount();
        }

        @Override
        public void count(ItemStack stack, int count) {
            stack.setCount(count);
        }

        @Override
        public boolean belongs(ItemStack stack) {
            HandBinding binding = read(stack);
            return binding != null && binding.bearer.equals(player.getUUID())
                    && binding.table.equals(GlobalPos.of(player.level().dimension(), table.getBlockPos()));
        }

        @Override
        public boolean valid(ItemStack stack) {
            HandBinding binding = read(stack);
            return binding != null && binding.matches(table);
        }

        @Override
        public ItemStack issue() {
            HandBinding binding = new HandBinding(GlobalPos.of(player.level().dimension(), table.getBlockPos()),
                    table.game().id, player.getUUID(), table.renewHandToken(player.getUUID()));
            ItemStack stack = new ItemStack(Mino.HAND.get());
            StackData.put(stack, "binding", CODEC.encodeStart(NbtOps.INSTANCE, binding).result().orElseThrow());
            return stack;
        }

        @Override
        public void sync() {
            player.getInventory().setChanged();
            player.inventoryMenu.broadcastChanges();
            if (player.containerMenu != player.inventoryMenu) player.containerMenu.broadcastChanges();
        }

        @Override
        public void notice(Notice notice) {
            String key = switch (notice) {
                case FULL -> "hand_inventory_full";
                case IN_INVENTORY -> "hand_card_in_inventory";
                case RECOVERED -> "hand_recovered";
            };
            player.sendSystemMessage(Component.translatable("game.minopp.play." + key));
        }
    }

    private boolean available(Level level) {
        return table.dimension().equals(level.dimension()) && level.hasChunkAt(table.pos());
    }

    /**
     * Resolves the held table for display; server actions still validate the binding token.
     */
    public static TableEntity displayTable(Player player) {
        HandBinding binding = read(player.getMainHandItem());
        if (binding == null || !binding.bearer.equals(player.getUUID()) || !binding.available(player.level()))
            return null;
        return player.level().getBlockEntity(binding.table.pos()) instanceof TableEntity entity
                && entity.inReach(player) ? entity : null;
    }

    public static TableEntity boundTable(ServerPlayer player) {
        HandBinding binding = read(player.getMainHandItem());
        if (binding == null || !binding.bearer.equals(player.getUUID()) || !binding.available(player.level()))
            return null;
        return player.level().getBlockEntity(binding.table.pos()) instanceof TableEntity entity
                && binding.matches(entity) ? entity : null;
    }

    public static TableEntity heldTable(ServerPlayer player) {
        TableEntity table = boundTable(player);
        return table != null && table.inReach(player) ? table : null;
    }

    public static boolean useOnTable(ServerPlayer player, BlockPos origin) {
        ItemStack stack = player.getMainHandItem();
        if (!stack.is(Mino.HAND.get())) return false;
        HandBinding binding = read(stack);
        if (binding != null && binding.table.pos().equals(origin)) use(stack, player);
        else player.sendSystemMessage(Component.translatable("game.minopp.play.no_player"));
        return true;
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
