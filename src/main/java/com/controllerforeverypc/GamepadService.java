package com.controllerforeverypc;

import com.studiohartman.jamepad.ControllerManager;
import com.studiohartman.jamepad.ControllerState;

public class GamepadService implements AutoCloseable {
    private final ControllerManager manager = new ControllerManager(8);
    private boolean initialized;
    private boolean readFailed;
    private String error;

    public void start() {
        if (initialized) return;
        try {
            manager.initSDLGamepad();
            initialized = true;
        } catch (RuntimeException | LinkageError exception) {
            error = "Kol desteği başlatılamadı: " + exception.getMessage();
            System.err.println(error);
        }
    }

    public ConnectedController readFirstConnected() {
        if (!initialized || readFailed) return null;
        try {
            for (int index = 0; index < 8; index++) {
                ControllerState state = manager.getState(index);
                if (state.isConnected) {
                    return new ConnectedController(index, new GamepadSnapshot(
                            state.controllerType == null ? "Unknown controller" : state.controllerType,
                            state.a, state.b, state.x, state.y, state.lb, state.rb,
                            state.start, state.back, state.dpadUp, state.dpadDown,
                            state.dpadLeft, state.dpadRight, state.leftStickX,
                            state.leftStickY, state.rightStickX, state.rightStickY));
                }
            }
        } catch (RuntimeException | LinkageError exception) {
            error = "Kol okunamadı: " + exception.getMessage();
            readFailed = true;
            System.err.println(error);
        }
        return null;
    }

    public String error() {
        return error;
    }

    @Override
    public void close() {
        if (initialized) {
            manager.quitSDLGamepad();
            initialized = false;
        }
    }

    public record ConnectedController(int index, GamepadSnapshot state) {
        public String family() {
            String name = state.controllerName() == null
                    ? "" : state.controllerName().toLowerCase(java.util.Locale.ROOT);
            return name.contains("playstation") || name.contains("dualshock")
                    || name.contains("dualsense") || name.contains("ps4")
                    || name.contains("ps5") || name.contains("sony")
                    ? "PlayStation" : name.contains("xbox") || name.contains("xinput")
                    ? "Xbox" : "Other";
        }
    }
}
