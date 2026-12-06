package com.hfstudio.minopp.render;

import net.neoforged.neoforge.client.event.InputEvent;
import com.hfstudio.minopp.gui.ControlBindings;
import com.hfstudio.minopp.gui.SettingsKeys;
import com.hfstudio.minopp.gui.WorldHandClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.world.InteractionHand;
import com.mojang.blaze3d.platform.InputConstants;

public class WorldHandInput {
    private WorldHandInput() {
    }

    private static boolean active() {
        return Minecraft.getInstance().gui.screen() == null;
    }

    private static boolean shift() {
        return InputConstants.isKeyDown(InputConstants.KEY_LSHIFT) || InputConstants.isKeyDown(InputConstants.KEY_RSHIFT);
    }

    public static void key(InputEvent.Key event) {
        if (!active() || event.getAction() == InputConstants.RELEASE) return;
        if (WorldHandClient.action(ControlBindings.key(event.getKey(), event.getKeycode()), event.getAction() == InputConstants.REPEAT, shift())) {
            for (KeyMapping mapping : Minecraft.getInstance().options.keyMappings)
                if (mapping.matches(event.getKeyEvent())) {
                    mapping.setDown(false);
                    while (mapping.consumeClick()) {
                        // Consume queued vanilla actions only when the hand handles this key.
                    }
                }
        }
    }

    public static void mouse(InputEvent.MouseButton.Pre event) {
        if (!active() || event.getAction() != InputConstants.PRESS) return;
        int button = SettingsKeys.mouseButton(event.getButton());
        boolean handled = WorldHandClient.action(ControlBindings.mouse(button), false, shift());
        if (!handled && button == 1) handled = WorldHandClient.rightClick();
        if (handled) event.setCanceled(true);
    }

    public static void use(InputEvent.InteractionKeyMappingTriggered event) {
        if (active() && event.isUseItem() && event.getHand() == InteractionHand.MAIN_HAND && WorldHandClient.use()) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    public static void scroll(InputEvent.MouseScrollingEvent event) {
        if (active() && WorldHandClient.scroll(event.getScrollDeltaY())) event.setCanceled(true);
    }
}
