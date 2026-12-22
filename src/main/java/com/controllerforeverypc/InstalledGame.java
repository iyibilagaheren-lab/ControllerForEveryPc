package com.controllerforeverypc;

import java.nio.file.Path;

public record InstalledGame(
        String title,
        String store,
        String storeId,
        Path installLocation,
        String publisher,
        ConsoleCategory category
) {
    public enum ConsoleCategory {
        PLAYSTATION,
        XBOX,
        OTHER
    }

    public InstalledGame withClassification(String resolvedPublisher, ConsoleCategory resolvedCategory) {
        return new InstalledGame(title, store, storeId, installLocation, resolvedPublisher, resolvedCategory);
    }
}
