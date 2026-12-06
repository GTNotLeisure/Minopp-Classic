package com.hfstudio.minopp.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent.KeyInputEvent;
import net.minecraftforge.fml.relauncher.Side;
import org.lwjgl.input.Keyboard;

@Mod.EventBusSubscriber(modid = "minopp", value = Side.CLIENT)
public class WorldHandInput {
    private WorldHandInput() {
    }

    private static boolean active() {
        return Minecraft.getMinecraft().currentScreen == null;
    }

    private static boolean shift() {
        return Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
    }

    @SubscribeEvent
    public static void key(KeyInputEvent event) {
        if (!active() || !Keyboard.getEventKeyState()) return;
        int key = Keyboard.getEventKey() == 0 ? Keyboard.getEventCharacter() + 256 : Keyboard.getEventKey();
        if (WorldHandClient.action(ControlBindings.key(key, 0), Keyboard.isRepeatEvent(), shift())) {
            KeyBinding.setKeyBindState(key, false);
            for (KeyBinding mapping : Minecraft.getMinecraft().gameSettings.keyBindings)
                if (mapping.getKeyCode() == key)
                    while (mapping.isPressed()) {
                        // Consume queued vanilla actions only when the hand handles this key.
                    }
        }
    }

    @SubscribeEvent
    public static void mouse(MouseEvent event) {
        if (!active()) return;
        if (event.getButton() >= 0 && event.isButtonstate()) {
            boolean handled = WorldHandClient.action(ControlBindings.mouse(event.getButton()), false, shift());
            if (!handled && event.getButton() == 1) handled = WorldHandClient.rightClick();
            if (handled) event.setCanceled(true);
        }
        if (event.getDwheel() != 0 && WorldHandClient.scroll(event.getDwheel())) event.setCanceled(true);
    }
}
