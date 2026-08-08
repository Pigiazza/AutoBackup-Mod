package com.autobackup.client;

import net.minecraft.client.KeyMapping;

/**
 * Costruisce il {@link KeyMapping} della mod. Variante per le versioni che hanno
 * {@code KeyMapping.Category} (enum introdotta di recente): la gemella in
 * {@code versioned/keycategory-no} usa ancora la vecchia chiave di traduzione stringa.
 */
public final class KeyMappingFactory {
    private KeyMappingFactory() {
    }

    public static KeyMapping openBackups() {
        return new KeyMapping("key.autobackup.open_backups", -1, KeyMapping.Category.MISC);
    }
}
