package com.tegarcopyflow.ui;

import com.tegarcopyflow.service.SettingsService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;

public class MainFrame extends JFrame {
    private final SettingsService settingsService;

    private JLabel brandTitleLabel;
    private JLabel pageTitleLabel;
    private JLabel pageSubtitleLabel;

    private CardLayout cardLayout;
    private JPanel mainContentPanel;

    private final Map<String, JButton> navButtons = new HashMap<>();
    private DashboardView dashboardView;
    private PosView posView;
    private ProductsView productsView;
    private StockView stockView;
    private ExpensesView expensesView;
    private ReportsView reportsView;
    private SettingsView settingsView;

    public MainFrame() {
        super("Tegar CopyFlow — Pencatatan Barang Toko & Kasir Fotokopi");
        this.settingsService = new SettingsService();

        initUI();
    }

    public SettingsService getSettingsService() {
        return settingsService;
    }

    public void updateBrandTitle(String newName) {
        if (brandTitleLabel != null) {
            brandTitleLabel.setText(newName);
        }
    }

    private void initUI() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1320, 840);
        setMinimumSize(new Dimension(1100, 700));
        setLocationRelativeTo(null);

        JPanel rootPanel = new JPanel(new BorderLayout());
        rootPanel.setBackground(UITheme.COLOR_BG);

        // 1. Left Sidebar
        JPanel sidebar = createSidebar();
        rootPanel.add(sidebar, BorderLayout.WEST);

        // 2. Main Right Container (Header + Content)
        JPanel rightContainer = new JPanel(new BorderLayout());
        rightContainer.setBackground(UITheme.COLOR_BG);

        // Top Header
        JPanel topHeader = createTopHeader();
        rightContainer.add(topHeader, BorderLayout.NORTH);

        // Center Views in CardLayout
        cardLayout = new CardLayout();
        mainContentPanel = new JPanel(cardLayout);
        mainContentPanel.setBackground(UITheme.COLOR_BG);

        dashboardView = new DashboardView(this);
        posView = new PosView(this);
        productsView = new ProductsView(this);
        stockView = new StockView(this);
        expensesView = new ExpensesView(this);
        reportsView = new ReportsView(this);
        settingsView = new SettingsView(this);

        mainContentPanel.add(dashboardView, "dashboard");
        mainContentPanel.add(posView, "pos");
        mainContentPanel.add(productsView, "products");
        mainContentPanel.add(stockView, "stock");
        mainContentPanel.add(expensesView, "expenses");
        mainContentPanel.add(reportsView, "reports");
        mainContentPanel.add(settingsView, "settings");

        rightContainer.add(mainContentPanel, BorderLayout.CENTER);
        rootPanel.add(rightContainer, BorderLayout.CENTER);

        setContentPane(rootPanel);

        // Initial view
        navigateTo("dashboard");
    }

    private JPanel createSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(UITheme.COLOR_SIDEBAR);
        sidebar.setPreferredSize(new Dimension(250, 0));
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(30, 41, 59)));

        // Top Brand Header
        JPanel brandPanel = new JPanel();
        brandPanel.setLayout(new BoxLayout(brandPanel, BoxLayout.Y_AXIS));
        brandPanel.setBackground(UITheme.COLOR_SIDEBAR);
        brandPanel.setBorder(new EmptyBorder(22, 20, 18, 20));

        JPanel brandRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        brandRow.setBackground(UITheme.COLOR_SIDEBAR);

        JLabel logoIcon = new JLabel("🏪");
        logoIcon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 24));
        brandRow.add(logoIcon);

        JPanel brandTextWrap = new JPanel(new GridLayout(2, 1, 0, 2));
        brandTextWrap.setBackground(UITheme.COLOR_SIDEBAR);
        brandTitleLabel = new JLabel(settingsService.getSettings().getName());
        brandTitleLabel.setFont(UITheme.FONT_TITLE);
        brandTitleLabel.setForeground(Color.WHITE);

        JLabel brandSub = new JLabel("Sistem Toko & Fotokopi");
        brandSub.setFont(UITheme.FONT_SMALL);
        brandSub.setForeground(UITheme.COLOR_SIDEBAR_MUTED);

        brandTextWrap.add(brandTitleLabel);
        brandTextWrap.add(brandSub);
        brandRow.add(brandTextWrap);
        brandPanel.add(brandRow);

        brandPanel.add(Box.createVerticalStrut(14));

        // DB Status Pill
        JPanel statusPill = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        statusPill.setBackground(new Color(30, 41, 59));
        statusPill.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(51, 65, 85), 1),
                new EmptyBorder(2, 6, 2, 6)
        ));
        JLabel dot = new JLabel("●");
        dot.setFont(new Font("Segoe UI", Font.BOLD, 10));
        dot.setForeground(UITheme.COLOR_SUCCESS);
        JLabel dbLbl = new JLabel("SQLite Lokal Aktif");
        dbLbl.setFont(UITheme.FONT_SMALL_BOLD);
        dbLbl.setForeground(new Color(226, 232, 240));
        statusPill.add(dot);
        statusPill.add(dbLbl);
        brandPanel.add(statusPill);

        sidebar.add(brandPanel, BorderLayout.NORTH);

        // Center Nav Buttons
        JPanel navPanel = new JPanel();
        navPanel.setLayout(new BoxLayout(navPanel, BoxLayout.Y_AXIS));
        navPanel.setBackground(UITheme.COLOR_SIDEBAR);
        navPanel.setBorder(new EmptyBorder(10, 12, 10, 12));

        addNavItem(navPanel, "dashboard", "📊 Dashboard", "Dashboard Ringkasan");
        addNavItem(navPanel, "pos", "🛒 Kasir / POS", "Kasir & Point of Sale");
        addNavItem(navPanel, "products", "📦 Barang & Jasa", "Data Barang & Jasa");
        addNavItem(navPanel, "stock", "🔄 Stok & FIFO", "Manajemen Stok & FIFO");
        addNavItem(navPanel, "expenses", "💸 Pengeluaran", "Pengeluaran Operasional");
        addNavItem(navPanel, "reports", "📈 Laporan Keuangan", "Laporan Keuangan & Analisis Laba");
        addNavItem(navPanel, "settings", "⚙️ Pengaturan", "Pengaturan & Info Toko");

        sidebar.add(navPanel, BorderLayout.CENTER);

        // Bottom User Footer
        JPanel footerPanel = new JPanel(new BorderLayout(10, 0));
        footerPanel.setBackground(new Color(24, 33, 47));
        footerPanel.setBorder(new EmptyBorder(14, 18, 14, 18));

        JLabel avatar = new JLabel("TG");
        avatar.setFont(UITheme.FONT_BOLD);
        avatar.setForeground(Color.WHITE);
        avatar.setOpaque(true);
        avatar.setBackground(UITheme.COLOR_PRIMARY);
        avatar.setHorizontalAlignment(SwingConstants.CENTER);
        avatar.setPreferredSize(new Dimension(36, 36));

        JPanel userMeta = new JPanel(new GridLayout(2, 1, 0, 2));
        userMeta.setBackground(new Color(24, 33, 47));
        JLabel userName = new JLabel("Tegar Toko");
        userName.setFont(UITheme.FONT_BOLD);
        userName.setForeground(Color.WHITE);
        JLabel userRole = new JLabel("Administrator");
        userRole.setFont(UITheme.FONT_SMALL);
        userRole.setForeground(UITheme.COLOR_SIDEBAR_MUTED);
        userMeta.add(userName);
        userMeta.add(userRole);

        footerPanel.add(avatar, BorderLayout.WEST);
        footerPanel.add(userMeta, BorderLayout.CENTER);
        sidebar.add(footerPanel, BorderLayout.SOUTH);

        return sidebar;
    }

    private void addNavItem(JPanel parent, String key, String text, String title) {
        JButton btn = new JButton(text);
        btn.setFont(UITheme.FONT_REGULAR);
        btn.setForeground(UITheme.COLOR_SIDEBAR_TEXT);
        btn.setBackground(UITheme.COLOR_SIDEBAR);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        btn.setBorder(new EmptyBorder(9, 14, 9, 14));

        btn.addActionListener(e -> navigateTo(key));
        navButtons.put(key, btn);
        parent.add(btn);
        parent.add(Box.createVerticalStrut(4));
    }

    private JPanel createTopHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.COLOR_BORDER),
                new EmptyBorder(16, 24, 16, 24)
        ));

        JPanel leftWrap = new JPanel(new BorderLayout(0, 2));
        leftWrap.setBackground(Color.WHITE);
        pageTitleLabel = new JLabel("Dashboard Ringkasan");
        pageTitleLabel.setFont(UITheme.FONT_TITLE_LARGE);
        pageTitleLabel.setForeground(UITheme.COLOR_TEXT_MAIN);

        pageSubtitleLabel = new JLabel("Pantau performa penjualan, stok barang, dan laba toko secara real-time");
        pageSubtitleLabel.setFont(UITheme.FONT_SUBTITLE);
        pageSubtitleLabel.setForeground(UITheme.COLOR_TEXT_MUTED);

        leftWrap.add(pageTitleLabel, BorderLayout.NORTH);
        leftWrap.add(pageSubtitleLabel, BorderLayout.SOUTH);
        header.add(leftWrap, BorderLayout.WEST);

        // Header Right: Date Badge & Quick New Transaction
        JPanel rightWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        rightWrap.setBackground(Color.WHITE);

        JLabel dateBadge = new JLabel("📅 " + UITheme.formatDateIndonesian(LocalDate.now(ZoneId.of("Asia/Jakarta"))));
        dateBadge.setFont(UITheme.FONT_REGULAR);
        dateBadge.setForeground(UITheme.COLOR_TEXT_MUTED);
        dateBadge.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.COLOR_BORDER, 1),
                new EmptyBorder(8, 12, 8, 12)
        ));

        JButton quickPosBtn = UITheme.createPrimaryButton("+ Transaksi Baru");
        quickPosBtn.addActionListener(e -> navigateTo("pos"));

        rightWrap.add(dateBadge);
        rightWrap.add(quickPosBtn);
        header.add(rightWrap, BorderLayout.EAST);

        return header;
    }

    public void navigateTo(String viewKey) {
        cardLayout.show(mainContentPanel, viewKey);

        // Update nav buttons active highlight
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            boolean active = entry.getKey().equals(viewKey);
            JButton btn = entry.getValue();
            if (active) {
                btn.setBackground(UITheme.COLOR_PRIMARY);
                btn.setForeground(Color.WHITE);
                btn.setFont(UITheme.FONT_BOLD);
            } else {
                btn.setBackground(UITheme.COLOR_SIDEBAR);
                btn.setForeground(UITheme.COLOR_SIDEBAR_TEXT);
                btn.setFont(UITheme.FONT_REGULAR);
            }
        }

        // Update titles and reload view data
        switch (viewKey) {
            case "dashboard":
                pageTitleLabel.setText("Dashboard Ringkasan");
                pageSubtitleLabel.setText("Pantau performa penjualan, stok barang, dan laba toko secara real-time");
                dashboardView.refreshData();
                break;
            case "pos":
                pageTitleLabel.setText("Kasir & Point of Sale (POS)");
                pageSubtitleLabel.setText("Input pesanan cepat, hitung kembalian, dan cetak struk nota belanja");
                posView.refreshData();
                break;
            case "products":
                pageTitleLabel.setText("Data Barang & Jasa Toko");
                pageSubtitleLabel.setText("Katalog barang fisik dengan modal FIFO dan jasa fotokopi/print");
                productsView.refreshData();
                break;
            case "stock":
                pageTitleLabel.setText("Manajemen Stok & FIFO");
                pageSubtitleLabel.setText("Pencatatan restock barang batch baru dan penyesuaian kerusakan/selisih");
                stockView.refreshData();
                break;
            case "expenses":
                pageTitleLabel.setText("Pengeluaran Operasional Toko");
                pageSubtitleLabel.setText("Catat biaya rutin: listrik, servis mesin fotokopi, tinta, gaji");
                expensesView.refreshData();
                break;
            case "reports":
                pageTitleLabel.setText("Laporan Keuangan & Analisis Laba");
                pageSubtitleLabel.setText("Kalkulasi HPP, laba kotor, dan laba bersih per periode waktu");
                reportsView.refreshData();
                break;
            case "settings":
                pageTitleLabel.setText("Pengaturan & Status Sistem");
                pageSubtitleLabel.setText("Konfigurasi identitas toko pada struk dan informasi database");
                settingsView.refreshData();
                break;
        }
    }
}
