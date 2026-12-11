package com.tegarcopyflow.test;

import com.tegarcopyflow.service.ReportService;
import java.io.File;

public class GenerateSamplePdf {
    public static void main(String[] args) {
        try {
            ReportService rs = new ReportService();
            File out = new File("Laporan_Keuangan_Sample.pdf");
            rs.exportReportToPdf(out, rs.generateReport("monthly", null, null), null);
            System.out.println("BERHASIL: Laporan PDF sampel telah dibuat di: " + out.getAbsolutePath() + " (Ukuran: " + out.length() + " bytes)");

            File outXls = new File("Laporan_Keuangan_Sample.xls");
            rs.exportReportToExcel(outXls, rs.generateReport("monthly", null, null), null);
            System.out.println("BERHASIL: Laporan Excel sampel telah dibuat di: " + outXls.getAbsolutePath() + " (Ukuran: " + outXls.length() + " bytes)");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
