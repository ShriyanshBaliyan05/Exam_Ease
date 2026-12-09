package ui;

import Model.Exam;
import Model.Question;
import Model.User;
import dao.ExamDAO;
import dao.QuestionDAO;
import util.DateTimeUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class AdminExamsPanel extends JPanel {
    private final User admin;
    private final ExamDAO examDAO = new ExamDAO();
    private final QuestionDAO questionDAO = new QuestionDAO();
    private final JTextField searchField = new JTextField(20);
    private final JComboBox<String> statusFilter = new JComboBox<>(new String[]{"ALL", "PUBLISHED", "DRAFT", "COMPLETED"});
    private final DefaultTableModel model;
    private final JTable table;
    private List<Exam> allExams = new ArrayList<>();
    private List<Exam> filtered = new ArrayList<>();

    public AdminExamsPanel(User admin) {
        this.admin = admin;
        setLayout(new BorderLayout(0, 14));
        setOpaque(false);

        JButton viewBtn = Theme.primaryButton("View Exam & Questions");
        viewBtn.addActionListener(e -> openExamDetail());

        add(Theme.pageHeader("Examinations Monitor",
                "Inspect every examination and its question bank across all teachers.",
                viewBtn), BorderLayout.NORTH);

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
                new String[]{"ID", "Title", "Teacher", "Duration", "Marks", "Questions", "Attempts", "Status"}, 0) {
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
            allExams = examDAO.getExams(admin);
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
            boolean matchQ = q.isEmpty() || e.getTitle().toLowerCase().contains(q) || e.getTeacherName().toLowerCase().contains(q);
            boolean matchS = "ALL".equals(s) || e.getStatus().equals(s);
            if (matchQ && matchS) {
                filtered.add(e);
                model.addRow(new Object[]{
                        "#" + e.getId(),
                        e.getTitle(),
                        e.getTeacherName(),
                        DateTimeUtil.formatDuration(e.getDurationMinutes()),
                        e.getTotalMarks(),
                        e.getQuestionCount(),
                        e.getAttemptCount(),
                        e.getStatus()
                });
            }
        }
    }

    private void openExamDetail() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= filtered.size()) {
            JOptionPane.showMessageDialog(this, "Select an examination to view its questions.", "No Selection", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Exam exam = filtered.get(row);
        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this), "Exam Details - " + exam.getTitle(), Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(820, 560);
        dlg.setLocationRelativeTo(this);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(Theme.CANVAS);
        root.setBorder(new EmptyBorder(16, 18, 16, 18));

        Theme.CardPanel info = new Theme.CardPanel(new GridLayout(2, 3, 12, 8));
        info.add(new JLabel("<html><b>Teacher:</b> " + exam.getTeacherName() + "</html>"));
        info.add(new JLabel("<html><b>Status:</b> " + exam.getStatus() + "</html>"));
        info.add(new JLabel("<html><b>Duration:</b> " + DateTimeUtil.formatDuration(exam.getDurationMinutes()) + "</html>"));
        info.add(new JLabel("<html><b>Total Marks:</b> " + exam.getTotalMarks() + " (Q sum: " + exam.getQuestionMarksTotal() + ")</html>"));
        info.add(new JLabel("<html><b>Answer Review:</b> " + (exam.isAllowAnswerReview() ? "Allowed" : "Hidden") + "</html>"));
        info.add(new JLabel("<html><b>Attempts:</b> " + exam.getAttemptCount() + "</html>"));

        DefaultTableModel qm = new DefaultTableModel(new String[]{"#", "Type", "Question", "Correct Answer", "Marks"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        try {
            List<Question> qs = questionDAO.getQuestions(exam.getId(), admin);
            for (Question q : qs) {
                qm.addRow(new Object[]{
                        q.getOrder(),
                        q.getType(),
                        q.getText() + (q.getDuplicateOfId() != null ? " [DUPLICATE of #" + q.getDuplicateOfId() + "]" : ""),
                        q.formatAnswerLabel(q.getCorrectAnswer()),
                        q.getMarks()
                });
            }
        } catch (Exception ex) {
            Theme.showError(dlg, ex);
        }

        JTable qTable = new JTable(qm);
        Theme.styleTable(qTable);
        qTable.getColumnModel().getColumn(0).setMaxWidth(45);
        qTable.getColumnModel().getColumn(1).setMaxWidth(95);
        qTable.getColumnModel().getColumn(4).setMaxWidth(65);

        JButton close = Theme.secondaryButton("Close");
        close.addActionListener(e -> dlg.dispose());
        JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        foot.setOpaque(false);
        foot.add(close);

        root.add(info, BorderLayout.NORTH);
        root.add(Theme.cleanScrollPane(qTable), BorderLayout.CENTER);
        root.add(foot, BorderLayout.SOUTH);

        dlg.setContentPane(root);
        dlg.setVisible(true);
    }
}
