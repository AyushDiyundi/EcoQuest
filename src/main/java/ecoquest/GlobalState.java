package ecoquest;

// Stores which profile is currently active so every screen can read it.
// Any screen can call GlobalState.getCurrentProfile() without needing a parameter passed in.
public class GlobalState {

    private static String currentProfile = "Player1";

    public static String getCurrentProfile()       { return currentProfile; }
    public static void setCurrentProfile(String p) { currentProfile = p; }
}
