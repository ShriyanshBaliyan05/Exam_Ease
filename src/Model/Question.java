package Model;

public class Question {
    private int id;
    private int examId;
    private String examTitle;
    private int order;
    private String type; // MCQ or TRUE_FALSE
    private String text;
    private String optionA;
    private String optionB;
    private String optionC;
    private String optionD;
    private String correctAnswer; // null for student payloads
    private int marks;
    private Integer duplicateOfId;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getExamId() { return examId; }
    public void setExamId(int examId) { this.examId = examId; }

    public String getExamTitle() { return examTitle; }
    public void setExamTitle(String examTitle) { this.examTitle = examTitle; }

    public int getOrder() { return order; }
    public void setOrder(int order) { this.order = order; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }

    public String getOptionA() { return optionA; }
    public void setOptionA(String optionA) { this.optionA = optionA; }

    public String getOptionB() { return optionB; }
    public void setOptionB(String optionB) { this.optionB = optionB; }

    public String getOptionC() { return optionC; }
    public void setOptionC(String optionC) { this.optionC = optionC; }

    public String getOptionD() { return optionD; }
    public void setOptionD(String optionD) { this.optionD = optionD; }

    public String getCorrectAnswer() { return correctAnswer; }
    public void setCorrectAnswer(String correctAnswer) { this.correctAnswer = correctAnswer; }

    public int getMarks() { return marks; }
    public void setMarks(int marks) { this.marks = marks; }

    public Integer getDuplicateOfId() { return duplicateOfId; }
    public void setDuplicateOfId(Integer duplicateOfId) { this.duplicateOfId = duplicateOfId; }

    public String formatAnswerLabel(String key) {
        if (key == null || key.isBlank()) return "Not answered";
        if ("TRUE_FALSE".equals(type)) {
            return "TRUE".equalsIgnoreCase(key) ? "True" : "False";
        }
        return switch (key.toUpperCase()) {
            case "A" -> "A. " + (optionA != null ? optionA : "");
            case "B" -> "B. " + (optionB != null ? optionB : "");
            case "C" -> "C. " + (optionC != null ? optionC : "");
            case "D" -> "D. " + (optionD != null ? optionD : "");
            default -> key;
        };
    }
}
