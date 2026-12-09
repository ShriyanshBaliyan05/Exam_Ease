package dao;

import Model.User;
import db.DatabaseConnection;
import util.ApiException;
import util.SecurityUtil;

import java.sql.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class UserDAO {

    public User login(String email, String password) throws SQLException {
        if (email == null || email.isBlank() || password == null || password.isEmpty()) {
            throw new ApiException(401, "Email and password are required.");
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM users WHERE LOWER(email) = LOWER(?)")) {
            ps.setString(1, email.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new ApiException(401, "Invalid email or password.");
                }
                if (!SecurityUtil.verifyPassword(password, rs.getString("password_hash"))) {
                    throw new ApiException(401, "Invalid email or password.");
                }
                if (!"ACTIVE".equalsIgnoreCase(rs.getString("status"))) {
                    throw new ApiException(403, "This account has been deactivated. Contact an administrator.");
                }
                return mapUser(rs);
            }
        }
    }

    public List<User> getAllUsers(User actor) throws SQLException {
        if (actor == null || !"ADMIN".equals(actor.getRole())) {
            throw new ApiException(403, "Administrator access required.");
        }
        List<User> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM users ORDER BY user_id ASC")) {
            while (rs.next()) {
                list.add(mapUser(rs));
            }
        }
        return list;
    }

    public User createUser(User actor, String name, String email, String password, String role, String status) throws SQLException {
        if (actor == null || !"ADMIN".equals(actor.getRole())) {
            throw new ApiException(403, "Administrator access required.");
        }
        validateUserInput(name, email, password, role, status, true);

        try (Connection conn = DatabaseConnection.getConnection()) {
            if (emailExists(conn, email.trim(), -1)) {
                throw new ApiException(422, "This email address is already registered.");
            }
            String now = Instant.now().toString();
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO users (name, email, password_hash, role, status, created_at, source) VALUES (?, ?, ?, ?, ?, ?, 'SQLITE')",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, name.trim());
                ps.setString(2, email.trim().toLowerCase());
                ps.setString(3, SecurityUtil.hashPassword(password));
                ps.setString(4, role);
                ps.setString(5, status);
                ps.setString(6, now);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    keys.next();
                    return findById(conn, keys.getInt(1));
                }
            }
        }
    }

    public User updateUser(User actor, int targetId, String name, String email, String role, String status, String newPassword) throws SQLException {
        if (actor == null || !"ADMIN".equals(actor.getRole())) {
            throw new ApiException(403, "Administrator access required.");
        }
        boolean changePw = newPassword != null && !newPassword.isEmpty();
        validateUserInput(name, email, newPassword, role, status, changePw);

        try (Connection conn = DatabaseConnection.getConnection()) {
            User existing = findById(conn, targetId);
            if (existing == null) throw new ApiException(404, "User not found.");
            if (emailExists(conn, email.trim(), targetId)) {
                throw new ApiException(422, "This email address is already registered.");
            }
            if (actor.getId() == targetId && (!role.equals(existing.getRole()) || !"ACTIVE".equals(status))) {
                throw new ApiException(409, "You cannot change the role or deactivate your own account.");
            }

            if (changePw) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE users SET name = ?, email = ?, role = ?, status = ?, password_hash = ? WHERE user_id = ?")) {
                    ps.setString(1, name.trim());
                    ps.setString(2, email.trim().toLowerCase());
                    ps.setString(3, role);
                    ps.setString(4, status);
                    ps.setString(5, SecurityUtil.hashPassword(newPassword));
                    ps.setInt(6, targetId);
                    ps.executeUpdate();
                }
            } else {
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE users SET name = ?, email = ?, role = ?, status = ? WHERE user_id = ?")) {
                    ps.setString(1, name.trim());
                    ps.setString(2, email.trim().toLowerCase());
                    ps.setString(3, role);
                    ps.setString(4, status);
                    ps.setInt(5, targetId);
                    ps.executeUpdate();
                }
            }
            return findById(conn, targetId);
        }
    }

    public User setUserStatus(User actor, int targetId, String status) throws SQLException {
        if (actor == null || !"ADMIN".equals(actor.getRole())) {
            throw new ApiException(403, "Administrator access required.");
        }
        if (actor.getId() == targetId && !"ACTIVE".equals(status)) {
            throw new ApiException(409, "You cannot deactivate your own account.");
        }
        try (Connection conn = DatabaseConnection.getConnection()) {
            User existing = findById(conn, targetId);
            if (existing == null) throw new ApiException(404, "User not found.");
            try (PreparedStatement ps = conn.prepareStatement("UPDATE users SET status = ? WHERE user_id = ?")) {
                ps.setString(1, status);
                ps.setInt(2, targetId);
                ps.executeUpdate();
            }
            return findById(conn, targetId);
        }
    }

    public User updateProfile(int userId, String newName) throws SQLException {
        if (newName == null || newName.trim().length() < 3) {
            throw new ApiException(422, "Name must be at least 3 characters.");
        }
        try (Connection conn = DatabaseConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement("UPDATE users SET name = ? WHERE user_id = ?")) {
                ps.setString(1, newName.trim());
                ps.setInt(2, userId);
                ps.executeUpdate();
            }
            return findById(conn, userId);
        }
    }

    public void changePassword(int userId, String currentPassword, String newPassword) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT password_hash FROM users WHERE user_id = ?")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new ApiException(404, "User not found.");
                if (!SecurityUtil.verifyPassword(currentPassword, rs.getString("password_hash"))) {
                    throw new ApiException(422, "Current password is incorrect.");
                }
            }
            String err = SecurityUtil.validatePassword(newPassword);
            if (err != null) throw new ApiException(422, err);

            try (PreparedStatement ups = conn.prepareStatement("UPDATE users SET password_hash = ? WHERE user_id = ?")) {
                ups.setString(1, SecurityUtil.hashPassword(newPassword));
                ups.setInt(2, userId);
                ups.executeUpdate();
            }
        }
    }

    private void validateUserInput(String name, String email, String password, String role, String status, boolean requirePw) {
        if (name == null || name.trim().length() < 3) {
            throw new ApiException(422, "Full name must be at least 3 characters.");
        }
        if (email == null || !email.trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new ApiException(422, "Enter a valid email address.");
        }
        if (!List.of("ADMIN", "TEACHER", "STUDENT").contains(role)) {
            throw new ApiException(422, "Select a valid role.");
        }
        if (!List.of("ACTIVE", "INACTIVE").contains(status)) {
            throw new ApiException(422, "Select a valid account status.");
        }
        if (requirePw) {
            String err = SecurityUtil.validatePassword(password);
            if (err != null) throw new ApiException(422, err);
        }
    }

    private boolean emailExists(Connection conn, String email, int excludeId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM users WHERE LOWER(email) = LOWER(?) AND user_id != ?")) {
            ps.setString(1, email);
            ps.setInt(2, excludeId);
            return ps.executeQuery().next();
        }
    }

    private User findById(Connection conn, int id) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM users WHERE user_id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapUser(rs) : null;
            }
        }
    }

    public static User mapUser(ResultSet rs) throws SQLException {
        User u = new User();
        u.setId(rs.getInt("user_id"));
        u.setName(rs.getString("name"));
        u.setEmail(rs.getString("email"));
        u.setRole(rs.getString("role"));
        u.setStatus(rs.getString("status"));
        u.setCreatedAt(rs.getString("created_at"));
        return u;
    }
}
