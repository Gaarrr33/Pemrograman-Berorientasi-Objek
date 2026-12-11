package com.tegarcopyflow.service;

import com.tegarcopyflow.database.DatabaseManager;
import com.tegarcopyflow.model.Expense;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ExpenseService {
    private final DatabaseManager db;

    public ExpenseService() {
        this.db = DatabaseManager.getInstance();
    }

    public List<Expense> getExpenses(String start, String end) {
        List<Expense> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT * FROM expenses WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (start != null && !start.trim().isEmpty()) {
            sql.append(" AND expense_date >= ?");
            params.add(start.trim());
        }
        if (end != null && !end.trim().isEmpty()) {
            sql.append(" AND expense_date <= ?");
            params.add(end.trim());
        }
        sql.append(" ORDER BY expense_date DESC, id DESC");

        try (Connection conn = db.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                stmt.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Expense e = new Expense(
                            rs.getLong("id"),
                            rs.getString("expense_date"),
                            rs.getString("category"),
                            rs.getString("description"),
                            BigDecimal.valueOf(rs.getDouble("amount")),
                            rs.getString("notes")
                    );
                    e.setCreatedAt(rs.getString("created_at"));
                    list.add(e);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public Expense addExpense(Expense expense) throws Exception {
        if (expense.getCategory() == null || expense.getCategory().trim().isEmpty()) {
            throw new IllegalArgumentException("Kategori pengeluaran wajib diisi");
        }
        if (expense.getDescription() == null || expense.getDescription().trim().isEmpty()) {
            throw new IllegalArgumentException("Deskripsi keperluan wajib diisi");
        }
        if (expense.getAmount() == null || expense.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Nominal pengeluaran harus lebih dari 0");
        }

        String date = (expense.getExpenseDate() != null && !expense.getExpenseDate().trim().isEmpty())
                ? expense.getExpenseDate()
                : LocalDate.now(ZoneId.of("Asia/Jakarta")).format(DateTimeFormatter.ISO_LOCAL_DATE);
        String nowIso = java.time.ZonedDateTime.now(ZoneId.of("Asia/Jakarta")).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);

        String sql = """
            INSERT INTO expenses (expense_date, category, description, amount, notes, created_at)
            VALUES (?, ?, ?, ?, ?, ?)
        """;

        try (Connection conn = db.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, date);
            stmt.setString(2, expense.getCategory().trim());
            stmt.setString(3, expense.getDescription().trim());
            stmt.setDouble(4, expense.getAmount().doubleValue());
            stmt.setString(5, expense.getNotes());
            stmt.setString(6, nowIso);
            stmt.executeUpdate();

            try (ResultSet gk = stmt.getGeneratedKeys()) {
                if (gk.next()) {
                    expense.setId(gk.getLong(1));
                    expense.setExpenseDate(date);
                    expense.setCreatedAt(nowIso);
                    return expense;
                }
            }
        }
        throw new SQLException("Gagal mencatat pengeluaran.");
    }

    public void updateExpense(Expense expense) throws Exception {
        if (expense.getId() == null) throw new IllegalArgumentException("ID pengeluaran wajib.");
        if (expense.getAmount() == null || expense.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Nominal pengeluaran harus lebih dari 0");
        }

        String sql = """
            UPDATE expenses SET expense_date = ?, category = ?, description = ?, amount = ?, notes = ?
            WHERE id = ?
        """;
        try (Connection conn = db.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, expense.getExpenseDate());
            stmt.setString(2, expense.getCategory());
            stmt.setString(3, expense.getDescription());
            stmt.setDouble(4, expense.getAmount().doubleValue());
            stmt.setString(5, expense.getNotes());
            stmt.setLong(6, expense.getId());
            stmt.executeUpdate();
        }
    }

    public void deleteExpense(long id) throws SQLException {
        String sql = "DELETE FROM expenses WHERE id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, id);
            stmt.executeUpdate();
        }
    }

    public BigDecimal getTotalExpenses(String start, String end) {
        List<Expense> expenses = getExpenses(start, end);
        BigDecimal total = BigDecimal.ZERO;
        for (Expense e : expenses) {
            total = total.add(e.getAmount());
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }
}
