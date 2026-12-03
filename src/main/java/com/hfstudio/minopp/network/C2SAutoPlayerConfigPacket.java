package com.hfstudio.minopp.network;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;

import com.hfstudio.minopp.block.BlockEntityMinoTable;
import com.hfstudio.minopp.entity.EntityAutoPlayer;
import com.hfstudio.minopp.item.ItemHandCards;
import com.hfstudio.minopp.util.Buf;
import com.hfstudio.minopp.util.Chat;

import io.netty.buffer.ByteBuf;

public class C2SAutoPlayerConfigPacket {

    public static final String ID = "minopp:auto_player_config";

    public static void handleC2S(EntityPlayerMP player, ByteBuf packet) {
        if (!player.canCommandSenderUseCommand(2, "")) return;
        int entityId = packet.readInt();
        boolean shouldDelete = packet.readBoolean();
        NBTTagCompound config = shouldDelete ? null : Buf.readNbt(packet);

        Entity entity = player.worldObj.getEntityByID(entityId);
        if (entity instanceof EntityAutoPlayer autoPlayer) {
            if (shouldDelete) {
                if (autoPlayer.tablePos != null) {
                    if (!ItemHandCards.isLoaded(player.worldObj, autoPlayer.tablePos)) {
                        player.addChatComponentMessage(Chat.translatable("game.minopp.play.bot_table_unavailable"));
                        return;
                    }
                    BlockEntityMinoTable table = ItemHandCards.getTable(player.worldObj, autoPlayer.tablePos);
                    if (table != null && table.seatOf(autoPlayer.getUniqueID()) >= 0) {
                        if (!table.leaveSeat(autoPlayer.getUniqueID())) {
                            player.addChatComponentMessage(Chat.translatable("game.minopp.play.bot_round_active"));
                        }
                        return;
                    }
                }
                autoPlayer.setDead();
            } else {
                autoPlayer.readConfigFromTag(config);
            }
        }
    }

    public static class Client {

        public static void sendC2S(EntityAutoPlayer autoPlayer) {
            ByteBuf packet = MinoNetwork.buffer();
            packet.writeInt(autoPlayer.getEntityId());
            packet.writeBoolean(false);
            Buf.writeNbt(packet, autoPlayer.writeConfigToTag());
            MinoNetwork.sendPacketToServer(ID, packet);
        }

        public static void sendDeleteC2S(EntityAutoPlayer autoPlayer) {
            ByteBuf packet = MinoNetwork.buffer();
            packet.writeInt(autoPlayer.getEntityId());
            packet.writeBoolean(true);
            MinoNetwork.sendPacketToServer(ID, packet);
        }
    }
}
