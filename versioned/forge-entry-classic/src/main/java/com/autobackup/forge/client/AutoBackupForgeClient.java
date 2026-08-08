package com.autobackup.forge.client;

import com.autobackup.client.BackupsScreen;
import com.autobackup.client.KeyMappingFactory;
import com.autobackup.client.ScreenHooks;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Lato client Forge: keybind e bottoni nelle schermate vanilla.
 *
 * <p>Variante "classic": {@code RegisterKeyMappingsEvent} resta sul mod event bus,
 * preso con il vecchio {@code FMLJavaModLoadingContext.get().getModEventBus()}
 * (restituisce ancora {@code IEventBus}, non il {@code BusGroup} delle versioni piu'
 * recenti); gli altri eventi sul game bus classico {@code MinecraftForge.EVENT_BUS}.
 */
public final class AutoBackupForgeClient {

    private static final KeyMapping OPEN_BACKUPS_KEY = KeyMappingFactory.openBackups();

    private AutoBackupForgeClient() {
    }

    /** Chiamato dal costruttore {@code @Mod} solo quando si e' sul client. */
    public static void init() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener(AutoBackupForgeClient::onRegisterKeyMappings);
        MinecraftForge.EVENT_BUS.register(new GameBus());
    }

    private static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(OPEN_BACKUPS_KEY);
    }

    /** Istanza registrata sul game bus: {@code @SubscribeEvent} classico richiede metodi non statici su un'istanza registrata. */
    public static final class GameBus {
        @SubscribeEvent
        public void onScreenInit(ScreenEvent.Init.Post event) {
            ScreenHooks.onScreenInit(event.getScreen(), event::addListener);
        }

        @SubscribeEvent
        public void onClientTick(TickEvent.ClientTickEvent.Post event) {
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
