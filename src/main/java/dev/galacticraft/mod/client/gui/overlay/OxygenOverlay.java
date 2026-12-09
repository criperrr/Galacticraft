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

package dev.galacticraft.mod.client.gui.overlay;

import com.mojang.blaze3d.platform.Window;
import dev.galacticraft.api.gas.Gases;
import dev.galacticraft.api.gravity.GravityFieldLookup;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.attachments.PlayerVisorAttachment;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.special.CryogenicChamberBlock;
import dev.galacticraft.mod.content.block.special.CryogenicChamberPart;
import dev.galacticraft.mod.content.entity.vehicle.LanderEntity;
import dev.galacticraft.mod.content.entity.vehicle.ModularRocketFlightEntity;
import dev.galacticraft.mod.content.entity.vehicle.ModularVehicleEntity;
import dev.galacticraft.mod.content.item.EvaRcsTankItem;
import dev.galacticraft.mod.content.item.InfiniteOxygenTankItem;
import dev.galacticraft.mod.content.item.OxygenTankItem;
import dev.galacticraft.mod.network.c2s.RcsThrustPayload;
import dev.galacticraft.mod.util.Translations;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/**
 * Clean, minimal Top-Left Dark-Glass Aerospace Life-Support &amp; EVA RCS HUD pill (clear of REI
 * on the right, hotbar on the bottom, and unified across both Survival and Creative modes).
 */
public class OxygenOverlay {
    private static long tickCount;
    private static final FluidVariant OXYGEN_VARIANT = FluidVariant.of(Gases.OXYGEN);
    private static final BlockPos.MutableBlockPos BREATH_POS = new BlockPos.MutableBlockPos();
    private static final Component WARNING_TEXT = Component.translatable(Translations.Ui.OXYGEN_WARNING);
    private static final Component INVALID_SETUP = Component.translatable(Translations.Ui.OXYGEN_SETUP_INVALID);
    private static final Component LABEL_O2 = Component.literal("O2");
    private static final Component LABEL_SOP = Component.literal("SOP");
    private static final Component LABEL_INF = Component.literal("INF");
    private static final Component LABEL_RCS_ON = Component.literal("RCS ON");
    private static final Component LABEL_RCS_OFF = Component.literal("RCS OFF");
    private static final Component LABEL_MODE_0G = Component.literal("0G [H]");
    private static final Component LABEL_MODE_LOWG = Component.literal("LOW-G [H]");
    private static final Component LABEL_MODE_HIG = Component.literal("HI-G [H]");
    private static final Component LABEL_ZERO_PCT = Component.literal("0%");
    private static final Component LABEL_N2 = Component.literal("N2");
    private static final Component LABEL_N2_PLUS = Component.literal("N2+");

    private static long cachedO2DurationSeconds = -1L;
    private static Component cachedO2DurationComp = Component.literal("0:00");

    public static void onHudRender(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.level == null || mc.player == null || mc.player.isSpectator()) {
            return;
        }
        if (mc.player.getVehicle() instanceof LanderEntity
                || mc.player.getVehicle() instanceof ModularRocketFlightEntity) {
            return;
        }

        boolean creative = mc.player.isCreative();
        boolean nonBreathable = !mc.level.getDefaultBreathable();
        boolean hasMaskAndGear = mc.player.galacticraft$hasMaskAndGear();
        Container inv = mc.player.galacticraft$getOxygenTanks();
        boolean hasAnyTank = !inv.getItem(0).isEmpty() || !inv.getItem(1).isEmpty();
        ItemStack rcsStack = EvaRcsTankItem.findEquippedRcsTank(mc.player);
        boolean showRcs = !rcsStack.isEmpty();
        boolean showO2 = (!creative && (nonBreathable || hasMaskAndGear)) || hasAnyTank;

        if (!showO2 && !showRcs) {
            return;
        }

        int panelX = 8;
        int panelY = 8;
        int panelW = 98;

        boolean hasOxygen = false;
        boolean infiniteO2 = false;
        long totalO2 = 0L;
        float[] fracs = {0.0F, 0.0F};
        boolean[] emptySlots = {true, true};

        if (showO2) {
            for (int i = 0; i < 2; i++) {
                ItemStack stack = inv.getItem(i);
                if (stack.isEmpty()) continue;
                emptySlots[i] = false;
                if (stack.getItem() instanceof InfiniteOxygenTankItem) {
                    fracs[i] = 1.0F;
                    hasOxygen = true;
                    infiniteO2 = true;
                    continue;
                }
                Storage<FluidVariant> storage = ContainerItemContext.withConstant(stack).find(FluidStorage.ITEM);
                if (storage != null) {
                    long amt = 0L;
                    long cap = 0L;
                    for (StorageView<FluidVariant> view : storage) {
                        if (view.isResourceBlank() || view.getResource().equals(OXYGEN_VARIANT)) {
                            amt += view.getAmount();
                            cap += view.getCapacity();
                        }
                    }
                    if (cap > 0L) {
                        fracs[i] = Mth.clamp((float) amt / (float) cap, 0.0F, 1.0F);
                        totalO2 += amt;
                        if (amt > 0L) hasOxygen = true;
                    }
                }
            }
            boolean onReserve = !emptySlots[0] && fracs[0] <= 0.001F && fracs[1] > 0.001F;
            int pillH = 26;

            // Sleek translucent dark-glass O2 capsule pill
            graphics.fill(panelX, panelY, panelX + panelW, panelY + pillH, 0x9E070C14);
            int border = onReserve ? 0xAAFFA834 : (hasOxygen || !nonBreathable ? 0x5538D9F5 : 0xCCF25555);
            GCGuiTheme.drawOutline(graphics, panelX, panelY, panelW, pillH, border);
            graphics.fill(panelX + 1, panelY + 1, panelX + 3, panelY + pillH - 1,
                    onReserve ? GCGuiTheme.AMBER : (hasOxygen ? GCGuiTheme.CYAN : GCGuiTheme.CORAL));

            // Top row: O2 badge + SOP / remaining duration
            GCGuiTheme.drawScaledText(graphics, mc.font, onReserve ? LABEL_SOP : LABEL_O2,
                    panelX + 6, panelY + 3, onReserve ? GCGuiTheme.AMBER : GCGuiTheme.CYAN, 0.70F, 0, 26);
            Component durComp;
            if (infiniteO2) {
                durComp = LABEL_INF;
            } else {
                long secBucket = totalO2 / 20L;
                if (secBucket != cachedO2DurationSeconds) {
                    cachedO2DurationSeconds = secBucket;
                    cachedO2DurationComp = Component.literal(OxygenTankItem.formatEstimatedDuration(totalO2));
                }
                durComp = cachedO2DurationComp;
            }
            int durCol = infiniteO2 ? GCGuiTheme.CYAN : (totalO2 == 0L ? GCGuiTheme.CORAL : GCGuiTheme.TEXT_PRIMARY);
            GCGuiTheme.drawScaledText(graphics, mc.font, durComp, panelX + panelW - 4, panelY + 3, durCol, 0.70F, 2, 52);

            // Two crisp horizontal micro-bars for Tank 1 & Tank 2
            int barX = panelX + 6;
            int barW = panelW - 10;
            drawHorizontalO2Bar(graphics, barX, panelY + 13, barW, 4, fracs[0], infiniteO2 && !emptySlots[0], emptySlots[0]);
            drawHorizontalO2Bar(graphics, barX, panelY + 19, barW, 4, fracs[1], infiniteO2 && !emptySlots[1], emptySlots[1]);

            panelY += pillH + 3;
        }

        // Sleek EVA RCS Status Pill (ON/OFF, mode 0G/LOW-G/HI-G, [H] toggle hint & fuel bar)
        if (showRcs) {
            int rcsH = 20;
            boolean rcsOn = PlayerVisorAttachment.isRcsEnabled(mc.player);
            boolean evaChest = EvaRcsTankItem.isWearingEvaChestplate(mc.player);
            float rcsFrac = EvaRcsTankItem.getCombinedPropellantFraction(mc.player);
            boolean hasAuxN2 = EvaRcsTankItem.countAuxiliaryNitrogenTanks(mc.player) > 0;
            boolean n2 = hasAuxN2 || EvaRcsTankItem.isUsingNitrogen(rcsStack);
            boolean zeroG = GravityFieldLookup.isZeroGravity(mc.level, mc.player.getX(), mc.player.getY() + 0.5D, mc.player.getZ());
            float effGrav = zeroG ? 0.0F : GravityFieldLookup.getEffectiveGravity(mc.level, mc.player.getX(), mc.player.getY() + 0.5D, mc.player.getZ());

            boolean activeReady = rcsOn && evaChest && rcsFrac > 0.0F;
            int accentCol = activeReady ? 0xFF60B5FF : GCGuiTheme.TEXT_MUTED;
            graphics.fill(panelX, panelY, panelX + panelW, panelY + rcsH, 0x9E070C14);
            GCGuiTheme.drawOutline(graphics, panelX, panelY, panelW, rcsH, activeReady ? 0x6660B5FF : 0x334A5E78);
            graphics.fill(panelX + 1, panelY + 1, panelX + 3, panelY + rcsH - 1, accentCol);

            GCGuiTheme.drawScaledText(graphics, mc.font, rcsOn ? LABEL_RCS_ON : LABEL_RCS_OFF,
                    panelX + 6, panelY + 3, activeReady ? GCGuiTheme.EMERALD : GCGuiTheme.TEXT_MUTED, 0.66F, 0, 42);

            Component modeTag = zeroG
                    ? LABEL_MODE_0G
                    : (effGrav <= RcsThrustPayload.MAX_LOW_G_OPERATING_GRAVITY ? LABEL_MODE_LOWG : LABEL_MODE_HIG);
            int modeCol = zeroG ? GCGuiTheme.CYAN : (effGrav <= RcsThrustPayload.MAX_LOW_G_OPERATING_GRAVITY ? GCGuiTheme.EMERALD : GCGuiTheme.AMBER);
            GCGuiTheme.drawScaledText(graphics, mc.font, modeTag, panelX + panelW - 4, panelY + 3, modeCol, 0.64F, 2, 48);

            // Propellant bar + N2/O2 gas badge
            int bx = panelX + 6;
            int by = panelY + 12;
            int bw = panelW - 24;
            graphics.fill(bx, by, bx + bw, by + 4, 0x33FFFFFF);
            int fw = Math.round(bw * rcsFrac);
            if (fw > 0) {
                int col = rcsFrac < 0.20F ? GCGuiTheme.CORAL : (n2 ? 0xFF60B5FF : GCGuiTheme.CYAN);
                graphics.fill(bx, by, bx + fw, by + 4, col);
            }
            Component gasTag = rcsFrac <= 0.0F ? LABEL_ZERO_PCT : (hasAuxN2 ? LABEL_N2_PLUS : (n2 ? LABEL_N2 : LABEL_O2));
            GCGuiTheme.drawScaledText(graphics, mc.font, gasTag, panelX + panelW - 4, panelY + 11,
                    rcsFrac <= 0.0F ? GCGuiTheme.CORAL : GCGuiTheme.TEXT_PRIMARY, 0.62F, 2, 16);
        }

        // Survival-only suffocation alert banner (never spam in Creative!)
        if (!creative && nonBreathable) {
            BREATH_POS.set(Mth.floor(mc.player.getX()), Mth.floor(mc.player.getY()) + 1, Mth.floor(mc.player.getZ()));
            boolean inPressurizedCabin = (mc.player.getVehicle() instanceof ModularVehicleEntity vehicle && vehicle.isPressurizedCabin())
                    || mc.player.isInCryoSleep()
                    || mc.player.getInBlockState().getBlock() instanceof CryogenicChamberBlock
                    || mc.player.getInBlockState().getBlock() instanceof CryogenicChamberPart;
            boolean breathableHere = inPressurizedCabin || mc.level.isBreathable(BREATH_POS);

            if (!((hasMaskAndGear && hasOxygen) || breathableHere)) {
                final Window scaledresolution = mc.getWindow();
                final int width = scaledresolution.getGuiScaledWidth();
                final int height = scaledresolution.getGuiScaledHeight();
                final int textWidth = mc.font.width(WARNING_TEXT);
                final int topY = height / 8 - 16;
                final float offset = 0.25F * (float) (width - 2 * textWidth + 2);

                graphics.pose().pushPose();
                graphics.pose().scale(2.0F, 2.0F, 0.0F);
                graphics.pose().translate(offset, 0.0F, 0.0F);

                graphics.blit(Constant.ScreenTexture.WARNING_SIGN, -11, topY, 0.0F, 0.0F, 7, 7, 8, 8);
                graphics.drawString(mc.font, WARNING_TEXT, 0, topY, FastColor.ARGB32.color(255, 255, 0, 0), false);
                graphics.blit(Constant.ScreenTexture.WARNING_SIGN, textWidth + 3, topY, 0.0F, 0.0F, 7, 7, 8, 8);

                if (mc.player.isAlive()) {
                    graphics.pose().translate(-offset, 0.0F, 0.0F);
                    final int alpha = (int) (200 * (Math.sin(tickCount) * 0.5F + 0.5F)) + 5;
                    graphics.drawString(mc.font, INVALID_SETUP, width / 4 - mc.font.width(INVALID_SETUP) / 2, height / 8,
                            FastColor.ARGB32.color(alpha, alpha, alpha, alpha), false);
                }
                graphics.pose().popPose();
            }
        }
    }

    private static void drawHorizontalO2Bar(GuiGraphics graphics, int x, int y, int w, int h, float frac, boolean infinite, boolean emptySlot) {
        graphics.fill(x, y, x + w, y + h, emptySlot ? 0x22334455 : 0x33FFFFFF);
        int fillW = Math.round(w * frac);
        if (fillW > 0) {
            int col = infinite ? 0xFFB08CFF : (frac < 0.20F ? GCGuiTheme.CORAL : (frac < 0.45F ? GCGuiTheme.AMBER : GCGuiTheme.CYAN));
            graphics.fill(x, y, x + fillW, y + h, col);
            graphics.fill(x + fillW - 1, y, x + fillW, y + h, 0xCCFFFFFF);
        }
    }

    public static void clientTick() {
        tickCount++;
    }
}
