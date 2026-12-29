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
import dev.galacticraft.mod.content.block.entity.machine.IndustrialArcFurnaceBlockEntity;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockBlueprint;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry;
import dev.galacticraft.mod.content.block.multiblock.industrial.IoPortRole;
import dev.galacticraft.mod.content.block.multiblock.industrial.MultiblockPortMode;
import dev.galacticraft.mod.network.c2s.ArcFurnaceControlPayload;
import dev.galacticraft.mod.screen.IndustrialArcFurnaceMenu;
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
 * Native GC5 V4 Aerospace Dark-Titanium screen ({@code 236x208}) for the {@code 3x2x2} Industrial Arc Furnace.
 *
 * <p>Features the 1:1 uncropped {@code 114x74} 3-electrode industrial arc furnace &amp; casting mold sprite
 * inside the Dark-OLED viewport with mounted alloy/dopant/output slots, crackling 3-phase plasma arcs,
 * molten tapping stream, live analog current/thermal dials, right-hand alloy control bay, and the
 * retractable Multiblock I/O Floor-Plan drawer with freely configurable per-port modes.
 */
@Environment(EnvType.CLIENT)
public class IndustrialArcFurnaceScreen extends GCMachineScreen<IndustrialArcFurnaceBlockEntity, IndustrialArcFurnaceMenu> {
    private static final int PANEL_W = 236;
    private static final int PANEL_H = 208;

    private static final int OLED_X = 32;
    private static final int OLED_Y = 20;
    private static final int OLED_W = 122;
    private static final int OLED_H = 88;

    private static final int CTRL_X = 158;
    private static final int CTRL_Y = 20;
    private static final int CTRL_W = 70;
    private static final int CTRL_H = 88;

    private static final int SPRITE_X = OLED_X + 4;
    private static final int SPRITE_Y = OLED_Y + 2;
    private static final int SPRITE_W = 114;
    private static final int SPRITE_H = 74;

    private static final int RATIO_X = 162;
    private static final int RATIO_Y = 24;
    private static final int RATIO_W = 62;
    private static final int RATIO_H = 14;

    private static final int TREAT_X = 162;
    private static final int TREAT_Y = 41;
    private static final int TREAT_W = 62;
    private static final int TREAT_H = 14;

    private static final int ARC_X = 183;
    private static final int ARC_Y = 59;
    private static final int ARC_W = 41;
    private static final int ARC_H = 18;

    private static final int IO_BTN_X = 162;
    private static final int IO_BTN_Y = 84;
    private static final int IO_BTN_W = 62;
    private static final int IO_BTN_H = 18;

    private static final int THERMAL_X = 36;
    private static final int THERMAL_Y = 98;
    private static final int THERMAL_W = 68;
    private static final int THERMAL_H = 7;

    private static final int[] ELECTRODE_OFFSETS = {28, 40, 52};

    public IndustrialArcFurnaceScreen(@NotNull IndustrialArcFurnaceMenu handler, @NotNull Inventory inv, @NotNull Component title) {
        super(handler, title);
        this.imageWidth = PANEL_W;
        this.imageHeight = PANEL_H;
        this.capacitorX = 10;
        this.capacitorY = 22;
        this.capacitorHeight = 56;
        this.inventoryLabelX = 37;
        this.inventoryLabelY = 113;
    }

    @Override
    protected boolean isSlotMounted(Slot slot) {
        return slot.container != this.menu.playerInventory
                && slot.getContainerSlot() != IndustrialArcFurnaceBlockEntity.CHARGE_SLOT;
    }

    @Override
    protected @Nullable IndustrialMultiblockBlueprint getMultiblockIoBlueprint() {
        return IndustrialMultiblockRegistry.get(IndustrialMultiblockRegistry.INDUSTRIAL_ARC_FURNACE_ID);
    }

    @Override
    protected @NotNull MultiblockPortMode getMultiblockIoPortMode(int portNumber, @NotNull IoPortRole defaultRole) {
        return this.menu.getPortMode(portNumber, defaultRole);
    }

    @Override
    protected void onMultiblockIoPortClicked(int portNumber, int mouseButton) {
        int encoded = mouseButton == 1 ? -portNumber : portNumber;
        ClientPlayNetworking.send(new ArcFurnaceControlPayload(
                this.menu.be.getBlockPos(), ArcFurnaceControlPayload.ACTION_CYCLE_IO_PORT, encoded));
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        return switch (slot.getContainerSlot()) {
            case IndustrialArcFurnaceBlockEntity.CHARGE_SLOT -> GCGuiTheme.SlotRole.ENERGY;
            case IndustrialArcFurnaceBlockEntity.BASE_A_SLOT, IndustrialArcFurnaceBlockEntity.BASE_B_SLOT -> GCGuiTheme.SlotRole.INPUT;
            case IndustrialArcFurnaceBlockEntity.DOPANT_SLOT -> GCGuiTheme.SlotRole.UPGRADE;
            case IndustrialArcFurnaceBlockEntity.QUENCH_MEDIA_SLOT -> GCGuiTheme.SlotRole.FUEL;
            case IndustrialArcFurnaceBlockEntity.OUTPUT_SLOT -> GCGuiTheme.SlotRole.OUTPUT;
            default -> GCGuiTheme.SlotRole.GENERIC;
        };
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int lx = this.leftPos;
        int ty = this.topPos;
        int progress = this.menu.getProgress();
        int maxProgress = Math.max(1, this.menu.getMaxProgress());
        float progRatio = Mth.clamp((float) progress / (float) maxProgress, 0.0F, 1.0F);
        boolean active = progress > 0;
        boolean leverOn = this.menu.isLeverEngaged();
        int tempK = this.menu.getTemperatureK();
        float tempRatio = Mth.clamp((float) (tempK - IndustrialArcFurnaceBlockEntity.AMBIENT_TEMP_K)
                / (float) (IndustrialArcFurnaceBlockEntity.MAX_TEMP_K - IndustrialArcFurnaceBlockEntity.AMBIENT_TEMP_K), 0.0F, 1.0F);

        // 1. Animated power & telemetry conduits linking Capacitor -> Main OLED -> Control Console
        GCGuiTheme.drawPipeFlowH(graphics, lx + 26, ty + 48, 6, GCGuiTheme.CYAN, active || leverOn, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, lx + OLED_X + OLED_W, ty + 54, 4, GCGuiTheme.AMBER, active, animSeconds, false);

        // 2. Recessed V4 Dark-OLED Display Bays
        GCGuiTheme.drawOledPanel(graphics, lx + OLED_X, ty + OLED_Y, OLED_W, OLED_H, active ? GCGuiTheme.CYAN : GCGuiTheme.OLED_BORDER, true);
        GCGuiTheme.drawOledPanel(graphics, lx + CTRL_X, ty + CTRL_Y, CTRL_W, CTRL_H, leverOn ? GCGuiTheme.AMBER : GCGuiTheme.OLED_BORDER, true);

        // 3. 1:1 Focal Pixel-Art Industrial Arc Furnace Sprite (114x74) with mounted crucible & mold slots
        int sx = lx + SPRITE_X;
        int sy = ty + SPRITE_Y;
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.INDUSTRIAL_ARC_FURNACE, sx, sy, SPRITE_W, SPRITE_H);

        // 4. Live Crucible Molten Glow & 3-Phase Graphite Electrode Plasma Arcs
        if (tempRatio > 0.08F || active) {
            int heatAlpha = Mth.clamp(Math.round((active ? 0.32F : 0.22F * tempRatio) * 255.0F), 0, 96);
            graphics.fill(sx + 16, sy + 16, sx + 65, sy + 57, (heatAlpha << 24) | 0x00FF7A1C);
        }
        if (active) {
            graphics.fill(sx + 16, sy + 16, sx + 65, sy + 36, 0x2638D9F5);
            for (int ex : ELECTRODE_OFFSETS) {
                float jitter = Mth.sin(animSeconds * 24.0F + ex * 0.7F) * 2.5F;
                GCGuiTheme.drawSegment(graphics, sx + ex, sy + 18, sx + ex + jitter, sy + 21, 1, 0xFFB8F6FF);
                GCGuiTheme.drawSegment(graphics, sx + ex + jitter, sy + 21, sx + ex, sy + 25, 1, 0xFFFFFFFF);
            }
        }

        // 5. Molten Tapping Trough Animated Stream + Scissored Progress Bar (sx+69..86, sy+28..41 = 105..122, 50..63)
        int tapX = sx + 69;
        int tapY = sy + 28;
        int tapW = 17;
        int tapH = 13;
        GCGuiTheme.drawPipeFlowH(graphics, tapX, tapY + 4, tapW, GCGuiTheme.AMBER_HOT, active, animSeconds, false);
        int fillW = Math.round(tapW * progRatio);
        if (fillW > 0) {
            graphics.enableScissor(tapX, tapY + 9, tapX + fillW, tapY + tapH - 1);
            graphics.fillGradient(tapX, tapY + 9, tapX + tapW, tapY + tapH - 1, GCGuiTheme.AMBER_HOT, GCGuiTheme.CORAL);
            graphics.disableScissor();
            if (active) {
                int sparkX = tapX + Math.min(tapW - 2, Math.max(0, fillW - 1));
                graphics.fill(sparkX, tapY + 8, sparkX + 2, tapY + 11, 0xFFFFF4B8);
            }
        }

        // 6. Dual Analog Pedestal Dial Needles (Left: Arc Current CYAN; Right: Crucible Thermal AMBER_HOT)
        float powerAngle = active ? (-0.55F + Mth.sin(animSeconds * 8.0F) * 0.14F) : (leverOn ? -1.45F : -2.35F);
        float thermalAngle = Mth.lerp(tempRatio, -2.35F, -0.35F);
        GCGuiTheme.drawDialNeedle(graphics, sx + 30.0F, sy + 66.0F, 3.4F, powerAngle, GCGuiTheme.CYAN);
        GCGuiTheme.drawDialNeedle(graphics, sx + 84.0F, sy + 66.0F, 3.4F, thermalAngle, GCGuiTheme.AMBER_HOT);

        // 7. Bottom Telemetry Strip strictly below the 74px sprite (Thermal Scissored Bar + Live K Readout)
        this.drawOledMeterBar(graphics, lx + THERMAL_X, ty + THERMAL_Y, THERMAL_W, THERMAL_H, tempRatio, GCGuiTheme.AMBER, GCGuiTheme.CORAL);
        Component tempLabel = Component.literal(tempK + "K");
        GCGuiTheme.drawScaledText(graphics, this.font, tempLabel,
                lx + 150, ty + THERMAL_Y, tempRatio > 0.25F ? GCGuiTheme.AMBER_HOT : GCGuiTheme.TEXT_MUTED, 0.72F, 2, 42);

        // 8. Right Control Console OLED Bay: Ratio, Quench Treatment, Arc Ignition Switch, Multiblock I/O Drawer
        AlloyFormulation.Ratio ratio = this.menu.getRatio();
        AlloyFormulation.Treatment treatment = this.menu.getTreatment();

        boolean hovRatio = mouseIn(mouseX, mouseY, lx + RATIO_X, ty + RATIO_Y, RATIO_W, RATIO_H);
        GCGuiTheme.drawAerospaceButton(graphics, lx + RATIO_X, ty + RATIO_Y, RATIO_W, RATIO_H, hovRatio, false, GCGuiTheme.CYAN);
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.translatable("gui.galacticraft.arc_furnace.ratio", ratio.displayLabel() + " (" + ratio.costLabel() + ")"),
                lx + RATIO_X + RATIO_W / 2, ty + RATIO_Y + 4, hovRatio ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_PRIMARY, 0.68F, 1, RATIO_W - 6);

        boolean treatActive = treatment != AlloyFormulation.Treatment.NONE;
        boolean hovTreat = mouseIn(mouseX, mouseY, lx + TREAT_X, ty + TREAT_Y, TREAT_W, TREAT_H);
        GCGuiTheme.drawAerospaceButton(graphics, lx + TREAT_X, ty + TREAT_Y, TREAT_W, TREAT_H, hovTreat, treatActive, GCGuiTheme.AMBER);
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.translatable(treatment.translationKey()),
                lx + TREAT_X + TREAT_W / 2, ty + TREAT_Y + 4,
                treatActive ? GCGuiTheme.AMBER_HOT : (hovTreat ? GCGuiTheme.TEXT_PRIMARY : GCGuiTheme.TEXT_MUTED),
                0.72F, 1, TREAT_W - 6);

        boolean hovArc = mouseIn(mouseX, mouseY, lx + ARC_X, ty + ARC_Y, ARC_W, ARC_H);
        int arcAccent = leverOn ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL;
        GCGuiTheme.drawAerospaceButton(graphics, lx + ARC_X, ty + ARC_Y, ARC_W, ARC_H, hovArc, leverOn, arcAccent);
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.translatable(leverOn ? "gui.galacticraft.arc_furnace.arc_on" : "gui.galacticraft.arc_furnace.arc_off"),
                lx + ARC_X + ARC_W / 2, ty + ARC_Y + 6, leverOn ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL, 0.74F, 1, ARC_W - 6);

        boolean ioOpen = this.isMultiblockIoDrawerOpen();
        boolean hovIo = mouseIn(mouseX, mouseY, lx + IO_BTN_X, ty + IO_BTN_Y, IO_BTN_W, IO_BTN_H);
        GCGuiTheme.drawAerospaceButton(graphics, lx + IO_BTN_X, ty + IO_BTN_Y, IO_BTN_W, IO_BTN_H, hovIo, ioOpen, GCGuiTheme.CYAN);
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.translatable("gui.galacticraft.arc_furnace.io_map"),
                lx + IO_BTN_X + IO_BTN_W / 2, ty + IO_BTN_Y + 6,
                ioOpen || hovIo ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_PRIMARY, 0.72F, 1, IO_BTN_W - 6);
    }

    private void drawOledMeterBar(GuiGraphics graphics, int x, int y, int w, int h, float ratio, int colorLow, int colorHigh) {
        graphics.fill(x, y, x + w, y + h, GCGuiTheme.OLED_BORDER);
        graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF0A101A);
        int innerW = Math.max(0, w - 2);
        int fillW = Math.round(innerW * Mth.clamp(ratio, 0.0F, 1.0F));
        if (fillW > 0) {
            graphics.enableScissor(x + 1, y + 1, x + 1 + fillW, y + h - 1);
            graphics.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, colorHigh, colorLow);
            graphics.disableScissor();
        }
        graphics.fill(x + 1, y + 1, x + w - 1, y + 2, 0x24FFFFFF);
    }

    @Override
    protected void renderForeground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.renderForeground(graphics, mouseX, mouseY, delta);
        int lx = this.leftPos;
        int ty = this.topPos;
        if (mouseIn(mouseX, mouseY, lx + THERMAL_X, ty + THERMAL_Y, THERMAL_W + 46, THERMAL_H + 2)) {
            graphics.renderTooltip(this.font,
                    Component.translatable("tooltip.galacticraft.arc_furnace.thermal", this.menu.getTemperatureK()),
                    mouseX, mouseY);
        } else if (mouseIn(mouseX, mouseY, lx + RATIO_X, ty + RATIO_Y, RATIO_W, RATIO_H)) {
            AlloyFormulation.Ratio r = this.menu.getRatio();
            graphics.renderTooltip(this.font,
                    Component.translatable("tooltip.galacticraft.arc_furnace.ratio_hint",
                            r.displayLabel(), r.baseCost(), r.dopantCost(), r.baseCost()),
                    mouseX, mouseY);
        } else if (mouseIn(mouseX, mouseY, lx + TREAT_X, ty + TREAT_Y, TREAT_W, TREAT_H)) {
            graphics.renderTooltip(this.font, Component.translatable("tooltip.galacticraft.arc_furnace.treatment_hint"), mouseX, mouseY);
        } else if (mouseIn(mouseX, mouseY, lx + ARC_X, ty + ARC_Y, ARC_W, ARC_H)) {
            graphics.renderTooltip(this.font, Component.translatable("tooltip.galacticraft.arc_furnace.arc_hint"), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int lx = this.leftPos;
            int ty = this.topPos;
            if (mouseIn(mouseX, mouseY, lx + RATIO_X, ty + RATIO_Y, RATIO_W, RATIO_H)) {
                ClientPlayNetworking.send(new ArcFurnaceControlPayload(
                        this.menu.be.getBlockPos(), ArcFurnaceControlPayload.ACTION_CYCLE_RATIO, 0));
                this.playButtonSound();
                return true;
            }
            if (mouseIn(mouseX, mouseY, lx + TREAT_X, ty + TREAT_Y, TREAT_W, TREAT_H)) {
                ClientPlayNetworking.send(new ArcFurnaceControlPayload(
                        this.menu.be.getBlockPos(), ArcFurnaceControlPayload.ACTION_CYCLE_TREATMENT, 0));
                this.playButtonSound();
                return true;
            }
            if (mouseIn(mouseX, mouseY, lx + ARC_X, ty + ARC_Y, ARC_W, ARC_H)) {
                ClientPlayNetworking.send(new ArcFurnaceControlPayload(
                        this.menu.be.getBlockPos(), ArcFurnaceControlPayload.ACTION_TOGGLE_ARC, 0));
                this.playButtonSound();
                return true;
            }
            if (mouseIn(mouseX, mouseY, lx + IO_BTN_X, ty + IO_BTN_Y, IO_BTN_W, IO_BTN_H)) {
                this.toggleMultiblockIoDrawer();
                this.playButtonSound();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
