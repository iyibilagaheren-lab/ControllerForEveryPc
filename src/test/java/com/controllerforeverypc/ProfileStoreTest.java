package com.controllerforeverypc;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ProfileStoreTest {
    @Test
    void defaultProfileIsComplete() {
        Profile profile = Profile.defaultProfile();
        assertTrue(profile.buttons.containsKey("A"));
        assertTrue(profile.leftStick.containsKey("up"));
    }

    @Test
    void virtualKeyMappingsAreDefined() {
        Profile profile = Profile.defaultProfile();
        profile.buttons.values().forEach(key ->
                assertNotNull(VirtualKeys.code(key)));
        profile.leftStick.values().forEach(key ->
                assertNotNull(VirtualKeys.code(key)));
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
        Profile profile = Profile.defaultProfile();
        Set<String> keys = InputMapper.pressedKeys(
                profile,
                XInputController.Y,
                (short) 0,
                (short) -13000
        );

        assertEquals(Set.of("s"), keys);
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
    void duplicateProfileNamesAreRejected(@TempDir Path tempDirectory) throws Exception {
        Path file = tempDirectory.resolve("profiles.json");
        String profile = """
                {"name":"duplicate","deadzone":12000,"buttons":{},"leftStick":{}}
                """;
        Files.writeString(file, "{\"profiles\":[" + profile.trim() + "," + profile.trim() + "]}");

        assertThrows(IllegalStateException.class, () -> ProfileStore.read(file));
    }
}
