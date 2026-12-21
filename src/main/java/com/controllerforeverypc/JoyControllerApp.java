package com.controllerforeverypc;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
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
import java.util.Map;
import java.util.Set;

public class JoyControllerApp extends Application {
    private final XInputController controller = new XInputController();
    private final Set<String> pressedKeys = new HashSet<>();
    private final List<Profile> profiles = ProfileStore.load();
    private Profile activeProfile = profiles.getFirst();
    private Label controllerStatus;
    private Label steamStatus;
    private Label epicStatus;
    private Label emulatorStatus;
    private Timeline controllerTimer;
    private Timeline platformTimer;

    @Override
    public void start(Stage stage) {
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
        Label status = new Label("●  Oyun kolu aranıyor");
        status.setStyle("-fx-background-color: #172137; -fx-text-fill: #c1cadb; -fx-padding: 10 14; -fx-font-size: 9px;");
        statusRow.getChildren().add(status);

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
        profileSelector.setOnAction(event -> {
            activeProfile = profiles.stream()
                    .filter(profile -> profile.name.equals(profileSelector.getValue()))
                    .findFirst()
                    .orElse(activeProfile);
        });
        profileSelector.setStyle("-fx-background-color: #26324c; -fx-text-fill: #f2f5fb;");
        profileCard.getChildren().add(profileSelector);
        profileCard.getChildren().addAll(
                mappingRow("SOL ÇUBUK", "W  A  S  D"),
                mappingRow("A / B / X / Y", "Z / X / A / S"),
                mappingRow("LB / RB", "Q / E"),
                mappingRow("D-PAD", "Ok tuşları"),
                mappingRow("START / BACK", "Enter / Escape")
        );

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

    private void startTimers() {
        controllerTimer = new Timeline(new KeyFrame(Duration.millis(20), event -> pollController()));
        controllerTimer.setCycleCount(Timeline.INDEFINITE);
        controllerTimer.play();

        platformTimer = new Timeline(new KeyFrame(Duration.seconds(2), event -> pollPlatforms()));
        platformTimer.setCycleCount(Timeline.INDEFINITE);
        platformTimer.play();
    }

    private void stopTimers() {
        for (String key : new HashSet<>(pressedKeys)) {
            setKeyState(key, false);
        }
        if (controllerTimer != null) controllerTimer.stop();
        if (platformTimer != null) platformTimer.stop();
    }

    private void pollController() {
        XInputController.State state = controller.read();
        if (state == null) {
            Platform.runLater(() -> {
                controllerStatus.setText("Kol bekleniyor");
                controllerStatus.setStyle("-fx-text-fill: #c1cadb; -fx-font-size: 9px;");
            });
            return;
        }

        Platform.runLater(() -> controllerStatus.setText("Kol bağlandı"));
        int buttons = Short.toUnsignedInt(state.gamepad.buttons);
        applyButton(buttons, XInputController.A, "A");
        applyButton(buttons, XInputController.B, "B");
        applyButton(buttons, XInputController.X, "X");
        applyButton(buttons, XInputController.Y, "Y");
        applyButton(buttons, XInputController.LEFT_SHOULDER, "LB");
        applyButton(buttons, XInputController.RIGHT_SHOULDER, "RB");
        applyButton(buttons, XInputController.START, "Start");
        applyButton(buttons, XInputController.BACK, "Back");
        applyButton(buttons, XInputController.DPAD_UP, "DPadUp");
        applyButton(buttons, XInputController.DPAD_DOWN, "DPadDown");
        applyButton(buttons, XInputController.DPAD_LEFT, "DPadLeft");
        applyButton(buttons, XInputController.DPAD_RIGHT, "DPadRight");

        int deadzone = activeProfile.deadzone;
        short x = state.gamepad.thumbLX;
        short y = state.gamepad.thumbLY;
        setKeyState(activeProfile.leftStick.get("left"), x < -deadzone);
        setKeyState(activeProfile.leftStick.get("right"), x > deadzone);
        setKeyState(activeProfile.leftStick.get("down"), y < -deadzone);
        setKeyState(activeProfile.leftStick.get("up"), y > deadzone);
    }

    private void applyButton(int buttons, int flag, String name) {
        setKeyState(activeProfile.buttons.get(name), (buttons & flag) != 0);
    }

    private void setKeyState(String key, boolean down) {
        if (key == null) return;
        String normalized = key.toLowerCase();
        if (down && pressedKeys.add(normalized)) {
            XInputController.setKeyDown(normalized, true);
        } else if (!down && pressedKeys.remove(normalized)) {
            XInputController.setKeyDown(normalized, false);
        }
    }

    private void pollPlatforms() {
        Set<String> names = PlatformDetector.processNames();
        Map<String, Boolean> launchers = PlatformDetector.launcherStatus(names);
        String emulator = PlatformDetector.runningEmulator(names);
        Platform.runLater(() -> {
            updateStatus(steamStatus, launchers.get("Steam"));
            updateStatus(epicStatus, launchers.get("Epic Games"));
            updateStatus(emulatorStatus, emulator != null);
        });
    }

    private void updateStatus(Label label, boolean active) {
        label.setText("●  " + (active ? "AÇIK" : "BEKLENİYOR"));
        label.setStyle("-fx-text-fill: " + (active ? "#54d69a" : "#8491aa") +
                "; -fx-font-size: 8px; -fx-font-weight: bold;");
    }

    public static void main(String[] args) {
        ProfileStore.save(ProfileStore.load());
        launch(args);
    }
}
