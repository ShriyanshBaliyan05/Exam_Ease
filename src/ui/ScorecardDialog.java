package ui;

import Model.Result;
import Model.User;
import dao.AttemptResultDAO;
import util.DateTimeUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class ScorecardDialog extends JDialog {

    public ScorecardDialog(Window owner, User viewer, int resultId) {
        super(owner, "Result Scorecard", ModalityType.APPLICATION_MODAL);
        setSize(860, 650);
        setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(Theme.CANVAS);
        root.setBorder(new EmptyBorder(18, 20, 18, 20));

        try {
            Result r = new AttemptResultDAO().getResultDetail(viewer, resultId);

            // Top summary header
            Theme.CardPanel headerCard = new Theme.CardPanel(new BorderLayout(16, 8));
            JPanel hLeft = new JPanel();
            hLeft.setOpaque(false);
            hLeft.setLayout(new BoxLayout(hLeft, BoxLayout.Y_AXIS));
            JLabel title = new JLabel(r.getExamTitle());
            title.setFont(Theme.FONT_TITLE);
            title.setForeground(Theme.INK);
            JLabel meta = new JLabel(r.getStudentName() + " (" + r.getStudentEmail() + ")  •  Submitted: " + DateTimeUtil.formatDateTime(r.getSubmitTime()));
            meta.setFont(Theme.FONT_SMALL);
            meta.setForeground(Theme.MUTED);
            JPanel badges = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
            badges.setOpaque(false);
            badges.add(Theme.statusBadge(r.getEvaluationStatus()));
            badges.add(Theme.statusBadge(r.getSubmissionStatus()));
            hLeft.add(title);
            hLeft.add(Box.createVerticalStrut(4));
            hLeft.add(meta);
            hLeft.add(badges);

            JPanel hRight = new JPanel();
            hRight.setOpaque(false);
            hRight.setLayout(new BoxLayout(hRight, BoxLayout.Y_AXIS));
            JLabel pct = new JLabel(DateTimeUtil.formatPercent(r.getPercentage()));
            pct.setFont(new Font(Theme.FONT_FAMILY, Font.BOLD, 34));
            pct.setForeground(Theme.PRIMARY);
            pct.setAlignmentX(Component.RIGHT_ALIGNMENT);
            String band = r.getPercentage() >= 75 ? "Strong Performance" : (r.getPercentage() >= 50 ? "Satisfactory" : "Needs Improvement");
            Color bandBg = r.getPercentage() >= 75 ? Theme.SUCCESS_SOFT : (r.getPercentage() >= 50 ? Theme.PRIMARY_SOFT : Theme.WARNING_SOFT);
            Color bandFg = r.getPercentage() >= 75 ? Theme.SUCCESS_INK : (r.getPercentage() >= 50 ? Theme.PRIMARY : Theme.WARNING_INK);
            JLabel bandLbl = Theme.badge(band, bandBg, bandFg);
            bandLbl.setAlignmentX(Component.RIGHT_ALIGNMENT);
            hRight.add(pct);
            hRight.add(Box.createVerticalStrut(4));
            hRight.add(bandLbl);

            headerCard.add(hLeft, BorderLayout.WEST);
            headerCard.add(hRight, BorderLayout.EAST);

            // Middle KPI tiles + Donut chart
            JPanel midRow = new JPanel(new GridLayout(1, 2, 14, 0));
            midRow.setOpaque(false);

            JPanel tiles = new JPanel(new GridLayout(2, 2, 10, 10));
            tiles.setOpaque(false);
            tiles.add(Theme.statCard("Marks Obtained", DateTimeUtil.formatMarks(r.getScore()) + " / " + r.getTotalMarks(), null, Theme.PRIMARY));
            tiles.add(Theme.statCard("Correct", String.valueOf(r.getCorrect()), null, Theme.SUCCESS));
            tiles.add(Theme.statCard("Incorrect", String.valueOf(r.getIncorrect()), null, Theme.DANGER));
            tiles.add(Theme.statCard("Unanswered", String.valueOf(r.getUnanswered()), null, Theme.WARNING));

            Theme.CardPanel donutCard = new Theme.CardPanel(new BorderLayout());
            Theme.DonutChartPanel donut = new Theme.DonutChartPanel(List.of(
                    new Theme.ChartSlice("Correct", r.getCorrect(), Theme.SUCCESS),
                    new Theme.ChartSlice("Incorrect", r.getIncorrect(), Theme.DANGER),
                    new Theme.ChartSlice("Unanswered", r.getUnanswered(), Theme.WARNING)
            ), "Questions");
            donutCard.add(donut, BorderLayout.CENTER);

            midRow.add(tiles);
            midRow.add(donutCard);

            // Bottom breakdown table or locked notice
            Theme.CardPanel bottomCard = new Theme.CardPanel(new BorderLayout(0, 8));
            JLabel bTitle = new JLabel("Question-wise Review");
            bTitle.setFont(Theme.FONT_H3);
            bottomCard.add(bTitle, BorderLayout.NORTH);

            if (r.isAnswerReviewAllowed() && r.getBreakdown() != null) {
                DefaultTableModel model = new DefaultTableModel(
                        new String[]{"#", "Question", "Selected Answer", "Correct Answer", "Marks"}, 0) {
                    @Override public boolean isCellEditable(int row, int col) { return false; }
                };
                for (Result.BreakdownRow row : r.getBreakdown()) {
                    model.addRow(new Object[]{
                            row.getOrder(),
                            row.getText(),
                            row.getSelectedLabel(),
                            row.getCorrectLabel(),
                            row.getMarksAwarded() + " / " + row.getMarks()
                    });
                }
                JTable tbl = new JTable(model);
                Theme.styleTable(tbl);
                tbl.getColumnModel().getColumn(0).setMaxWidth(45);
                tbl.getColumnModel().getColumn(4).setMaxWidth(80);
                bottomCard.add(Theme.cleanScrollPane(tbl), BorderLayout.CENTER);
            } else {
                JLabel locked = new JLabel("Answer review is disabled by the examiner for this examination. Only your evaluated score is displayed.");
                locked.setFont(Theme.FONT_BODY);
                locked.setForeground(Theme.MUTED);
                locked.setBorder(new EmptyBorder(16, 8, 16, 8));
                bottomCard.add(locked, BorderLayout.CENTER);
            }

            JPanel topWrap = new JPanel();
            topWrap.setOpaque(false);
            topWrap.setLayout(new BoxLayout(topWrap, BoxLayout.Y_AXIS));
            topWrap.add(headerCard);
            topWrap.add(Box.createVerticalStrut(12));
            topWrap.add(midRow);

            root.add(topWrap, BorderLayout.NORTH);
            root.add(bottomCard, BorderLayout.CENTER);

        } catch (Exception ex) {
            JLabel err = new JLabel("Unable to load scorecard: " + ex.getMessage());
            err.setForeground(Theme.DANGER_INK);
            root.add(err, BorderLayout.CENTER);
        }

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.setOpaque(false);
        JButton closeBtn = Theme.secondaryButton("Close");
        closeBtn.addActionListener(e -> dispose());
        footer.add(closeBtn);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
    }
}
