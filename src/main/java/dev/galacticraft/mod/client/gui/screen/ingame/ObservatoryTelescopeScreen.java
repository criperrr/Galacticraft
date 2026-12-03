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
import dev.galacticraft.mod.client.render.astro.ClientTelescopeController;
import dev.galacticraft.mod.content.block.entity.machine.ObservatoryTelescopeBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.ObservatoryTelescopeBlockEntity.ObservatoryTarget;
import dev.galacticraft.mod.network.c2s.ResearchMachineActionPayload;
import dev.galacticraft.mod.research.ClientResearchCache;
import dev.galacticraft.mod.screen.ObservatoryTelescopeMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

/**
 * Modernized V4 Observatory Control Console ({@code 248x214}) for {@code OBSERVATORY_TELESCOPE}:
 * live Dark-OLED Sky Dome Polar Radar with celestial target icons, Aperture and Altitude Airmass
 * telemetry, Primary Optics and Auxiliary Drive upgrade bays, and an elevated metallic
 * {@code ENTER 1ST-PERSON EYEPIECE} launch bar.
 */
@Environment(EnvType.CLIENT)
public class ObservatoryTelescopeScreen extends GCMachineScreen<ObservatoryTelescopeBlockEntity, ObservatoryTelescopeMenu> {
    private static final int SCREEN_W = 248;
    private static final int SCREEN_H = 214;

    public ObservatoryTelescopeScreen(ObservatoryTelescopeMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = SCREEN_W;
        this.imageHeight = SCREEN_H;
        this.capacitorX = 8;
        this.capacitorY = 24;
        this.titleLabelX = 16;
        this.titleLabelY = 5;
        this.inventoryLabelX = 44;
        this.inventoryLabelY = 120;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        int idx = slot.getContainerSlot();
        if (idx == ObservatoryTelescopeBlockEntity.CHARGE_SLOT) {
            return GCGuiTheme.SlotRole.ENERGY;
        }
        if (idx == ObservatoryTelescopeBlockEntity.OPTICS_SLOT) {
            return GCGuiTheme.SlotRole.INPUT;
        }
        if (idx == ObservatoryTelescopeBlockEntity.AUX_DRIVE_SLOT) {
            return GCGuiTheme.SlotRole.UPGRADE;
        }
        return GCGuiTheme.SlotRole.GENERIC;
    }

    @Override
    protected boolean isSlotMounted(Slot slot) {
        int idx = slot.getContainerSlot();
        return idx == ObservatoryTelescopeBlockEntity.OPTICS_SLOT
                || idx == ObservatoryTelescopeBlockEntity.AUX_DRIVE_SLOT;
    }

    @Override
    protected void drawTitle(@NotNull GuiGraphics graphics) {
        GCGuiTheme.drawStatusLed(graphics, 8, 6, this.getStatusLedColor(), this.lastAnimSeconds);
        graphics.drawString(this.font, "OBSERVATORY CONTROL", 16, 5, GCGuiTheme.TEXT_PRIMARY, false);
    }

    @Override
    protected void renderForeground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.renderForeground(graphics, mouseX, mouseY, delta);
        if (this.menu.itemStorage.slot(ObservatoryTelescopeBlockEntity.OPTICS_SLOT).isEmpty()) {
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("OPT"), this.leftPos + 228, this.topPos + 37, 0xFF536B85, 0.72F, 1, 16);
        }
        if (this.menu.itemStorage.slot(ObservatoryTelescopeBlockEntity.AUX_DRIVE_SLOT).isEmpty()) {
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("AUX"), this.leftPos + 228, this.topPos + 67, 0xFF536B85, 0.72F, 1, 16);
        }
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int x = this.leftPos;
        int y = this.topPos;

        int clarity = this.menu.getOpticalClarityPct();
        int reachTier = this.menu.getMaxReachTier();
        int aperture = this.menu.getApertureTier();
        int optics = this.menu.getOpticsTier();
        int aux = this.menu.getAuxDriveType();
        float airmass = this.menu.getAirmassHundredths() / 100.0F;
        boolean skyClear = this.menu.getSkyClearFlag() != 0;
        boolean nightOrSpace = this.menu.getNightOrSpaceFlag() != 0;
        ObservatoryTarget target = ObservatoryTelescopeBlockEntity.TARGETS.get(
                Math.floorMod(this.menu.getSelectedTargetIndex(), ObservatoryTelescopeBlockEntity.TARGETS.size())
        );

        // Header Aperture Pill + Clarity LED
        String apBadge = aperture == 3 ? "3x3 CASSEGRAIN" : (aperture == 2 ? "2x2 REFLECTOR" : "1x2 REFRACTOR");
        int apW = Math.min(72, this.font.width(apBadge) + 8);
        int apX = x + SCREEN_W - apW - 14;
        graphics.fill(apX, y + 3, apX + apW, y + 14, 0xFF0B2030);
        GCGuiTheme.drawOutline(graphics, apX, y + 3, apW, 11, aperture >= 2 ? GCGuiTheme.EMERALD : GCGuiTheme.CYAN);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(apBadge), apX + apW / 2, y + 6,
                aperture >= 2 ? GCGuiTheme.EMERALD : GCGuiTheme.CYAN, 0.72F, 1, apW - 6);
        graphics.fill(x + SCREEN_W - 10, y + 4, x + SCREEN_W - 6, y + 13,
                !skyClear ? GCGuiTheme.CORAL : (clarity >= 65 ? GCGuiTheme.EMERALD : GCGuiTheme.AMBER_HOT));

        // Center-Left Dark-OLED Sky Dome & Atmosphere Radar Panel (x+30..146, y+24..96, 116x72)
        int rx = x + 30;
        int ry = y + 24;
        int rw = 116;
        int rh = 72;
        GCGuiTheme.drawOledPanel(graphics, rx, ry, rw, rh, skyClear ? GCGuiTheme.CYAN : GCGuiTheme.CORAL, false);

        // Subtle starfield inside left polar radar half
        for (int i = 0; i < 16; i++) {
            int sx = rx + 4 + ((i * 23 + 7) % 52);
            int sy = ry + 4 + ((i * 19 + 5) % 62);
            int alpha = (int) ((0.35F + 0.65F * (0.5F + 0.5F * Mth.sin(animSeconds * 2.5F + i))) * 150.0F);
            graphics.fill(sx, sy, sx + 1, sy + 1, (alpha << 24) | 0xDDEEFF);
        }

        // Circular polar sky dome diagram on left half
        int dcx = rx + 30;
        int dcy = ry + 36;
        drawCircleOutline(graphics, dcx, dcy, 24, 0xFF1F3E5C);
        drawCircleOutline(graphics, dcx, dcy, 12, 0xFF162D44);
        graphics.fill(dcx - 24, dcy, dcx + 25, dcy + 1, 0x4438D9F5);
        graphics.fill(dcx, dcy - 24, dcx + 1, dcy + 25, 0x4438D9F5);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("N"), dcx, ry + 3, GCGuiTheme.CYAN, 0.72F, 1, 10);

        // Current physical telescope aim vector + target celestial planet icon
        float yawRad = (float) Math.toRadians(this.menu.be.getAimYawDeg());
        float zenithFrac = Mth.clamp((90.0F + this.menu.be.getAimPitchDeg()) / 90.0F, 0.05F, 0.90F);
        int tx = dcx + Math.round(Mth.sin(yawRad) * 20.0F * zenithFrac);
        int ty = dcy - Math.round(Mth.cos(yawRad) * 20.0F * zenithFrac);
        ResourceLocation planetTex = targetPlanetSprite(target.shortCode());
        int texSize = planetTex == GCGuiSprites.EARTH ? 36 : (planetTex == GCGuiSprites.JUPITER ? 32 : (planetTex == GCGuiSprites.MOON ? 26 : 28));
        GCGuiTheme.drawBlendedSpriteScaled(graphics, planetTex, tx - 5, ty - 5, 10, 10, texSize, texSize);
        GCGuiTheme.drawOutline(graphics, tx - 6, ty - 6, 12, 12, skyClear ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL);

        // Right half of sky dome panel: live optical telemetry
        int infoX = rx + 60;
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("CLR:" + clarity + "%"), infoX, ry + 6, clarity >= 65 ? GCGuiTheme.EMERALD : GCGuiTheme.AMBER_HOT, 0.76F, 0, 52);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(String.format(Locale.ROOT, "AIR:%.2f", airmass)), infoX, ry + 17, 0xFF9AC2D8, 0.76F, 0, 52);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("Y=" + this.menu.be.getBlockPos().getY()), infoX, ry + 28, GCGuiTheme.CYAN, 0.76F, 0, 52);
        int maxZoom = Math.round(ObservatoryTelescopeBlockEntity.maxZoomForAperture(aperture));
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("MAX:" + maxZoom + "x"), infoX, ry + 39, GCGuiTheme.INDIGO, 0.76F, 0, 52);
        String skyTxt = !skyClear ? "BLOCKED" : (nightOrSpace ? "SKY OK" : "DAYTIME");
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(skyTxt), infoX, ry + 50, !skyClear ? GCGuiTheme.CORAL : (nightOrSpace ? GCGuiTheme.EMERALD : GCGuiTheme.AMBER_HOT), 0.76F, 0, 52);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("ATLAS:" + ClientResearchCache.astroAtlas().size()), infoX, ry + 60, GCGuiTheme.TEXT_PRIMARY, 0.76F, 0, 52);

        // Center-Right Dark-OLED Upgrade & Hardware Panel (x+150..242, y+24..96, 92x72)
        int ux = x + 150;
        int uy = y + 24;
        int uw = 92;
        int uh = 72;
        GCGuiTheme.drawOledPanel(graphics, ux, uy, uw, uh, GCGuiTheme.OLED_BORDER, true);

        // Primary Optics Bay (slot at 220, 32 drawn mounted by GCMachineScreen)
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("OPTICS"), ux + 5, uy + 8, GCGuiTheme.CYAN, 0.76F, 0, 60);
        String optLabel = optics == 3 ? "LONSDAL." : (optics == 2 ? "SAPPHIRE" : (optics == 1 ? "ACHROMAT" : "STANDARD"));
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(optLabel), ux + 5, uy + 18, optics > 0 ? GCGuiTheme.EMERALD : GCGuiTheme.TEXT_MUTED, 0.76F, 0, 60);

        // Auxiliary Drive Bay (slot at 220, 62 drawn mounted by GCMachineScreen)
        graphics.fill(ux + 4, uy + 33, ux + uw - 4, uy + 34, 0xFF1D3147);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("AUX DRIVE"), ux + 5, uy + 38, GCGuiTheme.INDIGO, 0.76F, 0, 60);
        String auxLabel = aux == 3 ? "IR BOLOM" : (aux == 2 ? "ADAPTIVE" : (aux == 1 ? "SIDEREAL" : "MANUAL"));
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(auxLabel), ux + 5, uy + 48, aux > 0 ? GCGuiTheme.EMERALD : GCGuiTheme.TEXT_MUTED, 0.76F, 0, 60);

        // Auto-survey target mini strip
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("AUTO:" + target.shortCode() + " T" + reachTier), ux + 5, uy + 61, 0xFF9AC2D8, 0.76F, 0, 62);

        // Full-Width Elevated Metallic 1st-Person Eyepiece Launch Bar (x+30..242, y+100..118, 212x18)
        int epX = x + 30;
        int epY = y + 100;
        int epW = 212;
        int epH = 18;
        boolean epHov = mouseIn(mouseX, mouseY, epX, epY, epW, epH);
        int epAccent = skyClear ? (Mth.sin(animSeconds * 3.8F) > 0.0F ? GCGuiTheme.EMERALD : GCGuiTheme.CYAN) : GCGuiTheme.CORAL;
        GCGuiTheme.drawAerospaceButton(graphics, epX, epY, epW, epH, epHov && skyClear, skyClear, epAccent);
        String epLbl = skyClear ? "ENTER 1ST-PERSON EYEPIECE (REAL SKY)" : "SKY OBSTRUCTED - CLEAR ROOF ABOVE";
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(epLbl), epX + epW / 2, epY + 6,
                skyClear ? GCGuiTheme.TEXT_PRIMARY : GCGuiTheme.CORAL, 0.80F, 1, epW - 10);

        // Helpful tooltips
        if (mouseIn(mouseX, mouseY, epX, epY, epW, epH)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("First-Person Astronomical Eyepiece").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Scroll = Zoom | Z / C = Focus Ring | Arrows = Fine Pan").withStyle(ChatFormatting.GREEN).getVisualOrderText(),
                    Component.literal("Shift / X / ESC = Exit | Build 2x2 or 3x3 ring around base for 500x!").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (this.menu.itemStorage.slot(ObservatoryTelescopeBlockEntity.OPTICS_SLOT).isEmpty()
                && mouseIn(mouseX, mouseY, x + 219, y + 31, 18, 18)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Primary Optics Bay").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Achromat Lens | Sapphire Cassegrain | Lonsdaleite Mirror").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (this.menu.itemStorage.slot(ObservatoryTelescopeBlockEntity.AUX_DRIVE_SLOT).isEmpty()
                && mouseIn(mouseX, mouseY, x + 219, y + 61, 18, 18)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Auxiliary Drive / Sensor Bay").withStyle(ChatFormatting.LIGHT_PURPLE).getVisualOrderText(),
                    Component.literal("Sidereal Drive | Adaptive Optics | Infrared Bolometer").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        }
    }

    private static ResourceLocation targetPlanetSprite(String code) {
        String upper = code.toUpperCase(Locale.ROOT);
        if (upper.contains("LUN") || upper.contains("MOO")) {
            return GCGuiSprites.MOON;
        }
        if (upper.contains("VEN")) {
            return GCGuiSprites.VENUS;
        }
        if (upper.contains("JUP") || upper.contains("SAT") || upper.contains("URA") || upper.contains("NEP")) {
            return GCGuiSprites.JUPITER;
        }
        if (upper.contains("MAR")) {
            return GCGuiSprites.MARS;
        }
        return GCGuiSprites.EARTH;
    }

    private static void drawCircleOutline(GuiGraphics g, int cx, int cy, int r, int col) {
        for (int deg = 0; deg < 360; deg += 10) {
            double rad = Math.toRadians(deg);
            int px = cx + (int) Math.round(Math.cos(rad) * r);
            int py = cy + (int) Math.round(Math.sin(rad) * r);
            g.fill(px, py, px + 1, py + 1, col);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int mx = (int) mouseX;
            int my = (int) mouseY;
            if (mouseIn(mx, my, this.leftPos + 30, this.topPos + 100, 212, 18) && this.menu.getSkyClearFlag() != 0) {
                this.playButtonSound();
                ClientTelescopeController.enterEyepiece(
                        this.menu.be.getBlockPos(),
                        this.menu.getApertureTier(),
                        this.menu.getOpticsTier(),
                        this.menu.getAuxDriveType(),
                        this.menu.getOpticalClarityPct(),
                        this.menu.getAirmassHundredths() / 100.0F
                );
                return true;
            }
            // Clicking sky dome cycles auto-survey target
            if (mouseIn(mx, my, this.leftPos + 30, this.topPos + 24, 116, 72)) {
                this.playButtonSound();
                ClientPlayNetworking.send(new ResearchMachineActionPayload(this.menu.be.getBlockPos(), ResearchMachineActionPayload.TELESCOPE_CYCLE_TARGET, 1));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
