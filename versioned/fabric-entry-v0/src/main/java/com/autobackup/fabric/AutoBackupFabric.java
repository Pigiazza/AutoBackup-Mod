package com.autobackup.fabric;
import com.autobackup.AutoBackupCore;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.server.ServerStopCallback;
import net.fabricmc.fabric.api.event.server.ServerTickCallback;
public final class AutoBackupFabric implements ModInitializer {
    @Override public void onInitialize() {
        AutoBackupCore.LOGGER.info("Auto Backup inizializzato (Fabric legacy)");
        ServerTickCallback.EVENT.register(AutoBackupCore::onServerTick);
        ServerStopCallback.EVENT.register(AutoBackupCore::onServerStopping);
    }
}
