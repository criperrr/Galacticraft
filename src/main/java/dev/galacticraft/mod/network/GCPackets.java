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

package dev.galacticraft.mod.network;

import dev.galacticraft.mod.network.c2s.*;
import dev.galacticraft.mod.network.s2c.*;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

public class GCPackets {
    public static void register() {
        PayloadTypeRegistry.playS2C().register(FootprintPacket.TYPE, FootprintPacket.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(FootprintRemovedPacket.TYPE, FootprintRemovedPacket.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(OpenCelestialScreenPayload.TYPE, OpenCelestialScreenPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(ResetPerspectivePacket.TYPE, ResetPerspectivePacket.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(CapeAssignmentsPacket.TYPE, CapeAssignmentsPacket.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(SyncResearchProgressPayload.TYPE, SyncResearchProgressPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(SyncActiveUnmannedRocketsPayload.TYPE, SyncActiveUnmannedRocketsPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(StartRocketRemotePayload.TYPE, StartRocketRemotePayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(OpenUnmannedCelestialScreenPayload.TYPE, OpenUnmannedCelestialScreenPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(SyncLaunchDestinationsPayload.TYPE, SyncLaunchDestinationsPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(GravityFieldsSyncPayload.TYPE, GravityFieldsSyncPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(StationControllerSyncPayload.TYPE, StationControllerSyncPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(SyncDifficultyPayload.TYPE, SyncDifficultyPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(PlayerEnvironmentSyncPayload.TYPE, PlayerEnvironmentSyncPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(SensorMachineTelemetrySyncPayload.TYPE, SensorMachineTelemetrySyncPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(RoomStateSyncPayload.TYPE, RoomStateSyncPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(RoomBreachHighlightPayload.TYPE, RoomBreachHighlightPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(DisasterSyncPayload.TYPE, DisasterSyncPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(DisasterEventVfxPayload.TYPE, DisasterEventVfxPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(FlightOpsSnapshotPayload.TYPE, FlightOpsSnapshotPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(OpenElevatorSelectorPayload.TYPE, OpenElevatorSelectorPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(OpenPlatformLightingPanelPayload.TYPE, OpenPlatformLightingPanelPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(SubZoneActionS2CPayload.TYPE, SubZoneActionS2CPayload.STREAM_CODEC);

        PayloadTypeRegistry.playC2S().register(ControlEntityPayload.TYPE, ControlEntityPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(EjectCanPayload.TYPE, EjectCanPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(OpenGcInventoryPayload.TYPE, OpenGcInventoryPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(OpenPetInventoryPayload.TYPE, OpenPetInventoryPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(OpenRocketPayload.TYPE, OpenRocketPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(OxygenDetectorControlPayload.TYPE, OxygenDetectorControlPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(PlanetTeleportPayload.TYPE, PlanetTeleportPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(SatelliteCreationPayload.TYPE, SatelliteCreationPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(SatelliteUpdatePayload.TYPE, SatelliteUpdatePayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(CapeSelectionPayload.TYPE, CapeSelectionPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(CreativeGcTransferItemPayload.TYPE, CreativeGcTransferItemPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(HangarTerminalActionPayload.TYPE, HangarTerminalActionPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(RenameHangarTerminalPayload.TYPE, RenameHangarTerminalPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(BuildRocketFromInventoryPayload.TYPE, BuildRocketFromInventoryPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(AttachRadialBoosterPayload.TYPE, AttachRadialBoosterPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(EditRocketCorePayload.TYPE, EditRocketCorePayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(ModularRocketControlPayload.TYPE, ModularRocketControlPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(RequestActiveUnmannedRocketsPayload.TYPE, RequestActiveUnmannedRocketsPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(ModularRocketRemoteLinkPayload.TYPE, ModularRocketRemoteLinkPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(DispatchUnmannedRocketPayload.TYPE, DispatchUnmannedRocketPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(UpdateLaunchControllerPayload.TYPE, UpdateLaunchControllerPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(LandingPadTerminalActionPayload.TYPE, LandingPadTerminalActionPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(VehiclePadTerminalActionPayload.TYPE, VehiclePadTerminalActionPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(SelectPartBuilderConfigPayload.TYPE, SelectPartBuilderConfigPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(ResearchTerminalActionPayload.TYPE, ResearchTerminalActionPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(ResearchMachineActionPayload.TYPE, ResearchMachineActionPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(ObservatoryCapturePayload.TYPE, ObservatoryCapturePayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(UpdateManualStatePayload.TYPE, UpdateManualStatePayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(CraftVehiclePartPayload.TYPE, CraftVehiclePartPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(dev.galacticraft.mod.network.c2s.AstroMinerBaseActionPayload.TYPE, dev.galacticraft.mod.network.c2s.AstroMinerBaseActionPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(dev.galacticraft.mod.network.c2s.DeployRocketPayloadPayload.TYPE, dev.galacticraft.mod.network.c2s.DeployRocketPayloadPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(VehicleControlActionPayload.TYPE, VehicleControlActionPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(DroneRemoteControlPayload.TYPE, DroneRemoteControlPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(VehicleAiConfigPayload.TYPE, VehicleAiConfigPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(GravityNormalizerConfigPayload.TYPE, GravityNormalizerConfigPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(StationControllerActionPayload.TYPE, StationControllerActionPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(BeamReceiverConfigPayload.TYPE, BeamReceiverConfigPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(SelectDifficultyPayload.TYPE, SelectDifficultyPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(ToggleVisorPayload.TYPE, ToggleVisorPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(SwapMachinePartPayload.TYPE, SwapMachinePartPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(DumpMachineTankPayload.TYPE, DumpMachineTankPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(RcsThrustPayload.TYPE, RcsThrustPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(SensorMachineTelemetryProbePayload.TYPE, SensorMachineTelemetryProbePayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(FlightOpsActionPayload.TYPE, FlightOpsActionPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(SelectElevatorFloorPayload.TYPE, SelectElevatorFloorPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(UpdatePlatformLightingPayload.TYPE, UpdatePlatformLightingPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(InstantBuildMultiblockPayload.TYPE, InstantBuildMultiblockPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(ArcFurnaceControlPayload.TYPE, ArcFurnaceControlPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(IndustrialMachineControlPayload.TYPE, IndustrialMachineControlPayload.STREAM_CODEC);
    }
}
