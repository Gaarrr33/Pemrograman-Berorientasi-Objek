package com.tegarcopyflow.model;

public class StoreSettings {
    private String name;
    private String tagline;
    private String address;
    private String phone;
    private String receiptFooter;
    private String paperSize; // "58mm" or "80mm"

    public StoreSettings() {
        this.name = "Tegar CopyFlow";
        this.tagline = "Pusat Fotokopi, Print & Penjualan ATK";
        this.address = "Jl. Percetakan Raya No. 45, Jakarta";
        this.phone = "0812-3456-7890";
        this.receiptFooter = "Terima kasih atas kunjungan Anda! Barang yang sudah dibeli tidak dapat ditukar.";
        this.paperSize = "58mm";
    }

    public StoreSettings(String name, String tagline, String address, String phone, String receiptFooter) {
        this(name, tagline, address, phone, receiptFooter, "58mm");
    }

    public StoreSettings(String name, String tagline, String address, String phone, String receiptFooter, String paperSize) {
        this.name = name;
        this.tagline = tagline;
        this.address = address;
        this.phone = phone;
        this.receiptFooter = receiptFooter;
        this.paperSize = (paperSize != null && !paperSize.trim().isEmpty()) ? paperSize : "58mm";
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getTagline() {
        return tagline;
    }

    public void setTagline(String tagline) {
        this.tagline = tagline;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getReceiptFooter() {
        return receiptFooter;
    }

    public void setReceiptFooter(String receiptFooter) {
        this.receiptFooter = receiptFooter;
    }

    public String getPaperSize() {
        return (paperSize != null && !paperSize.trim().isEmpty()) ? paperSize : "58mm";
    }

    public void setPaperSize(String paperSize) {
        this.paperSize = (paperSize != null && !paperSize.trim().isEmpty()) ? paperSize : "58mm";
    }
}
