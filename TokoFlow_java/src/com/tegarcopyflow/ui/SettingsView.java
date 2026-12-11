package com.tegarcopyflow.ui;

import com.tegarcopyflow.database.DatabaseManager;
import com.tegarcopyflow.model.StoreSettings;
import com.tegarcopyflow.service.SettingsService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class SettingsView extends JPanel {
    private final MainFrame mainFrame;
    private final SettingsService settingsService;

    private JTextField storeNameField;
    private JTextField taglineField;
    private JTextArea addressArea;
    private JTextField phoneField;
    private JTextField receiptFooterField;
    private JComboBox<String> paperSizeCombo;

    public SettingsView(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
        this.settingsService = mainFrame.getSettingsService();

        initUI();
    }

    private void initUI() {
        setLayout(new BorderLayout());
        setBackground(UITheme.COLOR_BG);

        JPanel content = new JPanel(new GridLayout(1, 2, 16, 0));
        content.setBackground(UITheme.COLOR_BG);
        content.setBorder(new EmptyBorder(20, 24, 24, 24));

        // Left Card: Store Profile Form
        JPanel profileCard = UITheme.createCard();
        profileCard.setLayout(new BoxLayout(profileCard, BoxLayout.Y_AXIS));

        JLabel pTitle = new JLabel("Profil & Identitas Toko");
        pTitle.setFont(UITheme.FONT_TITLE);
        JLabel pDesc = new JLabel("Informasi yang tampil di header dan struk bukti transaksi");
        pDesc.setFont(UITheme.FONT_SMALL);
        pDesc.setForeground(UITheme.COLOR_TEXT_MUTED);

        profileCard.add(pTitle);
        profileCard.add(pDesc);
        profileCard.add(Box.createVerticalStrut(14));

        StoreSettings current = settingsService.getSettings();

        storeNameField = new JTextField(current.getName());
        profileCard.add(createFormRow("Nama Toko *", storeNameField));

        taglineField = new JTextField(current.getTagline());
        profileCard.add(createFormRow("Slogan / Deskripsi Singkat", taglineField));

        addressArea = new JTextArea(current.getAddress(), 2, 20);
        addressArea.setFont(UITheme.FONT_REGULAR);
        addressArea.setLineWrap(true);
        addressArea.setWrapStyleWord(true);
        JScrollPane addrScroll = new JScrollPane(addressArea);
        addrScroll.setPreferredSize(new Dimension(Integer.MAX_VALUE, 50));
        profileCard.add(createFormRow("Alamat Toko", addrScroll));

        phoneField = new JTextField(current.getPhone());
        profileCard.add(createFormRow("Nomor WhatsApp / Telp", phoneField));

        receiptFooterField = new JTextField(current.getReceiptFooter());
        profileCard.add(createFormRow("Pesan Footer Struk", receiptFooterField));

        paperSizeCombo = new JComboBox<>(new String[]{ "58 mm (Kasir Mini / 32 Kolom)", "80 mm (Standar POS / 48 Kolom)" });
        paperSizeCombo.setFont(UITheme.FONT_REGULAR);
        if ("80mm".equalsIgnoreCase(current.getPaperSize())) {
            paperSizeCombo.setSelectedIndex(1);
        } else {
            paperSizeCombo.setSelectedIndex(0);
        }
        profileCard.add(createFormRow("Ukuran Kertas Struk Default", paperSizeCombo));
        profileCard.add(Box.createVerticalStrut(12));

        JButton saveBtn = UITheme.createPrimaryButton("💾 Simpan Perubahan Pengaturan");
        saveBtn.addActionListener(e -> handleSaveSettings());
        profileCard.add(saveBtn);

        content.add(profileCard);

        // Right Card: System Info
        JPanel infoCard = UITheme.createCard();
        infoCard.setLayout(new BoxLayout(infoCard, BoxLayout.Y_AXIS));

        JLabel sTitle = new JLabel("Status Sistem & Basis Data");
        sTitle.setFont(UITheme.FONT_TITLE);
        JLabel sDesc = new JLabel("Informasi koneksi dan kesehatan database toko");
        sDesc.setFont(UITheme.FONT_SMALL);
        sDesc.setForeground(UITheme.COLOR_TEXT_MUTED);

        infoCard.add(sTitle);
        infoCard.add(sDesc);
        infoCard.add(Box.createVerticalStrut(16));

        DatabaseManager db = DatabaseManager.getInstance();

        infoCard.add(createInfoRow("Mode Database:", "SQLite Lokal (Embedded JDBC)", UITheme.COLOR_SUCCESS));
        infoCard.add(Box.createVerticalStrut(8));
        infoCard.add(createInfoRow("Lokasi File Database:", db.getDbPath(), UITheme.COLOR_TEXT_MAIN));
        infoCard.add(Box.createVerticalStrut(8));
        infoCard.add(createInfoRow("Metode Alokasi Modal:", "FIFO (First-In, First-Out) Akurat", UITheme.COLOR_PRIMARY));
        infoCard.add(Box.createVerticalStrut(8));
        infoCard.add(createInfoRow("Java Runtime:", System.getProperty("java.version") + " (" + System.getProperty("java.vendor") + ")", UITheme.COLOR_TEXT_MAIN));
        infoCard.add(Box.createVerticalStrut(16));

        // Alert Box
        JPanel alertBox = new JPanel(new BorderLayout(0, 6));
        alertBox.setBackground(new Color(239, 246, 255)); // blue tint
        alertBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(191, 219, 254), 1),
                new EmptyBorder(12, 12, 12, 12)
        ));

        JLabel alertTitle = new JLabel("💡 Info Basis Data & Portabilitas:");
        alertTitle.setFont(UITheme.FONT_BOLD);
        alertTitle.setForeground(UITheme.COLOR_PRIMARY_DARK);

        JLabel alertBody = new JLabel("<html>Aplikasi Tegar CopyFlow Java Desktop ini berjalan 100% mandiri menggunakan SQLite lokal tanpa membutuhkan server web tambahan. Data inventaris, riwayat transaksi kasir, dan perhitungan laba rugi tersimpan aman secara terstruktur.</html>");
        alertBody.setFont(UITheme.FONT_REGULAR);
        alertBody.setForeground(new Color(30, 58, 138));

        alertBox.add(alertTitle, BorderLayout.NORTH);
        alertBox.add(alertBody, BorderLayout.CENTER);
        infoCard.add(alertBox);

        content.add(infoCard);

        add(content, BorderLayout.CENTER);
    }

    private JPanel createFormRow(String label, JComponent comp) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setBackground(Color.WHITE);
        JLabel l = new JLabel(label);
        l.setFont(UITheme.FONT_SMALL_BOLD);
        p.add(l, BorderLayout.NORTH);
        p.add(comp, BorderLayout.CENTER);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));
        return p;
    }

    private JPanel createInfoRow(String label, String value, Color valColor) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Color.WHITE);
        JLabel l = new JLabel(label);
        l.setFont(UITheme.FONT_REGULAR);
        l.setForeground(UITheme.COLOR_TEXT_MUTED);

        JLabel v = new JLabel(value);
        v.setFont(UITheme.FONT_BOLD);
        v.setForeground(valColor);

        p.add(l, BorderLayout.WEST);
        p.add(v, BorderLayout.EAST);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
        return p;
    }

    public void refreshData() {
        StoreSettings s = settingsService.getSettings();
        storeNameField.setText(s.getName());
        taglineField.setText(s.getTagline());
        addressArea.setText(s.getAddress());
        phoneField.setText(s.getPhone());
        receiptFooterField.setText(s.getReceiptFooter());
        if ("80mm".equalsIgnoreCase(s.getPaperSize())) {
            paperSizeCombo.setSelectedIndex(1);
        } else {
            paperSizeCombo.setSelectedIndex(0);
        }
    }

    private void handleSaveSettings() {
        String name = storeNameField.getText().trim();
        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nama toko tidak boleh kosong!", "Validasi", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String paperSize = (paperSizeCombo.getSelectedIndex() == 1) ? "80mm" : "58mm";

        StoreSettings s = new StoreSettings(
                name,
                taglineField.getText().trim(),
                addressArea.getText().trim(),
                phoneField.getText().trim(),
                receiptFooterField.getText().trim(),
                paperSize
        );

        try {
            settingsService.saveSettings(s);
            mainFrame.updateBrandTitle(s.getName());
            JOptionPane.showMessageDialog(this, "Pengaturan identitas toko berhasil disimpan!", "Sukses", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Gagal menyimpan pengaturan: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
