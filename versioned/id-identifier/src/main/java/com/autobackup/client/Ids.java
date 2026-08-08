package com.autobackup.client;

import net.minecraft.resources.Identifier;

/**
 * Wrapper attorno alla classe che Minecraft usa per gli identificatori di risorsa
 * ("namespace:path"). Da 1.21.11 in poi Mojang l'ha rinominata da {@code ResourceLocation}
 * a {@code Identifier}: questa e' la variante per quella fascia di versioni, selezionata
 * in build.gradle in base alla versione target. La variante gemella (stesso nome di
 * classe e metodo, tipo di ritorno diverso) e' in {@code versioned/id-resourcelocation}.
 */
final class Ids {
    private Ids() {
    }

    static Identifier of(String namespace, String path) {
        return Identifier.fromNamespaceAndPath(namespace, path);
    }
}
