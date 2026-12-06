package com.hfstudio.minopp.render;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;

import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.gui.SettingsThemes;
import com.hfstudio.minopp.render.CardMesh.Artwork;
import net.minecraft.client.Minecraft;
import com.hfstudio.minopp.gui.SettingsResources;
import org.apache.logging.log4j.LogManager;

public class TableCardArt implements EffectFrame.Art {
    public static final TableCardArt INSTANCE = new TableCardArt();
    private final Map<String, SpriteContour> contours = new HashMap<>();
    private long revision = -1;

    private TableCardArt() {
    }

    @Override
    public List<Artwork> layers(CardFace face, String theme) {
        return artwork(face, theme, "back");
    }

    @Override
    public List<Artwork> back(CardFace face, boolean dark, String theme) {
        return artwork(face, theme, dark ? "back_dark" : "back");
    }

    private List<Artwork> artwork(CardFace face, String theme, String back) {
        var selected = SettingsThemes.INSTANCE.get(theme);
        List<String> layers = face == null ? List.of(back) : CardRenderRegistry.layers(face);
        List<Artwork> result = new ArrayList<>();
        for (String layer : layers) {
            var texture = SettingsThemes.INSTANCE.texture(selected, layer);
            result.add(texture == null ? new Artwork(null, 0xFFFFFF)
                    : new Artwork(texture, CardRenderRegistry.layerTint(face, selected.tint(), texture)));
        }
        return result;
    }

    @Override
    public String symbol(CardFace face, String theme) {
        String layer = CardRenderRegistry.symbol(face);
        if (layer == null) return null;
        var texture = SettingsThemes.INSTANCE.texture(SettingsThemes.INSTANCE.get(theme), layer);
        return texture == null ? null : texture.toString();
    }

    @Override
    public long revision() {
        return CardRenderRegistry.revision();
    }

    @Override
    public SpriteContour contour(String texture) {
        long current = SettingsThemes.INSTANCE.resourceRevision();
        if (current != revision) {
            contours.clear();
            revision = current;
        }
        return contours.computeIfAbsent(texture, key -> {
            try (InputStream input = Minecraft.getInstance().getResourceManager().open(SettingsResources.id(texture))) {
                BufferedImage image = ImageIO.read(input);
                if (image == null) throw new IOException("Unsupported sprite image");
                int width = image.getWidth(), height = image.getHeight();
                return SpriteContour.fromPixels(image.getRGB(0, 0, width, height, null, 0, width), width, height);
            } catch (IOException error) {
                LogManager.getLogger("minopp").warn("Unable to read card sprite contour {}", texture, error);
                return SpriteContour.EMPTY;
            }
        });
    }
}
