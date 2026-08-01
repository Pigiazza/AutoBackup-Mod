package com.autobackup.fabric;

import com.autobackup.platform.Platform;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Path;

/** Implementazione {@link Platform} per Fabric, registrata via META-INF/services. */
public final class FabricPlatform implements Platform {

    @Override
    public Path gameDir() {
        return FabricLoader.getInstance().getGameDir();
    }

    @Override
    public Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }
}
