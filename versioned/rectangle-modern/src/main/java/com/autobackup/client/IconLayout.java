package com.autobackup.client;

import net.minecraft.client.gui.components.AbstractWidget;

/** Variante con {@code AbstractWidget.setRectangle}, disponibile da questa fascia in su. */
final class IconLayout {
    private IconLayout() {
    }

    static void place(AbstractWidget widget, int size, int x, int y) {
        widget.setRectangle(size, size, x, y);
    }
}
