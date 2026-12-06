package com.hfstudio.minopp.mixin;

import com.hfstudio.minopp.gui.ClassicCursor;
import com.hfstudio.minopp.gui.ClassicCursor.Clock;
import net.minecraft.Util;
import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EditBox.class)
public abstract class ClassicTextInputMixin implements ClassicCursor {
    @Shadow
    private long focusedTime;

    @Unique
    private Clock minopp$cursor;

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

    @Redirect(method = "renderWidget", at = @At(value = "INVOKE", target = "Lnet/minecraft/Util;getMillis()J"))
    private long minopp$cursorTime() {
        return minopp$cursor == null ? Util.getMillis() : focusedTime + (minopp$cursor.visible() ? 0 : 300);
    }
}
