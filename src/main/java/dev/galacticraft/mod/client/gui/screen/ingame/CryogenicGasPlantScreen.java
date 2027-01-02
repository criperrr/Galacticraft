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
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.entity.machine.CryogenicGasPlantBlockEntity;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockBlueprint;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry;
import dev.galacticraft.mod.content.block.multiblock.industrial.IoPortRole;
import dev.galacticraft.mod.content.block.multiblock.industrial.MultiblockPortMode;
import dev.galacticraft.mod.network.c2s.IndustrialMachineControlPayload;
import dev.galacticraft.mod.screen.CryogenicGasPlantMenu;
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
 * Industrial V5 screen ({@code 226x208}) for the {@code 3x2x2} Cryogenic Gas Plant multiblock.
 */
@Environment(EnvType.CLIENT)
public class CryogenicGasPlantScreen extends GCMachineScreen<CryogenicGasPlantBlockEntity, CryogenicGasPlantMenu> {
    private static final int OLED_X = 46;
    private static final int OLED_Y = 20;
    private static final int OLED_W = 78;
    private static final int OLED_H = 58;
    private static final int BTN_MODE_X = 66;
    private static final int BTN_MODE_Y = 84;
    private static final int BTN_MODE_W = 34;
    private static final int BTN_MODE_H = 18;
    private static final int BTN_IO_X = 102;
    private static final int BTN_IO_Y = 84;
    private static final int BTN_IO_W = 24;
    private static final int BTN_IO_H = 18;

    public CryogenicGasPlantScreen(@NotNull CryogenicGasPlantMenu handler, @NotNull Inventory inv, @NotNull Component title) {
        super(handler, title);
        this.imageWidth = 226;
        this.imageHeight = 208;
        this.capacitorX = 5;
        this.capacitorY = 22;
        this.capacitorHeight = 54;
        this.inventoryLabelX = 32;
        this.inventoryLabelY = 113;
    }

    @Override
    protected @Nullable IndustrialMultiblockBlueprint getMultiblockIoBlueprint() {
        return IndustrialMultiblockRegistry.get(IndustrialMultiblockRegistry.CRYOGENIC_GAS_PLANT_ID);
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
            case CryogenicGasPlantBlockEntity.CHARGE_SLOT -> GCGuiTheme.SlotRole.ENERGY;
            case CryogenicGasPlantBlockEntity.OUTPUT_CANISTER_0,
                 CryogenicGasPlantBlockEntity.OUTPUT_CANISTER_1,
                 CryogenicGasPlantBlockEntity.OUTPUT_CANISTER_2,
                 CryogenicGasPlantBlockEntity.OUTPUT_CANISTER_3 -> GCGuiTheme.SlotRole.OUTPUT;
            default -> GCGuiTheme.SlotRole.INPUT;
        };
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int lx = this.leftPos;
        int ty = this.topPos;
        boolean liqMode = this.menu.getOperatingMode() == CryogenicGasPlantBlockEntity.MODE_LIQUEFY_GAS;
        float ratio = Mth.clamp((float) this.menu.getProgress() / (float) CryogenicGasPlantBlockEntity.CYCLE_TICKS, 0.0F, 1.0F);
        boolean active = this.menu.getProgress() > 0;

        GCGuiTheme.drawPipeFlowH(graphics, lx + 41, ty + 48, 5, GCGuiTheme.CYAN, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, lx + 124, ty + 48, 6, GCGuiTheme.CYAN, active, animSeconds, false);

        int bx = lx + OLED_X;
        int by = ty + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, active ? GCGuiTheme.CYAN : GCGuiTheme.OLED_BORDER, true);

        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(liqMode ? "LIQUEFY" : "ATMO"),
                bx + OLED_W / 2, by + 6, GCGuiTheme.CYAN, 0.72F, 1, OLED_W - 6);
        String bodyLabel = planetName(this.menu.getPlanetCode());
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(liqMode ? "GAS->CRYO" : bodyLabel),
                bx + OLED_W / 2, by + 19, GCGuiTheme.TEXT_PRIMARY, 0.65F, 1, OLED_W - 6);
        double atm = this.menu.getPressureMilliAtm() / 1000.0;
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.literal(liqMode ? "COMP+LIQ" : String.format("%.2f atm", atm)),
                bx + OLED_W / 2, by + 31, GCGuiTheme.TEXT_MUTED, 0.62F, 1, OLED_W - 6);

        graphics.fill(bx + 6, by + 44, bx + OLED_W - 6, by + 51, 0xFF0A1018);
        int fillW = Math.round(ratio * (OLED_W - 14));
        if (fillW > 0) {
            graphics.fill(bx + 7, by + 45, bx + 7 + fillW, by + 50, GCGuiTheme.CYAN);
        }

        boolean hovMode = isOver(mouseX, mouseY, lx + BTN_MODE_X, ty + BTN_MODE_Y, BTN_MODE_W, BTN_MODE_H);
        GCGuiTheme.drawAerospaceButton(graphics, lx + BTN_MODE_X, ty + BTN_MODE_Y, BTN_MODE_W, BTN_MODE_H, hovMode, true, GCGuiTheme.CYAN);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(liqMode ? "LIQ" : "ATMO"),
                lx + BTN_MODE_X + BTN_MODE_W / 2, ty + BTN_MODE_Y + 6, GCGuiTheme.CYAN, 0.64F, 1, BTN_MODE_W - 4);

        boolean ioOpen = this.isMultiblockIoDrawerOpen();
        boolean hovIo = isOver(mouseX, mouseY, lx + BTN_IO_X, ty + BTN_IO_Y, BTN_IO_W, BTN_IO_H);
        GCGuiTheme.drawAerospaceButton(graphics, lx + BTN_IO_X, ty + BTN_IO_Y, BTN_IO_W, BTN_IO_H, hovIo, ioOpen, GCGuiTheme.CYAN);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("I/O"),
                lx + BTN_IO_X + BTN_IO_W / 2, ty + BTN_IO_Y + 6, ioOpen || hovIo ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_PRIMARY, 0.64F, 1, BTN_IO_W - 4);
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
            if (isOver(mouseX, mouseY, lx + BTN_IO_X, ty + BTN_IO_Y, BTN_IO_W, BTN_IO_H)) {
                this.toggleMultiblockIoDrawer();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static String planetName(int code) {
        return switch (code) {
            case CryogenicGasPlantBlockEntity.PLANET_EARTH -> "EARTH";
            case CryogenicGasPlantBlockEntity.PLANET_MARS -> "MARS";
            case CryogenicGasPlantBlockEntity.PLANET_VENUS -> "VENUS";
            case CryogenicGasPlantBlockEntity.PLANET_TITAN -> "TITAN";
            case CryogenicGasPlantBlockEntity.PLANET_JUPITER -> "JUPITER";
            case CryogenicGasPlantBlockEntity.PLANET_SATURN -> "SATURN";
            case CryogenicGasPlantBlockEntity.PLANET_URANUS -> "URANUS";
            case CryogenicGasPlantBlockEntity.PLANET_NEPTUNE -> "NEPTUNE";
            case CryogenicGasPlantBlockEntity.PLANET_EXO -> "EXO";
            default -> "VACUUM";
        };
    }

    private static boolean isOver(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
