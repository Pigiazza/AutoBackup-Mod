package com.autobackup.forge;

import com.autobackup.AutoBackupCore;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Entrypoint Forge: registra gli eventi di gioco e li inoltra al core condiviso.
 *
 * <p>Variante "classic" (versioned/forge-entry-classic): sotto Forge 56.x (1.21.5 e
 * precedenti) gli eventi non hanno il campo statico {@code BUS} ({@code TickEvent},
 * {@code ServerStoppingEvent}, {@code ScreenEvent}, {@code RegisterKeyMappingsEvent}
 * estendono ancora la vecchia {@code Event} invece di avere {@code EventBus<T>}
 * dedicati): si torna al pattern classico {@code @SubscribeEvent} +
 * {@code MinecraftForge.EVENT_BUS.register(this)}. Verificato leggendo i sorgenti
 * Forge reali per 1.21.5, non a occhio. Vedi {@code versioned/forge-entry-modern} per
 * la fascia 1.21.6+.
 */
@Mod(AutoBackupCore.MOD_ID)
public class AutoBackupForge {

    public AutoBackupForge() {
        AutoBackupCore.LOGGER.info("Auto Backup inizializzato (Forge)");
        MinecraftForge.EVENT_BUS.register(this);

        // @Mod su Forge non ha l'attributo dist: il lato client va isolato a runtime,
        // altrimenti le classi client verrebbero caricate anche sul server dedicato.
        if (FMLEnvironment.dist == Dist.CLIENT) {
            com.autobackup.forge.client.AutoBackupForgeClient.init();
        }
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent.Post event) {
        AutoBackupCore.onServerTick(event.getServer());
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        AutoBackupCore.onServerStopping(event.getServer());
    }
}
