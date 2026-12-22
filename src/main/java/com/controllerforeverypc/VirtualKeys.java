package com.controllerforeverypc;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class VirtualKeys {
    private static final Map<String, Integer> CODES = new HashMap<>();

    static {
        put("enter", 0x0D);
        put("escape", 0x1B);
        put("tab", 0x09);
        put("space", 0x20);
        put("shift", 0x10);
        put("ctrl", 0x11);
        put("alt", 0x12);
        put("left", 0x25);
        put("up", 0x26);
        put("right", 0x27);
        put("down", 0x28);
        for (char key = 'a'; key <= 'z'; key++) {
            put(String.valueOf(key), 0x41 + key - 'a');
        }
        for (char key = '0'; key <= '9'; key++) {
            put(String.valueOf(key), 0x30 + key - '0');
        }
        for (int key = 1; key <= 12; key++) {
            put("f" + key, 0x70 + key - 1);
        }
    }

    private static void put(String key, int code) {
        CODES.put(key, code);
    }

    public static Integer code(String key) {
        return key == null ? null : CODES.get(key.toLowerCase(Locale.ROOT));
    }
}
