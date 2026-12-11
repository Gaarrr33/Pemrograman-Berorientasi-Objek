package com.tegarcopyflow.ui;

import com.tegarcopyflow.model.DailyReportStat;
import com.tegarcopyflow.model.Product;
import com.tegarcopyflow.model.Sale;
import com.tegarcopyflow.service.ProductService;
import com.tegarcopyflow.service.ReportService;
import com.tegarcopyflow.service.SaleService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class DashboardView extends JPanel {
    private final ProductService productService;
    private final SaleService saleService;
    private final ReportService reportService;
    private final MainFrame mainFrame;

    private JLabel omzetVal;
    private JLabel trxSub;
    private JLabel hppVal;
    private JLabel labaKotorVal;
    private JLabel pengeluaranVal;
    private JLabel labaBersihVal;

    private JPanel lowStockContainer;
    private JLabel lowStockBadge;
    private DefaultTableModel recentSalesModel;
    private JTable recentSalesTable;
    private ReportsView.DailyTrendChart trendChartPanel;

    public DashboardView(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
        this.productService = new ProductService();
        this.saleService = new SaleService();
        this.reportService = new ReportService();

        initUI();
    }

    private void initUI() {
        setLayout(new BorderLayout());
        setBackground(UITheme.COLOR_BG);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(UITheme.COLOR_BG);
        content.setBorder(new EmptyBorder(20, 24, 24, 24));

        // 1. Five Metric Cards Row
        JPanel metricsGrid = new JPanel(new GridLayout(1, 5, 14, 0));
        metricsGrid.setBackground(UITheme.COLOR_BG);
        metricsGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));

        // Card 1: Omzet
        JPanel omzetCard = createMetricCard("Omzet Hari Ini", "Rp 0", UITheme.COLOR_PRIMARY, "0 transaksi selesai");
        omzetVal = (JLabel) omzetCard.getClientProperty("valLabel");
        trxSub = (JLabel) omzetCard.getClientProperty("subLabel");
        metricsGrid.add(omzetCard);

        // Card 2: HPP
        JPanel hppCard = createMetricCard("HPP (Modal Terjual)", "Rp 0", UITheme.COLOR_TEXT_MUTED, "Kalkulasi FIFO otomatis");
        hppVal = (JLabel) hppCard.getClientProperty("valLabel");
        metricsGrid.add(hppCard);

        // Card 3: Laba Kotor
        JPanel lkCard = createMetricCard("Laba Kotor", "Rp 0", UITheme.COLOR_SUCCESS, "Omzet dikurangi HPP");
        labaKotorVal = (JLabel) lkCard.getClientProperty("valLabel");
        metricsGrid.add(lkCard);

        // Card 4: Pengeluaran
        JPanel expCard = createMetricCard("Pengeluaran", "Rp 0", UITheme.COLOR_WARNING, "Listrik, Tinta, Operasional");
        pengeluaranVal = (JLabel) expCard.getClientProperty("valLabel");
        metricsGrid.add(expCard);

        // Card 5: Laba Bersih
        JPanel lbCard = createMetricCard("Laba Bersih Hari Ini", "Rp 0", new Color(16, 185, 129), "Laba kotor - pengeluaran");
        lbCard.setBackground(new Color(240, 253, 244)); // emerald tint
        labaBersihVal = (JLabel) lbCard.getClientProperty("valLabel");
        metricsGrid.add(lbCard);

        content.add(metricsGrid);
        content.add(Box.createVerticalStrut(20));

        // 2. Middle Row: 7-Day Chart & Low Stock Alerts
        JPanel midRow = new JPanel(new GridLayout(1, 2, 16, 0));
        midRow.setBackground(UITheme.COLOR_BG);
        midRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 290));
        midRow.setPreferredSize(new Dimension(1000, 270));

        // Chart Card
        JPanel chartCard = UITheme.createCard();
        chartCard.setLayout(new BorderLayout(0, 10));

        JPanel chartHeader = new JPanel(new BorderLayout());
        chartHeader.setBackground(Color.WHITE);

        JPanel titleWrap = new JPanel(new GridLayout(2, 1, 0, 2));
        titleWrap.setBackground(Color.WHITE);
        JLabel chartTitle = new JLabel("Tren Penjualan & Laba Kotor 7 Hari");
        chartTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        chartTitle.setForeground(UITheme.COLOR_TEXT_MAIN);
        JLabel chartSub = new JLabel("Performa Omzet & Laba Kotor harian");
        chartSub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        chartSub.setForeground(UITheme.COLOR_TEXT_MUTED);
        titleWrap.add(chartTitle);
        titleWrap.add(chartSub);
        chartHeader.add(titleWrap, BorderLayout.WEST);

        // Legend: Omzet (Indigo) & Laba Kotor (Emerald)
        JPanel legendPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        legendPanel.setBackground(Color.WHITE);
        legendPanel.add(ReportsView.createLegendItem("Omzet", new Color(79, 70, 229)));
        legendPanel.add(ReportsView.createLegendItem("Laba Kotor", new Color(16, 185, 129)));
        chartHeader.add(legendPanel, BorderLayout.EAST);

        chartCard.add(chartHeader, BorderLayout.NORTH);

        trendChartPanel = new ReportsView.DailyTrendChart();
        chartCard.add(trendChartPanel, BorderLayout.CENTER);
        midRow.add(chartCard);

        // Low Stock Card
        JPanel lowStockCard = UITheme.createCard();
        lowStockCard.setLayout(new BorderLayout(0, 10));

        JPanel lsHeader = new JPanel(new BorderLayout());
        lsHeader.setBackground(Color.WHITE);
        JLabel lsTitle = new JLabel("Peringatan Stok Barang");
        lsTitle.setFont(UITheme.FONT_TITLE);
        lowStockBadge = new JLabel("0 Item");
        lowStockBadge.setFont(UITheme.FONT_SMALL_BOLD);
        lowStockBadge.setForeground(UITheme.COLOR_WARNING);
        lsHeader.add(lsTitle, BorderLayout.WEST);
        lsHeader.add(lowStockBadge, BorderLayout.EAST);
        lowStockCard.add(lsHeader, BorderLayout.NORTH);

        lowStockContainer = new JPanel();
        lowStockContainer.setLayout(new BoxLayout(lowStockContainer, BoxLayout.Y_AXIS));
        lowStockContainer.setBackground(Color.WHITE);
        JScrollPane lsScroll = new JScrollPane(lowStockContainer);
        lsScroll.setBorder(null);
        lowStockCard.add(lsScroll, BorderLayout.CENTER);

        midRow.add(lowStockCard);

        content.add(midRow);
        content.add(Box.createVerticalStrut(20));

        // 3. Bottom Card: Recent Transactions Table
        JPanel tableCard = UITheme.createCard();
        tableCard.setLayout(new BorderLayout(0, 12));

        JPanel tHeader = new JPanel(new BorderLayout());
        tHeader.setBackground(Color.WHITE);
        JLabel tTitle = new JLabel("Transaksi Penjualan Terakhir");
        tTitle.setFont(UITheme.FONT_TITLE);

        JButton viewAllBtn = UITheme.createOutlineButton("Lihat Semua Transaksi →");
        viewAllBtn.addActionListener(e -> mainFrame.navigateTo("reports"));
        tHeader.add(tTitle, BorderLayout.WEST);
        tHeader.add(viewAllBtn, BorderLayout.EAST);
        tableCard.add(tHeader, BorderLayout.NORTH);

        String[] cols = { "No. Invoice", "Waktu Transaksi", "Metode Bayar", "Total Transaksi", "Laba Kotor", "Status", "Aksi" };
        recentSalesModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) { return col == 6; }
        };
        recentSalesTable = new JTable(recentSalesModel);
        UITheme.styleTable(recentSalesTable);

        // Action button column in table
        recentSalesTable.getColumnModel().getColumn(6).setCellRenderer((table, value, isSelected, hasFocus, row, column) -> {
            JButton btn = new JButton("Struk");
            btn.setFont(UITheme.FONT_SMALL_BOLD);
            btn.setBackground(UITheme.COLOR_PRIMARY_LIGHT);
            btn.setForeground(UITheme.COLOR_PRIMARY_DARK);
            return btn;
        });

        recentSalesTable.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                int row = recentSalesTable.rowAtPoint(e.getPoint());
                int col = recentSalesTable.columnAtPoint(e.getPoint());
                if (row >= 0 && col == 6) {
                    String invoiceNum = (String) recentSalesModel.getValueAt(row, 0);
                    showReceiptByInvoice(invoiceNum);
                }
            }
        });

        JScrollPane tScroll = new JScrollPane(recentSalesTable);
        tScroll.setBorder(null);
        tScroll.setPreferredSize(new Dimension(800, 220));
        tableCard.add(tScroll, BorderLayout.CENTER);

        content.add(tableCard);

        JScrollPane mainScroll = new JScrollPane(content);
        mainScroll.setBorder(null);
        mainScroll.getVerticalScrollBar().setUnitIncrement(16);
        add(mainScroll, BorderLayout.CENTER);
    }

    private JPanel createMetricCard(String label, String value, Color valColor, String sub) {
        JPanel card = UITheme.createCard();
        card.setLayout(new BorderLayout(0, 4));

        JLabel lbl = new JLabel(label);
        lbl.setFont(UITheme.FONT_SMALL_BOLD);
        lbl.setForeground(UITheme.COLOR_TEXT_MUTED);

        JLabel val = new JLabel(value);
        val.setFont(UITheme.FONT_TITLE_LARGE);
        val.setForeground(valColor);

        JLabel subLbl = new JLabel(sub);
        subLbl.setFont(UITheme.FONT_SMALL);
        subLbl.setForeground(UITheme.COLOR_TEXT_MUTED);

        card.add(lbl, BorderLayout.NORTH);
        card.add(val, BorderLayout.CENTER);
        card.add(subLbl, BorderLayout.SOUTH);

        card.putClientProperty("valLabel", val);
        card.putClientProperty("subLabel", subLbl);
        return card;
    }

    public void refreshData() {
        // Today's summary
        ReportService.FullReportData report = reportService.generateReport("daily", null, null);
        omzetVal.setText(UITheme.formatRupiah(report.summary.getOmzet()));
        trxSub.setText(report.summary.getTransaksi() + " transaksi selesai");
        hppVal.setText(UITheme.formatRupiah(report.summary.getHpp()));
        labaKotorVal.setText(UITheme.formatRupiah(report.summary.getLabaKotor()));
        pengeluaranVal.setText(UITheme.formatRupiah(report.summary.getPengeluaran()));
        labaBersihVal.setText(UITheme.formatRupiah(report.summary.getLabaBersih()));

        // 7-day trend chart
        ReportService.FullReportData weekReport = reportService.generateReport("weekly", null, null);
        trendChartPanel.setData(weekReport.dailyStats);

        // Low stock products
        lowStockContainer.removeAll();
        List<Product> products = productService.getAllProducts(false);
        int lowCount = 0;
        for (Product p : products) {
            if (p.isProduct() && ("HABIS".equals(p.getStockStatus()) || "MENIPIS".equals(p.getStockStatus()))) {
                lowCount++;
                lowStockContainer.add(createLowStockItem(p));
                lowStockContainer.add(Box.createVerticalStrut(6));
            }
        }
        if (lowCount == 0) {
            JLabel emptyLbl = new JLabel("✨ Semua stok barang aman di atas batas minimum.");
            emptyLbl.setFont(UITheme.FONT_REGULAR);
            emptyLbl.setForeground(UITheme.COLOR_SUCCESS);
            lowStockContainer.add(emptyLbl);
        }
        lowStockBadge.setText(lowCount + " Item");
        lowStockContainer.revalidate();
        lowStockContainer.repaint();

        // Recent sales table
        recentSalesModel.setRowCount(0);
        List<Sale> recents = saleService.getRecentSales(8);
        for (Sale s : recents) {
            recentSalesModel.addRow(new Object[]{
                    s.getInvoiceNumber(),
                    s.getSaleDate().replace('T', ' ').substring(0, Math.min(19, s.getSaleDate().length())),
                    s.getPaymentMethod(),
                    UITheme.formatRupiah(s.getTotal()),
                    UITheme.formatRupiah(s.getGrossProfit()),
                    s.getStatus(),
                    "Struk"
            });
        }
    }

    private JPanel createLowStockItem(Product p) {
        JPanel item = new JPanel(new BorderLayout());
        item.setBackground(new Color(248, 250, 252));
        item.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.COLOR_BORDER, 1),
                new EmptyBorder(8, 10, 8, 10)
        ));

        JLabel nameLbl = new JLabel(p.getName());
        nameLbl.setFont(UITheme.FONT_BOLD);

        String badgeText = "HABIS".equals(p.getStockStatus()) ? "HABIS (0 " + p.getUnit() + ")" : "Sisa " + String.format("%.0f", p.getStock()) + " " + p.getUnit();
        JLabel badge = new JLabel(badgeText);
        badge.setFont(UITheme.FONT_SMALL_BOLD);
        badge.setForeground("HABIS".equals(p.getStockStatus()) ? UITheme.COLOR_DANGER : UITheme.COLOR_WARNING);

        item.add(nameLbl, BorderLayout.WEST);
        item.add(badge, BorderLayout.EAST);
        item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        return item;
    }

    private void showReceiptByInvoice(String invoice) {
        List<Sale> all = saleService.getAllSales();
        for (Sale s : all) {
            if (s.getInvoiceNumber().equals(invoice)) {
                Sale full = saleService.getSaleDetail(s.getId());
                ReceiptDialog dlg = new ReceiptDialog(mainFrame, full, mainFrame.getSettingsService().getSettings(), full.getTotal(), BigDecimal.ZERO);
                dlg.setVisible(true);
                return;
            }
        }
    }
}
