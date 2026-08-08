package com.autobackup.client;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
final class IconButtons {
    private IconButtons() {}
    static AbstractWidget create(Component label, Button.OnPress press, String path, int size) {
        return new LegacyIconButton(label, press, Ids.of("autobackup", "textures/gui/sprites/"+path+".png"));
    }
    private static final class LegacyIconButton extends Button {
        private final ResourceLocation icon;
        LegacyIconButton(Component label, OnPress press, ResourceLocation icon) { super(0,0,19,19,label,press); this.icon=icon; }
        @Override public void renderButton(PoseStack pose,int mx,int my,float delta) {
            super.renderButton(pose,mx,my,delta); RenderSystem.setShaderTexture(0,icon);
            GuiComponent.blit(pose,x+2,y+2,0,0,15,15,15,15);
        }
    }
}
