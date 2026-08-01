package com.autobackup.neoforge;

import com.autobackup.platform.Platform;
import net.neoforged.fml.loading.FMLPaths;

import java.nio.file.Path;

/** Implementazione {@link Platform} per NeoForge, registrata via META-INF/services. */
public final class NeoForgePlatform implements Platform {

    @Override
    public Path gameDir() {
        return FMLPaths.GAMEDIR.get();
    }

    @Override
    public Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }
}
