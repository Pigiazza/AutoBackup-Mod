package com.autobackup.neoforge;

import com.autobackup.AutoBackupCore;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

/**
 * Entrypoint NeoForge: registra gli eventi di gioco e li inoltra al core condiviso.
 *
 * <p>Registrazione puramente funzionale ({@code addListener}, niente
 * {@code @EventBusSubscriber}/{@code @SubscribeEvent}): quell'annotazione non esiste
 * ancora sotto NeoForge 20.4.x (1.20.4), mentre {@code NeoForge.EVENT_BUS.addListener}
 * e' stabile su tutte le versioni. Il lato client si costruisce a mano invece di
 * lasciare che sia {@code @Mod(dist = Dist.CLIENT)} a farlo automaticamente (nemmeno
 * quell'attributo esiste ancora sotto 20.6.x/1.20.5), vedi {@link NeoForgeEnvCompat}.
 * {@link NeoForgeTickCompat} isola la struttura di {@code ServerTickEvent}, diversa
 * tra le fasce. Stesso pattern gia' usato su Forge.
 */
@Mod(AutoBackupCore.MOD_ID)
public class AutoBackupNeoForge {

    public AutoBackupNeoForge(IEventBus modEventBus) {
        AutoBackupCore.LOGGER.info("Auto Backup inizializzato (NeoForge)");

        NeoForgeTickCompat.registerServerTick(NeoForge.EVENT_BUS, AutoBackupCore::onServerTick);
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent event) ->
                AutoBackupCore.onServerStopping(event.getServer()));

        if (NeoForgeEnvCompat.isClient()) {
            new com.autobackup.neoforge.client.AutoBackupNeoForgeClient(modEventBus);
        }
    }
}
