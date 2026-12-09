package ui;

import Model.Exam;
import Model.Result;
import Model.User;
import dao.AttemptResultDAO;
import dao.ExamDAO;
import util.DateTimeUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class StudentDashboardPanel extends JPanel {

    public StudentDashboardPanel(User student, Consumer<Exam> onStartExam, Consumer<Integer> onOpenScorecard,
                                 Runnable goExams, Runnable goResults) {
        setLayout(new BorderLayout(0, 16));
        setOpaque(false);

        JButton browseBtn = Theme.primaryButton("Browse All Exams");
        browseBtn.addActionListener(e -> goExams.run());
        JButton historyBtn = Theme.secondaryButton("My Results");
        historyBtn.addActionListener(e -> goResults.run());

        String firstName = student.getName().split("\\s+")[0];
        add(Theme.pageHeader("Welcome, " + firstName,
                "View available examinations, resume active attempts, and check your recent scorecards.",
                browseBtn, historyBtn), BorderLayout.NORTH);

        try {
            List<Exam> exams = new ExamDAO().getExams(student);
            List<Result> results = new AttemptResultDAO().getResults(student, null);

            List<Exam> available = new ArrayList<>();
            List<Exam> inProgress = new ArrayList<>();
            int completed = 0;
            for (Exam e : exams) {
                switch (e.getStudentStateKey()) {
                    case "AVAILABLE" -> available.add(e);
                    case "IN_PROGRESS" -> inProgress.add(e);
                    case "COMPLETED" -> completed++;
                }
            }
            double avgPct = results.stream().mapToDouble(Result::getPercentage).average().orElse(0.0);

            JPanel kpis = new JPanel(new GridLayout(1, 4, 12, 0));
            kpis.setOpaque(false);
            kpis.add(Theme.statCard("Available Now", String.valueOf(available.size()), "Ready to attempt", Theme.SUCCESS));
            kpis.add(Theme.statCard("In Progress", String.valueOf(inProgress.size()), "Started, not submitted", Theme.WARNING));
            kpis.add(Theme.statCard("Completed", String.valueOf(completed), "Evaluated exams", Theme.PRIMARY));
            kpis.add(Theme.statCard("Average Score", results.isEmpty() ? "-" : DateTimeUtil.formatPercent(avgPct), results.size() + " scorecards", Theme.SECONDARY));

            // Actionable exam cards (up to 3)
            List<Exam> actionable = new ArrayList<>();
            actionable.addAll(inProgress);
            actionable.addAll(available);

            JPanel examSection = new JPanel(new BorderLayout(0, 8));
            examSection.setOpaque(false);
            JLabel secTitle = new JLabel("Ready to Attempt");
            secTitle.setFont(Theme.FONT_H2);
            secTitle.setForeground(Theme.INK);
            examSection.add(secTitle, BorderLayout.NORTH);

            if (actionable.isEmpty()) {
                Theme.CardPanel empty = new Theme.CardPanel(new BorderLayout());
                JLabel em = new JLabel("You are all caught up! No pending examinations right now.");
                em.setForeground(Theme.MUTED);
                empty.add(em, BorderLayout.CENTER);
                examSection.add(empty, BorderLayout.CENTER);
            } else {
                int show = Math.min(3, actionable.size());
                JPanel grid = new JPanel(new GridLayout(1, show, 12, 0));
                grid.setOpaque(false);
                for (int i = 0; i < show; i++) {
                    grid.add(StudentExamsPanel.createExamCard(actionable.get(i), onStartExam, onOpenScorecard));
                }
                examSection.add(grid, BorderLayout.CENTER);
            }

            // Recent results table
            Theme.CardPanel resCard = new Theme.CardPanel(new BorderLayout(0, 8));
            JPanel rHead = new JPanel(new BorderLayout());
            rHead.setOpaque(false);
            JLabel rTitle = new JLabel("Recent Results");
            rTitle.setFont(Theme.FONT_H3);
            JButton openBtn = Theme.secondaryButton("Open Selected Scorecard");
            rHead.add(rTitle, BorderLayout.WEST);
            rHead.add(openBtn, BorderLayout.EAST);
            resCard.add(rHead, BorderLayout.NORTH);

            DefaultTableModel model = new DefaultTableModel(
                    new String[]{"Examination", "Score", "Percentage", "Status", "Submitted At"}, 0) {
                @Override public boolean isCellEditable(int r, int c) { return false; }
            };
            int rLimit = Math.min(results.size(), 6);
            for (int i = 0; i < rLimit; i++) {
                Result r = results.get(i);
                model.addRow(new Object[]{
                        r.getExamTitle(),
                        DateTimeUtil.formatMarks(r.getScore()) + " / " + r.getTotalMarks(),
                        DateTimeUtil.formatPercent(r.getPercentage()),
                        r.getEvaluationStatus(),
                        DateTimeUtil.formatDateTime(r.getSubmitTime())
                });
            }
            JTable tbl = new JTable(model);
            Theme.styleTable(tbl);
            openBtn.addActionListener(e -> {
                int row = tbl.getSelectedRow();
                if (row >= 0 && row < rLimit) onOpenScorecard.accept(results.get(row).getId());
                else JOptionPane.showMessageDialog(this, "Select a result row first.", "No Selection", JOptionPane.INFORMATION_MESSAGE);
            });
            resCard.add(Theme.cleanScrollPane(tbl), BorderLayout.CENTER);

            JPanel topGroup = new JPanel();
            topGroup.setOpaque(false);
            topGroup.setLayout(new BoxLayout(topGroup, BoxLayout.Y_AXIS));
            topGroup.add(kpis);
            topGroup.add(Box.createVerticalStrut(16));
            topGroup.add(examSection);

            JPanel center = new JPanel(new BorderLayout(0, 16));
            center.setOpaque(false);
            center.add(topGroup, BorderLayout.NORTH);
            center.add(resCard, BorderLayout.CENTER);
            add(center, BorderLayout.CENTER);
        } catch (Exception ex) {
            add(new JLabel("Error loading student dashboard: " + ex.getMessage()), BorderLayout.CENTER);
        }
    }
}
