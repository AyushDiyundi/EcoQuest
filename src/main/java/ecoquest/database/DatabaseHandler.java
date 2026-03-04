package ecoquest.database;

import ecoquest.model.User;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DatabaseHandler {

    private static final String DB_URL = "jdbc:sqlite:ecoquest.db";

    public static Connection connect() throws SQLException {
        try { Class.forName("org.sqlite.JDBC"); } catch (ClassNotFoundException ignored) {}
        return DriverManager.getConnection(DB_URL);
    }

    public static void initializeDatabase() {
        String activities = "CREATE TABLE IF NOT EXISTS activities (" +
            "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
            "username TEXT NOT NULL DEFAULT 'Player1', " +
            "type TEXT NOT NULL, details TEXT, co2_saved REAL, " +
            "date_created TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
            "FOREIGN KEY(username) REFERENCES users(username))";

        String users = "CREATE TABLE IF NOT EXISTS users (" +
            "username TEXT PRIMARY KEY, total_xp INTEGER DEFAULT 0, level INTEGER DEFAULT 1, " +
            "streak_count INTEGER DEFAULT 0, streak_last_date TEXT DEFAULT NULL, " +
            "world_health INTEGER DEFAULT 0, usable_xp INTEGER DEFAULT 0, " +
            "current_world INTEGER DEFAULT 0, " +
            "world_states TEXT DEFAULT '0,0,0,0,0', " +
            "unlocked_worlds TEXT DEFAULT '1,0,0,0,0', " +
            "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)";

        try (Connection conn = connect(); Statement stmt = conn.createStatement()) {
            stmt.execute(activities);
            stmt.execute(users);
            migrate(conn);
        } catch (SQLException e) {
            System.err.println("DB init error: " + e.getMessage());
        }
    }

    private static void migrate(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            ResultSet rs = stmt.executeQuery("PRAGMA table_info(activities)");
            boolean hasUsername = false;
            while (rs.next()) if ("username".equals(rs.getString("name"))) { hasUsername = true; break; }
            rs.close();
            if (!hasUsername) stmt.execute("ALTER TABLE activities ADD COLUMN username TEXT NOT NULL DEFAULT 'Player1'");

            rs = stmt.executeQuery("PRAGMA table_info(users)");
            boolean hasStreak = false, hasLastDate = false, hasWorldHealth = false,
                    hasUsableXp = false, hasCurrentWorld = false, hasWorldStates = false,
                    hasUnlockedWorlds = false;
            while (rs.next()) {
                String col = rs.getString("name");
                if ("streak_count".equals(col))      hasStreak = true;
                if ("streak_last_date".equals(col))  hasLastDate = true;
                if ("world_health".equals(col))      hasWorldHealth = true;
                if ("usable_xp".equals(col))         hasUsableXp = true;
                if ("current_world".equals(col))     hasCurrentWorld = true;
                if ("world_states".equals(col))      hasWorldStates = true;
                if ("unlocked_worlds".equals(col))   hasUnlockedWorlds = true;
            }
            rs.close();
            if (!hasStreak)         stmt.execute("ALTER TABLE users ADD COLUMN streak_count INTEGER DEFAULT 0");
            if (!hasLastDate)       stmt.execute("ALTER TABLE users ADD COLUMN streak_last_date TEXT DEFAULT NULL");
            if (!hasWorldHealth)    stmt.execute("ALTER TABLE users ADD COLUMN world_health INTEGER DEFAULT 0");
            if (!hasUsableXp)       stmt.execute("ALTER TABLE users ADD COLUMN usable_xp INTEGER DEFAULT 0");
            if (!hasCurrentWorld)   stmt.execute("ALTER TABLE users ADD COLUMN current_world INTEGER DEFAULT 0");
            if (!hasWorldStates)    stmt.execute("ALTER TABLE users ADD COLUMN world_states TEXT DEFAULT '0,0,0,0,0'");
            if (!hasUnlockedWorlds) stmt.execute("ALTER TABLE users ADD COLUMN unlocked_worlds TEXT DEFAULT '1,0,0,0,0'");
        }
    }

    public static void saveStreak(String username, int count, String lastDate) {
        String sql = "UPDATE users SET streak_count = ?, streak_last_date = ? WHERE username = ?";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, count); ps.setString(2, lastDate); ps.setString(3, username);
            ps.executeUpdate();
        } catch (SQLException e) { System.err.println("saveStreak: " + e.getMessage()); }
    }

    public static Object[] loadStreak(String username) {
        String sql = "SELECT streak_count, streak_last_date FROM users WHERE username = ?";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return new Object[]{ rs.getInt("streak_count"), rs.getString("streak_last_date") };
        } catch (SQLException e) { System.err.println("loadStreak: " + e.getMessage()); }
        return new Object[]{ 0, null };
    }

    public static void saveWorldState(String username, int usableXp, int currentWorld,
                                      int[] worldHealths, boolean[] unlockedWorlds) {
        StringBuilder states   = new StringBuilder();
        StringBuilder unlocked = new StringBuilder();
        for (int i = 0; i < worldHealths.length; i++) {
            if (i > 0) { states.append(','); unlocked.append(','); }
            states.append(worldHealths[i]);
            unlocked.append(unlockedWorlds[i] ? 1 : 0);
        }
        String sql = "UPDATE users SET usable_xp=?, current_world=?, world_states=?, unlocked_worlds=?, world_health=? WHERE username=?";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, Math.max(0, usableXp));
            ps.setInt(2, currentWorld);
            ps.setString(3, states.toString());
            ps.setString(4, unlocked.toString());
            ps.setInt(5, worldHealths[currentWorld]);
            ps.setString(6, username);
            ps.executeUpdate();
        } catch (SQLException e) { System.err.println("saveWorldState: " + e.getMessage()); }
    }

    public static int[] loadWorldState(String username) {
        String sql = "SELECT usable_xp, current_world, world_states, unlocked_worlds FROM users WHERE username=?";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                int usableXp     = rs.getInt("usable_xp");
                int currentWorld = rs.getInt("current_world");
                int[] healths    = parseInts(rs.getString("world_states"),   new int[]{0,0,0,0,0});
                int[] unlocked   = parseInts(rs.getString("unlocked_worlds"), new int[]{1,0,0,0,0});
                return new int[]{ usableXp, currentWorld,
                    healths[0],  healths[1],  healths[2],  healths[3],  healths[4],
                    unlocked[0], unlocked[1], unlocked[2], unlocked[3], unlocked[4] };
            }
        } catch (SQLException e) { System.err.println("loadWorldState: " + e.getMessage()); }
        return new int[]{ 0, 0,  0,0,0,0,0,  1,0,0,0,0 };
    }

    private static int[] parseInts(String csv, int[] defaults) {
        int[] result = defaults.clone();
        if (csv == null || csv.isEmpty()) return result;
        String[] parts = csv.split(",");
        for (int i = 0; i < Math.min(result.length, parts.length); i++) {
            try { result[i] = Integer.parseInt(parts[i].trim()); } catch (NumberFormatException ignored) {}
        }
        return result;
    }

    public static void saveUser(String username, int totalXp, int level) {
        try (Connection conn = connect()) {
            try (PreparedStatement upd = conn.prepareStatement(
                    "UPDATE users SET total_xp = ?, level = ? WHERE username = ?")) {
                upd.setInt(1, totalXp); upd.setInt(2, level); upd.setString(3, username);
                if (upd.executeUpdate() == 0) {
                    try (PreparedStatement ins = conn.prepareStatement(
                            "INSERT OR IGNORE INTO users(username, total_xp, level) VALUES(?,?,?)")) {
                        ins.setString(1, username); ins.setInt(2, totalXp); ins.setInt(3, level);
                        ins.executeUpdate();
                    }
                }
            }
        } catch (SQLException e) { System.err.println("saveUser: " + e.getMessage()); }
    }

    public static User getUser(String username) {
        String sql = "SELECT total_xp, level FROM users WHERE username = ?";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return new User(username, rs.getInt("total_xp"), rs.getInt("level"));
        } catch (SQLException e) { System.err.println("getUser: " + e.getMessage()); }
        return null;
    }

    public static List<String> getAllProfiles() {
        List<String> list = new ArrayList<>();
        String sql = "SELECT username FROM users ORDER BY created_at DESC";
        try (Connection conn = connect(); Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) list.add(rs.getString("username"));
        } catch (SQLException e) { System.err.println("getAllProfiles: " + e.getMessage()); }
        return list;
    }

    public static void deleteProfile(String username) {
        try (Connection conn = connect()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM activities WHERE username = ?")) {
                ps.setString(1, username); ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM users WHERE username = ?")) {
                ps.setString(1, username); ps.executeUpdate();
            }
            conn.commit();
        } catch (SQLException e) { System.err.println("deleteProfile: " + e.getMessage()); }
    }

    public static void renameProfile(String oldName, String newName) {
        try (Connection conn = connect()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement("UPDATE users SET username = ? WHERE username = ?")) {
                ps.setString(1, newName); ps.setString(2, oldName); ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement("UPDATE activities SET username = ? WHERE username = ?")) {
                ps.setString(1, newName); ps.setString(2, oldName); ps.executeUpdate();
            }
            conn.commit();
        } catch (SQLException e) { System.err.println("renameProfile: " + e.getMessage()); }
    }

    public static void saveActivityForUser(String username, String type, String details, double co2Saved) {
        String sql = "INSERT INTO activities(username, type, details, co2_saved) VALUES(?,?,?,?)";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username); ps.setString(2, type);
            ps.setString(3, details); ps.setDouble(4, co2Saved);
            ps.executeUpdate();
        } catch (SQLException e) { System.err.println("saveActivity: " + e.getMessage()); }
    }

    public static double getTotalCo2SavedForUser(String username) {
        String sql = "SELECT SUM(co2_saved) as total FROM activities WHERE username = ?";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) { double v = rs.getDouble("total"); return Double.isNaN(v) ? 0.0 : v; }
        } catch (SQLException e) { System.err.println("getTotalCo2: " + e.getMessage()); }
        return 0.0;
    }
}



