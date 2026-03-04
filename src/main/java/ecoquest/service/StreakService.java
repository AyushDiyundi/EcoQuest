package ecoquest.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class StreakService {

    public enum StreakLevel {
        NONE("⚫"),
        SPARK("🔥"),
        FLAME("🔥🔥"),
        BLUEFIRE("🔥🔥🔥");

        private final String icon;
        StreakLevel(String icon) { this.icon = icon; }
        public String getIcon() { return icon; }
    }

    private LocalDate lastActivityDate;
    private int currentStreak = 0;

    public void recordActivity() {
        LocalDate today = LocalDate.now();
        if (lastActivityDate == null) {
            currentStreak    = 1;
            lastActivityDate = today;
        } else if (lastActivityDate.equals(today)) {
            // already logged today
        } else {
            long days = ChronoUnit.DAYS.between(lastActivityDate, today);
            currentStreak    = (days == 1) ? currentStreak + 1 : 1;
            lastActivityDate = today;
        }
    }

    public boolean isStreakActive() {
        if (lastActivityDate == null) return false;
        return ChronoUnit.DAYS.between(lastActivityDate, LocalDate.now()) <= 1;
    }

    public StreakLevel getStreakLevel() {
        if (!isStreakActive() || currentStreak == 0) return StreakLevel.NONE;
        if (currentStreak >= 11) return StreakLevel.BLUEFIRE;
        if (currentStreak >= 4)  return StreakLevel.FLAME;
        return StreakLevel.SPARK;
    }

    public int getCurrentStreak() {
        return isStreakActive() ? currentStreak : 0;
    }

    public LocalDate getLastActivityDate()            { return lastActivityDate; }
    public void setLastActivityDate(LocalDate date)   { this.lastActivityDate = date; }
    public void setCurrentStreak(int streak)          { this.currentStreak = streak; }
}



