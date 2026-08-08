package com.autobackup.forge;

import com.autobackup.AutoBackupCore;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fmlserverevents.FMLServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fmllegacy.server.ServerLifecycleHooks;

/**
 * Entrypoint Forge: registra gli eventi di gioco e li inoltra al core condiviso.
 *
 * <p>Variante "ancient" (versioned/forge-entry-ancient): sotto Forge 49.x (1.20.2 e
 * precedenti) {@code TickEvent.ServerTickEvent}/{@code ClientTickEvent} non hanno
 * ancora le nested class {@code Pre}/{@code Post} (introdotte piu' avanti): l'evento e'
 * uno solo per entrambe le fasi, va distinto leggendo il campo {@code phase}. Stesso
 * pattern classico {@code @SubscribeEvent} di {@code forge-entry-classic} per il resto.
 * Verificato leggendo i sorgenti Forge reali per 1.20.2, non a occhio.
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
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        AutoBackupCore.onServerTick(ServerLifecycleHooks.getCurrentServer());
    }

    @SubscribeEvent
    public void onServerStopping(FMLServerStoppingEvent event) {
        AutoBackupCore.onServerStopping(event.getServer());
    }
}
