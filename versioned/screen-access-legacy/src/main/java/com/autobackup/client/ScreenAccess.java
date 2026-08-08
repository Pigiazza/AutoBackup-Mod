package com.autobackup.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Isola la gestione della schermata corrente, spostata da Minecraft a Gui in 26.2. */
public final class ScreenAccess {
    private ScreenAccess() {}

    public static Screen get(Minecraft minecraft) {
        return minecraft.screen;
    }

    public static void set(Minecraft minecraft, Screen screen) {
        minecraft.setScreen(screen);
    }
}
