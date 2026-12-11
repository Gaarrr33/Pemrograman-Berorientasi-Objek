package com.tegarcopyflow.test;

import com.tegarcopyflow.database.DatabaseManager;
import com.tegarcopyflow.model.*;
import com.tegarcopyflow.service.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public class AppTestSuite {
    private static int testsRun = 0;
    private static int testsPassed = 0;

    public static void main(String[] args) {
        System.out.println("==============================================================");
        System.out.println("🚀 Menjalankan Rangkaian Pengujian Aplikasi Tegar CopyFlow Java");
        System.out.println("==============================================================");

        DatabaseManager db = DatabaseManager.getInstance();
        ProductService productService = new ProductService();
        StockService stockService = new StockService();
        SaleService saleService = new SaleService();
        ExpenseService expenseService = new ExpenseService();
        ReportService reportService = new ReportService();

        try {
            // Test 1: Verify Initial Products & Stock Calculation
            test("Verifikasi Produk Awal & Stok", () -> {
                List<Product> products = productService.getAllProducts(true);
                assertTrue(products.size() >= 16, "Jumlah produk awal harus minimal 16 item");

                Product kertasA4 = null;
                for (Product p : products) {
                    if (p.getName().contains("Kertas HVS A4 SiDU")) {
                        kertasA4 = p;
                        break;
                    }
                }
                assertNotNull(kertasA4, "Kertas HVS A4 SiDU harus ditemukan");
                assertTrue(kertasA4.getStock() > 0, "Stok Kertas HVS A4 SiDU harus > 0");
                assertTrue(kertasA4.getInventoryValue().compareTo(BigDecimal.ZERO) > 0, "Nilai persediaan harus > 0");
            });

            // Test 2: Add New Product and Verify Pricing History
            test("Tambah Produk Baru & Riwayat Harga", () -> {
                Product newProd = new Product(null, "Test Spidol Snowman Boardmarker", "Alat Tulis", "PRODUCT", "Pcs",
                        BigDecimal.valueOf(10000), BigDecimal.ZERO, 5, true);
                Product saved = productService.addProduct(newProd, 20, BigDecimal.valueOf(7000), null);
                assertNotNull(saved.getId(), "ID produk harus ter-generate");
                assertEquals(20.0, saved.getStock(), "Stok awal harus 20");

                List<SellingPriceHistory> hist = productService.getPriceHistoryForProduct(saved.getId());
                assertTrue(!hist.isEmpty(), "Riwayat harga awal harus tersimpan");
                assertEquals(BigDecimal.valueOf(10000).setScale(2, RoundingMode.HALF_UP), hist.get(0).getNewPrice(), "Harga awal harus 10000");
            });

            // Shared reference for FIFO tests
            final Product[] sharedFifoProd = new Product[1];

            // Test 3: Restock FIFO (Creating multiple batches with different purchase prices)
            test("Restock Batch Baru FIFO dengan Harga Berbeda", () -> {
                String uniqueName = "Test Binder Clip " + System.currentTimeMillis();
                Product testProd = new Product(null, uniqueName, "Alat Tulis", "PRODUCT", "Kotak",
                        BigDecimal.valueOf(15000), BigDecimal.ZERO, 3, true);
                testProd = productService.addProduct(testProd, 10, BigDecimal.valueOf(8000), "2026-01-01"); // Batch 1 @ 8000

                // Restock Batch 2 @ 9000
                StockBatch b2 = stockService.restock(testProd.getId(), 10, BigDecimal.valueOf(9000), "2026-01-02", "Restock Batch 2");
                assertNotNull(b2.getId(), "Batch 2 harus tersimpan");

                Product refreshed = productService.getProductById(testProd.getId());
                assertEquals(20.0, refreshed.getStock(), "Total stok harus 20");
                // Expected inventory value = 10*8000 + 10*9000 = 80000 + 90000 = 170000
                assertEquals(BigDecimal.valueOf(170000).setScale(2, RoundingMode.HALF_UP), refreshed.getInventoryValue(), "Nilai aset persediaan harus 170.000");
                sharedFifoProd[0] = refreshed;
            });

            // Test 4: Accurate FIFO Allocation on Sale
            test("Alokasi FIFO Akurat saat Transaksi Penjualan", () -> {
                Product target = sharedFifoProd[0];
                assertNotNull(target, "Target produk harus ada");

                // We sell 15 units.
                // FIFO rule: 10 units from Batch 1 @ 8000 (= 80,000) + 5 units from Batch 2 @ 9000 (= 45,000)
                // Expected COGS (HPP) = 80,000 + 45,000 = 125,000
                // Expected Total = 15 * 15,000 = 225,000
                // Expected Gross Profit = 225,000 - 125,000 = 100,000
                List<CartItem> cart = List.of(new CartItem(target, 15));
                Sale sale = saleService.createSale(cart, "Cash", "Test FIFO Sale", null);

                assertNotNull(sale.getId(), "Transaksi penjualan harus tersimpan");
                assertEquals(BigDecimal.valueOf(225000).setScale(2, RoundingMode.HALF_UP), sale.getTotal(), "Total penjualan harus 225.000");
                assertEquals(BigDecimal.valueOf(125000).setScale(2, RoundingMode.HALF_UP), sale.getTotalCogs(), "HPP FIFO harus tepat 125.000");
                assertEquals(BigDecimal.valueOf(100000).setScale(2, RoundingMode.HALF_UP), sale.getGrossProfit(), "Laba kotor harus tepat 100.000");

                // Check remaining stock: 20 - 15 = 5 units left (in Batch 2)
                Product after = productService.getProductById(target.getId());
                assertEquals(5.0, after.getStock(), "Sisa stok harus 5");
                // Remaining value = 5 * 9000 = 45000
                assertEquals(BigDecimal.valueOf(45000).setScale(2, RoundingMode.HALF_UP), after.getInventoryValue(), "Sisa nilai persediaan harus 45.000");
                sharedFifoProd[0] = after;
            });

            // Test 5: Sales Cancellation & Batch Restoration
            test("Pembatalan Transaksi & Restore Stok FIFO", () -> {
                Product target = sharedFifoProd[0];
                assertNotNull(target, "Target produk harus ada");

                // Create a temporary sale of 3 units
                List<CartItem> cart = List.of(new CartItem(target, 3));
                Sale sale = saleService.createSale(cart, "Transfer", "Temp Sale", null);

                Product mid = productService.getProductById(target.getId());
                assertEquals(2.0, mid.getStock(), "Stok setelah transaksi harus 2");

                // Cancel the sale
                saleService.cancelSale(sale.getId());

                Sale cancelled = saleService.getSaleDetail(sale.getId());
                assertEquals("CANCELLED", cancelled.getStatus(), "Status harus CANCELLED");

                // Stock should be restored to 5
                Product restored = productService.getProductById(target.getId());
                assertEquals(5.0, restored.getStock(), "Stok harus kembali menjadi 5 setelah pembatalan");
            });

            // Test 6: Stock Adjustments (DAMAGE & FOUND)
            test("Penyesuaian Stok (DAMAGE & FOUND)", () -> {
                Product p = new Product(null, "Test Kertas Kalkir", "Kertas", "PRODUCT", "Rim",
                        BigDecimal.valueOf(70000), BigDecimal.ZERO, 2, true);
                p = productService.addProduct(p, 10, BigDecimal.valueOf(50000), null);

                // 2 units DAMAGED
                stockService.adjustStock(p.getId(), "DAMAGE", 2, "Terkena air", null, null, null);
                Product afterDamage = productService.getProductById(p.getId());
                assertEquals(8.0, afterDamage.getStock(), "Stok setelah barang rusak harus 8");

                // 1 unit FOUND
                stockService.adjustStock(p.getId(), "FOUND", 1, "Ditemukan di rak atas", null, BigDecimal.valueOf(50000), null);
                Product afterFound = productService.getProductById(p.getId());
                assertEquals(9.0, afterFound.getStock(), "Stok setelah barang ditemukan harus 9");
            });

            // Test 7: Operational Expenses
            test("Pencatatan Pengeluaran Operasional", () -> {
                Expense exp = new Expense(null, "2026-10-27", "Listrik", "Token PLN Test", BigDecimal.valueOf(50000), "Catatan test");
                Expense saved = expenseService.addExpense(exp);
                assertNotNull(saved.getId(), "ID pengeluaran harus terbuat");

                List<Expense> expenses = expenseService.getExpenses("2026-10-27", "2026-10-27");
                assertTrue(!expenses.isEmpty(), "Daftar pengeluaran hari ini harus berisi data");
            });

            // Test 8: Financial Report Calculation (Omzet, HPP, Laba Bersih, Margin)
            test("Kalkulasi Laporan Keuangan & Margin Laba", () -> {
                ReportService.FullReportData report = reportService.generateReport("daily", null, null);
                assertNotNull(report.summary, "Ringkasan laporan tidak boleh null");

                BigDecimal omzet = report.summary.getOmzet();
                BigDecimal hpp = report.summary.getHpp();
                BigDecimal labaKotor = report.summary.getLabaKotor();
                BigDecimal exp = report.summary.getPengeluaran();
                BigDecimal labaBersih = report.summary.getLabaBersih();

                assertEquals(omzet.subtract(hpp), labaKotor, "Laba kotor harus = Omzet - HPP");
                assertEquals(labaKotor.subtract(exp), labaBersih, "Laba bersih harus = Laba Kotor - Pengeluaran");

                if (omzet.compareTo(BigDecimal.ZERO) > 0) {
                    double expectedMarginKotor = labaKotor.divide(omzet, 4, RoundingMode.HALF_UP).doubleValue() * 100.0;
                    assertEquals(expectedMarginKotor, report.summary.getMarginKotor(), 0.05, "Margin kotor % harus akurat");
                }
            });

            // Test 9: Export Financial Report to PDF (Pure Java PDF Engine)
            test("Ekspor Laporan Keuangan ke Dokumen PDF (ISO-32000)", () -> {
                ReportService.FullReportData report = reportService.generateReport("monthly", null, null);
                java.io.File testPdf = new java.io.File("test_report.pdf");
                if (testPdf.exists()) testPdf.delete();

                reportService.exportReportToPdf(testPdf, report, null);

                assertTrue(testPdf.exists(), "File PDF harus berhasil dibuat");
                assertTrue(testPdf.length() > 500, "Ukuran file PDF harus valid (> 500 bytes)");

                // Verify PDF signature header and EOF trailer
                byte[] bytes = java.nio.file.Files.readAllBytes(testPdf.toPath());
                String content = new String(bytes, java.nio.charset.StandardCharsets.ISO_8859_1);
                assertTrue(content.startsWith("%PDF-1.4"), "Header file harus standar %PDF-1.4");
                assertTrue(content.contains("%%EOF"), "Trailer file PDF harus diakhiri dengan %%EOF");
                assertTrue(content.contains("/Type /Page"), "Struktur PDF harus memiliki setidaknya satu halaman (/Type /Page)");
                assertTrue(content.contains("/Helvetica-Bold"), "Font Helvetica-Bold harus terdaftar dalam resource dictionary");

                // Clean up test file
                testPdf.delete();
            });

            // Test 10: Export Financial Report to Formatted Excel (.xls)
            test("Ekspor Laporan Keuangan ke Excel Spreadsheet (.xls)", () -> {
                ReportService.FullReportData report = reportService.generateReport("monthly", null, null);
                java.io.File testXls = new java.io.File("test_report.xls");
                if (testXls.exists()) testXls.delete();

                reportService.exportReportToExcel(testXls, report, null);

                assertTrue(testXls.exists(), "File Excel (.xls) harus berhasil dibuat");
                assertTrue(testXls.length() > 500, "Ukuran file Excel harus valid (> 500 bytes)");

                String content = java.nio.file.Files.readString(testXls.toPath(), java.nio.charset.StandardCharsets.UTF_8);
                assertTrue(content.contains("urn:schemas-microsoft-com:office:excel"), "File harus memiliki header schema Excel");
                assertTrue(content.contains("TOTAL OMZET"), "File Excel harus memiliki tabel Ringkasan Eksekutif");
                assertTrue(content.contains("PERFORMA PENJUALAN PRODUK"), "File Excel harus memiliki tabel Performa Produk");
                assertTrue(content.contains("mso-number-format"), "File Excel harus memiliki format number cell mso-number-format");

                testXls.delete();
            });

        } catch (Throwable t) {
            System.err.println("Fatal error during tests: " + t.getMessage());
            t.printStackTrace();
        }

        System.out.println("==============================================================");
        System.out.println("📊 HASIL PENGUJIAN: " + testsPassed + " / " + testsRun + " tes BERHASIL (" +
                (testsPassed == testsRun ? "100% SUKSES" : "ADA KESALAHAN") + ")");
        System.out.println("==============================================================");

        if (testsPassed != testsRun) {
            System.exit(1);
        }
    }

    private static void test(String name, TestCase testCase) {
        testsRun++;
        try {
            testCase.run();
            testsPassed++;
            System.out.println("  [PASSED] " + name);
        } catch (Throwable t) {
            System.err.println("  [FAILED] " + name + " -> " + t.getMessage());
            t.printStackTrace();
        }
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) throw new AssertionError("AssertTrue gagal: " + message);
    }

    private static void assertNotNull(Object obj, String message) {
        if (obj == null) throw new AssertionError("AssertNotNull gagal: " + message);
    }

    private static void assertEquals(Object expected, Object actual, String message) {
        if (expected == null && actual == null) return;
        if (expected == null || !expected.equals(actual)) {
            throw new AssertionError(message + " (Expected: " + expected + ", Actual: " + actual + ")");
        }
    }

    private static void assertEquals(double expected, double actual, double delta, String message) {
        if (Math.abs(expected - actual) > delta) {
            throw new AssertionError(message + " (Expected: " + expected + ", Actual: " + actual + ")");
        }
    }

    @FunctionalInterface
    interface TestCase {
        void run() throws Throwable;
    }
}
