package com.tegarcopyflow.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class ReportSummary {
    private BigDecimal omzet;
    private BigDecimal hpp;
    private BigDecimal labaKotor;
    private BigDecimal pengeluaran;
    private BigDecimal labaBersih;
    private double marginKotor;
    private double marginBersih;
    private int transaksi;

    public ReportSummary() {
        this.omzet = BigDecimal.ZERO;
        this.hpp = BigDecimal.ZERO;
        this.labaKotor = BigDecimal.ZERO;
        this.pengeluaran = BigDecimal.ZERO;
        this.labaBersih = BigDecimal.ZERO;
        this.marginKotor = 0.0;
        this.marginBersih = 0.0;
        this.transaksi = 0;
    }

    public ReportSummary(BigDecimal omzet, BigDecimal hpp, BigDecimal pengeluaran, int transaksi) {
        this.omzet = omzet != null ? omzet.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        this.hpp = hpp != null ? hpp.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        this.pengeluaran = pengeluaran != null ? pengeluaran.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        this.labaKotor = this.omzet.subtract(this.hpp).setScale(2, RoundingMode.HALF_UP);
        this.labaBersih = this.labaKotor.subtract(this.pengeluaran).setScale(2, RoundingMode.HALF_UP);
        this.transaksi = transaksi;

        if (this.omzet.compareTo(BigDecimal.ZERO) > 0) {
            this.marginKotor = this.labaKotor.divide(this.omzet, 4, RoundingMode.HALF_UP).doubleValue() * 100.0;
            this.marginBersih = this.labaBersih.divide(this.omzet, 4, RoundingMode.HALF_UP).doubleValue() * 100.0;
        } else {
            this.marginKotor = 0.0;
            this.marginBersih = 0.0;
        }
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

    public double getMarginKotor() {
        return marginKotor;
    }

    public double getMarginBersih() {
        return marginBersih;
    }

    public int getTransaksi() {
        return transaksi;
    }
}
