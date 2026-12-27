package com.controllerforeverypc;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;

public class SettingsStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static Path configPath() {
        return ProfileStore.configPath().resolveSibling("settings.json");
    }

    public static AppPreferences load() {
        Path path = configPath();
        if (!Files.isRegularFile(path)) {
            return new AppPreferences();
        }
        try (var reader = Files.newBufferedReader(path)) {
            AppPreferences preferences = GSON.fromJson(reader, AppPreferences.class);
            if (preferences == null || preferences.theme == null) {
                throw new IllegalStateException("Uygulama ayarları geçersiz: " + path);
            }
            if (preferences.manualGameExecutables == null) {
                preferences.manualGameExecutables = new ArrayList<>();
            }
            if (preferences.manualGameFolders == null) {
                preferences.manualGameFolders = new ArrayList<>();
            }
            return preferences;
        } catch (IOException | JsonParseException exception) {
            throw new IllegalStateException("Uygulama ayarları okunamadı: " + path, exception);
        }
    }

    public static void save(AppPreferences preferences) {
        Path path = configPath();
        Path temporary = path.resolveSibling(path.getFileName() + ".tmp");
        try {
            Files.createDirectories(path.getParent());
            try (var writer = Files.newBufferedWriter(temporary)) {
                GSON.toJson(preferences, writer);
            }
            try {
                Files.move(temporary, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                        java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException exception) {
                Files.move(temporary, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Uygulama ayarları kaydedilemedi: " + path, exception);
        }
    }
}
