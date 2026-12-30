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

package dev.galacticraft.mod.alloy;

import dev.galacticraft.api.alloy.AlloyPillars;
import dev.galacticraft.api.component.AlloyFormulation;
import dev.galacticraft.api.component.GCDataComponents;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.item.GCItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Authoritative data-driven registry for Galacticraft 5's semi-custom metallurgy system.
 *
 * <p>Ships with the complete 13-base, 14-dopant, 13-canonical aerospace catalog as deterministic built-in defaults
 * (available during unit tests, client tooltips, and JEI/REI/EMI before world load) and accepts datapack overrides
 * from {@code data/<namespace>/alloys/{bases,dopants,canonicals}/*.json} via {@link AlloyDataManager}.
 */
public final class AlloyRegistry {
    /**
     * Quench media cycle speedup ({@code -25%} duration).
     */
    public static final float QUENCH_TIME_MULTIPLIER = 0.75F;
    /**
     * Quench media energy reduction ({@code -20%} TRE).
     */
    public static final float QUENCH_ENERGY_MULTIPLIER = 0.80F;

    public enum MachineTier {
        ARC_FURNACE,
        VACUUM_INFUSER
    }

    public record AlloyMatchResult(
            @NotNull AlloyBaseSpec base,
            @NotNull AlloyDopantSpec dopant,
            @Nullable CanonicalAlloySpec canonical,
            @NotNull Item outputItem,
            int outputCount,
            int consumeFromA,
            int consumeFromB,
            int consumeFromDopant,
            boolean requiresVacuum
    ) {
        public @NotNull ItemStack buildOutputStack(
                @NotNull AlloyFormulation.Ratio ratio,
                @NotNull AlloyFormulation.Treatment treatment
        ) {
            ItemStack stack = new ItemStack(this.outputItem, this.outputCount);
            stack.set(GCDataComponents.ALLOY_FORMULATION,
                    new AlloyFormulation(this.base.id(), this.dopant.id(), ratio, treatment, AlloyFormulation.RollForm.INGOT));
            return stack;
        }
    }

    private static volatile Snapshot ACTIVE = buildDefaults();

    private AlloyRegistry() {
    }

    public static @NotNull Snapshot defaults() {
        return buildDefaults();
    }

    public static void applyReload(
            @NotNull Map<String, AlloyBaseSpec> baseOverrides,
            @NotNull Map<String, AlloyDopantSpec> dopantOverrides,
            @NotNull Map<String, CanonicalAlloySpec> canonicalOverrides
    ) {
        Snapshot def = buildDefaults();
        Map<String, AlloyBaseSpec> bases = new LinkedHashMap<>(def.bases);
        bases.putAll(baseOverrides);
        Map<String, AlloyDopantSpec> dopants = new LinkedHashMap<>(def.dopants);
        dopants.putAll(dopantOverrides);
        Map<String, CanonicalAlloySpec> canonicals = new LinkedHashMap<>(def.canonicals);
        canonicals.putAll(canonicalOverrides);
        ACTIVE = new Snapshot(bases, dopants, canonicals);
    }

    public static void resetToDefaults() {
        ACTIVE = buildDefaults();
    }

    public static @NotNull Collection<AlloyBaseSpec> allBases() {
        return ACTIVE.bases.values();
    }

    public static @NotNull Collection<AlloyDopantSpec> allDopants() {
        return ACTIVE.dopants.values();
    }

    public static @NotNull Collection<CanonicalAlloySpec> allCanonicals() {
        return ACTIVE.canonicals.values();
    }

    public static @Nullable AlloyBaseSpec getBase(@NotNull String id) {
        return ACTIVE.bases.get(id);
    }

    public static @Nullable AlloyDopantSpec getDopant(@NotNull String id) {
        return ACTIVE.dopants.get(id);
    }

    public static @Nullable AlloyBaseSpec findBaseByInputItem(@NotNull Item item) {
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(item);
        return ACTIVE.baseByInputItem.get(itemId);
    }

    public static @Nullable AlloyBaseSpec findBaseByAnyItem(@NotNull Item item) {
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(item);
        AlloyBaseSpec base = ACTIVE.baseByInputItem.get(itemId);
        if (base != null) {
            return base;
        }
        base = ACTIVE.baseByIngotItem.get(itemId);
        if (base != null) {
            return base;
        }
        return ACTIVE.baseByPlateItem.get(itemId);
    }

    public static @Nullable AlloyDopantSpec findDopantByItem(@NotNull Item item) {
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(item);
        return ACTIVE.dopantByItem.get(itemId);
    }

    public static @Nullable CanonicalAlloySpec findCanonical(@NotNull String baseId, @NotNull String dopantId) {
        for (CanonicalAlloySpec spec : ACTIVE.canonicals.values()) {
            if (spec.matches(baseId, dopantId)) {
                return spec;
            }
        }
        // Alternate locked pairings per aerospace-industrial-overhaul-alloys.md §5
        if ("titanium".equals(baseId) && "palladium".equals(dopantId)) {
            return ACTIVE.canonicals.get("palladium_niobium_superalloy");
        }
        if ("magnesium".equals(baseId) && "aluminum".equals(dopantId)) {
            return ACTIVE.canonicals.get("al_mg_ultralight");
        }
        return null;
    }

    public static boolean isCompatibleBaseForMachine(@NotNull Item item, @NotNull MachineTier tier) {
        AlloyBaseSpec base = findBaseByInputItem(item);
        if (base == null || base.requiresAutoclave()) {
            return false;
        }
        return tier == MachineTier.VACUUM_INFUSER || !base.requiresVacuumInfuser();
    }

    public static boolean isCompatibleDopant(@NotNull Item item) {
        return findDopantByItem(item) != null;
    }

    /**
     * Checks whether an item is accepted in the optional {@code QUENCH_MEDIA_SLOT} for {@code -25%} duration
     * and {@code -20%} TRE consumption.
     */
    public static boolean isValidQuenchMedia(@NotNull Item item) {
        return item == Items.WATER_BUCKET
                || item == GCItems.CRUDE_OIL_BUCKET
                || item == Items.ICE
                || item == Items.PACKED_ICE
                || item == Items.BLUE_ICE
                || item == GCBlocks.TRITON_NITROGEN_ICE.asItem()
                || item == GCItems.NITROGEN_TANK;
    }

    public static boolean returnsEmptyBucketOnQuench(@NotNull Item item) {
        return item == Items.WATER_BUCKET || item == GCItems.CRUDE_OIL_BUCKET;
    }

    /**
     * Resolves the 1:1 rolled plate item produced by the Industrial Rolling Press for any raw or formulated ingot.
     */
    public static @Nullable Item resolveRolledPlateItem(@NotNull ItemStack input) {
        if (input.isEmpty()) {
            return null;
        }
        Item item = input.getItem();
        AlloyFormulation formulation = input.get(GCDataComponents.ALLOY_FORMULATION);

        // Explicit ingot-to-plate table (handles pure T1 ingots as well as formulated ingots)
        if (item == GCItems.STEEL_INGOT) return GCItems.COMPRESSED_STEEL;
        if (item == GCItems.BRONZE_INGOT) return GCItems.COMPRESSED_BRONZE;
        if (item == GCItems.FERRONIOBIUM_INGOT) return GCItems.COMPRESSED_FERRONIOBIUM;
        if (item == Items.IRON_INGOT) return formulation != null ? GCItems.COMPRESSED_STEEL : GCItems.COMPRESSED_IRON;
        if (item == Items.COPPER_INGOT) return formulation != null ? GCItems.COMPRESSED_BRONZE : GCItems.COMPRESSED_COPPER;
        if (item == GCItems.ALUMINUM_INGOT) return GCItems.COMPRESSED_ALUMINUM;
        if (item == GCItems.TIN_INGOT) return GCItems.COMPRESSED_TIN;
        if (item == GCItems.METEORIC_IRON_INGOT) return GCItems.COMPRESSED_METEORIC_IRON;
        if (item == GCItems.DESH_INGOT) return GCItems.COMPRESSED_DESH;
        if (item == GCItems.LEAD_INGOT) return GCItems.COMPRESSED_LEAD;
        if (item == GCItems.TITANIUM_INGOT) return GCItems.COMPRESSED_TITANIUM;
        if (item == GCItems.NIOBIUM_INGOT) return GCItems.COMPRESSED_NIOBIUM;
        if (item == GCItems.PALLADIUM_INGOT) return GCItems.COMPRESSED_PALLADIUM;
        if (item == GCItems.MAGNESIUM_INGOT) return GCItems.COMPRESSED_MAGNESIUM;

        if (formulation != null) {
            AlloyBaseSpec base = getBase(formulation.baseMetal());
            if (base != null && !base.rolledPlateId().equals(base.formulatedIngotId())) {
                Item resolved = BuiltInRegistries.ITEM.get(base.rolledPlateId());
                if (resolved != Items.AIR && resolved != item) {
                    return resolved;
                }
            }
        }
        return null;
    }

    /**
     * Resolves whether the given base + secondary + dopant slots form a valid stoichiometric alloy batch
     * for the target machine tier ({@link MachineTier#ARC_FURNACE} vs {@link MachineTier#VACUUM_INFUSER}).
     */
    public static @Nullable AlloyMatchResult matchAlloy(
            @Nullable Item itemA,
            int countA,
            @Nullable Item itemB,
            int countB,
            @Nullable Item itemD,
            int countD,
            @NotNull AlloyFormulation.Ratio ratio,
            @NotNull AlloyFormulation.Treatment treatment,
            @NotNull MachineTier tier
    ) {
        if (itemA == null || countA <= 0) {
            return null;
        }
        AlloyBaseSpec base = findBaseByInputItem(itemA);
        if (base == null || base.requiresAutoclave()) {
            return null;
        }

        int reqBase = ratio.baseCost();
        int reqDopant = ratio.dopantCost();

        // Pool matching primary metal across BASE_A + BASE_B, or accept a compatible dopant in BASE_B
        int availBase;
        int availDopant;
        Item dopantItem;
        boolean bIsBase = itemB != null && countB > 0 && itemB == itemA;
        boolean bIsDopant = itemB != null && countB > 0 && !bIsBase && findDopantByItem(itemB) != null;

        if (itemB != null && countB > 0 && !bIsBase && !bIsDopant) {
            return null;
        }
        if (itemD != null && countD > 0 && findDopantByItem(itemD) == null) {
            return null;
        }

        if (bIsBase) {
            availBase = countA + countB;
            availDopant = countD;
            dopantItem = countD > 0 ? itemD : null;
        } else if (bIsDopant) {
            availBase = countA;
            if (itemD != null && countD > 0 && itemD != itemB) {
                return null;
            }
            availDopant = countB + countD;
            dopantItem = itemB;
        } else {
            availBase = countA;
            availDopant = countD;
            dopantItem = countD > 0 ? itemD : null;
        }

        if (dopantItem == null) {
            return null;
        }
        AlloyDopantSpec dopant = findDopantByItem(dopantItem);
        if (dopant == null || !dopant.isAllowedForBase(base.id())) {
            return null;
        }

        boolean requiresVacuum = base.requiresVacuumInfuser()
                || dopant.requiresVacuumForBase(base.id())
                || treatment == AlloyFormulation.Treatment.REFRACTORY;

        if (tier == MachineTier.ARC_FURNACE && requiresVacuum) {
            return null;
        }

        if (availBase < reqBase || availDopant < reqDopant) {
            return null;
        }

        int takeA = Math.min(countA, reqBase);
        int takeBFromBase = reqBase - takeA;
        int takeD = Math.min(countD, reqDopant);
        int takeBFromDopant = reqDopant - takeD;
        int consumeB = takeBFromBase + takeBFromDopant;

        CanonicalAlloySpec canonical = findCanonical(base.id(), dopant.id());
        ResourceLocation outId = canonical != null && canonical.overrideOutputIngot().isPresent()
                ? canonical.overrideOutputIngot().get()
                : base.formulatedIngotId();
        Item outputItem = BuiltInRegistries.ITEM.get(outId);
        if (outputItem == Items.AIR) {
            return null;
        }

        int outputCount = ratio.outputCount(dopant.metallic());
        return new AlloyMatchResult(base, dopant, canonical, outputItem, outputCount, takeA, consumeB, takeD, requiresVacuum);
    }

    /**
     * Checks whether the slots hold a valid alloy pairing that specifically requires the Vacuum Metallurgical Infuser
     * (used by the Arc Furnace to show a helpful hint rather than silently stalling).
     */
    public static boolean needsVacuumInfuser(
            @Nullable Item itemA,
            int countA,
            @Nullable Item itemB,
            int countB,
            @Nullable Item itemD,
            int countD,
            @NotNull AlloyFormulation.Ratio ratio,
            @NotNull AlloyFormulation.Treatment treatment
    ) {
        AlloyMatchResult vac = matchAlloy(itemA, countA, itemB, countB, itemD, countD, ratio, treatment, MachineTier.VACUUM_INFUSER);
        return vac != null && vac.requiresVacuum();
    }

    /**
     * Evaluates the 5 physical engineering pillars for an {@link AlloyFormulation} according to the locked
     * metallurgy balance matrix ({@code Base + k_d * Dopant}, {@code Ratio} integrity, {@code Treatment} modifiers,
     * and hard {@code +8%} chamber bonus cap).
     */
    public static @NotNull AlloyPillars evaluate(@NotNull AlloyFormulation formulation) {
        AlloyBaseSpec base = getBase(formulation.baseMetal());
        if (base == null) {
            // Fallback for unknown datapack base IDs: neutral steel-like pillars scaled by treatment
            return new AlloyPillars(
                    formulation.massMultiplier() - 1.0,
                    formulation.thermalBonusK(),
                    formulation.pressureMultiplier(),
                    formulation.integrityMultiplier(),
                    0.20, 0.10, 0.15, 0.0, 0.0,
                    formulation.treatment().thermalWearMultiplier(),
                    0x9AA6B4,
                    null
            );
        }

        AlloyDopantSpec dopant = resolveDopantSpec(formulation.dopant());
        double kd = formulation.ratio().dopantFactor();

        double dMass = dopant != null ? dopant.massDelta() * kd : 0.0;
        double dThermal = dopant != null ? dopant.thermalDeltaKelvin() * kd : 0.0;
        double dPressure = dopant != null ? dopant.pressureDelta() * kd : 0.0;
        double dIntegrity = dopant != null ? dopant.integrityDelta() * kd : 0.0;
        double dRad = dopant != null ? dopant.radiationDeltaSvPerHour() * kd : 0.0;
        double dAcid = dopant != null ? dopant.acidDelta() * kd : 0.0;
        double dMicro = dopant != null ? dopant.micrometeoriteDelta() * kd : 0.0;
        double dChamber = dopant != null ? dopant.chamberBonusDelta() * kd : 0.0;

        AlloyFormulation.Treatment tr = formulation.treatment();

        // Combine base + dopant, then apply ratio integrity & thermal treatment
        double rawMassFactor = Math.max(0.25, 1.0 + base.massModifier() + dMass);
        double finalMassModifier = (rawMassFactor * tr.massMultiplier()) - 1.0;

        double finalThermalK = base.thermalBonusKelvin() + dThermal + tr.thermalBonusK();
        double finalPressure = base.pressureMultiplier() * (1.0 + dPressure) * tr.pressureMultiplier();
        double finalIntegrity = base.integrityMultiplier() * (1.0 + dIntegrity)
                * formulation.ratio().integrityMultiplier() * tr.integrityMultiplier();
        double finalRad = base.radiationShieldSvPerHour() + dRad;
        double finalAcid = base.acidResistance() + dAcid;
        double finalMicro = base.micrometeoriteResistance() + dMicro;
        double finalChamber = Math.min(AlloyPillars.MAX_CHAMBER_BONUS, base.chamberBonus() + dChamber);
        double finalThermalWear = base.thermalWearMultiplier() * tr.thermalWearMultiplier();

        CanonicalAlloySpec canonical = dopant != null
                ? findCanonical(base.id(), dopant.id())
                : findCanonical(base.id(), formulation.dopant());

        return new AlloyPillars(
                finalMassModifier,
                finalThermalK,
                finalPressure,
                finalIntegrity,
                finalRad,
                finalAcid,
                finalMicro,
                finalChamber,
                base.capacityBonus(),
                finalThermalWear,
                base.rgbColor(),
                canonical != null ? canonical.translationKey() : null
        );
    }

    /**
     * Evaluates a pure unformulated base metal ({@code 100/0} baseline).
     */
    public static @NotNull AlloyPillars evaluatePureBase(@NotNull String baseId) {
        AlloyBaseSpec base = getBase(baseId);
        if (base == null) {
            return new AlloyPillars(0.0, 0.0, 1.0, 1.0, 0.15, 0.0, 0.0, 0.0, 0.0, 1.0, 0x9AA6B4, null);
        }
        return new AlloyPillars(
                base.massModifier(),
                base.thermalBonusKelvin(),
                base.pressureMultiplier(),
                base.integrityMultiplier(),
                base.radiationShieldSvPerHour(),
                base.acidResistance(),
                base.micrometeoriteResistance(),
                Math.min(AlloyPillars.MAX_CHAMBER_BONUS, base.chamberBonus()),
                base.capacityBonus(),
                base.thermalWearMultiplier(),
                base.rgbColor(),
                null
        );
    }

    /**
     * Resolves a dopant string that may be either a canonical dopant ID ({@code "carbon"}) or a raw item path
     * ({@code "coal"}, {@code "tin_ingot"}) for backwards-compatible tooltip/component reading.
     */
    public static @Nullable AlloyDopantSpec resolveDopantSpec(@NotNull String dopantKey) {
        AlloyDopantSpec direct = ACTIVE.dopants.get(dopantKey);
        if (direct != null) {
            return direct;
        }
        for (AlloyDopantSpec spec : ACTIVE.dopants.values()) {
            for (ResourceLocation id : spec.itemIds()) {
                if (id.getPath().equals(dopantKey) || id.toString().equals(dopantKey)) {
                    return spec;
                }
            }
        }
        return null;
    }

    public static boolean requiresFormulatedForRockets(@NotNull ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        AlloyBaseSpec base = findBaseByAnyItem(stack.getItem());
        return base != null && base.requiresFormulatedForRockets();
    }

    // =========================================================================
    // Built-In Catalog (13 Bases, 14 Dopants, 13 Canonical Named Alloys)
    // =========================================================================

    private static ResourceLocation mc(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }

    private static ResourceLocation gc(String path) {
        return Constant.id(path);
    }

    private static Snapshot buildDefaults() {
        Map<String, AlloyBaseSpec> bases = new LinkedHashMap<>();
        addBase(bases, new AlloyBaseSpec("aluminum", 1, false, false, false,
                gc("aluminum_ingot"), gc("aluminum_ingot"), gc("compressed_aluminum"),
                -0.32, -120.0, 0.85, 0.95, 0.15, 0.00, 0.00, 0.00, 0.00, 1.00, 0xD8E2EC));
        addBase(bases, new AlloyBaseSpec("copper", 1, false, false, false,
                mc("copper_ingot"), gc("bronze_ingot"), gc("compressed_bronze"),
                0.12, 140.0, 1.15, 1.15, 0.20, 0.15, 0.10, 0.00, 0.00, 1.00, 0xCD7F32));
        addBase(bases, new AlloyBaseSpec("iron", 1, false, false, false,
                mc("iron_ingot"), gc("steel_ingot"), gc("compressed_steel"),
                0.28, 220.0, 1.30, 1.25, 0.25, 0.10, 0.25, 0.00, 0.00, 1.00, 0x8A959E));
        addBase(bases, new AlloyBaseSpec("meteoric_iron", 1, false, false, false,
                gc("meteoric_iron_ingot"), gc("meteoric_iron_ingot"), gc("compressed_meteoric_iron"),
                0.34, 320.0, 1.45, 1.55, 0.35, 0.15, 0.75, 0.00, 0.00, 1.00, 0x6D635B));
        addBase(bases, new AlloyBaseSpec("desh", 2, false, false, true,
                gc("desh_ingot"), gc("desh_ingot"), gc("compressed_desh"),
                -0.14, 460.0, 1.65, 1.45, 0.40, 0.25, 0.35, 0.00, 0.00, 1.00, 0xC45A3D));
        addBase(bases, new AlloyBaseSpec("carbon_composite", 2, false, true, true,
                gc("carbon_fragments"), gc("carbon_fiber_plate"), gc("carbon_fiber_plate"),
                -0.52, -220.0, 2.20, 1.15, 0.10, 0.00, 0.10, 0.00, 0.20, 1.00, 0x3A3F47));
        addBase(bases, new AlloyBaseSpec("lead", 3, false, false, false,
                gc("lead_ingot"), gc("lead_ingot"), gc("compressed_lead"),
                0.65, 40.0, 1.15, 1.20, 1.40, 0.85, 0.30, 0.00, 0.00, 1.00, 0x5C6478));
        addBase(bases, new AlloyBaseSpec("titanium", 3, true, false, true,
                gc("titanium_ingot"), gc("titanium_ingot"), gc("compressed_titanium"),
                -0.22, 680.0, 2.10, 1.70, 0.50, 0.55, 0.45, 0.03, 0.00, 1.00, 0xA8C8DC));
        addBase(bases, new AlloyBaseSpec("niobium", 3, true, false, true,
                gc("niobium_ingot"), gc("niobium_ingot"), gc("compressed_niobium"),
                0.06, 1250.0, 1.95, 1.75, 0.60, 0.40, 0.30, 0.05, 0.00, 0.40, 0x7BA4D0));
        addBase(bases, new AlloyBaseSpec("palladium", 3, true, false, true,
                gc("palladium_ingot"), gc("palladium_ingot"), gc("compressed_palladium"),
                0.22, 1100.0, 2.25, 1.85, 0.90, 0.95, 0.35, 0.07, 0.00, 0.75, 0xE6D5A8));
        addBase(bases, new AlloyBaseSpec("magnesium", 4, true, false, true,
                gc("magnesium_ingot"), gc("magnesium_ingot"), gc("compressed_magnesium"),
                -0.46, 180.0, 1.60, 1.35, 0.30, 0.10, 0.20, 0.00, 0.00, 1.00, 0xC6D8C0));
        addBase(bases, new AlloyBaseSpec("lonsdaleite", 4, true, false, true,
                gc("lonsdaleite_gem"), gc("lonsdaleite_gem"), gc("lonsdaleite_gem"),
                0.10, 1650.0, 3.20, 2.40, 1.85, 1.00, 0.95, 0.06, 0.00, 0.50, 0x7FE8FF));
        addBase(bases, new AlloyBaseSpec("superionic_ice", 4, true, false, true,
                gc("superionic_ice_crystal"), gc("superionic_ice_crystal"), gc("superionic_ice_crystal"),
                -0.18, 1800.0, 2.80, 2.10, 1.60, 0.70, 0.50, 0.08, 0.00, 0.50, 0x5EE0FF));

        Map<String, AlloyDopantSpec> dopants = new LinkedHashMap<>();
        // 5 Non-Metallic Dopants (1:1 yield)
        addDopant(dopants, new AlloyDopantSpec("carbon",
                List.of(mc("coal"), mc("charcoal"), gc("carbon_fragments")),
                false, false, List.of(),
                List.of("iron", "meteoric_iron", "desh", "titanium"),
                List.of("aluminum", "copper", "magnesium", "lead"),
                0.08, 0.0, 0.16, 0.12, 0.0, 0.0, 0.0, 0.0));
        addDopant(dopants, new AlloyDopantSpec("silicon",
                List.of(gc("silicon")),
                false, false, List.of(),
                List.of("aluminum", "iron", "meteoric_iron", "desh", "magnesium"),
                List.of("lead", "palladium"),
                -0.10, 100.0, -0.05, 0.0, 0.0, 0.0, 0.0, 0.0));
        addDopant(dopants, new AlloyDopantSpec("olivine",
                List.of(gc("olivine_shard")),
                false, false, List.of(),
                List.of("iron", "meteoric_iron", "desh", "titanium", "niobium"),
                List.of("aluminum", "copper", "magnesium", "lead"),
                0.12, 340.0, 0.0, -0.06, 0.0, 0.0, 0.0, 0.0));
        addDopant(dopants, new AlloyDopantSpec("niobium_oxide",
                List.of(gc("niobium_oxide")),
                false, true, List.of("iron"),
                List.of("iron", "desh", "titanium", "niobium", "palladium"),
                List.of("aluminum", "copper", "lead", "magnesium"),
                0.0, 280.0, 0.18, 0.0, 0.0, 0.0, 0.0, 0.03));
        addDopant(dopants, new AlloyDopantSpec("lunar_sapphire",
                List.of(gc("lunar_sapphire")),
                false, false, List.of(),
                List.of("desh", "titanium", "niobium", "magnesium", "lonsdaleite", "superionic_ice"),
                List.of("iron", "copper", "lead"),
                0.0, 220.0, 0.0, 0.0, 0.35, 0.0, 0.15, 0.0));

        // 9 Metallic Dopants (mass conservation yield: base + dopant)
        addDopant(dopants, new AlloyDopantSpec("tin",
                List.of(gc("tin_ingot")),
                true, false, List.of(),
                List.of("copper", "lead", "titanium", "niobium"),
                List.of(),
                0.0, 60.0, 0.15, 0.15, 0.0, 0.0, 0.0, 0.0));
        addDopant(dopants, new AlloyDopantSpec("copper",
                List.of(mc("copper_ingot")),
                true, false, List.of(),
                List.of("aluminum", "lead", "desh", "titanium"),
                List.of(),
                0.10, 140.0, 0.12, 0.0, 0.0, 0.0, 0.0, 0.0));
        addDopant(dopants, new AlloyDopantSpec("aluminum",
                List.of(gc("aluminum_ingot")),
                true, false, List.of(),
                List.of("titanium", "desh", "magnesium", "meteoric_iron"),
                List.of(),
                -0.18, 0.0, -0.10, 0.0, 0.0, 0.0, 0.0, 0.0));
        addDopant(dopants, new AlloyDopantSpec("magnesium",
                List.of(gc("magnesium_ingot")),
                true, false, List.of(),
                List.of("aluminum", "desh", "titanium"),
                List.of(),
                -0.24, -80.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0));
        addDopant(dopants, new AlloyDopantSpec("titanium",
                List.of(gc("titanium_ingot")),
                true, false, List.of(),
                List.of("desh", "niobium", "palladium", "iron", "aluminum", "lonsdaleite", "superionic_ice"),
                List.of(),
                0.0, 260.0, 0.25, 0.0, 0.0, 0.20, 0.0, 0.0));
        addDopant(dopants, new AlloyDopantSpec("lead",
                List.of(gc("lead_ingot")),
                true, false, List.of(),
                List.of("iron", "copper", "desh", "titanium"),
                List.of("aluminum", "magnesium", "niobium"),
                0.28, 0.0, 0.0, 0.0, 0.85, 0.55, 0.0, 0.0));
        addDopant(dopants, new AlloyDopantSpec("gold",
                List.of(mc("gold_ingot")),
                true, false, List.of(),
                List.of("copper", "desh", "titanium", "niobium", "palladium", "lonsdaleite", "superionic_ice"),
                List.of(),
                0.22, 180.0, 0.0, 0.0, 0.60, 0.45, 0.0, 0.0));
        addDopant(dopants, new AlloyDopantSpec("niobium",
                List.of(gc("niobium_ingot")),
                true, true, List.of(),
                List.of("iron", "desh", "titanium", "palladium", "lonsdaleite", "superionic_ice"),
                List.of(),
                0.0, 420.0, 0.20, 0.0, 0.0, 0.0, 0.0, 0.04));
        addDopant(dopants, new AlloyDopantSpec("palladium",
                List.of(gc("palladium_ingot")),
                true, true, List.of(),
                List.of("titanium", "niobium", "desh", "lonsdaleite", "superionic_ice"),
                List.of(),
                0.0, 360.0, 0.0, 0.0, 0.50, 0.60, 0.0, 0.05));

        // 13 Canonical Named Aerospace Alloys
        Map<String, CanonicalAlloySpec> canonicals = new LinkedHashMap<>();
        addCanonical(canonicals, new CanonicalAlloySpec("carbon_steel", "iron", List.of("carbon"),
                "alloy.galacticraft.canonical.carbon_steel", Optional.of(gc("steel_ingot")), "T1"));
        addCanonical(canonicals, new CanonicalAlloySpec("naval_bronze", "copper", List.of("tin"),
                "alloy.galacticraft.canonical.naval_bronze", Optional.of(gc("bronze_ingot")), "T1"));
        addCanonical(canonicals, new CanonicalAlloySpec("al_si_light", "aluminum", List.of("silicon"),
                "alloy.galacticraft.canonical.al_si_light", Optional.empty(), "T1"));
        addCanonical(canonicals, new CanonicalAlloySpec("duralumin", "aluminum", List.of("copper"),
                "alloy.galacticraft.canonical.duralumin", Optional.empty(), "T1"));
        addCanonical(canonicals, new CanonicalAlloySpec("meteoric_steel", "meteoric_iron", List.of("carbon", "olivine"),
                "alloy.galacticraft.canonical.meteoric_steel", Optional.empty(), "T1.5"));
        addCanonical(canonicals, new CanonicalAlloySpec("ferroniobium_hsla", "iron", List.of("niobium_oxide", "niobium"),
                "alloy.galacticraft.canonical.ferroniobium_hsla", Optional.of(gc("ferroniobium_ingot")), "T2"));
        addCanonical(canonicals, new CanonicalAlloySpec("desh_silicon", "desh", List.of("silicon", "aluminum"),
                "alloy.galacticraft.canonical.desh_silicon", Optional.empty(), "T2"));
        addCanonical(canonicals, new CanonicalAlloySpec("armored_desh", "desh", List.of("lead", "gold"),
                "alloy.galacticraft.canonical.armored_desh", Optional.empty(), "T2"));
        addCanonical(canonicals, new CanonicalAlloySpec("copv_composite", "carbon_composite", List.of("carbon", "silicon", "olivine"),
                "alloy.galacticraft.canonical.copv_composite", Optional.of(gc("carbon_fiber_plate")), "T2"));
        addCanonical(canonicals, new CanonicalAlloySpec("ti_6al_4v", "titanium", List.of("aluminum"),
                "alloy.galacticraft.canonical.ti_6al_4v", Optional.empty(), "T3"));
        addCanonical(canonicals, new CanonicalAlloySpec("niobium_c103", "niobium", List.of("titanium"),
                "alloy.galacticraft.canonical.niobium_c103", Optional.empty(), "T3"));
        addCanonical(canonicals, new CanonicalAlloySpec("palladium_niobium_superalloy", "palladium", List.of("niobium"),
                "alloy.galacticraft.canonical.palladium_niobium_superalloy", Optional.empty(), "T3.5"));
        addCanonical(canonicals, new CanonicalAlloySpec("al_mg_ultralight", "aluminum", List.of("magnesium"),
                "alloy.galacticraft.canonical.al_mg_ultralight", Optional.empty(), "T4"));

        return new Snapshot(bases, dopants, canonicals);
    }

    private static void addBase(Map<String, AlloyBaseSpec> map, AlloyBaseSpec spec) {
        map.put(spec.id(), spec);
    }

    private static void addDopant(Map<String, AlloyDopantSpec> map, AlloyDopantSpec spec) {
        map.put(spec.id(), spec);
    }

    private static void addCanonical(Map<String, CanonicalAlloySpec> map, CanonicalAlloySpec spec) {
        map.put(spec.id(), spec);
    }

    public static final class Snapshot {
        public final Map<String, AlloyBaseSpec> bases;
        public final Map<String, AlloyDopantSpec> dopants;
        public final Map<String, CanonicalAlloySpec> canonicals;
        public final Map<ResourceLocation, AlloyBaseSpec> baseByInputItem;
        public final Map<ResourceLocation, AlloyBaseSpec> baseByIngotItem;
        public final Map<ResourceLocation, AlloyBaseSpec> baseByPlateItem;
        public final Map<ResourceLocation, AlloyDopantSpec> dopantByItem;

        Snapshot(
                Map<String, AlloyBaseSpec> bases,
                Map<String, AlloyDopantSpec> dopants,
                Map<String, CanonicalAlloySpec> canonicals
        ) {
            this.bases = Collections.unmodifiableMap(bases);
            this.dopants = Collections.unmodifiableMap(dopants);
            this.canonicals = Collections.unmodifiableMap(canonicals);

            Map<ResourceLocation, AlloyBaseSpec> byInput = new LinkedHashMap<>();
            Map<ResourceLocation, AlloyBaseSpec> byIngot = new LinkedHashMap<>();
            Map<ResourceLocation, AlloyBaseSpec> byPlate = new LinkedHashMap<>();
            for (AlloyBaseSpec b : bases.values()) {
                byInput.put(b.inputItemId(), b);
                byIngot.put(b.formulatedIngotId(), b);
                byPlate.put(b.rolledPlateId(), b);
            }
            this.baseByInputItem = Collections.unmodifiableMap(byInput);
            this.baseByIngotItem = Collections.unmodifiableMap(byIngot);
            this.baseByPlateItem = Collections.unmodifiableMap(byPlate);

            Map<ResourceLocation, AlloyDopantSpec> byDopant = new LinkedHashMap<>();
            for (AlloyDopantSpec d : dopants.values()) {
                for (ResourceLocation id : d.itemIds()) {
                    byDopant.put(id, d);
                }
            }
            this.dopantByItem = Collections.unmodifiableMap(byDopant);
        }
    }
}
