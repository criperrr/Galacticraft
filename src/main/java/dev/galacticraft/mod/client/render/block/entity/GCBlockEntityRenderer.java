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

package dev.galacticraft.mod.client.render.block.entity;

import dev.galacticraft.mod.client.render.block.entity.machine.GCMachineAnimationRenderer;
import dev.galacticraft.mod.client.render.rocket.part.ModularRocketPartBlockEntityRenderer;
import dev.galacticraft.mod.content.GCBlockEntityTypes;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public class GCBlockEntityRenderer {
    public static void register() {
        // Specialized world-effect BERs (each also renders its approved v4 animated sub-parts)
        BlockEntityRenderers.register(GCBlockEntityTypes.BASIC_SOLAR_PANEL, SolarPanelBlockEntityRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.ADVANCED_SOLAR_PANEL, SolarPanelBlockEntityRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.GRAVITY_NORMALIZER, GravityNormalizerRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.ROCKET_WORKBENCH, RocketWorkbenchBlockEntityRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.FLAG, FlagBlockEntityRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.HANGAR_TERMINAL, HangarTerminalBlockEntityRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.LANDING_PAD_TERMINAL, LandingPadTerminalBlockEntityRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.VEHICLE_PAD_TERMINAL, VehiclePadTerminalBlockEntityRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.MODULAR_ROCKET_PART, ModularRocketPartBlockEntityRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.HELIUM3_FUSION_REACTOR, Helium3FusionReactorRenderer::new);

        // Unified zero-allocation 60 FPS v4 kinematic renderer across the entire GC5 machine fleet
        BlockEntityRenderers.register(GCBlockEntityTypes.COAL_GENERATOR, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.GEOTHERMAL_GENERATOR, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.ENERGY_STORAGE_MODULE, GCMachineAnimationRenderer::new);

        BlockEntityRenderers.register(GCBlockEntityTypes.COMPRESSOR, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.ELECTRIC_COMPRESSOR, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.ELECTRIC_FURNACE, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.ELECTRIC_ARC_FURNACE, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.INDUSTRIAL_ARC_FURNACE, IndustrialArcFurnaceBlockEntityRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.INDUSTRIAL_ROLLING_PRESS, IndustrialRollingPressBlockEntityRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.CIRCUIT_FABRICATOR, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.REFINERY, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.FOOD_CANNER, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.REGOLITH_THERMAL_DESORBER, RegolithThermalDesorberBlockEntityRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.ISOTOPIC_CENTRIFUGE, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.FUSION_CELL_SYNTHESIZER, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.VACUUM_METALLURGIC_INFUSER, VacuumMetallurgicInfuserBlockEntityRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.CHEMICAL_LEACHING_PLANT, ChemicalLeachingPlantBlockEntityRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.COMPOSITE_AUTOCLAVE, CompositeAutoclaveBlockEntityRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.ELECTROLYTIC_SEPARATOR, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.WATER_PURIFIER, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.BEAM_RECEIVER, BeamNodeBlockEntityRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.BEAM_REFLECTOR, BeamNodeBlockEntityRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.WATER_TANK, WaterTankBlockEntityRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.ATMOSPHERIC_FRACTIONATOR, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.SABATIER_CHEMICAL_REACTOR, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.AERO_REFURBISHMENT_BENCH, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.VEHICLE_PART_FABRICATOR, GCMachineAnimationRenderer::new);

        BlockEntityRenderers.register(GCBlockEntityTypes.OXYGEN_COLLECTOR, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.OXYGEN_COMPRESSOR, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.GAS_COMPRESSOR, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.OXYGEN_DECOMPRESSOR, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.OXYGEN_STORAGE_MODULE, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.OXYGEN_SEALER, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.OXYGEN_DETECTOR, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.CRYOGENIC_CHAMBER, GCMachineAnimationRenderer::new);

        BlockEntityRenderers.register(GCBlockEntityTypes.RESEARCH_WORKBENCH, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.OBSERVATORY_TELESCOPE, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.GEOLOGICAL_ANALYZER, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.ENVIRONMENTAL_TEST_CHAMBER, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.ZERO_G_RESEARCH_CHAMBER, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.AEROSPACE_RD_TERMINAL, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.RESEARCH_DATA_LINK, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.TELEMETRY_ANALYZER, GCMachineAnimationRenderer::new);

        BlockEntityRenderers.register(GCBlockEntityTypes.FUEL_LOADER, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.CARGO_LOADER, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.CARGO_UNLOADER, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.LAUNCH_CONTROLLER, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.STATION_CONTROLLER, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.AIRLOCK_CONTROLLER, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.DOCKING_PORT, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.SHORT_RANGE_TELEPAD, GCMachineAnimationRenderer::new);
        BlockEntityRenderers.register(GCBlockEntityTypes.ASTRO_MINER_BASE, GCMachineAnimationRenderer::new);
    }
}
