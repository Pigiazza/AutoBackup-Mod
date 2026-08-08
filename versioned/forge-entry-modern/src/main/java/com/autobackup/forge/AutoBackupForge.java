package com.autobackup.forge;

import com.autobackup.AutoBackupCore;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Entrypoint Forge: registra gli eventi di gioco e li inoltra al core condiviso.
 *
 * <p>Ogni evento espone un campo statico {@code BUS} su cui si aggiunge il listener, e
 * i tick sono classi annidate {@code Pre}/{@code Post} invece del vecchio
 * {@code TickEvent.Phase}. L'accesso al server da {@code ServerTickEvent.Post} e' via
 * {@link ForgeEventCompat#server}: la firma di quell'accessor (record {@code server()}
 * contro il vecchio getter {@code getServer()}) cambia tra Forge 59.x (1.21.9) e 58.x
 * (1.21.8), vedi {@code versioned/forge-event-modern}/{@code -classic}.
 */
@Mod(AutoBackupCore.MOD_ID)
public class AutoBackupForge {

    public AutoBackupForge() {
        AutoBackupCore.LOGGER.info("Auto Backup inizializzato (Forge)");
        TickEvent.ServerTickEvent.Post.BUS.addListener(
                event -> AutoBackupCore.onServerTick(ForgeEventCompat.server(event)));
        ServerStoppingEvent.BUS.addListener(
                event -> AutoBackupCore.onServerStopping(event.getServer()));

        // @Mod su Forge non ha l'attributo dist: il lato client va isolato a runtime,
        // altrimenti le classi client verrebbero caricate anche sul server dedicato.
        if (FMLEnvironment.dist == Dist.CLIENT) {
            com.autobackup.forge.client.AutoBackupForgeClient.init();
        }
    }
}
