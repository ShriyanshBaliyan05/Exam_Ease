package Model;

import java.util.List;

public class Result {
    public static class BreakdownRow {
        private int questionId;
        private int order;
        private String text;
        private String type;
        private String selectedLabel;
        private String correctLabel;
        private String selectedKey;
        private String correctKey;
        private int marks;
        private int marksAwarded;

        public int getQuestionId() { return questionId; }
        public void setQuestionId(int questionId) { this.questionId = questionId; }
        public int getOrder() { return order; }
        public void setOrder(int order) { this.order = order; }
        public String getText() { return text; }
        public void setText(String text) { this.text = text; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getSelectedLabel() { return selectedLabel; }
        public void setSelectedLabel(String selectedLabel) { this.selectedLabel = selectedLabel; }
        public String getCorrectLabel() { return correctLabel; }
        public void setCorrectLabel(String correctLabel) { this.correctLabel = correctLabel; }
        public String getSelectedKey() { return selectedKey; }
        public void setSelectedKey(String selectedKey) { this.selectedKey = selectedKey; }
        public String getCorrectKey() { return correctKey; }
        public void setCorrectKey(String correctKey) { this.correctKey = correctKey; }
        public int getMarks() { return marks; }
        public void setMarks(int marks) { this.marks = marks; }
        public int getMarksAwarded() { return marksAwarded; }
        public void setMarksAwarded(int marksAwarded) { this.marksAwarded = marksAwarded; }
    }

    private int id;
    private int attemptId;
    private int examId;
    private String examTitle;
    private String teacherName;
    private int studentId;
    private String studentName;
    private String studentEmail;
    private double score;
    private int totalMarks;
    private double percentage;
    private int correct;
    private int incorrect;
    private int unanswered;
    private String evaluationStatus;
    private String submissionStatus;
    private String startTime;
    private String submitTime;
    private boolean answerReviewAllowed;
    private List<BreakdownRow> breakdown;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getAttemptId() { return attemptId; }
    public void setAttemptId(int attemptId) { this.attemptId = attemptId; }
    public int getExamId() { return examId; }
    public void setExamId(int examId) { this.examId = examId; }
    public String getExamTitle() { return examTitle; }
    public void setExamTitle(String examTitle) { this.examTitle = examTitle; }
    public String getTeacherName() { return teacherName; }
    public void setTeacherName(String teacherName) { this.teacherName = teacherName; }
    public int getStudentId() { return studentId; }
    public void setStudentId(int studentId) { this.studentId = studentId; }
    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }
    public String getStudentEmail() { return studentEmail; }
    public void setStudentEmail(String studentEmail) { this.studentEmail = studentEmail; }
    public double getScore() { return score; }
    public void setScore(double score) { this.score = score; }
    public int getTotalMarks() { return totalMarks; }
    public void setTotalMarks(int totalMarks) { this.totalMarks = totalMarks; }
    public double getPercentage() { return percentage; }
    public void setPercentage(double percentage) { this.percentage = percentage; }
    public int getCorrect() { return correct; }
    public void setCorrect(int correct) { this.correct = correct; }
    public int getIncorrect() { return incorrect; }
    public void setIncorrect(int incorrect) { this.incorrect = incorrect; }
    public int getUnanswered() { return unanswered; }
    public void setUnanswered(int unanswered) { this.unanswered = unanswered; }
    public String getEvaluationStatus() { return evaluationStatus; }
    public void setEvaluationStatus(String evaluationStatus) { this.evaluationStatus = evaluationStatus; }
    public String getSubmissionStatus() { return submissionStatus; }
    public void setSubmissionStatus(String submissionStatus) { this.submissionStatus = submissionStatus; }
    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }
    public String getSubmitTime() { return submitTime; }
    public void setSubmitTime(String submitTime) { this.submitTime = submitTime; }
    public boolean isAnswerReviewAllowed() { return answerReviewAllowed; }
    public void setAnswerReviewAllowed(boolean answerReviewAllowed) { this.answerReviewAllowed = answerReviewAllowed; }
    public List<BreakdownRow> getBreakdown() { return breakdown; }
    public void setBreakdown(List<BreakdownRow> breakdown) { this.breakdown = breakdown; }
}
