package ui;

import Model.Attempt;
import Model.Question;
import Model.User;
import dao.AttemptResultDAO;
import util.DateTimeUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;

public class LiveExamFrame extends JFrame {
    private final User student;
    private final Attempt attempt;
    private final List<Question> questions;
    private final Consumer<Integer> onSubmitted;
    private final Runnable onExitWithoutSubmit;
    private final AttemptResultDAO attemptDAO = new AttemptResultDAO();

    private final Map<Integer, String> answers = new LinkedHashMap<>();
    private final Set<Integer> markedForReview = new HashSet<>();
    private final Set<Integer> visited = new HashSet<>();
    private int currentIndex = 0;
    private boolean locked = false;

    private final JLabel timerLabel = new JLabel("--:--");
    private final JPanel timerBox = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 4));
    private final JLabel progressLabel = new JLabel();
    private final JLabel syncLabel = new JLabel("Autosave active (SQLite)");
    private final JLabel warningBanner = new JLabel(" ");

    private final JLabel qHeaderLabel = new JLabel();
    private final JLabel qMarksBadge = new JLabel();
    private final JTextArea qTextArea = new JTextArea();
    private final JPanel optionsPanel = new JPanel();
    private final ButtonGroup optionGroup = new ButtonGroup();
    private final JButton clearBtn = Theme.secondaryButton("Clear Response");
    private final JButton reviewBtn = Theme.secondaryButton("Mark for Review");
    private final JButton prevBtn = Theme.secondaryButton("← Previous");
    private final JButton nextBtn = Theme.primaryButton("Next →");
    private final JButton submitBtn = Theme.successButton("Submit Exam");

    private final JPanel paletteGrid = new JPanel(new GridLayout(0, 5, 8, 8));
    private final JLabel paletteSummary = new JLabel();
    private javax.swing.Timer swingTimer;

    public LiveExamFrame(User student, Attempt attempt, List<Question> questions,
                         Consumer<Integer> onSubmitted, Runnable onExitWithoutSubmit) {
        super("ExamEase Live Exam - " + attempt.getExamTitle());
        this.student = student;
        this.attempt = attempt;
        this.questions = questions;
        this.onSubmitted = onSubmitted;
        this.onExitWithoutSubmit = onExitWithoutSubmit;

        if (attempt.getSavedAnswers() != null) {
            answers.putAll(attempt.getSavedAnswers());
        }
        if (!questions.isEmpty()) {
            visited.add(questions.get(0).getId());
        }

        setSize(1160, 720);
        setMinimumSize(new Dimension(960, 620));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (locked) { dispose(); return; }
                int ans = JOptionPane.showConfirmDialog(LiveExamFrame.this,
                        "Leave the examination window?\nYour answers are saved in SQLite, but the timer keeps running until the deadline.",
                        "Pause & Return to Dashboard", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (ans == JOptionPane.YES_OPTION) {
                    stopTimer();
                    dispose();
                    onExitWithoutSubmit.run();
                }
            }
        });

        buildUi();
        renderQuestion();
        startCountdown();
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.CANVAS);

        // Top Sticky Exam Header
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(Theme.SURFACE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.LINE),
                new EmptyBorder(12, 20, 12, 20)
        ));

        JPanel hLeft = new JPanel();
        hLeft.setOpaque(false);
        hLeft.setLayout(new BoxLayout(hLeft, BoxLayout.Y_AXIS));
        JLabel title = new JLabel(attempt.getExamTitle());
        title.setFont(Theme.FONT_H2);
        title.setForeground(Theme.INK);
        JLabel stu = new JLabel(student.getName() + "  •  " + student.getEmail());
        stu.setFont(Theme.FONT_SMALL);
        stu.setForeground(Theme.MUTED);
        hLeft.add(title);
        hLeft.add(stu);

        // Center Timer Pill
        timerBox.setBackground(Theme.PRIMARY_SOFT);
        timerBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.SECONDARY, 1, true),
                new EmptyBorder(4, 14, 4, 14)
        ));
        JLabel tPrefix = new JLabel("TIME LEFT:");
        tPrefix.setFont(Theme.FONT_SMALL_BOLD);
        tPrefix.setForeground(Theme.PRIMARY);
        timerLabel.setFont(Theme.FONT_MONO);
        timerLabel.setForeground(Theme.PRIMARY);
        timerBox.add(tPrefix);
        timerBox.add(timerLabel);

        // Right progress + Submit button
        JPanel hRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        hRight.setOpaque(false);
        JPanel pStack = new JPanel();
        pStack.setOpaque(false);
        pStack.setLayout(new BoxLayout(pStack, BoxLayout.Y_AXIS));
        progressLabel.setFont(Theme.FONT_BODY_BOLD);
        progressLabel.setForeground(Theme.INK);
        progressLabel.setAlignmentX(Component.RIGHT_ALIGNMENT);
        syncLabel.setFont(new Font(Theme.FONT_FAMILY, Font.PLAIN, 11));
        syncLabel.setForeground(Theme.SUCCESS_INK);
        syncLabel.setAlignmentX(Component.RIGHT_ALIGNMENT);
        pStack.add(progressLabel);
        pStack.add(syncLabel);

        submitBtn.addActionListener(e -> openSubmitConfirm());
        hRight.add(pStack);
        hRight.add(submitBtn);

        header.add(hLeft, BorderLayout.WEST);
        header.add(timerBox, BorderLayout.CENTER);
        header.add(hRight, BorderLayout.EAST);

        // Main Workspace (Left Question Card + Right Navigator Palette)
        JPanel body = new JPanel(new BorderLayout(16, 10));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(14, 20, 18, 20));

        warningBanner.setFont(Theme.FONT_BODY_BOLD);
        warningBanner.setOpaque(true);
        warningBanner.setVisible(false);
        warningBanner.setBorder(new EmptyBorder(8, 14, 8, 14));
        body.add(warningBanner, BorderLayout.NORTH);

        // Left Question Card
        Theme.CardPanel qCard = new Theme.CardPanel(new BorderLayout(0, 14));

        JPanel qTop = new JPanel(new BorderLayout());
        qTop.setOpaque(false);
        qHeaderLabel.setFont(Theme.FONT_H3);
        qHeaderLabel.setForeground(Theme.PRIMARY);
        qMarksBadge.setFont(Theme.FONT_SMALL_BOLD);
        qMarksBadge.setForeground(Theme.PRIMARY);
        qTop.add(qHeaderLabel, BorderLayout.WEST);
        qTop.add(qMarksBadge, BorderLayout.EAST);

        JPanel qCenter = new JPanel(new BorderLayout(0, 14));
        qCenter.setOpaque(false);
        qTextArea.setEditable(false);
        qTextArea.setLineWrap(true);
        qTextArea.setWrapStyleWord(true);
        qTextArea.setOpaque(false);
        qTextArea.setFont(new Font(Theme.FONT_FAMILY, Font.BOLD, 16));
        qTextArea.setForeground(Theme.INK);
        qTextArea.setBorder(new EmptyBorder(6, 2, 6, 2));

        optionsPanel.setOpaque(false);
        optionsPanel.setLayout(new BoxLayout(optionsPanel, BoxLayout.Y_AXIS));

        qCenter.add(qTextArea, BorderLayout.NORTH);
        qCenter.add(transparentScroll(optionsPanel), BorderLayout.CENTER);

        // Bottom controls inside Question Card
        JPanel qFoot = new JPanel(new BorderLayout(0, 10));
        qFoot.setOpaque(false);
        qFoot.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.LINE));

        JPanel auxRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        auxRow.setOpaque(false);
        clearBtn.addActionListener(e -> saveChoice(null));
        reviewBtn.addActionListener(e -> toggleReview());
        auxRow.add(clearBtn);
        auxRow.add(reviewBtn);

        JPanel navRow = new JPanel(new BorderLayout());
        navRow.setOpaque(false);
        prevBtn.addActionListener(e -> goTo(currentIndex - 1));
        nextBtn.addActionListener(e -> goTo(currentIndex + 1));
        navRow.add(prevBtn, BorderLayout.WEST);
        navRow.add(nextBtn, BorderLayout.EAST);

        qFoot.add(auxRow, BorderLayout.NORTH);
        qFoot.add(navRow, BorderLayout.SOUTH);

        qCard.add(qTop, BorderLayout.NORTH);
        qCard.add(qCenter, BorderLayout.CENTER);
        qCard.add(qFoot, BorderLayout.SOUTH);

        // Right Navigator Palette Card
        Theme.CardPanel navCard = new Theme.CardPanel(new BorderLayout(0, 12));
        navCard.setPreferredSize(new Dimension(300, 0));

        JPanel nHead = new JPanel();
        nHead.setOpaque(false);
        nHead.setLayout(new BoxLayout(nHead, BoxLayout.Y_AXIS));
        JLabel nTitle = new JLabel("Question Navigator");
        nTitle.setFont(Theme.FONT_H3);
        paletteSummary.setFont(Theme.FONT_SMALL);
        paletteSummary.setForeground(Theme.MUTED);
        nHead.add(nTitle);
        nHead.add(Box.createVerticalStrut(4));
        nHead.add(paletteSummary);

        paletteGrid.setOpaque(false);
        JPanel pWrap = new JPanel(new BorderLayout());
        pWrap.setOpaque(false);
        pWrap.add(paletteGrid, BorderLayout.NORTH);

        // Legend
        JPanel legend = new JPanel(new GridLayout(5, 1, 0, 6));
        legend.setOpaque(false);
        legend.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.LINE),
                new EmptyBorder(10, 0, 0, 0)
        ));
        legend.add(legendItem("Not visited", Theme.SURFACE, Theme.INK));
        legend.add(legendItem("Visited, not answered", Theme.DANGER_SOFT, Theme.DANGER_INK));
        legend.add(legendItem("Answered", Theme.SUCCESS, Color.WHITE));
        legend.add(legendItem("Marked for review", Theme.WARNING_SOFT, Theme.WARNING_INK));
        legend.add(legendItem("Answered & marked (*)", Theme.PRIMARY, Color.WHITE));

        navCard.add(nHead, BorderLayout.NORTH);
        navCard.add(transparentScroll(pWrap), BorderLayout.CENTER);
        navCard.add(legend, BorderLayout.SOUTH);

        body.add(qCard, BorderLayout.CENTER);
        body.add(navCard, BorderLayout.EAST);

        root.add(header, BorderLayout.NORTH);
        root.add(body, BorderLayout.CENTER);
        setContentPane(root);
    }

    private JScrollPane transparentScroll(Component c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    private JPanel legendItem(String text, Color bg, Color fg) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        p.setOpaque(false);
        JLabel box = new JLabel("1", SwingConstants.CENTER);
        box.setOpaque(true);
        box.setBackground(bg);
        box.setForeground(fg);
        box.setFont(new Font(Theme.FONT_FAMILY, Font.BOLD, 11));
        box.setPreferredSize(new Dimension(24, 22));
        box.setBorder(BorderFactory.createLineBorder(Theme.LINE));
        JLabel lbl = new JLabel(text);
        lbl.setFont(Theme.FONT_SMALL);
        lbl.setForeground(Theme.INK);
        p.add(box);
        p.add(lbl);
        return p;
    }

    private void renderQuestion() {
        if (questions.isEmpty()) return;
        Question q = questions.get(currentIndex);
        visited.add(q.getId());

        qHeaderLabel.setText("QUESTION " + (currentIndex + 1) + " OF " + questions.size()
                + (markedForReview.contains(q.getId()) ? "   [MARKED FOR REVIEW]" : ""));
        qMarksBadge.setText(q.getMarks() + (q.getMarks() == 1 ? " Mark" : " Marks"));
        qTextArea.setText(q.getText());

        optionsPanel.removeAll();
        // Clear old button group
        Enumeration<AbstractButton> oldBtns = optionGroup.getElements();
        List<AbstractButton> toRemove = new ArrayList<>();
        while (oldBtns.hasMoreElements()) toRemove.add(oldBtns.nextElement());
        for (AbstractButton b : toRemove) optionGroup.remove(b);

        String selected = answers.get(q.getId());
        List<String[]> choices = new ArrayList<>();
        if ("TRUE_FALSE".equals(q.getType())) {
            choices.add(new String[]{"TRUE", "True"});
            choices.add(new String[]{"FALSE", "False"});
        } else {
            choices.add(new String[]{"A", "A.  " + (q.getOptionA() != null ? q.getOptionA() : "")});
            choices.add(new String[]{"B", "B.  " + (q.getOptionB() != null ? q.getOptionB() : "")});
            choices.add(new String[]{"C", "C.  " + (q.getOptionC() != null ? q.getOptionC() : "")});
            choices.add(new String[]{"D", "D.  " + (q.getOptionD() != null ? q.getOptionD() : "")});
        }

        for (String[] ch : choices) {
            String key = ch[0];
            String label = ch[1];
            boolean isSel = key.equals(selected);

            JPanel optRow = new JPanel(new BorderLayout());
            optRow.setBackground(isSel ? Theme.PRIMARY_SOFT : Theme.SURFACE);
            optRow.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(isSel ? Theme.PRIMARY : Theme.LINE, isSel ? 2 : 1, true),
                    new EmptyBorder(10, 14, 10, 14)
            ));
            optRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
            optRow.setAlignmentX(Component.LEFT_ALIGNMENT);

            JRadioButton rb = new JRadioButton(label, isSel);
            rb.setOpaque(false);
            rb.setFont(new Font(Theme.FONT_FAMILY, isSel ? Font.BOLD : Font.PLAIN, 14));
            rb.setForeground(Theme.INK);
            rb.setEnabled(!locked);
            rb.addActionListener(e -> saveChoice(key));
            optionGroup.add(rb);

            optRow.add(rb, BorderLayout.CENTER);
            optionsPanel.add(optRow);
            optionsPanel.add(Box.createVerticalStrut(10));
        }

        clearBtn.setEnabled(!locked && selected != null);
        reviewBtn.setText(markedForReview.contains(q.getId()) ? "Unmark Review" : "Mark for Review");
        reviewBtn.setEnabled(!locked);
        prevBtn.setEnabled(currentIndex > 0);
        nextBtn.setEnabled(currentIndex < questions.size() - 1);

        rebuildPaletteAndCounts();
        optionsPanel.revalidate();
        optionsPanel.repaint();
    }

    private void rebuildPaletteAndCounts() {
        int ansCount = 0;
        for (Question q : questions) {
            if (answers.get(q.getId()) != null) ansCount++;
        }
        int unansCount = questions.size() - ansCount;
        progressLabel.setText(ansCount + " / " + questions.size() + " answered");
        paletteSummary.setText(ansCount + " answered • " + unansCount + " left • " + markedForReview.size() + " review");

        paletteGrid.removeAll();
        for (int i = 0; i < questions.size(); i++) {
            final int idx = i;
            Question q = questions.get(i);
            boolean hasAns = answers.get(q.getId()) != null;
            boolean isRev = markedForReview.contains(q.getId());
            boolean isVis = visited.contains(q.getId());

            Color bg, fg;
            String text = String.valueOf(i + 1);
            if (hasAns && isRev) {
                bg = Theme.PRIMARY; fg = Color.WHITE; text += "*";
            } else if (isRev) {
                bg = Theme.WARNING_SOFT; fg = Theme.WARNING_INK;
            } else if (hasAns) {
                bg = Theme.SUCCESS; fg = Color.WHITE;
            } else if (isVis) {
                bg = Theme.DANGER_SOFT; fg = Theme.DANGER_INK;
            } else {
                bg = Theme.SURFACE; fg = Theme.INK;
            }

            JButton b = new JButton(text);
            b.setFont(Theme.FONT_SMALL_BOLD);
            b.setBackground(bg);
            b.setForeground(fg);
            b.setOpaque(true);
            b.setFocusPainted(false);
            b.setPreferredSize(new Dimension(42, 38));
            b.setBorder(BorderFactory.createLineBorder(idx == currentIndex ? Theme.INK : Theme.LINE, idx == currentIndex ? 2 : 1));
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            b.addActionListener(e -> goTo(idx));
            paletteGrid.add(b);
        }
        paletteGrid.revalidate();
        paletteGrid.repaint();
    }

    private void saveChoice(String value) {
        if (locked) return;
        Question q = questions.get(currentIndex);
        if (value == null) answers.remove(q.getId());
        else answers.put(q.getId(), value);

        try {
            syncLabel.setText("Saving...");
            syncLabel.setForeground(Theme.MUTED);
            attemptDAO.saveAnswer(student, attempt.getId(), q.getId(), value);
            syncLabel.setText("All answers saved to SQLite");
            syncLabel.setForeground(Theme.SUCCESS_INK);
        } catch (Exception ex) {
            syncLabel.setText("Save failed!");
            syncLabel.setForeground(Theme.DANGER_INK);
            Theme.showError(this, ex);
        }
        renderQuestion();
    }

    private void toggleReview() {
        if (locked) return;
        Question q = questions.get(currentIndex);
        if (markedForReview.contains(q.getId())) markedForReview.remove(q.getId());
        else markedForReview.add(q.getId());
        renderQuestion();
    }

    private void goTo(int idx) {
        if (idx < 0 || idx >= questions.size()) return;
        currentIndex = idx;
        renderQuestion();
    }

    private void startCountdown() {
        swingTimer = new javax.swing.Timer(250, e -> tickTimer());
        tickTimer();
        swingTimer.start();
    }

    private void stopTimer() {
        if (swingTimer != null) swingTimer.stop();
    }

    private void tickTimer() {
        long remSec = Math.max(0, (attempt.getDeadlineEpochMs() - System.currentTimeMillis() + 999) / 1000);
        timerLabel.setText(DateTimeUtil.formatClock(remSec));

        if (remSec <= 60) {
            timerBox.setBackground(Theme.DANGER_SOFT);
            timerLabel.setForeground(Theme.DANGER_INK);
            warningBanner.setText("CRITICAL: Less than 1 minute remaining! Your exam will auto-submit at 00:00.");
            warningBanner.setBackground(Theme.DANGER_SOFT);
            warningBanner.setForeground(Theme.DANGER_INK);
            warningBanner.setVisible(true);
        } else if (remSec <= 300) {
            timerBox.setBackground(Theme.WARNING_SOFT);
            timerLabel.setForeground(Theme.WARNING_INK);
            warningBanner.setText("WARNING: 5 minutes or less remaining.");
            warningBanner.setBackground(Theme.WARNING_SOFT);
            warningBanner.setForeground(Theme.WARNING_INK);
            warningBanner.setVisible(true);
        }

        if (remSec == 0 && !locked) {
            finalizeSubmission(true);
        }
    }

    private void openSubmitConfirm() {
        if (locked) return;
        int ansCount = 0;
        for (Question q : questions) {
            if (answers.get(q.getId()) != null) ansCount++;
        }
        int unans = questions.size() - ansCount;
        String msg = "Submit your examination now?\nYou cannot change answers after submission.\n\n"
                + "• Answered: " + ansCount + "\n"
                + "• Unanswered: " + unans + "\n"
                + "• Marked for review: " + markedForReview.size()
                + (unans > 0 ? "\n\nNote: " + unans + " unanswered question(s) will earn 0 marks." : "");
        int ans = JOptionPane.showConfirmDialog(this, msg, "Confirm Submission", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (ans == JOptionPane.YES_OPTION) {
            finalizeSubmission(false);
        }
    }

    private void finalizeSubmission(boolean auto) {
        if (locked) return;
        locked = true;
        stopTimer();
        submitBtn.setEnabled(false);
        try {
            int resultId = attemptDAO.submitAttempt(student, attempt.getId(), auto);
            JOptionPane.showMessageDialog(this,
                    auto ? "Time is up! Your examination was submitted and evaluated automatically."
                         : "Your examination has been submitted and evaluated!",
                    "Submission Complete", JOptionPane.INFORMATION_MESSAGE);
            dispose();
            onSubmitted.accept(resultId);
        } catch (Exception ex) {
            locked = false;
            submitBtn.setEnabled(true);
            Theme.showError(this, ex);
        }
    }
}
