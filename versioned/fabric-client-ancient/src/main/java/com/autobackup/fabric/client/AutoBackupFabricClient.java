package com.autobackup.fabric.client;

import com.autobackup.client.BackupsScreen;
import com.autobackup.client.KeyMappingFactory;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.event.client.ClientTickCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import java.util.Arrays;
import com.autobackup.fabric.mixin.OptionsAccessor;

public final class AutoBackupFabricClient implements ClientModInitializer {
    private static final KeyMapping OPEN_BACKUPS_KEY = KeyMappingFactory.openBackups();
    @Override public void onInitializeClient() {
        registerKeyBinding(Minecraft.getInstance());
        ClientTickCallback.EVENT.register(client -> {
            while (OPEN_BACKUPS_KEY.consumeClick()) {
                if (client.screen == null) {
                    MinecraftServer server = client.getSingleplayerServer();
                    String world = server != null ? com.autobackup.WorldNameCompat.get(server) : null;
                    client.setScreen(new BackupsScreen(null, world));
                }
            }
        });
    }

    private static void registerKeyBinding(Minecraft minecraft) {
        KeyMapping[] mappings = Arrays.copyOf(minecraft.options.keyMappings,
                minecraft.options.keyMappings.length + 1);
        mappings[mappings.length - 1] = OPEN_BACKUPS_KEY;
        ((OptionsAccessor) minecraft.options).autobackup$setKeyMappings(mappings);
    }
}
