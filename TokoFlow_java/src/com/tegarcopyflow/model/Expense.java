package com.tegarcopyflow.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class Expense {
    private Long id;
    private String expenseDate; // YYYY-MM-DD
    private String category;
    private String description;
    private BigDecimal amount;
    private String notes;
    private String createdAt;

    public Expense() {
        this.amount = BigDecimal.ZERO;
    }

    public Expense(Long id, String expenseDate, String category, String description, BigDecimal amount, String notes) {
        this.id = id;
        this.expenseDate = expenseDate;
        this.category = category != null ? category.trim() : "Operasional";
        this.description = description != null ? description.trim() : "";
        this.amount = amount != null ? amount.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        this.notes = notes;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getExpenseDate() {
        return expenseDate;
    }

    public void setExpenseDate(String expenseDate) {
        this.expenseDate = expenseDate;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category != null ? category.trim() : "Operasional";
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description != null ? description.trim() : "";
    }

    public BigDecimal getAmount() {
        return amount != null ? amount : BigDecimal.ZERO;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount != null ? amount.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }
}
