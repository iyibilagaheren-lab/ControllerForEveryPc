package com.controllerforeverypc;

import java.util.LinkedHashMap;
import java.util.Map;

public class Profile {
    public String name = "Varsayilan";
    public Map<String, ControllerSettings> controllers = new LinkedHashMap<>();

    public static Profile defaultProfile() {
        Profile profile = new Profile();
        profile.controllers.put("Xbox", defaultControllerSettings());
        profile.controllers.put("PlayStation", defaultControllerSettings());
        profile.controllers.put("Other", defaultControllerSettings());
        return profile;
    }

    public static ControllerSettings defaultControllerSettings() {
        ControllerSettings settings = new ControllerSettings();
        settings.buttons.put("A", "z");
        settings.buttons.put("B", "x");
        settings.buttons.put("X", "a");
        settings.buttons.put("Y", "s");
        settings.buttons.put("LB", "q");
        settings.buttons.put("RB", "e");
        settings.buttons.put("Start", "enter");
        settings.buttons.put("Back", "escape");
        settings.buttons.put("DPadUp", "up");
        settings.buttons.put("DPadDown", "down");
        settings.buttons.put("DPadLeft", "left");
        settings.buttons.put("DPadRight", "right");

        settings.leftStick.put("up", "w");
        settings.leftStick.put("down", "s");
        settings.leftStick.put("left", "a");
        settings.leftStick.put("right", "d");

        settings.rightStick.put("up", "i");
        settings.rightStick.put("down", "k");
        settings.rightStick.put("left", "j");
        settings.rightStick.put("right", "l");
        return settings;
    }

    public static class ControllerSettings {
        public int leftDeadzone = 12;
        public int rightDeadzone = 12;
        public double leftSensitivity = 1.0;
        public double rightSensitivity = 1.0;
        public Map<String, String> buttons = new LinkedHashMap<>();
        public Map<String, String> leftStick = new LinkedHashMap<>();
        public Map<String, String> rightStick = new LinkedHashMap<>();
    }
}
