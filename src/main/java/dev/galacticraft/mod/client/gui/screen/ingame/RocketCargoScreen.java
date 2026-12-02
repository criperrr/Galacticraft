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

import dev.galacticraft.api.vehicle.SpatialCargoItem;
import dev.galacticraft.mod.content.rocket.cargo.SpatialRocketCargoHelper;
import dev.galacticraft.mod.network.c2s.DeployRocketPayloadPayload;
import dev.galacticraft.mod.screen.RocketCargoMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Dynamic spatial rocket cargo screen ({@code 1..54} exact active slots across {@code 1..6} rows).
 * Masks unused trailing slots in partial rows (e.g. 5, 12, 15 slots) cleanly into the GUI frame and
 * visually renders multi-slot {@link SpatialCargoItem} crates across their full WxH grid footprint,
 * with live green/red placement preview and hover tooltips over every covered cell.
 */
@Environment(EnvType.CLIENT)
public class RocketCargoScreen extends AbstractContainerScreen<RocketCargoMenu> {
    private static final ResourceLocation CONTAINER_BACKGROUND = ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png");
    private static final int VANILLA_PANEL_GRAY = 0xFFC6C6C6;
    private final int containerRows;

    public RocketCargoScreen(RocketCargoMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.containerRows = menu.getRows();
        this.imageHeight = 114 + this.containerRows * 18;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        if (!this.menu.isReadOnly() && this.menu.canDeployInVacuum() && this.menu.getRocketEntityId() >= 0) {
            int btnW = 76;
            int btnH = 14;
            int bx = this.leftPos + this.imageWidth - btnW - 6;
            int by = this.topPos + 3;
            this.addRenderableWidget(Button.builder(
                    Component.translatable("ui.galacticraft.rocket_cargo.deploy_payload"),
                    btn -> ClientPlayNetworking.send(new DeployRocketPayloadPayload(this.menu.getRocketEntityId(), -1))
            ).bounds(bx, by, btnW, btnH).build());
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!this.menu.isReadOnly()
                && this.menu.canDeployInVacuum()
                && this.menu.getRocketEntityId() >= 0
                && dev.galacticraft.mod.client.GCKeyBinds.ROCKET_DEPLOY_PAYLOAD.matches(keyCode, scanCode)) {
            int slotIdx = -1;
            if (this.hoveredSlot != null && this.hoveredSlot.index >= 0 && this.hoveredSlot.index < this.menu.getCargoSlotCount()) {
                int anchor = SpatialRocketCargoHelper.getAnchorSlotForCell(this.menu.getCargo(), this.hoveredSlot.index, this.menu.getCargoSlotCount());
                slotIdx = anchor != -1 ? anchor : this.hoveredSlot.index;
            }
            ClientPlayNetworking.send(new DeployRocketPayloadPayload(this.menu.getRocketEntityId(), slotIdx));
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = (this.width - this.imageWidth) / 2;
        int y = (this.height - this.imageHeight) / 2;
        graphics.blit(CONTAINER_BACKGROUND, x, y, 0, 0, this.imageWidth, this.containerRows * 18 + 17);
        graphics.blit(CONTAINER_BACKGROUND, x, y + this.containerRows * 18 + 17, 0, 126, this.imageWidth, 96);

        int slotCount = this.menu.getCargoSlotCount();
        int gridCells = this.containerRows * SpatialRocketCargoHelper.COLS;
        for (int i = slotCount; i < gridCells; i++) {
            int col = i % SpatialRocketCargoHelper.COLS;
            int row = i / SpatialRocketCargoHelper.COLS;
            int bx = x + 7 + col * 18;
            int by = y + 17 + row * 18;
            graphics.fill(bx, by, bx + 18, by + 18, VANILLA_PANEL_GRAY);
        }

        Container cargo = this.menu.getCargo();
        for (int i = 0; i < slotCount; i++) {
            ItemStack stack = cargo.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            int w = SpatialCargoItem.widthOf(stack);
            int h = SpatialCargoItem.heightOf(stack);
            if (w <= 1 && h <= 1) {
                continue;
            }
            int col = i % SpatialRocketCargoHelper.COLS;
            int row = i / SpatialRocketCargoHelper.COLS;
            int bx = x + 7 + col * 18;
            int by = y + 17 + row * 18;
            int bw = w * 18;
            int bh = h * 18;
            graphics.fill(bx + 1, by + 1, bx + bw - 1, by + bh - 1, 0xFF223344);
            graphics.renderOutline(bx, by, bw, bh, 0xFF4CC4F0);
        }
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderSpatialOverlays(graphics, mouseX, mouseY);
        this.renderSpatialTooltip(graphics, mouseX, mouseY);
    }

    private void renderSpatialOverlays(GuiGraphics graphics, int mouseX, int mouseY) {
        Container cargo = this.menu.getCargo();
        int slotCount = this.menu.getCargoSlotCount();
        for (int i = 0; i < slotCount; i++) {
            ItemStack stack = cargo.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            int w = SpatialCargoItem.widthOf(stack);
            int h = SpatialCargoItem.heightOf(stack);
            if (w <= 1 && h <= 1) {
                continue;
            }
            int col = i % SpatialRocketCargoHelper.COLS;
            int row = i / SpatialRocketCargoHelper.COLS;
            int bx = this.leftPos + 7 + col * 18;
            int by = this.topPos + 17 + row * 18;
            int bw = w * 18;
            int bh = h * 18;

            graphics.pose().pushPose();
            graphics.pose().translate(0.0F, 0.0F, 260.0F);
            graphics.fill(bx + 1, by + 1, bx + bw - 1, by + bh - 1, 0xFF223344);
            graphics.renderOutline(bx, by, bw, bh, 0xFF4CC4F0);

            float scale = Math.min(w, h) * 0.85F;
            float iconSize = 16.0F * scale;
            float cx = bx + (bw - iconSize) * 0.5F;
            float cy = by + (bh - iconSize) * 0.5F;
            graphics.pose().pushPose();
            graphics.pose().translate(cx, cy, 0.0F);
            graphics.pose().scale(scale, scale, 1.0F);
            graphics.renderItem(stack, 0, 0);
            graphics.pose().popPose();

            String tag = w + "x" + h;
            int tw = this.font.width(tag);
            graphics.drawString(this.font, tag, bx + bw - tw - 2, by + bh - 9, 0xFFF2C96B, true);
            graphics.pose().popPose();
        }

        ItemStack carried = this.menu.getCarried();
        if (!this.menu.isReadOnly() && !carried.isEmpty() && this.hoveredSlot != null && this.hoveredSlot.index < slotCount) {
            int w = SpatialCargoItem.widthOf(carried);
            int h = SpatialCargoItem.heightOf(carried);
            if (w > 1 || h > 1) {
                int anchor = this.hoveredSlot.index;
                int col = anchor % SpatialRocketCargoHelper.COLS;
                int row = anchor / SpatialRocketCargoHelper.COLS;
                boolean fits = SpatialRocketCargoHelper.canPlaceAt(cargo, anchor, carried, -1, slotCount);
                int drawW = Math.min(w, SpatialRocketCargoHelper.COLS - col) * 18;
                int drawH = Math.min(h, this.containerRows - row) * 18;
                int bx = this.leftPos + 7 + col * 18;
                int by = this.topPos + 17 + row * 18;
                int fillColor = fits ? 0x5544EE88 : 0x55EE4444;
                int borderColor = fits ? 0xFF44EE88 : 0xFFFF5555;
                graphics.pose().pushPose();
                graphics.pose().translate(0.0F, 0.0F, 300.0F);
                graphics.fill(bx + 1, by + 1, bx + drawW - 1, by + drawH - 1, fillColor);
                graphics.renderOutline(bx, by, drawW, drawH, borderColor);
                graphics.pose().popPose();
            }
        }
    }

    private void renderSpatialTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (!this.menu.getCarried().isEmpty()) {
            return;
        }
        Slot hovered = this.hoveredSlot;
        if (hovered != null && hovered.index < this.menu.getCargoSlotCount()) {
            int anchor = SpatialRocketCargoHelper.getAnchorSlotForCell(this.menu.getCargo(), hovered.index, this.menu.getCargoSlotCount());
            if (anchor != -1) {
                ItemStack stack = this.menu.getCargo().getItem(anchor);
                if (!stack.isEmpty()) {
                    graphics.renderTooltip(this.font, this.getTooltipFromContainerItem(stack), stack.getTooltipImage(), mouseX, mouseY);
                    return;
                }
            }
        }
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
