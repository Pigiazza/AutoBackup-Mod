package com.autobackup.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;

import java.util.function.Consumer;

/**
 * Aggiunge i bottoni "Backups" alle schermate vanilla.
 *
 * <p>Prima erano due mixin ({@code GameMenuScreenMixin}, {@code SelectWorldScreenMixin}) con
 * {@code @Inject} su target testuali ({@code "initWidgets"}, {@code "init"}). Quei nomi cambiano
 * da una versione di Minecraft all'altra ed erano il punto piu' fragile del progetto per il
 * supporto multi-versione. Tutti e tre i loader espongono un evento "screen init" equivalente
 * ({@code ScreenEvents.AFTER_INIT} su Fabric, {@code ScreenEvent.Init.Post} su Forge/NeoForge),
 * quindi qui non serve nessun mixin: ogni modulo di piattaforma chiama {@link #onScreenInit}.
 */
public final class ScreenHooks {

    private ScreenHooks() {
    }

    /**
     * @param screen la schermata appena inizializzata
     * @param addWidget come aggiungere un widget a quella schermata (differisce per loader)
     */
    public static void onScreenInit(Screen screen, Consumer<AbstractWidget> addWidget) {
        if (screen instanceof PauseScreen) {
            addWidget.accept(pauseMenuButton(screen));
        } else if (screen instanceof SelectWorldScreen) {
            addWidget.accept(selectWorldButton(screen));
        }
    }

    /** Bottone nel menu di pausa (ESC): permette di fare backup senza uscire dal mondo. */
    private static Button pauseMenuButton(Screen screen) {
        return Button.builder(Component.translatable("autobackup.title.button"), b -> {
                    Minecraft client = Minecraft.getInstance();
                    MinecraftServer server = client.getSingleplayerServer();
                    String currentWorld = server != null ? server.getWorldData().getLevelName() : null;
                    client.setScreen(new BackupsScreen(screen, currentWorld));
                })
                .pos(screen.width - 130, screen.height - 30)
                .size(120, 20)
                .build();
    }

    /** Bottoncino quadrato accanto alla barra di ricerca in "Seleziona mondo". */
    private static SpriteIconButton selectWorldButton(Screen screen) {
        SpriteIconButton button = SpriteIconButton.builder(Component.translatable("autobackup.title.button"),
                        b -> Minecraft.getInstance().setScreen(new BackupsScreen(screen)), true)
                .width(20)
                .sprite(Identifier.fromNamespaceAndPath("autobackup", "icon/backups"), 15, 15)
                .build();
        // Ancorato al bordo destro (non alla barra di ricerca): non si sovrappone mai, a qualunque risoluzione o in fullscreen.
        button.setRectangle(20, 20, screen.width - 26, 22);
        return button;
    }
}
