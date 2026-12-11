package com.tegarcopyflow.ui;

import com.tegarcopyflow.model.Product;
import com.tegarcopyflow.service.ProductService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.math.BigDecimal;

public class ProductFormDialog extends JDialog {
    private final Product existingProduct;
    private final ProductService productService;
    private boolean saved = false;

    private JRadioButton radioProduct;
    private JRadioButton radioService;
    private JTextField nameField;
    private JTextField categoryField;
    private JTextField unitField;
    private JTextField sellingPriceField;
    private JTextField costPerUnitField;
    private JTextField minStockField;

    // Initial stock fields (only shown on CREATE)
    private JPanel initialStockPanel;
    private JTextField initialStockField;
    private JTextField initialCostField;
    private JPanel costPerUnitPanel;
    private JPanel minStockPanel;

    public ProductFormDialog(Frame owner, Product existingProduct) {
        super(owner, existingProduct == null ? "Tambah Produk / Jasa Baru" : "Edit Produk / Jasa", true);
        this.existingProduct = existingProduct;
        this.productService = new ProductService();

        initUI();
    }

    private void initUI() {
        setSize(520, existingProduct == null ? 620 : 520);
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

        JLabel titleLbl = new JLabel(existingProduct == null ? "Tambah Produk / Jasa Baru" : "Edit " + existingProduct.getName());
        titleLbl.setFont(UITheme.FONT_TITLE);
        titleLbl.setForeground(UITheme.COLOR_TEXT_MAIN);

        JLabel subLbl = new JLabel("Lengkapi data barang fisik dengan stok FIFO atau layanan jasa");
        subLbl.setFont(UITheme.FONT_SUBTITLE);
        subLbl.setForeground(UITheme.COLOR_TEXT_MUTED);

        headerPanel.add(titleLbl, BorderLayout.NORTH);
        headerPanel.add(subLbl, BorderLayout.SOUTH);
        add(headerPanel, BorderLayout.NORTH);

        // Form Fields
        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.setBackground(Color.WHITE);
        formPanel.setBorder(new EmptyBorder(20, 24, 20, 24));

        // Type Radios
        JLabel typeLbl = new JLabel("Tipe Produk / Layanan");
        typeLbl.setFont(UITheme.FONT_BOLD);
        formPanel.add(typeLbl);
        formPanel.add(Box.createVerticalStrut(6));

        JPanel radioPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        radioPanel.setBackground(Color.WHITE);
        radioProduct = new JRadioButton("📦 Barang Fisik (Stok FIFO)");
        radioService = new JRadioButton("⚡ Jasa (Fotokopi/Print/Jilid)");
        radioProduct.setFont(UITheme.FONT_REGULAR);
        radioService.setFont(UITheme.FONT_REGULAR);
        radioProduct.setBackground(Color.WHITE);
        radioService.setBackground(Color.WHITE);

        ButtonGroup group = new ButtonGroup();
        group.add(radioProduct);
        group.add(radioService);
        radioPanel.add(radioProduct);
        radioPanel.add(radioService);
        formPanel.add(radioPanel);
        formPanel.add(Box.createVerticalStrut(12));

        // Name
        nameField = addField(formPanel, "Nama Barang / Layanan Jasa *", "Contoh: Kertas HVS A4 SiDU 70gsm");

        // Category & Unit Row
        JPanel catUnitRow = new JPanel(new GridLayout(1, 2, 12, 0));
        catUnitRow.setBackground(Color.WHITE);
        categoryField = new JTextField();
        categoryField.setFont(UITheme.FONT_REGULAR);
        unitField = new JTextField();
        unitField.setFont(UITheme.FONT_REGULAR);

        JPanel catPanel = new JPanel(new BorderLayout(0, 4));
        catPanel.setBackground(Color.WHITE);
        JLabel cLbl = new JLabel("Kategori *");
        cLbl.setFont(UITheme.FONT_BOLD);
        catPanel.add(cLbl, BorderLayout.NORTH);
        catPanel.add(categoryField, BorderLayout.CENTER);

        JPanel unitPanel = new JPanel(new BorderLayout(0, 4));
        unitPanel.setBackground(Color.WHITE);
        JLabel uLbl = new JLabel("Satuan *");
        uLbl.setFont(UITheme.FONT_BOLD);
        unitPanel.add(uLbl, BorderLayout.NORTH);
        unitPanel.add(unitField, BorderLayout.CENTER);

        catUnitRow.add(catPanel);
        catUnitRow.add(unitPanel);
        catUnitRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        formPanel.add(catUnitRow);
        formPanel.add(Box.createVerticalStrut(12));

        // Selling Price
        sellingPriceField = addField(formPanel, "Harga Jual Konsumen (Rp) *", "Contoh: 48000");

        // Cost Per Unit (for service)
        costPerUnitPanel = new JPanel(new BorderLayout(0, 4));
        costPerUnitPanel.setBackground(Color.WHITE);
        JLabel cpuLbl = new JLabel("Biaya Pokok / Modal Jasa per Satuan (Rp)");
        cpuLbl.setFont(UITheme.FONT_BOLD);
        costPerUnitField = new JTextField();
        costPerUnitField.setFont(UITheme.FONT_REGULAR);
        costPerUnitPanel.add(cpuLbl, BorderLayout.NORTH);
        costPerUnitPanel.add(costPerUnitField, BorderLayout.CENTER);
        costPerUnitPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        formPanel.add(costPerUnitPanel);
        formPanel.add(Box.createVerticalStrut(12));

        // Min Stock (for product)
        minStockPanel = new JPanel(new BorderLayout(0, 4));
        minStockPanel.setBackground(Color.WHITE);
        JLabel msLbl = new JLabel("Batas Minimum Stok (Peringatan Menipis)");
        msLbl.setFont(UITheme.FONT_BOLD);
        minStockField = new JTextField("5");
        minStockField.setFont(UITheme.FONT_REGULAR);
        minStockPanel.add(msLbl, BorderLayout.NORTH);
        minStockPanel.add(minStockField, BorderLayout.CENTER);
        minStockPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        formPanel.add(minStockPanel);
        formPanel.add(Box.createVerticalStrut(12));

        // Initial Stock Row (Only when CREATE)
        if (existingProduct == null) {
            initialStockPanel = new JPanel(new GridLayout(1, 2, 12, 0));
            initialStockPanel.setBackground(Color.WHITE);
            initialStockField = new JTextField("0");
            initialStockField.setFont(UITheme.FONT_REGULAR);
            initialCostField = new JTextField("0");
            initialCostField.setFont(UITheme.FONT_REGULAR);

            JPanel isPanel = new JPanel(new BorderLayout(0, 4));
            isPanel.setBackground(Color.WHITE);
            JLabel isLbl = new JLabel("Stok Awal (Opsional)");
            isLbl.setFont(UITheme.FONT_BOLD);
            isPanel.add(isLbl, BorderLayout.NORTH);
            isPanel.add(initialStockField, BorderLayout.CENTER);

            JPanel icPanel = new JPanel(new BorderLayout(0, 4));
            icPanel.setBackground(Color.WHITE);
            JLabel icLbl = new JLabel("Harga Beli Stok Awal (Rp)");
            icLbl.setFont(UITheme.FONT_BOLD);
            icPanel.add(icLbl, BorderLayout.NORTH);
            icPanel.add(initialCostField, BorderLayout.CENTER);

            initialStockPanel.add(isPanel);
            initialStockPanel.add(icPanel);
            initialStockPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
            formPanel.add(initialStockPanel);
        }

        // Toggle listener
        radioProduct.addActionListener(e -> updateTypeVisibility());
        radioService.addActionListener(e -> updateTypeVisibility());

        // Prepopulate if editing
        if (existingProduct != null) {
            nameField.setText(existingProduct.getName());
            categoryField.setText(existingProduct.getCategory());
            unitField.setText(existingProduct.getUnit());
            sellingPriceField.setText(String.format("%.0f", existingProduct.getSellingPrice().doubleValue()));
            costPerUnitField.setText(String.format("%.0f", existingProduct.getCostPerUnit().doubleValue()));
            minStockField.setText(String.valueOf(existingProduct.getMinStock()));

            if (existingProduct.isService()) {
                radioService.setSelected(true);
            } else {
                radioProduct.setSelected(true);
            }
            radioProduct.setEnabled(false);
            radioService.setEnabled(false);
        } else {
            radioProduct.setSelected(true);
        }

        updateTypeVisibility();

        JScrollPane scrollPane = new JScrollPane(formPanel);
        scrollPane.setBorder(null);
        add(scrollPane, BorderLayout.CENTER);

        // Footer buttons
        JPanel footerPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 14));
        footerPanel.setBackground(Color.WHITE);
        footerPanel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.COLOR_BORDER));

        JButton cancelBtn = UITheme.createOutlineButton("Batal");
        cancelBtn.addActionListener(e -> dispose());

        JButton saveBtn = UITheme.createPrimaryButton("💾 Simpan Produk");
        saveBtn.addActionListener(e -> handleSave());

        footerPanel.add(cancelBtn);
        footerPanel.add(saveBtn);
        add(footerPanel, BorderLayout.SOUTH);
    }

    private void updateTypeVisibility() {
        boolean isService = radioService.isSelected();
        costPerUnitPanel.setVisible(isService);
        minStockPanel.setVisible(!isService);
        if (initialStockPanel != null) {
            initialStockPanel.setVisible(!isService);
        }
        revalidate();
        repaint();
    }

    private JTextField addField(JPanel parent, String labelText, String placeholder) {
        JPanel fieldPanel = new JPanel(new BorderLayout(0, 4));
        fieldPanel.setBackground(Color.WHITE);
        JLabel lbl = new JLabel(labelText);
        lbl.setFont(UITheme.FONT_BOLD);
        JTextField tf = new JTextField();
        tf.setFont(UITheme.FONT_REGULAR);
        if (placeholder != null) tf.setToolTipText(placeholder);
        fieldPanel.add(lbl, BorderLayout.NORTH);
        fieldPanel.add(tf, BorderLayout.CENTER);
        fieldPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        parent.add(fieldPanel);
        parent.add(Box.createVerticalStrut(12));
        return tf;
    }

    private void handleSave() {
        try {
            String name = nameField.getText().trim();
            String category = categoryField.getText().trim();
            String unit = unitField.getText().trim();
            String type = radioService.isSelected() ? "SERVICE" : "PRODUCT";

            if (name.isEmpty() || category.isEmpty() || unit.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Nama, kategori, dan satuan wajib diisi!", "Validasi", JOptionPane.WARNING_MESSAGE);
                return;
            }

            BigDecimal sellingPrice;
            try {
                sellingPrice = new BigDecimal(sellingPriceField.getText().trim());
                if (sellingPrice.compareTo(BigDecimal.ZERO) < 0) throw new Exception();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Harga jual harus berupa angka valid >= 0!", "Validasi", JOptionPane.WARNING_MESSAGE);
                return;
            }

            BigDecimal costPerUnit = BigDecimal.ZERO;
            if ("SERVICE".equals(type) && !costPerUnitField.getText().trim().isEmpty()) {
                try {
                    costPerUnit = new BigDecimal(costPerUnitField.getText().trim());
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Biaya pokok jasa harus berupa angka valid!", "Validasi", JOptionPane.WARNING_MESSAGE);
                    return;
                }
            }

            int minStock = 0;
            if ("PRODUCT".equals(type) && !minStockField.getText().trim().isEmpty()) {
                try {
                    minStock = Integer.parseInt(minStockField.getText().trim());
                } catch (Exception ex) {
                    minStock = 5;
                }
            }

            if (existingProduct == null) {
                // CREATE
                double initialStock = 0;
                BigDecimal initialCost = BigDecimal.ZERO;
                if ("PRODUCT".equals(type)) {
                    if (initialStockField != null && !initialStockField.getText().trim().isEmpty()) {
                        initialStock = Double.parseDouble(initialStockField.getText().trim());
                    }
                    if (initialCostField != null && !initialCostField.getText().trim().isEmpty()) {
                        initialCost = new BigDecimal(initialCostField.getText().trim());
                    }
                }

                Product p = new Product(null, name, category, type, unit, sellingPrice, costPerUnit, minStock, true);
                productService.addProduct(p, initialStock, initialCost, null);
            } else {
                // UPDATE
                existingProduct.setName(name);
                existingProduct.setCategory(category);
                existingProduct.setUnit(unit);
                existingProduct.setCostPerUnit(costPerUnit);
                existingProduct.setMinStock(minStock);
                productService.updateProduct(existingProduct, sellingPrice, "Update via GUI");
            }

            this.saved = true;
            dispose();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Gagal menyimpan produk: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public boolean isSaved() {
        return saved;
    }
}
