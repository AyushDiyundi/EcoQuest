package ecoquest.service;

import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import java.net.URL;

/**
 * SoundService — manages all game audio using JavaFX MediaPlayer.
 *
 * Sound files (in src/main/resources/ecoquest/sounds/):
 *   Background.mp3     — looping ambient music (menu + world screens)
 *   ButtonClick.mp3    — soft click when a pop-up or button is pressed
 *   Quest.mp3          — fanfare when a quest (activity) is logged
 *   Achievements.wav   — sting when a level-up or XP milestone occurs
 *   HealWorld.wav      — sound when healing or restoring the world
 *   WorldComplete.wav  — triumphant jingle when a world reaches 100%
 */
public class SoundService {

    private static MediaPlayer backgroundPlayer;
    private static boolean muted = false;

    // ── Background music ──────────────────────────────────────────────────────

    public static void playBackground() {
        if (muted) return;
        stopBackground();
        URL url = SoundService.class.getResource("/ecoquest/sounds/Background.mp3");
        if (url == null) return;
        backgroundPlayer = new MediaPlayer(new Media(url.toString()));
        backgroundPlayer.setCycleCount(MediaPlayer.INDEFINITE); // loop forever
        backgroundPlayer.setVolume(0.35);
        backgroundPlayer.play();
    }

    public static void stopBackground() {
        if (backgroundPlayer != null) {
            backgroundPlayer.stop();
            backgroundPlayer.dispose();
            backgroundPlayer = null;
        }
    }

    public static void toggleMute() {
        muted = !muted;
        if (muted) {
            stopBackground();
        } else {
            playBackground();
        }
    }

    public static boolean isMuted() { return muted; }

    // ── One-shot sound effects ────────────────────────────────────────────────

    /** Soft click — played when a button or pop-up notification appears. */
    public static void playNotification() {
        playOnce("/ecoquest/sounds/ButtonClick.mp3", 0.7);
    }

    /** Quest fanfare — played when an activity (quest) is logged. */
    public static void playQuest() {
        playOnce("/ecoquest/sounds/Quest.mp3", 0.9);
    }

    /** Achievement sting — played on level-up or XP milestone. */
    public static void playAchievement() {
        playOnce("/ecoquest/sounds/Achievements.wav", 1.0);
    }

    /** Heal sound — played when healing or restoring the world. */
    public static void playHeal() {
        playOnce("/ecoquest/sounds/HealWorld.wav", 1.0);
    }

    /** Winner jingle — played when a world reaches 100% health. */
    public static void playWinner() {
        playOnce("/ecoquest/sounds/WorldComplete.wav", 1.0);
    }

    // ── Internal helper ───────────────────────────────────────────────────────

    // Loads a sound file, plays it once, then cleans up the MediaPlayer
    private static void playOnce(String resource, double volume) {
        if (muted) return;
        URL url = SoundService.class.getResource(resource);
        if (url == null) return; // file missing — skip silently, don't crash
        MediaPlayer player = new MediaPlayer(new Media(url.toString()));
        player.setVolume(volume);
        player.setOnEndOfMedia(() -> {
            player.stop();
            player.dispose(); // free memory once the sound finishes
        });
        player.play();
    }
}
