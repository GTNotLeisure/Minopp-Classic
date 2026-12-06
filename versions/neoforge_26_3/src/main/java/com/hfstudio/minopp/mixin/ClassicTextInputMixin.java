package com.hfstudio.minopp.mixin;

import com.hfstudio.minopp.gui.ClassicCursor;
import com.hfstudio.minopp.gui.ClassicCursor.Clock;
import com.hfstudio.minopp.gui.ClassicCursor.Selection;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.TextCursorUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EditBox.class)
public abstract class ClassicTextInputMixin implements ClassicCursor {
    @Unique
    private Clock minopp$cursor;

    @Unique
    private Selection minopp$selection;


    @Override
    public void minopp$useClassicCursor() {
        minopp$cursor = new Clock();
    }

    @Override
    public void minopp$tickClassicCursor() {
        minopp$cursor.tick();
    }

    @Inject(method = "setFocused", at = @At("HEAD"))
    private void minopp$resetCursor(boolean focused, CallbackInfo callback) {
        if (minopp$cursor != null && focused && !((EditBox) (Object) this).isFocused())
            minopp$cursor.reset();
    }

    @Inject(method = "extractWidgetRenderState", at = @At("HEAD"))
    private void minopp$beginSelection(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick,
                                       CallbackInfo callback) {
        minopp$selection = null;
    }

    @Redirect(method = "extractWidgetRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/TextCursorUtils;isCursorVisible(J)Z"))
    private boolean minopp$cursorVisible(long elapsed) {
        return minopp$cursor == null ? TextCursorUtils.isCursorVisible(elapsed) : minopp$cursor.visible();
    }

    @Redirect(method = "extractWidgetRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/TextCursorUtils;extractInsertCursor(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIII)V"))
    private void minopp$insertCursor(GuiGraphicsExtractor graphics, int x, int y, int color, int lineHeight) {
        TextCursorUtils.extractInsertCursor(graphics, x, y, minopp$cursor == null ? color : 0xFFD0D0D0, lineHeight);
    }

    @Redirect(method = "extractWidgetRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;textHighlight(IIIIZ)V"))
    private void minopp$select(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom, boolean invertText) {
        if (minopp$cursor == null) graphics.textHighlight(left, top, right, bottom, invertText);
        else minopp$selection = new Selection(left, top, right, bottom, invertText);
    }

    @Inject(method = "extractWidgetRenderState", at = @At("TAIL"))
    private void minopp$endSelection(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick,
                                     CallbackInfo callback) {
        Selection selection = minopp$selection;
        minopp$selection = null;
        if (selection != null)
            graphics.textHighlight(selection.left(), selection.top(), selection.right(), selection.bottom(), selection.invertText());
    }
}
