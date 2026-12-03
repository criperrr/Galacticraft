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
import com.mojang.blaze3d.systems.RenderSystem;
import dev.galacticraft.machinelib.client.api.util.DisplayUtil;
import dev.galacticraft.machinelib.client.api.util.GraphicsUtil;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.GCFluids;
import dev.galacticraft.mod.content.entity.ScalableFuelLevel;
import dev.galacticraft.mod.screen.ParachestMenu;
import dev.galacticraft.mod.util.DrawableUtil;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import java.util.ArrayList;
import java.util.List;

/**
 * Classic Minecraft Parachest cargo capsule screen wrapped in an orbital titanium frame with
 * red-and-white parachute canopy trim, suspension rigging lines, and a recessed Dark-OLED fuel tank.
 */
public class ParachestScreen extends AbstractContainerScreen<ParachestMenu> {
    private static final ResourceLocation[] PARACHEST_TEXTURES = new ResourceLocation[4];

    static {
        for (int i = 0; i < 4; i++) {
            PARACHEST_TEXTURES[i] = Constant.id("textures/gui/chest_" + i * 18 + ".png");
        }
    }

    private final int inventorySlots;

    public ParachestScreen(ParachestMenu abstractContainerMenu, Inventory inventory, Component component) {
        super(abstractContainerMenu, inventory, component);
        this.inventorySlots = abstractContainerMenu.getContainer().getContainerSize();
        this.imageHeight = 146 + this.inventorySlots * 2;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = this.imageHeight - 103 + (this.inventorySlots == 3 ? 2 : 4);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float f, int mouseX, int mouseY) {
        ResourceLocation texture = PARACHEST_TEXTURES[(this.inventorySlots - 3) / 18];
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        int i = (this.width - this.imageWidth) / 2;
        int j = (this.height - this.imageHeight) / 2;

        // Outer aerospace titanium capsule bezel + red-and-white parachute canopy scallop banner
        GCGuiTheme.drawChassis(graphics, i - 6, j - 10, this.imageWidth + 12, this.imageHeight + 16);
        for (int sx = 0; sx < this.imageWidth - 4; sx += 12) {
            int segW = Math.min(6, this.imageWidth - 4 - sx);
            graphics.fill(i + 2 + sx, j - 7, i + 2 + sx + segW, j - 3, 0xFFE85442);
            graphics.fill(i + 2 + sx, j - 7, i + 2 + sx + segW, j - 6, 0xFFFF8A78);
            if (sx + 6 < this.imageWidth - 4) {
                int w2 = Math.min(6, this.imageWidth - 4 - (sx + 6));
                graphics.fill(i + 8 + sx, j - 7, i + 8 + sx + w2, j - 3, 0xFFEBF2FA);
            }
        }
        // Subtle parachute suspension cords anchoring the classic chest inside the capsule frame
        GCGuiTheme.drawSegment(graphics, i - 3, j - 2, i + 3, j + 4, 1, 0x99DCEAFA);
        GCGuiTheme.drawSegment(graphics, i + this.imageWidth + 2, j - 2, i + this.imageWidth - 4, j + 4, 1, 0x99DCEAFA);
        GCGuiTheme.drawOutline(graphics, i - 1, j - 1, this.imageWidth + 2, this.imageHeight + 2, GCGuiTheme.AMBER);

        // Authentic Minecraft chest interior
        graphics.blit(texture, i, j, 0, 0, this.imageWidth, this.imageHeight);

        var container = getMenu().getContainer();
        if (container instanceof ScalableFuelLevel scalable) {
            final int width = 34;
            final int height = 28;
            final int tankX = i + 17;
            final int tankY = j + (this.inventorySlots == 3 ? 40 : 42) - height + this.inventorySlots * 2;
            final long capacity = FluidConstants.BUCKET * 5;
            final long amount = (long) scalable.getScaledFuelLevel(capacity);

            GCGuiTheme.drawTankFrame(graphics, tankX, tankY, width, height, DrawableUtil.mouseIn(mouseX, mouseY, tankX - 1, tankY - 1, width + 2, height + 2));
            if (amount > 0) {
                graphics.enableScissor(tankX, tankY, tankX + width, tankY + height);
                GraphicsUtil.drawFluid(graphics, tankX, tankY, width, height, capacity, FluidVariant.of(GCFluids.FUEL), amount);
                graphics.disableScissor();
            }

            boolean primary = true;
            for (int y = tankY + height - 3; y > tankY; y -= 3) {
                graphics.hLine(tankX, tankX + (primary ? 9 : 7), y, 0xFFB31212);
                primary = !primary;
            }

            if (DrawableUtil.mouseIn(mouseX, mouseY, tankX - 1, tankY - 1, width + 2, height + 2)) {
                RenderSystem.disableDepthTest();
                graphics.fill(tankX, tankY, tankX + width, tankY + height, 0x80ffffff);
                RenderSystem.enableDepthTest();

                List<Component> list = new ArrayList<>();
                DisplayUtil.createFluidTooltip(list, GCFluids.FUEL, null, amount, capacity);
                this.setTooltipForNextRenderPass(Lists.transform(list, Component::getVisualOrderText));
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
