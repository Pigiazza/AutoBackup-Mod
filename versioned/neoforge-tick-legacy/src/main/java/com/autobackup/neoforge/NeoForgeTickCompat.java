package com.autobackup.neoforge;

import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.TickEvent;

import java.util.function.Consumer;

/** Variante gemella di {@code neoforge-tick-modern}: vedi quella per la spiegazione. */
public final class NeoForgeTickCompat {
    private NeoForgeTickCompat() {
    }

    public static void registerServerTick(IEventBus gameBus, Consumer<MinecraftServer> handler) {
        gameBus.addListener((TickEvent.ServerTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) handler.accept(event.getServer());
        });
    }

    public static void registerClientTick(IEventBus gameBus, Runnable handler) {
        gameBus.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) handler.run();
        });
    }
}
