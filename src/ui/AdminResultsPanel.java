package ui;

import Model.Result;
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

public class AdminResultsPanel extends JPanel {
    private final User admin;
    private final AttemptResultDAO dao = new AttemptResultDAO();
    private final JTextField searchField = new JTextField(18);
    private final JComboBox<String> examFilter = new JComboBox<>();
    private final DefaultTableModel model;
    private final JTable table;
    private final JPanel kpiContainer = new JPanel(new GridLayout(1, 4, 12, 0));
    private List<Result> allResults = new ArrayList<>();
    private List<Result> filtered = new ArrayList<>();

    public AdminResultsPanel(User admin) {
        this.admin = admin;
        setLayout(new BorderLayout(0, 14));
        setOpaque(false);

        JButton viewBtn = Theme.primaryButton("Open Scorecard");
        viewBtn.addActionListener(e -> openScorecard());

        add(Theme.pageHeader("Result Monitoring",
                "Review evaluated examination submissions across all teachers and students.",
                viewBtn), BorderLayout.NORTH);

        kpiContainer.setOpaque(false);

        Theme.CardPanel card = new Theme.CardPanel(new BorderLayout(0, 12));
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filters.setOpaque(false);
        Theme.styleTextField(searchField);
        filters.add(new JLabel("Search student:"));
        filters.add(searchField);
        filters.add(new JLabel("Examination:"));
        filters.add(examFilter);
        JButton refresh = Theme.secondaryButton("Refresh");
        refresh.addActionListener(e -> reload());
        filters.add(refresh);

        model = new DefaultTableModel(
                new String[]{"Student", "Examination", "Score", "Percentage", "Submission", "Submitted At"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        Theme.styleTable(table);

        card.add(filters, BorderLayout.NORTH);
        card.add(Theme.cleanScrollPane(table), BorderLayout.CENTER);

        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        center.add(kpiContainer, BorderLayout.NORTH);
        center.add(card, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void removeUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });
        examFilter.addActionListener(e -> applyFilter());

        reload();
    }

    public void reload() {
        try {
            allResults = dao.getResults(admin, null);
            examFilter.removeAllItems();
            examFilter.addItem("All Examinations");
            Set<String> titles = new LinkedHashSet<>();
            for (Result r : allResults) titles.add(r.getExamTitle());
            for (String t : titles) examFilter.addItem(t);
            applyFilter();
        } catch (Exception ex) {
            Theme.showError(this, ex);
        }
    }

    private void applyFilter() {
        String q = searchField.getText().trim().toLowerCase();
        String ex = (String) examFilter.getSelectedItem();
        filtered = new ArrayList<>();
        model.setRowCount(0);
        for (Result r : allResults) {
            boolean mq = q.isEmpty() || r.getStudentName().toLowerCase().contains(q) || r.getStudentEmail().toLowerCase().contains(q);
            boolean me = ex == null || "All Examinations".equals(ex) || r.getExamTitle().equals(ex);
            if (mq && me) {
                filtered.add(r);
                model.addRow(new Object[]{
                        r.getStudentName() + " (" + r.getStudentEmail() + ")",
                        r.getExamTitle(),
                        DateTimeUtil.formatMarks(r.getScore()) + " / " + r.getTotalMarks(),
                        DateTimeUtil.formatPercent(r.getPercentage()),
                        r.getSubmissionStatus(),
                        DateTimeUtil.formatDateTime(r.getSubmitTime())
                });
            }
        }
        refreshKpis();
    }

    private void refreshKpis() {
        kpiContainer.removeAll();
        double avg = filtered.stream().mapToDouble(Result::getPercentage).average().orElse(0.0);
        double max = filtered.stream().mapToDouble(Result::getPercentage).max().orElse(0.0);
        double min = filtered.stream().mapToDouble(Result::getPercentage).min().orElse(0.0);
        kpiContainer.add(Theme.statCard("Evaluated Results", String.valueOf(filtered.size()), null, Theme.PRIMARY));
        kpiContainer.add(Theme.statCard("Average %", filtered.isEmpty() ? "-" : DateTimeUtil.formatPercent(avg), null, Theme.SECONDARY));
        kpiContainer.add(Theme.statCard("Highest %", filtered.isEmpty() ? "-" : DateTimeUtil.formatPercent(max), null, Theme.SUCCESS));
        kpiContainer.add(Theme.statCard("Lowest %", filtered.isEmpty() ? "-" : DateTimeUtil.formatPercent(min), null, Theme.WARNING));
        kpiContainer.revalidate();
        kpiContainer.repaint();
    }

    private void openScorecard() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= filtered.size()) {
            JOptionPane.showMessageDialog(this, "Select a result row to view its scorecard.", "No Selection", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        new ScorecardDialog(SwingUtilities.getWindowAncestor(this), admin, filtered.get(row).getId()).setVisible(true);
    }
}
