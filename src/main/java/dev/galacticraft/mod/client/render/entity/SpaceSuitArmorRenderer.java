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

package dev.galacticraft.mod.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.galacticraft.api.gas.Gases;
import dev.galacticraft.api.gravity.GravityFieldLookup;
import dev.galacticraft.api.suit.SpaceSuitPiece;
import dev.galacticraft.api.suit.SpaceSuitTier;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.attachments.PlayerVisorAttachment;
import dev.galacticraft.mod.client.environment.ClientEnvironmentState;
import dev.galacticraft.mod.client.render.entity.model.SpaceSuitArmorModel;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.content.item.InfiniteOxygenTankItem;
import dev.galacticraft.mod.network.s2c.PlayerEnvironmentSyncPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;

import java.util.EnumMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 3-pass Sodium 0.6 / Iris / ImmediatelyFast-safe 3D {@link ArmorRenderer} for all 6 Galacticraft 5 space suits.
 * <ul>
 *   <li><b>Pass 1 (Opaque):</b> {@link RenderType#entityCutoutNoCull} — helmet shell, torso/PLSS, arms, legs, boots, rigid EVA4 wings.</li>
 *   <li><b>Pass 2 (Clean Glass):</b> {@link RenderType#entityTranslucent} — brow-hinged visor glass with ZERO helmet HUD clutter.</li>
 *   <li><b>Pass 3 (Emissives):</b> {@link RenderType#eyes} — chest biometric monitor ONLY (live HP/O2 bars + heart-rate ECG that stays
 *       calm in Nominal state and accelerates progressively with stress/danger level), plus alert-only EVA3 beacon and 0g-only EVA4 RCS.</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class SpaceSuitArmorRenderer implements ArmorRenderer {
    public static final SpaceSuitArmorRenderer INSTANCE = new SpaceSuitArmorRenderer();

    private static final ResourceLocation CHEST_MONITOR_ATLAS = Constant.id("textures/models/armor/chest_monitor_atlas.png");

    private final Map<SpaceSuitTier, SpaceSuitArmorModel> standardModels = new EnumMap<>(SpaceSuitTier.class);
    private final Map<SpaceSuitTier, SpaceSuitArmorModel> slimIvaModels = new EnumMap<>(SpaceSuitTier.class);
    private final Map<SpaceSuitTier, ResourceLocation> armorTextures = new EnumMap<>(SpaceSuitTier.class);
    private final Map<SpaceSuitTier, ResourceLocation> visorTextures = new EnumMap<>(SpaceSuitTier.class);
    private final Map<SpaceSuitTier, ResourceLocation> emissiveTextures = new EnumMap<>(SpaceSuitTier.class);
    private final Map<LivingEntity, AnimState> entityAnimStates = new WeakHashMap<>();

    private static final class AnimState {
        float visorOpen = 0.0F;
        float wingDeploy = 0.0F;
        float lastHeadSeconds = -1.0F;
        float lastChestSeconds = -1.0F;
        int cachedVitalsTick = Integer.MIN_VALUE;
        float cachedO2Frac = 1.0F;
        float cachedStress = 0.0F;
        boolean cachedBreathable = true;
    }

    public static void clearSession() {
        INSTANCE.entityAnimStates.clear();
    }

    private static float computeAnimSeconds(LivingEntity entity) {
        if (entity.level() == null) {
            return 0.0F;
        }
        float partialTick = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        return (Math.floorMod(entity.level().getGameTime(), 24_000L) + partialTick) * 0.05F;
    }

    private static float computeDeltaSeconds(float prevSeconds, float nowSeconds) {
        if (prevSeconds < 0.0F) {
            return 0.016F;
        }
        float dt = nowSeconds - prevSeconds;
        if (dt < 0.0F) {
            dt += 1200.0F; // 24000 ticks * 0.05 s/tick wrap
        }
        return Mth.clamp(dt, 0.0F, 0.08F);
    }

    private static void refreshVitalsIfNeeded(LivingEntity entity, AnimState anim) {
        if (anim.cachedVitalsTick == entity.tickCount) {
            return;
        }
        anim.cachedVitalsTick = entity.tickCount;
        anim.cachedBreathable = isEntityInBreathableAir(entity);
        anim.cachedO2Frac = computeOxygenFraction(entity);
        float hpFrac = entity.getMaxHealth() > 0.0F ? Mth.clamp(entity.getHealth() / entity.getMaxHealth(), 0.0F, 1.0F) : 1.0F;
        anim.cachedStress = computeVitalStress(entity, hpFrac, anim.cachedO2Frac, anim.cachedBreathable);
    }

    private SpaceSuitArmorRenderer() {
        for (SpaceSuitTier tier : SpaceSuitTier.values()) {
            String id = tier.getSerializedName();
            this.armorTextures.put(tier, Constant.id("textures/models/armor/suit_" + id + ".png"));
            this.visorTextures.put(tier, Constant.id("textures/models/armor/suit_" + id + "_visor.png"));
            this.emissiveTextures.put(tier, Constant.id("textures/models/armor/suit_" + id + "_emissive.png"));
        }
    }

    public static void registerAll() {
        ArmorRenderer.register(INSTANCE,
                GCItems.IVA_FLIGHT_HELMET, GCItems.IVA_FLIGHT_CHESTPLATE, GCItems.IVA_FLIGHT_LEGGINGS, GCItems.IVA_FLIGHT_BOOTS,
                GCItems.IVA_ATMOS_HELMET, GCItems.IVA_ATMOS_CHESTPLATE, GCItems.IVA_ATMOS_LEGGINGS, GCItems.IVA_ATMOS_BOOTS,
                GCItems.EVA_ORBITAL_HELMET, GCItems.EVA_ORBITAL_CHESTPLATE, GCItems.EVA_ORBITAL_LEGGINGS, GCItems.EVA_ORBITAL_BOOTS,
                GCItems.CRYO_THERMAL_HELMET, GCItems.CRYO_THERMAL_CHESTPLATE, GCItems.CRYO_THERMAL_LEGGINGS, GCItems.CRYO_THERMAL_BOOTS,
                GCItems.HYPERBARIC_HAZARD_HELMET, GCItems.HYPERBARIC_HAZARD_CHESTPLATE, GCItems.HYPERBARIC_HAZARD_LEGGINGS, GCItems.HYPERBARIC_HAZARD_BOOTS,
                GCItems.MK4_DEEP_SPACE_HELMET, GCItems.MK4_DEEP_SPACE_CHESTPLATE, GCItems.MK4_DEEP_SPACE_LEGGINGS, GCItems.MK4_DEEP_SPACE_BOOTS
        );
    }

    private SpaceSuitArmorModel getModel(SpaceSuitTier tier, boolean slim) {
        if (tier.isIva() && slim) {
            return this.slimIvaModels.computeIfAbsent(tier, t -> new SpaceSuitArmorModel(t, true));
        }
        return this.standardModels.computeIfAbsent(tier, t -> new SpaceSuitArmorModel(t, false));
    }

    @Override
    public void render(
            PoseStack matrices,
            MultiBufferSource vertexConsumers,
            ItemStack stack,
            LivingEntity entity,
            EquipmentSlot slot,
            int light,
            HumanoidModel<LivingEntity> contextModel
    ) {
        if (!(stack.getItem() instanceof SpaceSuitPiece piece)) {
            return;
        }
        SpaceSuitTier tier = piece.getSuitTier();
        boolean slim = tier.isIva()
                && entity instanceof AbstractClientPlayer acp
                && acp.getSkin().model() == PlayerSkin.Model.SLIM;
        SpaceSuitArmorModel model = getModel(tier, slim);

        ResourceLocation armorTex = this.armorTextures.get(tier);
        VertexConsumer opaque = vertexConsumers.getBuffer(RenderType.entityCutoutNoCull(armorTex));

        switch (slot) {
            case HEAD -> {
                model.copyHeadFrom(contextModel);
                AnimState anim = this.entityAnimStates.computeIfAbsent(entity, e -> new AnimState());
                float animSeconds = computeAnimSeconds(entity);
                float dt = computeDeltaSeconds(anim.lastHeadSeconds, animSeconds);
                anim.lastHeadSeconds = animSeconds;
                float targetVisor = PlayerVisorAttachment.isVisorOpen(entity) ? 1.0F : 0.0F;
                anim.visorOpen = moveTowards(anim.visorOpen, targetVisor, dt * 3.8F);

                float headStress = 0.0F;
                if (tier == SpaceSuitTier.EVA_HYPERBARIC_HAZARD) {
                    refreshVitalsIfNeeded(entity, anim);
                    headStress = anim.cachedStress;
                }
                model.applyHeadAnimations(anim.visorOpen, animSeconds, headStress);

                // PASS 1: Opaque helmet shell
                model.headShell.render(matrices, opaque, light, OverlayTexture.NO_OVERLAY);
                // PASS 2: Clean translucent visor glass (ZERO helmet HUD!)
                VertexConsumer glass = vertexConsumers.getBuffer(RenderType.entityTranslucent(this.visorTextures.get(tier)));
                model.visorRoot.render(matrices, glass, light, OverlayTexture.NO_OVERLAY);
                // PASS 3: Helmet emissive accents (EVA headlamps / alert-only EVA3 beacon)
                if (!tier.isIva() && (tier != SpaceSuitTier.EVA_HYPERBARIC_HAZARD || headStress >= 0.25F)) {
                    VertexConsumer glow = vertexConsumers.getBuffer(RenderType.entityTranslucentEmissive(this.emissiveTextures.get(tier)));
                    model.headShell.render(matrices, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                }
            }
            case CHEST -> {
                model.copyChestFrom(contextModel);
                AnimState anim = this.entityAnimStates.computeIfAbsent(entity, e -> new AnimState());
                float animSeconds = computeAnimSeconds(entity);
                refreshVitalsIfNeeded(entity, anim);
                float gravity = entity.level() != null
                        ? GravityFieldLookup.getEffectiveGravity(entity.level(), entity.getX(), entity.getY(), entity.getZ())
                        : 1.0F;
                boolean inZeroG = gravity <= 0.05F;
                if (tier == SpaceSuitTier.EVA_MK4_DEEP_SPACE) {
                    float dt = computeDeltaSeconds(anim.lastChestSeconds, animSeconds);
                    anim.lastChestSeconds = animSeconds;
                    boolean deployWings = !anim.cachedBreathable || inZeroG;
                    anim.wingDeploy = moveTowards(anim.wingDeploy, deployWings ? 1.0F : 0.0F, dt * 1.6F);
                    model.applyChestAnimations(anim.wingDeploy);
                }
                if (model.rcsPod != null) {
                    model.rcsPod.visible = !dev.galacticraft.mod.content.item.EvaRcsTankItem.findEquippedRcsTank(entity).isEmpty();
                }

                // PASS 1: Opaque torso, PLSS, and arms
                model.bodyShell.render(matrices, opaque, light, OverlayTexture.NO_OVERLAY);
                model.rightArm.render(matrices, opaque, light, OverlayTexture.NO_OVERLAY);
                model.leftArm.render(matrices, opaque, light, OverlayTexture.NO_OVERLAY);

                // PASS 3A: Emissive torso/arm accents (analog gauges, EVA2 EL lines, EVA4 wings & 0g RCS)
                if (tier != SpaceSuitTier.IVA_FLIGHT) {
                    VertexConsumer glow = vertexConsumers.getBuffer(RenderType.entityTranslucentEmissive(this.emissiveTextures.get(tier)));
                    model.bodyShell.render(matrices, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                    if (tier == SpaceSuitTier.EVA_CRYO_THERMAL) {
                        model.rightArm.render(matrices, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                        model.leftArm.render(matrices, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                    }
                }

                // PASS 3B: Live Chest Biometric Monitor (EXCLUSIVELY on chest, synced with real HP/O2/Hazards!)
                float hpFrac = entity.getMaxHealth() > 0.0F ? Mth.clamp(entity.getHealth() / entity.getMaxHealth(), 0.0F, 1.0F) : 1.0F;
                renderChestBiometricMonitor(matrices, vertexConsumers, model, hpFrac, anim.cachedO2Frac, anim.cachedStress, animSeconds);
            }
            case LEGS -> {
                model.copyLegsFrom(contextModel);
                model.rightLeg.render(matrices, opaque, light, OverlayTexture.NO_OVERLAY);
                model.leftLeg.render(matrices, opaque, light, OverlayTexture.NO_OVERLAY);
            }
            case FEET -> {
                model.copyBootsFrom(contextModel);
                model.rightBoot.render(matrices, opaque, light, OverlayTexture.NO_OVERLAY);
                model.leftBoot.render(matrices, opaque, light, OverlayTexture.NO_OVERLAY);
            }
            default -> {
            }
        }
    }

    /**
     * Renders the live diegetic chest biometric monitor on Pass 3 ({@link RenderType#eyes}):
     * <ul>
     *   <li>Top HP bar &amp; O2 bar scaled strictly to the player's real health and tank reserve.</li>
     *   <li>Status LED: steady emerald in Nominal, slow amber pulse in Warning, rapid crimson blink in Critical.</li>
     *   <li>Scrolling ECG trace: calm normal resting sinus rhythm in Nominal, accelerating progressively as stress increases!</li>
     * </ul>
     */
    private static void renderChestBiometricMonitor(
            PoseStack matrices,
            MultiBufferSource vertexConsumers,
            SpaceSuitArmorModel model,
            float hpFrac,
            float o2Frac,
            float stress,
            float animSeconds
    ) {
        matrices.pushPose();
        model.bodyShell.translateAndRotate(matrices);

        // Alpha-blended full-bright emissive (NEVER additive eyes!) so dark OLED masks cleanly without bloom washout
        VertexConsumer vc = vertexConsumers.getBuffer(RenderType.entityTranslucentEmissive(CHEST_MONITOR_ATLAS));
        PoseStack.Pose pose = matrices.last();
        Matrix4f mat = pose.pose();

        float px = 1.0F / 16.0F;
        float w = model.chestMonitorW * px;
        float h = model.chestMonitorH * px;
        float x0 = -w * 0.5F;
        float y0 = model.chestMonitorY * px;
        float z = model.chestMonitorZ * px;

        // 1. Dark OLED screen background (swatch 0: u=0..16/128, v=48..64/64)
        emitChestQuad(vc, pose, mat, x0, y0, x0 + w, y0 + h, z, 0.01F, 0.76F, 0.11F, 0.98F);

        // Select vital tier (Nominal < 0.25, Warning 0.25..0.65, Critical >= 0.65)
        int stateSwatch;
        float ecgV0;
        float ecgV1;
        float scrollSpeed;
        boolean ledOn;
        if (stress >= 0.65F) {
            stateSwatch = 5; // Crimson
            ecgV0 = 32.0F / 64.0F;
            ecgV1 = 48.0F / 64.0F;
            // Rapid tachycardia scaling continuously up to max stress
            scrollSpeed = Mth.lerp((stress - 0.65F) / 0.35F, 1.35F, 1.95F);
            ledOn = Math.sin(animSeconds * 11.0F) > 0.0F;
        } else if (stress >= 0.25F) {
            stateSwatch = 4; // Amber
            ecgV0 = 16.0F / 64.0F;
            ecgV1 = 32.0F / 64.0F;
            // Elevated heart rate scaling smoothly with danger level
            scrollSpeed = Mth.lerp((stress - 0.25F) / 0.40F, 0.65F, 1.15F);
            ledOn = Math.sin(animSeconds * 4.5F) > -0.35F;
        } else {
            stateSwatch = 2; // Emerald
            ecgV0 = 0.0F / 64.0F;
            ecgV1 = 16.0F / 64.0F;
            // Calm normal resting sinus rhythm when player is Nominal
            scrollSpeed = 0.32F + stress * 0.45F;
            ledOn = true;
        }

        float zFg = z - 0.0025F;
        float pad = w * 0.07F;
        float barW = w * 0.64F;
        float barH = h * 0.15F;

        // 2. HP bar track + live fill
        float hpY = y0 + h * 0.12F;
        emitSwatchQuad(vc, pose, mat, x0 + pad, hpY, x0 + pad + barW, hpY + barH, zFg, 1);
        if (hpFrac > 0.01F) {
            emitSwatchQuad(vc, pose, mat, x0 + pad, hpY, x0 + pad + barW * hpFrac, hpY + barH, zFg - 0.001F, stateSwatch);
        }

        // 3. O2 bar track + live fill
        float o2Y = y0 + h * 0.33F;
        int o2Swatch = o2Frac < 0.20F ? 5 : (o2Frac < 0.40F ? 6 : 3);
        emitSwatchQuad(vc, pose, mat, x0 + pad, o2Y, x0 + pad + barW, o2Y + barH, zFg, 1);
        if (o2Frac > 0.01F) {
            emitSwatchQuad(vc, pose, mat, x0 + pad, o2Y, x0 + pad + barW * o2Frac, o2Y + barH, zFg - 0.001F, o2Swatch);
        }

        // 4. Status LED badge (top-right)
        float ledX0 = x0 + pad + barW + w * 0.06F;
        float ledX1 = x0 + w - pad;
        emitSwatchQuad(vc, pose, mat, ledX0, hpY, ledX1, o2Y + barH, zFg - 0.001F, ledOn ? stateSwatch : 1);

        // 5. Scrolling live ECG waveform (bottom 45% of chest monitor)
        float ecgY0 = y0 + h * 0.54F;
        float ecgY1 = y0 + h * 0.92F;
        float uOffset = (animSeconds * scrollSpeed) % 1.0F;
        float uWindow = 0.85F;
        float uEnd = uOffset + uWindow;
        if (uEnd <= 1.0F) {
            emitChestQuad(vc, pose, mat, x0 + pad, ecgY0, x0 + w - pad, ecgY1, zFg - 0.001F, uOffset, ecgV0, uEnd, ecgV1);
        } else {
            // Seamless wrap split across u = 1.0 boundary (atlas tileable horizontally!)
            float splitFrac = (1.0F - uOffset) / uWindow;
            float xMid = Mth.lerp(splitFrac, x0 + pad, x0 + w - pad);
            emitChestQuad(vc, pose, mat, x0 + pad, ecgY0, xMid, ecgY1, zFg - 0.001F, uOffset, ecgV0, 1.0F, ecgV1);
            emitChestQuad(vc, pose, mat, xMid, ecgY0, x0 + w - pad, ecgY1, zFg - 0.001F, 0.0F, ecgV0, uEnd - 1.0F, ecgV1);
        }

        matrices.popPose();
    }

    private static void emitSwatchQuad(
            VertexConsumer vc, PoseStack.Pose pose, Matrix4f mat,
            float x0, float y0, float x1, float y1, float z,
            int swatchIdx
    ) {
        float u0 = (swatchIdx * 16.0F + 2.0F) / 128.0F;
        float u1 = (swatchIdx * 16.0F + 14.0F) / 128.0F;
        emitChestQuad(vc, pose, mat, x0, y0, x1, y1, z, u0, 50.0F / 64.0F, u1, 62.0F / 64.0F);
    }

    private static void emitChestQuad(
            VertexConsumer vc, PoseStack.Pose pose, Matrix4f mat,
            float x0, float y0, float x1, float y1, float z,
            float u0, float v0, float u1, float v1
    ) {
        // Front-facing quad on -Z face with pose-transformed normal for Iris G-buffer correctness
        vc.addVertex(mat, x0, y1, z).setColor(255, 255, 255, 255).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0.0F, 0.0F, -1.0F);
        vc.addVertex(mat, x1, y1, z).setColor(255, 255, 255, 255).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0.0F, 0.0F, -1.0F);
        vc.addVertex(mat, x1, y0, z).setColor(255, 255, 255, 255).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0.0F, 0.0F, -1.0F);
        vc.addVertex(mat, x0, y0, z).setColor(255, 255, 255, 255).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0.0F, 0.0F, -1.0F);
    }

    private static final ThreadLocal<net.minecraft.core.BlockPos.MutableBlockPos> RENDER_POS =
            ThreadLocal.withInitial(net.minecraft.core.BlockPos.MutableBlockPos::new);

    private static boolean isEntityInBreathableAir(@NotNull LivingEntity entity) {
        if (entity.level() == null) {
            return true;
        }
        net.minecraft.core.BlockPos.MutableBlockPos cursor = RENDER_POS.get();
        cursor.set(Mth.floor(entity.getX()), Mth.floor(entity.getY()) + 1, Mth.floor(entity.getZ()));
        if (entity.level().isBreathable(cursor)) {
            return true;
        }
        Minecraft mc = Minecraft.getInstance();
        if (entity == mc.player) {
            PlayerEnvironmentSyncPayload env = ClientEnvironmentState.getLatest();
            if (env != null && env.hasFlag(PlayerEnvironmentSyncPayload.FLAG_SHELTERED)) {
                return true;
            }
        }
        return false;
    }

    private static float computeOxygenFraction(@NotNull LivingEntity entity) {
        Container tanks = entity.galacticraft$getOxygenTanks();
        long totalAmount = 0L;
        long totalCap = 0L;
        if (tanks != null && tanks.getContainerSize() > 0) {
            for (int i = 0; i < tanks.getContainerSize(); i++) {
                ItemStack stack = tanks.getItem(i);
                if (stack.isEmpty()) {
                    continue;
                }
                if (stack.getItem() instanceof InfiniteOxygenTankItem) {
                    return 1.0F;
                }
                Storage<FluidVariant> storage = ContainerItemContext.withConstant(stack).find(FluidStorage.ITEM);
                if (storage != null) {
                    for (StorageView<FluidVariant> view : storage) {
                        if (view.isResourceBlank() || view.getResource().getFluid() == Gases.OXYGEN) {
                            totalCap += view.getCapacity();
                            totalAmount += view.getAmount();
                        }
                    }
                }
            }
        }
        if (totalCap > 0L) {
            return Mth.clamp((float) totalAmount / (float) totalCap, 0.0F, 1.0F);
        }
        // No oxygen tanks equipped: reflect the player's actual breath supply (1.0 in pressurized rooms/Overworld/Creative, drains only if suffocating)
        return Mth.clamp((float) entity.getAirSupply() / (float) Math.max(1, entity.getMaxAirSupply()), 0.0F, 1.0F);
    }

    /**
     * Computes normalized player vital stress in [0.0, 1.0] based strictly on the PLAYER'S
     * own physical state (HP, breath/tank oxygen, core body temperature, active pressure breach,
     * and accumulated radiation dose) — NEVER on the outside planet weather when protected or pressurized!
     */
    private static float computeVitalStress(@NotNull LivingEntity entity, float hpFrac, float o2Frac, boolean breathableHere) {
        // 75..100% HP -> Nominal (0.0); ~60% HP -> Warning (>= 0.25); <= 38% HP -> Critical (>= 0.65)
        float hpStress = hpFrac >= 0.75F ? 0.0F : Mth.clamp((0.75F - hpFrac) / 0.55F, 0.0F, 1.0F);

        float airFrac = Mth.clamp((float) entity.getAirSupply() / (float) Math.max(1, entity.getMaxAirSupply()), 0.0F, 1.0F);
        float airStress = airFrac >= 0.90F ? 0.0F : Mth.clamp((0.90F - airFrac) / 0.70F, 0.0F, 1.0F);

        // Low O2 tank reserve only stresses the player if they are outside breathable/pressurized air
        float tankStress = (!breathableHere && o2Frac < 0.35F)
                ? Mth.clamp((0.35F - o2Frac) / 0.30F, 0.0F, 0.85F)
                : 0.0F;

        float bodyStress = 0.0F;
        Minecraft mc = Minecraft.getInstance();
        if (entity == mc.player) {
            PlayerEnvironmentSyncPayload env = ClientEnvironmentState.getLatest();
            if (env != null) {
                // 1. Player core body temperature deviation from 37.0 C (normal 35.8..38.2 C -> 0 stress)
                float tempDev = Math.abs(env.bodyTempC() - 37.0F);
                if (tempDev > 1.2F) {
                    bodyStress = Math.max(bodyStress, Mth.clamp((tempDev - 1.2F) / 3.0F, 0.0F, 0.90F));
                }
                // 2. Active pressure breach countdown on the player (0 when sealed or pressurized)
                if (env.pressureGraceTicks() > 0 && env.pressureGraceMaxTicks() > 0) {
                    float breachFrac = (float) env.pressureGraceTicks() / (float) env.pressureGraceMaxTicks();
                    bodyStress = Math.max(bodyStress, Mth.clamp(0.28F + breachFrac * 0.67F, 0.0F, 0.95F));
                }
                // 3. Accumulated ionizing radiation dose inside the player's body (mSv)
                if (env.accumulatedDoseMSv() >= 150.0F) {
                    bodyStress = Math.max(bodyStress, Mth.clamp((env.accumulatedDoseMSv() - 150.0F) / 550.0F, 0.0F, 0.90F));
                }
            }
        }
        return Mth.clamp(Math.max(Math.max(hpStress, airStress), Math.max(tankStress, bodyStress)), 0.0F, 1.0F);
    }

    private static float moveTowards(float current, float target, float maxDelta) {
        if (Math.abs(target - current) <= maxDelta) {
            return target;
        }
        return current + Math.signum(target - current) * maxDelta;
    }
}
