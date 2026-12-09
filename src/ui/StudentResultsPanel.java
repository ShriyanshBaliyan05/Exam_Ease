package ui;

import Model.Result;
import Model.User;
import dao.AttemptResultDAO;
import util.DateTimeUtil;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

public class StudentResultsPanel extends JPanel {
    private final User student;
    private final Consumer<Integer> onOpenScorecard;
    private final AttemptResultDAO dao = new AttemptResultDAO();
    private final DefaultTableModel model;
    private final JTable table;
    private final JPanel topContainer = new JPanel(new BorderLayout(0, 14));
    private List<Result> results = new ArrayList<>();

    public StudentResultsPanel(User student, Consumer<Integer> onOpenScorecard) {
        this.student = student;
        this.onOpenScorecard = onOpenScorecard;
        setLayout(new BorderLayout(0, 14));
        setOpaque(false);

        JButton openBtn = Theme.primaryButton("View Scorecard");
        openBtn.addActionListener(e -> openSelected());
        JButton refreshBtn = Theme.secondaryButton("Refresh");
        refreshBtn.addActionListener(e -> reload());

        add(Theme.pageHeader("My Results",
                "Your evaluated result history and performance chart across all examinations.",
                refreshBtn, openBtn), BorderLayout.NORTH);

        topContainer.setOpaque(false);

        model = new DefaultTableModel(
                new String[]{"Examination", "Score", "Percentage", "Correct / Total Q", "Submission", "Submitted At"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        Theme.styleTable(table);
        Theme.CardPanel tableCard = new Theme.CardPanel(new BorderLayout());
        tableCard.add(Theme.cleanScrollPane(table), BorderLayout.CENTER);

        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        center.add(topContainer, BorderLayout.NORTH);
        center.add(tableCard, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        reload();
    }

    public void reload() {
        try {
            results = dao.getResults(student, null);
            model.setRowCount(0);
            for (Result r : results) {
                int totalQ = r.getCorrect() + r.getIncorrect() + r.getUnanswered();
                model.addRow(new Object[]{
                        r.getExamTitle(),
                        DateTimeUtil.formatMarks(r.getScore()) + " / " + r.getTotalMarks(),
                        DateTimeUtil.formatPercent(r.getPercentage()),
                        r.getCorrect() + " / " + totalQ,
                        r.getSubmissionStatus(),
                        DateTimeUtil.formatDateTime(r.getSubmitTime())
                });
            }

            topContainer.removeAll();
            double avg = results.stream().mapToDouble(Result::getPercentage).average().orElse(0.0);
            double best = results.stream().mapToDouble(Result::getPercentage).max().orElse(0.0);

            JPanel kpis = new JPanel(new GridLayout(1, 3, 12, 0));
            kpis.setOpaque(false);
            kpis.add(Theme.statCard("Examinations Taken", String.valueOf(results.size()), null, Theme.PRIMARY));
            kpis.add(Theme.statCard("Average Percentage", results.isEmpty() ? "-" : DateTimeUtil.formatPercent(avg), null, Theme.SUCCESS));
            kpis.add(Theme.statCard("Best Result", results.isEmpty() ? "-" : DateTimeUtil.formatPercent(best), null, Theme.WARNING));

            List<Theme.ChartSlice> bars = new ArrayList<>();
            List<Result> chronological = new ArrayList<>(results);
            Collections.reverse(chronological);
            for (Result r : chronological) {
                bars.add(new Theme.ChartSlice(r.getExamTitle(), r.getPercentage(), Theme.PRIMARY));
            }
            Theme.CardPanel chartCard = new Theme.CardPanel(new BorderLayout(0, 6));
            JLabel ct = new JLabel("Performance by Examination (%)");
            ct.setFont(Theme.FONT_H3);
            chartCard.add(ct, BorderLayout.NORTH);
            chartCard.add(new Theme.BarChartPanel(bars, "%", 100), BorderLayout.CENTER);

            topContainer.add(kpis, BorderLayout.NORTH);
            topContainer.add(chartCard, BorderLayout.CENTER);
            topContainer.revalidate();
            topContainer.repaint();
        } catch (Exception ex) {
            Theme.showError(this, ex);
        }
    }

    private void openSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= results.size()) {
            JOptionPane.showMessageDialog(this, "Select a result row to open its scorecard.", "No Selection", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        onOpenScorecard.accept(results.get(row).getId());
    }
}
