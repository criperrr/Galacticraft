/*
 * Copyright (c) 2019-2026 Team Galacticraft
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package dev.galacticraft.mod.client.gui.screen.ingame;

import dev.galacticraft.api.component.AlloyFormulation;
import dev.galacticraft.mod.client.gui.screen.base.GCMachineScreen;
import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.entity.machine.IndustrialRollingPressBlockEntity;
import dev.galacticraft.mod.network.c2s.IndustrialMachineControlPayload;
import dev.galacticraft.mod.screen.IndustrialRollingPressMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.NotNull;

/**
 * V4 Dark-Titanium focal 1:1 GUI ({@code 224x200}) for the compact {@code 2x1x1} Industrial Rolling Press.
 */
@Environment(EnvType.CLIENT)
public class IndustrialRollingPressScreen extends GCMachineScreen<IndustrialRollingPressBlockEntity, IndustrialRollingPressMenu> {
    private static final int PANEL_W = 224;
    private static final int PANEL_H = 200;
    private static final int OLED_X = 30;
    private static final int OLED_Y = 20;
    private static final int OLED_W = 122;
    private static final int OLED_H = 84;
    private static final int CTRL_X = 156;
    private static final int CTRL_Y = 20;
    private static final int CTRL_W = 60;
    private static final int CTRL_H = 84;
    private static final int BTN_MODE_X = 160;
    private static final int BTN_MODE_Y = 26;
    private static final int BTN_MODE_W = 52;
    private static final int BTN_MODE_H = 18;
    private static final int BTN_PRESS_X = 160;
    private static final int BTN_PRESS_Y = 50;
    private static final int BTN_PRESS_W = 52;
    private static final int BTN_PRESS_H = 18;
    private static final int BAR_X = 36;
    private static final int BAR_Y = 93;
    private static final int BAR_W = 84;
    private static final int BAR_H = 7;

    public IndustrialRollingPressScreen(@NotNull IndustrialRollingPressMenu handler, @NotNull Inventory inv, @NotNull Component title) {
        super(handler, title);
        this.imageWidth = PANEL_W;
        this.imageHeight = PANEL_H;
        this.capacitorX = 8;
        this.capacitorY = 22;
        this.capacitorHeight = 50;
        this.inventoryLabelX = 31;
        this.inventoryLabelY = 106;
    }

    @Override
    protected boolean isSlotMounted(Slot slot) {
        return slot.container != this.menu.playerInventory
                && slot.getContainerSlot() != IndustrialRollingPressBlockEntity.CHARGE_SLOT;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        return switch (slot.getContainerSlot()) {
            case IndustrialRollingPressBlockEntity.CHARGE_SLOT -> GCGuiTheme.SlotRole.ENERGY;
            case IndustrialRollingPressBlockEntity.OUTPUT_SLOT -> GCGuiTheme.SlotRole.OUTPUT;
            default -> GCGuiTheme.SlotRole.INPUT;
        };
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int lx = this.leftPos;
        int ty = this.topPos;
        int progress = this.menu.getProgress();
        int maxProgress = this.menu.getMaxProgress();
        float progRatio = Mth.clamp((float) progress / (float) maxProgress, 0.0F, 1.0F);
        AlloyFormulation.RollForm form = this.menu.getRollForm();
        boolean pressOn = this.menu.isPressEnabled();

        GCGuiTheme.drawOledPanel(graphics, lx + OLED_X, ty + OLED_Y, OLED_W, OLED_H, progress > 0 ? GCGuiTheme.AMBER : GCGuiTheme.OLED_BORDER, true);
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.INDUSTRIAL_ROLLING_PRESS, lx + OLED_X + 4, ty + OLED_Y + 2, 114, 74);

        // Animated hydraulic die stroke when rolling
        if (progress > 0) {
            int stroke = Math.round(Mth.abs(Mth.sin(animSeconds * 7.0F)) * 12.0F);
            graphics.fill(lx + OLED_X + 51, ty + OLED_Y + 28, lx + OLED_X + 71, ty + OLED_Y + 32 + stroke, 0xFFDF8448);
        }

        // Progress bar
        graphics.fill(lx + BAR_X, ty + BAR_Y, lx + BAR_X + BAR_W, ty + BAR_Y + BAR_H, 0xFF0A1018);
        int fillW = Math.round(progRatio * (BAR_W - 2));
        if (fillW > 0) {
            graphics.enableScissor(lx + BAR_X + 1, ty + BAR_Y + 1, lx + BAR_X + 1 + fillW, ty + BAR_Y + BAR_H - 1);
            graphics.fill(lx + BAR_X + 1, ty + BAR_Y + 1, lx + BAR_X + BAR_W - 1, ty + BAR_Y + BAR_H - 1, GCGuiTheme.AMBER_HOT);
            graphics.disableScissor();
        }
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(Math.round(progRatio * 100.0F) + "%"),
                lx + BAR_X + BAR_W + 4, ty + BAR_Y, GCGuiTheme.AMBER_HOT, 0.72F, 0, 26);

        // Right control bay
        GCGuiTheme.drawOledPanel(graphics, lx + CTRL_X, ty + CTRL_Y, CTRL_W, CTRL_H, pressOn ? GCGuiTheme.AMBER : GCGuiTheme.OLED_BORDER, true);
        boolean hovMode = isOver(mouseX, mouseY, lx + BTN_MODE_X, ty + BTN_MODE_Y, BTN_MODE_W, BTN_MODE_H);
        GCGuiTheme.drawAerospaceButton(graphics, lx + BTN_MODE_X, ty + BTN_MODE_Y, BTN_MODE_W, BTN_MODE_H, hovMode, true, GCGuiTheme.CYAN);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(form.translationKey()),
                lx + BTN_MODE_X + BTN_MODE_W / 2, ty + BTN_MODE_Y + 6, hovMode ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_PRIMARY, 0.70F, 1, BTN_MODE_W - 6);

        boolean hovPress = isOver(mouseX, mouseY, lx + BTN_PRESS_X, ty + BTN_PRESS_Y, BTN_PRESS_W, BTN_PRESS_H);
        GCGuiTheme.drawAerospaceButton(graphics, lx + BTN_PRESS_X, ty + BTN_PRESS_Y, BTN_PRESS_W, BTN_PRESS_H, hovPress, pressOn, pressOn ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL);
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.translatable(pressOn ? "gui.galacticraft.rolling_press.on" : "gui.galacticraft.rolling_press.off"),
                lx + BTN_PRESS_X + BTN_PRESS_W / 2, ty + BTN_PRESS_Y + 6, pressOn ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL, 0.70F, 1, BTN_PRESS_W - 6);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("1:1 ALLOY"), lx + CTRL_X + 6, ty + 76, GCGuiTheme.CYAN, 0.72F, 0, 48);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int lx = this.leftPos;
        int ty = this.topPos;
        if (button == 0) {
            if (isOver(mouseX, mouseY, lx + BTN_MODE_X, ty + BTN_MODE_Y, BTN_MODE_W, BTN_MODE_H)) {
                ClientPlayNetworking.send(new IndustrialMachineControlPayload(this.menu.be.getBlockPos(), IndustrialMachineControlPayload.ACTION_CYCLE_MODE_A, 0));
                return true;
            }
            if (isOver(mouseX, mouseY, lx + BTN_PRESS_X, ty + BTN_PRESS_Y, BTN_PRESS_W, BTN_PRESS_H)) {
                ClientPlayNetworking.send(new IndustrialMachineControlPayload(this.menu.be.getBlockPos(), IndustrialMachineControlPayload.ACTION_TOGGLE_ACTIVE, 0));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static boolean isOver(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
