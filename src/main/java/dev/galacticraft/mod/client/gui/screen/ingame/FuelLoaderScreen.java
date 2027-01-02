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

import com.google.common.collect.Lists;
import dev.galacticraft.machinelib.api.storage.slot.FluidResourceSlot;
import dev.galacticraft.machinelib.client.api.util.DisplayUtil;
import dev.galacticraft.mod.client.gui.screen.base.GCMachineScreen;
import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.GCFluids;
import dev.galacticraft.mod.content.block.entity.machine.FuelLoaderBlockEntity;
import dev.galacticraft.mod.screen.FuelLoaderMenu;
import dev.galacticraft.mod.util.DrawableUtil;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.ArrayList;
import java.util.List;

/**
 * Modernized aerospace screen for the Fuel Loader featuring the 1:1 uncropped umbilical pump
 * and rocket-stage sprite, strictly scissor-clipped animated amber fuel inside both sight
 * glasses (zero leakage), analog transfer needle, and live docked rocket fuel telemetry.
 */
@Environment(EnvType.CLIENT)
public class FuelLoaderScreen extends GCMachineScreen<FuelLoaderBlockEntity, FuelLoaderMenu> {
    private static final int OLED_X = 68;
    private static final int OLED_Y = 20;
    private static final int OLED_W = 152;
    private static final int OLED_H = 90;
    private static final int SPRITE_OFF_X = 2;
    private static final int SPRITE_OFF_Y = 1;

    private final List<Component> rocketTooltipBuffer = new ArrayList<>(3);

    public FuelLoaderScreen(FuelLoaderMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 226;
        this.imageHeight = 200;
        this.capacitorX = 5;
        this.capacitorY = 22;
        this.capacitorHeight = 48;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        return slot.index == FuelLoaderBlockEntity.CHARGE_SLOT ? GCGuiTheme.SlotRole.ENERGY : GCGuiTheme.SlotRole.INPUT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        boolean hasRocket = this.menu.rocketCapacity > 0 || this.menu.rocketOxidizerCapacity > 0;
        boolean pumping = this.menu.getProgress() > 0 && hasRocket;

        FluidResourceSlot baseTank = this.menu.fluidStorage.slot(FuelLoaderBlockEntity.FUEL_TANK);
        FluidResourceSlot oxTank = this.menu.fluidStorage.slot(FuelLoaderBlockEntity.OXIDIZER_TANK);
        float pumpPct = Mth.clamp((float) ((double) (baseTank.getAmount() + oxTank.getAmount())
                / (double) Math.max(1L, baseTank.getCapacity() + oxTank.getCapacity())), 0.0F, 1.0F);
        long totalRocketAmt = this.menu.rocketAmount + this.menu.rocketOxidizerAmount;
        long totalRocketCap = this.menu.rocketCapacity + this.menu.rocketOxidizerCapacity;
        float rocketPct = hasRocket ? Mth.clamp((float) ((double) totalRocketAmt / (double) Math.max(1L, totalRocketCap)), 0.0F, 1.0F) : 0.0F;

        // Exact edge-to-edge dual propellant conduit: Tanks (61) -> Umbilical OLED (68)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 61, this.topPos + 46, 7, GCGuiTheme.AMBER_HOT, pumping || pumpPct > 0.0F, animSeconds, false);

        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, hasRocket ? GCGuiTheme.AMBER_HOT : GCGuiTheme.OLED_BORDER, true);

        // 1:1 uncropped 114x74 umbilical fuel pump & rocket stage sprite
        int sx = bx + SPRITE_OFF_X;
        int sy = by + SPRITE_OFF_Y;
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.FUEL_LOADER, sx, sy, 114, 74);

        // Strictly scissor-clipped animated propellant inside Pump Window (sx+14,sy+19) & Rocket Window (sx+82,sy+20)
        drawClippedFuel(graphics, sx + 14, sy + 19, 14, 30, pumpPct, pumping, animSeconds);
        drawClippedFuel(graphics, sx + 82, sy + 20, 14, 30, rocketPct, pumping, animSeconds);

        if (pumping) {
            int slugX = sx + 36 + Math.floorMod(Math.round(animSeconds * 24.0F), 24);
            graphics.fill(slugX, sy + 26, slugX + 4, sy + 29, 0xFFFFF09C);
        }
        GCGuiTheme.drawDialNeedle(graphics, sx + 49.0F, sy + 47.0F, 3.8F, pumping ? (-0.5F + Mth.sin(animSeconds * 4.0F) * 0.12F) : -2.3F, GCGuiTheme.AMBER_HOT);

        // Right-side Live Rocket Tank Preview Telemetry Column inside OLED
        int tx = bx + 134;
        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable("gui.galacticraft.fuel_loader.rocket"), tx, by + 10, GCGuiTheme.CYAN, 0.68F, 1, 34);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(hasRocket ? (Math.round(rocketPct * 100.0F) + "%") : "--"),
                tx, by + 22, hasRocket ? GCGuiTheme.AMBER_HOT : GCGuiTheme.TEXT_MUTED, 0.95F, 1, 34);
        String chemLabel = (this.menu.rocketOxidizerCapacity > 0 || !oxTank.isEmpty()) ? "BIPROP" : "MONO";
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(chemLabel), tx, by + 37, GCGuiTheme.TEXT_MUTED, 0.60F, 1, 34);
        String linkKey = pumping
                ? "gui.galacticraft.fuel_loader.pumping"
                : (hasRocket ? "gui.galacticraft.fuel_loader.docked" : "gui.galacticraft.fuel_loader.no_pad");
        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(linkKey), tx, by + 49,
                pumping ? GCGuiTheme.AMBER_HOT : (hasRocket ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL), 0.62F, 1, 34);

        // Clean bottom umbilical status strip strictly below the 74px sprite
        String footerKey = hasRocket ? "gui.galacticraft.fuel_loader.umbilical_locked" : "gui.galacticraft.fuel_loader.awaiting_rocket";
        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(footerKey), bx + OLED_W / 2, by + 79,
                hasRocket ? GCGuiTheme.EMERALD : GCGuiTheme.TEXT_MUTED, 0.66F, 1, OLED_W - 10);
    }

    private static void drawClippedFuel(GuiGraphics graphics, int wx, int wy, int ww, int wh, float pct, boolean active, float animSeconds) {
        int fh = Mth.clamp(Math.round(wh * pct), 0, wh);
        if (fh <= 0) {
            return;
        }
        graphics.enableScissor(wx, wy, wx + ww, wy + wh);
        int fy = wy + wh - fh;
        graphics.fillGradient(wx, fy, wx + ww, wy + wh, 0xFFFFE078, 0xFFB86A0E);
        for (int dx = 0; dx < ww; dx++) {
            int waveY = fy + Math.round(Mth.sin(animSeconds * 5.0F + dx * 0.6F) * 0.6F);
            graphics.fill(wx + dx, waveY, wx + dx + 1, waveY + 1, 0xFFFFF6CC);
        }
        if (active && fh > 4) {
            for (int b = 0; b < 3; b++) {
                int by = wy + wh - 2 - Math.floorMod(Math.round(animSeconds * 16.0F + b * 7), Math.max(4, fh - 2));
                graphics.fill(wx + 2 + b * 4, by, wx + 3 + b * 4, by + 1, 0xB8FFFFFF);
            }
        }
        graphics.disableScissor();
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        int rx = this.leftPos + OLED_X + SPRITE_OFF_X + 82;
        int ry = this.topPos + OLED_Y + SPRITE_OFF_Y + 20;
        if (DrawableUtil.mouseIn(mouseX, mouseY, rx - 2, ry - 2, 18, 34)) {
            this.rocketTooltipBuffer.clear();
            FluidResourceSlot loadedTank = this.menu.fluidStorage.slot(FuelLoaderBlockEntity.FUEL_TANK);
            net.minecraft.world.level.material.Fluid previewFluid = (loadedTank.getResource() != null && !loadedTank.isEmpty())
                    ? loadedTank.getResource()
                    : GCFluids.FUEL;
            DisplayUtil.createFluidTooltip(this.rocketTooltipBuffer, previewFluid, null, this.menu.rocketAmount, this.menu.rocketCapacity);
            if (this.menu.rocketOxidizerCapacity > 0L) {
                DisplayUtil.createFluidTooltip(this.rocketTooltipBuffer, GCFluids.LIQUID_OXYGEN, null,
                        this.menu.rocketOxidizerAmount, this.menu.rocketOxidizerCapacity);
            }
            this.setTooltipForNextRenderPass(Lists.transform(this.rocketTooltipBuffer, Component::getVisualOrderText));
        }
    }
}
