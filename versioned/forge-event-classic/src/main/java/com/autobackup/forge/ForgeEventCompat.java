package com.autobackup.forge;

import net.minecraft.server.MinecraftServer;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import java.util.function.Consumer;

/** Variante gemella di {@code forge-event-modern}: vedi quella per la spiegazione. */
public final class ForgeEventCompat {
    private ForgeEventCompat() {
    }

    public static MinecraftServer server(TickEvent.ServerTickEvent.Post event) {
        return event.getServer();
    }

    public static void onRegisterKeyMappings(Consumer<RegisterKeyMappingsEvent> handler) {
        RegisterKeyMappingsEvent.getBus(FMLJavaModLoadingContext.get().getModBusGroup())
                .addListener(handler::accept);
    }
}
