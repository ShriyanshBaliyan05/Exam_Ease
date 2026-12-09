package ui;

import Model.Exam;
import Model.Question;
import Model.User;
import dao.ExamDAO;
import dao.QuestionDAO;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class TeacherQuestionsPanel extends JPanel {
    private final User teacher;
    private final int examId;
    private final Runnable onBack;
    private final ExamDAO examDAO = new ExamDAO();
    private final QuestionDAO questionDAO = new QuestionDAO();

    private Exam exam;
    private List<Question> questions = new ArrayList<>();
    private List<Question> bankQuestions = new ArrayList<>();

    private final JLabel metaLabel = new JLabel();
    private final JLabel alertLabel = new JLabel();
    private final JButton syncMarksBtn = Theme.secondaryButton("Sync Total Marks");
    private final JButton publishBtn = Theme.successButton("Publish Exam");
    private final JButton addBtn = Theme.primaryButton("+ Add Question");
    private final JButton editBtn = Theme.secondaryButton("Edit");
    private final JButton delBtn = Theme.dangerOutlineButton("Delete");
    private final JButton upBtn = Theme.secondaryButton("Move Up");
    private final JButton downBtn = Theme.secondaryButton("Move Down");
    private final JButton previewBtn = Theme.secondaryButton("Preview as Student");
    private final JButton importBtn = Theme.primaryButton("Import Selected to Exam");

    private final DefaultTableModel qModel;
    private final JTable qTable;
    private final DefaultTableModel bankModel;
    private final JTable bankTable;

    public TeacherQuestionsPanel(User teacher, int examId, Runnable onBack) {
        this.teacher = teacher;
        this.examId = examId;
        this.onBack = onBack;
        setLayout(new BorderLayout(0, 12));
        setOpaque(false);

        JButton backBtn = Theme.secondaryButton("← Back to Exams");
        backBtn.addActionListener(e -> onBack.run());
        addBtn.addActionListener(e -> openQuestionDialog(null));
        publishBtn.addActionListener(e -> doPublish());
        syncMarksBtn.addActionListener(e -> doSyncMarks());

        add(Theme.pageHeader("Question Editor",
                "Author MCQ and True/False questions, reorder, preview, or reuse from your question bank.",
                backBtn, syncMarksBtn, publishBtn, addBtn), BorderLayout.NORTH);

        // Status & Alert Strip
        JPanel infoStrip = new JPanel(new BorderLayout(0, 6));
        infoStrip.setOpaque(false);
        metaLabel.setFont(Theme.FONT_BODY_BOLD);
        metaLabel.setForeground(Theme.INK);
        alertLabel.setFont(Theme.FONT_SMALL_BOLD);
        alertLabel.setForeground(Theme.WARNING_INK);
        infoStrip.add(metaLabel, BorderLayout.NORTH);
        infoStrip.add(alertLabel, BorderLayout.SOUTH);

        // Tab 1: Exam Questions
        qModel = new DefaultTableModel(new String[]{"#", "Type", "Question", "Correct Answer", "Marks"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        qTable = new JTable(qModel);
        Theme.styleTable(qTable);
        qTable.getColumnModel().getColumn(0).setMaxWidth(45);
        qTable.getColumnModel().getColumn(1).setMaxWidth(95);
        qTable.getColumnModel().getColumn(4).setMaxWidth(65);

        JPanel qActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        qActions.setOpaque(false);
        editBtn.addActionListener(e -> { Question q = selectedQuestion(); if (q != null) openQuestionDialog(q); });
        delBtn.addActionListener(e -> doDeleteQuestion());
        upBtn.addActionListener(e -> doMove(-1));
        downBtn.addActionListener(e -> doMove(1));
        previewBtn.addActionListener(e -> doPreview());
        qActions.add(editBtn);
        qActions.add(delBtn);
        qActions.add(upBtn);
        qActions.add(downBtn);
        qActions.add(previewBtn);

        JPanel tab1 = new Theme.CardPanel(new BorderLayout(0, 10));
        tab1.add(qActions, BorderLayout.NORTH);
        tab1.add(Theme.cleanScrollPane(qTable), BorderLayout.CENTER);

        // Tab 2: Question Bank
        bankModel = new DefaultTableModel(new String[]{"Source Exam", "Type", "Question", "Correct Answer", "Marks"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        bankTable = new JTable(bankModel);
        Theme.styleTable(bankTable);
        bankTable.getColumnModel().getColumn(1).setMaxWidth(95);
        bankTable.getColumnModel().getColumn(4).setMaxWidth(65);

        JPanel bActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bActions.setOpaque(false);
        importBtn.addActionListener(e -> doImportFromBank());
        bActions.add(importBtn);
        bActions.add(new JLabel("Select any reusable question from your other examinations and click Import."));

        JPanel tab2 = new Theme.CardPanel(new BorderLayout(0, 10));
        tab2.add(bActions, BorderLayout.NORTH);
        tab2.add(Theme.cleanScrollPane(bankTable), BorderLayout.CENTER);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Exam Questions", tab1);
        tabs.addTab("Question Bank (Reuse)", tab2);

        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.setOpaque(false);
        center.add(infoStrip, BorderLayout.NORTH);
        center.add(tabs, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        reload();
    }

    public void reload() {
        try {
            exam = examDAO.getExamById(examId, teacher);
            questions = questionDAO.getQuestions(examId, teacher);
            bankQuestions = questionDAO.getQuestionBank(teacher, examId);

            boolean locked = exam.getAttemptCount() > 0;
            boolean mismatch = !questions.isEmpty() && exam.getQuestionMarksTotal() != exam.getTotalMarks();

            metaLabel.setText("Exam: " + exam.getTitle() + "  |  Status: " + exam.getStatus()
                    + "  |  Questions: " + questions.size()
                    + "  |  Marks Sum: " + exam.getQuestionMarksTotal() + " / " + exam.getTotalMarks());

            if (locked) {
                alertLabel.setText("LOCKED: Students have already attempted this examination; questions can no longer be edited.");
                alertLabel.setForeground(Theme.DANGER_INK);
            } else if (mismatch) {
                alertLabel.setText("MARKS MISMATCH: Exam total marks (" + exam.getTotalMarks()
                        + ") != Sum of question marks (" + exam.getQuestionMarksTotal() + "). Click 'Sync Total Marks' before publishing.");
                alertLabel.setForeground(Theme.WARNING_INK);
            } else if (questions.isEmpty()) {
                alertLabel.setText("No questions yet. Add at least one question or import from Question Bank.");
                alertLabel.setForeground(Theme.PRIMARY);
            } else {
                alertLabel.setText("Ready! Correct answers are visible only to examiners and hidden from students.");
                alertLabel.setForeground(Theme.SUCCESS_INK);
            }

            addBtn.setEnabled(!locked);
            editBtn.setEnabled(!locked);
            delBtn.setEnabled(!locked);
            upBtn.setEnabled(!locked);
            downBtn.setEnabled(!locked);
            importBtn.setEnabled(!locked);
            syncMarksBtn.setVisible(mismatch && !locked);
            publishBtn.setVisible("DRAFT".equals(exam.getStatus()));

            qModel.setRowCount(0);
            for (Question q : questions) {
                String txt = q.getText() + (q.getDuplicateOfId() != null ? " [DUPLICATE of #" + q.getDuplicateOfId() + "]" : "");
                qModel.addRow(new Object[]{
                        q.getOrder(),
                        "MCQ".equals(q.getType()) ? "MCQ" : "True/False",
                        txt,
                        q.formatAnswerLabel(q.getCorrectAnswer()),
                        q.getMarks()
                });
            }

            bankModel.setRowCount(0);
            for (Question bq : bankQuestions) {
                bankModel.addRow(new Object[]{
                        bq.getExamTitle(),
                        "MCQ".equals(bq.getType()) ? "MCQ" : "True/False",
                        bq.getText(),
                        bq.formatAnswerLabel(bq.getCorrectAnswer()),
                        bq.getMarks()
                });
            }
        } catch (Exception ex) {
            Theme.showError(this, ex);
        }
    }

    private Question selectedQuestion() {
        int row = qTable.getSelectedRow();
        if (row < 0 || row >= questions.size()) {
            JOptionPane.showMessageDialog(this, "Select a question first.", "No Selection", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        return questions.get(row);
    }

    private void doSyncMarks() {
        try {
            examDAO.syncTotalMarksToQuestions(teacher, examId);
            reload();
        } catch (Exception ex) {
            Theme.showError(this, ex);
        }
    }

    private void doPublish() {
        int ans = JOptionPane.showConfirmDialog(this, "Publish \"" + exam.getTitle() + "\" for students?", "Publish", JOptionPane.YES_NO_OPTION);
        if (ans != JOptionPane.YES_OPTION) return;
        try {
            examDAO.publishExam(teacher, examId);
            JOptionPane.showMessageDialog(this, "Examination published!", "Published", JOptionPane.INFORMATION_MESSAGE);
            reload();
        } catch (Exception ex) {
            Theme.showError(this, ex);
        }
    }

    private void doDeleteQuestion() {
        Question q = selectedQuestion();
        if (q == null) return;
        int ans = JOptionPane.showConfirmDialog(this, "Delete question #" + q.getOrder() + "?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (ans != JOptionPane.YES_OPTION) return;
        try {
            questionDAO.deleteQuestion(teacher, q.getId());
            reload();
        } catch (Exception ex) {
            Theme.showError(this, ex);
        }
    }

    private void doMove(int delta) {
        int row = qTable.getSelectedRow();
        if (row < 0 || row >= questions.size()) return;
        int target = row + delta;
        if (target < 0 || target >= questions.size()) return;
        try {
            questionDAO.moveQuestion(teacher, examId, row, delta);
            reload();
            qTable.setRowSelectionInterval(target, target);
        } catch (Exception ex) {
            Theme.showError(this, ex);
        }
    }

    private void doImportFromBank() {
        int row = bankTable.getSelectedRow();
        if (row < 0 || row >= bankQuestions.size()) {
            JOptionPane.showMessageDialog(this, "Select a question from the Question Bank table.", "No Selection", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        try {
            questionDAO.importQuestionFromBank(teacher, examId, bankQuestions.get(row).getId());
            JOptionPane.showMessageDialog(this, "Question copied into this examination!", "Imported", JOptionPane.INFORMATION_MESSAGE);
            reload();
        } catch (Exception ex) {
            Theme.showError(this, ex);
        }
    }

    private void doPreview() {
        Question q = selectedQuestion();
        if (q == null) return;
        StringBuilder sb = new StringBuilder();
        sb.append("Q").append(q.getOrder()).append(" (").append(q.getMarks()).append(" mark").append(q.getMarks() == 1 ? "" : "s").append(")\n\n");
        sb.append(q.getText()).append("\n\n");
        if ("MCQ".equals(q.getType())) {
            sb.append("  ( ) A. ").append(q.getOptionA()).append("\n");
            sb.append("  ( ) B. ").append(q.getOptionB()).append("\n");
            sb.append("  ( ) C. ").append(q.getOptionC()).append("\n");
            sb.append("  ( ) D. ").append(q.getOptionD()).append("\n");
        } else {
            sb.append("  ( ) True\n  ( ) False\n");
        }
        sb.append("\n[Student View: Correct answer is never sent to students]");
        JOptionPane.showMessageDialog(this, sb.toString(), "Student Preview", JOptionPane.PLAIN_MESSAGE);
    }

    private void openQuestionDialog(Question editing) {
        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this),
                editing == null ? "Add Question" : "Edit Question #" + editing.getOrder(),
                Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(540, 560);
        dlg.setLocationRelativeTo(this);

        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(Theme.SURFACE);
        p.setBorder(new EmptyBorder(16, 20, 16, 20));

        JComboBox<String> typeC = new JComboBox<>(new String[]{"MCQ", "TRUE_FALSE"});
        if (editing != null) typeC.setSelectedItem(editing.getType());
        typeC.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        typeC.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextArea textA = new JTextArea(editing != null ? editing.getText() : "", 3, 30);
        Theme.styleTextArea(textA);
        JScrollPane textSp = Theme.cleanScrollPane(textA);
        textSp.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
        textSp.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField optA = new JTextField(editing != null && editing.getOptionA() != null ? editing.getOptionA() : "");
        JTextField optB = new JTextField(editing != null && editing.getOptionB() != null ? editing.getOptionB() : "");
        JTextField optC = new JTextField(editing != null && editing.getOptionC() != null ? editing.getOptionC() : "");
        JTextField optD = new JTextField(editing != null && editing.getOptionD() != null ? editing.getOptionD() : "");
        for (JTextField f : new JTextField[]{optA, optB, optC, optD}) Theme.styleTextField(f);

        JPanel mcqGrid = new JPanel(new GridLayout(2, 2, 10, 8));
        mcqGrid.setOpaque(false);
        mcqGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 124));
        mcqGrid.setAlignmentX(Component.LEFT_ALIGNMENT);
        mcqGrid.add(wrap("Option A *", optA));
        mcqGrid.add(wrap("Option B *", optB));
        mcqGrid.add(wrap("Option C *", optC));
        mcqGrid.add(wrap("Option D *", optD));

        JComboBox<String> ansC = new JComboBox<>();
        JTextField marksF = new JTextField(String.valueOf(editing != null ? editing.getMarks() : 1));
        Theme.styleTextField(marksF);

        Runnable syncAnsOptions = () -> {
            String t = (String) typeC.getSelectedItem();
            boolean isMcq = "MCQ".equals(t);
            mcqGrid.setVisible(isMcq);
            ansC.removeAllItems();
            if (isMcq) {
                for (String s : new String[]{"A", "B", "C", "D"}) ansC.addItem(s);
            } else {
                ansC.addItem("TRUE");
                ansC.addItem("FALSE");
            }
            p.revalidate();
            p.repaint();
        };
        syncAnsOptions.run();
        if (editing != null && editing.getCorrectAnswer() != null) {
            ansC.setSelectedItem(editing.getCorrectAnswer());
        }
        typeC.addActionListener(e -> syncAnsOptions.run());

        JPanel bottomRow = new JPanel(new GridLayout(1, 2, 10, 0));
        bottomRow.setOpaque(false);
        bottomRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        bottomRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        bottomRow.add(wrap("Correct Answer *", ansC));
        bottomRow.add(wrap("Marks *", marksF));

        p.add(lbl("Question Type")); p.add(typeC); p.add(Box.createVerticalStrut(10));
        p.add(lbl("Question Text *")); p.add(textSp); p.add(Box.createVerticalStrut(10));
        p.add(mcqGrid); p.add(Box.createVerticalStrut(10));
        p.add(bottomRow); p.add(Box.createVerticalStrut(16));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        btns.setAlignmentX(Component.LEFT_ALIGNMENT);
        JButton cancel = Theme.secondaryButton("Cancel");
        cancel.addActionListener(e -> dlg.dispose());
        JButton save = Theme.primaryButton(editing == null ? "Add Question" : "Save Question");
        save.addActionListener(e -> {
            try {
                int m = Integer.parseInt(marksF.getText().trim());
                String type = (String) typeC.getSelectedItem();
                String corr = (String) ansC.getSelectedItem();
                if (editing == null) {
                    questionDAO.createQuestion(teacher, examId, type, textA.getText(),
                            optA.getText(), optB.getText(), optC.getText(), optD.getText(), corr, m);
                } else {
                    questionDAO.updateQuestion(teacher, editing.getId(), type, textA.getText(),
                            optA.getText(), optB.getText(), optC.getText(), optD.getText(), corr, m);
                }
                dlg.dispose();
                reload();
            } catch (NumberFormatException nfe) {
                JOptionPane.showMessageDialog(dlg, "Marks must be a whole number.", "Validation", JOptionPane.WARNING_MESSAGE);
            } catch (Exception ex) {
                Theme.showError(dlg, ex);
            }
        });
        btns.add(cancel);
        btns.add(save);
        p.add(btns);

        dlg.setContentPane(p);
        dlg.setVisible(true);
    }

    private JPanel wrap(String l, JComponent c) {
        JPanel box = new JPanel(new BorderLayout(0, 4));
        box.setOpaque(false);
        JLabel lab = new JLabel(l);
        lab.setFont(Theme.FONT_SMALL_BOLD);
        lab.setForeground(Theme.MUTED);
        box.add(lab, BorderLayout.NORTH);
        box.add(c, BorderLayout.CENTER);
        return box;
    }

    private JLabel lbl(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.FONT_SMALL_BOLD);
        l.setForeground(Theme.MUTED);
        l.setBorder(new EmptyBorder(0, 0, 4, 0));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }
}
