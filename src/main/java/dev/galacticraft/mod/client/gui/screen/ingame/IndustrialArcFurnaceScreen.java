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
 * Native GC5 V4 Aerospace Dark-Titanium screen ({@code 232x204}) for the {@code 3x2x2} Industrial Arc Furnace.
 *
 * <p>Uses {@link GCMachineScreen}'s Dark Titanium chassis, Dark-OLED display bays, animated {@code drawPipeFlowH/V}
 * conduits, and the retractable Multiblock I/O Floor-Plan drawer with freely configurable per-port modes.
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
        this.inventoryLabelX = 35;
        this.inventoryLabelY = 111;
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
        boolean active = this.menu.getProgress() > 0;
        boolean leverOn = this.menu.isLeverEngaged();

        // 1. Power conduit linking Capacitor (x=26) -> Left Process OLED Bay (x=32)
        GCGuiTheme.drawPipeFlowH(graphics, lx + 26, ty + 48, 6, GCGuiTheme.CYAN, active || leverOn, animSeconds, false);

        // 2. Classic V4 Dark-OLED Recessed Display Bays
        GCGuiTheme.drawOledPanel(graphics, lx + 32, ty + 22, 114, 68, active ? GCGuiTheme.CYAN : GCGuiTheme.OLED_BORDER, true);
        GCGuiTheme.drawOledPanel(graphics, lx + 150, ty + 22, 76, 68, leverOn ? GCGuiTheme.AMBER : GCGuiTheme.OLED_BORDER, true);
        GCGuiTheme.drawOledPanel(graphics, lx + 32, ty + 92, 194, 18, active ? GCGuiTheme.AMBER : GCGuiTheme.OLED_BORDER, false);

        // 3. Animated V4 Process Manifold (Base A/B + Dopant -> Electric Arc Bar -> Output)
        // Base A bottom (46, 48 -> 51), Base B bottom (68, 48 -> 51), Dopant top (57, 52 -> 56)
        GCGuiTheme.drawPipeFlowV(graphics, lx + 44, ty + 48, 6, GCGuiTheme.CYAN, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowV(graphics, lx + 66, ty + 48, 6, GCGuiTheme.CYAN, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowV(graphics, lx + 55, ty + 52, 5, GCGuiTheme.AMBER, active, animSeconds, true);
        GCGuiTheme.drawPipeFlowH(graphics, lx + 44, ty + 51, 38, GCGuiTheme.AMBER, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, lx + 114, ty + 51, 6, GCGuiTheme.EMERALD, active, animSeconds, false);

        // 4. Scissored Electric Arc Progress Bar (82, 46, 32x14)
        float progRatio = Mth.clamp((float) this.menu.getProgress() / (float) this.menu.getMaxProgress(), 0.0F, 1.0F);
        this.drawOledMeterBar(graphics, lx + 82, ty + 46, 32, 14, progRatio, GCGuiTheme.CYAN, GCGuiTheme.AMBER_HOT);
        if (active) {
            int spark = (int) (Math.abs(Mth.sin(animSeconds * 6.0F)) * 3.0F);
            graphics.fill(lx + 96, ty + 47, lx + 99, ty + 50 + spark, 0xFFFFF0A8);
        }

        // 5. Right Control Bay: V4 Aerospace Buttons (Ratio, Quench Treatment, Arc Ignition)
        AlloyFormulation.Ratio ratio = this.menu.getRatio();
        AlloyFormulation.Treatment treatment = this.menu.getTreatment();

        boolean hovRatio = mouseIn(mouseX, mouseY, lx + 156, ty + 28, 64, 14);
        GCGuiTheme.drawAerospaceButton(graphics, lx + 156, ty + 28, 64, 14, hovRatio, false, GCGuiTheme.CYAN);
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.translatable("gui.galacticraft.arc_furnace.ratio", ratio.displayLabel()),
                lx + 188, ty + 32, hovRatio ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_PRIMARY, 0.72F, 1, 58);

        boolean treatActive = treatment != AlloyFormulation.Treatment.NONE;
        boolean hovTreat = mouseIn(mouseX, mouseY, lx + 156, ty + 45, 64, 14);
        GCGuiTheme.drawAerospaceButton(graphics, lx + 156, ty + 45, 64, 14, hovTreat, treatActive, GCGuiTheme.AMBER);
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.translatable(treatment.translationKey()),
                lx + 188, ty + 49, treatActive ? GCGuiTheme.AMBER_HOT : (hovTreat ? GCGuiTheme.TEXT_PRIMARY : GCGuiTheme.TEXT_MUTED),
                0.72F, 1, 58);

        boolean hovArc = mouseIn(mouseX, mouseY, lx + 182, ty + 64, 38, 18);
        int arcAccent = leverOn ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL;
        GCGuiTheme.drawAerospaceButton(graphics, lx + 182, ty + 64, 38, 18, hovArc, leverOn, arcAccent);
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.translatable(leverOn ? "gui.galacticraft.arc_furnace.arc_on" : "gui.galacticraft.arc_furnace.arc_off"),
                lx + 201, ty + 70, leverOn ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL, 0.74F, 1, 32);

        // 6. Bottom Telemetry Strip: Scissored Thermal Gauge (36, 95, 112x12) + Multiblock I/O Drawer Toggle (154, 94, 68x14)
        int tempK = this.menu.getTemperatureK();
        float tempRatio = Mth.clamp((float) (tempK - IndustrialArcFurnaceBlockEntity.AMBIENT_TEMP_K)
                / (float) (IndustrialArcFurnaceBlockEntity.MAX_TEMP_K - IndustrialArcFurnaceBlockEntity.AMBIENT_TEMP_K), 0.0F, 1.0F);
        this.drawOledMeterBar(graphics, lx + 36, ty + 95, 112, 12, tempRatio, GCGuiTheme.AMBER, GCGuiTheme.CORAL);
        Component thermalText = Component.literal(tempK + " K  [" + (leverOn ? "ARC" : "OFF") + "]");
        GCGuiTheme.drawScaledText(graphics, this.font, thermalText, lx + 40, ty + 98, GCGuiTheme.TEXT_PRIMARY, 0.72F, 0, 104);

        boolean ioOpen = this.isMultiblockIoDrawerOpen();
        boolean hovIo = mouseIn(mouseX, mouseY, lx + 154, ty + 94, 68, 14);
        GCGuiTheme.drawAerospaceButton(graphics, lx + 154, ty + 94, 68, 14, hovIo, ioOpen, GCGuiTheme.CYAN);
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.translatable("gui.galacticraft.arc_furnace.io_map"),
                lx + 188, ty + 98, ioOpen || hovIo ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_PRIMARY, 0.72F, 1, 62);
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
        if (mouseIn(mouseX, mouseY, lx + 36, ty + 95, 112, 12)) {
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
            if (mouseIn(mouseX, mouseY, lx + 154, ty + 94, 68, 14)) {
                this.toggleMultiblockIoDrawer();
                this.playButtonSound();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
