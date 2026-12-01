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

package dev.galacticraft.mod.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.galacticraft.api.vehicle.HardpointType;
import dev.galacticraft.api.vehicle.VehicleAnimState;
import dev.galacticraft.api.vehicle.VehicleChassisDefinition;
import dev.galacticraft.api.vehicle.VehicleConfiguration;
import dev.galacticraft.api.vehicle.VehicleHardpoint;
import dev.galacticraft.api.vehicle.VehiclePartDefinition;
import dev.galacticraft.api.vehicle.VehicleRegistry;
import dev.galacticraft.api.vehicle.VehicleSizeClass;
import dev.galacticraft.api.vehicle.ai.VehicleAiState;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.client.render.vehicle.ClientDroneRemoteController;
import dev.galacticraft.mod.client.render.vehicle.ObjMeshModel;
import dev.galacticraft.mod.client.render.vehicle.ObjModelLoader;
import dev.galacticraft.mod.client.render.vehicle.VehicleAnimationBinding;
import dev.galacticraft.mod.client.render.vehicle.VehicleInstrumentRenderer;
import dev.galacticraft.mod.content.entity.vehicle.ModularVehicleEntity;
import dev.galacticraft.mod.content.item.VehiclePartItem;
import dev.galacticraft.mod.content.item.VehicleWrenchItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;

import java.util.Map;

/**
 * Immersive-Vehicles-inspired Wavefront {@code .obj} modular vehicle renderer (Sodium/Iris-safe):
 * <ul>
 *   <li>Loads real {@code .obj} meshes with named sub-object groups ({@code body}, {@code steering_wheel},
 *       {@code door_left}, {@code door_right}, {@code rear_ramp}, {@code headlights}, {@code taillights}, {@code glass}).</li>
 *   <li>Drives named groups with live variable-bound {@link VehicleAnimationBinding}s.</li>
 *   <li>Renders layered 128x128 analog/digital dial gauges via {@link VehicleInstrumentRenderer}.</li>
 *   <li>Highlights the exact 3D-raycasted {@link VehicleHardpoint} when installing parts or using the Wrench.</li>
 * </ul>
 */
public class ModularVehicleRenderer extends EntityRenderer<ModularVehicleEntity> {
    private static final ResourceLocation ATLAS_TEX = Constant.id("textures/entity/modular_vehicle_atlas.png");
    private static final ResourceLocation ROTOR_BLUR_TEX = Constant.id("textures/entity/rotor_blur_disc.png");
    private static final ResourceLocation MODEL_APOLLO_LRV = Constant.id("models/vehicle/apollo_lrv.obj");
    private static final ResourceLocation MODEL_NASA_SEV = Constant.id("models/vehicle/nasa_sev.obj");
    private static final ResourceLocation MODEL_MARS_HABITAT = Constant.id("models/vehicle/mars_habitat_6x6.obj");
    private static final ResourceLocation MODEL_LUNAR_WHEEL = Constant.id("models/vehicle/lunar_wheel.obj");
    private static final ResourceLocation MODEL_MICRO_DRONE = Constant.id("models/vehicle/micro_drone.obj");
    private static final ResourceLocation MODEL_LIGHT_HELICOPTER = Constant.id("models/vehicle/light_helicopter.obj");
    private static final ResourceLocation MODEL_HEAVY_VTOL = Constant.id("models/vehicle/heavy_vtol.obj");
    private static final ResourceLocation MODEL_ROTOR_BLADES = Constant.id("models/vehicle/rotor_blades.obj");
    private static final ResourceLocation MODEL_VTOL_THRUSTER = Constant.id("models/vehicle/vtol_thruster.obj");
    private static final ResourceLocation MODEL_LIGHT_AIRPLANE = Constant.id("models/vehicle/light_airplane.obj");
    private static final ResourceLocation MODEL_CARGO_AIRPLANE = Constant.id("models/vehicle/cargo_airplane.obj");
    private static final ResourceLocation MODEL_AIRPLANE_WING = Constant.id("models/vehicle/airplane_wing.obj");
    private static final ResourceLocation MODEL_ELECTRIC_PROPELLER = Constant.id("models/vehicle/electric_propeller.obj");
    private static final ResourceLocation MODEL_RETRACTABLE_GEAR = Constant.id("models/vehicle/retractable_landing_gear.obj");

    // MTS-style animation bindings per chassis
    private static final VehicleAnimationBinding STEER_LRV = new VehicleAnimationBinding("steering_wheel", VehicleAnimationBinding.Type.ROTATION, 0.0F, 1.06F, 0.36F, 0.0F, 0.0F, 1.0F, 3.2F);
    private static final VehicleAnimationBinding STEER_SEV = new VehicleAnimationBinding("steering_wheel", VehicleAnimationBinding.Type.ROTATION, -0.52F, 1.42F, 1.12F, 0.0F, 0.0F, 1.0F, 3.2F);
    private static final VehicleAnimationBinding STEER_MARS = new VehicleAnimationBinding("steering_wheel", VehicleAnimationBinding.Type.ROTATION, -0.76F, 2.28F, 2.86F, 0.0F, 0.0F, 1.0F, 3.2F);
    private static final VehicleAnimationBinding STEER_LIGHT_PLANE = new VehicleAnimationBinding("steering_wheel", VehicleAnimationBinding.Type.ROTATION, -0.40F, 1.40F, 1.24F, 0.0F, 0.0F, 1.0F, 1.4F);
    private static final VehicleAnimationBinding STEER_CARGO_PLANE = new VehicleAnimationBinding("steering_wheel", VehicleAnimationBinding.Type.ROTATION, -0.66F, 1.96F, 4.20F, 0.0F, 0.0F, 1.0F, 1.4F);
    private static final VehicleAnimationBinding DOOR_LEFT_SEV = new VehicleAnimationBinding("door_left", VehicleAnimationBinding.Type.ROTATION, -1.18F, 1.42F, 1.16F, 0.0F, 1.0F, 0.0F, 55.0F);
    private static final VehicleAnimationBinding DOOR_RIGHT_SEV = new VehicleAnimationBinding("door_right", VehicleAnimationBinding.Type.ROTATION, 1.18F, 1.42F, 1.16F, 0.0F, 1.0F, 0.0F, -55.0F);
    private static final VehicleAnimationBinding DOOR_LEFT_HELI = new VehicleAnimationBinding("door_left", VehicleAnimationBinding.Type.ROTATION, -1.02F, 1.15F, 1.16F, 0.0F, 1.0F, 0.0F, 55.0F);
    private static final VehicleAnimationBinding DOOR_RIGHT_HELI = new VehicleAnimationBinding("door_right", VehicleAnimationBinding.Type.ROTATION, 1.02F, 1.15F, 1.16F, 0.0F, 1.0F, 0.0F, -55.0F);
    private static final VehicleAnimationBinding DOOR_LEFT_PLANE = new VehicleAnimationBinding("door_left", VehicleAnimationBinding.Type.ROTATION, -0.98F, 1.48F, 0.80F, 0.0F, 1.0F, 0.0F, 55.0F);
    private static final VehicleAnimationBinding DOOR_RIGHT_PLANE = new VehicleAnimationBinding("door_right", VehicleAnimationBinding.Type.ROTATION, 0.98F, 1.48F, 0.80F, 0.0F, 1.0F, 0.0F, -55.0F);
    private static final VehicleAnimationBinding RAMP_MARS = new VehicleAnimationBinding("rear_ramp", VehicleAnimationBinding.Type.ROTATION, 0.0F, 1.48F, -4.05F, 1.0F, 0.0F, 0.0F, -82.0F);
    private static final VehicleAnimationBinding RAMP_VTOL = new VehicleAnimationBinding("rear_ramp", VehicleAnimationBinding.Type.ROTATION, 0.0F, 0.78F, -2.68F, 1.0F, 0.0F, 0.0F, -80.0F);
    private static final VehicleAnimationBinding RAMP_CARGO_PLANE = new VehicleAnimationBinding("rear_ramp", VehicleAnimationBinding.Type.ROTATION, 0.0F, 1.04F, -4.25F, 1.0F, 0.0F, 0.0F, -65.0F);
    private static final VehicleAnimationBinding ELEVATOR_LIGHT_PLANE = new VehicleAnimationBinding("elevator", VehicleAnimationBinding.Type.ROTATION, 0.0F, 1.72F, -5.05F, 1.0F, 0.0F, 0.0F, 24.0F);
    private static final VehicleAnimationBinding ELEVATOR_CARGO_PLANE = new VehicleAnimationBinding("elevator", VehicleAnimationBinding.Type.ROTATION, 0.0F, 3.65F, -8.85F, 1.0F, 0.0F, 0.0F, 24.0F);
    private static final VehicleAnimationBinding RUDDER_LIGHT_PLANE = new VehicleAnimationBinding("rudder", VehicleAnimationBinding.Type.ROTATION, 0.0F, 2.60F, -5.18F, 0.0F, 1.0F, 0.0F, 26.0F);
    private static final VehicleAnimationBinding RUDDER_CARGO_PLANE = new VehicleAnimationBinding("rudder", VehicleAnimationBinding.Type.ROTATION, 0.0F, 4.95F, -8.98F, 0.0F, 1.0F, 0.0F, 26.0F);

    public ModularVehicleRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 1.4F;
    }

    @Override
    public void render(ModularVehicleEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        if (ClientDroneRemoteController.isFirstPersonFpvFor(entity)) {
            return; // Hide drone body from its own 1st-person FPV nose lens so view is 100% unobstructed
        }

        VehicleConfiguration cfg = entity.getConfiguration();
        VehicleChassisDefinition chassis = entity.getChassisDefinition();
        VehicleSizeClass size = chassis.sizeClass();
        this.shadowRadius = entity.isFixedWing()
                ? (size == VehicleSizeClass.LARGE ? 5.2F : 3.2F)
                : ((VehicleRegistry.CHASSIS_HEAVY_HAULER.equals(chassis.id())
                || VehicleRegistry.CHASSIS_ROCKET_TRANSPORTER.equals(chassis.id())) ? 3.8F
                : (size == VehicleSizeClass.LARGE ? 2.8F : (size == VehicleSizeClass.MEDIUM ? 1.9F : 1.40F)));

        poseStack.pushPose();
        float yaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
        poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));

        boolean isRotorcraft = entity.isRotorcraft();
        boolean isFixedWing = entity.isFixedWing();
        if (isRotorcraft || isFixedWing) {
            float pivotY = size == VehicleSizeClass.LARGE ? 1.55F : (size == VehicleSizeClass.MEDIUM ? 1.25F : 0.45F);
            poseStack.translate(0.0F, pivotY, 0.0F);
            poseStack.mulPose(Axis.XP.rotationDegrees(entity.clientPitch));
            // Local +Z is nose forward and -X is pilot right: +Z rotation banks right wing (-X) down!
            poseStack.mulPose(Axis.ZP.rotationDegrees(isFixedWing ? entity.clientRoll : -entity.clientRoll));
            poseStack.translate(0.0F, -pivotY, 0.0F);
        } else if (Math.abs(entity.clientPitch) > 0.25F || Math.abs(entity.clientRoll) > 0.25F) {
            poseStack.translate(0.0F, 0.45F, 0.0F);
            poseStack.mulPose(Axis.XP.rotationDegrees(entity.clientPitch));
            poseStack.mulPose(Axis.ZP.rotationDegrees(entity.clientRoll));
            poseStack.translate(0.0F, -0.45F, 0.0F);
        }

        ResourceLocation chassisId = chassis.id();
        boolean isTransporter = entity.isRocketTransporter();
        ResourceLocation modelLoc = resolveChassisModel(chassisId, size);
        ObjMeshModel chassisModel = ObjModelLoader.getOrLoad(modelLoc);
        VertexConsumer opaque = bufferSource.getBuffer(RenderType.entityCutoutNoCull(ATLAS_TEX));

        float steer = entity.getSteeringAngle();
        float doorOpen = entity.clientDoorProgress;
        float gearProgress = entity.clientGearProgress;
        boolean headlights = entity.areHeadlightsOn();
        boolean isLightHeli = VehicleRegistry.CHASSIS_LIGHT_HELICOPTER.equals(chassisId);
        boolean isHeavyVtol = VehicleRegistry.CHASSIS_HEAVY_VTOL.equals(chassisId);
        boolean isLightPlane = VehicleRegistry.CHASSIS_LIGHT_AIRPLANE.equals(chassisId);
        boolean isCargoPlane = VehicleRegistry.CHASSIS_CARGO_AIRPLANE.equals(chassisId);

        // 1. Render chassis hull (dedicated heavy tracked TEL for Rocket Transporter, or Wavefront .obj)
        if (isTransporter) {
            renderRocketTransporterChassis(poseStack, opaque, headlights, packedLight);
        } else {
            for (Map.Entry<String, ObjMeshModel.Group> entry : chassisModel.groups().entrySet()) {
            String name = entry.getKey();
            if ("glass".equals(name) || "door_left_glass".equals(name) || "door_right_glass".equals(name)) {
                continue; // Drawn in translucent pass after interior & instruments
            }
            poseStack.pushPose();
            if ("steering_wheel".equals(name)) {
                VehicleAnimationBinding bind;
                if (isLightPlane) {
                    bind = STEER_LIGHT_PLANE;
                } else if (isCargoPlane) {
                    bind = STEER_CARGO_PLANE;
                } else {
                    bind = switch (size) {
                        case SMALL -> STEER_LRV;
                        case MEDIUM -> STEER_SEV;
                        case LARGE -> STEER_MARS;
                    };
                }
                bind.apply(poseStack, steer);
            } else if ("door_left".equals(name)) {
                (isLightPlane ? DOOR_LEFT_PLANE : (isLightHeli ? DOOR_LEFT_HELI : DOOR_LEFT_SEV)).apply(poseStack, doorOpen);
            } else if ("door_right".equals(name)) {
                (isLightPlane ? DOOR_RIGHT_PLANE : (isLightHeli ? DOOR_RIGHT_HELI : DOOR_RIGHT_SEV)).apply(poseStack, doorOpen);
            } else if ("rear_ramp".equals(name)) {
                (isCargoPlane ? RAMP_CARGO_PLANE : (isHeavyVtol ? RAMP_VTOL : RAMP_MARS)).apply(poseStack, doorOpen);
            } else if ("elevator".equals(name)) {
                (isCargoPlane ? ELEVATOR_CARGO_PLANE : ELEVATOR_LIGHT_PLANE).apply(poseStack, entity.clientElevator);
            } else if ("rudder".equals(name)) {
                (isCargoPlane ? RUDDER_CARGO_PLANE : RUDDER_LIGHT_PLANE).apply(poseStack, entity.clientRudder);
            } else if ("landing_gear".equals(name)) {
                float retractY = gearProgress * (size == VehicleSizeClass.LARGE ? 0.54F : 0.40F);
                poseStack.translate(0.0F, retractY, 0.0F);
            }

            int groupLight = packedLight;
            float shade = 1.0F;
            if ("headlights".equals(name)) {
                groupLight = headlights ? LightTexture.FULL_BRIGHT : packedLight;
                shade = headlights ? 1.0F : 0.45F;
            } else if ("taillights".equals(name)) {
                groupLight = headlights ? LightTexture.FULL_BRIGHT : packedLight;
                shade = headlights ? 1.0F : 0.55F;
            }
            entry.getValue().render(poseStack, opaque, shade, shade, shade, 1.0F, groupLight);
            poseStack.popPose();
        }
        }

        // 2. Render installed modular parts (wheels, rotors, wings, propellers, landing gear, VTOL thrusters, motor, batteries, seats, cargo, instruments)
        float halfW = size == VehicleSizeClass.LARGE ? 1.62F : (size == VehicleSizeClass.MEDIUM ? 1.12F : 0.86F);
        float halfL = size == VehicleSizeClass.LARGE ? 4.20F : (size == VehicleSizeClass.MEDIUM ? 2.15F : 1.54F);
        float rotorRpm = entity.getRotorRpm();
        float rotorAngle = entity.clientRotorAngle + (float) (rotorRpm * (Math.PI / 600.0)) * partialTick;
        for (VehicleHardpoint hp : chassis.hardpoints()) {
            if (hp.type() == HardpointType.DASHBOARD) {
                continue;
            }
            if (isTransporter && hp.type() == HardpointType.LOCOMOTION) {
                continue; // Full-length caterpillar tracks are rendered directly on the TEL chassis
            }
            ResourceLocation partId = cfg.getPart(hp.id());
            if (partId == null) {
                if (hp.type() == HardpointType.LOCOMOTION) {
                    renderBareWheelAxle(poseStack, opaque, hp, halfW, packedLight);
                } else if (hp.type() == HardpointType.ROTOR) {
                    renderBareRotorMount(poseStack, opaque, hp, packedLight);
                } else if (hp.type() == HardpointType.WING) {
                    renderBareWingSpar(poseStack, opaque, hp, packedLight);
                } else if (hp.type() == HardpointType.PROPELLER) {
                    renderBarePropShaft(poseStack, opaque, hp, packedLight);
                } else if (hp.type() == HardpointType.LANDING_GEAR) {
                    renderBareGearMount(poseStack, opaque, hp, packedLight);
                }
                continue;
            }
            VehiclePartDefinition part = VehicleRegistry.getPart(partId);
            if (part == null) {
                continue;
            }
            if (part.type() == HardpointType.ROTOR) {
                renderInstalledRotorOrThruster(poseStack, opaque, hp, part, chassisId, rotorAngle, rotorRpm, entity.isEngineRunning(), packedLight);
            } else if (part.type() == HardpointType.WING) {
                renderInstalledWing(poseStack, opaque, hp, part, entity.clientAileron, packedLight);
            } else if (part.type() == HardpointType.PROPELLER) {
                renderInstalledPropeller(poseStack, opaque, hp, part, chassisId, rotorAngle, packedLight);
            } else if (part.type() == HardpointType.LANDING_GEAR) {
                renderInstalledLandingGear(poseStack, opaque, hp, size, gearProgress, steer, packedLight);
            } else {
                renderInstalledPart(poseStack, opaque, bufferSource, entity, partialTick, hp, part, size, halfW, halfL, entity.clientWheelSpin, steer, packedLight);
            }
        }

        // 3. Render MTS-style 128x128 layered analog/digital dial gauges + rotating needles
        VehicleInstrumentRenderer.renderAll(poseStack, bufferSource, entity, chassis, cfg);

        // 3b. Rocket Transporter-Erector hydraulic strongback cradle & carried rocket
        if (entity.isRocketTransporter()) {
            renderRocketTransporterStrongback(entity, poseStack, bufferSource, packedLight);
        }

        // 4. Render translucent .obj glass groups (or TEL armored cab windshield)
        VertexConsumer glassConsumer = bufferSource.getBuffer(RenderType.entityTranslucent(ATLAS_TEX));
        if (isTransporter) {
            drawAtlasBox(poseStack, glassConsumer, 0, 3, -1.42F, 1.50F, 4.18F, -0.48F, 2.24F, 4.28F, packedLight);
        } else {
            ObjMeshModel.Group glassGroup = chassisModel.getGroup("glass");
            if (glassGroup != null) {
                glassGroup.render(poseStack, glassConsumer, 1.0F, 1.0F, 1.0F, 1.0F, packedLight);
            }
            ObjMeshModel.Group doorLeftGlass = chassisModel.getGroup("door_left_glass");
            if (doorLeftGlass != null) {
                poseStack.pushPose();
                (isLightPlane ? DOOR_LEFT_PLANE : (isLightHeli ? DOOR_LEFT_HELI : DOOR_LEFT_SEV)).apply(poseStack, doorOpen);
                doorLeftGlass.render(poseStack, glassConsumer, 1.0F, 1.0F, 1.0F, 1.0F, packedLight);
                poseStack.popPose();
            }
            ObjMeshModel.Group doorRightGlass = chassisModel.getGroup("door_right_glass");
            if (doorRightGlass != null) {
                poseStack.pushPose();
                (isLightPlane ? DOOR_RIGHT_PLANE : (isLightHeli ? DOOR_RIGHT_HELI : DOOR_RIGHT_SEV)).apply(poseStack, doorOpen);
                doorRightGlass.render(poseStack, glassConsumer, 1.0F, 1.0F, 1.0F, 1.0F, packedLight);
                poseStack.popPose();
            }
        }

        // 4b. Render translucent radial Rotor / Propeller Blur Discs above 600 RPM (Sodium/Iris safe!)
        if ((isRotorcraft || isFixedWing) && rotorRpm >= ModularVehicleEntity.BLUR_DISC_RPM_THRESHOLD) {
            float blurAlpha = Mth.clamp((rotorRpm - ModularVehicleEntity.BLUR_DISC_RPM_THRESHOLD) / 360.0F, 0.15F, 0.85F);
            VertexConsumer blurConsumer = bufferSource.getBuffer(RenderType.entityTranslucent(ROTOR_BLUR_TEX));
            for (VehicleHardpoint hp : chassis.hardpoints()) {
                ResourceLocation partId = cfg.getPart(hp.id());
                if (partId == null) {
                    continue;
                }
                if (hp.type() == HardpointType.ROTOR && !VehicleRegistry.PART_VTOL_THRUSTER.equals(partId)) {
                    renderRotorBlurDisc(poseStack, blurConsumer, hp, chassisId, partId, rotorAngle, blurAlpha, packedLight);
                } else if (hp.type() == HardpointType.PROPELLER) {
                    renderPropellerBlurDisc(poseStack, blurConsumer, hp, chassisId, partId, rotorAngle, blurAlpha, packedLight);
                }
            }
        }

        // 5. Surgical per-slot 3D Raycast Holograms (bright highlight on exact aimed slot!)
        Player player = Minecraft.getInstance().player;
        double hologramDistSqr = entity.isFixedWing() ? 256.0 : 81.0;
        if (player != null && player.distanceToSqr(entity) <= hologramDistSqr) {
            ItemStack main = player.getMainHandItem();
            boolean holdingWrench = main.getItem() instanceof VehicleWrenchItem;
            VehiclePartDefinition heldPart = main.getItem() instanceof VehiclePartItem pi ? VehicleRegistry.getPart(pi.getPartId()) : null;
            if (holdingWrench || heldPart != null) {
                VehicleHardpoint aimed = holdingWrench
                        ? entity.findTargetedHardpoint(player, false, null)
                        : entity.findTargetedHardpoint(player, true, heldPart);
                VertexConsumer lines = bufferSource.getBuffer(RenderType.lines());
                for (VehicleHardpoint hp : chassis.hardpoints()) {
                    boolean occupied = cfg.hasPart(hp.id());
                    boolean isAimed = aimed != null && aimed.id().equals(hp.id());
                    if (heldPart != null && !occupied && hp.accepts(heldPart.type(), heldPart.sizeClass())) {
                        for (net.minecraft.world.phys.AABB box : entity.getHardpointLocalBoxes(hp)) {
                            LevelRenderer.renderLineBox(
                                    poseStack, lines,
                                    box.minX, box.minY, box.minZ,
                                    box.maxX, box.maxY, box.maxZ,
                                    isAimed ? 0.15F : 0.15F, isAimed ? 1.0F : 0.72F, isAimed ? 0.35F : 0.85F, isAimed ? 1.0F : 0.55F
                            );
                        }
                    } else if (holdingWrench && occupied) {
                        for (net.minecraft.world.phys.AABB box : entity.getHardpointLocalBoxes(hp)) {
                            LevelRenderer.renderLineBox(
                                    poseStack, lines,
                                    box.minX, box.minY, box.minZ,
                                    box.maxX, box.maxY, box.maxZ,
                                    isAimed ? 1.0F : 0.88F, isAimed ? 0.25F : 0.68F, isAimed ? 0.10F : 0.20F, isAimed ? 1.0F : 0.40F
                            );
                        }
                    }
                }
            }
        }

        poseStack.popPose();
    }

    private void renderInstalledPart(
            PoseStack ps, VertexConsumer c, MultiBufferSource bufferSource,
            ModularVehicleEntity entity, float partialTick,
            VehicleHardpoint hp, VehiclePartDefinition part,
            VehicleSizeClass size, float halfW, float halfL,
            float wheelSpin, float steerDeg, int light
    ) {
        if (part.type() == HardpointType.LOCOMOTION) {
            renderSingleObjWheel(ps, c, hp, part, size, halfW, wheelSpin, steerDeg, light);
            return;
        }

        VehicleAnimState animState = entity.getAnimState();
        float animTime = entity.tickCount + partialTick;

        ps.pushPose();
        ps.translate(hp.localX(), hp.localY(), hp.localZ());
        switch (part.type()) {
            case MOTOR -> {
                // High-output electric traction motor housing + copper stator fins + inverter block
                drawAtlasBox(ps, c, 1, 0, -0.34F, 0.0F, -0.30F, 0.34F, 0.34F, 0.30F, light);
                drawAtlasBox(ps, c, 3, 0, -0.26F, 0.06F, -0.33F, 0.26F, 0.28F, 0.33F, light);
                drawAtlasBox(ps, c, 2, 0, -0.20F, 0.34F, -0.20F, 0.20F, 0.44F, 0.20F, light);
            }
            case POWERPLANT -> {
                if (part.solarRecharging()) {
                    drawAtlasBox(ps, c, 2, 0, -0.07F, 0.0F, -0.07F, 0.07F, 0.38F, 0.07F, light);
                    drawAtlasBox(ps, c, 2, 1, -0.78F, 0.38F, -0.50F, 0.78F, 0.44F, 0.50F, light);
                } else if (part.rtgTrickle()) {
                    drawAtlasBox(ps, c, 3, 0, -0.22F, 0.0F, -0.22F, 0.22F, 0.58F, 0.22F, light);
                    drawAtlasBox(ps, c, 2, 0, -0.38F, 0.08F, -0.04F, 0.38F, 0.50F, 0.04F, light);
                    drawAtlasBox(ps, c, 2, 0, -0.04F, 0.08F, -0.38F, 0.04F, 0.50F, 0.38F, light);
                } else {
                    drawAtlasBox(ps, c, 1, 0, -0.38F, 0.0F, -0.28F, 0.38F, 0.32F, 0.28F, light);
                    drawAtlasBox(ps, c, 3, 2, -0.32F, 0.32F, -0.22F, 0.32F, 0.36F, 0.22F, light);
                }
            }
            case SEAT -> {
                drawAtlasBox(ps, c, 1, 0, -0.28F, 0.0F, -0.26F, 0.28F, 0.14F, 0.26F, light);
                drawAtlasBox(ps, c, 1, 0, -0.28F, 0.14F, -0.26F, 0.28F, 0.66F, -0.15F, light);
                drawAtlasBox(ps, c, 2, 0, -0.18F, 0.66F, -0.24F, 0.18F, 0.82F, -0.15F, light);
                drawAtlasBox(ps, c, 2, 0, -0.32F, 0.24F, -0.18F, -0.26F, 0.32F, 0.18F, light);
                drawAtlasBox(ps, c, 2, 0, 0.26F, 0.24F, -0.18F, 0.32F, 0.32F, 0.18F, light);
            }
            case CARGO -> {
                float cw = part.sizeClass() == VehicleSizeClass.LARGE ? 1.04F : 0.60F;
                float ch = part.sizeClass() == VehicleSizeClass.LARGE ? 0.70F : 0.44F;
                float cd = cw * 0.62F;
                drawAtlasBox(ps, c, 3, 1, -cw, 0.02F, -cd, cw, ch, cd, light);
                drawAtlasBox(ps, c, 2, 0, -cw - 0.03F, 0.0F, -cd - 0.03F, cw + 0.03F, 0.08F, cd + 0.03F, light);
            }
            case INSTRUMENT -> {
                if (VehicleRegistry.PART_DRILL_ARM.equals(part.id())) {
                    boolean drilling = animState == VehicleAnimState.DRILLING_SAMPLE;
                    drawAtlasBox(ps, c, 2, 0, -0.14F, 0.0F, -0.14F, 0.14F, 0.34F, 0.14F, light);
                    ps.pushPose();
                    if (drilling) {
                        // Lower articulated drill arm smoothly toward planetary surface
                        float plunge = 0.22F + 0.06F * Mth.sin(animTime * 0.65F);
                        ps.translate(0.0F, -plunge, 0.0F);
                        ps.mulPose(Axis.XP.rotationDegrees(14.0F));
                    }
                    drawAtlasBox(ps, c, 3, 0, -0.08F, 0.28F, 0.0F, 0.08F, 0.42F, 0.62F, light);
                    ps.pushPose();
                    ps.translate(0.0F, 0.08F, 0.58F);
                    if (drilling) {
                        ps.mulPose(Axis.YP.rotationDegrees(animTime * 36.0F));
                    }
                    drawAtlasBox(ps, c, 2, 0, -0.07F, -0.34F, -0.08F, 0.07F, 0.30F, 0.08F, drilling ? LightTexture.FULL_BRIGHT : light);
                    ps.popPose();
                    ps.popPose();
                } else {
                    boolean scanning = animState == VehicleAnimState.SCANNING_TERRAIN;
                    boolean compactDroneSensor = VehicleRegistry.CHASSIS_MICRO_DRONE.equals(entity.getChassisDefinition().id());
                    if (compactDroneSensor) {
                        // Low-profile compact optical/LiDAR gimbal dome for Micro-Drone (no tall rover mast pole!)
                        drawAtlasBox(ps, c, 2, 0, -0.09F, -0.02F, -0.09F, 0.09F, 0.06F, 0.09F, light);
                        ps.pushPose();
                        ps.translate(0.0F, 0.10F, 0.0F);
                        if (scanning) {
                            float panDeg = Mth.sin(animTime * 0.16F) * 90.0F;
                            ps.mulPose(Axis.YP.rotationDegrees(panDeg));
                        }
                        drawAtlasBox(ps, c, 1, 0, -0.11F, -0.05F, -0.09F, 0.11F, 0.07F, 0.09F, light);
                        drawAtlasBox(ps, c, 0, 2, -0.05F, -0.02F, 0.08F, 0.05F, 0.04F, 0.11F, scanning ? LightTexture.FULL_BRIGHT : light);
                        if (scanning) {
                            renderScanLaserBeam(ps, bufferSource);
                        }
                        ps.popPose();
                    } else {
                        drawAtlasBox(ps, c, 2, 0, -0.06F, 0.0F, -0.06F, 0.06F, 0.84F, 0.06F, light);
                        ps.pushPose();
                        ps.translate(0.0F, 0.88F, 0.0F);
                        if (scanning) {
                            float panDeg = Mth.sin(animTime * 0.16F) * 90.0F;
                            ps.mulPose(Axis.YP.rotationDegrees(panDeg));
                        }
                        drawAtlasBox(ps, c, 0, 0, -0.24F, -0.08F, -0.12F, 0.24F, 0.10F, 0.14F, light);
                        // Spectrometer lens aperture
                        drawAtlasBox(ps, c, 0, 2, -0.08F, -0.04F, 0.13F, 0.08F, 0.06F, 0.16F, scanning ? LightTexture.FULL_BRIGHT : light);
                        if (scanning) {
                            renderScanLaserBeam(ps, bufferSource);
                        }
                        ps.popPose();
                    }
                }
            }
            case AI_CORE -> {
                VehicleAiState aiState = entity.getAiState();
                boolean active = entity.isAutonomousModeActive() && aiState != VehicleAiState.IDLE;
                boolean pulse = !active || ((entity.tickCount / 6) % 2 == 0) || aiState == VehicleAiState.TRANSIT;
                int beaconTileX = switch (aiState) {
                    case WORKING, BOARDING -> 3;
                    case STUCK_RECOVERY, HOVER_HOLD, GO_AROUND, RETURN_TO_BASE, CHARGING -> 3;
                    default -> 0;
                };
                int beaconTileY = switch (aiState) {
                    case WORKING, BOARDING -> 2;
                    case STUCK_RECOVERY, HOVER_HOLD, GO_AROUND, RETURN_TO_BASE, CHARGING -> 0;
                    default -> 2;
                };
                drawAtlasBox(ps, c, 1, 0, -0.20F, 0.0F, -0.20F, 0.20F, 0.26F, 0.20F, light);
                drawAtlasBox(ps, c, beaconTileX, beaconTileY, -0.14F, 0.26F, -0.14F, 0.14F, 0.31F, 0.14F,
                        (active && pulse) ? LightTexture.FULL_BRIGHT : light);
            }
            default -> {
            }
        }
        ps.popPose();
    }

    private static void renderRocketTransporterChassis(
            PoseStack ps,
            VertexConsumer atlas,
            boolean headlights,
            int light
    ) {
        // 1. Twin heavy caterpillar track pods ("esteiras") on Left & Right
        for (float side : new float[]{-1.86F, 1.86F}) {
            float tx0 = side - 0.50F;
            float tx1 = side + 0.50F;
            // Chevron tread belt
            drawAtlasBox(ps, atlas, 0, 1, tx0, 0.02F, -4.45F, tx1, 1.10F, 4.35F, light);
            // Armored track bogie side skirt & road-wheel housings
            drawAtlasBox(ps, atlas, 1, 0, tx0 - 0.04F, 0.34F, -4.15F, tx1 + 0.04F, 0.88F, 4.05F, light);
            // Front & rear steel drive sprockets / idlers
            drawAtlasBox(ps, atlas, 2, 0, tx0 - 0.05F, 0.24F, 3.80F, tx1 + 0.05F, 0.96F, 4.42F, light);
            drawAtlasBox(ps, atlas, 2, 0, tx0 - 0.05F, 0.24F, -4.52F, tx1 + 0.05F, 0.96F, -3.90F, light);
            // Cross axles linking track pods to main hull
            for (float az : new float[]{-3.0F, -0.5F, 2.2F}) {
                float ax0 = Math.min(0.0F, side);
                float ax1 = Math.max(0.0F, side);
                drawAtlasBox(ps, atlas, 2, 0, ax0, 0.52F, az - 0.22F, ax1, 0.82F, az + 0.22F, light);
            }
        }

        // 2. Heavy armored flatbed chassis & longitudinal steel I-beams
        drawAtlasBox(ps, atlas, 1, 0, -1.45F, 0.62F, -4.35F, 1.45F, 1.24F, 4.25F, light);
        drawAtlasBox(ps, atlas, 2, 0, -1.52F, 0.82F, -4.40F, -1.28F, 1.28F, 4.30F, light);
        drawAtlasBox(ps, atlas, 2, 0, 1.28F, 0.82F, -4.40F, 1.52F, 1.28F, 4.30F, light);
        // Rear outrigger hydraulic stabilizer jacks & rear trunnion hinge pedestal
        drawAtlasBox(ps, atlas, 2, 0, -1.55F, 0.30F, -4.50F, -1.10F, 1.38F, -3.75F, light);
        drawAtlasBox(ps, atlas, 2, 0, 1.10F, 0.30F, -4.50F, 1.55F, 1.38F, -3.75F, light);
        drawAtlasBox(ps, atlas, 1, 0, -0.95F, 1.24F, -4.15F, 0.95F, 1.68F, -3.45F, light);

        // 3. Low-profile offset armored operator cab (Left-Front) — leaves center/rear spine open!
        drawAtlasBox(ps, atlas, 1, 0, -1.48F, 1.24F, 2.30F, -0.42F, 2.38F, 4.22F, light);
        drawAtlasBox(ps, atlas, 2, 0, -1.50F, 2.32F, 2.32F, -0.40F, 2.44F, 4.20F, light);
        // Cab warning beacon & headlights
        int hlLight = headlights ? LightTexture.FULL_BRIGHT : light;
        drawAtlasBox(ps, atlas, 1, 2, -1.36F, 1.28F, 4.22F, -1.06F, 1.46F, 4.30F, hlLight);
        drawAtlasBox(ps, atlas, 1, 2, 1.06F, 1.28F, 4.18F, 1.36F, 1.46F, 4.26F, hlLight);
        drawAtlasBox(ps, atlas, 2, 2, -1.10F, 2.44F, 3.05F, -0.82F, 2.62F, 3.33F, LightTexture.FULL_BRIGHT);

        // 4. Right-front diesel/RTG hydraulic pump housing & radiator grille
        drawAtlasBox(ps, atlas, 1, 0, 0.44F, 1.24F, 2.30F, 1.48F, 2.02F, 4.12F, light);
        drawAtlasBox(ps, atlas, 3, 2, 0.56F, 1.36F, 4.10F, 1.36F, 1.92F, 4.18F, light);
        drawAtlasBox(ps, atlas, 3, 0, 0.52F, 1.28F, 1.85F, 1.18F, 1.60F, 2.30F, light);

        // 5. Lower hydraulic cylinder anchor brackets on the flatbed
        drawAtlasBox(ps, atlas, 2, 0, -1.02F, 1.24F, -0.25F, -0.68F, 1.56F, 0.35F, light);
        drawAtlasBox(ps, atlas, 2, 0, 0.68F, 1.24F, -0.25F, 1.02F, 1.56F, 0.35F, light);
    }

    private static void renderRocketTransporterStrongback(
            ModularVehicleEntity entity,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight
    ) {
        VertexConsumer atlas = bufferSource.getBuffer(RenderType.entityCutoutNoCull(ATLAS_TEX));
        float erect = entity.getErectProgress();
        float tiltDeg = (1.0F - erect) * 90.0F;
        float tiltRad = (float) Math.toRadians(tiltDeg);

        // 1. Twin telescoping hydraulic lift cylinders connecting deck anchors (+-0.85, 1.40, 0.05)
        //    to boom lugs at distance L = 3.20 along the strongback (+Y in boom frame)
        float pivotY = 1.50F;
        float pivotZ = -3.80F;
        float lugDist = 3.20F;
        float lugWorldY = pivotY + lugDist * Mth.cos(tiltRad);
        float lugWorldZ = pivotZ + lugDist * Mth.sin(tiltRad);
        float baseY = 1.40F;
        float baseZ = 0.05F;
        float dy = lugWorldY - baseY;
        float dz = lugWorldZ - baseZ;
        float cylLen = (float) Math.hypot(dy, dz);
        float cylPitchDeg = (float) Math.toDegrees(Math.atan2(dz, dy));
        for (float side : new float[]{-0.85F, 0.85F}) {
            poseStack.pushPose();
            poseStack.translate(side, baseY, baseZ);
            poseStack.mulPose(Axis.XP.rotationDegrees(cylPitchDeg));
            // Outer gunmetal hydraulic barrel + extending gold piston rod
            drawAtlasBox(poseStack, atlas, 1, 0, -0.14F, 0.0F, -0.14F, 0.14F, cylLen * 0.56F, 0.14F, packedLight);
            drawAtlasBox(poseStack, atlas, 3, 0, -0.09F, cylLen * 0.45F, -0.09F, 0.09F, cylLen, 0.09F, packedLight);
            poseStack.popPose();
        }

        // 2. Articulated strongback truss boom, grapple clamp arms, and carried rocket
        poseStack.pushPose();
        poseStack.translate(0.0F, pivotY, pivotZ);
        poseStack.mulPose(Axis.XP.rotationDegrees(tiltDeg));

        // Dual heavy strongback longitudinal truss rails + cross-ties (sits UNDER rocket at z in [+0.05..+0.42])
        drawAtlasBox(poseStack, atlas, 2, 0, -0.68F, 0.0F, 0.04F, -0.36F, 7.20F, 0.40F, packedLight);
        drawAtlasBox(poseStack, atlas, 2, 0, 0.36F, 0.0F, 0.04F, 0.68F, 7.20F, 0.40F, packedLight);
        for (float by = 0.40F; by <= 6.80F; by += 1.60F) {
            drawAtlasBox(poseStack, atlas, 1, 0, -0.72F, by, 0.02F, 0.72F, by + 0.24F, 0.42F, packedLight);
        }

        // Three pairs of heavy hydraulic clamp arms ("braços") wrapping around the rocket cradle
        for (float armY : new float[]{1.10F, 3.50F, 5.80F}) {
            // Left & right upright clamp arms extending toward -Z (upward when horizontal!)
            drawAtlasBox(poseStack, atlas, 2, 0, -1.68F, armY, -1.85F, -1.34F, armY + 0.28F, 0.22F, packedLight);
            drawAtlasBox(poseStack, atlas, 2, 0, 1.34F, armY, -1.85F, 1.68F, armY + 0.28F, 0.22F, packedLight);
            // Gold hydraulic clamp tips + base crossbeam
            drawAtlasBox(poseStack, atlas, 1, 0, -1.68F, armY, 0.02F, 1.68F, armY + 0.28F, 0.34F, packedLight);
            drawAtlasBox(poseStack, atlas, 3, 0, -1.42F, armY + 0.04F, -1.92F, -1.02F, armY + 0.24F, -1.62F, packedLight);
            drawAtlasBox(poseStack, atlas, 3, 0, 1.02F, armY + 0.04F, -1.92F, 1.42F, armY + 0.24F, -1.62F, packedLight);
        }

        if (entity.hasCarriedRocket()) {
            net.minecraft.nbt.CompoundTag rocketTag = entity.getCarriedRocketTag();
            if (rocketTag.contains("Parts", net.minecraft.nbt.Tag.TAG_LIST)) {
                net.minecraft.nbt.ListTag partsList = rocketTag.getList("Parts", net.minecraft.nbt.Tag.TAG_COMPOUND);
                for (int i = 0; i < partsList.size(); i++) {
                    net.minecraft.nbt.CompoundTag pt = partsList.getCompound(i);
                    net.minecraft.world.item.ItemStack stack = net.minecraft.world.item.ItemStack.parseOptional(entity.registryAccess(), pt.getCompound("Item"));
                    if (stack.isEmpty() || !(stack.getItem() instanceof dev.galacticraft.mod.content.item.ModularRocketPartBlockItem partItem)) {
                        continue;
                    }
                    dev.galacticraft.api.rocket.part.modular.RocketPartConfig partCfg = partItem.getConfig(stack);
                    var rm = dev.galacticraft.mod.client.render.rocket.part.RocketPartGuiPreviewRenderer.resolve(partCfg);
                    if (rm == null) {
                        continue;
                    }
                    float rx = pt.getInt("RelX") + pt.getFloat("VisOffX");
                    float ry = pt.getInt("RelY");
                    float rz = pt.getInt("RelZ") + pt.getFloat("VisOffZ");
                    poseStack.pushPose();
                    // -Z in boom frame is UP (+Y) when horizontal (tiltDeg = 90) and AFT (-Z) when upright (tiltDeg = 0)
                    poseStack.translate(rx, ry + 0.15F, -1.65F - rz);
                    dev.galacticraft.mod.client.render.rocket.part.RocketPartMeshRenderer.render(
                            rm.model(),
                            rm.texture(),
                            poseStack,
                            bufferSource,
                            packedLight,
                            OverlayTexture.NO_OVERLAY,
                            0.0F,
                            false,
                            1.0F,
                            1.0F,
                            1.0F,
                            1.0F,
                            "interstage_engine_shroud".equals(partCfg.familyId()) ? 0.0F : 1.0F
                    );
                    poseStack.popPose();
                }
            }
        }

        poseStack.popPose();
    }

    private static void renderScanLaserBeam(PoseStack ps, MultiBufferSource bufferSource) {
        VertexConsumer beam = bufferSource.getBuffer(RenderType.entityTranslucent(ROTOR_BLUR_TEX));
        Matrix4f m = ps.last().pose();
        PoseStack.Pose pose = ps.last();
        float x0 = -0.04F;
        float x1 = 0.04F;
        float y0 = 0.0F;
        float z0 = 0.16F;
        float y1 = -1.65F;
        float z1 = 2.65F;
        // Glowing cyan spectrometer scan sheet (Sodium/Iris-safe MultiBufferSource quad)
        beam.addVertex(m, x0, y0, z0).setColor(0.18F, 0.92F, 1.0F, 0.78F).setUv(0.45F, 0.45F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
        beam.addVertex(m, x1, y0, z0).setColor(0.18F, 0.92F, 1.0F, 0.78F).setUv(0.55F, 0.45F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
        beam.addVertex(m, x1 * 4.5F, y1, z1).setColor(0.18F, 0.92F, 1.0F, 0.18F).setUv(0.55F, 0.55F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
        beam.addVertex(m, x0 * 4.5F, y1, z1).setColor(0.18F, 0.92F, 1.0F, 0.18F).setUv(0.45F, 0.55F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
        // Backface so beam is visible from both sides
        beam.addVertex(m, x0 * 4.5F, y1, z1).setColor(0.18F, 0.92F, 1.0F, 0.18F).setUv(0.45F, 0.55F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, -1, 0);
        beam.addVertex(m, x1 * 4.5F, y1, z1).setColor(0.18F, 0.92F, 1.0F, 0.18F).setUv(0.55F, 0.55F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, -1, 0);
        beam.addVertex(m, x1, y0, z0).setColor(0.18F, 0.92F, 1.0F, 0.78F).setUv(0.55F, 0.45F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, -1, 0);
        beam.addVertex(m, x0, y0, z0).setColor(0.18F, 0.92F, 1.0F, 0.78F).setUv(0.45F, 0.45F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, -1, 0);
    }

    private static ResourceLocation resolveChassisModel(ResourceLocation chassisId, VehicleSizeClass size) {
        if (VehicleRegistry.CHASSIS_MICRO_DRONE.equals(chassisId)) {
            return MODEL_MICRO_DRONE;
        }
        if (VehicleRegistry.CHASSIS_LIGHT_HELICOPTER.equals(chassisId)) {
            return MODEL_LIGHT_HELICOPTER;
        }
        if (VehicleRegistry.CHASSIS_HEAVY_VTOL.equals(chassisId)) {
            return MODEL_HEAVY_VTOL;
        }
        if (VehicleRegistry.CHASSIS_LIGHT_AIRPLANE.equals(chassisId)) {
            return MODEL_LIGHT_AIRPLANE;
        }
        if (VehicleRegistry.CHASSIS_CARGO_AIRPLANE.equals(chassisId)) {
            return MODEL_CARGO_AIRPLANE;
        }
        return switch (size) {
            case SMALL -> MODEL_APOLLO_LRV;
            case MEDIUM -> MODEL_NASA_SEV;
            case LARGE -> MODEL_MARS_HABITAT;
        };
    }

    private void renderBareWingSpar(PoseStack ps, VertexConsumer c, VehicleHardpoint hp, int light) {
        float x = (float) hp.localX();
        float y = (float) hp.localY();
        float z = (float) hp.localZ();
        float dir = x < 0.0F ? -1.0F : 1.0F;
        float x0 = Math.min(x, x + dir * 0.42F);
        float x1 = Math.max(x, x + dir * 0.42F);
        drawAtlasBox(ps, c, 2, 0, x0, y - 0.08F, z - 0.22F, x1, y + 0.08F, z + 0.22F, light);
    }

    private void renderBarePropShaft(PoseStack ps, VertexConsumer c, VehicleHardpoint hp, int light) {
        float x = (float) hp.localX();
        float y = (float) hp.localY();
        float z = (float) hp.localZ();
        drawAtlasBox(ps, c, 2, 0, x - 0.08F, y - 0.08F, z - 0.12F, x + 0.08F, y + 0.08F, z + 0.14F, light);
    }

    private void renderBareGearMount(PoseStack ps, VertexConsumer c, VehicleHardpoint hp, int light) {
        float x = (float) hp.localX();
        float y = (float) hp.localY();
        float z = (float) hp.localZ();
        drawAtlasBox(ps, c, 2, 0, x - 0.12F, y - 0.06F, z - 0.12F, x + 0.12F, y + 0.08F, z + 0.12F, light);
    }

    private void renderInstalledWing(
            PoseStack ps, VertexConsumer c,
            VehicleHardpoint hp, VehiclePartDefinition part,
            float aileronInput, int light
    ) {
        ObjMeshModel wingObj = ObjModelLoader.getOrLoad(MODEL_AIRPLANE_WING);
        boolean isLeft = hp.localX() < 0.0 || hp.id().contains("left");
        String side = isLeft ? "left" : "right";
        String prefix;
        float aileronHingeZ;
        if (VehicleRegistry.PART_HIGH_ASPECT_MARS_WING.equals(part.id())) {
            prefix = "mars";
            aileronHingeZ = -0.22F;
        } else if (VehicleRegistry.PART_HEAVY_CARGO_WING.equals(part.id())) {
            prefix = "cargo";
            aileronHingeZ = -0.58F;
        } else {
            prefix = "std";
            aileronHingeZ = -0.36F;
        }

        ps.pushPose();
        ps.translate(hp.localX(), hp.localY(), hp.localZ());
        ObjMeshModel.Group wingGroup = wingObj.getGroup(prefix + "_" + side);
        if (wingGroup != null) {
            wingGroup.render(ps, c, 1.0F, 1.0F, 1.0F, 1.0F, light);
        }
        ObjMeshModel.Group aileronGroup = wingObj.getGroup(prefix + "_aileron_" + side);
        if (aileronGroup != null) {
            // In MC right-handed coords (+Z nose, -X pilot right):
            // Banking right (aileronInput > 0) raises right-wing (-X) aileron (+24 deg) and lowers left-wing (+X) aileron (-24 deg)
            float deflectDeg = aileronInput * (isLeft ? 24.0F : -24.0F);
            ps.pushPose();
            ps.translate(0.0F, 0.0F, aileronHingeZ);
            ps.mulPose(Axis.XP.rotationDegrees(deflectDeg));
            ps.translate(0.0F, 0.0F, -aileronHingeZ);
            aileronGroup.render(ps, c, 1.0F, 1.0F, 1.0F, 1.0F, light);
            ps.popPose();
        }
        ps.popPose();
    }

    private void renderInstalledPropeller(
            PoseStack ps, VertexConsumer c,
            VehicleHardpoint hp, VehiclePartDefinition part,
            ResourceLocation chassisId, float propAngle, int light
    ) {
        ObjMeshModel propObj = ObjModelLoader.getOrLoad(MODEL_ELECTRIC_PROPELLER);
        float scale = VehicleRegistry.CHASSIS_CARGO_AIRPLANE.equals(chassisId) ? 1.16F : 1.0F;
        float dir = hp.id().contains("right") ? -1.0F : 1.0F;

        ps.pushPose();
        ps.translate(hp.localX(), hp.localY(), hp.localZ());
        ps.scale(scale, scale, scale);
        if (VehicleRegistry.PART_HIGH_SPEED_DUCTED_FAN.equals(part.id())) {
            ObjMeshModel.Group shroud = propObj.getGroup("duct_shroud");
            if (shroud != null) {
                shroud.render(ps, c, 1.0F, 1.0F, 1.0F, 1.0F, light);
            }
            ObjMeshModel.Group blades = propObj.getGroup("blades_ducted");
            if (blades != null) {
                ps.pushPose();
                ps.mulPose(Axis.ZP.rotation(propAngle * dir));
                blades.render(ps, c, 1.0F, 1.0F, 1.0F, 1.0F, light);
                ps.popPose();
            }
        } else {
            ObjMeshModel.Group hub = propObj.getGroup("hub");
            if (hub != null) {
                hub.render(ps, c, 1.0F, 1.0F, 1.0F, 1.0F, light);
            }
            ObjMeshModel.Group blades = propObj.getGroup("blades_prop");
            if (blades != null) {
                ps.pushPose();
                ps.mulPose(Axis.ZP.rotation(propAngle * dir));
                blades.render(ps, c, 1.0F, 1.0F, 1.0F, 1.0F, light);
                ps.popPose();
            }
        }
        ps.popPose();
    }

    private void renderPropellerBlurDisc(
            PoseStack ps, VertexConsumer c,
            VehicleHardpoint hp, ResourceLocation chassisId, ResourceLocation partId,
            float propAngle, float alpha, int light
    ) {
        float scale = VehicleRegistry.CHASSIS_CARGO_AIRPLANE.equals(chassisId) ? 1.16F : 1.0F;
        float radius = (VehicleRegistry.PART_HIGH_SPEED_DUCTED_FAN.equals(partId) ? 0.74F : 0.94F) * scale;
        ps.pushPose();
        ps.translate(hp.localX(), hp.localY(), hp.localZ() + 0.08F * scale);
        // Rotate horizontal disc into XY plane facing +Z propeller sweep
        ps.mulPose(Axis.XP.rotationDegrees(90.0F));
        ps.mulPose(Axis.YP.rotation(propAngle * 0.40F));
        drawBlurDiscQuad(ps, c, radius, alpha, light);
        ps.popPose();
    }

    private void renderInstalledLandingGear(
            PoseStack ps, VertexConsumer c,
            VehicleHardpoint hp, VehicleSizeClass size,
            float gearProgress, float steerDeg, int light
    ) {
        ObjMeshModel gearObj = ObjModelLoader.getOrLoad(MODEL_RETRACTABLE_GEAR);
        float scale = size == VehicleSizeClass.LARGE ? 1.42F : 1.0F;
        boolean isNose = hp.id().contains("nose");

        ps.pushPose();
        ps.translate(hp.localX(), hp.localY() + gearProgress * (size == VehicleSizeClass.LARGE ? 0.52F : 0.36F), hp.localZ());
        if (isNose && gearProgress < 0.25F) {
            ps.mulPose(Axis.YP.rotationDegrees(-steerDeg * 0.65F));
        }
        // Fold strut neatly rearward/upward into fuselage/wing bay during GEAR_TRANSIT
        ps.mulPose(Axis.XP.rotationDegrees(gearProgress * 76.0F));
        ps.scale(scale, scale, scale);
        ObjMeshModel.Group strut = gearObj.getGroup("gear_strut");
        if (strut != null) {
            strut.render(ps, c, 1.0F, 1.0F, 1.0F, 1.0F, light);
        }
        ps.popPose();
    }

    private static float rotorScaleFor(ResourceLocation chassisId, String hardpointId) {
        if (VehicleRegistry.CHASSIS_MICRO_DRONE.equals(chassisId)) {
            return 0.56F;
        }
        if (VehicleRegistry.CHASSIS_LIGHT_HELICOPTER.equals(chassisId)) {
            return "rotor_tail".equals(hardpointId) ? 0.52F : 2.25F;
        }
        if (VehicleRegistry.CHASSIS_HEAVY_VTOL.equals(chassisId)) {
            return 1.48F;
        }
        return 1.0F;
    }

    private void renderBareRotorMount(PoseStack ps, VertexConsumer c, VehicleHardpoint hp, int light) {
        float x = (float) hp.localX();
        float y = (float) hp.localY();
        float z = (float) hp.localZ();
        drawAtlasBox(ps, c, 2, 0, x - 0.12F, y - 0.06F, z - 0.12F, x + 0.12F, y + 0.10F, z + 0.12F, light);
        drawAtlasBox(ps, c, 1, 0, x - 0.06F, y + 0.10F, z - 0.06F, x + 0.06F, y + 0.18F, z + 0.06F, light);
    }

    private void renderInstalledRotorOrThruster(
            PoseStack ps, VertexConsumer c,
            VehicleHardpoint hp, VehiclePartDefinition part,
            ResourceLocation chassisId,
            float rotorAngle, float rotorRpm, boolean engineOn, int light
    ) {
        ps.pushPose();
        ps.translate(hp.localX(), hp.localY(), hp.localZ());
        boolean isTail = "rotor_tail".equals(hp.id());

        if (VehicleRegistry.PART_VTOL_THRUSTER.equals(part.id())) {
            ObjMeshModel thruster = ObjModelLoader.getOrLoad(MODEL_VTOL_THRUSTER);
            float tScale = VehicleRegistry.CHASSIS_HEAVY_VTOL.equals(chassisId) ? 1.32F
                    : (VehicleRegistry.CHASSIS_MICRO_DRONE.equals(chassisId) ? 0.72F : 1.02F);
            if (isTail) {
                ps.mulPose(Axis.ZP.rotationDegrees(-90.0F));
                tScale *= 0.65F;
            }
            ps.scale(tScale, tScale, tScale);
            ObjMeshModel.Group housing = thruster.getGroup("housing");
            if (housing != null) {
                housing.render(ps, c, 1.0F, 1.0F, 1.0F, 1.0F, light);
            }
            ObjMeshModel.Group plasma = thruster.getGroup("plasma_ring");
            if (plasma != null) {
                boolean active = engineOn && rotorRpm > 120.0F;
                float glow = active ? 1.0F : 0.35F;
                plasma.render(ps, c, glow, glow, glow, 1.0F, active ? LightTexture.FULL_BRIGHT : light);
            }
            ps.popPose();
            return;
        }

        ObjMeshModel rotorObj = ObjModelLoader.getOrLoad(MODEL_ROTOR_BLADES);
        float scale = rotorScaleFor(chassisId, hp.id());
        if (isTail) {
            ps.mulPose(Axis.ZP.rotationDegrees(-90.0F));
        }
        ps.scale(scale, scale, scale);

        ObjMeshModel.Group hub = rotorObj.getGroup("hub");
        if (hub != null) {
            hub.render(ps, c, 1.0F, 1.0F, 1.0F, 1.0F, light);
        }

        // Counter-rotating direction per corner for quadcopters / VTOLs
        float dir = (hp.id().endsWith("_fr") || hp.id().endsWith("_rl")) ? -1.0F : 1.0F;
        if (VehicleRegistry.PART_COAXIAL_MARS_ROTOR.equals(part.id())) {
            ObjMeshModel.Group lower = rotorObj.getGroup("blades_lower");
            if (lower != null) {
                ps.pushPose();
                ps.mulPose(Axis.YP.rotation(rotorAngle * dir));
                lower.render(ps, c, 1.0F, 1.0F, 1.0F, 1.0F, light);
                ps.popPose();
            }
            ObjMeshModel.Group upper = rotorObj.getGroup("blades_upper");
            if (upper != null) {
                ps.pushPose();
                ps.mulPose(Axis.YP.rotation(-rotorAngle * dir));
                upper.render(ps, c, 1.0F, 1.0F, 1.0F, 1.0F, light);
                ps.popPose();
            }
        } else {
            ObjMeshModel.Group heavy = rotorObj.getGroup("blades_heavy");
            if (heavy != null) {
                ps.pushPose();
                ps.mulPose(Axis.YP.rotation(rotorAngle * dir));
                heavy.render(ps, c, 1.0F, 1.0F, 1.0F, 1.0F, light);
                ps.popPose();
            }
        }
        ps.popPose();
    }

    private void renderRotorBlurDisc(
            PoseStack ps, VertexConsumer c,
            VehicleHardpoint hp, ResourceLocation chassisId, ResourceLocation partId,
            float rotorAngle, float alpha, int light
    ) {
        float scale = rotorScaleFor(chassisId, hp.id());
        float radius = (VehicleRegistry.PART_HEAVY_LIFT_ROTOR.equals(partId) ? 1.24F : 1.06F) * scale;
        boolean isTail = "rotor_tail".equals(hp.id());

        ps.pushPose();
        ps.translate(hp.localX(), hp.localY(), hp.localZ());
        if (isTail) {
            ps.mulPose(Axis.ZP.rotationDegrees(-90.0F));
        }
        ps.translate(0.0F, 0.075F * scale, 0.0F);
        ps.mulPose(Axis.YP.rotation(rotorAngle * 0.35F));
        drawBlurDiscQuad(ps, c, radius, alpha, light);
        if (VehicleRegistry.PART_COAXIAL_MARS_ROTOR.equals(partId)) {
            ps.translate(0.0F, 0.10F * scale, 0.0F);
            ps.mulPose(Axis.YP.rotation(-rotorAngle * 0.70F));
            drawBlurDiscQuad(ps, c, radius, alpha * 0.85F, light);
        }
        ps.popPose();
    }

    private static void drawBlurDiscQuad(PoseStack ps, VertexConsumer c, float r, float a, int light) {
        Matrix4f m = ps.last().pose();
        PoseStack.Pose pose = ps.last();
        // Top face (+Y)
        c.addVertex(m, -r, 0.0F, r).setColor(1.0F, 1.0F, 1.0F, a).setUv(0.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
        c.addVertex(m, r, 0.0F, r).setColor(1.0F, 1.0F, 1.0F, a).setUv(1.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
        c.addVertex(m, r, 0.0F, -r).setColor(1.0F, 1.0F, 1.0F, a).setUv(1.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
        c.addVertex(m, -r, 0.0F, -r).setColor(1.0F, 1.0F, 1.0F, a).setUv(0.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
        // Bottom face (-Y) so disc is visible from below too
        c.addVertex(m, -r, 0.0F, -r).setColor(1.0F, 1.0F, 1.0F, a).setUv(0.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, -1, 0);
        c.addVertex(m, r, 0.0F, -r).setColor(1.0F, 1.0F, 1.0F, a).setUv(1.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, -1, 0);
        c.addVertex(m, r, 0.0F, r).setColor(1.0F, 1.0F, 1.0F, a).setUv(1.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, -1, 0);
        c.addVertex(m, -r, 0.0F, r).setColor(1.0F, 1.0F, 1.0F, a).setUv(0.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, -1, 0);
    }

    private void renderBareWheelAxle(PoseStack ps, VertexConsumer c, VehicleHardpoint hp, float halfW, int light) {
        float hubX = (float) hp.localX();
        float hubY = (float) hp.localY();
        float hubZ = (float) hp.localZ();
        float side = hubX < 0.0F ? -1.0F : 1.0F;
        float innerX = side * (halfW - 0.12F);
        float x0 = Math.min(innerX, hubX);
        float x1 = Math.max(innerX, hubX);
        drawAtlasBox(ps, c, 2, 0, x0, hubY - 0.05F, hubZ - 0.06F, x1, hubY + 0.05F, hubZ + 0.06F, light);
        drawAtlasBox(ps, c, 1, 0, hubX - 0.06F, hubY - 0.12F, hubZ - 0.12F, hubX + 0.06F, hubY + 0.12F, hubZ + 0.12F, light);
    }

    private void renderSingleObjWheel(
            PoseStack ps, VertexConsumer c,
            VehicleHardpoint hp, VehiclePartDefinition part,
            VehicleSizeClass size, float halfW,
            float wheelSpin, float steerDeg, int light
    ) {
        float hubX = (float) hp.localX();
        float hubY = (float) hp.localY();
        float hubZ = (float) hp.localZ();
        float side = hubX < 0.0F ? -1.0F : 1.0F;
        float strutX0 = Math.min(side * (halfW - 0.10F), hubX);
        float strutX1 = Math.max(side * (halfW - 0.10F), hubX);
        drawAtlasBox(ps, c, 2, 0, strutX0, hubY - 0.05F, hubZ - 0.07F, strutX1, hubY + 0.07F, hubZ + 0.07F, light);

        if (VehicleRegistry.PART_HEAVY_TRACKS.equals(part.id())) {
            float trackW = size == VehicleSizeClass.LARGE ? 0.72F : (size == VehicleSizeClass.MEDIUM ? 0.46F : 0.36F);
            float trackH = size == VehicleSizeClass.LARGE ? 1.18F : (size == VehicleSizeClass.MEDIUM ? 0.78F : 0.62F);
            float trackL = size == VehicleSizeClass.LARGE ? 1.05F : (size == VehicleSizeClass.MEDIUM ? 0.68F : 0.58F);
            drawAtlasBox(ps, c, 0, 1, hubX - trackW * 0.5F, 0.02F, hubZ - trackL, hubX + trackW * 0.5F, trackH, hubZ + trackL, light);
            return;
        }

        ObjMeshModel wheelObj = ObjModelLoader.getOrLoad(MODEL_LUNAR_WHEEL);
        float wheelScale = size == VehicleSizeClass.LARGE ? 1.64F : (size == VehicleSizeClass.MEDIUM ? 1.00F : 0.80F);
        boolean isFront = hp.id().contains("_f");

        ps.pushPose();
        ps.translate(hubX, hubY, hubZ);
        if (isFront) {
            ps.mulPose(Axis.YP.rotationDegrees(-steerDeg));
        }
        ps.mulPose(Axis.XP.rotation(wheelSpin));
        ps.scale(wheelScale, wheelScale, wheelScale);
        for (ObjMeshModel.Group g : wheelObj.groups().values()) {
            g.render(ps, c, 1.0F, 1.0F, 1.0F, 1.0F, light);
        }
        ps.popPose();
    }

    private static void drawAtlasBox(PoseStack ps, VertexConsumer c, int col, int row, float x0, float y0, float z0, float x1, float y1, float z1, int light) {
        float eps = 2.0F / 256.0F;
        float u0 = col * 0.25F + eps;
        float v0 = row * 0.25F + eps;
        float u1 = (col + 1) * 0.25F - eps;
        float v1 = (row + 1) * 0.25F - eps;
        Matrix4f m = ps.last().pose();
        PoseStack.Pose pose = ps.last();
        quad(m, pose, c, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0, 1, 0, u0, v0, u1, v1, 1.0F, light);
        quad(m, pose, c, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0, -1, 0, u0, v0, u1, v1, 0.70F, light);
        quad(m, pose, c, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0, 0, 1, u0, v0, u1, v1, 0.94F, light);
        quad(m, pose, c, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0, 0, -1, u0, v0, u1, v1, 0.86F, light);
        quad(m, pose, c, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1, 0, 0, u0, v0, u1, v1, 0.82F, light);
        quad(m, pose, c, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1, 0, 0, u0, v0, u1, v1, 0.88F, light);
    }

    private static void quad(
            Matrix4f m, PoseStack.Pose pose, VertexConsumer c,
            float x0, float y0, float z0, float x1, float y1, float z1,
            float x2, float y2, float z2, float x3, float y3, float z3,
            float nx, float ny, float nz,
            float u0, float v0, float u1, float v1,
            float s, int light
    ) {
        c.addVertex(m, x0, y0, z0).setColor(s, s, s, 1.0F).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        c.addVertex(m, x1, y1, z1).setColor(s, s, s, 1.0F).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        c.addVertex(m, x2, y2, z2).setColor(s, s, s, 1.0F).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        c.addVertex(m, x3, y3, z3).setColor(s, s, s, 1.0F).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(ModularVehicleEntity entity) {
        return ATLAS_TEX;
    }
}
