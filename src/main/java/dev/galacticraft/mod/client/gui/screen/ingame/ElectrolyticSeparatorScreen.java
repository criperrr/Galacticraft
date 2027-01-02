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
 * Industrial V5 screen ({@code 226x210}) for the compact {@code 2x1x1} Electrolytic Separator.
 */
@Environment(EnvType.CLIENT)
public class ElectrolyticSeparatorScreen extends GCMachineScreen<ElectrolyticSeparatorBlockEntity, ElectrolyticSeparatorMenu> {
    private static final int OLED_X = 48;
    private static final int OLED_Y = 20;
    private static final int OLED_W = 102;
    private static final int OLED_H = 72;
    private static final int BTN_PHASE_X = 68;
    private static final int BTN_PHASE_Y = 97;
    private static final int BTN_PHASE_W = 46;
    private static final int BTN_PHASE_H = 16;
    private static final int BTN_PWR_X = 116;
    private static final int BTN_PWR_Y = 97;
    private static final int BTN_PWR_W = 34;
    private static final int BTN_PWR_H = 16;

    public ElectrolyticSeparatorScreen(@NotNull ElectrolyticSeparatorMenu handler, @NotNull Inventory inv, @NotNull Component title) {
        super(handler, title);
        this.imageWidth = 226;
        this.imageHeight = 210;
        this.capacitorX = 5;
        this.capacitorY = 22;
        this.capacitorHeight = 48;
        this.inventoryLabelX = 32;
        this.inventoryLabelY = 117;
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

        GCGuiTheme.drawPipeFlowH(graphics, lx + 41, ty + 46, 7, GCGuiTheme.CYAN, running, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, lx + 150, ty + 46, 6, GCGuiTheme.EMERALD, running, animSeconds, false);

        int bx = lx + OLED_X;
        int by = ty + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, running ? GCGuiTheme.CYAN : GCGuiTheme.OLED_BORDER, true);
        graphics.enableScissor(bx + 2, by + 2, bx + OLED_W - 2, by + OLED_H - 16);
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.ELECTROLYZER, bx - 6, by, 114, 72);
        graphics.disableScissor();

        // Progress bar
        graphics.fill(bx + 6, by + 58, bx + OLED_W - 6, by + 64, 0xFF0A1018);
        int fillW = Math.round(ratio * (OLED_W - 14));
        if (fillW > 0) {
            graphics.fill(bx + 7, by + 59, bx + 7 + fillW, by + 63, GCGuiTheme.CYAN);
        }
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.literal(this.menu.getElectrodeAmps() + "A | " + (gasMode ? "H2/O2 GAS" : "LH2/LOX")),
                bx + OLED_W / 2, by + 65, running ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED, 0.62F, 1, OLED_W - 6);

        boolean hovPhase = isOver(mouseX, mouseY, lx + BTN_PHASE_X, ty + BTN_PHASE_Y, BTN_PHASE_W, BTN_PHASE_H);
        GCGuiTheme.drawAerospaceButton(graphics, lx + BTN_PHASE_X, ty + BTN_PHASE_Y, BTN_PHASE_W, BTN_PHASE_H, hovPhase, true, GCGuiTheme.CYAN);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(gasMode ? "GAS" : "CRYO"),
                lx + BTN_PHASE_X + BTN_PHASE_W / 2, ty + BTN_PHASE_Y + 5, GCGuiTheme.CYAN, 0.64F, 1, BTN_PHASE_W - 4);

        boolean hovPwr = isOver(mouseX, mouseY, lx + BTN_PWR_X, ty + BTN_PWR_Y, BTN_PWR_W, BTN_PWR_H);
        GCGuiTheme.drawAerospaceButton(graphics, lx + BTN_PWR_X, ty + BTN_PWR_Y, BTN_PWR_W, BTN_PWR_H, hovPwr, enabled,
                enabled ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(enabled ? "ON" : "OFF"),
                lx + BTN_PWR_X + BTN_PWR_W / 2, ty + BTN_PWR_Y + 5, enabled ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL, 0.64F, 1, BTN_PWR_W - 4);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int lx = this.leftPos;
        int ty = this.topPos;
        if (button == 0) {
            if (isOver(mouseX, mouseY, lx + BTN_PHASE_X, ty + BTN_PHASE_Y, BTN_PHASE_W, BTN_PHASE_H)) {
                ClientPlayNetworking.send(new IndustrialMachineControlPayload(this.menu.be.getBlockPos(), IndustrialMachineControlPayload.ACTION_CYCLE_MODE_A, 0));
                return true;
            }
            if (isOver(mouseX, mouseY, lx + BTN_PWR_X, ty + BTN_PWR_Y, BTN_PWR_W, BTN_PWR_H)) {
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
