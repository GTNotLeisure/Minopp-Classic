package com.hfstudio.minopp.block;

import com.hfstudio.minopp.Mino;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import com.hfstudio.minopp.item.HandBinding;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class TableBlock extends Block implements EntityBlock {

    public static final EnumProperty<TablePart> PART = EnumProperty.create("part", TablePart.class);
    private static final TablePart[] PARTS = TablePart.values();
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 14.9, 16);

    public TableBlock(Properties properties) {
        super(properties.strength(2).sound(SoundType.WOOD).noOcclusion());
        registerDefaultState(defaultBlockState().setValue(PART, TablePart.X_LESS_Z_LESS));
    }

    @Override
    public TableEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == TablePart.X_LESS_Z_LESS ? new MinoTableEntity(pos, state) : null;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (!(level instanceof ServerLevel server) || state.getValue(PART) != TablePart.X_LESS_Z_LESS) return null;
        return (world, pos, block, entity) -> {
            if (entity instanceof TableEntity table) table.tick(server);
        };
    }

    protected InteractionResult interact(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        ItemStack held = player.getMainHandItem();
        if (!held.isEmpty() && !held.is(Mino.HAND.get())) return InteractionResult.PASS;
        interact(state, level, pos, player);
        return InteractionResult.SUCCESS;
    }

    protected void interact(BlockState state, Level level, BlockPos pos, Player player) {
        BlockPos origin = state.getValue(PART).origin(pos);
        if (player instanceof ServerPlayer server && level.getBlockEntity(origin) instanceof TableEntity table
                && !HandBinding.useOnTable(server, origin)) table.use(player);
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        builder.add(PART);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        TablePart first = TablePart.facingPlayer(context.getHorizontalDirection());
        BlockPos origin = first.origin(context.getClickedPos());
        Level level = context.getLevel();
        Player player = context.getPlayer();
        for (TablePart part : PARTS) {
            BlockPos pos = part.position(origin);
            if (!level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)
                    || !level.getBlockState(pos).canBeReplaced(context)
                    || player != null && !player.mayUseItemAt(pos, context.getClickedFace(), context.getItemInHand())) {
                return null;
            }
        }
        return defaultBlockState().setValue(PART, first);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (!(level instanceof ServerLevel)) return;
        TablePart first = state.getValue(PART);
        BlockPos origin = first.origin(pos);
        for (TablePart part : PARTS) {
            if (part != first) level.setBlock(part.position(origin), state.setValue(PART, part), Block.UPDATE_ALL);
        }
        if (placer instanceof Player player && level.getBlockEntity(origin) instanceof TableEntity table)
            table.setOwner(player);
    }

    public static boolean mayBreak(Player player, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof TableBlock)) return true;
        BlockPos origin = state.getValue(PART).origin(pos);
        Level level = player.level();
        return level.hasChunkAt(origin) && (!(level.getBlockEntity(origin) instanceof TableEntity table) || table.mayBreak(player));
    }

    protected void dismantle(ServerLevel level, BlockPos pos, BlockState removed) {
        BlockPos origin = removed.getValue(PART).origin(pos);
        if (!pos.equals(origin) && level.hasChunkAt(origin)) {
            BlockState anchor = level.getBlockState(origin);
            if (anchor.is(this) && anchor.getValue(PART) == TablePart.X_LESS_Z_LESS) level.removeBlock(origin, false);
            return;
        }
        if (pos.equals(origin) && level.getBlockEntity(origin) instanceof TableEntity table) table.disposeTable();
        for (TablePart part : PARTS) {
            BlockPos other = part.position(origin);
            if (pos.equals(other) || !level.hasChunkAt(other)) continue;
            BlockState state = level.getBlockState(other);
            if (state.is(this) && state.getValue(PART) == part) level.removeBlock(other, false);
        }
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockPos origin = state.getValue(PART).origin(pos);
        for (TablePart part : PARTS)
            if (!level.hasChunkAt(part.position(origin))) return;
        for (TablePart part : PARTS) {
            BlockPos other = part.position(origin);
            BlockState neighbor = level.getBlockState(other);
            if (!neighbor.is(this) || neighbor.getValue(PART) != part) {
                level.removeBlock(pos, false);
                return;
            }
        }
    }
}
