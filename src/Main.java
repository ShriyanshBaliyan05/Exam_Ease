import db.DatabaseConnection;
import ui.MainFrame;
import ui.Theme;

import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}
            Theme.applyGlobalDefaults();

            try {
                DatabaseConnection.initializeAndMigrate();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(null,
                        "Failed to initialize SQLite database:\n" + ex.getMessage(),
                        "Database Error", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }

            MainFrame frame = new MainFrame();
            frame.setVisible(true);
        });
    }
}
