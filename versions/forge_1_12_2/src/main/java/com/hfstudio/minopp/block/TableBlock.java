package com.hfstudio.minopp.block;

import java.util.Locale;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.gui.MenuOpenRequest;
import com.hfstudio.minopp.gui.MenuOpenRequest.View;
import com.hfstudio.minopp.gui.TableOpen;
import com.hfstudio.minopp.gui.WorldHandClient;
import com.hfstudio.minopp.util.Chat;
import com.hfstudio.minopp.render.TableParticle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@Mod.EventBusSubscriber(modid = "minopp")
public class TableBlock extends Block {
    public enum Part implements IStringSerializable {
        X_LESS_Z_LESS, X_LESS_Z_MID, X_LESS_Z_MORE, X_MID_Z_LESS, X_MID_Z_MID, X_MID_Z_MORE, X_MORE_Z_LESS, X_MORE_Z_MID, X_MORE_Z_MORE;

        public String getName() {
            return name().toLowerCase(Locale.ROOT);
        }

        public BlockPos origin(BlockPos part) {
            return part.add(-ordinal() / 3, 0, -ordinal() % 3);
        }

        public BlockPos position(BlockPos origin) {
            return origin.add(ordinal() / 3, 0, ordinal() % 3);
        }
    }

    public static final PropertyEnum<Part> PART = PropertyEnum.create("part", Part.class);
    private static final AxisAlignedBB SHAPE = new AxisAlignedBB(0, 0, 0, 1, 14.9f / 16f, 1);

    public TableBlock() {
        super(Material.WOOD);
        setRegistryName(Mino.id("mino_table"));
        setTranslationKey("minopp.mino_table");
        setCreativeTab(Mino.TAB);
        setSoundType(SoundType.WOOD);
        setHardness(2);
        setDefaultState(blockState.getBaseState().withProperty(PART, Part.X_LESS_Z_LESS));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, PART);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(PART).ordinal();
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(PART, Part.values()[meta < 9 ? meta : 0]);
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE;
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return state.getValue(PART) == Part.X_LESS_Z_LESS;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new BlockEntityMinoTable();
    }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase who, ItemStack stack) {
        for (Part part : Part.values()) {
            if (part != Part.X_LESS_Z_LESS) world.setBlockState(part.position(pos), state.withProperty(PART, part), 2);
        }
        if (world.getTileEntity(pos) instanceof BlockEntityMinoTable table && who instanceof EntityPlayer)
            table.setOwner(who.getUniqueID());
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block neighbor, BlockPos neighborPos) {
        if (!world.isRemote) world.scheduleUpdate(pos, this, 1);
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        BlockPos origin = state.getValue(PART).origin(pos);
        for (Part part : Part.values())
            if (!world.isBlockLoaded(part.position(origin))) return;
        for (Part part : Part.values()) {
            IBlockState neighbor = world.getBlockState(part.position(origin));
            if (neighbor.getBlock() != this || neighbor.getValue(PART) != part) {
                world.setBlockToAir(pos);
                return;
            }
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean addHitEffects(IBlockState state, World world, RayTraceResult target, ParticleManager manager) {
        BlockPos pos = target.getBlockPos();
        double x = pos.getX() + world.rand.nextDouble();
        double z = pos.getZ() + world.rand.nextDouble();
        manager.addEffect(new TableParticle(world, x, pos.getY() + 0.9, z, 0, 0, 0)
                .multiplyVelocity(0.2F).multipleParticleScaleBy(0.6F));
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean addDestroyEffects(World world, BlockPos pos, ParticleManager manager) {
        manager.addBlockDestroyEffects(pos, Blocks.PLANKS.getStateFromMeta(1));
        return true;
    }

    public static BlockEntityMinoTable get(World world, BlockPos pos) {
        if (!world.isBlockLoaded(pos)) return null;
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() != Mino.TABLE) return null;
        BlockPos origin = state.getValue(PART).origin(pos);
        return world.isBlockLoaded(origin) && world.getTileEntity(origin) instanceof BlockEntityMinoTable table ? table : null;
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing side, float x, float y, float z) {
        if (hand != EnumHand.MAIN_HAND) return false;
        if (!player.getHeldItem(hand).isEmpty() && player.getHeldItem(hand).getItem() != Mino.HAND) return false;
        return !world.isRemote || Client.activate(world, pos, player, side);
    }

    @SideOnly(Side.CLIENT)
    public static class Client {
        public static boolean activate(World world, BlockPos pos, EntityPlayer player, EnumFacing side) {
            BlockEntityMinoTable table = get(world, pos);
            if (table == null) return false;
            if (player.getHeldItemMainhand().isEmpty()) {
                Mino.NETWORK.sendToServer(new TableOpen(new MenuOpenRequest(pos.toLong(), 0, 0, View.ACTIVATE, side.ordinal(), false)));
                return true;
            }
            if (WorldHandClient.use()) return true;
            if (table.game() != null) player.sendStatusMessage(Chat.translatable("game.minopp.play.no_player"), true);
            return false;
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getState().getBlock() != Mino.TABLE) return;
        BlockEntityMinoTable table = get(event.getWorld(), event.getPos());
        if (table != null && !table.canManage(event.getPlayer())) event.setCanceled(true);
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote) {
            BlockPos origin = state.getValue(PART).origin(pos);
            if (pos.equals(origin) && world.getTileEntity(origin) instanceof BlockEntityMinoTable table)
                table.disposeTable();
        }
        super.breakBlock(world, pos, state);
        if (world.isRemote) return;
        BlockPos origin = state.getValue(PART).origin(pos);
        for (Part part : Part.values()) {
            BlockPos other = part.position(origin);
            if (other.equals(pos) || !world.isBlockLoaded(other)) continue;
            IBlockState remaining = world.getBlockState(other);
            if (remaining.getBlock() == this && remaining.getValue(PART) == part) world.setBlockToAir(other);
        }
    }
}
