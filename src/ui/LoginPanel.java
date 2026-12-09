package ui;

import Model.User;
import dao.UserDAO;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.function.Consumer;

public class LoginPanel extends JPanel {
    private final UserDAO userDAO = new UserDAO();
    private final Consumer<User> onLoginSuccess;
    private final JTextField emailField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JLabel errorLabel = new JLabel(" ");
    private boolean showPw = false;

    public LoginPanel(Consumer<User> onLoginSuccess) {
        this.onLoginSuccess = onLoginSuccess;
        setLayout(new GridLayout(1, 2));
        setBackground(Theme.SURFACE);

        // Left Brand Panel
        JPanel brand = new JPanel(new BorderLayout());
        brand.setBackground(Theme.PRIMARY);
        brand.setBorder(new EmptyBorder(48, 48, 48, 48));

        JPanel brandTop = new JPanel();
        brandTop.setOpaque(false);
        brandTop.setLayout(new BoxLayout(brandTop, BoxLayout.Y_AXIS));
        JLabel logo = new JLabel("ExamEase");
        logo.setFont(new Font(Theme.FONT_FAMILY, Font.BOLD, 28));
        logo.setForeground(Color.WHITE);
        JLabel sub = new JLabel("Online Examination & Evaluation System");
        sub.setFont(Theme.FONT_BODY);
        sub.setForeground(new Color(205, 220, 245));
        brandTop.add(logo);
        brandTop.add(Box.createVerticalStrut(4));
        brandTop.add(sub);

        JPanel brandCenter = new JPanel();
        brandCenter.setOpaque(false);
        brandCenter.setLayout(new BoxLayout(brandCenter, BoxLayout.Y_AXIS));
        JLabel hero = new JLabel("<html><div style='width:320px'>Conduct examinations with clarity and confidence.</div></html>");
        hero.setFont(new Font(Theme.FONT_FAMILY, Font.BOLD, 30));
        hero.setForeground(Color.WHITE);
        brandCenter.add(hero);
        brandCenter.add(Box.createVerticalStrut(24));
        for (String bullet : new String[]{
                "•  Separate workspaces for Admin, Teacher & Student",
                "•  Live timed examinations with autosave & auto-submit",
                "•  Instant server-side evaluation, charts & scorecards",
                "•  100% Pure Java Swing + SQLite persistent storage"
        }) {
            JLabel b = new JLabel(bullet);
            b.setFont(new Font(Theme.FONT_FAMILY, Font.PLAIN, 14));
            b.setForeground(new Color(225, 235, 250));
            b.setBorder(new EmptyBorder(6, 0, 6, 0));
            brandCenter.add(b);
        }

        JLabel footer = new JLabel("Object Oriented Techniques • Java Swing + SQLite");
        footer.setFont(Theme.FONT_SMALL);
        footer.setForeground(new Color(180, 200, 232));

        brand.add(brandTop, BorderLayout.NORTH);
        brand.add(brandCenter, BorderLayout.CENTER);
        brand.add(footer, BorderLayout.SOUTH);

        // Right Form Panel
        JPanel formOuter = new JPanel(new GridBagLayout());
        formOuter.setBackground(Theme.SURFACE);

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setPreferredSize(new Dimension(380, 490));

        JLabel welcome = new JLabel("Welcome back");
        welcome.setFont(new Font(Theme.FONT_FAMILY, Font.BOLD, 26));
        welcome.setForeground(Theme.INK);
        welcome.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel desc = new JLabel("Sign in to your SQLite-backed ExamEase workspace.");
        desc.setFont(Theme.FONT_BODY);
        desc.setForeground(Theme.MUTED);
        desc.setAlignmentX(Component.LEFT_ALIGNMENT);

        errorLabel.setFont(Theme.FONT_SMALL_BOLD);
        errorLabel.setForeground(Theme.DANGER_INK);
        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel emailLbl = new JLabel("Email address");
        emailLbl.setFont(Theme.FONT_BODY_BOLD);
        emailLbl.setForeground(Theme.INK);
        emailLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        Theme.styleTextField(emailField);
        emailField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        emailField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel pwLbl = new JLabel("Password");
        pwLbl.setFont(Theme.FONT_BODY_BOLD);
        pwLbl.setForeground(Theme.INK);
        pwLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel pwRow = new JPanel(new BorderLayout(6, 0));
        pwRow.setOpaque(false);
        pwRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        pwRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        Theme.styleTextField(passwordField);
        char defaultEcho = passwordField.getEchoChar();
        JButton togglePw = Theme.secondaryButton("Show");
        togglePw.setPreferredSize(new Dimension(74, 38));
        togglePw.addActionListener(e -> {
            showPw = !showPw;
            passwordField.setEchoChar(showPw ? (char) 0 : defaultEcho);
            togglePw.setText(showPw ? "Hide" : "Show");
        });
        pwRow.add(passwordField, BorderLayout.CENTER);
        pwRow.add(togglePw, BorderLayout.EAST);

        JButton signInBtn = Theme.primaryButton("Sign in");
        signInBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        signInBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        signInBtn.addActionListener(e -> doLogin());
        passwordField.addActionListener(e -> doLogin());

        // Quick demo login box (real SQLite accounts!)
        JPanel quickBox = new JPanel();
        quickBox.setLayout(new BoxLayout(quickBox, BoxLayout.Y_AXIS));
        quickBox.setBackground(Theme.PRIMARY_SOFT);
        quickBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(195, 212, 238), 1, true),
                new EmptyBorder(12, 14, 12, 14)
        ));
        quickBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        quickBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 130));

        JLabel qTitle = new JLabel("Quick Sign-In (SQLite Accounts • Password: Demo@1234)");
        qTitle.setFont(Theme.FONT_SMALL_BOLD);
        qTitle.setForeground(Theme.PRIMARY);
        qTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel qBtns = new JPanel(new GridLayout(1, 3, 8, 0));
        qBtns.setOpaque(false);
        qBtns.setAlignmentX(Component.LEFT_ALIGNMENT);
        qBtns.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));

        JButton bAdmin = Theme.secondaryButton("Admin");
        bAdmin.addActionListener(e -> quickFill("admin@example.com"));
        JButton bTeacher = Theme.secondaryButton("Teacher");
        bTeacher.addActionListener(e -> quickFill("teacher@example.com"));
        JButton bStudent = Theme.secondaryButton("Student");
        bStudent.addActionListener(e -> quickFill("student@example.com"));
        qBtns.add(bAdmin);
        qBtns.add(bTeacher);
        qBtns.add(bStudent);

        JLabel qHint = new JLabel("Authenticates directly against data/online_exam.db");
        qHint.setFont(new Font(Theme.FONT_FAMILY, Font.PLAIN, 11));
        qHint.setForeground(Theme.MUTED);
        qHint.setAlignmentX(Component.LEFT_ALIGNMENT);

        quickBox.add(qTitle);
        quickBox.add(Box.createVerticalStrut(8));
        quickBox.add(qBtns);
        quickBox.add(Box.createVerticalStrut(6));
        quickBox.add(qHint);

        form.add(welcome);
        form.add(Box.createVerticalStrut(6));
        form.add(desc);
        form.add(Box.createVerticalStrut(16));
        form.add(errorLabel);
        form.add(Box.createVerticalStrut(8));
        form.add(emailLbl);
        form.add(Box.createVerticalStrut(6));
        form.add(emailField);
        form.add(Box.createVerticalStrut(14));
        form.add(pwLbl);
        form.add(Box.createVerticalStrut(6));
        form.add(pwRow);
        form.add(Box.createVerticalStrut(20));
        form.add(signInBtn);
        form.add(Box.createVerticalStrut(24));
        form.add(quickBox);

        formOuter.add(form);

        add(brand);
        add(formOuter);
    }

    private void quickFill(String email) {
        emailField.setText(email);
        passwordField.setText("Demo@1234");
        doLogin();
    }

    private void doLogin() {
        errorLabel.setText(" ");
        String email = emailField.getText().trim();
        String pw = new String(passwordField.getPassword());
        if (email.isEmpty()) { errorLabel.setText("Please enter your email address."); return; }
        if (pw.isEmpty()) { errorLabel.setText("Please enter your password."); return; }
        try {
            User user = userDAO.login(email, pw);
            passwordField.setText("");
            onLoginSuccess.accept(user);
        } catch (Exception ex) {
            errorLabel.setText(ex.getMessage());
        }
    }

    public void resetForm() {
        errorLabel.setText(" ");
        passwordField.setText("");
    }
}
