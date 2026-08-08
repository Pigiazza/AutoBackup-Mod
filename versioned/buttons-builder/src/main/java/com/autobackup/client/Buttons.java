package com.autobackup.client;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
final class Buttons {
    private Buttons() {}
    static Button create(Component text, Button.OnPress press, int x, int y, int width, int height) {
        return Button.builder(text, press).pos(x, y).size(width, height).build();
    }
}
