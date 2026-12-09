package dao;

import Model.Attempt;
import Model.Question;
import Model.Result;
import Model.User;
import db.DatabaseConnection;
import util.ApiException;

import java.sql.*;
import java.time.Instant;
import java.util.*;

public class AttemptResultDAO {
    private static final long DEADLINE_GRACE_MS = 4000L;

    public void expireOverdueAttempts() throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            List<Integer> overdue = new ArrayList<>();
            long nowMs = Instant.now().toEpochMilli();
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery("""
                    SELECT a.attempt_id, a.start_time, e.duration_minutes, e.end_time
                    FROM attempts a
                    JOIN exams e ON a.exam_id = e.exam_id
                    WHERE a.status = 'IN_PROGRESS'
                 """)) {
                while (rs.next()) {
                    long dl = computeDeadlineMs(rs.getString("start_time"), rs.getInt("duration_minutes"), rs.getString("end_time"));
                    if (nowMs > dl + DEADLINE_GRACE_MS) {
                        overdue.add(rs.getInt("attempt_id"));
                    }
                }
            }
            for (int id : overdue) {
                evaluateAndFinalize(conn, id, "AUTO");
            }
        }
    }

    public List<Attempt> getAttempts(User viewer, Integer examIdFilter) throws SQLException {
        expireOverdueAttempts();
        StringBuilder sql = new StringBuilder("""
            SELECT a.*, u.name AS student_name, e.title AS exam_title, e.duration_minutes, e.end_time,
                   r.result_id, r.score, r.total_marks AS result_total
            FROM attempts a
            JOIN users u ON a.student_id = u.user_id
            JOIN exams e ON a.exam_id = e.exam_id
            LEFT JOIN results r ON r.attempt_id = a.attempt_id
            WHERE 1=1
        """);
        List<Object> params = new ArrayList<>();
        if ("STUDENT".equals(viewer.getRole())) {
            sql.append(" AND a.student_id = ?");
            params.add(viewer.getId());
        } else if ("TEACHER".equals(viewer.getRole())) {
            sql.append(" AND e.teacher_id = ?");
            params.add(viewer.getId());
        }
        if (examIdFilter != null) {
            sql.append(" AND a.exam_id = ?");
            params.add(examIdFilter);
        }
        sql.append(" ORDER BY a.start_time DESC, a.attempt_id DESC");

        List<Attempt> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int attemptId = rs.getInt("attempt_id");
                    int examId = rs.getInt("exam_id");
                    int rid = rs.getInt("result_id");
                    boolean hasResult = !rs.wasNull();
                    double score = rs.getDouble("score");
                    int total = hasResult ? rs.getInt("result_total") : sumQuestionMarks(conn, examId);

                    Attempt a = new Attempt();
                    a.setId(attemptId);
                    a.setStudentId(rs.getInt("student_id"));
                    a.setStudentName(rs.getString("student_name"));
                    a.setExamId(examId);
                    a.setExamTitle(rs.getString("exam_title"));
                    a.setDurationMinutes(rs.getInt("duration_minutes"));
                    a.setStartTime(rs.getString("start_time"));
                    a.setSubmitTime(rs.getString("submit_time"));
                    a.setStatus(rs.getString("status"));
                    a.setSubmitMode(rs.getString("submit_mode"));
                    a.setAnsweredCount(countAnswered(conn, attemptId));
                    a.setQuestionCount(countQuestions(conn, examId));
                    a.setTotalMarks(total);
                    a.setScore(hasResult ? score : null);
                    a.setPercentage(hasResult ? percentOf(score, total) : null);
                    a.setResultId(hasResult ? rid : null);
                    a.setDeadlineEpochMs(computeDeadlineMs(a.getStartTime(), a.getDurationMinutes(), rs.getString("end_time")));
                    list.add(a);
                }
            }
        }
        return list;
    }

    public Attempt startOrResumeAttempt(User student, int examId) throws SQLException {
        if (!"STUDENT".equals(student.getRole())) {
            throw new ApiException(403, "Only students can attempt examinations.");
        }
        expireOverdueAttempts();

        try (Connection conn = DatabaseConnection.getConnection()) {
            String status, startTime, endTime;
            try (PreparedStatement ps = conn.prepareStatement("SELECT status, start_time, end_time FROM exams WHERE exam_id = ?")) {
                ps.setInt(1, examId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new ApiException(404, "Examination not found.");
                    status = rs.getString("status");
                    startTime = rs.getString("start_time");
                    endTime = rs.getString("end_time");
                }
            }
            if (!"PUBLISHED".equals(status)) throw new ApiException(403, "This examination is not open for attempts.");

            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT attempt_id, status FROM attempts WHERE exam_id = ? AND student_id = ? ORDER BY attempt_id DESC LIMIT 1")) {
                ps.setInt(1, examId);
                ps.setInt(2, student.getId());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        if ("IN_PROGRESS".equals(rs.getString("status"))) {
                            return loadAttemptDetail(conn, rs.getInt("attempt_id"));
                        }
                        throw new ApiException(409, "You have already completed this examination.");
                    }
                }
            }

            String avail = ExamDAO.computeAvailability(startTime, endTime);
            if ("UPCOMING".equals(avail)) throw new ApiException(409, "This examination has not opened yet.");
            if ("CLOSED".equals(avail)) throw new ApiException(409, "This examination is closed.");
            if (countQuestions(conn, examId) == 0) throw new ApiException(409, "This examination has no questions yet.");

            String now = Instant.now().toString();
            try (PreparedStatement ins = conn.prepareStatement(
                    "INSERT INTO attempts (student_id, exam_id, start_time, status) VALUES (?, ?, ?, 'IN_PROGRESS')",
                    Statement.RETURN_GENERATED_KEYS)) {
                ins.setInt(1, student.getId());
                ins.setInt(2, examId);
                ins.setString(3, now);
                ins.executeUpdate();
                try (ResultSet keys = ins.getGeneratedKeys()) {
                    keys.next();
                    return loadAttemptDetail(conn, keys.getInt(1));
                }
            }
        }
    }

    public void saveAnswer(User student, int attemptId, int questionId, String selectedAnswer) throws SQLException {
        expireOverdueAttempts();
        try (Connection conn = DatabaseConnection.getConnection()) {
            String status;
            int examId;
            try (PreparedStatement ps = conn.prepareStatement("SELECT student_id, exam_id, status FROM attempts WHERE attempt_id = ?")) {
                ps.setInt(1, attemptId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new ApiException(404, "Attempt not found.");
                    if (rs.getInt("student_id") != student.getId()) throw new ApiException(403, "Access denied.");
                    examId = rs.getInt("exam_id");
                    status = rs.getString("status");
                }
            }
            if (!"IN_PROGRESS".equals(status)) {
                throw new ApiException(409, "This attempt is already submitted and locked.");
            }
            try (PreparedStatement ps = conn.prepareStatement("SELECT question_type FROM questions WHERE question_id = ? AND exam_id = ?")) {
                ps.setInt(1, questionId);
                ps.setInt(2, examId);
                if (!ps.executeQuery().next()) throw new ApiException(404, "Question does not belong to this exam.");
            }

            try (PreparedStatement ps = conn.prepareStatement("""
                INSERT INTO student_answers (attempt_id, question_id, selected_answer, marks_awarded)
                VALUES (?, ?, ?, 0)
                ON CONFLICT(attempt_id, question_id) DO UPDATE SET selected_answer = excluded.selected_answer
            """)) {
                ps.setInt(1, attemptId);
                ps.setInt(2, questionId);
                if (selectedAnswer == null || selectedAnswer.isBlank()) ps.setNull(3, Types.VARCHAR);
                else ps.setString(3, selectedAnswer);
                ps.executeUpdate();
            }
        }
    }

    public int submitAttempt(User student, int attemptId, boolean auto) throws SQLException {
        expireOverdueAttempts();
        try (Connection conn = DatabaseConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement("SELECT student_id FROM attempts WHERE attempt_id = ?")) {
                ps.setInt(1, attemptId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new ApiException(404, "Attempt not found.");
                    if (rs.getInt("student_id") != student.getId()) throw new ApiException(403, "Access denied.");
                }
            }
            return evaluateAndFinalize(conn, attemptId, auto ? "AUTO" : "MANUAL");
        }
    }

    public List<Result> getResults(User viewer, Integer examIdFilter) throws SQLException {
        expireOverdueAttempts();
        StringBuilder sql = new StringBuilder("""
            SELECT r.*, a.exam_id, a.student_id, a.start_time, a.submit_time, a.submit_mode,
                   e.title AS exam_title, e.teacher_id, e.allow_answer_review,
                   t.name AS teacher_name,
                   s.name AS student_name, s.email AS student_email
            FROM results r
            JOIN attempts a ON r.attempt_id = a.attempt_id
            JOIN exams e ON a.exam_id = e.exam_id
            LEFT JOIN users t ON e.teacher_id = t.user_id
            JOIN users s ON a.student_id = s.user_id
            WHERE 1=1
        """);
        List<Object> params = new ArrayList<>();
        if ("STUDENT".equals(viewer.getRole())) {
            sql.append(" AND a.student_id = ?");
            params.add(viewer.getId());
        } else if ("TEACHER".equals(viewer.getRole())) {
            sql.append(" AND e.teacher_id = ?");
            params.add(viewer.getId());
        }
        if (examIdFilter != null) {
            sql.append(" AND a.exam_id = ?");
            params.add(examIdFilter);
        }
        sql.append(" ORDER BY COALESCE(a.submit_time, a.start_time) DESC, r.result_id DESC");

        List<Result> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapResult(rs));
            }
        }
        return list;
    }

    public Result getResultDetail(User viewer, int resultId) throws SQLException {
        expireOverdueAttempts();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("""
                SELECT r.*, a.exam_id, a.student_id, a.start_time, a.submit_time, a.submit_mode,
                       e.title AS exam_title, e.teacher_id, e.allow_answer_review,
                       t.name AS teacher_name,
                       s.name AS student_name, s.email AS student_email
                FROM results r
                JOIN attempts a ON r.attempt_id = a.attempt_id
                JOIN exams e ON a.exam_id = e.exam_id
                LEFT JOIN users t ON e.teacher_id = t.user_id
                JOIN users s ON a.student_id = s.user_id
                WHERE r.result_id = ?
             """)) {
            ps.setInt(1, resultId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new ApiException(404, "Result not found.");
                int studentId = rs.getInt("student_id");
                int teacherId = rs.getInt("teacher_id");
                boolean allowed = "ADMIN".equals(viewer.getRole())
                        || ("STUDENT".equals(viewer.getRole()) && studentId == viewer.getId())
                        || ("TEACHER".equals(viewer.getRole()) && teacherId == viewer.getId());
                if (!allowed) throw new ApiException(403, "You do not have permission to view this scorecard.");

                Result res = mapResult(rs);
                boolean reviewAllowed = !"STUDENT".equals(viewer.getRole()) || rs.getInt("allow_answer_review") == 1;
                res.setAnswerReviewAllowed(reviewAllowed);

                if (reviewAllowed) {
                    List<Result.BreakdownRow> rows = new ArrayList<>();
                    try (PreparedStatement qps = conn.prepareStatement("""
                        SELECT q.*, sa.selected_answer, sa.marks_awarded
                        FROM questions q
                        LEFT JOIN student_answers sa ON sa.question_id = q.question_id AND sa.attempt_id = ?
                        WHERE q.exam_id = ?
                        ORDER BY q.question_order ASC, q.question_id ASC
                    """)) {
                        qps.setInt(1, res.getAttemptId());
                        qps.setInt(2, res.getExamId());
                        try (ResultSet qrs = qps.executeQuery()) {
                            while (qrs.next()) {
                                Question q = new Question();
                                q.setType(qrs.getString("question_type"));
                                q.setOptionA(qrs.getString("option_a"));
                                q.setOptionB(qrs.getString("option_b"));
                                q.setOptionC(qrs.getString("option_c"));
                                q.setOptionD(qrs.getString("option_d"));

                                Result.BreakdownRow row = new Result.BreakdownRow();
                                row.setQuestionId(qrs.getInt("question_id"));
                                row.setOrder(qrs.getInt("question_order"));
                                row.setText(qrs.getString("question_text"));
                                row.setType(q.getType());
                                String sel = qrs.getString("selected_answer");
                                String corr = qrs.getString("correct_answer");
                                row.setSelectedKey(sel);
                                row.setCorrectKey(corr);
                                row.setSelectedLabel(q.formatAnswerLabel(sel));
                                row.setCorrectLabel(q.formatAnswerLabel(corr));
                                row.setMarks(qrs.getInt("marks"));
                                int aw = qrs.getInt("marks_awarded");
                                row.setMarksAwarded(qrs.wasNull() ? 0 : aw);
                                rows.add(row);
                            }
                        }
                    }
                    res.setBreakdown(rows);
                }
                return res;
            }
        }
    }

    private synchronized int evaluateAndFinalize(Connection conn, int attemptId, String submitMode) throws SQLException {
        Integer existing = findResultIdByAttempt(conn, attemptId);
        if (existing != null) return existing;

        int examId;
        try (PreparedStatement ps = conn.prepareStatement("SELECT exam_id FROM attempts WHERE attempt_id = ?")) {
            ps.setInt(1, attemptId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new ApiException(404, "Attempt not found.");
                examId = rs.getInt("exam_id");
            }
        }

        Map<Integer, String> ansMap = new HashMap<>();
        try (PreparedStatement ps = conn.prepareStatement("SELECT question_id, selected_answer FROM student_answers WHERE attempt_id = ?")) {
            ps.setInt(1, attemptId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) ansMap.put(rs.getInt("question_id"), rs.getString("selected_answer"));
            }
        }

        double score = 0.0;
        int totalMarks = 0, correct = 0, incorrect = 0, unanswered = 0;

        try (PreparedStatement ps = conn.prepareStatement("SELECT question_id, correct_answer, marks FROM questions WHERE exam_id = ?")) {
            ps.setInt(1, examId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int qid = rs.getInt("question_id");
                    String corr = rs.getString("correct_answer");
                    int marks = rs.getInt("marks");
                    totalMarks += marks;

                    String sel = ansMap.get(qid);
                    int awarded = 0;
                    if (sel == null || sel.isBlank()) {
                        unanswered++;
                    } else if (sel.equalsIgnoreCase(corr)) {
                        awarded = marks;
                        score += marks;
                        correct++;
                    } else {
                        incorrect++;
                    }
                    if (ansMap.containsKey(qid)) {
                        try (PreparedStatement ups = conn.prepareStatement(
                                "UPDATE student_answers SET marks_awarded = ? WHERE attempt_id = ? AND question_id = ?")) {
                            ups.setInt(1, awarded);
                            ups.setInt(2, attemptId);
                            ups.setInt(3, qid);
                            ups.executeUpdate();
                        }
                    }
                }
            }
        }

        String now = Instant.now().toString();
        try (PreparedStatement ups = conn.prepareStatement(
                "UPDATE attempts SET submit_time = ?, submit_mode = ?, status = 'EVALUATED' WHERE attempt_id = ?")) {
            ups.setString(1, now);
            ups.setString(2, submitMode);
            ups.setInt(3, attemptId);
            ups.executeUpdate();
        }

        try (PreparedStatement ins = conn.prepareStatement("""
            INSERT INTO results (attempt_id, score, total_marks, evaluation_status, correct_count, incorrect_count, unanswered_count)
            VALUES (?, ?, ?, 'EVALUATED', ?, ?, ?)
        """, Statement.RETURN_GENERATED_KEYS)) {
            ins.setInt(1, attemptId);
            ins.setDouble(2, score);
            ins.setInt(3, totalMarks);
            ins.setInt(4, correct);
            ins.setInt(5, incorrect);
            ins.setInt(6, unanswered);
            ins.executeUpdate();
            try (ResultSet keys = ins.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    private Attempt loadAttemptDetail(Connection conn, int attemptId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("""
            SELECT a.*, e.title AS exam_title, e.duration_minutes, e.end_time, u.name AS student_name
            FROM attempts a
            JOIN exams e ON a.exam_id = e.exam_id
            JOIN users u ON a.student_id = u.user_id
            WHERE a.attempt_id = ?
        """)) {
            ps.setInt(1, attemptId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new ApiException(404, "Attempt not found.");
                Attempt a = new Attempt();
                a.setId(attemptId);
                a.setStudentId(rs.getInt("student_id"));
                a.setStudentName(rs.getString("student_name"));
                a.setExamId(rs.getInt("exam_id"));
                a.setExamTitle(rs.getString("exam_title"));
                a.setDurationMinutes(rs.getInt("duration_minutes"));
                a.setStartTime(rs.getString("start_time"));
                a.setSubmitTime(rs.getString("submit_time"));
                a.setStatus(rs.getString("status"));
                a.setDeadlineEpochMs(computeDeadlineMs(a.getStartTime(), a.getDurationMinutes(), rs.getString("end_time")));
                a.setTotalMarks(sumQuestionMarks(conn, a.getExamId()));

                Map<Integer, String> saved = new LinkedHashMap<>();
                try (PreparedStatement aps = conn.prepareStatement("SELECT question_id, selected_answer FROM student_answers WHERE attempt_id = ?")) {
                    aps.setInt(1, attemptId);
                    try (ResultSet ars = aps.executeQuery()) {
                        while (ars.next()) {
                            String val = ars.getString("selected_answer");
                            if (val != null && !val.isBlank()) {
                                saved.put(ars.getInt("question_id"), val);
                            }
                        }
                    }
                }
                a.setSavedAnswers(saved);
                return a;
            }
        }
    }

    private Result mapResult(ResultSet rs) throws SQLException {
        Result r = new Result();
        r.setId(rs.getInt("result_id"));
        r.setAttemptId(rs.getInt("attempt_id"));
        r.setExamId(rs.getInt("exam_id"));
        r.setExamTitle(rs.getString("exam_title"));
        r.setTeacherName(rs.getString("teacher_name") != null ? rs.getString("teacher_name") : "Unknown");
        r.setStudentId(rs.getInt("student_id"));
        r.setStudentName(rs.getString("student_name"));
        r.setStudentEmail(rs.getString("student_email"));
        double score = rs.getDouble("score");
        int total = rs.getInt("total_marks");
        r.setScore(score);
        r.setTotalMarks(total);
        r.setPercentage(percentOf(score, total));
        r.setCorrect(rs.getInt("correct_count"));
        r.setIncorrect(rs.getInt("incorrect_count"));
        r.setUnanswered(rs.getInt("unanswered_count"));
        r.setEvaluationStatus(rs.getString("evaluation_status"));
        String mode = rs.getString("submit_mode");
        r.setSubmissionStatus("AUTO".equalsIgnoreCase(mode) ? "AUTO_SUBMITTED" : "SUBMITTED");
        r.setStartTime(rs.getString("start_time"));
        r.setSubmitTime(rs.getString("submit_time"));
        return r;
    }

    private long computeDeadlineMs(String startIso, int durationMin, String endIso) {
        long startMs;
        try { startMs = Instant.parse(startIso).toEpochMilli(); } catch (Exception e) { startMs = Instant.now().toEpochMilli(); }
        long dl = startMs + durationMin * 60_000L;
        if (endIso != null && !endIso.isBlank()) {
            try { dl = Math.min(dl, Instant.parse(endIso).toEpochMilli()); } catch (Exception ignored) {}
        }
        return dl;
    }

    private Integer findResultIdByAttempt(Connection conn, int attemptId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT result_id FROM results WHERE attempt_id = ?")) {
            ps.setInt(1, attemptId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getInt(1) : null; }
        }
    }

    private int countAnswered(Connection conn, int attemptId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT COUNT(*) FROM student_answers WHERE attempt_id = ? AND selected_answer IS NOT NULL AND selected_answer != ''")) {
            ps.setInt(1, attemptId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getInt(1) : 0; }
        }
    }

    private int countQuestions(Connection conn, int examId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM questions WHERE exam_id = ?")) {
            ps.setInt(1, examId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getInt(1) : 0; }
        }
    }

    private int sumQuestionMarks(Connection conn, int examId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT COALESCE(SUM(marks), 0) FROM questions WHERE exam_id = ?")) {
            ps.setInt(1, examId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getInt(1) : 0; }
        }
    }

    private double percentOf(double score, int total) {
        if (total <= 0) return 0.0;
        return Math.round((score / total) * 1000.0) / 10.0;
    }
}
