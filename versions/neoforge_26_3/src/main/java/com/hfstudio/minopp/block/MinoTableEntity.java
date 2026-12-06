package com.hfstudio.minopp.block;

import java.util.List;

import com.hfstudio.minopp.block.TableLobby.Seat;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class MinoTableEntity extends TableEntity {

    private static final Codec<List<Seat>> SEATS = Seat.CODEC.listOf();

    @Override
    public CompoundTag getUpdateTag(Provider registries) {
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
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        disposeTable();
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        if (input.getInt("topModel").isPresent()) {
            readView(input.getIntOr("topModel", 0), input.getIntOr("deckLayers", 0));
            readSummary(input.read("summary", CompoundTag.CODEC).orElseGet(CompoundTag::new));
            readIdleView(input.read("idle", CompoundTag.CODEC).orElseGet(CompoundTag::new));
            return;
        }
        lobby.restore(input.read("seats", SEATS).orElse(List.of()));
        loadMatch(input.read("match", CompoundTag.CODEC).orElseGet(CompoundTag::new));
        award = input.read("award", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("seats", SEATS, lobby.occupied());
        output.store("match", CompoundTag.CODEC, saveMatch());
        if (!award.isEmpty()) output.store("award", ItemStack.CODEC, award);
    }
}
