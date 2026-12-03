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
import dev.galacticraft.mod.content.block.entity.machine.SabatierChemicalReactorBlockEntity;
import dev.galacticraft.mod.screen.SabatierChemicalReactorMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.List;

/**
 * Modernized aerospace screen for the Sabatier Chemical Reactor featuring the 1:1 uncropped
 * catalytic honeycomb reactor and copper condenser sprite, glowing Pd/Nb reaction bed, dripping
 * condenser, dual analog dials, and connected CO2/H2 to CH4/H2O tank conduits.
 */
@Environment(EnvType.CLIENT)
public class SabatierChemicalReactorScreen extends GCMachineScreen<SabatierChemicalReactorBlockEntity, SabatierChemicalReactorMenu> {
    private static final int OLED_X = 61;
    private static final int OLED_Y = 18;
    private static final int OLED_W = 106;
    private static final int OLED_H = 76;

    public SabatierChemicalReactorScreen(SabatierChemicalReactorMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 226;
        this.imageHeight = 204;
        this.capacitorX = 4;
        this.capacitorY = 22;
        this.capacitorHeight = 48;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        if (slot.index == SabatierChemicalReactorBlockEntity.CHARGE_SLOT) {
            return GCGuiTheme.SlotRole.ENERGY;
        }
        if (slot.index == SabatierChemicalReactorBlockEntity.CATALYST_SLOT) {
            return GCGuiTheme.SlotRole.UPGRADE;
        }
        if (slot.index == SabatierChemicalReactorBlockEntity.PRODUCT_A_CANISTER_SLOT || slot.index == SabatierChemicalReactorBlockEntity.PRODUCT_B_CANISTER_SLOT) {
            return GCGuiTheme.SlotRole.OUTPUT;
        }
        return GCGuiTheme.SlotRole.INPUT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int temp = this.menu.getTemperatureC();
        int targetTemp = this.menu.getTargetTempC();
        int progress = this.menu.getProgress();
        int maxProgress = Math.max(1, this.menu.getMaxProgress());
        int catTier = this.menu.getCatalystTier();
        int reactionCode = this.menu.getActiveReactionCode();
        boolean hot = temp >= targetTemp;
        boolean reacting = reactionCode != SabatierChemicalReactorBlockEntity.REACTION_STANDBY && hot;
        boolean isPd = catTier == SabatierChemicalReactorBlockEntity.CATALYST_PALLADIUM;

        // Connected behind-tank gas conduits: Left CO2/H2 Tanks -> Sabatier OLED -> Right CH4/H2O Tanks
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 58, this.topPos + 46, 3, GCGuiTheme.CYAN, reacting, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 38, 7, GCGuiTheme.AMBER_HOT, reacting, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 56, 31, 0xFF58B0FF, reacting, animSeconds, false);

        // Center Catalytic Honeycomb Reactor OLED
        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, reacting ? GCGuiTheme.AMBER : GCGuiTheme.OLED_BORDER, true);

        // 1:1 uncropped 102x74 Sabatier honeycomb reactor & condenser sprite
        int sx = bx + 2;
        int sy = by + 1;
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.SABATIER, sx, sy, 102, 74);

        if (reacting) {
            for (int row = 0; row < 6; row++) {
                for (int col = 0; col < 5; col++) {
                    float w = 0.45F + 0.55F * Mth.sin(animSeconds * 5.0F - col * 0.8F + row * 0.4F);
                    int a = Math.round((0.35F + w * 0.55F) * 255.0F);
                    int cellCol = isPd
                            ? ((a << 24) | (255 << 16) | (Math.round(125 + w * 110) << 8) | 36)
                            : ((a << 24) | (110 << 16) | (Math.round(170 + w * 70) << 8) | 255);
                    int cx = sx + 37 + ((row % 2 != 0) ? 2 : 0) + col * 5;
                    int cy = sy + 26 + row * 4;
                    graphics.fill(cx, cy, cx + 2, cy + 2, cellCol);
                }
            }
            for (int d = 0; d < 2; d++) {
                int dy = sy + 52 + Math.floorMod(Math.round(animSeconds * 10.0F + d * 4), 8);
                graphics.fill(sx + 84 + d * 6, dy, sx + 86 + d * 6, dy + 2, 0xFF5CCEFF);
            }
        }

        float heatRatio = Mth.clamp((float) (temp - SabatierChemicalReactorBlockEntity.AMBIENT_TEMP_C)
                / (float) (SabatierChemicalReactorBlockEntity.MAX_TEMP_C - SabatierChemicalReactorBlockEntity.AMBIENT_TEMP_C), 0.0F, 1.0F);
        GCGuiTheme.drawDialNeedle(graphics, sx + 14.0F, sy + 58.0F, 3.2F, -2.4F + heatRatio * 1.8F, GCGuiTheme.AMBER_HOT);
        GCGuiTheme.drawDialNeedle(graphics, sx + 88.0F, sy + 58.0F, 3.2F, reacting ? -0.8F : -2.4F, GCGuiTheme.CYAN);

        // Top corner Catalyst badge & temperature readout inside OLED
        String catLabel = switch (catTier) {
            case SabatierChemicalReactorBlockEntity.CATALYST_PALLADIUM -> "Pd 1.5x";
            case SabatierChemicalReactorBlockEntity.CATALYST_NIOBIUM -> "Nb 1.0x";
            default -> "NO CAT";
        };
        int catColor = isPd ? GCGuiTheme.AMBER_HOT : (catTier == SabatierChemicalReactorBlockEntity.CATALYST_NIOBIUM ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(catLabel), bx + 4, by + 3, catColor, 0.65F, 0, 36);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(temp + "\u00B0C"), bx + OLED_W - 4, by + 3, hot ? GCGuiTheme.AMBER_HOT : GCGuiTheme.TEXT_MUTED, 0.68F, 2, 34);

        if (this.menu.itemStorage.slot(SabatierChemicalReactorBlockEntity.CATALYST_SLOT).isEmpty()) {
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("CAT"), this.leftPos + 68, this.topPos + 101, 0xFF8C7A52, 0.66F, 1, 16);
        }
        if (this.menu.itemStorage.slot(SabatierChemicalReactorBlockEntity.SOLID_REAGENT_SLOT).isEmpty()) {
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("ORE"), this.leftPos + 88, this.topPos + 101, 0xFF7A8598, 0.66F, 1, 16);
        }

        // Compact chemical equation & progress OLED beside CAT/ORE slots below main viewport
        GCGuiTheme.drawOledPanel(graphics, this.leftPos + 100, this.topPos + 97, 67, 16, GCGuiTheme.OLED_BORDER, false);
        String equation = getEquationText(reactionCode);
        int eqColor = reacting ? GCGuiTheme.EMERALD : (reactionCode != 0 ? GCGuiTheme.AMBER_HOT : GCGuiTheme.TEXT_MUTED);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(equation), this.leftPos + 133, this.topPos + 99, eqColor, 0.62F, 1, 63);
        int pFill = Mth.clamp((int) ((float) progress / (float) maxProgress * 61.0F), 0, 61);
        graphics.fill(this.leftPos + 103, this.topPos + 109, this.leftPos + 164, this.topPos + 111, 0xFF0A0F16);
        if (pFill > 0) {
            graphics.fill(this.leftPos + 103, this.topPos + 109, this.leftPos + 103 + pFill, this.topPos + 111, GCGuiTheme.EMERALD);
        }

        // Tank labels
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("CO2"), this.leftPos + 27, this.topPos + 97, GCGuiTheme.TEXT_MUTED, 0.68F, 1, 18);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("H2"), this.leftPos + 47, this.topPos + 97, GCGuiTheme.CYAN, 0.68F, 1, 18);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("CH4"), this.leftPos + 181, this.topPos + 97, GCGuiTheme.AMBER_HOT, 0.68F, 1, 18);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("H2O"), this.leftPos + 205, this.topPos + 97, 0xFF58B0FF, 0.68F, 1, 18);

        if (mouseIn(mouseX, mouseY, bx, by, OLED_W, OLED_H)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Catalytic Sabatier Reactor Bed").withStyle(ChatFormatting.GOLD).getVisualOrderText(),
                    Component.literal("Bed Temp: " + temp + "\u00B0C / " + targetTemp + "\u00B0C").withStyle(hot ? ChatFormatting.GREEN : ChatFormatting.YELLOW).getVisualOrderText(),
                    Component.literal("Catalyst: " + (catTier == 2 ? "Palladium (1.5x Speed)" : (catTier == 1 ? "Niobium (1.0x)" : "None"))).withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Cycle: " + equation + " | 110 GJ/t").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (this.menu.itemStorage.slot(SabatierChemicalReactorBlockEntity.CATALYST_SLOT).isEmpty()
                && mouseIn(mouseX, mouseY, this.leftPos + 59, this.topPos + 96, 18, 18)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Catalyst Slot (Not Consumed)").withStyle(ChatFormatting.GOLD).getVisualOrderText(),
                    Component.literal("Niobium Ingot (1.0x) or Palladium Ingot (1.5x)").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (this.menu.itemStorage.slot(SabatierChemicalReactorBlockEntity.SOLID_REAGENT_SLOT).isEmpty()
                && mouseIn(mouseX, mouseY, this.leftPos + 79, this.topPos + 96, 18, 18)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Solid Reagent Slot (Optional)").withStyle(ChatFormatting.YELLOW).getVisualOrderText(),
                    Component.literal("Mercury Sulfide Ore + Water -> Sulfuric Acid").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (this.menu.itemStorage.slot(SabatierChemicalReactorBlockEntity.REAGENT_A_CANISTER_SLOT).isEmpty()
                && mouseIn(mouseX, mouseY, this.leftPos + 18, this.topPos + 75, 18, 18)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Reagent Tank A Input").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Insert CO2, N2, Xenon, or Water Canister/Bucket").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (this.menu.itemStorage.slot(SabatierChemicalReactorBlockEntity.REAGENT_B_CANISTER_SLOT).isEmpty()
                && mouseIn(mouseX, mouseY, this.leftPos + 38, this.topPos + 75, 18, 18)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Reagent Tank B Input").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Insert LH2, H2, or LOX Canister/Bucket").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (this.menu.itemStorage.slot(SabatierChemicalReactorBlockEntity.PRODUCT_A_CANISTER_SLOT).isEmpty()
                && mouseIn(mouseX, mouseY, this.leftPos + 172, this.topPos + 75, 18, 18)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Primary Product Drain").withStyle(ChatFormatting.GREEN).getVisualOrderText(),
                    Component.literal("Insert Empty Bucket or Fluid Canister").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (this.menu.itemStorage.slot(SabatierChemicalReactorBlockEntity.PRODUCT_B_CANISTER_SLOT).isEmpty()
                && mouseIn(mouseX, mouseY, this.leftPos + 196, this.topPos + 75, 18, 18)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Secondary Product Drain").withStyle(ChatFormatting.GREEN).getVisualOrderText(),
                    Component.literal("Insert Empty Bucket or Fluid Canister").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        }
    }

    private static int lerpThermalColor(float t) {
        int r = (int) Mth.lerp(t, 68, 255);
        int g = (int) Mth.lerp(t, 76, 152);
        int b = (int) Mth.lerp(t, 90, 36);
        return (0xFF << 24) | (r << 16) | (g << 8) | b;
    }

    private static String getEquationText(int reactionCode) {
        return switch (reactionCode) {
            case SabatierChemicalReactorBlockEntity.REACTION_METHALOX -> "CO2 + 4H2 -> CH4 + 2H2O";
            case SabatierChemicalReactorBlockEntity.REACTION_HYDRAZINE -> "N2 + 2H2 -> N2H4 (MONO)";
            case SabatierChemicalReactorBlockEntity.REACTION_SULFURIC -> "S + H2O -> H2SO4";
            case SabatierChemicalReactorBlockEntity.REACTION_XENON -> "Xe + LOX -> LXe + O2";
            default -> "STANDBY - INSERT REAGENTS";
        };
    }
}
