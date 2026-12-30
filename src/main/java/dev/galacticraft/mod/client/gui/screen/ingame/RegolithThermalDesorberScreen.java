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
import dev.galacticraft.mod.content.block.entity.machine.RegolithThermalDesorberBlockEntity;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockBlueprint;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry;
import dev.galacticraft.mod.content.block.multiblock.industrial.IoPortRole;
import dev.galacticraft.mod.content.block.multiblock.industrial.MultiblockPortMode;
import dev.galacticraft.mod.network.c2s.IndustrialMachineControlPayload;
import dev.galacticraft.mod.screen.RegolithThermalDesorberMenu;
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
 * V4 Dark-Titanium focal 1:1 GUI ({@code 236x208}) for the {@code 3x2x2} Regolith Thermal Desorber.
 */
@Environment(EnvType.CLIENT)
public class RegolithThermalDesorberScreen extends GCMachineScreen<RegolithThermalDesorberBlockEntity, RegolithThermalDesorberMenu> {
    private static final int PANEL_W = 236;
    private static final int PANEL_H = 208;
    private static final int OLED_X = 29;
    private static final int OLED_Y = 20;
    private static final int OLED_W = 132;
    private static final int OLED_H = 88;
    private static final int BTN_HEAT_X = 210;
    private static final int BTN_HEAT_Y = 22;
    private static final int BTN_HEAT_W = 20;
    private static final int BTN_HEAT_H = 24;
    private static final int BTN_IO_X = 191;
    private static final int BTN_IO_Y = 84;
    private static final int BTN_IO_W = 39;
    private static final int BTN_IO_H = 18;
    private static final int BAR_X = 34;
    private static final int BAR_Y = 98;
    private static final int BAR_W = 84;
    private static final int BAR_H = 7;

    public RegolithThermalDesorberScreen(@NotNull RegolithThermalDesorberMenu handler, @NotNull Inventory inv, @NotNull Component title) {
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
                && slot.getContainerSlot() != RegolithThermalDesorberBlockEntity.CHARGE_SLOT
                && slot.getContainerSlot() != RegolithThermalDesorberBlockEntity.CANISTER_OUTPUT_SLOT;
    }

    @Override
    protected @Nullable IndustrialMultiblockBlueprint getMultiblockIoBlueprint() {
        return IndustrialMultiblockRegistry.get(IndustrialMultiblockRegistry.REGOLITH_THERMAL_DESORBER_ID);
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
            case RegolithThermalDesorberBlockEntity.CHARGE_SLOT -> GCGuiTheme.SlotRole.ENERGY;
            case RegolithThermalDesorberBlockEntity.BYPRODUCT_SLOT_1,
                 RegolithThermalDesorberBlockEntity.BYPRODUCT_SLOT_2,
                 RegolithThermalDesorberBlockEntity.CANISTER_OUTPUT_SLOT -> GCGuiTheme.SlotRole.OUTPUT;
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
        int temp = this.menu.getTemperature();
        boolean heatOn = this.menu.isHeaterEnabled();

        GCGuiTheme.drawOledPanel(graphics, lx + OLED_X, ty + OLED_Y, OLED_W, OLED_H, progress > 0 ? GCGuiTheme.AMBER : GCGuiTheme.OLED_BORDER, true);
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.REGOLITH_THERMAL_DESORBER, lx + OLED_X + 9, ty + OLED_Y + 2, 114, 74);

        if (temp > 120) {
            float heatFrac = Mth.clamp((temp - 120.0F) / 730.0F, 0.0F, 1.0F);
            int glowA = (int) (heatFrac * 105.0F);
            graphics.fill(lx + OLED_X + 23, ty + OLED_Y + 30, lx + OLED_X + 75, ty + OLED_Y + 56, (glowA << 24) | 0xF57B20);
        }

        graphics.fill(lx + BAR_X, ty + BAR_Y, lx + BAR_X + BAR_W, ty + BAR_Y + BAR_H, 0xFF0A1018);
        int fillW = Math.round(progRatio * (BAR_W - 2));
        if (fillW > 0) {
            graphics.enableScissor(lx + BAR_X + 1, ty + BAR_Y + 1, lx + BAR_X + 1 + fillW, ty + BAR_Y + BAR_H - 1);
            graphics.fill(lx + BAR_X + 1, ty + BAR_Y + 1, lx + BAR_X + BAR_W - 1, ty + BAR_Y + BAR_H - 1, GCGuiTheme.AMBER_HOT);
            graphics.disableScissor();
        }
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(temp + "C"),
                lx + BAR_X + BAR_W + 4, ty + BAR_Y, GCGuiTheme.AMBER_HOT, 0.72F, 0, 36);

        boolean hovHeat = isOver(mouseX, mouseY, lx + BTN_HEAT_X, ty + BTN_HEAT_Y, BTN_HEAT_W, BTN_HEAT_H);
        GCGuiTheme.drawAerospaceButton(graphics, lx + BTN_HEAT_X, ty + BTN_HEAT_Y, BTN_HEAT_W, BTN_HEAT_H, hovHeat, heatOn, heatOn ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(heatOn ? "ON" : "OFF"),
                lx + BTN_HEAT_X + BTN_HEAT_W / 2, ty + BTN_HEAT_Y + 9, heatOn ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL, 0.68F, 1, BTN_HEAT_W - 2);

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
            if (isOver(mouseX, mouseY, lx + BTN_HEAT_X, ty + BTN_HEAT_Y, BTN_HEAT_W, BTN_HEAT_H)) {
                ClientPlayNetworking.send(new IndustrialMachineControlPayload(this.menu.be.getBlockPos(), IndustrialMachineControlPayload.ACTION_TOGGLE_ACTIVE, 0));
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
