package com.controllerforeverypc;

import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.win32.StdCallLibrary;

public class KeyboardInput {
    public interface User32 extends StdCallLibrary {
        void keybd_event(byte virtualKey, byte scanCode, int flags, Pointer extraInfo);
    }

    private User32 user32;

    public void setKeyDown(String key, boolean down) {
        Integer virtualKey = VirtualKeys.code(key);
        if (virtualKey == null) {
            throw new IllegalArgumentException("Desteklenmeyen klavye tuşu: " + key);
        }
        try {
            if (user32 == null) {
                user32 = Native.load("user32", User32.class);
            }
            user32.keybd_event(virtualKey.byteValue(), (byte) 0, down ? 0 : 0x0002, Pointer.NULL);
        } catch (UnsatisfiedLinkError exception) {
            throw new IllegalStateException("Windows klavye API'si kullanılamıyor", exception);
        }
    }
}
