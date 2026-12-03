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
import dev.galacticraft.mod.content.block.entity.machine.IsotopicCentrifugeBlockEntity;
import dev.galacticraft.mod.screen.IsotopicCentrifugeMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Modernized aerospace screen for the Isotopic Centrifuge featuring pause-safe spinning magnetic
 * rotor telemetry, connected gas conduits bridging the input tank through the centrifuge core
 * into both enriched 3He and 4He tailings tanks, and a segmented RPM tachometer.
 */
@Environment(EnvType.CLIENT)
public class IsotopicCentrifugeScreen extends GCMachineScreen<IsotopicCentrifugeBlockEntity, IsotopicCentrifugeMenu> {
    public IsotopicCentrifugeScreen(IsotopicCentrifugeMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 176;
        this.imageHeight = 192;
        this.capacitorX = 8;
        this.capacitorY = 20;
        this.capacitorHeight = 48;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        if (slot.index == IsotopicCentrifugeBlockEntity.CHARGE_SLOT) {
            return GCGuiTheme.SlotRole.ENERGY;
        }
        if (slot.index == IsotopicCentrifugeBlockEntity.BYPRODUCT_SLOT || slot.index == IsotopicCentrifugeBlockEntity.OUTPUT_CANISTER_SLOT || slot.index == IsotopicCentrifugeBlockEntity.TAILINGS_CANISTER_SLOT) {
            return GCGuiTheme.SlotRole.OUTPUT;
        }
        return GCGuiTheme.SlotRole.INPUT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int rpm = this.menu.getRotorRpm();
        boolean locked = rpm >= IsotopicCentrifugeBlockEntity.TARGET_RPM;
        int maxProgress = Math.max(1, this.menu.getMaxProgress());
        int progress = this.menu.getProgress();
        boolean active = progress > 0 || rpm > 0;

        // Connected conduits: Input Tank (48) -> Rotor/Core -> Enriched 3He Tank (126) -> 4He Tank (150)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 48, this.topPos + 28, 6, GCGuiTheme.AMBER_HOT, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 119, this.topPos + 28, 7, GCGuiTheme.CYAN, locked || progress > 0, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 142, this.topPos + 28, 8, GCGuiTheme.TEXT_MUTED, locked || progress > 0, animSeconds, false);

        // Separation progress OLED bar
        int barX = this.leftPos + 90;
        int barY = this.topPos + 27;
        int barW = 28;
        int barH = 8;
        GCGuiTheme.drawOledPanel(graphics, barX - 1, barY - 1, barW + 2, barH + 2, locked ? GCGuiTheme.CYAN : GCGuiTheme.OLED_BORDER, false);
        int fill = Mth.clamp(Math.round((float) progress / (float) maxProgress * barW), 0, barW);
        if (fill > 0) {
            graphics.enableScissor(barX, barY, barX + barW, barY + barH);
            graphics.fillGradient(barX, barY, barX + fill, barY + barH, GCGuiTheme.CYAN, 0xFF1590C8);
            graphics.disableScissor();
        }

        // Pause-safe spinning magnetic rotor indicator
        int rotorCx = this.leftPos + 59;
        int rotorCy = this.topPos + 30;
        GCGuiTheme.drawOledPanel(graphics, rotorCx - 5, rotorCy - 5, 11, 11, locked ? GCGuiTheme.CYAN : GCGuiTheme.OLED_BORDER, false);
        float speedScale = Mth.clamp((float) rpm / (float) IsotopicCentrifugeBlockEntity.MAX_RPM, 0.0F, 1.0F);
        float ang = rpm > 0 ? animSeconds * (4.0F + speedScale * 18.0F) : 0.0F;
        int rx = rotorCx + Math.round(Mth.cos(ang) * 3.5F);
        int ry = rotorCy + Math.round(Mth.sin(ang) * 3.5F);
        int rx2 = rotorCx - Math.round(Mth.cos(ang) * 3.5F);
        int ry2 = rotorCy - Math.round(Mth.sin(ang) * 3.5F);
        int dotCol = locked ? GCGuiTheme.CYAN : GCGuiTheme.AMBER;
        graphics.fill(rx, ry, rx + 1, ry + 1, dotCol);
        graphics.fill(rx2, ry2, rx2 + 1, ry2 + 1, dotCol);
        graphics.fill(rotorCx, rotorCy, rotorCx + 1, rotorCy + 1, GCGuiTheme.TEXT_PRIMARY);

        // Dark-OLED RPM telemetry readout & tachometer
        int panelX = this.leftPos + 54;
        int panelY = this.topPos + 74;
        GCGuiTheme.drawOledPanel(graphics, panelX, panelY, 66, 20, locked ? GCGuiTheme.CYAN : GCGuiTheme.OLED_BORDER, true);
        int rpmColor = locked ? GCGuiTheme.CYAN : (rpm > 0 ? GCGuiTheme.AMBER_HOT : GCGuiTheme.TEXT_MUTED);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal((rpm / 1000) + "k RPM"), panelX + 4, panelY + 3, rpmColor, 0.82F, 0, 58);

        int rpmBarX = panelX + 3;
        int rpmBarY = panelY + 13;
        int rpmBarW = 60;
        graphics.fill(rpmBarX, rpmBarY, rpmBarX + rpmBarW, rpmBarY + 4, 0xFF0A0F16);
        int rpmFill = Mth.clamp(Math.round((float) rpm / (float) IsotopicCentrifugeBlockEntity.MAX_RPM * rpmBarW), 0, rpmBarW);
        if (rpmFill > 0) {
            int topCol = locked ? GCGuiTheme.CYAN : GCGuiTheme.AMBER_HOT;
            int botCol = locked ? 0xFF1084B8 : 0xFFD97418;
            graphics.fillGradient(rpmBarX, rpmBarY, rpmBarX + rpmFill, rpmBarY + 4, topCol, botCol);
        }

        // Tank pill badges
        GCGuiTheme.drawOledPanel(graphics, this.leftPos + 30, this.topPos + 94, 20, 11, GCGuiTheme.OLED_BORDER, false);
        GCGuiTheme.drawOledPanel(graphics, this.leftPos + 124, this.topPos + 94, 20, 11, GCGuiTheme.OLED_BORDER, false);
        GCGuiTheme.drawOledPanel(graphics, this.leftPos + 148, this.topPos + 94, 20, 11, GCGuiTheme.OLED_BORDER, false);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("SV"), this.leftPos + 40, this.topPos + 96, GCGuiTheme.AMBER_HOT, 0.75F, 1, 18);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("3He"), this.leftPos + 134, this.topPos + 96, GCGuiTheme.CYAN, 0.75F, 1, 18);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("4He"), this.leftPos + 158, this.topPos + 96, GCGuiTheme.TEXT_MUTED, 0.75F, 1, 18);
    }
}
