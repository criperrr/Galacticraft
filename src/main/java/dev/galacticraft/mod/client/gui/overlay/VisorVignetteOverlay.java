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

import com.mojang.blaze3d.systems.RenderSystem;
import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.suit.SpaceSuitPiece;
import dev.galacticraft.api.wear.PartWearService;
import dev.galacticraft.api.wear.WearState;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.attachments.PlayerVisorAttachment;
import dev.galacticraft.mod.client.difficulty.ClientDifficultyState;
import dev.galacticraft.mod.client.environment.ClientEnvironmentState;
import dev.galacticraft.mod.network.s2c.PlayerEnvironmentSyncPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Subtle, zero-allocation, Sodium 0.6 / Iris-safe first-person visor vignette overlay rendering:
 * <ul>
 *   <li>Frost rime during hypothermia ({@code bodyTempC < 36.0 C}).</li>
 *   <li>Thermal amber shimmer during hyperthermia ({@code bodyTempC > 38.2 C}).</li>
 *   <li>Ionizing radiation static grain under high radiation or elevated accumulated dose.</li>
 *   <li>Corner helmet visor hairline/fracture cracks when equipped helmet {@code PartWear} is {@code WORN}/{@code CRITICAL}
 *       (exclusively in first-person with visor closed).</li>
 *   <li>Subtle hexagonal cyan rim shimmer when a powered {@code ShieldController} is actively deflecting a hazard.</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class VisorVignetteOverlay {
    private static final ResourceLocation VIGNETTE_FROST = Constant.id("textures/gui/aerospace/vignette_frost.png");
    private static final ResourceLocation VIGNETTE_HEAT = Constant.id("textures/gui/aerospace/vignette_heat.png");
    private static final ResourceLocation VIGNETTE_RADIATION = Constant.id("textures/gui/aerospace/vignette_radiation.png");
    private static final ResourceLocation VIGNETTE_CRACK_WORN = Constant.id("textures/gui/aerospace/vignette_crack_worn.png");
    private static final ResourceLocation VIGNETTE_CRACK_CRITICAL = Constant.id("textures/gui/aerospace/vignette_crack_critical.png");
    private static final ResourceLocation VIGNETTE_SHIELD = Constant.id("textures/gui/aerospace/vignette_shield.png");

    private static float frostAlpha = 0.0F;
    private static float heatAlpha = 0.0F;
    private static float radAlpha = 0.0F;
    private static float shieldAlpha = 0.0F;
    private static long lastFrameNanos = 0L;

    private VisorVignetteOverlay() {
    }

    public static void reset() {
        frostAlpha = 0.0F;
        heatAlpha = 0.0F;
        radAlpha = 0.0F;
        shieldAlpha = 0.0F;
        lastFrameNanos = 0L;
    }

    public static void onHudRender(@NotNull GuiGraphics graphics, @NotNull DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (mc.options.hideGui || mc.level == null || player == null || player.isSpectator()) {
            return;
        }

        int guiW = mc.getWindow().getGuiScaledWidth();
        int guiH = mc.getWindow().getGuiScaledHeight();
        float screenEffectScale = mc.options.screenEffectScale().get().floatValue();

        // Brief incandescent flash when a meteor impacts nearby (softer cap 0.42 so it never blanks the screen)
        float impactFlash = Math.min(0.42F, dev.galacticraft.mod.client.disaster.ClientDisasterAtmosphere.getImpactFlashAlpha()) * screenEffectScale;
        if (impactFlash > 0.01F) {
            int alphaByte = Mth.clamp(Math.round(impactFlash * 255.0F), 0, 108);
            int argb = (alphaByte << 24) | 0xFFF2CC;
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            graphics.fill(0, 0, guiW, guiH, argb);
        }

        // Atmospheric disaster visor rim tint & smooth CME EM scanline interference (recedes indoors)
        float disasterIntensity = dev.galacticraft.mod.client.disaster.ClientDisasterAtmosphere.getSmoothedIntensity();
        if (disasterIntensity > 0.01F) {
            var dProfile = dev.galacticraft.mod.client.disaster.ClientDisasterAtmosphere.getProfile();
            float catScale = dev.galacticraft.mod.client.disaster.ClientDisasterAtmosphere.getSmoothedIntensityScale();
            float norm = Mth.clamp((catScale - 0.55F) / 1.10F, 0.0F, 1.0F);
            float outdoor = 1.0F - dev.galacticraft.mod.client.disaster.ClientDisasterAtmosphere.getShelterFactor();
            float dAlpha = dProfile.visorAlphaMax() * disasterIntensity * Mth.lerp(norm, 0.48F, 1.65F) * outdoor;
            if (dAlpha > 0.008F) {
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
                RenderSystem.depthMask(false);
                boolean isAcid = dProfile == dev.galacticraft.mod.client.disaster.DisasterVisualProfile.ACID_STORM;
                float tr = isAcid ? 0.52F : dProfile.visorTintR();
                float tg = isAcid ? 0.92F : dProfile.visorTintG();
                float tb = isAcid ? 0.18F : dProfile.visorTintB();
                RenderSystem.setShaderColor(tr, tg, tb, Mth.clamp(dAlpha, 0.0F, 0.34F));
                // Use neutral bright VIGNETTE_FROST for Cryo AND Acid (so chartreuse tint stays vibrant green, not muddy brown!)
                ResourceLocation tex = dProfile.hasCmeAurora()
                        ? VIGNETTE_RADIATION
                        : ((dProfile == dev.galacticraft.mod.client.disaster.DisasterVisualProfile.CRYO_WAVE || isAcid)
                        ? VIGNETTE_FROST
                        : VIGNETTE_HEAT);
                graphics.blit(tex, 0, 0, guiW, guiH, 0.0F, 0.0F, 256, 256, 256, 256);
                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                RenderSystem.depthMask(true);
                RenderSystem.disableBlend();
            }

            // Diegetic CME visor static scanlines (smooth continuous ramp from CAT I..IV, zero 0.78 cliff!)
            if (dProfile.hasCmeAurora() && outdoor > 0.05F && catScale > 0.62F && screenEffectScale > 0.05F) {
                float scanAlpha = Mth.clamp((catScale - 0.62F) * 0.16F * disasterIntensity * outdoor * screenEffectScale, 0.0F, 0.18F);
                int aByte = Math.round(scanAlpha * 255.0F);
                if (aByte >= 3) {
                    RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                    int scanColor = (aByte << 24) | 0xD874FF;
                    int scroll = (int) ((mc.level.getGameTime() * 3L) % 16L);
                    int edgeBand = Math.max(24, guiH / 5);
                    for (int y = scroll % 4; y < edgeBand; y += 4) {
                        graphics.fill(0, y, guiW, y + 1, scanColor);
                        graphics.fill(0, guiH - 1 - y, guiW, guiH - y, scanColor);
                    }
                }
            }
        }

        if (player.isCreative()) {
            return;
        }

        long now = System.nanoTime();
        float dt = lastFrameNanos == 0L ? 0.016F : Mth.clamp((now - lastFrameNanos) * 1.0E-9F, 0.0F, 0.10F);
        lastFrameNanos = now;

        GCModDifficulty difficulty = ClientDifficultyState.getCurrentDifficulty();
        float maxCap = switch (difficulty) {
            case EASY -> 0.24F;
            case NORMAL -> 0.42F;
            case HARDCORE -> 0.54F;
        };

        float targetFrost = 0.0F;
        float targetHeat = 0.0F;
        float targetRad = 0.0F;
        float targetShield = 0.0F;

        PlayerEnvironmentSyncPayload data = ClientEnvironmentState.getLatest();
        if (data != null) {
            float bodyC = data.bodyTempC();
            if (bodyC < 36.0F) {
                targetFrost = Mth.clamp((36.0F - bodyC) / 4.2F, 0.0F, 1.0F) * maxCap;
            } else if (bodyC > 38.2F) {
                float pulse = 0.88F + 0.12F * Mth.sin(((mc.level.getGameTime() % 2400L) + delta.getGameTimeDeltaPartialTick(false)) * 0.14F);
                targetHeat = Mth.clamp((bodyC - 38.2F) / 3.8F, 0.0F, 1.0F) * maxCap * pulse;
            }
            float radRate = data.radiationMSvPerHour();
            float dose = data.accumulatedDoseMSv();
            if (radRate >= 5.0F || dose >= 250.0F) {
                float rFromRate = Mth.clamp((float) Math.log10(1.0D + Math.max(0.0F, radRate) / 5.0D) * 0.48F, 0.0F, 1.0F);
                float rFromDose = Mth.clamp((dose - 250.0F) / 650.0F, 0.0F, 1.0F);
                targetRad = Math.max(rFromRate, rFromDose) * (maxCap * 0.85F);
            }
            if (data.hasFlag(PlayerEnvironmentSyncPayload.FLAG_SHIELD_ACTIVE)) {
                float pulse = 0.82F + 0.18F * Mth.sin(((mc.level.getGameTime() % 2400L) + delta.getGameTimeDeltaPartialTick(false)) * 0.18F);
                targetShield = 0.26F * pulse;
            }
        }

        float rate = dt * 2.8F;
        frostAlpha = moveTowards(frostAlpha, targetFrost, rate);
        heatAlpha = moveTowards(heatAlpha, targetHeat, rate);
        radAlpha = moveTowards(radAlpha, targetRad, rate);
        shieldAlpha = moveTowards(shieldAlpha, targetShield, rate);

        // Helmet wear cracks (exclusively first-person with closed Space Suit visor)
        ResourceLocation crackTex = null;
        float crackAlpha = 0.0F;
        if (mc.options.getCameraType().isFirstPerson() && difficulty != GCModDifficulty.EASY) {
            ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
            if (!helmet.isEmpty() && helmet.getItem() instanceof SpaceSuitPiece && !PlayerVisorAttachment.isVisorOpen(player)) {
                WearState ws = PartWearService.getState(helmet);
                if (ws == WearState.CRITICAL) {
                    crackTex = VIGNETTE_CRACK_CRITICAL;
                    crackAlpha = difficulty == GCModDifficulty.HARDCORE ? 0.65F : 0.48F;
                } else if (ws == WearState.WORN) {
                    crackTex = VIGNETTE_CRACK_WORN;
                    crackAlpha = difficulty == GCModDifficulty.HARDCORE ? 0.42F : 0.30F;
                }
            }
        }

        if (frostAlpha < 0.008F && heatAlpha < 0.008F && radAlpha < 0.008F && shieldAlpha < 0.008F && crackTex == null) {
            return;
        }

        int screenW = mc.getWindow().getGuiScaledWidth();
        int screenH = mc.getWindow().getGuiScaledHeight();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);

        if (frostAlpha >= 0.008F) {
            blitFull(graphics, VIGNETTE_FROST, screenW, screenH, frostAlpha);
        }
        if (heatAlpha >= 0.008F) {
            blitFull(graphics, VIGNETTE_HEAT, screenW, screenH, heatAlpha);
        }
        if (radAlpha >= 0.008F) {
            blitFull(graphics, VIGNETTE_RADIATION, screenW, screenH, radAlpha);
        }
        if (shieldAlpha >= 0.008F) {
            blitFull(graphics, VIGNETTE_SHIELD, screenW, screenH, shieldAlpha);
        }
        if (crackTex != null) {
            blitFull(graphics, crackTex, screenW, screenH, crackAlpha);
        }

        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private static void blitFull(GuiGraphics graphics, ResourceLocation tex, int screenW, int screenH, float alpha) {
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, Mth.clamp(alpha, 0.0F, 0.85F));
        graphics.blit(tex, 0, 0, screenW, screenH, 0.0F, 0.0F, 256, 256, 256, 256);
    }

    private static float moveTowards(float cur, float target, float maxDelta) {
        if (Math.abs(target - cur) <= maxDelta) {
            return target;
        }
        return cur + Math.signum(target - cur) * maxDelta;
    }
}
