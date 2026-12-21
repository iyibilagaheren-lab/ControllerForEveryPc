package com.controllerforeverypc;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class JoyControllerApp extends Application {
    private final XInputController controller = new XInputController();
    private final Set<String> pressedKeys = new HashSet<>();
    private List<Profile> profiles;
    private Profile activeProfile;
    private Label controllerStatus;
    private Label overviewControllerStatus;
    private Label steamStatus;
    private Label epicStatus;
    private Label emulatorStatus;
    private VBox mappingRows;
    private Timeline controllerTimer;
    private ScheduledExecutorService platformScanner;
    private boolean keyboardErrorShown;

    @Override
    public void start(Stage stage) {
        try {
            profiles = ProfileStore.load();
            activeProfile = profiles.getFirst();
        } catch (IllegalStateException exception) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("JOY Controller");
            alert.setHeaderText("Profiller yüklenemedi");
            alert.setContentText(exception.getMessage());
            alert.showAndWait();
            Platform.exit();
            return;
        }

        stage.setTitle("JOY | Oyun Kolu Merkezi");
        stage.setMinWidth(900);
        stage.setMinHeight(620);

        BorderPane root = new BorderPane();
        root.setLeft(sidebar());
        root.setCenter(mainContent());

        Scene scene = new Scene(root, 1080, 700);
        stage.setScene(scene);
        stage.setOnCloseRequest(event -> stopTimers());
        stage.show();
        startTimers();
    }

    private VBox sidebar() {
        VBox sidebar = new VBox(8);
        sidebar.setPrefWidth(220);
        sidebar.setPadding(new Insets(26, 12, 16, 12));
        sidebar.setStyle("-fx-background-color: #0b1020;");

        Label brand = new Label("JOY");
        brand.setStyle("-fx-text-fill: #8b9cff; -fx-font-size: 22px; -fx-font-weight: bold;");
        Label subtitle = new Label("CONTROLLER HUB");
        subtitle.setStyle("-fx-text-fill: #68738d; -fx-font-size: 8px; -fx-font-weight: bold;");

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        VBox footer = new VBox(5);
        footer.setPadding(new Insets(12));
        footer.setStyle("-fx-background-color: #111a2e; -fx-background-radius: 8;");
        Label footerTitle = new Label("XINPUT DURUMU");
        footerTitle.setStyle("-fx-text-fill: #6f7c98; -fx-font-size: 8px; -fx-font-weight: bold;");
        controllerStatus = new Label("Kol bekleniyor");
        controllerStatus.setStyle("-fx-text-fill: #c1cadb; -fx-font-size: 9px;");
        footer.getChildren().addAll(footerTitle, controllerStatus);

        sidebar.getChildren().addAll(brand, subtitle, spacer, footer);
        return sidebar;
    }

    private VBox mainContent() {
        VBox content = new VBox(18);
        content.setPadding(new Insets(24, 32, 28, 32));
        content.setStyle("-fx-background-color: #0f1729;");

        Label eyebrow = new Label("OYUN KOLU YARDIMCISI");
        eyebrow.setStyle("-fx-text-fill: #7986a5; -fx-font-size: 8px; -fx-font-weight: bold;");
        Label heading = new Label("Genel bakış");
        heading.setStyle("-fx-text-fill: #f2f5fb; -fx-font-size: 22px; -fx-font-weight: bold;");
        Label description = new Label("Oyun kolu ve oyun platformlarının durumu tek yerde.");
        description.setStyle("-fx-text-fill: #8995ad; -fx-font-size: 10px;");

        HBox statusRow = new HBox();
        statusRow.setAlignment(Pos.CENTER_LEFT);
        overviewControllerStatus = new Label();
        statusRow.getChildren().add(overviewControllerStatus);
        updateControllerStatus("Kol bekleniyor", false);

        Label platformsTitle = new Label("PLATFORM DURUMU");
        platformsTitle.setStyle("-fx-text-fill: #8995ad; -fx-font-size: 9px; -fx-font-weight: bold;");

        HBox cards = new HBox(10);
        VBox steam = platformCard("Steam", "PC oyun mağazası", "S", "#8bb8ff");
        VBox epic = platformCard("Epic Games", "PC oyun mağazası", "E", "#f4f4f5");
        VBox emulator = platformCard("Emülatörler", "Retro oyun platformları", "RET", "#c5a5ff");
        HBox.setHgrow(steam, Priority.ALWAYS);
        HBox.setHgrow(epic, Priority.ALWAYS);
        HBox.setHgrow(emulator, Priority.ALWAYS);
        steamStatus = findStatusLabel(steam);
        epicStatus = findStatusLabel(epic);
        emulatorStatus = findStatusLabel(emulator);
        cards.getChildren().addAll(steam, epic, emulator);

        VBox profileCard = card("Aktif tuş eşlemesi");
        ComboBox<String> profileSelector = new ComboBox<>();
        profileSelector.getItems().addAll(profiles.stream().map(profile -> profile.name).toList());
        profileSelector.setValue(activeProfile.name);
        profileSelector.setStyle("-fx-background-color: #26324c; -fx-text-fill: #f2f5fb;");
        profileCard.getChildren().add(profileSelector);
        mappingRows = new VBox(5);
        profileCard.getChildren().add(mappingRows);
        updateProfileMappings();
        profileSelector.setOnAction(event -> {
            Profile selected = profiles.stream()
                    .filter(profile -> profile.name.equals(profileSelector.getValue()))
                    .findFirst()
                    .orElse(null);
            if (selected != null && selected != activeProfile) {
                activeProfile = selected;
                updateProfileMappings();
                try {
                    updatePressedKeys(Set.of());
                } catch (IllegalStateException exception) {
                    showKeyboardError(exception);
                }
            }
        });

        content.getChildren().addAll(eyebrow, heading, description, statusRow, platformsTitle, cards, profileCard);
        return content;
    }

    private VBox card(String title) {
        VBox card = new VBox(8);
        card.setPadding(new Insets(16, 18, 16, 18));
        card.setStyle("-fx-background-color: #172137; -fx-background-radius: 8;");
        Label titleLabel = new Label(title.toUpperCase());
        titleLabel.setStyle("-fx-text-fill: #8b9cff; -fx-font-size: 8px; -fx-font-weight: bold;");
        card.getChildren().add(titleLabel);
        return card;
    }

    private VBox platformCard(String name, String subtitle, String initials, String accent) {
        VBox card = card(name);
        card.setPrefHeight(145);
        Label initialsLabel = new Label(initials);
        initialsLabel.setStyle("-fx-text-fill: " + accent + "; -fx-background-color: #26324c; -fx-font-size: 16px; -fx-font-weight: bold; -fx-padding: 10;");
        Label subtitleLabel = new Label(subtitle);
        subtitleLabel.setStyle("-fx-text-fill: #8491aa; -fx-font-size: 9px;");
        Label status = new Label("●  BEKLENİYOR");
        status.setStyle("-fx-text-fill: #8491aa; -fx-font-size: 8px; -fx-font-weight: bold;");
        status.setUserData("platform-status");
        card.getChildren().addAll(initialsLabel, subtitleLabel, status);
        return card;
    }

    private Label findStatusLabel(VBox card) {
        return card.getChildren().stream()
                .filter(node -> node instanceof Label)
                .map(node -> (Label) node)
                .filter(label -> "platform-status".equals(label.getUserData()))
                .findFirst()
                .orElse(new Label());
    }

    private HBox mappingRow(String label, String keys) {
        HBox row = new HBox();
        row.setAlignment(Pos.CENTER_LEFT);
        Label left = new Label(label);
        left.setStyle("-fx-text-fill: #8995ad; -fx-font-size: 9px; -fx-font-weight: bold;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label right = new Label(keys);
        right.setStyle("-fx-text-fill: #e6ebf5; -fx-font-size: 9px;");
        row.getChildren().addAll(left, spacer, right);
        return row;
    }

    private void updateProfileMappings() {
        mappingRows.getChildren().setAll(
                mappingRow("SOL ÇUBUK", mappedKeys(activeProfile.leftStick, "up", "left", "down", "right")),
                mappingRow("A / B / X / Y", mappedKeys(activeProfile.buttons, "A", "B", "X", "Y")),
                mappingRow("LB / RB", mappedKeys(activeProfile.buttons, "LB", "RB")),
                mappingRow("D-PAD", mappedKeys(activeProfile.buttons, "DPadUp", "DPadDown", "DPadLeft", "DPadRight")),
                mappingRow("START / BACK", mappedKeys(activeProfile.buttons, "Start", "Back"))
        );
    }

    private String mappedKeys(Map<String, String> mappings, String... names) {
        return java.util.Arrays.stream(names)
                .map(name -> mappings.getOrDefault(name, "—"))
                .map(key -> key.toUpperCase(Locale.ROOT))
                .collect(java.util.stream.Collectors.joining("  /  "));
    }

    private void startTimers() {
        controllerTimer = new Timeline(new KeyFrame(Duration.millis(20), event -> pollController()));
        controllerTimer.setCycleCount(Timeline.INDEFINITE);
        controllerTimer.play();

        platformScanner = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "joy-platform-scanner");
            thread.setDaemon(true);
            return thread;
        });
        platformScanner.scheduleWithFixedDelay(this::pollPlatforms, 0, 2, TimeUnit.SECONDS);
    }

    private void stopTimers() {
        if (controllerTimer != null) controllerTimer.stop();
        if (platformScanner != null) platformScanner.shutdownNow();
        try {
            updatePressedKeys(Set.of());
        } catch (IllegalStateException exception) {
            showKeyboardError(exception);
        }
    }

    private void pollController() {
        XInputController.State state = controller.read();
        if (state == null) {
            String error = controller.unavailableReason();
            updateControllerStatus(error == null ? "Kol bekleniyor" : error, error != null);
            try {
                updatePressedKeys(Set.of());
            } catch (IllegalStateException exception) {
                showKeyboardError(exception);
            }
            return;
        }

        int buttons = Short.toUnsignedInt(state.gamepad.buttons);
        Set<String> desiredKeys = InputMapper.pressedKeys(
                activeProfile, buttons, state.gamepad.thumbLX, state.gamepad.thumbLY);
        try {
            updatePressedKeys(desiredKeys);
            updateControllerStatus("Kol bağlandı", false);
        } catch (IllegalStateException exception) {
            showKeyboardError(exception);
        }
    }

    private void updatePressedKeys(Set<String> desiredKeys) {
        Set<String> toRelease = new HashSet<>(pressedKeys);
        toRelease.removeAll(desiredKeys);
        for (String key : toRelease) {
            controller.setKeyDown(key, false);
            pressedKeys.remove(key);
        }

        Set<String> toPress = new HashSet<>(desiredKeys);
        toPress.removeAll(pressedKeys);
        for (String key : toPress) {
            controller.setKeyDown(key, true);
            pressedKeys.add(key);
        }
    }

    private void updateControllerStatus(String text, boolean error) {
        String color = error ? "#ff7878" : text.equals("Kol bağlandı") ? "#54d69a" : "#c1cadb";
        controllerStatus.setText(text);
        controllerStatus.setStyle("-fx-text-fill: " + color + "; -fx-font-size: 9px;");
        overviewControllerStatus.setText("●  " + text);
        overviewControllerStatus.setStyle("-fx-background-color: #172137; -fx-text-fill: " + color
                + "; -fx-padding: 10 14; -fx-font-size: 9px;");
    }

    private void showKeyboardError(IllegalStateException exception) {
        if (keyboardErrorShown) return;
        keyboardErrorShown = true;
        System.err.println(exception.getMessage());
        updateControllerStatus("Klavye girdisi gönderilemedi", true);
        if (controllerTimer != null) controllerTimer.stop();
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("JOY Controller");
        alert.setHeaderText("Klavye girdisi gönderilemedi");
        alert.setContentText(exception.getMessage());
        alert.show();
    }

    private void pollPlatforms() {
        try {
            Set<String> names = PlatformDetector.processNames();
            Map<String, Boolean> launchers = PlatformDetector.launcherStatus(names);
            String emulator = PlatformDetector.runningEmulator(names);
            Platform.runLater(() -> {
                updateStatus(steamStatus, launchers.get("Steam"));
                updateStatus(epicStatus, launchers.get("Epic Games"));
                updateStatus(emulatorStatus, emulator != null);
            });
        } catch (SecurityException exception) {
            System.err.println("Çalışan süreçler listelenemedi: " + exception.getMessage());
            Platform.runLater(() -> {
                setErrorStatus(steamStatus);
                setErrorStatus(epicStatus);
                setErrorStatus(emulatorStatus);
            });
        }
    }

    private void setErrorStatus(Label label) {
        label.setText("●  ERİŞİM HATASI");
        label.setStyle("-fx-text-fill: #ff7878; -fx-font-size: 8px; -fx-font-weight: bold;");
    }

    private void updateStatus(Label label, boolean active) {
        label.setText("●  " + (active ? "AÇIK" : "BEKLENİYOR"));
        label.setStyle("-fx-text-fill: " + (active ? "#54d69a" : "#8491aa") +
                "; -fx-font-size: 8px; -fx-font-weight: bold;");
    }

    public static void main(String[] args) {
        launch(args);
    }
}
