package com.tegarcopyflow.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class ProductReportStat {
    private Long productId;
    private String productName;
    private String productType;
    private double qty;
    private BigDecimal omzet;
    private BigDecimal hpp;
    private BigDecimal laba;
    private double margin;

    public ProductReportStat(Long productId, String productName, String productType) {
        this.productId = productId;
        this.productName = productName;
        this.productType = productType;
        this.qty = 0;
        this.omzet = BigDecimal.ZERO;
        this.hpp = BigDecimal.ZERO;
        this.laba = BigDecimal.ZERO;
        this.margin = 0.0;
    }

    public void addSale(double itemQty, BigDecimal itemOmzet, BigDecimal itemHpp, BigDecimal itemLaba) {
        this.qty += itemQty;
        if (itemOmzet != null) this.omzet = this.omzet.add(itemOmzet);
        if (itemHpp != null) this.hpp = this.hpp.add(itemHpp);
        if (itemLaba != null) this.laba = this.laba.add(itemLaba);

        if (this.omzet.compareTo(BigDecimal.ZERO) > 0) {
            this.margin = this.laba.divide(this.omzet, 4, RoundingMode.HALF_UP).doubleValue() * 100.0;
        } else {
            this.margin = 0.0;
        }
    }

    public Long getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public String getProductType() {
        return productType;
    }

    public double getQty() {
        return qty;
    }

    public BigDecimal getOmzet() {
        return omzet != null ? omzet : BigDecimal.ZERO;
    }

    public BigDecimal getHpp() {
        return hpp != null ? hpp : BigDecimal.ZERO;
    }

    public BigDecimal getLaba() {
        return laba != null ? laba : BigDecimal.ZERO;
    }

    public double getMargin() {
        return margin;
    }
}
