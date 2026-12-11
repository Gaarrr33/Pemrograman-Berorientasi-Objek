package com.tegarcopyflow.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class UITheme {
    // Brand Colors
    public static final Color COLOR_PRIMARY = new Color(37, 99, 235);       // #2563eb
    public static final Color COLOR_PRIMARY_DARK = new Color(29, 78, 216);  // #1d4ed8
    public static final Color COLOR_PRIMARY_LIGHT = new Color(239, 246, 255); // #eff6ff

    public static final Color COLOR_SIDEBAR = new Color(15, 23, 42);        // #0f172a
    public static final Color COLOR_SIDEBAR_CARD = new Color(30, 41, 59);   // #1e293b
    public static final Color COLOR_SIDEBAR_ACTIVE = new Color(37, 99, 235); // #2563eb
    public static final Color COLOR_SIDEBAR_TEXT = new Color(226, 232, 240); // #e2e8f0
    public static final Color COLOR_SIDEBAR_MUTED = new Color(148, 163, 184); // #94a3b8

    public static final Color COLOR_BG = new Color(248, 250, 252);          // #f8fafc
    public static final Color COLOR_CARD_BG = Color.WHITE;
    public static final Color COLOR_BORDER = new Color(226, 232, 240);      // #e2e8f0

    public static final Color COLOR_TEXT_MAIN = new Color(15, 23, 42);      // #0f172a
    public static final Color COLOR_TEXT_MUTED = new Color(100, 116, 139);  // #64748b

    public static final Color COLOR_SUCCESS = new Color(16, 185, 129);      // #10b981
    public static final Color COLOR_SUCCESS_LIGHT = new Color(236, 253, 245);
    public static final Color COLOR_WARNING = new Color(245, 158, 11);      // #f59e0b
    public static final Color COLOR_WARNING_LIGHT = new Color(254, 252, 232);
    public static final Color COLOR_DANGER = new Color(239, 68, 68);        // #ef4444
    public static final Color COLOR_DANGER_LIGHT = new Color(254, 242, 242);

    // Fonts
    public static final Font FONT_TITLE_LARGE = new Font("Segoe UI", Font.BOLD, 22);
    public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 17);
    public static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_BOLD = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FONT_REGULAR = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 11);
    public static final Font FONT_SMALL_BOLD = new Font("Segoe UI", Font.BOLD, 11);
    public static final Font FONT_MONO = new Font("Consolas", Font.PLAIN, 12);
    public static final Font FONT_MONO_BOLD = new Font("Consolas", Font.BOLD, 12);

    private static final NumberFormat RUPIAH_FORMAT = NumberFormat.getCurrencyInstance(new Locale("id", "ID"));

    public static String formatRupiah(BigDecimal amount) {
        if (amount == null) return "Rp 0";
        double val = amount.doubleValue();
        return String.format(new Locale("id", "ID"), "Rp %,.0f", val).replace(',', '.');
    }

    public static String formatRupiah(double amount) {
        return String.format(new Locale("id", "ID"), "Rp %,.0f", amount).replace(',', '.');
    }

    public static String formatDateIndonesian(LocalDate date) {
        if (date == null) return "";
        DateTimeFormatter dayFmt = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", new Locale("id", "ID"));
        return date.format(dayFmt);
    }

    public static JPanel createCard() {
        JPanel card = new JPanel();
        card.setBackground(COLOR_CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDER, 1),
                new EmptyBorder(16, 16, 16, 16)
        ));
        return card;
    }

    public static JButton createPrimaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(FONT_BOLD);
        btn.setBackground(COLOR_PRIMARY);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorder(new EmptyBorder(9, 16, 9, 16));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    public static JButton createSuccessButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(FONT_BOLD);
        btn.setBackground(COLOR_SUCCESS);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorder(new EmptyBorder(9, 16, 9, 16));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    public static JButton createOutlineButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(FONT_BOLD);
        btn.setBackground(Color.WHITE);
        btn.setForeground(COLOR_TEXT_MAIN);
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDER, 1),
                new EmptyBorder(8, 14, 8, 14)
        ));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    public static JButton createWarningButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(FONT_BOLD);
        btn.setBackground(COLOR_WARNING);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorder(new EmptyBorder(9, 16, 9, 16));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    public static JButton createDangerButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(FONT_BOLD);
        btn.setBackground(COLOR_DANGER);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorder(new EmptyBorder(8, 14, 8, 14));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    public static void styleTable(JTable table) {
        table.setFont(FONT_REGULAR);
        table.setRowHeight(36);
        table.setGridColor(COLOR_BORDER);
        table.setShowGrid(true);
        table.setShowVerticalLines(false);
        table.setSelectionBackground(COLOR_PRIMARY_LIGHT);
        table.setSelectionForeground(COLOR_PRIMARY_DARK);

        JTableHeader header = table.getTableHeader();
        header.setFont(FONT_BOLD);
        header.setBackground(new Color(241, 245, 249)); // slate 100
        header.setForeground(COLOR_TEXT_MAIN);
        header.setPreferredSize(new Dimension(header.getWidth(), 38));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, COLOR_BORDER));

        DefaultTableCellRenderer defaultRenderer = new DefaultTableCellRenderer();
        defaultRenderer.setBorder(new EmptyBorder(0, 10, 0, 10));
        table.setDefaultRenderer(Object.class, defaultRenderer);
    }
}
