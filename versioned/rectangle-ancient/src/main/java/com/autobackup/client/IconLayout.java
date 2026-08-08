package com.autobackup.client;
import net.minecraft.client.gui.components.AbstractWidget;
final class IconLayout {
    private IconLayout() {}
    static void place(AbstractWidget widget, int size, int x, int y) {
        widget.x=x; widget.y=y; widget.setWidth(size);
    }
}
