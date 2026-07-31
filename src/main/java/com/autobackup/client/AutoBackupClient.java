package com.autobackup.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.server.integrated.IntegratedServer;

public class AutoBackupClient implements ClientModInitializer {
    private static KeyBinding openBackupsKey;

    @Override
    public void onInitializeClient() {
        HudRenderCallback.EVENT.register((context, tickCounter) -> BackupToasts.render(context));

        openBackupsKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.autobackup.open_backups", -1, KeyBinding.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openBackupsKey.wasPressed()) {
                if (client.currentScreen == null) {
                    IntegratedServer server = client.getServer();
                    String currentWorld = server != null ? server.getSaveProperties().getLevelName() : null;
                    client.setScreen(new BackupsScreen(null, currentWorld));
                }
            }
        });
    }
}
