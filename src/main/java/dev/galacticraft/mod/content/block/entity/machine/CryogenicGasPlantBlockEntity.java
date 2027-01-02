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

package dev.galacticraft.mod.content.block.entity.machine;

import com.mojang.datafixers.util.Pair;
import dev.galacticraft.api.gas.GasComposition;
import dev.galacticraft.api.gas.GasFluid;
import dev.galacticraft.api.gas.Gases;
import dev.galacticraft.api.universe.celestialbody.CelestialBody;
import dev.galacticraft.machinelib.api.filter.ResourceFilters;
import dev.galacticraft.machinelib.api.machine.MachineStatus;
import dev.galacticraft.machinelib.api.machine.MachineStatuses;
import dev.galacticraft.machinelib.api.menu.MachineMenu;
import dev.galacticraft.machinelib.api.storage.MachineEnergyStorage;
import dev.galacticraft.machinelib.api.storage.MachineFluidStorage;
import dev.galacticraft.machinelib.api.storage.MachineItemStorage;
import dev.galacticraft.machinelib.api.storage.StorageSpec;
import dev.galacticraft.machinelib.api.storage.slot.FluidResourceSlot;
import dev.galacticraft.machinelib.api.storage.slot.ItemResourceSlot;
import dev.galacticraft.machinelib.api.transfer.ResourceFlow;
import dev.galacticraft.machinelib.api.transfer.TransferType;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.content.GCBlockEntityTypes;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.GCFluids;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry;
import dev.galacticraft.mod.content.block.multiblock.industrial.IoPortRole;
import dev.galacticraft.mod.content.block.multiblock.industrial.MultiblockPortMode;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneDefinition;
import dev.galacticraft.mod.events.GCGasGiantAtmosphereHandler;
import dev.galacticraft.mod.machine.GCMachineStatuses;
import dev.galacticraft.mod.network.c2s.IndustrialMachineControlPayload;
import dev.galacticraft.mod.screen.CryogenicGasPlantMenu;
import dev.galacticraft.mod.util.FluidUtil;
import dev.galacticraft.mod.world.dimension.GCDimensions;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * {@code 3x2x2} IE Multiblock Cryogenic Gas Plant ({@code CHEMISTRY_CORE}).
 *
 * <p>Unifies the legacy Atmospheric Fractionator and Gas Compressor into a single industrial plant with:
 * <ul>
 *   <li><b>Mode 0 ({@link #MODE_EXTRACT_ATMOSPHERE}):</b> Extracts planetary atmosphere fractions into 4 output tanks
 *       (Earth, Mars, Venus, Titan, Gas/Ice Giants with depth scaling, and custom CelestialBody fallback).</li>
 *   <li><b>Mode 1 ({@link #MODE_LIQUEFY_GAS}):</b> Liquefies gaseous feedstocks into cryogenic rocket propellants
 *       and coolants ({@code O2->LOX}, {@code H2->LH2}, {@code CH4->LCH4}, {@code N2->LN2}, {@code He->LHe},
 *       {@code Ar->LAr}, {@code Kr->LKr}, {@code Xe->LXe}, {@code NO2->N2O4}).</li>
 *   <li><b>High-Pressure Tank/Canister Compression:</b> Fills any compatible {@link FluidStorage#ITEM} gas tank
 *       or canister placed in {@link #TANK_FILL_SLOT} from {@link #GAS_INPUT_TANK}.</li>
 * </ul>
 */
public class CryogenicGasPlantBlockEntity extends AbstractIndustrialMultiblockBlockEntity {
    public static final int CHARGE_SLOT = 0;
    public static final int GAS_INPUT_SLOT = 1;
    public static final int TANK_FILL_SLOT = 2;
    public static final int OUTPUT_CANISTER_0 = 3;
    public static final int OUTPUT_CANISTER_1 = 4;
    public static final int OUTPUT_CANISTER_2 = 5;
    public static final int OUTPUT_CANISTER_3 = 6;

    public static final int GAS_INPUT_TANK = 0;
    public static final int OUTPUT_TANK_0 = 1;
    public static final int OUTPUT_TANK_1 = 2;
    public static final int OUTPUT_TANK_2 = 3;
    public static final int OUTPUT_TANK_3 = 4;

    public static final int MODE_EXTRACT_ATMOSPHERE = 0;
    public static final int MODE_LIQUEFY_GAS = 1;

    public static final long ENERGY_CAPACITY = 80_000L;
    public static final long ENERGY_CONSUMPTION = 110L;
    public static final long TANK_CAPACITY = FluidUtil.bucketsToDroplets(16);
    public static final long COMPRESSION_RATE = 250L * FluidUtil.MILLIBUCKET;
    public static final long LIQUEFACTION_RATE = 100L * FluidUtil.MILLIBUCKET;
    public static final int CYCLE_TICKS = 20;

    public static final int PLANET_VACUUM = 0;
    public static final int PLANET_EARTH = 1;
    public static final int PLANET_MARS = 2;
    public static final int PLANET_VENUS = 3;
    public static final int PLANET_JUPITER = 4;
    public static final int PLANET_SATURN = 5;
    public static final int PLANET_URANUS = 6;
    public static final int PLANET_NEPTUNE = 7;
    public static final int PLANET_EXO = 8;
    public static final int PLANET_TITAN = 9;

    public static final String ZONE_INTAKE_TURBINE = "intake_turbine";
    public static final String ZONE_MODE_LEVER = "mode_lever";
    public static final String ZONE_CRYO_TANKS = "cryo_tanks";
    public static final String ZONE_PURGE_VALVE = "purge_valve";
    public static final String ZONE_CONTROL_PANEL = "control_panel";

    private static final int PORT_COUNT = 5;
    private static final List<MultiblockPortMode> SUPPORTED_MODES = List.of(
            MultiblockPortMode.ENERGY_IN,
            MultiblockPortMode.FLUID_IN,
            MultiblockPortMode.FLUID_OUT,
            MultiblockPortMode.ITEM_IN,
            MultiblockPortMode.ITEM_OUT,
            MultiblockPortMode.ITEM_BOTH,
            MultiblockPortMode.DISABLED
    );
    private static final int DEFAULT_PORT_MODES = buildDefaultPortModes();

    private static int buildDefaultPortModes() {
        int packed = 0;
        packed = MultiblockPortMode.packMode(packed, 1, MultiblockPortMode.ENERGY_IN);
        packed = MultiblockPortMode.packMode(packed, 2, MultiblockPortMode.FLUID_IN);
        packed = MultiblockPortMode.packMode(packed, 3, MultiblockPortMode.FLUID_OUT);
        packed = MultiblockPortMode.packMode(packed, 4, MultiblockPortMode.FLUID_OUT);
        packed = MultiblockPortMode.packMode(packed, 5, MultiblockPortMode.ITEM_BOTH);
        return packed;
    }

    public static final List<SubZoneDefinition> SUB_ZONES = List.of(
            new SubZoneDefinition(
                    ZONE_INTAKE_TURBINE,
                    new AABB(1.00, 0.18, 0.15, 1.98, 1.94, 1.88),
                    SubZoneDefinition.Role.CRADLE,
                    "subzone.galacticraft.cryogenic_gas_plant.turbine",
                    "subzone.galacticraft.cryogenic_gas_plant.turbine.hint"
            ),
            new SubZoneDefinition(
                    ZONE_MODE_LEVER,
                    new AABB(1.02, 0.48, 0.00, 1.32, 0.80, 0.34),
                    SubZoneDefinition.Role.LEVER,
                    "subzone.galacticraft.cryogenic_gas_plant.mode_lever",
                    "subzone.galacticraft.cryogenic_gas_plant.mode_lever.hint"
            ),
            new SubZoneDefinition(
                    ZONE_CRYO_TANKS,
                    new AABB(-0.96, 0.20, 0.18, 0.28, 1.92, 1.85),
                    SubZoneDefinition.Role.CRADLE,
                    "subzone.galacticraft.cryogenic_gas_plant.cryo_tanks",
                    "subzone.galacticraft.cryogenic_gas_plant.cryo_tanks.hint"
            ),
            new SubZoneDefinition(
                    ZONE_PURGE_VALVE,
                    new AABB(0.24, 0.26, 0.00, 0.52, 0.66, 0.34),
                    SubZoneDefinition.Role.VALVE,
                    "subzone.galacticraft.cryogenic_gas_plant.purge_valve",
                    "subzone.galacticraft.cryogenic_gas_plant.purge_valve.hint"
            ),
            new SubZoneDefinition(
                    ZONE_CONTROL_PANEL,
                    new AABB(0.48, 0.18, 0.00, 1.04, 0.66, 0.42),
                    SubZoneDefinition.Role.PANEL,
                    "subzone.galacticraft.cryogenic_gas_plant.panel",
                    "subzone.galacticraft.cryogenic_gas_plant.panel.hint"
            )
    );

    public record GasChannel(Fluid fluid, long mbPerCycle) {
        public long dropletsPerCycle() {
            return this.mbPerCycle * FluidUtil.MILLIBUCKET;
        }
    }

    public record AtmosphereProfile(int planetCode, int pressureMilliAtm, List<GasChannel> channels) {
        public boolean hasAtmosphere() {
            return this.planetCode != PLANET_VACUUM && !this.channels.isEmpty();
        }
    }

    private static final StorageSpec SPEC = StorageSpec.of(
            MachineItemStorage.spec(
                    ItemResourceSlot.builder(TransferType.TRANSFER)
                            .pos(8, 84)
                            .capacity(1)
                            .filter(ResourceFilters.CAN_EXTRACT_ENERGY)
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.ENERGY)),
                    ItemResourceSlot.builder(TransferType.PROCESSING)
                            .pos(28, 84)
                            .capacity(1)
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.BUCKET)),
                    ItemResourceSlot.builder(TransferType.TRANSFER)
                            .pos(50, 84)
                            .capacity(1)
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.OXYGEN_TANK)),
                    ItemResourceSlot.builder(TransferType.PROCESSING)
                            .pos(142, 84)
                            .capacity(1)
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.BUCKET)),
                    ItemResourceSlot.builder(TransferType.PROCESSING)
                            .pos(164, 84)
                            .capacity(1)
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.BUCKET)),
                    ItemResourceSlot.builder(TransferType.PROCESSING)
                            .pos(186, 84)
                            .capacity(1)
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.BUCKET)),
                    ItemResourceSlot.builder(TransferType.PROCESSING)
                            .pos(208, 84)
                            .capacity(1)
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.BUCKET))
            ),
            MachineEnergyStorage.spec(ENERGY_CAPACITY, ENERGY_CONSUMPTION * 6, 0),
            MachineFluidStorage.spec(
                    FluidResourceSlot.builder(TransferType.INPUT)
                            .pos(28, 22)
                            .height(54)
                            .capacity(TANK_CAPACITY)
                            .filter((fluid, components) -> fluid instanceof GasFluid),
                    FluidResourceSlot.builder(TransferType.OUTPUT).pos(142, 22).height(54).capacity(TANK_CAPACITY),
                    FluidResourceSlot.builder(TransferType.OUTPUT).pos(164, 22).height(54).capacity(TANK_CAPACITY),
                    FluidResourceSlot.builder(TransferType.OUTPUT).pos(186, 22).height(54).capacity(TANK_CAPACITY),
                    FluidResourceSlot.builder(TransferType.OUTPUT).pos(208, 22).height(54).capacity(TANK_CAPACITY)
            )
    );

    private int operatingMode = MODE_EXTRACT_ATMOSPHERE;
    private int progress = 0;
    private int planetCode = PLANET_VACUUM;
    private int pressureMilliAtm = 0;
    private final int[] channelFluidIds = new int[]{-1, -1, -1, -1};
    private @Nullable AtmosphereProfile cachedProfile = null;
    private boolean activeCryo = false;

    private float clientInputFill = 0.0F;
    private float clientOut0Fill = 0.0F;
    private float clientOut1Fill = 0.0F;
    private float clientOut2Fill = 0.0F;
    private float clientOut3Fill = 0.0F;
    private String clientInFluid = "";
    private String clientOut0Fluid = "";
    private String clientOut1Fluid = "";
    private String clientOut2Fluid = "";
    private String clientOut3Fluid = "";

    public CryogenicGasPlantBlockEntity(BlockPos pos, BlockState state) {
        super(GCBlockEntityTypes.CRYOGENIC_GAS_PLANT, pos, state, SPEC, DEFAULT_PORT_MODES);
    }

    @Override
    public @NotNull ResourceLocation getBlueprintId() {
        return IndustrialMultiblockRegistry.CRYOGENIC_GAS_PLANT_ID;
    }

    @Override
    protected int getPortCount() {
        return PORT_COUNT;
    }

    @Override
    protected @NotNull IoPortRole getDefaultPortRole(int portNumber) {
        return switch (portNumber) {
            case 1 -> IoPortRole.ENERGY;
            case 2, 3, 4 -> IoPortRole.FLUID;
            default -> IoPortRole.ITEM_INPUT;
        };
    }

    @Override
    protected @NotNull List<MultiblockPortMode> getSupportedPortModes() {
        return SUPPORTED_MODES;
    }

    @Override
    protected @NotNull Block getCloneCoreBlock() {
        return GCBlocks.CHEMISTRY_CORE;
    }

    @Override
    protected @Nullable Storage<FluidVariant> resolveFluidPortStorage(int portNumber, @NotNull ResourceFlow flow) {
        return this.fluidStorage().getExposedStorage(flow);
    }

    @Override
    public @NotNull List<SubZoneDefinition> getSubZones() {
        return SUB_ZONES;
    }

    /**
     * Resolves the cryogenic liquid produced when liquefying {@code gasFluid} in Mode 1.
     */
    public static @Nullable Fluid resolveLiquefactionOutput(@Nullable Fluid gasFluid) {
        if (gasFluid == null || gasFluid == Fluids.EMPTY) {
            return null;
        }
        if (gasFluid == Gases.OXYGEN) return GCFluids.LIQUID_OXYGEN;
        if (gasFluid == Gases.HYDROGEN) return GCFluids.LIQUID_HYDROGEN;
        if (gasFluid == Gases.METHANE) return GCFluids.LIQUID_METHANE;
        if (gasFluid == Gases.NITROGEN) return GCFluids.LIQUID_NITROGEN;
        if (gasFluid == Gases.HELIUM || gasFluid == Gases.HELIUM_3) return GCFluids.LIQUID_HELIUM;
        if (gasFluid == Gases.ARGON) return GCFluids.LIQUID_ARGON;
        if (gasFluid == Gases.KRYPTON) return GCFluids.LIQUID_KRYPTON;
        if (gasFluid == Gases.XENON) return GCFluids.LIQUID_XENON;
        if (gasFluid == Gases.NITROGEN_DIOXIDE || gasFluid == Gases.NITRIC_OXIDE || gasFluid == Gases.NITROUS_OXIDE) {
            return GCFluids.LIQUID_N2O4;
        }
        return null;
    }

    public int getOperatingMode() {
        return this.operatingMode;
    }

    public void setOperatingMode(int mode) {
        this.operatingMode = (mode == MODE_LIQUEFY_GAS) ? MODE_LIQUEFY_GAS : MODE_EXTRACT_ATMOSPHERE;
        this.progress = 0;
        this.setChanged();
        this.syncToClients();
    }

    public boolean isActiveCryo() {
        return this.activeCryo;
    }

    public float getClientInputFill() {
        return this.clientInputFill;
    }

    public float getClientOut0Fill() {
        return this.clientOut0Fill;
    }

    public float getClientOut1Fill() {
        return this.clientOut1Fill;
    }

    public float getClientOut2Fill() {
        return this.clientOut2Fill;
    }

    public float getClientOut3Fill() {
        return this.clientOut3Fill;
    }

    public @NotNull String getClientInFluid() {
        return this.clientInFluid;
    }

    public @NotNull String getClientOutFluid(int idx) {
        return switch (idx) {
            case 0 -> this.clientOut0Fluid;
            case 1 -> this.clientOut1Fluid;
            case 2 -> this.clientOut2Fluid;
            case 3 -> this.clientOut3Fluid;
            default -> "";
        };
    }

    public float getClientOutFill(int idx) {
        return switch (idx) {
            case 0 -> this.clientOut0Fill;
            case 1 -> this.clientOut1Fill;
            case 2 -> this.clientOut2Fill;
            case 3 -> this.clientOut3Fill;
            default -> 0.0F;
        };
    }

    public int getProgress() {
        return this.progress;
    }

    public int getPlanetCode() {
        return this.planetCode;
    }

    public int getPressureMilliAtm() {
        return this.pressureMilliAtm;
    }

    public int getChannelFluidId(int idx) {
        return (idx >= 0 && idx < this.channelFluidIds.length) ? this.channelFluidIds[idx] : -1;
    }

    public void setAtmosphereContextForTest(ResourceKey<Level> dim, @Nullable CelestialBody<?, ?> body) {
        this.applyAtmosphereProfile(resolveAtmosphereProfile(dim, body, (int) GCGasGiantAtmosphereHandler.AEROSTATIC_REFERENCE_Y));
    }

    public void setAtmosphereContextForTest(ResourceKey<Level> dim, @Nullable CelestialBody<?, ?> body, int altitudeY) {
        this.applyAtmosphereProfile(resolveAtmosphereProfile(dim, body, altitudeY));
    }

    private AtmosphereProfile getOrResolveProfile(Level level) {
        if (this.cachedProfile == null) {
            this.applyAtmosphereProfile(resolveAtmosphereProfile(level, this.worldPosition.getY()));
        }
        return this.cachedProfile;
    }

    private void applyAtmosphereProfile(AtmosphereProfile profile) {
        this.cachedProfile = profile;
        this.planetCode = profile.planetCode();
        this.pressureMilliAtm = profile.pressureMilliAtm();
        for (int i = 0; i < 4; i++) {
            this.channelFluidIds[i] = i < profile.channels().size()
                    ? BuiltInRegistries.FLUID.getId(profile.channels().get(i).fluid())
                    : -1;
        }
    }

    public static double computeGasGiantYieldMultiplier(ResourceKey<Level> dim, int altitudeY) {
        if (!GCGasGiantAtmosphereHandler.isGasGiant(dim) || altitudeY >= 200) {
            return 1.0D;
        }
        double localPressure = GCGasGiantAtmosphereHandler.computePressureBar(dim, altitudeY);
        double refPressure = GCGasGiantAtmosphereHandler.computePressureBar(dim, 200.0D);
        double ratio = Math.max(1.0D, localPressure / Math.max(0.1D, refPressure));
        double mult = 1.0D + 0.75D * Math.log10(ratio);
        return Math.min(2.5D, Math.max(1.0D, mult));
    }

    private static List<GasChannel> scaleChannels(List<GasChannel> baseChannels, double multiplier) {
        if (multiplier <= 1.0001D) {
            return baseChannels;
        }
        List<GasChannel> scaled = new ArrayList<>(baseChannels.size());
        for (GasChannel ch : baseChannels) {
            scaled.add(new GasChannel(ch.fluid(), Math.max(1L, Math.round(ch.mbPerCycle() * multiplier))));
        }
        return List.copyOf(scaled);
    }

    public static AtmosphereProfile resolveAtmosphereProfile(Level level) {
        return resolveAtmosphereProfile(level, (int) GCGasGiantAtmosphereHandler.AEROSTATIC_REFERENCE_Y);
    }

    public static AtmosphereProfile resolveAtmosphereProfile(Level level, int altitudeY) {
        Holder<CelestialBody<?, ?>> bodyHolder = level.galacticraft$getCelestialBody();
        return resolveAtmosphereProfile(level.dimension(), bodyHolder != null ? bodyHolder.value() : null, altitudeY);
    }

    public static AtmosphereProfile resolveAtmosphereProfile(ResourceKey<Level> dim, @Nullable CelestialBody<?, ?> body) {
        return resolveAtmosphereProfile(dim, body, (int) GCGasGiantAtmosphereHandler.AEROSTATIC_REFERENCE_Y);
    }

    public static AtmosphereProfile resolveAtmosphereProfile(ResourceKey<Level> dim, @Nullable CelestialBody<?, ?> body, int altitudeY) {
        GasComposition gasComp = body != null ? body.atmosphere() : null;
        float pressure = gasComp != null ? gasComp.pressure() : 0.0F;

        if (dim.equals(GCDimensions.MOON) || dim.equals(GCDimensions.MERCURY) || dim.equals(GCDimensions.ASTEROID)
                || dim.equals(GCDimensions.ENCELADUS) || dim.equals(GCDimensions.TITANIA)
                || dim.equals(GCDimensions.OBERON) || dim.equals(GCDimensions.TRITON)) {
            return new AtmosphereProfile(PLANET_VACUUM, 0, List.of());
        }
        if (dim.equals(GCDimensions.TITAN)) {
            int pMilli = gasComp != null ? Math.round(pressure * 1000.0F) : 1450;
            return new AtmosphereProfile(PLANET_TITAN, pMilli, List.of(
                    new GasChannel(Gases.NITROGEN, 75L),
                    new GasChannel(Gases.METHANE, 42L),
                    new GasChannel(Gases.HYDROGEN, 8L),
                    new GasChannel(Gases.ARGON, 3L)
            ));
        }
        if (dim.equals(Level.OVERWORLD)) {
            int pMilli = gasComp != null ? Math.round(pressure * 1000.0F) : 1000;
            return new AtmosphereProfile(PLANET_EARTH, pMilli, List.of(
                    new GasChannel(Gases.NITROGEN, 45L),
                    new GasChannel(Gases.OXYGEN, 15L),
                    new GasChannel(Gases.ARGON, 5L),
                    new GasChannel(Gases.CARBON_DIOXIDE, 2L)
            ));
        }
        if (dim.equals(GCDimensions.MARS)) {
            int pMilli = gasComp != null ? Math.max(1, Math.round(pressure * 1000.0F)) : 6;
            return new AtmosphereProfile(PLANET_MARS, pMilli, List.of(
                    new GasChannel(Gases.CARBON_DIOXIDE, 60L),
                    new GasChannel(Gases.NITROGEN, 10L),
                    new GasChannel(Gases.ARGON, 5L),
                    new GasChannel(Gases.OXYGEN, 2L)
            ));
        }
        if (dim.equals(GCDimensions.VENUS)) {
            int pMilli = gasComp != null ? Math.round(pressure * 1000.0F) : 92000;
            return new AtmosphereProfile(PLANET_VENUS, pMilli, List.of(
                    new GasChannel(Gases.CARBON_DIOXIDE, 85L),
                    new GasChannel(Gases.NITROGEN, 18L),
                    new GasChannel(GCFluids.SULFURIC_ACID, 15L),
                    new GasChannel(Gases.CARBON_MONOXIDE, 4L)
            ));
        }
        if (dim.equals(GCDimensions.JUPITER)) {
            int pMilli = Math.max(1, (int) Math.round(GCGasGiantAtmosphereHandler.computePressureBar(dim, altitudeY) * 1000.0D));
            double mult = computeGasGiantYieldMultiplier(dim, altitudeY);
            return new AtmosphereProfile(PLANET_JUPITER, pMilli, scaleChannels(List.of(
                    new GasChannel(Gases.HYDROGEN, 70L),
                    new GasChannel(Gases.HELIUM_3, 18L),
                    new GasChannel(Gases.METHANE, 12L),
                    new GasChannel(Gases.XENON, 4L)
            ), mult));
        }
        if (dim.equals(GCDimensions.SATURN)) {
            int pMilli = Math.max(1, (int) Math.round(GCGasGiantAtmosphereHandler.computePressureBar(dim, altitudeY) * 1000.0D));
            double mult = computeGasGiantYieldMultiplier(dim, altitudeY);
            return new AtmosphereProfile(PLANET_SATURN, pMilli, scaleChannels(List.of(
                    new GasChannel(Gases.HYDROGEN, 80L),
                    new GasChannel(Gases.HELIUM_3, 35L),
                    new GasChannel(Gases.METHANE, 16L),
                    new GasChannel(Gases.XENON, 6L)
            ), mult));
        }
        if (dim.equals(GCDimensions.URANUS)) {
            int pMilli = Math.max(1, (int) Math.round(GCGasGiantAtmosphereHandler.computePressureBar(dim, altitudeY) * 1000.0D));
            double mult = computeGasGiantYieldMultiplier(dim, altitudeY);
            return new AtmosphereProfile(PLANET_URANUS, pMilli, scaleChannels(List.of(
                    new GasChannel(Gases.HYDROGEN, 60L),
                    new GasChannel(Gases.HELIUM_3, 26L),
                    new GasChannel(Gases.METHANE, 28L),
                    new GasChannel(Gases.XENON, 9L)
            ), mult));
        }
        if (dim.equals(GCDimensions.NEPTUNE)) {
            int pMilli = Math.max(1, (int) Math.round(GCGasGiantAtmosphereHandler.computePressureBar(dim, altitudeY) * 1000.0D));
            double mult = computeGasGiantYieldMultiplier(dim, altitudeY);
            return new AtmosphereProfile(PLANET_NEPTUNE, pMilli, scaleChannels(List.of(
                    new GasChannel(Gases.HYDROGEN, 55L),
                    new GasChannel(Gases.HELIUM_3, 28L),
                    new GasChannel(Gases.METHANE, 22L),
                    new GasChannel(Gases.XENON, 14L)
            ), mult));
        }

        if (gasComp != null && pressure > 0.001F && !gasComp.composition().isEmpty()) {
            List<Map.Entry<ResourceKey<Fluid>, Double>> sorted = new ArrayList<>(gasComp.composition().entrySet());
            sorted.sort(Comparator.comparingDouble((Map.Entry<ResourceKey<Fluid>, Double> e) -> e.getValue()).reversed());
            List<GasChannel> channels = new ArrayList<>(4);
            for (var entry : sorted) {
                if (channels.size() >= 4) break;
                Fluid f = BuiltInRegistries.FLUID.get(entry.getKey().location());
                if (f != Fluids.EMPTY && entry.getValue() > 0.0) {
                    long yieldMb = Math.clamp(Math.round(entry.getValue() / 15_000.0), 2L, 80L);
                    channels.add(new GasChannel(f, yieldMb));
                }
            }
            if (!channels.isEmpty()) {
                return new AtmosphereProfile(PLANET_EXO, Math.max(1, Math.round(pressure * 1000.0F)), channels);
            }
        }
        return new AtmosphereProfile(PLANET_VACUUM, 0, List.of());
    }

    @Override
    public @NotNull InteractionResult interactSubZone(
            @NotNull Player player,
            @NotNull InteractionHand hand,
            @NotNull SubZoneDefinition zone,
            @NotNull BlockHitResult hit
    ) {
        if (this.isAssembling()) {
            return InteractionResult.PASS;
        }
        if (ZONE_CONTROL_PANEL.equals(zone.id())) {
            if (!player.level().isClientSide) {
                this.openMachineMenu(player);
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }
        if (ZONE_MODE_LEVER.equals(zone.id())) {
            if (player.level() instanceof ServerLevel serverLevel) {
                this.setOperatingMode((this.operatingMode + 1) % 2);
                serverLevel.playSound(null, this.worldPosition, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.85F,
                        this.operatingMode == MODE_LIQUEFY_GAS ? 1.25F : 0.85F);
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }
        if (ZONE_PURGE_VALVE.equals(zone.id())) {
            if (player.level() instanceof ServerLevel serverLevel) {
                this.fluidStorage().slot(GAS_INPUT_TANK).set(null, 0);
                serverLevel.playSound(null, this.worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.6F, 1.35F);
                this.setChanged();
                this.syncToClients();
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void handleIndustrialControl(@NotNull ServerPlayer player, int action, int value) {
        if (action == IndustrialMachineControlPayload.ACTION_CYCLE_MODE_A) {
            this.setOperatingMode((this.operatingMode + 1) % 2);
            if (player.containerMenu != null) {
                player.containerMenu.broadcastChanges();
            }
        } else if (action == IndustrialMachineControlPayload.ACTION_CYCLE_IO_PORT) {
            this.cyclePortMode(Math.abs(value), value < 0);
            if (player.containerMenu != null) {
                player.containerMenu.broadcastChanges();
            }
        }
    }

    @Override
    protected void tickConstant(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        super.tickConstant(level, pos, state, profiler);
        if (this.tickAssemblyPhase(level, pos, state)) {
            return;
        }
        this.chargeFromSlot(CHARGE_SLOT);
        this.drainGasCanisterInput();
        this.drainFluidToSlot(OUTPUT_CANISTER_0, OUTPUT_TANK_0);
        this.drainFluidToSlot(OUTPUT_CANISTER_1, OUTPUT_TANK_1);
        this.drainFluidToSlot(OUTPUT_CANISTER_2, OUTPUT_TANK_2);
        this.drainFluidToSlot(OUTPUT_CANISTER_3, OUTPUT_TANK_3);
        this.tickDisplaySync();
    }

    private void drainGasCanisterInput() {
        FluidResourceSlot gasTank = this.fluidStorage().slot(GAS_INPUT_TANK);
        if (gasTank.isFull()) {
            return;
        }
        Storage<FluidVariant> canister = this.itemStorage().slot(GAS_INPUT_SLOT).find(FluidStorage.ITEM);
        if (canister == null || !canister.supportsExtraction()) {
            return;
        }
        long maxPull = Math.min(gasTank.getCapacity() - gasTank.getAmount(), FluidConstants.BUCKET);
        if (maxPull <= 0L) {
            return;
        }
        Fluid currentGas = gasTank.getResource();
        if (currentGas != null && !gasTank.isEmpty()) {
            FluidVariant match = FluidVariant.of(currentGas, Objects.requireNonNullElse(gasTank.getComponents(), DataComponentPatch.EMPTY));
            try (Transaction tx = Transaction.openOuter()) {
                long extracted = canister.extract(match, maxPull, tx);
                if (extracted > 0L) {
                    long inserted = gasTank.insert(match.getFluid(), match.getComponents(), extracted, tx);
                    if (inserted == extracted) {
                        tx.commit();
                    }
                }
            }
            return;
        }
        for (StorageView<FluidVariant> view : canister) {
            if (view.isResourceBlank() || view.getAmount() <= 0L || !(view.getResource().getFluid() instanceof GasFluid)) {
                continue;
            }
            FluidVariant found = view.getResource();
            try (Transaction tx = Transaction.openOuter()) {
                long extracted = canister.extract(found, maxPull, tx);
                if (extracted > 0L) {
                    long inserted = gasTank.insert(found.getFluid(), found.getComponents(), extracted, tx);
                    if (inserted == extracted) {
                        tx.commit();
                    }
                }
            }
            return;
        }
    }

    /**
     * Compresses gas from {@link #GAS_INPUT_TANK} into any compatible tank/canister placed in {@link #TANK_FILL_SLOT}.
     * Preserves 100% of legacy {@code GasCompressor} behavior (including {@code INCOMPATIBLE_GAS} and partial tank safety).
     */
    private @Nullable MachineStatus tryCompressToTankSlot() {
        Storage<FluidVariant> targetTank = this.itemStorage().slot(TANK_FILL_SLOT).find(FluidStorage.ITEM);
        if (targetTank == null) {
            return null;
        }
        FluidResourceSlot gasTank = this.fluidStorage().slot(GAS_INPUT_TANK);
        if (gasTank.isEmpty() || gasTank.getResource() == null) {
            return null;
        }
        Fluid gasFluid = gasTank.getResource();
        DataComponentPatch components = Objects.requireNonNullElse(gasTank.getComponents(), DataComponentPatch.EMPTY);
        FluidVariant gasVariant = FluidVariant.of(gasFluid, components);

        long space;
        try (Transaction sim = Transaction.openOuter()) {
            space = targetTank.insert(gasVariant, Long.MAX_VALUE, sim);
        }
        if (!targetTank.supportsInsertion() || space <= 0L) {
            return isTankPartiallyEmpty(targetTank)
                    ? GCMachineStatuses.INCOMPATIBLE_GAS
                    : GCMachineStatuses.GAS_TANK_FULL;
        }
        if (!this.energyStorage().canExtract(ENERGY_CONSUMPTION)) {
            return MachineStatuses.NOT_ENOUGH_ENERGY;
        }
        long want = Math.min(Math.min(space, COMPRESSION_RATE), gasTank.getAmount());
        if (want <= 0L) {
            return GCMachineStatuses.GAS_TANK_FULL;
        }
        long accepted;
        try (Transaction tx = Transaction.openOuter()) {
            accepted = targetTank.insert(gasVariant, want, tx);
            if (accepted > 0L) {
                long drained = gasTank.extract(gasFluid, components, accepted, tx);
                if (drained == accepted) {
                    this.energyStorage().extract(ENERGY_CONSUMPTION);
                    tx.commit();
                    this.activeCryo = true;
                    return GCMachineStatuses.COMPRESSING_GAS;
                }
            }
        }
        return null;
    }

    private static boolean isTankPartiallyEmpty(Storage<FluidVariant> storage) {
        for (StorageView<FluidVariant> view : storage) {
            if (view.getAmount() < view.getCapacity()) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected @NotNull MachineStatus tick(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        if (this.isAssembling()) {
            this.activeCryo = false;
            return MachineStatuses.IDLE;
        }

        // 1) Universal high-pressure tank/canister compression if a tank is placed in TANK_FILL_SLOT
        MachineStatus compressStatus = this.tryCompressToTankSlot();
        if (compressStatus != null) {
            if (compressStatus != GCMachineStatuses.COMPRESSING_GAS) {
                this.activeCryo = false;
            }
            return compressStatus;
        }

        // 2) Mode 1: Cryogenic Gas Liquefaction (O2->LOX, H2->LH2, CH4->LCH4, N2->LN2, He->LHe, Ar->LAr, Kr->LKr, Xe->LXe, NO2->N2O4)
        if (this.operatingMode == MODE_LIQUEFY_GAS) {
            FluidResourceSlot inTank = this.fluidStorage().slot(GAS_INPUT_TANK);
            if (inTank.isEmpty() || inTank.getResource() == null) {
                this.activeCryo = false;
                this.progress = 0;
                return GCMachineStatuses.NOT_ENOUGH_GAS;
            }
            Fluid targetLiquid = resolveLiquefactionOutput(inTank.getResource());
            if (targetLiquid == null) {
                this.activeCryo = false;
                return GCMachineStatuses.INCOMPATIBLE_GAS;
            }
            FluidResourceSlot outTank = this.fluidStorage().slot(OUTPUT_TANK_0);
            long batch = Math.min(LIQUEFACTION_RATE, inTank.getAmount());
            if (outTank.tryInsert(targetLiquid, batch) <= 0L) {
                this.activeCryo = false;
                return GCMachineStatuses.GAS_TANK_FULL;
            }
            if (!this.energyStorage().canExtract(ENERGY_CONSUMPTION)) {
                this.activeCryo = false;
                return MachineStatuses.NOT_ENOUGH_ENERGY;
            }
            this.energyStorage().extract(ENERGY_CONSUMPTION);
            this.activeCryo = true;
            this.progress++;
            if (this.progress < CYCLE_TICKS) {
                return GCMachineStatuses.COMPRESSING_GAS;
            }
            try (Transaction tx = Transaction.openOuter()) {
                long canOut = outTank.insert(targetLiquid, DataComponentPatch.EMPTY, batch, tx);
                if (canOut > 0L) {
                    long took = inTank.extract(inTank.getResource(), DataComponentPatch.EMPTY, canOut, tx);
                    if (took == canOut) {
                        tx.commit();
                    }
                }
            }
            this.progress = 0;
            return GCMachineStatuses.COMPRESSING_GAS;
        }

        // 3) Mode 0: Planetary Atmospheric Extraction (4 channels)
        AtmosphereProfile profile = this.getOrResolveProfile(level);
        if (!profile.hasAtmosphere()) {
            this.activeCryo = false;
            this.progress = 0;
            return GCMachineStatuses.NO_ATMOSPHERE;
        }

        boolean anySpace = false;
        for (int i = 0; i < profile.channels().size() && i < 4; i++) {
            GasChannel ch = profile.channels().get(i);
            FluidResourceSlot tank = this.fluidStorage().slot(OUTPUT_TANK_0 + i);
            if (tank.tryInsert(ch.fluid(), ch.dropletsPerCycle()) > 0L) {
                anySpace = true;
                break;
            }
        }
        if (!anySpace) {
            this.activeCryo = false;
            return GCMachineStatuses.GAS_TANK_FULL;
        }

        if (!this.energyStorage().canExtract(ENERGY_CONSUMPTION)) {
            this.activeCryo = false;
            return MachineStatuses.NOT_ENOUGH_ENERGY;
        }

        this.energyStorage().extract(ENERGY_CONSUMPTION);
        this.activeCryo = true;
        this.progress++;
        if (this.progress < CYCLE_TICKS) {
            return GCMachineStatuses.FRACTIONATING;
        }

        try (Transaction tx = Transaction.openOuter()) {
            boolean anyInserted = false;
            for (int i = 0; i < profile.channels().size() && i < 4; i++) {
                GasChannel ch = profile.channels().get(i);
                FluidResourceSlot tank = this.fluidStorage().slot(OUTPUT_TANK_0 + i);
                long inserted = tank.insert(ch.fluid(), DataComponentPatch.EMPTY, ch.dropletsPerCycle(), tx);
                if (inserted > 0L) {
                    anyInserted = true;
                }
            }
            if (anyInserted) {
                tx.commit();
            }
        }
        this.progress = 0;
        return GCMachineStatuses.FRACTIONATING;
    }

    private static @NotNull String fluidPathOf(@NotNull FluidResourceSlot slot) {
        if (slot.isEmpty() || slot.getResource() == null || slot.getResource() == Fluids.EMPTY) {
            return "";
        }
        return BuiltInRegistries.FLUID.getKey(slot.getResource()).getPath();
    }

    @Override
    protected int computeDisplayInventoryHash() {
        int h = this.activeCryo ? 1 : 0;
        h = 31 * h + this.operatingMode;
        h = 31 * h + this.planetCode;
        for (int i = GAS_INPUT_TANK; i <= OUTPUT_TANK_3; i++) {
            FluidResourceSlot s = this.fluidStorage().slot(i);
            h = 31 * h + (int) (s.getAmount() / 2000L);
            h = 31 * h + (s.getResource() != null ? System.identityHashCode(s.getResource()) : 0);
        }
        h = 31 * h + this.packedPortModes;
        return h;
    }

    @Override
    protected void writeClientDisplayTag(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        tag.putBoolean("CryoActive", this.activeCryo);
        tag.putInt("CryoMode", this.operatingMode);
        tag.putInt("CryoPlanet", this.planetCode);
        tag.putInt("CryoPress", this.pressureMilliAtm);
        FluidResourceSlot in = this.fluidStorage().slot(GAS_INPUT_TANK);
        FluidResourceSlot o0 = this.fluidStorage().slot(OUTPUT_TANK_0);
        FluidResourceSlot o1 = this.fluidStorage().slot(OUTPUT_TANK_1);
        FluidResourceSlot o2 = this.fluidStorage().slot(OUTPUT_TANK_2);
        FluidResourceSlot o3 = this.fluidStorage().slot(OUTPUT_TANK_3);
        tag.putFloat("InFill", in.getCapacity() > 0L ? (float) in.getAmount() / (float) in.getCapacity() : 0.0F);
        tag.putFloat("O0Fill", o0.getCapacity() > 0L ? (float) o0.getAmount() / (float) o0.getCapacity() : 0.0F);
        tag.putFloat("O1Fill", o1.getCapacity() > 0L ? (float) o1.getAmount() / (float) o1.getCapacity() : 0.0F);
        tag.putFloat("O2Fill", o2.getCapacity() > 0L ? (float) o2.getAmount() / (float) o2.getCapacity() : 0.0F);
        tag.putFloat("O3Fill", o3.getCapacity() > 0L ? (float) o3.getAmount() / (float) o3.getCapacity() : 0.0F);
        tag.putString("InFl", fluidPathOf(in));
        tag.putString("O0Fl", fluidPathOf(o0));
        tag.putString("O1Fl", fluidPathOf(o1));
        tag.putString("O2Fl", fluidPathOf(o2));
        tag.putString("O3Fl", fluidPathOf(o3));
    }

    @Override
    protected void readClientDisplayTag(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        this.activeCryo = tag.getBoolean("CryoActive");
        this.operatingMode = tag.getInt("CryoMode");
        this.planetCode = tag.getInt("CryoPlanet");
        this.pressureMilliAtm = tag.getInt("CryoPress");
        this.clientInputFill = tag.getFloat("InFill");
        this.clientOut0Fill = tag.getFloat("O0Fill");
        this.clientOut1Fill = tag.getFloat("O1Fill");
        this.clientOut2Fill = tag.getFloat("O2Fill");
        this.clientOut3Fill = tag.getFloat("O3Fill");
        this.clientInFluid = tag.getString("InFl");
        this.clientOut0Fluid = tag.getString("O0Fl");
        this.clientOut1Fluid = tag.getString("O1Fl");
        this.clientOut2Fluid = tag.getString("O2Fl");
        this.clientOut3Fluid = tag.getString("O3Fl");
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider lookup) {
        super.saveAdditional(tag, lookup);
        tag.putInt("OperatingMode", this.operatingMode);
        tag.putInt("Progress", this.progress);
    }

    @Override
    public void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider lookup) {
        super.loadAdditional(tag, lookup);
        this.operatingMode = tag.getInt("OperatingMode");
        this.progress = Math.max(0, tag.getInt("Progress"));
    }

    @Override
    protected @NotNull MachineMenu<?> createMultiblockMenu(int syncId, @NotNull Inventory inv, @NotNull Player player) {
        return new CryogenicGasPlantMenu(syncId, (ServerPlayer) player, this);
    }

    @Override
    public @NotNull VisorTelemetry getVisorTelemetry(@Nullable SubZoneDefinition zone) {
        int pct = Math.min(100, (this.progress * 100) / CYCLE_TICKS);
        String modeStr = this.operatingMode == MODE_LIQUEFY_GAS ? "LIQUEFY GAS" : "EXTRACT ATMOSPHERE";
        return new VisorTelemetry(
                "block.galacticraft.cryogenic_gas_plant",
                this.activeCryo,
                this.isAssembling(),
                pct,
                this.level != null && this.level.isClientSide ? this.clientEnergySnapshot : this.energyStorage().getAmount(),
                ENERGY_CAPACITY,
                90,
                "DEWAR " + Math.round(this.clientOut0Fill * 100.0F) + "% | IN " + Math.round(this.clientInputFill * 100.0F) + "%",
                modeStr,
                zone != null ? zone.labelKey() : null,
                zone != null ? zone.actionHintKey() : null
        );
    }
}
