package com.autobackup.forge;

import net.minecraft.server.MinecraftServer;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;

import java.util.function.Consumer;

/**
 * Compat per le due differenze reali negli eventi Forge tra 59.x (1.21.9, questa
 * variante) e 58.x (1.21.8, variante gemella in forge-event-classic): da 59.x
 * {@code RegisterKeyMappingsEvent} ha un campo statico {@code BUS} diretto (prima
 * serviva passare il {@code BusGroup} del mod a {@code getBus(...)}), e
 * {@code TickEvent.ServerTickEvent.Post} e' diventato un record con accessor
 * {@code server()} invece del vecchio getter {@code getServer()}.
 */
public final class ForgeEventCompat {
    private ForgeEventCompat() {
    }

    public static MinecraftServer server(TickEvent.ServerTickEvent.Post event) {
        return event.server();
    }

    public static void onRegisterKeyMappings(Consumer<RegisterKeyMappingsEvent> handler) {
        RegisterKeyMappingsEvent.BUS.addListener(handler::accept);
    }
}
