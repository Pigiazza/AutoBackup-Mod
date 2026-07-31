package com.autobackup;

import com.autobackup.backup.BackupManager;
import com.autobackup.config.BackupSettings;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

public class AutoBackupMod implements ModInitializer {
    public static final String MOD_ID = "autobackup";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /** Ogni quanti tick controllare se è ora di fare un backup automatico (10 secondi). */
    private static final int CHECK_INTERVAL_TICKS = 200;

    private final Map<String, Long> lastBackupMillis = new HashMap<>();

    @Override
    public void onInitialize() {
        LOGGER.info("Auto Backup inizializzato");
        ServerTickEvents.END_SERVER_TICK.register(this::onServerTick);
        ServerLifecycleEvents.SERVER_STOPPING.register(this::onServerStopping);
    }

    private void onServerTick(MinecraftServer server) {
        if (server.getTicks() % CHECK_INTERVAL_TICKS != 0) return;

        BackupSettings settings = BackupSettings.get();
        if (!settings.autoBackupEnabled) return;

        String worldName = server.getSaveProperties().getLevelName();
        long now = System.currentTimeMillis();
        long last = lastBackupMillis.computeIfAbsent(worldName, w -> now);
        long intervalMillis = settings.intervalMinutes * 60_000L;
        if (now - last < intervalMillis) return;
        lastBackupMillis.put(worldName, now);

        server.saveAll(true, true, true);
        Thread worker = new Thread(() -> {
            try {
                BackupManager.BackupInfo info = BackupManager.createBackup(worldName);
                BackupManager.enforceMaxBackups(worldName, settings.maxBackups);
                LOGGER.info("Backup automatico creato per \"{}\" (#{})", worldName, info.number());
                if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
                    com.autobackup.client.BackupToasts.notifyBackupCreated(worldName, info.number());
                }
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
    private void onServerStopping(MinecraftServer server) {
        BackupSettings settings = BackupSettings.get();
        if (!settings.autoBackupEnabled || !settings.backupOnWorldExit) return;

        String worldName = server.getSaveProperties().getLevelName();
        try {
            server.saveAll(true, true, true);
            BackupManager.BackupInfo info = BackupManager.createBackup(worldName);
            BackupManager.enforceMaxBackups(worldName, settings.maxBackups);
            lastBackupMillis.put(worldName, System.currentTimeMillis());
            LOGGER.info("Backup di uscita creato per \"{}\" (#{})", worldName, info.number());
        } catch (Exception e) {
            LOGGER.warn("Backup di uscita fallito per \"{}\"", worldName, e);
        }
    }
}
