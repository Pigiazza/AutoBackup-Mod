package com.autobackup.client;
import net.minecraft.client.gui.components.AbstractWidget;
final class WidgetGeometry {
    private WidgetGeometry() {}
    static int x(AbstractWidget w) { return w.x; }
    static int y(AbstractWidget w) { return w.y; }
    static int height(AbstractWidget w) { return 20; }
    static boolean messageEquals(AbstractWidget w, String target) {
        Object message = w.getMessage();
        return target.equals(message instanceof String ? message : ((net.minecraft.network.chat.Component) message).getString());
    }
}
