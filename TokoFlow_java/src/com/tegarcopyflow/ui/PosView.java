package com.tegarcopyflow.ui;

import com.tegarcopyflow.model.CartItem;
import com.tegarcopyflow.model.Product;
import com.tegarcopyflow.model.Sale;
import com.tegarcopyflow.service.ProductService;
import com.tegarcopyflow.service.SaleService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

public class PosView extends JPanel {
    private final MainFrame mainFrame;
    private final ProductService productService;
    private final SaleService saleService;

    private List<Product> allProducts = new ArrayList<>();
    private final List<CartItem> cart = new ArrayList<>();

    private String selectedCategory = "ALL";
    private JTextField searchField;
    private JPanel catalogGridPanel;

    private DefaultTableModel cartTableModel;
    private JTable cartTable;
    private JLabel totalItemsLabel;
    private JLabel totalBillLabel;
    private JRadioButton radioCash;
    private JRadioButton radioQris;
    private JRadioButton radioTransfer;
    private JTextField cashReceivedField;
    private JLabel changeDisplayLabel;
    private JTextField notesField;
    private JPanel cashSectionPanel;

    public PosView(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
        this.productService = new ProductService();
        this.saleService = new SaleService();

        initUI();
    }

    private void initUI() {
        setLayout(new BorderLayout());
        setBackground(UITheme.COLOR_BG);

        // Split Layout: Left Catalog (60%), Right Cart (40%)
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setResizeWeight(0.62);
        splitPane.setBorder(null);
        splitPane.setDividerSize(6);

        // Left: Catalog
        JPanel leftPanel = new JPanel(new BorderLayout(0, 12));
        leftPanel.setBackground(UITheme.COLOR_BG);
        leftPanel.setBorder(new EmptyBorder(16, 20, 16, 10));

        // Search & Category Filters
        JPanel filterHeader = new JPanel(new BorderLayout(0, 8));
        filterHeader.setBackground(UITheme.COLOR_BG);

        searchField = new JTextField();
        searchField.setFont(UITheme.FONT_REGULAR);
        searchField.setPreferredSize(new Dimension(300, 38));
        searchField.putClientProperty("JTextField.placeholderText", "🔍 Cari nama barang atau jasa fotokopi/print...");
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { filterCatalog(); }
            public void removeUpdate(DocumentEvent e) { filterCatalog(); }
            public void changedUpdate(DocumentEvent e) { filterCatalog(); }
        });
        filterHeader.add(searchField, BorderLayout.NORTH);

        // Category Tabs
        JPanel catTabsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        catTabsPanel.setBackground(UITheme.COLOR_BG);
        String[] cats = { "ALL", "Fotokopi", "Print", "Kertas", "Buku", "Finishing", "Alat Tulis" };
        String[] catLabels = { "Semua", "Fotokopi", "Print", "Kertas", "Buku", "Jilid & Finishing", "Alat Tulis" };

        ButtonGroup catGroup = new ButtonGroup();
        for (int i = 0; i < cats.length; i++) {
            final String cat = cats[i];
            JToggleButton btn = new JToggleButton(catLabels[i]);
            btn.setFont(UITheme.FONT_SMALL_BOLD);
            btn.setFocusPainted(false);
            if ("ALL".equals(cat)) btn.setSelected(true);
            btn.addActionListener(e -> {
                selectedCategory = cat;
                filterCatalog();
            });
            catGroup.add(btn);
            catTabsPanel.add(btn);
        }
        filterHeader.add(catTabsPanel, BorderLayout.SOUTH);
        leftPanel.add(filterHeader, BorderLayout.NORTH);

        // Catalog Grid (inside ScrollPane)
        catalogGridPanel = new JPanel(new GridLayout(0, 3, 10, 10));
        catalogGridPanel.setBackground(UITheme.COLOR_BG);

        JScrollPane catalogScroll = new JScrollPane(catalogGridPanel);
        catalogScroll.setBorder(null);
        catalogScroll.getVerticalScrollBar().setUnitIncrement(16);
        leftPanel.add(catalogScroll, BorderLayout.CENTER);

        splitPane.setLeftComponent(leftPanel);

        // Right: Cart & Checkout
        JPanel rightPanel = new JPanel(new BorderLayout(0, 10));
        rightPanel.setBackground(Color.WHITE);
        rightPanel.setBorder(new EmptyBorder(16, 16, 16, 16));

        // Cart Header
        JPanel cartHeader = new JPanel(new BorderLayout());
        cartHeader.setBackground(Color.WHITE);
        JLabel cartTitle = new JLabel("🛒 Keranjang Belanja");
        cartTitle.setFont(UITheme.FONT_TITLE);

        JButton clearBtn = new JButton("Kosongkan");
        clearBtn.setFont(UITheme.FONT_SMALL_BOLD);
        clearBtn.setForeground(UITheme.COLOR_DANGER);
        clearBtn.setContentAreaFilled(false);
        clearBtn.setBorderPainted(false);
        clearBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        clearBtn.addActionListener(e -> clearCart());

        cartHeader.add(cartTitle, BorderLayout.WEST);
        cartHeader.add(clearBtn, BorderLayout.EAST);
        rightPanel.add(cartHeader, BorderLayout.NORTH);

        // Cart Items Table
        String[] cartCols = { "Produk", "Harga", "Qty", "Subtotal", "" };
        cartTableModel = new DefaultTableModel(cartCols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) { return col == 2 || col == 4; }
        };
        cartTable = new JTable(cartTableModel);
        UITheme.styleTable(cartTable);
        cartTable.setRowHeight(34);
        cartTable.getColumnModel().getColumn(0).setPreferredWidth(140);
        cartTable.getColumnModel().getColumn(1).setPreferredWidth(75);
        cartTable.getColumnModel().getColumn(2).setPreferredWidth(50);
        cartTable.getColumnModel().getColumn(3).setPreferredWidth(80);
        cartTable.getColumnModel().getColumn(4).setPreferredWidth(35);

        // Table Delete Button Column
        cartTable.getColumnModel().getColumn(4).setCellRenderer((table, value, isSelected, hasFocus, row, column) -> {
            JButton btn = new JButton("✕");
            btn.setFont(UITheme.FONT_SMALL_BOLD);
            btn.setForeground(UITheme.COLOR_DANGER);
            btn.setMargin(new Insets(0, 0, 0, 0));
            return btn;
        });

        cartTable.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                int row = cartTable.rowAtPoint(e.getPoint());
                int col = cartTable.columnAtPoint(e.getPoint());
                if (row >= 0 && col == 4) {
                    cart.remove(row);
                    updateCartUI();
                }
            }
        });

        cartTableModel.addTableModelListener(e -> {
            if (e.getType() == javax.swing.event.TableModelEvent.UPDATE && e.getColumn() == 2) {
                int row = e.getFirstRow();
                try {
                    double newQty = Double.parseDouble(cartTableModel.getValueAt(row, 2).toString());
                    if (newQty <= 0) {
                        cart.remove(row);
                    } else {
                        cart.get(row).setQuantity(newQty);
                    }
                } catch (Exception ignored) {}
                updateCartUI();
            }
        });

        JScrollPane cartScroll = new JScrollPane(cartTable);
        cartScroll.setBorder(BorderFactory.createLineBorder(UITheme.COLOR_BORDER, 1));
        rightPanel.add(cartScroll, BorderLayout.CENTER);

        // Cart Bottom: Totals, Payment Method, Cash Input, Checkout Button
        JPanel bottomCheckoutPanel = new JPanel();
        bottomCheckoutPanel.setLayout(new BoxLayout(bottomCheckoutPanel, BoxLayout.Y_AXIS));
        bottomCheckoutPanel.setBackground(Color.WHITE);
        bottomCheckoutPanel.setBorder(new EmptyBorder(10, 0, 0, 0));

        // Line 1: Summary lines
        JPanel totalItemsRow = new JPanel(new BorderLayout());
        totalItemsRow.setBackground(Color.WHITE);
        totalItemsRow.add(new JLabel("Total Item:"), BorderLayout.WEST);
        totalItemsLabel = new JLabel("0 item");
        totalItemsLabel.setFont(UITheme.FONT_BOLD);
        totalItemsRow.add(totalItemsLabel, BorderLayout.EAST);
        bottomCheckoutPanel.add(totalItemsRow);
        bottomCheckoutPanel.add(Box.createVerticalStrut(4));

        JPanel totalBillRow = new JPanel(new BorderLayout());
        totalBillRow.setBackground(Color.WHITE);
        JLabel billLbl = new JLabel("Total Tagihan:");
        billLbl.setFont(UITheme.FONT_TITLE);
        totalBillLabel = new JLabel("Rp 0");
        totalBillLabel.setFont(UITheme.FONT_TITLE_LARGE);
        totalBillLabel.setForeground(UITheme.COLOR_PRIMARY);
        totalBillRow.add(billLbl, BorderLayout.WEST);
        totalBillRow.add(totalBillLabel, BorderLayout.EAST);
        bottomCheckoutPanel.add(totalBillRow);
        bottomCheckoutPanel.add(Box.createVerticalStrut(10));

        // Line 2: Payment Method Radios
        JPanel payMethodPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        payMethodPanel.setBackground(Color.WHITE);
        radioCash = new JRadioButton("💵 Tunai", true);
        radioQris = new JRadioButton("📱 QRIS");
        radioTransfer = new JRadioButton("🏦 Transfer");
        radioCash.setFont(UITheme.FONT_BOLD);
        radioQris.setFont(UITheme.FONT_BOLD);
        radioTransfer.setFont(UITheme.FONT_BOLD);
        radioCash.setBackground(Color.WHITE);
        radioQris.setBackground(Color.WHITE);
        radioTransfer.setBackground(Color.WHITE);

        ButtonGroup payGroup = new ButtonGroup();
        payGroup.add(radioCash);
        payGroup.add(radioQris);
        payGroup.add(radioTransfer);
        payMethodPanel.add(radioCash);
        payMethodPanel.add(radioQris);
        payMethodPanel.add(radioTransfer);
        bottomCheckoutPanel.add(payMethodPanel);
        bottomCheckoutPanel.add(Box.createVerticalStrut(8));

        // Line 3: Cash Received & Change (only active for Cash)
        cashSectionPanel = new JPanel();
        cashSectionPanel.setLayout(new BoxLayout(cashSectionPanel, BoxLayout.Y_AXIS));
        cashSectionPanel.setBackground(new Color(248, 250, 252));
        cashSectionPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.COLOR_BORDER, 1),
                new EmptyBorder(8, 10, 8, 10)
        ));

        JPanel cashInputRow = new JPanel(new BorderLayout(8, 0));
        cashInputRow.setBackground(new Color(248, 250, 252));
        cashInputRow.add(new JLabel("Uang Diterima (Rp):"), BorderLayout.WEST);
        cashReceivedField = new JTextField();
        cashReceivedField.setFont(UITheme.FONT_BOLD);
        cashReceivedField.setHorizontalAlignment(JTextField.RIGHT);
        cashReceivedField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { calculateChange(); }
            public void removeUpdate(DocumentEvent e) { calculateChange(); }
            public void changedUpdate(DocumentEvent e) { calculateChange(); }
        });
        cashInputRow.add(cashReceivedField, BorderLayout.CENTER);
        cashSectionPanel.add(cashInputRow);
        cashSectionPanel.add(Box.createVerticalStrut(6));

        // Quick Cash Buttons
        JPanel quickCashRow = new JPanel(new GridLayout(1, 5, 4, 0));
        quickCashRow.setBackground(new Color(248, 250, 252));
        quickCashRow.add(createQuickCashBtn("Pas", -1));
        quickCashRow.add(createQuickCashBtn("10k", 10000));
        quickCashRow.add(createQuickCashBtn("20k", 20000));
        quickCashRow.add(createQuickCashBtn("50k", 50000));
        quickCashRow.add(createQuickCashBtn("100k", 10000));
        cashSectionPanel.add(quickCashRow);
        cashSectionPanel.add(Box.createVerticalStrut(6));

        JPanel changeRow = new JPanel(new BorderLayout());
        changeRow.setBackground(new Color(248, 250, 252));
        changeRow.add(new JLabel("Kembalian:"), BorderLayout.WEST);
        changeDisplayLabel = new JLabel("Rp 0");
        changeDisplayLabel.setFont(UITheme.FONT_TITLE);
        changeDisplayLabel.setForeground(UITheme.COLOR_SUCCESS);
        changeRow.add(changeDisplayLabel, BorderLayout.EAST);
        cashSectionPanel.add(changeRow);

        bottomCheckoutPanel.add(cashSectionPanel);
        bottomCheckoutPanel.add(Box.createVerticalStrut(8));

        // Toggle cash section visibility
        radioCash.addActionListener(e -> updatePaymentVisibility());
        radioQris.addActionListener(e -> updatePaymentVisibility());
        radioTransfer.addActionListener(e -> updatePaymentVisibility());

        // Notes
        notesField = new JTextField();
        notesField.setFont(UITheme.FONT_REGULAR);
        notesField.putClientProperty("JTextField.placeholderText", "Catatan transaksi (opsional, misal: Nama Pemesan)");
        bottomCheckoutPanel.add(notesField);
        bottomCheckoutPanel.add(Box.createVerticalStrut(10));

        // Checkout Button
        JButton checkoutBtn = UITheme.createSuccessButton("✓ Selesaikan Transaksi & Cetak Struk");
        checkoutBtn.setFont(new Font("Segoe UI", Font.BOLD, 15));
        checkoutBtn.setPreferredSize(new Dimension(Integer.MAX_VALUE, 44));
        checkoutBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        checkoutBtn.addActionListener(e -> processCheckout());
        bottomCheckoutPanel.add(checkoutBtn);

        rightPanel.add(bottomCheckoutPanel, BorderLayout.SOUTH);

        splitPane.setRightComponent(rightPanel);
        add(splitPane, BorderLayout.CENTER);
    }

    private JButton createQuickCashBtn(String text, double val) {
        JButton btn = new JButton(text);
        btn.setFont(UITheme.FONT_SMALL_BOLD);
        btn.setMargin(new Insets(2, 2, 2, 2));
        btn.setFocusPainted(false);
        btn.addActionListener(e -> {
            if (val == -1) {
                // Uang pas
                BigDecimal total = calculateCartTotal();
                cashReceivedField.setText(String.format("%.0f", total.doubleValue()));
            } else {
                cashReceivedField.setText(String.format("%.0f", val));
            }
        });
        return btn;
    }

    private void updatePaymentVisibility() {
        cashSectionPanel.setVisible(radioCash.isSelected());
        revalidate();
        repaint();
    }

    public void refreshData() {
        this.allProducts = productService.getAllProducts(false);
        filterCatalog();
    }

    private void filterCatalog() {
        catalogGridPanel.removeAll();
        String query = searchField.getText().toLowerCase().trim();

        for (Product p : allProducts) {
            // Category check
            if (!"ALL".equals(selectedCategory) && !p.getCategory().equalsIgnoreCase(selectedCategory)) {
                continue;
            }
            // Query check
            if (!query.isEmpty() && !p.getName().toLowerCase().contains(query) && !p.getCategory().toLowerCase().contains(query)) {
                continue;
            }
            catalogGridPanel.add(createProductCard(p));
        }

        catalogGridPanel.revalidate();
        catalogGridPanel.repaint();
    }

    private JPanel createProductCard(Product p) {
        JPanel card = new JPanel(new BorderLayout(0, 6));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.COLOR_BORDER, 1),
                new EmptyBorder(10, 10, 10, 10)
        ));
        card.setCursor(new Cursor(Cursor.HAND_CURSOR));

        // Top tag (category & stock status)
        JPanel topTag = new JPanel(new BorderLayout());
        topTag.setBackground(Color.WHITE);

        JLabel catLbl = new JLabel(p.getCategory());
        catLbl.setFont(UITheme.FONT_SMALL_BOLD);
        catLbl.setForeground(UITheme.COLOR_TEXT_MUTED);

        JLabel statusLbl = new JLabel();
        statusLbl.setFont(UITheme.FONT_SMALL_BOLD);
        if (p.isService()) {
            statusLbl.setText("⚡ Jasa");
            statusLbl.setForeground(UITheme.COLOR_PRIMARY);
        } else if ("HABIS".equals(p.getStockStatus())) {
            statusLbl.setText("Habis");
            statusLbl.setForeground(UITheme.COLOR_DANGER);
        } else {
            statusLbl.setText("Stok: " + String.format("%.0f", p.getStock()));
            statusLbl.setForeground("MENIPIS".equals(p.getStockStatus()) ? UITheme.COLOR_WARNING : UITheme.COLOR_SUCCESS);
        }

        topTag.add(catLbl, BorderLayout.WEST);
        topTag.add(statusLbl, BorderLayout.EAST);
        card.add(topTag, BorderLayout.NORTH);

        // Center: Name
        JLabel nameLbl = new JLabel("<html><b>" + p.getName() + "</b></html>");
        nameLbl.setFont(UITheme.FONT_REGULAR);
        card.add(nameLbl, BorderLayout.CENTER);

        // Bottom: Price & Add
        JPanel bottomRow = new JPanel(new BorderLayout());
        bottomRow.setBackground(Color.WHITE);

        JLabel priceLbl = new JLabel(UITheme.formatRupiah(p.getSellingPrice()));
        priceLbl.setFont(UITheme.FONT_BOLD);
        priceLbl.setForeground(UITheme.COLOR_PRIMARY);

        JLabel unitLbl = new JLabel("/ " + p.getUnit());
        unitLbl.setFont(UITheme.FONT_SMALL);
        unitLbl.setForeground(UITheme.COLOR_TEXT_MUTED);

        bottomRow.add(priceLbl, BorderLayout.WEST);
        bottomRow.add(unitLbl, BorderLayout.EAST);
        card.add(bottomRow, BorderLayout.SOUTH);

        card.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                addToCart(p);
            }
        });

        return card;
    }

    private void addToCart(Product p) {
        if (p.isProduct() && p.getStock() <= 0) {
            JOptionPane.showMessageDialog(this, "Stok produk \"" + p.getName() + "\" sudah habis!", "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Check if already in cart
        for (CartItem item : cart) {
            if (item.getProduct().getId().equals(p.getId())) {
                if (p.isProduct() && item.getQuantity() + 1 > p.getStock()) {
                    JOptionPane.showMessageDialog(this, "Jumlah di keranjang melebihi sisa stok (" + p.getStock() + " " + p.getUnit() + ")", "Stok Terbatas", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                item.setQuantity(item.getQuantity() + 1);
                updateCartUI();
                return;
            }
        }

        cart.add(new CartItem(p, 1));
        updateCartUI();
    }

    private void clearCart() {
        cart.clear();
        updateCartUI();
    }

    private void updateCartUI() {
        cartTableModel.setRowCount(0);
        double totalItems = 0;
        BigDecimal totalBill = BigDecimal.ZERO;

        for (CartItem it : cart) {
            cartTableModel.addRow(new Object[]{
                    it.getProduct().getName(),
                    UITheme.formatRupiah(it.getUnitPrice()),
                    String.format("%.0f", it.getQuantity()),
                    UITheme.formatRupiah(it.getSubtotal()),
                    "✕"
            });
            totalItems += it.getQuantity();
            totalBill = totalBill.add(it.getSubtotal());
        }

        totalItemsLabel.setText(String.format("%.0f item", totalItems));
        totalBillLabel.setText(UITheme.formatRupiah(totalBill));
        calculateChange();
    }

    private BigDecimal calculateCartTotal() {
        BigDecimal total = BigDecimal.ZERO;
        for (CartItem it : cart) {
            total = total.add(it.getSubtotal());
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    private void calculateChange() {
        BigDecimal total = calculateCartTotal();
        String cashStr = cashReceivedField.getText().trim();
        if (cashStr.isEmpty()) {
            changeDisplayLabel.setText("Rp 0");
            changeDisplayLabel.setForeground(UITheme.COLOR_SUCCESS);
            return;
        }

        try {
            BigDecimal cash = new BigDecimal(cashStr);
            BigDecimal change = cash.subtract(total);
            if (change.compareTo(BigDecimal.ZERO) < 0) {
                changeDisplayLabel.setText("Kurang " + UITheme.formatRupiah(change.abs()));
                changeDisplayLabel.setForeground(UITheme.COLOR_DANGER);
            } else {
                changeDisplayLabel.setText(UITheme.formatRupiah(change));
                changeDisplayLabel.setForeground(UITheme.COLOR_SUCCESS);
            }
        } catch (Exception e) {
            changeDisplayLabel.setText("Rp 0");
        }
    }

    private void processCheckout() {
        if (cart.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Keranjang belanja masih kosong!", "Perhatian", JOptionPane.WARNING_MESSAGE);
            return;
        }

        BigDecimal total = calculateCartTotal();
        String paymentMethod = radioCash.isSelected() ? "Cash" : radioQris.isSelected() ? "QRIS" : "Transfer";
        BigDecimal cash = BigDecimal.ZERO;
        BigDecimal change = BigDecimal.ZERO;

        if ("Cash".equals(paymentMethod)) {
            String cashStr = cashReceivedField.getText().trim();
            if (cashStr.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Masukkan jumlah uang tunai yang diterima!", "Validasi", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                cash = new BigDecimal(cashStr);
                if (cash.compareTo(total) < 0) {
                    JOptionPane.showMessageDialog(this, "Uang yang diterima kurang dari total belanja!", "Validasi", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                change = cash.subtract(total);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Nominal uang tunai tidak valid!", "Validasi", JOptionPane.WARNING_MESSAGE);
                return;
            }
        } else {
            cash = total;
            change = BigDecimal.ZERO;
        }

        try {
            Sale sale = saleService.createSale(cart, paymentMethod, notesField.getText(), null);

            // Open Receipt Dialog
            ReceiptDialog dlg = new ReceiptDialog(mainFrame, sale, mainFrame.getSettingsService().getSettings(), cash, change);
            dlg.setVisible(true);

            // Clear and reload
            clearCart();
            cashReceivedField.setText("");
            notesField.setText("");
            refreshData();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Gagal memproses transaksi: " + ex.getMessage(), "Error Transaksi", JOptionPane.ERROR_MESSAGE);
        }
    }
}
