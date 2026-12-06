package com.hfstudio.minopp.gui;

import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;

public record DecisionActions(BiConsumer<int[], UUID> answer, Runnable openHand, BooleanSupplier active) {
}
