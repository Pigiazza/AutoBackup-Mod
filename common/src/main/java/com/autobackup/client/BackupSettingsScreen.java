package com.autobackup.client;

import com.autobackup.config.BackupSettings;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.Arrays;

/** Impostazioni del backup automatico, in stile vanilla, salvate in {@code config/autobackup.json}. */
public class BackupSettingsScreen extends Screen {
    private static final Integer[] INTERVAL_OPTIONS = {5, 15, 30, 60, 120};
    private static final Integer[] MAX_BACKUPS_OPTIONS = {3, 5, 10, 20, 50};

    private final Screen parent;

    public BackupSettingsScreen(Screen parent) {
        super(Component.translatable("autobackup.settings.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        BackupSettings settings = BackupSettings.get();
        int centerX = this.width / 2;
        int y = this.height / 2 - 89;

        this.addRenderableWidget(CycleButton.onOffBuilder(settings.autoBackupEnabled)
                .create(centerX - 100, y, 200, 20, Component.translatable("autobackup.settings.auto_backup"),
                        (button, value) -> {
                            settings.autoBackupEnabled = value;
                            settings.save();
                        }));
        y += 26;

        this.addRenderableWidget(CycleButton.builder(
                        (Integer v) -> Component.translatable("autobackup.settings.minutes", v),
                        closestOption(INTERVAL_OPTIONS, settings.intervalMinutes))
                .withValues(INTERVAL_OPTIONS)
                .create(centerX - 100, y, 200, 20, Component.translatable("autobackup.settings.interval"),
                        (button, value) -> {
                            settings.intervalMinutes = value;
                            settings.save();
                        }));
        y += 26;

        this.addRenderableWidget(CycleButton.builder(
                        (Integer v) -> Component.literal(String.valueOf(v)),
                        closestOption(MAX_BACKUPS_OPTIONS, settings.maxBackups))
                .withValues(MAX_BACKUPS_OPTIONS)
                .create(centerX - 100, y, 200, 20, Component.translatable("autobackup.settings.max_backups"),
                        (button, value) -> {
                            settings.maxBackups = value;
                            settings.save();
                        }));
        y += 26;

        this.addRenderableWidget(CycleButton.onOffBuilder(settings.backupOnWorldExit)
                .create(centerX - 100, y, 200, 20, Component.translatable("autobackup.settings.on_exit"),
                        (button, value) -> {
                            settings.backupOnWorldExit = value;
                            settings.save();
                        }));
        y += 26;

        this.addRenderableWidget(CycleButton.onOffBuilder(settings.showBackupToast)
                .create(centerX - 100, y, 200, 20, Component.translatable("autobackup.settings.show_toast"),
                        (button, value) -> {
                            settings.showBackupToast = value;
                            settings.save();
                        }));
        y += 30;

        this.addRenderableWidget(Button.builder(Component.translatable("autobackup.settings.reset"), b -> {
                    settings.resetToDefaults();
                    this.rebuildWidgets();
                })
                .pos(centerX - 100, y).size(200, 20).build());
        y += 26;

        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose())
                .pos(centerX - 100, y).size(200, 20).build());
    }

    private static Integer closestOption(Integer[] options, int value) {
        return Arrays.stream(options)
                .min((a, b) -> Integer.compare(Math.abs(a - value), Math.abs(b - value)))
                .orElse(options[0]);
    }

    @Override
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - 105, 0xFFFFFF);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) this.minecraft.setScreen(parent);
    }
}
