package com.tegarcopyflow.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

public class Sale {
    private Long id;
    private String invoiceNumber;
    private String saleDate;
    private BigDecimal total;
    private BigDecimal totalCogs;
    private BigDecimal grossProfit;
    private String paymentMethod; // "Cash", "QRIS", "Transfer", "Other"
    private String status; // "COMPLETED", "CANCELLED"
    private String notes;
    private String createdAt;

    private List<SaleItem> items = new ArrayList<>();

    public Sale() {
        this.total = BigDecimal.ZERO;
        this.totalCogs = BigDecimal.ZERO;
        this.grossProfit = BigDecimal.ZERO;
        this.paymentMethod = "Cash";
        this.status = "COMPLETED";
    }

    public Sale(Long id, String invoiceNumber, String saleDate, BigDecimal total, BigDecimal totalCogs,
                BigDecimal grossProfit, String paymentMethod, String status, String notes, String createdAt) {
        this.id = id;
        this.invoiceNumber = invoiceNumber;
        this.saleDate = saleDate;
        this.total = total != null ? total.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        this.totalCogs = totalCogs != null ? totalCogs.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        this.grossProfit = grossProfit != null ? grossProfit.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        this.paymentMethod = paymentMethod != null ? paymentMethod : "Cash";
        this.status = status != null ? status : "COMPLETED";
        this.notes = notes;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    public void setInvoiceNumber(String invoiceNumber) {
        this.invoiceNumber = invoiceNumber;
    }

    public String getSaleDate() {
        return saleDate;
    }

    public void setSaleDate(String saleDate) {
        this.saleDate = saleDate;
    }

    public BigDecimal getTotal() {
        return total != null ? total : BigDecimal.ZERO;
    }

    public void setTotal(BigDecimal total) {
        this.total = total != null ? total.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
    }

    public BigDecimal getTotalCogs() {
        return totalCogs != null ? totalCogs : BigDecimal.ZERO;
    }

    public void setTotalCogs(BigDecimal totalCogs) {
        this.totalCogs = totalCogs != null ? totalCogs.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
    }

    public BigDecimal getGrossProfit() {
        return grossProfit != null ? grossProfit : BigDecimal.ZERO;
    }

    public void setGrossProfit(BigDecimal grossProfit) {
        this.grossProfit = grossProfit != null ? grossProfit.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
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

    public List<SaleItem> getItems() {
        return items;
    }

    public void setItems(List<SaleItem> items) {
        this.items = items != null ? items : new ArrayList<>();
    }

    public boolean isCancelled() {
        return "CANCELLED".equalsIgnoreCase(this.status);
    }
}
