package com.autobackup.client;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

final class IconButtons {
    private IconButtons() {}

    static AbstractWidget create(Component label, Button.OnPress onPress, String icon, int size) {
        SpriteIconButton button = SpriteIconButton.builder(label, onPress, true)
                .width(size).sprite(Ids.of("autobackup", icon), 15, 15).build();
        button.setTooltip(Tooltip.create(label));
        return button;
    }
}
