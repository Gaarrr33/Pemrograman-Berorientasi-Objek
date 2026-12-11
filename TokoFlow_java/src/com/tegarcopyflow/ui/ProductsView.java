package com.tegarcopyflow.ui;

import com.tegarcopyflow.model.Product;
import com.tegarcopyflow.service.ProductService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class ProductsView extends JPanel {
    private final MainFrame mainFrame;
    private final ProductService productService;

    private List<Product> allProducts = new ArrayList<>();
    private DefaultTableModel tableModel;
    private JTable productsTable;

    private JTextField searchFilterField;
    private JComboBox<String> typeFilterCombo;
    private JComboBox<String> statusFilterCombo;

    public ProductsView(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
        this.productService = new ProductService();

        initUI();
    }

    private void initUI() {
        setLayout(new BorderLayout());
        setBackground(UITheme.COLOR_BG);

        JPanel content = new JPanel(new BorderLayout(0, 16));
        content.setBackground(UITheme.COLOR_BG);
        content.setBorder(new EmptyBorder(20, 24, 24, 24));

        // Top Action Header
        JPanel headerPanel = UITheme.createCard();
        headerPanel.setLayout(new BorderLayout());

        JPanel titleWrap = new JPanel(new BorderLayout(0, 4));
        titleWrap.setBackground(Color.WHITE);
        JLabel titleLbl = new JLabel("Katalog Barang & Jasa Toko");
        titleLbl.setFont(UITheme.FONT_TITLE);
        JLabel subLbl = new JLabel("Kelola daftar produk fisik dengan stok batch FIFO dan layanan jasa fotokopi/print");
        subLbl.setFont(UITheme.FONT_SUBTITLE);
        subLbl.setForeground(UITheme.COLOR_TEXT_MUTED);
        titleWrap.add(titleLbl, BorderLayout.NORTH);
        titleWrap.add(subLbl, BorderLayout.SOUTH);

        JPanel btnGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnGroup.setBackground(Color.WHITE);

        JButton reloadBtn = UITheme.createOutlineButton("🔄 Muat Ulang");
        reloadBtn.addActionListener(e -> refreshData());

        JButton addBtn = UITheme.createPrimaryButton("+ Tambah Produk / Jasa");
        addBtn.addActionListener(e -> {
            ProductFormDialog dlg = new ProductFormDialog(mainFrame, null);
            dlg.setVisible(true);
            if (dlg.isSaved()) refreshData();
        });

        btnGroup.add(reloadBtn);
        btnGroup.add(addBtn);

        headerPanel.add(titleWrap, BorderLayout.WEST);
        headerPanel.add(btnGroup, BorderLayout.EAST);
        content.add(headerPanel, BorderLayout.NORTH);

        // Center: Card containing Filter Bar and Table
        JPanel tableCard = UITheme.createCard();
        tableCard.setLayout(new BorderLayout(0, 14));

        // Filter Bar
        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        filterBar.setBackground(Color.WHITE);

        searchFilterField = new JTextField();
        searchFilterField.setFont(UITheme.FONT_REGULAR);
        searchFilterField.setPreferredSize(new Dimension(240, 36));
        searchFilterField.putClientProperty("JTextField.placeholderText", "🔍 Cari nama atau kategori...");
        searchFilterField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { applyFilters(); }
            public void removeUpdate(DocumentEvent e) { applyFilters(); }
            public void changedUpdate(DocumentEvent e) { applyFilters(); }
        });

        typeFilterCombo = new JComboBox<>(new String[]{ "Semua Tipe", "Barang Fisik (Stok)", "Jasa (Fotokopi/Print)" });
        typeFilterCombo.setFont(UITheme.FONT_REGULAR);
        typeFilterCombo.setPreferredSize(new Dimension(170, 36));
        typeFilterCombo.addActionListener(e -> applyFilters());

        statusFilterCombo = new JComboBox<>(new String[]{ "Semua Status Stok", "Stok Aman", "Stok Menipis", "Stok Habis" });
        statusFilterCombo.setFont(UITheme.FONT_REGULAR);
        statusFilterCombo.setPreferredSize(new Dimension(160, 36));
        statusFilterCombo.addActionListener(e -> applyFilters());

        filterBar.add(searchFilterField);
        filterBar.add(typeFilterCombo);
        filterBar.add(statusFilterCombo);
        tableCard.add(filterBar, BorderLayout.NORTH);

        // Table
        String[] columns = { "ID", "Nama Produk / Layanan", "Kategori", "Tipe", "Satuan", "Harga Jual", "Sisa Stok", "Nilai Aset", "Status", "Aksi" };
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) { return false; }
        };
        productsTable = new JTable(tableModel);
        UITheme.styleTable(productsTable);
        productsTable.getColumnModel().getColumn(0).setPreferredWidth(35);
        productsTable.getColumnModel().getColumn(1).setPreferredWidth(210);
        productsTable.getColumnModel().getColumn(2).setPreferredWidth(90);
        productsTable.getColumnModel().getColumn(3).setPreferredWidth(70);
        productsTable.getColumnModel().getColumn(4).setPreferredWidth(55);
        productsTable.getColumnModel().getColumn(5).setPreferredWidth(85);
        productsTable.getColumnModel().getColumn(6).setPreferredWidth(75);
        productsTable.getColumnModel().getColumn(7).setPreferredWidth(95);
        productsTable.getColumnModel().getColumn(8).setPreferredWidth(85);
        productsTable.getColumnModel().getColumn(9).setPreferredWidth(180);

        // Action Buttons Row below Table or Popup Menu
        JPanel bottomActionRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));
        bottomActionRow.setBackground(Color.WHITE);

        JButton detailBtn = UITheme.createOutlineButton("🔍 Detail FIFO & Mutasi");
        detailBtn.addActionListener(e -> showSelectedDetail());

        JButton editBtn = UITheme.createOutlineButton("✏️ Edit Produk");
        editBtn.addActionListener(e -> editSelected());

        JButton toggleBtn = UITheme.createOutlineButton("⚡ Nonaktifkan / Aktifkan");
        toggleBtn.addActionListener(e -> toggleSelectedStatus());

        JButton deleteBtn = UITheme.createDangerButton("🗑️ Hapus");
        deleteBtn.addActionListener(e -> deleteSelected());

        bottomActionRow.add(detailBtn);
        bottomActionRow.add(editBtn);
        bottomActionRow.add(toggleBtn);
        bottomActionRow.add(deleteBtn);

        tableCard.add(new JScrollPane(productsTable), BorderLayout.CENTER);
        tableCard.add(bottomActionRow, BorderLayout.SOUTH);

        content.add(tableCard, BorderLayout.CENTER);
        add(content, BorderLayout.CENTER);
    }

    public void refreshData() {
        this.allProducts = productService.getAllProducts(true);
        applyFilters();
    }

    private void applyFilters() {
        tableModel.setRowCount(0);
        String query = searchFilterField.getText().toLowerCase().trim();
        int typeIdx = typeFilterCombo.getSelectedIndex();
        int statusIdx = statusFilterCombo.getSelectedIndex();

        for (Product p : allProducts) {
            // Search query
            if (!query.isEmpty() && !p.getName().toLowerCase().contains(query) && !p.getCategory().toLowerCase().contains(query)) {
                continue;
            }
            // Type
            if (typeIdx == 1 && p.isService()) continue;
            if (typeIdx == 2 && p.isProduct()) continue;

            // Status
            if (statusIdx == 1 && !"AMAN".equals(p.getStockStatus())) continue;
            if (statusIdx == 2 && !"MENIPIS".equals(p.getStockStatus())) continue;
            if (statusIdx == 3 && !"HABIS".equals(p.getStockStatus())) continue;

            String statusStr = p.isActive() ? p.getStockStatus() : "NONAKTIF";

            tableModel.addRow(new Object[]{
                    p.getId(),
                    p.getName(),
                    p.getCategory(),
                    p.getType(),
                    p.getUnit(),
                    UITheme.formatRupiah(p.getSellingPrice()),
                    p.isProduct() ? String.format("%.0f", p.getStock()) : "-",
                    p.isProduct() ? UITheme.formatRupiah(p.getInventoryValue()) : "-",
                    statusStr,
                    "Pilih aksi di bawah"
            });
        }
    }

    private Product getSelectedProduct() {
        int row = productsTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Silakan pilih salah satu produk di tabel terlebih dahulu!", "Info", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        long id = (Long) tableModel.getValueAt(row, 0);
        return productService.getProductById(id);
    }

    private void showSelectedDetail() {
        Product p = getSelectedProduct();
        if (p != null) {
            ProductDetailDialog dlg = new ProductDetailDialog(mainFrame, p);
            dlg.setVisible(true);
        }
    }

    private void editSelected() {
        Product p = getSelectedProduct();
        if (p != null) {
            ProductFormDialog dlg = new ProductFormDialog(mainFrame, p);
            dlg.setVisible(true);
            if (dlg.isSaved()) refreshData();
        }
    }

    private void toggleSelectedStatus() {
        Product p = getSelectedProduct();
        if (p != null) {
            try {
                boolean newStatus = !p.isActive();
                productService.setProductActive(p.getId(), newStatus);
                JOptionPane.showMessageDialog(this, "Status produk berhasil diubah menjadi: " + (newStatus ? "AKTIF" : "NONAKTIF"), "Sukses", JOptionPane.INFORMATION_MESSAGE);
                refreshData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Gagal mengubah status: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void deleteSelected() {
        Product p = getSelectedProduct();
        if (p != null) {
            int confirm = JOptionPane.showConfirmDialog(this,
                    "Apakah Anda yakin ingin menghapus produk \"" + p.getName() + "\" secara permanen?",
                    "Konfirmasi Hapus",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE);

            if (confirm == JOptionPane.YES_OPTION) {
                try {
                    productService.deleteProduct(p.getId());
                    JOptionPane.showMessageDialog(this, "Produk berhasil dihapus!", "Sukses", JOptionPane.INFORMATION_MESSAGE);
                    refreshData();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage(), "Gagal Menghapus", JOptionPane.WARNING_MESSAGE);
                }
            }
        }
    }
}
