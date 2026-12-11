package com.tegarcopyflow.service;

import com.tegarcopyflow.model.Expense;
import com.tegarcopyflow.model.ProductReportStat;
import com.tegarcopyflow.model.Sale;
import com.tegarcopyflow.model.StoreSettings;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;

/**
 * Enterprise-grade Excel Spreadsheet (.xls) Generator.
 * Generates an Excel-compliant styled workbook with clean color palette,
 * cell formatting, mso-number-formats (currency, percentage, text protection),
 * executive 8-KPI summary cards, and comprehensive financial tables.
 */
public class ExcelReportGenerator {

    private final ReportService.FullReportData report;
    private final StoreSettings settings;
    private final DecimalFormat rupiahFormat;

    public ExcelReportGenerator(ReportService.FullReportData report, StoreSettings settings) {
        this.report = report;
        this.settings = settings != null ? settings : new StoreSettings();

        DecimalFormatSymbols symbols = new DecimalFormatSymbols(new Locale("id", "ID"));
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');
        this.rupiahFormat = new DecimalFormat("#,##0", symbols);
    }

    public void generateExcel(File targetFile) throws Exception {
        try (PrintWriter w = new PrintWriter(new OutputStreamWriter(new FileOutputStream(targetFile), StandardCharsets.UTF_8))) {
            w.println("<html xmlns:o=\"urn:schemas-microsoft-com:office:office\" xmlns:x=\"urn:schemas-microsoft-com:office:excel\" xmlns=\"http://www.w3.org/TR/REC-html40\">");
            w.println("<head>");
            w.println("<meta http-equiv=\"Content-Type\" content=\"text/html; charset=UTF-8\">");
            w.println("<!--[if gte mso 9]>");
            w.println("<xml>");
            w.println(" <x:ExcelWorkbook>");
            w.println("  <x:ExcelWorksheets>");
            w.println("   <x:ExcelWorksheet>");
            w.println("    <x:Name>Laporan Keuangan</x:Name>");
            w.println("    <x:WorksheetOptions>");
            w.println("     <x:DisplayGridlines/>");
            w.println("    </x:WorksheetOptions>");
            w.println("   </x:ExcelWorksheet>");
            w.println("  </x:ExcelWorksheets>");
            w.println(" </x:ExcelWorkbook>");
            w.println("</xml>");
            w.println("<![endif]-->");

            // CSS Styles for Excel
            w.println("<style>");
            w.println("body { font-family: 'Segoe UI', Calibri, Arial, sans-serif; font-size: 11pt; color: #0F172A; }");
            w.println("table { border-collapse: collapse; margin-bottom: 24px; }");
            w.println(".store-name { font-size: 18pt; font-weight: bold; color: #1E3A8A; }");
            w.println(".store-sub { font-size: 10pt; color: #64748B; }");
            w.println(".doc-title { font-size: 15pt; font-weight: bold; color: #0F172A; }");
            w.println(".section-header { font-size: 12pt; font-weight: bold; background-color: #1E3A8A; color: #FFFFFF; padding: 8px 12px; }");
            w.println(".section-sub { font-size: 11pt; font-weight: bold; background-color: #334155; color: #FFFFFF; padding: 6px 10px; }");
            w.println(".kpi-card { border: 1px solid #CBD5E1; padding: 10px; background-color: #FFFFFF; vertical-align: top; }");
            w.println(".kpi-title { font-size: 9pt; font-weight: bold; color: #64748B; text-transform: uppercase; }");
            w.println(".kpi-val { font-size: 14pt; font-weight: bold; color: #0F172A; mso-number-format:\"\\#\\,\\#\\#0\"; }");
            w.println(".kpi-sub { font-size: 8.5pt; color: #10B981; font-weight: bold; }");
            w.println(".th-col { background-color: #1E293B; color: #FFFFFF; font-weight: bold; text-align: center; border: 1px solid #64748B; padding: 6px 8px; font-size: 10pt; }");
            w.println(".td-text { text-align: left; border: 1px solid #E2E8F0; padding: 5px 8px; }");
            w.println(".td-center { text-align: center; border: 1px solid #E2E8F0; padding: 5px 8px; }");
            w.println(".td-invoice { text-align: left; border: 1px solid #E2E8F0; padding: 5px 8px; mso-number-format:\"\\@\"; font-weight: bold; color: #1E3A8A; }");
            w.println(".td-num { text-align: right; border: 1px solid #E2E8F0; padding: 5px 8px; mso-number-format:\"\\#\\,\\#\\#0\"; }");
            w.println(".td-profit { text-align: right; border: 1px solid #E2E8F0; padding: 5px 8px; color: #16A34A; font-weight: bold; mso-number-format:\"\\#\\,\\#\\#0\"; }");
            w.println(".td-pct { text-align: right; border: 1px solid #E2E8F0; padding: 5px 8px; mso-number-format:\"0\\.0%\"; }");
            w.println(".zebra { background-color: #F8FAFC; }");
            w.println(".total-row { background-color: #EFF6FF; font-weight: bold; border-top: 2px solid #2563EB; border-bottom: 2px solid #2563EB; padding: 6px 8px; }");
            w.println("</style>");
            w.println("</head>");
            w.println("<body>");

            // 1. KOP TOKO & INFO DOKUMEN
            w.println("<table width=\"100%\">");
            w.println(" <tr>");
            w.println("  <td colspan=\"5\" class=\"store-name\">" + escapeHtml(settings.getName() != null ? settings.getName().toUpperCase() : "TEGAR COPYFLOW") + "</td>");
            w.println("  <td colspan=\"3\" align=\"right\" class=\"doc-title\">LAPORAN KEUANGAN & LABA RUGI</td>");
            w.println(" </tr>");
            w.println(" <tr>");
            w.println("  <td colspan=\"5\" class=\"store-sub\">" + escapeHtml(settings.getTagline() != null ? settings.getTagline() : "Kelola bisnis fotocopy & ATK dengan mudah") + "</td>");
            w.println("  <td colspan=\"3\" align=\"right\" class=\"store-sub\"><b>Periode:</b> " + report.period.toUpperCase() + " (" + report.start + " s/d " + report.end + ")</td>");
            w.println(" </tr>");
            w.println(" <tr>");
            w.println("  <td colspan=\"5\" class=\"store-sub\">" + escapeHtml(settings.getAddress() != null ? settings.getAddress() : "") + " | WA: " + escapeHtml(settings.getPhone() != null ? settings.getPhone() : "") + "</td>");
            w.println("  <td colspan=\"3\" align=\"right\" class=\"store-sub\"><b>Waktu Ekspor:</b> " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")) + " WIB</td>");
            w.println(" </tr>");
            w.println("</table>");
            w.println("<br>");

            // 2. RINGKASAN EKSEKUTIF (8 METRIK KPI SEPERTI DI TAMPILAN APLIKASI)
            w.println("<table width=\"100%\">");
            w.println(" <tr><td colspan=\"8\" class=\"section-header\">RINGKASAN EKSEKUTIF KEUANGAN (8 METRIK UTAMA)</td></tr>");
            
            // Baris 1: Omzet, HPP, Laba Kotor, Pengeluaran
            w.println(" <tr>");
            w.println("  <td colspan=\"2\" class=\"kpi-card\"><div class=\"kpi-title\">TOTAL OMZET</div><div class=\"kpi-val\">Rp " + rupiahFormat.format(report.summary.getOmzet()) + "</div><div class=\"kpi-sub\">" + report.summary.getTransaksi() + " Transaksi Selesai</div></td>");
            w.println("  <td colspan=\"2\" class=\"kpi-card\"><div class=\"kpi-title\">HPP MODAL (FIFO)</div><div class=\"kpi-val\">Rp " + rupiahFormat.format(report.summary.getHpp()) + "</div><div class=\"kpi-sub\" style=\"color:#64748B;\">Modal Pokok Terjual</div></td>");
            w.println("  <td colspan=\"2\" class=\"kpi-card\"><div class=\"kpi-title\">LABA KOTOR</div><div class=\"kpi-val\" style=\"color:#16A34A;\">Rp " + rupiahFormat.format(report.summary.getLabaKotor()) + "</div><div class=\"kpi-sub\">Margin: " + String.format(Locale.US, "%.1f%%", report.summary.getMarginKotor()) + "</div></td>");
            w.println("  <td colspan=\"2\" class=\"kpi-card\"><div class=\"kpi-title\">PENGELUARAN OPERASIONAL</div><div class=\"kpi-val\" style=\"color:#DC2626;\">Rp " + rupiahFormat.format(report.summary.getPengeluaran()) + "</div><div class=\"kpi-sub\" style=\"color:#DC2626;\">" + report.expenses.size() + " Catatan Beban</div></td>");
            w.println(" </tr>");

            // Baris 2: Laba Bersih, Margin Kotor, Margin Bersih, Total Transaksi
            w.println(" <tr>");
            w.println("  <td colspan=\"2\" class=\"kpi-card\" style=\"background-color:#F0FDF4; border:2px solid #86EFAC;\"><div class=\"kpi-title\">LABA BERSIH AKHIR</div><div class=\"kpi-val\" style=\"color:#15803D;\">Rp " + rupiahFormat.format(report.summary.getLabaBersih()) + "</div><div class=\"kpi-sub\" style=\"color:#15803D;\">Margin Bersih: " + String.format(Locale.US, "%.1f%%", report.summary.getMarginBersih()) + "</div></td>");
            w.println("  <td colspan=\"2\" class=\"kpi-card\"><div class=\"kpi-title\">MARGIN KOTOR</div><div class=\"kpi-val\" style=\"color:#16A34A;\">" + String.format(Locale.US, "%.1f%%", report.summary.getMarginKotor()) + "</div><div class=\"kpi-sub\">(Laba Kotor / Omzet)</div></td>");
            w.println("  <td colspan=\"2\" class=\"kpi-card\"><div class=\"kpi-title\">MARGIN BERSIH</div><div class=\"kpi-val\" style=\"color:#0284C7;\">" + String.format(Locale.US, "%.1f%%", report.summary.getMarginBersih()) + "</div><div class=\"kpi-sub\">(Laba Bersih / Omzet)</div></td>");
            w.println("  <td colspan=\"2\" class=\"kpi-card\"><div class=\"kpi-title\">TOTAL TRANSAKSI</div><div class=\"kpi-val\" style=\"color:#1E293B;\">" + report.summary.getTransaksi() + "</div><div class=\"kpi-sub\" style=\"color:#64748B;\">Invoice Valid</div></td>");
            w.println(" </tr>");
            w.println("</table>");
            w.println("<br>");

            // 3. TABEL PERFORMA PENJUALAN PER PRODUK & JASA
            w.println("<table width=\"100%\">");
            w.println(" <tr><td colspan=\"7\" class=\"section-sub\">1. PERFORMA PENJUALAN PRODUK & JASA (URUT TERLARIS)</td></tr>");
            w.println(" <tr>");
            w.println("  <th class=\"th-col\" width=\"5%\">No</th>");
            w.println("  <th class=\"th-col\" width=\"35%\">Nama Barang / Jasa</th>");
            w.println("  <th class=\"th-col\" width=\"10%\">Tipe</th>");
            w.println("  <th class=\"th-col\" width=\"10%\">Qty Terjual</th>");
            w.println("  <th class=\"th-col\" width=\"14%\">Total Omzet (Rp)</th>");
            w.println("  <th class=\"th-col\" width=\"13%\">Total HPP FIFO (Rp)</th>");
            w.println("  <th class=\"th-col\" width=\"13%\">Laba Kotor (Rp)</th>");
            w.println(" </tr>");

            int pIdx = 0;
            double totQty = 0;
            BigDecimal totOmzet = BigDecimal.ZERO;
            BigDecimal totHpp = BigDecimal.ZERO;
            BigDecimal totLaba = BigDecimal.ZERO;

            for (ProductReportStat p : report.productStats) {
                pIdx++;
                totQty += p.getQty();
                totOmzet = totOmzet.add(p.getOmzet());
                totHpp = totHpp.add(p.getHpp());
                totLaba = totLaba.add(p.getLaba());

                String zCls = (pIdx % 2 == 0) ? " class=\"zebra\"" : "";
                w.println(" <tr" + zCls + ">");
                w.println("  <td class=\"td-center\">" + pIdx + "</td>");
                w.println("  <td class=\"td-text\"><b>" + escapeHtml(p.getProductName()) + "</b></td>");
                w.println("  <td class=\"td-center\">" + (p.getProductType().equalsIgnoreCase("SERVICE") ? "JASA" : "BARANG") + "</td>");
                w.println("  <td class=\"td-num\">" + String.format(Locale.US, "%,.0f", p.getQty()) + "</td>");
                w.println("  <td class=\"td-num\">" + rupiahFormat.format(p.getOmzet()) + "</td>");
                w.println("  <td class=\"td-num\">" + rupiahFormat.format(p.getHpp()) + "</td>");
                w.println("  <td class=\"td-profit\">" + rupiahFormat.format(p.getLaba()) + "</td>");
                w.println(" </tr>");
            }

            // Baris Total Produk
            w.println(" <tr class=\"total-row\">");
            w.println("  <td colspan=\"3\" align=\"center\"><b>TOTAL KESELURUHAN</b></td>");
            w.println("  <td class=\"td-num\"><b>" + String.format(Locale.US, "%,.0f", totQty) + "</b></td>");
            w.println("  <td class=\"td-num\"><b>" + rupiahFormat.format(totOmzet) + "</b></td>");
            w.println("  <td class=\"td-num\"><b>" + rupiahFormat.format(totHpp) + "</b></td>");
            w.println("  <td class=\"td-profit\"><b>" + rupiahFormat.format(totLaba) + "</b></td>");
            w.println(" </tr>");
            w.println("</table>");
            w.println("<br>");

            // 4. TABEL RINCIAN BIAYA OPERASIONAL
            w.println("<table width=\"100%\">");
            w.println(" <tr><td colspan=\"4\" class=\"section-sub\">2. RINCIAN PENGELUARAN OPERASIONAL TOKO</td></tr>");
            w.println(" <tr>");
            w.println("  <th class=\"th-col\" width=\"8%\">No</th>");
            w.println("  <th class=\"th-col\" width=\"52%\">Kategori Pengeluaran</th>");
            w.println("  <th class=\"th-col\" width=\"25%\">Total Nominal Biaya (Rp)</th>");
            w.println("  <th class=\"th-col\" width=\"15%\">Porsi Beban (%)</th>");
            w.println(" </tr>");

            int eIdx = 0;
            BigDecimal sumExp = report.summary.getPengeluaran();
            for (Map.Entry<String, BigDecimal> entry : report.expensesByCategory.entrySet()) {
                eIdx++;
                double pct = (sumExp.compareTo(BigDecimal.ZERO) > 0)
                        ? (entry.getValue().doubleValue() / sumExp.doubleValue()) * 100.0 : 0.0;
                String zCls = (eIdx % 2 == 0) ? " class=\"zebra\"" : "";

                w.println(" <tr" + zCls + ">");
                w.println("  <td class=\"td-center\">" + eIdx + "</td>");
                w.println("  <td class=\"td-text\">" + escapeHtml(entry.getKey()) + "</td>");
                w.println("  <td class=\"td-num\">" + rupiahFormat.format(entry.getValue()) + "</td>");
                w.println("  <td class=\"td-pct\">" + String.format(Locale.US, "%.1f%%", pct) + "</td>");
                w.println(" </tr>");
            }

            w.println(" <tr class=\"total-row\">");
            w.println("  <td colspan=\"2\" align=\"center\"><b>TOTAL BIAYA OPERASIONAL</b></td>");
            w.println("  <td class=\"td-num\" style=\"color:#DC2626;\"><b>" + rupiahFormat.format(sumExp) + "</b></td>");
            w.println("  <td class=\"td-pct\"><b>100.0%</b></td>");
            w.println(" </tr>");
            w.println("</table>");
            w.println("<br>");

            // 5. TABEL LOG TRANSAKSI PENJUALAN
            w.println("<table width=\"100%\">");
            w.println(" <tr><td colspan=\"8\" class=\"section-sub\">3. RIWAYAT TRANSAKSI PENJUALAN (" + report.sales.size() + " TRANSAKSI)</td></tr>");
            w.println(" <tr>");
            w.println("  <th class=\"th-col\" width=\"5%\">No</th>");
            w.println("  <th class=\"th-col\" width=\"18%\">No. Invoice</th>");
            w.println("  <th class=\"th-col\" width=\"18%\">Tanggal & Waktu</th>");
            w.println("  <th class=\"th-col\" width=\"11%\">Metode</th>");
            w.println("  <th class=\"th-col\" width=\"13%\">Total (Rp)</th>");
            w.println("  <th class=\"th-col\" width=\"13%\">HPP FIFO (Rp)</th>");
            w.println("  <th class=\"th-col\" width=\"12%\">Laba Kotor (Rp)</th>");
            w.println("  <th class=\"th-col\" width=\"10%\">Status</th>");
            w.println(" </tr>");

            int sIdx = 0;
            BigDecimal salesTot = BigDecimal.ZERO;
            BigDecimal salesHpp = BigDecimal.ZERO;
            BigDecimal salesLaba = BigDecimal.ZERO;

            for (Sale s : report.sales) {
                sIdx++;
                salesTot = salesTot.add(s.getTotal());
                salesHpp = salesHpp.add(s.getTotalCogs());
                salesLaba = salesLaba.add(s.getGrossProfit());

                String zCls = (sIdx % 2 == 0) ? " class=\"zebra\"" : "";
                String dStr = s.getSaleDate() != null
                        ? s.getSaleDate().replace('T', ' ').substring(0, Math.min(19, s.getSaleDate().length())) : "";

                w.println(" <tr" + zCls + ">");
                w.println("  <td class=\"td-center\">" + sIdx + "</td>");
                w.println("  <td class=\"td-invoice\">" + escapeHtml(s.getInvoiceNumber()) + "</td>");
                w.println("  <td class=\"td-center\">" + dStr + "</td>");
                w.println("  <td class=\"td-center\">" + escapeHtml(s.getPaymentMethod()) + "</td>");
                w.println("  <td class=\"td-num\">" + rupiahFormat.format(s.getTotal()) + "</td>");
                w.println("  <td class=\"td-num\">" + rupiahFormat.format(s.getTotalCogs()) + "</td>");
                w.println("  <td class=\"td-profit\">" + rupiahFormat.format(s.getGrossProfit()) + "</td>");
                w.println("  <td class=\"td-center\" style=\"font-weight:bold; color:" + ("CANCELLED".equalsIgnoreCase(s.getStatus()) ? "#DC2626" : "#16A34A") + ";\">" + s.getStatus() + "</td>");
                w.println(" </tr>");
            }

            w.println(" <tr class=\"total-row\">");
            w.println("  <td colspan=\"4\" align=\"center\"><b>TOTAL TRANSAKSI</b></td>");
            w.println("  <td class=\"td-num\"><b>" + rupiahFormat.format(salesTot) + "</b></td>");
            w.println("  <td class=\"td-num\"><b>" + rupiahFormat.format(salesHpp) + "</b></td>");
            w.println("  <td class=\"td-profit\"><b>" + rupiahFormat.format(salesLaba) + "</b></td>");
            w.println("  <td class=\"td-center\">-</td>");
            w.println(" </tr>");
            w.println("</table>");

            w.println("</body>");
            w.println("</html>");
        }
    }

    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
