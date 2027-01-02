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

package dev.galacticraft.mod.content.rocket.physics;

import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.gas.Gases;
import dev.galacticraft.api.rocket.part.modular.RocketPartCategory;
import dev.galacticraft.api.rocket.part.modular.RocketPartConfig;
import dev.galacticraft.mod.content.GCFluids;
import dev.galacticraft.mod.tag.GCFluidTags;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Physical propellant chemistry families used by modular rocket engines and tanks,
 * defining specific impulse ({@code Isp}), bulk densities, real bipropellant oxidizer
 * requirements, cryogenic boil-off rates, and fluid compatibility across all 8 GC5 families:
 * <ol>
 *   <li>{@link #SOLID} — SRB solid composite grain</li>
 *   <li>{@link #RP1} — Kerolox (RP-1 + LOX)</li>
 *   <li>{@link #MONOPROPELLANT} — Monopropellant (N2H4) / Hypergolic bipropellant (N2H4 + N2O4)</li>
 *   <li>{@link #METHALOX} — Methalox (LCH4 + LOX)</li>
 *   <li>{@link #HYDROLOX} — Hydrolox (LH2 + LOX)</li>
 *   <li>{@link #NERVA} — Nuclear Thermal (LH2 / LCH4 / Water, no oxidizer)</li>
 *   <li>{@link #XENON_ELECTRIC} — Electric / Plasma (Argon / Krypton / Xenon)</li>
 *   <li>{@link #FUSION_D_HE3} — Aneutronic Fusion (Deuterium + Helium-3)</li>
 * </ol>
 */
public enum PropellantType {
    RP1("Kerolox (RP-1 / LOX)", 310.0, 820.0, 1141.0, true, false, 0.62, false, 0.010),
    SOLID("Solid Composite (SRB)", 265.0, 1750.0, 0.0, false, false, 0.0, false, 0.0),
    METHALOX("Methalox (LCH4 / LOX)", 365.0, 422.0, 1141.0, true, false, 0.65, true, 0.008),
    HYDROLOX("Hydrolox (LH2 / LOX)", 455.0, 71.0, 1141.0, true, false, 0.30, true, 0.020),
    NERVA("Nuclear Thermal (LH2 / LCH4 / H2O)", 880.0, 350.0, 0.0, false, false, 0.0, true, 0.020),
    XENON_ELECTRIC("Electric / Plasma (Ar / Kr / Xe)", 3200.0, 1600.0, 0.0, false, false, 0.0, true, 0.004),
    MONOPROPELLANT("Monoprop / Hypergolic (N2H4 / N2O4)", 235.0, 1020.0, 1440.0, false, true, 0.50, false, 0.0),
    FUSION_D_HE3("Aneutronic Fusion (D2 + He-3)", 12000.0, 260.0, 240.0, true, false, 0.50, true, 0.002);

    private final String displayName;
    private final double baseIspSeconds;
    private final double densityKgPerBucket;
    private final double oxidizerDensityKgPerBucket;
    private final boolean requiresOxidizer;
    private final boolean optionalOxidizer;
    private final double oxidizerVolumeFraction;
    private final boolean cryogenic;
    private final double baseBoilOffFractionPerMinute;

    PropellantType(
            String displayName,
            double baseIspSeconds,
            double densityKgPerBucket,
            double oxidizerDensityKgPerBucket,
            boolean requiresOxidizer,
            boolean optionalOxidizer,
            double oxidizerVolumeFraction,
            boolean cryogenic,
            double baseBoilOffFractionPerMinute
    ) {
        this.displayName = displayName;
        this.baseIspSeconds = baseIspSeconds;
        this.densityKgPerBucket = densityKgPerBucket;
        this.oxidizerDensityKgPerBucket = oxidizerDensityKgPerBucket;
        this.requiresOxidizer = requiresOxidizer;
        this.optionalOxidizer = optionalOxidizer;
        this.oxidizerVolumeFraction = oxidizerVolumeFraction;
        this.cryogenic = cryogenic;
        this.baseBoilOffFractionPerMinute = baseBoilOffFractionPerMinute;
    }

    public @NotNull String displayName() {
        return this.displayName;
    }

    public double baseIspSeconds() {
        return this.baseIspSeconds;
    }

    /**
     * Effective bulk density for single-fluid legacy calculations and fuel chamber mass.
     */
    public double densityKgPerBucket() {
        return switch (this) {
            // Preserve calibrated blended bulk densities for single-fluid Easy/legacy mass math
            case METHALOX -> 850.0;
            case HYDROLOX -> 450.0;
            default -> this.densityKgPerBucket;
        };
    }

    /**
     * True liquid density of the fuel component alone (kg per 1000 mB bucket) in dual-chamber mode.
     */
    public double fuelDensityKgPerBucket() {
        return this.densityKgPerBucket;
    }

    /**
     * True liquid density of the oxidizer/co-reactant component (kg per 1000 mB bucket) in dual-chamber mode.
     */
    public double oxidizerDensityKgPerBucket() {
        return this.oxidizerDensityKgPerBucket;
    }

    /**
     * Whether this propellant chemistry strictly requires a separate oxidizer/co-reactant chamber
     * under Normal/Hard/Hardcore difficulty.
     */
    public boolean requiresOxidizer() {
        return this.requiresOxidizer;
    }

    /**
     * Whether this propellant chemistry can operate standalone OR gain a hypergolic bipropellant boost
     * when paired with an oxidizer ({@code N2H4 + N2O4}).
     */
    public boolean supportsOptionalOxidizer() {
        return this.optionalOxidizer;
    }

    /**
     * Whether this chemistry uses an oxidizer chamber either strictly or optionally.
     */
    public boolean usesOxidizerChamber() {
        return this.requiresOxidizer || this.optionalOxidizer;
    }

    /**
     * Stoichiometric fraction of total tank volume allocated to oxidizer (0.0 to 1.0).
     */
    public double oxidizerVolumeFraction() {
        return this.oxidizerVolumeFraction;
    }

    public boolean isCryogenic() {
        return this.cryogenic;
    }

    /**
     * Returns whether simplified single-fluid bipropellant mode is active for the given difficulty.
     */
    public static boolean isEasySimplifiedMode(@Nullable GCModDifficulty difficulty) {
        return difficulty == GCModDifficulty.EASY;
    }

    /**
     * Baseline fraction of stored propellant boiled off per real-time minute at 293.15 K (20 C)
     * in an uninsulated metallic tank without active cooling.
     */
    public double baseBoilOffFractionPerMinute() {
        return this.baseBoilOffFractionPerMinute;
    }

    /**
     * Computes effective specific impulse ({@code Isp}) accounting for the specific loaded fuel and
     * oxidizer fluids (e.g. NERVA LH2 vs LCH4 vs Water; Electric Xe vs Kr vs Ar; Hypergolic N2H4+N2O4).
     */
    public double effectiveIspSeconds(@Nullable Fluid fuelFluid, @Nullable Fluid oxidizerFluid) {
        return switch (this) {
            case NERVA -> {
                if (fuelFluid == Fluids.WATER || fuelFluid == Fluids.FLOWING_WATER) {
                    yield 460.0;
                }
                if (fuelFluid == GCFluids.LIQUID_METHANE || fuelFluid == GCFluids.FLOWING_LIQUID_METHANE) {
                    yield 640.0;
                }
                yield this.baseIspSeconds; // LH2 (880s)
            }
            case XENON_ELECTRIC -> {
                if (fuelFluid == GCFluids.LIQUID_ARGON || fuelFluid == GCFluids.FLOWING_LIQUID_ARGON
                        || fuelFluid == Gases.ARGON) {
                    yield 2100.0;
                }
                if (fuelFluid == GCFluids.LIQUID_KRYPTON || fuelFluid == GCFluids.FLOWING_LIQUID_KRYPTON
                        || fuelFluid == Gases.KRYPTON) {
                    yield 2600.0;
                }
                yield this.baseIspSeconds; // Xenon (3200s)
            }
            case MONOPROPELLANT -> {
                if (oxidizerFluid == GCFluids.LIQUID_N2O4 || oxidizerFluid == GCFluids.FLOWING_LIQUID_N2O4) {
                    yield 320.0; // Hypergolic N2H4 + N2O4 bipropellant upgrade
                }
                yield this.baseIspSeconds; // N2H4 monopropellant (235s)
            }
            default -> this.baseIspSeconds;
        };
    }

    /**
     * Resolves the propellant chemistry required by a modular engine configuration.
     */
    public static @NotNull PropellantType forEngine(@NotNull RocketPartConfig config) {
        String id = combinedId(config);
        if (id.contains("fusion") || id.contains("dfd") || id.contains("aneutronic") || id.contains("he3")) {
            return FUSION_D_HE3;
        }
        if (id.contains("vasimr") || id.contains("plasma") || id.contains("hall") || id.contains("ion")) {
            return XENON_ELECTRIC;
        }
        if (id.contains("nerva") || id.contains("ntr")) {
            return NERVA;
        }
        if (id.contains("rl10") || id.contains("vulcain") || id.contains("ssme") || id.contains("j2")
                || id.contains("hydrolox")) {
            return HYDROLOX;
        }
        if (id.contains("raptor") || id.contains("be4") || id.contains("starcluster") || id.contains("methalox")) {
            return METHALOX;
        }
        if (id.contains("srb") || id.contains("solid")) {
            return SOLID;
        }
        if (id.contains("rcs") || id.contains("draco") || id.contains("oms") || id.contains("monoprop")
                || id.contains("hypergolic")) {
            return MONOPROPELLANT;
        }
        return RP1;
    }

    /**
     * Resolves the primary propellant chemistry designed for a modular tank configuration.
     */
    public static @NotNull PropellantType forTank(@NotNull RocketPartConfig config) {
        String id = combinedId(config);
        if (id.contains("fusion") || id.contains("he3") || id.contains("deuterium")) {
            return FUSION_D_HE3;
        }
        if (id.contains("xenon") || id.contains("argon") || id.contains("krypton")) {
            return XENON_ELECTRIC;
        }
        if (id.contains("hydrolox") || id.contains("supercryo")) {
            return HYDROLOX;
        }
        if (id.contains("methalox")) {
            return METHALOX;
        }
        if (id.contains("lox") || id.contains("cryo")) {
            return METHALOX;
        }
        if (id.contains("monoprop") || id.contains("hypergolic")) {
            return MONOPROPELLANT;
        }
        return RP1;
    }

    /**
     * Returns whether a modular tank part is a dual-chamber Common Bulkhead tank storing
     * both fuel and oxidizer inside a single integrated hull.
     */
    public static boolean isCommonBulkheadTank(@NotNull RocketPartConfig config) {
        if (config.category() != RocketPartCategory.TANK) {
            return false;
        }
        String id = combinedId(config);
        return id.contains("bulkhead") || id.contains("hydrolox") || id.contains("supercryo");
    }

    /**
     * Returns whether a modular tank part is a dedicated oxidizer tank (e.g. {@code tank_lox_cryo}).
     */
    public static boolean isOxidizerTank(@NotNull RocketPartConfig config) {
        if (config.category() != RocketPartCategory.TANK || isCommonBulkheadTank(config)) {
            return false;
        }
        String id = combinedId(config);
        return id.contains("lox") || id.contains("oxidizer") || id.contains("n2o4");
    }

    /**
     * Resolves the propellant chemistry represented by an arbitrary fluid stored in a tank.
     */
    public static @Nullable PropellantType fromFluid(@Nullable Fluid fluid) {
        if (fluid == null || fluid == Fluids.EMPTY) {
            return null;
        }
        if (fluid == Gases.DEUTERIUM || fluid == Gases.HELIUM_3) {
            return FUSION_D_HE3;
        }
        if (fluid == GCFluids.LIQUID_HYDROGEN || fluid == GCFluids.FLOWING_LIQUID_HYDROGEN) {
            return HYDROLOX;
        }
        if (fluid == GCFluids.LIQUID_METHANE || fluid == GCFluids.FLOWING_LIQUID_METHANE) {
            return METHALOX;
        }
        if (fluid == GCFluids.LIQUID_OXYGEN || fluid == GCFluids.FLOWING_LIQUID_OXYGEN) {
            return METHALOX;
        }
        if (fluid == GCFluids.LIQUID_XENON || fluid == GCFluids.FLOWING_LIQUID_XENON || fluid == Gases.XENON
                || fluid == GCFluids.LIQUID_KRYPTON || fluid == GCFluids.FLOWING_LIQUID_KRYPTON || fluid == Gases.KRYPTON
                || fluid == GCFluids.LIQUID_ARGON || fluid == GCFluids.FLOWING_LIQUID_ARGON || fluid == Gases.ARGON) {
            return XENON_ELECTRIC;
        }
        if (fluid == GCFluids.MONOPROPELLANT || fluid == GCFluids.FLOWING_MONOPROPELLANT
                || fluid == GCFluids.LIQUID_N2O4 || fluid == GCFluids.FLOWING_LIQUID_N2O4) {
            return MONOPROPELLANT;
        }
        if (fluid == GCFluids.FUEL || fluid == GCFluids.FLOWING_FUEL || fluid.is(GCFluidTags.FUEL)) {
            return RP1;
        }
        if (fluid == Fluids.WATER || fluid == Fluids.FLOWING_WATER) {
            return NERVA;
        }
        return null;
    }

    /**
     * Returns whether the given {@code fluid} is an oxidizer / co-reactant fluid used by bipropellant
     * or fusion rocket stages.
     */
    public static boolean isOxidizerFluid(@Nullable Fluid fluid) {
        if (fluid == null || fluid == Fluids.EMPTY) {
            return false;
        }
        return fluid == GCFluids.LIQUID_OXYGEN || fluid == GCFluids.FLOWING_LIQUID_OXYGEN
                || fluid == GCFluids.LIQUID_N2O4 || fluid == GCFluids.FLOWING_LIQUID_N2O4
                || fluid == Gases.HELIUM_3;
    }

    /**
     * Returns whether the given {@code fluid} is a valid rocket propellant or oxidizer accepted by
     * modular launch pad fuel storage, {@code FuelLoader}, and rocket tanks.
     */
    public static boolean isRocketPropellantFluid(@Nullable Fluid fluid) {
        return fromFluid(fluid) != null;
    }

    /**
     * Returns whether the given {@code fluid} is cryogenic and subject to thermal boil-off.
     */
    public static boolean isCryogenicFluid(@Nullable Fluid fluid) {
        if (fluid == null || fluid == Fluids.EMPTY) {
            return false;
        }
        return fluid == GCFluids.LIQUID_OXYGEN || fluid == GCFluids.FLOWING_LIQUID_OXYGEN
                || fluid == GCFluids.LIQUID_METHANE || fluid == GCFluids.FLOWING_LIQUID_METHANE
                || fluid == GCFluids.LIQUID_HYDROGEN || fluid == GCFluids.FLOWING_LIQUID_HYDROGEN
                || fluid == GCFluids.LIQUID_XENON || fluid == GCFluids.FLOWING_LIQUID_XENON
                || fluid == GCFluids.LIQUID_NITROGEN || fluid == GCFluids.FLOWING_LIQUID_NITROGEN
                || fluid == GCFluids.LIQUID_HELIUM || fluid == GCFluids.FLOWING_LIQUID_HELIUM
                || fluid == GCFluids.LIQUID_ARGON || fluid == GCFluids.FLOWING_LIQUID_ARGON
                || fluid == GCFluids.LIQUID_KRYPTON || fluid == GCFluids.FLOWING_LIQUID_KRYPTON;
    }

    /**
     * Returns the baseline boil-off fraction per real-time minute at 293.15 K for a specific loaded fluid.
     */
    public static double baseBoilOffFractionForFluid(@Nullable Fluid fluid) {
        if (fluid == null || fluid == Fluids.EMPTY) {
            return 0.0;
        }
        if (fluid == GCFluids.LIQUID_HELIUM || fluid == GCFluids.FLOWING_LIQUID_HELIUM) {
            return 0.028; // LHe (4.2 K boiling point)
        }
        if (fluid == GCFluids.LIQUID_HYDROGEN || fluid == GCFluids.FLOWING_LIQUID_HYDROGEN) {
            return 0.020; // LH2 (20 K boiling point)
        }
        if (fluid == GCFluids.LIQUID_NITROGEN || fluid == GCFluids.FLOWING_LIQUID_NITROGEN) {
            return 0.012; // LN2 (77 K boiling point)
        }
        if (fluid == GCFluids.LIQUID_ARGON || fluid == GCFluids.FLOWING_LIQUID_ARGON) {
            return 0.011; // LAr (87 K boiling point)
        }
        if (fluid == GCFluids.LIQUID_OXYGEN || fluid == GCFluids.FLOWING_LIQUID_OXYGEN) {
            return 0.010; // LOX (90 K boiling point)
        }
        if (fluid == GCFluids.LIQUID_METHANE || fluid == GCFluids.FLOWING_LIQUID_METHANE) {
            return 0.008; // LCH4 (111 K boiling point)
        }
        if (fluid == GCFluids.LIQUID_KRYPTON || fluid == GCFluids.FLOWING_LIQUID_KRYPTON) {
            return 0.006; // LKr (120 K boiling point)
        }
        if (fluid == GCFluids.LIQUID_XENON || fluid == GCFluids.FLOWING_LIQUID_XENON) {
            return 0.004; // LXe (165 K boiling point)
        }
        return 0.0; // RP-1, N2H4, N2O4, Water, Solid = 0% boil-off
    }

    /**
     * Checks whether a tank propellant chemistry can feed an engine requiring {@code this} chemistry.
     */
    public boolean acceptsTankType(@NotNull PropellantType tankType) {
        if (this == tankType || this == SOLID) {
            return true;
        }
        if (this == NERVA) {
            return tankType == HYDROLOX || tankType == METHALOX || tankType == NERVA;
        }
        if (this == RP1) {
            return tankType == RP1 || tankType == METHALOX;
        }
        if (this == MONOPROPELLANT) {
            return tankType == MONOPROPELLANT || tankType == RP1;
        }
        return false;
    }

    /**
     * Checks whether {@code fluid} is strictly valid for the FUEL chamber of {@code this} chemistry.
     */
    public boolean acceptsFuelFluid(@Nullable Fluid fluid) {
        if (fluid == null || fluid == Fluids.EMPTY) {
            return this == SOLID;
        }
        return switch (this) {
            case SOLID -> true;
            case RP1 -> fluid == GCFluids.FUEL || fluid == GCFluids.FLOWING_FUEL || fluid.is(GCFluidTags.FUEL);
            case METHALOX -> fluid == GCFluids.LIQUID_METHANE || fluid == GCFluids.FLOWING_LIQUID_METHANE;
            case HYDROLOX -> fluid == GCFluids.LIQUID_HYDROGEN || fluid == GCFluids.FLOWING_LIQUID_HYDROGEN;
            case NERVA -> fluid == GCFluids.LIQUID_HYDROGEN || fluid == GCFluids.FLOWING_LIQUID_HYDROGEN
                    || fluid == GCFluids.LIQUID_METHANE || fluid == GCFluids.FLOWING_LIQUID_METHANE
                    || fluid == Fluids.WATER || fluid == Fluids.FLOWING_WATER;
            case XENON_ELECTRIC -> fluid == GCFluids.LIQUID_XENON || fluid == GCFluids.FLOWING_LIQUID_XENON || fluid == Gases.XENON
                    || fluid == GCFluids.LIQUID_KRYPTON || fluid == GCFluids.FLOWING_LIQUID_KRYPTON || fluid == Gases.KRYPTON
                    || fluid == GCFluids.LIQUID_ARGON || fluid == GCFluids.FLOWING_LIQUID_ARGON || fluid == Gases.ARGON;
            case MONOPROPELLANT -> fluid == GCFluids.MONOPROPELLANT || fluid == GCFluids.FLOWING_MONOPROPELLANT;
            case FUSION_D_HE3 -> fluid == Gases.DEUTERIUM;
        };
    }

    /**
     * Checks whether {@code fluid} is strictly valid for the OXIDIZER / CO-REACTANT chamber of {@code this} chemistry.
     */
    public boolean acceptsOxidizerFluid(@Nullable Fluid fluid) {
        if (fluid == null || fluid == Fluids.EMPTY) {
            return false;
        }
        return switch (this) {
            case RP1, METHALOX, HYDROLOX -> fluid == GCFluids.LIQUID_OXYGEN || fluid == GCFluids.FLOWING_LIQUID_OXYGEN;
            case MONOPROPELLANT -> fluid == GCFluids.LIQUID_N2O4 || fluid == GCFluids.FLOWING_LIQUID_N2O4;
            case FUSION_D_HE3 -> fluid == Gases.HELIUM_3;
            case SOLID, NERVA, XENON_ELECTRIC -> false;
        };
    }

    /**
     * Returns the canonical default oxidizer fluid for {@code this} chemistry, or {@code null} if none.
     */
    public @Nullable Fluid defaultOxidizerFluid() {
        return switch (this) {
            case RP1, METHALOX, HYDROLOX -> GCFluids.LIQUID_OXYGEN;
            case MONOPROPELLANT -> GCFluids.LIQUID_N2O4;
            case FUSION_D_HE3 -> Gases.HELIUM_3;
            case SOLID, NERVA, XENON_ELECTRIC -> null;
        };
    }

    /**
     * Returns the canonical default fuel fluid for {@code this} chemistry, or {@code null} for solid grain.
     */
    public @Nullable Fluid defaultFuelFluid() {
        return switch (this) {
            case SOLID -> null;
            case RP1 -> GCFluids.FUEL;
            case METHALOX -> GCFluids.LIQUID_METHANE;
            case HYDROLOX, NERVA -> GCFluids.LIQUID_HYDROGEN;
            case XENON_ELECTRIC -> GCFluids.LIQUID_XENON;
            case MONOPROPELLANT -> GCFluids.MONOPROPELLANT;
            case FUSION_D_HE3 -> Gases.DEUTERIUM;
        };
    }

    /**
     * Checks whether a specific loaded fluid can feed an engine requiring {@code this} chemistry
     * (either as its primary fuel, its oxidizer, or legacy simplified fuel compatibility).
     */
    public boolean acceptsFluid(@Nullable Fluid fluid) {
        if (this.acceptsFuelFluid(fluid) || this.acceptsOxidizerFluid(fluid)) {
            return true;
        }
        if (fluid == null || fluid == Fluids.EMPTY) {
            return this == SOLID;
        }
        return switch (this) {
            case METHALOX, MONOPROPELLANT -> fluid == GCFluids.FUEL;
            default -> false;
        };
    }

    /**
     * Resolves a human-readable preferred fluid label for UI diagnostics.
     */
    public @NotNull String requiredFluidLabel() {
        return switch (this) {
            case RP1 -> "RP-1 + LOX";
            case SOLID -> "Solid Grain (SRB)";
            case METHALOX -> "LCH4 + LOX";
            case HYDROLOX -> "LH2 + LOX";
            case NERVA -> "LH2 / LCH4 / Water";
            case XENON_ELECTRIC -> "Xe / Kr / Ar";
            case MONOPROPELLANT -> "N2H4 (+ opt. N2O4)";
            case FUSION_D_HE3 -> "D2 + He-3";
        };
    }

    /**
     * Resolves a {@link PropellantType} from its serialized stage/booster {@code propellantId}.
     */
    public static @NotNull PropellantType fromId(@Nullable String id) {
        if (id == null || id.isBlank()) {
            return RP1;
        }
        return switch (id.toLowerCase(Locale.ROOT)) {
            case "solid", "srb" -> SOLID;
            case "methalox", "lch4" -> METHALOX;
            case "hydrolox", "lh2" -> HYDROLOX;
            case "nerva", "ntr" -> NERVA;
            case "xenon_electric", "xenon", "electric", "plasma" -> XENON_ELECTRIC;
            case "monopropellant", "monoprop", "hypergolic" -> MONOPROPELLANT;
            case "fusion_d_he3", "fusion", "he3" -> FUSION_D_HE3;
            default -> RP1;
        };
    }

    /**
     * Returns whether a modular part config represents an active Stirling cryocooler upgrade module.
     */
    public static boolean isCryocoolerModule(@NotNull RocketPartConfig config) {
        if (config.category() != RocketPartCategory.TANK && config.category() != RocketPartCategory.UTILITY) {
            return false;
        }
        return combinedId(config).contains("cryocooler");
    }

    private static String combinedId(RocketPartConfig config) {
        return (config.familyId() + "_" + config.modelId()).toLowerCase(Locale.ROOT);
    }
}
