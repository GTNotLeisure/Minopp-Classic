package com.hfstudio.minopp.gui;


import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;

import net.minecraft.client.Minecraft;
import com.hfstudio.minopp.util.Chat;
import com.hfstudio.minopp.render.BotSkins;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;

public class PlatformSettingsCanvas implements SettingsCanvas {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final Deque<Scissor> scissors = new ArrayDeque<>();
    private final FloatBuffer matrix = BufferUtils.createFloatBuffer(16);
    private final IntBuffer scissorBox = BufferUtils.createIntBuffer(16);

    private record Scissor(boolean enabled, int x, int y, int width, int height) {
    }

    public void push() {
        GlStateManager.pushMatrix();
    }

    public void pop() {
        GlStateManager.popMatrix();
    }

    public void translate(float x, float y, float z) {
        GlStateManager.translate(x, y, z);
    }

    public void scale(float x, float y, float z) {
        GlStateManager.scale(x, y, z);
    }

    public void rotate(float angle) {
        GlStateManager.rotate(angle, 0, 0, 1);
    }

    public void shearY(float amount) {
        matrix.clear();
        for (int i = 0; i < 16; i++) matrix.put(i == 1 ? amount : i % 5 == 0 ? 1 : 0);
        matrix.flip();
        GlStateManager.multMatrix(matrix);
    }

    public void ring(float x, float y, float inner, float outer, int color) {
        TableGraphics.ring(x, y, inner, outer, color);
    }

    public void text(String text, int x, int y, int color, boolean shadow) {
        if (shadow) mc.fontRenderer.drawStringWithShadow(text, x, y, color);
        else mc.fontRenderer.drawString(text, x, y, color);
    }

    public void texture(String texture, float x, float y, float width, float height, int tint) {
        texture(texture, x, y, width, height, TextureRegion.FULL, tint);
    }

    @Override
    public void texture(String texture, float x, float y, float width, float height, TextureRegion region, int tint) {
        mc.getTextureManager().bindTexture(new ResourceLocation(texture));
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        GlStateManager.color((tint >> 16 & 255) / 255f, (tint >> 8 & 255) / 255f,
                (tint & 255) / 255f, (tint >>> 24) / 255f);
        push();
        translate(x, y, 0);
        scale(width / region.width(), height / region.height(), 1);
        Gui.drawModalRectWithCustomSizedTexture(0, 0, region.x(), region.y(), region.width(), region.height(), region.textureWidth(), region.textureHeight());
        pop();
        GlStateManager.color(1, 1, 1, 1);
    }

    public void roundRect(int x, int y, int right, int bottom, int radius, int topColor, int bottomColor) {
        TableGraphics.roundRect(x, y, right, bottom, radius, topColor, bottomColor);
    }

    public void backdrop(int width, int height, int mouseX, int mouseY) {
        TableGraphics.backdrop(width, height, mouseX, mouseY);
    }

    public void scissor(int x, int y, int right, int bottom) {
        scissor((float) x, y, right, bottom);
    }

    @Override
    public void scissor(float x, float y, float right, float bottom) {
        matrix.clear();
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, matrix);
        int f = new ScaledResolution(mc).getScaleFactor();
        ClipBounds bounds = ClipBounds.transform(x, y, right, bottom,
                matrix.get(0) * f, matrix.get(4) * f, matrix.get(1) * f, matrix.get(5) * f,
                matrix.get(12) * f, matrix.get(13) * f);
        scissorBox.clear();
        GL11.glGetInteger(GL11.GL_SCISSOR_BOX, scissorBox);
        Scissor previous = new Scissor(GL11.glIsEnabled(GL11.GL_SCISSOR_TEST),
                scissorBox.get(0), scissorBox.get(1), scissorBox.get(2), scissorBox.get(3));
        scissors.push(previous);
        int clipLeft = bounds.left(), clipBottom = mc.displayHeight - bounds.bottom();
        int clipRight = bounds.right(), clipTop = mc.displayHeight - bounds.top();
        if (previous.enabled()) {
            clipLeft = Math.max(clipLeft, previous.x());
            clipBottom = Math.max(clipBottom, previous.y());
            clipRight = Math.min(clipRight, previous.x() + previous.width());
            clipTop = Math.min(clipTop, previous.y() + previous.height());
        }
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(clipLeft, clipBottom, Math.max(0, clipRight - clipLeft), Math.max(0, clipTop - clipBottom));
    }

    public void endScissor() {
        Scissor previous = scissors.pop();
        GL11.glScissor(previous.x(), previous.y(), previous.width(), previous.height());
        if (previous.enabled()) GL11.glEnable(GL11.GL_SCISSOR_TEST);
        else GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }

    public void field(SettingsField field) {
        field.widget().drawTextBox();
    }

    @Override
    public void tickField(SettingsField field) {
        field.widget().updateCursorCounter();
    }

    @Override
    public void actionBar(String key, Object... args) {
        mc.player.sendStatusMessage(Chat.translatable(key, args), true);
    }

    public void sound(String name, float pitch, float volume) {
        PlatformAudio.ui(name, pitch, volume);
    }

    public void previewSound(String name, float pitch, float volume) {
        PlatformAudio.preview(name, pitch, volume);
    }

    public void head(UUID id, int x, int y, int size) {
        var info = mc.getConnection().getPlayerInfo(id);
        var skin = info == null ? DefaultPlayerSkin.getDefaultSkin(id) : info.getLocationSkin();
        if (info == null) {
            String bot = ParticipantSkins.botSkin(id);
            if (bot != null) skin = BotSkins.get(bot).texture();
        }
        texture(skin.toString(), x + .5f, y + .5f, size - 1, size - 1, new TextureRegion(8, 8, 8, 8, 64, 64), -1);
        texture(skin.toString(), x, y, size, size, new TextureRegion(40, 8, 8, 8, 64, 64), -1);
    }
}
