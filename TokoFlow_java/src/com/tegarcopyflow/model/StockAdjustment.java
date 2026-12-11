package com.tegarcopyflow.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class StockAdjustment {
    private Long id;
    private Long productId;
    private String adjustmentDate; // YYYY-MM-DD
    private String type; // DAMAGE, LOSS, FOUND, CORRECTION
    private double quantity; // negative for reductions, positive for additions
    private String reason;
    private BigDecimal unitCost;
    private String createdAt;

    // Optional join
    private String productName;

    public StockAdjustment() {}

    public StockAdjustment(Long id, Long productId, String adjustmentDate, String type,
                           double quantity, String reason, BigDecimal unitCost) {
        this.id = id;
        this.productId = productId;
        this.adjustmentDate = adjustmentDate;
        this.type = type;
        this.quantity = quantity;
        this.reason = reason;
        this.unitCost = unitCost != null ? unitCost.setScale(2, RoundingMode.HALF_UP) : null;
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

    public String getAdjustmentDate() {
        return adjustmentDate;
    }

    public void setAdjustmentDate(String adjustmentDate) {
        this.adjustmentDate = adjustmentDate;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public double getQuantity() {
        return quantity;
    }

    public void setQuantity(double quantity) {
        this.quantity = quantity;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public BigDecimal getUnitCost() {
        return unitCost;
    }

    public void setUnitCost(BigDecimal unitCost) {
        this.unitCost = unitCost != null ? unitCost.setScale(2, RoundingMode.HALF_UP) : null;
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
}
