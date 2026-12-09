package ui;

import Model.User;
import dao.UserDAO;
import util.DateTimeUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.function.Consumer;

public class ProfilePanel extends JPanel {
    private final UserDAO userDAO = new UserDAO();

    public ProfilePanel(User currentUser, Consumer<User> onProfileUpdated, Runnable onToast) {
        setLayout(new BorderLayout(0, 16));
        setOpaque(false);

        add(Theme.pageHeader("My Profile", "Manage your account details and update your password."), BorderLayout.NORTH);

        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.insets = new Insets(0, 0, 16, 16);

        // Left Identity Card
        Theme.CardPanel idCard = new Theme.CardPanel();
        idCard.setLayout(new BoxLayout(idCard, BoxLayout.Y_AXIS));
        JLabel nameLbl = new JLabel(currentUser.getName());
        nameLbl.setFont(Theme.FONT_H2);
        nameLbl.setForeground(Theme.INK);
        JLabel emailLbl = new JLabel(currentUser.getEmail());
        emailLbl.setFont(Theme.FONT_BODY);
        emailLbl.setForeground(Theme.MUTED);
        JLabel roleBadge = Theme.badge(currentUser.getRoleLabel(), Theme.PRIMARY_SOFT, Theme.PRIMARY);

        idCard.add(nameLbl);
        idCard.add(Box.createVerticalStrut(4));
        idCard.add(emailLbl);
        idCard.add(Box.createVerticalStrut(10));
        idCard.add(roleBadge);
        idCard.add(Box.createVerticalStrut(16));
        idCard.add(new JSeparator());
        idCard.add(Box.createVerticalStrut(12));
        idCard.add(metaRow("User ID", "#" + currentUser.getId()));
        idCard.add(Box.createVerticalStrut(8));
        idCard.add(metaRow("Status", currentUser.getStatus()));
        idCard.add(Box.createVerticalStrut(8));
        idCard.add(metaRow("Member since", DateTimeUtil.formatDate(currentUser.getCreatedAt())));
        idCard.add(Box.createVerticalGlue());

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0.35; gbc.weighty = 1.0;
        content.add(idCard, gbc);

        // Right Column: Edit Name + Change Password
        JPanel rightCol = new JPanel();
        rightCol.setOpaque(false);
        rightCol.setLayout(new BoxLayout(rightCol, BoxLayout.Y_AXIS));

        // Account details card
        Theme.CardPanel nameCard = new Theme.CardPanel();
        nameCard.setLayout(new BoxLayout(nameCard, BoxLayout.Y_AXIS));
        JLabel h1 = new JLabel("Account Details");
        h1.setFont(Theme.FONT_H2);
        h1.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField nameField = new JTextField(currentUser.getName());
        Theme.styleTextField(nameField);
        nameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        nameField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField emailField = new JTextField(currentUser.getEmail());
        Theme.styleTextField(emailField);
        emailField.setEditable(false);
        emailField.setBackground(Theme.CANVAS);
        emailField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        emailField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton saveNameBtn = Theme.primaryButton("Save Changes");
        saveNameBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        saveNameBtn.addActionListener(e -> {
            try {
                User updated = userDAO.updateProfile(currentUser.getId(), nameField.getText());
                nameLbl.setText(updated.getName());
                onProfileUpdated.accept(updated);
                JOptionPane.showMessageDialog(this, "Profile name updated successfully.", "Saved", JOptionPane.INFORMATION_MESSAGE);
                onToast.run();
            } catch (Exception ex) {
                Theme.showError(this, ex);
            }
        });

        nameCard.add(h1);
        nameCard.add(Box.createVerticalStrut(12));
        nameCard.add(fieldLabel("Full name"));
        nameCard.add(Box.createVerticalStrut(4));
        nameCard.add(nameField);
        nameCard.add(Box.createVerticalStrut(10));
        nameCard.add(fieldLabel("Email (managed by administrator)"));
        nameCard.add(Box.createVerticalStrut(4));
        nameCard.add(emailField);
        nameCard.add(Box.createVerticalStrut(14));
        nameCard.add(saveNameBtn);

        // Password card
        Theme.CardPanel pwCard = new Theme.CardPanel();
        pwCard.setLayout(new BoxLayout(pwCard, BoxLayout.Y_AXIS));
        JLabel h2 = new JLabel("Change Password");
        h2.setFont(Theme.FONT_H2);
        h2.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPasswordField curPw = new JPasswordField();
        JPasswordField newPw = new JPasswordField();
        JPasswordField cfmPw = new JPasswordField();
        for (JPasswordField pf : new JPasswordField[]{curPw, newPw, cfmPw}) {
            Theme.styleTextField(pf);
            pf.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
            pf.setAlignmentX(Component.LEFT_ALIGNMENT);
        }

        JButton changePwBtn = Theme.secondaryButton("Update Password");
        changePwBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        changePwBtn.addActionListener(e -> {
            String cp = new String(curPw.getPassword());
            String np = new String(newPw.getPassword());
            String cf = new String(cfmPw.getPassword());
            if (!np.equals(cf)) {
                JOptionPane.showMessageDialog(this, "New password and confirmation do not match.", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                userDAO.changePassword(currentUser.getId(), cp, np);
                curPw.setText(""); newPw.setText(""); cfmPw.setText("");
                JOptionPane.showMessageDialog(this, "Password updated successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                Theme.showError(this, ex);
            }
        });

        pwCard.add(h2);
        pwCard.add(Box.createVerticalStrut(12));
        pwCard.add(fieldLabel("Current password"));
        pwCard.add(Box.createVerticalStrut(4));
        pwCard.add(curPw);
        pwCard.add(Box.createVerticalStrut(10));
        pwCard.add(fieldLabel("New password (8+ chars with letter & number)"));
        pwCard.add(Box.createVerticalStrut(4));
        pwCard.add(newPw);
        pwCard.add(Box.createVerticalStrut(10));
        pwCard.add(fieldLabel("Confirm new password"));
        pwCard.add(Box.createVerticalStrut(4));
        pwCard.add(cfmPw);
        pwCard.add(Box.createVerticalStrut(14));
        pwCard.add(changePwBtn);

        rightCol.add(nameCard);
        rightCol.add(Box.createVerticalStrut(16));
        rightCol.add(pwCard);

        gbc.gridx = 1; gbc.gridy = 0; gbc.weightx = 0.65; gbc.insets = new Insets(0, 0, 16, 0);
        content.add(rightCol, gbc);

        add(content, BorderLayout.CENTER);
    }

    private JLabel fieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.FONT_SMALL_BOLD);
        l.setForeground(Theme.MUTED);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private JPanel metaRow(String k, String v) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel lk = new JLabel(k);
        lk.setFont(Theme.FONT_SMALL);
        lk.setForeground(Theme.MUTED);
        JLabel lv = new JLabel(v);
        lv.setFont(Theme.FONT_SMALL_BOLD);
        lv.setForeground(Theme.INK);
        p.add(lk, BorderLayout.WEST);
        p.add(lv, BorderLayout.EAST);
        return p;
    }
}
