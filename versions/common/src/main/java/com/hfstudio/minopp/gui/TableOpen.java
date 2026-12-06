package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.block.TableEntity;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.gui.MenuOpenRequest.View;
import com.hfstudio.minopp.item.HandBinding;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;

public record TableOpen(MenuOpenRequest request) {
    public static TableOpen read(FriendlyByteBuf input) {
        return new TableOpen(new MenuOpenRequest(input.readLong(), input.readLong(), input.readLong(),
                input.readEnum(View.class), input.readInt(), input.readBoolean()));
    }

    public void write(FriendlyByteBuf output) {
        output.writeLong(request.table());
        output.writeLong(request.game());
        output.writeLong(request.revision());
        output.writeEnum(request.view());
        output.writeInt(request.card());
        output.writeBoolean(request.forceColor());
    }

    public void apply(ServerPlayer player) {
        if (request.view() == View.ACTIVATE) return;
        if (player.containerMenu != player.inventoryMenu) return;
        BlockPos pos = BlockPos.of(request.table());
        if (!player.level().hasChunkAt(pos) || !(player.level().getBlockEntity(pos) instanceof TableEntity table)
                || !table.inReach(player)) return;
        if (request.view() == View.LOBBY) {
            player.openMenu(new SimpleMenuProvider((id, inventory, viewer) ->
                    new PlatformTableMenu(id, inventory, table).openLobby(), Component.translatable("gui.minopp.seats.title")));
            return;
        }
        if (HandBinding.heldTable(player) != table) return;
        CardGame game = table.game();
        if (game.id != request.game()) return;
        if (table.revision() != request.revision()) {
            table.watch(player);
            return;
        }
        CardPlayer me = game.deAmputate(player.getUUID());
        if (request.view() == View.HAND || game.decisionFor(me.uuid) != null) {
            table.open(player);
        } else if (me.hand.stream().anyMatch(card -> card.uid == request.card())) {
            player.openMenu(new SimpleMenuProvider((id, inventory, viewer) ->
                    new PlatformTableMenu(id, inventory, table).beginChoice(request.card(), request.forceColor()),
                    Component.translatable("gui.minopp.seats.title")));
        }
    }
}
