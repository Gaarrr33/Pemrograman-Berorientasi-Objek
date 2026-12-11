package com.tegarcopyflow.service;

import com.tegarcopyflow.model.StoreSettings;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

public class SettingsService {
    private static final String SETTINGS_FILE = "store_settings.properties";
    private StoreSettings currentSettings;

    public SettingsService() {
        this.currentSettings = loadSettings();
    }

    public StoreSettings getSettings() {
        return currentSettings;
    }

    public StoreSettings loadSettings() {
        Properties props = new Properties();
        File file = new File(SETTINGS_FILE);
        if (file.exists()) {
            try (InputStreamReader isr = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
                props.load(isr);
                StoreSettings s = new StoreSettings();
                s.setName(props.getProperty("store.name", s.getName()));
                s.setTagline(props.getProperty("store.tagline", s.getTagline()));
                s.setAddress(props.getProperty("store.address", s.getAddress()));
                s.setPhone(props.getProperty("store.phone", s.getPhone()));
                s.setReceiptFooter(props.getProperty("store.receiptFooter", s.getReceiptFooter()));
                s.setPaperSize(props.getProperty("store.paperSize", s.getPaperSize()));
                this.currentSettings = s;
                return s;
            } catch (Exception e) {
                System.err.println("Could not load settings file, using defaults: " + e.getMessage());
            }
        }
        this.currentSettings = new StoreSettings();
        return this.currentSettings;
    }

    public void saveSettings(StoreSettings settings) throws IOException {
        this.currentSettings = settings;
        Properties props = new Properties();
        props.setProperty("store.name", settings.getName());
        props.setProperty("store.tagline", settings.getTagline());
        props.setProperty("store.address", settings.getAddress());
        props.setProperty("store.phone", settings.getPhone());
        props.setProperty("store.receiptFooter", settings.getReceiptFooter());
        props.setProperty("store.paperSize", settings.getPaperSize());

        try (OutputStreamWriter osw = new OutputStreamWriter(new FileOutputStream(SETTINGS_FILE), StandardCharsets.UTF_8)) {
            props.store(osw, "Tegar CopyFlow Store Settings");
        }
    }
}
