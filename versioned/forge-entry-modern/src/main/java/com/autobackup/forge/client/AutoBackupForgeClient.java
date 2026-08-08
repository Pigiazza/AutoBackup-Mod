package com.autobackup.forge.client;

import com.autobackup.client.BackupsScreen;
import com.autobackup.client.KeyMappingFactory;
import com.autobackup.client.ScreenHooks;
import com.autobackup.client.ScreenAccess;
import com.autobackup.forge.ForgeEventCompat;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;

/** Lato client Forge: keybind e bottoni nelle schermate vanilla. */
public final class AutoBackupForgeClient {

    private static final KeyMapping OPEN_BACKUPS_KEY = KeyMappingFactory.openBackups();

    private AutoBackupForgeClient() {
    }

    /** Chiamato dal costruttore {@code @Mod} solo quando si e' sul client. */
    public static void init() {
        ForgeEventCompat.onRegisterKeyMappings(event -> event.register(OPEN_BACKUPS_KEY));

        // Sostituisce il vecchio mixin: nessun target testuale da aggiornare per versione.
        ScreenEvent.Init.Post.BUS.addListener(event ->
                ScreenHooks.onScreenInit(event.getScreen(), event::addListener));

        TickEvent.ClientTickEvent.Post.BUS.addListener(event -> {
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
}
