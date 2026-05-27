package gcreviewyadmin;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * AdminService.java
 * All database queries for the admin panel.
 * year_level has been completely removed from every query.
 */
public class AdminService {

    // ════════════════════════════════════════════════════════
    //  ADMIN LOGIN
    // ════════════════════════════════════════════════════════
    public static boolean login(String username, String password) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "SELECT password FROM admins WHERE username = ?")) {
            ps.setString(1, username);
            ResultSet rs = ps.executeQuery();
            if (!rs.next()) return false;
            return rs.getString("password").equals(password);
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // ════════════════════════════════════════════════════════
    //  GET STATS  →  [studentCount, fcSetCount, fileCount]
    // ════════════════════════════════════════════════════════
    public static int[] getStats() {
        int[] s = {0, 0, 0};
        try (Connection conn = DBConnection.getConnection()) {
            ResultSet r1 = conn.createStatement().executeQuery("SELECT COUNT(*) FROM users");
            if (r1.next()) s[0] = r1.getInt(1);

            ResultSet r2 = conn.createStatement().executeQuery("SELECT COUNT(*) FROM flashcard_sets");
            if (r2.next()) s[1] = r2.getInt(1);

            ResultSet r3 = conn.createStatement().executeQuery("SELECT COUNT(*) FROM files");
            if (r3.next()) s[2] = r3.getInt(1);
        } catch (SQLException e) { e.printStackTrace(); }
        return s;
    }

    // ════════════════════════════════════════════════════════
    //  GET ALL STUDENTS
    //  Returns String[] per row:
    //  [id, first_name, last_name, course, block, created_at]
    //  NOTE: year_level column is GONE
    // ════════════════════════════════════════════════════════
    public static List<String[]> getAllStudents() {
        return searchStudents("");
    }

    public static List<String[]> searchStudents(String keyword) {
        List<String[]> list = new ArrayList<>();
        String sql;

        if (keyword == null || keyword.trim().isEmpty()) {
            sql = "SELECT id, first_name, last_name, course, block, created_at " +
                  "FROM users ORDER BY created_at DESC";
        } else {
            sql = "SELECT id, first_name, last_name, course, block, created_at " +
                  "FROM users " +
                  "WHERE id LIKE ? OR first_name LIKE ? OR last_name LIKE ? " +
                  "   OR course LIKE ? OR block LIKE ? " +
                  "ORDER BY created_at DESC";
        }

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            if (keyword != null && !keyword.trim().isEmpty()) {
                String k = "%" + keyword.trim() + "%";
                // 5 parameters: id, first_name, last_name, course, block
                for (int i = 1; i <= 5; i++) ps.setString(i, k);
            }

            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new String[]{
                    rs.getString("id"),
                    rs.getString("first_name"),
                    rs.getString("last_name"),
                    rs.getString("course"),
                    rs.getString("block"),
                    rs.getString("created_at") != null
                        ? rs.getString("created_at").substring(0, 10) : "—"
                });
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    // ════════════════════════════════════════════════════════
    //  DELETE STUDENT
    //  ON DELETE CASCADE removes their flashcards + files too
    // ════════════════════════════════════════════════════════
    public static boolean deleteStudent(String id) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "DELETE FROM users WHERE id = ?")) {
            ps.setString(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    // ════════════════════════════════════════════════════════
    //  GET ALL FLASHCARD SETS
    //  Returns String[] per row:
    //  [id, title, subject, owner_name, visibility,
    //   card_count, date, course · block]
    //  NOTE: year_level removed from the joined user data
    // ════════════════════════════════════════════════════════
    public static List<String[]> getAllFCSets(String keyword) {
        List<String[]> list = new ArrayList<>();

        String base =
            "SELECT fs.id, fs.title, fs.subject, fs.owner_name, " +
            "       fs.visibility, fs.created_at, " +
            "       (SELECT COUNT(*) FROM flashcards c WHERE c.set_id = fs.id) AS cnt, " +
            "       u.course, u.block " +
            "FROM flashcard_sets fs " +
            "JOIN users u ON u.id = fs.owner_id ";

        String where = (keyword != null && !keyword.trim().isEmpty())
            ? "WHERE fs.title LIKE ? OR fs.owner_name LIKE ? OR fs.subject LIKE ? " : "";

        String sql = base + where + "ORDER BY fs.created_at DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            if (!where.isEmpty()) {
                String k = "%" + keyword.trim() + "%";
                ps.setString(1, k); ps.setString(2, k); ps.setString(3, k);
            }

            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new String[]{
                    rs.getString("id"),
                    rs.getString("title"),
                    rs.getString("subject")   != null ? rs.getString("subject")   : "—",
                    rs.getString("owner_name"),
                    rs.getString("visibility"),
                    rs.getString("cnt"),
                    rs.getString("created_at") != null
                        ? rs.getString("created_at").substring(0, 10) : "—",
                    rs.getString("course") + " · " + rs.getString("block")
                });
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    // ════════════════════════════════════════════════════════
    //  DELETE FLASHCARD SET
    //  flashcards deleted automatically via CASCADE
    // ════════════════════════════════════════════════════════
    public static boolean deleteFCSet(int id) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "DELETE FROM flashcard_sets WHERE id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    // ════════════════════════════════════════════════════════
    //  GET ALL FILES
    //  Returns String[] per row:
    //  [id, file_name, file_size, subject, owner_name,
    //   visibility, date, course · block]
    //  NOTE: year_level removed
    // ════════════════════════════════════════════════════════
    public static List<String[]> getAllFiles(String keyword) {
        List<String[]> list = new ArrayList<>();

        String base =
            "SELECT f.id, f.file_name, f.file_size, f.subject, " +
            "       f.owner_name, f.visibility, f.created_at, " +
            "       u.course, u.block " +
            "FROM files f " +
            "JOIN users u ON u.id = f.owner_id ";

        String where = (keyword != null && !keyword.trim().isEmpty())
            ? "WHERE f.file_name LIKE ? OR f.owner_name LIKE ? OR f.subject LIKE ? " : "";

        String sql = base + where + "ORDER BY f.created_at DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            if (!where.isEmpty()) {
                String k = "%" + keyword.trim() + "%";
                ps.setString(1, k); ps.setString(2, k); ps.setString(3, k);
            }

            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new String[]{
                    rs.getString("id"),
                    rs.getString("file_name"),
                    rs.getString("file_size")  != null ? rs.getString("file_size")  : "—",
                    rs.getString("subject")    != null ? rs.getString("subject")    : "—",
                    rs.getString("owner_name"),
                    rs.getString("visibility"),
                    rs.getString("created_at") != null
                        ? rs.getString("created_at").substring(0, 10) : "—",
                    rs.getString("course") + " · " + rs.getString("block")
                });
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    // ════════════════════════════════════════════════════════
    //  DELETE FILE RECORD
    // ════════════════════════════════════════════════════════
    public static boolean deleteFile(int id) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "DELETE FROM files WHERE id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }
}