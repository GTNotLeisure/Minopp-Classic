package com.hfstudio.minopp.gui;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public class ControlBindings {
    private static final Map<HandAction, KeyMapping> BINDINGS = new EnumMap<>(HandAction.class);

    static {
        for (HandAction action : HandAction.values()) {
            int key = switch (action) {
                case PLAY -> InputConstants.KEY_SPACE;
                case SHOUT -> InputConstants.KEY_U;
                case DOUBT -> InputConstants.KEY_C;
                case DRAW -> InputConstants.KEY_LCONTROL;
                case PREVIOUS -> InputConstants.KEY_LEFT;
                case NEXT -> InputConstants.KEY_RIGHT;
                case CONFIRM -> InputConstants.KEY_RETURN;
                case STACK -> InputConstants.KEY_S;
                case HAND -> InputConstants.KEY_R;
                case SHOUT_MODIFIER -> InputConstants.KEY_RCONTROL;
                case FLEX_MODIFIER -> InputConstants.KEY_LALT;
            };
            BINDINGS.put(action, new KeyMapping("key.minopp." + action.id, key, "key.categories.minopp"));
        }
    }

    private ControlBindings() {
    }

    public static void register(Consumer<KeyMapping> register) {
        for (HandAction action : HandAction.values()) register.accept(BINDINGS.get(action));
    }

    public static HandAction key(int key, int scanCode) {
        if (key == 0) return null;
        for (HandAction action : HandAction.values()) {
            KeyMapping mapping = BINDINGS.get(action);
            if (!action.modifier() && (mapping.matches(key, scanCode)
                    || key == InputConstants.KEY_NUMPADENTER && action == HandAction.CONFIRM
                    && mapping.matches(InputConstants.KEY_RETURN, 0))) return action;
        }
        return null;
    }

    public static HandAction mouse(int button) {
        for (HandAction action : HandAction.values())
            if (!action.modifier() && BINDINGS.get(action).matchesMouse(button)) return action;
        return null;
    }

    public static String display(HandAction action) {
        return BINDINGS.get(action).getTranslatedKeyMessage().getString();
    }

    public static boolean handKey(int key, int scanCode) {
        return BINDINGS.get(HandAction.HAND).matches(key, scanCode);
    }

    public static boolean inventoryKey(int key, int scanCode) {
        return Minecraft.getInstance().options.keyInventory.matches(key, scanCode);
    }

    public static boolean held(HandAction action) {
        InputConstants.Key key = KeyBindingHelper.getBoundKeyOf(BINDINGS.get(action));
        long window = Minecraft.getInstance().getWindow().getWindow();
        return key.getType() == InputConstants.Type.MOUSE
                ? GLFW.glfwGetMouseButton(window, key.getValue()) == GLFW.GLFW_PRESS
                : key.getType() == InputConstants.Type.KEYSYM && key.getValue() != GLFW.GLFW_KEY_UNKNOWN
                && InputConstants.isKeyDown(window, key.getValue());
    }

    public static boolean primaryMouseHeld() {
        return GLFW.glfwGetMouseButton(Minecraft.getInstance().getWindow().getWindow(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
    }

    public static boolean shoutHeld() {
        return held(HandAction.SHOUT_MODIFIER) || held(HandAction.SHOUT) || InputConstants.isKeyDown(Minecraft.getInstance().getWindow().getWindow(), InputConstants.KEY_LCONTROL);
    }
}
