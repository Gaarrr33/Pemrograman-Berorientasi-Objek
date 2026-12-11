package com.tegarcopyflow;

import com.tegarcopyflow.database.DatabaseManager;
import com.tegarcopyflow.ui.MainFrame;

import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        // CLI quick test arguments if running headless or verifying
        if (args.length > 0 && "--test".equals(args[0])) {
            System.out.println("Memulai self-test Tegar CopyFlow Java...");
            DatabaseManager db = DatabaseManager.getInstance();
            System.out.println("Status database: OK (" + db.getDbPath() + ")");
            System.exit(0);
            return;
        }

        // Set modern Look and Feel
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignored) {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored2) {}
        }

        // Initialize Database on startup
        SwingUtilities.invokeLater(() -> {
            try {
                DatabaseManager.getInstance();
                MainFrame frame = new MainFrame();
                frame.setVisible(true);
            } catch (Exception e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(null,
                        "Terjadi kesalahan saat memulai aplikasi:\n" + e.getMessage(),
                        "Error Inisialisasi", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
