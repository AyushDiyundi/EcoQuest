package ecoquest.screens;

import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import ecoquest.GlobalState;
import ecoquest.database.DatabaseHandler;
import ecoquest.model.User;
import ecoquest.service.ProfileService;

import java.util.List;

import static ecoquest.screens.ScreenUtils.*;

/**
 * ProfilesScreen — create, rename, and delete player profiles.
 *
 * Left  : list of existing profiles + Edit / Delete buttons
 * Right : form to create a new profile + stats of selected profile
 */
public class ProfilesScreen {

    private Stage stage;

    // These are fields so they can be updated when a profile is selected
    private ListView<String> profileList;
    private Label levelLbl, xpLbl, co2Lbl;

    /**
     * Builds the profiles scene and sets it on the stage.
     */
    public void show(Stage stage) {
        this.stage = stage;
        stage.setScene(buildScene());
    }

    // ── Build the full scene ──────────────────────────────────────────────────

    private Scene buildScene() {
        BorderPane root = new BorderPane();
        root.setTop(buildHeader());
        root.setCenter(buildContent());
        return new Scene(root, 1200, 750);
    }

    // ── Header ────────────────────────────────────────────────────────────────

    private HBox buildHeader() {
        Button backBtn = new Button("← Back");
        backBtn.setStyle("-fx-padding: 8 15; -fx-background-color: #4a7c3c; " +
            "-fx-text-fill: white; -fx-font-weight: bold;");
        backBtn.setOnAction(e -> new MenuScreen().show(stage));

        Label heading = new Label("👤 Manage Profiles");
        heading.setStyle("-fx-font-size: 24; -fx-font-weight: bold; -fx-text-fill: #2d5016;");

        HBox header = new HBox(15, backBtn, heading);
        header.setPadding(new Insets(20));
        header.setStyle("-fx-background-color: white; " +
            "-fx-border-color: #e0e0e0; -fx-border-width: 0 0 1 0;");
        return header;
    }

    // ── Main content ──────────────────────────────────────────────────────────

    private HBox buildContent() {
        HBox content = new HBox(20, buildProfileList(), buildCreatePanel());
        content.setPadding(new Insets(20));
        content.setStyle("-fx-background-color: #f0f8f0;");
        return content;
    }

    // ── Left: profile list ────────────────────────────────────────────────────

    private VBox buildProfileList() {
        Label heading = new Label("📋 Your Profiles");
        heading.setStyle("-fx-font-size: 16; -fx-font-weight: bold; -fx-text-fill: #2d5016;");

        profileList = new ListView<>();
        profileList.getItems().setAll(ProfileService.getAllProfiles());
        profileList.getSelectionModel().select(GlobalState.getCurrentProfile());
        VBox.setVgrow(profileList, Priority.ALWAYS);

        // When you click a profile in the list, its stats appear on the right
        profileList.getSelectionModel().selectedItemProperty().addListener(
            (obs, oldVal, newVal) -> { if (newVal != null) updateStats(newVal); });

        Button editBtn   = profileActionButton("✏️ Edit Name", "#4a7c3c");
        Button deleteBtn = profileActionButton("🗑️ Delete",   "#cc5555");
        editBtn.setOnAction(e   -> editProfile());
        deleteBtn.setOnAction(e -> deleteProfile());

        HBox actions = new HBox(10, editBtn, deleteBtn);
        HBox.setHgrow(editBtn,   Priority.ALWAYS);
        HBox.setHgrow(deleteBtn, Priority.ALWAYS);

        VBox box = new VBox(15, heading, profileList, actions);
        box.setPadding(new Insets(20));
        box.setPrefWidth(400);
        box.setStyle("-fx-border-color: #4a7c3c; -fx-border-radius: 8; " +
            "-fx-border-width: 2; -fx-background-color: #e8f5e9;");
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    // ── Right: create form + stats ────────────────────────────────────────────

    private VBox buildCreatePanel() {
        // Create form
        Label createHeading = new Label("➕ Create New Profile");
        createHeading.setStyle("-fx-font-size: 16; -fx-font-weight: bold; -fx-text-fill: #2d5016;");

        Label nameLabel = new Label("Profile Name:");
        nameLabel.setStyle("-fx-font-size: 12; -fx-text-fill: #5a5a5a;");

        TextField nameField = new TextField();
        nameField.setPromptText("Enter profile name...");

        Button createBtn = new Button("✅ Create Profile");
        createBtn.setMaxWidth(Double.MAX_VALUE);
        createBtn.setStyle("-fx-padding: 12 20; -fx-font-size: 13; " +
            "-fx-background-color: #4a7c3c; -fx-text-fill: white; -fx-font-weight: bold;");
        createBtn.setOnAction(e -> {
            String name = nameField.getText().trim();
            if (name.isEmpty()) { showAlert("❌ Error", "Profile name cannot be empty."); return; }
            try {
                ProfileService.createProfile(name);
                nameField.clear();
                profileList.getItems().setAll(ProfileService.getAllProfiles());
                showAlert("✅ Created", "Profile '" + name + "' created!");
            } catch (IllegalArgumentException ex) {
                showAlert("❌ Error", ex.getMessage());
            }
        });

        // Stats area
        Label statsHeading = new Label("Selected Profile Stats:");
        statsHeading.setStyle("-fx-font-size: 14; -fx-font-weight: bold; -fx-text-fill: #2d5016;");

        levelLbl = profileStatLabel("1");
        xpLbl    = profileStatLabel("0");
        co2Lbl   = profileStatLabel("0 kg");

        HBox statsRow = new HBox(20,
            profileStatCell("Level",     levelLbl),
            profileStatCell("XP",        xpLbl),
            profileStatCell("CO₂ Saved", co2Lbl));
        statsRow.setPadding(new Insets(15));
        statsRow.setStyle("-fx-border-color: #4a7c3c; -fx-border-radius: 8; -fx-border-width: 1;");

        // Load stats for whichever profile is currently selected
        updateStats(GlobalState.getCurrentProfile());

        VBox box = new VBox(15,
            createHeading, nameLabel, nameField, createBtn,
            statsHeading, statsRow);
        box.setPadding(new Insets(20));
        box.setPrefWidth(350);
        box.setStyle("-fx-border-color: #4a7c3c; -fx-border-radius: 8; " +
            "-fx-border-width: 2; -fx-background-color: #e8f5e9;");
        return box;
    }

    // ── Actions ───────────────────────────────────────────────────────────────

    private void editProfile() {
        String selected = profileList.getSelectionModel().getSelectedItem();
        if (selected == null) { showAlert("❌", "Select a profile first."); return; }

        TextInputDialog dialog = new TextInputDialog(selected);
        dialog.setTitle("Edit Profile Name");
        dialog.setHeaderText("Rename: " + selected);
        dialog.setContentText("New name:");
        dialog.showAndWait().ifPresent(newName -> {
            if (!newName.trim().isEmpty() && !newName.equals(selected)) {
                ProfileService.renameProfile(selected, newName.trim());
                if (selected.equals(GlobalState.getCurrentProfile()))
                    GlobalState.setCurrentProfile(newName.trim());
                profileList.getItems().setAll(ProfileService.getAllProfiles());
                showAlert("✏️ Renamed", "Profile renamed to: " + newName);
            }
        });
    }

    private void deleteProfile() {
        String selected = profileList.getSelectionModel().getSelectedItem();
        if (selected == null) { showAlert("❌", "Select a profile first."); return; }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Delete Profile");
        confirm.setHeaderText("Delete '" + selected + "'?");
        confirm.setContentText("This cannot be undone. All data will be lost!");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.OK) {
                ProfileService.deleteProfile(selected);
                if (selected.equals(GlobalState.getCurrentProfile())) {
                    List<String> remaining = ProfileService.getAllProfiles();
                    if (!remaining.isEmpty()) GlobalState.setCurrentProfile(remaining.get(0));
                }
                profileList.getItems().setAll(ProfileService.getAllProfiles());
                showAlert("🗑️ Deleted", "Profile '" + selected + "' removed.");
            }
        });
    }

    private void updateStats(String profile) {
        try {
            User user  = ProfileService.loadProfile(profile);
            double co2 = DatabaseHandler.getTotalCo2SavedForUser(profile);
            levelLbl.setText(String.valueOf(user.getLevel()));
            xpLbl.setText(String.valueOf(user.getTotalXp()));
            co2Lbl.setText(co2 >= 1.0
                ? String.format("%.2f kg", co2)
                : String.format("%.0f g",  co2 * 1000));
        } catch (Exception ignored) {}
    }

    // ── Layout helpers ────────────────────────────────────────────────────────

    private Button profileActionButton(String text, String colour) {
        Button b = new Button(text);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setStyle("-fx-padding: 10 15; -fx-background-color: " + colour + "; " +
            "-fx-text-fill: white; -fx-font-weight: bold;");
        return b;
    }

    private Label profileStatLabel(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size: 16; -fx-font-weight: bold; -fx-text-fill: #2d5016;");
        return l;
    }

    private VBox profileStatCell(String caption, Label value) {
        Label cap = new Label(caption);
        cap.setStyle("-fx-font-size: 11; -fx-text-fill: #5a5a5a;");
        VBox cell = new VBox(5, cap, value);
        HBox.setHgrow(cell, Priority.ALWAYS);
        return cell;
    }
}




