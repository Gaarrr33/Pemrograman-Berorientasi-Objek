package com.tegarcopyflow.service;

import com.tegarcopyflow.database.DatabaseManager;
import com.tegarcopyflow.model.*;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class ReportService {
    private final DatabaseManager db;
    private final ExpenseService expenseService;

    public ReportService() {
        this.db = DatabaseManager.getInstance();
        this.expenseService = new ExpenseService();
    }

    public static class PeriodRange {
        public String start; // YYYY-MM-DD
        public String end;   // YYYY-MM-DD

        public PeriodRange(String start, String end) {
            this.start = start;
            this.end = end;
        }
    }

    public PeriodRange calculatePeriodRange(String period, String customStart, String customEnd) {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Jakarta"));
        DateTimeFormatter fmt = DateTimeFormatter.ISO_LOCAL_DATE;

        if ("custom".equalsIgnoreCase(period) && customStart != null && customEnd != null) {
            return new PeriodRange(customStart, customEnd);
        }
        if ("weekly".equalsIgnoreCase(period)) {
            LocalDate monday = today.with(DayOfWeek.MONDAY);
            return new PeriodRange(monday.format(fmt), today.format(fmt));
        }
        if ("monthly".equalsIgnoreCase(period)) {
            LocalDate firstDayOfMonth = today.withDayOfMonth(1);
            return new PeriodRange(firstDayOfMonth.format(fmt), today.format(fmt));
        }
        if ("yearly".equalsIgnoreCase(period)) {
            LocalDate firstDayOfYear = today.withDayOfYear(1);
            return new PeriodRange(firstDayOfYear.format(fmt), today.format(fmt));
        }
        // daily
        return new PeriodRange(today.format(fmt), today.format(fmt));
    }

    public static class FullReportData {
        public String period;
        public String start;
        public String end;
        public ReportSummary summary;
        public List<Sale> sales = new ArrayList<>();
        public List<Expense> expenses = new ArrayList<>();
        public List<ProductReportStat> productStats = new ArrayList<>();
        public List<DailyReportStat> dailyStats = new ArrayList<>();
        public Map<String, BigDecimal> expensesByCategory = new LinkedHashMap<>();
    }

    public FullReportData generateReport(String period, String customStart, String customEnd) {
        PeriodRange range = calculatePeriodRange(period, customStart, customEnd);
        FullReportData data = new FullReportData();
        data.period = period;
        data.start = range.start;
        data.end = range.end;

        BigDecimal totalOmzet = BigDecimal.ZERO;
        BigDecimal totalHpp = BigDecimal.ZERO;

        Map<Long, ProductReportStat> productMap = new LinkedHashMap<>();
        Map<String, DailyReportStat> dailyMap = new TreeMap<>();

        // Fetch sales
        String salesSql = """
            SELECT * FROM sales
            WHERE status = 'COMPLETED'
            ORDER BY sale_date ASC, id ASC
        """;

        try (Connection conn = db.getConnection();
             PreparedStatement stmt = conn.prepareStatement(salesSql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                String saleDateRaw = rs.getString("sale_date");
                String saleDateDay = extractDateDay(saleDateRaw);

                if (saleDateDay.compareTo(range.start) >= 0 && saleDateDay.compareTo(range.end) <= 0) {
                    Sale s = new Sale(
                            rs.getLong("id"),
                            rs.getString("invoice_number"),
                            saleDateRaw,
                            BigDecimal.valueOf(rs.getDouble("total")),
                            BigDecimal.valueOf(rs.getDouble("total_cogs")),
                            BigDecimal.valueOf(rs.getDouble("gross_profit")),
                            rs.getString("payment_method"),
                            rs.getString("status"),
                            rs.getString("notes"),
                            rs.getString("created_at")
                    );
                    data.sales.add(s);

                    totalOmzet = totalOmzet.add(s.getTotal());
                    totalHpp = totalHpp.add(s.getTotalCogs());

                    dailyMap.computeIfAbsent(saleDateDay, DailyReportStat::new).addSale(s.getTotal(), s.getTotalCogs());
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        // Fetch sale items for product performance
        if (!data.sales.isEmpty()) {
            StringBuilder itemSql = new StringBuilder("SELECT * FROM sale_items WHERE sale_id IN (");
            for (int i = 0; i < data.sales.size(); i++) {
                itemSql.append(i == 0 ? "?" : ", ?");
            }
            itemSql.append(")");

            try (Connection conn = db.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(itemSql.toString())) {
                for (int i = 0; i < data.sales.size(); i++) {
                    stmt.setLong(i + 1, data.sales.get(i).getId());
                }
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        long prodId = rs.getLong("product_id");
                        String name = rs.getString("product_name");
                        String type = rs.getString("product_type");
                        double qty = rs.getDouble("quantity");
                        BigDecimal subtotal = BigDecimal.valueOf(rs.getDouble("subtotal"));
                        BigDecimal cogs = BigDecimal.valueOf(rs.getDouble("cogs"));
                        BigDecimal grossProfit = BigDecimal.valueOf(rs.getDouble("gross_profit"));

                        productMap.computeIfAbsent(prodId, id -> new ProductReportStat(id, name, type))
                                .addSale(qty, subtotal, cogs, grossProfit);
                    }
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        // Fetch expenses
        List<Expense> expenses = expenseService.getExpenses(range.start, range.end);
        data.expenses = expenses;
        BigDecimal totalExpenses = BigDecimal.ZERO;

        for (Expense e : expenses) {
            totalExpenses = totalExpenses.add(e.getAmount());
            data.expensesByCategory.merge(e.getCategory(), e.getAmount(), BigDecimal::add);

            String expDate = e.getExpenseDate();
            dailyMap.computeIfAbsent(expDate, DailyReportStat::new).addExpense(e.getAmount());
        }

        data.summary = new ReportSummary(totalOmzet, totalHpp, totalExpenses, data.sales.size());
        data.productStats = new ArrayList<>(productMap.values());
        data.productStats.sort((a, b) -> Double.compare(b.getQty(), a.getQty())); // best sellers first
        data.dailyStats = new ArrayList<>(dailyMap.values());

        return data;
    }

    private String extractDateDay(String raw) {
        if (raw == null || raw.trim().isEmpty()) return "";
        if (raw.length() >= 10) {
            return raw.substring(0, 10);
        }
        return raw;
    }

    public void exportReportToCsv(File targetFile, FullReportData report) throws Exception {
        try (PrintWriter writer = new PrintWriter(new FileWriter(targetFile, java.nio.charset.StandardCharsets.UTF_8))) {
            writer.println("LAPORAN KEUANGAN & LABA RUGI - TEGAR COPYFLOW");
            writer.println("Periode: " + report.period.toUpperCase() + " (" + report.start + " s/d " + report.end + ")");
            writer.println();

            writer.println("RINGKASAN UTAMA");
            writer.println("Indikator,Nilai");
            writer.println("Total Penjualan (Omzet),Rp " + report.summary.getOmzet());
            writer.println("HPP (Modal Terjual FIFO),Rp " + report.summary.getHpp());
            writer.println("Laba Kotor,Rp " + report.summary.getLabaKotor());
            writer.println("Margin Kotor," + String.format(Locale.US, "%.2f", report.summary.getMarginKotor()) + "%");
            writer.println("Biaya Operasional (Pengeluaran),Rp " + report.summary.getPengeluaran());
            writer.println("Laba Bersih Akhir,Rp " + report.summary.getLabaBersih());
            writer.println("Margin Bersih," + String.format(Locale.US, "%.2f", report.summary.getMarginBersih()) + "%");
            writer.println("Total Transaksi," + report.summary.getTransaksi());
            writer.println();

            writer.println("PERFORMA PENJUALAN PRODUK & JASA");
            writer.println("Nama Barang / Jasa,Tipe,Qty Terjual,Total Omzet,Total HPP,Laba Kotor,Margin %");
            for (ProductReportStat p : report.productStats) {
                writer.printf("\"%s\",%s,%.0f,%.2f,%.2f,%.2f,%.2f%%%n",
                        p.getProductName(),
                        p.getProductType(),
                        p.getQty(),
                        p.getOmzet().doubleValue(),
                        p.getHpp().doubleValue(),
                        p.getLaba().doubleValue(),
                        p.getMargin());
            }
            writer.println();

            writer.println("LOG TRANSAKSI PENJUALAN");
            writer.println("No Invoice,Tanggal,Metode Pembayaran,Total,HPP,Laba Kotor,Status,Catatan");
            for (Sale s : report.sales) {
                writer.printf("%s,%s,%s,%.2f,%.2f,%.2f,%s,\"%s\"%n",
                        s.getInvoiceNumber(),
                        s.getSaleDate(),
                        s.getPaymentMethod(),
                        s.getTotal().doubleValue(),
                        s.getTotalCogs().doubleValue(),
                        s.getGrossProfit().doubleValue(),
                        s.getStatus(),
                        s.getNotes() != null ? s.getNotes() : "");
            }
            writer.println();

            writer.println("DAFTAR PENGELUARAN OPERASIONAL");
            writer.println("Tanggal,Kategori,Deskripsi,Nominal,Catatan");
            for (Expense e : report.expenses) {
                writer.printf("%s,%s,\"%s\",%.2f,\"%s\"%n",
                        e.getExpenseDate(),
                        e.getCategory(),
                        e.getDescription(),
                        e.getAmount().doubleValue(),
                        e.getNotes() != null ? e.getNotes() : "");
            }
        }
    }

    public void exportReportToPdf(File targetFile, FullReportData report, StoreSettings settings) throws Exception {
        StoreSettings s = (settings != null) ? settings : new SettingsService().getSettings();
        PdfReportGenerator generator = new PdfReportGenerator(report, s);
        generator.generatePdf(targetFile);
    }

    public void exportReportToExcel(File targetFile, FullReportData report, StoreSettings settings) throws Exception {
        StoreSettings s = (settings != null) ? settings : new SettingsService().getSettings();
        ExcelReportGenerator generator = new ExcelReportGenerator(report, s);
        generator.generateExcel(targetFile);
    }
}
