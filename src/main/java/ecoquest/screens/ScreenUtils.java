package ecoquest.screens;

import javafx.scene.control.Alert;
import javafx.scene.image.Image;
import java.io.InputStream;

// Shared helpers used by all screen classes.
// Keeps common code in one place instead of copy-pasting it everywhere.
public class ScreenUtils {

    // Roman numeral names for the 5 worlds. Index 0 = "I", 1 = "II", etc.
    public static final String[] ROMAN = {"I", "II", "III", "IV", "V"};

    // Loads an image from src/main/resources by its path (e.g. "/ecoquest/img/logo.png").
    // Returns null if the file is missing so the app never crashes on a missing image.
    public static Image loadImage(String path) {
        try (InputStream is = ScreenUtils.class.getResourceAsStream(path)) {
            return is != null ? new Image(is) : null;
        } catch (Exception e) {
            return null;
        }
    }

    // Shows a blocking OK dialog. Used for errors and confirmations in ProfilesScreen.
    public static void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
