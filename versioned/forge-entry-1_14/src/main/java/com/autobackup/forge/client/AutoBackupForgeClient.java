package com.autobackup.forge.client;

import com.autobackup.client.BackupsScreen;
import com.autobackup.client.KeyMappingFactory;
import com.autobackup.client.ScreenHooks;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;

/**
 * Lato client Forge: keybind e bottoni nelle schermate vanilla.
 *
 * <p>Variante "ancient": {@code TickEvent.ClientTickEvent} non ha ancora le nested
 * class {@code Pre}/{@code Post}, va filtrato con {@code event.phase}. Per il resto
 * stesso pattern di {@code forge-entry-classic}.
 */
public final class AutoBackupForgeClient {

    private static final KeyMapping OPEN_BACKUPS_KEY = KeyMappingFactory.openBackups();

    private AutoBackupForgeClient() {
    }

    /** Chiamato dal costruttore {@code @Mod} solo quando si e' sul client. */
    public static void init() {
        ClientRegistry.registerKeyBinding(OPEN_BACKUPS_KEY);
        MinecraftForge.EVENT_BUS.register(new GameBus());
    }

    /** Istanza registrata sul game bus: {@code @SubscribeEvent} classico richiede metodi non statici su un'istanza registrata. */
    public static final class GameBus {
        @SubscribeEvent
        public void onScreenInit(GuiScreenEvent.InitGuiEvent.Post event) {
            ScreenHooks.onScreenInit(event.getGui(), event::addWidget);
        }

        @SubscribeEvent
        public void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft client = Minecraft.getInstance();
            while (OPEN_BACKUPS_KEY.consumeClick()) {
                if (client.screen == null) {
                    MinecraftServer server = client.getSingleplayerServer();
                    String currentWorld = server != null ? com.autobackup.WorldNameCompat.get(server) : null;
                    client.setScreen(new BackupsScreen(null, currentWorld));
                }
            }
        }
    }
}
