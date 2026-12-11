package com.tegarcopyflow.ui;

import com.tegarcopyflow.model.*;
import com.tegarcopyflow.service.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

/**
 * Halaman Laporan Keuangan & Analisis Laba.
 * Didesain presisi sesuai UI web Tegar CopyFlow dengan:
 * - 8 Kartu KPI Finansial Lengkap (Omzet, HPP, Laba Kotor, Pengeluaran, Laba Bersih, Margin Kotor, Margin Bersih, Transaksi)
 * - Filter Periode Interaktif Pill Buttons (Hari Ini, Mingguan, Bulanan, Tahunan, Custom)
 * - Ekspor Dokumen Resmi (PDF & Excel Spreadsheet Berformat Rapi)
 * - 7 Sub-Navigasi Tab: Ringkasan, Penjualan, Laba Rugi, Pengeluaran, Inventory, HPP FIFO, Produk
 */
public class ReportsView extends JPanel {
    private final MainFrame mainFrame;
    private final ReportService reportService;
    private final SaleService saleService;
    private final ProductService productService;
    private final StockService stockService;

    // Period state
    private String currentPeriod = "daily";
    private String customStart = null;
    private String customEnd = null;
    private JLabel periodIndicatorLabel;
    private final List<PillButton> periodButtons = new ArrayList<>();

    // 8 Metric Cards Components
    private JLabel omzetValLabel;
    private JLabel hppValLabel;
    private JLabel labaKotorValLabel;
    private JLabel labaKotorSubLabel;
    private JLabel pengeluaranValLabel;
    private JLabel labaBersihValLabel;
    private JLabel labaBersihSubLabel;
    private JLabel marginKotorValLabel;
    private JLabel marginBersihValLabel;
    private JLabel transaksiValLabel;

    // Sub-Nav Tabs & CardLayout
    private final List<PillButton> tabButtons = new ArrayList<>();
    private CardLayout subTabCardLayout;
    private JPanel subTabContainer;
    private String currentActiveTab = "ringkasan";

    // Sub-Tab 1: Ringkasan Panels & Controls
    private JPanel dailyTrendContainer;
    private JPanel expCategoryContainer;
    private JLabel expCategorySubtitle;
    private SmallToggleButton btnBatangView;
    private SmallToggleButton btnRincianView;
    private String expenseChartMode = "batang";
    private ExpenseCategoryChart activeExpenseChart;
    private DefaultTableModel topProductsModel;
    private JTable topProductsTable;
    private JLabel topProductsBadge;

    // Sub-Tab 2: Penjualan Table
    private DefaultTableModel salesModel;
    private JTable salesTable;

    // Sub-Tab 3: Laba Rugi Table
    private DefaultTableModel incomeStatementModel;
    private JTable incomeStatementTable;

    // Sub-Tab 4: Pengeluaran Table
    private DefaultTableModel expensesModel;
    private JTable expensesTable;

    // Sub-Tab 5: Inventory Table
    private DefaultTableModel inventoryModel;
    private JTable inventoryTable;

    // Sub-Tab 6: HPP FIFO Batches Table
    private DefaultTableModel fifoBatchesModel;
    private JTable fifoBatchesTable;

    // Sub-Tab 7: Produk Table
    private DefaultTableModel productStatModel;
    private JTable productStatTable;

    // Stored report data
    private ReportService.FullReportData lastReportData;

    public ReportsView(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
        this.reportService = new ReportService();
        this.saleService = new SaleService();
        this.productService = new ProductService();
        this.stockService = new StockService();

        initUI();
    }

    private void initUI() {
        setLayout(new BorderLayout());
        setBackground(UITheme.COLOR_BG);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(UITheme.COLOR_BG);
        content.setBorder(new EmptyBorder(24, 28, 28, 28));

        // 1. Header (Title, Subtitle, Filter Pills & Export Buttons)
        content.add(createTopHeaderSection());
        content.add(Box.createVerticalStrut(18));

        // 2. 8 Financial KPI Cards (2 rows x 4 columns)
        content.add(createKpiCardsSection());
        content.add(Box.createVerticalStrut(20));

        // 3. Sub-Navigasi Pill Tabs (Ringkasan, Penjualan, Laba Rugi, Pengeluaran, Inventory, HPP FIFO, Produk)
        content.add(createSubNavPillTabs());
        content.add(Box.createVerticalStrut(16));

        // 4. Sub-Tab Content Views
        content.add(createSubTabViews());

        JScrollPane scrollPane = new JScrollPane(content);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(scrollPane, BorderLayout.CENTER);
    }

    // =========================================================================
    // 1. TOP HEADER SECTION (Title, Filter Pills, Downloads)
    // =========================================================================
    private JPanel createTopHeaderSection() {
        JPanel headerPanel = new JPanel();
        headerPanel.setLayout(new BoxLayout(headerPanel, BoxLayout.Y_AXIS));
        headerPanel.setBackground(UITheme.COLOR_BG);

        // Title row
        JLabel titleLbl = new JLabel("Laporan");
        titleLbl.setFont(new Font("Segoe UI", Font.BOLD, 22));
        titleLbl.setForeground(UITheme.COLOR_TEXT_MAIN);

        JLabel subLbl = new JLabel("Kelola bisnis fotocopy & ATK dengan mudah");
        subLbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subLbl.setForeground(UITheme.COLOR_TEXT_MUTED);

        headerPanel.add(titleLbl);
        headerPanel.add(Box.createVerticalStrut(2));
        headerPanel.add(subLbl);
        headerPanel.add(Box.createVerticalStrut(16));

        // Row of Period Filter Pills & Action Buttons
        JPanel filterActionRow = new JPanel(new BorderLayout());
        filterActionRow.setBackground(UITheme.COLOR_BG);

        // Left: Filter Pills & Period Indicator
        JPanel leftFilterWrap = new JPanel();
        leftFilterWrap.setLayout(new BoxLayout(leftFilterWrap, BoxLayout.Y_AXIS));
        leftFilterWrap.setBackground(UITheme.COLOR_BG);

        JPanel pillRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        pillRow.setBackground(UITheme.COLOR_BG);

        String[] pKeys = { "daily", "weekly", "monthly", "yearly", "custom" };
        String[] pLabels = { "Hari Ini", "Mingguan", "Bulanan", "Tahunan", "Custom" };

        for (int i = 0; i < pKeys.length; i++) {
            final String k = pKeys[i];
            PillButton btn = new PillButton(pLabels[i]);
            btn.setActiveBg(new Color(79, 70, 229)); // Vibrant indigo #4F46E5
            if (i == 0) btn.setActive(true);

            btn.addActionListener(e -> {
                if ("custom".equals(k)) {
                    handleCustomPeriodClick();
                } else {
                    currentPeriod = k;
                    updatePeriodPillSelection(btn);
                    refreshData();
                }
            });

            periodButtons.add(btn);
            pillRow.add(btn);
        }
        leftFilterWrap.add(pillRow);
        leftFilterWrap.add(Box.createVerticalStrut(6));

        // Subtitle indicator: "Periode: 27 Okt 2026 · Zona waktu Asia/Jakarta"
        periodIndicatorLabel = new JLabel("Periode: Memuat data... · Zona waktu Asia/Jakarta");
        periodIndicatorLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        periodIndicatorLabel.setForeground(UITheme.COLOR_TEXT_MUTED);
        leftFilterWrap.add(periodIndicatorLabel);

        filterActionRow.add(leftFilterWrap, BorderLayout.WEST);

        // Right: Download PDF & Download Excel Buttons
        JPanel rightActionWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightActionWrap.setBackground(UITheme.COLOR_BG);

        JButton pdfBtn = createOutlinedButton("📄 Download PDF", new Color(15, 23, 42), new Color(203, 213, 225));
        pdfBtn.addActionListener(e -> handleExportPdf());

        JButton excelBtn = createExcelOutlinedButton("📊 Download Excel");
        excelBtn.addActionListener(e -> handleExportExcel());

        rightActionWrap.add(pdfBtn);
        rightActionWrap.add(excelBtn);

        filterActionRow.add(rightActionWrap, BorderLayout.EAST);
        headerPanel.add(filterActionRow);

        return headerPanel;
    }

    private void updatePeriodPillSelection(PillButton selected) {
        for (PillButton b : periodButtons) {
            b.setActive(b == selected);
        }
    }

    private void handleCustomPeriodClick() {
        JPanel p = new JPanel(new GridLayout(2, 2, 8, 8));
        JTextField sField = new JTextField(customStart != null ? customStart : LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE));
        JTextField eField = new JTextField(customEnd != null ? customEnd : LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE));
        p.add(new JLabel("Tanggal Mulai (YYYY-MM-DD):"));
        p.add(sField);
        p.add(new JLabel("Tanggal Selesai (YYYY-MM-DD):"));
        p.add(eField);

        int res = JOptionPane.showConfirmDialog(this, p, "Pilih Rentang Tanggal Khusus", JOptionPane.OK_CANCEL_OPTION);
        if (res == JOptionPane.OK_OPTION) {
            String s = sField.getText().trim();
            String e = eField.getText().trim();
            if (!s.isEmpty() && !e.isEmpty()) {
                currentPeriod = "custom";
                customStart = s;
                customEnd = e;
                for (PillButton b : periodButtons) {
                    b.setActive(b.getText().equals("Custom"));
                }
                refreshData();
            }
        }
    }

    // =========================================================================
    // 2. 8 FINANCIAL KPI CARDS SECTION (2 Rows x 4 Columns)
    // =========================================================================
    private JPanel createKpiCardsSection() {
        JPanel grid = new JPanel(new GridLayout(2, 4, 14, 14));
        grid.setBackground(UITheme.COLOR_BG);
        grid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 210));

        // Card 1: Omzet
        JPanel c1 = createMetricCard("Omzet", "Rp 0", null, "$", new Color(238, 242, 255), new Color(79, 70, 229));
        omzetValLabel = (JLabel) c1.getClientProperty("valLabel");

        // Card 2: HPP
        JPanel c2 = createMetricCard("HPP", "Rp 0", null, "📦", new Color(254, 243, 199), new Color(217, 119, 6));
        hppValLabel = (JLabel) c2.getClientProperty("valLabel");

        // Card 3: Laba Kotor
        JPanel c3 = createMetricCard("Laba Kotor", "Rp 0", "Margin 0,0%", "↗", new Color(220, 252, 231), new Color(22, 163, 74));
        labaKotorValLabel = (JLabel) c3.getClientProperty("valLabel");
        labaKotorSubLabel = (JLabel) c3.getClientProperty("subLabel");

        // Card 4: Pengeluaran
        JPanel c4 = createMetricCard("Pengeluaran", "Rp 0", null, "👛", new Color(254, 226, 226), new Color(220, 38, 38));
        pengeluaranValLabel = (JLabel) c4.getClientProperty("valLabel");

        // Card 5: Laba Bersih
        JPanel c5 = createMetricCard("Laba Bersih", "Rp 0", "Margin 0,0%", "↗", new Color(224, 242, 254), new Color(2, 132, 199));
        labaBersihValLabel = (JLabel) c5.getClientProperty("valLabel");
        labaBersihSubLabel = (JLabel) c5.getClientProperty("subLabel");

        // Card 6: Margin Kotor
        JPanel c6 = createMetricCard("Margin Kotor", "0,0%", null, "%", new Color(220, 252, 231), new Color(22, 163, 74));
        marginKotorValLabel = (JLabel) c6.getClientProperty("valLabel");

        // Card 7: Margin Bersih
        JPanel c7 = createMetricCard("Margin Bersih", "0,0%", null, "%", new Color(224, 242, 254), new Color(2, 132, 199));
        marginBersihValLabel = (JLabel) c7.getClientProperty("valLabel");

        // Card 8: Transaksi
        JPanel c8 = createMetricCard("Transaksi", "0", null, "💵", new Color(241, 245, 249), new Color(71, 85, 105));
        transaksiValLabel = (JLabel) c8.getClientProperty("valLabel");

        grid.add(c1);
        grid.add(c2);
        grid.add(c3);
        grid.add(c4);
        grid.add(c5);
        grid.add(c6);
        grid.add(c7);
        grid.add(c8);

        return grid;
    }

    private JPanel createMetricCard(String title, String initialVal, String sub, String icon, Color badgeBg, Color badgeFg) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(226, 232, 240), 1, true),
                new EmptyBorder(16, 18, 16, 18)
        ));

        // Top Row: Title (Left) + Badge Icon (Right)
        JPanel topRow = new JPanel(new BorderLayout());
        topRow.setBackground(Color.WHITE);

        JLabel tLbl = new JLabel(title);
        tLbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        tLbl.setForeground(new Color(100, 116, 139)); // Slate 500
        topRow.add(tLbl, BorderLayout.WEST);

        IconBadge badge = new IconBadge(icon, badgeBg, badgeFg);
        topRow.add(badge, BorderLayout.EAST);
        card.add(topRow, BorderLayout.NORTH);

        // Center / Value Row
        JPanel valWrap = new JPanel(new BorderLayout(0, 4));
        valWrap.setBackground(Color.WHITE);

        JLabel vLbl = new JLabel(initialVal);
        vLbl.setFont(new Font("Segoe UI", Font.BOLD, 20));
        vLbl.setForeground(new Color(15, 23, 42)); // Slate 900
        valWrap.add(vLbl, BorderLayout.CENTER);

        JLabel sLbl = new JLabel(sub != null ? sub : " ");
        sLbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        sLbl.setForeground(new Color(100, 116, 139));
        valWrap.add(sLbl, BorderLayout.SOUTH);

        card.add(valWrap, BorderLayout.CENTER);

        card.putClientProperty("valLabel", vLbl);
        card.putClientProperty("subLabel", sLbl);
        return card;
    }

    // =========================================================================
    // 3. SUB-NAV PILL TABS
    // =========================================================================
    private JPanel createSubNavPillTabs() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row.setBackground(UITheme.COLOR_BG);

        String[] tabs = { "Ringkasan", "Penjualan", "Laba Rugi", "Pengeluaran", "Inventory", "HPP FIFO", "Produk" };
        String[] tabKeys = { "ringkasan", "penjualan", "labarugi", "pengeluaran", "inventory", "hppfifo", "produk" };

        for (int i = 0; i < tabs.length; i++) {
            final String key = tabKeys[i];
            PillButton btn = new PillButton(tabs[i]);
            btn.setActiveBg(new Color(15, 23, 42)); // Dark Slate #0F172A when active

            if (i == 0) btn.setActive(true);

            btn.addActionListener(e -> {
                currentActiveTab = key;
                for (PillButton b : tabButtons) {
                    b.setActive(b == btn);
                }
                subTabCardLayout.show(subTabContainer, key);
                refreshCurrentTabContent();
            });

            tabButtons.add(btn);
            row.add(btn);
        }

        return row;
    }

    // =========================================================================
    // 4. SUB-TAB CONTAINER VIEWS
    // =========================================================================
    private JPanel createSubTabViews() {
        subTabCardLayout = new CardLayout();
        subTabContainer = new JPanel(subTabCardLayout);
        subTabContainer.setBackground(UITheme.COLOR_BG);

        // Tab 1: Ringkasan (Side-by-side: Tren Harian & Pengeluaran per Kategori)
        subTabContainer.add(createRingkasanTabView(), "ringkasan");

        // Tab 2: Penjualan (Log Transaksi Penjualan)
        subTabContainer.add(createPenjualanTabView(), "penjualan");

        // Tab 3: Laba Rugi (Laporan Laba Rugi Komprehensif)
        subTabContainer.add(createLabaRugiTabView(), "labarugi");

        // Tab 4: Pengeluaran (Catatan Biaya Operasional)
        subTabContainer.add(createPengeluaranTabView(), "pengeluaran");

        // Tab 5: Inventory (Status Stok Fisik & Nilai Aset)
        subTabContainer.add(createInventoryTabView(), "inventory");

        // Tab 6: HPP FIFO (Pelacak Batch Restock FIFO Aktif)
        subTabContainer.add(createHppFifoTabView(), "hppfifo");

        // Tab 7: Produk (Performa Penjualan Produk & Jasa)
        subTabContainer.add(createProdukTabView(), "produk");

        return subTabContainer;
    }

    // -------------------------------------------------------------------------
    // Sub-Tab 1: Ringkasan View (Charts & Top Products Table)
    // -------------------------------------------------------------------------
    private JPanel createRingkasanTabView() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(UITheme.COLOR_BG);

        // Row 1: Side-by-side Cards (Tren Harian & Pengeluaran per Kategori)
        JPanel chartsRow = new JPanel(new GridLayout(1, 2, 16, 0));
        chartsRow.setBackground(UITheme.COLOR_BG);
        chartsRow.setPreferredSize(new Dimension(1000, 340));
        chartsRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 340));

        // Left Card: Tren Harian
        JPanel leftCard = UITheme.createCard();
        leftCard.setLayout(new BorderLayout(0, 10));

        // Left Card Header: Title + Legend (Omzet & Laba Kotor)
        JPanel leftHeader = new JPanel(new BorderLayout());
        leftHeader.setBackground(Color.WHITE);

        JPanel leftTitleWrap = new JPanel(new GridLayout(2, 1, 0, 2));
        leftTitleWrap.setBackground(Color.WHITE);
        JLabel lTitle = new JLabel("Tren Harian");
        lTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lTitle.setForeground(UITheme.COLOR_TEXT_MAIN);
        JLabel lSub = new JLabel("Performa Omzet & Laba Kotor per hari");
        lSub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lSub.setForeground(UITheme.COLOR_TEXT_MUTED);
        leftTitleWrap.add(lTitle);
        leftTitleWrap.add(lSub);
        leftHeader.add(leftTitleWrap, BorderLayout.WEST);

        JPanel legendWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        legendWrap.setBackground(Color.WHITE);
        legendWrap.add(createLegendItem("Omzet", new Color(79, 70, 229)));
        legendWrap.add(createLegendItem("Laba Kotor", new Color(16, 185, 129)));
        leftHeader.add(legendWrap, BorderLayout.EAST);

        leftCard.add(leftHeader, BorderLayout.NORTH);

        dailyTrendContainer = new JPanel(new BorderLayout());
        dailyTrendContainer.setBackground(Color.WHITE);
        leftCard.add(dailyTrendContainer, BorderLayout.CENTER);

        // Right Card: Pengeluaran per Kategori
        JPanel rightCard = UITheme.createCard();
        rightCard.setLayout(new BorderLayout(0, 10));

        JPanel rightHeader = new JPanel(new BorderLayout());
        rightHeader.setBackground(Color.WHITE);

        JPanel rightTitleWrap = new JPanel(new GridLayout(2, 1, 0, 2));
        rightTitleWrap.setBackground(Color.WHITE);
        JLabel rTitle = new JLabel("Pengeluaran per Kategori");
        rTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        rTitle.setForeground(UITheme.COLOR_TEXT_MAIN);
        expCategorySubtitle = new JLabel("Distribusi biaya operasional toko");
        expCategorySubtitle.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        expCategorySubtitle.setForeground(UITheme.COLOR_TEXT_MUTED);
        rightTitleWrap.add(rTitle);
        rightTitleWrap.add(expCategorySubtitle);
        rightHeader.add(rightTitleWrap, BorderLayout.WEST);

        // View Switcher Buttons (Diagram Batang vs Rincian Bar)
        JPanel toggleWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        toggleWrap.setBackground(Color.WHITE);
        btnBatangView = new SmallToggleButton("📊 Batang", true);
        btnRincianView = new SmallToggleButton("📋 Rincian", false);
        btnBatangView.addActionListener(e -> {
            btnBatangView.setSelected(true);
            btnRincianView.setSelected(false);
            expenseChartMode = "batang";
            if (activeExpenseChart != null) activeExpenseChart.setMode("batang");
        });
        btnRincianView.addActionListener(e -> {
            btnBatangView.setSelected(false);
            btnRincianView.setSelected(true);
            expenseChartMode = "rincian";
            if (activeExpenseChart != null) activeExpenseChart.setMode("rincian");
        });
        toggleWrap.add(btnBatangView);
        toggleWrap.add(btnRincianView);
        rightHeader.add(toggleWrap, BorderLayout.EAST);

        rightCard.add(rightHeader, BorderLayout.NORTH);

        expCategoryContainer = new JPanel(new BorderLayout());
        expCategoryContainer.setBackground(Color.WHITE);
        rightCard.add(expCategoryContainer, BorderLayout.CENTER);

        chartsRow.add(leftCard);
        chartsRow.add(rightCard);
        p.add(chartsRow);
        p.add(Box.createVerticalStrut(18));

        // Row 2: Top Selling Products Card
        JPanel topTableCard = UITheme.createCard();
        topTableCard.setLayout(new BorderLayout(0, 12));
        topTableCard.setPreferredSize(new Dimension(1000, 310));

        // Header for Top Products
        JPanel tHeader = new JPanel(new BorderLayout());
        tHeader.setBackground(Color.WHITE);

        JPanel tTitleWrap = new JPanel(new GridLayout(2, 1, 0, 2));
        tTitleWrap.setBackground(Color.WHITE);
        JLabel ttTitle = new JLabel("🏆 Top Barang & Jasa Paling Banyak Terjual");
        ttTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        ttTitle.setForeground(UITheme.COLOR_TEXT_MAIN);
        JLabel ttSub = new JLabel("Peringkat produk berdasarkan kuantitas penjualan tertinggi pada periode ini");
        ttSub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        ttSub.setForeground(UITheme.COLOR_TEXT_MUTED);
        tTitleWrap.add(ttTitle);
        tTitleWrap.add(ttSub);
        tHeader.add(tTitleWrap, BorderLayout.WEST);

        JPanel tActionWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        tActionWrap.setBackground(Color.WHITE);

        topProductsBadge = new JLabel("0 Produk Terjual");
        topProductsBadge.setFont(new Font("Segoe UI", Font.BOLD, 11));
        topProductsBadge.setForeground(new Color(79, 70, 229));
        topProductsBadge.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(199, 210, 254), 1, true),
                new EmptyBorder(4, 10, 4, 10)
        ));
        tActionWrap.add(topProductsBadge);

        JButton viewAllProdBtn = UITheme.createOutlineButton("Lihat Analisis Produk Lengkap →");
        viewAllProdBtn.addActionListener(e -> {
            currentActiveTab = "produk";
            for (PillButton b : tabButtons) {
                b.setActive("Produk".equals(b.getText()));
            }
            subTabCardLayout.show(subTabContainer, "produk");
            refreshCurrentTabContent();
        });
        tActionWrap.add(viewAllProdBtn);
        tHeader.add(tActionWrap, BorderLayout.EAST);

        topTableCard.add(tHeader, BorderLayout.NORTH);

        // Table definition
        String[] cols = { "#", "Nama Barang / Jasa", "Tipe", "Qty Terjual", "Total Omzet", "Total HPP (FIFO)", "Laba Kotor", "Margin Laba", "Porsi Omzet" };
        topProductsModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        topProductsTable = new JTable(topProductsModel);
        UITheme.styleTable(topProductsTable);

        // Column formatting and alignment
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        DefaultTableCellRenderer rightRenderer = new DefaultTableCellRenderer();
        rightRenderer.setHorizontalAlignment(SwingConstants.RIGHT);

        topProductsTable.getColumnModel().getColumn(0).setPreferredWidth(50);
        topProductsTable.getColumnModel().getColumn(0).setCellRenderer(centerRenderer);

        topProductsTable.getColumnModel().getColumn(1).setPreferredWidth(230);

        topProductsTable.getColumnModel().getColumn(2).setPreferredWidth(110);
        topProductsTable.getColumnModel().getColumn(2).setCellRenderer(centerRenderer);

        topProductsTable.getColumnModel().getColumn(3).setPreferredWidth(100);
        topProductsTable.getColumnModel().getColumn(3).setCellRenderer(rightRenderer);

        topProductsTable.getColumnModel().getColumn(4).setPreferredWidth(120);
        topProductsTable.getColumnModel().getColumn(4).setCellRenderer(rightRenderer);

        topProductsTable.getColumnModel().getColumn(5).setPreferredWidth(120);
        topProductsTable.getColumnModel().getColumn(5).setCellRenderer(rightRenderer);

        topProductsTable.getColumnModel().getColumn(6).setPreferredWidth(120);
        topProductsTable.getColumnModel().getColumn(6).setCellRenderer(rightRenderer);

        topProductsTable.getColumnModel().getColumn(7).setPreferredWidth(90);
        topProductsTable.getColumnModel().getColumn(7).setCellRenderer(centerRenderer);

        topProductsTable.getColumnModel().getColumn(8).setPreferredWidth(90);
        topProductsTable.getColumnModel().getColumn(8).setCellRenderer(centerRenderer);

        JScrollPane topScroll = new JScrollPane(topProductsTable);
        topScroll.setBorder(BorderFactory.createLineBorder(new Color(226, 232, 240)));
        topTableCard.add(topScroll, BorderLayout.CENTER);

        p.add(topTableCard);
        return p;
    }

    // -------------------------------------------------------------------------
    // Sub-Tab 2: Penjualan View
    // -------------------------------------------------------------------------
    private JPanel createPenjualanTabView() {
        JPanel p = UITheme.createCard();
        p.setLayout(new BorderLayout(0, 10));

        String[] cols = { "No. Invoice", "Tanggal & Jam", "Metode", "Total", "HPP (FIFO)", "Laba Kotor", "Status", "Catatan" };
        salesModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        salesTable = new JTable(salesModel);
        UITheme.styleTable(salesTable);

        JPanel actionRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        actionRow.setBackground(Color.WHITE);

        JButton viewReceiptBtn = UITheme.createPrimaryButton("🧾 Cetak / Pratinjau Struk");
        viewReceiptBtn.addActionListener(e -> showSelectedSaleReceipt());

        JButton cancelSaleBtn = UITheme.createDangerButton("🚫 Batalkan Transaksi");
        cancelSaleBtn.addActionListener(e -> cancelSelectedSale());

        actionRow.add(viewReceiptBtn);
        actionRow.add(cancelSaleBtn);

        p.add(new JScrollPane(salesTable), BorderLayout.CENTER);
        p.add(actionRow, BorderLayout.SOUTH);
        p.setPreferredSize(new Dimension(1000, 360));
        return p;
    }

    // -------------------------------------------------------------------------
    // Sub-Tab 3: Laba Rugi View
    // -------------------------------------------------------------------------
    private JPanel createLabaRugiTabView() {
        JPanel p = UITheme.createCard();
        p.setLayout(new BorderLayout(0, 10));

        String[] cols = { "Komponen Keuangan Laba Rugi", "Nominal (Rp)", "Persentase / Keterangan" };
        incomeStatementModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        incomeStatementTable = new JTable(incomeStatementModel);
        UITheme.styleTable(incomeStatementTable);

        p.add(new JScrollPane(incomeStatementTable), BorderLayout.CENTER);
        p.setPreferredSize(new Dimension(1000, 360));
        return p;
    }

    // -------------------------------------------------------------------------
    // Sub-Tab 4: Pengeluaran View
    // -------------------------------------------------------------------------
    private JPanel createPengeluaranTabView() {
        JPanel p = UITheme.createCard();
        p.setLayout(new BorderLayout(0, 10));

        String[] cols = { "Tanggal", "Kategori", "Deskripsi Biaya", "Nominal Pengeluaran", "Catatan" };
        expensesModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        expensesTable = new JTable(expensesModel);
        UITheme.styleTable(expensesTable);

        p.add(new JScrollPane(expensesTable), BorderLayout.CENTER);
        p.setPreferredSize(new Dimension(1000, 360));
        return p;
    }

    // -------------------------------------------------------------------------
    // Sub-Tab 5: Inventory View
    // -------------------------------------------------------------------------
    private JPanel createInventoryTabView() {
        JPanel p = UITheme.createCard();
        p.setLayout(new BorderLayout(0, 10));

        String[] cols = { "Nama Produk / Barang", "Kategori", "Tipe", "Stok Fisik", "Satuan", "Harga Jual", "Total Nilai Aset FIFO" };
        inventoryModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        inventoryTable = new JTable(inventoryModel);
        UITheme.styleTable(inventoryTable);

        p.add(new JScrollPane(inventoryTable), BorderLayout.CENTER);
        p.setPreferredSize(new Dimension(1000, 360));
        return p;
    }

    // -------------------------------------------------------------------------
    // Sub-Tab 6: HPP FIFO Batches View
    // -------------------------------------------------------------------------
    private JPanel createHppFifoTabView() {
        JPanel p = UITheme.createCard();
        p.setLayout(new BorderLayout(0, 10));

        String[] cols = { "Nama Barang", "ID Batch", "Tanggal Masuk", "Qty Masuk", "Sisa Stok Unit", "Modal per Unit (Rp)", "Sisa Nilai Aset Batch", "Catatan" };
        fifoBatchesModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        fifoBatchesTable = new JTable(fifoBatchesModel);
        UITheme.styleTable(fifoBatchesTable);

        p.add(new JScrollPane(fifoBatchesTable), BorderLayout.CENTER);
        p.setPreferredSize(new Dimension(1000, 360));
        return p;
    }

    // -------------------------------------------------------------------------
    // Sub-Tab 7: Produk View
    // -------------------------------------------------------------------------
    private JPanel createProdukTabView() {
        JPanel p = UITheme.createCard();
        p.setLayout(new BorderLayout(0, 10));

        String[] cols = { "Nama Barang / Jasa", "Tipe", "Qty Terjual", "Total Omzet", "Total HPP (FIFO)", "Laba Kotor", "Margin Laba" };
        productStatModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        productStatTable = new JTable(productStatModel);
        UITheme.styleTable(productStatTable);

        p.add(new JScrollPane(productStatTable), BorderLayout.CENTER);
        p.setPreferredSize(new Dimension(1000, 360));
        return p;
    }

    // =========================================================================
    // REFRESH & DATA POPULATION
    // =========================================================================
    public void refreshData() {
        String s = "custom".equals(currentPeriod) ? customStart : null;
        String e = "custom".equals(currentPeriod) ? customEnd : null;

        ReportService.FullReportData rep = reportService.generateReport(currentPeriod, s, e);
        this.lastReportData = rep;

        // Update Subtitle indicator text
        String formattedStart = rep.start != null ? rep.start : "";
        String formattedEnd = rep.end != null ? rep.end : "";
        String dateText = formattedStart.equals(formattedEnd) ? formattedStart : formattedStart + " s/d " + formattedEnd;
        periodIndicatorLabel.setText("Periode: " + dateText + " · Zona waktu Asia/Jakarta");

        // 1. Populate 8 KPI Metric Cards
        omzetValLabel.setText(UITheme.formatRupiah(rep.summary.getOmzet()));
        hppValLabel.setText(UITheme.formatRupiah(rep.summary.getHpp()));
        labaKotorValLabel.setText(UITheme.formatRupiah(rep.summary.getLabaKotor()));
        labaKotorSubLabel.setText(String.format(Locale.US, "Margin %.1f%%", rep.summary.getMarginKotor()));
        pengeluaranValLabel.setText(UITheme.formatRupiah(rep.summary.getPengeluaran()));
        labaBersihValLabel.setText(UITheme.formatRupiah(rep.summary.getLabaBersih()));
        labaBersihSubLabel.setText(String.format(Locale.US, "Margin %.1f%%", rep.summary.getMarginBersih()));
        marginKotorValLabel.setText(String.format(Locale.US, "%.1f%%", rep.summary.getMarginKotor()));
        marginBersihValLabel.setText(String.format(Locale.US, "%.1f%%", rep.summary.getMarginBersih()));
        transaksiValLabel.setText(String.valueOf(rep.summary.getTransaksi()));

        // 2. Refresh active sub-tab content
        refreshCurrentTabContent();
    }

    private void refreshCurrentTabContent() {
        if (lastReportData == null) return;

        // Sub-Tab 1: Ringkasan (Tren Harian & Pengeluaran Kategori)
        dailyTrendContainer.removeAll();
        if (lastReportData.dailyStats == null || lastReportData.dailyStats.isEmpty()) {
            dailyTrendContainer.add(createEmptyChartPanel("Belum ada data transaksi penjualan pada periode ini"), BorderLayout.CENTER);
        } else {
            dailyTrendContainer.add(new DailyTrendChart(lastReportData.dailyStats), BorderLayout.CENTER);
        }
        dailyTrendContainer.revalidate();
        dailyTrendContainer.repaint();

        expCategoryContainer.removeAll();
        if (lastReportData.expensesByCategory == null || lastReportData.expensesByCategory.isEmpty()) {
            expCategoryContainer.add(createEmptyChartPanel("Belum ada data pengeluaran pada periode ini"), BorderLayout.CENTER);
            if (expCategorySubtitle != null) {
                expCategorySubtitle.setText("Belum ada pengeluaran");
            }
        } else {
            int catCount = lastReportData.expensesByCategory.size();
            if (expCategorySubtitle != null) {
                expCategorySubtitle.setText("Total: " + UITheme.formatRupiah(lastReportData.summary.getPengeluaran()) + " · " + catCount + " Kategori");
            }
            activeExpenseChart = new ExpenseCategoryChart(lastReportData.expensesByCategory, lastReportData.summary.getPengeluaran(), expenseChartMode);
            expCategoryContainer.add(activeExpenseChart, BorderLayout.CENTER);
        }
        expCategoryContainer.revalidate();
        expCategoryContainer.repaint();

        // Sub-Tab 1: Top Products Table in Ringkasan
        if (topProductsModel != null) {
            topProductsModel.setRowCount(0);
            BigDecimal totalPeriodOmzet = lastReportData.summary.getOmzet();
            int rank = 1;
            for (ProductReportStat p : lastReportData.productStats) {
                String rankStr;
                if (rank == 1) rankStr = "🥇 1";
                else if (rank == 2) rankStr = "🥈 2";
                else if (rank == 3) rankStr = "🥉 3";
                else rankStr = String.valueOf(rank);

                String tipe = p.getProductType().equalsIgnoreCase("SERVICE") ? "⚡ Jasa" : "📦 Barang Fisik";

                double contrib = (totalPeriodOmzet.compareTo(BigDecimal.ZERO) > 0 && p.getOmzet() != null)
                        ? (p.getOmzet().doubleValue() / totalPeriodOmzet.doubleValue()) * 100.0 : 0;

                topProductsModel.addRow(new Object[]{
                        rankStr,
                        p.getProductName(),
                        tipe,
                        String.format(Locale.US, "%,.0f item", p.getQty()),
                        UITheme.formatRupiah(p.getOmzet()),
                        UITheme.formatRupiah(p.getHpp()),
                        UITheme.formatRupiah(p.getLaba()),
                        String.format(Locale.US, "%.1f%%", p.getMargin()),
                        String.format(Locale.US, "%.1f%%", contrib)
                });
                rank++;
            }
            if (topProductsBadge != null) {
                topProductsBadge.setText(lastReportData.productStats.size() + " Produk Terjual");
            }
        }

        // Sub-Tab 2: Penjualan Table
        salesModel.setRowCount(0);
        for (Sale sale : lastReportData.sales) {
            String d = sale.getSaleDate() != null
                    ? sale.getSaleDate().replace('T', ' ').substring(0, Math.min(19, sale.getSaleDate().length())) : "";
            salesModel.addRow(new Object[]{
                    sale.getInvoiceNumber(),
                    d,
                    sale.getPaymentMethod(),
                    UITheme.formatRupiah(sale.getTotal()),
                    UITheme.formatRupiah(sale.getTotalCogs()),
                    UITheme.formatRupiah(sale.getGrossProfit()),
                    sale.getStatus(),
                    sale.getNotes() != null ? sale.getNotes() : ""
            });
        }

        // Sub-Tab 3: Laba Rugi Table
        incomeStatementModel.setRowCount(0);
        incomeStatementModel.addRow(new Object[]{ "1. Total Pendapatan Penjualan (Omzet)", UITheme.formatRupiah(lastReportData.summary.getOmzet()), "100.0% dari Omzet" });
        incomeStatementModel.addRow(new Object[]{ "2. Beban Pokok Penjualan (HPP FIFO Modal)", "(-) " + UITheme.formatRupiah(lastReportData.summary.getHpp()), "Alokasi akurat batch FIFO" });
        incomeStatementModel.addRow(new Object[]{ ">>> LABA KOTOR (GROSS PROFIT)", UITheme.formatRupiah(lastReportData.summary.getLabaKotor()), String.format(Locale.US, "Margin Kotor: %.1f%%", lastReportData.summary.getMarginKotor()) });
        incomeStatementModel.addRow(new Object[]{ "3. Beban Operasional Toko (Total Pengeluaran)", "(-) " + UITheme.formatRupiah(lastReportData.summary.getPengeluaran()), lastReportData.expenses.size() + " transaksi pengeluaran" });
        for (Map.Entry<String, BigDecimal> entry : lastReportData.expensesByCategory.entrySet()) {
            incomeStatementModel.addRow(new Object[]{ "   • Biaya: " + entry.getKey(), "(-) " + UITheme.formatRupiah(entry.getValue()), "Rincian operasional" });
        }
        incomeStatementModel.addRow(new Object[]{ ">>> LABA BERSIH AKHIR (NET PROFIT)", UITheme.formatRupiah(lastReportData.summary.getLabaBersih()), String.format(Locale.US, "Margin Bersih: %.1f%%", lastReportData.summary.getMarginBersih()) });

        // Sub-Tab 4: Pengeluaran Table
        expensesModel.setRowCount(0);
        for (Expense exp : lastReportData.expenses) {
            expensesModel.addRow(new Object[]{
                    exp.getExpenseDate(),
                    exp.getCategory(),
                    exp.getDescription(),
                    UITheme.formatRupiah(exp.getAmount()),
                    exp.getNotes() != null ? exp.getNotes() : ""
            });
        }

        // Sub-Tab 5: Inventory Table
        inventoryModel.setRowCount(0);
        List<Product> products = productService.getAllProducts(false);
        for (Product prod : products) {
            inventoryModel.addRow(new Object[]{
                    prod.getName(),
                    prod.getCategory(),
                    prod.getType().equalsIgnoreCase("SERVICE") ? "JASA" : "BARANG FISIK",
                    String.format(Locale.US, "%,.0f", prod.getStock()),
                    prod.getUnit(),
                    UITheme.formatRupiah(prod.getSellingPrice()),
                    UITheme.formatRupiah(prod.getInventoryValue())
            });
        }

        // Sub-Tab 6: HPP FIFO Batches Table
        fifoBatchesModel.setRowCount(0);
        List<StockBatch> batches = stockService.getAllActiveBatches();
        for (StockBatch b : batches) {
            fifoBatchesModel.addRow(new Object[]{
                    b.getProductName(),
                    "#" + b.getId(),
                    b.getEntryDate(),
                    String.format(Locale.US, "%,.0f", b.getQuantity()),
                    String.format(Locale.US, "%,.0f", b.getRemaining()),
                    UITheme.formatRupiah(b.getUnitCost()),
                    UITheme.formatRupiah(b.getRemainingValue()),
                    b.getNote() != null ? b.getNote() : ""
            });
        }

        // Sub-Tab 7: Produk Table
        productStatModel.setRowCount(0);
        for (ProductReportStat p : lastReportData.productStats) {
            productStatModel.addRow(new Object[]{
                    p.getProductName(),
                    p.getProductType().equalsIgnoreCase("SERVICE") ? "JASA" : "BARANG",
                    String.format(Locale.US, "%,.0f", p.getQty()),
                    UITheme.formatRupiah(p.getOmzet()),
                    UITheme.formatRupiah(p.getHpp()),
                    UITheme.formatRupiah(p.getLaba()),
                    String.format(Locale.US, "%.1f%%", p.getMargin())
            });
        }
    }

    public static JPanel createLegendItem(String text, Color color) {
        JPanel item = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        item.setBackground(Color.WHITE);

        JPanel dot = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.fillRoundRect(0, 1, 10, 10, 3, 3);
                g2.dispose();
            }
        };
        dot.setPreferredSize(new Dimension(10, 12));
        dot.setOpaque(false);

        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lbl.setForeground(new Color(100, 116, 139));

        item.add(dot);
        item.add(lbl);
        return item;
    }

    private JPanel createEmptyChartPanel(String message) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(Color.WHITE);
        JLabel lbl = new JLabel(message);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lbl.setForeground(new Color(148, 163, 184));
        p.add(lbl);
        return p;
    }

    // =========================================================================
    // EXPORT HANDLERS (PDF & EXCEL)
    // =========================================================================
    private void handleExportPdf() {
        if (lastReportData == null) return;
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Simpan Laporan Keuangan (Dokumen PDF)");
        String dateSuffix = lastReportData.period + (lastReportData.start != null ? "_" + lastReportData.start : "");
        fileChooser.setSelectedFile(new File("Laporan_Keuangan_TegarCopyFlow_" + dateSuffix + ".pdf"));

        int result = fileChooser.showSaveDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();
            if (!file.getName().toLowerCase().endsWith(".pdf")) {
                file = new File(file.getParentFile(), file.getName() + ".pdf");
            }
            try {
                reportService.exportReportToPdf(file, lastReportData, mainFrame.getSettingsService().getSettings());

                int open = JOptionPane.showConfirmDialog(this,
                        "Laporan Keuangan berhasil diekspor ke dokumen PDF!\n\nLokasi File:\n" + file.getAbsolutePath() + "\n\nApakah Anda ingin langsung membuka file PDF ini sekarang?",
                        "Ekspor Dokumen PDF Berhasil",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.INFORMATION_MESSAGE);

                if (open == JOptionPane.YES_OPTION) {
                    if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                        Desktop.getDesktop().open(file);
                    }
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Gagal membuat dokumen PDF: " + ex.getMessage(), "Error Ekspor PDF", JOptionPane.ERROR_MESSAGE);
                ex.printStackTrace();
            }
        }
    }

    private void handleExportExcel() {
        if (lastReportData == null) return;
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Simpan Laporan Keuangan (Excel Spreadsheet .xls)");
        String dateSuffix = lastReportData.period + (lastReportData.start != null ? "_" + lastReportData.start : "");
        fileChooser.setSelectedFile(new File("Laporan_Keuangan_TegarCopyFlow_" + dateSuffix + ".xls"));

        int result = fileChooser.showSaveDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();
            if (!file.getName().toLowerCase().endsWith(".xls") && !file.getName().toLowerCase().endsWith(".xlsx")) {
                file = new File(file.getParentFile(), file.getName() + ".xls");
            }
            try {
                reportService.exportReportToExcel(file, lastReportData, mainFrame.getSettingsService().getSettings());

                int open = JOptionPane.showConfirmDialog(this,
                        "Laporan Keuangan Excel berhasil dibuat dengan format rapi!\n\nLokasi File:\n" + file.getAbsolutePath() + "\n\nApakah Anda ingin langsung membuka file Excel ini sekarang?",
                        "Ekspor Excel Berhasil",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.INFORMATION_MESSAGE);

                if (open == JOptionPane.YES_OPTION) {
                    if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                        Desktop.getDesktop().open(file);
                    }
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Gagal membuat dokumen Excel: " + ex.getMessage(), "Error Ekspor Excel", JOptionPane.ERROR_MESSAGE);
                ex.printStackTrace();
            }
        }
    }

    // =========================================================================
    // SALES ACTIONS (View Receipt & Cancel Sale)
    // =========================================================================
    private void showSelectedSaleReceipt() {
        int row = salesTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih transaksi penjualan di tabel terlebih dahulu!", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String invoice = (String) salesModel.getValueAt(row, 0);
        for (Sale s : lastReportData.sales) {
            if (s.getInvoiceNumber().equals(invoice)) {
                Sale full = saleService.getSaleDetail(s.getId());
                ReceiptDialog dlg = new ReceiptDialog(mainFrame, full, mainFrame.getSettingsService().getSettings(), full.getTotal(), BigDecimal.ZERO);
                dlg.setVisible(true);
                return;
            }
        }
    }

    private void cancelSelectedSale() {
        int row = salesTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih transaksi penjualan yang ingin dibatalkan terlebih dahulu!", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String invoice = (String) salesModel.getValueAt(row, 0);
        String status = (String) salesModel.getValueAt(row, 6);
        if ("CANCELLED".equalsIgnoreCase(status)) {
            JOptionPane.showMessageDialog(this, "Transaksi ini sudah dibatalkan sebelumnya!", "Perhatian", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "Apakah Anda yakin ingin MEMBATALKAN transaksi " + invoice + "?\nStok barang fisik akan otomatis dikembalikan ke batch asalnya.",
                "Konfirmasi Pembatalan",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (confirm == JOptionPane.YES_OPTION) {
            try {
                for (Sale s : lastReportData.sales) {
                    if (s.getInvoiceNumber().equals(invoice)) {
                        saleService.cancelSale(s.getId());
                        JOptionPane.showMessageDialog(this, "Transaksi berhasil dibatalkan dan stok telah direstore!", "Sukses", JOptionPane.INFORMATION_MESSAGE);
                        refreshData();
                        return;
                    }
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Gagal membatalkan transaksi: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // =========================================================================
    // CUSTOM UI COMPONENTS (PillButton, IconBadge, OutlinedButtons, TrendChart)
    // =========================================================================
    private JButton createOutlinedButton(String text, Color fgColor, Color borderColor) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setForeground(fgColor);
        btn.setBackground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderColor, 1, true),
                new EmptyBorder(8, 14, 8, 14)
        ));
        return btn;
    }

    private JButton createExcelOutlinedButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setForeground(new Color(5, 150, 105)); // Green 600
        btn.setBackground(new Color(236, 253, 245)); // Green 50
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(16, 185, 129), 1, true),
                new EmptyBorder(8, 14, 8, 14)
        ));
        return btn;
    }

    public static class PillButton extends JButton {
        private boolean active;
        private Color activeBg = new Color(79, 70, 229);

        public PillButton(String text) {
            super(text);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setFont(new Font("Segoe UI", Font.BOLD, 12));
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(7, 16, 7, 16));
        }

        public void setActive(boolean active) {
            this.active = active;
            repaint();
        }

        public void setActiveBg(Color bg) {
            this.activeBg = bg;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (active) {
                g2.setColor(activeBg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                setForeground(Color.WHITE);
            } else {
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.setColor(new Color(226, 232, 240));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                setForeground(new Color(15, 23, 42));
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static class IconBadge extends JPanel {
        private final String iconText;
        private final Color bgColor;
        private final Color fgColor;

        public IconBadge(String iconText, Color bgColor, Color fgColor) {
            this.iconText = iconText;
            this.bgColor = bgColor;
            this.fgColor = fgColor;
            setOpaque(false);
            setPreferredSize(new Dimension(34, 34));
            setMinimumSize(new Dimension(34, 34));
            setMaximumSize(new Dimension(34, 34));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bgColor);
            g2.fillOval(2, 2, getWidth() - 4, getHeight() - 4);
            g2.setColor(fgColor);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 13));
            FontMetrics fm = g2.getFontMetrics();
            int x = (getWidth() - fm.stringWidth(iconText)) / 2;
            int y = ((getHeight() - fm.getHeight()) / 2) + fm.getAscent();
            g2.drawString(iconText, x, y);
            g2.dispose();
        }
    }

    // =========================================================================
    // CHART COLOR PALETTES & SUPPORTING MODELS
    // =========================================================================
    public static final Color[] CATEGORY_COLORS = {
            new Color(239, 68, 68),   // Red (Listrik / Biaya utama)
            new Color(245, 158, 11),  // Amber (Operasional)
            new Color(139, 92, 246),  // Purple (Gaji / Pegawai)
            new Color(59, 130, 246),  // Blue (Sewa / Maintenance)
            new Color(16, 185, 129),  // Emerald (Bahan / Inventory)
            new Color(236, 72, 153),  // Pink
            new Color(14, 165, 233),  // Sky
            new Color(100, 116, 139)  // Slate (Lainnya)
    };

    public static final Color[] CATEGORY_COLORS_LIGHT = {
            new Color(254, 226, 226), // Light Red
            new Color(254, 243, 199), // Light Amber
            new Color(243, 232, 255), // Light Purple
            new Color(224, 242, 254), // Light Blue
            new Color(220, 252, 231), // Light Emerald
            new Color(252, 231, 243), // Light Pink
            new Color(224, 242, 254), // Light Sky
            new Color(241, 245, 249)  // Light Slate
    };

    public static class SmallToggleButton extends JButton {
        private boolean selected;

        public SmallToggleButton(String text, boolean selected) {
            super(text);
            this.selected = selected;
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setFont(new Font("Segoe UI", Font.BOLD, 11));
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(4, 10, 4, 10));
        }

        public void setSelected(boolean selected) {
            this.selected = selected;
            repaint();
        }

        public boolean isSelected() {
            return selected;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (selected) {
                g2.setColor(new Color(15, 23, 42)); // Slate 900
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                setForeground(Color.WHITE);
            } else {
                g2.setColor(new Color(241, 245, 249)); // Slate 100
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.setColor(new Color(226, 232, 240));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                setForeground(new Color(100, 116, 139));
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static class TooltipRow {
        public final String label;
        public final String value;
        public final Color dotColor;

        public TooltipRow(String label, String value, Color dotColor) {
            this.label = label;
            this.value = value;
            this.dotColor = dotColor;
        }
    }

    public static class NiceScale {
        public final double niceMax;
        public final double tickStep;
        public final int tickCount;

        public NiceScale(double niceMax, double tickStep, int tickCount) {
            this.niceMax = niceMax;
            this.tickStep = tickStep;
            this.tickCount = tickCount;
        }
    }

    // =========================================================================
    // CHART HELPER UTILITIES
    // =========================================================================
    public static NiceScale calculateNiceScale(double maxVal, int targetTicks) {
        if (maxVal <= 0) maxVal = 100000;
        double roughStep = maxVal / Math.max(1, targetTicks - 1);
        double magnitude = Math.pow(10, Math.floor(Math.log10(roughStep)));
        double residual = roughStep / magnitude;
        double niceStep;
        if (residual < 1.5) niceStep = 1 * magnitude;
        else if (residual < 3.0) niceStep = 2 * magnitude;
        else if (residual < 7.0) niceStep = 5 * magnitude;
        else niceStep = 10 * magnitude;

        double niceMax = Math.ceil(maxVal / niceStep) * niceStep;
        if (niceMax < maxVal * 1.05) {
            niceMax += niceStep;
        }
        int tickCount = (int) Math.round(niceMax / niceStep);
        return new NiceScale(niceMax, niceStep, tickCount);
    }

    public static String formatAxisCurrency(double val) {
        if (val >= 1_000_000_000) {
            double b = val / 1_000_000_000.0;
            return (b == (long) b) ? String.format(Locale.US, "Rp %d M", (long) b) : String.format(Locale.US, "Rp %.1f M", b);
        } else if (val >= 1_000_000) {
            double m = val / 1_000_000.0;
            return (m == (long) m) ? String.format(Locale.US, "Rp %d jt", (long) m) : String.format(Locale.US, "Rp %.1f jt", m);
        } else if (val >= 1_000) {
            double k = val / 1_000.0;
            return (k == (long) k) ? String.format(Locale.US, "Rp %d rb", (long) k) : String.format(Locale.US, "Rp %.0f rb", k);
        } else if (val > 0) {
            return String.format(Locale.US, "Rp %.0f", val);
        } else {
            return "Rp 0";
        }
    }

    public static String formatCompactShort(double val) {
        if (val >= 1_000_000) {
            double m = val / 1_000_000.0;
            return String.format(new Locale("id", "ID"), "%.1f jt", m).replace(",0", "");
        } else if (val >= 1_000) {
            return String.format(new Locale("id", "ID"), "%.0f rb", val / 1_000.0);
        } else if (val > 0) {
            return String.format(new Locale("id", "ID"), "%.0f", val);
        } else {
            return "0";
        }
    }

    public static String formatIndonesianDateShort(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) return "";
        try {
            String clean = dateStr.trim();
            if (clean.length() >= 10) {
                clean = clean.substring(0, 10);
                String[] p = clean.split("-");
                if (p.length == 3) {
                    int day = Integer.parseInt(p[2]);
                    int month = Integer.parseInt(p[1]);
                    String[] months = { "", "Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des" };
                    if (month >= 1 && month <= 12) {
                        return day + " " + months[month];
                    }
                }
            } else if (clean.contains("-")) {
                String[] p = clean.split("-");
                if (p.length == 2) {
                    int month = Integer.parseInt(p[0]);
                    int day = Integer.parseInt(p[1]);
                    String[] months = { "", "Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des" };
                    if (month >= 1 && month <= 12) {
                        return day + " " + months[month];
                    }
                }
            }
        } catch (Exception ignored) {}
        return dateStr;
    }

    public static String formatIndonesianDateFull(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) return "";
        try {
            if (dateStr.length() >= 10) {
                LocalDate d = LocalDate.parse(dateStr.substring(0, 10));
                DateTimeFormatter fmt = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", new Locale("id", "ID"));
                return d.format(fmt);
            }
        } catch (Exception ignored) {}
        return dateStr;
    }

    public static String getCategoryIcon(String cat) {
        if (cat == null) return "🏷️";
        String c = cat.toLowerCase();
        if (c.contains("listrik") || c.contains("pln") || c.contains("daya")) return "⚡";
        if (c.contains("operasional") || c.contains("toko") || c.contains("kantor")) return "🏢";
        if (c.contains("gaji") || c.contains("upah") || c.contains("pegawai") || c.contains("karyawan")) return "👥";
        if (c.contains("sewa") || c.contains("gedung") || c.contains("ruko")) return "🏠";
        if (c.contains("tinta") || c.contains("kertas") || c.contains("bahan") || c.contains("atk")) return "📦";
        if (c.contains("perawatan") || c.contains("servis") || c.contains("mesin") || c.contains("repair")) return "🔧";
        if (c.contains("konsumsi") || c.contains("makan") || c.contains("snack")) return "☕";
        if (c.contains("transport") || c.contains("bensin") || c.contains("kurir")) return "🛵";
        if (c.contains("internet") || c.contains("wifi") || c.contains("pulsa")) return "🌐";
        return "🏷️";
    }

    private static Color brighten(Color color, float fraction) {
        int r = Math.min(255, (int) (color.getRed() + (255 - color.getRed()) * fraction));
        int g = Math.min(255, (int) (color.getGreen() + (255 - color.getGreen()) * fraction));
        int b = Math.min(255, (int) (color.getBlue() + (255 - color.getBlue()) * fraction));
        return new Color(r, g, b, color.getAlpha());
    }

    private static void drawTopRoundedBar(Graphics2D g2, int x, int y, int width, int height, int radius) {
        if (height <= 0 || width <= 0) return;
        int r = Math.min(radius, Math.min(width / 2, height));
        g2.fillRoundRect(x, y, width, Math.min(height, r * 2), r * 2, r * 2);
        if (height > r) {
            g2.fillRect(x, y + r, width, height - r);
        }
    }

    private static void drawModernTooltip(Graphics2D g2, int mouseX, int mouseY, String title, List<TooltipRow> rows, int panelW, int panelH) {
        Font titleFont = new Font("Segoe UI", Font.BOLD, 11);
        Font rowFont = new Font("Segoe UI", Font.PLAIN, 11);
        Font boldRowFont = new Font("Segoe UI", Font.BOLD, 11);

        FontMetrics fmTitle = g2.getFontMetrics(titleFont);
        FontMetrics fmRow = g2.getFontMetrics(rowFont);

        int maxTextW = fmTitle.stringWidth(title);
        for (TooltipRow r : rows) {
            int w = fmRow.stringWidth(r.label + ": " + r.value);
            if (w > maxTextW) maxTextW = w;
        }

        int tipW = maxTextW + 32;
        int lineH = 17;
        int tipH = 22 + (rows.size() * lineH) + 8;

        int tipX = mouseX + 12;
        int tipY = mouseY - tipH / 2;

        if (tipX + tipW > panelW - 10) {
            tipX = mouseX - tipW - 12;
        }
        if (tipX < 10) tipX = 10;
        if (tipY < 10) tipY = 10;
        if (tipY + tipH > panelH - 10) tipY = panelH - tipH - 10;

        // Shadow
        g2.setColor(new Color(0, 0, 0, 35));
        g2.fillRoundRect(tipX + 2, tipY + 2, tipW, tipH, 8, 8);

        // Dark background
        g2.setColor(new Color(15, 23, 42, 235));
        g2.fillRoundRect(tipX, tipY, tipW, tipH, 8, 8);
        g2.setColor(new Color(51, 65, 85));
        g2.drawRoundRect(tipX, tipY, tipW, tipH, 8, 8);

        // Header Title
        int curY = tipY + 16;
        g2.setFont(titleFont);
        g2.setColor(Color.WHITE);
        g2.drawString(title, tipX + 12, curY);

        curY += 5;
        g2.setColor(new Color(51, 65, 85));
        g2.drawLine(tipX + 10, curY, tipX + tipW - 10, curY);
        curY += 13;

        // Rows
        for (TooltipRow r : rows) {
            int startX = tipX + 12;
            if (r.dotColor != null) {
                g2.setColor(r.dotColor);
                g2.fillOval(startX, curY - 7, 7, 7);
                startX += 12;
            }
            g2.setFont(rowFont);
            g2.setColor(new Color(203, 213, 225));
            g2.drawString(r.label + ": ", startX, curY);

            int lblW = fmRow.stringWidth(r.label + ": ");
            g2.setFont(boldRowFont);
            g2.setColor(Color.WHITE);
            g2.drawString(r.value, startX + lblW, curY);

            curY += lineH;
        }
    }

    // =========================================================================
    // 1. TREN HARIAN (DAILY FINANCIAL TREND BAR CHART)
    // =========================================================================
    public static class DailyTrendChart extends JPanel {
        private final List<DailyReportStat> stats;
        private int hoverIndex = -1;
        private int mouseX = -1;
        private int mouseY = -1;

        public DailyTrendChart() {
            this(new ArrayList<>());
        }

        public DailyTrendChart(List<DailyReportStat> stats) {
            this.stats = stats != null ? new ArrayList<>(stats) : new ArrayList<>();
            this.stats.sort(Comparator.comparing(DailyReportStat::getDate));
            setBackground(Color.WHITE);

            addMouseMotionListener(new MouseMotionAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    int old = hoverIndex;
                    hoverIndex = getSlotIndexAt(e.getX(), e.getY());
                    mouseX = e.getX();
                    mouseY = e.getY();
                    if (old != hoverIndex) {
                        repaint();
                    }
                }
            });
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseExited(MouseEvent e) {
                    if (hoverIndex != -1) {
                        hoverIndex = -1;
                        repaint();
                    }
                }
            });
        }

        public void setData(List<DailyReportStat> newStats) {
            this.stats.clear();
            if (newStats != null) {
                this.stats.addAll(newStats);
                this.stats.sort(Comparator.comparing(DailyReportStat::getDate));
            }
            this.hoverIndex = -1;
            repaint();
        }

        private int getSlotIndexAt(int x, int y) {
            if (stats.isEmpty()) return -1;
            int padLeft = 68;
            int padRight = 20;
            int padTop = 26;
            int padBottom = 34;
            int chartW = getWidth() - padLeft - padRight;
            int chartH = getHeight() - padTop - padBottom;
            if (chartW <= 0 || chartH <= 0) return -1;
            if (x < padLeft || x > padLeft + chartW || y < padTop - 15 || y > padTop + chartH + 25) {
                return -1;
            }
            int n = stats.size();
            int slotW = chartW / Math.max(1, n);
            int idx = (x - padLeft) / slotW;
            if (idx >= 0 && idx < n) return idx;
            return -1;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);

            int w = getWidth();
            int h = getHeight();

            if (stats.isEmpty()) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(148, 163, 184));
                g2.setFont(new Font("Segoe UI", Font.ITALIC, 12));
                String emptyMsg = "Belum ada data transaksi penjualan pada periode ini";
                int ew = g2.getFontMetrics().stringWidth(emptyMsg);
                g2.drawString(emptyMsg, (w - ew) / 2, h / 2);
                g2.dispose();
                return;
            }

            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int padLeft = 68;
            int padRight = 20;
            int padTop = 26;
            int padBottom = 34;
            int chartW = w - padLeft - padRight;
            int chartH = h - padTop - padBottom;

            if (chartW <= 0 || chartH <= 0) {
                g2.dispose();
                return;
            }

            // Find maximum value
            double maxVal = 10000;
            for (DailyReportStat s : stats) {
                if (s.getOmzet() != null && s.getOmzet().doubleValue() > maxVal) {
                    maxVal = s.getOmzet().doubleValue();
                }
                if (s.getLabaKotor() != null && s.getLabaKotor().doubleValue() > maxVal) {
                    maxVal = s.getLabaKotor().doubleValue();
                }
            }

            NiceScale scale = calculateNiceScale(maxVal, 4);

            // Draw horizontal dashed grid lines and Y-axis labels
            Stroke dashed = new BasicStroke(1.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10.0f, new float[]{3.0f, 3.0f}, 0.0f);
            Stroke solid = new BasicStroke(1.0f);

            Font axisFont = new Font("Segoe UI", Font.PLAIN, 10);
            g2.setFont(axisFont);
            FontMetrics fmAxis = g2.getFontMetrics(axisFont);

            for (double val = 0; val <= scale.niceMax + (scale.tickStep * 0.01); val += scale.tickStep) {
                int y = padTop + chartH - (int) Math.round((val / scale.niceMax) * chartH);

                if (val == 0) {
                    g2.setStroke(solid);
                    g2.setColor(new Color(226, 232, 240));
                } else {
                    g2.setStroke(dashed);
                    g2.setColor(new Color(241, 245, 249));
                }
                g2.drawLine(padLeft, y, padLeft + chartW, y);

                String label = formatAxisCurrency(val);
                g2.setColor(new Color(148, 163, 184));
                int labelW = fmAxis.stringWidth(label);
                g2.drawString(label, padLeft - labelW - 8, y + 4);
            }
            g2.setStroke(solid);

            // Draw bars
            int n = stats.size();
            int slotW = chartW / Math.max(1, n);

            // Determine bar width
            int barW;
            int gap;
            if (slotW < 36) {
                barW = Math.max(5, (slotW - 6) / 2);
                gap = 2;
            } else if (slotW < 70) {
                barW = Math.min(18, (slotW - 12) / 2);
                gap = 3;
            } else {
                barW = Math.min(22, (slotW - 20) / 2);
                gap = 4;
            }
            int groupW = (barW * 2) + gap;

            for (int i = 0; i < n; i++) {
                DailyReportStat s = stats.get(i);
                int slotX = padLeft + i * slotW;
                int groupX = slotX + (slotW - groupW) / 2;

                // Highlight slot if hovered
                if (hoverIndex == i) {
                    g2.setColor(new Color(248, 250, 252));
                    g2.fillRoundRect(slotX + 1, padTop - 6, slotW - 2, chartH + 8, 6, 6);
                }

                // 1. Omzet Bar (Indigo)
                double omzet = s.getOmzet() != null ? s.getOmzet().doubleValue() : 0;
                int h1 = (int) Math.round((omzet / scale.niceMax) * chartH);
                if (omzet > 0 && h1 < 4) h1 = 4;
                int y1 = padTop + chartH - h1;
                int x1 = groupX;

                if (h1 > 0) {
                    GradientPaint gp1 = new GradientPaint(x1, y1, new Color(99, 102, 241), x1, padTop + chartH, new Color(79, 70, 229));
                    g2.setPaint(gp1);
                    drawTopRoundedBar(g2, x1, y1, barW, h1, 4);

                    if (hoverIndex == i) {
                        g2.setColor(new Color(67, 56, 202));
                        g2.drawRoundRect(x1, y1, barW, h1, 4, 4);
                    }
                }

                // 2. Laba Kotor Bar (Emerald)
                double laba = s.getLabaKotor() != null ? s.getLabaKotor().doubleValue() : 0;
                int h2 = (int) Math.round((Math.max(0, laba) / scale.niceMax) * chartH);
                if (laba > 0 && h2 < 4) h2 = 4;
                int y2 = padTop + chartH - h2;
                int x2 = groupX + barW + gap;

                if (h2 > 0) {
                    GradientPaint gp2 = new GradientPaint(x2, y2, new Color(52, 211, 153), x2, padTop + chartH, new Color(16, 185, 129));
                    g2.setPaint(gp2);
                    drawTopRoundedBar(g2, x2, y2, barW, h2, 4);

                    if (hoverIndex == i) {
                        g2.setColor(new Color(5, 150, 105));
                        g2.drawRoundRect(x2, y2, barW, h2, 4, 4);
                    }
                }

                // Compact value on top if slot is comfortable
                if (barW >= 14 && omzet > 0) {
                    String oShort = formatCompactShort(omzet);
                    g2.setFont(new Font("Segoe UI", Font.BOLD, 9));
                    g2.setColor(new Color(79, 70, 229));
                    int oW = g2.getFontMetrics().stringWidth(oShort);
                    g2.drawString(oShort, x1 + (barW - oW) / 2, Math.max(padTop - 2, y1 - 4));
                }

                // Date label below slot
                String dateLabel = formatIndonesianDateShort(s.getDate());
                g2.setFont(new Font("Segoe UI", Font.BOLD, 10));
                g2.setColor(hoverIndex == i ? new Color(15, 23, 42) : new Color(100, 116, 139));
                int dW = g2.getFontMetrics().stringWidth(dateLabel);
                g2.drawString(dateLabel, slotX + (slotW - dW) / 2, padTop + chartH + 18);
            }

            // Draw Hover Tooltip
            if (hoverIndex >= 0 && hoverIndex < stats.size()) {
                DailyReportStat st = stats.get(hoverIndex);
                String fullDate = formatIndonesianDateFull(st.getDate());
                List<TooltipRow> rows = new ArrayList<>();
                rows.add(new TooltipRow("Omzet", UITheme.formatRupiah(st.getOmzet()), new Color(79, 70, 229)));
                rows.add(new TooltipRow("Laba Kotor", UITheme.formatRupiah(st.getLabaKotor()), new Color(16, 185, 129)));
                rows.add(new TooltipRow("Transaksi", st.getTransaksi() + " struk / transaksi", new Color(100, 116, 139)));
                if (st.getPengeluaran() != null && st.getPengeluaran().compareTo(BigDecimal.ZERO) > 0) {
                    rows.add(new TooltipRow("Pengeluaran", UITheme.formatRupiah(st.getPengeluaran()), new Color(239, 68, 68)));
                }
                drawModernTooltip(g2, mouseX, mouseY, fullDate, rows, w, h);
            }

            g2.dispose();
        }
    }

    // =========================================================================
    // 2. PENGELUARAN PER KATEGORI (CATEGORY EXPENSE BAR CHART & BREAKDOWN)
    // =========================================================================
    public static class ExpenseCategoryChart extends JPanel {
        private final Map<String, BigDecimal> categoryData;
        private final BigDecimal totalAmount;
        private String mode; // "batang" or "rincian"
        private final List<Map.Entry<String, BigDecimal>> sortedCategories;
        private int hoverIndex = -1;
        private int mouseX = -1;
        private int mouseY = -1;

        public ExpenseCategoryChart(Map<String, BigDecimal> categoryData, BigDecimal totalAmount, String mode) {
            this.categoryData = categoryData != null ? categoryData : Collections.emptyMap();
            this.totalAmount = totalAmount != null ? totalAmount : BigDecimal.ZERO;
            this.mode = mode != null ? mode : "batang";
            this.sortedCategories = new ArrayList<>(this.categoryData.entrySet());
            this.sortedCategories.sort((a, b) -> b.getValue().compareTo(a.getValue())); // descending
            setBackground(Color.WHITE);

            addMouseMotionListener(new MouseMotionAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    int old = hoverIndex;
                    hoverIndex = getCategoryIndexAt(e.getX(), e.getY());
                    mouseX = e.getX();
                    mouseY = e.getY();
                    if (old != hoverIndex) {
                        repaint();
                    }
                }
            });
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseExited(MouseEvent e) {
                    if (hoverIndex != -1) {
                        hoverIndex = -1;
                        repaint();
                    }
                }
            });
        }

        public void setMode(String mode) {
            this.mode = mode;
            this.hoverIndex = -1;
            repaint();
        }

        private int getCategoryIndexAt(int x, int y) {
            if (sortedCategories.isEmpty()) return -1;
            if ("rincian".equals(mode)) {
                int rowH = 46;
                int startY = 12;
                if (y < startY) return -1;
                int idx = (y - startY) / rowH;
                if (idx >= 0 && idx < sortedCategories.size()) return idx;
                return -1;
            } else {
                int padLeft = 68;
                int padRight = 20;
                int padTop = 36;
                int padBottom = 48;
                int chartW = getWidth() - padLeft - padRight;
                int chartH = getHeight() - padTop - padBottom;
                if (chartW <= 0 || chartH <= 0) return -1;
                if (x < padLeft || x > padLeft + chartW || y < padTop - 25 || y > padTop + chartH + 30) {
                    return -1;
                }
                int n = sortedCategories.size();
                int slotW = chartW / Math.max(1, n);
                int idx = (x - padLeft) / slotW;
                if (idx >= 0 && idx < n) return idx;
                return -1;
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (sortedCategories.isEmpty()) return;

            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            if ("rincian".equals(mode)) {
                paintRincianView(g2, w, h);
            } else {
                paintBatangView(g2, w, h);
            }

            g2.dispose();
        }

        private void paintBatangView(Graphics2D g2, int w, int h) {
            int padLeft = 68;
            int padRight = 20;
            int padTop = 36;
            int padBottom = 48;
            int chartW = w - padLeft - padRight;
            int chartH = h - padTop - padBottom;

            if (chartW <= 0 || chartH <= 0) return;

            // Maximum category value
            double maxVal = 10000;
            for (Map.Entry<String, BigDecimal> e : sortedCategories) {
                if (e.getValue().doubleValue() > maxVal) maxVal = e.getValue().doubleValue();
            }

            NiceScale scale = calculateNiceScale(maxVal, 4);

            // Draw horizontal dashed grid lines and Y-axis scale
            Stroke dashed = new BasicStroke(1.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10.0f, new float[]{3.0f, 3.0f}, 0.0f);
            Stroke solid = new BasicStroke(1.0f);

            Font axisFont = new Font("Segoe UI", Font.PLAIN, 10);
            g2.setFont(axisFont);
            FontMetrics fmAxis = g2.getFontMetrics(axisFont);

            for (double val = 0; val <= scale.niceMax + (scale.tickStep * 0.01); val += scale.tickStep) {
                int y = padTop + chartH - (int) Math.round((val / scale.niceMax) * chartH);

                if (val == 0) {
                    g2.setStroke(solid);
                    g2.setColor(new Color(226, 232, 240));
                } else {
                    g2.setStroke(dashed);
                    g2.setColor(new Color(241, 245, 249));
                }
                g2.drawLine(padLeft, y, padLeft + chartW, y);

                String label = formatAxisCurrency(val);
                g2.setColor(new Color(148, 163, 184));
                int labelW = fmAxis.stringWidth(label);
                g2.drawString(label, padLeft - labelW - 8, y + 4);
            }
            g2.setStroke(solid);

            // Draw category bars
            int n = sortedCategories.size();
            int slotW = chartW / Math.max(1, n);

            int barW = Math.max(20, Math.min(48, slotW - 28));

            for (int i = 0; i < n; i++) {
                Map.Entry<String, BigDecimal> entry = sortedCategories.get(i);
                int slotX = padLeft + i * slotW;
                int barX = slotX + (slotW - barW) / 2;

                double amt = entry.getValue().doubleValue();
                int barH = (int) Math.round((amt / scale.niceMax) * chartH);
                if (amt > 0 && barH < 6) barH = 6;
                int barY = padTop + chartH - barH;

                Color c = CATEGORY_COLORS[i % CATEGORY_COLORS.length];
                Color cLight = CATEGORY_COLORS_LIGHT[i % CATEGORY_COLORS_LIGHT.length];

                // Hover slot background
                if (hoverIndex == i) {
                    g2.setColor(new Color(248, 250, 252));
                    g2.fillRoundRect(slotX + 2, padTop - 28, slotW - 4, chartH + 28 + 44, 8, 8);
                }

                // Fill bar with gradient
                GradientPaint gp = new GradientPaint(barX, barY, brighten(c, 0.22f), barX, padTop + chartH, c);
                g2.setPaint(gp);
                drawTopRoundedBar(g2, barX, barY, barW, barH, 6);

                if (hoverIndex == i) {
                    g2.setColor(c.darker());
                    g2.drawRoundRect(barX, barY, barW, barH, 6, 6);
                }

                // Percentage & Value on top of bar
                double pct = totalAmount.doubleValue() > 0 ? (amt / totalAmount.doubleValue()) * 100.0 : 0;
                String pctStr = String.format(Locale.US, "%.1f%%", pct);

                // Percentage pill
                Font pillFont = new Font("Segoe UI", Font.BOLD, 10);
                g2.setFont(pillFont);
                FontMetrics fmPill = g2.getFontMetrics(pillFont);
                int pillW = fmPill.stringWidth(pctStr) + 10;
                int pillH = 16;
                int pillX = barX + (barW - pillW) / 2;
                int pillY = barY - 18;

                g2.setColor(cLight);
                g2.fillRoundRect(pillX, pillY, pillW, pillH, 8, 8);
                g2.setColor(c);
                g2.drawString(pctStr, pillX + 5, pillY + 12);

                // Amount label above pill
                String amtStr = UITheme.formatRupiah(entry.getValue());
                if (slotW < 90) {
                    amtStr = formatCompactShort(amt);
                }
                Font amtFont = new Font("Segoe UI", Font.BOLD, 11);
                g2.setFont(amtFont);
                FontMetrics fmAmt = g2.getFontMetrics(amtFont);
                int amtW = fmAmt.stringWidth(amtStr);
                g2.setColor(new Color(15, 23, 42));
                g2.drawString(amtStr, barX + (barW - amtW) / 2, pillY - 4);

                // Category Icon & Name below bar
                String icon = getCategoryIcon(entry.getKey());
                g2.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 13));
                FontMetrics fmIcon = g2.getFontMetrics();
                int iconW = fmIcon.stringWidth(icon);
                g2.drawString(icon, barX + (barW - iconW) / 2, padTop + chartH + 18);

                String catName = entry.getKey();
                Font nameFont = new Font("Segoe UI", Font.BOLD, 11);
                g2.setFont(nameFont);
                FontMetrics fmName = g2.getFontMetrics(nameFont);
                int nameW = fmName.stringWidth(catName);
                if (nameW > slotW - 4 && catName.length() > 7) {
                    catName = catName.substring(0, 6) + "…";
                    nameW = fmName.stringWidth(catName);
                }
                g2.setColor(hoverIndex == i ? new Color(15, 23, 42) : new Color(71, 85, 105));
                g2.drawString(catName, barX + (barW - nameW) / 2, padTop + chartH + 34);
            }

            // Draw Tooltip
            if (hoverIndex >= 0 && hoverIndex < sortedCategories.size()) {
                Map.Entry<String, BigDecimal> e = sortedCategories.get(hoverIndex);
                double pct = totalAmount.doubleValue() > 0 ? (e.getValue().doubleValue() / totalAmount.doubleValue()) * 100.0 : 0;
                Color c = CATEGORY_COLORS[hoverIndex % CATEGORY_COLORS.length];
                String icon = getCategoryIcon(e.getKey());

                List<TooltipRow> rows = new ArrayList<>();
                rows.add(new TooltipRow("Nominal", UITheme.formatRupiah(e.getValue()), c));
                rows.add(new TooltipRow("Porsi Biaya", String.format(Locale.US, "%.1f%% dari total", pct), null));
                rows.add(new TooltipRow("Total Pengeluaran", UITheme.formatRupiah(totalAmount), null));
                drawModernTooltip(g2, mouseX, mouseY, icon + " " + e.getKey(), rows, w, h);
            }
        }

        private void paintRincianView(Graphics2D g2, int w, int h) {
            int rowH = 46;
            int startY = 12;

            for (int i = 0; i < sortedCategories.size(); i++) {
                Map.Entry<String, BigDecimal> entry = sortedCategories.get(i);
                int rowY = startY + i * rowH;
                if (rowY + rowH > h + 10) break;

                Color c = CATEGORY_COLORS[i % CATEGORY_COLORS.length];
                Color cLight = CATEGORY_COLORS_LIGHT[i % CATEGORY_COLORS_LIGHT.length];
                double amt = entry.getValue().doubleValue();
                double pct = totalAmount.doubleValue() > 0 ? (amt / totalAmount.doubleValue()) * 100.0 : 0;

                // Highlight hovered row
                if (hoverIndex == i) {
                    g2.setColor(new Color(248, 250, 252));
                    g2.fillRoundRect(10, rowY - 2, w - 20, rowH - 4, 6, 6);
                }

                // Icon & Name
                String icon = getCategoryIcon(entry.getKey());
                g2.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 13));
                g2.drawString(icon, 16, rowY + 14);

                g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
                g2.setColor(new Color(15, 23, 42));
                g2.drawString(entry.getKey(), 38, rowY + 14);

                // Percentage pill
                String pctStr = String.format(Locale.US, "%.1f%%", pct);
                Font pillFont = new Font("Segoe UI", Font.BOLD, 10);
                g2.setFont(pillFont);
                FontMetrics fmPill = g2.getFontMetrics(pillFont);
                int pillW = fmPill.stringWidth(pctStr) + 8;
                int pillX = 44 + g2.getFontMetrics(new Font("Segoe UI", Font.BOLD, 12)).stringWidth(entry.getKey());

                g2.setColor(cLight);
                g2.fillRoundRect(pillX, rowY + 2, pillW, 15, 6, 6);
                g2.setColor(c);
                g2.drawString(pctStr, pillX + 4, rowY + 13);

                // Amount
                String valStr = UITheme.formatRupiah(entry.getValue());
                g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
                g2.setColor(new Color(15, 23, 42));
                int valW = g2.getFontMetrics().stringWidth(valStr);
                g2.drawString(valStr, w - 18 - valW, rowY + 14);

                // Horizontal Track Bar
                int trackX = 16;
                int trackY = rowY + 22;
                int trackW = w - 34;
                int trackH = 10;

                g2.setColor(new Color(241, 245, 249));
                g2.fillRoundRect(trackX, trackY, trackW, trackH, 6, 6);

                int fillW = (int) Math.round((pct / 100.0) * trackW);
                if (fillW > 0 && fillW < 8) fillW = 8;
                GradientPaint gp = new GradientPaint(trackX, trackY, brighten(c, 0.2f), trackX + fillW, trackY, c);
                g2.setPaint(gp);
                g2.fillRoundRect(trackX, trackY, fillW, trackH, 6, 6);
            }

            // Draw Tooltip
            if (hoverIndex >= 0 && hoverIndex < sortedCategories.size()) {
                Map.Entry<String, BigDecimal> e = sortedCategories.get(hoverIndex);
                double pct = totalAmount.doubleValue() > 0 ? (e.getValue().doubleValue() / totalAmount.doubleValue()) * 100.0 : 0;
                Color c = CATEGORY_COLORS[hoverIndex % CATEGORY_COLORS.length];
                String icon = getCategoryIcon(e.getKey());

                List<TooltipRow> rows = new ArrayList<>();
                rows.add(new TooltipRow("Nominal", UITheme.formatRupiah(e.getValue()), c));
                rows.add(new TooltipRow("Porsi Biaya", String.format(Locale.US, "%.1f%% dari total", pct), null));
                rows.add(new TooltipRow("Total Pengeluaran", UITheme.formatRupiah(totalAmount), null));
                drawModernTooltip(g2, mouseX, mouseY, icon + " " + e.getKey(), rows, w, h);
            }
        }
    }
}
