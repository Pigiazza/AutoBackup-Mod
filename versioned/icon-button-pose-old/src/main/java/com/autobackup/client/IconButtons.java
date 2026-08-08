package com.autobackup.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

final class IconButtons {
    private IconButtons() {}
    static AbstractWidget create(Component label, Button.OnPress onPress, String icon, int size) {
        LegacyIconButton b = new LegacyIconButton(label,onPress,Ids.of("autobackup","textures/gui/sprites/"+icon+".png"));
        b.setTooltip(Tooltip.create(label)); return b;
    }
    private static final class LegacyIconButton extends Button {
        private final ResourceLocation icon;
        private LegacyIconButton(Component label,OnPress press,ResourceLocation icon){super(0,0,19,19,label,press,DEFAULT_NARRATION);this.icon=icon;}
        @Override public void renderButton(PoseStack pose,int mouseX,int mouseY,float delta){super.renderButton(pose,mouseX,mouseY,delta);RenderSystem.setShaderTexture(0,icon);GuiComponent.blit(pose,getX()+2,getY()+2,0,0,15,15,15,15);}
    }
}
