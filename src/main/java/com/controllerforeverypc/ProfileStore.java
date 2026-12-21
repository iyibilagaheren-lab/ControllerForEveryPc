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
                || profile.deadzone < 0 || profile.deadzone > Short.MAX_VALUE
                || profile.buttons == null || profile.leftStick == null) {
            throw new IllegalStateException("Profil bilgileri geçersiz: " + path);
        }
        for (Map<String, String> mappings : List.of(profile.buttons, profile.leftStick)) {
            for (String key : mappings.values()) {
                if (key == null || VirtualKeys.code(key) == null) {
                    throw new IllegalStateException("Profilde desteklenmeyen tuş eşlemesi var: " + path);
                }
            }
        }
    }

    public static void save(List<Profile> profiles) {
        Path path = configPath();
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path)) {
                JsonObject root = new JsonObject();
                root.add("profiles", GSON.toJsonTree(profiles));
                GSON.toJson(root, writer);
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Profiller kaydedilemedi: " + path, exception);
        }
    }
}
