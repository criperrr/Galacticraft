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

package dev.galacticraft.mod.client.render.item;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.client.gui.screen.manual.AerospaceManualScreen;
import dev.galacticraft.mod.client.gui.screen.manual.AerospaceTabletAnimator;
import dev.galacticraft.mod.client.gui.screen.manual.ManualTabletTheme;
import dev.galacticraft.mod.client.gui.screen.manual.TabletPhotoAlbumManager;
import dev.galacticraft.mod.client.gui.screen.manual.TabletPreferences;
import dev.galacticraft.mod.content.rocket.physics.PlanetaryEnvironment;
import dev.galacticraft.mod.manual.ManualProgressionCatalog;
import dev.galacticraft.mod.research.ClientResearchCache;
import dev.galacticraft.mod.research.ResearchCatalog;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * 3D Aerospace Tablet item &amp; first-person two-handed renderer for {@code GCItems.AEROSPACE_MANUAL}.
 *
 * <p>Renders a rugged metallic 3D sci-fi tablet with beveled titanium chassis, rubberized grip handles,
 * comms antenna, status LEDs, and a <b>live, non-interactive glass screen</b> displaying the exact tab
 * and chapter content the player was last viewing in {@link AerospaceManualScreen}.
 */
@Environment(EnvType.CLIENT)
public final class AerospaceTabletItemRenderer implements BuiltinItemRendererRegistry.DynamicItemRenderer {
    public static final AerospaceTabletItemRenderer INSTANCE = new AerospaceTabletItemRenderer();

    private static final ResourceLocation SURFACE_TEX = Constant.id("textures/item/aerospace_tablet_surface.png");

    // 3D Tablet dimensions in model-space units (16:10 widescreen aerospace pad)
    private static final float BODY_W = 0.82F;
    private static final float BODY_H = 0.54F;
    private static final float BODY_D = 0.046F;
    private static final float SCREEN_W = 0.68F;
    private static final float SCREEN_H = 0.42F;

    private boolean renderingLiveScreen = false;

    private AerospaceTabletItemRenderer() {
    }

    @Override
    public void render(
            ItemStack stack,
            ItemDisplayContext mode,
            PoseStack poseStack,
            MultiBufferSource buffer,
            int light,
            int overlay
    ) {
        poseStack.pushPose();
        boolean drawLiveScreen = true;

        switch (mode) {
            case GUI -> {
                poseStack.translate(0.5F, 0.5F, 0.5F);
                poseStack.mulPose(Axis.XP.rotationDegrees(18.0F));
                poseStack.mulPose(Axis.YP.rotationDegrees(-24.0F));
                poseStack.scale(1.06F, 1.06F, 1.06F);
            }
            case GROUND -> {
                poseStack.translate(0.5F, 0.36F, 0.5F);
                poseStack.scale(0.62F, 0.62F, 0.62F);
            }
            case FIXED -> {
                poseStack.translate(0.5F, 0.5F, 0.48F);
                poseStack.scale(0.95F, 0.95F, 0.95F);
            }
            case THIRD_PERSON_RIGHT_HAND -> {
                poseStack.translate(0.52F, 0.42F, 0.36F);
                poseStack.mulPose(Axis.XP.rotationDegrees(-24.0F));
                poseStack.mulPose(Axis.YP.rotationDegrees(172.0F));
                poseStack.scale(0.58F, 0.58F, 0.58F);
            }
            case THIRD_PERSON_LEFT_HAND -> {
                poseStack.translate(0.48F, 0.42F, 0.36F);
                poseStack.mulPose(Axis.XP.rotationDegrees(-24.0F));
                poseStack.mulPose(Axis.YP.rotationDegrees(188.0F));
                poseStack.scale(0.58F, 0.58F, 0.58F);
            }
            case FIRST_PERSON_RIGHT_HAND, FIRST_PERSON_LEFT_HAND -> {
                poseStack.translate(0.5F, 0.5F, 0.5F);
            }
            default -> {
                poseStack.translate(0.5F, 0.5F, 0.5F);
                poseStack.scale(0.75F, 0.75F, 0.75F);
                drawLiveScreen = false;
            }
        }

        renderTablet3D(poseStack, buffer, light, overlay, drawLiveScreen);
        poseStack.popPose();
    }

    /**
     * Renders the first-person 3D Aerospace Tablet:
     * <ul>
     *   <li><b>Idle ({@code anim == 0}):</b> Held cleanly in <b>ONE hand only</b> on the right/left side
     *       with the screen 100% unobstructed so the player can read the last tab/page while walking.</li>
     *   <li><b>Opening ({@code RMB / G}, {@code anim: 0 -> 1}):</b> Smoothly glides to eye center while the
     *       <b>second hand rises up</b> to grip the opposite titanium side handle and the camera zooms in.</li>
     * </ul>
     */
    public void renderFirstPersonTablet(
            @NotNull AbstractClientPlayer player,
            @NotNull HumanoidArm primaryArm,
            float partialTicks,
            float equippedProgress,
            float swingProgress,
            @NotNull PoseStack poseStack,
            @NotNull MultiBufferSource buffer,
            int combinedLight
    ) {
        float anim = AerospaceTabletAnimator.getProgress();
        // Once the interactive tablet GUI is locked in at full zoom, skip redrawing the 3D hand behind it
        if (AerospaceTabletAnimator.screenRevealAlpha() >= 0.94F) {
            return;
        }

        float idleFactor = 1.0F - anim;
        float sideSign = primaryArm == HumanoidArm.RIGHT ? 1.0F : -1.0F;

        float equipDrop = equippedProgress * 0.40F * idleFactor;
        float swingSin = Mth.sin(Mth.sqrt(swingProgress) * Mth.PI) * idleFactor;
        float breath = Mth.sin((player.tickCount + partialTicks) * 0.08F) * 0.005F * idleFactor;

        poseStack.pushPose();

        // Idle: held comfortably off to one side in ONE hand. Open: smoothly raised to dead center!
        float tx = Mth.lerp(anim, sideSign * 0.31F, 0.0F);
        float ty = Mth.lerp(anim, -0.26F - equipDrop + breath, -0.015F);
        float tz = Mth.lerp(anim, -0.74F, -0.44F);
        float yawDeg = Mth.lerp(anim, -sideSign * 18.0F, 0.0F);
        float pitchDeg = Mth.lerp(anim, -14.0F + swingSin * 8.0F, 0.0F);
        float scale = Mth.lerp(anim, 0.78F, 1.00F);

        poseStack.translate(tx, ty, tz);
        poseStack.mulPose(Axis.YP.rotationDegrees(yawDeg));
        poseStack.mulPose(Axis.XP.rotationDegrees(pitchDeg));
        poseStack.scale(scale, scale, scale);

        // Render the 3D Aerospace Tablet + live backlit screen first
        renderTablet3D(poseStack, buffer, combinedLight, OverlayTexture.NO_OVERLAY, true);

        // Render primary holding hand behind/outer edge of the titanium handle (NEVER obstructing the glass!)
        if (!player.isInvisible()) {
            renderSideGrippingHand(player, primaryArm, 1.0F, poseStack, buffer, combinedLight);

            // Second hand ONLY rises up to grip the opposite handle when opening (RMB / G)!
            if (anim > 0.02F) {
                HumanoidArm secondaryArm = primaryArm.getOpposite();
                renderSideGrippingHand(player, secondaryArm, anim, poseStack, buffer, combinedLight);
            }
        }

        poseStack.popPose();
    }

    /**
     * Renders a single player forearm cleanly positioned along the outer-back titanium grip rail
     * ({@code z < 0}, outside {@code |x| > BODY_W * 0.5}) so it grips the edge without ever clipping
     * in front of the backlit display.
     */
    private void renderSideGrippingHand(
            AbstractClientPlayer player,
            HumanoidArm arm,
            float raiseFactor,
            PoseStack poseStack,
            MultiBufferSource buffer,
            int combinedLight
    ) {
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        if (!(dispatcher.getRenderer(player) instanceof PlayerRenderer playerRenderer)) {
            return;
        }

        float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        float dropY = (1.0F - raiseFactor) * 0.55F;

        poseStack.pushPose();
        // Anchor strictly outside the left/right bezel and behind the screen plane (z = -0.14)
        poseStack.translate(side * (BODY_W * 0.50F + 0.14F), -0.34F - dropY, -0.14F);
        poseStack.mulPose(Axis.YP.rotationDegrees(side * 90.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(38.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * -34.0F));
        poseStack.scale(0.55F, 0.55F, 0.55F);
        if (arm == HumanoidArm.RIGHT) {
            playerRenderer.renderRightHand(poseStack, buffer, combinedLight, player);
        } else {
            playerRenderer.renderLeftHand(poseStack, buffer, combinedLight, player);
        }
        poseStack.popPose();
    }

    /**
     * Builds and renders the shaded 3D Aerospace Tablet chassis + live screen content in model space.
     */
    public void renderTablet3D(
            @NotNull PoseStack poseStack,
            @NotNull MultiBufferSource buffer,
            int light,
            int overlay,
            boolean drawLiveScreen
    ) {
        VertexConsumer solid = buffer.getBuffer(RenderType.entitySolid(SURFACE_TEX));
        PoseStack.Pose pose = poseStack.last();

        float hw = BODY_W * 0.5F;
        float hh = BODY_H * 0.5F;
        float hd = BODY_D * 0.5F;

        // 1. Main metallic gunmetal-titanium chassis
        drawBox(solid, pose, -hw, -hh, -hd, hw, hh, hd, 0xFF233247, light, overlay);

        // 2. Lighter brushed-alloy front bezel lip
        drawBox(solid, pose, -hw + 0.015F, -hh + 0.015F, hd * 0.55F, hw - 0.015F, hh - 0.015F, hd + 0.006F, 0xFF364B66, light, overlay);

        // 3. Left & Right ergonomic tactical rubberized grip handles
        float gripW = 0.055F;
        drawBox(solid, pose, -hw - 0.025F, -hh + 0.03F, -hd - 0.008F, -hw + gripW * 0.5F, hh - 0.03F, hd + 0.014F, 0xFF131B26, light, overlay);
        drawBox(solid, pose, hw - gripW * 0.5F, -hh + 0.03F, -hd - 0.008F, hw + 0.025F, hh - 0.03F, hd + 0.014F, 0xFF131B26, light, overlay);

        int accent = TabletPreferences.accentColor();

        // 4. Glowing accent side telemetry strips on grips (FULL_BRIGHT)
        drawBox(solid, pose, -hw - 0.027F, -0.10F, -0.004F, -hw - 0.020F, 0.10F, 0.010F, accent, LightTexture.FULL_BRIGHT, overlay);
        drawBox(solid, pose, hw + 0.020F, -0.10F, -0.004F, hw + 0.027F, 0.10F, 0.010F, accent, LightTexture.FULL_BRIGHT, overlay);

        // 5. Compact top-right orbital telemetry antenna stub
        drawBox(solid, pose, hw - 0.09F, hh, -0.010F, hw - 0.065F, hh + 0.065F, 0.010F, 0xFF475569, light, overlay);
        drawBox(solid, pose, hw - 0.092F, hh + 0.055F, -0.012F, hw - 0.063F, hh + 0.072F, 0.012F, accent, LightTexture.FULL_BRIGHT, overlay);

        // 6. Top bezel front camera lens & green power status LED
        drawBox(solid, pose, -0.014F, hh - 0.038F, hd + 0.004F, 0.014F, hh - 0.018F, hd + 0.010F, 0xFF0A101A, light, overlay);
        drawBox(solid, pose, 0.030F, hh - 0.034F, hd + 0.005F, 0.044F, hh - 0.022F, hd + 0.010F, 0xFF4ADE80, LightTexture.FULL_BRIGHT, overlay);

        // 7. Backplate aerospace ridge & accent badge stripe (visible in 3rd person / ground)
        drawBox(solid, pose, -hw * 0.72F, -hh * 0.65F, -hd - 0.008F, hw * 0.72F, hh * 0.65F, -hd, 0xFF1A2636, light, overlay);
        drawBox(solid, pose, -hw * 0.55F, 0.04F, -hd - 0.010F, hw * 0.55F, 0.07F, -hd - 0.007F, accent, LightTexture.FULL_BRIGHT, overlay);

        // 8. Recessed backlit display glass + accent border
        float sw = SCREEN_W * 0.5F;
        float sh = SCREEN_H * 0.5F;
        float screenZ = hd + 0.0075F;
        drawFrontQuad(solid, pose, -sw - 0.008F, -sh - 0.008F, sw + 0.008F, sh + 0.008F, screenZ, accent, LightTexture.FULL_BRIGHT, overlay);
        drawFrontQuad(solid, pose, -sw, -sh, sw, sh, screenZ + 0.0012F, 0xFF08111F, LightTexture.FULL_BRIGHT, overlay);

        if (drawLiveScreen && !this.renderingLiveScreen) {
            this.renderingLiveScreen = true;
            try {
                renderLiveScreenDisplay(poseStack, buffer, screenZ + 0.0028F, overlay);
            } finally {
                this.renderingLiveScreen = false;
            }
        }
    }

    /**
     * Renders the live Aerospace Pad OS display directly onto the 3D handheld tablet glass:
     * active real-image wallpaper (or custom player AstroCam photo), status bar, translucent
     * left telemetry/mission widgets, 3x2 app icons, and Hotbar-style dock.
     */
    private void renderLiveScreenDisplay(
            PoseStack poseStack,
            MultiBufferSource buffer,
            float screenZ,
            int overlay
    ) {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        TabletPreferences.ensureLoaded();
        int era = AerospaceManualScreen.getCurrentEra();
        int accent = TabletPreferences.accentColor();

        // Virtual 220 x 136 screen coordinate system mapped onto SCREEN_W x SCREEN_H
        final float canvasW = 220.0F;
        final float canvasH = 136.0F;
        float scaleX = SCREEN_W / canvasW;
        float scaleY = SCREEN_H / canvasH;

        poseStack.pushPose();
        poseStack.translate(-SCREEN_W * 0.5F, SCREEN_H * 0.5F, screenZ);
        poseStack.scale(scaleX, -scaleY, 0.001F);

        PoseStack.Pose p = poseStack.last();

        // 1. Real active wallpaper image (or player's custom AstroCam wallpaper!)
        ResourceLocation customPhoto = TabletPhotoAlbumManager.activeCustomWallpaperTexture();
        ResourceLocation wpTex = customPhoto != null ? customPhoto : TabletPreferences.activeWallpaper().texture();
        VertexConsumer wpConsumer = buffer.getBuffer(RenderType.entityCutoutNoCull(wpTex));
        drawUiRect(wpConsumer, p, 0, 0, canvasW, canvasH, 0.0F, 0xFFFFFFFF, overlay);

        // 2. Translucent glass overlay widgets, status bar & dock
        VertexConsumer ui = buffer.getBuffer(RenderType.entityTranslucent(SURFACE_TEX));
        // Status bar top
        drawUiRect(ui, p, 0, 0, canvasW, 13, 0.35F, 0xAA060C16, overlay);
        drawUiRect(ui, p, 0, 13, canvasW, 14.2F, 0.50F, ManualTabletTheme.withAlpha(accent, 0x99), overlay);

        // Left Widget 1 (Progression) + Left Widget 2 (Current Planet)
        drawUiRect(ui, p, 6, 18, 102, 74, 0.35F, 0xC40B1322, overlay);
        drawUiRect(ui, p, 6, 18, 102, 19.5F, 0.50F, accent, overlay);

        drawUiRect(ui, p, 6, 78, 102, 114, 0.35F, 0xC40B1322, overlay);
        drawUiRect(ui, p, 6, 78, 8.0F, 114, 0.50F, 0xFF34D399, overlay);

        // Bottom Hotbar-Style Dock pill
        drawUiRect(ui, p, 46, 118, 174, 133, 0.38F, 0xD80A1220, overlay);
        drawUiRect(ui, p, 46, 118, 174, 119.2F, 0.52F, ManualTabletTheme.withAlpha(accent, 0xAA), overlay);

        // 3. Right 4x2 Real 64x64 App Icons on the 3D glass (1:1 parity with Home Screen!)
        ResourceLocation[] appIcons = {
                ManualTabletTheme.ICON_ROUTE,
                ManualTabletTheme.ICON_ATLAS,
                ManualTabletTheme.ICON_MULTIBLOCKS,
                ManualTabletTheme.ICON_MACHINES,
                ManualTabletTheme.ICON_FLIGHT_OPS,
                ManualTabletTheme.ICON_CAMERA,
                ManualTabletTheme.ICON_LAB,
                ManualTabletTheme.ICON_SETTINGS
        };
        float iconSz = 20.0F;
        for (int i = 0; i < appIcons.length; i++) {
            int col = i % 4;
            int row = i / 4;
            float ix = 108.0F + col * 26.5F;
            float iy = 26.0F + row * 44.0F;
            VertexConsumer ic = buffer.getBuffer(RenderType.entityCutoutNoCull(appIcons[i]));
            drawUiRect(ic, p, ix, iy, ix + iconSz, iy + iconSz, 0.60F, 0xFFFFFFFF, overlay);
        }

        // 4. Crisp FULL_BRIGHT text slightly in front of UI quads
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.0F, 1.05F);

        PlanetaryEnvironment env = mc.level != null ? PlanetaryEnvironment.fromLevel(mc.level) : PlanetaryEnvironment.EARTH;
        String envPath = env.id().getPath();
        String bodyName = Component.translatableWithFallback("planet.galacticraft." + envPath,
                Component.translatableWithFallback("moon.galacticraft." + envPath, env.displayName()).getString()).getString();

        String spBadge = "E" + era + " · " + ClientResearchCache.sciencePoints() + " SP";
        int badgeW = font.width(spBadge);
        String headerTxt = font.plainSubstrByWidth("AEROSPACE OS • " + bodyName, Math.max(40, (int) (canvasW - badgeW - 18)));
        drawScreenText(font, poseStack, buffer, headerTxt, 6, 3, 0xFFE2E8F0);
        drawScreenText(font, poseStack, buffer, spBadge, canvasW - badgeW - 6, 3, accent);

        // Widget 1 text
        drawScreenText(font, poseStack, buffer, "SPACE PROGRAM", 10, 23, accent);
        drawScreenText(font, poseStack, buffer, ManualProgressionCatalog.totalMissionCount() + " Missions", 10, 36, 0xFFFFFFFF);
        drawScreenText(font, poseStack, buffer, "R&D " + ClientResearchCache.unlockedNodes().size() + "/" + ResearchCatalog.totalNodeCount(), 10, 50, 0xFF34D399);

        // Widget 2 text
        drawScreenText(font, poseStack, buffer, font.plainSubstrByWidth(bodyName, 84), 12, 83, 0xFFFFFFFF);
        String gravStr = String.format(java.util.Locale.ROOT, "%.2fg · %.2f atm", env.gravityG(), env.pressureAtm());
        drawScreenText(font, poseStack, buffer, gravStr, 12, 97, 0xFFCBD5E1);

        // Dock prompt using player's real bound key!
        String keyLabel = dev.galacticraft.mod.client.GCKeyBinds.OPEN_AEROSPACE_MANUAL.getTranslatedKeyMessage().getString().toUpperCase(java.util.Locale.ROOT);
        String footer = "[RMB / " + keyLabel + "] OPEN PAD";
        drawScreenText(font, poseStack, buffer, footer, (canvasW - font.width(footer)) * 0.5F, 122, accent);
        poseStack.popPose();

        poseStack.popPose();
    }

    private static void drawScreenText(
            Font font,
            PoseStack poseStack,
            MultiBufferSource buffer,
            String text,
            float x,
            float y,
            int argb
    ) {
        if (text == null || text.isEmpty()) {
            return;
        }
        font.drawInBatch(
                text,
                x,
                y,
                argb,
                false,
                poseStack.last().pose(),
                buffer,
                Font.DisplayMode.NORMAL,
                0,
                LightTexture.FULL_BRIGHT
        );
    }

    private static void drawUiRect(
            VertexConsumer consumer,
            PoseStack.Pose pose,
            float x1,
            float y1,
            float x2,
            float y2,
            float z,
            int argb,
            int overlay
    ) {
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;
        // Note: Y is inverted (-scaleY) in UI space, so winding is kept counter-clockwise facing +Z
        consumer.addVertex(pose, x1, y1, z).setColor(r, g, b, a).setUv(0, 0).setOverlay(overlay).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 0, 1);
        consumer.addVertex(pose, x1, y2, z).setColor(r, g, b, a).setUv(0, 1).setOverlay(overlay).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 0, 1);
        consumer.addVertex(pose, x2, y2, z).setColor(r, g, b, a).setUv(1, 1).setOverlay(overlay).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 0, 1);
        consumer.addVertex(pose, x2, y1, z).setColor(r, g, b, a).setUv(1, 0).setOverlay(overlay).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 0, 1);
    }

    private static void drawFrontQuad(
            VertexConsumer consumer,
            PoseStack.Pose pose,
            float x1,
            float y1,
            float x2,
            float y2,
            float z,
            int argb,
            int light,
            int overlay
    ) {
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;
        consumer.addVertex(pose, x1, y1, z).setColor(r, g, b, a).setUv(0, 1).setOverlay(overlay).setLight(light).setNormal(pose, 0, 0, 1);
        consumer.addVertex(pose, x2, y1, z).setColor(r, g, b, a).setUv(1, 1).setOverlay(overlay).setLight(light).setNormal(pose, 0, 0, 1);
        consumer.addVertex(pose, x2, y2, z).setColor(r, g, b, a).setUv(1, 0).setOverlay(overlay).setLight(light).setNormal(pose, 0, 0, 1);
        consumer.addVertex(pose, x1, y2, z).setColor(r, g, b, a).setUv(0, 0).setOverlay(overlay).setLight(light).setNormal(pose, 0, 0, 1);
    }

    private static void drawBox(
            VertexConsumer consumer,
            PoseStack.Pose pose,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            int argb,
            int light,
            int overlay
    ) {
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;

        // +Z (Front)
        quad(consumer, pose, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, a, light, overlay, 0, 0, 1);
        // -Z (Back)
        quad(consumer, pose, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, (int) (r * 0.82F), (int) (g * 0.82F), (int) (b * 0.82F), a, light, overlay, 0, 0, -1);
        // +Y (Top)
        quad(consumer, pose, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, Math.min(255, (int) (r * 1.12F)), Math.min(255, (int) (g * 1.12F)), Math.min(255, (int) (b * 1.12F)), a, light, overlay, 0, 1, 0);
        // -Y (Bottom)
        quad(consumer, pose, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, (int) (r * 0.72F), (int) (g * 0.72F), (int) (b * 0.72F), a, light, overlay, 0, -1, 0);
        // +X (Right)
        quad(consumer, pose, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, (int) (r * 0.88F), (int) (g * 0.88F), (int) (b * 0.88F), a, light, overlay, 1, 0, 0);
        // -X (Left)
        quad(consumer, pose, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, (int) (r * 0.88F), (int) (g * 0.88F), (int) (b * 0.88F), a, light, overlay, -1, 0, 0);
    }

    private static void quad(
            VertexConsumer c, PoseStack.Pose pose,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            int r, int g, int b, int a,
            int light, int overlay,
            float nx, float ny, float nz
    ) {
        c.addVertex(pose, x0, y0, z0).setColor(r, g, b, a).setUv(0, 1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        c.addVertex(pose, x1, y1, z1).setColor(r, g, b, a).setUv(1, 1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        c.addVertex(pose, x2, y2, z2).setColor(r, g, b, a).setUv(1, 0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        c.addVertex(pose, x3, y3, z3).setColor(r, g, b, a).setUv(0, 0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
    }
}
