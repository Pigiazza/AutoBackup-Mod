package com.autobackup.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** SpriteIconButton backport: same vanilla button frame and the same 15x15 mod icon. */
final class IconButtons {
    private IconButtons() {}

    static AbstractWidget create(Component label, Button.OnPress onPress, String icon, int size) {
        LegacyIconButton button = new LegacyIconButton(label, onPress,
                Ids.of("autobackup", "textures/gui/sprites/" + icon + ".png"));
        button.setTooltip(Tooltip.create(label));
        return button;
    }

    private static final class LegacyIconButton extends Button {
        private final ResourceLocation icon;

        private LegacyIconButton(Component label, OnPress onPress, ResourceLocation icon) {
            super(0, 0, 19, 19, label, onPress, DEFAULT_NARRATION);
            this.icon = icon;
        }

        @Override
        public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            super.renderWidget(graphics, mouseX, mouseY, delta);
            graphics.blit(icon, getX() + 2, getY() + 2, 0, 0, 15, 15, 15, 15);
        }
    }
}
