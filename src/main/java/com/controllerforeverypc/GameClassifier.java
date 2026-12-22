package com.controllerforeverypc;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Set;

public class GameClassifier {
    private static final Set<String> PLAYSTATION_TITLES = Set.of(
            "god of war", "horizon zero dawn", "horizon forbidden west", "days gone",
            "marvel's spider-man", "marvel's spider-man miles morales", "returnal",
            "ghost of tsushima", "uncharted", "ratchet & clank", "helldivers 2",
            "the last of us"
    );
    private static final Set<String> XBOX_TITLES = Set.of(
            "halo", "forza horizon", "forza motorsport", "gears 5", "sea of thieves",
            "state of decay", "grounded", "age of empires", "microsoft flight simulator",
            "starfield", "fallout", "the elder scrolls", "doom", "dishonored",
            "hi-fi rush", "psychonauts"
    );

    public static InstalledGame.ConsoleCategory classify(String title, String publisher) {
        String normalizedPublisher = normalize(publisher == null ? "" : publisher);
        if (containsAny(normalizedPublisher, "playstation pc", "playstation studios",
                "playstation publishing",
                "sony interactive entertainment", "sony computer entertainment", "nixxes")) {
            return InstalledGame.ConsoleCategory.PLAYSTATION;
        }
        if (containsAny(normalizedPublisher, "xbox game studios", "microsoft studios",
                "microsoft corporation", "bethesda softworks", "activision", "blizzard entertainment",
                "mojang")) {
            return InstalledGame.ConsoleCategory.XBOX;
        }

        String normalizedTitle = normalize(title == null ? "" : title);
        if (PLAYSTATION_TITLES.stream().anyMatch(normalizedTitle::contains)) {
            return InstalledGame.ConsoleCategory.PLAYSTATION;
        }
        if (XBOX_TITLES.stream().anyMatch(normalizedTitle::contains)) {
            return InstalledGame.ConsoleCategory.XBOX;
        }
        return InstalledGame.ConsoleCategory.OTHER;
    }

    private static boolean containsAny(String source, String... values) {
        for (String value : values) {
            if (source.contains(value)) return true;
        }
        return false;
    }

    private static String normalize(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }
}
