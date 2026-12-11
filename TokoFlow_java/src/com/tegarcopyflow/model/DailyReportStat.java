package com.tegarcopyflow.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class DailyReportStat {
    private String date; // YYYY-MM-DD
    private BigDecimal omzet;
    private BigDecimal hpp;
    private BigDecimal labaKotor;
    private BigDecimal pengeluaran;
    private BigDecimal labaBersih;
    private int transaksi;

    public DailyReportStat(String date) {
        this.date = date;
        this.omzet = BigDecimal.ZERO;
        this.hpp = BigDecimal.ZERO;
        this.labaKotor = BigDecimal.ZERO;
        this.pengeluaran = BigDecimal.ZERO;
        this.labaBersih = BigDecimal.ZERO;
        this.transaksi = 0;
    }

    public void addSale(BigDecimal saleTotal, BigDecimal saleCogs) {
        if (saleTotal != null) this.omzet = this.omzet.add(saleTotal);
        if (saleCogs != null) this.hpp = this.hpp.add(saleCogs);
        this.labaKotor = this.omzet.subtract(this.hpp);
        this.labaBersih = this.labaKotor.subtract(this.pengeluaran);
        this.transaksi++;
    }

    public void addExpense(BigDecimal expAmount) {
        if (expAmount != null) this.pengeluaran = this.pengeluaran.add(expAmount);
        this.labaBersih = this.labaKotor.subtract(this.pengeluaran);
    }

    public String getDate() {
        return date;
    }

    public BigDecimal getOmzet() {
        return omzet;
    }

    public BigDecimal getHpp() {
        return hpp;
    }

    public BigDecimal getLabaKotor() {
        return labaKotor;
    }

    public BigDecimal getPengeluaran() {
        return pengeluaran;
    }

    public BigDecimal getLabaBersih() {
        return labaBersih;
    }

    public int getTransaksi() {
        return transaksi;
    }
}
