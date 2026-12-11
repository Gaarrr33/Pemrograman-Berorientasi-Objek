package com.tegarcopyflow.ui;

import com.tegarcopyflow.model.Product;
import com.tegarcopyflow.model.StockAdjustment;
import com.tegarcopyflow.model.StockBatch;
import com.tegarcopyflow.service.ProductService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class ProductDetailDialog extends JDialog {
    private final Product product;
    private final ProductService productService;

    public ProductDetailDialog(Frame owner, Product product) {
        super(owner, "Detail Produk & Riwayat FIFO - " + product.getName(), true);
        this.product = product;
        this.productService = new ProductService();

        initUI();
    }

    private void initUI() {
        setSize(780, 600);
        setLocationRelativeTo(getOwner());
        setLayout(new BorderLayout());
        getContentPane().setBackground(UITheme.COLOR_BG);

        // Header
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(Color.WHITE);
        headerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.COLOR_BORDER),
                new EmptyBorder(16, 20, 16, 20)
        ));

        JLabel titleLbl = new JLabel(product.getName() + " (" + product.getCategory() + ")");
        titleLbl.setFont(UITheme.FONT_TITLE);
        titleLbl.setForeground(UITheme.COLOR_TEXT_MAIN);

        JLabel subLbl = new JLabel("Tipe: " + product.getType() + " | Satuan: " + product.getUnit() + " | Status: " + (product.isActive() ? "Aktif" : "Nonaktif"));
        subLbl.setFont(UITheme.FONT_SUBTITLE);
        subLbl.setForeground(UITheme.COLOR_TEXT_MUTED);

        headerPanel.add(titleLbl, BorderLayout.NORTH);
        headerPanel.add(subLbl, BorderLayout.SOUTH);
        add(headerPanel, BorderLayout.NORTH);

        // Center content with Tabs or Scroll
        JPanel centerPanel = new JPanel();
        centerPanel.setLayout(new BoxLayout(centerPanel, BoxLayout.Y_AXIS));
        centerPanel.setBackground(UITheme.COLOR_BG);
        centerPanel.setBorder(new EmptyBorder(16, 20, 16, 20));

        // 4 Stat Cards Row
        JPanel statsRow = new JPanel(new GridLayout(1, 4, 12, 0));
        statsRow.setBackground(UITheme.COLOR_BG);
        statsRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));

        statsRow.add(createMiniStatCard("Sisa Stok", String.format("%.0f %s", product.getStock(), product.getUnit()), UITheme.COLOR_TEXT_MAIN));
        statsRow.add(createMiniStatCard("Harga Jual", UITheme.formatRupiah(product.getSellingPrice()), UITheme.COLOR_PRIMARY));
        statsRow.add(createMiniStatCard("Nilai Aset Stok", UITheme.formatRupiah(product.getInventoryValue()), UITheme.COLOR_SUCCESS));

        Color statusColor = "AMAN".equals(product.getStockStatus()) ? UITheme.COLOR_SUCCESS
                : "MENIPIS".equals(product.getStockStatus()) ? UITheme.COLOR_WARNING
                : "HABIS".equals(product.getStockStatus()) ? UITheme.COLOR_DANGER : UITheme.COLOR_PRIMARY;
        statsRow.add(createMiniStatCard("Status Stok", product.getStockStatus(), statusColor));

        centerPanel.add(statsRow);
        centerPanel.add(Box.createVerticalStrut(16));

        // JTabbedPane for Batches & Adjustments
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(UITheme.FONT_BOLD);

        // Tab 1: FIFO Batches
        JPanel batchesTab = new JPanel(new BorderLayout());
        batchesTab.setBackground(Color.WHITE);
        batchesTab.setBorder(new EmptyBorder(10, 10, 10, 10));

        String[] batchCols = { "ID Batch", "Tanggal Masuk", "Catatan / Asal", "Qty Awal", "Sisa Stok", "Harga Beli Modal", "Nilai Sisa" };
        DefaultTableModel batchModel = new DefaultTableModel(batchCols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable batchTable = new JTable(batchModel);
        UITheme.styleTable(batchTable);

        List<StockBatch> batches = productService.getBatchesForProduct(product.getId());
        for (StockBatch b : batches) {
            batchModel.addRow(new Object[]{
                    "#" + b.getId(),
                    b.getEntryDate(),
                    b.getNote(),
                    String.format("%.0f", b.getQuantity()),
                    String.format("%.0f", b.getRemaining()),
                    UITheme.formatRupiah(b.getUnitCost()),
                    UITheme.formatRupiah(b.getRemainingValue())
            });
        }
        batchesTab.add(new JScrollPane(batchTable), BorderLayout.CENTER);
        tabbedPane.addTab("📦 Batch Stok FIFO (" + batches.size() + ")", batchesTab);

        // Tab 2: Stock Adjustments
        JPanel adjTab = new JPanel(new BorderLayout());
        adjTab.setBackground(Color.WHITE);
        adjTab.setBorder(new EmptyBorder(10, 10, 10, 10));

        String[] adjCols = { "Tanggal", "Tipe Mutasi", "Jumlah", "Keterangan", "Modal per Unit" };
        DefaultTableModel adjModel = new DefaultTableModel(adjCols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable adjTable = new JTable(adjModel);
        UITheme.styleTable(adjTable);

        List<StockAdjustment> adjustments = productService.getAdjustmentsForProduct(product.getId());
        for (StockAdjustment a : adjustments) {
            adjModel.addRow(new Object[]{
                    a.getAdjustmentDate(),
                    a.getType(),
                    String.format("%+.0f", a.getQuantity()),
                    a.getReason(),
                    a.getUnitCost() != null ? UITheme.formatRupiah(a.getUnitCost()) : "-"
            });
        }
        adjTab.add(new JScrollPane(adjTable), BorderLayout.CENTER);
        tabbedPane.addTab("⚖️ Penyesuaian / Mutasi (" + adjustments.size() + ")", adjTab);

        centerPanel.add(tabbedPane);
        add(centerPanel, BorderLayout.CENTER);

        // Footer close button
        JPanel footerPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 12));
        footerPanel.setBackground(Color.WHITE);
        footerPanel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.COLOR_BORDER));

        JButton closeBtn = UITheme.createOutlineButton("Tutup");
        closeBtn.addActionListener(e -> dispose());
        footerPanel.add(closeBtn);
        add(footerPanel, BorderLayout.SOUTH);
    }

    private JPanel createMiniStatCard(String label, String value, Color valColor) {
        JPanel card = new JPanel(new BorderLayout(0, 4));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.COLOR_BORDER, 1),
                new EmptyBorder(12, 12, 12, 12)
        ));

        JLabel lbl = new JLabel(label);
        lbl.setFont(UITheme.FONT_SMALL_BOLD);
        lbl.setForeground(UITheme.COLOR_TEXT_MUTED);

        JLabel val = new JLabel(value);
        val.setFont(UITheme.FONT_TITLE);
        val.setForeground(valColor);

        card.add(lbl, BorderLayout.NORTH);
        card.add(val, BorderLayout.CENTER);
        return card;
    }
}
