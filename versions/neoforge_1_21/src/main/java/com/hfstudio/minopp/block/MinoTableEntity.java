package com.hfstudio.minopp.block;

import java.util.List;


import com.hfstudio.minopp.block.TableLobby.Seat;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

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
    protected void loadAdditional(CompoundTag tag, Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("topModel")) {
            readView(tag.getInt("topModel"), tag.getInt("deckLayers"));
            readSummary(tag.getCompound("summary"));
            readIdleView(tag.getCompound("idle"));
            return;
        }
        lobby.restore(tag.contains("seats") ? SEATS.parse(NbtOps.INSTANCE, tag.get("seats")).result().orElse(List.of()) : List.of());
        loadMatch(tag.getCompound("match"));
        award = tag.contains("award") ? ItemStack.parseOptional(registries, tag.getCompound("award")) : ItemStack.EMPTY;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, Provider registries) {
        super.saveAdditional(tag, registries);
        SEATS.encodeStart(NbtOps.INSTANCE, lobby.occupied()).result().ifPresent(value -> tag.put("seats", value));
        tag.put("match", saveMatch());
        if (!award.isEmpty()) tag.put("award", award.save(registries));
    }
}
