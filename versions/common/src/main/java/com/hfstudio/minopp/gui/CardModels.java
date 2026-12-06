package com.hfstudio.minopp.gui;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Properties;

import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.game.CardType;
import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.data.StackData;

import net.minecraft.world.item.ItemStack;

public class CardModels {

    private static final Properties IDS = new Properties();

    static {
        try (InputStream input = Objects.requireNonNull(CardModels.class.getResourceAsStream("/minopp-card-models.properties"));
             InputStreamReader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
            IDS.load(reader);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private CardModels() {
    }

    public static ItemStack face(CardFace face) {
        ItemStack stack = stack(modelId(face));
        StackData.put(stack, "face", face.toTag().tag());
        return stack;
    }

    public static int modelId(CardFace face) {
        CardType type = face.type();
        String symbol = type.numbered && !type.customSymbol ? "num_" + face.number : "symbol_" + type.symbol;
        String id = IDS.getProperty(face.color.id() + "/" + symbol);
        return id == null ? 0 : Integer.parseInt(id);
    }

    public static int themedId(int modelId, int theme) {
        return modelId <= 0 ? 0 : theme * Integer.parseInt(IDS.getProperty("baseCount")) + modelId;
    }

    public static ItemStack stack(int modelId) {
        ItemStack stack = new ItemStack(Mino.HAND.get());
        if (modelId > 0) PlatformCardModel.apply(stack, modelId);
        return stack;
    }
}
