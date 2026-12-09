package Model;

import java.util.LinkedHashMap;
import java.util.Map;

public class Attempt {
    private int id;
    private int studentId;
    private String studentName;
    private int examId;
    private String examTitle;
    private int durationMinutes;
    private String startTime;
    private String submitTime;
    private String status;
    private String submitMode;
    private int answeredCount;
    private int questionCount;
    private Double score;
    private int totalMarks;
    private Double percentage;
    private Integer resultId;
    private long deadlineEpochMs;
    private Map<Integer, String> savedAnswers = new LinkedHashMap<>();

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getStudentId() { return studentId; }
    public void setStudentId(int studentId) { this.studentId = studentId; }

    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }

    public int getExamId() { return examId; }
    public void setExamId(int examId) { this.examId = examId; }

    public String getExamTitle() { return examTitle; }
    public void setExamTitle(String examTitle) { this.examTitle = examTitle; }

    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getSubmitTime() { return submitTime; }
    public void setSubmitTime(String submitTime) { this.submitTime = submitTime; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getSubmitMode() { return submitMode; }
    public void setSubmitMode(String submitMode) { this.submitMode = submitMode; }

    public int getAnsweredCount() { return answeredCount; }
    public void setAnsweredCount(int answeredCount) { this.answeredCount = answeredCount; }

    public int getQuestionCount() { return questionCount; }
    public void setQuestionCount(int questionCount) { this.questionCount = questionCount; }

    public Double getScore() { return score; }
    public void setScore(Double score) { this.score = score; }

    public int getTotalMarks() { return totalMarks; }
    public void setTotalMarks(int totalMarks) { this.totalMarks = totalMarks; }

    public Double getPercentage() { return percentage; }
    public void setPercentage(Double percentage) { this.percentage = percentage; }

    public Integer getResultId() { return resultId; }
    public void setResultId(Integer resultId) { this.resultId = resultId; }

    public long getDeadlineEpochMs() { return deadlineEpochMs; }
    public void setDeadlineEpochMs(long deadlineEpochMs) { this.deadlineEpochMs = deadlineEpochMs; }

    public Map<Integer, String> getSavedAnswers() { return savedAnswers; }
    public void setSavedAnswers(Map<Integer, String> savedAnswers) { this.savedAnswers = savedAnswers; }
}
