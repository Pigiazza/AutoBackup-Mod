package com.autobackup.client;

import com.autobackup.config.BackupSettings;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.Text;

import java.util.Arrays;

/** Impostazioni del backup automatico, in stile vanilla, salvate in {@code config/autobackup.json}. */
public class BackupSettingsScreen extends Screen {
    private static final Integer[] INTERVAL_OPTIONS = {5, 15, 30, 60, 120};
    private static final Integer[] MAX_BACKUPS_OPTIONS = {3, 5, 10, 20, 50};

    private final Screen parent;

    public BackupSettingsScreen(Screen parent) {
        super(Text.translatable("autobackup.settings.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        BackupSettings settings = BackupSettings.get();
        int centerX = this.width / 2;
        int y = this.height / 2 - 89;

        this.addDrawableChild(CyclingButtonWidget.onOffBuilder(settings.autoBackupEnabled)
                .build(centerX - 100, y, 200, 20, Text.translatable("autobackup.settings.auto_backup"),
                        (button, value) -> {
                            settings.autoBackupEnabled = value;
                            settings.save();
                        }));
        y += 26;

        this.addDrawableChild(CyclingButtonWidget.builder(
                        (Integer v) -> Text.translatable("autobackup.settings.minutes", v),
                        closestOption(INTERVAL_OPTIONS, settings.intervalMinutes))
                .values(INTERVAL_OPTIONS)
                .build(centerX - 100, y, 200, 20, Text.translatable("autobackup.settings.interval"),
                        (button, value) -> {
                            settings.intervalMinutes = value;
                            settings.save();
                        }));
        y += 26;

        this.addDrawableChild(CyclingButtonWidget.builder(
                        (Integer v) -> Text.literal(String.valueOf(v)),
                        closestOption(MAX_BACKUPS_OPTIONS, settings.maxBackups))
                .values(MAX_BACKUPS_OPTIONS)
                .build(centerX - 100, y, 200, 20, Text.translatable("autobackup.settings.max_backups"),
                        (button, value) -> {
                            settings.maxBackups = value;
                            settings.save();
                        }));
        y += 26;

        this.addDrawableChild(CyclingButtonWidget.onOffBuilder(settings.backupOnWorldExit)
                .build(centerX - 100, y, 200, 20, Text.translatable("autobackup.settings.on_exit"),
                        (button, value) -> {
                            settings.backupOnWorldExit = value;
                            settings.save();
                        }));
        y += 26;

        this.addDrawableChild(CyclingButtonWidget.onOffBuilder(settings.showBackupToast)
                .build(centerX - 100, y, 200, 20, Text.translatable("autobackup.settings.show_toast"),
                        (button, value) -> {
                            settings.showBackupToast = value;
                            settings.save();
                        }));
        y += 30;

        this.addDrawableChild(ButtonWidget.builder(Text.translatable("autobackup.settings.reset"), b -> {
                    settings.resetToDefaults();
                    this.clearAndInit();
                })
                .position(centerX - 100, y).size(200, 20).build());
        y += 26;

        this.addDrawableChild(ButtonWidget.builder(ScreenTexts.DONE, b -> this.close())
                .position(centerX - 100, y).size(200, 20).build());
    }

    private static Integer closestOption(Integer[] options, int value) {
        return Arrays.stream(options)
                .min((a, b) -> Integer.compare(Math.abs(a - value), Math.abs(b - value)))
                .orElse(options[0]);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, this.height / 2 - 105, 0xFFFFFF);
    }

    @Override
    public void close() {
        if (this.client != null) this.client.setScreen(parent);
    }
}
