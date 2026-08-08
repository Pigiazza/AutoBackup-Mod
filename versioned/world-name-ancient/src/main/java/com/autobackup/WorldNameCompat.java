package com.autobackup;

import net.minecraft.server.MinecraftServer;

public final class WorldNameCompat {
    private WorldNameCompat() {}
    public static String get(MinecraftServer server) {
        return server.getLevelName();
    }
}
