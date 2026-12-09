package ui;

import Model.Attempt;
import Model.Exam;
import Model.Question;
import Model.User;
import dao.AttemptResultDAO;
import dao.QuestionDAO;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MainFrame extends JFrame {
    private User currentUser;
    private final JPanel rootCards = new JPanel(new CardLayout());
    private final LoginPanel loginPanel;

    private final JPanel appShell = new JPanel(new BorderLayout());
    private final JPanel sidebarNav = new JPanel();
    private final JPanel contentArea = new JPanel(new BorderLayout());
    private final JLabel topUserLabel = new JLabel();
    private final JLabel topRoleBadgeHolder = new JLabel();
    private final Map<String, Theme.RoundedButton> navButtons = new LinkedHashMap<>();
    private String activeRoute = "";

    public MainFrame() {
        super("ExamEase - Online Examination & Evaluation System (Java Swing + SQLite)");
        setSize(1280, 800);
        setMinimumSize(new Dimension(1024, 680));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        loginPanel = new LoginPanel(this::onAuthenticated);
        buildAppShell();

        rootCards.add(loginPanel, "LOGIN");
        rootCards.add(appShell, "APP");
        setContentPane(rootCards);
        showLogin();
    }

    private void buildAppShell() {
        // Left Sidebar
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(235, 0));
        sidebar.setBackground(Theme.SURFACE);
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.LINE));

        JPanel brandBox = new JPanel(new BorderLayout());
        brandBox.setOpaque(false);
        brandBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.LINE),
                new EmptyBorder(16, 18, 16, 18)
        ));
        JLabel brandTitle = new JLabel("ExamEase");
        brandTitle.setFont(new Font(Theme.FONT_FAMILY, Font.BOLD, 20));
        brandTitle.setForeground(Theme.PRIMARY);
        JLabel brandSub = new JLabel("Java Swing + SQLite");
        brandSub.setFont(new Font(Theme.FONT_FAMILY, Font.PLAIN, 11));
        brandSub.setForeground(Theme.MUTED);
        JPanel bStack = new JPanel();
        bStack.setOpaque(false);
        bStack.setLayout(new BoxLayout(bStack, BoxLayout.Y_AXIS));
        bStack.add(brandTitle);
        bStack.add(brandSub);
        brandBox.add(bStack, BorderLayout.CENTER);

        sidebarNav.setOpaque(false);
        sidebarNav.setLayout(new BoxLayout(sidebarNav, BoxLayout.Y_AXIS));
        sidebarNav.setBorder(new EmptyBorder(14, 12, 14, 12));

        JPanel signOutWrap = new JPanel(new BorderLayout());
        signOutWrap.setOpaque(false);
        signOutWrap.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.LINE),
                new EmptyBorder(12, 12, 12, 12)
        ));
        JButton logoutBtn = Theme.dangerOutlineButton("Sign Out");
        logoutBtn.addActionListener(e -> signOut());
        signOutWrap.add(logoutBtn, BorderLayout.CENTER);

        sidebar.add(brandBox, BorderLayout.NORTH);
        sidebar.add(sidebarNav, BorderLayout.CENTER);
        sidebar.add(signOutWrap, BorderLayout.SOUTH);

        // Right Column (Topbar + Content)
        JPanel rightCol = new JPanel(new BorderLayout());
        rightCol.setBackground(Theme.CANVAS);

        JPanel topbar = new JPanel(new BorderLayout());
        topbar.setBackground(Theme.SURFACE);
        topbar.setPreferredSize(new Dimension(0, 56));
        topbar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.LINE),
                new EmptyBorder(8, 22, 8, 22)
        ));

        JLabel dbTag = Theme.badge("Connected: SQLite", Theme.SUCCESS_SOFT, Theme.SUCCESS_INK);
        JPanel userRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        userRight.setOpaque(false);
        topUserLabel.setFont(Theme.FONT_BODY_BOLD);
        topUserLabel.setForeground(Theme.INK);
        topRoleBadgeHolder.setFont(Theme.FONT_SMALL_BOLD);
        topRoleBadgeHolder.setForeground(Theme.PRIMARY);
        userRight.add(topUserLabel);
        userRight.add(topRoleBadgeHolder);

        topbar.add(dbTag, BorderLayout.WEST);
        topbar.add(userRight, BorderLayout.EAST);

        contentArea.setOpaque(false);
        contentArea.setBorder(new EmptyBorder(20, 24, 20, 24));

        rightCol.add(topbar, BorderLayout.NORTH);
        rightCol.add(contentArea, BorderLayout.CENTER);

        appShell.add(sidebar, BorderLayout.WEST);
        appShell.add(rightCol, BorderLayout.CENTER);
    }

    private void onAuthenticated(User user) {
        this.currentUser = user;
        updateTopUserInfo();
        buildRoleNavigation();
        ((CardLayout) rootCards.getLayout()).show(rootCards, "APP");

        switch (user.getRole()) {
            case "ADMIN" -> navigate("ADMIN_DASH");
            case "TEACHER" -> navigate("TEACHER_DASH");
            default -> navigate("STUDENT_DASH");
        }
    }

    private void updateTopUserInfo() {
        topUserLabel.setText(currentUser.getName());
        topRoleBadgeHolder.setText("[" + currentUser.getRoleLabel() + "]");
    }

    private void buildRoleNavigation() {
        sidebarNav.removeAll();
        navButtons.clear();

        JLabel sec = new JLabel(currentUser.getRoleLabel().toUpperCase() + " WORKSPACE");
        sec.setFont(new Font(Theme.FONT_FAMILY, Font.BOLD, 11));
        sec.setForeground(Theme.MUTED);
        sec.setBorder(new EmptyBorder(0, 10, 10, 0));
        sec.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebarNav.add(sec);

        if ("ADMIN".equals(currentUser.getRole())) {
            addNav("ADMIN_DASH", "Dashboard");
            addNav("ADMIN_USERS", "Users");
            addNav("ADMIN_EXAMS", "Examinations");
            addNav("ADMIN_RESULTS", "Results");
        } else if ("TEACHER".equals(currentUser.getRole())) {
            addNav("TEACHER_DASH", "Dashboard");
            addNav("TEACHER_EXAMS", "My Examinations");
            addNav("TEACHER_ATTEMPTS", "Student Attempts");
            addNav("TEACHER_RESULTS", "Results & Analytics");
        } else {
            addNav("STUDENT_DASH", "Dashboard");
            addNav("STUDENT_EXAMS", "Examinations");
            addNav("STUDENT_RESULTS", "My Results");
        }
        addNav("PROFILE", "My Profile");

        sidebarNav.add(Box.createVerticalGlue());
        sidebarNav.revalidate();
        sidebarNav.repaint();
    }

    private void addNav(String key, String label) {
        Theme.RoundedButton btn = new Theme.RoundedButton(label, Theme.SURFACE, Theme.CANVAS, Theme.INK, null);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.addActionListener(e -> navigate(key));
        navButtons.put(key, btn);
        sidebarNav.add(btn);
        sidebarNav.add(Box.createVerticalStrut(4));
    }

    private void highlightNav(String key) {
        activeRoute = key;
        for (Map.Entry<String, Theme.RoundedButton> en : navButtons.entrySet()) {
            boolean active = en.getKey().equals(key);
            if (active) {
                en.getValue().setColors(Theme.PRIMARY_SOFT, Theme.PRIMARY_SOFT, Theme.PRIMARY, null);
            } else {
                en.getValue().setColors(Theme.SURFACE, Theme.CANVAS, Theme.INK, null);
            }
        }
    }

    private void navigate(String route) {
        highlightNav(route);
        JPanel view;
        switch (route) {
            case "ADMIN_DASH" -> view = new AdminDashboardPanel(currentUser,
                    () -> navigate("ADMIN_USERS"), () -> navigate("ADMIN_EXAMS"), () -> navigate("ADMIN_RESULTS"));
            case "ADMIN_USERS" -> view = new AdminUsersPanel(currentUser);
            case "ADMIN_EXAMS" -> view = new AdminExamsPanel(currentUser);
            case "ADMIN_RESULTS" -> view = new AdminResultsPanel(currentUser);

            case "TEACHER_DASH" -> view = new TeacherDashboardPanel(currentUser,
                    () -> navigate("TEACHER_EXAMS"), () -> navigate("TEACHER_ATTEMPTS"), () -> navigate("TEACHER_RESULTS"));
            case "TEACHER_EXAMS" -> view = new TeacherExamsPanel(currentUser, this::openTeacherQuestions);
            case "TEACHER_ATTEMPTS" -> view = new TeacherAttemptsPanel(currentUser);
            case "TEACHER_RESULTS" -> view = new TeacherResultsPanel(currentUser);

            case "STUDENT_DASH" -> view = new StudentDashboardPanel(currentUser,
                    this::launchStudentExam, this::openScorecard,
                    () -> navigate("STUDENT_EXAMS"), () -> navigate("STUDENT_RESULTS"));
            case "STUDENT_EXAMS" -> view = new StudentExamsPanel(currentUser, this::launchStudentExam, this::openScorecard);
            case "STUDENT_RESULTS" -> view = new StudentResultsPanel(currentUser, this::openScorecard);

            default -> view = new ProfilePanel(currentUser, updated -> {
                this.currentUser = updated;
                updateTopUserInfo();
            }, () -> {});
        }
        setContentView(view);
    }

    private void openTeacherQuestions(Exam exam) {
        highlightNav("TEACHER_EXAMS");
        setContentView(new TeacherQuestionsPanel(currentUser, exam.getId(), () -> navigate("TEACHER_EXAMS")));
    }

    private void launchStudentExam(Exam exam) {
        ExamInstructionsDialog dlg = new ExamInstructionsDialog(this, exam);
        dlg.setVisible(true);
        if (!dlg.isConfirmed()) return;

        try {
            Attempt attempt = new AttemptResultDAO().startOrResumeAttempt(currentUser, exam.getId());
            List<Question> qs = new QuestionDAO().getQuestions(exam.getId(), currentUser);
            if (qs.isEmpty()) {
                JOptionPane.showMessageDialog(this, "This examination has no questions.", "Unavailable", JOptionPane.WARNING_MESSAGE);
                return;
            }
            setVisible(false);
            LiveExamFrame liveFrame = new LiveExamFrame(
                    currentUser, attempt, qs,
                    resultId -> {
                        setVisible(true);
                        navigate("STUDENT_RESULTS");
                        openScorecard(resultId);
                    },
                    () -> {
                        setVisible(true);
                        navigate(activeRoute.isEmpty() ? "STUDENT_DASH" : activeRoute);
                    }
            );
            liveFrame.setVisible(true);
        } catch (Exception ex) {
            setVisible(true);
            Theme.showError(this, ex);
            navigate(activeRoute.isEmpty() ? "STUDENT_DASH" : activeRoute);
        }
    }

    private void openScorecard(int resultId) {
        new ScorecardDialog(this, currentUser, resultId).setVisible(true);
    }

    private void setContentView(JPanel panel) {
        contentArea.removeAll();
        contentArea.add(panel, BorderLayout.CENTER);
        contentArea.revalidate();
        contentArea.repaint();
    }

    private void signOut() {
        currentUser = null;
        loginPanel.resetForm();
        showLogin();
    }

    private void showLogin() {
        ((CardLayout) rootCards.getLayout()).show(rootCards, "LOGIN");
    }
}
