package com.controllerforeverypc;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class GameLibraryScanner {
    private static final Pattern VDF_PATH = Pattern.compile("\"path\"\\s+\"((?:\\\\.|[^\"])*)\"");
    private static final Pattern APP_ID = Pattern.compile("\"appid\"\\s+\"?(\\d+)\"?");
    private static final Pattern APP_NAME = Pattern.compile("\"name\"\\s+\"([^\"]+)\"");
    private static final Pattern INSTALL_DIR = Pattern.compile("\"installdir\"\\s+\"([^\"]+)\"");
    private static final Gson GSON = new Gson();
    private final List<Path> steamRootsOverride;
    private final Path epicManifestsOverride;
    private final List<Path> localGameRootsOverride;

    public GameLibraryScanner() {
        this(null, null, null);
    }

    GameLibraryScanner(List<Path> steamRootsOverride, Path epicManifestsOverride) {
        this(steamRootsOverride, epicManifestsOverride, List.of());
    }

    GameLibraryScanner(List<Path> steamRootsOverride, Path epicManifestsOverride,
                       List<Path> localGameRootsOverride) {
        this.steamRootsOverride = steamRootsOverride;
        this.epicManifestsOverride = epicManifestsOverride;
        this.localGameRootsOverride = localGameRootsOverride;
    }

    public List<InstalledGame> scan() throws IOException {
        return scan(List.of(), List.of());
    }

    public List<InstalledGame> scan(List<Path> manuallySelectedExecutables) throws IOException {
        return scan(manuallySelectedExecutables, List.of());
    }

    public List<InstalledGame> scan(List<Path> manuallySelectedExecutables, List<Path> manuallySelectedFolders)
            throws IOException {
        List<InstalledGame> games = new ArrayList<>();
        scanSteam(games);
        scanEpic(games);
        scanLocalGames(games, manuallySelectedExecutables, manuallySelectedFolders);
        return games.stream()
                .collect(java.util.stream.Collectors.toMap(
                        game -> game.store() + ":" + normalizedId(game),
                        game -> game,
                        (first, ignored) -> first,
                        java.util.LinkedHashMap::new))
                .values().stream().toList();
    }

    private void scanLocalGames(List<InstalledGame> games, List<Path> manuallySelectedExecutables,
                                List<Path> manuallySelectedFolders) throws IOException {
        Set<String> scannedExecutables = new HashSet<>();
        for (Path executable : manuallySelectedExecutables) {
            addLocalGame(executable, games, scannedExecutables);
        }
        Set<Path> roots = new LinkedHashSet<>(manuallySelectedFolders);
        roots.addAll(localGameRoots());
        for (Path root : roots) {
            if (isFilesystemRoot(root)) {
                System.err.println("Sürücü kökü oyun klasörü olarak taranmadı: " + root);
                continue;
            }
            if (!Files.isDirectory(root)) continue;
            try (var files = Files.walk(root, 5)) {
                for (Path executable : files
                        .filter(Files::isRegularFile)
                        .filter(GameLibraryScanner::isLikelyGameExecutable)
                        .sorted(Comparator.comparing(Path::toString, String.CASE_INSENSITIVE_ORDER))
                        .toList()) {
                    addLocalGame(executable, games, scannedExecutables);
                }
            }
        }
    }

    static boolean isFilesystemRoot(Path path) {
        return path.toAbsolutePath().normalize().getParent() == null;
    }

    private static void addLocalGame(Path executable, List<InstalledGame> games,
                                     Set<String> scannedExecutables) {
        if (executable == null || !Files.isRegularFile(executable)
                || !executable.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".exe")) {
            return;
        }
        Path normalized = executable.toAbsolutePath().normalize();
        String key = normalized.toString().toLowerCase(Locale.ROOT);
        if (!scannedExecutables.add(key)) return;

        String fileName = normalized.getFileName().toString();
        String title = fileName.substring(0, fileName.length() - 4);
        games.add(new InstalledGame(title, "Yerel", normalized.toString(), normalized, "",
                GameClassifier.classify(title, "")));
    }

    private static boolean isLikelyGameExecutable(Path executable) {
        String name = executable.getFileName().toString().toLowerCase(Locale.ROOT);
        return name.endsWith(".exe")
                && !name.matches("unins\\d*\\.exe")
                && !name.startsWith("uninstall")
                && !name.startsWith("setup")
                && !name.startsWith("install")
                && !name.startsWith("vc_redist")
                && !name.startsWith("vcredist")
                && !name.startsWith("dxsetup")
                && !name.startsWith("unitycrashhandler")
                && !name.equals("crashreportclient.exe");
    }

    private List<Path> localGameRoots() {
        if (localGameRootsOverride != null) return localGameRootsOverride;

        Set<Path> roots = new LinkedHashSet<>();
        String userProfile = System.getenv("USERPROFILE");
        if (userProfile != null && !userProfile.isBlank()) {
            Path profile = Path.of(userProfile);
            roots.add(profile.resolve("Games"));
            roots.add(profile.resolve("Documents").resolve("Games"));
        }
        for (Path drive : FileSystems.getDefault().getRootDirectories()) {
            roots.add(drive.resolve("Games"));
            roots.add(drive.resolve("XboxGames"));
            roots.add(drive.resolve("GOG Games"));
            roots.add(drive.resolve("Program Files").resolve("Games"));
            roots.add(drive.resolve("Program Files (x86)").resolve("Games"));
        }
        return List.copyOf(roots);
    }

    private static String normalizedId(InstalledGame game) {
        return game.store().equals("Yerel")
                ? game.storeId().toLowerCase(Locale.ROOT)
                : game.storeId();
    }

    private void scanSteam(List<InstalledGame> games) throws IOException {
        Set<Path> steamAppsDirectories = new LinkedHashSet<>();
        for (Path root : steamRoots()) {
            if (!Files.isDirectory(root)) continue;
            Path mainApps = root.resolve("steamapps");
            if (Files.isDirectory(mainApps)) {
                steamAppsDirectories.add(mainApps);
            }
            Path librariesFile = mainApps.resolve("libraryfolders.vdf");
            if (Files.isRegularFile(librariesFile)) {
                Matcher matcher = VDF_PATH.matcher(Files.readString(librariesFile));
                while (matcher.find()) {
                    Path library = Path.of(matcher.group(1).replace("\\\\", "\\"));
                    Path apps = library.resolve("steamapps");
                    if (Files.isDirectory(apps)) {
                        steamAppsDirectories.add(apps);
                    }
                }
            }
        }

        for (Path steamApps : steamAppsDirectories) {
            try (var manifests = Files.newDirectoryStream(steamApps, "appmanifest_*.acf")) {
                for (Path manifest : manifests) {
                    String content = Files.readString(manifest);
                    String id = find(APP_ID, content);
                    String title = find(APP_NAME, content);
                    String installDir = find(INSTALL_DIR, content);
                    if (id == null || title == null || installDir == null) continue;
                    Path location = steamApps.resolve("common").resolve(installDir).normalize();
                    if (Files.isDirectory(location)) {
                        games.add(new InstalledGame(title, "Steam", id, location, "",
                                GameClassifier.classify(title, "")));
                    }
                }
            }
        }
    }

    private Set<Path> steamRoots() {
        if (steamRootsOverride != null) {
            return new LinkedHashSet<>(steamRootsOverride);
        }
        Set<Path> roots = new LinkedHashSet<>();
        String[] candidates = {
                System.getenv("ProgramFiles(x86)"),
                System.getenv("ProgramFiles"),
                System.getenv("LOCALAPPDATA")
        };
        for (String candidate : candidates) {
            if (candidate != null && !candidate.isBlank()) {
                roots.add(Path.of(candidate).resolve("Steam"));
            }
        }
        try {
            Process process = new ProcessBuilder("reg", "query",
                    "HKCU\\Software\\Valve\\Steam", "/v", "SteamPath").redirectErrorStream(true).start();
            if (process.waitFor(2, java.util.concurrent.TimeUnit.SECONDS)) {
                String result = new String(process.getInputStream().readAllBytes());
                Matcher matcher = Pattern.compile("SteamPath\\s+REG_SZ\\s+(.+)", Pattern.CASE_INSENSITIVE).matcher(result);
                if (matcher.find()) {
                    roots.add(Path.of(matcher.group(1).trim().replace('/', '\\')));
                }
            } else {
                process.destroyForcibly();
            }
        } catch (IOException exception) {
            System.err.println("Steam kurulum yolu kayıt defterinden okunamadı: " + exception.getMessage());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
        return roots;
    }

    private void scanEpic(List<InstalledGame> games) throws IOException {
        if (epicManifestsOverride != null) {
            scanEpicManifests(epicManifestsOverride, games);
            return;
        }
        String programData = System.getenv("ProgramData");
        Path manifests = Path.of(programData == null ? "C:\\ProgramData" : programData,
                "Epic", "EpicGamesLauncher", "Data", "Manifests");
        scanEpicManifests(manifests, games);
    }

    private void scanEpicManifests(Path manifests, List<InstalledGame> games) throws IOException {
        if (!Files.isDirectory(manifests)) return;

        try (var files = Files.newDirectoryStream(manifests, "*.item")) {
            for (Path file : files) {
                try {
                    JsonObject item;
                    try (var reader = Files.newBufferedReader(file)) {
                        item = GSON.fromJson(reader, JsonObject.class);
                    }
                    if (item == null || item.has("bIsIncompleteInstall")
                            && item.get("bIsIncompleteInstall").getAsBoolean()) {
                        continue;
                    }
                    String title = string(item, "DisplayName");
                    String appName = string(item, "AppName");
                    String installLocation = string(item, "InstallLocation");
                    if (title == null || appName == null || installLocation == null) continue;

                    Path location = Path.of(installLocation);
                    if (!Files.isDirectory(location)) continue;
                    String id = string(item, "CatalogItemId");
                    String publisher = firstString(item, "PublisherDisplayName", "DeveloperDisplayName", "Publisher");
                    games.add(new InstalledGame(title, "Epic Games", id == null ? appName : id,
                            location, publisher == null ? "" : publisher,
                            GameClassifier.classify(title, publisher)));
                } catch (RuntimeException exception) {
                    System.err.println("Epic manifest geçersiz (" + file.getFileName() + "): " + exception.getMessage());
                }
            }
        }
    }

    private static String find(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? matcher.group(1) : null;
    }

    private static String string(JsonObject object, String key) {
        return object.has(key) && object.get(key).isJsonPrimitive()
                ? object.get(key).getAsString() : null;
    }

    private static String firstString(JsonObject object, String... keys) {
        for (String key : keys) {
            String value = string(object, key);
            if (value != null && !value.isBlank()) return value;
        }
        return null;
    }
}
