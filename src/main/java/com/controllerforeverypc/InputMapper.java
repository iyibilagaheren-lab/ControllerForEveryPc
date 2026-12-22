package com.controllerforeverypc;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class InputMapper {
    public static Set<String> pressedKeys(GamepadSnapshot state, Profile.ControllerSettings settings) {
        Set<String> keys = new HashSet<>();
        addButton(keys, settings, "A", state.a());
        addButton(keys, settings, "B", state.b());
        addButton(keys, settings, "X", state.x());
        addButton(keys, settings, "Y", state.y());
        addButton(keys, settings, "LB", state.lb());
        addButton(keys, settings, "RB", state.rb());
        addButton(keys, settings, "Start", state.start());
        addButton(keys, settings, "Back", state.back());
        addButton(keys, settings, "DPadUp", state.dpadUp());
        addButton(keys, settings, "DPadDown", state.dpadDown());
        addButton(keys, settings, "DPadLeft", state.dpadLeft());
        addButton(keys, settings, "DPadRight", state.dpadRight());

        addStick(keys, settings.leftStick, state.leftStickX(), state.leftStickY(),
                settings.leftDeadzone, settings.leftSensitivity);
        addStick(keys, settings.rightStick, state.rightStickX(), state.rightStickY(),
                settings.rightDeadzone, settings.rightSensitivity);
        return keys;
    }

    private static void addButton(Set<String> keys, Profile.ControllerSettings settings, String name, boolean pressed) {
        addKey(keys, settings.buttons.get(name), pressed);
    }

    private static void addStick(Set<String> keys, java.util.Map<String, String> mappings,
                                 float x, float y, int deadzone, double sensitivity) {
        double threshold = Math.min(0.95, Math.max(0, deadzone) / 100.0);
        double scale = Math.max(0.1, Math.min(3.0, sensitivity));
        addKey(keys, mappings.get("left"), x * scale < -threshold);
        addKey(keys, mappings.get("right"), x * scale > threshold);
        addKey(keys, mappings.get("up"), y * scale < -threshold);
        addKey(keys, mappings.get("down"), y * scale > threshold);
    }

    private static void addKey(Set<String> keys, String key, boolean pressed) {
        if (pressed && key != null) {
            keys.add(key.toLowerCase(Locale.ROOT));
        }
    }
}
