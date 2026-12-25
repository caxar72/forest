package com.caxar72.forestdrop.client;

import com.caxar72.forestdrop.ForestAirdropScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;

public class ForestAirdropScreen extends HandledScreen<ForestAirdropScreenHandler> {
    private boolean panelOpen;

    public ForestAirdropScreen(ForestAirdropScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        this.backgroundWidth = 390;
        this.backgroundHeight = 220;
        this.playerInventoryTitleY = 108;
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        // The side panel stays open while the pointer is over its tab or the panel itself.
        panelOpen = mouseX >= x + 178 && mouseX <= x + 390 && mouseY >= y + 30 && mouseY <= y + 190;

        context.fill(x, y, x + 190, y + 220, 0xEE173D2C);
        context.fill(x + 2, y + 2, x + 188, y + 218, 0xFF214B36);
        context.fill(x + 7, y + 7, x + 183, y + 12, 0xFF426B43);

        // Moss canopy and little flowers are drawn directly into the menu.
        for (int i = 0; i < 23; i++) {
            int mx = x + 7 + i * 7;
            int mossHeight = 4 + (i * 13 % 9);
            context.fill(mx, y + 5, mx + 7, y + 5 + mossHeight, 0xFF356D3D);
            context.fill(mx + 2, y + 4, mx + 5, y + 8, 0xFF6D9A4A);
        }
        flower(context, x + 34, y + 9, 0xFFFFD75E);
        flower(context, x + 105, y + 7, 0xFFFFF1D5);
        flower(context, x + 160, y + 10, 0xFFFF8FA3);

        context.fill(x + 176, y + 42, x + 190, y + 174, 0xFF10291F);
        context.fill(x + 178, y + 44, x + 182, y + 172, 0xFF63FF91);
        context.fill(x + 184, y + 54, x + 190, y + 162, 0xFF3B8E55);

        if (panelOpen) {
            context.fill(x + 190, y + 30, x + 386, y + 190, 0xF20C211A);
            context.fill(x + 190, y + 30, x + 193, y + 190, 0xFF64FF91);
            context.fill(x + 195, y + 34, x + 383, y + 38, 0xFF3F9C5C);
            context.drawText(textRenderer, Text.literal("УЛУЧШЕНИЯ"), x + 207, y + 47, 0xFFB7FFC8, false);
            int level = handler.getLevel();
            drawUpgrade(context, x, y, 1, "ЖЕЛЕЗНАЯ БРОНЯ", "12 железа", level, 1);
            drawUpgrade(context, x, y, 2, "АЛМАЗНАЯ БРОНЯ", "8 алмазов", level, 2);
            drawUpgrade(context, x, y, 3, "НЕЗЕРИТОВАЯ БРОНЯ", "4 незерита", level, 3);
            context.drawText(textRenderer, Text.literal("Предметы будут принесены в жертву"), x + 207, y + 174, 0xFF83A991, false);
        } else {
            context.drawText(textRenderer, Text.literal("✦"), x + 180, y + 103, 0xFF8CFFAA, false);
        }
    }

    private void drawUpgrade(DrawContext context, int x, int y, int tier,
                             String name, String cost, int current, int target) {
        int top = y + 64 + (tier - 1) * 34;
        int color = current >= target ? 0xFF28583B : 0xFF193A2B;
        context.fill(x + 204, top, x + 376, top + 28, color);
        context.fill(x + 204, top, x + 207, top + 28,
            current >= target ? 0xFF75FF9A : 0xFF4A9D63);
        context.drawText(textRenderer, Text.literal(name), x + 213, top + 4, 0xFFE0FFE6, false);
        context.drawText(textRenderer, Text.literal(current >= target ? "УСТАНОВЛЕНО" : cost),
            x + 213, top + 16, current >= target ? 0xFF8CFFAA : 0xFFB8D9BE, false);
    }

    private static void flower(DrawContext context, int x, int y, int color) {
        context.fill(x + 2, y, x + 5, y + 3, color);
        context.fill(x, y + 2, x + 7, y + 5, color);
        context.fill(x + 2, y + 5, x + 5, y + 8, 0xFF4C8D4B);
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        context.drawText(textRenderer, Text.literal("ЛЕСНАЯ БОЧКА"), 8, 0, 0xFFE2F5E5, false);
        context.drawText(textRenderer, Text.literal("Моховой тайник"), 8, 31, 0xFF9BC7A5, false);
        context.drawText(textRenderer, Text.literal("Лут появляется каждые 10 секунд"), 8, 80, 0xFF9BC7A5, false);
        context.drawText(textRenderer, Text.literal("Уровень: " + handler.getLevel() + "/3"), 8, 94, 0xFFB7FFC8, false);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mouseX = click.x();
        double mouseY = click.y();
        int button = click.button();
        if (button == 0 && panelOpen) {
            int x = (width - backgroundWidth) / 2;
            int y = (height - backgroundHeight) / 2;
            for (int tier = 1; tier <= 3; tier++) {
                int top = y + 64 + (tier - 1) * 34;
                if (mouseX >= x + 204 && mouseX <= x + 376 && mouseY >= top && mouseY <= top + 28) {
                    if (handler.getLevel() < tier && client != null && client.interactionManager != null) {
                        client.interactionManager.clickButton(handler.syncId, tier);
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }
}
