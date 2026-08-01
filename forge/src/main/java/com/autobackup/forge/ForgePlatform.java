package com.autobackup.forge;

import com.autobackup.platform.Platform;
import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.file.Path;

/** Implementazione {@link Platform} per Forge, registrata via META-INF/services. */
public final class ForgePlatform implements Platform {

    @Override
    public Path gameDir() {
        return FMLPaths.GAMEDIR.get();
    }

    @Override
    public Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }
}
