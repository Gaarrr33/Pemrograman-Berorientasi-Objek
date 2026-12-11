package com.tegarcopyflow.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class StockBatch {
    private Long id;
    private Long productId;
    private String entryDate; // YYYY-MM-DD
    private double quantity;
    private double remaining;
    private BigDecimal unitCost;
    private String note;
    private String createdAt;

    // Optional joins
    private String productName;

    public StockBatch() {
        this.unitCost = BigDecimal.ZERO;
    }

    public StockBatch(Long id, Long productId, String entryDate, double quantity, double remaining,
                      BigDecimal unitCost, String note) {
        this.id = id;
        this.productId = productId;
        this.entryDate = entryDate;
        this.quantity = quantity;
        this.remaining = remaining;
        this.unitCost = unitCost != null ? unitCost.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        this.note = note;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public String getEntryDate() {
        return entryDate;
    }

    public void setEntryDate(String entryDate) {
        this.entryDate = entryDate;
    }

    public double getQuantity() {
        return quantity;
    }

    public void setQuantity(double quantity) {
        this.quantity = quantity;
    }

    public double getRemaining() {
        return remaining;
    }

    public void setRemaining(double remaining) {
        this.remaining = remaining;
    }

    public BigDecimal getUnitCost() {
        return unitCost != null ? unitCost : BigDecimal.ZERO;
    }

    public void setUnitCost(BigDecimal unitCost) {
        this.unitCost = unitCost != null ? unitCost.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public BigDecimal getRemainingValue() {
        return getUnitCost().multiply(BigDecimal.valueOf(remaining)).setScale(2, RoundingMode.HALF_UP);
    }
}
