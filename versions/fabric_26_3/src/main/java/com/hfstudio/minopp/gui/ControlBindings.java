package com.hfstudio.minopp.gui;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.resources.Identifier;
import org.lwjgl.sdl.SDLMouse;
import org.lwjgl.system.MemoryStack;

public class ControlBindings {
    public static final Category CATEGORY = Category.register(Identifier.fromNamespaceAndPath("minopp", "controls"));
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
            BINDINGS.put(action, new KeyMapping("key.minopp." + action.id, key, CATEGORY));
        }
    }

    private ControlBindings() {
    }

    public static void register(Consumer<KeyMapping> register) {
        for (HandAction action : HandAction.values()) register.accept(BINDINGS.get(action));
    }

    public static HandAction key(int key, int scanCode) {
        if (key == 0) return null;
        KeyEvent event = new KeyEvent(key, scanCode, 0);
        for (HandAction action : HandAction.values()) {
            KeyMapping mapping = BINDINGS.get(action);
            if (!action.modifier() && (mapping.matches(event)
                    || key == InputConstants.KEY_NUMPADENTER && action == HandAction.CONFIRM
                    && mapping.matches(new KeyEvent(InputConstants.KEY_RETURN, 0, 0)))) return action;
        }
        return null;
    }

    public static HandAction mouse(int button) {
        for (HandAction action : HandAction.values()) {
            InputConstants.Key key = KeyMappingHelper.getBoundKeyOf(BINDINGS.get(action));
            if (!action.modifier() && key.getType() == InputConstants.Type.MOUSE && key.getValue() == SettingsKeys.nativeMouseButton(button))
                return action;
        }
        return null;
    }

    public static String display(HandAction action) {
        return BINDINGS.get(action).getTranslatedKeyMessage().getString();
    }

    public static boolean handKey(int key, int scanCode) {
        return BINDINGS.get(HandAction.HAND).matches(new KeyEvent(key, scanCode, 0));
    }

    public static boolean inventoryKey(int key, int scanCode) {
        return Minecraft.getInstance().options.keyInventory.matches(new KeyEvent(key, scanCode, 0));
    }

    public static boolean held(HandAction action) {
        InputConstants.Key key = KeyMappingHelper.getBoundKeyOf(BINDINGS.get(action));
        if (key.getType() != InputConstants.Type.MOUSE)
            return key.getValue() > 0 && InputConstants.isKeyDown(key.getValue());
        return mouseHeld(key.getValue());
    }

    private static boolean mouseHeld(int button) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            int buttons = SDLMouse.SDL_GetMouseState(stack.mallocFloat(1), stack.mallocFloat(1));
            return (buttons & (1 << (button - 1))) != 0;
        }
    }

    public static boolean primaryMouseHeld() {
        return mouseHeld(InputConstants.MOUSE_BUTTON_LEFT);
    }

    public static boolean shoutHeld() {
        return held(HandAction.SHOUT_MODIFIER) || held(HandAction.SHOUT) || InputConstants.isKeyDown(InputConstants.KEY_LCONTROL);
    }
}
