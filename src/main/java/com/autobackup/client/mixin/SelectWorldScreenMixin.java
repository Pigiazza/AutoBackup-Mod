package com.autobackup.client.mixin;

import com.autobackup.client.BackupsScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.widget.TextIconButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Aggiunge un bottoncino quadrato "Backups" accanto alla barra di ricerca nella schermata "Seleziona mondo". */
@Mixin(SelectWorldScreen.class)
public abstract class SelectWorldScreenMixin extends Screen {

    protected SelectWorldScreenMixin(Text title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void autobackup$addBackupsButton(CallbackInfo ci) {
        TextIconButtonWidget button = TextIconButtonWidget.builder(Text.translatable("autobackup.title.button"),
                        b -> this.client.setScreen(new BackupsScreen(this)), true)
                .width(20)
                .texture(Identifier.of("autobackup", "icon/backups"), 15, 15)
                .build();
        // Ancorato al bordo destro (non alla barra di ricerca): non si sovrappone mai, a qualunque risoluzione o in fullscreen.
        button.setDimensionsAndPosition(20, 20, this.width - 26, 22);
        this.addDrawableChild(button);
    }
}
