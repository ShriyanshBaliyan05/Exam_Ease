package dao;

import Model.Question;
import Model.User;
import db.DatabaseConnection;
import util.ApiException;

import java.sql.*;
import java.util.*;

public class QuestionDAO {

    public List<Question> getQuestions(int examId, User viewer) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            int teacherId;
            try (PreparedStatement ps = conn.prepareStatement("SELECT teacher_id FROM exams WHERE exam_id = ?")) {
                ps.setInt(1, examId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new ApiException(404, "Examination not found.");
                    teacherId = rs.getInt("teacher_id");
                }
            }

            if ("STUDENT".equals(viewer.getRole())) {
                new AttemptResultDAO().expireOverdueAttempts();
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT status FROM attempts WHERE exam_id = ? AND student_id = ? ORDER BY attempt_id DESC LIMIT 1")) {
                    ps.setInt(1, examId);
                    ps.setInt(2, viewer.getId());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next() || !"IN_PROGRESS".equals(rs.getString("status"))) {
                            throw new ApiException(403, "Start the examination before loading its questions.");
                        }
                    }
                }
                return loadForExam(conn, examId, false);
            }

            if ("TEACHER".equals(viewer.getRole()) && teacherId != viewer.getId()) {
                throw new ApiException(403, "You can only view questions of your own examinations.");
            }
            return loadForExam(conn, examId, true);
        }
    }

    public Question createQuestion(User teacher, int examId, String type, String text,
                                   String optA, String optB, String optC, String optD,
                                   String correctAnswer, int marks) throws SQLException {
        validateQuestionInput(type, text, optA, optB, optC, optD, correctAnswer, marks);
        try (Connection conn = DatabaseConnection.getConnection()) {
            ExamDAO.assertOwnedExam(conn, examId, teacher);
            assertEditable(conn, examId);
            int order = countForExam(conn, examId) + 1;
            boolean mcq = "MCQ".equals(type);

            try (PreparedStatement ps = conn.prepareStatement("""
                INSERT INTO questions (exam_id, question_order, question_type, question_text, option_a, option_b, option_c, option_d, correct_answer, marks, source)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'SQLITE')
            """, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, examId);
                ps.setInt(2, order);
                ps.setString(3, type);
                ps.setString(4, text.trim());
                setOpt(ps, 5, mcq ? optA : null);
                setOpt(ps, 6, mcq ? optB : null);
                setOpt(ps, 7, mcq ? optC : null);
                setOpt(ps, 8, mcq ? optD : null);
                ps.setString(9, correctAnswer);
                ps.setInt(10, marks);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    keys.next();
                    return findById(conn, keys.getInt(1));
                }
            }
        }
    }

    public Question updateQuestion(User teacher, int questionId, String type, String text,
                                   String optA, String optB, String optC, String optD,
                                   String correctAnswer, int marks) throws SQLException {
        validateQuestionInput(type, text, optA, optB, optC, optD, correctAnswer, marks);
        try (Connection conn = DatabaseConnection.getConnection()) {
            int examId = getExamId(conn, questionId);
            ExamDAO.assertOwnedExam(conn, examId, teacher);
            assertEditable(conn, examId);
            boolean mcq = "MCQ".equals(type);

            try (PreparedStatement ps = conn.prepareStatement("""
                UPDATE questions
                SET question_type = ?, question_text = ?, option_a = ?, option_b = ?, option_c = ?, option_d = ?, correct_answer = ?, marks = ?
                WHERE question_id = ?
            """)) {
                ps.setString(1, type);
                ps.setString(2, text.trim());
                setOpt(ps, 3, mcq ? optA : null);
                setOpt(ps, 4, mcq ? optB : null);
                setOpt(ps, 5, mcq ? optC : null);
                setOpt(ps, 6, mcq ? optD : null);
                ps.setString(7, correctAnswer);
                ps.setInt(8, marks);
                ps.setInt(9, questionId);
                ps.executeUpdate();
            }
            return findById(conn, questionId);
        }
    }

    public void deleteQuestion(User teacher, int questionId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            int examId = getExamId(conn, questionId);
            String examStatus = ExamDAO.assertOwnedExam(conn, examId, teacher);
            assertEditable(conn, examId);
            if ("PUBLISHED".equals(examStatus) && countForExam(conn, examId) <= 1) {
                throw new ApiException(409, "A published examination must keep at least one question.");
            }
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM questions WHERE question_id = ?")) {
                ps.setInt(1, questionId);
                ps.executeUpdate();
            }
            compactOrder(conn, examId);
        }
    }

    public void moveQuestion(User teacher, int examId, int index, int delta) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            ExamDAO.assertOwnedExam(conn, examId, teacher);
            assertEditable(conn, examId);
            List<Question> qs = loadForExam(conn, examId, true);
            int target = index + delta;
            if (index < 0 || index >= qs.size() || target < 0 || target >= qs.size()) return;

            Question a = qs.get(index);
            Question b = qs.get(target);
            try (PreparedStatement ps = conn.prepareStatement("UPDATE questions SET question_order = ? WHERE question_id = ?")) {
                ps.setInt(1, b.getOrder());
                ps.setInt(2, a.getId());
                ps.executeUpdate();

                ps.setInt(1, a.getOrder());
                ps.setInt(2, b.getId());
                ps.executeUpdate();
            }
        }
    }

    public List<Question> getQuestionBank(User teacher, int excludeExamId) throws SQLException {
        if (!"TEACHER".equals(teacher.getRole()) && !"ADMIN".equals(teacher.getRole())) {
            throw new ApiException(403, "Not permitted.");
        }
        List<Question> list = new ArrayList<>();
        String sql = "SELECT q.*, e.title AS exam_title FROM questions q JOIN exams e ON q.exam_id = e.exam_id WHERE e.teacher_id = ? AND q.exam_id != ? ORDER BY q.exam_id, q.question_order";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, teacher.getId());
            ps.setInt(2, excludeExamId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Question q = mapQuestion(rs, true);
                    q.setExamTitle(rs.getString("exam_title"));
                    list.add(q);
                }
            }
        }
        return list;
    }

    public void importQuestionFromBank(User teacher, int targetExamId, int sourceQuestionId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            ExamDAO.assertOwnedExam(conn, targetExamId, teacher);
            assertEditable(conn, targetExamId);
            int nextOrder = countForExam(conn, targetExamId) + 1;
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT q.* FROM questions q JOIN exams e ON q.exam_id = e.exam_id WHERE q.question_id = ? AND e.teacher_id = ?")) {
                ps.setInt(1, sourceQuestionId);
                ps.setInt(2, teacher.getId());
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new ApiException(404, "Question not found in your bank.");
                    try (PreparedStatement ins = conn.prepareStatement("""
                        INSERT INTO questions (exam_id, question_order, question_type, question_text, option_a, option_b, option_c, option_d, correct_answer, marks, source)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'SQLITE')
                    """)) {
                        ins.setInt(1, targetExamId);
                        ins.setInt(2, nextOrder);
                        ins.setString(3, rs.getString("question_type"));
                        ins.setString(4, rs.getString("question_text"));
                        ins.setString(5, rs.getString("option_a"));
                        ins.setString(6, rs.getString("option_b"));
                        ins.setString(7, rs.getString("option_c"));
                        ins.setString(8, rs.getString("option_d"));
                        ins.setString(9, rs.getString("correct_answer"));
                        ins.setInt(10, rs.getInt("marks"));
                        ins.executeUpdate();
                    }
                }
            }
        }
    }

    private List<Question> loadForExam(Connection conn, int examId, boolean staffView) throws SQLException {
        List<Question> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT * FROM questions WHERE exam_id = ? ORDER BY question_order ASC, question_id ASC")) {
            ps.setInt(1, examId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapQuestion(rs, staffView));
            }
        }
        if (staffView) {
            Map<String, Integer> seen = new HashMap<>();
            for (Question q : list) {
                String norm = q.getText().trim().toLowerCase();
                if (seen.containsKey(norm)) q.setDuplicateOfId(seen.get(norm));
                else seen.put(norm, q.getId());
            }
        }
        return list;
    }

    private Question mapQuestion(ResultSet rs, boolean staffView) throws SQLException {
        Question q = new Question();
        q.setId(rs.getInt("question_id"));
        q.setExamId(rs.getInt("exam_id"));
        q.setOrder(rs.getInt("question_order"));
        q.setType(rs.getString("question_type"));
        q.setText(rs.getString("question_text"));
        q.setOptionA(rs.getString("option_a"));
        q.setOptionB(rs.getString("option_b"));
        q.setOptionC(rs.getString("option_c"));
        q.setOptionD(rs.getString("option_d"));
        q.setMarks(rs.getInt("marks"));
        if (staffView) {
            q.setCorrectAnswer(rs.getString("correct_answer"));
        }
        return q;
    }

    private void assertEditable(Connection conn, int examId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM attempts WHERE exam_id = ? LIMIT 1")) {
            ps.setInt(1, examId);
            if (ps.executeQuery().next()) {
                throw new ApiException(409, "Questions are locked because students have already attempted this examination.");
            }
        }
    }

    private int countForExam(Connection conn, int examId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM questions WHERE exam_id = ?")) {
            ps.setInt(1, examId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getInt(1) : 0; }
        }
    }

    private int getExamId(Connection conn, int questionId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT exam_id FROM questions WHERE question_id = ?")) {
            ps.setInt(1, questionId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new ApiException(404, "Question not found.");
                return rs.getInt("exam_id");
            }
        }
    }

    private Question findById(Connection conn, int qId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM questions WHERE question_id = ?")) {
            ps.setInt(1, qId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapQuestion(rs, true) : null;
            }
        }
    }

    private void compactOrder(Connection conn, int examId) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement("SELECT question_id FROM questions WHERE exam_id = ? ORDER BY question_order ASC, question_id ASC")) {
            ps.setInt(1, examId);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) ids.add(rs.getInt(1)); }
        }
        try (PreparedStatement ps = conn.prepareStatement("UPDATE questions SET question_order = ? WHERE question_id = ?")) {
            for (int i = 0; i < ids.size(); i++) {
                ps.setInt(1, i + 1);
                ps.setInt(2, ids.get(i));
                ps.executeUpdate();
            }
        }
    }

    private void validateQuestionInput(String type, String text, String a, String b, String c, String d, String correct, int marks) {
        if (text == null || text.trim().isEmpty()) throw new ApiException(422, "Question text is required.");
        if (marks < 1 || marks > 100) throw new ApiException(422, "Marks must be between 1 and 100.");
        if ("MCQ".equals(type)) {
            if (isBlank(a) || isBlank(b) || isBlank(c) || isBlank(d)) {
                throw new ApiException(422, "All four options (A, B, C, D) are required for MCQ.");
            }
            Set<String> set = new HashSet<>(List.of(a.trim().toLowerCase(), b.trim().toLowerCase(), c.trim().toLowerCase(), d.trim().toLowerCase()));
            if (set.size() < 4) throw new ApiException(422, "All four MCQ options must be distinct.");
            if (!List.of("A", "B", "C", "D").contains(correct)) throw new ApiException(422, "Choose correct answer A, B, C, or D.");
        } else if ("TRUE_FALSE".equals(type)) {
            if (!List.of("TRUE", "FALSE").contains(correct)) throw new ApiException(422, "Choose TRUE or FALSE.");
        } else {
            throw new ApiException(422, "Invalid question type.");
        }
    }

    private boolean isBlank(String s) { return s == null || s.trim().isEmpty(); }
    private void setOpt(PreparedStatement ps, int idx, String val) throws SQLException {
        if (val == null || val.trim().isEmpty()) ps.setNull(idx, Types.VARCHAR);
        else ps.setString(idx, val.trim());
    }
}
