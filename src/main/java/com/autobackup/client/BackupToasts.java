package com.autobackup.client;

import com.autobackup.AutoBackupMod;
import com.autobackup.config.BackupSettings;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

/**
 * Notifica testuale semplice in alto a sinistra quando viene creato un nuovo backup
 * (niente icona/riquadro elaborato in stile toast vanilla: solo scritta con ombra su
 * un piccolo sfondo scuro semi-trasparente, per restare leggibile su qualunque sfondo).
 * Funziona sia in game (via {@code HudRenderCallback}) sia nella {@link BackupsScreen}
 * stessa, quando il backup è creato manualmente dal menu.
 */
public final class BackupToasts {
    private static final long DISPLAY_DURATION_MS = 6000;
    private static final int MARGIN = 6;
    private static final int PADDING = 4;

    private static volatile Text message;
    private static volatile long expiresAtMillis;

    private BackupToasts() {
    }

    /** Chiamabile da qualunque thread: passa da sé al render thread. */
    public static void notifyBackupCreated(String worldName, int number) {
        if (!BackupSettings.get().showBackupToast) return;
        Text text = Text.translatable("autobackup.notification.created", number);
        long expiry = System.currentTimeMillis() + DISPLAY_DURATION_MS;
        MinecraftClient client = MinecraftClient.getInstance();
        client.execute(() -> {
            message = text;
            expiresAtMillis = expiry;
            AutoBackupMod.LOGGER.info("Notifica HUD impostata: \"{}\" (visibile fino a {})",
                    text.getString(), expiry);
        });
    }

    public static void render(DrawContext context) {
        Text current = message;
        if (current == null || System.currentTimeMillis() > expiresAtMillis) return;

        MinecraftClient client = MinecraftClient.getInstance();
        int textWidth = client.textRenderer.getWidth(current);
        int textHeight = client.textRenderer.fontHeight;

        context.fill(MARGIN - PADDING, MARGIN - PADDING,
                MARGIN + textWidth + PADDING, MARGIN + textHeight + PADDING, 0x90000000);
        context.drawTextWithShadow(client.textRenderer, current, MARGIN, MARGIN, 0xFFFFFF);
    }
}
