package com.tegarcopyflow.ui;

import com.tegarcopyflow.model.Product;
import com.tegarcopyflow.model.StockBatch;
import com.tegarcopyflow.service.ProductService;
import com.tegarcopyflow.service.StockService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class StockView extends JPanel {
    private final MainFrame mainFrame;
    private final ProductService productService;
    private final StockService stockService;

    private List<Product> productList = new ArrayList<>();
    private List<StockBatch> activeBatches = new ArrayList<>();

    // Restock form components
    private JComboBox<Product> restockProductCombo;
    private JTextField restockQtyField;
    private JTextField restockCostField;
    private JTextField restockDateField;
    private JTextField restockNoteField;

    // Adjustment form components
    private JComboBox<Product> adjustProductCombo;
    private JComboBox<String> adjustTypeCombo;
    private JTextField adjustQtyField;
    private JTextField adjustReasonField;

    // Table
    private DefaultTableModel batchTableModel;
    private JTable batchTable;
    private JTextField searchBatchField;

    public StockView(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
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
        content.setBorder(new EmptyBorder(20, 24, 24, 24));

        // Top Row: 2 Forms (Restock & Adjustment)
        JPanel formsRow = new JPanel(new GridLayout(1, 2, 16, 0));
        formsRow.setBackground(UITheme.COLOR_BG);
        formsRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 320));

        // Card 1: Restock Form
        JPanel restockCard = UITheme.createCard();
        restockCard.setLayout(new BoxLayout(restockCard, BoxLayout.Y_AXIS));

        JLabel rTitle = new JLabel("📥 Restock Barang Masuk (Batch Baru FIFO)");
        rTitle.setFont(UITheme.FONT_TITLE);
        JLabel rDesc = new JLabel("Tambahkan stok baru dengan harga modal beli per batch");
        rDesc.setFont(UITheme.FONT_SMALL);
        rDesc.setForeground(UITheme.COLOR_TEXT_MUTED);

        restockCard.add(rTitle);
        restockCard.add(rDesc);
        restockCard.add(Box.createVerticalStrut(12));

        restockProductCombo = new JComboBox<>();
        restockProductCombo.setFont(UITheme.FONT_REGULAR);
        restockCard.add(createFormRow("Pilih Barang Fisik", restockProductCombo));

        JPanel rRow2 = new JPanel(new GridLayout(1, 2, 10, 0));
        rRow2.setBackground(Color.WHITE);
        restockQtyField = new JTextField();
        restockCostField = new JTextField();
        rRow2.add(createFormRow("Jumlah Restock", restockQtyField));
        rRow2.add(createFormRow("Harga Beli / Unit (Rp)", restockCostField));
        restockCard.add(rRow2);

        JPanel rRow3 = new JPanel(new GridLayout(1, 2, 10, 0));
        rRow3.setBackground(Color.WHITE);
        String today = LocalDate.now(ZoneId.of("Asia/Jakarta")).format(DateTimeFormatter.ISO_LOCAL_DATE);
        restockDateField = new JTextField(today);
        restockNoteField = new JTextField();
        rRow3.add(createFormRow("Tanggal Masuk", restockDateField));
        rRow3.add(createFormRow("Catatan / Supplier", restockNoteField));
        restockCard.add(rRow3);
        restockCard.add(Box.createVerticalStrut(10));

        JButton restockBtn = UITheme.createPrimaryButton("+ Simpan Batch Restock Baru");
        restockBtn.addActionListener(e -> handleRestockSubmit());
        restockCard.add(restockBtn);

        formsRow.add(restockCard);

        // Card 2: Stock Adjustment Form
        JPanel adjustCard = UITheme.createCard();
        adjustCard.setLayout(new BoxLayout(adjustCard, BoxLayout.Y_AXIS));

        JLabel aTitle = new JLabel("⚖️ Penyesuaian Stok (Adjustment)");
        aTitle.setFont(UITheme.FONT_TITLE);
        JLabel aDesc = new JLabel("Catat pengurangan karena barang rusak/hilang atau koreksi");
        aDesc.setFont(UITheme.FONT_SMALL);
        aDesc.setForeground(UITheme.COLOR_TEXT_MUTED);

        adjustCard.add(aTitle);
        adjustCard.add(aDesc);
        adjustCard.add(Box.createVerticalStrut(12));

        adjustProductCombo = new JComboBox<>();
        adjustProductCombo.setFont(UITheme.FONT_REGULAR);
        adjustCard.add(createFormRow("Pilih Barang Fisik", adjustProductCombo));

        JPanel aRow2 = new JPanel(new GridLayout(1, 2, 10, 0));
        aRow2.setBackground(Color.WHITE);
        adjustTypeCombo = new JComboBox<>(new String[]{ "DAMAGE (Barang Rusak)", "LOSS (Barang Hilang)", "FOUND (Barang Lebih)", "CORRECTION (Koreksi)" });
        adjustTypeCombo.setFont(UITheme.FONT_REGULAR);
        adjustQtyField = new JTextField();
        aRow2.add(createFormRow("Alasan Penyesuaian", adjustTypeCombo));
        aRow2.add(createFormRow("Jumlah Penyesuaian", adjustQtyField));
        adjustCard.add(aRow2);

        adjustReasonField = new JTextField();
        adjustCard.add(createFormRow("Keterangan Rinci", adjustReasonField));
        adjustCard.add(Box.createVerticalStrut(10));

        JButton adjustBtn = UITheme.createWarningButton("⚠️ Simpan Penyesuaian Stok");
        adjustBtn.addActionListener(e -> handleAdjustSubmit());
        adjustCard.add(adjustBtn);

        formsRow.add(adjustCard);
        content.add(formsRow);
        content.add(Box.createVerticalStrut(20));

        // Bottom Table: Active FIFO Batches
        JPanel tableCard = UITheme.createCard();
        tableCard.setLayout(new BorderLayout(0, 12));

        JPanel tHeader = new JPanel(new BorderLayout());
        tHeader.setBackground(Color.WHITE);
        JLabel tTitle = new JLabel("Pelacak Batch Stok Aktif (FIFO Tracker)");
        tTitle.setFont(UITheme.FONT_TITLE);
        JLabel tDesc = new JLabel("Melihat unit tersisa pada setiap batch pembelian per barang sesuai urutan pemakaian FIFO");
        tDesc.setFont(UITheme.FONT_SMALL);
        tDesc.setForeground(UITheme.COLOR_TEXT_MUTED);

        JPanel leftWrap = new JPanel(new BorderLayout(0, 2));
        leftWrap.setBackground(Color.WHITE);
        leftWrap.add(tTitle, BorderLayout.NORTH);
        leftWrap.add(tDesc, BorderLayout.SOUTH);

        searchBatchField = new JTextField();
        searchBatchField.setFont(UITheme.FONT_REGULAR);
        searchBatchField.setPreferredSize(new Dimension(200, 34));
        searchBatchField.putClientProperty("JTextField.placeholderText", "🔍 Saring nama barang...");
        searchBatchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { filterBatches(); }
            public void removeUpdate(DocumentEvent e) { filterBatches(); }
            public void changedUpdate(DocumentEvent e) { filterBatches(); }
        });

        tHeader.add(leftWrap, BorderLayout.WEST);
        tHeader.add(searchBatchField, BorderLayout.EAST);
        tableCard.add(tHeader, BorderLayout.NORTH);

        String[] cols = { "Barang", "ID Batch", "Tanggal Masuk", "Qty Awal", "Sisa Stok", "Harga Modal Beli", "Total Nilai Batch", "Catatan" };
        batchTableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) { return false; }
        };
        batchTable = new JTable(batchTableModel);
        UITheme.styleTable(batchTable);

        JScrollPane tScroll = new JScrollPane(batchTable);
        tScroll.setBorder(null);
        tScroll.setPreferredSize(new Dimension(800, 300));
        tableCard.add(tScroll, BorderLayout.CENTER);

        content.add(tableCard);

        JScrollPane mainScroll = new JScrollPane(content);
        mainScroll.setBorder(null);
        mainScroll.getVerticalScrollBar().setUnitIncrement(16);
        add(mainScroll, BorderLayout.CENTER);
    }

    private JPanel createFormRow(String label, JComponent comp) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setBackground(Color.WHITE);
        JLabel l = new JLabel(label);
        l.setFont(UITheme.FONT_SMALL_BOLD);
        p.add(l, BorderLayout.NORTH);
        p.add(comp, BorderLayout.CENTER);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        return p;
    }

    public void refreshData() {
        this.productList = productService.getAllProducts(false);
        restockProductCombo.removeAllItems();
        adjustProductCombo.removeAllItems();

        for (Product p : productList) {
            if (p.isProduct()) {
                restockProductCombo.addItem(p);
                adjustProductCombo.addItem(p);
            }
        }

        this.activeBatches = stockService.getAllActiveBatches();
        filterBatches();
    }

    private void filterBatches() {
        batchTableModel.setRowCount(0);
        String q = searchBatchField.getText().toLowerCase().trim();

        for (StockBatch b : activeBatches) {
            if (!q.isEmpty() && b.getProductName() != null && !b.getProductName().toLowerCase().contains(q)) {
                continue;
            }
            batchTableModel.addRow(new Object[]{
                    b.getProductName(),
                    "#" + b.getId(),
                    b.getEntryDate(),
                    String.format("%.0f", b.getQuantity()),
                    String.format("%.0f", b.getRemaining()),
                    UITheme.formatRupiah(b.getUnitCost()),
                    UITheme.formatRupiah(b.getRemainingValue()),
                    b.getNote()
            });
        }
    }

    private void handleRestockSubmit() {
        Product p = (Product) restockProductCombo.getSelectedItem();
        if (p == null) {
            JOptionPane.showMessageDialog(this, "Pilih barang fisik terlebih dahulu!", "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }

        double qty;
        BigDecimal cost;
        try {
            qty = Double.parseDouble(restockQtyField.getText().trim());
            if (qty <= 0) throw new Exception();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Jumlah restock harus angka valid > 0!", "Validasi", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            cost = new BigDecimal(restockCostField.getText().trim());
            if (cost.compareTo(BigDecimal.ZERO) < 0) throw new Exception();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Harga beli modal harus angka valid >= 0!", "Validasi", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            stockService.restock(p.getId(), qty, cost, restockDateField.getText().trim(), restockNoteField.getText().trim());
            JOptionPane.showMessageDialog(this, "Batch restock baru untuk \"" + p.getName() + "\" berhasil disimpan!", "Sukses", JOptionPane.INFORMATION_MESSAGE);
            restockQtyField.setText("");
            restockCostField.setText("");
            restockNoteField.setText("");
            refreshData();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Gagal restock: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleAdjustSubmit() {
        Product p = (Product) adjustProductCombo.getSelectedItem();
        if (p == null) {
            JOptionPane.showMessageDialog(this, "Pilih barang fisik terlebih dahulu!", "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }

        double qty;
        try {
            qty = Double.parseDouble(adjustQtyField.getText().trim());
            if (qty <= 0) throw new Exception();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Jumlah penyesuaian harus angka valid > 0!", "Validasi", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String rawType = (String) adjustTypeCombo.getSelectedItem();
        String type = rawType != null ? rawType.split(" ")[0] : "DAMAGE";
        String reason = adjustReasonField.getText().trim();
        if (reason.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Keterangan rinci penyesuaian wajib diisi!", "Validasi", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            stockService.adjustStock(p.getId(), type, qty, reason, null, null, null);
            JOptionPane.showMessageDialog(this, "Penyesuaian stok berhasil dicatat!", "Sukses", JOptionPane.INFORMATION_MESSAGE);
            adjustQtyField.setText("");
            adjustReasonField.setText("");
            refreshData();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Gagal penyesuaian stok: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
