package com.tegarcopyflow.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

public class SaleItem {
    private Long id;
    private Long saleId;
    private Long productId;
    private String productName;
    private String productType; // PRODUCT or SERVICE
    private double quantity;
    private BigDecimal unitPrice;
    private BigDecimal subtotal;
    private BigDecimal cogs; // HPP
    private BigDecimal grossProfit; // subtotal - cogs

    private List<FifoAllocation> allocations = new ArrayList<>();

    public SaleItem() {
        this.unitPrice = BigDecimal.ZERO;
        this.subtotal = BigDecimal.ZERO;
        this.cogs = BigDecimal.ZERO;
        this.grossProfit = BigDecimal.ZERO;
    }

    public SaleItem(Long id, Long saleId, Long productId, String productName, String productType,
                    double quantity, BigDecimal unitPrice, BigDecimal subtotal, BigDecimal cogs, BigDecimal grossProfit) {
        this.id = id;
        this.saleId = saleId;
        this.productId = productId;
        this.productName = productName;
        this.productType = productType;
        this.quantity = quantity;
        this.unitPrice = unitPrice != null ? unitPrice.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        this.subtotal = subtotal != null ? subtotal.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        this.cogs = cogs != null ? cogs.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        this.grossProfit = grossProfit != null ? grossProfit.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getSaleId() {
        return saleId;
    }

    public void setSaleId(Long saleId) {
        this.saleId = saleId;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getProductType() {
        return productType;
    }

    public void setProductType(String productType) {
        this.productType = productType;
    }

    public double getQuantity() {
        return quantity;
    }

    public void setQuantity(double quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice != null ? unitPrice : BigDecimal.ZERO;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice != null ? unitPrice.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
    }

    public BigDecimal getSubtotal() {
        return subtotal != null ? subtotal : BigDecimal.ZERO;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal != null ? subtotal.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
    }

    public BigDecimal getCogs() {
        return cogs != null ? cogs : BigDecimal.ZERO;
    }

    public void setCogs(BigDecimal cogs) {
        this.cogs = cogs != null ? cogs.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
    }

    public BigDecimal getGrossProfit() {
        return grossProfit != null ? grossProfit : BigDecimal.ZERO;
    }

    public void setGrossProfit(BigDecimal grossProfit) {
        this.grossProfit = grossProfit != null ? grossProfit.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
    }

    public List<FifoAllocation> getAllocations() {
        return allocations;
    }

    public void setAllocations(List<FifoAllocation> allocations) {
        this.allocations = allocations != null ? allocations : new ArrayList<>();
    }
}
