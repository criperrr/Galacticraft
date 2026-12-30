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
import dev.galacticraft.mod.content.block.entity.machine.VacuumMetallurgicInfuserBlockEntity;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockBlueprint;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry;
import dev.galacticraft.mod.content.block.multiblock.industrial.IoPortRole;
import dev.galacticraft.mod.content.block.multiblock.industrial.MultiblockPortMode;
import dev.galacticraft.mod.network.c2s.IndustrialMachineControlPayload;
import dev.galacticraft.mod.screen.VacuumMetallurgicInfuserMenu;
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
 * V4 Dark-Titanium focal 1:1 GUI ({@code 236x208}) for the {@code 3x2x2} Vacuum Metallurgical Infuser.
 */
@Environment(EnvType.CLIENT)
public class VacuumMetallurgicInfuserScreen extends GCMachineScreen<VacuumMetallurgicInfuserBlockEntity, VacuumMetallurgicInfuserMenu> {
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
    private static final int RATIO_X = 162;
    private static final int RATIO_Y = 24;
    private static final int RATIO_W = 62;
    private static final int RATIO_H = 14;
    private static final int TREAT_X = 162;
    private static final int TREAT_Y = 41;
    private static final int TREAT_W = 62;
    private static final int TREAT_H = 14;
    private static final int PUMP_X = 183;
    private static final int PUMP_Y = 59;
    private static final int PUMP_W = 41;
    private static final int PUMP_H = 18;
    private static final int IO_X = 162;
    private static final int IO_Y = 84;
    private static final int IO_W = 62;
    private static final int IO_H = 18;
    private static final int VAC_X = 36;
    private static final int VAC_Y = 98;
    private static final int VAC_W = 68;
    private static final int VAC_H = 7;

    public VacuumMetallurgicInfuserScreen(@NotNull VacuumMetallurgicInfuserMenu handler, @NotNull Inventory inv, @NotNull Component title) {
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
                && slot.getContainerSlot() != VacuumMetallurgicInfuserBlockEntity.CHARGE_SLOT;
    }

    @Override
    protected @Nullable IndustrialMultiblockBlueprint getMultiblockIoBlueprint() {
        return IndustrialMultiblockRegistry.get(IndustrialMultiblockRegistry.VACUUM_METALLURGIC_INFUSER_ID);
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
            case VacuumMetallurgicInfuserBlockEntity.CHARGE_SLOT -> GCGuiTheme.SlotRole.ENERGY;
            case VacuumMetallurgicInfuserBlockEntity.BASE_A_SLOT, VacuumMetallurgicInfuserBlockEntity.BASE_B_SLOT -> GCGuiTheme.SlotRole.INPUT;
            case VacuumMetallurgicInfuserBlockEntity.DOPANT_SLOT -> GCGuiTheme.SlotRole.UPGRADE;
            case VacuumMetallurgicInfuserBlockEntity.QUENCH_MEDIA_SLOT -> GCGuiTheme.SlotRole.FUEL;
            case VacuumMetallurgicInfuserBlockEntity.OUTPUT_SLOT -> GCGuiTheme.SlotRole.OUTPUT;
            default -> GCGuiTheme.SlotRole.GENERIC;
        };
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int lx = this.leftPos;
        int ty = this.topPos;
        int progress = this.menu.getProgress();
        int maxProgress = this.menu.getMaxProgress();
        float progRatio = Mth.clamp((float) progress / (float) maxProgress, 0.0F, 1.0F);
        int vacPa = this.menu.getVacuumPressurePa();
        float vacQuality = Mth.clamp(1.0F - ((float) vacPa / (float) VacuumMetallurgicInfuserBlockEntity.ATMOSPHERIC_PA), 0.0F, 1.0F);
        boolean pumpOn = this.menu.isPumpEngaged();

        GCGuiTheme.drawOledPanel(graphics, lx + OLED_X, ty + OLED_Y, OLED_W, OLED_H, progress > 0 ? GCGuiTheme.CYAN : GCGuiTheme.OLED_BORDER, true);
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.VACUUM_METALLURGIC_INFUSER, lx + OLED_X + 4, ty + OLED_Y + 2, 114, 74);

        // Animated induction glow + sintering progress inside vacuum bell
        if (progress > 0) {
            float pulse = 0.55F + 0.45F * Mth.sin(animSeconds * 9.0F);
            int glowA = (int) (pulse * 110.0F);
            graphics.fill(lx + OLED_X + 38, ty + OLED_Y + 18, lx + OLED_X + 82, ty + OLED_Y + 54, (glowA << 24) | 0x2DC7E6);
            int barW = Math.round(progRatio * 34.0F);
            graphics.fill(lx + OLED_X + 88, ty + OLED_Y + 46, lx + OLED_X + 88 + barW, ty + OLED_Y + 50, GCGuiTheme.CYAN);
        }

        // Vacuum bar (bottom of OLED)
        graphics.fill(lx + VAC_X, ty + VAC_Y, lx + VAC_X + VAC_W, ty + VAC_Y + VAC_H, 0xFF0A1018);
        int fillW = Math.round(vacQuality * (VAC_W - 2));
        if (fillW > 0) {
            graphics.enableScissor(lx + VAC_X + 1, ty + VAC_Y + 1, lx + VAC_X + 1 + fillW, ty + VAC_Y + VAC_H - 1);
            graphics.fill(lx + VAC_X + 1, ty + VAC_Y + 1, lx + VAC_X + VAC_W - 1, ty + VAC_Y + VAC_H - 1,
                    vacPa <= VacuumMetallurgicInfuserBlockEntity.TARGET_VACUUM_PA ? GCGuiTheme.EMERALD : GCGuiTheme.CYAN);
            graphics.disableScissor();
        }
        String vacLabel = vacPa <= VacuumMetallurgicInfuserBlockEntity.TARGET_VACUUM_PA ? "5 Pa" : (vacPa / 1000 + " kPa");
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(vacLabel), lx + VAC_X + VAC_W + 4, ty + VAC_Y, GCGuiTheme.CYAN, 0.72F, 0, 42);

        // Right control bay
        GCGuiTheme.drawOledPanel(graphics, lx + CTRL_X, ty + CTRL_Y, CTRL_W, CTRL_H, pumpOn ? GCGuiTheme.CYAN : GCGuiTheme.OLED_BORDER, true);

        AlloyFormulation.Ratio ratio = this.menu.getRatio();
        AlloyFormulation.Treatment treatment = this.menu.getTreatment();

        boolean hovRatio = isOver(mouseX, mouseY, lx + RATIO_X, ty + RATIO_Y, RATIO_W, RATIO_H);
        GCGuiTheme.drawAerospaceButton(graphics, lx + RATIO_X, ty + RATIO_Y, RATIO_W, RATIO_H, hovRatio, false, GCGuiTheme.CYAN);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(ratio.displayLabel() + " (" + ratio.costLabel() + ")"),
                lx + RATIO_X + RATIO_W / 2, ty + RATIO_Y + 4, hovRatio ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_PRIMARY, 0.68F, 1, RATIO_W - 6);

        boolean treatActive = treatment != AlloyFormulation.Treatment.NONE;
        boolean hovTreat = isOver(mouseX, mouseY, lx + TREAT_X, ty + TREAT_Y, TREAT_W, TREAT_H);
        GCGuiTheme.drawAerospaceButton(graphics, lx + TREAT_X, ty + TREAT_Y, TREAT_W, TREAT_H, hovTreat, treatActive, GCGuiTheme.AMBER);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(treatment.translationKey()),
                lx + TREAT_X + TREAT_W / 2, ty + TREAT_Y + 4, treatActive ? GCGuiTheme.AMBER_HOT : GCGuiTheme.TEXT_MUTED, 0.70F, 1, TREAT_W - 6);

        boolean hovPump = isOver(mouseX, mouseY, lx + PUMP_X, ty + PUMP_Y, PUMP_W, PUMP_H);
        GCGuiTheme.drawAerospaceButton(graphics, lx + PUMP_X, ty + PUMP_Y, PUMP_W, PUMP_H, hovPump, pumpOn, pumpOn ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL);
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.translatable(pumpOn ? "gui.galacticraft.vacuum_infuser.pump_on" : "gui.galacticraft.vacuum_infuser.pump_off"),
                lx + PUMP_X + PUMP_W / 2, ty + PUMP_Y + 6, pumpOn ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL, 0.70F, 1, PUMP_W - 6);

        boolean ioOpen = this.isMultiblockIoDrawerOpen();
        boolean hovIo = isOver(mouseX, mouseY, lx + IO_X, ty + IO_Y, IO_W, IO_H);
        GCGuiTheme.drawAerospaceButton(graphics, lx + IO_X, ty + IO_Y, IO_W, IO_H, hovIo, ioOpen, GCGuiTheme.CYAN);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable("gui.galacticraft.arc_furnace.io_map"),
                lx + IO_X + IO_W / 2, ty + IO_Y + 6, ioOpen || hovIo ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_PRIMARY, 0.72F, 1, IO_W - 6);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int lx = this.leftPos;
        int ty = this.topPos;
        if (button == 0) {
            if (isOver(mouseX, mouseY, lx + RATIO_X, ty + RATIO_Y, RATIO_W, RATIO_H)) {
                ClientPlayNetworking.send(new IndustrialMachineControlPayload(this.menu.be.getBlockPos(), IndustrialMachineControlPayload.ACTION_CYCLE_MODE_A, 0));
                return true;
            }
            if (isOver(mouseX, mouseY, lx + TREAT_X, ty + TREAT_Y, TREAT_W, TREAT_H)) {
                ClientPlayNetworking.send(new IndustrialMachineControlPayload(this.menu.be.getBlockPos(), IndustrialMachineControlPayload.ACTION_CYCLE_MODE_B, 0));
                return true;
            }
            if (isOver(mouseX, mouseY, lx + PUMP_X, ty + PUMP_Y, PUMP_W, PUMP_H)) {
                ClientPlayNetworking.send(new IndustrialMachineControlPayload(this.menu.be.getBlockPos(), IndustrialMachineControlPayload.ACTION_TOGGLE_ACTIVE, 0));
                return true;
            }
            if (isOver(mouseX, mouseY, lx + IO_X, ty + IO_Y, IO_W, IO_H)) {
                this.toggleMultiblockIoDrawer();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static boolean isOver(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
