package com.controllerforeverypc;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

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
            try (Reader reader = Files.newBufferedReader(path)) {
                JsonObject root = GSON.fromJson(reader, JsonObject.class);
                Profile[] profiles = GSON.fromJson(root.get("profiles"), Profile[].class);
                if (profiles != null && profiles.length > 0) {
                    return new ArrayList<>(Arrays.asList(profiles));
                }
            } catch (IOException | RuntimeException ignored) {
            }
        }
        return new ArrayList<>(List.of(Profile.defaultProfile()));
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
