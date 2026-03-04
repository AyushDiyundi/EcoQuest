package ecoquest;

/**
 * Launcher — the class IntelliJ actually runs.
 *
 * WHY this class exists:
 *   Main.java extends javafx.application.Application.
 *   When IntelliJ runs a class that extends Application directly,
 *   it fails with "JavaFX runtime components are missing" because
 *   the JVM checks for the JavaFX module before even entering main().
 *
 *   The fix: run THIS class instead. It doesn't extend Application,
 *   so the JVM starts normally, then calls Main.main() which launches JavaFX correctly.
 *
 * HOW TO RUN IN INTELLIJ:
 *   Right-click Launcher.java → Run 'Launcher.main()'
 *   OR set Launcher as the Run Configuration main class.
 */
public class Launcher {
    public static void main(String[] args) {
        Main.main(args);
    }
}

