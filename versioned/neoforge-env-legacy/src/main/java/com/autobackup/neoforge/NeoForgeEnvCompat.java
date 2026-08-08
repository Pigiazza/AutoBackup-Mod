package com.autobackup.neoforge;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;

/** Variante con {@code FMLEnvironment.dist}, campo pubblico diretto in questa fascia. */
final class NeoForgeEnvCompat {
    private NeoForgeEnvCompat() {
    }

    static boolean isClient() {
        return FMLEnvironment.dist == Dist.CLIENT;
    }
}
