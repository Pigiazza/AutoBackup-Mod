package com.autobackup.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Variante 26.2: la schermata corrente appartiene ora a Minecraft.gui. */
public final class ScreenAccess {
    private ScreenAccess() {}

    public static Screen get(Minecraft minecraft) {
        return minecraft.gui.screen();
    }

    public static void set(Minecraft minecraft, Screen screen) {
        minecraft.gui.setScreen(screen);
    }
}
