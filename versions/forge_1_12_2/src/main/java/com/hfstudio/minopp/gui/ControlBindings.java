package com.hfstudio.minopp.gui;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

public class ControlBindings {
    private static final Map<HandAction, KeyBinding> BINDINGS = new EnumMap<>(HandAction.class);

    static {
        for (HandAction action : HandAction.values()) {
            int key = switch (action) {
                case PLAY -> Keyboard.KEY_SPACE;
                case SHOUT -> Keyboard.KEY_U;
                case DOUBT -> Keyboard.KEY_C;
                case DRAW -> Keyboard.KEY_LCONTROL;
                case PREVIOUS -> Keyboard.KEY_LEFT;
                case NEXT -> Keyboard.KEY_RIGHT;
                case CONFIRM -> Keyboard.KEY_RETURN;
                case STACK -> Keyboard.KEY_S;
                case HAND -> Keyboard.KEY_R;
                case SHOUT_MODIFIER -> Keyboard.KEY_RCONTROL;
                case FLEX_MODIFIER -> Keyboard.KEY_LMENU;
            };
            BINDINGS.put(action, new ActionKeyBinding("key.minopp." + action.id, key, "key.categories.minopp"));
        }
    }

    private ControlBindings() {
    }

    public static void register() {
        for (HandAction action : HandAction.values()) ClientRegistry.registerKeyBinding(BINDINGS.get(action));
    }

    public static HandAction key(int key, int scanCode) {
        if (key == Keyboard.KEY_NONE) return null;
        for (HandAction action : HandAction.values()) {
            int configured = BINDINGS.get(action).getKeyCode();
            if (!action.modifier() && (configured == key || key == Keyboard.KEY_NUMPADENTER
                    && action == HandAction.CONFIRM && configured == Keyboard.KEY_RETURN)) return action;
        }
        return null;
    }

    public static HandAction mouse(int button) {
        return key(button - 100, 0);
    }

    public static String display(HandAction action) {
        return GameSettings.getKeyDisplayString(BINDINGS.get(action).getKeyCode());
    }

    public static boolean handKey(int key, int scanCode) {
        return key != Keyboard.KEY_NONE && BINDINGS.get(HandAction.HAND).getKeyCode() == key;
    }

    public static boolean inventoryKey(int key, int scanCode) {
        return key != Keyboard.KEY_NONE && Minecraft.getMinecraft().gameSettings.keyBindInventory.getKeyCode() == key;
    }

    public static boolean held(HandAction action) {
        int key = BINDINGS.get(action).getKeyCode();
        return key > 0 && key < Keyboard.KEYBOARD_SIZE ? Keyboard.isCreated() && Keyboard.isKeyDown(key)
                : key < 0 && Mouse.isCreated() && key + 100 >= 0 && key + 100 < Mouse.getButtonCount()
                && Mouse.isButtonDown(key + 100);
    }

    public static boolean primaryMouseHeld() {
        return Mouse.isButtonDown(0);
    }

    public static boolean shoutHeld() {
        return held(HandAction.SHOUT_MODIFIER) || held(HandAction.SHOUT) || Keyboard.isKeyDown(Keyboard.KEY_LCONTROL);
    }
}
