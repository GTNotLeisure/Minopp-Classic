package com.hfstudio.minopp.item;

import java.util.UUID;
import java.util.Locale;

import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.block.BlockEntityMinoTable;
import com.hfstudio.minopp.block.TableBlock;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.util.Chat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = "minopp")
public class HandItem extends Item {
    public HandItem() {
        setRegistryName(Mino.id("hand_cards"));
        setTranslationKey("minopp.hand_cards");
        setMaxStackSize(1);
    }

    private static boolean sameTable(ItemStack stack, BlockEntityMinoTable table, EntityPlayer player) {
        NBTTagCompound tag = stack.getTagCompound();
        return stack.getItem() == Mino.HAND && tag != null && tag.getInteger("dimension") == player.dimension
                && tag.getLong("table") == table.getPos().toLong() && player.getUniqueID().equals(tag.getUniqueId("bearer"));
    }

    private static boolean valid(NBTTagCompound tag, BlockEntityMinoTable table) {
        if (table == null || table.game() == null || table.game().id != tag.getLong("game") || !tag.hasUniqueId("token"))
            return false;
        UUID id = tag.getUniqueId("bearer");
        CardPlayer seat = table.game().deAmputate(id);
        return seat != null && !seat.eliminated && tag.getUniqueId("token").equals(table.token(id));
    }

    public static void recover(BlockEntityMinoTable table, EntityPlayer player) {
        CardPlayer seat = table.game().deAmputate(player.getUniqueID());
        if (seat == null || seat.eliminated) return;
        int target = player.inventory.getFirstEmptyStack();
        ItemStack cursor = player.inventory.getItemStack();
        if (sameTable(cursor, table, player) && valid(cursor.getTagCompound(), table)) return;
        for (int i = 0; i < player.inventory.getSizeInventory(); i++) {
            ItemStack held = player.inventory.getStackInSlot(i);
            if (!sameTable(held, table, player)) continue;
            if (valid(held.getTagCompound(), table)) return;
            target = i;
        }
        if (target < 0) {
            player.sendMessage(Chat.translatable("game.minopp.play.hand_inventory_full"));
            return;
        }
        NBTTagCompound tag = new NBTTagCompound();
        tag.setLong("table", table.getPos().toLong());
        tag.setInteger("dimension", player.dimension);
        tag.setLong("game", table.game().id);
        tag.setUniqueId("bearer", seat.uuid);
        tag.setUniqueId("token", table.renew(seat.uuid));
        ItemStack hand = new ItemStack(Mino.HAND);
        hand.setTagCompound(tag);
        player.inventory.setInventorySlotContents(target, hand);
        player.inventory.markDirty();
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (!world.isRemote) {
            NBTTagCompound tag = stack.getTagCompound();
            if (tag == null || !tag.hasKey("table")) stack.shrink(1);
            else {
                BlockPos pos = BlockPos.fromLong(tag.getLong("table"));
                if (player.dimension != tag.getInteger("dimension") || !world.isBlockLoaded(pos))
                    player.sendMessage(Chat.translatable("game.minopp.play.hand_return_to_table"));
                else {
                    BlockEntityMinoTable table = TableBlock.get(world, pos);
                    if (!valid(tag, table)) stack.shrink(1);
                    else if (sameTable(stack, table, player) && table.inReach(player)) table.open(player);
                    else player.sendMessage(Chat.translatable("game.minopp.play.hand_return_to_table"));
                }
            }
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    private static BlockEntityMinoTable heldTable(EntityPlayer player) {
        ItemStack stack = player.getHeldItemMainhand();
        if (stack.getItem() != Mino.HAND || !stack.hasTagCompound()) return null;
        NBTTagCompound tag = stack.getTagCompound();
        if (tag.getInteger("dimension") != player.dimension) return null;
        BlockEntityMinoTable table = TableBlock.get(player.world, BlockPos.fromLong(tag.getLong("table")));
        return valid(tag, table) && sameTable(stack, table, player) && table.inReach(player) ? table : null;
    }

    @SubscribeEvent
    public static void chat(ServerChatEvent event) {
        String call = event.getMessage().toLowerCase(Locale.ROOT).replace(" ", "").replace("!", "").replace("\uFF01", "");
        if (!call.equals("mino") && !call.equals("uno") && !call.equals("minopp")) return;
        EntityPlayer player = event.getPlayer();
        BlockEntityMinoTable table = heldTable(player);
        if (table != null) table.handle(table.game().shoutMino(table.game().deAmputate(player.getUniqueID())), player);
    }

    @SubscribeEvent
    public static void attack(AttackEntityEvent event) {
        EntityPlayer player = event.getEntityPlayer();
        if (player.world.isRemote) return;
        BlockEntityMinoTable table = heldTable(player);
        if (table == null || table.game().deAmputate(event.getTarget().getUniqueID()) == null) return;
        table.handle(table.game().doubtMino(table.game().deAmputate(player.getUniqueID()), event.getTarget().getUniqueID()), player);
        event.setCanceled(true);
    }
}
