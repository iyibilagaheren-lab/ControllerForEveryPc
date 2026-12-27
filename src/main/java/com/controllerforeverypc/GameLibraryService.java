package com.controllerforeverypc;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class GameLibraryService {
    private final GameLibraryScanner scanner;
    private final StoreMetadataClient metadataClient;

    public GameLibraryService() {
        this(new GameLibraryScanner(), new StoreMetadataClient());
    }

    GameLibraryService(GameLibraryScanner scanner, StoreMetadataClient metadataClient) {
        this.scanner = scanner;
        this.metadataClient = metadataClient;
    }

    public List<InstalledGame> scan(boolean onlineMetadata) throws IOException {
        return scan(onlineMetadata, List.of(), List.of());
    }

    public List<InstalledGame> scan(boolean onlineMetadata, List<String> manualExecutables)
            throws IOException {
        return scan(onlineMetadata, manualExecutables, List.of());
    }

    public List<InstalledGame> scan(boolean onlineMetadata, List<String> manualExecutables,
                                   List<String> manualFolders) throws IOException {
        List<Path> selectedExecutables = manualExecutables.stream().map(Path::of).toList();
        List<Path> selectedFolders = manualFolders.stream().map(Path::of).toList();
        List<InstalledGame> games = new ArrayList<>(scanner.scan(selectedExecutables, selectedFolders));
        int lookups = 0;
        List<InstalledGame> classified = new ArrayList<>(games.size());
        for (InstalledGame game : games) {
            InstalledGame.ConsoleCategory localCategory = GameClassifier.classify(game.title(), game.publisher());
            if (localCategory != InstalledGame.ConsoleCategory.OTHER) {
                classified.add(game.withClassification(game.publisher(), localCategory));
                continue;
            }
            if (!onlineMetadata || !isStoreGame(game) || lookups >= 30) {
                classified.add(game);
                continue;
            }
            lookups++;
            StoreMetadataClient.Classification metadata = metadataClient.lookup(game);
            classified.add(metadata == null ? game : game.withClassification(metadata.publisher(), metadata.category()));
        }
        return List.copyOf(classified);
    }

    private static boolean isStoreGame(InstalledGame game) {
        return game.store().equals("Steam") || game.store().equals("Epic Games");
    }
}
