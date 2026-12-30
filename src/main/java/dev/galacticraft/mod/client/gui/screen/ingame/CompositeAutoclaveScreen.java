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
import dev.galacticraft.mod.content.block.entity.machine.CompositeAutoclaveBlockEntity;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockBlueprint;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry;
import dev.galacticraft.mod.content.block.multiblock.industrial.IoPortRole;
import dev.galacticraft.mod.content.block.multiblock.industrial.MultiblockPortMode;
import dev.galacticraft.mod.network.c2s.IndustrialMachineControlPayload;
import dev.galacticraft.mod.screen.CompositeAutoclaveMenu;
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
 * V4 Dark-Titanium focal 1:1 GUI ({@code 236x208}) for the {@code 3x2x2} Composite Autoclave.
 */
@Environment(EnvType.CLIENT)
public class CompositeAutoclaveScreen extends GCMachineScreen<CompositeAutoclaveBlockEntity, CompositeAutoclaveMenu> {
    private static final int PANEL_W = 236;
    private static final int PANEL_H = 208;
    private static final int OLED_X = 49;
    private static final int OLED_Y = 20;
    private static final int OLED_W = 114;
    private static final int OLED_H = 88;
    private static final int CTRL_X = 167;
    private static final int CTRL_Y = 20;
    private static final int CTRL_W = 61;
    private static final int CTRL_H = 88;
    private static final int BTN_PRESS_X = 171;
    private static final int BTN_PRESS_Y = 26;
    private static final int BTN_PRESS_W = 53;
    private static final int BTN_PRESS_H = 18;
    private static final int BTN_IO_X = 171;
    private static final int BTN_IO_Y = 84;
    private static final int BTN_IO_W = 53;
    private static final int BTN_IO_H = 18;
    private static final int BAR_X = 54;
    private static final int BAR_Y = 98;
    private static final int BAR_W = 74;
    private static final int BAR_H = 7;

    public CompositeAutoclaveScreen(@NotNull CompositeAutoclaveMenu handler, @NotNull Inventory inv, @NotNull Component title) {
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
                && slot.getContainerSlot() != CompositeAutoclaveBlockEntity.CHARGE_SLOT
                && slot.getContainerSlot() != CompositeAutoclaveBlockEntity.FLUID_BUCKET_SLOT;
    }

    @Override
    protected @Nullable IndustrialMultiblockBlueprint getMultiblockIoBlueprint() {
        return IndustrialMultiblockRegistry.get(IndustrialMultiblockRegistry.COMPOSITE_AUTOCLAVE_ID);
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
        int idx = slot.getContainerSlot();
        if (idx == CompositeAutoclaveBlockEntity.CHARGE_SLOT) return GCGuiTheme.SlotRole.ENERGY;
        if (idx == CompositeAutoclaveBlockEntity.OUTPUT_SLOT) return GCGuiTheme.SlotRole.OUTPUT;
        return GCGuiTheme.SlotRole.INPUT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int lx = this.leftPos;
        int ty = this.topPos;
        int progress = this.menu.getProgress();
        int maxProgress = this.menu.getMaxProgress();
        float progRatio = Mth.clamp((float) progress / (float) maxProgress, 0.0F, 1.0F);
        int temp = this.menu.getTemperature();
        int bar = this.menu.getPressureBar();
        boolean pressOn = this.menu.isPressurizeEnabled();

        GCGuiTheme.drawOledPanel(graphics, lx + OLED_X, ty + OLED_Y, OLED_W, OLED_H, progress > 0 ? GCGuiTheme.AMBER : GCGuiTheme.OLED_BORDER, true);
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.COMPOSITE_AUTOCLAVE, lx + OLED_X, ty + OLED_Y + 2, 114, 74);

        if (progress > 0 || temp > 60) {
            float heat = Mth.clamp((temp - 20.0F) / 580.0F, 0.0F, 1.0F);
            int glowA = (int) (heat * 95.0F);
            graphics.fill(lx + OLED_X + 20, ty + OLED_Y + 22, lx + OLED_X + 94, ty + OLED_Y + 58, (glowA << 24) | 0xDF6B27);
        }

        // Cure progress bar
        graphics.fill(lx + BAR_X, ty + BAR_Y, lx + BAR_X + BAR_W, ty + BAR_Y + BAR_H, 0xFF0A1018);
        int fillW = Math.round(progRatio * (BAR_W - 2));
        if (fillW > 0) {
            graphics.enableScissor(lx + BAR_X + 1, ty + BAR_Y + 1, lx + BAR_X + 1 + fillW, ty + BAR_Y + BAR_H - 1);
            graphics.fill(lx + BAR_X + 1, ty + BAR_Y + 1, lx + BAR_X + BAR_W - 1, ty + BAR_Y + BAR_H - 1, GCGuiTheme.AMBER_HOT);
            graphics.disableScissor();
        }
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(Math.round(progRatio * 100.0F) + "%"),
                lx + BAR_X + BAR_W + 4, ty + BAR_Y, GCGuiTheme.AMBER_HOT, 0.72F, 0, 28);

        // Right control & telemetry bay
        GCGuiTheme.drawOledPanel(graphics, lx + CTRL_X, ty + CTRL_Y, CTRL_W, CTRL_H, pressOn ? GCGuiTheme.AMBER : GCGuiTheme.OLED_BORDER, true);
        boolean hovPress = isOver(mouseX, mouseY, lx + BTN_PRESS_X, ty + BTN_PRESS_Y, BTN_PRESS_W, BTN_PRESS_H);
        GCGuiTheme.drawAerospaceButton(graphics, lx + BTN_PRESS_X, ty + BTN_PRESS_Y, BTN_PRESS_W, BTN_PRESS_H, hovPress, pressOn, pressOn ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL);
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.translatable(pressOn ? "gui.galacticraft.autoclave.press_on" : "gui.galacticraft.autoclave.press_off"),
                lx + BTN_PRESS_X + BTN_PRESS_W / 2, ty + BTN_PRESS_Y + 6, pressOn ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL, 0.70F, 1, BTN_PRESS_W - 6);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(temp + "C"), lx + CTRL_X + 6, ty + 50, GCGuiTheme.AMBER_HOT, 0.78F, 0, 50);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(bar + " bar"), lx + CTRL_X + 6, ty + 62, GCGuiTheme.CYAN, 0.78F, 0, 50);
        boolean ioOpen = this.isMultiblockIoDrawerOpen();
        boolean hovIo = isOver(mouseX, mouseY, lx + BTN_IO_X, ty + BTN_IO_Y, BTN_IO_W, BTN_IO_H);
        GCGuiTheme.drawAerospaceButton(graphics, lx + BTN_IO_X, ty + BTN_IO_Y, BTN_IO_W, BTN_IO_H, hovIo, ioOpen, GCGuiTheme.CYAN);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable("gui.galacticraft.arc_furnace.io_map"),
                lx + BTN_IO_X + BTN_IO_W / 2, ty + BTN_IO_Y + 6, ioOpen || hovIo ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_PRIMARY, 0.70F, 1, BTN_IO_W - 6);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int lx = this.leftPos;
        int ty = this.topPos;
        if (button == 0) {
            if (isOver(mouseX, mouseY, lx + BTN_PRESS_X, ty + BTN_PRESS_Y, BTN_PRESS_W, BTN_PRESS_H)) {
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
