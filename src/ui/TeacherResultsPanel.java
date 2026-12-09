package ui;

import Model.Result;
import Model.User;
import dao.AttemptResultDAO;
import util.DateTimeUtil;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.*;
import java.util.List;

public class TeacherResultsPanel extends JPanel {
    private final User teacher;
    private final AttemptResultDAO dao = new AttemptResultDAO();
    private final JComboBox<String> examFilter = new JComboBox<>();
    private final JPanel overviewTab = new JPanel(new BorderLayout(0, 14));
    private final DefaultTableModel resModel;
    private final JTable resTable;
    private final DefaultTableModel rankModel;
    private final JTable rankTable;
    private List<Result> all = new ArrayList<>();
    private List<Result> filtered = new ArrayList<>();

    public TeacherResultsPanel(User teacher) {
        this.teacher = teacher;
        setLayout(new BorderLayout(0, 14));
        setOpaque(false);

        JButton scoreBtn = Theme.primaryButton("Open Scorecard");
        scoreBtn.addActionListener(e -> openScorecard());
        JButton refreshBtn = Theme.secondaryButton("Refresh");
        refreshBtn.addActionListener(e -> reload());

        add(Theme.pageHeader("Results & Analytics",
                "Analyse performance distributions, compare student rankings, and inspect scorecards.",
                refreshBtn, scoreBtn), BorderLayout.NORTH);

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filterBar.setOpaque(false);
        filterBar.add(new JLabel("Filter by Examination:"));
        filterBar.add(examFilter);

        overviewTab.setOpaque(false);

        resModel = new DefaultTableModel(
                new String[]{"Student", "Examination", "Score", "Percentage", "Submission", "Submitted At"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        resTable = new JTable(resModel);
        Theme.styleTable(resTable);
        Theme.CardPanel resCard = new Theme.CardPanel(new BorderLayout());
        resCard.add(Theme.cleanScrollPane(resTable), BorderLayout.CENTER);

        rankModel = new DefaultTableModel(new String[]{"Rank", "Student", "Average %", "Exams Taken"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        rankTable = new JTable(rankModel);
        Theme.styleTable(rankTable);
        rankTable.getColumnModel().getColumn(0).setMaxWidth(65);
        Theme.CardPanel rankCard = new Theme.CardPanel(new BorderLayout());
        rankCard.add(Theme.cleanScrollPane(rankTable), BorderLayout.CENTER);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Overview & Charts", overviewTab);
        tabs.addTab("Results Table", resCard);
        tabs.addTab("Student Ranking", rankCard);

        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.setOpaque(false);
        center.add(filterBar, BorderLayout.NORTH);
        center.add(tabs, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        examFilter.addActionListener(e -> applyFilter());
        reload();
    }

    public void reload() {
        try {
            all = dao.getResults(teacher, null);
            examFilter.removeAllItems();
            examFilter.addItem("All Examinations");
            Set<String> titles = new LinkedHashSet<>();
            for (Result r : all) titles.add(r.getExamTitle());
            for (String t : titles) examFilter.addItem(t);
            applyFilter();
        } catch (Exception ex) {
            Theme.showError(this, ex);
        }
    }

    private void applyFilter() {
        String sel = (String) examFilter.getSelectedItem();
        filtered = new ArrayList<>();
        resModel.setRowCount(0);
        for (Result r : all) {
            if (sel == null || "All Examinations".equals(sel) || r.getExamTitle().equals(sel)) {
                filtered.add(r);
                resModel.addRow(new Object[]{
                        r.getStudentName() + " (" + r.getStudentEmail() + ")",
                        r.getExamTitle(),
                        DateTimeUtil.formatMarks(r.getScore()) + " / " + r.getTotalMarks(),
                        DateTimeUtil.formatPercent(r.getPercentage()),
                        r.getSubmissionStatus(),
                        DateTimeUtil.formatDateTime(r.getSubmitTime())
                });
            }
        }
        rebuildOverviewAndRanking();
    }

    private void rebuildOverviewAndRanking() {
        overviewTab.removeAll();
        double avg = filtered.stream().mapToDouble(Result::getPercentage).average().orElse(0.0);
        double max = filtered.stream().mapToDouble(Result::getPercentage).max().orElse(0.0);
        double min = filtered.stream().mapToDouble(Result::getPercentage).min().orElse(0.0);

        JPanel kpis = new JPanel(new GridLayout(1, 4, 12, 0));
        kpis.setOpaque(false);
        kpis.add(Theme.statCard("Submissions", String.valueOf(filtered.size()), null, Theme.PRIMARY));
        kpis.add(Theme.statCard("Average %", filtered.isEmpty() ? "-" : DateTimeUtil.formatPercent(avg), null, Theme.SECONDARY));
        kpis.add(Theme.statCard("Highest %", filtered.isEmpty() ? "-" : DateTimeUtil.formatPercent(max), null, Theme.SUCCESS));
        kpis.add(Theme.statCard("Lowest %", filtered.isEmpty() ? "-" : DateTimeUtil.formatPercent(min), null, Theme.WARNING));

        int[] bands = new int[5];
        for (Result r : filtered) {
            int idx = Math.min(4, Math.max(0, (int) (r.getPercentage() / 20.0)));
            bands[idx]++;
        }
        Theme.CardPanel distCard = new Theme.CardPanel(new BorderLayout(0, 8));
        JLabel dl = new JLabel("Score Distribution");
        dl.setFont(Theme.FONT_H3);
        distCard.add(dl, BorderLayout.NORTH);
        distCard.add(new Theme.BarChartPanel(List.of(
                new Theme.ChartSlice("0-19%", bands[0], Theme.DANGER),
                new Theme.ChartSlice("20-39%", bands[1], Theme.WARNING),
                new Theme.ChartSlice("40-59%", bands[2], Theme.SECONDARY),
                new Theme.ChartSlice("60-79%", bands[3], Theme.PRIMARY),
                new Theme.ChartSlice("80-100%", bands[4], Theme.SUCCESS)
        ), "", 0), BorderLayout.CENTER);

        // Ranking aggregation
        Map<String, List<Double>> byStudent = new LinkedHashMap<>();
        for (Result r : filtered) {
            byStudent.computeIfAbsent(r.getStudentName(), k -> new ArrayList<>()).add(r.getPercentage());
        }
        List<Map.Entry<String, Double>> ranked = new ArrayList<>();
        for (Map.Entry<String, List<Double>> en : byStudent.entrySet()) {
            double mean = en.getValue().stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
            ranked.add(Map.entry(en.getKey(), Math.round(mean * 10.0) / 10.0));
        }
        ranked.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));

        rankModel.setRowCount(0);
        List<Theme.ChartSlice> studentBars = new ArrayList<>();
        int rank = 1;
        for (Map.Entry<String, Double> en : ranked) {
            int cnt = byStudent.get(en.getKey()).size();
            rankModel.addRow(new Object[]{"#" + rank++, en.getKey(), DateTimeUtil.formatPercent(en.getValue()), cnt});
            if (studentBars.size() < 8) {
                studentBars.add(new Theme.ChartSlice(en.getKey(), en.getValue(), Theme.PRIMARY));
            }
        }

        Theme.CardPanel stuCard = new Theme.CardPanel(new BorderLayout(0, 8));
        JLabel sl = new JLabel("Student Comparison (%)");
        sl.setFont(Theme.FONT_H3);
        stuCard.add(sl, BorderLayout.NORTH);
        stuCard.add(new Theme.BarChartPanel(studentBars, "%", 100), BorderLayout.CENTER);

        JPanel charts = new JPanel(new GridLayout(1, 2, 14, 0));
        charts.setOpaque(false);
        charts.add(distCard);
        charts.add(stuCard);

        overviewTab.add(kpis, BorderLayout.NORTH);
        overviewTab.add(charts, BorderLayout.CENTER);
        overviewTab.revalidate();
        overviewTab.repaint();
    }

    private void openScorecard() {
        int row = resTable.getSelectedRow();
        if (row < 0 || row >= filtered.size()) {
            JOptionPane.showMessageDialog(this, "Switch to the 'Results Table' tab and select a row first.", "Select a Result", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        new ScorecardDialog(SwingUtilities.getWindowAncestor(this), teacher, filtered.get(row).getId()).setVisible(true);
    }
}
