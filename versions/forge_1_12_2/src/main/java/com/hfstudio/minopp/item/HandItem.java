package com.hfstudio.minopp.item;

import java.util.UUID;
import java.util.Locale;

import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.entity.TableBot;
import com.hfstudio.minopp.item.HandRecovery.Inventory;
import com.hfstudio.minopp.item.HandRecovery.Notice;
import net.minecraft.world.WorldServer;
import net.minecraft.inventory.EntityEquipmentSlot;
import com.hfstudio.minopp.block.BlockEntityMinoTable;
import com.hfstudio.minopp.block.TableBlock;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.util.Chat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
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
    public record RenderBinding(int dimension, BlockPos table, long game, UUID bearer) {
    }

    public static RenderBinding renderBinding(ItemStack stack) {
        if (stack.getItem() != Mino.HAND || !stack.hasTagCompound()) return null;
        NBTTagCompound tag = stack.getTagCompound();
        if (tag.hasKey("renderBinding", 10)) tag = tag.getCompoundTag("renderBinding");
        return tag.hasKey("table") && tag.hasUniqueId("bearer")
                ? new RenderBinding(tag.getInteger("dimension"), BlockPos.fromLong(tag.getLong("table")), tag.getLong("game"), tag.getUniqueId("bearer")) : null;
    }

    public static ItemStack bindForRender(BlockEntityMinoTable table, UUID bearer) {
        NBTTagCompound binding = new NBTTagCompound();
        binding.setLong("table", table.getPos().toLong());
        binding.setInteger("dimension", table.getWorld().provider.getDimension());
        binding.setLong("game", table.game().id);
        binding.setUniqueId("bearer", bearer);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("renderBinding", binding);
        ItemStack stack = new ItemStack(Mino.HAND);
        stack.setTagCompound(tag);
        return stack;
    }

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

    public static boolean hasItem(BlockEntityMinoTable table, EntityPlayer player) {
        return table.game() != null && HandRecovery.hasItem(new Access(table, player));
    }

    public static void recover(BlockEntityMinoTable table, EntityPlayer player) {
        recover(table, player, true);
    }

    public static boolean recover(BlockEntityMinoTable table, EntityPlayer player, boolean requested) {
        if (table.game() == null || !player.isEntityAlive() || !table.inReach(player)) return false;
        CardPlayer seat = table.game().deAmputate(player.getUniqueID());
        return seat != null && !seat.eliminated && HandRecovery.recover(new Access(table, player), requested);
    }

    public static void clear(BlockEntityMinoTable table) {
        for (EntityPlayer player : table.getWorld().playerEntities) {
            boolean changed = false;
            for (int slot = 0; slot < player.inventory.getSizeInventory(); slot++) {
                ItemStack stack = player.inventory.getStackInSlot(slot);
                if (!belongsToTable(stack, table)) continue;
                player.inventory.setInventorySlotContents(slot, ItemStack.EMPTY);
                changed = true;
            }
            if (belongsToTable(player.inventory.getItemStack(), table)) {
                player.inventory.setItemStack(ItemStack.EMPTY);
                changed = true;
            }
            if (changed) new Access(table, player).sync();
        }
        if (table.getWorld() instanceof WorldServer server) for (CardPlayer seat : table.occupied()) {
            if (server.getEntityFromUuid(seat.uuid) instanceof TableBot bot)
                bot.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }
    }

    private static boolean belongsToTable(ItemStack stack, BlockEntityMinoTable table) {
        RenderBinding binding = renderBinding(stack);
        return binding != null && binding.dimension == table.getWorld().provider.getDimension() && binding.table.equals(table.getPos());
    }

    private record Access(BlockEntityMinoTable table, EntityPlayer player) implements Inventory<ItemStack> {
        @Override
        public int size() {
            return player.inventory.mainInventory.size();
        }

        @Override
        public int selected() {
            return player.inventory.currentItem;
        }

        @Override
        public ItemStack get(int slot) {
            return player.inventory.getStackInSlot(slot);
        }

        @Override
        public void set(int slot, ItemStack stack) {
            player.inventory.setInventorySlotContents(slot, stack);
        }

        @Override
        public ItemStack cursor() {
            return player.inventory.getItemStack();
        }

        @Override
        public void cursor(ItemStack stack) {
            player.inventory.setItemStack(stack);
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
            return sameTable(stack, table, player);
        }

        @Override
        public boolean valid(ItemStack stack) {
            return stack.hasTagCompound() && HandItem.valid(stack.getTagCompound(), table);
        }

        @Override
        public ItemStack issue() {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setLong("table", table.getPos().toLong());
            tag.setInteger("dimension", player.dimension);
            tag.setLong("game", table.game().id);
            tag.setUniqueId("bearer", player.getUniqueID());
            tag.setUniqueId("token", table.renew(player.getUniqueID()));
            ItemStack stack = new ItemStack(Mino.HAND);
            stack.setTagCompound(tag);
            return stack;
        }

        @Override
        public void sync() {
            player.inventory.markDirty();
            player.inventoryContainer.detectAndSendChanges();
            if (player.openContainer != player.inventoryContainer) player.openContainer.detectAndSendChanges();
            if (player instanceof EntityPlayerMP server) server.updateHeldItem();
        }

        @Override
        public void notice(Notice notice) {
            String key = switch (notice) {
                case FULL -> "hand_inventory_full";
                case IN_INVENTORY -> "hand_card_in_inventory";
                case RECOVERED -> "hand_recovered";
            };
            player.sendMessage(Chat.translatable("game.minopp.play." + key));
        }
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
                }
            }
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    public static boolean useOnTable(EntityPlayer player, BlockEntityMinoTable table) {
        ItemStack stack = player.getHeldItemMainhand();
        if (stack.getItem() != Mino.HAND) return false;
        if (table != null && sameTable(stack, table, player) && valid(stack.getTagCompound(), table) && table.inReach(player))
            table.open(player);
        else player.sendMessage(Chat.translatable("game.minopp.play.no_player"));
        return true;
    }

    public static BlockEntityMinoTable displayTable(EntityPlayer player) {
        ItemStack stack = player.getHeldItemMainhand();
        if (stack.getItem() != Mino.HAND || !stack.hasTagCompound()) return null;
        NBTTagCompound tag = stack.getTagCompound();
        BlockPos pos = BlockPos.fromLong(tag.getLong("table"));
        if (tag.getInteger("dimension") != player.dimension || !player.world.isBlockLoaded(pos)) return null;
        BlockEntityMinoTable table = TableBlock.get(player.world, pos);
        return table != null && sameTable(stack, table, player) && table.inReach(player) ? table : null;
    }

    public static BlockEntityMinoTable boundTable(EntityPlayer player) {
        ItemStack stack = player.getHeldItemMainhand();
        if (stack.getItem() != Mino.HAND || !stack.hasTagCompound()) return null;
        NBTTagCompound tag = stack.getTagCompound();
        BlockPos pos = BlockPos.fromLong(tag.getLong("table"));
        if (tag.getInteger("dimension") != player.dimension || !player.world.isBlockLoaded(pos)) return null;
        BlockEntityMinoTable table = TableBlock.get(player.world, pos);
        return table != null && sameTable(stack, table, player) && valid(tag, table) ? table : null;
    }

    public static BlockEntityMinoTable heldTable(EntityPlayer player) {
        BlockEntityMinoTable table = boundTable(player);
        return table != null && table.inReach(player) ? table : null;
    }

    @SubscribeEvent
    public static void chat(ServerChatEvent event) {
        String call = event.getMessage().toLowerCase(Locale.ROOT).replace(" ", "").replace("!", "").replace("\uFF01", "");
        if (!call.equals("mino") && !call.equals("uno") && !call.equals("minopp")) return;
        shout(event.getPlayer());
    }

    public static boolean shout(EntityPlayer player) {
        BlockEntityMinoTable table = boundTable(player);
        if (table == null) return false;
        table.handle(table.game().shoutMino(table.game().deAmputate(player.getUniqueID())), player);
        return true;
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
