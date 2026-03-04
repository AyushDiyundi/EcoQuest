package ecoquest.screens;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Stage;

import ecoquest.GlobalState;
import ecoquest.database.DatabaseHandler;
import ecoquest.model.User;
import ecoquest.service.FactService;
import ecoquest.service.ProfileService;
import ecoquest.service.SoundService;

import java.util.List;

import static ecoquest.screens.ScreenUtils.*;  // gives us loadImage(), showAlert(), ROMAN[]

// The first screen the player sees. Shows the title, medals, nav buttons, stats, and a tip.
public class MenuScreen {

    private Stage stage;  // stored so button handlers can switch screens

    // Builds the scene and sets it on the window. Call this to show the menu.
    public void show(Stage stage) {
        this.stage = stage;
        stage.setScene(buildScene());
    }

    // ── Scene ─────────────────────────────────────────────────────────────────

    private Scene buildScene() {
        SoundService.playBackground();
        // BorderPane divides the window into top / center / bottom regions
        BorderPane root = new BorderPane();
        root.setTop(buildHeader());
        root.setCenter(buildScrollableCenter());
        root.setBottom(buildFooter());
        return new Scene(root, 1200, 750);
    }

    // ── Header ────────────────────────────────────────────────────────────────

    private StackPane buildHeader() {
        ImageView logo = new ImageView(loadImage("/ecoquest/img/logo.png"));
        logo.setFitWidth(52); logo.setFitHeight(52); logo.setPreserveRatio(true);

        Label title    = new Label("ECOQUEST");
        title.setStyle("-fx-font-size: 40; -fx-font-weight: bold; -fx-text-fill: #90ee90;");
        Label subtitle = new Label("Save the Planet, Level Up Your Life");
        subtitle.setStyle("-fx-font-size: 13; -fx-font-style: italic; -fx-text-fill: #c0c0c0;");
        VBox titleBox  = new VBox(2, title, subtitle);
        titleBox.setAlignment(Pos.CENTER_LEFT);

        HBox logoRow = new HBox(14, logo, titleBox);
        logoRow.setAlignment(Pos.CENTER);

        Label profileLabel = new Label("Current Profile: " + GlobalState.getCurrentProfile());
        profileLabel.setStyle("-fx-font-size: 12; -fx-font-weight: bold; -fx-text-fill: #90ee90;");

        // Achievement medals displayed under the title
        Label medalTitle = new Label("🏆  ACHIEVEMENTS");
        medalTitle.setStyle("-fx-font-size: 10; -fx-font-weight: bold; -fx-text-fill: #ffd700;");
        VBox medalBox = new VBox(4, medalTitle, buildMedalStrip());
        medalBox.setAlignment(Pos.CENTER);
        medalBox.setPadding(new Insets(8, 0, 0, 0));

        VBox content = new VBox(8, logoRow, profileLabel, medalBox);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(18, 30, 12, 30));

        // Faint logo watermark sits behind the content via StackPane layering
        ImageView watermark = new ImageView(loadImage("/ecoquest/img/logo.png"));
        watermark.setFitWidth(160); watermark.setFitHeight(160);
        watermark.setPreserveRatio(true); watermark.setOpacity(0.07);

        StackPane header = new StackPane(watermark, content);
        StackPane.setAlignment(watermark, Pos.CENTER_RIGHT);
        StackPane.setMargin(watermark, new Insets(0, 10, 0, 0));
        header.setStyle("-fx-background-color: #2d5016;");
        return header;
    }

    // ── Scrollable center ─────────────────────────────────────────────────────

    private ScrollPane buildScrollableCenter() {
        VBox center = new VBox(18, buildMenuRow(), buildTipBox());
        center.setPadding(new Insets(24));
        center.setStyle("-fx-background-color: #1a2e1a;");

        ScrollPane scroll = new ScrollPane(center);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background: #1a2e1a; -fx-background-color: #1a2e1a;");
        return scroll;
    }

    // ── Menu buttons + Stats panel ────────────────────────────────────────────

    private HBox buildMenuRow() {
        VBox leftMenu   = buildMenuButtons();
        VBox statsPanel = buildStatsPanel();
        HBox row = new HBox(24, leftMenu, statsPanel);
        HBox.setHgrow(statsPanel, Priority.ALWAYS);  // stats panel fills remaining width
        row.setAlignment(Pos.TOP_CENTER);
        return row;
    }

    private VBox buildMenuButtons() {
        Button manageBtn = menuButton("📋 Manage Profiles");
        Button switchBtn = menuButton("👥 Switch Profile");
        Button enterBtn  = menuButton("🌎 Enter World");
        Button achBtn    = menuButton("🏆 Achievements");

        manageBtn.setOnAction(e -> new ProfilesScreen().show(stage));
        switchBtn.setOnAction(e -> switchProfile());
        enterBtn.setOnAction(e  -> { SoundService.stopBackground(); new WorldScreen().show(stage); });
        achBtn.setOnAction(e    -> showAchievementsPopup());

        VBox playerBox = styledBox("👤  PLAYER", manageBtn, switchBtn);
        VBox gameBox   = styledBox("🎮  GAME",   enterBtn,  achBtn);

        VBox leftMenu = new VBox(16, playerBox, gameBox);
        leftMenu.setAlignment(Pos.TOP_CENTER);
        return leftMenu;
    }

    // ── Stats panel ───────────────────────────────────────────────────────────

    private VBox buildStatsPanel() {
        // Load everything needed from the database in one go
        String   profile   = GlobalState.getCurrentProfile();
        User     user      = ProfileService.loadProfile(profile);
        int[]    ws        = DatabaseHandler.loadWorldState(profile);
        Object[] streak    = DatabaseHandler.loadStreak(profile);
        double   co2       = DatabaseHandler.getTotalCo2SavedForUser(profile);

        int level      = user.getLevel();
        int totalXp    = user.getTotalXp();
        int usableXp   = ws[0];
        int curWorld   = ws[1];
        int curHealth  = ws[2 + curWorld];
        int streakDays = (int) streak[0];

        // XP progress: how far through the current level the player is
        int    xpFloor = (level - 1) * 1000;
        int    xpNext  =  level      * 1000;
        double prog    = (double)(totalXp - xpFloor) / (xpNext - xpFloor);

        // Row 1 — big stat numbers
        HBox row1 = new HBox(32,
            statCell("LEVEL",     bigLabel(String.valueOf(level), "#90ee90")),
            statCell("TOTAL XP",  bigLabel(totalXp + " XP",      "#90ee90")),
            statCell("USABLE XP", bigLabel(usableXp + " XP",     "#ff8c00")));

        // XP bar
        Label xpCaption = new Label("XP to next level");
        xpCaption.setStyle("-fx-font-size: 10; -fx-text-fill: #888;");
        HBox.setHgrow(xpCaption, Priority.ALWAYS);
        Label xpValue = new Label(totalXp + " / " + xpNext);
        xpValue.setStyle("-fx-font-size: 10; -fx-text-fill: #888;");
        ProgressBar xpBar = new ProgressBar(Math.max(0, Math.min(1, prog)));
        xpBar.setMaxWidth(Double.MAX_VALUE); xpBar.setPrefHeight(10);
        xpBar.setStyle("-fx-accent: #4a7c3c;");
        VBox xpBarBox = new VBox(3, new HBox(xpCaption, xpValue), xpBar);

        // CO2 text — show grams if under 1 kg, otherwise kilograms
        String co2Text = co2 >= 1.0
            ? String.format("%.2f kg", co2) : String.format("%.0f g", co2 * 1000);

        // Row 2 — environmental stats
        HBox row2 = new HBox(32,
            statCell("CO₂ SAVED",    bigLabel(co2Text, "#4fc3f7")),
            statCell("STREAK",       bigLabel(streakDays + " days", "#ff8c00")),
            statCell("WORLD HEALTH", bigLabel("World " + ROMAN[curWorld] + ": " + curHealth + "%", "#81c784")));

        Label heading = new Label("📊 Player Stats");
        heading.setStyle("-fx-font-size: 15; -fx-font-weight: bold; -fx-text-fill: #90ee90;");

        VBox panel = new VBox(12, heading, row1, xpBarBox, row2);
        panel.setPadding(new Insets(20));
        panel.setStyle("-fx-border-color: #4a7c3c; -fx-border-radius: 8; " +
            "-fx-border-width: 2; -fx-background-color: #2d5016;");
        return panel;
    }

    // ── Tip of the day ────────────────────────────────────────────────────────

    private HBox buildTipBox() {
        FactService facts = new FactService();
        Label tipTitle = new Label("TIP OF THE DAY");
        tipTitle.setStyle("-fx-font-size: 10; -fx-font-weight: bold; -fx-text-fill: #ff8c00;");

        Label tipText = new Label(facts.refreshFact());
        tipText.setStyle("-fx-font-size: 12; -fx-text-fill: #e0e0e0;");
        tipText.setWrapText(true);

        // Each click loads a different random fact
        Button nextBtn = new Button("🔄");
        nextBtn.setStyle("-fx-padding: 7 12; -fx-font-size: 13; " +
            "-fx-background-color: #ff8c00; -fx-text-fill: white; -fx-font-weight: bold;");
        nextBtn.setOnAction(e -> tipText.setText(facts.refreshFact()));

        Label bulb = new Label("💡");
        bulb.setStyle("-fx-font-size: 20;");
        VBox tipContent = new VBox(2, tipTitle, tipText);
        HBox.setHgrow(tipContent, Priority.ALWAYS);

        HBox tipBox = new HBox(14, bulb, tipContent, nextBtn);
        tipBox.setAlignment(Pos.CENTER_LEFT);
        tipBox.setPadding(new Insets(14, 18, 14, 18));
        tipBox.setStyle("-fx-border-color: #ff8c00; -fx-border-radius: 8; " +
            "-fx-border-width: 2; -fx-background-color: #2d2000;");
        return tipBox;
    }

    // ── Footer ────────────────────────────────────────────────────────────────

    private HBox buildFooter() {
        Label footer = new Label("🌱 Every action counts!");
        footer.setStyle("-fx-font-size: 11; -fx-font-weight: bold; -fx-text-fill: #90ee90;");
        HBox box = new HBox(footer);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(10));
        box.setStyle("-fx-background-color: #1a2e1a; " +
            "-fx-border-color: #4a7c3c; -fx-border-width: 1 0 0 0;");
        return box;
    }

    // ── Achievement medal strip ───────────────────────────────────────────────

    private HBox buildMedalStrip() {
        HBox strip = new HBox(16);
        strip.setAlignment(Pos.CENTER);

        int[]    ws         = DatabaseHandler.loadWorldState(GlobalState.getCurrentProfile());
        // Filenames must match exactly what is in src/main/resources/ecoquest/img/
        String[] medalImgs  = {
            "/ecoquest/img/AchievementW1.png", "/ecoquest/img/AchievementW2.png",
            "/ecoquest/img/Achievemenet3.png", "/ecoquest/img/Achievement4.png",
            "/ecoquest/img/Achievement5.png"
        };
        String[] medalNames = {"World I", "World II", "World III", "World IV", "World V"};
        // ws[2] = World I health, ws[3] = World II health, etc.
        int[]    healthIdx  = {2, 3, 4, 5, 6};

        for (int i = 0; i < medalImgs.length; i++) {
            boolean earned = ws[healthIdx[i]] >= 100;

            ImageView iv = new ImageView(loadImage(medalImgs[i]));
            iv.setFitWidth(64); iv.setFitHeight(64); iv.setPreserveRatio(true);

            if (earned) {
                iv.setEffect(new DropShadow(8, Color.web("#ffd700")));  // gold glow
            } else {
                // Grey + dim for locked medals
                ColorAdjust grey = new ColorAdjust();
                grey.setSaturation(-1.0); grey.setBrightness(-0.3);
                iv.setEffect(grey); iv.setOpacity(0.45);
            }

            Label lbl = new Label(earned ? medalNames[i] : "🔒 Locked");
            lbl.setStyle("-fx-font-size: 9; -fx-font-weight: bold; -fx-text-fill: "
                + (earned ? "#ffd700" : "#666") + ";");

            VBox cell = new VBox(3, iv, lbl);
            cell.setAlignment(Pos.CENTER);
            cell.setPadding(new Insets(4));
            cell.setStyle((earned
                ? "-fx-border-color: #ffd700;" : "-fx-border-color: #444;")
                + " -fx-border-width: 2; -fx-border-radius: 6; -fx-cursor: hand;");

            cell.setOnMouseClicked(e  -> showAchievementsPopup());
            cell.setOnMouseEntered(e  -> cell.setOpacity(0.8));
            cell.setOnMouseExited(e   -> cell.setOpacity(1.0));
            strip.getChildren().add(cell);
        }
        return strip;
    }

    // ── Achievements popup ────────────────────────────────────────────────────

    private void showAchievementsPopup() {
        SoundService.playNotification();
        int[]    ws         = DatabaseHandler.loadWorldState(GlobalState.getCurrentProfile());
        String[] medalImgs  = {
            "/ecoquest/img/AchievementW1.png", "/ecoquest/img/AchievementW2.png",
            "/ecoquest/img/Achievemenet3.png", "/ecoquest/img/Achievement4.png",
            "/ecoquest/img/Achievement5.png"
        };
        String[] medalNames = {"World I Saviour","World II Saviour","World III Saviour",
                               "World IV Saviour","World V Saviour"};
        String[] medalDesc  = {
            "Fully healed World I to 100%!",   "Fully healed World II to 100%!",
            "Fully healed World III to 100%!", "Fully healed World IV to 100%!",
            "Fully healed World V to 100%!"
        };
        int[] healthIdx = {2, 3, 4, 5, 6};

        int earned = 0;
        for (int idx : healthIdx) if (ws[idx] >= 100) earned++;

        Label title = new Label("🏆  Your Achievements");
        title.setStyle("-fx-font-size: 20; -fx-font-weight: bold; -fx-text-fill: #ffd700;");
        Label sub = new Label(earned + " / " + medalImgs.length + " medals unlocked");
        sub.setStyle("-fx-font-size: 12; -fx-text-fill: #c0c0c0;");
        VBox header = new VBox(4, title, sub);
        header.setAlignment(Pos.CENTER);
        header.setPadding(new Insets(20, 20, 10, 20));
        header.setStyle("-fx-background-color: #1a2e1a;");

        Label sectionLbl = new Label("🌍  World Completion Medals");
        sectionLbl.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: #90ee90;");

        // FlowPane wraps cards automatically — no manual row/column management needed
        FlowPane grid = new FlowPane(18, 18);
        grid.setAlignment(Pos.CENTER);
        grid.setPadding(new Insets(12));

        for (int i = 0; i < medalImgs.length; i++) {
            boolean isEarned = ws[healthIdx[i]] >= 100;
            grid.getChildren().add(buildMedalCard(
                medalImgs[i], medalNames[i], medalDesc[i],
                "Heal World " + ROMAN[i] + " to 100%", isEarned));
        }

        Button closeBtn = new Button("✕  Close");
        closeBtn.setStyle("-fx-padding: 10 30; -fx-background-color: #4a7c3c; " +
            "-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 13;");
        VBox closeBox = new VBox(closeBtn);
        closeBox.setAlignment(Pos.CENTER);
        closeBox.setPadding(new Insets(10, 20, 20, 20));
        closeBox.setStyle("-fx-background-color: #1a2e1a;");

        VBox content = new VBox(10, sectionLbl, grid);
        content.setPadding(new Insets(0, 20, 10, 20));
        content.setStyle("-fx-background-color: #1a2e1a;");

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true); scroll.setMaxHeight(380);
        scroll.setStyle("-fx-background: #1a2e1a; -fx-background-color: #1a2e1a;");

        VBox root = new VBox(header, scroll, closeBox);
        root.setStyle("-fx-background-color: #1a2e1a;");

        // APPLICATION_MODAL blocks the rest of the app until this popup is closed
        Stage popup = new Stage();
        popup.initModality(Modality.APPLICATION_MODAL);
        popup.setTitle("🏆 Achievements");
        popup.setResizable(false);
        closeBtn.setOnAction(e -> popup.close());
        popup.setScene(new Scene(root, 500, 460));
        popup.showAndWait();
    }

    // Builds one medal card — coloured if earned, greyed out with a lock if not
    private VBox buildMedalCard(String imgPath, String name, String desc,
                                String hint, boolean isEarned) {
        ImageView iv = new ImageView(loadImage(imgPath));
        iv.setFitWidth(110); iv.setFitHeight(110); iv.setPreserveRatio(true);

        if (isEarned) {
            iv.setEffect(new DropShadow(12, Color.web("#ffd700")));
        } else {
            ColorAdjust grey = new ColorAdjust();
            grey.setSaturation(-1.0); grey.setBrightness(-0.25);
            iv.setEffect(grey); iv.setOpacity(0.45);
        }

        StackPane imgPane = new StackPane(iv);
        if (!isEarned) {
            Label lock = new Label("🔒");
            lock.setStyle("-fx-font-size: 28;");
            imgPane.getChildren().add(lock);
        }

        Label nameLbl = new Label(name);
        nameLbl.setStyle("-fx-font-size: 11; -fx-font-weight: bold; -fx-wrap-text: true; " +
            "-fx-text-alignment: center; -fx-text-fill: " + (isEarned ? "#ffd700" : "#666") + ";");
        nameLbl.setMaxWidth(120); nameLbl.setWrapText(true);

        // Show the earn description for unlocked medals, the hint for locked ones
        Label descLbl = new Label(isEarned ? desc : hint);
        descLbl.setStyle("-fx-font-size: 9; -fx-wrap-text: true; -fx-text-alignment: center; " +
            "-fx-text-fill: " + (isEarned ? "#90ee90" : "#555") + ";");
        descLbl.setMaxWidth(120); descLbl.setWrapText(true);

        VBox card = new VBox(6, imgPane, nameLbl, descLbl);
        card.setAlignment(Pos.TOP_CENTER);
        card.setPadding(new Insets(10));
        card.setPrefWidth(130);
        card.setStyle(isEarned
            ? "-fx-background-color: #2d4a1e; -fx-border-color: #ffd700; " +
              "-fx-border-width: 2; -fx-border-radius: 8; -fx-background-radius: 8;"
            : "-fx-background-color: #1e1e1e; -fx-border-color: #333; " +
              "-fx-border-width: 2; -fx-border-radius: 8; -fx-background-radius: 8;");
        return card;
    }

    // ── Profile switching ─────────────────────────────────────────────────────

    private void switchProfile() {
        List<String> profiles = ProfileService.getAllProfiles();
        if (profiles.size() <= 1) {
            showAlert("Only One Profile", "Create more profiles first.");
            return;
        }
        // ChoiceDialog shows a dropdown and returns what the user selected
        ChoiceDialog<String> dialog = new ChoiceDialog<>(GlobalState.getCurrentProfile(), profiles);
        dialog.setTitle("Switch Profile");
        dialog.setHeaderText("Select a profile");
        dialog.setContentText("Profile:");
        // ifPresent runs only if the user picked something (not cancelled)
        dialog.showAndWait().ifPresent(p -> {
            GlobalState.setCurrentProfile(p);
            show(stage);  // rebuild menu so stats refresh for the new profile
        });
    }

    // ── Layout helpers ────────────────────────────────────────────────────────

    // A green bordered box with a heading and one or more buttons inside
    private VBox styledBox(String heading, Button... buttons) {
        Label lbl = new Label(heading);
        lbl.setStyle("-fx-font-size: 15; -fx-font-weight: bold; -fx-text-fill: #90ee90;");
        VBox box = new VBox(10, lbl);
        for (Button b : buttons) box.getChildren().add(b);
        box.setPadding(new Insets(18));
        box.setPrefWidth(260);
        box.setStyle("-fx-border-color: #4a7c3c; -fx-border-radius: 8; " +
            "-fx-border-width: 2; -fx-background-color: #2d5016;");
        return box;
    }

    private Button menuButton(String text) {
        Button b = new Button(text);
        b.setPrefWidth(224);
        b.setStyle("-fx-padding: 10 18; -fx-font-size: 12; " +
            "-fx-background-color: #4a7c3c; -fx-text-fill: white; -fx-font-weight: bold;");
        return b;
    }

    private VBox statCell(String caption, Label value) {
        Label cap = new Label(caption);
        cap.setStyle("-fx-font-size: 10; -fx-text-fill: #888;");
        return new VBox(3, cap, value);
    }

    private Label bigLabel(String text, String colour) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size: 22; -fx-font-weight: bold; -fx-text-fill: " + colour + ";");
        return l;
    }
}
