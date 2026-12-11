package com.tegarcopyflow.ui;

import com.tegarcopyflow.model.Sale;
import com.tegarcopyflow.model.SaleItem;
import com.tegarcopyflow.model.StoreSettings;
import com.tegarcopyflow.service.SettingsService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.print.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Dialog Bukti Struk Transaksi Kasir & Thermal Print Preview.
 * Mendukung 2 ukuran kertas kasir thermal standar:
 * - 58 mm (lebar 32 karakter per baris, cocok untuk mini thermal printer / bluetooth)
 * - 80 mm (lebar 48 karakter per baris, standar printer kasir POS)
 *
 * Seluruh teks diformat dan di-word-wrap secara presisi agar tidak ada teks yang
 * meluap / melebar ke samping dan pas di batas fisik kertas struk.
 */
public class ReceiptDialog extends JDialog implements Printable {
    private final Sale sale;
    private final StoreSettings settings;
    private final BigDecimal cashReceived;
    private final BigDecimal changeAmount;

    // Paper size state: "58mm" or "80mm"
    private String currentPaperSize;

    private JTextArea receiptArea;
    private JPanel paperPanel;
    private JLabel paperInfoLbl;
    private JButton btn58;
    private JButton btn80;

    public ReceiptDialog(Frame owner, Sale sale, StoreSettings settings, BigDecimal cashReceived, BigDecimal changeAmount) {
        super(owner, "Bukti Struk Transaksi Kasir - " + sale.getInvoiceNumber(), true);
        this.sale = sale;
        this.settings = settings != null ? settings : new StoreSettings();
        this.cashReceived = cashReceived != null ? cashReceived : sale.getTotal();
        this.changeAmount = changeAmount != null ? changeAmount : BigDecimal.ZERO;
        this.currentPaperSize = (this.settings.getPaperSize() != null && "80mm".equalsIgnoreCase(this.settings.getPaperSize())) ? "80mm" : "58mm";

        initUI();
    }

    private void initUI() {
        setSize(580, 730);
        setMinimumSize(new Dimension(520, 640));
        setLocationRelativeTo(getOwner());
        setLayout(new BorderLayout());
        getContentPane().setBackground(new Color(241, 245, 249)); // Slate 100

        // =====================================================================
        // 1. TOP HEADER & PAPER SIZE SELECTION TOOLBAR
        // =====================================================================
        JPanel topContainer = new JPanel();
        topContainer.setLayout(new BoxLayout(topContainer, BoxLayout.Y_AXIS));
        topContainer.setBackground(Color.WHITE);
        topContainer.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(226, 232, 240)));

        // Title and Status
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(Color.WHITE);
        headerPanel.setBorder(new EmptyBorder(14, 20, 10, 20));

        JLabel titleLbl = new JLabel("Bukti Transaksi & Struk Kasir");
        titleLbl.setFont(new Font("Segoe UI", Font.BOLD, 17));
        titleLbl.setForeground(new Color(15, 23, 42));

        JLabel subLbl = new JLabel("Invoice #" + sale.getInvoiceNumber() + " (" + sale.getStatus() + ")");
        subLbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subLbl.setForeground(new Color(100, 116, 139));

        headerPanel.add(titleLbl, BorderLayout.NORTH);
        headerPanel.add(subLbl, BorderLayout.SOUTH);
        topContainer.add(headerPanel);

        // Paper Selector Toolbar
        JPanel toolbarPanel = new JPanel(new BorderLayout(10, 0));
        toolbarPanel.setBackground(new Color(248, 250, 252));
        toolbarPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(226, 232, 240)),
                new EmptyBorder(8, 20, 8, 20)
        ));

        // Left: Buttons
        JPanel btnWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btnWrap.setBackground(new Color(248, 250, 252));

        JLabel optLbl = new JLabel("Ukuran Kertas:");
        optLbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        optLbl.setForeground(new Color(71, 85, 105));
        btnWrap.add(optLbl);

        btn58 = createPaperButton("🧾 58 mm (Kasir Mini)", "58mm".equals(currentPaperSize));
        btn58.addActionListener(e -> setPaperSize("58mm"));
        btnWrap.add(btn58);

        btn80 = createPaperButton("🧾 80 mm (Standar POS)", "80mm".equals(currentPaperSize));
        btn80.addActionListener(e -> setPaperSize("80mm"));
        btnWrap.add(btn80);

        toolbarPanel.add(btnWrap, BorderLayout.WEST);

        // Right: Subtitle explanation
        paperInfoLbl = new JLabel();
        paperInfoLbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        paperInfoLbl.setForeground(new Color(100, 116, 139));
        toolbarPanel.add(paperInfoLbl, BorderLayout.EAST);

        topContainer.add(toolbarPanel);
        add(topContainer, BorderLayout.NORTH);

        // =====================================================================
        // 2. CENTER: REALISTIC THERMAL PAPER PREVIEW
        // =====================================================================
        JPanel centerContainer = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 18));
        centerContainer.setBackground(new Color(241, 245, 249));

        paperPanel = new JPanel(new BorderLayout());
        paperPanel.setBackground(Color.WHITE);
        paperPanel.setBorder(BorderFactory.createLineBorder(new Color(218, 224, 233), 1, true));

        receiptArea = new JTextArea();
        receiptArea.setEditable(false);
        receiptArea.setBackground(Color.WHITE);
        receiptArea.setForeground(new Color(15, 23, 42));
        receiptArea.setLineWrap(false);

        paperPanel.add(receiptArea, BorderLayout.CENTER);
        centerContainer.add(paperPanel);

        JScrollPane scrollPane = new JScrollPane(centerContainer);
        scrollPane.setBorder(null);
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(scrollPane, BorderLayout.CENTER);

        // =====================================================================
        // 3. BOTTOM ACTIONS FOOTER
        // =====================================================================
        JPanel footerPanel = new JPanel(new BorderLayout(16, 0));
        footerPanel.setBackground(Color.WHITE);
        footerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(226, 232, 240)),
                new EmptyBorder(12, 20, 12, 20)
        ));

        JLabel modeLbl = new JLabel("💡 Format teks presisi & pas di kertas.");
        modeLbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        modeLbl.setForeground(new Color(100, 116, 139));
        footerPanel.add(modeLbl, BorderLayout.WEST);

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightActions.setBackground(Color.WHITE);

        JButton closeBtn = UITheme.createOutlineButton("Tutup");
        closeBtn.addActionListener(e -> dispose());

        JButton printBtn = UITheme.createPrimaryButton("🖨️ Cetak Struk (Thermal)");
        printBtn.addActionListener(e -> printReceipt());

        rightActions.add(closeBtn);
        rightActions.add(printBtn);
        footerPanel.add(rightActions, BorderLayout.EAST);

        add(footerPanel, BorderLayout.SOUTH);

        // Initialize label & size
        updatePaperUI();
    }

    private JButton createPaperButton(String text, boolean active) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        applyPaperButtonStyle(btn, active);
        return btn;
    }

    private void applyPaperButtonStyle(JButton btn, boolean active) {
        if (active) {
            btn.setBackground(new Color(15, 23, 42)); // Slate 900
            btn.setForeground(Color.WHITE);
            btn.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(15, 23, 42), 1, true),
                    new EmptyBorder(6, 12, 6, 12)
            ));
        } else {
            btn.setBackground(Color.WHITE);
            btn.setForeground(new Color(71, 85, 105)); // Slate 600
            btn.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(203, 213, 225), 1, true),
                    new EmptyBorder(6, 12, 6, 12)
            ));
        }
    }

    private void setPaperSize(String size) {
        this.currentPaperSize = size;
        applyPaperButtonStyle(btn58, "58mm".equals(size));
        applyPaperButtonStyle(btn80, "80mm".equals(size));
        updatePaperUI();

        // Persist choice to settings
        settings.setPaperSize(size);
        try {
            new SettingsService().saveSettings(settings);
        } catch (Exception ignored) {}
    }

    private void updatePaperUI() {
        int width = "80mm".equalsIgnoreCase(currentPaperSize) ? 48 : 32;
        int fontSize = "80mm".equalsIgnoreCase(currentPaperSize) ? 13 : 14;

        Font font = new Font("Consolas", Font.PLAIN, fontSize);
        receiptArea.setFont(font);

        String receiptText = generateReceiptText(currentPaperSize);
        receiptArea.setText(receiptText);

        // Calculate exact pixel width using FontMetrics so text is perfectly centered with zero gap on right
        FontMetrics fm = receiptArea.getFontMetrics(font);
        int textPixelWidth = fm.stringWidth("=".repeat(width));

        int hPad = "80mm".equalsIgnoreCase(currentPaperSize) ? 22 : 18;
        int vPad = 18;
        receiptArea.setBorder(new EmptyBorder(vPad, hPad, vPad, hPad));

        int exactPaperWidth = textPixelWidth + (hPad * 2) + 2; // +2 for line border
        int exactPaperHeight = receiptArea.getPreferredSize().height + 10;

        paperPanel.setPreferredSize(new Dimension(exactPaperWidth, exactPaperHeight));
        paperPanel.setMaximumSize(new Dimension(exactPaperWidth, Integer.MAX_VALUE));
        paperPanel.revalidate();
        paperPanel.repaint();

        if ("80mm".equalsIgnoreCase(currentPaperSize)) {
            paperInfoLbl.setText("48 Kolom · Lebar 80 mm (Standar POS)");
        } else {
            paperInfoLbl.setText("32 Kolom · Lebar 58 mm (Kasir Mini)");
        }
    }

    // =========================================================================
    // RECEIPT TEXT GENERATOR (PRECISION FORMATTED FOR 32 & 48 COLUMNS)
    // =========================================================================
    private String generateReceiptText(String paperSize) {
        int width = "80mm".equalsIgnoreCase(paperSize) ? 48 : 32;
        StringBuilder sb = new StringBuilder();

        // 1. STORE HEADER (Center aligned & word-wrapped)
        appendCenteredBlock(sb, settings.getName().toUpperCase(), width);
        if (settings.getTagline() != null && !settings.getTagline().trim().isEmpty()) {
            appendCenteredBlock(sb, settings.getTagline(), width);
        }
        if (settings.getAddress() != null && !settings.getAddress().trim().isEmpty()) {
            appendCenteredBlock(sb, settings.getAddress(), width);
        }
        if (settings.getPhone() != null && !settings.getPhone().trim().isEmpty()) {
            appendCenteredBlock(sb, "Telp/WA: " + settings.getPhone(), width);
        }

        // Separator
        sb.append(repeat("=", width)).append("\n");

        // 2. TRANSACTION METADATA (Aligned Key-Value)
        appendKeyValue(sb, "No. Invoice", sale.getInvoiceNumber(), width);
        String dateFormatted = sale.getSaleDate() != null
                ? sale.getSaleDate().replace('T', ' ').substring(0, Math.min(19, sale.getSaleDate().length())) : "";
        appendKeyValue(sb, "Waktu", dateFormatted, width);
        appendKeyValue(sb, "Kasir", "Tegar (Admin)", width);
        appendKeyValue(sb, "Pembayaran", sale.getPaymentMethod(), width);
        if (sale.getNotes() != null && !sale.getNotes().trim().isEmpty()) {
            appendKeyValue(sb, "Catatan", sale.getNotes().trim(), width);
        }

        // Separator
        sb.append(repeat("-", width)).append("\n");

        // 3. ITEMS LIST
        if (sale.getItems() != null) {
            for (SaleItem it : sale.getItems()) {
                // Product Name (wrapped if exceeds width)
                List<String> nameLines = wrapText(it.getProductName(), width);
                for (String nl : nameLines) {
                    sb.append(nl).append("\n");
                }

                // Qty x Price and Subtotal
                String qtyStr = String.format(Locale.US, "  %.0f x %s", it.getQuantity(), UITheme.formatRupiah(it.getUnitPrice()));
                String subStr = UITheme.formatRupiah(it.getSubtotal());
                sb.append(formatTwoColumns(qtyStr, subStr, width)).append("\n");
            }
        }

        // Separator
        sb.append(repeat("=", width)).append("\n");

        // 4. TOTAL & PAYMENT BREAKDOWN
        sb.append(formatTwoColumns("TOTAL TAGIHAN", UITheme.formatRupiah(sale.getTotal()), width)).append("\n");

        if ("Cash".equalsIgnoreCase(sale.getPaymentMethod())) {
            sb.append(formatTwoColumns("TUNAI DITERIMA", UITheme.formatRupiah(cashReceived), width)).append("\n");
            sb.append(formatTwoColumns("KEMBALIAN", UITheme.formatRupiah(changeAmount), width)).append("\n");
        } else {
            sb.append(formatTwoColumns("STATUS BAYAR", "LUNAS (" + sale.getPaymentMethod() + ")", width)).append("\n");
        }

        // Separator
        sb.append(repeat("=", width)).append("\n");

        // 5. FOOTER & CLOSING (Center aligned & word-wrapped)
        if (settings.getReceiptFooter() != null && !settings.getReceiptFooter().trim().isEmpty()) {
            appendCenteredBlock(sb, settings.getReceiptFooter(), width);
        }
        appendCenteredBlock(sb, "Barang dibeli tidak dapat ditukar", width);

        return sb.toString();
    }

    // =========================================================================
    // TEXT FORMATTING & WRAPPING HELPERS
    // =========================================================================
    private static List<String> wrapText(String text, int maxWidth) {
        List<String> lines = new ArrayList<>();
        if (text == null || text.trim().isEmpty()) return lines;

        String[] words = text.trim().split("\\s+");
        StringBuilder current = new StringBuilder();

        for (String word : words) {
            if (word.isEmpty()) continue;
            if (word.length() > maxWidth) {
                if (current.length() > 0) {
                    lines.add(current.toString());
                    current.setLength(0);
                }
                int start = 0;
                while (start < word.length()) {
                    int end = Math.min(start + maxWidth, word.length());
                    lines.add(word.substring(start, end));
                    start = end;
                }
            } else if (current.length() == 0) {
                current.append(word);
            } else if (current.length() + 1 + word.length() <= maxWidth) {
                current.append(" ").append(word);
            } else {
                lines.add(current.toString());
                current.setLength(0);
                current.append(word);
            }
        }
        if (current.length() > 0) {
            lines.add(current.toString());
        }
        return lines;
    }

    private static String center(String text, int width) {
        if (text == null) text = "";
        if (text.length() >= width) return text;
        int padding = (width - text.length()) / 2;
        int rightPad = width - text.length() - padding;
        return " ".repeat(Math.max(0, padding)) + text + " ".repeat(Math.max(0, rightPad));
    }

    private static void appendCenteredBlock(StringBuilder sb, String text, int width) {
        if (text == null || text.trim().isEmpty()) return;
        List<String> lines = wrapText(text.trim(), width);
        for (String line : lines) {
            sb.append(center(line, width)).append("\n");
        }
    }

    private static void appendKeyValue(StringBuilder sb, String key, String value, int width) {
        if (value == null) value = "";
        int keyWidth = (width == 32) ? 11 : 14;
        String prefix = String.format("%-" + keyWidth + "s: ", key);
        int valueMax = width - prefix.length();

        if (value.length() <= valueMax) {
            sb.append(prefix).append(value).append("\n");
        } else {
            List<String> lines = wrapText(value, valueMax);
            for (int i = 0; i < lines.size(); i++) {
                if (i == 0) {
                    sb.append(prefix).append(lines.get(i)).append("\n");
                } else {
                    sb.append(" ".repeat(prefix.length())).append(lines.get(i)).append("\n");
                }
            }
        }
    }

    private static String formatTwoColumns(String left, String right, int width) {
        if (left == null) left = "";
        if (right == null) right = "";
        int spaces = width - left.length() - right.length();
        if (spaces >= 1) {
            return left + " ".repeat(spaces) + right;
        } else {
            return left + "\n" + " ".repeat(Math.max(0, width - right.length())) + right;
        }
    }

    private static String repeat(String s, int count) {
        return s.repeat(Math.max(0, count));
    }

    // =========================================================================
    // THERMAL PRINTING IMPLEMENTATION
    // =========================================================================
    private void printReceipt() {
        PrinterJob job = PrinterJob.getPrinterJob();
        PageFormat pf = job.defaultPage();
        Paper paper = pf.getPaper();

        // 58mm = 58/25.4*72 ≈ 164.4pt; 80mm = 80/25.4*72 ≈ 226.7pt
        double paperWidth = "80mm".equalsIgnoreCase(currentPaperSize) ? (80.0 / 25.4 * 72.0) : (58.0 / 25.4 * 72.0);
        double margin = 6.0;
        double printableWidth = paperWidth - (margin * 2);

        // Continuous roll height based on line count
        int lineCount = receiptArea.getLineCount();
        double estimatedHeight = Math.max(300.0, lineCount * 13.0 + 60.0);

        paper.setSize(paperWidth, estimatedHeight);
        paper.setImageableArea(margin, margin, printableWidth, estimatedHeight - (margin * 2));
        pf.setPaper(paper);

        job.setPrintable(this, pf);

        boolean doPrint = job.printDialog();
        if (doPrint) {
            try {
                job.print();
            } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(this, "Gagal mencetak struk: " + ex.getMessage(),
                        "Error Print", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    @Override
    public int print(Graphics g, PageFormat pf, int pageIndex) throws PrinterException {
        if (pageIndex > 0) return NO_SUCH_PAGE;

        Graphics2D g2d = (Graphics2D) g;
        g2d.translate(pf.getImageableX(), pf.getImageableY());
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        float fontSize = "80mm".equalsIgnoreCase(currentPaperSize) ? 8.5f : 7.5f;
        g2d.setFont(new Font("Consolas", Font.PLAIN, Math.round(fontSize)));
        g2d.setColor(Color.BLACK);

        String[] lines = receiptArea.getText().split("\n");
        FontMetrics fm = g2d.getFontMetrics();
        int lineHeight = fm.getHeight();
        int y = fm.getAscent() + 4;

        for (String line : lines) {
            g2d.drawString(line, 2, y);
            y += lineHeight;
        }

        return PAGE_EXISTS;
    }
}
