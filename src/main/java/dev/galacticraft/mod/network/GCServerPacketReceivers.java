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

import dev.galacticraft.impl.network.c2s.C2SPayload;
import dev.galacticraft.mod.network.c2s.*;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Handles server-bound (C2S) packets.
 */
public class GCServerPacketReceivers {
    public static void register() {
        registerPacket(ControlEntityPayload.TYPE);
        registerPacket(EjectCanPayload.TYPE);
        registerPacket(OpenGcInventoryPayload.TYPE);
        registerPacket(OpenPetInventoryPayload.TYPE);
        registerPacket(OpenRocketPayload.TYPE);
        registerPacket(OxygenDetectorControlPayload.TYPE);
        registerPacket(PlanetTeleportPayload.TYPE);
        registerPacket(SatelliteCreationPayload.TYPE);
        registerPacket(SatelliteUpdatePayload.TYPE);
        registerPacket(CapeSelectionPayload.TYPE);
        registerPacket(CreativeGcTransferItemPayload.TYPE);
        registerPacket(HangarTerminalActionPayload.TYPE);
        registerPacket(RenameHangarTerminalPayload.TYPE);
        registerPacket(BuildRocketFromInventoryPayload.TYPE);
        registerPacket(AttachRadialBoosterPayload.TYPE);
        registerPacket(EditRocketCorePayload.TYPE);
        registerPacket(ModularRocketControlPayload.TYPE);
        registerPacket(RequestActiveUnmannedRocketsPayload.TYPE);
        registerPacket(ModularRocketRemoteLinkPayload.TYPE);
        registerPacket(DispatchUnmannedRocketPayload.TYPE);
        registerPacket(UpdateLaunchControllerPayload.TYPE);
        registerPacket(LandingPadTerminalActionPayload.TYPE);
        registerPacket(VehiclePadTerminalActionPayload.TYPE);
        registerPacket(SelectPartBuilderConfigPayload.TYPE);
        registerPacket(ResearchTerminalActionPayload.TYPE);
        registerPacket(ResearchMachineActionPayload.TYPE);
        registerPacket(ObservatoryCapturePayload.TYPE);
        registerPacket(UpdateManualStatePayload.TYPE);
        registerPacket(CraftVehiclePartPayload.TYPE);
        registerPacket(dev.galacticraft.mod.network.c2s.AstroMinerBaseActionPayload.TYPE);
        registerPacket(dev.galacticraft.mod.network.c2s.DeployRocketPayloadPayload.TYPE);
        registerPacket(VehicleControlActionPayload.TYPE);
        registerPacket(DroneRemoteControlPayload.TYPE);
        registerPacket(VehicleAiConfigPayload.TYPE);
        registerPacket(GravityNormalizerConfigPayload.TYPE);
        registerPacket(StationControllerActionPayload.TYPE);
        registerPacket(BeamReceiverConfigPayload.TYPE);
        registerPacket(SelectDifficultyPayload.TYPE);
        registerPacket(ToggleVisorPayload.TYPE);
        registerPacket(SwapMachinePartPayload.TYPE);
        registerPacket(DumpMachineTankPayload.TYPE);
        registerPacket(RcsThrustPayload.TYPE);
        registerPacket(SensorMachineTelemetryProbePayload.TYPE);
        registerPacket(FlightOpsActionPayload.TYPE);
        registerPacket(SelectElevatorFloorPayload.TYPE);
        registerPacket(UpdatePlatformLightingPayload.TYPE);
        registerPacket(InstantBuildMultiblockPayload.TYPE);
        registerPacket(ArcFurnaceControlPayload.TYPE);
        registerPacket(IndustrialMachineControlPayload.TYPE);
    }

    public static <P extends C2SPayload> void registerPacket(CustomPacketPayload.Type<P> type) {
        ServerPlayNetworking.registerGlobalReceiver(type, C2SPayload::handle);
    }
}
