package com.autobackup.fabric.client;

import com.autobackup.client.BackupsScreen;
import com.autobackup.client.KeyMappingFactory;
import com.autobackup.client.ScreenHooks;
import com.autobackup.client.ScreenAccess;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.KeyMapping;
import net.minecraft.server.MinecraftServer;

public class AutoBackupFabricClient implements ClientModInitializer {
    private static KeyMapping openBackupsKey;

    @Override
    public void onInitializeClient() {
        // Sostituisce i vecchi mixin su GameMenuScreen/SelectWorldScreen: nessun target
        // testuale da aggiornare a ogni versione di Minecraft.
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) ->
                ScreenHooks.onScreenInit(screen, widget -> Screens.getWidgets(screen).add(widget)));

        openBackupsKey = KeyMappingHelper.registerKeyMapping(KeyMappingFactory.openBackups());

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openBackupsKey.consumeClick()) {
                if (ScreenAccess.get(client) == null) {
                    MinecraftServer server = client.getSingleplayerServer();
                    String currentWorld = server != null ? com.autobackup.WorldNameCompat.get(server) : null;
                    ScreenAccess.set(client, new BackupsScreen(null, currentWorld));
                }
            }
        });
    }
}
