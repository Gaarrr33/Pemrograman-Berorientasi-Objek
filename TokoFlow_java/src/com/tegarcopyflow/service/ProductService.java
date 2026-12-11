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
import java.util.Comparator;
import java.util.List;

public class ProductService {
    private final DatabaseManager db;

    public ProductService() {
        this.db = DatabaseManager.getInstance();
    }

    public List<Product> getAllProducts(boolean includeInactive) {
        List<Product> list = new ArrayList<>();
        String sql = "SELECT * FROM products" + (includeInactive ? "" : " WHERE is_active = 1") + " ORDER BY name ASC";

        try (Connection conn = db.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Product p = mapRowToProduct(rs);
                enrichStockAndValue(conn, p);
                list.add(p);
            }
        } catch (SQLException e) {
            System.err.println("Error fetching products: " + e.getMessage());
            e.printStackTrace();
        }
        return list;
    }

    public Product getProductById(long id) {
        String sql = "SELECT * FROM products WHERE id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    Product p = mapRowToProduct(rs);
                    enrichStockAndValue(conn, p);
                    return p;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public double getProductStock(Connection conn, long productId) throws SQLException {
        String sql = "SELECT SUM(remaining) AS total_stock FROM stock_batches WHERE product_id = ? AND remaining > 0";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, productId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("total_stock");
                }
            }
        }
        return 0;
    }

    public BigDecimal getInventoryValue(Connection conn, long productId) throws SQLException {
        String sql = "SELECT SUM(remaining * unit_cost) AS total_val FROM stock_batches WHERE product_id = ? AND remaining > 0";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, productId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    double val = rs.getDouble("total_val");
                    return BigDecimal.valueOf(val).setScale(2, RoundingMode.HALF_UP);
                }
            }
        }
        return BigDecimal.ZERO;
    }

    private void enrichStockAndValue(Connection conn, Product p) {
        if ("PRODUCT".equalsIgnoreCase(p.getType())) {
            try {
                p.setStock(getProductStock(conn, p.getId()));
                p.setInventoryValue(getInventoryValue(conn, p.getId()));
            } catch (SQLException e) {
                p.setStock(0);
                p.setInventoryValue(BigDecimal.ZERO);
            }
        } else {
            p.setStock(0);
            p.setInventoryValue(BigDecimal.ZERO);
        }
        p.updateStockStatus();
    }

    public Product addProduct(Product product, double initialStock, BigDecimal initialUnitCost, String entryDate) throws Exception {
        if (product.getName() == null || product.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Nama produk/layanan wajib diisi");
        }
        if (product.getCategory() == null || product.getCategory().trim().isEmpty()) {
            throw new IllegalArgumentException("Kategori wajib diisi");
        }
        if (product.getUnit() == null || product.getUnit().trim().isEmpty()) {
            throw new IllegalArgumentException("Satuan wajib diisi");
        }
        if (product.getSellingPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Harga jual tidak boleh negatif");
        }

        String today = (entryDate != null && !entryDate.trim().isEmpty())
                ? entryDate
                : LocalDate.now(ZoneId.of("Asia/Jakarta")).format(DateTimeFormatter.ISO_LOCAL_DATE);
        String nowIso = java.time.ZonedDateTime.now(ZoneId.of("Asia/Jakarta")).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);

        Connection conn = db.getConnection();
        boolean origAutoCommit = conn.getAutoCommit();
        try {
            conn.setAutoCommit(false);

            String insertProdSql = """
                INSERT INTO products (name, category, type, unit, selling_price, cost_per_unit, min_stock, is_active, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, 1, ?, ?)
            """;

            long newId;
            try (PreparedStatement stmt = conn.prepareStatement(insertProdSql, Statement.RETURN_GENERATED_KEYS)) {
                stmt.setString(1, product.getName().trim());
                stmt.setString(2, product.getCategory().trim());
                stmt.setString(3, product.getType());
                stmt.setString(4, product.getUnit().trim());
                stmt.setDouble(5, product.getSellingPrice().doubleValue());
                stmt.setDouble(6, product.isService() ? product.getCostPerUnit().doubleValue() : 0.0);
                stmt.setInt(7, product.isProduct() ? product.getMinStock() : 0);
                stmt.setString(8, nowIso);
                stmt.setString(9, nowIso);
                stmt.executeUpdate();

                try (ResultSet gk = stmt.getGeneratedKeys()) {
                    if (gk.next()) {
                        newId = gk.getLong(1);
                        product.setId(newId);
                    } else {
                        throw new SQLException("Gagal mendapatkan ID produk baru.");
                    }
                }
            }

            // Record initial price history
            String insertHistSql = "INSERT INTO selling_price_history (product_id, old_price, new_price, note, changed_at) VALUES (?, 0, ?, 'Harga awal', ?)";
            try (PreparedStatement histStmt = conn.prepareStatement(insertHistSql)) {
                histStmt.setLong(1, newId);
                histStmt.setDouble(2, product.getSellingPrice().doubleValue());
                histStmt.setString(3, nowIso);
                histStmt.executeUpdate();
            }

            // If PRODUCT and initialStock > 0, insert initial batch
            if (product.isProduct() && initialStock > 0) {
                String insertBatchSql = """
                    INSERT INTO stock_batches (product_id, entry_date, quantity, remaining, unit_cost, note, created_at)
                    VALUES (?, ?, ?, ?, ?, 'Stok awal', ?)
                """;
                try (PreparedStatement batchStmt = conn.prepareStatement(insertBatchSql)) {
                    batchStmt.setLong(1, newId);
                    batchStmt.setString(2, today);
                    batchStmt.setDouble(3, initialStock);
                    batchStmt.setDouble(4, initialStock);
                    batchStmt.setDouble(5, initialUnitCost != null ? initialUnitCost.doubleValue() : 0.0);
                    batchStmt.setString(6, nowIso);
                    batchStmt.executeUpdate();
                }
            }

            conn.commit();
            enrichStockAndValue(conn, product);
            return product;
        } catch (Exception e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(origAutoCommit);
        }
    }

    public Product updateProduct(Product product, BigDecimal newPrice, String priceNote) throws Exception {
        if (product.getId() == null) throw new IllegalArgumentException("ID produk wajib.");

        Product existing = getProductById(product.getId());
        if (existing == null) throw new IllegalArgumentException("Produk tidak ditemukan.");

        String nowIso = java.time.ZonedDateTime.now(ZoneId.of("Asia/Jakarta")).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
        Connection conn = db.getConnection();
        boolean origAutoCommit = conn.getAutoCommit();

        try {
            conn.setAutoCommit(false);

            // Check if price changed
            if (newPrice != null && newPrice.compareTo(existing.getSellingPrice()) != 0) {
                String histSql = "INSERT INTO selling_price_history (product_id, old_price, new_price, note, changed_at) VALUES (?, ?, ?, ?, ?)";
                try (PreparedStatement histStmt = conn.prepareStatement(histSql)) {
                    histStmt.setLong(1, product.getId());
                    histStmt.setDouble(2, existing.getSellingPrice().doubleValue());
                    histStmt.setDouble(3, newPrice.doubleValue());
                    histStmt.setString(4, priceNote != null && !priceNote.trim().isEmpty() ? priceNote : "Perubahan harga");
                    histStmt.setString(5, nowIso);
                    histStmt.executeUpdate();
                }
                product.setSellingPrice(newPrice);
            }

            String updateSql = """
                UPDATE products SET name = ?, category = ?, unit = ?, selling_price = ?, cost_per_unit = ?, min_stock = ?, updated_at = ?
                WHERE id = ?
            """;
            try (PreparedStatement stmt = conn.prepareStatement(updateSql)) {
                stmt.setString(1, product.getName());
                stmt.setString(2, product.getCategory());
                stmt.setString(3, product.getUnit());
                stmt.setDouble(4, product.getSellingPrice().doubleValue());
                stmt.setDouble(5, product.isService() ? product.getCostPerUnit().doubleValue() : 0.0);
                stmt.setInt(6, product.isProduct() ? product.getMinStock() : 0);
                stmt.setString(7, nowIso);
                stmt.setLong(8, product.getId());
                stmt.executeUpdate();
            }

            conn.commit();
            enrichStockAndValue(conn, product);
            return product;
        } catch (Exception e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(origAutoCommit);
        }
    }

    public void setProductActive(long id, boolean active) throws SQLException {
        String sql = "UPDATE products SET is_active = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, active ? 1 : 0);
            stmt.setLong(2, id);
            stmt.executeUpdate();
        }
    }

    public void deleteProduct(long id) throws Exception {
        Connection conn = db.getConnection();

        // 1. Check if used in sale_items
        String checkUsedSql = "SELECT COUNT(*) AS cnt FROM sale_items WHERE product_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(checkUsedSql)) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next() && rs.getInt("cnt") > 0) {
                    throw new IllegalStateException("Barang sudah pernah dipakai transaksi. Tidak bisa dihapus permanen. Nonaktifkan saja.");
                }
            }
        }

        // 2. Check if stock > 0
        Product p = getProductById(id);
        if (p != null && p.getStock() > 0) {
            throw new IllegalStateException("Stok masih ada (" + p.getStock() + " " + p.getUnit() + "). Kosongkan stok sebelum menghapus.");
        }

        // 3. Delete cascade related data
        boolean origAutoCommit = conn.getAutoCommit();
        try {
            conn.setAutoCommit(false);

            try (PreparedStatement stmt = conn.prepareStatement("DELETE FROM stock_batches WHERE product_id = ?")) {
                stmt.setLong(1, id);
                stmt.executeUpdate();
            }
            try (PreparedStatement stmt = conn.prepareStatement("DELETE FROM selling_price_history WHERE product_id = ?")) {
                stmt.setLong(1, id);
                stmt.executeUpdate();
            }
            try (PreparedStatement stmt = conn.prepareStatement("DELETE FROM stock_adjustments WHERE product_id = ?")) {
                stmt.setLong(1, id);
                stmt.executeUpdate();
            }
            try (PreparedStatement stmt = conn.prepareStatement("DELETE FROM products WHERE id = ?")) {
                stmt.setLong(1, id);
                stmt.executeUpdate();
            }

            conn.commit();
        } catch (Exception e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(origAutoCommit);
        }
    }

    public List<StockBatch> getBatchesForProduct(long productId) {
        List<StockBatch> list = new ArrayList<>();
        String sql = "SELECT * FROM stock_batches WHERE product_id = ? ORDER BY entry_date ASC, id ASC";
        try (Connection conn = db.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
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
                    b.setCreatedAt(rs.getString("created_at"));
                    list.add(b);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<StockAdjustment> getAdjustmentsForProduct(long productId) {
        List<StockAdjustment> list = new ArrayList<>();
        String sql = "SELECT * FROM stock_adjustments WHERE product_id = ? ORDER BY adjustment_date DESC, id DESC";
        try (Connection conn = db.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, productId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    StockAdjustment a = new StockAdjustment(
                            rs.getLong("id"),
                            rs.getLong("product_id"),
                            rs.getString("adjustment_date"),
                            rs.getString("type"),
                            rs.getDouble("quantity"),
                            rs.getString("reason"),
                            BigDecimal.valueOf(rs.getDouble("unit_cost"))
                    );
                    a.setCreatedAt(rs.getString("created_at"));
                    list.add(a);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<SellingPriceHistory> getPriceHistoryForProduct(long productId) {
        List<SellingPriceHistory> list = new ArrayList<>();
        String sql = "SELECT * FROM selling_price_history WHERE product_id = ? ORDER BY changed_at DESC";
        try (Connection conn = db.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, productId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(new SellingPriceHistory(
                            rs.getLong("id"),
                            rs.getLong("product_id"),
                            BigDecimal.valueOf(rs.getDouble("old_price")),
                            BigDecimal.valueOf(rs.getDouble("new_price")),
                            rs.getString("note"),
                            rs.getString("changed_at")
                    ));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    private Product mapRowToProduct(ResultSet rs) throws SQLException {
        Product p = new Product(
                rs.getLong("id"),
                rs.getString("name"),
                rs.getString("category"),
                rs.getString("type"),
                rs.getString("unit"),
                BigDecimal.valueOf(rs.getDouble("selling_price")),
                BigDecimal.valueOf(rs.getDouble("cost_per_unit")),
                rs.getInt("min_stock"),
                rs.getInt("is_active") == 1
        );
        p.setCreatedAt(rs.getString("created_at"));
        p.setUpdatedAt(rs.getString("updated_at"));
        return p;
    }
}
