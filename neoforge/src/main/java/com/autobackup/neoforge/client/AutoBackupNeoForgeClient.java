package com.autobackup.neoforge.client;

import com.autobackup.client.BackupsScreen;
import com.autobackup.client.KeyMappingFactory;
import com.autobackup.client.ScreenHooks;
import com.autobackup.client.ScreenAccess;
import com.autobackup.neoforge.NeoForgeTickCompat;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Lato client NeoForge: keybind e bottoni nelle schermate vanilla.
 *
 * <p>Costruita a mano da {@link com.autobackup.neoforge.AutoBackupNeoForge} (non piu'
 * auto-scoperta via {@code @Mod(dist = Dist.CLIENT)}: quell'attributo non esiste
 * ancora sotto NeoForge 20.6.x), che le passa l'{@link IEventBus} del mod ricevuto nel
 * proprio costruttore. Registrazione puramente funzionale, niente
 * {@code @EventBusSubscriber} (non esiste ancora sotto 20.4.x).
 */
public final class AutoBackupNeoForgeClient {

    static final KeyMapping OPEN_BACKUPS_KEY = KeyMappingFactory.openBackups();

    public AutoBackupNeoForgeClient(IEventBus modEventBus) {
        modEventBus.addListener(AutoBackupNeoForgeClient::onRegisterKeyMappings);

        // Sostituisce il vecchio mixin: nessun target testuale da aggiornare per versione.
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Init.Post event) ->
                ScreenHooks.onScreenInit(event.getScreen(), event::addListener));

        NeoForgeTickCompat.registerClientTick(NeoForge.EVENT_BUS, () -> {
            Minecraft client = Minecraft.getInstance();
            while (OPEN_BACKUPS_KEY.consumeClick()) {
                if (ScreenAccess.get(client) == null) {
                    MinecraftServer server = client.getSingleplayerServer();
                    String currentWorld = server != null ? com.autobackup.WorldNameCompat.get(server) : null;
                    ScreenAccess.set(client, new BackupsScreen(null, currentWorld));
                }
            }
        });
    }

    private static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(OPEN_BACKUPS_KEY);
    }
}
