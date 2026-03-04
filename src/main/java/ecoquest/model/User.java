package ecoquest.model;

// Represents one player. Holds their name, total XP earned, and current level.
// This is a plain data class — it stores data, it doesn't talk to the DB or UI.
public class User {

    private String username;
    private int totalXp;
    private int level;

    public User(String username, int totalXp, int level) {
        this.username = username;
        this.totalXp  = totalXp;
        this.level    = level;
    }

    // Getters
    public String getUsername() { return username; }
    public int getTotalXp()     { return totalXp; }
    public int getLevel()       { return level; }

    // Setters
    public void setUsername(String username) { this.username = username; }
    public void setLevel(int level)          { this.level = level; }

    // Adds XP only if the amount is positive — XP can never decrease
    public void addXp(int xp) {
        if (xp > 0) {
            totalXp += xp;
        }
    }

    // Resets XP to 0 — used only in unit tests
    public void resetXp() {
        totalXp = 0;
    }

    @Override
    public String toString() {
        return "User{username='" + username + "', xp=" + totalXp + ", level=" + level + "}";
    }
}
