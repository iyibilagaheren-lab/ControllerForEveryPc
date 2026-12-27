package com.controllerforeverypc;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class JoyControllerApp extends Application {
    private static final List<String> NAVIGATION = List.of(
            "Genel Bakış", "PlayStation", "Xbox", "Eski Emülatör", "Steam", "Epic Games", "Yerel Oyunlar",
            "Kol Ayarları", "Ayarlar"
    );
    private static final List<String> BUTTON_KEYS = List.of(
            "A", "B", "X", "Y", "LB", "RB", "Start", "Back",
            "DPadUp", "DPadDown", "DPadLeft", "DPadRight"
    );
    private static final Map<String, String> PLAYSTATION_BUTTON_LABELS = Map.of(
            "A", "Cross", "B", "Circle", "X", "Square", "Y", "Triangle",
            "LB", "L1", "RB", "R1", "Start", "Options", "Back", "Share / Create"
    );
    private static final List<String> DIRECTIONS = List.of("up", "down", "left", "right");

    private final GamepadService gamepads = new GamepadService();
    private final KeyboardInput keyboard = new KeyboardInput();
    private final GameLibraryService gameLibrary = new GameLibraryService();
    private final Set<String> pressedKeys = new HashSet<>();
    private final Map<String, TextField> mappingInputs = new LinkedHashMap<>();
    private final ExecutorService background = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "joy-background");
        thread.setDaemon(true);
        return thread;
    });

    private List<Profile> profiles;
    private Profile activeProfile;
    private Profile.ControllerSettings controllerSettings;
    private AppPreferences preferences;
    private List<InstalledGame> installedGames = List.of();
    private String selectedFamily = "Xbox";
    private String connectedFamily = "Xbox";
    private String connectedControllerName;
    private String activePage = "Genel Bakış";
    private BorderPane root;
    private VBox pageBody;
    private Label controllerStatus;
    private Label overviewControllerStatus;
    private Label pageHeading;
    private Label pageSubtitle;
    private Label libraryStatus;
    private Button libraryRefresh;
    private ComboBox<String> profileSelector;
    private ComboBox<String> familySelector;
    private Timeline controllerTimer;
    private boolean libraryScanRunning;

    @Override
    public void start(Stage stage) {
        try {
            profiles = ProfileStore.load();
            activeProfile = profiles.getFirst();
            preferences = SettingsStore.load();
        } catch (IllegalStateException exception) {
            showError("Ayarlar yüklenemedi", exception.getMessage());
            Platform.exit();
            return;
        }

        root = new BorderPane();
        root.getStyleClass().add("app-root");
        root.setLeft(createSidebar());

        VBox main = new VBox(0);
        main.getStyleClass().add("main-content");
        main.getChildren().add(createHeader());
        pageBody = new VBox(18);
        pageBody.getStyleClass().add("page-body");
        ScrollPane scroll = new ScrollPane(pageBody);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("page-scroll");
        VBox.setVgrow(scroll, Priority.ALWAYS);
        main.getChildren().add(scroll);
        root.setCenter(main);

        Scene scene = new Scene(root, 1100, 760);
        scene.getStylesheets().add(getClass().getResource("/app.css").toExternalForm());
        stage.setTitle("JOY | Oyun Kolu Merkezi");
        stage.setMinWidth(900);
        stage.setMinHeight(650);
        stage.setScene(scene);
        stage.setOnCloseRequest(event -> shutdown());
        applyTheme();
        navigate("Genel Bakış");
        stage.show();
        startControllerPolling();
        refreshLibrary();
    }

    private VBox createSidebar() {
        VBox sidebar = new VBox(8);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(230);
        sidebar.setPadding(new Insets(25, 12, 16, 12));

        Label brand = new Label("JOY");
        brand.getStyleClass().add("brand");
        Label tagline = new Label("CONTROLLER HUB");
        tagline.getStyleClass().add("tagline");
        VBox brandBox = new VBox(2, brand, tagline);
        brandBox.setPadding(new Insets(0, 10, 28, 10));
        sidebar.getChildren().add(brandBox);

        Label menuTitle = new Label("MENÜ");
        menuTitle.getStyleClass().add("section-label");
        menuTitle.setPadding(new Insets(0, 10, 4, 10));
        sidebar.getChildren().add(menuTitle);

        for (String item : NAVIGATION) {
            Button button = new Button(item);
            button.getStyleClass().add("nav-button");
            button.setMaxWidth(Double.MAX_VALUE);
            button.setAlignment(Pos.CENTER_LEFT);
            button.setOnAction(event -> navigate(item));
            sidebar.getChildren().add(button);
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        Label statusTitle = new Label("BAĞLI KOL");
        statusTitle.getStyleClass().add("section-label");
        controllerStatus = new Label("Kol bekleniyor");
        controllerStatus.getStyleClass().add("status-text");
        VBox statusCard = new VBox(7, statusTitle, controllerStatus);
        statusCard.getStyleClass().add("status-card");
        statusCard.setPadding(new Insets(12));
        sidebar.getChildren().addAll(spacer, statusCard);
        return sidebar;
    }

    private VBox createHeader() {
        VBox header = new VBox(5);
        header.getStyleClass().add("page-header");
        pageHeading = new Label();
        pageHeading.getStyleClass().add("page-title");
        pageSubtitle = new Label();
        pageSubtitle.getStyleClass().add("page-subtitle");
        header.getChildren().addAll(pageHeading, pageSubtitle);
        return header;
    }

    private void navigate(String page) {
        activePage = page;
        pageHeading.setText(page);
        pageSubtitle.setText(switch (page) {
            case "PlayStation" -> "PlayStation yayıncılarına göre bulunan kurulu oyunlar.";
            case "Xbox" -> "Xbox ve Microsoft yayıncılarına göre bulunan kurulu oyunlar.";
            case "Eski Emülatör" -> "Bilgisayarda algılanan retro oyun emülatörleri.";
            case "Steam", "Epic Games" -> page + " kütüphanesindeki kurulu oyunlar ve sınıfları.";
            case "Yerel Oyunlar" -> "Bilgisayardaki oyun klasörlerinden bulunan veya sizin eklediğiniz oyunlar.";
            case "Kol Ayarları" -> "Xbox ve PlayStation kolları için ayrı tuş ve analog profilleri.";
            case "Ayarlar" -> "Görünüm ve oyun kütüphanesi tercihleri.";
            default -> "Oyun kütüphanelerin ve bağlı kontrolcün tek yerde.";
        });
        root.getLeft().lookupAll(".nav-button").forEach(node -> {
            Button button = (Button) node;
            button.getStyleClass().remove("selected");
            if (button.getText().equals(page)) button.getStyleClass().add("selected");
        });
        pageBody.getChildren().clear();
        switch (page) {
            case "PlayStation" -> showGames(InstalledGame.ConsoleCategory.PLAYSTATION, null);
            case "Xbox" -> showGames(InstalledGame.ConsoleCategory.XBOX, null);
            case "Steam" -> showGames(null, "Steam");
            case "Epic Games" -> showGames(null, "Epic Games");
            case "Yerel Oyunlar" -> showGames(null, "Yerel");
            case "Eski Emülatör" -> showEmulators();
            case "Kol Ayarları" -> showControllerSettings();
            case "Ayarlar" -> showSettings();
            default -> showOverview();
        }
    }

    private void showOverview() {
        VBox controllerCard = controllerCard();
        overviewControllerStatus = (Label) controllerCard.getChildren().get(1);
        pageBody.getChildren().add(controllerCard);
        HBox categories = new HBox(12);
        categories.getChildren().addAll(
                summaryCard("PLAYSTATION", countGames(InstalledGame.ConsoleCategory.PLAYSTATION), "#7198ff"),
                summaryCard("XBOX", countGames(InstalledGame.ConsoleCategory.XBOX), "#54d69a"),
                summaryCard("STEAM", countStoreGames("Steam"), "#8bb8ff"),
                summaryCard("EPIC GAMES", countStoreGames("Epic Games"), "#c5a5ff"),
                summaryCard("YEREL", countStoreGames("Yerel"), "#f0b86a")
        );
        categories.getChildren().forEach(node -> HBox.setHgrow(node, Priority.ALWAYS));
        pageBody.getChildren().add(categories);

        Label libraryHeading = sectionHeading("Kurulu oyun kütüphanesi");
        pageBody.getChildren().add(libraryHeading);
        addLibraryRefreshRow();
        List<InstalledGame> recent = installedGames.stream().limit(8).toList();
        pageBody.getChildren().add(gameList(recent));
    }

    private VBox controllerCard() {
        VBox card = card("KONTROLCÜ DURUMU");
        Label state = new Label(connectedControllerName == null
                ? (gamepads.error() == null ? "Kol bekleniyor" : gamepads.error())
                : connectedControllerName + " · " + connectedFamily);
        state.getStyleClass().add(connectedControllerName == null ? "muted-text" : "success-text");
        card.getChildren().add(state);
        return card;
    }

    private VBox summaryCard(String title, long count, String accent) {
        VBox card = card(title);
        Label countLabel = new Label(Long.toString(count));
        countLabel.getStyleClass().add("summary-count");
        countLabel.setStyle("-fx-text-fill: " + accent + ";");
        card.getChildren().add(countLabel);
        return card;
    }

    private void showGames(InstalledGame.ConsoleCategory category, String store) {
        addLibraryRefreshRow();
        if ("Yerel".equals(store)) {
            Label description = new Label(
                    "Yaygın oyun klasörleri otomatik taranır. Bulunmayan oyunları .exe dosyasıyla veya klasör ekleyerek ekleyin.");
            description.getStyleClass().add("muted-text");
            description.setWrapText(true);
            pageBody.getChildren().addAll(description, manualGameFolders());
        }
        List<InstalledGame> filtered = installedGames.stream()
                .filter(game -> category == null || game.category() == category)
                .filter(game -> store == null || game.store().equals(store))
                .toList();
        pageBody.getChildren().add(gameList(filtered));
    }

    private void showEmulators() {
        Label explanation = new Label("Çalışan emülatör süreçleri otomatik algılanır. Oyun ROM dosyaları taranmaz.");
        explanation.getStyleClass().add("muted-text");
        pageBody.getChildren().add(explanation);
        VBox list = card("EMÜLATÖR DURUMU");
        Set<String> names = PlatformDetector.processNames();
        PlatformDetector.EMULATORS.forEach((name, processes) -> {
            boolean running = processes.stream().anyMatch(names::contains);
            list.getChildren().add(listRow(name, running ? "ÇALIŞIYOR" : "Algılanmadı",
                    running ? "success-text" : "muted-text"));
        });
        pageBody.getChildren().add(list);
    }

    private void showSettings() {
        VBox appearance = card("GÖRÜNÜM");
        Label themeLabel = new Label("Tema");
        ComboBox<ThemeMode> theme = new ComboBox<>();
        theme.getItems().setAll(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK);
        theme.setValue(preferences.theme);
        theme.setMaxWidth(260);
        Label themeDescription = new Label("Sistem seçeneği Windows'un açık/koyu tercihini takip eder.");
        themeDescription.getStyleClass().add("muted-text");
        Button saveTheme = primaryButton("Görünüm ayarlarını kaydet");
        saveTheme.setOnAction(event -> {
            preferences.theme = theme.getValue();
            if (savePreferences()) applyTheme();
        });
        appearance.getChildren().addAll(themeLabel, theme, themeDescription, saveTheme);

        VBox library = card("OYUN KÜTÜPHANESİ");
        CheckBox online = new CheckBox("Eşleşmeyen oyunlar için çevrimiçi yayıncı bilgisi kullan");
        online.setSelected(preferences.onlineMetadata);
        Label privacy = new Label("Kurulu oyun adları ve Steam kimlikleri mağaza metadata servisine sorgulanabilir. Hesap bilgisi gönderilmez.");
        privacy.getStyleClass().add("muted-text");
        privacy.setWrapText(true);
        Button saveLibrary = primaryButton("Kütüphane ayarlarını kaydet");
        saveLibrary.setOnAction(event -> {
            preferences.onlineMetadata = online.isSelected();
            if (savePreferences()) refreshLibrary();
        });
        library.getChildren().addAll(online, privacy, saveLibrary);
        pageBody.getChildren().addAll(appearance, library);
    }

    private void showControllerSettings() {
        VBox selection = card("KOL VE PROFİL");
        familySelector = new ComboBox<>();
        familySelector.getItems().setAll("Xbox", "PlayStation", "Other");
        familySelector.setValue(selectedFamily);
        familySelector.setMaxWidth(250);
        profileSelector = new ComboBox<>();
        profileSelector.getItems().setAll(profiles.stream().map(profile -> profile.name).toList());
        profileSelector.setValue(activeProfile.name);
        profileSelector.setMaxWidth(250);
        familySelector.setOnAction(event -> {
            selectedFamily = familySelector.getValue();
            loadControllerSettings();
            showControllerSettings();
        });
        profileSelector.setOnAction(event -> {
            Profile selected = profiles.stream()
                    .filter(profile -> profile.name.equals(profileSelector.getValue()))
                    .findFirst().orElse(null);
            if (selected != null) {
                activeProfile = selected;
                loadControllerSettings();
                showControllerSettings();
            }
        });
        selection.getChildren().addAll(new Label("Kol türü"), familySelector,
                new Label("Kontrol profili"), profileSelector);
        if (connectedControllerName != null) {
            Label detected = new Label("Bağlı: " + connectedControllerName + " (" + connectedFamily + ")");
            detected.getStyleClass().add("success-text");
            selection.getChildren().add(detected);
        }

        loadControllerSettings();
        mappingInputs.clear();
        VBox buttons = card("TUŞ EŞLEMELERİ");
        GridPane buttonGrid = new GridPane();
        buttonGrid.setHgap(12);
        buttonGrid.setVgap(7);
        int row = 0;
        for (String key : BUTTON_KEYS) {
            String label = selectedFamily.equals("PlayStation")
                    ? PLAYSTATION_BUTTON_LABELS.getOrDefault(key, key) : key;
            addMappingField(buttonGrid, row++, label, "buttons", key,
                    controllerSettings.buttons.get(key));
        }
        buttons.getChildren().add(buttonGrid);

        VBox analogs = card("SOL VE SAĞ ANALOG");
        Slider leftDeadzone = slider(controllerSettings.leftDeadzone, 0, 50, "%");
        Slider leftSensitivity = slider(controllerSettings.leftSensitivity, 0.25, 2.5, "x");
        Slider rightDeadzone = slider(controllerSettings.rightDeadzone, 0, 50, "%");
        Slider rightSensitivity = slider(controllerSettings.rightSensitivity, 0.25, 2.5, "x");
        GridPane analogGrid = new GridPane();
        analogGrid.setHgap(20);
        analogGrid.setVgap(12);
        analogGrid.add(new Label("Sol analog ölü bölge"), 0, 0);
        analogGrid.add(leftDeadzone, 1, 0);
        analogGrid.add(new Label("Sol analog hassasiyeti"), 0, 1);
        analogGrid.add(leftSensitivity, 1, 1);
        analogGrid.add(new Label("Sağ analog ölü bölge"), 0, 2);
        analogGrid.add(rightDeadzone, 1, 2);
        analogGrid.add(new Label("Sağ analog hassasiyeti"), 0, 3);
        analogGrid.add(rightSensitivity, 1, 3);
        analogs.getChildren().add(analogGrid);

        VBox sticks = card("ANALOG YÖN TUŞLARI");
        GridPane stickGrid = new GridPane();
        stickGrid.setHgap(12);
        stickGrid.setVgap(7);
        int stickRow = 0;
        for (String direction : DIRECTIONS) {
            addMappingField(stickGrid, stickRow++, "Sol " + direction, "leftStick", direction,
                    controllerSettings.leftStick.get(direction));
        }
        for (String direction : DIRECTIONS) {
            addMappingField(stickGrid, stickRow++, "Sağ " + direction, "rightStick", direction,
                    controllerSettings.rightStick.get(direction));
        }
        sticks.getChildren().add(stickGrid);

        Button save = primaryButton("Kol ayarlarını kaydet");
        save.setOnAction(event -> {
            try {
                Profile.ControllerSettings updated = copyControllerSettings(controllerSettings);
                applyMappings(updated);
                updated.leftDeadzone = (int) Math.round(leftDeadzone.getValue());
                updated.rightDeadzone = (int) Math.round(rightDeadzone.getValue());
                updated.leftSensitivity = round(leftSensitivity.getValue());
                updated.rightSensitivity = round(rightSensitivity.getValue());
                Profile.ControllerSettings previous = activeProfile.controllers.put(selectedFamily, updated);
                try {
                    ProfileStore.save(profiles);
                } catch (IllegalStateException exception) {
                    activeProfile.controllers.put(selectedFamily, previous);
                    throw exception;
                }
                controllerSettings = updated;
                showInfo("Ayarlar kaydedildi", "Kol eşlemeleri profilinize kaydedildi.");
            } catch (IllegalArgumentException | IllegalStateException exception) {
                showError("Ayarlar kaydedilemedi", exception.getMessage());
            }
        });
        pageBody.getChildren().setAll(selection, buttons, analogs, sticks, save);
    }

    private void loadControllerSettings() {
        if (!activeProfile.controllers.containsKey(selectedFamily)) {
            activeProfile.controllers.put(selectedFamily, Profile.defaultControllerSettings());
        }
        controllerSettings = activeProfile.controllers.get(selectedFamily);
    }

    private void addMappingField(GridPane grid, int row, String label, String group,
                                 String mappingKey, String value) {
        Label name = new Label(label);
        TextField input = new TextField(value == null ? "" : value);
        input.setPromptText("örn. w, space, enter");
        input.setMaxWidth(180);
        grid.add(name, 0, row);
        grid.add(input, 1, row);
        mappingInputs.put(group + "/" + mappingKey, input);
    }

    private Profile.ControllerSettings copyControllerSettings(Profile.ControllerSettings source) {
        Profile.ControllerSettings copy = new Profile.ControllerSettings();
        copy.leftDeadzone = source.leftDeadzone;
        copy.rightDeadzone = source.rightDeadzone;
        copy.leftSensitivity = source.leftSensitivity;
        copy.rightSensitivity = source.rightSensitivity;
        copy.buttons.putAll(source.buttons);
        copy.leftStick.putAll(source.leftStick);
        copy.rightStick.putAll(source.rightStick);
        return copy;
    }

    private void applyMappings(Profile.ControllerSettings target) {
        for (Map.Entry<String, TextField> entry : mappingInputs.entrySet()) {
            String value = entry.getValue().getText().trim().toLowerCase(Locale.ROOT);
            if (VirtualKeys.code(value) == null) {
                throw new IllegalArgumentException("Desteklenmeyen tuş: " + value);
            }
            String[] parts = entry.getKey().split("/", 2);
            Map<String, String> mappings = switch (parts[0]) {
                case "buttons" -> target.buttons;
                case "leftStick" -> target.leftStick;
                default -> target.rightStick;
            };
            mappings.put(parts[1], value);
        }
    }

    private Slider slider(double value, double minimum, double maximum, String unit) {
        Slider slider = new Slider(minimum, maximum, value);
        slider.setShowTickLabels(true);
        slider.setShowTickMarks(true);
        slider.setMajorTickUnit(unit.equals("%") ? 10 : 0.5);
        slider.setBlockIncrement(unit.equals("%") ? 1 : 0.05);
        slider.setPrefWidth(360);
        return slider;
    }

    private void addLibraryRefreshRow() {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        libraryStatus = new Label(libraryScanRunning ? "Oyun kütüphaneleri taranıyor..." : " ");
        libraryStatus.getStyleClass().add("muted-text");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        libraryRefresh = primaryButton("Kütüphaneyi tara");
        libraryRefresh.setDisable(libraryScanRunning);
        libraryRefresh.setOnAction(event -> refreshLibrary());
        Button addGame = new Button("Oyun seç (.exe)");
        addGame.setDisable(libraryScanRunning);
        addGame.setOnAction(event -> addGameExecutable());
        Button addFolder = new Button("Klasör ekle");
        addFolder.setDisable(libraryScanRunning);
        addFolder.setOnAction(event -> addGameFolder());
        row.getChildren().addAll(libraryStatus, spacer, addGame, addFolder, libraryRefresh);
        pageBody.getChildren().add(row);
    }

    private void addGameExecutable() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Oyun çalıştırılabilir dosyasını seç");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Windows oyunları (*.exe)", "*.exe"));
        java.io.File selected = chooser.showOpenDialog(pageBody.getScene().getWindow());
        if (selected == null) return;

        String executable = selected.toPath().toAbsolutePath().normalize().toString();
        if (!executable.toLowerCase(Locale.ROOT).endsWith(".exe")) {
            showError("Oyun eklenemedi", "Lütfen bir .exe dosyası seçin.");
            return;
        }
        if (preferences.manualGameExecutables.stream().anyMatch(path -> path.equalsIgnoreCase(executable))) {
            showInfo("Oyun zaten eklendi", selected.getName() + " yerel oyun listesinde zaten bulunuyor.");
            return;
        }

        preferences.manualGameExecutables.add(executable);
        if (savePreferences()) {
            navigate("Yerel Oyunlar");
            refreshLibrary();
        } else {
            preferences.manualGameExecutables.remove(executable);
        }
    }

    private void addGameFolder() {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Oyunların bulunduğu klasörü seç");
        java.io.File selected = chooser.showDialog(pageBody.getScene().getWindow());
        if (selected == null) return;

        java.nio.file.Path selectedFolder = selected.toPath().toAbsolutePath().normalize();
        if (GameLibraryScanner.isFilesystemRoot(selectedFolder)) {
            showError("Klasör eklenemedi", "Sürücünün tamamı yerine oyunların bulunduğu klasörü seçin.");
            return;
        }
        String folder = selectedFolder.toString();
        if (preferences.manualGameFolders.stream().anyMatch(path -> path.equalsIgnoreCase(folder))) {
            showInfo("Klasör zaten eklendi", selected.getName() + " zaten taranıyor.");
            return;
        }

        preferences.manualGameFolders.add(folder);
        if (savePreferences()) {
            navigate("Yerel Oyunlar");
            refreshLibrary();
        } else {
            preferences.manualGameFolders.remove(folder);
        }
    }

    private void refreshLibrary() {
        if (libraryScanRunning) return;
        libraryScanRunning = true;
        if (libraryStatus != null) libraryStatus.setText("Oyun kütüphaneleri taranıyor...");
        if (libraryRefresh != null) libraryRefresh.setDisable(true);
        List<String> manualExecutables = List.copyOf(preferences.manualGameExecutables);
        List<String> manualFolders = List.copyOf(preferences.manualGameFolders);
        boolean onlineMetadata = preferences.onlineMetadata;
        background.execute(() -> {
            try {
                List<InstalledGame> result = gameLibrary.scan(onlineMetadata, manualExecutables, manualFolders);
                Platform.runLater(() -> {
                    installedGames = result;
                    libraryScanRunning = false;
                    if (activePage.equals("Genel Bakış")) showOverview();
                    else if (activePage.equals("PlayStation")) showGames(InstalledGame.ConsoleCategory.PLAYSTATION, null);
                    else if (activePage.equals("Xbox")) showGames(InstalledGame.ConsoleCategory.XBOX, null);
                    else if (activePage.equals("Steam")) showGames(null, "Steam");
                    else if (activePage.equals("Epic Games")) showGames(null, "Epic Games");
                    else if (activePage.equals("Yerel Oyunlar")) showGames(null, "Yerel");
                });
            } catch (IOException | RuntimeException exception) {
                System.err.println("Oyun kütüphanesi taranamadı: " + exception.getMessage());
                Platform.runLater(() -> {
                    libraryScanRunning = false;
                    if (libraryStatus != null) libraryStatus.setText("Kütüphane taraması başarısız oldu.");
                    if (libraryRefresh != null) libraryRefresh.setDisable(false);
                    showError("Oyun kütüphanesi taranamadı", exception.getMessage());
                });
            }
        });
    }

    private long countGames(InstalledGame.ConsoleCategory category) {
        return installedGames.stream().filter(game -> game.category() == category).count();
    }

    private long countStoreGames(String store) {
        return installedGames.stream().filter(game -> game.store().equals(store)).count();
    }

    private VBox gameList(List<InstalledGame> games) {
        VBox list = card("KURULU OYUNLAR · " + games.size());
        if (games.isEmpty()) {
            Label empty = new Label(libraryScanRunning
                    ? "Oyunlar aranıyor..." : "Bu kategoride kurulu oyun bulunamadı.");
            empty.getStyleClass().add("muted-text");
            list.getChildren().add(empty);
        } else {
            for (InstalledGame game : games) {
                String category = switch (game.category()) {
                    case PLAYSTATION -> "PlayStation";
                    case XBOX -> "Xbox";
                    case OTHER -> "Diğer";
                };
                HBox row = listRow(game.title(),
                        game.store() + "  ·  " + category
                                + (game.publisher().isBlank() ? "" : "  ·  " + game.publisher()),
                        "muted-text");
                if (game.store().equals("Yerel") && isManuallyAdded(game.storeId())) {
                    Button remove = new Button("Kaldır");
                    remove.setOnAction(event -> removeManualGame(game.storeId()));
                    row.getChildren().add(remove);
                }
                list.getChildren().add(row);
            }
        }
        return list;
    }

    private VBox manualGameFolders() {
        VBox list = card("EKLENEN OYUN KLASÖRLERİ");
        if (preferences.manualGameFolders.isEmpty()) {
            Label empty = new Label("İsterseniz oyun klasörlerini buradan ekleyebilirsiniz.");
            empty.getStyleClass().add("muted-text");
            list.getChildren().add(empty);
            return list;
        }
        for (String folder : preferences.manualGameFolders) {
            HBox row = new HBox(12);
            row.setAlignment(Pos.CENTER_LEFT);
            Label path = new Label(folder);
            path.getStyleClass().add("muted-text");
            path.setWrapText(true);
            HBox.setHgrow(path, Priority.ALWAYS);
            Button remove = new Button("Klasörü kaldır");
            remove.setOnAction(event -> removeManualFolder(folder));
            row.getChildren().addAll(path, remove);
            list.getChildren().add(row);
        }
        return list;
    }

    private void removeManualFolder(String folder) {
        List<String> previous = new java.util.ArrayList<>(preferences.manualGameFolders);
        preferences.manualGameFolders.removeIf(path -> path.equalsIgnoreCase(folder));
        if (!savePreferences()) {
            preferences.manualGameFolders = previous;
            return;
        }
        refreshLibrary();
    }

    private boolean isManuallyAdded(String executable) {
        return preferences.manualGameExecutables.stream().anyMatch(path -> path.equalsIgnoreCase(executable));
    }

    private void removeManualGame(String executable) {
        List<String> previous = new java.util.ArrayList<>(preferences.manualGameExecutables);
        preferences.manualGameExecutables.removeIf(path -> path.equalsIgnoreCase(executable));
        if (!savePreferences()) {
            preferences.manualGameExecutables = previous;
            return;
        }
        refreshLibrary();
    }

    private HBox listRow(String title, String detail, String detailStyle) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        VBox labels = new VBox(3);
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("row-title");
        Label detailLabel = new Label(detail);
        detailLabel.getStyleClass().add(detailStyle);
        labels.getChildren().addAll(titleLabel, detailLabel);
        row.getChildren().add(labels);
        return row;
    }

    private VBox card(String title) {
        VBox card = new VBox(12);
        card.getStyleClass().add("card");
        Label heading = new Label(title);
        heading.getStyleClass().add("card-heading");
        card.getChildren().add(heading);
        return card;
    }

    private Label sectionHeading(String text) {
        Label heading = new Label(text);
        heading.getStyleClass().add("section-heading");
        return heading;
    }

    private Button primaryButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("primary-button");
        return button;
    }

    private void startControllerPolling() {
        gamepads.start();
        controllerTimer = new Timeline(new KeyFrame(Duration.millis(20), event -> pollController()));
        controllerTimer.setCycleCount(Timeline.INDEFINITE);
        controllerTimer.play();
    }

    private void pollController() {
        GamepadService.ConnectedController connected = gamepads.readFirstConnected();
        if (connected == null) {
            connectedControllerName = null;
            try {
                updatePressedKeys(Set.of());
            } catch (IllegalStateException exception) {
                controllerTimer.stop();
                showError("Klavye girdisi gönderilemedi", exception.getMessage());
            }
            String status = gamepads.error() == null ? "Kol bekleniyor" : gamepads.error();
            controllerStatus.setText(status);
            if (overviewControllerStatus != null) overviewControllerStatus.setText(status);
            return;
        }

        connectedControllerName = connected.state().controllerName();
        connectedFamily = connected.family();
        if (!connectedFamily.equals(selectedFamily) && activePage.equals("Kol Ayarları")) {
            selectedFamily = connectedFamily;
            if (familySelector != null) familySelector.setValue(selectedFamily);
        }
        Profile.ControllerSettings settings = activeProfile.controllers.computeIfAbsent(
                connectedFamily, ignored -> Profile.defaultControllerSettings());
        Set<String> keys = InputMapper.pressedKeys(connected.state(), settings);
        try {
            updatePressedKeys(keys);
        } catch (IllegalStateException exception) {
            controllerTimer.stop();
            showError("Klavye girdisi gönderilemedi", exception.getMessage());
        }
        String status = connectedControllerName + " · " + connectedFamily;
        controllerStatus.setText(status);
        if (overviewControllerStatus != null) overviewControllerStatus.setText(status);
    }

    private void updatePressedKeys(Set<String> desired) {
        Set<String> release = new HashSet<>(pressedKeys);
        release.removeAll(desired);
        for (String key : release) {
            keyboard.setKeyDown(key, false);
            pressedKeys.remove(key);
        }
        Set<String> press = new HashSet<>(desired);
        press.removeAll(pressedKeys);
        for (String key : press) {
            keyboard.setKeyDown(key, true);
            pressedKeys.add(key);
        }
    }

    private void applyTheme() {
        boolean light = switch (preferences.theme) {
            case LIGHT -> true;
            case DARK -> false;
            case SYSTEM -> ThemeModeDetector.systemUsesLightTheme();
        };
        root.getStyleClass().removeAll("theme-light", "theme-dark");
        root.getStyleClass().add(light ? "theme-light" : "theme-dark");
    }

    private boolean savePreferences() {
        try {
            SettingsStore.save(preferences);
            return true;
        } catch (IllegalStateException exception) {
            showError("Ayarlar kaydedilemedi", exception.getMessage());
            return false;
        }
    }

    private void shutdown() {
        if (controllerTimer != null) controllerTimer.stop();
        background.shutdownNow();
        try {
            updatePressedKeys(Set.of());
        } catch (IllegalStateException exception) {
            System.err.println("Tuşlar bırakılırken hata oluştu: " + exception.getMessage());
        }
        try {
            gamepads.close();
        } catch (RuntimeException | LinkageError exception) {
            System.err.println("Kontrolcü hizmeti kapatılamadı: " + exception.getMessage());
        }
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("JOY Controller");
        alert.setHeaderText(title);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("JOY Controller");
        alert.setHeaderText(title);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
