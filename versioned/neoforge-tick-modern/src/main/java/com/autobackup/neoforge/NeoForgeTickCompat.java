package com.autobackup.neoforge;

import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.function.Consumer;

/**
 * Compat per la registrazione dei tick sul game bus di NeoForge: da 21.x (1.21.11)
 * {@code ServerTickEvent}/{@code ClientTickEvent} vivono sotto {@code event.tick} come
 * nested class {@code Pre}/{@code Post}. Vedi {@code neoforge-tick-legacy} per la
 * fascia sotto 20.6.x (1.20.4), dove sono un'unica classe distinta dal campo
 * {@code phase}, sotto il package {@code event} diretto.
 */
public final class NeoForgeTickCompat {
    private NeoForgeTickCompat() {
    }

    public static void registerServerTick(IEventBus gameBus, Consumer<MinecraftServer> handler) {
        gameBus.addListener((ServerTickEvent.Post event) -> handler.accept(event.getServer()));
    }

    public static void registerClientTick(IEventBus gameBus, Runnable handler) {
        gameBus.addListener((ClientTickEvent.Post event) -> handler.run());
    }
}
