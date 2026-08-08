package com.autobackup.client;

import net.minecraft.client.KeyMapping;

/**
 * Variante di {@code KeyMappingFactory} per le versioni precedenti a {@code KeyMapping.Category}
 * (enum non ancora esistente): usa la vecchia firma a chiave di traduzione stringa.
 * Vedi {@code versioned/keycategory-yes} per la variante gemella.
 */
public final class KeyMappingFactory {
    private KeyMappingFactory() {
    }

    public static KeyMapping openBackups() {
        return new KeyMapping("key.autobackup.open_backups", -1, "key.categories.misc");
    }
}
