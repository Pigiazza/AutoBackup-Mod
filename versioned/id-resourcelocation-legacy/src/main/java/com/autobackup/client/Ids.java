package com.autobackup.client;

import net.minecraft.resources.ResourceLocation;

/**
 * Variante di {@code Ids} per le versioni dove {@code ResourceLocation} non ha ancora
 * il factory {@code fromNamespaceAndPath} (aggiunto piu' avanti per scoraggiare l'uso
 * diretto del costruttore pubblico): qui il costruttore e' l'unica via.
 */
final class Ids {
    private Ids() {
    }

    static ResourceLocation of(String namespace, String path) {
        return new ResourceLocation(namespace, path);
    }
}
