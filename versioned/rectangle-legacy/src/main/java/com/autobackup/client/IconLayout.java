package com.autobackup.client;

import net.minecraft.client.gui.components.AbstractWidget;

/**
 * Variante per le versioni dove {@code AbstractWidget} non ha ancora
 * {@code setRectangle}: si ricompone la stessa cosa coi setter singoli.
 */
final class IconLayout {
    private IconLayout() {
    }

    static void place(AbstractWidget widget, int size, int x, int y) {
        widget.setX(x);
        widget.setY(y);
        widget.setWidth(size);
        // Prima di 1.20.2 non esiste setHeight; i nostri icon button nascono gia'
        // quadrati della misura corretta, quindi qui basta fissare larghezza/posizione.
    }
}
