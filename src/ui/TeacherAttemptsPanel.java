package ui;

import Model.Attempt;
import Model.User;
import dao.AttemptResultDAO;
import util.DateTimeUtil;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.*;
import java.util.List;

public class TeacherAttemptsPanel extends JPanel {
    private final User teacher;
    private final AttemptResultDAO dao = new AttemptResultDAO();
    private final JTextField searchField = new JTextField(18);
    private final JComboBox<String> statusFilter = new JComboBox<>(new String[]{"ALL", "IN_PROGRESS", "EVALUATED", "SUBMITTED"});
    private final DefaultTableModel model;
    private final JTable table;
    private List<Attempt> all = new ArrayList<>();
    private List<Attempt> filtered = new ArrayList<>();

    public TeacherAttemptsPanel(User teacher) {
        this.teacher = teacher;
        setLayout(new BorderLayout(0, 14));
        setOpaque(false);

        JButton viewBtn = Theme.primaryButton("View Scorecard");
        viewBtn.addActionListener(e -> openScorecard());

        add(Theme.pageHeader("Student Attempts",
                "Monitor students who have started or submitted your examinations.",
                viewBtn), BorderLayout.NORTH);

        Theme.CardPanel card = new Theme.CardPanel(new BorderLayout(0, 12));
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filters.setOpaque(false);
        Theme.styleTextField(searchField);
        filters.add(new JLabel("Search student/exam:"));
        filters.add(searchField);
        filters.add(new JLabel("Status:"));
        filters.add(statusFilter);
        JButton refresh = Theme.secondaryButton("Refresh");
        refresh.addActionListener(e -> reload());
        filters.add(refresh);

        model = new DefaultTableModel(
                new String[]{"Student", "Examination", "Started", "Submitted", "Status", "Progress / Score"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        Theme.styleTable(table);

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
            all = dao.getAttempts(teacher, null);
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
        for (Attempt a : all) {
            boolean mq = q.isEmpty() || a.getStudentName().toLowerCase().contains(q) || a.getExamTitle().toLowerCase().contains(q);
            boolean ms = "ALL".equals(s) || a.getStatus().equals(s);
            if (mq && ms) {
                filtered.add(a);
                String prog = a.getScore() == null
                        ? a.getAnsweredCount() + " / " + a.getQuestionCount() + " answered"
                        : DateTimeUtil.formatMarks(a.getScore()) + " / " + a.getTotalMarks() + " (" + DateTimeUtil.formatPercent(a.getPercentage()) + ")";
                model.addRow(new Object[]{
                        a.getStudentName(),
                        a.getExamTitle(),
                        DateTimeUtil.formatDateTime(a.getStartTime()),
                        a.getSubmitTime() != null ? DateTimeUtil.formatDateTime(a.getSubmitTime()) : "In progress",
                        a.getStatus(),
                        prog
                });
            }
        }
    }

    private void openScorecard() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= filtered.size()) {
            JOptionPane.showMessageDialog(this, "Select an evaluated attempt row.", "No Selection", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Attempt a = filtered.get(row);
        if (a.getResultId() == null) {
            JOptionPane.showMessageDialog(this, "This attempt is still in progress and has no scorecard yet.", "In Progress", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        new ScorecardDialog(SwingUtilities.getWindowAncestor(this), teacher, a.getResultId()).setVisible(true);
    }
}
