package ecoquest.model;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Unit tests for the User model class.
 */
public class UserTest {
    
    private User user;
    
    @Before
    public void setUp() {
        user = new User("TestPlayer", 0, 1);
    }
    
    /**
     * Test user initialization
     */
    @Test
    public void testUserInitialization() {
        assertEquals("Username should be TestPlayer", "TestPlayer", user.getUsername());
        assertEquals("Initial XP should be 0", 0, user.getTotalXp());
        assertEquals("Initial level should be 1", 1, user.getLevel());
    }
    
    /**
     * Test adding XP
     */
    @Test
    public void testAddXp() {
        user.addXp(100);
        assertEquals("XP should be 100", 100, user.getTotalXp());
        
        user.addXp(50);
        assertEquals("XP should be 150", 150, user.getTotalXp());
    }
    
    /**
     * Test adding negative XP (should be ignored)
     */
    @Test
    public void testAddNegativeXp() {
        user.addXp(100);
        user.addXp(-50); // Should be ignored
        assertEquals("XP should still be 100", 100, user.getTotalXp());
    }
    
    /**
     * Test level setter
     */
    @Test
    public void testSetLevel() {
        user.setLevel(5);
        assertEquals("Level should be 5", 5, user.getLevel());
    }
    
    /**
     * Test username setter
     */
    @Test
    public void testSetUsername() {
        user.setUsername("NewName");
        assertEquals("Username should be NewName", "NewName", user.getUsername());
    }
    
    /**
     * Test reset XP
     */
    @Test
    public void testResetXp() {
        user.addXp(500);
        user.resetXp();
        assertEquals("XP should be 0 after reset", 0, user.getTotalXp());
    }
    
    /**
     * Test toString method
     */
    @Test
    public void testToString() {
        user.addXp(250);
        user.setLevel(3);
        String result = user.toString();
        assertTrue("Should contain username", result.contains("TestPlayer"));
        assertTrue("Should contain XP", result.contains("250"));
        assertTrue("Should contain level", result.contains("3"));
    }
}




