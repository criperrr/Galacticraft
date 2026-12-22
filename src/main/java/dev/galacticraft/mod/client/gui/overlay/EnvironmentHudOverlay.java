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

import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.attachments.PlayerEnvironmentAttachment;
import dev.galacticraft.mod.client.difficulty.ClientDifficultyState;
import dev.galacticraft.mod.client.environment.ClientEnvironmentState;
import dev.galacticraft.mod.client.gui.theme.GCGuiAnimator;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.entity.vehicle.LanderEntity;
import dev.galacticraft.mod.content.entity.vehicle.ModularVehicleEntity;
import dev.galacticraft.mod.environment.EnvironmentSnapshot;
import dev.galacticraft.mod.network.s2c.PlayerEnvironmentSyncPayload;
import dev.galacticraft.mod.util.Translations;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

/**
 * Minimalist distributed HUD C environmental telemetry overlay flanking the Minecraft hotbar
 * (with automatic shift for the offhand slot and bottom-corner fallback when piloting vehicles).
 * <p>
 * Inverted difficulty information density:
 * <ul>
 *   <li>{@link GCModDifficulty.HudMode#FULL} ({@code EASY}): full guided telemetry (ambient + body temp, pressure + type, breach timer, rad + exact mSv + bar).</li>
 *   <li>{@link GCModDifficulty.HudMode#ESSENTIAL} ({@code NORMAL}): clean essential readouts (ambient temp, pressure, rad rate + dose micro-bar).</li>
 *   <li>{@link GCModDifficulty.HudMode#MINIMAL_ICONS} ({@code HARDCORE}): zero numbers; safe icons are 100% invisible and only active alert/danger icons appear.</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class EnvironmentHudOverlay {
    private static final ResourceLocation ICON_TEMP_OK = Constant.id("textures/gui/aerospace/env_temp_ok.png");
    private static final ResourceLocation ICON_TEMP_HOT = Constant.id("textures/gui/aerospace/env_temp_hot.png");
    private static final ResourceLocation ICON_TEMP_COLD = Constant.id("textures/gui/aerospace/env_temp_cold.png");
    private static final ResourceLocation ICON_PRES_OK = Constant.id("textures/gui/aerospace/env_pressure_ok.png");
    private static final ResourceLocation ICON_PRES_WARN = Constant.id("textures/gui/aerospace/env_pressure_warn.png");
    private static final ResourceLocation ICON_PRES_DANGER = Constant.id("textures/gui/aerospace/env_pressure_danger.png");
    private static final ResourceLocation ICON_RAD_OK = Constant.id("textures/gui/aerospace/env_radiation_ok.png");
    private static final ResourceLocation ICON_RAD_WARN = Constant.id("textures/gui/aerospace/env_radiation_warn.png");
    private static final ResourceLocation ICON_RAD_DANGER = Constant.id("textures/gui/aerospace/env_radiation_danger.png");
    private static final ResourceLocation ICON_SEALED = Constant.id("textures/gui/aerospace/env_sealed.png");
    private static final ResourceLocation ICON_EXPOSED = Constant.id("textures/gui/aerospace/env_exposed.png");

    private static final Component LABEL_SEALED = Component.translatable(Translations.Environment.HUD_SEALED);
    private static final Component LABEL_EXPOSED = Component.translatable(Translations.Environment.HUD_EXPOSED);
    private static final Component LABEL_BREACH_ACTIVE = Component.translatable(Translations.Environment.HUD_BREACH_ACTIVE);
    private static final Component LABEL_VACUUM = Component.translatable(Translations.Environment.HUD_VACUUM);
    private static final Component LABEL_HYPERBARIC = Component.translatable(Translations.Environment.HUD_HYPERBARIC);
    private static final Component LABEL_NOMINAL = Component.translatable(Translations.Environment.HUD_NOMINAL);

    private static final int PILL_BG = 0x9E070B12;
    private static final int PILL_DANGER_BG = 0xAA441012;
    private static final int PILL_BORDER = 0x30B4D2F0;
    private static final int HOTBAR_HALF_W = 91;
    private static final int OFFHAND_RESERVE = 29;

    // Pass 3 perf: cached formatted Components rebuilt only when the delta-synced payload reference changes
    private static PlayerEnvironmentSyncPayload cachedPayload = null;
    private static Component cachedAmbTempComp = Component.empty();
    private static Component cachedBodyTempComp = Component.empty();
    private static Component cachedPresComp = Component.empty();
    private static Component cachedRadComp = Component.empty();
    private static Component cachedDoseComp = Component.empty();

    // Zero-alloc cached disaster banner text rebuilt only when payload, difficulty, or HUD mode changes
    private static dev.galacticraft.mod.network.s2c.DisasterSyncPayload cachedDisasterPayload = null;
    private static GCModDifficulty cachedDisasterDifficulty = null;
    private static GCModDifficulty.HudMode cachedDisasterMode = null;
    private static boolean cachedDisasterCreative = false;
    private static Component cachedDisasterLabel = Component.empty();

    private EnvironmentHudOverlay() {
    }

    public static void reset() {
        cachedPayload = null;
        cachedDisasterPayload = null;
        cachedDisasterDifficulty = null;
        cachedDisasterMode = null;
        cachedDisasterCreative = false;
        cachedDisasterLabel = Component.empty();
    }

    private static void ensureCachedText(@NotNull PlayerEnvironmentSyncPayload data) {
        if (data == cachedPayload) {
            return;
        }
        cachedPayload = data;
        cachedAmbTempComp = Component.literal(String.format(Locale.ROOT, "%+.0f\u00B0C", data.ambientTempC()));
        cachedBodyTempComp = Component.translatable(
                Translations.Environment.HUD_BODY_SHORT,
                String.format(Locale.ROOT, "%.1f", data.bodyTempC())
        );
        cachedPresComp = Component.literal(formatPressure(data.pressureAtm()));
        cachedRadComp = Component.literal(formatRad(data.radiationMSvPerHour()));
        cachedDoseComp = Component.literal(String.format(Locale.ROOT, "%.0fmSv", data.accumulatedDoseMSv()));
    }

    public static void onHudRender(@NotNull GuiGraphics graphics, @NotNull DeltaTracker delta) {
        if (dev.galacticraft.mod.client.gui.screen.manual.AstroCamController.isActive()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.level == null || mc.player == null || mc.player.isSpectator()) {
            return;
        }
        if (mc.player.getVehicle() instanceof LanderEntity
                || mc.player.getVehicle() instanceof dev.galacticraft.mod.content.entity.vehicle.ModularRocketFlightEntity) {
            return;
        }

        int screenW = mc.getWindow().getGuiScaledWidth();
        int screenH = mc.getWindow().getGuiScaledHeight();
        float partialTick = delta.getGameTimeDeltaPartialTick(false);
        float animSeconds = ((mc.level.getGameTime() % 24000L) + partialTick) * 0.05F * 0.45F;
        GCModDifficulty difficulty = ClientDifficultyState.getCurrentDifficulty();
        GCModDifficulty.HudMode mode = mc.player.isCreative()
                ? GCModDifficulty.HudMode.ESSENTIAL
                : difficulty.hudMode();
        if (mode == GCModDifficulty.HudMode.MINIMAL_ICONS
                && dev.galacticraft.mod.content.item.SensorGlassesItem.isWearing(mc.player)) {
            mode = GCModDifficulty.HudMode.ESSENTIAL;
        }

        // Planetary disaster warning / active alert banner: hidden in HARDCORE Survival/Adventure
        // (no disaster name, no category, no timer, regardless of Sensor Goggles), visible in Creative!
        boolean hideDisasterHud = difficulty == GCModDifficulty.HARDCORE && !mc.player.isCreative();
        if (!hideDisasterHud) {
            dev.galacticraft.mod.network.s2c.DisasterSyncPayload disaster =
                    dev.galacticraft.mod.client.disaster.ClientDisasterAtmosphere.getLatest();
            if (disaster != null && disaster.hasDisaster()) {
                renderDisasterBanner(graphics, mc.font, disaster, difficulty, mode, mc.player.isCreative(), screenW, animSeconds);
            }
        }

        if (!ClientEnvironmentState.shouldShowHud()) {
            return;
        }

        PlayerEnvironmentSyncPayload data = ClientEnvironmentState.getLatest();
        if (data == null) {
            return;
        }
        ensureCachedText(data);

        ModularVehicleEntity vehicle = mc.player.getVehicle() instanceof ModularVehicleEntity v ? v : null;
        int vehicleRightReserveH = computeVehicleRightHudHeight(vehicle);
        boolean hasOffhand = !mc.player.getOffhandItem().isEmpty();

        switch (mode) {
            case FULL -> renderFullWings(graphics, mc.font, data, screenW, screenH, vehicleRightReserveH, hasOffhand, animSeconds);
            case ESSENTIAL -> renderEssentialWings(graphics, mc.font, data, screenW, screenH, vehicleRightReserveH, hasOffhand);
            case MINIMAL_ICONS -> renderHardcoreIcons(graphics, data, screenW, screenH, vehicleRightReserveH, hasOffhand, animSeconds);
        }

        // Room atmosphere telemetry pill & directional breach arrow (C1a)
        dev.galacticraft.mod.network.s2c.RoomStateSyncPayload room =
                dev.galacticraft.mod.client.environment.ClientRoomAtmosphereState.getActiveRoom(mc.level.getGameTime());
        if (room != null) {
            renderRoomAtmosphereBadge(graphics, mc.font, mc.player, room, mode, screenW, screenH, animSeconds);
        }
    }

    private static void renderDisasterBanner(
            @NotNull GuiGraphics graphics,
            @NotNull Font font,
            @NotNull dev.galacticraft.mod.network.s2c.DisasterSyncPayload disaster,
            @NotNull GCModDifficulty difficulty,
            @NotNull GCModDifficulty.HudMode mode,
            boolean isCreative,
            int screenW,
            float animSeconds
    ) {
        dev.galacticraft.api.disaster.DisasterPhase phase = dev.galacticraft.api.disaster.DisasterPhase.byId(disaster.phaseOrdinal());
        if (phase == dev.galacticraft.api.disaster.DisasterPhase.NONE) {
            return;
        }
        dev.galacticraft.api.disaster.DisasterSeverity severity = dev.galacticraft.api.disaster.DisasterSeverity.byId(disaster.severityOrdinal());
        dev.galacticraft.mod.disaster.DisasterIntensityCategory cat =
                dev.galacticraft.mod.disaster.DisasterIntensityCategory.fromScale(disaster.intensityScale());
        int accent = cat.argbColor();
        boolean pulse = phase == dev.galacticraft.api.disaster.DisasterPhase.ACTIVE
                && (cat.tier() >= 3 || severity == dev.galacticraft.api.disaster.DisasterSeverity.EXTREME)
                && GCGuiAnimator.pulse(animSeconds, 4.0F) > 0.5F;
        // Hardcore rule: hide timer in Survival/Adventure (even with Sensor Goggles), show full telemetry in Creative
        boolean hideTimer = difficulty == GCModDifficulty.HARDCORE && !isCreative;
        if (cachedDisasterPayload != disaster
                || cachedDisasterDifficulty != difficulty
                || cachedDisasterMode != mode
                || cachedDisasterCreative != isCreative) {
            cachedDisasterPayload = disaster;
            cachedDisasterDifficulty = difficulty;
            cachedDisasterMode = mode;
            cachedDisasterCreative = isCreative;
            Component name = Component.translatable("disaster." + disaster.disasterId().getNamespace() + "." + disaster.disasterId().getPath());
            if (mode == GCModDifficulty.HudMode.MINIMAL_ICONS) {
                cachedDisasterLabel = Component.literal((phase == dev.galacticraft.api.disaster.DisasterPhase.WARNING ? "! " : "!! ")
                        + cat.badgeLabel() + " " + name.getString());
            } else if (hideTimer) {
                String key = phase == dev.galacticraft.api.disaster.DisasterPhase.WARNING
                        ? "hud.galacticraft.disaster.warning.notimer"
                        : "hud.galacticraft.disaster.active.notimer";
                Component badge = Component.translatable(disaster.orbitalEnhancedForecast()
                        ? "hud.galacticraft.disaster.sat"
                        : "hud.galacticraft.disaster.local");
                cachedDisasterLabel = Component.translatable(key, name)
                        .append(Component.literal(" [" + cat.badgeLabel() + " | " + badge.getString() + "]"));
            } else {
                int secs = Math.max(1, disaster.ticksRemaining() / 20);
                String key = phase == dev.galacticraft.api.disaster.DisasterPhase.WARNING
                        ? "hud.galacticraft.disaster.warning"
                        : "hud.galacticraft.disaster.active";
                Component badge = Component.translatable(disaster.orbitalEnhancedForecast()
                        ? "hud.galacticraft.disaster.sat"
                        : "hud.galacticraft.disaster.local");
                cachedDisasterLabel = Component.translatable(key, name, secs)
                        .append(Component.literal(" [" + cat.badgeLabel() + " | " + badge.getString() + "]"));
            }
        }
        Component label = cachedDisasterLabel;
        int pillW = Math.max(146, Math.min(294, font.width(label) + 24));
        int x = (screenW - pillW) / 2;
        int y = 6;
        drawPill(graphics, x, y, pillW, 19, accent, true, pulse);
        GCGuiTheme.drawScaledText(graphics, font, label, x + pillW / 2, y + 4, accent, 0.72F, 1, pillW - 12);

        int barX = x + 5;
        int barY = y + 15;
        int barW = pillW - 10;
        graphics.fill(barX, barY, barX + barW, barY + 2, 0x70101824);
        if (hideTimer) {
            // Live activity sweep indicator (conveys storm intensity without leaking remaining duration)
            int segW = Math.max(18, Math.round(barW * (0.18F + 0.10F * cat.tier())));
            float sweep = 0.5F + 0.5F * Mth.sin(animSeconds * (2.6F + 0.65F * cat.tier()));
            int segX = barX + Math.round((barW - segW) * sweep);
            graphics.fill(segX, barY, segX + segW, barY + 2, accent);
        } else {
            float frac = disaster.totalTicks() > 0
                    ? Mth.clamp((float) disaster.ticksRemaining() / (float) disaster.totalTicks(), 0.0F, 1.0F)
                    : 0.0F;
            int fillW = Math.round(barW * frac);
            if (fillW > 0) {
                graphics.fill(barX, barY, barX + fillW, barY + 2, accent);
            }
        }
    }

    private static void renderRoomAtmosphereBadge(
            @NotNull GuiGraphics graphics,
            @NotNull Font font,
            @NotNull net.minecraft.world.entity.player.Player player,
            @NotNull dev.galacticraft.mod.network.s2c.RoomStateSyncPayload room,
            @NotNull GCModDifficulty.HudMode mode,
            int screenW,
            int screenH,
            float animSeconds
    ) {
        dev.galacticraft.api.atmosphere.AtmosphereState state = dev.galacticraft.api.atmosphere.AtmosphereState.byOrdinal(room.stateOrdinal());
        boolean alarming = state.isAlarming() || room.breachCount() > 0;
        if (mode == GCModDifficulty.HudMode.MINIMAL_ICONS && !alarming) {
            return;
        }
        int accent = switch (state) {
            case SEALED -> GCGuiTheme.EMERALD;
            case REPRESSURIZING -> GCGuiTheme.CYAN;
            case COMPENSATED_LEAK, SUSPENDED -> GCGuiTheme.AMBER;
            case LEAKING, CONTAMINATED, DEPRESSURIZED -> GCGuiTheme.CORAL;
        };
        boolean pulse = alarming && GCGuiAnimator.pulse(animSeconds, 5.0F) > 0.5F;
        String arrow = room.hasNearestBreach() ? computeBreachDirectionArrow(player, room.nearestBreachPos()) : "";
        String text;
        if (mode == GCModDifficulty.HudMode.MINIMAL_ICONS) {
            text = arrow.isEmpty() ? "!" : ("! " + arrow);
        } else {
            int kpa = Math.round(room.pressure() * 101.3F);
            text = room.breachCount() > 0
                    ? String.format(Locale.ROOT, "%dkPa [%d] %s", kpa, room.breachCount(), arrow).trim()
                    : String.format(Locale.ROOT, "%dkPa %d%%", kpa, Math.round(room.breathableFraction() * 100.0F));
        }
        int pillW = Math.max(52, Math.min(110, font.width(text) + 14));
        int x = (screenW - pillW) / 2;
        int y = screenH - 58;
        drawPill(graphics, x, y, pillW, 13, accent, true, pulse);
        GCGuiTheme.drawScaledText(graphics, font, Component.literal(text), x + pillW / 2, y + 3, accent, 0.72F, 1, pillW - 6);
    }

    private static @NotNull String computeBreachDirectionArrow(@NotNull net.minecraft.world.entity.player.Player player, @NotNull net.minecraft.core.BlockPos target) {
        double dx = (target.getX() + 0.5) - player.getX();
        double dz = (target.getZ() + 0.5) - player.getZ();
        double worldAngle = Math.toDegrees(Math.atan2(-dx, dz));
        double rel = Mth.wrapDegrees(worldAngle - player.getYRot());
        if (rel >= -45.0 && rel <= 45.0) {
            return "^";
        } else if (rel > 45.0 && rel < 135.0) {
            return ">";
        } else if (rel < -45.0 && rel > -135.0) {
            return "<";
        }
        return "v";
    }

    /**
     * Returns the vertical pixel space occupied by bottom-right vehicle HUD panels
     * ({@code VehicleDrivingHud} / {@code FixedWingFlightHud}) when piloting a modular vehicle, or {@code 0}.
     */
    private static int computeVehicleRightHudHeight(ModularVehicleEntity vehicle) {
        if (vehicle == null) {
            return 0;
        }
        int boxH;
        if (vehicle.isFixedWing()) {
            boxH = 92;
        } else if (vehicle.isRocketTransporter()) {
            boxH = vehicle.hasCarriedRocket() ? 132 : 116;
        } else {
            boxH = 64;
        }
        // Vehicle HUD sits at y = screenH - boxH - 12; leave 4px gap above it
        return boxH + 16;
    }

    /**
     * EASY mode: full guided telemetry flanking the hotbar (ambient + body temp, pressure + type,
     * predictive breach timer, sealed/exposed status, radiation rate + exact mSv + micro-bar).
     */
    private static void renderFullWings(
            GuiGraphics graphics,
            Font font,
            PlayerEnvironmentSyncPayload data,
            int screenW,
            int screenH,
            int vehicleRightReserveH,
            boolean hasOffhand,
            float animSeconds
    ) {
        boolean sheltered = data.hasFlag(PlayerEnvironmentSyncPayload.FLAG_SHELTERED);
        boolean tempDanger = data.hasFlag(PlayerEnvironmentSyncPayload.FLAG_TEMP_DANGER);
        boolean tempAlert = data.hasFlag(PlayerEnvironmentSyncPayload.FLAG_TEMP_ALERT);
        boolean presDanger = data.hasFlag(PlayerEnvironmentSyncPayload.FLAG_PRES_DANGER);
        boolean presAlert = data.hasFlag(PlayerEnvironmentSyncPayload.FLAG_PRES_ALERT);
        boolean radDanger = data.hasFlag(PlayerEnvironmentSyncPayload.FLAG_RAD_DANGER);
        boolean radAlert = data.hasFlag(PlayerEnvironmentSyncPayload.FLAG_RAD_ALERT);

        int pillH = 20;
        int leftW = 112;
        int rightW = 114;
        boolean narrowScreen = screenW < (HOTBAR_HALF_W * 2 + leftW + rightW + (hasOffhand ? OFFHAND_RESERVE : 0) + 20);
        int leftBottomY = narrowScreen ? (screenH - 28) : (screenH - 4);
        boolean inVehicle = vehicleRightReserveH > 0;
        int rightBottomY = inVehicle ? (screenH - vehicleRightReserveH) : leftBottomY;

        int leftX = narrowScreen ? 4 : computeLeftWingX(screenW, leftW, hasOffhand);
        int rightX = narrowScreen ? (screenW - rightW - 4) : computeRightWingX(screenW, rightW, inVehicle);

        // Predictive breach timer or active breach banner above left wing
        boolean showBreach = !sheltered && data.pressureGraceTicks() > 0 && data.pressureGraceMaxTicks() > 0;
        if (showBreach) {
            int remTicks = Math.max(0, data.pressureGraceMaxTicks() - data.pressureGraceTicks());
            Component warn = remTicks <= 0
                    ? LABEL_BREACH_ACTIVE
                    : Component.translatable(Translations.Environment.HUD_BREACH_IN, String.format(Locale.ROOT, "%.1fs", remTicks / 20.0F));
            boolean pulse = GCGuiAnimator.pulse(animSeconds, 5.5F) > 0.5F;
            int by = leftBottomY - pillH * 2 - 21;
            drawPill(graphics, leftX, by, leftW, 15, GCGuiTheme.CORAL, true, pulse);
            GCGuiTheme.drawScaledText(graphics, font, warn, leftX + 6, by + 4, 0xFFFF8888, 0.72F, 0, leftW - 10);
        }

        // Left-Top: Ambient Temp + Body Temp
        int tempY = leftBottomY - pillH * 2 - 3;
        int tempCol = hazardColor(tempDanger, tempAlert);
        drawPill(graphics, leftX, tempY, leftW, pillH, tempCol, true, false);
        GCGuiTheme.drawBlendedSprite(graphics, tempIcon(data, tempDanger, tempAlert), leftX + 5, tempY + 2, 16, 16);
        GCGuiTheme.drawScaledText(graphics, font, cachedAmbTempComp, leftX + 23, tempY + 6, GCGuiTheme.TEXT_PRIMARY, 0.80F, 0, 38);
        GCGuiTheme.drawScaledText(graphics, font, cachedBodyTempComp, leftX + leftW - 5, tempY + 7, tempCol, 0.68F, 2, 46);

        // Left-Bottom: Pressure + Type (VACUUM / HYPERB. / NOMINAL)
        int presY = leftBottomY - pillH;
        int presCol = hazardColor(presDanger, presAlert);
        drawPill(graphics, leftX, presY, leftW, pillH, presCol, true, false);
        GCGuiTheme.drawBlendedSprite(graphics, pressureIcon(presDanger, presAlert), leftX + 5, presY + 2, 16, 16);
        Component presTag = sheltered ? LABEL_NOMINAL
                : (data.pressureAtm() < EnvironmentSnapshot.VACUUM_THRESHOLD_ATM ? LABEL_VACUUM
                : (data.pressureAtm() > EnvironmentSnapshot.HYPERBARIC_THRESHOLD_ATM ? LABEL_HYPERBARIC : LABEL_NOMINAL));
        GCGuiTheme.drawScaledText(graphics, font, cachedPresComp, leftX + 23, presY + 6, GCGuiTheme.TEXT_PRIMARY, 0.80F, 0, 44);
        GCGuiTheme.drawScaledText(graphics, font, presTag, leftX + leftW - 5, presY + 7, presCol, 0.68F, 2, 38);

        // Right-Top: Sealed / Exposed status (docked cleanly above vehicle HUD when riding)
        int statusY = rightBottomY - pillH * 2 - 3;
        boolean anyDanger = tempDanger || presDanger || radDanger;
        int statusCol = sheltered ? GCGuiTheme.EMERALD : (anyDanger ? GCGuiTheme.CORAL : GCGuiTheme.AMBER);
        drawPill(graphics, rightX, statusY, rightW, pillH, statusCol, true, false);
        GCGuiTheme.drawBlendedSprite(graphics, sheltered ? ICON_SEALED : ICON_EXPOSED, rightX + 5, statusY + 2, 16, 16);
        GCGuiTheme.drawScaledText(graphics, font, sheltered ? LABEL_SEALED : LABEL_EXPOSED, rightX + 24, statusY + 6, statusCol, 0.80F, 0, rightW - 28);

        // Right-Bottom: Radiation rate + exact mSv + scissor-clipped dose micro-bar
        int radY = rightBottomY - pillH;
        int radCol = (radDanger || radAlert) ? hazardColor(radDanger, radAlert) : GCGuiTheme.INDIGO;
        drawPill(graphics, rightX, radY, rightW, pillH, radCol, true, false);
        GCGuiTheme.drawBlendedSprite(graphics, radiationIcon(radDanger, radAlert), rightX + 5, radY + 2, 16, 16);
        GCGuiTheme.drawScaledText(graphics, font, cachedRadComp, rightX + 23, radY + 5, GCGuiTheme.TEXT_PRIMARY, 0.78F, 0, 52);
        GCGuiTheme.drawScaledText(graphics, font, cachedDoseComp, rightX + rightW - 5, radY + 5, 0xFFB9C8DE, 0.68F, 2, 34);
        drawDoseMicroBar(graphics, rightX + 23, radY + pillH - 4, rightW - 28, data.accumulatedDoseMSv());
    }

    /**
     * NORMAL mode: clean essential readouts flanking the hotbar (ambient temp, pressure,
     * sealed/exposed status, radiation rate + micro-bar; no body temp, breach timer, or numeric dose).
     */
    private static void renderEssentialWings(
            GuiGraphics graphics,
            Font font,
            PlayerEnvironmentSyncPayload data,
            int screenW,
            int screenH,
            int vehicleRightReserveH,
            boolean hasOffhand
    ) {
        boolean sheltered = data.hasFlag(PlayerEnvironmentSyncPayload.FLAG_SHELTERED);
        boolean tempDanger = data.hasFlag(PlayerEnvironmentSyncPayload.FLAG_TEMP_DANGER);
        boolean tempAlert = data.hasFlag(PlayerEnvironmentSyncPayload.FLAG_TEMP_ALERT);
        boolean presDanger = data.hasFlag(PlayerEnvironmentSyncPayload.FLAG_PRES_DANGER);
        boolean presAlert = data.hasFlag(PlayerEnvironmentSyncPayload.FLAG_PRES_ALERT);
        boolean radDanger = data.hasFlag(PlayerEnvironmentSyncPayload.FLAG_RAD_DANGER);
        boolean radAlert = data.hasFlag(PlayerEnvironmentSyncPayload.FLAG_RAD_ALERT);

        int pillH = 20;
        int leftW = 74;
        int rightW = 82;
        boolean narrowScreen = screenW < (HOTBAR_HALF_W * 2 + leftW + rightW + (hasOffhand ? OFFHAND_RESERVE : 0) + 20);
        int leftBottomY = narrowScreen ? (screenH - 28) : (screenH - 4);
        boolean inVehicle = vehicleRightReserveH > 0;
        int rightBottomY = inVehicle ? (screenH - vehicleRightReserveH) : leftBottomY;

        int leftX = narrowScreen ? 4 : computeLeftWingX(screenW, leftW, hasOffhand);
        int rightX = narrowScreen ? (screenW - rightW - 4) : computeRightWingX(screenW, rightW, inVehicle);

        int tempY = leftBottomY - pillH * 2 - 3;
        int presY = leftBottomY - pillH;

        // Left-Top: Ambient temp only
        int tempCol = hazardColor(tempDanger, tempAlert);
        drawPill(graphics, leftX, tempY, leftW, pillH, tempCol, true, false);
        GCGuiTheme.drawBlendedSprite(graphics, tempIcon(data, tempDanger, tempAlert), leftX + 5, tempY + 2, 16, 16);
        GCGuiTheme.drawScaledText(
                graphics, font, cachedAmbTempComp,
                leftX + 24, tempY + 6, GCGuiTheme.TEXT_PRIMARY, 0.80F, 0, leftW - 28
        );

        // Left-Bottom: Pressure only
        int presCol = hazardColor(presDanger, presAlert);
        drawPill(graphics, leftX, presY, leftW, pillH, presCol, true, false);
        GCGuiTheme.drawBlendedSprite(graphics, pressureIcon(presDanger, presAlert), leftX + 5, presY + 2, 16, 16);
        GCGuiTheme.drawScaledText(
                graphics, font, cachedPresComp,
                leftX + 24, presY + 6, GCGuiTheme.TEXT_PRIMARY, 0.80F, 0, leftW - 28
        );

        // Right-Top: Sealed / Exposed (docked cleanly above vehicle HUD when riding)
        int statusY = rightBottomY - pillH * 2 - 3;
        boolean anyDanger = tempDanger || presDanger || radDanger;
        int statusCol = sheltered ? GCGuiTheme.EMERALD : (anyDanger ? GCGuiTheme.CORAL : GCGuiTheme.AMBER);
        drawPill(graphics, rightX, statusY, rightW, pillH, statusCol, true, false);
        GCGuiTheme.drawBlendedSprite(graphics, sheltered ? ICON_SEALED : ICON_EXPOSED, rightX + 5, statusY + 2, 16, 16);
        GCGuiTheme.drawScaledText(graphics, font, sheltered ? LABEL_SEALED : LABEL_EXPOSED, rightX + 24, statusY + 6, statusCol, 0.80F, 0, rightW - 28);

        // Right-Bottom: Radiation rate + micro-bar (no numeric mSv text)
        int radY = rightBottomY - pillH;
        int radCol = (radDanger || radAlert) ? hazardColor(radDanger, radAlert) : GCGuiTheme.INDIGO;
        drawPill(graphics, rightX, radY, rightW, pillH, radCol, true, false);
        GCGuiTheme.drawBlendedSprite(graphics, radiationIcon(radDanger, radAlert), rightX + 5, radY + 2, 16, 16);
        GCGuiTheme.drawScaledText(graphics, font, cachedRadComp, rightX + 24, radY + 5, GCGuiTheme.TEXT_PRIMARY, 0.78F, 0, rightW - 28);
        drawDoseMicroBar(graphics, rightX + 24, radY + pillH - 4, rightW - 29, data.accumulatedDoseMSv());
    }

    /**
     * HARDCORE mode: zero numbers on screen and safe icons are 100% invisible.
     * Only hazards actively in ALERT or DANGER appear as clean 22x22 translucent icon tiles
     * flanking the hotbar (pulsing crimson when critical).
     */
    private static void renderHardcoreIcons(
            GuiGraphics graphics,
            PlayerEnvironmentSyncPayload data,
            int screenW,
            int screenH,
            int vehicleRightReserveH,
            boolean hasOffhand,
            float animSeconds
    ) {
        boolean tempDanger = data.hasFlag(PlayerEnvironmentSyncPayload.FLAG_TEMP_DANGER);
        boolean tempAlert = data.hasFlag(PlayerEnvironmentSyncPayload.FLAG_TEMP_ALERT);
        boolean presDanger = data.hasFlag(PlayerEnvironmentSyncPayload.FLAG_PRES_DANGER);
        boolean presAlert = data.hasFlag(PlayerEnvironmentSyncPayload.FLAG_PRES_ALERT);
        boolean radDanger = data.hasFlag(PlayerEnvironmentSyncPayload.FLAG_RAD_DANGER);
        boolean radAlert = data.hasFlag(PlayerEnvironmentSyncPayload.FLAG_RAD_ALERT);

        boolean showTemp = tempDanger || tempAlert;
        boolean showPres = presDanger || presAlert;
        boolean showRad = radDanger || radAlert;
        if (!showTemp && !showPres && !showRad) {
            return;
        }

        int tile = 22;
        int gap = 4;
        int leftTileY = screenH - tile - 4;
        boolean inVehicle = vehicleRightReserveH > 0;
        int rightTileY = inVehicle ? (screenH - vehicleRightReserveH - tile) : leftTileY;
        boolean pulse = GCGuiAnimator.pulse(animSeconds, 6.0F) > 0.5F;

        // Left of hotbar: Pressure and/or Temperature (always clear of chat & vehicle HUD)
        int leftCursor = screenW / 2 - HOTBAR_HALF_W - (hasOffhand ? OFFHAND_RESERVE : 0) - 6 - tile;

        if (showPres) {
            int col = presDanger ? GCGuiTheme.CORAL : GCGuiTheme.AMBER;
            drawPill(graphics, leftCursor, leftTileY, tile, tile, col, false, presDanger && pulse);
            GCGuiTheme.drawBlendedSprite(graphics, pressureIcon(presDanger, presAlert), leftCursor + 3, leftTileY + 3, 16, 16);
            leftCursor -= (tile + gap);
        }
        if (showTemp) {
            int col = tempDanger ? GCGuiTheme.CORAL : GCGuiTheme.AMBER;
            drawPill(graphics, leftCursor, leftTileY, tile, tile, col, false, tempDanger && pulse);
            GCGuiTheme.drawBlendedSprite(graphics, tempIcon(data, tempDanger, tempAlert), leftCursor + 3, leftTileY + 3, 16, 16);
        }

        // Right of hotbar (or cleanly above vehicle HUD when riding): Radiation (only if active!)
        if (showRad) {
            int rightX = inVehicle ? (screenW - tile - 10) : (screenW / 2 + HOTBAR_HALF_W + 6);
            int col = radDanger ? GCGuiTheme.CORAL : GCGuiTheme.AMBER;
            drawPill(graphics, rightX, rightTileY, tile, tile, col, false, radDanger && pulse);
            GCGuiTheme.drawBlendedSprite(graphics, radiationIcon(radDanger, radAlert), rightX + 3, rightTileY + 3, 16, 16);
        }
    }

    private static int computeLeftWingX(int screenW, int wingW, boolean hasOffhand) {
        int reserve = hasOffhand ? OFFHAND_RESERVE : 0;
        return Math.max(4, screenW / 2 - HOTBAR_HALF_W - reserve - 6 - wingW);
    }

    private static int computeRightWingX(int screenW, int wingW, boolean inVehicle) {
        if (inVehicle) {
            return screenW - wingW - 10;
        }
        return Math.min(screenW - wingW - 4, screenW / 2 + HOTBAR_HALF_W + 6);
    }

    private static void drawPill(
            GuiGraphics graphics,
            int x,
            int y,
            int w,
            int h,
            int accentColor,
            boolean accentBar,
            boolean dangerHighlight
    ) {
        int bg = dangerHighlight ? PILL_DANGER_BG : PILL_BG;
        int border = dangerHighlight ? accentColor : PILL_BORDER;
        graphics.fill(x, y, x + w, y + h, bg);
        GCGuiTheme.drawOutline(graphics, x, y, w, h, border);
        if (accentBar) {
            graphics.fill(x + 1, y + 2, x + 3, y + h - 2, accentColor);
        }
    }

    private static void drawDoseMicroBar(GuiGraphics graphics, int x, int y, int w, float doseMSv) {
        if (w <= 2) {
            return;
        }
        graphics.fill(x, y, x + w, y + 2, 0x26FFFFFF);
        float frac = Mth.clamp(doseMSv / PlayerEnvironmentAttachment.MAX_DOSE_MSV, 0.0F, 1.0F);
        int fillW = Math.round(w * frac);
        if (fillW > 0) {
            graphics.enableScissor(x, y, x + w, y + 2);
            int barCol = frac >= 0.7F ? GCGuiTheme.CORAL : (frac >= 0.45F ? GCGuiTheme.AMBER : GCGuiTheme.INDIGO);
            graphics.fill(x, y, x + fillW, y + 2, barCol);
            graphics.disableScissor();
        }
    }

    private static int hazardColor(boolean danger, boolean alert) {
        if (danger) {
            return GCGuiTheme.CORAL;
        }
        return alert ? GCGuiTheme.AMBER : GCGuiTheme.EMERALD;
    }

    private static ResourceLocation tempIcon(PlayerEnvironmentSyncPayload data, boolean danger, boolean alert) {
        if (danger || alert) {
            return (data.bodyTempC() < 36.5F || data.ambientTempC() < 0.0F) ? ICON_TEMP_COLD : ICON_TEMP_HOT;
        }
        return ICON_TEMP_OK;
    }

    private static ResourceLocation pressureIcon(boolean danger, boolean alert) {
        if (danger) {
            return ICON_PRES_DANGER;
        }
        return alert ? ICON_PRES_WARN : ICON_PRES_OK;
    }

    private static ResourceLocation radiationIcon(boolean danger, boolean alert) {
        if (danger) {
            return ICON_RAD_DANGER;
        }
        return alert ? ICON_RAD_WARN : ICON_RAD_OK;
    }

    private static String formatPressure(float atm) {
        return atm >= 10.0F
                ? String.format(Locale.ROOT, "%.1f atm", atm)
                : String.format(Locale.ROOT, "%.2f atm", atm);
    }

    private static String formatRad(float mSvH) {
        return mSvH >= 10.0F
                ? String.format(Locale.ROOT, "%.0f mSv/h", mSvH)
                : String.format(Locale.ROOT, "%.2f mSv/h", mSvH);
    }
}
