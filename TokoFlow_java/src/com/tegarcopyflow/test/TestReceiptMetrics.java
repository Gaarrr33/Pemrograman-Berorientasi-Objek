package com.tegarcopyflow.test;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

public class TestReceiptMetrics {
    public static void main(String[] args) throws Exception {
        // Test font metrics
        Font font58 = new Font("Consolas", Font.PLAIN, 13);
        Font font80 = new Font("Consolas", Font.PLAIN, 13);

        BufferedImage tmp = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = tmp.createGraphics();
        FontMetrics fm58 = g.getFontMetrics(font58);
        FontMetrics fm80 = g.getFontMetrics(font80);

        int lineW58 = fm58.stringWidth("=".repeat(32));
        int lineW80 = fm80.stringWidth("=".repeat(48));

        System.out.println("Consolas 13pt - 32 chars width: " + lineW58 + " px");
        System.out.println("Consolas 13pt - 48 chars width: " + lineW80 + " px");

        // Font 13.5 or 14 for 58mm
        Font font58_14 = new Font("Consolas", Font.PLAIN, 14);
        FontMetrics fm58_14 = g.getFontMetrics(font58_14);
        int lineW58_14 = fm58_14.stringWidth("=".repeat(32));
        System.out.println("Consolas 14pt - 32 chars width: " + lineW58_14 + " px");
        g.dispose();
    }
}

