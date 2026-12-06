package com.hfstudio.minopp.block;

import java.util.List;

import net.minecraft.world.phys.AABB;

import com.hfstudio.minopp.block.TableLobby.Seat;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public class MinoTableEntity extends TableEntity {

    private static final Codec<List<Seat>> SEATS = Seat.CODEC.listOf();

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(getBlockPos()).inflate(20);
    }

    @Override
    public CompoundTag getUpdateTag() {
        return publicView();
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public MinoTableEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("topModel")) {
            readView(tag.getInt("topModel"), tag.getInt("deckLayers"));
            readSummary(tag.getCompound("summary"));
            readIdleView(tag.getCompound("idle"));
            return;
        }
        lobby.restore(tag.contains("seats") ? SEATS.parse(NbtOps.INSTANCE, tag.get("seats")).result().orElse(List.of()) : List.of());
        loadMatch(tag.getCompound("match"));
        award = tag.contains("award") ? ItemStack.of(tag.getCompound("award")) : ItemStack.EMPTY;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        SEATS.encodeStart(NbtOps.INSTANCE, lobby.occupied()).result().ifPresent(value -> tag.put("seats", value));
        tag.put("match", saveMatch());
        if (!award.isEmpty()) tag.put("award", award.save(new CompoundTag()));
    }
}
