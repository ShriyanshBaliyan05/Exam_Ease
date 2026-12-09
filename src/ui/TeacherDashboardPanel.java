package ui;

import Model.Attempt;
import Model.Exam;
import Model.Result;
import Model.User;
import dao.AttemptResultDAO;
import dao.ExamDAO;
import util.DateTimeUtil;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.*;
import java.util.List;

public class TeacherDashboardPanel extends JPanel {

    public TeacherDashboardPanel(User teacher, Runnable goExams, Runnable goAttempts, Runnable goResults) {
        setLayout(new BorderLayout(0, 16));
        setOpaque(false);

        JButton manageBtn = Theme.primaryButton("Manage Examinations");
        manageBtn.addActionListener(e -> goExams.run());
        JButton attemptsBtn = Theme.secondaryButton("Student Attempts");
        attemptsBtn.addActionListener(e -> goAttempts.run());
        JButton resultsBtn = Theme.secondaryButton("Results & Analytics");
        resultsBtn.addActionListener(e -> goResults.run());

        add(Theme.pageHeader("Teacher Dashboard",
                "Welcome back, " + teacher.getName() + ". Track your examinations and student performance.",
                manageBtn, attemptsBtn, resultsBtn), BorderLayout.NORTH);

        try {
            List<Exam> exams = new ExamDAO().getExams(teacher);
            AttemptResultDAO arDao = new AttemptResultDAO();
            List<Attempt> attempts = arDao.getAttempts(teacher, null);
            List<Result> results = arDao.getResults(teacher, null);

            long published = exams.stream().filter(e -> "PUBLISHED".equals(e.getStatus())).count();
            long drafts = exams.stream().filter(e -> "DRAFT".equals(e.getStatus())).count();
            double avgPct = results.stream().mapToDouble(Result::getPercentage).average().orElse(0.0);

            JPanel kpis = new JPanel(new GridLayout(1, 5, 12, 0));
            kpis.setOpaque(false);
            kpis.add(Theme.statCard("My Examinations", String.valueOf(exams.size()), "Total authored", Theme.PRIMARY));
            kpis.add(Theme.statCard("Published", String.valueOf(published), "Live for students", Theme.SUCCESS));
            kpis.add(Theme.statCard("Drafts", String.valueOf(drafts), "Editable", Theme.WARNING));
            kpis.add(Theme.statCard("Student Attempts", String.valueOf(attempts.size()), "Across all exams", Theme.SECONDARY));
            kpis.add(Theme.statCard("Average Score", results.isEmpty() ? "-" : DateTimeUtil.formatPercent(avgPct), results.size() + " evaluated", Theme.SUCCESS));

            // Charts row
            JPanel charts = new JPanel(new GridLayout(1, 2, 14, 0));
            charts.setOpaque(false);

            // Chart 1: Average by Exam
            Map<String, List<Double>> byExam = new LinkedHashMap<>();
            for (Result r : results) {
                byExam.computeIfAbsent(r.getExamTitle(), k -> new ArrayList<>()).add(r.getPercentage());
            }
            List<Theme.ChartSlice> examBars = new ArrayList<>();
            for (Map.Entry<String, List<Double>> en : byExam.entrySet()) {
                double m = en.getValue().stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
                examBars.add(new Theme.ChartSlice(en.getKey(), Math.round(m * 10.0) / 10.0, Theme.PRIMARY));
            }
            Theme.CardPanel c1 = new Theme.CardPanel(new BorderLayout(0, 8));
            JLabel c1Title = new JLabel("Average Score (%) by Examination");
            c1Title.setFont(Theme.FONT_H3);
            c1.add(c1Title, BorderLayout.NORTH);
            c1.add(new Theme.BarChartPanel(examBars, "%", 100), BorderLayout.CENTER);

            // Chart 2: Score band distribution
            int[] bands = new int[5];
            for (Result r : results) {
                double p = r.getPercentage();
                int idx = Math.min(4, Math.max(0, (int) (p / 20.0)));
                bands[idx]++;
            }
            List<Theme.ChartSlice> distBars = List.of(
                    new Theme.ChartSlice("0-19%", bands[0], Theme.DANGER),
                    new Theme.ChartSlice("20-39%", bands[1], Theme.WARNING),
                    new Theme.ChartSlice("40-59%", bands[2], Theme.SECONDARY),
                    new Theme.ChartSlice("60-79%", bands[3], Theme.PRIMARY),
                    new Theme.ChartSlice("80-100%", bands[4], Theme.SUCCESS)
            );
            Theme.CardPanel c2 = new Theme.CardPanel(new BorderLayout(0, 8));
            JLabel c2Title = new JLabel("Student Performance Distribution");
            c2Title.setFont(Theme.FONT_H3);
            c2.add(c2Title, BorderLayout.NORTH);
            c2.add(new Theme.BarChartPanel(distBars, "", 0), BorderLayout.CENTER);

            charts.add(c1);
            charts.add(c2);

            // Recent exams table
            Theme.CardPanel tableCard = new Theme.CardPanel(new BorderLayout(0, 8));
            JLabel tTitle = new JLabel("My Examinations Overview");
            tTitle.setFont(Theme.FONT_H3);
            tableCard.add(tTitle, BorderLayout.NORTH);

            DefaultTableModel model = new DefaultTableModel(
                    new String[]{"Title", "Status", "Duration", "Marks", "Questions", "Attempts"}, 0) {
                @Override public boolean isCellEditable(int r, int c) { return false; }
            };
            for (Exam e : exams) {
                model.addRow(new Object[]{
                        e.getTitle(),
                        e.getStatus(),
                        DateTimeUtil.formatDuration(e.getDurationMinutes()),
                        e.getTotalMarks() + (e.getQuestionCount() > 0 && e.getQuestionMarksTotal() != e.getTotalMarks() ? " (Mismatch!)" : ""),
                        e.getQuestionCount(),
                        e.getAttemptCount()
                });
            }
            JTable tbl = new JTable(model);
            Theme.styleTable(tbl);
            tableCard.add(Theme.cleanScrollPane(tbl), BorderLayout.CENTER);

            JPanel upper = new JPanel(new BorderLayout(0, 14));
            upper.setOpaque(false);
            upper.add(kpis, BorderLayout.NORTH);
            upper.add(charts, BorderLayout.CENTER);

            JPanel center = new JPanel(new BorderLayout(0, 14));
            center.setOpaque(false);
            center.add(upper, BorderLayout.NORTH);
            center.add(tableCard, BorderLayout.CENTER);
            add(center, BorderLayout.CENTER);
        } catch (Exception ex) {
            add(new JLabel("Error loading teacher dashboard: " + ex.getMessage()), BorderLayout.CENTER);
        }
    }
}
