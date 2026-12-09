package ui;

import Model.Attempt;
import Model.Exam;
import Model.Result;
import Model.User;
import dao.AttemptResultDAO;
import dao.ExamDAO;
import dao.UserDAO;
import util.DateTimeUtil;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.*;
import java.util.List;

public class AdminDashboardPanel extends JPanel {

    public AdminDashboardPanel(User admin, Runnable goUsers, Runnable goExams, Runnable goResults) {
        setLayout(new BorderLayout(0, 16));
        setOpaque(false);

        JButton addUserBtn = Theme.primaryButton("+ Manage Users");
        addUserBtn.addActionListener(e -> goUsers.run());
        JButton viewExamsBtn = Theme.secondaryButton("Review Exams");
        viewExamsBtn.addActionListener(e -> goExams.run());
        JButton viewResBtn = Theme.secondaryButton("Monitor Results");
        viewResBtn.addActionListener(e -> goResults.run());

        add(Theme.pageHeader("Administrator Dashboard",
                "Welcome back, " + admin.getName() + ". Live system overview from SQLite.",
                addUserBtn, viewExamsBtn, viewResBtn), BorderLayout.NORTH);

        try {
            List<User> users = new UserDAO().getAllUsers(admin);
            List<Exam> exams = new ExamDAO().getExams(admin);
            AttemptResultDAO arDao = new AttemptResultDAO();
            List<Attempt> attempts = arDao.getAttempts(admin, null);
            List<Result> results = arDao.getResults(admin, null);

            long students = users.stream().filter(u -> "STUDENT".equals(u.getRole())).count();
            long teachers = users.stream().filter(u -> "TEACHER".equals(u.getRole())).count();
            long admins = users.stream().filter(u -> "ADMIN".equals(u.getRole())).count();
            long inactive = users.stream().filter(u -> !"ACTIVE".equals(u.getStatus())).count();
            long published = exams.stream().filter(e -> "PUBLISHED".equals(e.getStatus())).count();
            double avgPct = results.stream().mapToDouble(Result::getPercentage).average().orElse(0.0);

            // Top KPI row
            JPanel kpis = new JPanel(new GridLayout(1, 5, 12, 0));
            kpis.setOpaque(false);
            kpis.add(Theme.statCard("Total Users", String.valueOf(users.size()), inactive + " inactive", Theme.PRIMARY));
            kpis.add(Theme.statCard("Students", String.valueOf(students), "Registered learners", Theme.SUCCESS));
            kpis.add(Theme.statCard("Teachers", String.valueOf(teachers), "Examiners", Theme.WARNING));
            kpis.add(Theme.statCard("Examinations", String.valueOf(exams.size()), published + " published", Theme.SECONDARY));
            kpis.add(Theme.statCard("Avg. Score", results.isEmpty() ? "-" : DateTimeUtil.formatPercent(avgPct), attempts.size() + " total attempts", Theme.SUCCESS));

            // Middle charts row
            JPanel charts = new JPanel(new GridLayout(1, 2, 14, 0));
            charts.setOpaque(false);

            Theme.CardPanel donutCard = new Theme.CardPanel(new BorderLayout(0, 8));
            JLabel dTitle = new JLabel("User Distribution by Role");
            dTitle.setFont(Theme.FONT_H3);
            donutCard.add(dTitle, BorderLayout.NORTH);
            donutCard.add(new Theme.DonutChartPanel(List.of(
                    new Theme.ChartSlice("Students", students, Theme.PRIMARY),
                    new Theme.ChartSlice("Teachers", teachers, Theme.SECONDARY),
                    new Theme.ChartSlice("Admins", admins, Theme.WARNING)
            ), "Users"), BorderLayout.CENTER);

            Theme.CardPanel barCard = new Theme.CardPanel(new BorderLayout(0, 8));
            JLabel bTitle = new JLabel("Average Score (%) by Examination");
            bTitle.setFont(Theme.FONT_H3);
            barCard.add(bTitle, BorderLayout.NORTH);

            Map<String, List<Double>> examGroups = new LinkedHashMap<>();
            for (Result r : results) {
                examGroups.computeIfAbsent(r.getExamTitle(), k -> new ArrayList<>()).add(r.getPercentage());
            }
            List<Theme.ChartSlice> bars = new ArrayList<>();
            for (Map.Entry<String, List<Double>> en : examGroups.entrySet()) {
                double mean = en.getValue().stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
                bars.add(new Theme.ChartSlice(en.getKey(), Math.round(mean * 10.0) / 10.0, Theme.PRIMARY));
            }
            barCard.add(new Theme.BarChartPanel(bars, "%", 100), BorderLayout.CENTER);

            charts.add(donutCard);
            charts.add(barCard);

            // Bottom recent activity table
            Theme.CardPanel recentCard = new Theme.CardPanel(new BorderLayout(0, 8));
            JLabel rTitle = new JLabel("Recent Examination Activity");
            rTitle.setFont(Theme.FONT_H3);
            recentCard.add(rTitle, BorderLayout.NORTH);

            DefaultTableModel model = new DefaultTableModel(
                    new String[]{"Student", "Examination", "Status", "Score", "Timestamp"}, 0) {
                @Override public boolean isCellEditable(int r, int c) { return false; }
            };
            int limit = Math.min(attempts.size(), 10);
            for (int i = 0; i < limit; i++) {
                Attempt a = attempts.get(i);
                String sc = a.getScore() == null ? a.getAnsweredCount() + "/" + a.getQuestionCount() + " ans"
                        : DateTimeUtil.formatMarks(a.getScore()) + " / " + a.getTotalMarks() + " (" + DateTimeUtil.formatPercent(a.getPercentage()) + ")";
                model.addRow(new Object[]{
                        a.getStudentName(),
                        a.getExamTitle(),
                        a.getStatus(),
                        sc,
                        DateTimeUtil.formatDateTime(a.getSubmitTime() != null ? a.getSubmitTime() : a.getStartTime())
                });
            }
            JTable tbl = new JTable(model);
            Theme.styleTable(tbl);
            recentCard.add(Theme.cleanScrollPane(tbl), BorderLayout.CENTER);

            JPanel center = new JPanel(new BorderLayout(0, 14));
            center.setOpaque(false);
            JPanel upper = new JPanel(new BorderLayout(0, 14));
            upper.setOpaque(false);
            upper.add(kpis, BorderLayout.NORTH);
            upper.add(charts, BorderLayout.CENTER);

            center.add(upper, BorderLayout.NORTH);
            center.add(recentCard, BorderLayout.CENTER);

            add(center, BorderLayout.CENTER);
        } catch (Exception ex) {
            add(new JLabel("Error loading dashboard: " + ex.getMessage()), BorderLayout.CENTER);
        }
    }
}
