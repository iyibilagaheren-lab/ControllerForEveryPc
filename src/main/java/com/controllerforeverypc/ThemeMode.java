package com.controllerforeverypc;

public enum ThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    @Override
    public String toString() {
        return switch (this) {
            case SYSTEM -> "Sistem";
            case LIGHT -> "Açık";
            case DARK -> "Koyu";
        };
    }
}
