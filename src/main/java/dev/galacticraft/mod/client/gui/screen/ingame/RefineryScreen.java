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

import dev.galacticraft.machinelib.api.storage.slot.FluidResourceSlot;
import dev.galacticraft.mod.client.gui.screen.base.GCMachineScreen;
import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.entity.machine.RefineryBlockEntity;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockBlueprint;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry;
import dev.galacticraft.mod.content.block.multiblock.industrial.IoPortRole;
import dev.galacticraft.mod.content.block.multiblock.industrial.MultiblockPortMode;
import dev.galacticraft.mod.network.c2s.IndustrialMachineControlPayload;
import dev.galacticraft.mod.screen.RefineryMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Industrial V5 screen ({@code 236x208}) for the {@code 2x3x2} Fractional Distillation Refinery.
 * Layout validated via {@code verify_gui_layout.py} for GUI Scale 2x-4x with zero overlap,
 * localized en_us/pt_br controls, thermal reboiler meter, hover tooltips, button audio, and
 * retractable 2x3x2 Floor-Plan I/O drawer.
 */
@Environment(EnvType.CLIENT)
public class RefineryScreen extends GCMachineScreen<RefineryBlockEntity, RefineryMenu> {
    private static final int PANEL_W = 236;
    private static final int PANEL_H = 208;
    private static final int OLED_X = 49;
    private static final int OLED_Y = 18;
    private static final int OLED_W = 100;
    private static final int OLED_H = 90;
    private static final int BAR_X = 55;
    private static final int BAR_Y = 87;
    private static final int BAR_W = 88;
    private static final int BAR_H = 6;
    private static final int CTRL_X = 170;
    private static final int CTRL_Y = 18;
    private static final int CTRL_W = 62;
    private static final int CTRL_H = 90;
    private static final int BTN_VALVE_X = 174;
    private static final int BTN_VALVE_Y = 22;
    private static final int BTN_VALVE_W = 54;
    private static final int BTN_VALVE_H = 13;
    private static final int BTN_CUT_X = 174;
    private static final int BTN_CUT_Y = 37;
    private static final int BTN_CUT_W = 54;
    private static final int BTN_CUT_H = 13;
    private static final int BTN_IO_X = 174;
    private static final int BTN_IO_Y = 86;
    private static final int BTN_IO_W = 54;
    private static final int BTN_IO_H = 18;

    public RefineryScreen(@NotNull RefineryMenu handler, @NotNull Inventory inv, @NotNull Component title) {
        super(handler, title);
        this.imageWidth = PANEL_W;
        this.imageHeight = PANEL_H;
        this.capacitorX = 8;
        this.capacitorY = 22;
        this.capacitorHeight = 56;
        this.inventoryLabelX = 37;
        this.inventoryLabelY = 113;
    }

    @Override
    protected boolean isSlotMounted(Slot slot) {
        return slot.container != this.menu.playerInventory
                && slot.getContainerSlot() == RefineryBlockEntity.BYPRODUCT_OUTPUT_SLOT;
    }

    @Override
    protected @Nullable IndustrialMultiblockBlueprint getMultiblockIoBlueprint() {
        return IndustrialMultiblockRegistry.get(IndustrialMultiblockRegistry.REFINERY_ID);
    }

    @Override
    protected @NotNull MultiblockPortMode getMultiblockIoPortMode(int portNumber, @NotNull IoPortRole defaultRole) {
        return this.menu.getPortMode(portNumber, defaultRole);
    }

    @Override
    protected void onMultiblockIoPortClicked(int portNumber, int mouseButton) {
        int encoded = mouseButton == 1 ? -portNumber : portNumber;
        ClientPlayNetworking.send(new IndustrialMachineControlPayload(
                this.menu.be.getBlockPos(), IndustrialMachineControlPayload.ACTION_CYCLE_IO_PORT, encoded));
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        return switch (slot.getContainerSlot()) {
            case RefineryBlockEntity.CHARGE_SLOT -> GCGuiTheme.SlotRole.ENERGY;
            case RefineryBlockEntity.FUEL_OUTPUT_SLOT, RefineryBlockEntity.BYPRODUCT_OUTPUT_SLOT -> GCGuiTheme.SlotRole.OUTPUT;
            default -> GCGuiTheme.SlotRole.INPUT;
        };
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int lx = this.leftPos;
        int ty = this.topPos;
        boolean refining = this.menu.isActiveRefining();
        boolean valveOpen = this.menu.isDistillationEnabled();
        boolean polymerCut = this.menu.getByproductMode() == RefineryBlockEntity.BYPRODUCT_POLYMER;
        int tempC = this.menu.getBoilerTempC();
        float heatRatio = Mth.clamp((tempC - 20.0F) / 360.0F, 0.0F, 1.0F);

        FluidResourceSlot oilTank = this.menu.fluidStorage.slot(RefineryBlockEntity.OIL_TANK);
        FluidResourceSlot fuelTank = this.menu.fluidStorage.slot(RefineryBlockEntity.FUEL_TANK);

        GCGuiTheme.drawPipeFlowH(graphics, lx + 46, ty + 48, 3, GCGuiTheme.TEXT_MUTED, refining || !oilTank.isEmpty(), animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, lx + 149, ty + 48, 3, GCGuiTheme.AMBER_HOT, refining || !fuelTank.isEmpty(), animSeconds, false);

        // Center OLED distillation chamber viewport (exact 1:1 96x66 focal 3D sprite — zero cropping!) + thermal bar
        int bx = lx + OLED_X;
        int by = ty + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, refining ? GCGuiTheme.AMBER_HOT : GCGuiTheme.OLED_BORDER, true);

        graphics.enableScissor(bx + 2, by + 1, bx + OLED_W - 2, by + 67);
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.REFINERY_PROCESS, bx + 2, by + 1, 96, 66);
        if (refining) {
            float pulse = 0.55F + 0.45F * Mth.sin(animSeconds * 7.0F);
            int glowA = (int) (pulse * 68.0F);
            graphics.fill(bx + 36, by + 8, bx + 64, by + 58, (glowA << 24) | 0xF5A424);
        }
        graphics.disableScissor();

        drawOledMeterBar(graphics, lx + BAR_X, ty + BAR_Y, BAR_W, BAR_H, heatRatio, 0xFFDF6B27, GCGuiTheme.AMBER_HOT);
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.literal(tempC + " C | " + (polymerCut ? "POLY" : "SULF")),
                bx + OLED_W / 2, ty + 96, refining ? GCGuiTheme.AMBER_HOT : GCGuiTheme.TEXT_MUTED, 0.68F, 1, OLED_W - 6);

        // Right control & byproduct bay
        GCGuiTheme.drawOledPanel(graphics, lx + CTRL_X, ty + CTRL_Y, CTRL_W, CTRL_H,
                refining ? GCGuiTheme.AMBER : GCGuiTheme.OLED_BORDER, true);

        boolean hovValve = isOver(mouseX, mouseY, lx + BTN_VALVE_X, ty + BTN_VALVE_Y, BTN_VALVE_W, BTN_VALVE_H);
        GCGuiTheme.drawAerospaceButton(graphics, lx + BTN_VALVE_X, ty + BTN_VALVE_Y, BTN_VALVE_W, BTN_VALVE_H, hovValve, valveOpen,
                valveOpen ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL);
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.translatable(valveOpen ? "gui.galacticraft.refinery.valve_on" : "gui.galacticraft.refinery.valve_off"),
                lx + BTN_VALVE_X + BTN_VALVE_W / 2, ty + BTN_VALVE_Y + 4,
                valveOpen ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL, 0.64F, 1, BTN_VALVE_W - 4);

        boolean hovCut = isOver(mouseX, mouseY, lx + BTN_CUT_X, ty + BTN_CUT_Y, BTN_CUT_W, BTN_CUT_H);
        GCGuiTheme.drawAerospaceButton(graphics, lx + BTN_CUT_X, ty + BTN_CUT_Y, BTN_CUT_W, BTN_CUT_H, hovCut, true, GCGuiTheme.AMBER_HOT);
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.translatable(polymerCut ? "gui.galacticraft.refinery.cut_polymer" : "gui.galacticraft.refinery.cut_sulfur"),
                lx + BTN_CUT_X + BTN_CUT_W / 2, ty + BTN_CUT_Y + 4, GCGuiTheme.AMBER_HOT, 0.64F, 1, BTN_CUT_W - 4);

        // Compact byproduct indicator tag beside byproduct output slot (176,54)
        graphics.fill(lx + 196, ty + 54, lx + 228, ty + 70, 0xFF101722);
        GCGuiTheme.drawOutline(graphics, lx + 196, ty + 54, 32, 16, GCGuiTheme.OLED_BORDER);
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.translatable("gui.galacticraft.refinery.byproduct_tag"),
                lx + 212, ty + 59, GCGuiTheme.TEXT_MUTED, 0.66F, 1, 28);

        boolean ioOpen = this.isMultiblockIoDrawerOpen();
        boolean hovIo = isOver(mouseX, mouseY, lx + BTN_IO_X, ty + BTN_IO_Y, BTN_IO_W, BTN_IO_H);
        GCGuiTheme.drawAerospaceButton(graphics, lx + BTN_IO_X, ty + BTN_IO_Y, BTN_IO_W, BTN_IO_H, hovIo, ioOpen, GCGuiTheme.CYAN);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable("gui.galacticraft.arc_furnace.io_map"),
                lx + BTN_IO_X + BTN_IO_W / 2, ty + BTN_IO_Y + 6,
                ioOpen || hovIo ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_PRIMARY, 0.68F, 1, BTN_IO_W - 4);
    }

    @Override
    protected void renderForeground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.renderForeground(graphics, mouseX, mouseY, delta);
        int lx = this.leftPos;
        int ty = this.topPos;
        if (isOver(mouseX, mouseY, lx + BAR_X, ty + BAR_Y, BAR_W, BAR_H + 16)) {
            graphics.renderTooltip(this.font,
                    Component.translatable("tooltip.galacticraft.refinery.boiler_temp", this.menu.getBoilerTempC()),
                    mouseX, mouseY);
        } else if (isOver(mouseX, mouseY, lx + BTN_VALVE_X, ty + BTN_VALVE_Y, BTN_VALVE_W, BTN_VALVE_H)) {
            graphics.renderTooltip(this.font, Component.translatable("tooltip.galacticraft.refinery.valve_hint"), mouseX, mouseY);
        } else if (isOver(mouseX, mouseY, lx + BTN_CUT_X, ty + BTN_CUT_Y, BTN_CUT_W, BTN_CUT_H)) {
            graphics.renderTooltip(this.font, Component.translatable("tooltip.galacticraft.refinery.cut_hint"), mouseX, mouseY);
        } else if (isOver(mouseX, mouseY, lx + BTN_IO_X, ty + BTN_IO_Y, BTN_IO_W, BTN_IO_H)) {
            graphics.renderTooltip(this.font, Component.translatable("tooltip.galacticraft.refinery.io_map_hint"), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int lx = this.leftPos;
        int ty = this.topPos;
        if (button == 0) {
            if (isOver(mouseX, mouseY, lx + BTN_VALVE_X, ty + BTN_VALVE_Y, BTN_VALVE_W, BTN_VALVE_H)) {
                ClientPlayNetworking.send(new IndustrialMachineControlPayload(this.menu.be.getBlockPos(), IndustrialMachineControlPayload.ACTION_TOGGLE_ACTIVE, 0));
                this.playButtonSound();
                return true;
            }
            if (isOver(mouseX, mouseY, lx + BTN_CUT_X, ty + BTN_CUT_Y, BTN_CUT_W, BTN_CUT_H)) {
                ClientPlayNetworking.send(new IndustrialMachineControlPayload(this.menu.be.getBlockPos(), IndustrialMachineControlPayload.ACTION_CYCLE_MODE_A, 0));
                this.playButtonSound();
                return true;
            }
            if (isOver(mouseX, mouseY, lx + BTN_IO_X, ty + BTN_IO_Y, BTN_IO_W, BTN_IO_H)) {
                this.toggleMultiblockIoDrawer();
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
