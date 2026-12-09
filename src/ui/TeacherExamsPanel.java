package ui;

import Model.Exam;
import Model.User;
import dao.ExamDAO;
import util.DateTimeUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class TeacherExamsPanel extends JPanel {
    private final User teacher;
    private final Consumer<Exam> onOpenQuestions;
    private final ExamDAO examDAO = new ExamDAO();
    private final JTextField searchField = new JTextField(18);
    private final JComboBox<String> statusFilter = new JComboBox<>(new String[]{"ALL", "DRAFT", "PUBLISHED", "COMPLETED"});
    private final DefaultTableModel model;
    private final JTable table;
    private List<Exam> allExams = new ArrayList<>();
    private List<Exam> filtered = new ArrayList<>();

    public TeacherExamsPanel(User teacher, Consumer<Exam> onOpenQuestions) {
        this.teacher = teacher;
        this.onOpenQuestions = onOpenQuestions;
        setLayout(new BorderLayout(0, 14));
        setOpaque(false);

        JButton createBtn = Theme.primaryButton("+ Create Exam");
        createBtn.addActionListener(e -> openExamDialog(null));
        JButton questionsBtn = Theme.secondaryButton("Question Editor");
        questionsBtn.addActionListener(e -> {
            Exam ex = selectedExam();
            if (ex != null) onOpenQuestions.accept(ex);
        });
        JButton editBtn = Theme.secondaryButton("Edit Exam");
        editBtn.addActionListener(e -> {
            Exam ex = selectedExam();
            if (ex != null) openExamDialog(ex);
        });
        JButton publishBtn = Theme.successButton("Publish");
        publishBtn.addActionListener(e -> publishSelected());
        JButton deleteBtn = Theme.dangerOutlineButton("Delete Draft");
        deleteBtn.addActionListener(e -> deleteSelected());

        add(Theme.pageHeader("My Examinations",
                "Create drafts, edit details, author questions, and publish examinations for students.",
                createBtn, questionsBtn, editBtn, publishBtn, deleteBtn), BorderLayout.NORTH);

        Theme.CardPanel card = new Theme.CardPanel(new BorderLayout(0, 12));
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filters.setOpaque(false);
        Theme.styleTextField(searchField);
        filters.add(new JLabel("Search:"));
        filters.add(searchField);
        filters.add(new JLabel("Status:"));
        filters.add(statusFilter);
        JButton refresh = Theme.secondaryButton("Refresh");
        refresh.addActionListener(e -> reload());
        filters.add(refresh);

        model = new DefaultTableModel(
                new String[]{"ID", "Title", "Status", "Duration", "Marks (Q Sum)", "Questions", "Attempts", "Review"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        Theme.styleTable(table);
        table.getColumnModel().getColumn(0).setMaxWidth(50);

        card.add(filters, BorderLayout.NORTH);
        card.add(Theme.cleanScrollPane(table), BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void removeUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });
        statusFilter.addActionListener(e -> applyFilter());

        reload();
    }

    public void reload() {
        try {
            allExams = examDAO.getExams(teacher);
            applyFilter();
        } catch (Exception ex) {
            Theme.showError(this, ex);
        }
    }

    private void applyFilter() {
        String q = searchField.getText().trim().toLowerCase();
        String s = (String) statusFilter.getSelectedItem();
        filtered = new ArrayList<>();
        model.setRowCount(0);
        for (Exam e : allExams) {
            boolean mq = q.isEmpty() || e.getTitle().toLowerCase().contains(q);
            boolean ms = "ALL".equals(s) || e.getStatus().equals(s);
            if (mq && ms) {
                filtered.add(e);
                model.addRow(new Object[]{
                        "#" + e.getId(),
                        e.getTitle(),
                        e.getStatus(),
                        DateTimeUtil.formatDuration(e.getDurationMinutes()),
                        e.getTotalMarks() + " (sum: " + e.getQuestionMarksTotal() + ")",
                        e.getQuestionCount(),
                        e.getAttemptCount(),
                        e.isAllowAnswerReview() ? "Allowed" : "Hidden"
                });
            }
        }
    }

    private Exam selectedExam() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= filtered.size()) {
            JOptionPane.showMessageDialog(this, "Please select an examination from the table first.", "No Selection", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        return filtered.get(row);
    }

    private void publishSelected() {
        Exam ex = selectedExam();
        if (ex == null) return;
        if (!"DRAFT".equals(ex.getStatus())) {
            JOptionPane.showMessageDialog(this, "This examination is already " + ex.getStatus() + ".", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int ans = JOptionPane.showConfirmDialog(this,
                "Publish \"" + ex.getTitle() + "\"?\nStudents will immediately be able to start attempting it.",
                "Publish Examination", JOptionPane.YES_NO_OPTION);
        if (ans != JOptionPane.YES_OPTION) return;
        try {
            examDAO.publishExam(teacher, ex.getId());
            JOptionPane.showMessageDialog(this, "Examination published successfully!", "Published", JOptionPane.INFORMATION_MESSAGE);
            reload();
        } catch (Exception err) {
            Theme.showError(this, err);
        }
    }

    private void deleteSelected() {
        Exam ex = selectedExam();
        if (ex == null) return;
        int ans = JOptionPane.showConfirmDialog(this,
                "Delete draft \"" + ex.getTitle() + "\" and all its questions permanently?",
                "Delete Draft", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ans != JOptionPane.YES_OPTION) return;
        try {
            examDAO.deleteExam(teacher, ex.getId());
            reload();
        } catch (Exception err) {
            Theme.showError(this, err);
        }
    }

    private void openExamDialog(Exam editing) {
        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this),
                editing == null ? "Create New Examination" : "Edit Examination #" + editing.getId(),
                Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(540, 560);
        dlg.setLocationRelativeTo(this);

        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(Theme.SURFACE);
        p.setBorder(new EmptyBorder(18, 22, 18, 22));

        JTextField titleF = new JTextField(editing != null ? editing.getTitle() : "");
        JTextArea descA = new JTextArea(editing != null ? editing.getDescription() : "", 3, 30);
        JTextField durF = new JTextField(String.valueOf(editing != null ? editing.getDurationMinutes() : 20));
        JTextField marksF = new JTextField(String.valueOf(editing != null ? editing.getTotalMarks() : 10));
        JComboBox<String> statusC = new JComboBox<>(new String[]{"DRAFT", "PUBLISHED", "COMPLETED"});
        if (editing != null) statusC.setSelectedItem(editing.getStatus());
        JTextArea instrA = new JTextArea(editing != null ? editing.getInstructions()
                : "Read every question carefully. No negative marking. Submit before time expires.", 3, 30);
        JCheckBox reviewCb = new JCheckBox("Allow students to review correct answers after submission",
                editing == null || editing.isAllowAnswerReview());
        reviewCb.setOpaque(false);

        Theme.styleTextField(titleF);
        Theme.styleTextField(durF);
        Theme.styleTextField(marksF);
        Theme.styleTextArea(descA);
        Theme.styleTextArea(instrA);

        titleF.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        titleF.setAlignmentX(Component.LEFT_ALIGNMENT);
        JScrollPane descSp = Theme.cleanScrollPane(descA);
        descSp.setMaximumSize(new Dimension(Integer.MAX_VALUE, 74));
        descSp.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel row3 = new JPanel(new GridLayout(1, 3, 10, 0));
        row3.setOpaque(false);
        row3.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        row3.setAlignmentX(Component.LEFT_ALIGNMENT);
        row3.add(wrapField("Duration (min) *", durF));
        row3.add(wrapField("Total Marks *", marksF));
        row3.add(wrapField("Status *", statusC));

        JScrollPane instrSp = Theme.cleanScrollPane(instrA);
        instrSp.setMaximumSize(new Dimension(Integer.MAX_VALUE, 76));
        instrSp.setAlignmentX(Component.LEFT_ALIGNMENT);
        reviewCb.setAlignmentX(Component.LEFT_ALIGNMENT);

        p.add(lbl("Examination Title *")); p.add(titleF); p.add(Box.createVerticalStrut(10));
        p.add(lbl("Description")); p.add(descSp); p.add(Box.createVerticalStrut(10));
        p.add(row3); p.add(Box.createVerticalStrut(10));
        p.add(lbl("Instructions for Students *")); p.add(instrSp); p.add(Box.createVerticalStrut(10));
        p.add(reviewCb); p.add(Box.createVerticalStrut(16));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        btns.setAlignmentX(Component.LEFT_ALIGNMENT);
        JButton cancel = Theme.secondaryButton("Cancel");
        cancel.addActionListener(e -> dlg.dispose());
        JButton save = Theme.primaryButton(editing == null ? "Create & Add Questions" : "Save Examination");
        save.addActionListener(e -> {
            try {
                int dur = Integer.parseInt(durF.getText().trim());
                int mks = Integer.parseInt(marksF.getText().trim());
                if (editing == null) {
                    Exam created = examDAO.createExam(teacher, titleF.getText(), descA.getText(), dur, mks,
                            (String) statusC.getSelectedItem(), instrA.getText(), reviewCb.isSelected());
                    dlg.dispose();
                    reload();
                    onOpenQuestions.accept(created);
                } else {
                    examDAO.updateExam(teacher, editing.getId(), titleF.getText(), descA.getText(), dur, mks,
                            (String) statusC.getSelectedItem(), instrA.getText(), reviewCb.isSelected());
                    dlg.dispose();
                    reload();
                }
            } catch (NumberFormatException nfe) {
                JOptionPane.showMessageDialog(dlg, "Duration and Total Marks must be whole numbers.", "Validation", JOptionPane.WARNING_MESSAGE);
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

    private JPanel wrapField(String label, JComponent field) {
        JPanel box = new JPanel(new BorderLayout(0, 4));
        box.setOpaque(false);
        JLabel l = new JLabel(label);
        l.setFont(Theme.FONT_SMALL_BOLD);
        l.setForeground(Theme.MUTED);
        box.add(l, BorderLayout.NORTH);
        box.add(field, BorderLayout.CENTER);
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
