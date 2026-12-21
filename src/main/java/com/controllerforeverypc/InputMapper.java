package com.controllerforeverypc;

import java.util.HashSet;
import java.util.Set;

public class InputMapper {
    public static Set<String> pressedKeys(Profile profile, int buttons, short x, short y) {
        Set<String> keys = new HashSet<>();
        addButton(keys, profile, buttons, XInputController.A, "A");
        addButton(keys, profile, buttons, XInputController.B, "B");
        addButton(keys, profile, buttons, XInputController.X, "X");
        addButton(keys, profile, buttons, XInputController.Y, "Y");
        addButton(keys, profile, buttons, XInputController.LEFT_SHOULDER, "LB");
        addButton(keys, profile, buttons, XInputController.RIGHT_SHOULDER, "RB");
        addButton(keys, profile, buttons, XInputController.START, "Start");
        addButton(keys, profile, buttons, XInputController.BACK, "Back");
        addButton(keys, profile, buttons, XInputController.DPAD_UP, "DPadUp");
        addButton(keys, profile, buttons, XInputController.DPAD_DOWN, "DPadDown");
        addButton(keys, profile, buttons, XInputController.DPAD_LEFT, "DPadLeft");
        addButton(keys, profile, buttons, XInputController.DPAD_RIGHT, "DPadRight");

        int deadzone = profile.deadzone;
        addKey(keys, profile.leftStick.get("left"), x < -deadzone);
        addKey(keys, profile.leftStick.get("right"), x > deadzone);
        addKey(keys, profile.leftStick.get("down"), y < -deadzone);
        addKey(keys, profile.leftStick.get("up"), y > deadzone);
        return keys;
    }

    private static void addButton(Set<String> keys, Profile profile, int buttons, int flag, String name) {
        addKey(keys, profile.buttons.get(name), (buttons & flag) != 0);
    }

    private static void addKey(Set<String> keys, String key, boolean pressed) {
        if (pressed && key != null) {
            keys.add(key.toLowerCase(java.util.Locale.ROOT));
        }
    }
}
