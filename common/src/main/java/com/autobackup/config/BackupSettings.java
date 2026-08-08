package com.autobackup.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import com.autobackup.platform.Platform;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Impostazioni del backup automatico, persistite in {@code config/autobackup.json}. */
public class BackupSettings {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static volatile BackupSettings instance;

    /**
     * Risolto a ogni chiamata invece che in un campo statico: il {@link Platform} viene
     * fornito dal mod loader e non e' detto sia gia' pronto quando questa classe viene caricata.
     */
    private static Path file() {
        return Platform.get().configDir().resolve("autobackup.json");
    }

    public volatile boolean autoBackupEnabled = true;
    public volatile int intervalMinutes = 30;
    public volatile int maxBackups = 10;
    public volatile boolean backupOnWorldExit = true;
    /** I backup creati a mano col bottone "+" sono esclusi dalla pulizia automatica. */
    public volatile boolean keepManualBackups = true;

    /** Letta dal thread dei tick del server e scritta dal render thread (Impostazioni): i campi sono volatile apposta. */
    public static BackupSettings get() {
        BackupSettings result = instance;
        if (result == null) {
            synchronized (BackupSettings.class) {
                result = instance;
                if (result == null) {
                    instance = result = load();
                }
            }
        }
        return result;
    }

    private static BackupSettings load() {
        try {
            Path file = file();
            if (Files.exists(file)) {
                BackupSettings loaded;
                try (java.io.Reader reader = Files.newBufferedReader(file, java.nio.charset.StandardCharsets.UTF_8)) {
                    loaded = GSON.fromJson(reader, BackupSettings.class);
                }
                if (loaded != null) return loaded;
            }
        } catch (IOException | JsonSyntaxException e) {
            // config illeggibile o corrotta: si riparte dai valori di default
        }
        return new BackupSettings();
    }

    public void resetToDefaults() {
        BackupSettings defaults = new BackupSettings();
        this.autoBackupEnabled = defaults.autoBackupEnabled;
        this.intervalMinutes = defaults.intervalMinutes;
        this.maxBackups = defaults.maxBackups;
        this.backupOnWorldExit = defaults.backupOnWorldExit;
        this.keepManualBackups = defaults.keepManualBackups;
        save();
    }

    public void save() {
        try {
            Path file = file();
            Files.createDirectories(file.getParent());
            try (java.io.Writer writer = Files.newBufferedWriter(file, java.nio.charset.StandardCharsets.UTF_8)) {
                GSON.toJson(this, writer);
            }
        } catch (IOException e) {
            // salvataggio impostazioni non riuscito: ignorato
        }
    }
}
