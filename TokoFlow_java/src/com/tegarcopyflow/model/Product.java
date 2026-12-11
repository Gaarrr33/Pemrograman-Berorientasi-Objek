package com.tegarcopyflow.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class Product {
    private Long id;
    private String name;
    private String category;
    private String type; // "PRODUCT" or "SERVICE"
    private String unit;
    private BigDecimal sellingPrice;
    private BigDecimal costPerUnit; // modal per unit for SERVICE
    private int minStock;
    private boolean active;
    private String createdAt;
    private String updatedAt;

    // Computed / enriched fields
    private double stock;
    private BigDecimal inventoryValue;
    private String stockStatus; // "AMAN", "MENIPIS", "HABIS", "SERVICE"

    public Product() {
        this.sellingPrice = BigDecimal.ZERO;
        this.costPerUnit = BigDecimal.ZERO;
        this.minStock = 0;
        this.active = true;
        this.stock = 0;
        this.inventoryValue = BigDecimal.ZERO;
    }

    public Product(Long id, String name, String category, String type, String unit,
                   BigDecimal sellingPrice, BigDecimal costPerUnit, int minStock, boolean active) {
        this.id = id;
        this.name = name != null ? name.trim() : "";
        this.category = category != null ? category.trim() : "Umum";
        this.type = type != null ? type.toUpperCase() : "PRODUCT";
        this.unit = unit != null ? unit.trim() : "pcs";
        this.sellingPrice = sellingPrice != null ? sellingPrice.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        this.costPerUnit = costPerUnit != null ? costPerUnit.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        this.minStock = Math.max(0, minStock);
        this.active = active;
        this.stock = 0;
        this.inventoryValue = BigDecimal.ZERO;
        updateStockStatus();
    }

    public void updateStockStatus() {
        if ("SERVICE".equalsIgnoreCase(this.type)) {
            this.stockStatus = "SERVICE";
        } else if (this.stock <= 0) {
            this.stockStatus = "HABIS";
        } else if (this.stock <= this.minStock) {
            this.stockStatus = "MENIPIS";
        } else {
            this.stockStatus = "AMAN";
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name != null ? name.trim() : "";
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category != null ? category.trim() : "Umum";
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type != null ? type.toUpperCase() : "PRODUCT";
        updateStockStatus();
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit != null ? unit.trim() : "pcs";
    }

    public BigDecimal getSellingPrice() {
        return sellingPrice != null ? sellingPrice : BigDecimal.ZERO;
    }

    public void setSellingPrice(BigDecimal sellingPrice) {
        this.sellingPrice = sellingPrice != null ? sellingPrice.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
    }

    public BigDecimal getCostPerUnit() {
        return costPerUnit != null ? costPerUnit : BigDecimal.ZERO;
    }

    public void setCostPerUnit(BigDecimal costPerUnit) {
        this.costPerUnit = costPerUnit != null ? costPerUnit.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
    }

    public int getMinStock() {
        return minStock;
    }

    public void setMinStock(int minStock) {
        this.minStock = Math.max(0, minStock);
        updateStockStatus();
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }

    public double getStock() {
        return stock;
    }

    public void setStock(double stock) {
        this.stock = stock;
        updateStockStatus();
    }

    public BigDecimal getInventoryValue() {
        return inventoryValue != null ? inventoryValue : BigDecimal.ZERO;
    }

    public void setInventoryValue(BigDecimal inventoryValue) {
        this.inventoryValue = inventoryValue != null ? inventoryValue.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
    }

    public String getStockStatus() {
        if (stockStatus == null) {
            updateStockStatus();
        }
        return stockStatus;
    }

    public boolean isService() {
        return "SERVICE".equalsIgnoreCase(this.type);
    }

    public boolean isProduct() {
        return !isService();
    }

    @Override
    public String toString() {
        return name + " (" + unit + ")";
    }
}
