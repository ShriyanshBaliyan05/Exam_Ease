package Model;

public class Exam {
    private int id;
    private String title;
    private String description;
    private int teacherId;
    private String teacherName;
    private int durationMinutes;
    private int totalMarks;
    private String status;
    private String startTime;
    private String endTime;
    private String instructions;
    private boolean allowAnswerReview;
    private String createdAt;
    private int questionCount;
    private int questionMarksTotal;
    private int attemptCount;
    private String availability;

    // Student-specific fields
    private Integer myAttemptId;
    private String myAttemptStatus;
    private Integer myResultId;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public int getTeacherId() { return teacherId; }
    public void setTeacherId(int teacherId) { this.teacherId = teacherId; }

    public String getTeacherName() { return teacherName; }
    public void setTeacherName(String teacherName) { this.teacherName = teacherName; }

    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }

    public int getTotalMarks() { return totalMarks; }
    public void setTotalMarks(int totalMarks) { this.totalMarks = totalMarks; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public String getInstructions() { return instructions; }
    public void setInstructions(String instructions) { this.instructions = instructions; }

    public boolean isAllowAnswerReview() { return allowAnswerReview; }
    public void setAllowAnswerReview(boolean allowAnswerReview) { this.allowAnswerReview = allowAnswerReview; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public int getQuestionCount() { return questionCount; }
    public void setQuestionCount(int questionCount) { this.questionCount = questionCount; }

    public int getQuestionMarksTotal() { return questionMarksTotal; }
    public void setQuestionMarksTotal(int questionMarksTotal) { this.questionMarksTotal = questionMarksTotal; }

    public int getAttemptCount() { return attemptCount; }
    public void setAttemptCount(int attemptCount) { this.attemptCount = attemptCount; }

    public String getAvailability() { return availability; }
    public void setAvailability(String availability) { this.availability = availability; }

    public Integer getMyAttemptId() { return myAttemptId; }
    public void setMyAttemptId(Integer myAttemptId) { this.myAttemptId = myAttemptId; }

    public String getMyAttemptStatus() { return myAttemptStatus; }
    public void setMyAttemptStatus(String myAttemptStatus) { this.myAttemptStatus = myAttemptStatus; }

    public Integer getMyResultId() { return myResultId; }
    public void setMyResultId(Integer myResultId) { this.myResultId = myResultId; }

    public String getStudentStateKey() {
        if ("IN_PROGRESS".equals(myAttemptStatus)) return "IN_PROGRESS";
        if (myAttemptId != null) return "COMPLETED";
        if ("UPCOMING".equals(availability)) return "UPCOMING";
        if ("CLOSED".equals(availability)) return "CLOSED";
        return "AVAILABLE";
    }
}
