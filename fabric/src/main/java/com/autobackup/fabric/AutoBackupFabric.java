package com.autobackup.fabric;

import com.autobackup.AutoBackupCore;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

/** Entrypoint comune Fabric: registra gli eventi e li inoltra al core condiviso. */
public class AutoBackupFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        AutoBackupCore.LOGGER.info("Auto Backup inizializzato (Fabric)");
        ServerTickEvents.END_SERVER_TICK.register(AutoBackupCore::onServerTick);
        ServerLifecycleEvents.SERVER_STOPPING.register(AutoBackupCore::onServerStopping);
    }
}
