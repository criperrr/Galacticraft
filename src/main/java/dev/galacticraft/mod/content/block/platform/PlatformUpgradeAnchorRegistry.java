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

package dev.galacticraft.mod.content.block.platform;

import dev.galacticraft.api.platform.PlatformUpgradeFamily;
import dev.galacticraft.api.platform.PlatformUpgradeTier;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * Authoritative registry mapping every modular rocket platform, LandingPad, and VehiclePad
 * runtime model key and {@link PlatformUpgradeFamily} to its exact built-in architectural
 * hardpoint anchor (in local platform blocks) and class-tailored 3D upgrade model family.
 *
 * <p>Vertical tower-crown anchors incorporate the exact {@code VERTICAL_TOWER_Y_SCALE} stretch
 * applied by {@code export_platform_runtime_models.py} above {@code y = 1.0} blocks so rooftop
 * telemetry dishes seat flush atop stretched gantry crowns and the Mechazilla roof plinth.
 */
public final class PlatformUpgradeAnchorRegistry {
    private static final float PX = 16.0F;

    public enum ModelClass {
        VERTICAL("adaptive", 3),
        HIF("hif", 2),
        PAD("pad", 2);

        private final String prefix;
        private final int maxTierModel;

        ModelClass(String prefix, int maxTierModel) {
            this.prefix = prefix;
            this.maxTierModel = maxTierModel;
        }

        public String resolveModelKey(PlatformUpgradeFamily family, PlatformUpgradeTier tier) {
            int clampedTier = Math.min(tier.ordinal() + 1, this.maxTierModel);
            String tierSuffix = switch (clampedTier) {
                case 1 -> "mk1";
                case 2 -> "mk2";
                default -> "mk3";
            };
            String familySuffix = switch (family) {
                case ASSEMBLY -> "01_assembly";
                case PROPELLANT -> "02_propellant";
                case SAFETY -> "03_safety";
                case MAINTENANCE -> "04_maintenance";
                case TELEMETRY -> "05_telemetry";
                case POWER_LOGISTICS -> "06_power";
            };
            return this.prefix + "_" + familySuffix + "_" + tierSuffix;
        }
    }

    public record UpgradeAnchor(
            float xBlocks,
            float yBlocks,
            float zBlocks,
            float yawDeg,
            float scale,
            ModelClass modelClass
    ) {
        public String resolveModelKey(PlatformUpgradeFamily family, PlatformUpgradeTier tier) {
            return this.modelClass.resolveModelKey(family, tier);
        }
    }

    private static final Map<String, Map<PlatformUpgradeFamily, UpgradeAnchor>> ANCHORS = buildAnchors();

    private PlatformUpgradeAnchorRegistry() {
    }

    public static @Nullable UpgradeAnchor get(@Nullable String platformModelKey, @Nullable PlatformUpgradeFamily family) {
        if (platformModelKey == null || family == null) {
            return null;
        }
        Map<PlatformUpgradeFamily, UpgradeAnchor> map = ANCHORS.get(platformModelKey);
        return map != null ? map.get(family) : null;
    }

    public static @Nullable String resolveModelKey(
            @Nullable String platformModelKey,
            @Nullable PlatformUpgradeFamily family,
            @Nullable PlatformUpgradeTier tier
    ) {
        if (tier == null) {
            return null;
        }
        UpgradeAnchor anchor = get(platformModelKey, family);
        return anchor != null ? anchor.resolveModelKey(family, tier) : null;
    }

    public static Map<String, Map<PlatformUpgradeFamily, UpgradeAnchor>> all() {
        return ANCHORS;
    }

    private static UpgradeAnchor px(float xPx, float yPx, float zPx, float yawDeg, float scale, ModelClass cls) {
        return new UpgradeAnchor(xPx / PX, yPx / PX, zPx / PX, yawDeg, scale, cls);
    }

    private static UpgradeAnchor stretchedPx(float xPx, float yPx, float zPx, float yScale, float yawDeg, float scale, ModelClass cls) {
        float yBlk = yPx / PX;
        if (yBlk > 1.0F && yScale > 1.0F) {
            yBlk = 1.0F + (yBlk - 1.0F) * yScale;
        }
        return new UpgradeAnchor(xPx / PX, yBlk, zPx / PX, yawDeg, scale, cls);
    }

    private static Map<String, Map<PlatformUpgradeFamily, UpgradeAnchor>> buildAnchors() {
        Map<String, Map<PlatformUpgradeFamily, UpgradeAnchor>> root = new HashMap<>();

        // Horizontal HIF 1x1 (West Utility Gallery, Aft Deluge Apron, NW Runway Crown Plinth)
        Map<PlatformUpgradeFamily, UpgradeAnchor> h1 = new EnumMap<>(PlatformUpgradeFamily.class);
        h1.put(PlatformUpgradeFamily.PROPELLANT,      px(-39.0F,  8.6F, -50.2F, -90.0F, 0.88F, ModelClass.HIF));
        h1.put(PlatformUpgradeFamily.ASSEMBLY,        px(-39.0F,  8.6F, -16.7F, -90.0F, 0.88F, ModelClass.HIF));
        h1.put(PlatformUpgradeFamily.MAINTENANCE,     px(-39.0F,  8.6F,  16.7F, -90.0F, 0.88F, ModelClass.HIF));
        h1.put(PlatformUpgradeFamily.POWER_LOGISTICS, px(-39.0F,  8.6F,  50.2F, -90.0F, 0.88F, ModelClass.HIF));
        h1.put(PlatformUpgradeFamily.SAFETY,          px(  0.0F,  8.6F,-106.5F, 180.0F, 0.88F, ModelClass.HIF));
        h1.put(PlatformUpgradeFamily.TELEMETRY,       px(-22.5F, 42.5F, -72.0F,   0.0F, 0.88F, ModelClass.HIF));
        root.put("horizontal_1x1", Map.copyOf(h1));

        // Horizontal HIF 3x3 (West Utility Gallery, Aft Deluge Apron, NW Runway Crown Plinth)
        Map<PlatformUpgradeFamily, UpgradeAnchor> h3 = new EnumMap<>(PlatformUpgradeFamily.class);
        h3.put(PlatformUpgradeFamily.PROPELLANT,      px(-55.0F,  8.6F, -71.3F, -90.0F, 1.00F, ModelClass.HIF));
        h3.put(PlatformUpgradeFamily.ASSEMBLY,        px(-55.0F,  8.6F, -23.8F, -90.0F, 1.00F, ModelClass.HIF));
        h3.put(PlatformUpgradeFamily.MAINTENANCE,     px(-55.0F,  8.6F,  23.8F, -90.0F, 1.00F, ModelClass.HIF));
        h3.put(PlatformUpgradeFamily.POWER_LOGISTICS, px(-55.0F,  8.6F,  71.3F, -90.0F, 1.00F, ModelClass.HIF));
        h3.put(PlatformUpgradeFamily.SAFETY,          px(  0.0F,  8.6F,-138.5F, 180.0F, 1.00F, ModelClass.HIF));
        h3.put(PlatformUpgradeFamily.TELEMETRY,       px(-38.5F, 70.5F,-102.0F,   0.0F, 1.00F, ModelClass.HIF));
        root.put("horizontal_3x3", Map.copyOf(h3));

        // Vertical 1x1 (yScale = 1.90)
        Map<PlatformUpgradeFamily, UpgradeAnchor> v1 = new EnumMap<>(PlatformUpgradeFamily.class);
        v1.put(PlatformUpgradeFamily.ASSEMBLY,        px( 29.0F,   8.6F,   0.0F,  90.0F, 0.65F, ModelClass.VERTICAL));
        v1.put(PlatformUpgradeFamily.PROPELLANT,      px(-29.0F,   8.6F,   0.0F, -90.0F, 0.65F, ModelClass.VERTICAL));
        v1.put(PlatformUpgradeFamily.SAFETY,          px(  0.0F,   8.6F, -29.0F, 180.0F, 0.65F, ModelClass.VERTICAL));
        v1.put(PlatformUpgradeFamily.MAINTENANCE,     px(-11.0F,   8.6F,  29.0F,   0.0F, 0.62F, ModelClass.VERTICAL));
        v1.put(PlatformUpgradeFamily.POWER_LOGISTICS, px( 11.0F,   8.6F,  29.0F,   0.0F, 0.62F, ModelClass.VERTICAL));
        v1.put(PlatformUpgradeFamily.TELEMETRY,       stretchedPx(30.0F, 135.0F, -30.0F, 1.90F, 0.0F, 0.72F, ModelClass.VERTICAL));
        root.put("vertical_1x1", Map.copyOf(v1));

        // Vertical 3x3 (yScale = 1.85)
        Map<PlatformUpgradeFamily, UpgradeAnchor> v3 = new EnumMap<>(PlatformUpgradeFamily.class);
        v3.put(PlatformUpgradeFamily.ASSEMBLY,        px( 44.0F,   8.6F,   0.0F,  90.0F, 0.80F, ModelClass.VERTICAL));
        v3.put(PlatformUpgradeFamily.PROPELLANT,      px(-44.0F,   8.6F,   0.0F, -90.0F, 0.80F, ModelClass.VERTICAL));
        v3.put(PlatformUpgradeFamily.SAFETY,          px(-18.0F,   8.6F, -44.0F, 180.0F, 0.80F, ModelClass.VERTICAL));
        v3.put(PlatformUpgradeFamily.MAINTENANCE,     px(-18.0F,   8.6F,  44.0F,   0.0F, 0.80F, ModelClass.VERTICAL));
        v3.put(PlatformUpgradeFamily.POWER_LOGISTICS, px( 18.0F,   8.6F,  44.0F,   0.0F, 0.80F, ModelClass.VERTICAL));
        v3.put(PlatformUpgradeFamily.TELEMETRY,       stretchedPx(46.0F, 183.0F, -46.0F, 1.85F, 0.0F, 0.82F, ModelClass.VERTICAL));
        root.put("vertical_3x3", Map.copyOf(v3));

        // Vertical 5x5 (yScale = 1.75)
        Map<PlatformUpgradeFamily, UpgradeAnchor> v5 = new EnumMap<>(PlatformUpgradeFamily.class);
        v5.put(PlatformUpgradeFamily.ASSEMBLY,        px( 82.0F,   8.6F,   0.0F,  90.0F, 0.95F, ModelClass.VERTICAL));
        v5.put(PlatformUpgradeFamily.PROPELLANT,      px(-82.0F,   8.6F,  20.0F, -90.0F, 0.95F, ModelClass.VERTICAL));
        v5.put(PlatformUpgradeFamily.SAFETY,          px( 28.0F,   8.6F, -82.0F, 180.0F, 0.95F, ModelClass.VERTICAL));
        v5.put(PlatformUpgradeFamily.MAINTENANCE,     px(-44.0F,   8.6F,  88.0F,   0.0F, 0.95F, ModelClass.VERTICAL));
        v5.put(PlatformUpgradeFamily.POWER_LOGISTICS, px( 46.0F,   8.6F,  88.0F,   0.0F, 0.95F, ModelClass.VERTICAL));
        v5.put(PlatformUpgradeFamily.TELEMETRY,       stretchedPx(102.0F, 233.0F, -102.0F, 1.75F, 0.0F, 0.95F, ModelClass.VERTICAL));
        root.put("vertical_5x5", Map.copyOf(v5));

        // Vertical 7x7 NASA Red LUT (yScale = 1.45, all 6 wired on deck hardpoints)
        Map<PlatformUpgradeFamily, UpgradeAnchor> v7 = new EnumMap<>(PlatformUpgradeFamily.class);
        v7.put(PlatformUpgradeFamily.ASSEMBLY,        px( 106.0F,  8.6F,   28.0F,  90.0F, 1.00F, ModelClass.VERTICAL));
        v7.put(PlatformUpgradeFamily.PROPELLANT,      px(-108.0F,  8.6F,    0.0F, -90.0F, 0.95F, ModelClass.VERTICAL));
        v7.put(PlatformUpgradeFamily.SAFETY,          px( -68.0F,  8.6F, -102.0F, 180.0F, 1.00F, ModelClass.VERTICAL));
        v7.put(PlatformUpgradeFamily.MAINTENANCE,     px( -76.0F,  8.6F,  102.0F,   0.0F, 1.00F, ModelClass.VERTICAL));
        v7.put(PlatformUpgradeFamily.POWER_LOGISTICS, px(  76.0F,  8.6F,  102.0F,   0.0F, 1.00F, ModelClass.VERTICAL));
        v7.put(PlatformUpgradeFamily.TELEMETRY,       px(  96.0F,  8.6F, -102.0F,   0.0F, 0.95F, ModelClass.VERTICAL));
        root.put("vertical_7x7", Map.copyOf(v7));

        // Vertical 9x9 SpaceX Starbase Mechazilla (yScale = 1.30, Telemetry perched on Mechazilla crown!)
        Map<PlatformUpgradeFamily, UpgradeAnchor> v9 = new EnumMap<>(PlatformUpgradeFamily.class);
        v9.put(PlatformUpgradeFamily.ASSEMBLY,        px( 126.0F,  8.6F,    0.0F,  90.0F, 0.95F, ModelClass.VERTICAL));
        v9.put(PlatformUpgradeFamily.PROPELLANT,      px(-112.0F,  8.6F, -114.0F, 180.0F, 0.95F, ModelClass.VERTICAL));
        v9.put(PlatformUpgradeFamily.SAFETY,          px( 110.0F,  8.6F, -114.0F, 180.0F, 0.95F, ModelClass.VERTICAL));
        v9.put(PlatformUpgradeFamily.MAINTENANCE,     px(-108.0F,  8.6F,  116.0F,   0.0F, 0.95F, ModelClass.VERTICAL));
        v9.put(PlatformUpgradeFamily.POWER_LOGISTICS, px( 108.0F,  8.6F,  116.0F,   0.0F, 0.95F, ModelClass.VERTICAL));
        v9.put(PlatformUpgradeFamily.TELEMETRY,       stretchedPx(-120.0F, 557.0F, 0.0F, 1.30F, -90.0F, 0.90F, ModelClass.VERTICAL));
        root.put("vertical_9x9", Map.copyOf(v9));

        // Vertical 11x11 Colossal Twin-Tower Complex (yScale = 1.25)
        Map<PlatformUpgradeFamily, UpgradeAnchor> v11 = new EnumMap<>(PlatformUpgradeFamily.class);
        v11.put(PlatformUpgradeFamily.ASSEMBLY,        px( 164.0F,  8.6F,   92.0F,  90.0F, 1.05F, ModelClass.VERTICAL));
        v11.put(PlatformUpgradeFamily.PROPELLANT,      px(-164.0F,  8.6F,   92.0F, -90.0F, 1.05F, ModelClass.VERTICAL));
        v11.put(PlatformUpgradeFamily.SAFETY,          px(  72.0F,  8.6F, -158.0F, 180.0F, 1.05F, ModelClass.VERTICAL));
        v11.put(PlatformUpgradeFamily.MAINTENANCE,     px( -96.0F,  8.6F,  158.0F,   0.0F, 1.05F, ModelClass.VERTICAL));
        v11.put(PlatformUpgradeFamily.POWER_LOGISTICS, px(  96.0F,  8.6F,  158.0F,   0.0F, 1.05F, ModelClass.VERTICAL));
        v11.put(PlatformUpgradeFamily.TELEMETRY,       px( 160.0F,  8.6F, -158.0F,   0.0F, 1.05F, ModelClass.VERTICAL));
        root.put("vertical_11x11", Map.copyOf(v11));

        // Secondary LandingPads (3x3, 5x5, 7x7) — Compact PAD upgrades embedded INSIDE concrete apron!
        Map<PlatformUpgradeFamily, UpgradeAnchor> lp3 = new EnumMap<>(PlatformUpgradeFamily.class);
        lp3.put(PlatformUpgradeFamily.PROPELLANT, px(-31.7F, 7.5F,   0.0F, -90.0F, 0.90F, ModelClass.PAD));
        lp3.put(PlatformUpgradeFamily.SAFETY,     px(  0.0F, 7.5F, -31.7F, 180.0F, 0.90F, ModelClass.PAD));
        lp3.put(PlatformUpgradeFamily.TELEMETRY,  px( 31.7F, 7.5F,   0.0F,  90.0F, 0.90F, ModelClass.PAD));
        root.put("landing_pad_3x3", Map.copyOf(lp3));

        Map<PlatformUpgradeFamily, UpgradeAnchor> lp5 = new EnumMap<>(PlatformUpgradeFamily.class);
        lp5.put(PlatformUpgradeFamily.PROPELLANT, px(-47.2F, 7.5F,   0.0F, -90.0F, 1.00F, ModelClass.PAD));
        lp5.put(PlatformUpgradeFamily.SAFETY,     px(  0.0F, 7.5F, -47.2F, 180.0F, 1.00F, ModelClass.PAD));
        lp5.put(PlatformUpgradeFamily.TELEMETRY,  px( 47.2F, 7.5F,   0.0F,  90.0F, 1.00F, ModelClass.PAD));
        root.put("landing_pad_5x5", Map.copyOf(lp5));

        Map<PlatformUpgradeFamily, UpgradeAnchor> lp7 = new EnumMap<>(PlatformUpgradeFamily.class);
        lp7.put(PlatformUpgradeFamily.PROPELLANT, px(-63.2F, 7.5F,   0.0F, -90.0F, 1.05F, ModelClass.PAD));
        lp7.put(PlatformUpgradeFamily.SAFETY,     px(  0.0F, 7.5F, -63.2F, 180.0F, 1.05F, ModelClass.PAD));
        lp7.put(PlatformUpgradeFamily.TELEMETRY,  px( 63.2F, 7.5F,   0.0F,  90.0F, 1.05F, ModelClass.PAD));
        root.put("landing_pad_7x7", Map.copyOf(lp7));

        // Secondary VehiclePads (3x3, 5x5) — Compact PAD upgrades embedded INSIDE side utility shelves!
        Map<PlatformUpgradeFamily, UpgradeAnchor> vp3 = new EnumMap<>(PlatformUpgradeFamily.class);
        vp3.put(PlatformUpgradeFamily.POWER_LOGISTICS, px(-19.0F, 4.6F,  7.5F, -90.0F, 0.95F, ModelClass.PAD));
        vp3.put(PlatformUpgradeFamily.MAINTENANCE,     px( 19.0F, 4.6F, -7.5F,  90.0F, 0.95F, ModelClass.PAD));
        root.put("vehicle_pad_3x3", Map.copyOf(vp3));

        Map<PlatformUpgradeFamily, UpgradeAnchor> vp5 = new EnumMap<>(PlatformUpgradeFamily.class);
        vp5.put(PlatformUpgradeFamily.POWER_LOGISTICS, px(-34.0F, 4.6F,  15.0F, -90.0F, 1.00F, ModelClass.PAD));
        vp5.put(PlatformUpgradeFamily.MAINTENANCE,     px( 34.0F, 4.6F, -15.0F,  90.0F, 1.00F, ModelClass.PAD));
        root.put("vehicle_pad_5x5", Map.copyOf(vp5));

        return Map.copyOf(root);
    }
}
