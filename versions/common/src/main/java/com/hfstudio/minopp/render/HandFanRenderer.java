package com.hfstudio.minopp.render;

import java.util.Map;
import java.util.HashMap;
import java.util.UUID;
import java.util.WeakHashMap;

import com.hfstudio.minopp.block.TableEntity;
import com.hfstudio.minopp.gui.SettingsThemes;
import com.hfstudio.minopp.item.HandBinding;
import com.hfstudio.minopp.render.HandFanMesh.Cache;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

public class HandFanRenderer {
    private static final Map<TableEntity, Map<UUID, Cache[]>> CACHES = new WeakHashMap<>();

    private HandFanRenderer() {
    }

    public static CardMesh capture(ItemStack stack, boolean left) {
        Minecraft mc = Minecraft.getInstance();
        var binding = HandBinding.renderBinding(stack);
        if (mc.level == null || binding == null || !mc.level.dimension().equals(binding.table().dimension())
                || !mc.level.hasChunkAt(binding.table().pos())
                || !(mc.level.getBlockEntity(binding.table().pos()) instanceof TableEntity table)
                || table.tableCards().game() != binding.game()) return CardMesh.EMPTY;
        HandFanView view = HandFanView.capture(table.tableCards(), table.game(), binding.bearer(),
                mc.player == null ? null : mc.player.getUUID(), System.currentTimeMillis());
        Cache[] hands = CACHES.computeIfAbsent(table, key -> new HashMap<>())
                .computeIfAbsent(binding.bearer(), key -> new Cache[]{new Cache(), new Cache()});
        SettingsThemes themes = SettingsThemes.INSTANCE;
        return hands[left ? 1 : 0].update(view, themes.themeFor(binding.bearer()), left, TableCardArt.INSTANCE, themes.resourceRevision());
    }
}
