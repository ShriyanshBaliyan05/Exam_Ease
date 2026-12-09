package ui;

import Model.User;
import dao.UserDAO;
import util.DateTimeUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class AdminUsersPanel extends JPanel {
    private final User admin;
    private final UserDAO userDAO = new UserDAO();
    private final JTextField searchField = new JTextField(18);
    private final JComboBox<String> roleFilter = new JComboBox<>(new String[]{"ALL", "ADMIN", "TEACHER", "STUDENT"});
    private final JComboBox<String> statusFilter = new JComboBox<>(new String[]{"ALL", "ACTIVE", "INACTIVE"});
    private final DefaultTableModel model;
    private final JTable table;
    private List<User> allUsers = new ArrayList<>();
    private List<User> filtered = new ArrayList<>();

    public AdminUsersPanel(User admin) {
        this.admin = admin;
        setLayout(new BorderLayout(0, 14));
        setOpaque(false);

        JButton addBtn = Theme.primaryButton("+ Add User");
        addBtn.addActionListener(e -> openUserDialog(null));
        JButton editBtn = Theme.secondaryButton("Edit Selected");
        editBtn.addActionListener(e -> {
            User u = selectedUser();
            if (u != null) openUserDialog(u);
        });
        JButton toggleBtn = Theme.dangerOutlineButton("Deactivate / Reactivate");
        toggleBtn.addActionListener(e -> toggleStatus());

        add(Theme.pageHeader("User Management",
                "Create accounts, assign roles, and activate or deactivate users.",
                addBtn, editBtn, toggleBtn), BorderLayout.NORTH);

        Theme.CardPanel card = new Theme.CardPanel(new BorderLayout(0, 12));

        // Filter bar
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filters.setOpaque(false);
        Theme.styleTextField(searchField);
        searchField.setToolTipText("Search by name or email");
        filters.add(new JLabel("Search:"));
        filters.add(searchField);
        filters.add(new JLabel("Role:"));
        filters.add(roleFilter);
        filters.add(new JLabel("Status:"));
        filters.add(statusFilter);
        JButton refreshBtn = Theme.secondaryButton("Refresh");
        refreshBtn.addActionListener(e -> reload());
        filters.add(refreshBtn);

        model = new DefaultTableModel(new String[]{"ID", "Name", "Email", "Role", "Status", "Registered"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        Theme.styleTable(table);
        table.getColumnModel().getColumn(0).setMaxWidth(55);

        card.add(filters, BorderLayout.NORTH);
        card.add(Theme.cleanScrollPane(table), BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void removeUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });
        roleFilter.addActionListener(e -> applyFilter());
        statusFilter.addActionListener(e -> applyFilter());

        reload();
    }

    public void reload() {
        try {
            allUsers = userDAO.getAllUsers(admin);
            applyFilter();
        } catch (Exception ex) {
            Theme.showError(this, ex);
        }
    }

    private void applyFilter() {
        String q = searchField.getText().trim().toLowerCase();
        String r = (String) roleFilter.getSelectedItem();
        String s = (String) statusFilter.getSelectedItem();
        filtered = new ArrayList<>();
        model.setRowCount(0);
        for (User u : allUsers) {
            boolean matchQ = q.isEmpty() || u.getName().toLowerCase().contains(q) || u.getEmail().toLowerCase().contains(q);
            boolean matchR = "ALL".equals(r) || u.getRole().equals(r);
            boolean matchS = "ALL".equals(s) || u.getStatus().equals(s);
            if (matchQ && matchR && matchS) {
                filtered.add(u);
                model.addRow(new Object[]{
                        "#" + u.getId(),
                        u.getName(),
                        u.getEmail(),
                        u.getRoleLabel(),
                        u.getStatus(),
                        DateTimeUtil.formatDate(u.getCreatedAt())
                });
            }
        }
    }

    private User selectedUser() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= filtered.size()) {
            JOptionPane.showMessageDialog(this, "Please select a user from the table first.", "No Selection", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        return filtered.get(row);
    }

    private void toggleStatus() {
        User u = selectedUser();
        if (u == null) return;
        String nextStatus = "ACTIVE".equals(u.getStatus()) ? "INACTIVE" : "ACTIVE";
        String action = "ACTIVE".equals(nextStatus) ? "Reactivate" : "Deactivate";
        int ans = JOptionPane.showConfirmDialog(this,
                action + " user " + u.getName() + " (" + u.getEmail() + ")?",
                action + " User", JOptionPane.YES_NO_OPTION);
        if (ans != JOptionPane.YES_OPTION) return;
        try {
            userDAO.setUserStatus(admin, u.getId(), nextStatus);
            reload();
        } catch (Exception ex) {
            Theme.showError(this, ex);
        }
    }

    private void openUserDialog(User editing) {
        JDialog dlg = new JDialog(SwingUtilities.getWindowAncestor(this),
                editing == null ? "Add New User" : "Edit User #" + editing.getId(),
                Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(440, 420);
        dlg.setLocationRelativeTo(this);

        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(Theme.SURFACE);
        p.setBorder(new EmptyBorder(18, 22, 18, 22));

        JTextField nameF = new JTextField(editing != null ? editing.getName() : "");
        JTextField emailF = new JTextField(editing != null ? editing.getEmail() : "");
        JComboBox<String> roleC = new JComboBox<>(new String[]{"STUDENT", "TEACHER", "ADMIN"});
        JComboBox<String> statC = new JComboBox<>(new String[]{"ACTIVE", "INACTIVE"});
        if (editing != null) {
            roleC.setSelectedItem(editing.getRole());
            statC.setSelectedItem(editing.getStatus());
        }
        JPasswordField pwF = new JPasswordField();
        Theme.styleTextField(nameF);
        Theme.styleTextField(emailF);
        Theme.styleTextField(pwF);

        for (JComponent c : new JComponent[]{nameF, emailF, roleC, statC, pwF}) {
            c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
        }

        p.add(lbl("Full Name *")); p.add(nameF); p.add(Box.createVerticalStrut(10));
        p.add(lbl("Email Address *")); p.add(emailF); p.add(Box.createVerticalStrut(10));
        p.add(lbl("Role *")); p.add(roleC); p.add(Box.createVerticalStrut(10));
        p.add(lbl("Account Status *")); p.add(statC); p.add(Box.createVerticalStrut(10));
        p.add(lbl(editing == null ? "Password * (8+ chars, letter & digit)" : "New Password (leave blank to keep current)"));
        p.add(pwF); p.add(Box.createVerticalStrut(18));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        btns.setAlignmentX(Component.LEFT_ALIGNMENT);
        JButton cancel = Theme.secondaryButton("Cancel");
        cancel.addActionListener(e -> dlg.dispose());
        JButton save = Theme.primaryButton(editing == null ? "Create User" : "Save Changes");
        save.addActionListener(e -> {
            try {
                if (editing == null) {
                    userDAO.createUser(admin, nameF.getText(), emailF.getText(),
                            new String(pwF.getPassword()), (String) roleC.getSelectedItem(), (String) statC.getSelectedItem());
                } else {
                    userDAO.updateUser(admin, editing.getId(), nameF.getText(), emailF.getText(),
                            (String) roleC.getSelectedItem(), (String) statC.getSelectedItem(), new String(pwF.getPassword()));
                }
                dlg.dispose();
                reload();
            } catch (Exception ex) {
                Theme.showError(dlg, ex);
            }
        });
        btns.add(cancel);
        btns.add(save);
        p.add(btns);

        dlg.setContentPane(p);
        dlg.setVisible(true);
    }

    private JLabel lbl(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.FONT_SMALL_BOLD);
        l.setForeground(Theme.MUTED);
        l.setBorder(new EmptyBorder(0, 0, 4, 0));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }
}
