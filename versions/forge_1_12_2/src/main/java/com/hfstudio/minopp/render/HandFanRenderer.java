package com.hfstudio.minopp.render;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

import com.hfstudio.minopp.block.BlockEntityMinoTable;
import com.hfstudio.minopp.block.TableBlock;
import com.hfstudio.minopp.gui.CardThemes;
import com.hfstudio.minopp.item.HandItem;
import com.hfstudio.minopp.render.HandFanMesh.Cache;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;

public class HandFanRenderer {
    private static final Map<BlockEntityMinoTable, Map<UUID, Cache[]>> CACHES = new WeakHashMap<>();

    private HandFanRenderer() {
    }

    public static CardMesh capture(ItemStack stack, boolean left) {
        Minecraft mc = Minecraft.getMinecraft();
        var binding = HandItem.renderBinding(stack);
        if (mc.world == null || binding == null || mc.world.provider.getDimension() != binding.dimension()
                || !mc.world.isBlockLoaded(binding.table())) return CardMesh.EMPTY;
        BlockEntityMinoTable table = TableBlock.get(mc.world, binding.table());
        if (table == null || table.tableCards().game() != binding.game()) return CardMesh.EMPTY;
        HandFanView view = HandFanView.capture(table.tableCards(), table.game(), binding.bearer(),
                mc.player == null ? null : mc.player.getUniqueID(), System.currentTimeMillis());
        Cache[] hands = CACHES.computeIfAbsent(table, key -> new HashMap<>())
                .computeIfAbsent(binding.bearer(), key -> new Cache[]{new Cache(), new Cache()});
        CardThemes themes = CardThemes.INSTANCE;
        return hands[left ? 1 : 0].update(view, themes.themeFor(binding.bearer()), left, TableCardArt.INSTANCE, themes.resourceRevision());
    }
}
