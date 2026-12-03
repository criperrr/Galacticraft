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
 * Modernized aerospace screen for the Isotopic Centrifuge featuring the 1:1 uncropped 3-column
 * Zippe cascade sprite, high-speed spinning rotor shimmer bands, analog RPM needle, connected
 * input/enriched/tailings gas tanks, and auxiliary coil/solid/byproduct bays.
 */
@Environment(EnvType.CLIENT)
public class IsotopicCentrifugeScreen extends GCMachineScreen<IsotopicCentrifugeBlockEntity, IsotopicCentrifugeMenu> {
    private static final int OLED_X = 46;
    private static final int OLED_Y = 19;
    private static final int OLED_W = 110;
    private static final int OLED_H = 76;

    public IsotopicCentrifugeScreen(IsotopicCentrifugeMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 226;
        this.imageHeight = 204;
        this.capacitorX = 5;
        this.capacitorY = 22;
        this.capacitorHeight = 48;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        if (slot.index == IsotopicCentrifugeBlockEntity.CHARGE_SLOT) {
            return GCGuiTheme.SlotRole.ENERGY;
        }
        if (slot.index == IsotopicCentrifugeBlockEntity.COIL_SLOT) {
            return GCGuiTheme.SlotRole.UPGRADE;
        }
        if (slot.index == IsotopicCentrifugeBlockEntity.BYPRODUCT_SLOT
                || slot.index == IsotopicCentrifugeBlockEntity.OUTPUT_CANISTER_SLOT
                || slot.index == IsotopicCentrifugeBlockEntity.TAILINGS_CANISTER_SLOT) {
            return GCGuiTheme.SlotRole.OUTPUT;
        }
        return GCGuiTheme.SlotRole.INPUT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int rpm = this.menu.getRotorRpm();
        boolean locked = rpm >= IsotopicCentrifugeBlockEntity.TARGET_RPM;
        int progress = this.menu.getProgress();
        boolean active = progress > 0 || rpm > 0;

        // Connected gas circuit: Input SV Tank (41) -> Zippe Cascade OLED (46) -> Enriched (168) + Tailings (196)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 41, this.topPos + 34, 5, 0xFF78E8FF, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 41, this.topPos + 56, 5, 0xFF78E8FF, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 34, 12, GCGuiTheme.EMERALD, locked || progress > 0, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 56, 40, GCGuiTheme.INDIGO, locked || progress > 0, animSeconds, false);

        // Center 3-Column Zippe Centrifuge OLED
        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, locked ? GCGuiTheme.EMERALD : (active ? GCGuiTheme.CYAN : GCGuiTheme.OLED_BORDER), true);

        // 1:1 uncropped 104x74 Zippe cascade sprite
        int sx = bx + 3;
        int sy = by + 1;
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.ISOTOPIC_CENTRIFUGE, sx, sy, 104, 74);

        if (active) {
            float speedScale = Mth.clamp((float) rpm / (float) Math.max(1, IsotopicCentrifugeBlockEntity.MAX_RPM), 0.25F, 1.0F);
            int[] cols = {16, 46, 76};
            for (int cx0 : cols) {
                int sh = Math.floorMod(Math.round(animSeconds * (18.0F + speedScale * 20.0F)) + cx0, 10);
                graphics.fill(sx + cx0 + sh, sy + 21, sx + cx0 + sh + 2, sy + 47, 0x9E5CF5A8);
                int sh2 = (sh + 5) % 10;
                graphics.fill(sx + cx0 + sh2, sy + 21, sx + cx0 + sh2 + 1, sy + 47, 0xD2DCFFEE);
            }
        }
        float rpmFrac = Mth.clamp((float) rpm / (float) Math.max(1, IsotopicCentrifugeBlockEntity.MAX_RPM), 0.0F, 1.0F);
        GCGuiTheme.drawDialNeedle(graphics, sx + 52.0F, sy + 63.0F, 3.8F, -2.3F + rpmFrac * 1.85F, locked ? GCGuiTheme.EMERALD : GCGuiTheme.AMBER_HOT);

        // Compact RPM readout pill beside the 3 bottom auxiliary slots (COIL 46, IN 66, BYP 86)
        GCGuiTheme.drawOledPanel(graphics, this.leftPos + 106, this.topPos + 97, 50, 16, locked ? GCGuiTheme.EMERALD : GCGuiTheme.OLED_BORDER, false);
        int rpmColor = locked ? GCGuiTheme.EMERALD : (rpm > 0 ? GCGuiTheme.AMBER_HOT : GCGuiTheme.TEXT_MUTED);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal((rpm / 1000) + "k RPM"), this.leftPos + 131, this.topPos + 100, rpmColor, 0.68F, 1, 46);
        int rpmFill = Mth.clamp(Math.round(rpmFrac * 44.0F), 0, 44);
        graphics.fill(this.leftPos + 109, this.topPos + 109, this.leftPos + 153, this.topPos + 111, 0xFF0A0F16);
        if (rpmFill > 0) {
            graphics.fill(this.leftPos + 109, this.topPos + 109, this.leftPos + 109 + rpmFill, this.topPos + 111, rpmColor);
        }

        // Gas tank labels under the 3 real tanks
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("SV"), this.leftPos + 30, this.topPos + 97, GCGuiTheme.CYAN, 0.68F, 1, 18);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("3He"), this.leftPos + 176, this.topPos + 97, GCGuiTheme.EMERALD, 0.68F, 1, 18);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("4He"), this.leftPos + 204, this.topPos + 97, GCGuiTheme.INDIGO, 0.68F, 1, 18);
    }
}
