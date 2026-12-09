package ui;

import Model.Exam;
import Model.User;
import dao.ExamDAO;
import util.DateTimeUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class StudentExamsPanel extends JPanel {
    private final User student;
    private final Consumer<Exam> onStartExam;
    private final Consumer<Integer> onOpenScorecard;
    private final ExamDAO examDAO = new ExamDAO();

    private final JTextField searchField = new JTextField(20);
    private final JComboBox<String> filterBox = new JComboBox<>(new String[]{"ALL", "AVAILABLE", "IN_PROGRESS", "COMPLETED"});
    private final JPanel cardsContainer = new JPanel(new GridLayout(0, 3, 14, 14));
    private List<Exam> allExams = new ArrayList<>();

    public StudentExamsPanel(User student, Consumer<Exam> onStartExam, Consumer<Integer> onOpenScorecard) {
        this.student = student;
        this.onStartExam = onStartExam;
        this.onOpenScorecard = onOpenScorecard;
        setLayout(new BorderLayout(0, 14));
        setOpaque(false);

        JButton refreshBtn = Theme.secondaryButton("Refresh");
        refreshBtn.addActionListener(e -> reload());

        add(Theme.pageHeader("Examinations",
                "Published examinations available to you, plus examinations you have completed.",
                refreshBtn), BorderLayout.NORTH);

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        toolbar.setOpaque(false);
        Theme.styleTextField(searchField);
        toolbar.add(new JLabel("Search:"));
        toolbar.add(searchField);
        toolbar.add(new JLabel("Filter:"));
        toolbar.add(filterBox);

        cardsContainer.setOpaque(false);
        JPanel cardsWrapper = new JPanel(new BorderLayout());
        cardsWrapper.setOpaque(false);
        cardsWrapper.setBorder(new EmptyBorder(4, 2, 12, 2));
        cardsWrapper.add(cardsContainer, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(cardsWrapper);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);
        center.add(toolbar, BorderLayout.NORTH);
        center.add(scroll, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { renderCards(); }
            @Override public void removeUpdate(DocumentEvent e) { renderCards(); }
            @Override public void changedUpdate(DocumentEvent e) { renderCards(); }
        });
        filterBox.addActionListener(e -> renderCards());

        reload();
    }

    public void reload() {
        try {
            allExams = examDAO.getExams(student);
            renderCards();
        } catch (Exception ex) {
            Theme.showError(this, ex);
        }
    }

    private void renderCards() {
        cardsContainer.removeAll();
        String q = searchField.getText().trim().toLowerCase();
        String f = (String) filterBox.getSelectedItem();

        int added = 0;
        for (Exam exam : allExams) {
            boolean mq = q.isEmpty() || exam.getTitle().toLowerCase().contains(q) || exam.getTeacherName().toLowerCase().contains(q);
            boolean mf = "ALL".equals(f) || exam.getStudentStateKey().equals(f);
            if (mq && mf) {
                cardsContainer.add(createExamCard(exam, onStartExam, onOpenScorecard));
                added++;
            }
        }
        if (added == 0) {
            cardsContainer.setLayout(new BorderLayout());
            Theme.CardPanel empty = new Theme.CardPanel(new BorderLayout());
            JLabel lbl = new JLabel("No examinations match your filter.");
            lbl.setForeground(Theme.MUTED);
            empty.add(lbl, BorderLayout.CENTER);
            cardsContainer.add(empty, BorderLayout.CENTER);
        } else {
            cardsContainer.setLayout(new GridLayout(0, 3, 14, 14));
        }
        cardsContainer.revalidate();
        cardsContainer.repaint();
    }

    public static JPanel createExamCard(Exam exam, Consumer<Exam> onStartExam, Consumer<Integer> onOpenScorecard) {
        Theme.CardPanel card = new Theme.CardPanel(new BorderLayout(0, 10));
        card.setPreferredSize(new Dimension(280, 225));

        JPanel top = new JPanel(new BorderLayout(8, 0));
        top.setOpaque(false);
        JLabel title = new JLabel("<html><b>" + exam.getTitle() + "</b></html>");
        title.setFont(Theme.FONT_H3);
        title.setForeground(Theme.INK);
        String stateKey = exam.getStudentStateKey();
        top.add(title, BorderLayout.CENTER);
        top.add(Theme.statusBadge(stateKey), BorderLayout.EAST);

        JPanel mid = new JPanel();
        mid.setOpaque(false);
        mid.setLayout(new BoxLayout(mid, BoxLayout.Y_AXIS));
        JLabel teacher = new JLabel("By " + exam.getTeacherName());
        teacher.setFont(Theme.FONT_SMALL);
        teacher.setForeground(Theme.MUTED);

        String descText = exam.getDescription() != null && !exam.getDescription().isBlank()
                ? exam.getDescription() : "No description provided.";
        if (descText.length() > 92) descText = descText.substring(0, 89) + "...";
        JLabel desc = new JLabel("<html><div style='width:230px'>" + descText + "</div></html>");
        desc.setFont(Theme.FONT_SMALL);
        desc.setForeground(Theme.INK);

        JPanel stats = new JPanel(new GridLayout(1, 3, 6, 0));
        stats.setOpaque(false);
        stats.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 1, 0, Theme.LINE),
                new EmptyBorder(6, 0, 6, 0)
        ));
        stats.add(miniStat("Duration", DateTimeUtil.formatDuration(exam.getDurationMinutes())));
        stats.add(miniStat("Marks", String.valueOf(exam.getTotalMarks())));
        stats.add(miniStat("Questions", String.valueOf(exam.getQuestionCount())));

        mid.add(teacher);
        mid.add(Box.createVerticalStrut(6));
        mid.add(desc);
        mid.add(Box.createVerticalStrut(10));
        mid.add(stats);

        JButton actionBtn;
        if ("IN_PROGRESS".equals(stateKey)) {
            actionBtn = Theme.primaryButton("Resume Examination");
            actionBtn.addActionListener(e -> onStartExam.accept(exam));
        } else if ("COMPLETED".equals(stateKey)) {
            actionBtn = Theme.secondaryButton("View Scorecard");
            actionBtn.addActionListener(e -> {
                if (exam.getMyResultId() != null) onOpenScorecard.accept(exam.getMyResultId());
            });
        } else if ("AVAILABLE".equals(stateKey)) {
            actionBtn = Theme.primaryButton("Start Examination");
            actionBtn.addActionListener(e -> onStartExam.accept(exam));
        } else {
            actionBtn = Theme.secondaryButton(stateKey);
            actionBtn.setEnabled(false);
        }

        card.add(top, BorderLayout.NORTH);
        card.add(mid, BorderLayout.CENTER);
        card.add(actionBtn, BorderLayout.SOUTH);
        return card;
    }

    private static JPanel miniStat(String k, String v) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JLabel lk = new JLabel(k);
        lk.setFont(new Font(Theme.FONT_FAMILY, Font.PLAIN, 10));
        lk.setForeground(Theme.MUTED);
        lk.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel lv = new JLabel(v);
        lv.setFont(Theme.FONT_SMALL_BOLD);
        lv.setForeground(Theme.INK);
        lv.setAlignmentX(Component.CENTER_ALIGNMENT);
        p.add(lk);
        p.add(lv);
        return p;
    }
}
