package com.autobackup.fabric.client;

import com.autobackup.AutoBackupCore;
import com.autobackup.client.BackupToasts;
import com.autobackup.client.BackupsScreen;
import com.autobackup.client.ScreenHooks;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.KeyMapping;
import net.minecraft.server.MinecraftServer;

public class AutoBackupFabricClient implements ClientModInitializer {
    private static KeyMapping openBackupsKey;

    @Override
    public void onInitializeClient() {
        AutoBackupCore.setNotifier(BackupToasts::notifyBackupCreated);

        HudRenderCallback.EVENT.register((context, tickCounter) -> BackupToasts.render(context));

        // Sostituisce i vecchi mixin su GameMenuScreen/SelectWorldScreen: nessun target
        // testuale da aggiornare a ogni versione di Minecraft.
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) ->
                ScreenHooks.onScreenInit(screen, widget -> Screens.getButtons(screen).add(widget)));

        openBackupsKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.autobackup.open_backups", -1, KeyMapping.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openBackupsKey.consumeClick()) {
                if (client.screen == null) {
                    MinecraftServer server = client.getSingleplayerServer();
                    String currentWorld = server != null ? server.getWorldData().getLevelName() : null;
                    client.setScreen(new BackupsScreen(null, currentWorld));
                }
            }
        });
    }
}
