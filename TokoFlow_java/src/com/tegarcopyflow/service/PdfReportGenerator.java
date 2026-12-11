package com.tegarcopyflow.service;

import com.tegarcopyflow.model.*;

import java.awt.Color;
import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Enterprise-grade, Pure-Java PDF Generator for Financial Reports.
 * Generates ISO-32000 / PDF-1.4 compliant vector documents with multi-page support,
 * executive KPI summary cards, structured financial tables, and crisp typography.
 * Zero external library dependencies required.
 */
public class PdfReportGenerator {

    // A4 Dimensions in points (72 points = 1 inch)
    public static final float PAGE_WIDTH = 595.28f;
    public static final float PAGE_HEIGHT = 841.89f;

    // Margins
    public static final float MARGIN_LEFT = 36.0f;
    public static final float MARGIN_RIGHT = 36.0f;
    public static final float MARGIN_TOP = 36.0f;
    public static final float MARGIN_BOTTOM = 40.0f;
    public static final float USABLE_WIDTH = PAGE_WIDTH - MARGIN_LEFT - MARGIN_RIGHT; // 523.28 pt

    // Color Palette
    private static final Color COLOR_PRIMARY = new Color(30, 58, 138);       // Deep Navy #1E3A8A
    private static final Color COLOR_PRIMARY_LIGHT = new Color(239, 246, 255); // Blue 50 #EFF6FF
    private static final Color COLOR_SECONDARY = new Color(2, 132, 199);      // Sky Blue #0284C7
    private static final Color COLOR_SUCCESS = new Color(22, 163, 74);        // Green 600 #16A34A
    private static final Color COLOR_SUCCESS_BG = new Color(240, 253, 244);   // Green 50 #F0FDF4
    private static final Color COLOR_SUCCESS_BORDER = new Color(134, 239, 172); // Green 300 #86EFAC
    private static final Color COLOR_DANGER = new Color(220, 38, 38);         // Red 600 #DC2626
    private static final Color COLOR_TEXT_MAIN = new Color(15, 23, 42);       // Slate 900 #0F172A
    private static final Color COLOR_TEXT_MUTED = new Color(100, 116, 139);   // Slate 500 #64748B
    private static final Color COLOR_BORDER = new Color(226, 232, 240);       // Slate 200 #E2E8F0
    private static final Color COLOR_ZEBRA = new Color(248, 250, 252);        // Slate 50 #F8FAFC
    private static final Color COLOR_TABLE_HEADER = new Color(30, 41, 59);    // Slate 800 #1E293B

    // Helvetica character widths (per 1000 units of font size) for ASCII 32 to 126
    private static final int[] HELVETICA_WIDTHS = {
            278, 278, 355, 556, 556, 889, 667, 191, 333, 333, 389, 584, 278, 333, 278, 278,
            556, 556, 556, 556, 556, 556, 556, 556, 556, 556, 278, 278, 584, 584, 584, 556,
            1015, 667, 667, 722, 722, 667, 611, 778, 722, 278, 500, 667, 556, 833, 722, 778,
            667, 778, 722, 667, 611, 722, 667, 944, 667, 667, 611, 278, 278, 278, 469, 556,
            222, 556, 556, 500, 556, 556, 278, 556, 556, 222, 222, 500, 222, 833, 556, 556,
            556, 556, 333, 500, 278, 556, 500, 722, 500, 500, 500, 334, 260, 334, 584
    };

    private static class PageData {
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        PrintWriter writer;

        PageData() {
            try {
                this.writer = new PrintWriter(new OutputStreamWriter(stream, StandardCharsets.ISO_8859_1));
            } catch (Exception e) {
                this.writer = new PrintWriter(stream);
            }
        }
    }

    private final List<PageData> pages = new ArrayList<>();
    private PageData currentPage;
    private float currentY;
    private int pageIndex = 0;

    private final ReportService.FullReportData report;
    private final StoreSettings settings;
    private final DecimalFormat rupiahFormat;

    public PdfReportGenerator(ReportService.FullReportData report, StoreSettings settings) {
        this.report = report;
        this.settings = settings != null ? settings : new StoreSettings();

        DecimalFormatSymbols symbols = new DecimalFormatSymbols(new Locale("id", "ID"));
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');
        this.rupiahFormat = new DecimalFormat("#,##0", symbols);
    }

    public void generatePdf(File targetFile) throws IOException {
        // Start first page
        startNewPage();

        // 1. Header & Store Info
        drawHeader();

        // 2. Executive KPI Summary Cards
        drawExecutiveSummaryCards();

        // 3. Section: Product Sales Performance (Table)
        drawProductPerformanceSection();

        // 4. Section: Operating Expenses Breakdown (Table)
        drawExpenseCategorySection();

        // 5. Section: Recent Completed Sales Log (Table)
        drawRecentSalesSection();

        // 6. Sign-off / Signature section
        drawSignatureBlock();

        // 7. Stamp footers across all pages with total page count
        stampFooters();

        // 8. Compile and write complete binary PDF file
        writePdfFile(targetFile);
    }

    private void startNewPage() {
        if (currentPage != null) {
            currentPage.writer.flush();
        }
        currentPage = new PageData();
        pages.add(currentPage);
        pageIndex++;
        currentY = MARGIN_TOP;

        // Draw top accent bar on every page
        drawFilledRect(0, 0, PAGE_WIDTH, 4, COLOR_PRIMARY);
    }

    private void checkPageBreak(float requiredHeight, boolean redrawTableHeader, Runnable tableHeaderDrawer) {
        if (currentY + requiredHeight > PAGE_HEIGHT - MARGIN_BOTTOM - 25) {
            startNewPage();
            // Continued banner
            drawText("Laporan Keuangan Tegar CopyFlow (Lanjutan)", MARGIN_LEFT, currentY + 12, "F2", 9, COLOR_TEXT_MUTED);
            currentY += 24;
            if (redrawTableHeader && tableHeaderDrawer != null) {
                tableHeaderDrawer.run();
            }
        }
    }

    // =========================================================================
    // HEADER SECTION
    // =========================================================================
    private void drawHeader() {
        float startY = currentY;

        // Store Name
        String storeName = settings.getName() != null && !settings.getName().trim().isEmpty()
                ? settings.getName().trim().toUpperCase() : "TEGAR COPYFLOW";
        drawText(storeName, MARGIN_LEFT, startY + 16, "F2", 17, COLOR_TEXT_MAIN);

        // Store Tagline
        String tagline = settings.getTagline() != null && !settings.getTagline().trim().isEmpty()
                ? settings.getTagline().trim() : "Pusat Fotokopi, Percetakan, Jilid & Alat Tulis Kantor";
        drawText(tagline, MARGIN_LEFT, startY + 30, "F1", 9, COLOR_TEXT_MUTED);

        // Store Address & Phone
        StringBuilder contact = new StringBuilder();
        if (settings.getAddress() != null && !settings.getAddress().trim().isEmpty()) {
            contact.append(settings.getAddress().trim());
        }
        if (settings.getPhone() != null && !settings.getPhone().trim().isEmpty()) {
            if (contact.length() > 0) contact.append(" | Telp/WA: ");
            contact.append(settings.getPhone().trim());
        }
        if (contact.length() > 0) {
            drawText(contact.toString(), MARGIN_LEFT, startY + 42, "F1", 8.5f, COLOR_TEXT_MUTED);
        }

        // Right side: Document Title and Period
        String docTitle = "LAPORAN KEUANGAN & LABA RUGI";
        float docTitleWidth = getTextWidth(docTitle, 12, true);
        drawText(docTitle, PAGE_WIDTH - MARGIN_RIGHT - docTitleWidth, startY + 14, "F2", 12, COLOR_PRIMARY);

        String periodLabel = formatPeriodTitle(report.period);
        String periodFull = "Periode: " + periodLabel + " (" + report.start + " s/d " + report.end + ")";
        float periodWidth = getTextWidth(periodFull, 8.5f, true);
        drawText(periodFull, PAGE_WIDTH - MARGIN_RIGHT - periodWidth, startY + 28, "F2", 8.5f, COLOR_TEXT_MAIN);

        String printDate = "Waktu Cetak: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")) + " WIB";
        float printDateWidth = getTextWidth(printDate, 8f, false);
        drawText(printDate, PAGE_WIDTH - MARGIN_RIGHT - printDateWidth, startY + 41, "F1", 8f, COLOR_TEXT_MUTED);

        // Divider Rule
        currentY = startY + 52;
        drawLine(MARGIN_LEFT, currentY, PAGE_WIDTH - MARGIN_RIGHT, currentY, COLOR_BORDER, 1.0f);
        currentY += 12;
    }

    private String formatPeriodTitle(String period) {
        if ("daily".equalsIgnoreCase(period)) return "HARI INI";
        if ("weekly".equalsIgnoreCase(period)) return "MINGGU INI";
        if ("monthly".equalsIgnoreCase(period)) return "BULAN INI";
        if ("yearly".equalsIgnoreCase(period)) return "TAHUN INI";
        if ("custom".equalsIgnoreCase(period)) return "RENTANG KHUSUS";
        return period.toUpperCase();
    }

    // =========================================================================
    // EXECUTIVE KPI SUMMARY CARDS
    // =========================================================================
    private void drawExecutiveSummaryCards() {
        checkPageBreak(85, false, null);

        drawText("RINGKASAN EKSEKUTIF KEUANGAN", MARGIN_LEFT, currentY + 10, "F2", 10.5f, COLOR_PRIMARY);
        currentY += 16;

        float cardW = (USABLE_WIDTH - (4 * 8)) / 5f; // 5 cards with 8pt gap
        float cardH = 54.0f;
        float x = MARGIN_LEFT;

        // Card 1: Omzet
        drawCard(x, currentY, cardW, cardH, "TOTAL OMZET",
                formatRp(report.summary.getOmzet()), COLOR_PRIMARY,
                report.summary.getTransaksi() + " Transaksi Selesai", COLOR_TEXT_MUTED, false);
        x += cardW + 8;

        // Card 2: HPP FIFO
        drawCard(x, currentY, cardW, cardH, "HPP MODAL (FIFO)",
                formatRp(report.summary.getHpp()), COLOR_TEXT_MAIN,
                "Beban Pokok Terjual", COLOR_TEXT_MUTED, false);
        x += cardW + 8;

        // Card 3: Laba Kotor
        drawCard(x, currentY, cardW, cardH, "LABA KOTOR",
                formatRp(report.summary.getLabaKotor()), COLOR_SUCCESS,
                String.format(Locale.US, "Margin: %.1f%%", report.summary.getMarginKotor()), COLOR_SUCCESS, false);
        x += cardW + 8;

        // Card 4: Pengeluaran
        drawCard(x, currentY, cardW, cardH, "BIAYA OPERASIONAL",
                formatRp(report.summary.getPengeluaran()), COLOR_DANGER,
                report.expenses.size() + " Catatan Beban", COLOR_TEXT_MUTED, false);
        x += cardW + 8;

        // Card 5: Laba Bersih Akhir (Highlighted)
        drawCard(x, currentY, cardW, cardH, "LABA BERSIH AKHIR",
                formatRp(report.summary.getLabaBersih()), new Color(21, 128, 61),
                String.format(Locale.US, "Margin Bersih: %.1f%%", report.summary.getMarginBersih()), new Color(22, 101, 52), true);

        currentY += cardH + 18;
    }

    private void drawCard(float x, float y, float w, float h, String title, String val, Color valColor, String sub, Color subColor, boolean highlighted) {
        if (highlighted) {
            drawFilledRect(x, y, w, h, COLOR_SUCCESS_BG);
            drawStrokedRect(x, y, w, h, COLOR_SUCCESS_BORDER, 1.0f);
            drawFilledRect(x, y, w, 3.5f, COLOR_SUCCESS); // top accent strip
        } else {
            drawFilledRect(x, y, w, h, Color.WHITE);
            drawStrokedRect(x, y, w, h, COLOR_BORDER, 0.8f);
            drawFilledRect(x, y, w, 2.5f, COLOR_SECONDARY); // top accent strip
        }

        drawText(title, x + 6, y + 14, "F2", 6.8f, COLOR_TEXT_MUTED);

        // Adjust font size if value is very long
        float valFontSize = 10.5f;
        if (getTextWidth(val, valFontSize, true) > w - 12) {
            valFontSize = 9.0f;
        }
        drawText(val, x + 6, y + 29, "F2", valFontSize, valColor);
        drawText(sub, x + 6, y + 43, "F1", 7.0f, subColor);
    }

    // =========================================================================
    // SECTION 1: PRODUCT & SERVICE PERFORMANCE TABLE
    // =========================================================================
    private void drawProductPerformanceSection() {
        checkPageBreak(75, false, null);

        drawSectionHeader("1. Performa Penjualan Per Produk & Jasa (Urut Terlaris)");

        float[] colWidths = { 26f, 172.28f, 55f, 45f, 75f, 75f, 75f };
        String[] headers = { "No", "Nama Barang / Jasa", "Tipe", "Qty", "Omzet", "HPP (FIFO)", "Laba Kotor" };
        int[] aligns = { 1, 0, 1, 2, 2, 2, 2 }; // 0:Left, 1:Center, 2:Right

        Runnable headerDrawer = () -> drawTableHeader(colWidths, headers, aligns, COLOR_TABLE_HEADER);
        headerDrawer.run();

        double totalQty = 0;
        BigDecimal sumOmzet = BigDecimal.ZERO;
        BigDecimal sumHpp = BigDecimal.ZERO;
        BigDecimal sumLaba = BigDecimal.ZERO;

        int rowIdx = 0;
        if (report.productStats.isEmpty()) {
            drawTableRow(colWidths, new String[]{ "-", "Tidak ada transaksi produk pada periode ini", "-", "0", "Rp 0", "Rp 0", "Rp 0" },
                    aligns, false, false, 8.0f);
        } else {
            for (ProductReportStat p : report.productStats) {
                checkPageBreak(19, true, headerDrawer);

                rowIdx++;
                totalQty += p.getQty();
                sumOmzet = sumOmzet.add(p.getOmzet());
                sumHpp = sumHpp.add(p.getHpp());
                sumLaba = sumLaba.add(p.getLaba());

                boolean zebra = (rowIdx % 2 == 0);
                String[] rowData = {
                        String.valueOf(rowIdx),
                        truncate(p.getProductName(), 34),
                        p.getProductType().equalsIgnoreCase("SERVICE") ? "JASA" : "BARANG",
                        String.format(Locale.US, "%,.0f", p.getQty()),
                        formatRp(p.getOmzet()),
                        formatRp(p.getHpp()),
                        formatRp(p.getLaba())
                };
                drawTableRow(colWidths, rowData, aligns, zebra, false, 8.0f);
            }
        }

        // Summary Total Row
        checkPageBreak(22, true, headerDrawer);
        String[] totalData = {
                "",
                "TOTAL KESELURUHAN",
                "",
                String.format(Locale.US, "%,.0f", totalQty),
                formatRp(sumOmzet),
                formatRp(sumHpp),
                formatRp(sumLaba)
        };
        drawTableRow(colWidths, totalData, aligns, false, true, 8.2f);

        currentY += 16;
    }

    // =========================================================================
    // SECTION 2: OPERATING EXPENSES BREAKDOWN TABLE
    // =========================================================================
    private void drawExpenseCategorySection() {
        checkPageBreak(75, false, null);

        drawSectionHeader("2. Rincian Biaya Operasional Toko per Kategori");

        float[] colWidths = { 30f, 223.28f, 140f, 130f };
        String[] headers = { "No", "Kategori Pengeluaran", "Total Pengeluaran", "Porsi Beban (%)" };
        int[] aligns = { 1, 0, 2, 2 };

        Runnable headerDrawer = () -> drawTableHeader(colWidths, headers, aligns, new Color(51, 65, 85));
        headerDrawer.run();

        BigDecimal totalExp = report.summary.getPengeluaran();
        int rowIdx = 0;

        if (report.expensesByCategory.isEmpty()) {
            drawTableRow(colWidths, new String[]{ "-", "Tidak ada catatan pengeluaran operasional pada periode ini", "Rp 0", "0.0%" },
                    aligns, false, false, 8.0f);
        } else {
            for (Map.Entry<String, BigDecimal> entry : report.expensesByCategory.entrySet()) {
                checkPageBreak(19, true, headerDrawer);
                rowIdx++;

                double pct = totalExp.compareTo(BigDecimal.ZERO) > 0
                        ? (entry.getValue().doubleValue() / totalExp.doubleValue()) * 100.0 : 0.0;

                boolean zebra = (rowIdx % 2 == 0);
                String[] rowData = {
                        String.valueOf(rowIdx),
                        entry.getKey(),
                        formatRp(entry.getValue()),
                        String.format(Locale.US, "%.1f%%", pct)
                };
                drawTableRow(colWidths, rowData, aligns, zebra, false, 8.0f);
            }
        }

        // Total Row
        checkPageBreak(22, true, headerDrawer);
        String[] totalData = {
                "",
                "TOTAL BIAYA OPERASIONAL",
                formatRp(totalExp),
                "100.0%"
        };
        drawTableRow(colWidths, totalData, aligns, false, true, 8.2f);

        currentY += 16;
    }

    // =========================================================================
    // SECTION 3: RECENT SALES LOG TABLE
    // =========================================================================
    private void drawRecentSalesSection() {
        checkPageBreak(75, false, null);

        int maxRows = 25;
        String title = "3. Riwayat Transaksi Penjualan (" + Math.min(report.sales.size(), maxRows) + " Transaksi Terakhir)";
        drawSectionHeader(title);

        float[] colWidths = { 25f, 115f, 105f, 75f, 100f, 103.28f };
        String[] headers = { "No", "No. Invoice", "Tanggal & Waktu", "Metode Bayar", "Total Belanja", "Laba Kotor" };
        int[] aligns = { 1, 0, 1, 1, 2, 2 };

        Runnable headerDrawer = () -> drawTableHeader(colWidths, headers, aligns, new Color(51, 65, 85));
        headerDrawer.run();

        int rowIdx = 0;
        BigDecimal pageSalesTotal = BigDecimal.ZERO;
        BigDecimal pageGrossProfit = BigDecimal.ZERO;

        if (report.sales.isEmpty()) {
            drawTableRow(colWidths, new String[]{ "-", "Belum ada transaksi penjualan pada periode ini", "-", "-", "Rp 0", "Rp 0" },
                    aligns, false, false, 8.0f);
        } else {
            // Render up to maxRows
            int count = 0;
            for (Sale s : report.sales) {
                if (count++ >= maxRows) break;
                checkPageBreak(19, true, headerDrawer);
                rowIdx++;

                pageSalesTotal = pageSalesTotal.add(s.getTotal());
                pageGrossProfit = pageGrossProfit.add(s.getGrossProfit());

                String dateClean = s.getSaleDate() != null
                        ? s.getSaleDate().replace('T', ' ').substring(0, Math.min(19, s.getSaleDate().length())) : "-";

                boolean zebra = (rowIdx % 2 == 0);
                String[] rowData = {
                        String.valueOf(rowIdx),
                        s.getInvoiceNumber(),
                        dateClean,
                        s.getPaymentMethod() != null ? s.getPaymentMethod().toUpperCase() : "CASH",
                        formatRp(s.getTotal()),
                        formatRp(s.getGrossProfit())
                };
                drawTableRow(colWidths, rowData, aligns, zebra, false, 8.0f);
            }
        }

        // Summary row
        checkPageBreak(22, true, headerDrawer);
        String[] totalData = {
                "",
                "TOTAL SAMPEL DI ATAS",
                "",
                "",
                formatRp(pageSalesTotal),
                formatRp(pageGrossProfit)
        };
        drawTableRow(colWidths, totalData, aligns, false, true, 8.2f);

        currentY += 18;
    }

    // =========================================================================
    // SIGNATURE / SIGN-OFF BLOCK
    // =========================================================================
    private void drawSignatureBlock() {
        checkPageBreak(85, false, null);

        float blockY = currentY + 6;
        float boxW = 160f;

        // Left box: Prepared by / Cashier
        drawText("Dibuat & Diverifikasi Oleh:", MARGIN_LEFT + 10, blockY + 12, "F1", 8.5f, COLOR_TEXT_MUTED);
        drawLine(MARGIN_LEFT + 10, blockY + 54, MARGIN_LEFT + 10 + boxW, blockY + 54, COLOR_BORDER, 1.0f);
        drawText("Kasir / Petugas Toko", MARGIN_LEFT + 10, blockY + 66, "F2", 8.5f, COLOR_TEXT_MAIN);

        // Right box: Approved by / Owner
        float rightX = PAGE_WIDTH - MARGIN_RIGHT - boxW - 10;
        String cityDate = (settings.getAddress() != null && settings.getAddress().contains(",")
                ? settings.getAddress().split(",")[0].trim() : "Jakarta") + ", " + LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMMM yyyy", new Locale("id", "ID")));

        drawText(cityDate, rightX, blockY, "F1", 8.5f, COLOR_TEXT_MUTED);
        drawText("Menyetujui (Owner):", rightX, blockY + 12, "F1", 8.5f, COLOR_TEXT_MUTED);
        drawLine(rightX, blockY + 54, rightX + boxW, blockY + 54, COLOR_BORDER, 1.0f);
        drawText(settings.getName() != null ? settings.getName() : "Pemilik Tegar CopyFlow", rightX, blockY + 66, "F2", 8.5f, COLOR_TEXT_MAIN);

        currentY = blockY + 76;
    }

    // =========================================================================
    // FOOTER STAMPING ACROSS ALL PAGES
    // =========================================================================
    private void stampFooters() {
        int total = pages.size();
        for (int i = 0; i < total; i++) {
            PageData p = pages.get(i);
            int pageNum = i + 1;
            PrintWriter w = p.writer;

            float footY = PAGE_HEIGHT - 26;

            // Footer line
            appendLine(w, MARGIN_LEFT, footY, PAGE_WIDTH - MARGIN_RIGHT, footY, COLOR_BORDER, 0.75f);

            // Left text: Branding & Disclaimer
            appendText(w, "Tegar CopyFlow — Sistem Pencatatan Kasir POS & Manajemen Stok FIFO Akurat",
                    MARGIN_LEFT, footY + 14, "F1", 7.8f, COLOR_TEXT_MUTED);

            // Right text: Page P of N
            String pageStr = "Halaman " + pageNum + " dari " + total;
            float strW = getTextWidth(pageStr, 8.0f, true);
            appendText(w, pageStr, PAGE_WIDTH - MARGIN_RIGHT - strW, footY + 14, "F2", 8.0f, COLOR_PRIMARY);

            w.flush();
        }
    }

    // =========================================================================
    // TABLE & DRAWING HELPERS
    // =========================================================================
    private void drawSectionHeader(String title) {
        drawFilledRect(MARGIN_LEFT, currentY, USABLE_WIDTH, 18, COLOR_PRIMARY_LIGHT);
        drawFilledRect(MARGIN_LEFT, currentY, 3.5f, 18, COLOR_PRIMARY);
        drawText(title, MARGIN_LEFT + 8, currentY + 13, "F2", 9.0f, COLOR_PRIMARY);
        currentY += 21;
    }

    private void drawTableHeader(float[] colWidths, String[] headers, int[] aligns, Color bg) {
        float h = 18.0f;
        drawFilledRect(MARGIN_LEFT, currentY, USABLE_WIDTH, h, bg);

        float x = MARGIN_LEFT;
        for (int i = 0; i < headers.length; i++) {
            float cw = colWidths[i];
            String text = headers[i];
            float tw = getTextWidth(text, 8.0f, true);

            float tx = x + 5;
            if (aligns[i] == 1) { // Center
                tx = x + (cw - tw) / 2.0f;
            } else if (aligns[i] == 2) { // Right
                tx = x + cw - tw - 5;
            }

            drawText(text, tx, currentY + 12.5f, "F2", 8.0f, Color.WHITE);
            x += cw;
        }

        currentY += h;
    }

    private void drawTableRow(float[] colWidths, String[] data, int[] aligns, boolean zebra, boolean isTotal, float fontSize) {
        float h = isTotal ? 20.0f : 17.0f;

        if (isTotal) {
            drawFilledRect(MARGIN_LEFT, currentY, USABLE_WIDTH, h, new Color(241, 245, 249)); // Slate 100
            drawLine(MARGIN_LEFT, currentY, PAGE_WIDTH - MARGIN_RIGHT, currentY, new Color(148, 163, 184), 1.0f); // Top bold border
            drawLine(MARGIN_LEFT, currentY + h, PAGE_WIDTH - MARGIN_RIGHT, currentY + h, new Color(148, 163, 184), 1.0f); // Bottom border
        } else {
            if (zebra) {
                drawFilledRect(MARGIN_LEFT, currentY, USABLE_WIDTH, h, COLOR_ZEBRA);
            }
            drawLine(MARGIN_LEFT, currentY + h, PAGE_WIDTH - MARGIN_RIGHT, currentY + h, COLOR_BORDER, 0.5f);
        }

        float x = MARGIN_LEFT;
        for (int i = 0; i < data.length; i++) {
            float cw = colWidths[i];
            String text = data[i];
            boolean isBold = isTotal || (i == 1 && !isTotal);
            String font = isBold ? "F2" : "F1";

            Color textColor = COLOR_TEXT_MAIN;
            if (isTotal) textColor = COLOR_PRIMARY;
            else if (i == 0) textColor = COLOR_TEXT_MUTED;
            else if (data.length == 7 && i == 6 && !text.equals("-")) textColor = COLOR_SUCCESS; // Laba kotor green

            float tw = getTextWidth(text, fontSize, isBold);
            float tx = x + 5;
            if (aligns[i] == 1) { // Center
                tx = x + (cw - tw) / 2.0f;
            } else if (aligns[i] == 2) { // Right
                tx = x + cw - tw - 5;
            }

            drawText(text, tx, currentY + (isTotal ? 14f : 12f), font, fontSize, textColor);
            x += cw;
        }

        currentY += h;
    }

    private void drawFilledRect(float x, float y, float w, float h, Color c) {
        appendFilledRect(currentPage.writer, x, y, w, h, c);
    }

    private void drawStrokedRect(float x, float y, float w, float h, Color c, float strokeW) {
        appendStrokedRect(currentPage.writer, x, y, w, h, c, strokeW);
    }

    private void drawLine(float x1, float y1, float x2, float y2, Color c, float strokeW) {
        appendLine(currentPage.writer, x1, y1, x2, y2, c, strokeW);
    }

    private void drawText(String text, float x, float y, String font, float size, Color c) {
        appendText(currentPage.writer, text, x, y, font, size, c);
    }

    private static void appendFilledRect(PrintWriter w, float x, float y, float width, float height, Color c) {
        float pdfY = PAGE_HEIGHT - (y + height);
        w.printf(Locale.US, "q %.3f %.3f %.3f rg %.2f %.2f %.2f %.2f re f Q%n",
                c.getRed() / 255f, c.getGreen() / 255f, c.getBlue() / 255f,
                x, pdfY, width, height);
    }

    private static void appendStrokedRect(PrintWriter w, float x, float y, float width, float height, Color c, float strokeW) {
        float pdfY = PAGE_HEIGHT - (y + height);
        w.printf(Locale.US, "q %.3f %.3f %.3f RG %.2f w %.2f %.2f %.2f %.2f re s Q%n",
                c.getRed() / 255f, c.getGreen() / 255f, c.getBlue() / 255f, strokeW,
                x, pdfY, width, height);
    }

    private static void appendLine(PrintWriter w, float x1, float y1, float x2, float y2, Color c, float strokeW) {
        float pdfY1 = PAGE_HEIGHT - y1;
        float pdfY2 = PAGE_HEIGHT - y2;
        w.printf(Locale.US, "q %.3f %.3f %.3f RG %.2f w %.2f %.2f m %.2f %.2f l S Q%n",
                c.getRed() / 255f, c.getGreen() / 255f, c.getBlue() / 255f, strokeW,
                x1, pdfY1, x2, pdfY2);
    }

    private static void appendText(PrintWriter w, String text, float x, float y, String font, float size, Color c) {
        if (text == null || text.isEmpty()) return;
        float pdfY = PAGE_HEIGHT - y;
        String escaped = escapePdf(text);
        w.printf(Locale.US, "BT /%s %.2f Tf %.3f %.3f %.3f rg 1 0 0 1 %.2f %.2f Tm (%s) Tj ET%n",
                font, size,
                c.getRed() / 255f, c.getGreen() / 255f, c.getBlue() / 255f,
                x, pdfY, escaped);
    }

    private static String escapePdf(String str) {
        if (str == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < str.length(); i++) {
            char c = str.charAt(i);
            if (c == '\\') sb.append("\\\\");
            else if (c == '(') sb.append("\\(");
            else if (c == ')') sb.append("\\)");
            else if (c >= 32 && c <= 126) sb.append(c);
            else if (c == '—' || c == '–') sb.append('-');
            else if (c == '“' || c == '”') sb.append('"');
            else if (c == '‘' || c == '’') sb.append('\'');
            else if (c == '•') sb.append('*');
            else if (c > 127 && c <= 255) {
                sb.append(String.format("\\%03o", (int) c));
            } else {
                sb.append(' ');
            }
        }
        return sb.toString();
    }

    private float getTextWidth(String text, float fontSize, boolean isBold) {
        if (text == null || text.isEmpty()) return 0;
        float units = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c >= 32 && c <= 126) {
                units += HELVETICA_WIDTHS[c - 32];
            } else {
                units += 500; // Average character fallback
            }
        }
        if (isBold) units *= 1.05f; // Slight bump for bold weight
        return (units * fontSize) / 1000.0f;
    }

    private String truncate(String text, int maxLen) {
        if (text == null) return "";
        if (text.length() <= maxLen) return text;
        return text.substring(0, maxLen - 3) + "...";
    }

    private String formatRp(BigDecimal amount) {
        if (amount == null) return "Rp 0";
        return "Rp " + rupiahFormat.format(amount);
    }

    // =========================================================================
    // BINARY PDF 1.4 ASSEMBLER & WRITER
    // =========================================================================
    private void writePdfFile(File targetFile) throws IOException {
        ByteArrayOutputStream pdfBytes = new ByteArrayOutputStream();
        List<Long> offsets = new ArrayList<>();
        offsets.add(0L); // Object 0 dummy

        // PDF Header with binary marker for ISO-32000 compatibility
        pdfBytes.write(new byte[]{ '%', 'P', 'D', 'F', '-', '1', '.', '4', '\n', '%', (byte)0xE2, (byte)0xE3, (byte)0xCF, (byte)0xD3, '\n' });

        int totalPages = pages.size();
        // Object IDs allocation:
        // 1: Catalog
        // 2: Pages parent
        // 3: Font F1 (Helvetica)
        // 4: Font F2 (Helvetica-Bold)
        // 5: Font F3 (Helvetica-Oblique)
        // 6 .. (5 + totalPages): Page objects
        // (6 + totalPages) .. (5 + 2*totalPages): Content stream objects

        int catalogObj = 1;
        int pagesObj = 2;
        int fontF1Obj = 3;
        int fontF2Obj = 4;
        int fontF3Obj = 5;

        int firstPageObj = 6;
        int firstStreamObj = firstPageObj + totalPages;

        // Obj 1: Catalog
        recordOffset(offsets, pdfBytes);
        writeBytes(pdfBytes, catalogObj + " 0 obj\n<< /Type /Catalog /Pages " + pagesObj + " 0 R >>\nendobj\n");

        // Obj 2: Pages Root
        recordOffset(offsets, pdfBytes);
        StringBuilder kids = new StringBuilder("[ ");
        for (int i = 0; i < totalPages; i++) {
            kids.append((firstPageObj + i)).append(" 0 R ");
        }
        kids.append("]");
        writeBytes(pdfBytes, pagesObj + " 0 obj\n<< /Type /Pages /Kids " + kids.toString() + " /Count " + totalPages + " >>\nendobj\n");

        // Obj 3: Font F1
        recordOffset(offsets, pdfBytes);
        writeBytes(pdfBytes, fontF1Obj + " 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>\nendobj\n");

        // Obj 4: Font F2
        recordOffset(offsets, pdfBytes);
        writeBytes(pdfBytes, fontF2Obj + " 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>\nendobj\n");

        // Obj 5: Font F3
        recordOffset(offsets, pdfBytes);
        writeBytes(pdfBytes, fontF3Obj + " 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Oblique /Encoding /WinAnsiEncoding >>\nendobj\n");

        // Page Objects (Obj 6 .. 5 + totalPages)
        for (int i = 0; i < totalPages; i++) {
            int thisPageObj = firstPageObj + i;
            int thisStreamObj = firstStreamObj + i;

            recordOffset(offsets, pdfBytes);
            writeBytes(pdfBytes, String.format(Locale.US,
                    "%d 0 obj\n<< /Type /Page /Parent %d 0 R /MediaBox [0 0 %.2f %.2f] /Contents %d 0 R " +
                            "/Resources << /Font << /F1 %d 0 R /F2 %d 0 R /F3 %d 0 R >> >> >>\nendobj\n",
                    thisPageObj, pagesObj, PAGE_WIDTH, PAGE_HEIGHT, thisStreamObj, fontF1Obj, fontF2Obj, fontF3Obj));
        }

        // Content Stream Objects (Obj 6 + totalPages .. 5 + 2*totalPages)
        for (int i = 0; i < totalPages; i++) {
            int thisStreamObj = firstStreamObj + i;
            byte[] streamBytes = pages.get(i).stream.toByteArray();

            recordOffset(offsets, pdfBytes);
            writeBytes(pdfBytes, thisStreamObj + " 0 obj\n<< /Length " + streamBytes.length + " >>\nstream\r\n");
            pdfBytes.write(streamBytes);
            writeBytes(pdfBytes, "\r\nendstream\nendobj\n");
        }

        // Cross-Reference Table (xref)
        long startXref = pdfBytes.size();
        int totalObjects = 5 + 2 * totalPages;

        writeBytes(pdfBytes, "xref\n0 " + (totalObjects + 1) + "\n");
        writeBytes(pdfBytes, "0000000000 65535 f \r\n");
        for (int i = 1; i <= totalObjects; i++) {
            long off = offsets.get(i);
            writeBytes(pdfBytes, String.format(Locale.US, "%010d 00000 n \r\n", off));
        }

        // Trailer
        writeBytes(pdfBytes, "trailer\n<< /Size " + (totalObjects + 1) + " /Root " + catalogObj + " 0 R >>\n");
        writeBytes(pdfBytes, "startxref\n" + startXref + "\n%%EOF\n");

        // Write to destination file
        try (FileOutputStream fos = new FileOutputStream(targetFile)) {
            pdfBytes.writeTo(fos);
            fos.flush();
        }
    }

    private static void recordOffset(List<Long> offsets, ByteArrayOutputStream out) {
        offsets.add((long) out.size());
    }

    private static void writeBytes(ByteArrayOutputStream out, String s) throws IOException {
        out.write(s.getBytes(StandardCharsets.ISO_8859_1));
    }
}
