package com.autobackup.neoforge;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;

/** Variante con {@code FMLEnvironment.getDist()} (metodo, non piu' campo diretto). */
final class NeoForgeEnvCompat {
    private NeoForgeEnvCompat() {
    }

    static boolean isClient() {
        return FMLEnvironment.getDist() == Dist.CLIENT;
    }
}
