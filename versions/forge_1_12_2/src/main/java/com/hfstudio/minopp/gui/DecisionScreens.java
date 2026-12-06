package com.hfstudio.minopp.gui;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.game.DecisionTypes;
import com.hfstudio.minopp.game.PendingDecision;
import net.minecraft.util.math.BlockPos;

public class DecisionScreens {
    private static final Map<String, Factory> FACTORIES = new HashMap<>();

    private DecisionScreens() {
    }

    @FunctionalInterface
    public interface Factory {
        DecisionView create(BlockPos table, CardPlayer player, PendingDecision decision,
                            SettingsCanvas canvas, DecisionActions actions);
    }

    public static void register(String typeId, Factory factory) {
        DecisionTypes.get(typeId);
        Objects.requireNonNull(factory, "factory");
        if (FACTORIES.putIfAbsent(typeId, factory) != null)
            throw new IllegalArgumentException("Decision screen already registered: " + typeId);
    }

    public static DecisionView create(BlockPos table, CardPlayer player, PendingDecision decision,
                                      SettingsCanvas canvas, DecisionActions actions) {
        Factory factory = FACTORIES.get(decision.typeId);
        return factory == null ? null : Objects.requireNonNull(factory.create(table, player, decision, canvas, actions), "decision view");
    }
}
