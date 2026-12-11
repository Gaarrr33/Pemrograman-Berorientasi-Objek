package com.tegarcopyflow.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class FifoAllocation {
    private Long id;
    private Long saleItemId;
    private Long batchId;
    private double quantity;
    private BigDecimal unitCost;
    private BigDecimal totalCost;

    // Optional joins for reporting
    private String productName;

    public FifoAllocation() {
        this.unitCost = BigDecimal.ZERO;
        this.totalCost = BigDecimal.ZERO;
    }

    public FifoAllocation(Long id, Long saleItemId, Long batchId, double quantity, BigDecimal unitCost, BigDecimal totalCost) {
        this.id = id;
        this.saleItemId = saleItemId;
        this.batchId = batchId;
        this.quantity = quantity;
        this.unitCost = unitCost != null ? unitCost.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        this.totalCost = totalCost != null ? totalCost.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getSaleItemId() {
        return saleItemId;
    }

    public void setSaleItemId(Long saleItemId) {
        this.saleItemId = saleItemId;
    }

    public Long getBatchId() {
        return batchId;
    }

    public void setBatchId(Long batchId) {
        this.batchId = batchId;
    }

    public double getQuantity() {
        return quantity;
    }

    public void setQuantity(double quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getUnitCost() {
        return unitCost != null ? unitCost : BigDecimal.ZERO;
    }

    public void setUnitCost(BigDecimal unitCost) {
        this.unitCost = unitCost != null ? unitCost.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
    }

    public BigDecimal getTotalCost() {
        return totalCost != null ? totalCost : BigDecimal.ZERO;
    }

    public void setTotalCost(BigDecimal totalCost) {
        this.totalCost = totalCost != null ? totalCost.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }
}
