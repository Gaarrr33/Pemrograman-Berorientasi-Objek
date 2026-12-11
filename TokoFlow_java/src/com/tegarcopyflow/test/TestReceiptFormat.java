package com.tegarcopyflow.test;

import com.tegarcopyflow.model.Sale;
import com.tegarcopyflow.model.StoreSettings;
import com.tegarcopyflow.service.SaleService;
import com.tegarcopyflow.service.SettingsService;
import com.tegarcopyflow.ui.ReceiptDialog;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.math.BigDecimal;
import java.util.List;

public class TestReceiptFormat {
    public static void main(String[] args) throws Exception {
        SaleService ss = new SaleService();
        List<Sale> sales = ss.getAllSales();
        if (sales.isEmpty()) return;
        Sale s = ss.getSaleDetail(sales.get(0).getId());
        StoreSettings settings = new SettingsService().getSettings();

        // 58mm preview
        settings.setPaperSize("58mm");
        ReceiptDialog dlg58 = new ReceiptDialog(null, s, settings, s.getTotal(), BigDecimal.ZERO);
        JPanel p58 = (JPanel) dlg58.getContentPane();
        p58.setSize(540, 680);
        layoutComponent(p58);

        BufferedImage img58 = new BufferedImage(540, 680, BufferedImage.TYPE_INT_RGB);
        Graphics2D g58 = img58.createGraphics();
        p58.paint(g58);
        g58.dispose();
        ImageIO.write(img58, "png", new File("receipt_58mm_preview.png"));

        // 80mm preview
        settings.setPaperSize("80mm");
        ReceiptDialog dlg80 = new ReceiptDialog(null, s, settings, s.getTotal(), BigDecimal.ZERO);
        JPanel p80 = (JPanel) dlg80.getContentPane();
        p80.setSize(540, 680);
        layoutComponent(p80);

        BufferedImage img80 = new BufferedImage(540, 680, BufferedImage.TYPE_INT_RGB);
        Graphics2D g80 = img80.createGraphics();
        p80.paint(g80);
        g80.dispose();
        ImageIO.write(img80, "png", new File("receipt_80mm_preview.png"));

        System.out.println("PREVIEWS GENERATED SUCCESSFULLY");
    }

    private static void layoutComponent(Component c) {
        c.doLayout();
        if (c instanceof Container) {
            for (Component child : ((Container) c).getComponents()) {
                layoutComponent(child);
            }
        }
    }
}
