package com.autobackup;
import net.minecraft.server.MinecraftServer;
final class ServerSaveCompat {
    private ServerSaveCompat() {}
    static void save(MinecraftServer server) { server.saveEverything(true,true,true); }
}
