package com.autobackup.client;

import com.autobackup.config.BackupSettings;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.Arrays;
import java.util.function.IntConsumer;

/** Impostazioni del backup automatico, in stile vanilla, salvate in {@code config/autobackup.json}. */
public class BackupSettingsScreen extends Screen {
    private static final int[] INTERVAL_OPTIONS = {5, 15, 30, 60, 120};
    /** 0 in fondo = "illimitati" (stesso sentinel gia' usato da {@code BackupManager.enforceMaxBackups}). */
    private static final int[] MAX_BACKUPS_OPTIONS = {3, 5, 10, 20, 50, 0};
    private static final int INFINITE = 0;

    /**
     * Lato del bottoncino "···": 19, non 20, stesso motivo degli altri bottoni a sola
     * icona di questo mod (centratura di {@code SpriteIconButton} con divisione intera,
     * vedi {@code BackupsScreen.ICON_BTN_SIZE}).
     */
    private static final int ICON_BTN_SIZE = 19;

    private final Screen parent;

    /** Calcolata in {@link #init()}: la nota va sotto l'ultimo bottone, qualunque sia la risoluzione. */
    private int noteY;

    /**
     * Richiamato da {@link CustomNumberScreen} dopo aver confermato un numero
     * personalizzato: {@code rebuildWidgets()} e' protected in Screen, e l'accesso
     * protected tra sottoclassi sorelle (anche nello stesso package del mod) non è
     * permesso in Java se non passando dalla classe stessa — da qui questo metodo ponte.
     */
    public void refresh() {
        this.rebuildWidgets();
    }

    public BackupSettingsScreen(Screen parent) {
        super(Texts.translatable("autobackup.settings.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        BackupSettings settings = BackupSettings.get();
        int centerX = this.width / 2;
        // Con cinque impostazioni la colonna parte piu' in alto, altrimenti "Fine"
        // finirebbe sotto il bordo inferiore sulle finestre basse.
        int y = this.height / 2 - 89;

        this.addRenderableWidget(CycleButton.onOffBuilder(settings.autoBackupEnabled)
                .create(centerX - 100, y, 200, 20, Texts.translatable("autobackup.settings.auto_backup"),
                        (button, value) -> {
                            settings.autoBackupEnabled = value;
                            settings.save();
                        }));
        y += 26;

        // "options.generic_value" ("%s: %s") e' la stessa chiave vanilla che CycleButton
        // usava internamente per comporre "Etichetta: valore": le traduzioni esistenti
        // (es. "Intervallo") sono etichette nude, senza segnaposto, quindi vanno composte
        // allo stesso modo qui per continuare a mostrare il valore accanto al nome.
        int sliderWidth = 200 - 4 - ICON_BTN_SIZE;

        int[] intervalOptions = withCustomValue(INTERVAL_OPTIONS, settings.intervalMinutes);
        this.addRenderableWidget(new DiscreteSliderButton(centerX - 100, y, sliderWidth, 20,
                intervalOptions.length, closestOptionIndex(intervalOptions, settings.intervalMinutes),
                i -> Texts.translatable("options.generic_value",
                        Texts.translatable("autobackup.settings.interval"),
                        Texts.translatable("autobackup.settings.minutes", intervalOptions[i])),
                i -> {
                    settings.intervalMinutes = intervalOptions[i];
                    settings.save();
                }));
        this.addRenderableWidget(customNumberButton(centerX - 100 + sliderWidth + 4, y,
                Texts.translatable("autobackup.settings.interval"),
                Texts.translatable("autobackup.settings.minutes", settings.intervalMinutes),
                settings.intervalMinutes, 1,
                value -> {
                    settings.intervalMinutes = value;
                    settings.save();
                }));
        y += 26;

        int[] maxBackupsOptions = withCustomValue(MAX_BACKUPS_OPTIONS, settings.maxBackups);
        this.addRenderableWidget(new DiscreteSliderButton(centerX - 100, y, sliderWidth, 20,
                maxBackupsOptions.length, closestOptionIndex(maxBackupsOptions, settings.maxBackups),
                i -> Texts.translatable("options.generic_value",
                        Texts.translatable("autobackup.settings.max_backups"),
                        maxBackupsOptions[i] == INFINITE
                                ? Texts.translatable("autobackup.settings.infinite")
                                : Texts.literal(String.valueOf(maxBackupsOptions[i]))),
                i -> {
                    settings.maxBackups = maxBackupsOptions[i];
                    settings.save();
                }));
        this.addRenderableWidget(customNumberButton(centerX - 100 + sliderWidth + 4, y,
                Texts.translatable("autobackup.settings.max_backups"),
                Texts.literal(String.valueOf(settings.maxBackups)),
                settings.maxBackups, 1,
                value -> {
                    settings.maxBackups = value;
                    settings.save();
                }));
        y += 26;

        this.addRenderableWidget(CycleButton.onOffBuilder(settings.backupOnWorldExit)
                .create(centerX - 100, y, 200, 20, Texts.translatable("autobackup.settings.on_exit"),
                        (button, value) -> {
                            settings.backupOnWorldExit = value;
                            settings.save();
                        }));
        y += 26;

        this.addRenderableWidget(CycleButton.onOffBuilder(settings.keepManualBackups)
                .create(centerX - 100, y, 200, 20, Texts.translatable("autobackup.settings.keep_manual"),
                        (button, value) -> {
                            settings.keepManualBackups = value;
                            settings.save();
                        }));
        y += 30;

        this.addRenderableWidget(Button.builder(Texts.translatable("autobackup.settings.reset"), b -> {
                    settings.resetToDefaults();
                    this.rebuildWidgets();
                })
                .pos(centerX - 100, y).size(200, 20).build());
        y += 26;

        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose())
                .pos(centerX - 100, y).size(200, 20).build());

        this.noteY = y + 30;
    }

    /** Indice, non valore: lo slider lavora per posizione tra le opzioni, non per il numero stesso. */
    private static int closestOptionIndex(int[] options, int value) {
        int bestIndex = 0;
        int bestDiff = Math.abs(options[0] - value);
        for (int i = 1; i < options.length; i++) {
            int diff = Math.abs(options[i] - value);
            if (diff < bestDiff) {
                bestDiff = diff;
                bestIndex = i;
            }
        }
        return bestIndex;
    }

    /**
     * Se {@code value} non e' gia' tra le opzioni preimpostate (perche' digitato a mano
     * col bottone "···"), lo inserisce ordinato tra quelle finite. L'ultimo elemento di
     * {@code presets}, se e' il sentinel "illimitati" ({@link #INFINITE}), resta sempre
     * in fondo: l'illimitato e' concettualmente oltre qualunque numero finito.
     */
    private static int[] withCustomValue(int[] presets, int value) {
        for (int p : presets) {
            if (p == value) return presets;
        }
        boolean hasInfiniteTail = presets[presets.length - 1] == INFINITE;
        int[] finite = hasInfiniteTail
                ? Arrays.copyOf(presets, presets.length - 1)
                : presets;

        int[] merged = new int[finite.length + 1 + (hasInfiniteTail ? 1 : 0)];
        int idx = 0;
        boolean inserted = false;
        for (int p : finite) {
            if (!inserted && value < p) {
                merged[idx++] = value;
                inserted = true;
            }
            merged[idx++] = p;
        }
        if (!inserted) merged[idx++] = value;
        if (hasInfiniteTail) merged[idx] = INFINITE;
        return merged;
    }

    /** Bottoncino "···" accanto allo slider: apre {@link CustomNumberScreen} per un valore fuori dai preset. */
    private SpriteIconButton customNumberButton(int x, int y, Component settingLabel, Component currentValueText,
                                                int currentValue, int minValue, IntConsumer onConfirm) {
        Component tooltip = Texts.translatable("autobackup.settings.custom_number");
        SpriteIconButton button = SpriteIconButton.builder(tooltip, b ->
                        ScreenAccess.set(this.minecraft, new CustomNumberScreen(this, settingLabel, currentValueText,
                                currentValue, minValue, onConfirm)), true)
                .width(ICON_BTN_SIZE)
                .sprite(Ids.of("autobackup", "icon/ellipsis"), 15, 15)
                .build();
        IconLayout.place(button, ICON_BTN_SIZE, x, y);
        button.setTooltip(Tooltip.create(tooltip));
        return button;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);
        context.centeredText(this.font, this.title, this.width / 2, this.height / 2 - 118, 0xFFFFFF);

        // Nota sui preferiti: e' l'unico posto dove viene spiegato che la stella
        // protegge il backup da entrambe le eliminazioni, automatica e manuale.
        int y = this.noteY;
        for (FormattedCharSequence line : this.font.split(
                Texts.translatable("autobackup.settings.favorites_note"), 300)) {
            context.centeredText(this.font, line, this.width / 2, y, 0xA0A0A0);
            y += this.font.lineHeight + 1;
        }
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) ScreenAccess.set(this.minecraft, parent);
    }
}
