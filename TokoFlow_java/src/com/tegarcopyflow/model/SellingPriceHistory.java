package com.tegarcopyflow.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class SellingPriceHistory {
    private Long id;
    private Long productId;
    private BigDecimal oldPrice;
    private BigDecimal newPrice;
    private String note;
    private String changedAt;

    public SellingPriceHistory() {}

    public SellingPriceHistory(Long id, Long productId, BigDecimal oldPrice, BigDecimal newPrice, String note, String changedAt) {
        this.id = id;
        this.productId = productId;
        this.oldPrice = oldPrice != null ? oldPrice.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        this.newPrice = newPrice != null ? newPrice.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        this.note = note;
        this.changedAt = changedAt;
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

    public BigDecimal getOldPrice() {
        return oldPrice;
    }

    public void setOldPrice(BigDecimal oldPrice) {
        this.oldPrice = oldPrice != null ? oldPrice.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
    }

    public BigDecimal getNewPrice() {
        return newPrice;
    }

    public void setNewPrice(BigDecimal newPrice) {
        this.newPrice = newPrice != null ? newPrice.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public String getChangedAt() {
        return changedAt;
    }

    public void setChangedAt(String changedAt) {
        this.changedAt = changedAt;
    }
}
