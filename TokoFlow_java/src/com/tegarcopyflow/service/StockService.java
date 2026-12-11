package com.tegarcopyflow.service;

import com.tegarcopyflow.database.DatabaseManager;
import com.tegarcopyflow.model.Product;
import com.tegarcopyflow.model.StockAdjustment;
import com.tegarcopyflow.model.StockBatch;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class StockService {
    private final DatabaseManager db;
    private final ProductService productService;

    public StockService() {
        this.db = DatabaseManager.getInstance();
        this.productService = new ProductService();
    }

    public StockBatch restock(long productId, double quantity, BigDecimal unitCost, String entryDate, String note) throws Exception {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Jumlah restock harus lebih dari 0");
        }
        if (unitCost == null || unitCost.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Harga beli modal tidak boleh negatif");
        }

        Product p = productService.getProductById(productId);
        if (p == null) throw new IllegalArgumentException("Produk tidak ditemukan");
        if (p.isService()) throw new IllegalArgumentException("Restock hanya untuk tipe PRODUCT fisik, bukan JASA");

        String date = (entryDate != null && !entryDate.trim().isEmpty())
                ? entryDate
                : LocalDate.now(ZoneId.of("Asia/Jakarta")).format(DateTimeFormatter.ISO_LOCAL_DATE);
        String nowIso = java.time.ZonedDateTime.now(ZoneId.of("Asia/Jakarta")).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);

        String sql = """
            INSERT INTO stock_batches (product_id, entry_date, quantity, remaining, unit_cost, note, created_at)
            VALUES (?, ?, ?, ?, ?, ?, ?)
        """;

        try (Connection conn = db.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setLong(1, productId);
            stmt.setString(2, date);
            stmt.setDouble(3, quantity);
            stmt.setDouble(4, quantity);
            stmt.setDouble(5, unitCost.doubleValue());
            stmt.setString(6, note != null && !note.trim().isEmpty() ? note : "Restock");
            stmt.setString(7, nowIso);
            stmt.executeUpdate();

            try (ResultSet gk = stmt.getGeneratedKeys()) {
                if (gk.next()) {
                    long newId = gk.getLong(1);
                    return new StockBatch(newId, productId, date, quantity, quantity, unitCost, note);
                }
            }
        }
        throw new SQLException("Gagal membuat batch restock baru.");
    }

    public StockAdjustment adjustStock(long productId, String type, double quantity, String reason,
                                      String adjustmentDate, BigDecimal unitCost, String direction) throws Exception {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Jumlah penyesuaian harus lebih dari 0");
        }
        if (type == null || !List.of("DAMAGE", "LOSS", "FOUND", "CORRECTION").contains(type.toUpperCase())) {
            throw new IllegalArgumentException("Tipe penyesuaian tidak valid (harus DAMAGE, LOSS, FOUND, atau CORRECTION)");
        }

        Product p = productService.getProductById(productId);
        if (p == null) throw new IllegalArgumentException("Produk tidak ditemukan");
        if (p.isService()) throw new IllegalArgumentException("Penyesuaian stok hanya untuk tipe PRODUCT fisik");

        String date = (adjustmentDate != null && !adjustmentDate.trim().isEmpty())
                ? adjustmentDate
                : LocalDate.now(ZoneId.of("Asia/Jakarta")).format(DateTimeFormatter.ISO_LOCAL_DATE);
        String nowIso = java.time.ZonedDateTime.now(ZoneId.of("Asia/Jakarta")).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);

        Connection conn = db.getConnection();
        boolean origAutoCommit = conn.getAutoCommit();

        try {
            conn.setAutoCommit(false);
            double signedQty = quantity;

            if ("DAMAGE".equalsIgnoreCase(type) || "LOSS".equalsIgnoreCase(type)) {
                signedQty = -quantity;
                reduceStockFifo(conn, productId, quantity);
            } else if ("FOUND".equalsIgnoreCase(type)) {
                signedQty = quantity;
                BigDecimal cost = determineBatchCost(conn, productId, unitCost);
                insertBatchInternal(conn, productId, date, quantity, cost, "Adjustment FOUND: " + (reason != null ? reason : ""), nowIso);
            } else if ("CORRECTION".equalsIgnoreCase(type)) {
                boolean isDown = "down".equalsIgnoreCase(direction) || quantity < 0;
                if (isDown) {
                    signedQty = -quantity;
                    reduceStockFifo(conn, productId, quantity);
                } else {
                    signedQty = quantity;
                    BigDecimal cost = determineBatchCost(conn, productId, unitCost);
                    insertBatchInternal(conn, productId, date, quantity, cost, "Adjustment CORRECTION: " + (reason != null ? reason : ""), nowIso);
                }
            }

            // Insert into stock_adjustments
            String insertAdjSql = """
                INSERT INTO stock_adjustments (product_id, adjustment_date, type, quantity, reason, unit_cost, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
            """;
            long newAdjId;
            try (PreparedStatement stmt = conn.prepareStatement(insertAdjSql, Statement.RETURN_GENERATED_KEYS)) {
                stmt.setLong(1, productId);
                stmt.setString(2, date);
                stmt.setString(3, type.toUpperCase());
                stmt.setDouble(4, signedQty);
                stmt.setString(5, reason);
                if (unitCost != null) {
                    stmt.setDouble(6, unitCost.doubleValue());
                } else {
                    stmt.setNull(6, Types.REAL);
                }
                stmt.setString(7, nowIso);
                stmt.executeUpdate();

                try (ResultSet gk = stmt.getGeneratedKeys()) {
                    if (gk.next()) {
                        newAdjId = gk.getLong(1);
                    } else {
                        throw new SQLException("Gagal mendapatkan ID penyesuaian stok.");
                    }
                }
            }

            conn.commit();
            return new StockAdjustment(newAdjId, productId, date, type.toUpperCase(), signedQty, reason, unitCost);
        } catch (Exception e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(origAutoCommit);
        }
    }

    public static class BatchDeduction {
        public long batchId;
        public double take;
        public BigDecimal unitCost;
        public BigDecimal totalCost;

        public BatchDeduction(long batchId, double take, BigDecimal unitCost, BigDecimal totalCost) {
            this.batchId = batchId;
            this.take = take;
            this.unitCost = unitCost;
            this.totalCost = totalCost;
        }
    }

    public List<BatchDeduction> reduceStockFifo(Connection conn, long productId, double qtyNeeded) throws SQLException {
        // Query active batches ordered by entry_date ASC, id ASC
        String sql = "SELECT * FROM stock_batches WHERE product_id = ? AND remaining > 0 ORDER BY entry_date ASC, id ASC";
        List<StockBatch> batches = new ArrayList<>();
        double totalAvail = 0;

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, productId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    StockBatch b = new StockBatch(
                            rs.getLong("id"),
                            rs.getLong("product_id"),
                            rs.getString("entry_date"),
                            rs.getDouble("quantity"),
                            rs.getDouble("remaining"),
                            BigDecimal.valueOf(rs.getDouble("unit_cost")),
                            rs.getString("note")
                    );
                    batches.add(b);
                    totalAvail += b.getRemaining();
                }
            }
        }

        if (totalAvail < qtyNeeded) {
            throw new IllegalStateException("Stok tidak cukup. Tersedia: " + totalAvail + ", diminta: " + qtyNeeded);
        }

        double left = qtyNeeded;
        List<BatchDeduction> deductions = new ArrayList<>();

        String updateSql = "UPDATE stock_batches SET remaining = ? WHERE id = ?";
        try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
            for (StockBatch b : batches) {
                if (left <= 0) break;
                double take = Math.min(b.getRemaining(), left);
                BigDecimal cost = b.getUnitCost().multiply(BigDecimal.valueOf(take)).setScale(2, RoundingMode.HALF_UP);
                deductions.add(new BatchDeduction(b.getId(), take, b.getUnitCost(), cost));

                double newRemaining = b.getRemaining() - take;
                updateStmt.setDouble(1, newRemaining);
                updateStmt.setLong(2, b.getId());
                updateStmt.executeUpdate();

                left -= take;
            }
        }

        return deductions;
    }

    private BigDecimal determineBatchCost(Connection conn, long productId, BigDecimal providedCost) throws SQLException {
        if (providedCost != null && providedCost.compareTo(BigDecimal.ZERO) >= 0) {
            return providedCost;
        }
        // Fallback to last batch cost
        String sql = "SELECT unit_cost FROM stock_batches WHERE product_id = ? ORDER BY id DESC LIMIT 1";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, productId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return BigDecimal.valueOf(rs.getDouble("unit_cost")).setScale(2, RoundingMode.HALF_UP);
                }
            }
        }
        return BigDecimal.ZERO;
    }

    private void insertBatchInternal(Connection conn, long productId, String date, double qty, BigDecimal cost, String note, String nowIso) throws SQLException {
        String insertSql = """
            INSERT INTO stock_batches (product_id, entry_date, quantity, remaining, unit_cost, note, created_at)
            VALUES (?, ?, ?, ?, ?, ?, ?)
        """;
        try (PreparedStatement stmt = conn.prepareStatement(insertSql)) {
            stmt.setLong(1, productId);
            stmt.setString(2, date);
            stmt.setDouble(3, qty);
            stmt.setDouble(4, qty);
            stmt.setDouble(5, cost.doubleValue());
            stmt.setString(6, note);
            stmt.setString(7, nowIso);
            stmt.executeUpdate();
        }
    }

    public List<StockBatch> getAllActiveBatches() {
        List<StockBatch> list = new ArrayList<>();
        String sql = """
            SELECT b.*, p.name AS product_name
            FROM stock_batches b
            JOIN products p ON b.product_id = p.id
            WHERE b.remaining > 0
            ORDER BY b.entry_date ASC, b.id ASC
        """;
        try (Connection conn = db.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                StockBatch b = new StockBatch(
                        rs.getLong("id"),
                        rs.getLong("product_id"),
                        rs.getString("entry_date"),
                        rs.getDouble("quantity"),
                        rs.getDouble("remaining"),
                        BigDecimal.valueOf(rs.getDouble("unit_cost")),
                        rs.getString("note")
                );
                b.setProductName(rs.getString("product_name"));
                b.setCreatedAt(rs.getString("created_at"));
                list.add(b);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }
}
