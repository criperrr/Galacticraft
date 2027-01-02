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

package dev.galacticraft.mod;

import dev.galacticraft.api.client.tabs.InventoryTabRegistry;
import dev.galacticraft.api.fluid.FluidData;
import dev.galacticraft.api.gas.Gases;
import dev.galacticraft.mod.client.ClientCapeLoginSync;
import dev.galacticraft.mod.client.GCKeyBinds;
import dev.galacticraft.mod.client.gui.screen.ingame.*;
import dev.galacticraft.mod.client.model.GCModelLoader;
import dev.galacticraft.mod.client.model.GCRenderTypes;
import dev.galacticraft.mod.client.model.types.UnbakedObjModel;
import dev.galacticraft.mod.client.network.GCClientPacketReceiver;
import dev.galacticraft.mod.client.particle.*;
import dev.galacticraft.mod.client.render.astro.AstroSkyEngine;
import dev.galacticraft.mod.client.render.block.entity.GCBlockEntityRenderer;
import dev.galacticraft.mod.client.render.dimension.GCDimensionEffects;
import dev.galacticraft.mod.client.render.entity.*;
import dev.galacticraft.mod.client.render.entity.feature.*;
import dev.galacticraft.mod.client.render.entity.model.GCEntityModelLayer;
import dev.galacticraft.mod.client.render.entity.rocket.DetachedStageEntityRenderer;
import dev.galacticraft.mod.client.render.entity.rocket.ModularRocketFlightEntityRenderer;
import dev.galacticraft.mod.client.render.item.FlagItemRenderer;
import dev.galacticraft.mod.client.render.platform.PlatformModelLoader;
import dev.galacticraft.mod.client.render.rocket.GalacticraftRocketPartRenderers;
import dev.galacticraft.mod.client.render.rocket.part.ModularRocketPartItemRenderer;
import dev.galacticraft.mod.client.render.rocket.part.RocketPartModelCache;
import dev.galacticraft.mod.client.resources.GCResourceReloadListener;
import dev.galacticraft.mod.client.resources.RocketTextureManager;
import dev.galacticraft.mod.client.util.CannedFoodColorCache;
import dev.galacticraft.mod.client.util.ColorUtil;
import dev.galacticraft.mod.client.util.TextureUtils;
import dev.galacticraft.mod.content.*;
import dev.galacticraft.mod.content.block.environment.FallenMeteorBlock;
import dev.galacticraft.mod.content.entity.vehicle.ModularRocketFlightEntity;
import dev.galacticraft.mod.content.item.FluidCanisterItem;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.events.ClientEventHandler;
import dev.galacticraft.mod.misc.cape.CapeRegistry;
import dev.galacticraft.mod.misc.cape.CapesClientRole;
import dev.galacticraft.mod.misc.cape.CapesLoader;
import dev.galacticraft.mod.network.c2s.OpenGcInventoryPayload;
import dev.galacticraft.mod.network.c2s.OpenRocketPayload;
import dev.galacticraft.mod.particle.GCParticleTypes;
import dev.galacticraft.mod.screen.GCMenuTypes;
import dev.galacticraft.mod.screen.GCPlayerInventoryMenu;
import dev.galacticraft.mod.screen.RocketCargoMenu;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandler;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler;
import net.fabricmc.fabric.api.client.rendering.v1.*;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.particle.SplashParticle;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.server.packs.PackType;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluids;

import java.util.HashMap;
import java.util.Map;

import static dev.galacticraft.api.component.GCDataComponents.FLUID_DATA;

@Environment(EnvType.CLIENT)
public class GalacticraftClient implements ClientModInitializer {

    private static final Map<FluidVariant, Integer> FLUID_CANISTER_COLOR_CACHE = new HashMap<>();

    @Override
    public void onInitializeClient() {
        long startInitTime = System.currentTimeMillis();
        Constant.LOGGER.info("Starting client initialization.");
        dev.galacticraft.mod.network.s2c.ClientPayloadHandlers.registerAll();
        dev.galacticraft.api.client.GCThemeAccess.Holder.register(new dev.galacticraft.api.client.GCThemeAccess() {
            @Override
            public void drawOledPanel(net.minecraft.client.gui.GuiGraphics graphics, int x, int y, int width, int height, int borderColor, boolean scanlines) {
                dev.galacticraft.mod.client.gui.theme.GCGuiTheme.drawOledPanel(graphics, x, y, width, height, borderColor, scanlines);
            }

            @Override
            public void drawStatusLed(net.minecraft.client.gui.GuiGraphics graphics, int x, int y, int color, boolean active) {
                dev.galacticraft.mod.client.gui.theme.GCGuiTheme.drawStatusLed(graphics, x, y, active ? color : 0xFF334155, active ? 1.0F : 0.0F);
            }

            @Override
            public void drawScaledText(net.minecraft.client.gui.GuiGraphics graphics, net.minecraft.client.gui.Font font, net.minecraft.network.chat.Component text, int x, int y, int color, float scale, int align, int maxWidth) {
                dev.galacticraft.mod.client.gui.theme.GCGuiTheme.drawScaledText(graphics, font, text, x, y, color, scale, align, maxWidth);
            }
        });
        ClientEventHandler.init();
        dev.galacticraft.mod.suit.SuitProtectionCalculator.setClientDifficultySupplier(dev.galacticraft.mod.client.difficulty.ClientDifficultyState::getCurrentDifficulty);
        net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            if (!stack.isEmpty() && stack.has(dev.galacticraft.api.component.GCDataComponents.PART_WEAR)) {
                Item item = stack.getItem();
                if (!(item instanceof dev.galacticraft.api.suit.SpaceSuitPiece)
                        && !(item instanceof dev.galacticraft.api.suit.SpaceSuitModule)
                        && !(item instanceof dev.galacticraft.mod.content.item.VehiclePartItem)
                        && !(item instanceof dev.galacticraft.mod.content.item.ModularRocketPartBlockItem)) {
                    dev.galacticraft.api.wear.PartWearService.appendWearTooltip(stack, lines, false);
                }
            }
        });
        ClientCapeLoginSync.init();
        CapesClientRole.ensureLoadedAsync();
        CapeRegistry.bootstrap();
        CapesLoader.loadAsync();

        MenuScreens.register(GCMenuTypes.BASIC_SOLAR_PANEL, BasicSolarPanelScreen::new);
        MenuScreens.register(GCMenuTypes.ADVANCED_SOLAR_PANEL, AdvancedSolarPanelScreen::new);
        MenuScreens.register(GCMenuTypes.COAL_GENERATOR, CoalGeneratorScreen::new);
        MenuScreens.register(GCMenuTypes.GEOTHERMAL_GENERATOR, GeothermalGeneratorScreen::new);
        MenuScreens.register(GCMenuTypes.CIRCUIT_FABRICATOR, CircuitFabricatorScreen::new);
        MenuScreens.register(GCMenuTypes.REFINERY, RefineryScreen::new);
        MenuScreens.register(GCMenuTypes.REGOLITH_THERMAL_DESORBER, RegolithThermalDesorberScreen::new);
        MenuScreens.register(GCMenuTypes.ISOTOPIC_CENTRIFUGE, IsotopicCentrifugeScreen::new);
        MenuScreens.register(GCMenuTypes.HELIUM3_FUSION_REACTOR, Helium3FusionReactorScreen::new);
        MenuScreens.register(GCMenuTypes.FUSION_CELL_SYNTHESIZER, FusionCellSynthesizerScreen::new);
        MenuScreens.register(GCMenuTypes.VACUUM_METALLURGIC_INFUSER, VacuumMetallurgicInfuserScreen::new);
        MenuScreens.register(GCMenuTypes.CHEMICAL_LEACHING_PLANT, ChemicalLeachingPlantScreen::new);
        MenuScreens.register(GCMenuTypes.COMPOSITE_AUTOCLAVE, CompositeAutoclaveScreen::new);
        MenuScreens.register(GCMenuTypes.ELECTROLYTIC_SEPARATOR, ElectrolyticSeparatorScreen::new);
        MenuScreens.register(GCMenuTypes.WATER_PURIFIER, WaterPurifierScreen::new);
        MenuScreens.register(GCMenuTypes.STATION_WATER_MONITOR, StationWaterMonitorScreen::new);
        MenuScreens.register(GCMenuTypes.BEAM_RECEIVER, BeamNodeScreen::new);
        MenuScreens.register(GCMenuTypes.CRYOGENIC_GAS_PLANT, CryogenicGasPlantScreen::new);
        MenuScreens.register(GCMenuTypes.SABATIER_CHEMICAL_REACTOR, SabatierChemicalReactorScreen::new);
        MenuScreens.register(GCMenuTypes.AERO_REFURBISHMENT_BENCH, AeroRefurbishmentBenchScreen::new);
        MenuScreens.register(GCMenuTypes.RESEARCH_WORKBENCH, ResearchWorkbenchScreen::new);
        MenuScreens.register(GCMenuTypes.OBSERVATORY_TELESCOPE, ObservatoryTelescopeScreen::new);
        MenuScreens.register(GCMenuTypes.GEOLOGICAL_ANALYZER, GeologicalAnalyzerScreen::new);
        MenuScreens.register(GCMenuTypes.ENVIRONMENTAL_TEST_CHAMBER, EnvironmentalTestChamberScreen::new);
        MenuScreens.register(GCMenuTypes.ZERO_G_RESEARCH_CHAMBER, ZeroGResearchChamberScreen::new);
        MenuScreens.register(GCMenuTypes.AEROSPACE_RD_TERMINAL, AerospaceRdTerminalScreen::new);
        MenuScreens.register(GCMenuTypes.RESEARCH_DATA_LINK, ResearchDataLinkScreen::new);
        MenuScreens.register(GCMenuTypes.TELEMETRY_ANALYZER, TelemetryAnalyzerScreen::new);
        MenuScreens.register(GCMenuTypes.ELECTRIC_FURNACE, ElectricFurnaceScreen::new);
        MenuScreens.register(GCMenuTypes.ELECTRIC_ARC_FURNACE, ElectricArcFurnaceScreen::new);
        MenuScreens.register(GCMenuTypes.INDUSTRIAL_ARC_FURNACE, IndustrialArcFurnaceScreen::new);
        MenuScreens.register(GCMenuTypes.INDUSTRIAL_ROLLING_PRESS, IndustrialRollingPressScreen::new);
        MenuScreens.register(GCMenuTypes.COMPRESSOR, CompressorScreen::new);
        MenuScreens.register(GCMenuTypes.ELECTRIC_COMPRESSOR, ElectricCompressorScreen::new);
        MenuScreens.register(GCMenuTypes.ENERGY_STORAGE_MODULE, EnergyStorageModuleScreen::new);
        MenuScreens.register(GCMenuTypes.OXYGEN_COLLECTOR, OxygenCollectorScreen::new);
        MenuScreens.register(GCMenuTypes.OXYGEN_DETECTOR, OxygenDetectorScreen::new);
        MenuScreens.register(GCMenuTypes.OXYGEN_COMPRESSOR, OxygenCompressorScreen::new);
        MenuScreens.register(GCMenuTypes.FOOD_CANNER, FoodCannerScreen::new);
        MenuScreens.register(GCMenuTypes.OXYGEN_DECOMPRESSOR, OxygenDecompressorScreen::new);
        MenuScreens.register(GCMenuTypes.PLAYER_INV_GC, GCPlayerInventoryScreen::new);
        MenuScreens.register(GCMenuTypes.PET_INV_GC, GCPetInventoryScreen::new);
        MenuScreens.register(GCMenuTypes.OXYGEN_STORAGE_MODULE, OxygenStorageModuleScreen::new);
        MenuScreens.register(GCMenuTypes.OXYGEN_SEALER, OxygenSealerScreen::new);
        MenuScreens.register(GCMenuTypes.GRAVITY_NORMALIZER, GravityNormalizerScreen::new);
        MenuScreens.register(GCMenuTypes.STATION_CONTROLLER, StationControllerScreen::new);
        MenuScreens.register(GCMenuTypes.FUEL_LOADER, FuelLoaderScreen::new);
        MenuScreens.register(GCMenuTypes.CARGO_LOADER, CargoLoaderScreen::new);
        MenuScreens.register(GCMenuTypes.CARGO_UNLOADER, CargoUnloaderScreen::new);
        MenuScreens.register(GCMenuTypes.LAUNCH_CONTROLLER, LaunchControllerScreen::new);
        MenuScreens.register(GCMenuTypes.LANDING_PAD_TERMINAL, LandingPadTerminalScreen::new);
        MenuScreens.register(GCMenuTypes.VEHICLE_PAD_TERMINAL, VehiclePadTerminalScreen::new);
        dev.galacticraft.mod.network.s2c.SyncLaunchDestinationsPayload.CLIENT_HANDLER = LaunchControllerScreen::onDestinationsSynced;
        dev.galacticraft.mod.network.s2c.GravityFieldsSyncPayload.CLIENT_HANDLER = payload -> dev.galacticraft.mod.gravity.GravityFieldManager.applyClientSync(
                net.minecraft.client.Minecraft.getInstance().level,
                payload.dimensionId(),
                payload.entries()
        );
        dev.galacticraft.mod.network.s2c.StationControllerSyncPayload.CLIENT_HANDLER = payload -> {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.player != null && mc.player.containerMenu instanceof dev.galacticraft.mod.screen.StationControllerMenu menu
                    && menu.blockPos.equals(payload.pos())) {
                menu.applyMetadata(
                        payload.stationName(),
                        payload.ownerName(),
                        payload.stationPublic(),
                        payload.canManage(),
                        payload.trustedNames()
                );
            }
        };
        dev.galacticraft.mod.network.s2c.SyncDifficultyPayload.CLIENT_HANDLER =
                dev.galacticraft.mod.client.difficulty.ClientDifficultyState::onSync;
        dev.galacticraft.mod.network.s2c.PlayerEnvironmentSyncPayload.CLIENT_HANDLER =
                dev.galacticraft.mod.client.environment.ClientEnvironmentState::onSync;
        dev.galacticraft.mod.network.s2c.SensorMachineTelemetrySyncPayload.CLIENT_HANDLER =
                dev.galacticraft.mod.client.gui.overlay.SensorGogglesHudOverlay::onSync;
        dev.galacticraft.mod.network.s2c.OpenPlatformLightingPanelPayload.CLIENT_HANDLER = payload -> {
            net.minecraft.client.Minecraft client = net.minecraft.client.Minecraft.getInstance();
            client.setScreen(new dev.galacticraft.mod.client.gui.screen.PlatformLightingPanelScreen(payload));
        };
        dev.galacticraft.mod.network.s2c.SubZoneActionS2CPayload.CLIENT_HANDLER = payload -> {
            net.minecraft.client.Minecraft client = net.minecraft.client.Minecraft.getInstance();
            if (client.level != null
                    && client.level.getBlockEntity(payload.masterPos()) instanceof dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneProvider provider) {
                provider.applyClientSubZoneEvent(payload);
            }
        };
        dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialHologramClientBridge.ON_WRENCH_USE =
                dev.galacticraft.mod.client.render.multiblock.IndustrialMultiblockHologramRenderer::handleWrenchUseOn;
        dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialHologramClientBridge.ON_DATAPAD_USE_ON =
                dev.galacticraft.mod.client.render.multiblock.IndustrialMultiblockHologramRenderer::handleDataPadUseOn;
        net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack, ctx, type, lines) -> {
            dev.galacticraft.api.component.AlloyFormulation formulation = stack.get(dev.galacticraft.api.component.GCDataComponents.ALLOY_FORMULATION);
            if (formulation != null) {
                dev.galacticraft.api.alloy.AlloyPillars pillars = dev.galacticraft.mod.alloy.AlloyRegistry.evaluate(formulation);
                if (pillars.canonicalNameKey() != null) {
                    lines.add(net.minecraft.network.chat.Component.translatable(pillars.canonicalNameKey())
                            .withStyle(net.minecraft.ChatFormatting.AQUA));
                }
                if (formulation.form() != dev.galacticraft.api.component.AlloyFormulation.RollForm.INGOT) {
                    lines.add(net.minecraft.network.chat.Component.translatable(
                            "tooltip.galacticraft.alloy_formulation.summary_formed",
                            formulation.ratio().displayLabel(),
                            net.minecraft.network.chat.Component.translatable(formulation.treatment().translationKey()),
                            net.minecraft.network.chat.Component.translatable(formulation.form().translationKey()))
                            .withStyle(net.minecraft.ChatFormatting.GOLD));
                } else {
                    lines.add(net.minecraft.network.chat.Component.translatable(
                            "tooltip.galacticraft.alloy_formulation.summary",
                            formulation.ratio().displayLabel(),
                            net.minecraft.network.chat.Component.translatable(formulation.treatment().translationKey()))
                            .withStyle(net.minecraft.ChatFormatting.GOLD));
                }
                lines.add(net.minecraft.network.chat.Component.translatable(
                        "tooltip.galacticraft.alloy_formulation.stats",
                        Math.round((1.0 + pillars.massModifier()) * 100.0),
                        Math.round(pillars.pressureMultiplier() * 100.0),
                        Math.round(pillars.thermalBonusKelvin()))
                        .withStyle(net.minecraft.ChatFormatting.GRAY));
                lines.add(net.minecraft.network.chat.Component.translatable(
                        "tooltip.galacticraft.alloy_formulation.pillars",
                        Math.round(pillars.integrityMultiplier() * 100.0),
                        String.format(java.util.Locale.ROOT, "%.2f", pillars.radiationShieldSvPerHour()),
                        Math.round(pillars.acidResistance() * 100.0),
                        Math.round(pillars.micrometeoriteResistance() * 100.0))
                        .withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
                if (pillars.chamberBonus() > 0.001) {
                    lines.add(net.minecraft.network.chat.Component.translatable(
                            "tooltip.galacticraft.alloy_formulation.chamber",
                            Math.round(pillars.chamberBonus() * 100.0))
                            .withStyle(net.minecraft.ChatFormatting.GREEN));
                }
            }
        });
        dev.galacticraft.mod.content.item.AntiRadiationConsumableItem.CLIENT_DOSE_SUPPLIER =
                dev.galacticraft.mod.client.environment.ClientEnvironmentState::getAccumulatedDoseMSv;
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            dev.galacticraft.mod.client.difficulty.ClientDifficultyState.reset();
            dev.galacticraft.mod.client.environment.ClientEnvironmentState.reset();
            dev.galacticraft.mod.client.disaster.ClientDisasterAtmosphere.reset();
            dev.galacticraft.mod.client.gui.overlay.EnvironmentHudOverlay.reset();
            dev.galacticraft.mod.client.gui.overlay.VisorVignetteOverlay.reset();
            dev.galacticraft.mod.client.gui.overlay.SensorGogglesHudOverlay.reset();
            dev.galacticraft.mod.client.gui.overlay.AerospaceVisorHudOverlay.reset();
            dev.galacticraft.mod.client.render.multiblock.IndustrialMultiblockHologramRenderer.clear();
            dev.galacticraft.mod.client.sounds.ClientAcousticController.reset();
            dev.galacticraft.mod.client.sounds.ClientHazardAudioController.reset();
            dev.galacticraft.mod.client.render.astro.AstroSkyEngine.resetSession();
            dev.galacticraft.mod.client.render.dimension.GasGiantAtmosphereRenderer.resetAllSessions();
            dev.galacticraft.mod.client.render.dimension.PlanetUnderPlayerRenderer.clearCache();
            dev.galacticraft.mod.client.render.entity.rocket.DetachedStageEntityRenderer.clearCache();
            dev.galacticraft.mod.client.render.entity.rocket.ModularRocketFlightEntityRenderer.clearCache();
            dev.galacticraft.mod.client.render.entity.SpaceSuitArmorRenderer.clearSession();
            dev.galacticraft.mod.client.render.vehicle.VehicleClientEffects.clearSession();
            dev.galacticraft.mod.client.render.vehicle.VehicleInstrumentRenderer.clearCache();
            dev.galacticraft.mod.compat.recipe.AerospaceRecipeCard.clearSession();
            dev.galacticraft.mod.client.command.GCBenchCommand.resetSession();
            dev.galacticraft.mod.research.ClientResearchCache.reset();
            dev.galacticraft.mod.client.gui.screen.manual.ClientFlightOpsState.reset();
        });
        MenuScreens.register(GCMenuTypes.AIRLOCK_CONTROLLER_MENU, AirlockControllerScreen::new);
        MenuScreens.register(GCMenuTypes.HANGAR_TERMINAL, HangarTerminalScreen::new);
        MenuScreens.register(GCMenuTypes.ROCKET_CARGO, RocketCargoScreen::new);
        MenuScreens.register(GCMenuTypes.PART_ASSEMBLER, PartAssemblerScreen::new);
        MenuScreens.register(GCMenuTypes.PARACHEST, ParachestScreen::new);
        MenuScreens.register(GCMenuTypes.VEHICLE_PART_FABRICATOR, VehiclePartFabricatorScreen::new);
        MenuScreens.register(GCMenuTypes.ASTRO_MINER_BASE, dev.galacticraft.mod.client.gui.screen.ingame.AstroMinerBaseScreen::new);
        MenuScreens.register(GCMenuTypes.VEHICLE_CARGO, dev.galacticraft.mod.client.gui.screen.ingame.VehicleCargoScreen::new);

        EntityRendererRegistry.register(GCEntityTypes.MOON_VILLAGER, MoonVillagerRenderer::new);
        EntityRendererRegistry.register(GCEntityTypes.EVOLVED_ZOMBIE, EvolvedZombieEntityRenderer::new);
        EntityRendererRegistry.register(GCEntityTypes.EVOLVED_CREEPER, EvolvedCreeperEntityRenderer::new);
        EntityRendererRegistry.register(GCEntityTypes.EVOLVED_SKELETON, EvolvedSkeletonEntityRenderer::new);
        EntityRendererRegistry.register(GCEntityTypes.EVOLVED_SPIDER, EvolvedSpiderEntityRenderer::new);
        EntityRendererRegistry.register(GCEntityTypes.EVOLVED_ENDERMAN, EvolvedEndermanEntityRenderer::new);
        EntityRendererRegistry.register(GCEntityTypes.EVOLVED_WITCH, EvolvedWitchEntityRenderer::new);
        EntityRendererRegistry.register(GCEntityTypes.EVOLVED_EVOKER, EvolvedEvokerEntityRenderer::new);
        EntityRendererRegistry.register(GCEntityTypes.EVOLVED_PILLAGER, EvolvedPillagerEntityRenderer::new);
        EntityRendererRegistry.register(GCEntityTypes.EVOLVED_VINDICATOR, EvolvedVindicatorEntityRenderer::new);
        EntityRendererRegistry.register(GCEntityTypes.GAZER, GazerEntityRenderer::new);
        EntityRendererRegistry.register(GCEntityTypes.RUMBLER, RumblerEntityRenderer::new);
        EntityRendererRegistry.register(GCEntityTypes.COMET_CUBE, CometCubeEntityRenderer::new);
        EntityRendererRegistry.register(GCEntityTypes.OLI_GRUB, OliGrubEntityRenderer::new);
        EntityRendererRegistry.register(GCEntityTypes.GREY, GreyEntityRenderer::new);
        EntityRendererRegistry.register(GCEntityTypes.ARCH_GREY, GreyEntityRenderer::arch);
        EntityRendererRegistry.register(GCEntityTypes.SLIMELING, SlimelingEntityRenderer::new);
        EntityRendererRegistry.register(GCEntityTypes.FALLING_METEOR, FallingMeteorRenderer::new);
        EntityRendererRegistry.register(GCEntityTypes.MODULAR_ROCKET_FLIGHT, ModularRocketFlightEntityRenderer::new);
        EntityRendererRegistry.register(GCEntityTypes.DETACHED_STAGE, DetachedStageEntityRenderer::new);
        EntityRendererRegistry.register(GCEntityTypes.LANDER, LanderEntityRenderer::new);
        EntityRendererRegistry.register(GCEntityTypes.MODULAR_VEHICLE, ModularVehicleRenderer::new);
        EntityRendererRegistry.register(GCEntityTypes.VEHICLE_PART, VehiclePartRenderer::new);
        EntityRendererRegistry.register(GCEntityTypes.PARACHEST, ParachestRenderer::new);
        EntityRendererRegistry.register(GCEntityTypes.THROWABLE_METEOR_CHUNK, ThrownItemRenderer::new);
        EntityRendererRegistry.register(GCEntityTypes.GRAPPLE, GrappleHookEntityRenderer::new);

        GCBlockEntityRenderer.register();
        GCClientPacketReceiver.register();
        GCEntityModelLayer.register();
        dev.galacticraft.mod.client.render.astro.ClientTelescopeController.registerEvents();
        dev.galacticraft.mod.client.render.vehicle.ClientDroneRemoteController.registerEvents();
        dev.galacticraft.mod.client.render.rocket.ClientRocketRemoteController.registerEvents();
        dev.galacticraft.mod.client.render.vehicle.FixedWingFlightHud.registerEvents();
        dev.galacticraft.mod.client.render.vehicle.VehicleDrivingHud.registerEvents();
        ModularVehicleRenderer.registerWorldEvents();
        registerFeatureRenderers();
        SpaceSuitArmorRenderer.registerAll();
        GalacticraftRocketPartRenderers.register();
        GCKeyBinds.register();
        dev.galacticraft.mod.client.command.GCBenchCommand.register();
        dev.galacticraft.mod.client.gui.screen.manual.ManualTooltipAndKeyBridge.init();



        BlockRenderLayerMap.INSTANCE.putBlock(GCBlocks.TIN_LADDER, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(GCBlocks.WATER_TANK, RenderType.translucent());
        BlockRenderLayerMap.INSTANCE.putBlock(GCBlocks.WALKWAY, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(GCBlocks.WIRE_WALKWAY, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(GCBlocks.HEAVY_WIRE_WALKWAY, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(GCBlocks.FLUID_PIPE_WALKWAY, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(GCBlocks.IRON_GRATING, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(GCBlocks.GLOWSTONE_TORCH, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(GCBlocks.GLOWSTONE_WALL_TORCH, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(GCBlocks.UNLIT_TORCH, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(GCBlocks.UNLIT_WALL_TORCH, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(GCBlocks.UNLIT_SOUL_TORCH, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(GCBlocks.UNLIT_SOUL_WALL_TORCH, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(GCBlocks.GLOWSTONE_LANTERN, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(GCBlocks.UNLIT_LANTERN, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(GCBlocks.UNLIT_SOUL_LANTERN, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(GCBlocks.CAVERNOUS_VINES, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(GCBlocks.CAVERNOUS_VINES_PLANT, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(GCBlocks.OLIVINE_CLUSTER, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(GCBlocks.MOON_CHEESE_LEAVES, RenderType.cutoutMipped());
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.translucent(), GCBlocks.VACUUM_GLASS, GCBlocks.CLEAR_VACUUM_GLASS, GCBlocks.STRONG_VACUUM_GLASS, GCBlocks.FUSION_PLASMA_GLASS, GCBlocks.REINFORCED_CHAMBER_GLASS);
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.translucent(), GCBlocks.CRYOGENIC_CHAMBER, GCBlocks.CRYOGENIC_CHAMBER_PART, GCBlocks.PLAYER_TRANSPORT_TUBE);
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.translucent(), GCBlocks.OLIVINE_GLASS, GCBlocks.OLIVINE_GLASS_PANE, GCBlocks.MOON_GLASS, GCBlocks.MOON_GLASS_PANE);
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), GCBlocks.MOON_WEED, GCBlocks.MOON_SHRUBS, GCBlocks.MOON_TANGLE);
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), GCBlocks.GANTRY_TRUSS, GCBlocks.GANTRY_CRANE_RAIL, GCBlocks.PLATFORM_UPGRADE_SOCKET, GCBlocks.HANGAR_TERMINAL, GCBlocks.LANDING_PAD_TERMINAL, GCBlocks.VEHICLE_PAD_TERMINAL);

        for (Block pipe : GCBlocks.GLASS_FLUID_PIPES.values()) {
            BlockRenderLayerMap.INSTANCE.putBlock(pipe, RenderType.translucent());
        }
        BlockRenderLayerMap.INSTANCE.putBlock(GCBlocks.GLASS_FLUID_PIPE, RenderType.cutout());

        ParticleFactoryRegistry.getInstance().register(GCParticleTypes.DRIPPING_CRUDE_OIL, DrippingCrudeOilProvider::new);
        ParticleFactoryRegistry.getInstance().register(GCParticleTypes.FALLING_CRUDE_OIL, FallingCrudeOilProvider::new);
        ParticleFactoryRegistry.getInstance().register(GCParticleTypes.DRIPPING_FUEL, DrippingFuelProvider::new);
        ParticleFactoryRegistry.getInstance().register(GCParticleTypes.FALLING_FUEL, FallingFuelProvider::new);
        ParticleFactoryRegistry.getInstance().register(GCParticleTypes.DRIPPING_SULFURIC_ACID, DrippingSulfuricAcidProvider::new);
        ParticleFactoryRegistry.getInstance().register(GCParticleTypes.FALLING_SULFURIC_ACID, FallingSulfuricAcidProvider::new);
        ParticleFactoryRegistry.getInstance().register(GCParticleTypes.CRYOGENIC_PARTICLE, CryoFreezeParticle.Provider::new);
        ParticleFactoryRegistry.getInstance().register(GCParticleTypes.LANDER_FLAME_PARTICLE, LanderParticle.Provider::new);
        ParticleFactoryRegistry.getInstance().register(GCParticleTypes.SPARK_PARTICLE, SparksParticle.Provider::new);
        ParticleFactoryRegistry.getInstance().register(GCParticleTypes.LAUNCH_SMOKE_PARTICLE, LaunchSmokeParticle.Provider::new);
        ParticleFactoryRegistry.getInstance().register(GCParticleTypes.LAUNCH_FLAME, LaunchFlameParticle.Provider::new);
        ParticleFactoryRegistry.getInstance().register(GCParticleTypes.LAUNCH_FLAME_LAUNCHED, LaunchFlameParticle.LaunchedProvider::new);
        ParticleFactoryRegistry.getInstance().register(GCParticleTypes.ACID_VAPOR_PARTICLE, AcidVaporParticle.Provider::new);
        ParticleFactoryRegistry.getInstance().register(GCParticleTypes.SPLASH_VENUS, SplashParticle.Provider::new);
        ParticleFactoryRegistry.getInstance().register(GCParticleTypes.DUST_STORM_MOTE,
                sprites -> DisasterWeatherParticle.provider(sprites, DisasterWeatherParticle.Kind.DUST_MOTE));
        ParticleFactoryRegistry.getInstance().register(GCParticleTypes.CRYO_SQUALL_CRYSTAL,
                sprites -> DisasterWeatherParticle.provider(sprites, DisasterWeatherParticle.Kind.CRYO_CRYSTAL));
        ParticleFactoryRegistry.getInstance().register(GCParticleTypes.ACID_RAIN_STREAK,
                sprites -> DisasterWeatherParticle.provider(sprites, DisasterWeatherParticle.Kind.ACID_STREAK));
        ParticleFactoryRegistry.getInstance().register(GCParticleTypes.PLASMA_SPARK,
                sprites -> DisasterWeatherParticle.provider(sprites, DisasterWeatherParticle.Kind.PLASMA_SPARK));
        ParticleFactoryRegistry.getInstance().register(GCParticleTypes.CEILING_DUST,
                sprites -> DisasterWeatherParticle.provider(sprites, DisasterWeatherParticle.Kind.CEILING_DUST));

        FluidRenderHandlerRegistry.INSTANCE.get(Fluids.WATER); // Workaround for classloading order bug

        FluidRenderHandler oil = new SimpleFluidRenderHandler(
                Constant.Fluid.fluidId(Constant.Fluid.CRUDE_OIL_STILL),
                Constant.Fluid.fluidId(Constant.Fluid.CRUDE_OIL_FLOWING)
        );
        FluidRenderHandler fuel = new SimpleFluidRenderHandler(
                Constant.Fluid.fluidId(Constant.Fluid.FUEL_STILL),
                Constant.Fluid.fluidId(Constant.Fluid.FUEL_FLOWING)
        );
        FluidRenderHandler sulfuricAcid = new SimpleFluidRenderHandler(
                Constant.Fluid.fluidId(Constant.Fluid.SULFURIC_ACID_STILL),
                Constant.Fluid.fluidId(Constant.Fluid.SULFURIC_ACID_FLOWING)
        );
        FluidRenderHandler liquidOxygen = new SimpleFluidRenderHandler(
                Constant.Fluid.fluidId(Constant.Fluid.LIQUID_OXYGEN_STILL),
                Constant.Fluid.fluidId(Constant.Fluid.LIQUID_OXYGEN_FLOWING)
        );
        FluidRenderHandler liquidHydrogen = new SimpleFluidRenderHandler(
                Constant.Fluid.fluidId(Constant.Fluid.LIQUID_HYDROGEN_STILL),
                Constant.Fluid.fluidId(Constant.Fluid.LIQUID_HYDROGEN_FLOWING)
        );
        FluidRenderHandler liquidMethane = new SimpleFluidRenderHandler(
                Constant.Fluid.fluidId(Constant.Fluid.LIQUID_METHANE_STILL),
                Constant.Fluid.fluidId(Constant.Fluid.LIQUID_METHANE_FLOWING)
        );
        FluidRenderHandler monopropellant = new SimpleFluidRenderHandler(
                Constant.Fluid.fluidId(Constant.Fluid.MONOPROPELLANT_STILL),
                Constant.Fluid.fluidId(Constant.Fluid.MONOPROPELLANT_FLOWING)
        );
        FluidRenderHandler liquidXenon = new SimpleFluidRenderHandler(
                Constant.Fluid.fluidId(Constant.Fluid.LIQUID_XENON_STILL),
                Constant.Fluid.fluidId(Constant.Fluid.LIQUID_XENON_FLOWING)
        );
        FluidRenderHandler liquidN2O4 = new SimpleFluidRenderHandler(
                Constant.Fluid.fluidId(Constant.Fluid.LIQUID_N2O4_STILL),
                Constant.Fluid.fluidId(Constant.Fluid.LIQUID_N2O4_FLOWING)
        );
        FluidRenderHandler liquidNitrogen = new SimpleFluidRenderHandler(
                Constant.Fluid.fluidId(Constant.Fluid.LIQUID_NITROGEN_STILL),
                Constant.Fluid.fluidId(Constant.Fluid.LIQUID_NITROGEN_FLOWING)
        );
        FluidRenderHandler liquidHelium = new SimpleFluidRenderHandler(
                Constant.Fluid.fluidId(Constant.Fluid.LIQUID_HELIUM_STILL),
                Constant.Fluid.fluidId(Constant.Fluid.LIQUID_HELIUM_FLOWING)
        );
        FluidRenderHandler liquidArgon = new SimpleFluidRenderHandler(
                Constant.Fluid.fluidId(Constant.Fluid.LIQUID_ARGON_STILL),
                Constant.Fluid.fluidId(Constant.Fluid.LIQUID_ARGON_FLOWING)
        );
        FluidRenderHandler liquidKrypton = new SimpleFluidRenderHandler(
                Constant.Fluid.fluidId(Constant.Fluid.LIQUID_KRYPTON_STILL),
                Constant.Fluid.fluidId(Constant.Fluid.LIQUID_KRYPTON_FLOWING)
        );

        FluidRenderHandlerRegistry.INSTANCE.register(GCFluids.CRUDE_OIL, GCFluids.FLOWING_CRUDE_OIL, oil);
        FluidRenderHandlerRegistry.INSTANCE.register(GCFluids.FUEL, GCFluids.FLOWING_FUEL, fuel);
        FluidRenderHandlerRegistry.INSTANCE.register(GCFluids.SULFURIC_ACID, GCFluids.FLOWING_SULFURIC_ACID, sulfuricAcid);
        FluidRenderHandlerRegistry.INSTANCE.register(GCFluids.LIQUID_OXYGEN, GCFluids.FLOWING_LIQUID_OXYGEN, liquidOxygen);
        FluidRenderHandlerRegistry.INSTANCE.register(GCFluids.LIQUID_HYDROGEN, GCFluids.FLOWING_LIQUID_HYDROGEN, liquidHydrogen);
        FluidRenderHandlerRegistry.INSTANCE.register(GCFluids.LIQUID_METHANE, GCFluids.FLOWING_LIQUID_METHANE, liquidMethane);
        FluidRenderHandlerRegistry.INSTANCE.register(GCFluids.MONOPROPELLANT, GCFluids.FLOWING_MONOPROPELLANT, monopropellant);
        FluidRenderHandlerRegistry.INSTANCE.register(GCFluids.LIQUID_XENON, GCFluids.FLOWING_LIQUID_XENON, liquidXenon);
        FluidRenderHandlerRegistry.INSTANCE.register(GCFluids.LIQUID_N2O4, GCFluids.FLOWING_LIQUID_N2O4, liquidN2O4);
        FluidRenderHandlerRegistry.INSTANCE.register(GCFluids.LIQUID_NITROGEN, GCFluids.FLOWING_LIQUID_NITROGEN, liquidNitrogen);
        FluidRenderHandlerRegistry.INSTANCE.register(GCFluids.LIQUID_HELIUM, GCFluids.FLOWING_LIQUID_HELIUM, liquidHelium);
        FluidRenderHandlerRegistry.INSTANCE.register(GCFluids.LIQUID_ARGON, GCFluids.FLOWING_LIQUID_ARGON, liquidArgon);
        FluidRenderHandlerRegistry.INSTANCE.register(GCFluids.LIQUID_KRYPTON, GCFluids.FLOWING_LIQUID_KRYPTON, liquidKrypton);

        for (var gas : dev.galacticraft.api.gas.GasFluid.GAS_FLUIDS) {
            FluidRenderHandlerRegistry.INSTANCE.register(gas, new SimpleFluidRenderHandler(gas.getTexture(), gas.getTexture(), gas.getTint()));
        }

        BlockRenderLayerMap.INSTANCE.putFluids(RenderType.translucent(), GCFluids.FUEL, GCFluids.FLOWING_FUEL);
        BlockRenderLayerMap.INSTANCE.putFluids(RenderType.translucent(), GCFluids.SULFURIC_ACID, GCFluids.FLOWING_SULFURIC_ACID);
        BlockRenderLayerMap.INSTANCE.putFluids(RenderType.translucent(), GCFluids.LIQUID_OXYGEN, GCFluids.FLOWING_LIQUID_OXYGEN);
        BlockRenderLayerMap.INSTANCE.putFluids(RenderType.translucent(), GCFluids.LIQUID_HYDROGEN, GCFluids.FLOWING_LIQUID_HYDROGEN);
        BlockRenderLayerMap.INSTANCE.putFluids(RenderType.translucent(), GCFluids.LIQUID_METHANE, GCFluids.FLOWING_LIQUID_METHANE);
        BlockRenderLayerMap.INSTANCE.putFluids(RenderType.translucent(), GCFluids.MONOPROPELLANT, GCFluids.FLOWING_MONOPROPELLANT);
        BlockRenderLayerMap.INSTANCE.putFluids(RenderType.translucent(), GCFluids.LIQUID_XENON, GCFluids.FLOWING_LIQUID_XENON);
        BlockRenderLayerMap.INSTANCE.putFluids(RenderType.translucent(), GCFluids.LIQUID_N2O4, GCFluids.FLOWING_LIQUID_N2O4);
        BlockRenderLayerMap.INSTANCE.putFluids(RenderType.translucent(), GCFluids.LIQUID_NITROGEN, GCFluids.FLOWING_LIQUID_NITROGEN);
        BlockRenderLayerMap.INSTANCE.putFluids(RenderType.translucent(), GCFluids.LIQUID_HELIUM, GCFluids.FLOWING_LIQUID_HELIUM);
        BlockRenderLayerMap.INSTANCE.putFluids(RenderType.translucent(), GCFluids.LIQUID_ARGON, GCFluids.FLOWING_LIQUID_ARGON);
        BlockRenderLayerMap.INSTANCE.putFluids(RenderType.translucent(), GCFluids.LIQUID_KRYPTON, GCFluids.FLOWING_LIQUID_KRYPTON);

        ColorProviderRegistry.BLOCK.register((state, world, pos, tintIndex) -> FallenMeteorBlock.colorMultiplier(state, world, pos), GCBlocks.FALLEN_METEOR);
        ColorProviderRegistry.ITEM.register((stack, layer) -> layer != 1 ? -1 : ColorUtil.getRainbowOpaque(), GCItems.INFINITE_BATTERY, GCItems.INFINITE_OXYGEN_TANK);
        ColorProviderRegistry.ITEM.register((stack, layer) -> {
            if (layer != 1) return -1;
            return FastColor.ARGB32.opaque(CannedFoodColorCache.getCanColor(stack));
        }, GCItems.CANNED_FOOD);

        // Fluids can be added to the list below to give them a colour for the Fluid Canister
        // Fluids that use a tint are handled automatically
        ColorProviderRegistry.ITEM.register((stack, layer) -> {
            if (layer != 1) return -1;

            FluidData data = stack.get(FLUID_DATA);
            if (data == null || data.variant().isBlank()) return -1;

            return FLUID_CANISTER_COLOR_CACHE.computeIfAbsent(data.variant(), variant -> {
                // Try the tint
                int color = FluidVariantRendering.getColor(data.variant());
                if (color != -1) return color;

                // Manual colors
                if (data.variant().isOf(GCFluids.LIQUID_OXYGEN)) return 0xFF66D8FF;
                if (data.variant().isOf(GCFluids.LIQUID_HYDROGEN)) return 0xFFC2F5FF;
                if (data.variant().isOf(GCFluids.LIQUID_METHANE)) return 0xFF47E3A8;
                if (data.variant().isOf(GCFluids.MONOPROPELLANT)) return 0xFFFF9A36;
                if (data.variant().isOf(GCFluids.LIQUID_XENON)) return 0xFFB078FF;
                if (data.variant().isOf(GCFluids.LIQUID_N2O4)) return 0xFFD96426;
                if (data.variant().isOf(GCFluids.LIQUID_NITROGEN)) return 0xFF9AD8FF;
                if (data.variant().isOf(GCFluids.LIQUID_HELIUM)) return 0xFFE3DCFF;
                if (data.variant().isOf(GCFluids.LIQUID_ARGON)) return 0xFF8AA8FF;
                if (data.variant().isOf(GCFluids.LIQUID_KRYPTON)) return 0xFF72D6E6;
                if (data.variant().isOf(Gases.CARBON_DIOXIDE)) return 0xFFD98B5A;
                if (data.variant().isOf(Gases.NITROGEN)) return 0xFF6BA6FF;
                if (data.variant().isOf(Gases.HYDROGEN)) return 0xFFD2FAFF;
                if (data.variant().isOf(Gases.HELIUM)) return 0xFFFFE599;
                if (data.variant().isOf(Gases.ARGON)) return 0xFFB59CFF;
                if (data.variant().isOf(Gases.METHANE)) return 0xFF80FFFF;
                if (data.variant().isOf(Gases.OXYGEN)) return 0xFF82E0FF;
                if (data.variant().isOf(Gases.HELIUM_3)) return 0xFF7CE8FF;
                if (data.variant().isOf(Gases.DEUTERIUM)) return 0xFF6E9BFF;
                if (data.variant().isOf(Gases.SOLAR_VOLATILE_GAS)) return 0xFFE0C680;
                if (data.variant().isOf(Gases.XENON)) return 0xFFBE91FF;

                // Try to average the texture color
                TextureAtlasSprite sprite = FluidVariantRendering.getSprite(variant);
                if (sprite != null) {
                    return FastColor.ARGB32.opaque(TextureUtils.calculateAverageColor(sprite));
                }
                return -1;
            });
        }, GCItems.FLUID_CANISTER);

        InvalidateRenderStateCallback.EVENT.register(() -> {
            FLUID_CANISTER_COLOR_CACHE.clear();
            CannedFoodColorCache.clear();
        });

        ItemProperties.register(GCItems.FLUID_CANISTER, FluidCanisterItem.FILL_LEVEL, (stack, world, entity, seed) -> {
            FluidData data = stack.get(FLUID_DATA);
            if (data == null || data.amount() <= 0) return 0.0f;

            double percentage = (double) data.amount() / (double) ((FluidCanisterItem) stack.getItem()).capacity;
            return (float) (Math.ceil(percentage * 6.0) / 6.0);
        });

        for (Item flag : GCItems.FLAGS.colorMap().values()) {
            BuiltinItemRendererRegistry.INSTANCE.register(flag, new FlagItemRenderer());
        }
        BuiltinItemRendererRegistry.INSTANCE.register(GCBlocks.ROCKET_PART_COMMAND.asItem(), ModularRocketPartItemRenderer.INSTANCE);
        BuiltinItemRendererRegistry.INSTANCE.register(GCBlocks.ROCKET_PART_ENGINE.asItem(), ModularRocketPartItemRenderer.INSTANCE);
        BuiltinItemRendererRegistry.INSTANCE.register(GCBlocks.ROCKET_PART_TANK.asItem(), ModularRocketPartItemRenderer.INSTANCE);
        BuiltinItemRendererRegistry.INSTANCE.register(GCBlocks.ROCKET_PART_ADAPTER.asItem(), ModularRocketPartItemRenderer.INSTANCE);
        BuiltinItemRendererRegistry.INSTANCE.register(GCBlocks.ROCKET_PART_PAYLOAD.asItem(), ModularRocketPartItemRenderer.INSTANCE);
        BuiltinItemRendererRegistry.INSTANCE.register(GCBlocks.ROCKET_PART_UTILITY.asItem(), ModularRocketPartItemRenderer.INSTANCE);
        BuiltinItemRendererRegistry.INSTANCE.register(GCItems.AEROSPACE_MANUAL, dev.galacticraft.mod.client.render.item.AerospaceTabletItemRenderer.INSTANCE);
        BuiltinItemRendererRegistry.INSTANCE.register(GCItems.MULTIBLOCK_PREVIEW, dev.galacticraft.mod.client.render.item.IndustrialMultiblockPreviewItemRenderer.INSTANCE);

        InventoryTabRegistry.INSTANCE.register(GCItems.OXYGEN_MASK.getDefaultInstance(), () -> ClientPlayNetworking.send(new OpenGcInventoryPayload()), GCPlayerInventoryMenu.class);
        InventoryTabRegistry.INSTANCE.register(GCBlocks.ROCKET_PART_COMMAND.asItem().getDefaultInstance(), () -> ClientPlayNetworking.send(new OpenRocketPayload()), player -> player.getVehicle() instanceof ModularRocketFlightEntity, RocketCargoMenu.class);

        GCRenderTypes.init();
        ModelLoadingPlugin.register(GCModelLoader.INSTANCE);
        WorldRenderEvents.AFTER_TRANSLUCENT.register(dev.galacticraft.mod.client.render.RoomBreachHighlightRenderer::render);
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                dev.galacticraft.mod.client.environment.ClientRoomAtmosphereState.clear());

        TooltipComponentCallback.EVENT.register(data -> {
            if (data instanceof CannedFoodTooltip canned) {
                return new ClientCannedFoodTooltip(canned);
            }
            return null;
        });

        Constant.LOGGER.info("Client initialization complete. (Took {}ms.)", System.currentTimeMillis() - startInitTime);
    }

    /**
     * Called after GL render context has been created
     * should be safe to do general initialization here.
     */
    public static void init() {
        var helper = ResourceManagerHelper.get(PackType.CLIENT_RESOURCES);
        helper.registerReloadListener(RocketTextureManager.INSTANCE);
        helper.registerReloadListener(GCModelLoader.INSTANCE);
        helper.registerReloadListener(GCResourceReloadListener.INSTANCE);
        helper.registerReloadListener(PlatformModelLoader.INSTANCE);
        helper.registerReloadListener(RocketPartModelCache.INSTANCE);
        helper.registerReloadListener(AstroSkyEngine.INSTANCE);
        helper.registerReloadListener(dev.galacticraft.mod.client.render.block.entity.machine.GCMachineAnimRegistry.INSTANCE);
        helper.registerReloadListener(dev.galacticraft.mod.manual.ManualManager.INSTANCE.createClientReloader());

        GCModelLoader.registerModelType(UnbakedObjModel.TYPE);

        GCDimensionEffects.register();
    }

    @SuppressWarnings("unchecked")
    private static void registerFeatureRenderers() {
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, entityRenderer, registrationHelper, context) -> {
            if (entityType == EntityType.PLAYER) {
                var playerRenderer = (RenderLayerParent<Player, EntityModel<Player>>) entityRenderer;
                registrationHelper.register(new OxygenMaskRenderLayer<>(playerRenderer));
                registrationHelper.register(new OxygenTanksRenderLayer<>(playerRenderer));
                registrationHelper.register(new ParrotOxygenGearRenderLayer<>(playerRenderer));
            } else if (entityType == EntityType.WOLF) {
                var wolfRenderer = (RenderLayerParent<Wolf, EntityModel<Wolf>>) entityRenderer;
                registrationHelper.register(new PetOxygenMaskRenderLayer<>(wolfRenderer));
                registrationHelper.register(new PetOxygenTanksRenderLayer<>(wolfRenderer));
            } else if (entityType == EntityType.CAT) {
                var catRenderer = (RenderLayerParent<Cat, EntityModel<Cat>>) entityRenderer;
                registrationHelper.register(new PetOxygenMaskRenderLayer<>(catRenderer));
                registrationHelper.register(new PetOxygenTanksRenderLayer<>(catRenderer));
            } else if (entityType == EntityType.PARROT) {
                var parrotRenderer = (RenderLayerParent<Parrot, EntityModel<Parrot>>) entityRenderer;
                registrationHelper.register(new ParrotOxygenGearRenderLayer<>(parrotRenderer));
            }
        });
    }
}
