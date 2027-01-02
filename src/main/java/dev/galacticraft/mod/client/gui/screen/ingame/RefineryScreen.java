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
 * Industrial V5 screen ({@code 236x208}) for the {@code 2x3x2} Distillation Refinery multiblock.
 */
@Environment(EnvType.CLIENT)
public class RefineryScreen extends GCMachineScreen<RefineryBlockEntity, RefineryMenu> {
    private static final int PANEL_W = 236;
    private static final int PANEL_H = 208;
    private static final int OLED_X = 52;
    private static final int OLED_Y = 20;
    private static final int OLED_W = 94;
    private static final int OLED_H = 88;
    private static final int BTN_VALVE_X = 174;
    private static final int BTN_VALVE_Y = 22;
    private static final int BTN_VALVE_W = 54;
    private static final int BTN_VALVE_H = 14;
    private static final int BTN_CUT_X = 174;
    private static final int BTN_CUT_Y = 38;
    private static final int BTN_CUT_W = 54;
    private static final int BTN_CUT_H = 14;
    private static final int BTN_IO_X = 174;
    private static final int BTN_IO_Y = 84;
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

        FluidResourceSlot oilTank = this.menu.fluidStorage.slot(RefineryBlockEntity.OIL_TANK);
        FluidResourceSlot fuelTank = this.menu.fluidStorage.slot(RefineryBlockEntity.FUEL_TANK);

        GCGuiTheme.drawPipeFlowH(graphics, lx + 46, ty + 48, 6, GCGuiTheme.TEXT_MUTED, refining || !oilTank.isEmpty(), animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, lx + 146, ty + 48, 6, GCGuiTheme.AMBER_HOT, refining || !fuelTank.isEmpty(), animSeconds, false);

        int bx = lx + OLED_X;
        int by = ty + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, refining ? GCGuiTheme.AMBER_HOT : GCGuiTheme.OLED_BORDER, true);

        // Distillation column visual inside OLED
        graphics.enableScissor(bx + 2, by + 2, bx + OLED_W - 2, by + OLED_H - 18);
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.REFINERY_PROCESS, bx - 10, by + 1, 114, 74);
        if (refining) {
            float pulse = 0.55F + 0.45F * Mth.sin(animSeconds * 7.0F);
            int glowA = (int) (pulse * 80.0F);
            graphics.fill(bx + 24, by + 12, bx + 70, by + 62, (glowA << 24) | 0xF5A424);
        }
        graphics.disableScissor();

        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.literal(this.menu.getBoilerTempC() + " C | " + (polymerCut ? "POLY" : "SULF")),
                bx + OLED_W / 2, by + 76, refining ? GCGuiTheme.AMBER_HOT : GCGuiTheme.TEXT_MUTED, 0.68F, 1, OLED_W - 6);

        boolean hovValve = isOver(mouseX, mouseY, lx + BTN_VALVE_X, ty + BTN_VALVE_Y, BTN_VALVE_W, BTN_VALVE_H);
        GCGuiTheme.drawAerospaceButton(graphics, lx + BTN_VALVE_X, ty + BTN_VALVE_Y, BTN_VALVE_W, BTN_VALVE_H, hovValve, valveOpen,
                valveOpen ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(valveOpen ? "VALVE ON" : "VALVE OFF"),
                lx + BTN_VALVE_X + BTN_VALVE_W / 2, ty + BTN_VALVE_Y + 4, valveOpen ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL, 0.62F, 1, BTN_VALVE_W - 4);

        boolean hovCut = isOver(mouseX, mouseY, lx + BTN_CUT_X, ty + BTN_CUT_Y, BTN_CUT_W, BTN_CUT_H);
        GCGuiTheme.drawAerospaceButton(graphics, lx + BTN_CUT_X, ty + BTN_CUT_Y, BTN_CUT_W, BTN_CUT_H, hovCut, true, GCGuiTheme.AMBER_HOT);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(polymerCut ? "POLYMER" : "SULFUR"),
                lx + BTN_CUT_X + BTN_CUT_W / 2, ty + BTN_CUT_Y + 4, GCGuiTheme.AMBER_HOT, 0.62F, 1, BTN_CUT_W - 4);

        boolean ioOpen = this.isMultiblockIoDrawerOpen();
        boolean hovIo = isOver(mouseX, mouseY, lx + BTN_IO_X, ty + BTN_IO_Y, BTN_IO_W, BTN_IO_H);
        GCGuiTheme.drawAerospaceButton(graphics, lx + BTN_IO_X, ty + BTN_IO_Y, BTN_IO_W, BTN_IO_H, hovIo, ioOpen, GCGuiTheme.CYAN);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable("gui.galacticraft.arc_furnace.io_map"),
                lx + BTN_IO_X + BTN_IO_W / 2, ty + BTN_IO_Y + 6, ioOpen || hovIo ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_PRIMARY, 0.68F, 1, BTN_IO_W - 4);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int lx = this.leftPos;
        int ty = this.topPos;
        if (button == 0) {
            if (isOver(mouseX, mouseY, lx + BTN_VALVE_X, ty + BTN_VALVE_Y, BTN_VALVE_W, BTN_VALVE_H)) {
                ClientPlayNetworking.send(new IndustrialMachineControlPayload(this.menu.be.getBlockPos(), IndustrialMachineControlPayload.ACTION_TOGGLE_ACTIVE, 0));
                return true;
            }
            if (isOver(mouseX, mouseY, lx + BTN_CUT_X, ty + BTN_CUT_Y, BTN_CUT_W, BTN_CUT_H)) {
                ClientPlayNetworking.send(new IndustrialMachineControlPayload(this.menu.be.getBlockPos(), IndustrialMachineControlPayload.ACTION_CYCLE_MODE_A, 0));
                return true;
            }
            if (isOver(mouseX, mouseY, lx + BTN_IO_X, ty + BTN_IO_Y, BTN_IO_W, BTN_IO_H)) {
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
