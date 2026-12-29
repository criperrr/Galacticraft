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
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.entity.machine.IndustrialArcFurnaceBlockEntity;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockBlueprint;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry;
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
 * Pilot Design System v5 Industrial Screen ({@code 232x204 <= 256x220}) for the {@code 3x2x2} Industrial Arc Furnace.
 *
 * <p>Coordinates verified 1:1 against {@code verify_gui_layout.py} (0 overlaps across {@code en_us}/{@code pt_br}
 * and {@code GUI Scale 2x-4x @ 1080p}).
 */
@Environment(EnvType.CLIENT)
public class IndustrialArcFurnaceScreen extends GCMachineScreen<IndustrialArcFurnaceBlockEntity, IndustrialArcFurnaceMenu> {
    private static final int PANEL_W = 232;
    private static final int PANEL_H = 204;

    public IndustrialArcFurnaceScreen(@NotNull IndustrialArcFurnaceMenu handler, @NotNull Inventory inv, @NotNull Component title) {
        super(handler, title);
        this.imageWidth = PANEL_W;
        this.imageHeight = PANEL_H;
        this.capacitorX = 10;
        this.capacitorY = 24;
        this.capacitorHeight = 54;
        this.titleLabelX = 18;
        this.titleLabelY = 8;
        this.inventoryLabelX = 35;
        this.inventoryLabelY = 112;
    }

    @Override
    protected boolean useV5DesignSystem() {
        return true;
    }

    @Override
    protected GCGuiTheme.Theme getV5Theme() {
        return GCGuiTheme.Theme.INDUSTRIAL;
    }

    @Override
    protected @Nullable IndustrialMultiblockBlueprint getMultiblockIoBlueprint() {
        return IndustrialMultiblockRegistry.get(IndustrialMultiblockRegistry.INDUSTRIAL_ARC_FURNACE_ID);
    }

    @Override
    protected int getMultiblockIoPortMask() {
        return this.menu.getEnabledPortMask();
    }

    @Override
    protected void onMultiblockIoPortClicked(int portNumber) {
        ClientPlayNetworking.send(new ArcFurnaceControlPayload(
                this.menu.be.getBlockPos(), ArcFurnaceControlPayload.ACTION_TOGGLE_IO_PORT, portNumber));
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
        GCGuiTheme.Theme theme = this.getV5Theme();

        // 1. Recessed Industrial Concrete / Dark-Iron Bays matching 3D machine topology
        GCGuiTheme.drawV5RecessedTray(graphics, lx + 32, ty + 22, 114, 68, theme, false);
        GCGuiTheme.drawV5RecessedTray(graphics, lx + 150, ty + 22, 76, 68, theme, false);
        GCGuiTheme.drawV5RecessedTray(graphics, lx + 32, ty + 94, 194, 20, theme, true);

        // 2. Crisp edge-to-edge process conduits (Base A/B + Dopant -> Arc Bar -> Output)
        int pipeColor = this.menu.getProgress() > 0 ? theme.primaryAccent : theme.bevelLo;
        graphics.fill(lx + 46, ty + 50, lx + 48, ty + 55, pipeColor);
        graphics.fill(lx + 68, ty + 50, lx + 70, ty + 55, pipeColor);
        graphics.fill(lx + 67, ty + 64, lx + 82, ty + 66, pipeColor);
        graphics.fill(lx + 114, ty + 52, lx + 119, ty + 54, pipeColor);

        // 3. Electric Arc Progress Bar (82, 46, 32x14)
        float progRatio = (float) this.menu.getProgress() / (float) this.menu.getMaxProgress();
        GCGuiTheme.drawV5MeterBar(graphics, lx + 82, ty + 46, 32, 14, progRatio, theme.secondaryAccent, theme.primaryAccent, theme);
        if (this.menu.getProgress() > 0) {
            int pulse = (int) (Math.abs(Mth.sin(animSeconds * 5.0F)) * 3.0F);
            graphics.fill(lx + 96, ty + 47, lx + 99, ty + 50 + pulse, 0xFFFFE082);
        }

        // 4. Right Control Bay: Ratio Button, Treatment Button, Arc Ignition Button
        AlloyFormulation.Ratio ratio = this.menu.getRatio();
        AlloyFormulation.Treatment treatment = this.menu.getTreatment();
        boolean leverOn = this.menu.isLeverEngaged();

        boolean hovRatio = mouseIn(mouseX, mouseY, lx + 156, ty + 28, 64, 14);
        GCGuiTheme.drawV5Button(graphics, this.font, lx + 156, ty + 28, 64, 14,
                Component.translatable("gui.galacticraft.arc_furnace.ratio", ratio.displayLabel()), false, hovRatio, theme);

        boolean hovTreat = mouseIn(mouseX, mouseY, lx + 156, ty + 45, 64, 14);
        GCGuiTheme.drawV5Button(graphics, this.font, lx + 156, ty + 45, 64, 14,
                Component.translatable(treatment.translationKey()), treatment != AlloyFormulation.Treatment.NONE, hovTreat, theme);

        boolean hovArc = mouseIn(mouseX, mouseY, lx + 182, ty + 64, 38, 18);
        GCGuiTheme.drawV5Button(graphics, this.font, lx + 182, ty + 64, 38, 18,
                Component.translatable(leverOn ? "gui.galacticraft.arc_furnace.arc_on" : "gui.galacticraft.arc_furnace.arc_off"),
                leverOn, hovArc, theme);

        // 5. Bottom Telemetry Strip: Thermal Gauge (36, 98, 112x12) + Floor-Plan I/O Map Toggle (154, 97, 68x14)
        int tempK = this.menu.getTemperatureK();
        float tempRatio = Mth.clamp((float) (tempK - IndustrialArcFurnaceBlockEntity.AMBIENT_TEMP_K)
                / (float) (IndustrialArcFurnaceBlockEntity.MAX_TEMP_K - IndustrialArcFurnaceBlockEntity.AMBIENT_TEMP_K), 0.0F, 1.0F);
        GCGuiTheme.drawV5MeterBar(graphics, lx + 36, ty + 98, 112, 12, tempRatio, theme.secondaryAccent, theme.alertAccent, theme);
        Component thermalText = Component.literal(tempK + " K  [" + (leverOn ? "ARC" : "OFF") + "]");
        GCGuiTheme.drawScaledText(graphics, this.font, thermalText, lx + 40, ty + 101, 0xFFF1F5F9, 0.72F, 0, 104);

        boolean hovIo = mouseIn(mouseX, mouseY, lx + 154, ty + 97, 68, 14);
        GCGuiTheme.drawV5Button(graphics, this.font, lx + 154, ty + 97, 68, 14,
                Component.translatable("gui.galacticraft.arc_furnace.io_map"), this.isMultiblockIoDrawerOpen(), hovIo, theme);
    }

    @Override
    protected void renderForeground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.renderForeground(graphics, mouseX, mouseY, delta);
        int lx = this.leftPos;
        int ty = this.topPos;
        if (mouseIn(mouseX, mouseY, lx + 36, ty + 98, 112, 12)) {
            graphics.renderTooltip(this.font,
                    Component.translatable("tooltip.galacticraft.arc_furnace.thermal", this.menu.getTemperatureK()),
                    mouseX, mouseY);
        } else if (mouseIn(mouseX, mouseY, lx + 156, ty + 28, 64, 14)) {
            graphics.renderTooltip(this.font, Component.translatable("tooltip.galacticraft.arc_furnace.ratio_hint"), mouseX, mouseY);
        } else if (mouseIn(mouseX, mouseY, lx + 156, ty + 45, 64, 14)) {
            graphics.renderTooltip(this.font, Component.translatable("tooltip.galacticraft.arc_furnace.treatment_hint"), mouseX, mouseY);
        } else if (mouseIn(mouseX, mouseY, lx + 182, ty + 64, 38, 18)) {
            graphics.renderTooltip(this.font, Component.translatable("tooltip.galacticraft.arc_furnace.arc_hint"), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int lx = this.leftPos;
            int ty = this.topPos;
            if (mouseIn(mouseX, mouseY, lx + 156, ty + 28, 64, 14)) {
                ClientPlayNetworking.send(new ArcFurnaceControlPayload(
                        this.menu.be.getBlockPos(), ArcFurnaceControlPayload.ACTION_CYCLE_RATIO, 0));
                this.playButtonSound();
                return true;
            }
            if (mouseIn(mouseX, mouseY, lx + 156, ty + 45, 64, 14)) {
                ClientPlayNetworking.send(new ArcFurnaceControlPayload(
                        this.menu.be.getBlockPos(), ArcFurnaceControlPayload.ACTION_CYCLE_TREATMENT, 0));
                this.playButtonSound();
                return true;
            }
            if (mouseIn(mouseX, mouseY, lx + 182, ty + 64, 38, 18)) {
                ClientPlayNetworking.send(new ArcFurnaceControlPayload(
                        this.menu.be.getBlockPos(), ArcFurnaceControlPayload.ACTION_TOGGLE_ARC, 0));
                this.playButtonSound();
                return true;
            }
            if (mouseIn(mouseX, mouseY, lx + 154, ty + 97, 68, 14)) {
                this.toggleMultiblockIoDrawer();
                this.playButtonSound();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
