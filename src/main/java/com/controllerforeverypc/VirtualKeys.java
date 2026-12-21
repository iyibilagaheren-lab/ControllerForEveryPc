package com.controllerforeverypc;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class VirtualKeys {
    private static final Map<String, Integer> CODES = new HashMap<>();

    static {
        put("enter", 0x0D);
        put("escape", 0x1B);
        put("left", 0x25);
        put("up", 0x26);
        put("right", 0x27);
        put("down", 0x28);
        put("a", 0x41);
        put("d", 0x44);
        put("e", 0x45);
        put("q", 0x51);
        put("s", 0x53);
        put("w", 0x57);
        put("x", 0x58);
        put("z", 0x5A);
    }

    private static void put(String key, int code) {
        CODES.put(key, code);
    }

    public static Integer code(String key) {
        return key == null ? null : CODES.get(key.toLowerCase(Locale.ROOT));
    }
}
