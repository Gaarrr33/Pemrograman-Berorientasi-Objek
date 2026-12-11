package com.tegarcopyflow.ui;

import com.tegarcopyflow.model.Expense;
import com.tegarcopyflow.service.ExpenseService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ExpensesView extends JPanel {
    private final MainFrame mainFrame;
    private final ExpenseService expenseService;

    private JTextField expenseDateField;
    private JComboBox<String> categoryCombo;
    private JTextField descField;
    private JTextField amountField;
    private JTextField notesField;

    private JTextField filterStartField;
    private JTextField filterEndField;
    private JLabel totalExpenseBadge;
    private DefaultTableModel expenseTableModel;
    private JTable expenseTable;

    public ExpensesView(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
        this.expenseService = new ExpenseService();

        initUI();
    }

    private void initUI() {
        setLayout(new BorderLayout());
        setBackground(UITheme.COLOR_BG);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.X_AXIS));
        content.setBackground(UITheme.COLOR_BG);
        content.setBorder(new EmptyBorder(20, 24, 24, 24));

        // Left: Form Card (380px fixed max width)
        JPanel formCard = UITheme.createCard();
        formCard.setLayout(new BoxLayout(formCard, BoxLayout.Y_AXIS));
        formCard.setPreferredSize(new Dimension(380, 520));
        formCard.setMaximumSize(new Dimension(380, Integer.MAX_VALUE));

        JLabel fTitle = new JLabel("Catat Pengeluaran Baru");
        fTitle.setFont(UITheme.FONT_TITLE);
        JLabel fDesc = new JLabel("Biaya operasional harian / bulanan toko");
        fDesc.setFont(UITheme.FONT_SMALL);
        fDesc.setForeground(UITheme.COLOR_TEXT_MUTED);

        formCard.add(fTitle);
        formCard.add(fDesc);
        formCard.add(Box.createVerticalStrut(14));

        String today = LocalDate.now(ZoneId.of("Asia/Jakarta")).format(DateTimeFormatter.ISO_LOCAL_DATE);
        expenseDateField = new JTextField(today);
        formCard.add(createFormRow("Tanggal Pengeluaran", expenseDateField));

        categoryCombo = new JComboBox<>(new String[]{ "Listrik", "Operasional", "Gaji", "Sewa", "Perlengkapan", "Lainnya" });
        categoryCombo.setFont(UITheme.FONT_REGULAR);
        formCard.add(createFormRow("Kategori Biaya", categoryCombo));

        descField = new JTextField();
        descField.putClientProperty("JTextField.placeholderText", "Contoh: Token listrik toko 150rb");
        formCard.add(createFormRow("Deskripsi Keperluan *", descField));

        amountField = new JTextField();
        amountField.putClientProperty("JTextField.placeholderText", "Contoh: 150000");
        formCard.add(createFormRow("Nominal Biaya (Rp) *", amountField));

        notesField = new JTextField();
        notesField.putClientProperty("JTextField.placeholderText", "Nomor bukti / struk / info");
        formCard.add(createFormRow("Catatan Tambahan (Opsional)", notesField));
        formCard.add(Box.createVerticalStrut(12));

        JButton saveBtn = UITheme.createPrimaryButton("+ Simpan Pengeluaran");
        saveBtn.addActionListener(e -> handleAddExpense());
        formCard.add(saveBtn);

        content.add(formCard);
        content.add(Box.createHorizontalStrut(16));

        // Right: Table Card
        JPanel tableCard = UITheme.createCard();
        tableCard.setLayout(new BorderLayout(0, 12));

        JPanel tHeader = new JPanel(new BorderLayout());
        tHeader.setBackground(Color.WHITE);

        JPanel titleWrap = new JPanel(new BorderLayout(0, 4));
        titleWrap.setBackground(Color.WHITE);
        JLabel tTitle = new JLabel("Riwayat Pengeluaran Toko");
        tTitle.setFont(UITheme.FONT_TITLE);

        totalExpenseBadge = new JLabel("Total Terdaftar: Rp 0");
        totalExpenseBadge.setFont(UITheme.FONT_BOLD);
        totalExpenseBadge.setForeground(UITheme.COLOR_WARNING);
        titleWrap.add(tTitle, BorderLayout.NORTH);
        titleWrap.add(totalExpenseBadge, BorderLayout.SOUTH);
        tHeader.add(titleWrap, BorderLayout.WEST);

        // Date filter controls
        JPanel filterRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        filterRow.setBackground(Color.WHITE);
        filterStartField = new JTextField(10);
        filterStartField.setFont(UITheme.FONT_REGULAR);
        filterEndField = new JTextField(10);
        filterEndField.setFont(UITheme.FONT_REGULAR);

        JButton filterBtn = UITheme.createOutlineButton("Saring");
        filterBtn.addActionListener(e -> refreshData());

        JButton clearFilterBtn = UITheme.createOutlineButton("Reset");
        clearFilterBtn.addActionListener(e -> {
            filterStartField.setText("");
            filterEndField.setText("");
            refreshData();
        });

        filterRow.add(new JLabel("Periode:"));
        filterRow.add(filterStartField);
        filterRow.add(new JLabel("s/d"));
        filterRow.add(filterEndField);
        filterRow.add(filterBtn);
        filterRow.add(clearFilterBtn);
        tHeader.add(filterRow, BorderLayout.EAST);

        tableCard.add(tHeader, BorderLayout.NORTH);

        // Table
        String[] cols = { "ID", "Tanggal", "Kategori", "Deskripsi Keperluan", "Nominal (Rp)", "Catatan" };
        expenseTableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) { return false; }
        };
        expenseTable = new JTable(expenseTableModel);
        UITheme.styleTable(expenseTable);
        expenseTable.getColumnModel().getColumn(0).setPreferredWidth(35);
        expenseTable.getColumnModel().getColumn(1).setPreferredWidth(90);
        expenseTable.getColumnModel().getColumn(2).setPreferredWidth(100);
        expenseTable.getColumnModel().getColumn(3).setPreferredWidth(220);
        expenseTable.getColumnModel().getColumn(4).setPreferredWidth(110);
        expenseTable.getColumnModel().getColumn(5).setPreferredWidth(140);

        tableCard.add(new JScrollPane(expenseTable), BorderLayout.CENTER);

        // Action row below table
        JPanel tFooter = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));
        tFooter.setBackground(Color.WHITE);

        JButton deleteBtn = UITheme.createDangerButton("🗑️ Hapus Pengeluaran");
        deleteBtn.addActionListener(e -> handleDeleteExpense());
        tFooter.add(deleteBtn);

        tableCard.add(tFooter, BorderLayout.SOUTH);

        content.add(tableCard);
        add(content, BorderLayout.CENTER);
    }

    private JPanel createFormRow(String label, JComponent comp) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setBackground(Color.WHITE);
        JLabel l = new JLabel(label);
        l.setFont(UITheme.FONT_SMALL_BOLD);
        p.add(l, BorderLayout.NORTH);
        p.add(comp, BorderLayout.CENTER);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        return p;
    }

    public void refreshData() {
        String start = filterStartField.getText().trim();
        String end = filterEndField.getText().trim();
        List<Expense> list = expenseService.getExpenses(start.isEmpty() ? null : start, end.isEmpty() ? null : end);

        expenseTableModel.setRowCount(0);
        BigDecimal total = BigDecimal.ZERO;

        for (Expense e : list) {
            total = total.add(e.getAmount());
            expenseTableModel.addRow(new Object[]{
                    e.getId(),
                    e.getExpenseDate(),
                    e.getCategory(),
                    e.getDescription(),
                    UITheme.formatRupiah(e.getAmount()),
                    e.getNotes() != null ? e.getNotes() : ""
            });
        }

        totalExpenseBadge.setText("Total Pengeluaran: " + UITheme.formatRupiah(total));
    }

    private void handleAddExpense() {
        String date = expenseDateField.getText().trim();
        String cat = (String) categoryCombo.getSelectedItem();
        String desc = descField.getText().trim();
        String amtStr = amountField.getText().trim();
        String notes = notesField.getText().trim();

        if (desc.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Deskripsi keperluan wajib diisi!", "Validasi", JOptionPane.WARNING_MESSAGE);
            return;
        }

        BigDecimal amt;
        try {
            amt = new BigDecimal(amtStr);
            if (amt.compareTo(BigDecimal.ZERO) <= 0) throw new Exception();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Nominal biaya harus berupa angka valid > 0!", "Validasi", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            Expense e = new Expense(null, date, cat, desc, amt, notes.isEmpty() ? null : notes);
            expenseService.addExpense(e);
            JOptionPane.showMessageDialog(this, "Pengeluaran operasional berhasil dicatat!", "Sukses", JOptionPane.INFORMATION_MESSAGE);
            descField.setText("");
            amountField.setText("");
            notesField.setText("");
            refreshData();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Gagal mencatat pengeluaran: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleDeleteExpense() {
        int row = expenseTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih baris pengeluaran yang ingin dihapus terlebih dahulu!", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        long id = (Long) expenseTableModel.getValueAt(row, 0);
        int confirm = JOptionPane.showConfirmDialog(this, "Apakah Anda yakin ingin menghapus catatan pengeluaran ini?", "Konfirmasi", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            try {
                expenseService.deleteExpense(id);
                refreshData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Gagal menghapus: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}
