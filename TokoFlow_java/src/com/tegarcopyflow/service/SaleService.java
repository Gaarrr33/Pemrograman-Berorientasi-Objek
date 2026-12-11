package com.tegarcopyflow.service;

import com.tegarcopyflow.database.DatabaseManager;
import com.tegarcopyflow.model.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class SaleService {
    private final DatabaseManager db;
    private final StockService stockService;
    private final ProductService productService;

    public SaleService() {
        this.db = DatabaseManager.getInstance();
        this.stockService = new StockService();
        this.productService = new ProductService();
    }

    public synchronized String generateInvoiceNumber(Connection conn) throws SQLException {
        String dateStr = LocalDate.now(ZoneId.of("Asia/Jakarta")).format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String prefix = "TRX-" + dateStr + "-";
        String sql = "SELECT invoice_number FROM sales WHERE invoice_number LIKE ? ORDER BY invoice_number DESC LIMIT 1";

        int seq = 1;
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, prefix + "%");
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String lastInv = rs.getString("invoice_number");
                    String[] parts = lastInv.split("-");
                    if (parts.length > 0) {
                        try {
                            seq = Integer.parseInt(parts[parts.length - 1]) + 1;
                        } catch (NumberFormatException ignored) {}
                    }
                }
            }
        }
        return prefix + String.format("%04d", seq);
    }

    public Sale createSale(List<CartItem> cartItems, String paymentMethod, String notes, String customSaleDate) throws Exception {
        if (cartItems == null || cartItems.isEmpty()) {
            throw new IllegalArgumentException("Item transaksi tidak boleh kosong");
        }
        if (paymentMethod == null || paymentMethod.trim().isEmpty()) {
            paymentMethod = "Cash";
        }

        try (Connection conn = db.getConnection()) {
            conn.setAutoCommit(false);

            String invoiceNumber = generateInvoiceNumber(conn);
            String nowIso = java.time.ZonedDateTime.now(ZoneId.of("Asia/Jakarta")).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
            String saleDate = (customSaleDate != null && !customSaleDate.trim().isEmpty()) ? customSaleDate : nowIso;

            // Prepare calculation containers
            BigDecimal total = BigDecimal.ZERO;
            BigDecimal totalCogs = BigDecimal.ZERO;

            List<SaleItem> preparedItems = new ArrayList<>();

            for (CartItem cartItem : cartItems) {
                Product p = cartItem.getProduct();
                if (p == null) throw new IllegalArgumentException("Produk tidak valid di keranjang");

                // Re-verify product from DB to ensure it's active
                Product fresh = productService.getProductById(p.getId());
                if (fresh == null || !fresh.isActive()) {
                    throw new IllegalStateException("Produk \"" + p.getName() + "\" tidak aktif atau sudah dihapus");
                }

                double qty = cartItem.getQuantity();
                if (qty <= 0) throw new IllegalArgumentException("Jumlah barang harus lebih dari 0");

                BigDecimal unitPrice = cartItem.getUnitPrice();
                BigDecimal subtotal = unitPrice.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);
                BigDecimal cogs = BigDecimal.ZERO;
                List<FifoAllocation> allocations = new ArrayList<>();

                if (fresh.isProduct()) {
                    // Reduce FIFO stock and compute exact HPP
                    List<StockService.BatchDeduction> deductions = stockService.reduceStockFifo(conn, fresh.getId(), qty);
                    for (StockService.BatchDeduction d : deductions) {
                        cogs = cogs.add(d.totalCost);
                        allocations.add(new FifoAllocation(null, null, d.batchId, d.take, d.unitCost, d.totalCost));
                    }
                } else {
                    // SERVICE: HPP = qty * costPerUnit
                    cogs = fresh.getCostPerUnit().multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);
                }

                BigDecimal grossProfit = subtotal.subtract(cogs).setScale(2, RoundingMode.HALF_UP);

                SaleItem item = new SaleItem(null, null, fresh.getId(), fresh.getName(), fresh.getType(),
                        qty, unitPrice, subtotal, cogs, grossProfit);
                item.setAllocations(allocations);
                preparedItems.add(item);

                total = total.add(subtotal);
                totalCogs = totalCogs.add(cogs);
            }

            BigDecimal totalGrossProfit = total.subtract(totalCogs).setScale(2, RoundingMode.HALF_UP);

            // Insert into sales table
            String insertSaleSql = """
                INSERT INTO sales (invoice_number, sale_date, total, total_cogs, gross_profit, payment_method, status, notes, created_at)
                VALUES (?, ?, ?, ?, ?, ?, 'COMPLETED', ?, ?)
            """;
            long saleId;
            try (PreparedStatement stmt = conn.prepareStatement(insertSaleSql, Statement.RETURN_GENERATED_KEYS)) {
                stmt.setString(1, invoiceNumber);
                stmt.setString(2, saleDate);
                stmt.setDouble(3, total.doubleValue());
                stmt.setDouble(4, totalCogs.doubleValue());
                stmt.setDouble(5, totalGrossProfit.doubleValue());
                stmt.setString(6, paymentMethod);
                stmt.setString(7, notes != null && !notes.trim().isEmpty() ? notes.trim() : null);
                stmt.setString(8, nowIso);
                stmt.executeUpdate();

                try (ResultSet gk = stmt.getGeneratedKeys()) {
                    if (gk.next()) {
                        saleId = gk.getLong(1);
                    } else {
                        throw new SQLException("Gagal mendapatkan ID transaksi penjualan.");
                    }
                }
            }

            // Insert sale_items and fifo_allocations
            String insertItemSql = """
                INSERT INTO sale_items (sale_id, product_id, product_name, product_type, quantity, unit_price, subtotal, cogs, gross_profit)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
            String insertAllocSql = """
                INSERT INTO fifo_allocations (sale_item_id, batch_id, quantity, unit_cost, total_cost)
                VALUES (?, ?, ?, ?, ?)
            """;

            try (PreparedStatement itemStmt = conn.prepareStatement(insertItemSql, Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement allocStmt = conn.prepareStatement(insertAllocSql)) {

                for (SaleItem item : preparedItems) {
                    item.setSaleId(saleId);
                    itemStmt.setLong(1, saleId);
                    itemStmt.setLong(2, item.getProductId());
                    itemStmt.setString(3, item.getProductName());
                    itemStmt.setString(4, item.getProductType());
                    itemStmt.setDouble(5, item.getQuantity());
                    itemStmt.setDouble(6, item.getUnitPrice().doubleValue());
                    itemStmt.setDouble(7, item.getSubtotal().doubleValue());
                    itemStmt.setDouble(8, item.getCogs().doubleValue());
                    itemStmt.setDouble(9, item.getGrossProfit().doubleValue());
                    itemStmt.executeUpdate();

                    long itemId;
                    try (ResultSet gk = itemStmt.getGeneratedKeys()) {
                        if (gk.next()) {
                            itemId = gk.getLong(1);
                            item.setId(itemId);
                        } else {
                            throw new SQLException("Gagal mendapatkan ID item transaksi.");
                        }
                    }

                    // Insert FIFO allocations for item
                    for (FifoAllocation a : item.getAllocations()) {
                        a.setSaleItemId(itemId);
                        allocStmt.setLong(1, itemId);
                        allocStmt.setLong(2, a.getBatchId());
                        allocStmt.setDouble(3, a.getQuantity());
                        allocStmt.setDouble(4, a.getUnitCost().doubleValue());
                        allocStmt.setDouble(5, a.getTotalCost().doubleValue());
                        allocStmt.executeUpdate();
                    }
                }
            }

            conn.commit();

            Sale sale = new Sale(saleId, invoiceNumber, saleDate, total, totalCogs, totalGrossProfit, paymentMethod, "COMPLETED", notes, nowIso);
            sale.setItems(preparedItems);
            return sale;
        }
    }

    public void cancelSale(long saleId) throws Exception {
        Sale sale = getSaleDetail(saleId);
        if (sale == null) throw new IllegalArgumentException("Transaksi tidak ditemukan.");
        if (sale.isCancelled()) throw new IllegalStateException("Transaksi sudah berstatus DIBATALKAN.");

        try (Connection conn = db.getConnection()) {
            conn.setAutoCommit(false);

            // Restore FIFO allocations to batches
            String restoreSql = """
                UPDATE stock_batches
                SET remaining = MIN(remaining + ?, quantity)
                WHERE id = ?
            """;
            try (PreparedStatement restoreStmt = conn.prepareStatement(restoreSql)) {
                for (SaleItem item : sale.getItems()) {
                    for (FifoAllocation alloc : item.getAllocations()) {
                        restoreStmt.setDouble(1, alloc.getQuantity());
                        restoreStmt.setLong(2, alloc.getBatchId());
                        restoreStmt.executeUpdate();
                    }
                }
            }

            // Mark sale as CANCELLED
            String cancelSql = "UPDATE sales SET status = 'CANCELLED' WHERE id = ?";
            try (PreparedStatement cancelStmt = conn.prepareStatement(cancelSql)) {
                cancelStmt.setLong(1, saleId);
                cancelStmt.executeUpdate();
            }

            conn.commit();
        }
    }

    public List<Sale> getRecentSales(int limit) {
        List<Sale> list = new ArrayList<>();
        String sql = "SELECT * FROM sales ORDER BY sale_date DESC, id DESC LIMIT ?";
        try (Connection conn = db.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, limit);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToSale(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<Sale> getAllSales() {
        List<Sale> list = new ArrayList<>();
        String sql = "SELECT * FROM sales ORDER BY sale_date DESC, id DESC";
        try (Connection conn = db.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(mapRowToSale(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public Sale getSaleDetail(long saleId) {
        String sql = "SELECT * FROM sales WHERE id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, saleId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    Sale sale = mapRowToSale(rs);

                    // Load items
                    List<SaleItem> items = new ArrayList<>();
                    String itemSql = "SELECT * FROM sale_items WHERE sale_id = ? ORDER BY id ASC";
                    try (PreparedStatement itemStmt = conn.prepareStatement(itemSql)) {
                        itemStmt.setLong(1, saleId);
                        try (ResultSet itemRs = itemStmt.executeQuery()) {
                            while (itemRs.next()) {
                                SaleItem it = new SaleItem(
                                        itemRs.getLong("id"),
                                        itemRs.getLong("sale_id"),
                                        itemRs.getLong("product_id"),
                                        itemRs.getString("product_name"),
                                        itemRs.getString("product_type"),
                                        itemRs.getDouble("quantity"),
                                        BigDecimal.valueOf(itemRs.getDouble("unit_price")),
                                        BigDecimal.valueOf(itemRs.getDouble("subtotal")),
                                        BigDecimal.valueOf(itemRs.getDouble("cogs")),
                                        BigDecimal.valueOf(itemRs.getDouble("gross_profit"))
                                );

                                // Load allocations for this item
                                String allocSql = "SELECT * FROM fifo_allocations WHERE sale_item_id = ?";
                                try (PreparedStatement allocStmt = conn.prepareStatement(allocSql)) {
                                    allocStmt.setLong(1, it.getId());
                                    try (ResultSet allocRs = allocStmt.executeQuery()) {
                                        List<FifoAllocation> allocs = new ArrayList<>();
                                        while (allocRs.next()) {
                                            allocs.add(new FifoAllocation(
                                                    allocRs.getLong("id"),
                                                    allocRs.getLong("sale_item_id"),
                                                    allocRs.getLong("batch_id"),
                                                    allocRs.getDouble("quantity"),
                                                    BigDecimal.valueOf(allocRs.getDouble("unit_cost")),
                                                    BigDecimal.valueOf(allocRs.getDouble("total_cost"))
                                            ));
                                        }
                                        it.setAllocations(allocs);
                                    }
                                }
                                items.add(it);
                            }
                        }
                    }
                    sale.setItems(items);
                    return sale;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    private Sale mapRowToSale(ResultSet rs) throws SQLException {
        return new Sale(
                rs.getLong("id"),
                rs.getString("invoice_number"),
                rs.getString("sale_date"),
                BigDecimal.valueOf(rs.getDouble("total")),
                BigDecimal.valueOf(rs.getDouble("total_cogs")),
                BigDecimal.valueOf(rs.getDouble("gross_profit")),
                rs.getString("payment_method"),
                rs.getString("status"),
                rs.getString("notes"),
                rs.getString("created_at")
        );
    }
}
