package com.hfstudio.minopp.gui;


import com.hfstudio.minopp.render.TableGraphics;
import com.hfstudio.minopp.gui.ui.ClassicFieldSkin;
import net.minecraft.client.Minecraft;
import com.hfstudio.minopp.render.BotSkins;

import java.util.UUID;

import org.joml.Matrix4f;

import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.gui.GuiGraphics;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;

public class PlatformSettingsCanvas implements SettingsCanvas {
    private GuiGraphics graphics;

    public void begin(GuiGraphics graphics) {
        this.graphics = graphics;
    }

    public void push() {
        graphics.pose().pushPose();
    }

    public void pop() {
        graphics.pose().popPose();
    }

    public void translate(float x, float y, float z) {
        graphics.pose().translate(x, y, z);
    }

    public void scale(float x, float y, float z) {
        graphics.pose().scale(x, y, z);
    }

    public void rotate(float angle) {
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(angle));
    }

    public void shearY(float amount) {
        graphics.pose().mulPose(new Matrix4f().m01(amount));
    }

    public void ring(float x, float y, float inner, float outer, int color) {
        TableGraphics.ring(graphics, x, y, inner, outer, color);
    }

    public void text(String text, int x, int y, int color, boolean shadow) {
        graphics.drawString(Minecraft.getInstance().font, text, x, y, color, shadow);
    }

    public void texture(String texture, float x, float y, float width, float height, int tint) {
        texture(texture, x, y, width, height, TextureRegion.FULL, tint);
    }

    @Override
    public void texture(String texture, float x, float y, float width, float height, TextureRegion region, int tint) {
        push();
        translate(x, y, 0);
        scale(width / region.width(), height / region.height(), 1);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.setColor((tint >> 16 & 255) / 255f, (tint >> 8 & 255) / 255f, (tint & 255) / 255f, (tint >>> 24) / 255f);
        graphics.blit(SettingsResources.id(texture), 0, 0, region.x(), region.y(), region.width(), region.height(), region.textureWidth(), region.textureHeight());
        graphics.setColor(1, 1, 1, 1);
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
        var matrix = graphics.pose().last().pose();
        ClipBounds bounds = ClipBounds.transform(x, y, right, bottom,
                matrix.m00(), matrix.m10(), matrix.m01(), matrix.m11(), matrix.m30(), matrix.m31());
        graphics.enableScissor(bounds.left(), bounds.top(), bounds.right(), bounds.bottom());
    }

    public void endScissor() {
        graphics.disableScissor();
    }

    public void field(SettingsField field) {
        var edit = field.widget();
        if (edit.getInnerWidth() == field.width) {
            edit.render(graphics, 0, 0, 0);
            return;
        }
        edit.setBordered(false);
        edit.setWidth(field.width - 8);
        try {
            ClassicFieldSkin.draw(this, field.x, field.y, field.width, field.height,
                    () -> edit.render(graphics, 0, 0, 0));
        } finally {
            edit.setWidth(field.width);
            edit.setBordered(true);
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
        var skin = (info == null ? DefaultPlayerSkin.get(id) : info.getSkin()).texture();
        if (info == null) {
            String bot = ParticipantSkins.botSkin(id);
            if (bot != null) skin = BotSkins.get(bot).texture();
        }
        texture(skin.toString(), x + .5f, y + .5f, size - 1, size - 1, new TextureRegion(8, 8, 8, 8, 64, 64), -1);
        texture(skin.toString(), x, y, size, size, new TextureRegion(40, 8, 8, 8, 64, 64), -1);
    }
}
