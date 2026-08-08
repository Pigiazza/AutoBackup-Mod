package com.autobackup.fabric.mixin;

import com.autobackup.client.ScreenHooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
abstract class ScreenInitMixin {
    @Shadow protected abstract <T extends AbstractWidget> T addButton(T widget);
    @Inject(method="init(Lnet/minecraft/client/Minecraft;II)V", at=@At("TAIL"))
    private void autobackup$afterInit(Minecraft client,int width,int height,CallbackInfo ci) {
        Screen self=(Screen)(Object)this;
        ScreenHooks.onScreenInit(self, this::addButton);
    }
}
