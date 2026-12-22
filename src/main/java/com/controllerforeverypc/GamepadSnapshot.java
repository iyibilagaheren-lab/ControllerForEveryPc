package com.controllerforeverypc;

public record GamepadSnapshot(
        String controllerName,
        boolean a,
        boolean b,
        boolean x,
        boolean y,
        boolean lb,
        boolean rb,
        boolean start,
        boolean back,
        boolean dpadUp,
        boolean dpadDown,
        boolean dpadLeft,
        boolean dpadRight,
        float leftStickX,
        float leftStickY,
        float rightStickX,
        float rightStickY
) {
}
