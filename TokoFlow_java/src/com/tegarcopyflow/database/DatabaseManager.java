package com.tegarcopyflow.database;

import java.io.File;
import java.io.FileInputStream;
import java.sql.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Properties;

public class DatabaseManager {
    private static DatabaseManager instance;
    private String dbPath;
    private final String dbMode = "SQLITE_LOCAL";

    private DatabaseManager() {
        initConfiguration();
        initTables();
        seedInitialData();
    }

    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }

    private void initConfiguration() {
        try {
            Class.forName("org.sqlite.JDBC");
            Properties props = new Properties();
            File configFile = new File("config.properties");
            if (configFile.exists()) {
                try (FileInputStream fis = new FileInputStream(configFile)) {
                    props.load(fis);
                }
            }

            String customPath = props.getProperty("db.path");
            if (customPath != null && !customPath.trim().isEmpty()) {
                dbPath = customPath.trim();
            } else {
                File localDb = new File("database.sqlite");
                dbPath = localDb.getAbsolutePath();
            }

            System.out.println("⚡ Database SQLite Terhubung: " + dbPath);
        } catch (Exception e) {
            System.err.println("Gagal membaca konfigurasi database: " + e.getMessage());
        }
    }

    public Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA journal_mode = WAL;");
            stmt.execute("PRAGMA foreign_keys = ON;");
            stmt.execute("PRAGMA busy_timeout = 5000;");
        }
        return conn;
    }

    public String getDbPath() {
        return dbPath;
    }

    public String getDbMode() {
        return dbMode;
    }

    private void initTables() {
        String sql = """
            CREATE TABLE IF NOT EXISTS products (
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              name TEXT NOT NULL,
              category TEXT NOT NULL DEFAULT 'Umum',
              type TEXT NOT NULL DEFAULT 'PRODUCT',
              unit TEXT NOT NULL DEFAULT 'pcs',
              selling_price REAL NOT NULL DEFAULT 0,
              cost_per_unit REAL NOT NULL DEFAULT 0,
              min_stock INTEGER NOT NULL DEFAULT 0,
              is_active INTEGER NOT NULL DEFAULT 1,
              created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
              updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
            );

            CREATE TABLE IF NOT EXISTS stock_batches (
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              product_id INTEGER NOT NULL,
              entry_date TEXT NOT NULL,
              quantity REAL NOT NULL,
              remaining REAL NOT NULL,
              unit_cost REAL NOT NULL DEFAULT 0,
              note TEXT,
              created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
              FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE
            );

            CREATE TABLE IF NOT EXISTS stock_adjustments (
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              product_id INTEGER NOT NULL,
              adjustment_date TEXT NOT NULL,
              type TEXT NOT NULL,
              quantity REAL NOT NULL,
              reason TEXT,
              unit_cost REAL,
              created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
              FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE
            );

            CREATE TABLE IF NOT EXISTS selling_price_history (
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              product_id INTEGER NOT NULL,
              old_price REAL NOT NULL DEFAULT 0,
              new_price REAL NOT NULL,
              note TEXT,
              changed_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
              FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE
            );

            CREATE TABLE IF NOT EXISTS sales (
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              invoice_number TEXT NOT NULL UNIQUE,
              sale_date TEXT NOT NULL,
              total REAL NOT NULL DEFAULT 0,
              total_cogs REAL NOT NULL DEFAULT 0,
              gross_profit REAL NOT NULL DEFAULT 0,
              payment_method TEXT NOT NULL DEFAULT 'Cash',
              status TEXT NOT NULL DEFAULT 'COMPLETED',
              notes TEXT,
              created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
            );

            CREATE TABLE IF NOT EXISTS sale_items (
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              sale_id INTEGER NOT NULL,
              product_id INTEGER NOT NULL,
              product_name TEXT NOT NULL,
              product_type TEXT NOT NULL DEFAULT 'PRODUCT',
              quantity REAL NOT NULL,
              unit_price REAL NOT NULL,
              subtotal REAL NOT NULL,
              cogs REAL NOT NULL DEFAULT 0,
              gross_profit REAL NOT NULL DEFAULT 0,
              FOREIGN KEY (sale_id) REFERENCES sales(id) ON DELETE CASCADE
            );

            CREATE TABLE IF NOT EXISTS fifo_allocations (
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              sale_item_id INTEGER NOT NULL,
              batch_id INTEGER NOT NULL,
              quantity REAL NOT NULL,
              unit_cost REAL NOT NULL,
              total_cost REAL NOT NULL,
              FOREIGN KEY (sale_item_id) REFERENCES sale_items(id) ON DELETE CASCADE
            );

            CREATE TABLE IF NOT EXISTS expenses (
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              expense_date TEXT NOT NULL,
              category TEXT NOT NULL,
              description TEXT NOT NULL,
              amount REAL NOT NULL,
              notes TEXT,
              created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
            );
        """;

        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            for (String statementSql : sql.split(";")) {
                if (!statementSql.trim().isEmpty()) {
                    stmt.execute(statementSql.trim());
                }
            }
        } catch (SQLException e) {
            System.err.println("Error initializing tables: " + e.getMessage());
        }
    }

    private void seedInitialData() {
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) AS cnt FROM products")) {
            if (rs.next() && rs.getInt("cnt") > 0) {
                return; // already has data
            }
        } catch (SQLException e) {
            return;
        }

        System.out.println("🌱 Seeding initial sample data for Tegar CopyFlow...");
        String today = LocalDate.now(ZoneId.of("Asia/Jakarta")).format(DateTimeFormatter.ISO_LOCAL_DATE);
        String nowIso = java.time.ZonedDateTime.now(ZoneId.of("Asia/Jakarta")).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);

        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);

            String insertProdSql = """
                INSERT INTO products (name, category, type, unit, selling_price, cost_per_unit, min_stock, is_active, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, 1, ?, ?)
            """;
            String insertBatchSql = """
                INSERT INTO stock_batches (product_id, entry_date, quantity, remaining, unit_cost, note, created_at)
                VALUES (?, ?, ?, ?, ?, 'Stok awal', ?)
            """;

            Object[][] sampleProducts = new Object[][] {
                { "Kertas HVS A4 SiDU 70gsm", "Kertas", "PRODUCT", "Rim", 48000.0, 39000.0, 15.0, 5 },
                { "Kertas HVS F4 PaperOne 75gsm", "Kertas", "PRODUCT", "Rim", 54000.0, 44000.0, 8.0, 5 },
                { "Buku Tulis Sinar Dunia 38 Lembar", "Buku", "PRODUCT", "Buku", 4500.0, 3200.0, 45.0, 10 },
                { "Buku Tulis Sinar Dunia 58 Lembar", "Buku", "PRODUCT", "Buku", 6000.0, 4500.0, 35.0, 10 },
                { "Pulpen Standard AE7 0.5 Hitam", "Alat Tulis", "PRODUCT", "Pcs", 3000.0, 2000.0, 60.0, 15 },
                { "Pulpen Gel Joyko GP-182 Shokyo", "Alat Tulis", "PRODUCT", "Pcs", 5000.0, 3500.0, 25.0, 8 },
                { "Tipe-X Kertas Correction Tape Joyko", "Alat Tulis", "PRODUCT", "Pcs", 7500.0, 5000.0, 4.0, 6 },
                { "Map Kancing Plastik Transparan Folio", "Perlengkapan", "PRODUCT", "Pcs", 3500.0, 2200.0, 30.0, 10 },
                { "Stopmap Folio Kertas Diamond", "Perlengkapan", "PRODUCT", "Pcs", 2000.0, 1200.0, 50.0, 15 },
                { "Jasa Fotokopi A4 Hitam Putih (1 Sisi)", "Fotokopi", "SERVICE", "Lembar", 300.0, 120.0, 0.0, 0 },
                { "Jasa Fotokopi A4 Bolak Balik", "Fotokopi", "SERVICE", "Lembar", 500.0, 200.0, 0.0, 0 },
                { "Jasa Fotokopi F4 Hitam Putih", "Fotokopi", "SERVICE", "Lembar", 350.0, 140.0, 0.0, 0 },
                { "Jasa Print Dokumen Hitam Putih A4", "Print", "SERVICE", "Lembar", 500.0, 200.0, 0.0, 0 },
                { "Jasa Print Warna A4 (Teks & Gambar)", "Print", "SERVICE", "Lembar", 2000.0, 700.0, 0.0, 0 },
                { "Jasa Jilid Lakban Biasa + Mika", "Finishing", "SERVICE", "Buku", 5000.0, 1800.0, 0.0, 0 },
                { "Jasa Jilid Spiral Kawat", "Finishing", "SERVICE", "Buku", 15000.0, 6000.0, 0.0, 0 }
            };

            try (PreparedStatement prodStmt = conn.prepareStatement(insertProdSql, Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement batchStmt = conn.prepareStatement(insertBatchSql)) {

                for (Object[] row : sampleProducts) {
                    prodStmt.setString(1, (String) row[0]);
                    prodStmt.setString(2, (String) row[1]);
                    prodStmt.setString(3, (String) row[2]);
                    prodStmt.setString(4, (String) row[3]);
                    prodStmt.setDouble(5, (Double) row[4]);
                    prodStmt.setDouble(6, (Double) row[5]);
                    prodStmt.setInt(7, (Integer) row[7]);
                    prodStmt.setString(8, nowIso);
                    prodStmt.setString(9, nowIso);
                    prodStmt.executeUpdate();

                    long prodId = 0;
                    try (ResultSet generatedKeys = prodStmt.getGeneratedKeys()) {
                        if (generatedKeys.next()) {
                            prodId = generatedKeys.getLong(1);
                        }
                    }

                    double stock = (Double) row[6];
                    if ("PRODUCT".equals(row[2]) && stock > 0 && prodId > 0) {
                        batchStmt.setLong(1, prodId);
                        batchStmt.setString(2, today);
                        batchStmt.setDouble(3, stock);
                        batchStmt.setDouble(4, stock);
                        batchStmt.setDouble(5, (Double) row[5]);
                        batchStmt.setString(6, nowIso);
                        batchStmt.executeUpdate();
                    }
                }
            }

            // Seed sample expenses
            String insertExpSql = "INSERT INTO expenses (expense_date, category, description, amount, notes, created_at) VALUES (?, ?, ?, ?, ?, ?)";
            try (PreparedStatement expStmt = conn.prepareStatement(insertExpSql)) {
                expStmt.setString(1, today);
                expStmt.setString(2, "Listrik");
                expStmt.setString(3, "Token listrik operasional toko");
                expStmt.setDouble(4, 150000.0);
                expStmt.setString(5, "Via PLN Mobile");
                expStmt.setString(6, nowIso);
                expStmt.executeUpdate();

                expStmt.setString(1, today);
                expStmt.setString(2, "Operasional");
                expStmt.setString(3, "Tinta refill printer hitam & warna");
                expStmt.setDouble(4, 120000.0);
                expStmt.setString(5, "Tinta Epson 003");
                expStmt.setString(6, nowIso);
                expStmt.executeUpdate();
            }

            // Seed sample sale
            String invNum = "TRX-" + today.replace("-", "") + "-0001";
            String insertSaleSql = "INSERT INTO sales (invoice_number, sale_date, total, total_cogs, gross_profit, payment_method, status, notes, created_at) VALUES (?, ?, ?, ?, ?, ?, 'COMPLETED', ?, ?)";
            long saleId = 0;
            try (PreparedStatement saleStmt = conn.prepareStatement(insertSaleSql, Statement.RETURN_GENERATED_KEYS)) {
                saleStmt.setString(1, invNum);
                saleStmt.setString(2, nowIso);
                saleStmt.setDouble(3, 29000.0);
                saleStmt.setDouble(4, 19400.0);
                saleStmt.setDouble(5, 9600.0);
                saleStmt.setString(6, "Cash");
                saleStmt.setString(7, "Pelanggan Umum");
                saleStmt.setString(8, nowIso);
                saleStmt.executeUpdate();

                try (ResultSet gk = saleStmt.getGeneratedKeys()) {
                    if (gk.next()) saleId = gk.getLong(1);
                }
            }

            if (saleId > 0) {
                String insertItemSql = "INSERT INTO sale_items (sale_id, product_id, product_name, product_type, quantity, unit_price, subtotal, cogs, gross_profit) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement itemStmt = conn.prepareStatement(insertItemSql)) {
                    // Item 1: 2 Buku Sinar Dunia 38 Lbr
                    itemStmt.setLong(1, saleId);
                    itemStmt.setLong(2, 3);
                    itemStmt.setString(3, "Buku Tulis Sinar Dunia 38 Lembar");
                    itemStmt.setString(4, "PRODUCT");
                    itemStmt.setDouble(5, 2.0);
                    itemStmt.setDouble(6, 4500.0);
                    itemStmt.setDouble(7, 9000.0);
                    itemStmt.setDouble(8, 6400.0);
                    itemStmt.setDouble(9, 2600.0);
                    itemStmt.executeUpdate();

                    // Item 2: 1 Pulpen AE7
                    itemStmt.setLong(1, saleId);
                    itemStmt.setLong(2, 5);
                    itemStmt.setString(3, "Pulpen Standard AE7 0.5 Hitam");
                    itemStmt.setString(4, "PRODUCT");
                    itemStmt.setDouble(5, 1.0);
                    itemStmt.setDouble(6, 3000.0);
                    itemStmt.setDouble(7, 3000.0);
                    itemStmt.setDouble(8, 2000.0);
                    itemStmt.setDouble(9, 1000.0);
                    itemStmt.executeUpdate();

                    // Item 3: 20 Lembar Jasa Fotokopi A4
                    itemStmt.setLong(1, saleId);
                    itemStmt.setLong(2, 10);
                    itemStmt.setString(3, "Jasa Fotokopi A4 Hitam Putih (1 Sisi)");
                    itemStmt.setString(4, "SERVICE");
                    itemStmt.setDouble(5, 20.0);
                    itemStmt.setDouble(6, 300.0);
                    itemStmt.setDouble(7, 6000.0);
                    itemStmt.setDouble(8, 2400.0);
                    itemStmt.setDouble(9, 3600.0);
                    itemStmt.executeUpdate();

                    // Item 4: 1 Jasa Jilid Lakban
                    itemStmt.setLong(1, saleId);
                    itemStmt.setLong(2, 15);
                    itemStmt.setString(3, "Jasa Jilid Lakban Biasa + Mika");
                    itemStmt.setString(4, "SERVICE");
                    itemStmt.setDouble(5, 1.0);
                    itemStmt.setDouble(6, 5000.0);
                    itemStmt.setDouble(7, 5000.0);
                    itemStmt.setDouble(8, 1800.0);
                    itemStmt.setDouble(9, 3200.0);
                    itemStmt.executeUpdate();

                    // Item 5: 3 Lembar Print Warna A4
                    itemStmt.setLong(1, saleId);
                    itemStmt.setLong(2, 14);
                    itemStmt.setString(3, "Jasa Print Warna A4 (Teks & Gambar)");
                    itemStmt.setString(4, "SERVICE");
                    itemStmt.setDouble(5, 3.0);
                    itemStmt.setDouble(6, 2000.0);
                    itemStmt.setDouble(7, 6000.0);
                    itemStmt.setDouble(8, 2100.0);
                    itemStmt.setDouble(9, 3900.0);
                    itemStmt.executeUpdate();
                }
            }

            conn.commit();
            System.out.println("✅ Data awal berhasil di-seed ke SQLite!");
        } catch (SQLException e) {
            System.err.println("Gagal seeding data awal: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
