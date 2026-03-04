package ecoquest.screens;

import javafx.animation.PauseTransition;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;

import ecoquest.GlobalState;
import ecoquest.database.DatabaseHandler;
import ecoquest.model.User;
import ecoquest.service.*;

import java.time.LocalDate;
import java.util.Random;

import static ecoquest.screens.ScreenUtils.*;  // gives us loadImage(), ROMAN[]

// The main game screen. Left = world image + heal buttons. Right = quest logger. Top = stats bar.
public class WorldScreen {

    // ── World game constants ──────────────────────────────────────────────────

    private static final int      TOTAL_WORLDS = 5;
    private static final int[]    UNLOCK_COST  = {0, 500, 1000, 2000, 4000};
    private static final double[] WORLD_MULT   = {1.0, 1.5, 2.0, 2.5, 3.0};

    // World phase images — rows = world index (0-4), columns = health tier (0-5)
    // tier 0 = 0%,  tier 1 = 1-20%,  tier 2 = 21-40%,
    // tier 3 = 41-60%,  tier 4 = 61-80%,  tier 5 = 81-100%
    private static final String[][] WORLD_PHASE_IMAGES = {
        {   // World I
            "/ecoquest/img/World1P0.png",
            "/ecoquest/img/World1P1.png",
            "/ecoquest/img/World1P2.png",
            "/ecoquest/img/World1P3.png",
            "/ecoquest/img/World1P4.png",
            "/ecoquest/img/World1P5.png"
        },
        {   // World II
            "/ecoquest/img/World2P0.png",
            "/ecoquest/img/World2P1.png",
            "/ecoquest/img/World2P2.png",
            "/ecoquest/img/World2P3.png",
            "/ecoquest/img/World2P4.png",
            "/ecoquest/img/World2P5.png"
        },
        {   // World III
            "/ecoquest/img/World3P0.png",
            "/ecoquest/img/World3P1.png",
            "/ecoquest/img/World3P2.png",
            "/ecoquest/img/World3P3.png",
            "/ecoquest/img/World3P4.png",
            "/ecoquest/img/World3P5.png"
        },
        {   // World IV
            "/ecoquest/img/World4P0.png",
            "/ecoquest/img/World4P1.png",
            "/ecoquest/img/World4P2.png",
            "/ecoquest/img/World4P3.png",
            "/ecoquest/img/World4P4.png",
            "/ecoquest/img/World4P5.png"
        },
        {   // World V — add World5P0.png ... World5P5.png to resources when ready
            "/ecoquest/img/World5P0.png",
            "/ecoquest/img/World5P1.png",
            "/ecoquest/img/World5P2.png",
            "/ecoquest/img/World5P3.png",
            "/ecoquest/img/World5P4.png",
            "/ecoquest/img/World5P5.png"
        }
    };
    private static final String[] WORLD_STATUSES = {
        "💀 Dead — the world hasn't started healing yet.",
        "🌵 Barren wasteland — the world needs your help!",
        "🌾 Dry and cracked — a few sparks of life remain...",
        "🌱 Sprouts emerging — you're making a difference!",
        "🌳 Forests growing — the world is recovering!",
        "🌿 Lush and vibrant — a thriving ecosystem!"
    };

    // ── Game state (lives in memory while this screen is open) ───────────────

    private Stage   stage;
    private User    currentUser;
    private int     usableXp;
    private int     currentWorld;
    private int[]   worldHealths = new int[TOTAL_WORLDS];
    private boolean[] unlocked   = new boolean[TOTAL_WORLDS];

    private final StreakService streakService = new StreakService();
    private final GameEngine    gameEngine    = new GameEngine();
    private final Random        random        = new Random();

    // ── UI nodes that need updating after every action ────────────────────────

    private Label       levelLbl, totalXpLbl, usableLbl, co2Lbl, streakLbl;
    private ProgressBar xpBar, healthBar;
    private ImageView   worldImg;
    private Label       worldIndexLbl, worldStatusLbl, worldHealthLbl, impactLbl, apiLbl;
    private Button      prevBtn, nextBtn, unlockBtn, muteBtn, logBtn;
    private ComboBox<String> catCombo, typeCombo;
    private TextField   valueField;
    private Label       typeLabel, valueLabel;

    // ── Entry point ───────────────────────────────────────────────────────────

    /**
     * Loads the player's saved data from the database,
     * builds the scene, and sets it on the stage.
     */
    public void show(Stage stage) {
        this.stage = stage;

        // Load saved game state from database
        String profile = GlobalState.getCurrentProfile();
        currentUser = ProfileService.loadProfile(profile);
        int[] ws = DatabaseHandler.loadWorldState(profile);
        usableXp     = ws[0];
        currentWorld = ws[1];
        for (int i = 0; i < TOTAL_WORLDS; i++) worldHealths[i] = ws[2 + i];
        for (int i = 0; i < TOTAL_WORLDS; i++) unlocked[i]     = ws[7 + i] == 1;

        Object[] sd = DatabaseHandler.loadStreak(profile);
        streakService.setCurrentStreak((int) sd[0]);
        if (sd[1] != null)
            streakService.setLastActivityDate(LocalDate.parse((String) sd[1]));

        SoundService.playBackground();
        stage.setScene(buildScene());
    }

    // ── Build the full scene ──────────────────────────────────────────────────

    private Scene buildScene() {
        BorderPane root = new BorderPane();
        root.setTop(buildTopArea());
        root.setCenter(buildContentArea());
        return new Scene(root, 1200, 750);
    }

    // ── Top area (header bar + stats bar) ────────────────────────────────────

    private VBox buildTopArea() {
        return new VBox(buildHeaderBar(), buildStatsBar());
    }

    private StackPane buildHeaderBar() {
        Button backBtn = new Button("← Menu");
        backBtn.setStyle("-fx-padding: 8 15; -fx-background-color: #4a7c3c; " +
            "-fx-text-fill: white; -fx-font-weight: bold;");
        backBtn.setOnAction(e -> {
            SoundService.stopBackground();
            new MenuScreen().show(stage);
        });

        ImageView logo = new ImageView(loadImage("/ecoquest/img/logo.png"));
        logo.setFitWidth(32);
        logo.setFitHeight(32);
        logo.setPreserveRatio(true);

        Label screenTitle = new Label("EcoQuest World");
        screenTitle.setStyle("-fx-font-size: 20; -fx-font-weight: bold; -fx-text-fill: #90ee90;");
        HBox.setHgrow(screenTitle, Priority.ALWAYS);

        muteBtn = new Button("🔊");
        muteBtn.setStyle("-fx-padding: 8 12; -fx-background-color: #4a7c3c; " +
            "-fx-text-fill: white; -fx-font-weight: bold;");
        muteBtn.setOnAction(e -> {
            SoundService.toggleMute();
            muteBtn.setText(SoundService.isMuted() ? "🔇" : "🔊");
        });

        Label playerLbl = new Label("👤 " + GlobalState.getCurrentProfile());
        playerLbl.setStyle("-fx-font-size: 12; -fx-text-fill: #c8e6c9;");

        HBox bar = new HBox(10, backBtn, logo, screenTitle, muteBtn, playerLbl);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(12, 15, 12, 15));
        bar.setStyle("-fx-background-color: #2d5016;");

        ImageView wm = new ImageView(loadImage("/ecoquest/img/logo.png"));
        wm.setFitWidth(90);
        wm.setFitHeight(90);
        wm.setPreserveRatio(true);
        wm.setOpacity(0.07);

        StackPane header = new StackPane(wm, bar);
        StackPane.setAlignment(wm, Pos.CENTER_RIGHT);
        StackPane.setMargin(wm, new Insets(0, 16, 0, 0));
        return header;
    }

    private HBox buildStatsBar() {
        levelLbl   = statLabel("Level: 1",       "#90ee90");
        totalXpLbl = statLabel("Total XP: 0",    "#90ee90");
        usableLbl  = statLabel("Usable XP: 0",   "#ff8c00");
        co2Lbl     = statLabel("CO₂ Saved: 0 g", "#4fc3f7");
        streakLbl  = statLabel("🔥 Streak: 0",   "#ff8c00");

        xpBar = new ProgressBar(0);
        xpBar.setPrefWidth(180);
        xpBar.setPrefHeight(14);
        xpBar.setMaxWidth(180);
        xpBar.setStyle("-fx-accent: #4a7c3c; -fx-control-inner-background: #1a3a1a;");

        HBox bar = new HBox(24, levelLbl, totalXpLbl, usableLbl, xpBar, co2Lbl, streakLbl);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(10, 15, 10, 15));
        bar.setStyle("-fx-background-color: #1b2e1b; " +
            "-fx-border-color: #4a7c3c; -fx-border-width: 0 0 2 0;");
        return bar;
    }

    // ── Content area (world panel + quest panel side by side) ─────────────────

    private ScrollPane buildContentArea() {
        HBox content = new HBox(16, buildWorldPanel(), buildQuestPanel());
        content.setPadding(new Insets(16));
        content.setStyle("-fx-background-color: #1a2e1a;");

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background: #1a2e1a; -fx-background-color: #1a2e1a;");
        return scroll;
    }

    // ── World panel (left side) ───────────────────────────────────────────────

    private VBox buildWorldPanel() {
        worldIndexLbl = new Label();
        worldIndexLbl.setStyle("-fx-font-size: 14; -fx-font-weight: bold; -fx-text-fill: #90ee90;");

        worldImg = new ImageView();
        worldImg.setFitWidth(340);
        worldImg.setFitHeight(220);
        worldImg.setPreserveRatio(true);

        worldStatusLbl = new Label();
        worldStatusLbl.setStyle("-fx-font-size: 12; -fx-text-fill: #c8e6c9;");
        worldStatusLbl.setWrapText(true);

        worldHealthLbl = new Label();
        worldHealthLbl.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: #90ee90;");

        healthBar = new ProgressBar(0);
        healthBar.setMaxWidth(Double.MAX_VALUE);
        healthBar.setPrefHeight(14);
        healthBar.setStyle("-fx-accent: #4a7c3c;");

        // World navigation buttons
        prevBtn = navButton("◀");
        nextBtn = navButton("▶");
        prevBtn.setOnAction(e -> { if (currentWorld > 0) { currentWorld--; persist(); refreshDisplay(); } });
        nextBtn.setOnAction(e -> {
            if (currentWorld < highestUnlocked() && currentWorld < TOTAL_WORLDS - 1) {
                currentWorld++; persist(); refreshDisplay();
            }
        });
        HBox navRow = new HBox(10, prevBtn, nextBtn);
        navRow.setAlignment(Pos.CENTER);

        // Heal/restore/unlock buttons
        Button healBtn    = actionButton("💚 Heal World (+5%)",         "#2e7d32");
        Button restoreBtn = actionButton("🔄 Restore Nature (random)",  "#558b2f");
        unlockBtn = new Button("🔓 Unlock Next World");
        unlockBtn.setMaxWidth(Double.MAX_VALUE);
        unlockBtn.setVisible(false); // hidden until world reaches 100%
        unlockBtn.setStyle("-fx-padding: 10 16; -fx-background-color: #e65100; " +
            "-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 12;");

        healBtn.setOnAction(e    -> healWorld());
        restoreBtn.setOnAction(e -> restoreNature());
        unlockBtn.setOnAction(e  -> unlockWorld());

        impactLbl = new Label();
        impactLbl.setStyle("-fx-font-size: 11; -fx-text-fill: #a5d6a7;");
        impactLbl.setWrapText(true);

        VBox panel = new VBox(10,
            worldIndexLbl, worldImg, worldStatusLbl,
            worldHealthLbl, healthBar,
            navRow, healBtn, restoreBtn, unlockBtn, impactLbl);
        panel.setPadding(new Insets(16));
        panel.setPrefWidth(380);
        panel.setStyle("-fx-background-color: #243d24; " +
            "-fx-border-color: #5a9c4a; -fx-border-width: 2; -fx-border-radius: 10; -fx-background-radius: 10;");
        return panel;
    }

    // ── Quest panel (right side) ──────────────────────────────────────────────

    private VBox buildQuestPanel() {
        Label questTitle = new Label("⚔️ Log a Quest");
        questTitle.setStyle("-fx-font-size: 16; -fx-font-weight: bold; -fx-text-fill: #90ee90;");

        // Category dropdown
        Label catLabel = new Label("Category:");
        catLabel.setStyle("-fx-font-size: 12; -fx-text-fill: #c8e6c9;");
        catCombo = new ComboBox<>();
        catCombo.getItems().addAll("Transport", "Food", "Recycling");
        catCombo.setMaxWidth(Double.MAX_VALUE);
        catCombo.setOnAction(e -> updateTypeOptions());

        // Type dropdown (changes based on category)
        typeLabel = new Label("Type:");
        typeLabel.setStyle("-fx-font-size: 12; -fx-text-fill: #c8e6c9;");
        typeCombo = new ComboBox<>();
        typeCombo.setMaxWidth(Double.MAX_VALUE);

        // Amount input
        valueLabel = new Label("Amount:");
        valueLabel.setStyle("-fx-font-size: 12; -fx-text-fill: #c8e6c9;");
        valueField = new TextField();
        valueField.setPromptText("Enter a number");
        valueField.setStyle("-fx-background-color: #1a3a1a; -fx-text-fill: #e0e0e0; " +
            "-fx-prompt-text-fill: #666; -fx-border-color: #4a7c3c; -fx-border-radius: 4;");

        // API status message
        apiLbl = new Label("Select a category to start");
        apiLbl.setStyle("-fx-font-size: 11; -fx-text-fill: #81c784;");
        apiLbl.setWrapText(true);

        logBtn = actionButton("⚔️ Log Quest", "#1b5e20");
        logBtn.setMaxWidth(Double.MAX_VALUE);
        logBtn.setOnAction(e -> logActivity());

        // Info box explaining the XP formula
        VBox formulaBox = buildFormulaBox();

        VBox panel = new VBox(10,
            questTitle,
            catLabel, catCombo,
            typeLabel, typeCombo,
            valueLabel, valueField,
            apiLbl, logBtn,
            formulaBox);
        panel.setPadding(new Insets(16));
        panel.setStyle("-fx-background-color: #243d24; " +
            "-fx-border-color: #5a9c4a; -fx-border-width: 2; -fx-border-radius: 10; -fx-background-radius: 10;");
        HBox.setHgrow(panel, Priority.ALWAYS);

        // Do the first display refresh now that all UI nodes exist
        refreshDisplay();

        return panel;
    }

    private VBox buildFormulaBox() {
        Label title = new Label("💡 How XP is calculated");
        title.setStyle("-fx-font-size: 12; -fx-font-weight: bold; -fx-text-fill: #90ee90;");
        Label text = new Label(
            "Transport: CO₂ saved × 100  (live API)\n" +
            "Food:      CO₂ saved × 80   (local factors)\n" +
            "Recycling: CO₂ saved × 60   (local factors)");
        text.setStyle("-fx-font-size: 11; -fx-text-fill: #c8e6c9;");
        text.setWrapText(true);

        VBox box = new VBox(6, title, text);
        box.setPadding(new Insets(10));
        box.setStyle("-fx-background-color: #1a3a1a; " +
            "-fx-border-color: #4a7c3c; -fx-border-width: 1; -fx-border-radius: 6;");
        return box;
    }

    // ── Refresh display — called after every action ───────────────────────────

    private void refreshDisplay() {
        if (currentUser == null) return;

        // Apply any pending level-ups (e.g. loaded from DB with stale level)
        gameEngine.checkLevelUp(currentUser);

        // Stats bar
        int level   = currentUser.getLevel();
        int totalXp = currentUser.getTotalXp();

        levelLbl.setText("Level: " + level);
        totalXpLbl.setText("Total XP: " + totalXp);
        usableLbl.setText("Usable XP: " + usableXp);
        // delegate to GameEngine — single source of truth for XP progress
        xpBar.setProgress(gameEngine.getProgressToNextLevel(currentUser));

        double co2 = DatabaseHandler.getTotalCo2SavedForUser(GlobalState.getCurrentProfile());
        co2Lbl.setText(co2 >= 1 ? String.format("CO₂: %.2f kg", co2)
                                 : String.format("CO₂: %.0f g",  co2 * 1000));
        streakLbl.setText(streakService.getStreakLevel().getIcon() +
            " Streak: " + streakService.getCurrentStreak());

        // World panel
        int health = worldHealths[currentWorld];
        // tier 0 = 0%, tier 1 = 1-20%, tier 2 = 21-40%, tier 3 = 41-60%, tier 4 = 61-80%, tier 5 = 81-100%
        int tier = (health == 0) ? 0 : Math.min(5, (health - 1) / 20 + 1);

        // Pick the image for the current world and health tier
        String imgPath = WORLD_PHASE_IMAGES[currentWorld][health >= 100 ? 5 : tier];
        // If the image file doesn't exist (e.g. World V not added yet), fall back to World I
        javafx.scene.image.Image img = loadImage(imgPath);
        if (img == null) img = loadImage(WORLD_PHASE_IMAGES[0][health >= 100 ? 5 : tier]);
        worldImg.setImage(img);
        worldIndexLbl.setText("🌍 World " + ROMAN[currentWorld] + " / " + ROMAN[TOTAL_WORLDS - 1]);
        worldStatusLbl.setText(health >= 100
            ? "🌟 Paradise restored — you saved the world!" : WORLD_STATUSES[tier]);
        worldHealthLbl.setText("World Health: " + health + "%");
        healthBar.setProgress(health / 100.0);

        prevBtn.setDisable(currentWorld == 0);
        nextBtn.setDisable(currentWorld >= highestUnlocked() || currentWorld == TOTAL_WORLDS - 1);

        boolean canUnlock = currentWorld < TOTAL_WORLDS - 1
            && worldHealths[currentWorld] >= 100
            && !unlocked[currentWorld + 1];
        unlockBtn.setVisible(canUnlock);
        if (canUnlock)
            unlockBtn.setText("🔓 Unlock World " + ROMAN[currentWorld + 1] +
                " (" + UNLOCK_COST[currentWorld + 1] + " XP)");

        impactLbl.setText(co2 >= 50 ? "🌟 Legendary! You're a true eco-hero!"
            : co2 >= 20 ? "🌳 Excellent! The ecosystem is thriving!"
            : co2 >= 5  ? "🌱 Great work! Nature is recovering!"
            : co2 >= 1  ? "🌿 Good start! Keep it up!"
            : "✨ Every action counts — start your journey!");
    }

    // ── Quest logging ─────────────────────────────────────────────────────────

    /** Updates the type dropdown and labels when the category changes */
    private void updateTypeOptions() {
        typeCombo.getItems().clear();
        String cat = catCombo.getValue();
        if (cat == null) return;

        if (cat.equals("Transport")) {
            typeCombo.getItems().addAll("Bike", "Walk", "Bus", "EV");
            typeLabel.setText("How did you travel?");
            valueLabel.setText("Distance (km):");
            apiLbl.setText("🌐 Uses live CarbonInterface API");
        } else if (cat.equals("Food")) {
            typeCombo.getItems().addAll("Vegetarian", "Fish", "Chicken");
            typeLabel.setText("What did you eat? (vs beef baseline)");
            valueLabel.setText("Number of meals:");
            apiLbl.setText("📊 Uses standard food emission factors");
        } else if (cat.equals("Recycling")) {
            typeCombo.getItems().addAll("Plastic", "Paper", "Glass", "Metal");
            typeLabel.setText("What did you recycle?");
            valueLabel.setText("Weight (kg):");
            apiLbl.setText("📊 Uses standard recycling factors");
        }
    }

    /** Validates input then routes to the right calculation method */
    private void logActivity() {
        String cat    = catCombo.getValue();
        String type   = typeCombo.getValue();
        String valTxt = valueField.getText().trim();

        if (cat == null || type == null || valTxt.isEmpty()) {
            showToast("❌ Select a category, type, and enter a value.");
            return;
        }
        double value;
        try {
            value = Double.parseDouble(valTxt);
            if (value <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            showToast("❌ Please enter a positive number.");
            return;
        }

        if ("Transport".equals(cat)) {
            // Transport uses the live CarbonInterface REST API.
            // We can't call the API on the main (UI) thread because it would freeze
            // the window while waiting for the internet response.
            // Solution: JavaFX Task runs the API call in the background.
            //   - call()         runs on the background thread (no UI allowed here)
            //   - setOnSucceeded runs back on the UI thread once call() finishes
            logBtn.setDisable(true);
            apiLbl.setText("🌐 Calling CarbonInterface API...");
            double km = value;

            // Task<Double> means: a background job that returns a Double result
            Task<Double> task = new Task<Double>() {
                @Override
                protected Double call() {
                    // This runs in the background — fetches CO2 data from the internet
                    return CarbonInterfaceService.getCarEmissionsKg(km);
                }
            };

            // This runs on the UI thread once the background task finishes
            task.setOnSucceeded(e -> {
                double carKg = task.getValue(); // get the result from call()
                logBtn.setDisable(false);
                if (carKg < 0) {
                    // API failed — use a reasonable fallback estimate instead
                    carKg = km * 0.19;
                    apiLbl.setStyle("-fx-font-size: 11; -fx-text-fill: #e65100;");
                    apiLbl.setText("⚠️ API unavailable — using 0.19 kg/km estimate");
                } else {
                    apiLbl.setStyle("-fx-font-size: 11; -fx-text-fill: #2e7d32;");
                    apiLbl.setText(String.format("✅ API: car emits %.2f kg CO₂ for %.0f km", carKg, km));
                }
                double saved = CarbonInterfaceService.calcSavingsVsCar(type, km, carKg);
                if (saved <= 0) {
                    showToast("ℹ️ No savings — choose Bike, Walk, Bus or EV.");
                    return;
                }
                finishLogging(cat, type, km, saved);
            });

            // This runs if the background task throws an exception
            task.setOnFailed(e -> {
                logBtn.setDisable(false);
                finishLogging(cat, type, km, CarbonInterfaceService.calcSavingsVsCar(type, km, km * 0.19));
            });

            // Start the background thread (daemon = closes when app closes)
            Thread backgroundThread = new Thread(task);
            backgroundThread.setDaemon(true);
            backgroundThread.start();

        } else {
            // Food and Recycling use local constants (no internet needed)
            double saved = 0;
            if ("Food".equals(cat)) {
                FoodCarbonService.FoodType ft = foodType(type);
                if (ft != null)
                    saved = FoodCarbonService.calculateFoodSavingsWithBeefBaseline(ft, (int) Math.round(value));
            } else {
                RecyclingCarbonService.RecyclingType rt = recyclingType(type);
                if (rt != null)
                    saved = RecyclingCarbonService.calculateRecyclingSavings(rt, value);
            }
            if (saved <= 0) { showToast("ℹ️ No savings — try a greener option!"); return; }
            finishLogging(cat, type, value, saved);
        }
    }

    /** Saves the logged activity to DB, awards XP, updates the display */
    private void finishLogging(String cat, String type, double value, double co2) {
        // Calculate XP based on category — each category has a different multiplier
        int xp;
        if (cat.equals("Transport")) {
            xp = (int)(co2 * 100); // Transport earns the most XP per kg saved
        } else if (cat.equals("Food")) {
            xp = (int)(co2 * 80);  // Food earns slightly less
        } else {
            xp = (int)(co2 * 60);  // Recycling earns the least per kg
        }

        currentUser.addXp(xp);
        usableXp += xp;
        // checkLevelUp loops until all pending levels are applied
        boolean leveledUp = gameEngine.checkLevelUp(currentUser);
        int newLevel = currentUser.getLevel(); // capture before DB reload

        streakService.recordActivity();
        String lastDate = streakService.getLastActivityDate() != null
            ? streakService.getLastActivityDate().toString() : null;

        String profile = GlobalState.getCurrentProfile();
        // Save AFTER level-up so DB has the correct level
        DatabaseHandler.saveUser(profile, currentUser.getTotalXp(), currentUser.getLevel());
        DatabaseHandler.saveStreak(profile, streakService.getCurrentStreak(), lastDate);
        DatabaseHandler.saveActivityForUser(profile, cat, type + " – " + value, co2);
        persist();

        valueField.clear();
        currentUser = ProfileService.loadProfile(profile);
        refreshDisplay();

        String co2Text = co2 >= 0.1
            ? String.format("%.2f kg", co2) : String.format("%.0f g", co2 * 1000);
        if (leveledUp) {
            SoundService.playAchievement();
            showToast("🎉 LEVEL UP! Level " + newLevel + "!  💨 " + co2Text + " saved  ⭐ +" + xp + " XP");
        } else {
            SoundService.playQuest();
            showToast("🌿 Quest logged!  💨 " + co2Text + " saved  ⭐ +" + xp + " XP  💰 " + usableXp + " usable");
        }
    }

    // ── World healing actions ─────────────────────────────────────────────────

    private void healWorld() {
        int health = worldHealths[currentWorld];
        if (health >= 100) { showToast("🌟 Already perfect — this world is fully healed!"); return; }
        int cost = healCost();
        if (usableXp < cost) {
            showToast("❌ Not enough XP — healing costs " + cost + " XP, you have " + usableXp + ".");
            return;
        }
        usableXp -= cost;
        worldHealths[currentWorld] = Math.min(100, health + 5);
        persist();
        currentUser = ProfileService.loadProfile(GlobalState.getCurrentProfile());
        refreshDisplay();

        boolean done = worldHealths[currentWorld] >= 100;
        if (done) SoundService.playWinner(); else SoundService.playHeal();
        showToast(done ? "🌟 World " + ROMAN[currentWorld] + " FULLY HEALED! 🎉  Spent " + cost + " XP"
                       : "💚 Healed!  World " + ROMAN[currentWorld] + " → " + worldHealths[currentWorld] + "%  (spent " + cost + " XP)");
    }

    private void restoreNature() {
        int health = worldHealths[currentWorld];
        if (health >= 100) { showToast("🌟 Already perfect — nature is fully restored!"); return; }
        int cost = restoreCost();
        if (usableXp < cost) {
            showToast("❌ Not enough XP — costs " + cost + " XP, you have " + usableXp + ".");
            return;
        }
        int gain = 1 + random.nextInt(4); // random 1–4%
        usableXp -= cost;
        worldHealths[currentWorld] = Math.min(100, health + gain);
        persist();
        currentUser = ProfileService.loadProfile(GlobalState.getCurrentProfile());
        refreshDisplay();

        boolean done = worldHealths[currentWorld] >= 100;
        if (done) SoundService.playWinner(); else SoundService.playHeal();
        showToast(done ? "🌱 +" + gain + "% — World " + ROMAN[currentWorld] + " FULLY HEALED! 🎉  Spent " + cost + " XP"
                       : "🔄 +" + gain + "%  World " + ROMAN[currentWorld] + " → " + worldHealths[currentWorld] + "%  (spent " + cost + " XP)");
    }

    private void unlockWorld() {
        int next = currentWorld + 1;
        if (next >= TOTAL_WORLDS) return;
        int cost = UNLOCK_COST[next];
        if (usableXp < cost) {
            showToast("❌ Not enough XP — World " + ROMAN[next] + " costs " + cost + " XP, you have " + usableXp + ".");
            return;
        }
        usableXp -= cost;
        unlocked[next] = true;
        currentWorld   = next;
        persist();
        refreshDisplay();
        SoundService.playAchievement();
        showToast("🌍 World " + ROMAN[next] + " Unlocked!  Spent " + cost + " XP");
    }

    // ── Cost helpers ──────────────────────────────────────────────────────────

    private int healCost() {
        int base = 20 + (worldHealths[currentWorld] / 20) * 10;
        return (int)(base * WORLD_MULT[currentWorld]);
    }

    private int restoreCost() {
        return Math.max(5, healCost() / 2);
    }

    private int highestUnlocked() {
        int h = 0;
        for (int i = 1; i < TOTAL_WORLDS; i++)
            if (unlocked[i]) h = i;
        return h;
    }

    /** Saves all world state to the database */
    private void persist() {
        DatabaseHandler.saveWorldState(
            GlobalState.getCurrentProfile(), usableXp, currentWorld, worldHealths, unlocked);
    }

    // ── Type lookup helpers ───────────────────────────────────────────────────

    private FoodCarbonService.FoodType foodType(String name) {
        for (FoodCarbonService.FoodType ft : FoodCarbonService.FoodType.values())
            if (ft.getDisplayName().equals(name)) return ft;
        return null;
    }

    private RecyclingCarbonService.RecyclingType recyclingType(String name) {
        for (RecyclingCarbonService.RecyclingType rt : RecyclingCarbonService.RecyclingType.values())
            if (rt.getDisplayName().equals(name)) return rt;
        return null;
    }

    // ── Small layout helpers ──────────────────────────────────────────────────

    /**
     * Shows a small borderless toast notification that disappears automatically
     * after 2 seconds. Used for heal/restore feedback so the player doesn't
     * have to keep pressing OK.
     */
    private void showToast(String message) {
        Stage toast = new Stage(StageStyle.UNDECORATED);
        toast.initOwner(stage);

        Label lbl = new Label(message);
        lbl.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: white; -fx-wrap-text: true;");
        lbl.setWrapText(true);
        lbl.setMaxWidth(420);

        HBox box = new HBox(lbl);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(14, 22, 14, 22));
        box.setStyle("-fx-background-color: #2d5016; -fx-border-color: #90ee90; " +
                     "-fx-border-width: 2; -fx-border-radius: 10; -fx-background-radius: 10;");

        toast.setScene(new Scene(box));
        toast.setOpacity(0.93);

        // Position it in the bottom-centre of the world screen
        toast.setX(stage.getX() + stage.getWidth()  / 2 - 230);
        toast.setY(stage.getY() + stage.getHeight() - 120);

        toast.show();

        // Auto-close after 2 seconds — no OK button needed
        PauseTransition delay = new PauseTransition(Duration.seconds(2));
        delay.setOnFinished(e -> toast.close());
        delay.play();
    }

    private Label statLabel(String text, String colour) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size: 12; -fx-font-weight: bold; -fx-text-fill: " + colour + ";");
        return l;
    }

    private Button navButton(String text) {
        Button b = new Button(text);
        b.setStyle("-fx-padding: 8 18; -fx-font-size: 14; " +
            "-fx-background-color: #4a7c3c; -fx-text-fill: white; -fx-font-weight: bold;");
        return b;
    }

    private Button actionButton(String text, String colour) {
        Button b = new Button(text);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setStyle("-fx-padding: 10 16; -fx-background-color: " + colour + "; " +
            "-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 12;");
        return b;
    }
}





