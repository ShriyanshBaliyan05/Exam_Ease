package dao;

import Model.Exam;
import Model.User;
import db.DatabaseConnection;
import util.ApiException;

import java.sql.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class ExamDAO {

    public List<Exam> getExams(User viewer) throws SQLException {
        new AttemptResultDAO().expireOverdueAttempts();
        List<Exam> list = new ArrayList<>();
        String sql = """
            SELECT e.*, u.name AS teacher_name
            FROM exams e
            LEFT JOIN users u ON e.teacher_id = u.user_id
            ORDER BY COALESCE(e.created_at, '') DESC, e.exam_id DESC
        """;
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                int examId = rs.getInt("exam_id");
                int teacherId = rs.getInt("teacher_id");
                String status = rs.getString("status");

                boolean visible;
                if ("ADMIN".equals(viewer.getRole())) {
                    visible = true;
                } else if ("TEACHER".equals(viewer.getRole())) {
                    visible = teacherId == viewer.getId();
                } else {
                    boolean hasAtt = studentHasAttempt(conn, examId, viewer.getId());
                    visible = "PUBLISHED".equals(status) || ("COMPLETED".equals(status) && hasAtt);
                }
                if (visible) {
                    list.add(buildExam(conn, rs, viewer));
                }
            }
        }
        return list;
    }

    public Exam getExamById(int examId, User viewer) throws SQLException {
        new AttemptResultDAO().expireOverdueAttempts();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT e.*, u.name AS teacher_name FROM exams e LEFT JOIN users u ON e.teacher_id = u.user_id WHERE e.exam_id = ?")) {
            ps.setInt(1, examId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new ApiException(404, "Examination not found.");
                int teacherId = rs.getInt("teacher_id");
                String status = rs.getString("status");
                boolean visible = "ADMIN".equals(viewer.getRole())
                        || ("TEACHER".equals(viewer.getRole()) && teacherId == viewer.getId())
                        || ("STUDENT".equals(viewer.getRole()) && ("PUBLISHED".equals(status) || ("COMPLETED".equals(status) && studentHasAttempt(conn, examId, viewer.getId()))));
                if (!visible) throw new ApiException(403, "You do not have access to this examination.");
                return buildExam(conn, rs, viewer);
            }
        }
    }

    public Exam createExam(User teacher, String title, String description, int durationMinutes, int totalMarks,
                           String status, String instructions, boolean allowAnswerReview) throws SQLException {
        if (!"TEACHER".equals(teacher.getRole())) {
            throw new ApiException(403, "Only teachers can create examinations.");
        }
        validateExamInput(title, durationMinutes, totalMarks, status, instructions);
        if ("PUBLISHED".equals(status)) {
            throw new ApiException(422, "Save the examination as DRAFT first, add questions, and then publish.");
        }
        String now = Instant.now().toString();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("""
                INSERT INTO exams (title, description, teacher_id, duration_minutes, total_marks, status, instructions, allow_answer_review, created_at, source)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'SQLITE')
             """, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, title.trim());
            ps.setString(2, description == null ? "" : description.trim());
            ps.setInt(3, teacher.getId());
            ps.setInt(4, durationMinutes);
            ps.setInt(5, totalMarks);
            ps.setString(6, status);
            ps.setString(7, instructions.trim());
            ps.setInt(8, allowAnswerReview ? 1 : 0);
            ps.setString(9, now);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return getExamById(keys.getInt(1), teacher);
            }
        }
    }

    public Exam updateExam(User teacher, int examId, String title, String description, int durationMinutes, int totalMarks,
                           String status, String instructions, boolean allowAnswerReview) throws SQLException {
        validateExamInput(title, durationMinutes, totalMarks, status, instructions);
        try (Connection conn = DatabaseConnection.getConnection()) {
            assertOwnedExam(conn, examId, teacher);
            if ("PUBLISHED".equals(status)) {
                assertPublishable(conn, examId, totalMarks);
            }
            try (PreparedStatement ps = conn.prepareStatement("""
                UPDATE exams
                SET title = ?, description = ?, duration_minutes = ?, total_marks = ?,
                    status = ?, instructions = ?, allow_answer_review = ?
                WHERE exam_id = ?
            """)) {
                ps.setString(1, title.trim());
                ps.setString(2, description == null ? "" : description.trim());
                ps.setInt(3, durationMinutes);
                ps.setInt(4, totalMarks);
                ps.setString(5, status);
                ps.setString(6, instructions.trim());
                ps.setInt(7, allowAnswerReview ? 1 : 0);
                ps.setInt(8, examId);
                ps.executeUpdate();
            }
        }
        return getExamById(examId, teacher);
    }

    public Exam syncTotalMarksToQuestions(User teacher, int examId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            assertOwnedExam(conn, examId, teacher);
            int sum = 0;
            try (PreparedStatement ps = conn.prepareStatement("SELECT COALESCE(SUM(marks), 0) FROM questions WHERE exam_id = ?")) {
                ps.setInt(1, examId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) sum = rs.getInt(1);
                }
            }
            if (sum <= 0) throw new ApiException(422, "Add at least one question before syncing marks.");
            try (PreparedStatement ps = conn.prepareStatement("UPDATE exams SET total_marks = ? WHERE exam_id = ?")) {
                ps.setInt(1, sum);
                ps.setInt(2, examId);
                ps.executeUpdate();
            }
        }
        return getExamById(examId, teacher);
    }

    public Exam publishExam(User teacher, int examId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            assertOwnedExam(conn, examId, teacher);
            int totalMarks;
            try (PreparedStatement ps = conn.prepareStatement("SELECT total_marks FROM exams WHERE exam_id = ?")) {
                ps.setInt(1, examId);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    totalMarks = rs.getInt("total_marks");
                }
            }
            assertPublishable(conn, examId, totalMarks);
            try (PreparedStatement ps = conn.prepareStatement("UPDATE exams SET status = 'PUBLISHED' WHERE exam_id = ?")) {
                ps.setInt(1, examId);
                ps.executeUpdate();
            }
        }
        return getExamById(examId, teacher);
    }

    public void deleteExam(User teacher, int examId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String status = assertOwnedExam(conn, examId, teacher);
            if (!"DRAFT".equals(status)) {
                throw new ApiException(409, "Only DRAFT examinations can be deleted.");
            }
            try (PreparedStatement delQ = conn.prepareStatement("DELETE FROM questions WHERE exam_id = ?")) {
                delQ.setInt(1, examId);
                delQ.executeUpdate();
            }
            try (PreparedStatement delE = conn.prepareStatement("DELETE FROM exams WHERE exam_id = ?")) {
                delE.setInt(1, examId);
                delE.executeUpdate();
            }
        }
    }

    public static String assertOwnedExam(Connection conn, int examId, User teacher) throws SQLException {
        if (teacher == null || !"TEACHER".equals(teacher.getRole())) {
            throw new ApiException(403, "Only teachers can modify examinations.");
        }
        try (PreparedStatement ps = conn.prepareStatement("SELECT teacher_id, status FROM exams WHERE exam_id = ?")) {
            ps.setInt(1, examId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new ApiException(404, "Examination not found.");
                if (rs.getInt("teacher_id") != teacher.getId()) {
                    throw new ApiException(403, "You can only manage your own examinations.");
                }
                return rs.getString("status");
            }
        }
    }

    private void assertPublishable(Connection conn, int examId, int totalMarks) throws SQLException {
        int cnt = 0, sum = 0;
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) AS c, COALESCE(SUM(marks), 0) AS s FROM questions WHERE exam_id = ?")) {
            ps.setInt(1, examId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) { cnt = rs.getInt("c"); sum = rs.getInt("s"); }
            }
        }
        if (cnt == 0) {
            throw new ApiException(422, "Cannot publish an examination with no questions. Add at least one question first.");
        }
        if (sum != totalMarks) {
            throw new ApiException(422, "Total marks (" + totalMarks + ") must equal the sum of question marks (" + sum + "). Use 'Sync Marks' or edit the exam.");
        }
    }

    private void validateExamInput(String title, int duration, int totalMarks, String status, String instructions) {
        if (title == null || title.trim().length() < 3) throw new ApiException(422, "Examination title must be at least 3 characters.");
        if (duration < 1 || duration > 300) throw new ApiException(422, "Duration must be between 1 and 300 minutes.");
        if (totalMarks < 1 || totalMarks > 1000) throw new ApiException(422, "Total marks must be between 1 and 1000.");
        if (!List.of("DRAFT", "PUBLISHED", "COMPLETED").contains(status)) throw new ApiException(422, "Invalid status.");
        if (instructions == null || instructions.trim().isEmpty()) throw new ApiException(422, "Please provide instructions for students.");
    }

    private Exam buildExam(Connection conn, ResultSet rs, User viewer) throws SQLException {
        int examId = rs.getInt("exam_id");
        Exam e = new Exam();
        e.setId(examId);
        e.setTitle(rs.getString("title"));
        e.setDescription(rs.getString("description") != null ? rs.getString("description") : "");
        e.setTeacherId(rs.getInt("teacher_id"));
        e.setTeacherName(rs.getString("teacher_name") != null ? rs.getString("teacher_name") : "Unknown");
        e.setDurationMinutes(rs.getInt("duration_minutes"));
        e.setTotalMarks(rs.getInt("total_marks"));
        e.setStatus(rs.getString("status"));
        e.setStartTime(rs.getString("start_time"));
        e.setEndTime(rs.getString("end_time"));
        e.setInstructions(rs.getString("instructions") != null ? rs.getString("instructions") : "");
        e.setAllowAnswerReview(rs.getInt("allow_answer_review") == 1);
        e.setCreatedAt(rs.getString("created_at"));
        e.setAvailability(computeAvailability(e.getStartTime(), e.getEndTime()));

        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) AS c, COALESCE(SUM(marks), 0) AS s FROM questions WHERE exam_id = ?")) {
            ps.setInt(1, examId);
            try (ResultSet qrs = ps.executeQuery()) {
                if (qrs.next()) {
                    e.setQuestionCount(qrs.getInt("c"));
                    e.setQuestionMarksTotal(qrs.getInt("s"));
                }
            }
        }
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM attempts WHERE exam_id = ?")) {
            ps.setInt(1, examId);
            try (ResultSet ars = ps.executeQuery()) {
                if (ars.next()) e.setAttemptCount(ars.getInt(1));
            }
        }

        if ("STUDENT".equals(viewer.getRole())) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT a.attempt_id, a.status, r.result_id FROM attempts a LEFT JOIN results r ON r.attempt_id = a.attempt_id WHERE a.exam_id = ? AND a.student_id = ? ORDER BY a.attempt_id DESC LIMIT 1")) {
                ps.setInt(1, examId);
                ps.setInt(2, viewer.getId());
                try (ResultSet ars = ps.executeQuery()) {
                    if (ars.next()) {
                        e.setMyAttemptId(ars.getInt("attempt_id"));
                        e.setMyAttemptStatus(ars.getString("status"));
                        int rid = ars.getInt("result_id");
                        e.setMyResultId(ars.wasNull() ? null : rid);
                    }
                }
            }
        }
        return e;
    }

    public static String computeAvailability(String startTime, String endTime) {
        Instant now = Instant.now();
        if (startTime != null && !startTime.isBlank()) {
            try { if (now.isBefore(Instant.parse(startTime))) return "UPCOMING"; } catch (Exception ignored) {}
        }
        if (endTime != null && !endTime.isBlank()) {
            try { if (now.isAfter(Instant.parse(endTime))) return "CLOSED"; } catch (Exception ignored) {}
        }
        return "AVAILABLE";
    }

    private boolean studentHasAttempt(Connection conn, int examId, int studentId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM attempts WHERE exam_id = ? AND student_id = ? LIMIT 1")) {
            ps.setInt(1, examId);
            ps.setInt(2, studentId);
            return ps.executeQuery().next();
        }
    }
}
