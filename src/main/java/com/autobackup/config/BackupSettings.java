package com.autobackup.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Impostazioni del backup automatico, persistite in {@code config/autobackup.json}. */
public class BackupSettings {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("autobackup.json");

    private static volatile BackupSettings instance;

    public volatile boolean autoBackupEnabled = true;
    public volatile int intervalMinutes = 30;
    public volatile int maxBackups = 10;
    public volatile boolean showBackupToast = true;
    public volatile boolean backupOnWorldExit = true;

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
            if (Files.exists(FILE)) {
                BackupSettings loaded = GSON.fromJson(Files.readString(FILE), BackupSettings.class);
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
        this.showBackupToast = defaults.showBackupToast;
        this.backupOnWorldExit = defaults.backupOnWorldExit;
        save();
    }

    public void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(this));
        } catch (IOException e) {
            // salvataggio impostazioni non riuscito: ignorato
        }
    }
}
