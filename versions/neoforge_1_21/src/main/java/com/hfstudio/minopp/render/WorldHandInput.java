package com.hfstudio.minopp.render;

import net.neoforged.neoforge.client.event.InputEvent;
import com.hfstudio.minopp.gui.ControlBindings;
import com.hfstudio.minopp.gui.WorldHandClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.world.InteractionHand;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;

public class WorldHandInput {
    private WorldHandInput() {
    }

    private static boolean active() {
        return Minecraft.getInstance().screen == null;
    }

    private static boolean shift() {
        return Screen.hasShiftDown();
    }

    public static void key(InputEvent.Key event) {
        if (!active() || event.getAction() == GLFW.GLFW_RELEASE) return;
        if (WorldHandClient.action(ControlBindings.key(event.getKey(), event.getScanCode()), event.getAction() == GLFW.GLFW_REPEAT, shift())) {
            for (KeyMapping mapping : Minecraft.getInstance().options.keyMappings)
                if (mapping.matches(event.getKey(), event.getScanCode())) {
                    mapping.setDown(false);
                    while (mapping.consumeClick()) {
                        // Consume queued vanilla actions only when the hand handles this key.
                    }
                }
        }
    }

    public static void mouse(InputEvent.MouseButton.Pre event) {
        if (!active() || event.getAction() != GLFW.GLFW_PRESS) return;
        boolean handled = WorldHandClient.action(ControlBindings.mouse(event.getButton()), false, shift());
        if (!handled && event.getButton() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) handled = WorldHandClient.rightClick();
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
