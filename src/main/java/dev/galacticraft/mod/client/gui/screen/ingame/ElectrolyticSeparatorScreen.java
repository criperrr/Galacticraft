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

import dev.galacticraft.mod.client.gui.screen.base.GCMachineScreen;
import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.entity.machine.ElectrolyticSeparatorBlockEntity;
import dev.galacticraft.mod.network.c2s.IndustrialMachineControlPayload;
import dev.galacticraft.mod.screen.ElectrolyticSeparatorMenu;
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
 * Industrial V5 screen ({@code 244x220}) for the compact {@code 2x1x1} PEM Electrolytic Separator.
 * Layout validated via {@code verify_gui_layout.py} for GUI Scale 2x-4x with zero overlap,
 * localized en_us/pt_br phase and breaker controls, gradient progress meter, hover tooltips,
 * and button click audio.
 */
@Environment(EnvType.CLIENT)
public class ElectrolyticSeparatorScreen extends GCMachineScreen<ElectrolyticSeparatorBlockEntity, ElectrolyticSeparatorMenu> {
    private static final int OLED_X = 52;
    private static final int OLED_Y = 20;
    private static final int OLED_W = 102;
    private static final int OLED_H = 84;
    private static final int BAR_X = 58;
    private static final int BAR_Y = 88;
    private static final int BAR_W = 90;
    private static final int BAR_H = 5;
    private static final int BTN_PHASE_X = 74;
    private static final int BTN_PHASE_Y = 107;
    private static final int BTN_PHASE_W = 44;
    private static final int BTN_PHASE_H = 16;
    private static final int BTN_PWR_X = 120;
    private static final int BTN_PWR_Y = 107;
    private static final int BTN_PWR_W = 34;
    private static final int BTN_PWR_H = 16;

    public ElectrolyticSeparatorScreen(@NotNull ElectrolyticSeparatorMenu handler, @NotNull Inventory inv, @NotNull Component title) {
        super(handler, title);
        this.imageWidth = 244;
        this.imageHeight = 220;
        this.capacitorX = 8;
        this.capacitorY = 22;
        this.capacitorHeight = 48;
        this.inventoryLabelX = 41;
        this.inventoryLabelY = 127;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        return switch (slot.getContainerSlot()) {
            case ElectrolyticSeparatorBlockEntity.CHARGE_SLOT -> GCGuiTheme.SlotRole.ENERGY;
            case ElectrolyticSeparatorBlockEntity.LH2_CANISTER_SLOT,
                 ElectrolyticSeparatorBlockEntity.LOX_CANISTER_SLOT,
                 ElectrolyticSeparatorBlockEntity.DEUTERIUM_CANISTER_SLOT -> GCGuiTheme.SlotRole.OUTPUT;
            default -> GCGuiTheme.SlotRole.INPUT;
        };
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int lx = this.leftPos;
        int ty = this.topPos;
        boolean running = this.menu.getElectrodeAmps() > 0;
        boolean enabled = this.menu.isCurrentEnabled();
        boolean gasMode = this.menu.getOutputPhase() == ElectrolyticSeparatorBlockEntity.OUTPUT_PHASE_GAS;
        float ratio = Mth.clamp((float) this.menu.getProgress() / (float) Math.max(1, this.menu.getMaxProgress()), 0.0F, 1.0F);

        GCGuiTheme.drawPipeFlowH(graphics, lx + 46, ty + 44, 6, GCGuiTheme.CYAN, running, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, lx + 154, ty + 44, 6, GCGuiTheme.EMERALD, running, animSeconds, false);

        int bx = lx + OLED_X;
        int by = ty + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, running ? GCGuiTheme.CYAN : GCGuiTheme.OLED_BORDER, true);
        // Exact 1:1 native 94x66 focal 3D electrolyzer diagram (zero cropping, crisp '-' & '+' terminals!)
        graphics.enableScissor(bx + 2, by + 1, bx + OLED_W - 2, by + 67);
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.ELECTROLYZER, bx + 4, by + 1, 94, 66);
        if (running) {
            float pulse = 0.55F + 0.45F * Mth.sin(animSeconds * 7.5F);
            int glowA = (int) (pulse * 52.0F);
            graphics.fill(bx + 18, by + 15, bx + 84, by + 57, (glowA << 24) | 0x38D9F5);
        }
        graphics.disableScissor();

        // Gradient electrolysis cycle progress bar
        drawOledMeterBar(graphics, lx + BAR_X, ty + BAR_Y, BAR_W, BAR_H, ratio, 0xFF1F7FA8, GCGuiTheme.CYAN);
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.literal(this.menu.getElectrodeAmps() + "A | " + (gasMode ? "H2/O2 GAS" : "LH2/LOX")),
                bx + OLED_W / 2, ty + 95, running ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED, 0.62F, 1, OLED_W - 6);

        boolean hovPhase = isOver(mouseX, mouseY, lx + BTN_PHASE_X, ty + BTN_PHASE_Y, BTN_PHASE_W, BTN_PHASE_H);
        GCGuiTheme.drawAerospaceButton(graphics, lx + BTN_PHASE_X, ty + BTN_PHASE_Y, BTN_PHASE_W, BTN_PHASE_H, hovPhase, true, GCGuiTheme.CYAN);
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.translatable(gasMode ? "gui.galacticraft.electrolytic_separator.phase_gas" : "gui.galacticraft.electrolytic_separator.phase_cryo"),
                lx + BTN_PHASE_X + BTN_PHASE_W / 2, ty + BTN_PHASE_Y + 5, GCGuiTheme.CYAN, 0.66F, 1, BTN_PHASE_W - 4);

        boolean hovPwr = isOver(mouseX, mouseY, lx + BTN_PWR_X, ty + BTN_PWR_Y, BTN_PWR_W, BTN_PWR_H);
        GCGuiTheme.drawAerospaceButton(graphics, lx + BTN_PWR_X, ty + BTN_PWR_Y, BTN_PWR_W, BTN_PWR_H, hovPwr, enabled,
                enabled ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL);
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.translatable(enabled ? "gui.galacticraft.electrolytic_separator.power_on" : "gui.galacticraft.electrolytic_separator.power_off"),
                lx + BTN_PWR_X + BTN_PWR_W / 2, ty + BTN_PWR_Y + 5, enabled ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL, 0.66F, 1, BTN_PWR_W - 4);
    }

    @Override
    protected void renderForeground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.renderForeground(graphics, mouseX, mouseY, delta);
        int lx = this.leftPos;
        int ty = this.topPos;
        if (isOver(mouseX, mouseY, lx + BAR_X, ty + BAR_Y, BAR_W, BAR_H + 12)) {
            graphics.renderTooltip(this.font,
                    Component.translatable("tooltip.galacticraft.electrolytic_separator.stack_telemetry",
                            this.menu.getElectrodeAmps(), this.menu.getCellVoltageMv()),
                    mouseX, mouseY);
        } else if (isOver(mouseX, mouseY, lx + BTN_PHASE_X, ty + BTN_PHASE_Y, BTN_PHASE_W, BTN_PHASE_H)) {
            graphics.renderTooltip(this.font,
                    Component.translatable("tooltip.galacticraft.electrolytic_separator.phase_hint"),
                    mouseX, mouseY);
        } else if (isOver(mouseX, mouseY, lx + BTN_PWR_X, ty + BTN_PWR_Y, BTN_PWR_W, BTN_PWR_H)) {
            graphics.renderTooltip(this.font,
                    Component.translatable("tooltip.galacticraft.electrolytic_separator.power_hint"),
                    mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int lx = this.leftPos;
        int ty = this.topPos;
        if (button == 0) {
            if (isOver(mouseX, mouseY, lx + BTN_PHASE_X, ty + BTN_PHASE_Y, BTN_PHASE_W, BTN_PHASE_H)) {
                int nextPhase = (this.menu.getOutputPhase() + 1) % 2;
                this.menu.setClientOutputPhase(nextPhase);
                ClientPlayNetworking.send(new IndustrialMachineControlPayload(this.menu.be.getBlockPos(), IndustrialMachineControlPayload.ACTION_CYCLE_MODE_A, 0));
                this.playButtonSound();
                return true;
            }
            if (isOver(mouseX, mouseY, lx + BTN_PWR_X, ty + BTN_PWR_Y, BTN_PWR_W, BTN_PWR_H)) {
                this.menu.setClientCurrentEnabled(!this.menu.isCurrentEnabled());
                ClientPlayNetworking.send(new IndustrialMachineControlPayload(this.menu.be.getBlockPos(), IndustrialMachineControlPayload.ACTION_TOGGLE_ACTIVE, 0));
                this.playButtonSound();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static void drawOledMeterBar(GuiGraphics graphics, int x, int y, int w, int h, float ratio, int colorLow, int colorHigh) {
        graphics.fill(x, y, x + w, y + h, GCGuiTheme.OLED_BORDER);
        graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF0A101A);
        int fillW = Math.round(Math.max(0, w - 2) * Mth.clamp(ratio, 0.0F, 1.0F));
        if (fillW > 0) {
            graphics.enableScissor(x + 1, y + 1, x + 1 + fillW, y + h - 1);
            graphics.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, colorHigh, colorLow);
            graphics.disableScissor();
        }
        graphics.fill(x + 1, y + 1, x + w - 1, y + 2, 0x24FFFFFF);
    }

    private static boolean isOver(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
