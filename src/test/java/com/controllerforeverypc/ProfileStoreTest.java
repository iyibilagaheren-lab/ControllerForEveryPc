package com.controllerforeverypc;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ProfileStoreTest {
    @Test
    void defaultProfileIsComplete() {
        Profile profile = Profile.defaultProfile();
        assertTrue(profile.controllers.containsKey("Xbox"));
        assertTrue(profile.controllers.get("Xbox").buttons.containsKey("A"));
        assertTrue(profile.controllers.get("Xbox").leftStick.containsKey("up"));
        assertTrue(profile.controllers.get("Xbox").rightStick.containsKey("up"));
    }

    @Test
    void virtualKeyMappingsAreDefined() {
        Profile profile = Profile.defaultProfile();
        profile.controllers.values().forEach(settings -> {
            settings.buttons.values().forEach(key -> assertNotNull(VirtualKeys.code(key)));
            settings.leftStick.values().forEach(key -> assertNotNull(VirtualKeys.code(key)));
            settings.rightStick.values().forEach(key -> assertNotNull(VirtualKeys.code(key)));
        });
    }

    @Test
    void launchersAreDetectedSeparately() {
        var status = PlatformDetector.launcherStatus(Set.of("steam.exe", "epicgameslauncher.exe"));
        assertTrue(status.get("Steam"));
        assertTrue(status.get("Epic Games"));
    }

    @Test
    void emulatorDetectionIsCaseIndependent() {
        assertEquals("PCSX2", PlatformDetector.runningEmulator(Set.of("pcsx2.exe")));
    }

    @Test
    void overlappingButtonAndStickMappingsProduceOneHeldKey() {
        Profile.ControllerSettings settings = Profile.defaultControllerSettings();
        settings.buttons.put("Y", "s");
        settings.leftStick.put("down", "s");
        Set<String> keys = InputMapper.pressedKeys(
                new GamepadSnapshot("Xbox", false, false, false, true, false, false,
                        false, false, false, false, false, false,
                        0, 0.8f, 0, 0),
                settings
        );

        assertEquals(Set.of("s"), keys);
    }

    @Test
    void rightStickUsesItsOwnDeadzoneAndMappings() {
        Profile.ControllerSettings settings = Profile.defaultControllerSettings();
        settings.leftDeadzone = 90;
        settings.rightDeadzone = 10;
        Set<String> keys = InputMapper.pressedKeys(
                new GamepadSnapshot("DualSense", false, false, false, false, false, false,
                        false, false, false, false, false, false,
                        0, 0, 0.2f, 0),
                settings
        );

        assertEquals(Set.of("l"), keys);
    }

    @Test
    void stickSensitivityAffectsDirectionThreshold() {
        Profile.ControllerSettings settings = Profile.defaultControllerSettings();
        settings.leftDeadzone = 20;
        settings.leftSensitivity = 2.0;
        Set<String> keys = InputMapper.pressedKeys(
                new GamepadSnapshot("Xbox", false, false, false, false, false, false,
                        false, false, false, false, false, false,
                        0.15f, 0, 0, 0),
                settings
        );

        assertEquals(Set.of("d"), keys);
    }

    @Test
    void invalidProfileIsReportedWithoutOverwritingFile(@TempDir Path tempDirectory) throws Exception {
        Path file = tempDirectory.resolve("profiles.json");
        String invalidJson = "{ invalid";
        Files.writeString(file, invalidJson);

        assertThrows(IllegalStateException.class, () -> ProfileStore.read(file));
        assertEquals(invalidJson, Files.readString(file));
    }

    @Test
    void legacySettingsInitializeManualGameLists() {
        AppPreferences preferences = new Gson().fromJson(
                "{\"theme\":\"SYSTEM\",\"onlineMetadata\":true}", AppPreferences.class);

        assertNotNull(preferences.manualGameExecutables);
        assertNotNull(preferences.manualGameFolders);
        assertTrue(preferences.manualGameExecutables.isEmpty());
        assertTrue(preferences.manualGameFolders.isEmpty());
    }

    @Test
    void duplicateProfileNamesAreRejected(@TempDir Path tempDirectory) throws Exception {
        Path file = tempDirectory.resolve("profiles.json");
        JsonObject first = JsonParser.parseString(new Gson().toJson(Profile.defaultProfile())).getAsJsonObject();
        JsonObject second = first.deepCopy();
        first.addProperty("name", "duplicate");
        second.addProperty("name", "duplicate");
        JsonArray profiles = new JsonArray();
        profiles.add(first);
        profiles.add(second);
        JsonObject root = new JsonObject();
        root.add("profiles", profiles);
        Files.writeString(file, root.toString());

        assertThrows(IllegalStateException.class, () -> ProfileStore.read(file));
    }

    @Test
    void legacyProfilesAreMigratedWithoutLosingMappings(@TempDir Path tempDirectory) throws Exception {
        Path file = tempDirectory.resolve("profiles.json");
        Files.writeString(file, """
                {"profiles":[{"name":"old","deadzone":12000,
                "buttons":{"A":"q"},"leftStick":{"up":"i","down":"k","left":"j","right":"l"}}]}
                """);

        Profile migrated = ProfileStore.read(file).getFirst();
        Profile.ControllerSettings xbox = migrated.controllers.get("Xbox");
        assertEquals("q", xbox.buttons.get("A"));
        assertEquals("i", xbox.leftStick.get("up"));
        assertTrue(xbox.leftDeadzone > 30 && xbox.leftDeadzone < 40);
        assertNotNull(migrated.controllers.get("PlayStation"));
    }

    @Test
    void publisherNamesClassifyConsoleBrands() {
        assertEquals(InstalledGame.ConsoleCategory.PLAYSTATION,
                GameClassifier.classify("Any title", "PlayStation PC LLC"));
        assertEquals(InstalledGame.ConsoleCategory.PLAYSTATION,
                GameClassifier.classify("Any title", "PlayStation Publishing LLC"));
        assertEquals(InstalledGame.ConsoleCategory.XBOX,
                GameClassifier.classify("Any title", "Xbox Game Studios"));
    }

    @Test
    void storePublisherMetadataIsClassified() {
        JsonObject data = JsonParser.parseString("""
                {"publishers":["PlayStation Publishing LLC"]}
                """).getAsJsonObject();

        StoreMetadataClient.Classification classification = StoreMetadataClient.fromPublishers(data);

        assertNotNull(classification);
        assertEquals(InstalledGame.ConsoleCategory.PLAYSTATION, classification.category());
    }

    @Test
    void controllerFamiliesRecognizePlayStationAndXbox() {
        GamepadSnapshot playstation = new GamepadSnapshot("DualSense Wireless Controller",
                false, false, false, false, false, false, false, false, false, false,
                false, false, 0, 0, 0, 0);
        GamepadSnapshot xbox = new GamepadSnapshot("Xbox Wireless Controller",
                false, false, false, false, false, false, false, false, false, false,
                false, false, 0, 0, 0, 0);

        assertEquals("PlayStation", new GamepadService.ConnectedController(0, playstation).family());
        assertEquals("Xbox", new GamepadService.ConnectedController(0, xbox).family());
    }

    @Test
    void steamAndEpicInstalledManifestsAreScanned(@TempDir Path tempDirectory) throws Exception {
        Path steam = tempDirectory.resolve("Steam");
        Path steamApps = steam.resolve("steamapps");
        Path steamGame = steamApps.resolve("common").resolve("Demo");
        Files.createDirectories(steamGame);
        Files.writeString(steamApps.resolve("appmanifest_42.acf"), """
                "AppState"
                {
                    "appid" "42"
                    "name" "Horizon Zero Dawn"
                    "installdir" "Demo"
                }
                """);

        Path epicManifests = tempDirectory.resolve("EpicManifests");
        Path epicGame = tempDirectory.resolve("EpicGame");
        Files.createDirectories(epicGame);
        Files.createDirectories(epicManifests);
        Files.writeString(epicManifests.resolve("invalid.item"), """
                {"DisplayName":"Bad manifest","AppName":"Broken",
                "InstallLocation":"%s","bIsIncompleteInstall":{}}
                """.formatted(epicGame.toString().replace("\\", "\\\\")));
        Files.writeString(epicManifests.resolve("epic.item"), """
                {"DisplayName":"Forza Horizon 5","AppName":"Forza5",
                "InstallLocation":"%s","bIsIncompleteInstall":false}
                """.formatted(epicGame.toString().replace("\\", "\\\\")));

        List<InstalledGame> games = new GameLibraryScanner(List.of(steam), epicManifests).scan();
        assertEquals(2, games.size());
        assertTrue(games.stream().anyMatch(game -> game.store().equals("Steam")
                && game.category() == InstalledGame.ConsoleCategory.PLAYSTATION));
        assertTrue(games.stream().anyMatch(game -> game.store().equals("Epic Games")
                && game.category() == InstalledGame.ConsoleCategory.XBOX));
    }

    @Test
    void localGameFoldersAreScannedWithoutInstallers(@TempDir Path tempDirectory) throws Exception {
        Path gameFolder = tempDirectory.resolve("Games").resolve("Example Game").resolve("Binaries");
        Files.createDirectories(gameFolder);
        Path gameExecutable = Files.writeString(gameFolder.resolve("ExampleGame.exe"), "");
        Files.writeString(gameFolder.resolve("unins000.exe"), "");
        Files.writeString(gameFolder.resolve("setup.exe"), "");

        GameLibraryScanner scanner = new GameLibraryScanner(List.of(),
                tempDirectory.resolve("EpicManifests"), List.of());
        List<InstalledGame> games = scanner.scan(List.of(), List.of(tempDirectory.resolve("Games")));

        assertEquals(1, games.size());
        assertEquals("ExampleGame", games.getFirst().title());
        assertEquals("Yerel", games.getFirst().store());
        assertEquals(gameExecutable.toAbsolutePath().normalize(), games.getFirst().installLocation());
    }

    @Test
    void manuallySelectedExecutableIsIncludedAndDeduplicated(@TempDir Path tempDirectory) throws Exception {
        Path executable = Files.writeString(tempDirectory.resolve("SelectedGame.exe"), "");
        GameLibraryScanner scanner = new GameLibraryScanner(List.of(),
                tempDirectory.resolve("EpicManifests"), List.of());

        List<InstalledGame> games = scanner.scan(List.of(executable, executable,
                tempDirectory.resolve("missing.exe")), List.of());

        assertEquals(1, games.size());
        assertEquals(executable.toAbsolutePath().normalize().toString(), games.getFirst().storeId());
    }

    @Test
    void driveRootsAreRejectedAsGameFolders(@TempDir Path tempDirectory) {
        Path driveRoot = Path.of(System.getProperty("user.home")).getRoot();

        assertTrue(GameLibraryScanner.isFilesystemRoot(driveRoot));
        assertFalse(GameLibraryScanner.isFilesystemRoot(tempDirectory));
    }

    @Test
    void localGamesAreNotSentToStoreMetadataLookup(@TempDir Path tempDirectory) throws Exception {
        Path executable = Files.writeString(tempDirectory.resolve("LocalGame.exe"), "");
        AtomicInteger metadataLookups = new AtomicInteger();
        StoreMetadataClient metadataClient = new StoreMetadataClient() {
            @Override
            public Classification lookup(InstalledGame game) {
                metadataLookups.incrementAndGet();
                return null;
            }
        };
        GameLibraryScanner scanner = new GameLibraryScanner(List.of(),
                tempDirectory.resolve("EpicManifests"), List.of());
        GameLibraryService service = new GameLibraryService(scanner, metadataClient);

        List<InstalledGame> games = service.scan(true, List.of(executable.toString()));

        assertEquals(1, games.size());
        assertEquals(0, metadataLookups.get());
    }
}
