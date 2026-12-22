package com.controllerforeverypc;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ProfileStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static Path configPath() {
        String appData = System.getenv("APPDATA");
        if (appData == null || appData.isBlank()) {
            appData = System.getProperty("user.home");
        }
        return Path.of(appData, "JOY Controller", "profiles.json");
    }

    public static Path sourceProfilesPath() {
        return Path.of("profiles.json");
    }

    public static List<Profile> load() {
        for (Path path : List.of(configPath(), sourceProfilesPath())) {
            if (!Files.isRegularFile(path)) {
                continue;
            }
            return read(path);
        }
        return new ArrayList<>(List.of(Profile.defaultProfile()));
    }

    static List<Profile> read(Path path) {
        JsonObject root;
        try (Reader reader = Files.newBufferedReader(path)) {
            root = GSON.fromJson(reader, JsonObject.class);
        } catch (IOException | JsonParseException exception) {
            throw new IllegalStateException("Profil dosyası okunamadı: " + path, exception);
        }
        if (root == null || !root.has("profiles") || !root.get("profiles").isJsonArray()) {
            throw new IllegalStateException("Profil dosyası geçersiz: " + path);
        }

        JsonArray profilesJson = root.getAsJsonArray("profiles");
        migrateLegacyProfiles(profilesJson);
        Profile[] profiles;
        try {
            profiles = GSON.fromJson(profilesJson, Profile[].class);
        } catch (JsonParseException exception) {
            throw new IllegalStateException("Profil dosyası geçersiz: " + path, exception);
        }
        if (profiles == null || profiles.length == 0) {
            throw new IllegalStateException("Profil dosyasında en az bir profil bulunmalı: " + path);
        }
        Set<String> names = new HashSet<>();
        for (Profile profile : profiles) {
            validate(profile, path);
            if (!names.add(profile.name)) {
                throw new IllegalStateException("Profil adları benzersiz olmalı: " + path);
            }
        }
        return new ArrayList<>(List.of(profiles));
    }

    private static void validate(Profile profile, Path path) {
        if (profile == null || profile.name == null || profile.name.isBlank()
                || profile.controllers == null || profile.controllers.isEmpty()) {
            throw new IllegalStateException("Profil bilgileri geçersiz: " + path);
        }
        for (Profile.ControllerSettings settings : profile.controllers.values()) {
            if (settings == null || settings.leftDeadzone < 0 || settings.leftDeadzone > 90
                    || settings.rightDeadzone < 0 || settings.rightDeadzone > 90
                    || settings.leftSensitivity < 0.1 || settings.leftSensitivity > 3
                    || settings.rightSensitivity < 0.1 || settings.rightSensitivity > 3
                    || settings.buttons == null || settings.leftStick == null || settings.rightStick == null) {
                throw new IllegalStateException("Kol profili geçersiz: " + path);
            }
            for (Map<String, String> mappings : List.of(settings.buttons, settings.leftStick, settings.rightStick)) {
                for (String key : mappings.values()) {
                    if (key == null || VirtualKeys.code(key) == null) {
                        throw new IllegalStateException("Profilde desteklenmeyen tuş eşlemesi var: " + path);
                    }
                }
            }
        }
    }

    private static void migrateLegacyProfiles(JsonArray profiles) {
        for (var element : profiles) {
            if (!element.isJsonObject()) continue;
            JsonObject profile = element.getAsJsonObject();
            if (profile.has("controllers") || !profile.has("buttons") || !profile.has("leftStick")) continue;

            Profile.ControllerSettings defaults = Profile.defaultControllerSettings();
            JsonObject legacyButtons = profile.getAsJsonObject("buttons");
            legacyButtons.entrySet().forEach(entry ->
                    defaults.buttons.put(entry.getKey(), entry.getValue().getAsString()));
            JsonObject legacyStick = profile.getAsJsonObject("leftStick");
            legacyStick.entrySet().forEach(entry ->
                    defaults.leftStick.put(entry.getKey(), entry.getValue().getAsString()));
            if (profile.has("deadzone")) {
                int rawDeadzone = profile.get("deadzone").getAsInt();
                defaults.leftDeadzone = Math.max(0, Math.min(90,
                        (int) Math.round(rawDeadzone * 100.0 / Short.MAX_VALUE)));
            }

            JsonObject controllers = new JsonObject();
            controllers.add("Xbox", GSON.toJsonTree(defaults));
            controllers.add("PlayStation", GSON.toJsonTree(Profile.defaultControllerSettings()));
            controllers.add("Other", GSON.toJsonTree(Profile.defaultControllerSettings()));
            profile.add("controllers", controllers);
            profile.remove("buttons");
            profile.remove("leftStick");
            profile.remove("deadzone");
        }
    }

    public static void save(List<Profile> profiles) {
        Path path = configPath();
        Path temporary = path.resolveSibling(path.getFileName() + ".tmp");
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(temporary)) {
                JsonObject root = new JsonObject();
                root.add("profiles", GSON.toJsonTree(profiles));
                GSON.toJson(root, writer);
            }
            try {
                Files.move(temporary, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                        java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException exception) {
                Files.move(temporary, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Profiller kaydedilemedi: " + path, exception);
        }
    }
}
