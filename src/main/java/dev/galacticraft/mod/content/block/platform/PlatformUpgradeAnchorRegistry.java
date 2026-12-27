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
import java.util.List;
import java.util.Map;

/**
 * Authoritative registry mapping every modular rocket platform, LandingPad, and VehiclePad
 * runtime model key and {@link PlatformUpgradeFamily} to its structure-integrated animated
 * 3D upgrade overlay model.
 *
 * <p>All structural upgrades are authored directly in the parent platform's local coordinate
 * frame ({@code [0, 0, 0]} = pad center) and pre-stretched to match {@code VERTICAL_TOWER_Y_SCALE},
 * so tower-climbing welding claws, orbital laser-sintering rings, blast-rim deluge manifolds,
 * corner lightning masts, cryo umbilical booms, NDT scanner arches, crown radars/dishes, and
 * HV busbars bolt directly onto the real platform structure with crisp unstretched proportions.
 */
public final class PlatformUpgradeAnchorRegistry {
    public enum ModelClass {
        VERTICAL(3),
        HIF(3),
        PAD(2);

        private final int maxTierModel;

        ModelClass(int maxTierModel) {
            this.maxTierModel = maxTierModel;
        }

        public int clampTierNumber(PlatformUpgradeTier tier) {
            return Math.min(tier.ordinal() + 1, this.maxTierModel);
        }

        public static String familySlug(PlatformUpgradeFamily family) {
            return switch (family) {
                case ASSEMBLY -> "01_assembly";
                case PROPELLANT -> "02_propellant";
                case SAFETY -> "03_safety";
                case MAINTENANCE -> "04_maintenance";
                case TELEMETRY -> "05_telemetry";
                case POWER_LOGISTICS -> "06_power";
            };
        }
    }

    public record UpgradeAnchor(
            String platformModelKey,
            float xBlocks,
            float yBlocks,
            float zBlocks,
            float yawDeg,
            float scale,
            ModelClass modelClass,
            boolean structuralOverlay
    ) {
        public String resolveModelKey(PlatformUpgradeFamily family, PlatformUpgradeTier tier) {
            int clampedTier = this.modelClass.clampTierNumber(tier);
            return "struct_" + this.platformModelKey + "_" + ModelClass.familySlug(family) + "_mk" + clampedTier;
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

    private static Map<PlatformUpgradeFamily, UpgradeAnchor> structuralMap(
            String platformKey,
            ModelClass cls,
            List<PlatformUpgradeFamily> families
    ) {
        Map<PlatformUpgradeFamily, UpgradeAnchor> map = new EnumMap<>(PlatformUpgradeFamily.class);
        UpgradeAnchor overlay = new UpgradeAnchor(platformKey, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, cls, true);
        for (PlatformUpgradeFamily family : families) {
            map.put(family, overlay);
        }
        return Map.copyOf(map);
    }

    private static Map<String, Map<PlatformUpgradeFamily, UpgradeAnchor>> buildAnchors() {
        Map<String, Map<PlatformUpgradeFamily, UpgradeAnchor>> root = new HashMap<>();

        List<PlatformUpgradeFamily> allFamilies = List.of(
                PlatformUpgradeFamily.ASSEMBLY,
                PlatformUpgradeFamily.PROPELLANT,
                PlatformUpgradeFamily.SAFETY,
                PlatformUpgradeFamily.MAINTENANCE,
                PlatformUpgradeFamily.TELEMETRY,
                PlatformUpgradeFamily.POWER_LOGISTICS
        );
        List<PlatformUpgradeFamily> landingPadFamilies = List.of(
                PlatformUpgradeFamily.PROPELLANT,
                PlatformUpgradeFamily.SAFETY,
                PlatformUpgradeFamily.TELEMETRY
        );
        List<PlatformUpgradeFamily> vehiclePadFamilies = List.of(
                PlatformUpgradeFamily.POWER_LOGISTICS,
                PlatformUpgradeFamily.MAINTENANCE
        );

        for (String hKey : List.of("horizontal_1x1", "horizontal_3x3")) {
            root.put(hKey, structuralMap(hKey, ModelClass.HIF, allFamilies));
        }
        for (String vKey : List.of(
                "vertical_1x1", "vertical_3x3", "vertical_5x5",
                "vertical_7x7", "vertical_9x9", "vertical_11x11"
        )) {
            root.put(vKey, structuralMap(vKey, ModelClass.VERTICAL, allFamilies));
        }
        for (String lpKey : List.of("landing_pad_3x3", "landing_pad_5x5", "landing_pad_7x7")) {
            root.put(lpKey, structuralMap(lpKey, ModelClass.PAD, landingPadFamilies));
        }
        for (String vpKey : List.of("vehicle_pad_3x3", "vehicle_pad_5x5")) {
            root.put(vpKey, structuralMap(vpKey, ModelClass.PAD, vehiclePadFamilies));
        }

        return Map.copyOf(root);
    }
}
