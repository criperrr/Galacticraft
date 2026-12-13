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

package dev.galacticraft.mod.client.render.rocket;

import com.mojang.blaze3d.platform.InputConstants;
import dev.galacticraft.mod.content.entity.vehicle.ModularRocketFlightEntity;
import dev.galacticraft.mod.network.c2s.ModularRocketControlPayload;
import dev.galacticraft.mod.network.c2s.ModularRocketRemoteLinkPayload;
import dev.galacticraft.mod.network.c2s.RequestActiveUnmannedRocketsPayload;
import dev.galacticraft.mod.network.s2c.StartRocketRemotePayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

/**
 * Client-side remote flight controller &amp; Mission Control telemetry camera for unmanned
 * {@link ModularRocketFlightEntity} vehicles (Avionics Ring / Probe Core with 0 crew seats).
 * Supports free-orbit chase camera and onboard camera ({@code V}), locks the standing operator
 * in place, streams {@link ModularRocketControlPayload} packets, and disconnects on {@code ESC}.
 */
@Environment(EnvType.CLIENT)
public final class ClientRocketRemoteController {
    private static boolean active = false;
    private static int rocketEntityId = -1;
    private static boolean onboardCamera = false;
    private static float cameraYaw = 0.0F;
    private static float cameraPitch = 18.0F;
    private static @Nullable CameraType savedCameraType = null;
    private static int enterGraceTicks = 0;

    private static boolean vKeyWasDown = false;
    private static boolean gKeyWasDown = false;
    private static boolean lKeyWasDown = false;
    private static boolean xKeyWasDown = false;
    private static boolean jKeyWasDown = false;
    private static boolean wasSendingInput = false;

    private ClientRocketRemoteController() {
    }

    public static void registerEvents() {
        ClientTickEvents.END_CLIENT_TICK.register(ClientRocketRemoteController::onClientTick);
        HudRenderCallback.EVENT.register(ClientRocketRemoteController::onRenderHud);
        StartRocketRemotePayload.CLIENT_HANDLER = entityId -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && mc.level.getEntity(entityId) instanceof ModularRocketFlightEntity rocket && rocket.isAlive()) {
                enterControl(rocket);
            }
        };
    }

    public static void enterControl(@NotNull ModularRocketFlightEntity rocket) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        if (active && rocketEntityId == rocket.getId()) {
            exitControl();
            return;
        }
        active = true;
        rocketEntityId = rocket.getId();
        onboardCamera = false;
        cameraYaw = mc.player.getYRot();
        cameraPitch = 18.0F;
        savedCameraType = mc.options.getCameraType();
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        enterGraceTicks = 10;
        vKeyWasDown = false;
        gKeyWasDown = false;
        lKeyWasDown = false;
        xKeyWasDown = false;
        jKeyWasDown = false;
        wasSendingInput = false;
        mc.setScreen(null);
        mc.mouseHandler.grabMouse();
        KeyMapping.releaseAll();
        mc.player.playSound(SoundEvents.BEACON_ACTIVATE, 0.55F, 1.35F);
    }

    public static void exitControl() {
        if (!active) {
            return;
        }
        int prevId = rocketEntityId;
        active = false;
        rocketEntityId = -1;
        wasSendingInput = false;
        KeyMapping.releaseAll();
        Minecraft mc = Minecraft.getInstance();
        if (prevId >= 0 && mc.getConnection() != null) {
            ClientPlayNetworking.send(new ModularRocketRemoteLinkPayload(prevId, false));
        }
        if (savedCameraType != null) {
            mc.options.setCameraType(savedCameraType);
            savedCameraType = null;
        }
        if (mc.player != null) {
            mc.player.playSound(SoundEvents.BEACON_DEACTIVATE, 0.5F, 1.15F);
        }
    }

    public static boolean isActive() {
        return active;
    }

    public static @Nullable ModularRocketFlightEntity getActiveRocket() {
        if (!active || rocketEntityId < 0) {
            return null;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return null;
        }
        Entity entity = mc.level.getEntity(rocketEntityId);
        if (entity instanceof ModularRocketFlightEntity rocket && !rocket.isRemoved() && rocket.isUnmanned()) {
            return rocket;
        }
        return null;
    }

    public static void onMouseTurn(double yawDelta, double pitchDelta) {
        if (!active) {
            return;
        }
        cameraYaw = Mth.wrapDegrees(cameraYaw + (float) (yawDelta * 0.15));
        cameraPitch = Mth.clamp(cameraPitch + (float) (pitchDelta * 0.15), -75.0F, 75.0F);
    }

    public static float getCameraYaw(float partialTick) {
        return cameraYaw;
    }

    public static float getCameraPitch(float partialTick) {
        return cameraPitch;
    }

    public static @NotNull Vec3 getCameraPosition(float partialTick) {
        ModularRocketFlightEntity rocket = getActiveRocket();
        Minecraft mc = Minecraft.getInstance();
        if (rocket == null || mc.level == null) {
            return mc.player != null ? mc.player.getEyePosition(partialTick) : Vec3.ZERO;
        }

        double rx = Mth.lerp(partialTick, rocket.xo, rocket.getX());
        double ry = Mth.lerp(partialTick, rocket.yo, rocket.getY());
        double rz = Mth.lerp(partialTick, rocket.zo, rocket.getZ());
        float height = Math.max(3.0F, rocket.getTotalHeightBlocks());
        float radius = Math.max(1.2F, rocket.getMaxRadiusBlocks());

        if (onboardCamera) {
            // Onboard hull-cam mounted just beside the upper avionics ring looking down/out
            double yawRad = Math.toRadians(cameraYaw);
            return new Vec3(
                    rx - Math.sin(yawRad) * (radius + 0.65),
                    ry + height - 0.6,
                    rz + Math.cos(yawRad) * (radius + 0.65)
            );
        }

        Vec3 focus = new Vec3(rx, ry + height * 0.52, rz);
        double dist = Math.max(8.5, height * 1.15 + radius * 2.0);
        double yawRad = Math.toRadians(cameraYaw);
        double pitchRad = Math.toRadians(cameraPitch);
        double horiz = Math.cos(pitchRad) * dist;
        Vec3 desired = new Vec3(
                focus.x + Math.sin(yawRad) * horiz,
                focus.y + Math.sin(pitchRad) * dist,
                focus.z - Math.cos(yawRad) * horiz
        );

        HitResult hit = mc.level.clip(new ClipContext(focus, desired, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, rocket));
        if (hit.getType() != HitResult.Type.MISS) {
            Vec3 hitPos = hit.getLocation();
            Vec3 dir = hitPos.subtract(focus);
            if (dir.lengthSqr() > 4.0) {
                return hitPos.subtract(dir.normalize().scale(0.35));
            }
        }
        return desired;
    }

    private static boolean isKeyDown(long window, int glfwKey) {
        return InputConstants.isKeyDown(window, glfwKey);
    }

    private static void onClientTick(Minecraft mc) {
        if (!active) {
            return;
        }
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || !player.isAlive() || mc.screen != null) {
            exitControl();
            return;
        }
        ModularRocketFlightEntity rocket = getActiveRocket();
        if (rocket == null || !rocket.isAlive()) {
            exitControl();
            return;
        }
        double maxRange = RequestActiveUnmannedRocketsPayload.REMOTE_LINK_MAX_RANGE + 64.0;
        if (!RequestActiveUnmannedRocketsPayload.isWithinHorizontalRange(rocket, player, maxRange)) {
            exitControl();
            return;
        }

        long window = mc.getWindow().getWindow();
        if (enterGraceTicks > 0) {
            enterGraceTicks--;
        }

        boolean vDown = isKeyDown(window, GLFW.GLFW_KEY_V);
        if (vDown && !vKeyWasDown) {
            onboardCamera = !onboardCamera;
            player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.45F, onboardCamera ? 1.4F : 1.0F);
        }
        vKeyWasDown = vDown;

        float pitchInput = 0.0F;
        if (isKeyDown(window, GLFW.GLFW_KEY_W)) {
            pitchInput += 1.0F;
        }
        if (isKeyDown(window, GLFW.GLFW_KEY_S)) {
            pitchInput -= 1.0F;
        }
        float yawInput = 0.0F;
        if (isKeyDown(window, GLFW.GLFW_KEY_D)) {
            yawInput += 1.0F;
        }
        if (isKeyDown(window, GLFW.GLFW_KEY_A)) {
            yawInput -= 1.0F;
        }

        boolean spaceDown = isKeyDown(window, GLFW.GLFW_KEY_SPACE);
        boolean ctrlDown = isKeyDown(window, GLFW.GLFW_KEY_LEFT_CONTROL) || isKeyDown(window, GLFW.GLFW_KEY_LEFT_SHIFT);
        float throttleDelta = 0.0F;
        if (spaceDown) {
            throttleDelta += 1.0F;
        }
        if (ctrlDown) {
            throttleDelta -= 1.0F;
        }

        int flags = 0;
        if (spaceDown && rocket.getFlightPhase() == ModularRocketFlightEntity.FlightPhase.RETRO_DESCENT) {
            flags |= ModularRocketControlPayload.FLAG_RETRO_BURN;
        }

        boolean gDown = isKeyDown(window, GLFW.GLFW_KEY_G);
        if (gDown && !gKeyWasDown && enterGraceTicks == 0) {
            if (isKeyDown(window, GLFW.GLFW_KEY_LEFT_SHIFT) || isKeyDown(window, GLFW.GLFW_KEY_RIGHT_SHIFT)) {
                flags |= ModularRocketControlPayload.FLAG_TOGGLE_AUTOPILOT;
            } else {
                flags |= ModularRocketControlPayload.FLAG_MANUAL_STAGE;
            }
        }
        gKeyWasDown = gDown;

        boolean gearDown = isKeyDown(window, GLFW.GLFW_KEY_N) || isKeyDown(window, GLFW.GLFW_KEY_L);
        if (gearDown && !lKeyWasDown) {
            flags |= ModularRocketControlPayload.FLAG_TOGGLE_LANDING_GEAR;
        }
        lKeyWasDown = gearDown;

        boolean xDown = isKeyDown(window, GLFW.GLFW_KEY_X);
        if (xDown && !xKeyWasDown) {
            flags |= ModularRocketControlPayload.FLAG_ENGINE_CUTOFF;
        }
        xKeyWasDown = xDown;

        boolean jDown = isKeyDown(window, GLFW.GLFW_KEY_J);
        if (jDown && !jKeyWasDown) {
            flags |= ModularRocketControlPayload.FLAG_DEPLOY_PAYLOAD;
        }
        jKeyWasDown = jDown;

        boolean hasActiveInput = Math.abs(pitchInput) > 0.01F
                || Math.abs(yawInput) > 0.01F
                || Math.abs(throttleDelta) > 0.01F
                || flags != 0;
        if (hasActiveInput || wasSendingInput) {
            ClientPlayNetworking.send(new ModularRocketControlPayload(
                    rocket.getId(),
                    pitchInput,
                    yawInput,
                    throttleDelta,
                    flags
            ));
            wasSendingInput = hasActiveInput;
        }
    }

    private static void onRenderHud(GuiGraphics graphics, DeltaTracker deltaTracker) {
        if (!active) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ModularRocketFlightEntity rocket = getActiveRocket();
        if (rocket == null || mc.player == null) {
            return;
        }

        Font font = mc.font;
        int w = graphics.guiWidth();
        int h = graphics.guiHeight();

        // Top Mission Control telemetry banner
        int panelW = 286;
        int panelH = 44;
        int px = (w - panelW) / 2;
        int py = 8;
        graphics.fill(px, py, px + panelW, py + panelH, 0xCC0D1622);
        graphics.renderOutline(px, py, panelW, panelH, 0xFF4CC4F0);

        String phaseName = switch (rocket.getFlightPhase()) {
            case ASCENT -> "SUBIDA";
            case HOT_STAGING -> "HOT-STAGING";
            case COASTING -> "COASTING";
            case LES_ABORT -> "ABORTAGEM";
            case RETRO_DESCENT -> "DESCIDA RETRO";
            case LANDED -> "POUSADO";
            case ORBITAL_APPROACH -> "APROX. ORBITAL";
            case DOCKING -> "DOCKAGEM";
            case DOCKED -> "ACOPLADO";
            case UNDOCKING -> "DESACOPLANDO";
            case ORBITAL_HOVER -> "ESPERA ORBITAL";
        };
        double horizDist = Math.sqrt(RequestActiveUnmannedRocketsPayload.horizontalDistanceSqr(rocket, mc.player));
        String camMode = onboardCamera ? "CAM: BORDO" : "CAM: ÓRBITA";
        String header = String.format(Locale.ROOT, "LINK REMOTO // %s  [%s]  XZ %.0fm", phaseName, camMode, horizDist);
        graphics.drawCenteredString(font, header, w / 2, py + 5, 0xFF7CE8FF);

        double vyMs = rocket.getDeltaMovement().y * 20.0;
        String stats = String.format(
                Locale.ROOT,
                "ALT Y:%.0f  AGL:%.0fm  Vy:%+.1fm/s  THR:%d%%  FUEL:%.0f%%",
                rocket.getY(),
                rocket.getAglBlocks(),
                vyMs,
                Math.round(rocket.getThrottle() * 100.0F),
                rocket.getTotalFuelPercent()
        );
        graphics.drawCenteredString(font, stats, w / 2, py + 18, 0xFFE6F0FA);

        String sub = String.format(
                Locale.ROOT,
                "TWR:%.2f  PILOTO AUTO:%s  TREM:%s",
                rocket.getCurrentTwr(),
                rocket.isAutopilotEnabled() ? "ON" : "MANUAL",
                rocket.isLandingGearDeployed() ? "BAIXADO" : "RECOLHIDO"
        );
        graphics.drawCenteredString(font, sub, w / 2, py + 31, 0xFFA5C2DC);

        // Bottom controls bar
        String hint = rocket.getFlightPhase() == ModularRocketFlightEntity.FlightPhase.LANDED
                ? "[Espaço] Decolar Remotamente  |  [V] Câmera  |  [ESC] Desconectar"
                : "[WASD] Atitude  [Espaço/Ctrl] Empuxo  [X] Corte  [N] Trem  [G] Estágio  [Shift+G] Auto  [V] Câm  [ESC] Sair";
        int hintW = font.width(hint) + 16;
        int hx = (w - hintW) / 2;
        int hy = h - 22;
        graphics.fill(hx, hy, hx + hintW, hy + 15, 0xB80D1622);
        graphics.renderOutline(hx, hy, hintW, 15, 0xFF335577);
        graphics.drawCenteredString(font, hint, w / 2, hy + 4, 0xFFD9ECFF);
    }
}
