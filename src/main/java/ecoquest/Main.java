package ecoquest;

import javafx.application.Application;
import javafx.stage.Stage;
import ecoquest.database.DatabaseHandler;
import ecoquest.screens.MenuScreen;
import ecoquest.service.ProfileService;
import java.util.List;

// JavaFX calls start() once when the app launches — it is the setup method.
// NOTE: Run Launcher.java, not this class directly (see Launcher.java for why).
public class Main extends Application {

    @Override
    public void start(Stage stage) {
        // 1. Create database tables on first launch (does nothing if they already exist)
        DatabaseHandler.initializeDatabase();

        // 2. Guarantee at least one profile exists
        List<String> profiles = ProfileService.getAllProfiles();
        if (profiles.isEmpty()) {
            ProfileService.createProfile("Player1");
        }

        // 3. Make the first profile the active one
        GlobalState.setCurrentProfile(ProfileService.getAllProfiles().get(0));

        // 4. Open the game window
        stage.setTitle("EcoQuest");
        stage.setWidth(1200);
        stage.setHeight(750);
        new MenuScreen().show(stage);
        stage.show();
    }

    // launch() is a JavaFX method that starts the framework and then calls start()
    public static void main(String[] args) {
        launch(args);
    }
}
