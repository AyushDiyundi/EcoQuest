package ecoquest.service;

import ecoquest.model.User;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Unit tests for the GameEngine class.
 * Tests game logic and calculations.
 */
public class GameEngineTest {
    
    private GameEngine gameEngine;
    private User testUser;
    
    @Before
    public void setUp() {
        gameEngine = new GameEngine();
        testUser = new User("TestPlayer", 0, 1);
    }
    
    /**
     * Test XP calculation: 100 XP per kg of CO2
     */
    @Test
    public void testCalculateXp() {
        int xp = gameEngine.calculateXp(5.0); // 5kg saved
        assertEquals("5kg should earn 500 XP", 500, xp);
    }
    
    /**
     * Test XP calculation with zero CO2
     */
    @Test
    public void testCalculateXpZero() {
        int xp = gameEngine.calculateXp(0.0);
        assertEquals("0kg should earn 0 XP", 0, xp);
    }
    
    /**
     * Test XP calculation with negative value (should be treated as 0)
     */
    @Test
    public void testCalculateXpNegative() {
        int xp = gameEngine.calculateXp(-5.0);
        assertEquals("Negative CO2 should earn 0 XP", 0, xp);
    }
    
    /**
     * Test level up detection
     */
    @Test
    public void testCheckLevelUp() {
        // Set XP to just under level 2 threshold
        testUser.addXp(999);
        assertFalse("Should not level up at 999 XP", gameEngine.checkLevelUp(testUser));
        
        // Add 1 more XP to reach threshold
        testUser.addXp(1);
        assertTrue("Should level up at 1000 XP", gameEngine.checkLevelUp(testUser));
        assertEquals("Level should be 2", 2, testUser.getLevel());
    }
    
    /**
     * Test progress calculation
     */
    @Test
    public void testProgressToNextLevel() {
        testUser.addXp(500);
        double progress = gameEngine.getProgressToNextLevel(testUser);
        assertEquals("Should be 50% progress at 500/1000 XP", 0.5, progress, 0.01);
    }
    
    /**
     * Test progress at 0%
     */
    @Test
    public void testProgressZero() {
        double progress = gameEngine.getProgressToNextLevel(testUser);
        assertEquals("Should be 0% at start", 0.0, progress, 0.01);
    }
    
    /**
     * Test XP threshold calculation
     */
    @Test
    public void testGetXpForLevel() {
        assertEquals("Level 1 requires 1000 XP", 1000, gameEngine.getXpForLevel(1));
        assertEquals("Level 2 requires 2000 XP", 2000, gameEngine.getXpForLevel(2));
        assertEquals("Level 5 requires 5000 XP", 5000, gameEngine.getXpForLevel(5));
    }
}




