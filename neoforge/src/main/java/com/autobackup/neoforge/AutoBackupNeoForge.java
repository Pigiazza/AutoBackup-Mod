package com.autobackup.neoforge;

import com.autobackup.AutoBackupCore;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Entrypoint NeoForge: registra gli eventi di gioco e li inoltra al core condiviso. */
@Mod(AutoBackupCore.MOD_ID)
public class AutoBackupNeoForge {

    public AutoBackupNeoForge() {
        AutoBackupCore.LOGGER.info("Auto Backup inizializzato (NeoForge)");
    }

    @EventBusSubscriber(modid = AutoBackupCore.MOD_ID)
    public static final class GameEvents {

        private GameEvents() {
        }

        @SubscribeEvent
        public static void onServerTick(ServerTickEvent.Post event) {
            AutoBackupCore.onServerTick(event.getServer());
        }

        @SubscribeEvent
        public static void onServerStopping(ServerStoppingEvent event) {
            AutoBackupCore.onServerStopping(event.getServer());
        }
    }
}
