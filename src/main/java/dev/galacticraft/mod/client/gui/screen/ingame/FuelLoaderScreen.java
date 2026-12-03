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
import dev.galacticraft.machinelib.client.api.util.DisplayUtil;
import dev.galacticraft.machinelib.client.api.util.GraphicsUtil;
import dev.galacticraft.mod.client.gui.screen.base.GCMachineScreen;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.GCFluids;
import dev.galacticraft.mod.content.block.entity.machine.FuelLoaderBlockEntity;
import dev.galacticraft.mod.screen.FuelLoaderMenu;
import dev.galacticraft.mod.util.DrawableUtil;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.ArrayList;
import java.util.List;

/**
 * Modernized aerospace screen for the Fuel Loader featuring strict scissor-clipped fuel glass
 * tanks (zero fluid leakage), animated pump conduit into the docked rocket fuel preview tank,
 * and live rocket pad status.
 */
@Environment(EnvType.CLIENT)
public class FuelLoaderScreen extends GCMachineScreen<FuelLoaderBlockEntity, FuelLoaderMenu> {
    private static final int ROCKET_TANK_X = 144;
    private static final int ROCKET_TANK_Y = 22;
    private static final int ROCKET_TANK_W = 16;
    private static final int ROCKET_TANK_H = 44;

    private final List<Component> rocketTooltipBuffer = new ArrayList<>(3);

    public FuelLoaderScreen(FuelLoaderMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.capacitorX = 8;
        this.capacitorY = 17;
        this.capacitorHeight = 42;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        return slot.index == FuelLoaderBlockEntity.CHARGE_SLOT ? GCGuiTheme.SlotRole.ENERGY : GCGuiTheme.SlotRole.INPUT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        boolean hasRocket = this.menu.rocketCapacity > 0;
        boolean pumping = this.menu.getProgress() > 0 && hasRocket;

        // Connected fuel transfer conduit from internal tank (107) to docked rocket fuel preview (143)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 107, this.topPos + 42, 36, GCGuiTheme.AMBER_HOT, pumping, animSeconds, false);

        // Docked Rocket Fuel Tank Preview (strictly clipped inside Dark-OLED glass viewport!)
        int rx = this.leftPos + ROCKET_TANK_X;
        int ry = this.topPos + ROCKET_TANK_Y;
        boolean hoveredRocket = DrawableUtil.mouseIn(mouseX, mouseY, rx - 1, ry - 1, ROCKET_TANK_W + 2, ROCKET_TANK_H + 2);
        GCGuiTheme.drawTankFrame(graphics, rx, ry, ROCKET_TANK_W, ROCKET_TANK_H, hoveredRocket);

        if (hasRocket && this.menu.rocketAmount > 0) {
            graphics.enableScissor(rx, ry, rx + ROCKET_TANK_W, ry + ROCKET_TANK_H);
            GraphicsUtil.drawFluid(graphics, rx, ry, ROCKET_TANK_W, ROCKET_TANK_H, this.menu.rocketCapacity, FluidVariant.of(GCFluids.FUEL), this.menu.rocketAmount);
            graphics.disableScissor();
        }
        float rocketRatio = hasRocket ? Mth.clamp((float) ((double) this.menu.rocketAmount / (double) Math.max(1L, this.menu.rocketCapacity)), 0.0F, 1.0F) : 0.0F;
        GCGuiTheme.drawTankOverlay(graphics, rx, ry, ROCKET_TANK_W, ROCKET_TANK_H, rocketRatio, true, false, pumping, animSeconds);

        // Rocket link status pill below rocket tank
        int badgeX = this.leftPos + 132;
        int badgeY = this.topPos + 70;
        GCGuiTheme.drawOledPanel(graphics, badgeX, badgeY, 36, 11, hasRocket ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL, false);
        String tag = hasRocket ? (Math.round(rocketRatio * 100.0F) + "%") : "NO PAD";
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(tag), badgeX + 18, badgeY + 3, hasRocket ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL, 0.7F, 1, 32);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        int rx = this.leftPos + ROCKET_TANK_X;
        int ry = this.topPos + ROCKET_TANK_Y;
        if (DrawableUtil.mouseIn(mouseX, mouseY, rx - 1, ry - 1, ROCKET_TANK_W + 2, ROCKET_TANK_H + 2)) {
            this.rocketTooltipBuffer.clear();
            DisplayUtil.createFluidTooltip(this.rocketTooltipBuffer, GCFluids.FUEL, null, this.menu.rocketAmount, this.menu.rocketCapacity);
            this.setTooltipForNextRenderPass(Lists.transform(this.rocketTooltipBuffer, Component::getVisualOrderText));
        }
    }
}
