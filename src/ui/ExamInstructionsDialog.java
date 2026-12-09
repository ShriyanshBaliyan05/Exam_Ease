package ui;

import Model.Exam;
import util.DateTimeUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class ExamInstructionsDialog extends JDialog {
    private boolean confirmed = false;

    public ExamInstructionsDialog(Window owner, Exam exam) {
        super(owner, "Examination Instructions", ModalityType.APPLICATION_MODAL);
        setSize(680, 560);
        setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(Theme.CANVAS);
        root.setBorder(new EmptyBorder(18, 20, 18, 20));

        // Header + 3 metric cards
        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        JLabel title = new JLabel(exam.getTitle());
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.INK);
        JLabel by = new JLabel("Examiner: " + exam.getTeacherName() + "  •  Read all instructions carefully before starting.");
        by.setFont(Theme.FONT_SMALL);
        by.setForeground(Theme.MUTED);
        JPanel hText = new JPanel();
        hText.setOpaque(false);
        hText.setLayout(new BoxLayout(hText, BoxLayout.Y_AXIS));
        hText.add(title);
        hText.add(Box.createVerticalStrut(4));
        hText.add(by);

        JPanel metrics = new JPanel(new GridLayout(1, 3, 10, 0));
        metrics.setOpaque(false);
        metrics.add(Theme.statCard("Duration", DateTimeUtil.formatDuration(exam.getDurationMinutes()), null, Theme.PRIMARY));
        metrics.add(Theme.statCard("Total Questions", String.valueOf(exam.getQuestionCount()), null, Theme.SECONDARY));
        metrics.add(Theme.statCard("Total Marks", String.valueOf(exam.getTotalMarks()), null, Theme.SUCCESS));

        top.add(hText, BorderLayout.NORTH);
        top.add(metrics, BorderLayout.SOUTH);

        // Rules card
        Theme.CardPanel rulesCard = new Theme.CardPanel(new BorderLayout());
        String rulesHtml = "<html><body style='font-family:sans-serif;font-size:12px;color:#1F2937;'>"
                + "<h3 style='color:#254B87;margin-top:0'>From Your Examiner</h3>"
                + "<p>" + exam.getInstructions().replace("\n", "<br/>") + "</p>"
                + "<h3 style='color:#254B87'>General &amp; Autosave Rules</h3>"
                + "<ul>"
                + "<li>Every answer you select is saved automatically to SQLite.</li>"
                + "<li>You may navigate between questions, clear responses, or mark questions for review at any time.</li>"
                + "<li>If you close and reopen the app before the deadline, you can resume right where you left off.</li>"
                + "</ul>"
                + "<h3 style='color:#254B87'>Timer &amp; Submission Rules</h3>"
                + "<ul>"
                + "<li>The countdown timer starts immediately and runs continuously against the database deadline.</li>"
                + "<li>Warnings appear at 5 minutes and 1 minute remaining.</li>"
                + "<li>When the clock reaches <b>00:00</b>, your examination submits automatically.</li>"
                + "<li>After submission, answers are locked and evaluated immediately.</li>"
                + "</ul></body></html>";
        JEditorPane pane = new JEditorPane("text/html", rulesHtml);
        pane.setEditable(false);
        pane.setOpaque(false);
        pane.setCaretPosition(0);
        rulesCard.add(Theme.cleanScrollPane(pane), BorderLayout.CENTER);

        // Bottom confirmation
        Theme.CardPanel confirmCard = new Theme.CardPanel(new BorderLayout(12, 8));
        boolean resuming = "IN_PROGRESS".equals(exam.getStudentStateKey());
        JCheckBox acceptCb = new JCheckBox("I have read and understood all examination instructions above.");
        acceptCb.setOpaque(false);
        acceptCb.setFont(Theme.FONT_BODY_BOLD);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnRow.setOpaque(false);
        JButton cancelBtn = Theme.secondaryButton("Cancel");
        cancelBtn.addActionListener(e -> dispose());
        JButton startBtn = Theme.primaryButton(resuming ? "Resume Examination" : "Start Examination");
        startBtn.setEnabled(false);
        acceptCb.addActionListener(e -> startBtn.setEnabled(acceptCb.isSelected()));
        startBtn.addActionListener(e -> {
            confirmed = true;
            dispose();
        });
        btnRow.add(cancelBtn);
        btnRow.add(startBtn);

        confirmCard.add(acceptCb, BorderLayout.NORTH);
        confirmCard.add(btnRow, BorderLayout.SOUTH);

        root.add(top, BorderLayout.NORTH);
        root.add(rulesCard, BorderLayout.CENTER);
        root.add(confirmCard, BorderLayout.SOUTH);

        setContentPane(root);
    }

    public boolean isConfirmed() {
        return confirmed;
    }
}
