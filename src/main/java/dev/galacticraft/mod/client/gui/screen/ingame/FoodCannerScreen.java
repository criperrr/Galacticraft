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
import dev.galacticraft.mod.content.block.entity.machine.FoodCannerBlockEntity;
import dev.galacticraft.mod.network.c2s.EjectCanPayload;
import dev.galacticraft.mod.screen.FoodCannerMenu;
import dev.galacticraft.mod.util.DrawableUtil;
import dev.galacticraft.mod.util.Translations;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import static dev.galacticraft.mod.Constant.FoodCanner.MAX_PROGRESS;

/**
 * Modernized aerospace screen for the Food Canner featuring the 1:1 uncropped motorized roller
 * conveyor and UV-C vacuum canning bay sprite, moving tin cans gliding left-to-right across the
 * rollers through filling, UV-C sterilization, and vacuum press sealing, all 20 real slots,
 * click-to-eject on the active can slot, and external output port.
 */
@Environment(EnvType.CLIENT)
public class FoodCannerScreen extends GCMachineScreen<FoodCannerBlockEntity, FoodCannerMenu> {
    private static final int OLED_X = 102;
    private static final int OLED_Y = 19;
    private static final int OLED_W = 98;
    private static final int OLED_H = 74;

    public FoodCannerScreen(FoodCannerMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 226;
        this.imageHeight = 200;
        this.capacitorX = 8;
        this.capacitorY = 22;
        this.capacitorHeight = 44;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        if (slot.index == FoodCannerBlockEntity.CHARGE_SLOT) {
            return GCGuiTheme.SlotRole.ENERGY;
        }
        if (slot.index == FoodCannerBlockEntity.OUTPUT_SLOT) {
            return GCGuiTheme.SlotRole.OUTPUT;
        }
        if (slot.index == FoodCannerBlockEntity.STORAGE_SLOT) {
            return GCGuiTheme.SlotRole.FUEL;
        }
        return GCGuiTheme.SlotRole.INPUT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int progress = this.menu.getProgress();
        boolean active = progress > 0 || this.isMachineActive();
        boolean alert = this.isMachineAlert();

        // Exact conduits: Food grid (98) -> Canner OLED (102), OLED (200) -> Output Slot (204)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 98, this.topPos + 54, 4, GCGuiTheme.CYAN, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 54, 4, GCGuiTheme.EMERALD, active, animSeconds, false);

        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, alert ? GCGuiTheme.CORAL : (active ? GCGuiTheme.EMERALD : GCGuiTheme.OLED_BORDER), false);

        // 1:1 uncropped 96x72 canning chamber sprite
        int sx = bx + 1;
        int sy = by + 1;
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.FOOD_CANNER, sx, sy, 96, 72);

        // Continuous motorized conveyor cycle: 0..0.22 roll-in -> 0.22..0.42 fill -> 0.42..0.60 UV-C -> 0.60..0.78 press seal -> 0.78..1.0 roll-out
        float masterU = progress > 0
                ? Mth.clamp(progress / (float) MAX_PROGRESS, 0.0F, 0.999F)
                : (active ? ((animSeconds * 0.28F) % 1.0F) : 0.50F);
        float canX;
        int phase;
        if (masterU < 0.22F) {
            canX = sx + 8.0F + (masterU / 0.22F) * 31.0F;
            phase = 1;
        } else if (masterU < 0.42F) {
            canX = sx + 39.0F;
            phase = 1;
        } else if (masterU < 0.60F) {
            canX = sx + 39.0F;
            phase = 2;
        } else if (masterU < 0.78F) {
            canX = sx + 39.0F;
            phase = 3;
        } else {
            canX = sx + 39.0F + ((masterU - 0.78F) / 0.22F) * 48.0F;
            phase = 4;
        }
        boolean beltMoving = active && (masterU < 0.22F || masterU >= 0.78F);

        if (active) {
            int rShift = Math.floorMod(Math.round(animSeconds * (beltMoving ? 24.0F : 4.0F)), 6);
            for (int rx = 11; rx < 83; rx += 9) {
                graphics.fill(sx + rx + (rShift % 5), sy + 56, sx + rx + (rShift % 5) + 1, sy + 61, 0xFFE8F6FF);
            }
        }

        // Clipped moving tin cans + fill particles + UV-C scan + vacuum sealing piston
        graphics.enableScissor(sx + 10, sy + 14, sx + 86, sy + 54);
        if (active && masterU > 0.78F) {
            int nextX = Math.round(sx - 16.0F + ((masterU - 0.78F) / 0.22F) * 24.0F);
            GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.TIN_CAN, nextX, sy + 30, 18, 22);
        }
        int cx = Math.round(canX);
        graphics.fill(cx - 2, sy + 50, cx + 20, sy + 53, 0x9E000000);
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.TIN_CAN, cx, sy + 30, 18, 22);
        float fillPct = masterU < 0.22F ? 0.1F : (masterU < 0.42F ? (masterU - 0.22F) / 0.20F : 1.0F);
        graphics.fill(cx + 4, sy + 40, cx + 4 + Math.round(10.0F * fillPct), sy + 42, masterU >= 0.78F ? 0xFF6EFFB0 : 0xFFFFD666);

        if (active && phase == 1 && masterU >= 0.22F) {
            for (int f = 0; f < 3; f++) {
                float fl = (((masterU - 0.22F) * 10.0F + f * 0.33F) % 1.0F);
                int fx = sx + Math.round(22.0F + fl * 20.0F);
                int fy = sy + Math.round(18.0F + fl * fl * 14.0F);
                graphics.fill(fx, fy, fx + 3, fy + 2, (f % 2 != 0) ? 0xFFE8B24A : 0xFFFF6B62);
            }
        }
        if (active && phase == 2) {
            graphics.fill(sx + 15, sy + 22, sx + 19, sy + 44, 0xEBB4FCFF);
            graphics.fill(sx + 77, sy + 22, sx + 81, sy + 44, 0xEBB4FCFF);
            graphics.fill(sx + 19, sy + 21, sx + 77, sy + 49, 0x2E38D9F5);
            int scanY = sy + 24 + Math.round(Mth.sin(((masterU - 0.42F) / 0.18F) * Mth.PI) * 24.0F);
            graphics.fill(sx + 20, scanY, sx + 76, scanY + 1, 0xFFB8FFFF);
        }
        int drop = (active && phase == 3) ? Math.round(Mth.sin(((masterU - 0.60F) / 0.18F) * Mth.PI) * 11.0F) : 0;
        int pistonY = sy + 20 + drop;
        graphics.fill(sx + 42, sy + 18, sx + 54, pistonY, 0xFF435266);
        graphics.fill(sx + 36, pistonY, sx + 60, pistonY + 4, 0xFF92AAC7);
        graphics.fill(sx + 36, pistonY, sx + 60, pistonY + 1, 0xFFDCEBFF);
        if (active && phase == 3 && drop >= 9) {
            graphics.fill(sx + 25, sy + 30, sx + 32, sy + 33, 0xBFE1F4FF);
            graphics.fill(sx + 64, sy + 30, sx + 71, sy + 33, 0xBFE1F4FF);
        }
        graphics.disableScissor();

        GCGuiTheme.drawDialNeedle(graphics, sx + 68.0F, sy + 7.0F, 2.5F, (active && phase == 3) ? -0.3F : -1.4F, GCGuiTheme.EMERALD);

        // Compact live stage readout panel beside Empty/Current can slots below the OLED
        GCGuiTheme.drawOledPanel(graphics, this.leftPos + 148, this.topPos + 96, 52, 16, GCGuiTheme.OLED_BORDER, false);
        String stage = !active ? "IDLE" : (beltMoving ? "BELT >>" : (phase == 1 ? "FILLING" : (phase == 2 ? "UV-C" : "SEALING")));
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(stage), this.leftPos + 174, this.topPos + 101,
                !active ? GCGuiTheme.TEXT_MUTED : (phase == 2 ? GCGuiTheme.CYAN : GCGuiTheme.EMERALD), 0.70F, 1, 48);

        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(Translations.Ui.OUTPUT_LABEL), this.leftPos + 212, this.topPos + 68, GCGuiTheme.EMERALD, 0.68F, 1, 22);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (DrawableUtil.mouseIn(mouseX, mouseY, this.leftPos + FoodCannerBlockEntity.SCREEN_CURRENT_X - 1, this.topPos + FoodCannerBlockEntity.SCREEN_CURRENT_Y - 1, 18, 18)) {
            ClientPlayNetworking.send(new EjectCanPayload());
            this.playButtonSound();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
