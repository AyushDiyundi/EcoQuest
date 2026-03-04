package ecoquest.service;

import ecoquest.model.User;

// Contains all the game rules — XP calculation, level-up logic, and progress bar value.
// Centralising rules here means changing difficulty only requires editing this file.
public class GameEngine {

    // Each level needs 1000 XP. Level 2 at 1000 total, Level 3 at 2000, and so on.
    private static final int XP_PER_LEVEL = 1000;

    // Converts kg of CO2 saved into XP. Returns 0 for non-positive input.
    public int calculateXp(double co2SavedKg) {
        if (co2SavedKg <= 0) return 0;
        return (int)(co2SavedKg * 100);
    }

    // Checks whether the player's total XP has crossed a level threshold.
    // Uses a while loop (not if) so a single large activity can trigger multiple level-ups.
    // Returns true if the level changed.
    public boolean checkLevelUp(User user) {
        boolean leveledUp = false;
        while (user.getTotalXp() >= user.getLevel() * XP_PER_LEVEL) {
            user.setLevel(user.getLevel() + 1);
            leveledUp = true;
        }
        return leveledUp;
    }

    // Returns a value between 0.0 and 1.0 representing progress through the current level.
    // Used to fill the XP progress bar.
    // Example: Level 3, XP = 2500 → floor=2000, ceil=3000 → progress = 0.5 (50%)
    public double getProgressToNextLevel(User user) {
        int floor   = (user.getLevel() - 1) * XP_PER_LEVEL;  // XP at start of current level
        int ceiling =  user.getLevel()       * XP_PER_LEVEL;  // XP needed to reach next level
        if (ceiling == floor) return 0.0;
        double progress = (double)(user.getTotalXp() - floor) / (ceiling - floor);
        // Math.max/min clamps the value so the bar never goes below 0 or above 1
        return Math.max(0.0, Math.min(1.0, progress));
    }

    // Returns the total XP required to reach a given level
    public int getXpForLevel(int level) {
        return level * XP_PER_LEVEL;
    }
}
