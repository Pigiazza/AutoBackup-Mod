package com.autobackup.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.function.IntConsumer;

/**
 * Schermata minima per digitare un numero fuori dalle opzioni preimpostate di uno
 * slider (es. un intervallo di 45 minuti, non tra 5/15/30/60/120). Il valore digitato
 * si aggiunge alle opzioni dello slider finché non viene cambiato di nuovo: vedi
 * {@link BackupSettingsScreen#withCustomValue}.
 */
public class CustomNumberScreen extends Screen {
    private final Screen parent;
    private final Component fieldLabel;
    private final int initialValue;
    private final int minValue;
    private final IntConsumer onConfirm;

    private EditBox input;

    public CustomNumberScreen(Screen parent, Component title, Component fieldLabel,
                              int initialValue, int minValue, IntConsumer onConfirm) {
        super(title);
        this.parent = parent;
        this.fieldLabel = fieldLabel;
        this.initialValue = initialValue;
        this.minValue = minValue;
        this.onConfirm = onConfirm;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int y = this.height / 2 - 12;

        this.input = new EditBox(this.font, centerX - 100, y, 200, 20, fieldLabel);
        this.input.setValue(String.valueOf(initialValue));
        this.input.setMaxLength(9);
        // Solo cifre: il campo vuoto e' ammesso mentre si scrive (es. dopo aver
        // cancellato tutto prima di ridigitare), viene gestito alla conferma.
        // In 26.x EditBox non espone piu' setFilter. La conferma continua a
        // validare con Integer.parseInt, quindi input non numerici non vengono applicati.
        this.input.moveCursorToEnd(false);
        this.addRenderableWidget(this.input);
        this.setInitialFocus(this.input);
        y += 26;

        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> confirm())
                .pos(centerX - 100, y).size(97, 20).build());
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> this.onClose())
                .pos(centerX + 3, y).size(97, 20).build());
    }

    private void confirm() {
        try {
            int value = Math.max(minValue, Integer.parseInt(this.input.getValue().trim()));
            onConfirm.accept(value);
            // Lo slider del genitore va ricostruito per mostrare subito il nuovo valore personalizzato.
            if (parent instanceof BackupSettingsScreen settingsScreen) {
                settingsScreen.refresh();
            }
        } catch (NumberFormatException ignored) {
            // campo vuoto o non numerico: si torna indietro senza applicare nulla
        }
        this.onClose();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);
        context.centeredText(this.font, this.title, this.width / 2, this.height / 2 - 34, 0xFFFFFF);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) ScreenAccess.set(this.minecraft, parent);
    }
}
