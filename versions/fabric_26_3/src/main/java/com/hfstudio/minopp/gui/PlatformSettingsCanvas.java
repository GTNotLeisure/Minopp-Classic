package com.hfstudio.minopp.gui;


import com.hfstudio.minopp.render.TableGraphics;
import com.hfstudio.minopp.gui.ui.ClassicFieldSkin;
import net.minecraft.client.Minecraft;
import com.hfstudio.minopp.render.BotSkins;

import java.util.Comparator;
import java.util.PriorityQueue;
import java.util.UUID;

import org.joml.Matrix3x2f;

import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.renderer.RenderPipelines;


public class PlatformSettingsCanvas implements SettingsCanvas {
    private GuiGraphicsExtractor graphics;
    private final PriorityQueue<Layer> foreground = new PriorityQueue<>(
            Comparator.comparingDouble(Layer::elevation).thenComparingLong(Layer::sequence));
    private float elevation;
    private long sequence;

    private record Layer(float elevation, long sequence, Matrix3x2f pose, ScreenRectangle scissor,
                         Runnable contents) {
    }

    public void begin(GuiGraphicsExtractor graphics) {
        this.graphics = graphics;
        foreground.clear();
        elevation = 0;
        sequence = 0;
    }

    public void draw(GuiGraphicsExtractor graphics, Runnable contents) {
        begin(graphics);
        try {
            contents.run();
            end();
        } finally {
            foreground.clear();
            elevation = 0;
            this.graphics = null;
        }
    }

    @Override
    public void foreground(float elevation, Runnable contents) {
        foreground.add(new Layer(this.elevation + elevation, sequence++, new Matrix3x2f(graphics.pose()),
                graphics.scissorStack.peek(), contents));
    }

    public void end() {
        try {
            while (!foreground.isEmpty()) {
                Layer layer = foreground.remove();
                graphics.nextStratum();
                var pose = graphics.pose();
                pose.pushMatrix();
                pose.identity();
                if (layer.scissor() != null) {
                    ScreenRectangle clip = layer.scissor();
                    graphics.enableScissor(clip.left(), clip.top(), clip.right(), clip.bottom());
                }
                pose.set(layer.pose());
                elevation = layer.elevation();
                try {
                    layer.contents().run();
                } finally {
                    elevation = 0;
                    if (layer.scissor() != null) graphics.disableScissor();
                    pose.popMatrix();
                }
            }
        } finally {
            foreground.clear();
        }
    }

    public void push() {
        graphics.pose().pushMatrix();
    }

    public void pop() {
        graphics.pose().popMatrix();
    }

    public void translate(float x, float y, float z) {
        graphics.pose().translate(x, y);
    }

    public void scale(float x, float y, float z) {
        graphics.pose().scale(x, y);
    }

    public void rotate(float angle) {
        graphics.pose().rotate((float) Math.toRadians(angle));
    }

    public void shearY(float amount) {
        graphics.pose().mul(new Matrix3x2f(1, amount, 0, 1, 0, 0));
    }

    public void ring(float x, float y, float inner, float outer, int color) {
        TableGraphics.ring(graphics, x, y, inner, outer, color);
    }

    public void text(String text, int x, int y, int color, boolean shadow) {
        graphics.text(Minecraft.getInstance().font, text, x, y, PlatformText.fontColor(color), shadow);
    }

    public void texture(String texture, float x, float y, float width, float height, int tint) {
        texture(texture, x, y, width, height, TextureRegion.FULL, tint);
    }

    @Override
    public void texture(String texture, float x, float y, float width, float height, TextureRegion region, int tint) {
        push();
        translate(x, y, 0);
        scale(width / region.width(), height / region.height(), 1);
        graphics.blit(RenderPipelines.GUI_TEXTURED, SettingsResources.id(texture), 0, 0, region.x(), region.y(), region.width(), region.height(), region.textureWidth(), region.textureHeight(), tint);
        pop();
    }

    public void roundRect(int x, int y, int right, int bottom, int radius, int topColor, int bottomColor) {
        TableGraphics.roundRect(graphics, x, y, right, bottom, radius, topColor, bottomColor);
    }

    public void backdrop(int width, int height, int mouseX, int mouseY) {
        TableGraphics.backdrop(graphics, width, height, mouseX, mouseY);
    }

    public void scissor(int x, int y, int right, int bottom) {
        scissor((float) x, y, right, bottom);
    }

    @Override
    public void scissor(float x, float y, float right, float bottom) {
        var matrix = graphics.pose();
        ClipBounds bounds = ClipBounds.transform(x, y, right, bottom,
                matrix.m00(), matrix.m10(), matrix.m01(), matrix.m11(), matrix.m20(), matrix.m21());
        matrix.pushMatrix();
        matrix.identity();
        graphics.enableScissor(bounds.left(), bounds.top(), bounds.right(), bounds.bottom());
        matrix.popMatrix();
    }

    public void endScissor() {
        graphics.disableScissor();
    }

    public void field(SettingsField field) {
        var edit = field.widget();
        if (edit.getInnerWidth() == field.width) {
            extractField(edit);
            return;
        }
        edit.setBordered(false);
        edit.setWidth(field.width - 8);
        try {
            ClassicFieldSkin.draw(this, field.x, field.y, field.width, field.height,
                    () -> extractField(edit));
        } finally {
            edit.setWidth(field.width);
            edit.setBordered(true);
        }
    }

    private void extractField(EditBox edit) {
        var pose = graphics.pose();
        int x = edit.getX(), y = edit.getY();
        int screenX = (int) Math.floor(pose.m00() * x + pose.m10() * y + pose.m20());
        int screenY = (int) Math.floor(pose.m01() * x + pose.m11() * y + pose.m21());
        pose.pushMatrix();
        pose.translate(x - screenX, y - screenY);
        edit.setX(screenX);
        edit.setY(screenY);
        try {
            edit.extractRenderState(graphics, 0, 0, 0);
        } finally {
            edit.setX(x);
            edit.setY(y);
            pose.popMatrix();
        }
    }

    @Override
    public void tickField(SettingsField field) {
        ((ClassicCursor) field.widget()).minopp$tickClassicCursor();
    }

    @Override
    public void actionBar(String key, Object... args) {
        PlatformFeedback.notice(key, args);
    }

    public void sound(String name, float pitch, float volume) {
        PlatformAudio.ui(name, pitch, volume);
    }

    public void previewSound(String name, float pitch, float volume) {
        PlatformAudio.preview(name, pitch, volume);
    }

    public void head(UUID id, int x, int y, int size) {
        var info = Minecraft.getInstance().getConnection().getPlayerInfo(id);
        var skin = (info == null ? DefaultPlayerSkin.get(id) : info.getSkin()).body().texturePath();
        if (info == null) {
            String bot = ParticipantSkins.botSkin(id);
            if (bot != null) skin = BotSkins.get(bot).body().texturePath();
        }
        texture(skin.toString(), x + .5f, y + .5f, size - 1, size - 1, new TextureRegion(8, 8, 8, 8, 64, 64), -1);
        texture(skin.toString(), x, y, size, size, new TextureRegion(40, 8, 8, 8, 64, 64), -1);
    }
}
