package com.hfstudio.minopp.render;

import net.minecraftforge.client.event.InputEvent;
import com.hfstudio.minopp.gui.ControlBindings;
import com.hfstudio.minopp.gui.WorldHandClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.world.InteractionHand;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(modid = "minopp", value = Dist.CLIENT)
public class WorldHandInput {
    private WorldHandInput() {
    }

    private static boolean active() {
        return Minecraft.getInstance().screen == null;
    }

    private static boolean shift() {
        return Screen.hasShiftDown();
    }

    @SubscribeEvent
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

    @SubscribeEvent
    public static void mouse(InputEvent.MouseButton.Pre event) {
        if (!active() || event.getAction() != GLFW.GLFW_PRESS) return;
        boolean handled = WorldHandClient.action(ControlBindings.mouse(event.getButton()), false, shift());
        if (!handled && event.getButton() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) handled = WorldHandClient.rightClick();
        if (handled) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void use(InputEvent.InteractionKeyMappingTriggered event) {
        if (active() && event.isUseItem() && event.getHand() == InteractionHand.MAIN_HAND && WorldHandClient.use()) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    @SubscribeEvent
    public static void scroll(InputEvent.MouseScrollingEvent event) {
        if (active() && WorldHandClient.scroll(event.getScrollDelta())) event.setCanceled(true);
    }
}
