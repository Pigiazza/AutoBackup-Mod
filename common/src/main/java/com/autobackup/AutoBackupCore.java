package com.autobackup;

import com.autobackup.backup.BackupManager;
import com.autobackup.config.BackupSettings;
import net.minecraft.server.MinecraftServer;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;

import java.util.HashMap;
import java.util.Map;

/**
 * Logica di backup automatico, indipendente dal mod loader.
 *
 * <p>Ogni modulo di piattaforma (fabric/forge/neoforge) si limita a registrare i propri
 * eventi e a inoltrarli qui: {@link #onServerTick} a ogni tick di fine server e
 * {@link #onServerStopping} alla chiusura del mondo. Non c'e' nessuna API di loader
 * in questa classe, cosi' la stessa identica logica gira su tutti e tre.
 */
public final class AutoBackupCore {
    public static final String MOD_ID = "autobackup";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    /** Ogni quanti tick controllare se è ora di fare un backup automatico (10 secondi). */
    private static final int CHECK_INTERVAL_TICKS = 200;

    private static final Map<String, Long> LAST_BACKUP_MILLIS = new HashMap<>();

    private AutoBackupCore() {
    }

    public static void onServerTick(MinecraftServer server) {
        if (server.getTickCount() % CHECK_INTERVAL_TICKS != 0) return;

        BackupSettings settings = BackupSettings.get();
        if (!settings.autoBackupEnabled) return;

        String worldName = WorldNameCompat.get(server);
        long now = System.currentTimeMillis();
        long last = LAST_BACKUP_MILLIS.computeIfAbsent(worldName, w -> now);
        long intervalMillis = settings.intervalMinutes * 60_000L;
        if (now - last < intervalMillis) return;
        LAST_BACKUP_MILLIS.put(worldName, now);

        ServerSaveCompat.save(server);
        Thread worker = new Thread(() -> {
            try {
                BackupManager.BackupInfo info = BackupManager.createBackup(worldName, false);
                BackupManager.enforceMaxBackups(worldName, settings.maxBackups, settings.keepManualBackups);
                LOGGER.info("Backup automatico creato per \"{}\" (#{})", worldName, info.number());
            } catch (Exception e) {
                LOGGER.warn("Backup automatico fallito per \"{}\"", worldName, e);
            }
        }, "autobackup-worker");
        worker.setDaemon(true);
        worker.start();
    }

    /**
     * Backup finale quando si esce dal mondo. Fatto in modo sincrono (blocca per un istante
     * l'uscita) apposta: se il processo si chiude subito dopo, uno zip avviato in un thread
     * separato rischierebbe di restare a metà.
     */
    public static void onServerStopping(MinecraftServer server) {
        BackupSettings settings = BackupSettings.get();
        if (!settings.autoBackupEnabled || !settings.backupOnWorldExit) return;

        String worldName = WorldNameCompat.get(server);
        try {
            ServerSaveCompat.save(server);
            BackupManager.BackupInfo info = BackupManager.createBackup(worldName, false);
            BackupManager.enforceMaxBackups(worldName, settings.maxBackups, settings.keepManualBackups);
            LAST_BACKUP_MILLIS.put(worldName, System.currentTimeMillis());
            LOGGER.info("Backup di uscita creato per \"{}\" (#{})", worldName, info.number());
        } catch (Exception e) {
            LOGGER.warn("Backup di uscita fallito per \"{}\"", worldName, e);
        }
    }
}
