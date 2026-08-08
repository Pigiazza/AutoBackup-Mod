package com.autobackup.client;

import net.minecraft.resources.ResourceLocation;

/**
 * Variante di {@code Ids} per le versioni precedenti a 1.21.11, dove la classe si
 * chiamava ancora {@code ResourceLocation}. Vedi {@code versioned/id-identifier} per
 * la variante gemella.
 */
final class Ids {
    private Ids() {
    }

    static ResourceLocation of(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }
}
