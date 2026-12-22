package com.controllerforeverypc;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class GameLibraryService {
    private final GameLibraryScanner scanner = new GameLibraryScanner();
    private final StoreMetadataClient metadataClient = new StoreMetadataClient();

    public List<InstalledGame> scan(boolean onlineMetadata) throws IOException {
        List<InstalledGame> games = new ArrayList<>(scanner.scan());
        int lookups = 0;
        List<InstalledGame> classified = new ArrayList<>(games.size());
        for (InstalledGame game : games) {
            InstalledGame.ConsoleCategory localCategory = GameClassifier.classify(game.title(), game.publisher());
            if (localCategory != InstalledGame.ConsoleCategory.OTHER) {
                classified.add(game.withClassification(game.publisher(), localCategory));
                continue;
            }
            if (!onlineMetadata || lookups >= 30) {
                classified.add(game);
                continue;
            }
            lookups++;
            StoreMetadataClient.Classification metadata = metadataClient.lookup(game);
            classified.add(metadata == null ? game : game.withClassification(metadata.publisher(), metadata.category()));
        }
        return List.copyOf(classified);
    }
}
