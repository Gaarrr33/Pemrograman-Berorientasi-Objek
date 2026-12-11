package com.tegarcopyflow.test;

import com.tegarcopyflow.service.ReportService;
import com.tegarcopyflow.ui.ReportsView;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

public class TestRenderCharts {
    public static void main(String[] args) throws Exception {
        ReportService rs = new ReportService();
        ReportService.FullReportData rep = rs.generateReport("custom", "2026-10-01", "2026-11-30");
        
        ReportsView.DailyTrendChart c1 = new ReportsView.DailyTrendChart(rep.dailyStats);
        c1.setSize(480, 260);
        BufferedImage img1 = new BufferedImage(480, 260, BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g1 = img1.createGraphics();
        c1.paint(g1);
        g1.dispose();
        ImageIO.write(img1, "png", new File("chart_trend.png"));

        ReportsView.ExpenseCategoryChart c2 = new ReportsView.ExpenseCategoryChart(rep.expensesByCategory, rep.summary.getPengeluaran(), "batang");
        c2.setSize(480, 260);
        BufferedImage img2 = new BufferedImage(480, 260, BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g2 = img2.createGraphics();
        c2.paint(g2);
        g2.dispose();
        ImageIO.write(img2, "png", new File("chart_expenses.png"));

        ReportsView.ExpenseCategoryChart c3 = new ReportsView.ExpenseCategoryChart(rep.expensesByCategory, rep.summary.getPengeluaran(), "rincian");
        c3.setSize(480, 260);
        BufferedImage img3 = new BufferedImage(480, 260, BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g3 = img3.createGraphics();
        c3.paint(g3);
        g3.dispose();
        ImageIO.write(img3, "png", new File("chart_expenses_rincian.png"));

        System.out.println("CHARTS RENDERED SUCCESSFULLY!");
    }
}
