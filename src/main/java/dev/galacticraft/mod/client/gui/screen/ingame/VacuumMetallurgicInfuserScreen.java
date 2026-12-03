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
import dev.galacticraft.mod.content.block.entity.machine.VacuumMetallurgicInfuserBlockEntity;
import dev.galacticraft.mod.screen.VacuumMetallurgicInfuserMenu;
import dev.galacticraft.mod.util.Translations;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Modernized aerospace screen for the Vacuum Metallurgic Infuser featuring the 1:1 uncropped
 * RF vacuum bell-jar sprite, spinning vacuum pump rotor, vacuum gauge needle, glowing RF coils,
 * falling plasma droplets, mounted input bays inside the OLED, and external right-corner output.
 */
@Environment(EnvType.CLIENT)
public class VacuumMetallurgicInfuserScreen extends GCMachineScreen<VacuumMetallurgicInfuserBlockEntity, VacuumMetallurgicInfuserMenu> {
    private static final int OLED_X = 46;
    private static final int OLED_Y = 20;
    private static final int OLED_W = 142;
    private static final int OLED_H = 88;

    public VacuumMetallurgicInfuserScreen(VacuumMetallurgicInfuserMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 226;
        this.imageHeight = 200;
        this.capacitorX = 8;
        this.capacitorY = 22;
        this.capacitorHeight = 48;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        if (slot.index == VacuumMetallurgicInfuserBlockEntity.CHARGE_SLOT) {
            return GCGuiTheme.SlotRole.ENERGY;
        }
        if (slot.index == VacuumMetallurgicInfuserBlockEntity.OUTPUT_SLOT) {
            return GCGuiTheme.SlotRole.OUTPUT;
        }
        if (slot.index == VacuumMetallurgicInfuserBlockEntity.INFUSION_AGENT_SLOT) {
            return GCGuiTheme.SlotRole.UPGRADE;
        }
        return GCGuiTheme.SlotRole.INPUT;
    }

    @Override
    protected boolean isSlotMounted(Slot slot) {
        return slot.index == VacuumMetallurgicInfuserBlockEntity.INFUSION_AGENT_SLOT
                || slot.index == VacuumMetallurgicInfuserBlockEntity.BASE_METAL_SLOT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int amount = this.menu.getInfusionAmount();
        int typeId = this.menu.getInfusionTypeId();
        int maxProgress = Math.max(1, this.menu.getMaxProgress());
        int progress = this.menu.getProgress();
        float ratio = Mth.clamp((float) progress / (float) maxProgress, 0.0F, 1.0F);
        boolean active = progress > 0;
        boolean alert = this.isMachineAlert();

        int agentTop = switch (typeId) {
            case 1 -> 0xFF7E8CA0; // Carbon
            case 2 -> 0xFFFF8844; // Alloy/Niobium
            case 3 -> 0xFFC48AFF; // Exotic/Titanium
            default -> 0xFFFF6B6B;
        };
        int agentBot = switch (typeId) {
            case 1 -> 0xFF28303E;
            case 2 -> 0xFF8C3610;
            case 3 -> 0xFF56248C;
            default -> 0xFF921818;
        };
        int alloyCol = switch (typeId) {
            case 1 -> 0xFF9CE6FF;
            case 2 -> 0xFFFFB26E;
            case 3 -> 0xFFE2A6FF;
            default -> 0xFFFF9D6E;
        };
        String agentName = switch (typeId) {
            case 1 -> "Carbon";
            case 2 -> "Alloy";
            case 3 -> "Exotic";
            default -> "Empty";
        };

        // Scissor-clipped vertical reagent buffer tank on left (x=27..37, y=23..75)
        int tankX = this.leftPos + 27;
        int tankY = this.topPos + 23;
        int tankW = 10;
        int tankH = 52;
        GCGuiTheme.drawOledPanel(graphics, tankX - 1, tankY - 1, tankW + 2, tankH + 2, amount > 0 ? agentTop : GCGuiTheme.OLED_BORDER, false);
        if (amount > 0) {
            int fillH = Mth.clamp(Math.round((float) amount / (float) VacuumMetallurgicInfuserBlockEntity.MAX_INFUSION * tankH), 1, tankH);
            graphics.enableScissor(tankX, tankY, tankX + tankW, tankY + tankH);
            graphics.fillGradient(tankX, tankY + tankH - fillH, tankX + tankW, tankY + tankH, agentTop, agentBot);
            graphics.fill(tankX, tankY + tankH - fillH, tankX + tankW, tankY + tankH - fillH + 1, 0xCCFFFFFF);
            graphics.disableScissor();
        }
        graphics.fill(tankX + 2, tankY + 1, tankX + 3, tankY + tankH - 1, 0x26FFFFFF);

        // Exact edge-to-edge conduits: Buffer Tank (38) -> OLED (46), OLED (188) -> Output (200)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 38, this.topPos + 44, 8, agentTop, amount > 0 || active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 54, 12, alloyCol, active, animSeconds, false);

        // Center OLED with 1:1 uncropped 98x72 RF Vacuum Bell-Jar sprite + mounted left input bays
        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, alert ? GCGuiTheme.CORAL : (active ? GCGuiTheme.AMBER : GCGuiTheme.OLED_BORDER), true);

        int sx = bx + 38;
        int sy = by + 2;
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.INFUSER, sx, sy, 98, 72);

        // Internal hardware pipes from mounted Agent (53,30) & Base (53,60) slots into bell jar
        GCGuiTheme.drawPipeFlowH(graphics, bx + 25, sy + 14, 16, agentTop, amount > 0 || active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, bx + 25, sy + 44, 16, GCGuiTheme.CYAN, active, animSeconds, false);

        // Spinning 6-blade vacuum pump rotor & analog vacuum gauge needle
        GCGuiTheme.drawSpinnerBlades(graphics, sx + 72.0F, sy + 60.0F, 6, 4.5F, active ? animSeconds * 12.0F : 0.4F, 0xFF9EC2E6, 0xFF587496, 0xFFE8F4FF);
        GCGuiTheme.drawDialNeedle(graphics, sx + 20.0F, sy + 59.0F, 3.6F, alert ? -0.35F : (active ? (-2.15F + Mth.sin(animSeconds * 6.0F) * 0.08F) : -1.1F), alert ? GCGuiTheme.CORAL : GCGuiTheme.EMERALD);

        // Active RF induction coils, molten ingot glow, and falling reagent plasma droplets
        if (active) {
            for (int turn = 0; turn < 4; turn++) {
                float glow = (0.45F + 0.55F * Mth.sin(animSeconds * 7.0F - turn * 1.1F)) * 0.65F;
                int a = Math.round(glow * 255.0F);
                graphics.fill(sx + 32, sy + 33 + turn * 3, sx + 66, sy + 34 + turn * 3, (a << 24) | 0xFFE076);
            }
            graphics.fill(sx + 36, sy + 30, sx + 62, sy + 33, alloyCol);
            graphics.fill(sx + 38, sy + 29, sx + 60, sy + 31, 0xFFFFF2B8);
            graphics.fill(sx + 48, sy + 20, sx + 50, sy + 30, (0x66 << 24) | (agentTop & 0x00FFFFFF));
            for (int d = 0; d < 3; d++) {
                int dy = sy + 20 + Math.floorMod(Math.round(animSeconds * 18.0F + d * 4), 10);
                graphics.fill(sx + 47, dy, sx + 51, dy + 1, agentTop);
                graphics.fill(sx + 48, dy, sx + 50, dy + 2, 0xFFFFFFFF);
            }
        }

        // Clean bottom progress bar + live agent/vacuum readout strictly below the 72px sprite
        int barX = bx + 6;
        int barY = by + 76;
        int barW = OLED_W - 12;
        graphics.fill(barX, barY, barX + barW, barY + 3, 0xFF101824);
        if (ratio > 0.0F) {
            graphics.fillGradient(barX, barY, barX + Math.round(barW * ratio), barY + 3, agentTop, alloyCol);
        }
        String statusStr = amount > 0
                ? (agentName + " " + amount + "/" + VacuumMetallurgicInfuserBlockEntity.MAX_INFUSION + "mB • RF")
                : "VACUUM STANDBY • 60 gJ/t";
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(statusStr), bx + OLED_W / 2, by + 81,
                active ? GCGuiTheme.AMBER_HOT : (amount > 0 ? agentTop : GCGuiTheme.TEXT_MUTED), 0.66F, 1, OLED_W - 10);

        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(Translations.Ui.OUTPUT_LABEL), this.leftPos + 208, this.topPos + 68, GCGuiTheme.EMERALD, 0.68F, 1, 24);
    }
}
