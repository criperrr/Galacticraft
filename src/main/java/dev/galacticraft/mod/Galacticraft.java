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

import dev.galacticraft.mod.api.config.Config;
import dev.galacticraft.mod.attachments.GCAttachments;
import dev.galacticraft.mod.command.GCCommands;
import dev.galacticraft.mod.config.ConfigImpl;
import dev.galacticraft.mod.content.*;
import dev.galacticraft.mod.content.advancements.GCTriggers;
import dev.galacticraft.mod.content.advancements.critereon.GCItemSubPredicates;
import dev.galacticraft.mod.content.entity.data.GCEntityDataSerializers;
import dev.galacticraft.mod.content.item.GCCreativeModeTabs;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.data.OxygenBlockDataManager;
import dev.galacticraft.mod.events.GCCauldronInteraction;
import dev.galacticraft.mod.events.GCEventHandlers;
import dev.galacticraft.mod.events.GCExtinguishable;
import dev.galacticraft.mod.events.GCSulfuricAcidHandlers;
import dev.galacticraft.mod.lookup.GCApiLookupProviders;
import dev.galacticraft.mod.machine.GCMachineStatuses;
import dev.galacticraft.mod.misc.cape.CapeRegistry;
import dev.galacticraft.mod.misc.cape.CapesLoader;
import dev.galacticraft.mod.network.GCPackets;
import dev.galacticraft.mod.network.GCServerPacketReceivers;
import dev.galacticraft.mod.particle.GCParticleTypes;
import dev.galacticraft.mod.recipe.GCRecipes;
import dev.galacticraft.mod.screen.GCMenuTypes;
import dev.galacticraft.mod.tag.*;
import dev.galacticraft.mod.village.GCVillagerProfessions;
import dev.galacticraft.mod.village.MoonVillagerTypes;
import dev.galacticraft.mod.world.biome.source.GCMultiNoiseBiomeSourceParameterLists;
import dev.galacticraft.mod.world.gen.carver.GCCarvers;
import dev.galacticraft.mod.world.gen.density.GCDensityFunctionTypes;
import dev.galacticraft.mod.world.gen.feature.GCFeatures;
import dev.galacticraft.mod.world.gen.feature.GCOrePlacedFeatures;
import dev.galacticraft.mod.world.gen.feature.GCPlacedFeatures;
import dev.galacticraft.mod.world.gen.surfacerule.CallistoSurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.DeimosSurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.EnceladusSurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.EuropaSurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.GanymedeSurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.IoSurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.JupiterSurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.MarsSurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.MercurySurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.MoonSurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.NeptuneSurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.OberonSurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.PhobosSurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.SaturnSurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.TitanSurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.TitaniaSurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.TritonSurfaceRules;
import dev.galacticraft.mod.world.gen.surfacerule.UranusSurfaceRules;
import dev.galacticraft.mod.world.poi.GCPointOfInterestTypes;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.packs.PackType;

public class Galacticraft implements ModInitializer {
    public static final Config CONFIG = new ConfigImpl(FabricLoader.getInstance().getConfigDir().resolve("galacticraft.json").toFile());

    @Override
    public void onInitialize() {
        long startInitTime = System.currentTimeMillis();
        Constant.LOGGER.info("Starting initialization.");
        GCChunkGenerator.register();
        GCBiomeTags.register();
        GCBlockTags.register();
        GCDamageTypeTags.register();
        GCDimensionTypeTags.register();
        GCEntityTypeTags.register();
        GCFluidTags.register();
        GCItemTags.register();
        dev.galacticraft.api.component.GCDataComponents.init();
        GCFluids.register();
        GCBlocks.register();
        GCFluids.registerFluidVariantAttributes(); // Must be called after GCBlocks.register() so that grates can work
        GCItems.register();
        dev.galacticraft.mod.wear.MachineMaintenanceRegistry.init();
        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register(dev.galacticraft.mod.wear.MachineMaintenanceHandler::onUseBlock);
        GCItemSubPredicates.init();
        GCTriggers.register();
        GCCreativeModeTabs.register();
        GCApiLookupProviders.register();
        dev.galacticraft.mod.disaster.DisasterGameRules.init();
        dev.galacticraft.mod.disaster.MeteorDeflectorRegistry.init();
        dev.galacticraft.mod.disaster.PlatformDefenseRegistry.init();
        GCRecipes.register();
        GCEntityDataSerializers.register();
        GCEntityTypes.register();
        GCAttachments.init();
        dev.galacticraft.mod.gravity.GravityFieldManager.init();
        dev.galacticraft.mod.content.station.OrbitalArrivalHandler.init();
        dev.galacticraft.mod.content.entity.orbital.EvaRcsPropulsionProvider.register();
        GCFeatures.register();
        GCOrePlacedFeatures.register();
        GCPlacedFeatures.register();
        GCCarvers.register();
        GCDensityFunctionTypes.register();
        MoonSurfaceRules.register();
        MarsSurfaceRules.register();
        MercurySurfaceRules.register();
        JupiterSurfaceRules.register();
        SaturnSurfaceRules.register();
        UranusSurfaceRules.register();
        NeptuneSurfaceRules.register();
        PhobosSurfaceRules.register();
        DeimosSurfaceRules.register();
        IoSurfaceRules.register();
        EuropaSurfaceRules.register();
        GanymedeSurfaceRules.register();
        CallistoSurfaceRules.register();
        TitanSurfaceRules.register();
        EnceladusSurfaceRules.register();
        TitaniaSurfaceRules.register();
        OberonSurfaceRules.register();
        TritonSurfaceRules.register();
        GCMultiNoiseBiomeSourceParameterLists.register();
        GCAccessorySlots.register();
        GCMenuTypes.register();
        GCParticleTypes.register();
        GCCommands.register();
        GCLightSources.register();
        GCPackets.register();
        GCServerPacketReceivers.register();
        GCSounds.register();
        GCPointOfInterestTypes.register();
        MoonVillagerTypes.register();
        GCVillagerProfessions.register();
        GCMachineStatuses.register();
        GCSolarPanelStates.register();
        GCTeleporterTypes.register();
        GCStats.register();
        GCCelestialHandlers.register();
        CapeRegistry.bootstrap();
        CapesLoader.loadAsync();
        GCEventHandlers.init();
        dev.galacticraft.api.atmosphere.RoomBlockChangeHook.setListener((lvl, pos, oldState, newState) -> {
            if (!lvl.isClientSide) {
                lvl.galacticraft$getSealerManager().onBlockChanged(pos, oldState, newState);
            }
        });
        dev.galacticraft.api.atmosphere.AtmosphereQuery.setProvider((lvl, pos) -> {
            dev.galacticraft.mod.atmosphere.RoomRegistry reg = lvl.galacticraft$getSealerManager().getRoomRegistry();
            if (reg == null) {
                return java.util.Optional.empty();
            }
            dev.galacticraft.mod.atmosphere.RoomRecord room = reg.getRoomAt(pos);
            return room != null ? java.util.Optional.of(dev.galacticraft.mod.atmosphere.RoomRegistry.toSnapshot(room)) : java.util.Optional.empty();
        });
        dev.galacticraft.api.environment.EnvironmentSubject.Holder.setEvaluator(
                dev.galacticraft.mod.environment.PlayerEnvironmentManager::evaluateEntity
        );
        dev.galacticraft.api.disaster.DisasterQuery.setProvider(
                dev.galacticraft.mod.disaster.PlanetaryDisasterManager.QUERY_PROVIDER
        );
        dev.galacticraft.api.logistics.LaunchQuery.setProvider(new dev.galacticraft.api.logistics.LaunchQuery.Provider() {
            @Override
            public java.util.List<dev.galacticraft.api.logistics.LaunchQuery.PadInfo> listPads(net.minecraft.server.MinecraftServer server) {
                return dev.galacticraft.mod.world.data.LaunchFrequencySavedData.get(server).allRegistrations().stream()
                        .map(reg -> new dev.galacticraft.api.logistics.LaunchQuery.PadInfo(
                                reg.frequency(), reg.pos(), reg.displayName(), reg.landingPadOnly()))
                        .toList();
            }

            @Override
            public java.util.Optional<dev.galacticraft.api.logistics.LaunchQuery.PadInfo> findPad(net.minecraft.server.MinecraftServer server, int frequency) {
                var reg = dev.galacticraft.mod.world.data.LaunchFrequencySavedData.get(server).resolveRegistration(frequency);
                return reg != null
                        ? java.util.Optional.of(new dev.galacticraft.api.logistics.LaunchQuery.PadInfo(
                                reg.frequency(), reg.pos(), reg.displayName(), reg.landingPadOnly()))
                        : java.util.Optional.empty();
            }

            @Override
            public boolean requestDispatch(net.minecraft.server.level.ServerLevel sourceLevel, int sourceFrequency, int destinationFrequency) {
                if (dev.galacticraft.mod.disaster.PlanetaryDisasterManager.isLaunchBlockedByDisaster(sourceLevel)) {
                    return false;
                }
                if (sourceFrequency <= 0 || destinationFrequency <= 0 || sourceFrequency == destinationFrequency) {
                    return false;
                }
                var reg = dev.galacticraft.mod.world.data.LaunchFrequencySavedData.get(sourceLevel.getServer()).resolveRegistration(sourceFrequency);
                if (reg == null || !reg.pos().dimension().equals(sourceLevel.dimension()) || !sourceLevel.isLoaded(reg.pos().pos())) {
                    return false;
                }
                var be = sourceLevel.getBlockEntity(reg.pos().pos());
                if (be instanceof dev.galacticraft.mod.content.block.entity.machine.LaunchControllerBlockEntity ctrl) {
                    ctrl.setDestinationFrequency(destinationFrequency);
                    return ctrl.triggerManualAutonomousLaunch(sourceLevel);
                }
                if (be instanceof dev.galacticraft.mod.content.block.entity.ModularPadHost host && host.isPadFormed()) {
                    return host.startAutonomousLaunchSequence(sourceFrequency, destinationFrequency, host.getHostBlockPos());
                }
                return false;
            }
        });
        net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents.TAGS_LOADED.register((registries, client) ->
                dev.galacticraft.mod.atmosphere.AirtightFaceHelper.clearCache());
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents.CHUNK_UNLOAD.register((serverLevel, chunk) ->
                serverLevel.galacticraft$getSealerManager().onChunkUnload(chunk.getPos()));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents.CHUNK_LOAD.register((serverLevel, chunk) ->
                serverLevel.galacticraft$getSealerManager().onChunkLoad(chunk.getPos()));
        dev.galacticraft.mod.content.vehicle.mining.AsteroidDepletionCarver.register();
        dev.galacticraft.mod.content.vehicle.mining.AstroMinerSimulationManager.register();
        GCCauldronInteraction.init();
        GCExtinguishable.register();
        GCSulfuricAcidHandlers.register();
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(OxygenBlockDataManager.INSTANCE);
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(dev.galacticraft.mod.alloy.AlloyDataManager.INSTANCE);
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(dev.galacticraft.mod.research.ResearchTreeDataManager.INSTANCE);
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(dev.galacticraft.mod.manual.ManualManager.INSTANCE);
        Constant.LOGGER.info("Initialization complete. (Took {}ms).", System.currentTimeMillis() - startInitTime);
    }
}
