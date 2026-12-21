package com.controllerforeverypc;

import java.util.Map;
import java.util.Set;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.stream.Collectors;

public class PlatformDetector {
    public static final Map<String, Set<String>> LAUNCHERS = Map.of(
            "Steam", Set.of("steam.exe"),
            "Epic Games", Set.of("epicgameslauncher.exe")
    );

    public static final Map<String, Set<String>> EMULATORS = Map.of(
            "RetroArch", Set.of("retroarch.exe"),
            "Dolphin", Set.of("dolphin.exe"),
            "PCSX2", Set.of("pcsx2-qt.exe", "pcsx2.exe"),
            "RPCS3", Set.of("rpcs3.exe"),
            "Cemu", Set.of("cemu.exe"),
            "Yuzu / Lemonade", Set.of("yuzu.exe", "suyu.exe", "lemonade.exe")
    );

    public static Set<String> processNames() {
        return ProcessHandle.allProcesses()
                .map(ProcessHandle::info)
                .map(info -> info.command())
                .filter(java.util.Optional::isPresent)
                .map(java.util.Optional::get)
                .map(command -> command.replace('\\', '/'))
                .map(command -> command.substring(command.lastIndexOf('/') + 1))
                .map(name -> name.toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());
    }

    public static Map<String, Boolean> launcherStatus(Set<String> processNames) {
        Map<String, Boolean> status = new LinkedHashMap<>();
        LAUNCHERS.forEach((name, processes) ->
                status.put(name, processes.stream().anyMatch(processNames::contains)));
        return status;
    }

    public static String runningEmulator(Set<String> processNames) {
        for (Map.Entry<String, Set<String>> emulator : EMULATORS.entrySet()) {
            if (emulator.getValue().stream().anyMatch(processNames::contains)) {
                return emulator.getKey();
            }
        }
        return null;
    }
}
