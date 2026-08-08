package com.autobackup.client;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
final class Buttons {
    private Buttons() {}
    static Button create(String text, Button.OnPress press, int x, int y, int width, int height) {
        return new Button(x,y,width,height,text,press);
    }
    static Button create(Component text, Button.OnPress press, int x, int y, int width, int height) {
        return create(text.getString(),press,x,y,width,height);
    }
}
