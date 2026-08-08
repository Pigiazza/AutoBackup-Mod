package com.autobackup.client;
import net.minecraft.client.gui.components.AbstractWidget;
final class WidgetGeometry {
    private WidgetGeometry() {}
    static int x(AbstractWidget w) { return w.getX(); }
    static int y(AbstractWidget w) { return w.getY(); }
    static int height(AbstractWidget w) { return w.getHeight(); }
    static boolean messageEquals(AbstractWidget w, String target) { return target.equals(w.getMessage().getString()); }
}
