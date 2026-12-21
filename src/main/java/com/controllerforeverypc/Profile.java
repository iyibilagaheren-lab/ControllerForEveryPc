package com.controllerforeverypc;

import java.util.LinkedHashMap;
import java.util.Map;

public class Profile {
    public String name = "Varsayilan";
    public int deadzone = 12000;
    public Map<String, String> buttons = new LinkedHashMap<>();
    public Map<String, String> leftStick = new LinkedHashMap<>();

    public static Profile defaultProfile() {
        Profile profile = new Profile();
        profile.buttons.put("A", "z");
        profile.buttons.put("B", "x");
        profile.buttons.put("X", "a");
        profile.buttons.put("Y", "s");
        profile.buttons.put("LB", "q");
        profile.buttons.put("RB", "e");
        profile.buttons.put("Start", "enter");
        profile.buttons.put("Back", "escape");
        profile.buttons.put("DPadUp", "up");
        profile.buttons.put("DPadDown", "down");
        profile.buttons.put("DPadLeft", "left");
        profile.buttons.put("DPadRight", "right");
        profile.leftStick.put("up", "w");
        profile.leftStick.put("down", "s");
        profile.leftStick.put("left", "a");
        profile.leftStick.put("right", "d");
        return profile;
    }
}
