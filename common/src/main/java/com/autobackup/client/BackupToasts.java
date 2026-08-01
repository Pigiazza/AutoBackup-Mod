package com.autobackup.client;

import com.autobackup.AutoBackupCore;
import com.autobackup.config.BackupSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Notifica testuale semplice in alto a sinistra quando viene creato un nuovo backup
 * (niente icona/riquadro elaborato in stile toast vanilla: solo scritta con ombra su
 * un piccolo sfondo scuro semi-trasparente, per restare leggibile su qualunque sfondo).
 * Funziona sia in game (via l'evento HUD del loader) sia nella {@link BackupsScreen}
 * stessa, quando il backup è creato manualmente dal menu.
 */
public final class BackupToasts {
    private static final long DISPLAY_DURATION_MS = 6000;
    private static final int MARGIN = 6;
    private static final int PADDING = 4;

    private static volatile Component message;
    private static volatile long expiresAtMillis;

    private BackupToasts() {
    }

    /** Chiamabile da qualunque thread: passa da sé al render thread. */
    public static void notifyBackupCreated(String worldName, int number) {
        if (!BackupSettings.get().showBackupToast) return;
        Component text = Component.translatable("autobackup.notification.created", number);
        long expiry = System.currentTimeMillis() + DISPLAY_DURATION_MS;
        Minecraft client = Minecraft.getInstance();
        client.execute(() -> {
            message = text;
            expiresAtMillis = expiry;
            AutoBackupCore.LOGGER.info("Notifica HUD impostata: \"{}\" (visibile fino a {})",
                    text.getString(), expiry);
        });
    }

    public static void render(GuiGraphics context) {
        Component current = message;
        if (current == null || System.currentTimeMillis() > expiresAtMillis) return;

        Minecraft client = Minecraft.getInstance();
        int textWidth = client.font.width(current);
        int textHeight = client.font.lineHeight;

        context.fill(MARGIN - PADDING, MARGIN - PADDING,
                MARGIN + textWidth + PADDING, MARGIN + textHeight + PADDING, 0x90000000);
        context.drawString(client.font, current, MARGIN, MARGIN, 0xFFFFFF);
    }
}
