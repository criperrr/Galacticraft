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

package dev.galacticraft.mod.suit;

import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.suit.AcidProtection;
import dev.galacticraft.api.suit.SpaceSuitModule;
import dev.galacticraft.api.suit.SpaceSuitPiece;
import dev.galacticraft.api.suit.SpaceSuitTier;
import dev.galacticraft.api.suit.SuitClass;
import dev.galacticraft.api.suit.SuitProtectionProfile;
import dev.galacticraft.api.wear.PartWearService;
import dev.galacticraft.api.wear.WearState;
import dev.galacticraft.mod.attachments.PlayerVisorAttachment;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.difficulty.DifficultyProfileSavedData;
import dev.galacticraft.mod.environment.EnvironmentSnapshot;
import dev.galacticraft.mod.events.GCGasGiantAtmosphereHandler;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * Evaluates a player's combined thermal, barometric, vacuum, radiation, acid, wear, and weight
 * profile from equipped 3D space suit armor (slots HEAD/CHEST/LEGS/FEET), visor state,
 * GearInventory suit modules (slots 8 to 11), accessories, and backward-compatible legacy gear.
 */
public final class SuitProtectionCalculator {
    public static final float BASE_COMFORT_MIN_C = 0.0F;
    public static final float BASE_COMFORT_MAX_C = 42.0F;
    public static final float BASE_MIN_PRESSURE_ATM = 0.50F;
    public static final float BASE_MAX_PRESSURE_ATM = EnvironmentSnapshot.HYPERBARIC_THRESHOLD_ATM;

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final float[] PIECE_SCALING = {0.00F, 0.20F, 0.45F, 0.70F, 1.00F};
    private static volatile Supplier<GCModDifficulty> clientDifficultySupplier = () -> GCModDifficulty.NORMAL;

    private SuitProtectionCalculator() {
    }

    /**
     * Registers a client-only supplier for resolving active difficulty on logical clients without
     * referencing client classes from common/server code.
     */
    public static void setClientDifficultySupplier(@NotNull Supplier<GCModDifficulty> supplier) {
        clientDifficultySupplier = supplier;
    }

    public static @NotNull GCModDifficulty resolveDifficulty(@Nullable Level level) {
        if (level instanceof ServerLevel serverLevel) {
            return DifficultyProfileSavedData.get(serverLevel).getDifficulty();
        }
        if (level != null && level.isClientSide) {
            GCModDifficulty clientDiff = clientDifficultySupplier.get();
            return clientDiff != null ? clientDiff : GCModDifficulty.NORMAL;
        }
        return GCModDifficulty.NORMAL;
    }

    public static float pieceScalingFactor(int pieces) {
        return PIECE_SCALING[Mth.clamp(pieces, 0, 4)];
    }

    public static @NotNull SuitProtectionProfile calculate(@NotNull LivingEntity entity) {
        return calculate(entity, entity.level().dimension(), entity.getY(), resolveDifficulty(entity.level()));
    }

    public static @NotNull SuitProtectionProfile calculate(
            @NotNull LivingEntity entity,
            @Nullable ResourceKey<Level> dimension,
            double y
    ) {
        return calculate(entity, dimension, y, resolveDifficulty(entity.level()));
    }

    public static @NotNull SuitProtectionProfile calculate(
            @NotNull LivingEntity entity,
            @Nullable ResourceKey<Level> dimension,
            double y,
            @NotNull GCModDifficulty difficulty
    ) {
        int equippedPieces = 0;
        int evaPieces = 0;
        int ivaPieces = 0;
        SpaceSuitTier weakestTier = null;
        float sumMinTemp = 0.0F;
        float sumMaxTemp = 0.0F;
        float sumRad = 0.0F;
        float sumWear = 0.0F;
        float weightPenaltyAt1G = 0.0F;

        boolean allVacuumRated = true;
        boolean anyHardcoreCriticalLeak = false;
        float minMaxPressure = Float.POSITIVE_INFINITY;
        float maxMinPressure = 0.0F;
        int minBailoutMult = Integer.MAX_VALUE;
        AcidProtection minAcid = AcidProtection.FULL;

        boolean hasSuitHelmet = false;

        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (stack.getItem() instanceof SpaceSuitPiece piece) {
                SpaceSuitTier tier = piece.getSuitTier();
                float pieceEff = PartWearService.getEfficiency(stack, difficulty);
                if (difficulty == GCModDifficulty.HARDCORE && PartWearService.getState(stack) == WearState.CRITICAL) {
                    anyHardcoreCriticalLeak = true;
                }
                equippedPieces++;
                if (tier.isEva()) {
                    evaPieces++;
                } else {
                    ivaPieces++;
                }
                if (slot == EquipmentSlot.HEAD) {
                    hasSuitHelmet = true;
                }
                if (weakestTier == null || tier.ordinal() < weakestTier.ordinal()) {
                    weakestTier = tier;
                }
                sumMinTemp += Mth.lerp(pieceEff, BASE_COMFORT_MIN_C, tier.minTempC());
                sumMaxTemp += Mth.lerp(pieceEff, BASE_COMFORT_MAX_C, tier.maxTempC());
                sumRad += tier.radiationShielding() * pieceEff;
                sumWear += tier.wearMultiplier();
                weightPenaltyAt1G += tier.weightPenaltyAt1G() * 0.25F;

                allVacuumRated &= tier.vacuumRated() && !anyHardcoreCriticalLeak;
                float effectiveMaxPressure = Mth.lerp(pieceEff, BASE_MAX_PRESSURE_ATM, tier.maxPressureAtm());
                minMaxPressure = Math.min(minMaxPressure, effectiveMaxPressure);
                maxMinPressure = Math.max(maxMinPressure, tier.minPressureAtm());
                if (!tier.vacuumRated()) {
                    minBailoutMult = Math.min(minBailoutMult, tier.vacuumBailoutMultiplier());
                }
                AcidProtection pieceAcid = pieceEff <= 0.0F ? AcidProtection.NONE : tier.acidProtection();
                if (pieceAcid.ordinal() < minAcid.ordinal()) {
                    minAcid = pieceAcid;
                }
            }
        }

        boolean visorClosed = hasSuitHelmet && !PlayerVisorAttachment.isVisorOpen(entity);
        boolean fullSuit = equippedPieces == 4;
        boolean hermeticSeal = fullSuit && visorClosed && !anyHardcoreCriticalLeak;

        SuitClass dominantClass = null;
        if (equippedPieces > 0) {
            dominantClass = (evaPieces >= ivaPieces) ? SuitClass.EVA : SuitClass.IVA;
        }

        float minTemp = BASE_COMFORT_MIN_C;
        float maxTemp = BASE_COMFORT_MAX_C;
        float minPressure = BASE_MIN_PRESSURE_ATM;
        float maxPressure = BASE_MAX_PRESSURE_ATM;
        float radShield = 0.0F;
        AcidProtection acid = AcidProtection.NONE;
        float wearMult = 1.0F;
        boolean vacuumRated = false;
        float vacuumBailoutMult = 1.0F;

        if (equippedPieces > 0) {
            float avgMinTemp = sumMinTemp / equippedPieces;
            float avgMaxTemp = sumMaxTemp / equippedPieces;
            float avgRad = sumRad / equippedPieces;
            float avgWear = sumWear / equippedPieces;

            float scale = pieceScalingFactor(equippedPieces);
            // Opening the visor exposes the face: breaks hermetic/acid seal and halves thermal insulation
            float thermalScale = (hasSuitHelmet && !visorClosed) ? scale * 0.50F : scale;

            minTemp = Math.min(minTemp, Mth.lerp(thermalScale, BASE_COMFORT_MIN_C, avgMinTemp));
            maxTemp = Math.max(maxTemp, Mth.lerp(thermalScale, BASE_COMFORT_MAX_C, avgMaxTemp));
            radShield = Math.max(radShield, avgRad * scale);
            wearMult = Mth.lerp(scale, 1.0F, avgWear);

            if (hermeticSeal) {
                maxPressure = Math.max(maxPressure, minMaxPressure);
                minPressure = Math.min(minPressure, maxMinPressure);
                acid = minAcid;
                if (allVacuumRated) {
                    vacuumRated = true;
                    minPressure = 0.0F;
                } else if (minBailoutMult < Integer.MAX_VALUE && minBailoutMult > 1) {
                    vacuumBailoutMult = minBailoutMult;
                }
            } else if (fullSuit) {
                // Full suit with open visor: pressure seal is breached
                maxPressure = BASE_MAX_PRESSURE_ATM;
            }
        }

        // GearInventory slots 8..11: Space Suit Modules + backward-compatible legacy thermal/isothermal padding
        int legacyThermalPieces = 0;
        int legacyIsoPieces = 0;
        float moduleExtraCold = 0.0F;
        float moduleExtraHeat = 0.0F;
        float moduleExtraPressure = 0.0F;
        float moduleBailoutBonus = 0.0F;
        float moduleExtraRad = 0.0F;
        boolean moduleUpgradesAcid = false;
        float moduleWearFactor = 1.0F;

        Container moduleContainer = entity.galacticraft$getThermalArmor();
        if (moduleContainer != null) {
            int size = Math.min(4, moduleContainer.getContainerSize());
            for (int i = 0; i < size; i++) {
                ItemStack stack = moduleContainer.getItem(i);
                if (stack.isEmpty()) {
                    continue;
                }
                if (stack.getItem() instanceof SpaceSuitModule module) {
                    float modEff = PartWearService.getEfficiency(stack, difficulty);
                    moduleExtraCold += module.getExtraColdProtectionC() * modEff;
                    moduleExtraHeat += module.getExtraHeatProtectionC() * modEff;
                    moduleExtraPressure += module.getExtraMaxPressureAtm() * modEff;
                    moduleBailoutBonus += module.getExtraVacuumBailoutBonus() * modEff;
                    moduleExtraRad += module.getExtraRadiationShielding() * modEff;
                    if (module.upgradesAcidProtection() && modEff > 0.0F) {
                        moduleUpgradesAcid = true;
                    }
                    moduleWearFactor *= Mth.lerp(modEff, 1.0F, module.getWearReductionFactor());
                } else if (stack.is(GCItems.ISOTHERMAL_PADDING_HELMET)
                        || stack.is(GCItems.ISOTHERMAL_PADDING_CHESTPIECE)
                        || stack.is(GCItems.ISOTHERMAL_PADDING_LEGGINGS)
                        || stack.is(GCItems.ISOTHERMAL_PADDING_BOOTS)) {
                    legacyIsoPieces++;
                    legacyThermalPieces++;
                } else if (stack.is(GCItems.THERMAL_PADDING_HELMET)
                        || stack.is(GCItems.THERMAL_PADDING_CHESTPIECE)
                        || stack.is(GCItems.THERMAL_PADDING_LEGGINGS)
                        || stack.is(GCItems.THERMAL_PADDING_BOOTS)) {
                    legacyThermalPieces++;
                }
            }
        }

        // Accessories slots 4..7: Powered Shield Controller (active electromagnetic/thermal boost)
        boolean shieldController = dev.galacticraft.mod.content.item.ShieldControllerItem.hasPoweredShield(entity);

        // Gravity-scaled Oxygen Tank mass (0% in EASY; light on LARGE in NORMAL; MEDIUM + LARGE in HARDCORE)
        if (difficulty != GCModDifficulty.EASY) {
            Container tanks = entity.galacticraft$getOxygenTanks();
            if (tanks != null) {
                for (int i = 0, size = tanks.getContainerSize(); i < size; i++) {
                    ItemStack tStack = tanks.getItem(i);
                    if (tStack.getItem() instanceof dev.galacticraft.mod.content.item.OxygenTankItem tank && tank.weightPenaltyAt1G > 0.0F) {
                        if (difficulty == GCModDifficulty.HARDCORE) {
                            weightPenaltyAt1G += tank.weightPenaltyAt1G;
                        } else if (tank.maxPressureBar >= dev.galacticraft.mod.content.item.OxygenTankItem.PRESSURE_LARGE_BAR) {
                            weightPenaltyAt1G += tank.weightPenaltyAt1G * 0.60F; // -1.5% at 1g in NORMAL
                        }
                    }
                }
            }
        }

        // Apply Suit Module bonuses (effective whenever wearing at least 1 suit piece or hermetic)
        if (equippedPieces > 0) {
            minTemp -= moduleExtraCold;
            maxTemp += moduleExtraHeat;
            radShield += moduleExtraRad;
            wearMult *= moduleWearFactor;
            if (hermeticSeal) {
                maxPressure += moduleExtraPressure;
                if (!vacuumRated && vacuumBailoutMult > 1.0F && moduleBailoutBonus > 0.0F) {
                    vacuumBailoutMult += moduleBailoutBonus;
                }
                if (moduleUpgradesAcid) {
                    acid = acid.upgradeOneStep();
                }
            }
            // Active powered Shield Controller supplements equipped Space Suit (never replaces vacuum sealing naked!)
            if (shieldController) {
                minTemp -= dev.galacticraft.mod.content.item.ShieldControllerItem.EXTRA_COLD_C;
                maxTemp += dev.galacticraft.mod.content.item.ShieldControllerItem.EXTRA_HEAT_C;
                radShield += dev.galacticraft.mod.content.item.ShieldControllerItem.EXTRA_RADIATION_SHIELDING;
                if (hermeticSeal) {
                    maxPressure += dev.galacticraft.mod.content.item.ShieldControllerItem.EXTRA_PRESSURE_ATM;
                    acid = acid.upgradeOneStep();
                }
            }
        }

        // Backward compatibility for legacy thermal/isothermal padding (still honored for pre-Plan 14 saves)
        boolean fullLegacyIso = legacyIsoPieces >= 4;
        boolean hasLegacyMaskAndGear = entity.galacticraft$hasMaskAndGear();
        if (legacyThermalPieces > 0) {
            float frac = legacyThermalPieces / 4.0F;
            minTemp = Math.min(minTemp, Mth.lerp(frac, BASE_COMFORT_MIN_C, -220.0F));
            maxTemp = Math.max(maxTemp, Mth.lerp(frac, BASE_COMFORT_MAX_C, 150.0F));
            radShield = Math.max(radShield, 0.15F * frac);
        }
        if (legacyIsoPieces > 0) {
            float frac = legacyIsoPieces / 4.0F;
            minTemp = Math.min(minTemp, Mth.lerp(frac, BASE_COMFORT_MIN_C, -250.0F));
            maxTemp = Math.max(maxTemp, Mth.lerp(frac, BASE_COMFORT_MAX_C, 520.0F));
            if (fullLegacyIso) {
                maxPressure = Math.max(maxPressure, 100.0F);
                acid = AcidProtection.FULL;
            }
            radShield = Math.max(radShield, 0.40F * frac);
        }
        if (shieldController && fullLegacyIso) {
            maxPressure = Math.max(maxPressure, 250.0F);
            radShield = Math.max(radShield, 0.75F);
            acid = AcidProtection.FULL;
        }

        boolean legacyVacuumSeal = fullLegacyIso || (hasLegacyMaskAndGear && legacyThermalPieces >= 4);
        boolean finalHermetic = hermeticSeal || legacyVacuumSeal;
        boolean finalVacuumRated = (hermeticSeal && vacuumRated) || legacyVacuumSeal;

        // Gas Giant abyssal core invariant (Y < 0):
        // Satisfied by (EVA Mk.IV 4/4 closed) OR (EVA Hyperbaric 4/4 closed + Pressure Module/Powered Shield) OR (Powered Shield + Full Isothermal)
        boolean partialAbyssal = false;
        if (GCGasGiantAtmosphereHandler.isGasGiant(dimension) && y < GCGasGiantAtmosphereHandler.ABYSSAL_CORE_THRESHOLD_Y) {
            boolean mk4Full = hermeticSeal && weakestTier == SpaceSuitTier.EVA_MK4_DEEP_SPACE;
            boolean hyperbaricReinforced = hermeticSeal
                    && weakestTier == SpaceSuitTier.EVA_HYPERBARIC_HAZARD
                    && (shieldController || moduleExtraPressure >= 60.0F);
            boolean legacyCombo = shieldController && fullLegacyIso;
            if (mk4Full || hyperbaricReinforced || legacyCombo) {
                maxPressure = Math.max(maxPressure, 500.0F);
            } else {
                // Smoothly degrade rather than dropping from 500 atm straight to 2.5 atm
                if (hermeticSeal && weakestTier == SpaceSuitTier.EVA_HYPERBARIC_HAZARD) {
                    maxPressure = Math.min(maxPressure, 80.0F);
                    partialAbyssal = true;
                } else {
                    maxPressure = Math.min(maxPressure, BASE_MAX_PRESSURE_ATM);
                    partialAbyssal = (shieldController && equippedPieces > 0) || fullLegacyIso;
                }
            }
        }

        return new SuitProtectionProfile(
                dominantClass,
                weakestTier,
                equippedPieces,
                hasSuitHelmet,
                visorClosed,
                finalHermetic,
                finalVacuumRated,
                vacuumBailoutMult,
                minTemp,
                maxTemp,
                minPressure,
                maxPressure,
                Mth.clamp(radShield, 0.0F, SuitProtectionProfile.MAX_RADIATION_SHIELDING),
                acid,
                Math.max(0.15F, wearMult),
                weightPenaltyAt1G,
                partialAbyssal
        );
    }
}
