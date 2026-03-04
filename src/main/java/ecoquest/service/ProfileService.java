package ecoquest.service;

import ecoquest.model.User;
import java.util.List;

// Sits between the screens and the database for profile operations.
// Screens call these methods; this class calls DatabaseHandler.
// This keeps SQL out of the screen code.
public class ProfileService {

    // Returns the names of all profiles stored in the database
    public static List<String> getAllProfiles() {
        return ecoquest.database.DatabaseHandler.getAllProfiles();
    }

    // Creates a new profile with 0 XP and Level 1. Throws if name is blank or already taken.
    public static void createProfile(String name) {
        String clean = name == null ? "" : name.trim();
        if (clean.isEmpty()) throw new IllegalArgumentException("Profile name cannot be empty");
        if (getAllProfiles().contains(clean)) throw new IllegalArgumentException("Profile '" + clean + "' already exists");
        ecoquest.database.DatabaseHandler.saveUser(clean, 0, 1);
    }

    // Loads a profile from the database as a User object. Throws if not found.
    public static User loadProfile(String name) {
        User user = ecoquest.database.DatabaseHandler.getUser(name);
        if (user == null) throw new IllegalArgumentException("Profile '" + name + "' not found");
        return user;
    }

    // Deletes a profile and all its activity data from the database
    public static void deleteProfile(String name) {
        ecoquest.database.DatabaseHandler.deleteProfile(name);
    }

    // Renames a profile. Throws if the new name is blank or already taken.
    public static void renameProfile(String oldName, String newName) {
        String clean = newName == null ? "" : newName.trim();
        if (clean.isEmpty()) throw new IllegalArgumentException("New name cannot be empty");
        if (getAllProfiles().contains(clean)) throw new IllegalArgumentException("Profile '" + clean + "' already exists");
        ecoquest.database.DatabaseHandler.renameProfile(oldName, clean);
    }
}
