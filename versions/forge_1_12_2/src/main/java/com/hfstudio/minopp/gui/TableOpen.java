package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.block.TableBlock;
import com.hfstudio.minopp.game.CardGame;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.gui.MenuOpenRequest.View;
import com.hfstudio.minopp.item.HandItem;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.fml.common.eventhandler.Event.Result;

public class TableOpen implements IMessage, IMessageHandler<TableOpen, IMessage> {
    private MenuOpenRequest request;

    public TableOpen() {
    }

    public TableOpen(MenuOpenRequest request) {
        this.request = request;
    }

    @Override
    public void toBytes(ByteBuf output) {
        output.writeLong(request.table()).writeLong(request.game()).writeLong(request.revision());
        output.writeByte(request.view().ordinal()).writeInt(request.card()).writeBoolean(request.forceColor());
    }

    @Override
    public void fromBytes(ByteBuf input) {
        long table = input.readLong(), game = input.readLong(), revision = input.readLong();
        int view = input.readUnsignedByte();
        if (view >= View.values().length) throw new IllegalArgumentException("Invalid table view");
        request = new MenuOpenRequest(table, game, revision, View.values()[view], input.readInt(), input.readBoolean());
    }

    @Override
    public IMessage onMessage(TableOpen message, MessageContext context) {
        EntityPlayerMP player = context.getServerHandler().player;
        player.getServerWorld().addScheduledTask(() -> message.apply(player));
        return null;
    }

    public void apply(EntityPlayerMP player) {
        if (player.openContainer != player.inventoryContainer) return;
        BlockPos pos = BlockPos.fromLong(request.table());
        if (!player.world.isBlockLoaded(pos)) return;
        var table = TableBlock.get(player.world, pos);
        if (table == null || !table.inReach(player)) return;
        if (request.view() == View.ACTIVATE) {
            if (request.card() < 0 || request.card() >= EnumFacing.values().length) return;
            double reach = player.getEntityAttribute(EntityPlayerMP.REACH_DISTANCE).getAttributeValue();
            if (player.getHeldItemMainhand().isEmpty() && !player.isSpectator()
                    && player.getDistanceSq(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) < (reach + 3) * (reach + 3)
                    && !player.getServer().isBlockProtected(player.getServerWorld(), pos, player)
                    && player.world.getWorldBorder().contains(pos)) {
                var interaction = ForgeHooks.onRightClickBlock(player, EnumHand.MAIN_HAND, pos,
                        EnumFacing.values()[request.card()], ForgeHooks.rayTraceEyeHitVec(player, reach + 1));
                if (!interaction.isCanceled() && interaction.getUseBlock() != Result.DENY) table.use(player);
            }
            return;
        }
        if (request.view() == View.LOBBY) {
            table.open(player);
            if (player.openContainer instanceof TableMenu menu) {
                menu.openLobby();
                menu.detectAndSendChanges();
            }
            return;
        }
        if (HandItem.heldTable(player) != table) return;
        CardGame game = table.game();
        if (game.id != request.game()) return;
        if (table.revision() != request.revision()) {
            table.watch(player);
            return;
        }
        CardPlayer me = game.deAmputate(player.getUniqueID());
        if (request.view() == View.HAND || game.decisionFor(me.uuid) != null) {
            table.open(player);
        } else if (me.hand.stream().anyMatch(card -> card.uid == request.card())) {
            table.open(player);
            if (player.openContainer instanceof TableMenu menu) {
                menu.beginChoice(request.card(), request.forceColor());
                menu.detectAndSendChanges();
            }
        }
    }
}
