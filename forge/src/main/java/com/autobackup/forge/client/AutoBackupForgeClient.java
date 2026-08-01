package com.autobackup.forge.client;

import com.autobackup.AutoBackupCore;
import com.autobackup.client.BackupToasts;
import com.autobackup.client.BackupsScreen;
import com.autobackup.client.ScreenHooks;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;

/** Lato client Forge: keybind, notifica HUD e bottoni nelle schermate vanilla. */
public final class AutoBackupForgeClient {

    private static final KeyMapping OPEN_BACKUPS_KEY =
            new KeyMapping("key.autobackup.open_backups", -1, KeyMapping.Category.MISC);

    private AutoBackupForgeClient() {
    }

    /** Chiamato dal costruttore {@code @Mod} solo quando si e' sul client. */
    public static void init() {
        AutoBackupCore.setNotifier(BackupToasts::notifyBackupCreated);

        RegisterKeyMappingsEvent.BUS.addListener(event -> event.register(OPEN_BACKUPS_KEY));

        // Sostituisce il vecchio mixin: nessun target testuale da aggiornare per versione.
        ScreenEvent.Init.Post.BUS.addListener(event ->
                ScreenHooks.onScreenInit(event.getScreen(), event::addListener));

        // Forge 61 non ha piu' RenderGuiEvent: l'HUD si compone registrando un layer.
        AddGuiOverlayLayersEvent.BUS.addListener(event -> event.getLayeredDraw().add(
                Identifier.fromNamespaceAndPath(AutoBackupCore.MOD_ID, "backup_notification"),
                (guiGraphics, deltaTracker) -> BackupToasts.render(guiGraphics)));

        TickEvent.ClientTickEvent.Post.BUS.addListener(event -> {
            Minecraft client = Minecraft.getInstance();
            while (OPEN_BACKUPS_KEY.consumeClick()) {
                if (client.screen == null) {
                    MinecraftServer server = client.getSingleplayerServer();
                    String currentWorld = server != null ? server.getWorldData().getLevelName() : null;
                    client.setScreen(new BackupsScreen(null, currentWorld));
                }
            }
        });
    }
}
