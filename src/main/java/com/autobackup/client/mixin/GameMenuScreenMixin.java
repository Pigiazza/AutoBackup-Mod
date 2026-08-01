package com.autobackup.client.mixin;

import com.autobackup.client.BackupsScreen;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Aggiunge un bottone "Backups" nel menu di pausa (ESC), per fare backup senza uscire dal mondo. */
@Mixin(GameMenuScreen.class)
public abstract class GameMenuScreenMixin extends Screen {

    protected GameMenuScreenMixin(Text title) {
        super(title);
    }

    @Inject(method = "initWidgets", at = @At("TAIL"))
    private void autobackup$addBackupsButton(CallbackInfo ci) {
        this.addDrawableChild(ButtonWidget.builder(Text.translatable("autobackup.title.button"),
                        b -> {
                            IntegratedServer server = this.client.getServer();
                            String currentWorld = server != null ? server.getSaveProperties().getLevelName() : null;
                            this.client.setScreen(new BackupsScreen(this, currentWorld));
                        })
                .position(this.width - 130, this.height - 30)
                .size(120, 20)
                .build());
    }
}
