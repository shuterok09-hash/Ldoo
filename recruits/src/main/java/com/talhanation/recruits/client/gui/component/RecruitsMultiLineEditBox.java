package com.talhanation.recruits.client.gui.component;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.network.chat.Component;

/**
 * Factory for Recruits' multi-line message fields. Minecraft 26.2 made
 * MultiLineEditBox's constructor private, so instances are created through
 * its builder instead of subclassing it.
 */
public final class RecruitsMultiLineEditBox {

    private RecruitsMultiLineEditBox() {
    }

    public static MultiLineEditBox create(Font font, int x, int y, int width, int height,
                                          Component placeholder, Component narration, int textColor) {
        return MultiLineEditBox.builder()
                .setX(x)
                .setY(y)
                .setPlaceholder(placeholder)
                .setTextColor(textColor)
                .setShowBackground(false)
                .build(font, width, height, narration);
    }
}
