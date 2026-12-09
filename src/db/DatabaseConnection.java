package db;

import util.SecurityUtil;

import java.io.File;
import java.sql.*;
import java.time.Instant;

public class DatabaseConnection {
    private static String dbPath = resolveDefaultDbPath();

    private static String resolveDefaultDbPath() {
        String envPath = System.getenv("EXAMEASE_DB_PATH");
        if (envPath != null && !envPath.isBlank()) return envPath;
        File f1 = new File("data/online_exam.db");
        if (f1.exists()) return f1.getPath();
        File f2 = new File("../data/online_exam.db");
        if (f2.exists()) return f2.getPath();
        return "data/online_exam.db";
    }

    public static String getDbPath() {
        return dbPath;
    }

    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new SQLException("SQLite JDBC driver not found. Ensure lib/sqlite-jdbc-3.46.1.3.jar is on classpath.", e);
        }
        File f = new File(dbPath);
        if (f.getParentFile() != null) f.getParentFile().mkdirs();
        Connection conn = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON;");
            st.execute("PRAGMA busy_timeout = 5000;");
        }
        return conn;
    }

    public static void initializeAndMigrate() throws SQLException {
        String now = Instant.now().toString();
        String defaultHash = SecurityUtil.hashPassword("Demo@1234");

        try (Connection conn = getConnection(); Statement st = conn.createStatement()) {
            st.execute("""
                CREATE TABLE IF NOT EXISTS users (
                    user_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    name TEXT NOT NULL,
                    email TEXT UNIQUE NOT NULL,
                    password_hash TEXT NOT NULL,
                    role TEXT NOT NULL CHECK (role IN ('ADMIN', 'TEACHER', 'STUDENT'))
                )
            """);
            addColumnIfMissing(conn, "users", "status", "TEXT NOT NULL DEFAULT 'ACTIVE'");
            addColumnIfMissing(conn, "users", "created_at", "TEXT");
            addColumnIfMissing(conn, "users", "source", "TEXT DEFAULT 'SQLITE'");

            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE users SET password_hash = ?, created_at = COALESCE(created_at, ?), status = COALESCE(status, 'ACTIVE') WHERE password_hash = 'DEMO_ONLY'")) {
                ps.setString(1, defaultHash);
                ps.setString(2, now);
                ps.executeUpdate();
            }

            ensureUser(conn, "Demo Teacher", "teacher@example.com", defaultHash, "TEACHER", now);
            ensureUser(conn, "Demo Student", "student@example.com", defaultHash, "STUDENT", now);
            ensureUser(conn, "Demo Administrator", "admin@example.com", defaultHash, "ADMIN", now);

            st.execute("""
                CREATE TABLE IF NOT EXISTS exams (
                    exam_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    title TEXT NOT NULL,
                    teacher_id INTEGER,
                    duration_minutes INTEGER NOT NULL,
                    total_marks INTEGER NOT NULL,
                    FOREIGN KEY (teacher_id) REFERENCES users(user_id)
                )
            """);
            addColumnIfMissing(conn, "exams", "description", "TEXT DEFAULT ''");
            addColumnIfMissing(conn, "exams", "instructions", "TEXT DEFAULT 'Read every question carefully. No negative marking.'");
            addColumnIfMissing(conn, "exams", "status", "TEXT NOT NULL DEFAULT 'PUBLISHED'");
            addColumnIfMissing(conn, "exams", "start_time", "TEXT");
            addColumnIfMissing(conn, "exams", "end_time", "TEXT");
            addColumnIfMissing(conn, "exams", "allow_answer_review", "INTEGER NOT NULL DEFAULT 1");
            addColumnIfMissing(conn, "exams", "created_at", "TEXT");
            addColumnIfMissing(conn, "exams", "source", "TEXT DEFAULT 'SQLITE'");

            st.execute("""
                CREATE TABLE IF NOT EXISTS questions (
                    question_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    exam_id INTEGER NOT NULL,
                    question_text TEXT NOT NULL,
                    question_type TEXT NOT NULL,
                    option_a TEXT,
                    option_b TEXT,
                    option_c TEXT,
                    option_d TEXT,
                    correct_answer TEXT,
                    marks INTEGER NOT NULL DEFAULT 1,
                    FOREIGN KEY (exam_id) REFERENCES exams(exam_id)
                )
            """);
            addColumnIfMissing(conn, "questions", "question_order", "INTEGER NOT NULL DEFAULT 1");
            addColumnIfMissing(conn, "questions", "source", "TEXT DEFAULT 'SQLITE'");

            st.execute("""
                CREATE TABLE IF NOT EXISTS attempts (
                    attempt_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    student_id INTEGER NOT NULL,
                    exam_id INTEGER NOT NULL,
                    start_time TEXT DEFAULT CURRENT_TIMESTAMP,
                    submit_time TEXT,
                    status TEXT DEFAULT 'IN_PROGRESS',
                    FOREIGN KEY (student_id) REFERENCES users(user_id),
                    FOREIGN KEY (exam_id) REFERENCES exams(exam_id)
                )
            """);
            addColumnIfMissing(conn, "attempts", "submit_mode", "TEXT");

            st.execute("""
                CREATE TABLE IF NOT EXISTS student_answers (
                    answer_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    attempt_id INTEGER NOT NULL,
                    question_id INTEGER NOT NULL,
                    selected_answer TEXT,
                    marks_awarded INTEGER DEFAULT 0,
                    UNIQUE (attempt_id, question_id),
                    FOREIGN KEY (attempt_id) REFERENCES attempts(attempt_id),
                    FOREIGN KEY (question_id) REFERENCES questions(question_id)
                )
            """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS results (
                    result_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    attempt_id INTEGER NOT NULL UNIQUE,
                    score REAL NOT NULL,
                    total_marks INTEGER NOT NULL,
                    evaluation_status TEXT DEFAULT 'EVALUATED',
                    FOREIGN KEY (attempt_id) REFERENCES attempts(attempt_id)
                )
            """);
            addColumnIfMissing(conn, "results", "correct_count", "INTEGER NOT NULL DEFAULT 0");
            addColumnIfMissing(conn, "results", "incorrect_count", "INTEGER NOT NULL DEFAULT 0");
            addColumnIfMissing(conn, "results", "unanswered_count", "INTEGER NOT NULL DEFAULT 0");
        }
    }

    private static void ensureUser(Connection conn, String name, String email, String hash, String role, String now) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT OR IGNORE INTO users (name, email, password_hash, role, status, created_at, source) VALUES (?, ?, ?, ?, 'ACTIVE', ?, 'SQLITE')")) {
            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, hash);
            ps.setString(4, role);
            ps.setString(5, now);
            ps.executeUpdate();
        }
    }

    private static void addColumnIfMissing(Connection conn, String table, String column, String def) throws SQLException {
        boolean found = false;
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery("PRAGMA table_info(" + table + ")")) {
            while (rs.next()) {
                if (column.equalsIgnoreCase(rs.getString("name"))) {
                    found = true;
                    break;
                }
            }
        }
        if (!found) {
            try (Statement st = conn.createStatement()) {
                st.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + def);
            }
        }
    }
}
