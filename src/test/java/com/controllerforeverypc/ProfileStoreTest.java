package com.controllerforeverypc;

import org.junit.jupiter.api.Test;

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
}
