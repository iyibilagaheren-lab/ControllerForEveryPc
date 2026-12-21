package com.controllerforeverypc;

import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.win32.StdCallLibrary;
import com.sun.jna.Structure;

import java.util.List;

public class XInputController {
    public static final int DPAD_UP = 0x0001;
    public static final int DPAD_DOWN = 0x0002;
    public static final int DPAD_LEFT = 0x0004;
    public static final int DPAD_RIGHT = 0x0008;
    public static final int START = 0x0010;
    public static final int BACK = 0x0020;
    public static final int LEFT_SHOULDER = 0x0100;
    public static final int RIGHT_SHOULDER = 0x0200;
    public static final int A = 0x1000;
    public static final int B = 0x2000;
    public static final int X = 0x4000;
    public static final int Y = 0x8000;

    public interface XInput extends StdCallLibrary {
        int XInputGetState(int userIndex, State.ByReference state);
    }

    public interface KeyboardUser32 extends StdCallLibrary {
        void keybd_event(byte virtualKey, byte scanCode, int flags, Pointer extraInfo);
    }

    @Structure.FieldOrder({"packetNumber", "gamepad"})
    public static class State extends Structure {
        public int packetNumber;
        public Gamepad gamepad = new Gamepad();

        public static class ByReference extends State implements Structure.ByReference {
        }

        @Override
        protected List<String> getFieldOrder() {
            return List.of("packetNumber", "gamepad");
        }
    }

    @Structure.FieldOrder({"buttons", "leftTrigger", "rightTrigger", "thumbLX", "thumbLY", "thumbRX", "thumbRY"})
    public static class Gamepad extends Structure {
        public short buttons;
        public byte leftTrigger;
        public byte rightTrigger;
        public short thumbLX;
        public short thumbLY;
        public short thumbRX;
        public short thumbRY;
    }

    private XInput library;
    private boolean xinputLoadAttempted;
    private String unavailableReason;
    private KeyboardUser32 keyboard;
    private boolean keyboardLoadAttempted;
    private UnsatisfiedLinkError keyboardLoadFailure;

    public State read() {
        if (!xinputLoadAttempted) {
            xinputLoadAttempted = true;
            library = loadLibrary();
        }
        if (library == null) {
            return null;
        }
        State.ByReference state = new State.ByReference();
        try {
            return library.XInputGetState(0, state) == 0 ? state : null;
        } catch (UnsatisfiedLinkError exception) {
            unavailableReason = "XInput çağrısı başarısız oldu";
            System.err.println(unavailableReason + ": " + exception.getMessage());
            library = null;
            return null;
        }
    }

    public String unavailableReason() {
        return unavailableReason;
    }

    private XInput loadLibrary() {
        UnsatisfiedLinkError lastError = null;
        for (String name : List.of("xinput1_4", "xinput1_3", "xinput9_1_0")) {
            try {
                return Native.load(name, XInput.class);
            } catch (UnsatisfiedLinkError exception) {
                lastError = exception;
            }
        }
        unavailableReason = "XInput kitaplığı yüklenemedi";
        if (lastError != null) {
            System.err.println(unavailableReason + ": " + lastError.getMessage());
        }
        return null;
    }

    public void setKeyDown(String key, boolean down) {
        Integer vk = VirtualKeys.code(key);
        if (vk == null) {
            return;
        }
        try {
            keyboard().keybd_event(vk.byteValue(), (byte) 0,
                    down ? 0 : 0x0002, Pointer.NULL);
        } catch (UnsatisfiedLinkError exception) {
            throw new IllegalStateException("Windows klavye API'si kullanılamıyor", exception);
        }
    }

    private KeyboardUser32 keyboard() {
        if (!keyboardLoadAttempted) {
            keyboardLoadAttempted = true;
            try {
                keyboard = Native.load("user32", KeyboardUser32.class);
            } catch (UnsatisfiedLinkError exception) {
                keyboardLoadFailure = exception;
            }
        }
        if (keyboard == null) {
            throw new IllegalStateException("Windows klavye API'si yüklenemedi", keyboardLoadFailure);
        }
        return keyboard;
    }
}
