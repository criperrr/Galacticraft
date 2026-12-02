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
import dev.galacticraft.mod.client.model.GCRenderTypes;
import dev.galacticraft.mod.client.render.vehicle.ClientDroneRemoteController;
import dev.galacticraft.mod.client.render.vehicle.ObjMeshModel;
import dev.galacticraft.mod.client.render.vehicle.ObjModelLoader;
import dev.galacticraft.mod.client.render.vehicle.VehicleAnimationBinding;
import dev.galacticraft.mod.client.render.vehicle.VehicleInstrumentRenderer;
import dev.galacticraft.mod.content.entity.vehicle.ModularVehicleEntity;
import dev.galacticraft.mod.content.item.VehiclePartItem;
import dev.galacticraft.mod.content.item.VehicleWrenchItem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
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
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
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
    private static final ResourceLocation MODEL_ROCKET_TRANSPORTER = Constant.id("models/vehicle/rocket_transporter.obj");
    private static final ResourceLocation MODEL_LUNAR_WHEEL = Constant.id("models/vehicle/lunar_wheel.obj");
    private static final ResourceLocation MODEL_HEAVY_TRACKS = Constant.id("models/vehicle/heavy_tracks.obj");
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
    private static final ResourceLocation MODEL_ASTRO_MINER = Constant.id("models/vehicle/astro_miner.obj");

    // MTS-style animation bindings per chassis
    private static final VehicleAnimationBinding STEER_LRV = new VehicleAnimationBinding("steering_wheel", VehicleAnimationBinding.Type.ROTATION, 0.0F, 1.06F, 0.36F, 0.0F, 0.0F, 1.0F, 3.2F);
    private static final VehicleAnimationBinding STEER_SEV = new VehicleAnimationBinding("steering_wheel", VehicleAnimationBinding.Type.ROTATION, -0.52F, 1.42F, 1.12F, 0.0F, 0.0F, 1.0F, 3.2F);
    private static final VehicleAnimationBinding STEER_MARS = new VehicleAnimationBinding("steering_wheel", VehicleAnimationBinding.Type.ROTATION, -0.76F, 2.28F, 2.86F, 0.0F, 0.0F, 1.0F, 3.2F);
    private static final VehicleAnimationBinding STEER_TEL = new VehicleAnimationBinding("steering_wheel", VehicleAnimationBinding.Type.ROTATION, -0.98F, 1.32F, 3.72F, 0.0F, 0.0F, 1.0F, 3.2F);
    private static final VehicleAnimationBinding STEER_LIGHT_PLANE = new VehicleAnimationBinding("steering_wheel", VehicleAnimationBinding.Type.ROTATION, -0.40F, 1.40F, 1.24F, 0.0F, 0.0F, 1.0F, 1.4F);
    private static final VehicleAnimationBinding STEER_CARGO_PLANE = new VehicleAnimationBinding("steering_wheel", VehicleAnimationBinding.Type.ROTATION, -0.66F, 1.96F, 4.20F, 0.0F, 0.0F, 1.0F, 1.4F);
    private static final VehicleAnimationBinding DOOR_LEFT_SEV = new VehicleAnimationBinding("door_left", VehicleAnimationBinding.Type.ROTATION, -1.18F, 1.42F, 1.16F, 0.0F, 1.0F, 0.0F, 55.0F);
    private static final VehicleAnimationBinding DOOR_LEFT_TEL = new VehicleAnimationBinding("door_left", VehicleAnimationBinding.Type.ROTATION, -1.50F, 1.48F, 3.66F, 0.0F, 1.0F, 0.0F, 55.0F);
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

    private static final class DeferredGlassSlot {
        ModularVehicleEntity entity;
        float partialTick;
        int packedLight;
    }

    private static final List<DeferredGlassSlot> DEFERRED_GLASS_POOL = new ArrayList<>(16);
    private static int deferredGlassCount = 0;
    private static boolean worldEventsRegistered = false;

    /**
     * Hooks translucent vehicle glass &amp; rotor blur rendering into {@link WorldRenderEvents#AFTER_TRANSLUCENT}
     * with depth-write disabled ({@link GCRenderTypes#entityTranslucentNoDepthWrite}), so launch platforms,
     * docked rockets, BlockEntities, and water behind any vehicle windshield remain 100% visible and tinted.
     */
    public static void registerWorldEvents() {
        if (worldEventsRegistered) {
            return;
        }
        worldEventsRegistered = true;
        WorldRenderEvents.START.register(ctx -> clearDeferredVehicleGlass());
        WorldRenderEvents.AFTER_TRANSLUCENT.register(ModularVehicleRenderer::renderDeferredVehicleGlass);
    }

    private static void clearDeferredVehicleGlass() {
        for (int i = 0; i < deferredGlassCount; i++) {
            DEFERRED_GLASS_POOL.get(i).entity = null;
        }
        deferredGlassCount = 0;
    }

    private static void queueDeferredGlass(ModularVehicleEntity entity, float partialTick, int packedLight) {
        if (deferredGlassCount >= DEFERRED_GLASS_POOL.size()) {
            DEFERRED_GLASS_POOL.add(new DeferredGlassSlot());
        }
        DeferredGlassSlot slot = DEFERRED_GLASS_POOL.get(deferredGlassCount++);
        slot.entity = entity;
        slot.partialTick = partialTick;
        slot.packedLight = packedLight;
    }

    private static void renderDeferredVehicleGlass(WorldRenderContext context) {
        if (deferredGlassCount <= 0) {
            return;
        }
        PoseStack poseStack = context.matrixStack();
        MultiBufferSource consumers = context.consumers();
        if (poseStack == null || consumers == null) {
            clearDeferredVehicleGlass();
            return;
        }
        Vec3 cam = context.camera().getPosition();
        double camX = cam.x;
        double camY = cam.y;
        double camZ = cam.z;

        RenderType glassType = GCRenderTypes.entityTranslucentNoDepthWrite(ATLAS_TEX);
        RenderType blurType = GCRenderTypes.entityTranslucentNoDepthWrite(ROTOR_BLUR_TEX);
        VertexConsumer glassConsumer = consumers.getBuffer(glassType);
        boolean drewBlur = false;

        for (int i = 0; i < deferredGlassCount; i++) {
            DeferredGlassSlot slot = DEFERRED_GLASS_POOL.get(i);
            ModularVehicleEntity entity = slot.entity;
            if (entity == null || entity.isRemoved()) {
                continue;
            }
            float pt = slot.partialTick;
            int packedLight = slot.packedLight;
            VehicleConfiguration cfg = entity.getConfiguration();
            VehicleChassisDefinition chassis = entity.getChassisDefinition();
            VehicleSizeClass size = chassis.sizeClass();
            ResourceLocation chassisId = chassis.id();
            ObjMeshModel chassisModel = ObjModelLoader.getOrLoad(resolveChassisModel(chassisId, size));

            boolean isTransporter = entity.isRocketTransporter();
            boolean isLightHeli = VehicleRegistry.CHASSIS_LIGHT_HELICOPTER.equals(chassisId);
            boolean isLightPlane = VehicleRegistry.CHASSIS_LIGHT_AIRPLANE.equals(chassisId);
            boolean isRotorcraft = entity.isRotorcraft();
            boolean isFixedWing = entity.isFixedWing();
            float doorOpen = entity.clientDoorProgress;

            double ex = Mth.lerp(pt, entity.xOld, entity.getX()) - camX;
            double ey = Mth.lerp(pt, entity.yOld, entity.getY()) - camY;
            double ez = Mth.lerp(pt, entity.zOld, entity.getZ()) - camZ;

            poseStack.pushPose();
            poseStack.translate(ex, ey, ez);
            float yaw = Mth.rotLerp(pt, entity.yRotO, entity.getYRot());
            poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
            if (isRotorcraft || isFixedWing) {
                float pivotY = size == VehicleSizeClass.LARGE ? 1.55F : (size == VehicleSizeClass.MEDIUM ? 1.25F : 0.45F);
                poseStack.translate(0.0F, pivotY, 0.0F);
                poseStack.mulPose(Axis.XP.rotationDegrees(entity.clientPitch));
                poseStack.mulPose(Axis.ZP.rotationDegrees(isFixedWing ? entity.clientRoll : -entity.clientRoll));
                poseStack.translate(0.0F, -pivotY, 0.0F);
            } else if (Math.abs(entity.clientPitch) > 0.25F || Math.abs(entity.clientRoll) > 0.25F) {
                poseStack.translate(0.0F, 0.45F, 0.0F);
                poseStack.mulPose(Axis.XP.rotationDegrees(entity.clientPitch));
                poseStack.mulPose(Axis.ZP.rotationDegrees(entity.clientRoll));
                poseStack.translate(0.0F, -0.45F, 0.0F);
            }

            ObjMeshModel.Group glassGroup = chassisModel.getGroup("glass");
            if (glassGroup != null) {
                glassGroup.render(poseStack, glassConsumer, 1.0F, 1.0F, 1.0F, 1.0F, packedLight);
            }
            ObjMeshModel.Group doorLeftGlass = chassisModel.getGroup("door_left_glass");
            if (doorLeftGlass != null) {
                poseStack.pushPose();
                (isTransporter ? DOOR_LEFT_TEL : (isLightPlane ? DOOR_LEFT_PLANE : (isLightHeli ? DOOR_LEFT_HELI : DOOR_LEFT_SEV))).apply(poseStack, doorOpen);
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

            float rotorRpm = entity.getRotorRpm();
            if ((isRotorcraft || isFixedWing) && rotorRpm >= ModularVehicleEntity.BLUR_DISC_RPM_THRESHOLD) {
                float blurAlpha = Mth.clamp((rotorRpm - ModularVehicleEntity.BLUR_DISC_RPM_THRESHOLD) / 360.0F, 0.15F, 0.85F);
                float rotorAngle = entity.clientRotorAngle + (float) (rotorRpm * (Math.PI / 600.0)) * pt;
                VertexConsumer blurConsumer = consumers.getBuffer(blurType);
                drewBlur = true;
                for (VehicleHardpoint hp : chassis.hardpoints()) {
                    ResourceLocation partId = cfg.getPart(hp.id());
                    if (partId == null) {
                        continue;
                    }
                    if (hp.type() == HardpointType.ROTOR && !VehicleRegistry.PART_VTOL_THRUSTER.equals(partId)) {
                        renderRotorBlurDiscStatic(poseStack, blurConsumer, hp, chassisId, partId, rotorAngle, blurAlpha, packedLight);
                    } else if (hp.type() == HardpointType.PROPELLER) {
                        renderPropellerBlurDiscStatic(poseStack, blurConsumer, hp, chassisId, partId, rotorAngle, blurAlpha, packedLight);
                    }
                }
            }

            poseStack.popPose();
        }

        if (consumers instanceof MultiBufferSource.BufferSource bs) {
            bs.endBatch(glassType);
            if (drewBlur) {
                bs.endBatch(blurType);
            }
        }
        clearDeferredVehicleGlass();
    }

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

        // 1. Render all opaque Wavefront .obj groups with live MTS animation bindings
        for (Map.Entry<String, ObjMeshModel.Group> entry : chassisModel.groups().entrySet()) {
            String name = entry.getKey();
            if ("glass".equals(name) || "door_left_glass".equals(name) || "door_right_glass".equals(name)
                    || (isTransporter && ("strongback_boom".equals(name) || "clamp_arm_left".equals(name) || "clamp_arm_right".equals(name)))) {
                continue; // Drawn in translucent or articulated strongback pass
            }
            poseStack.pushPose();
            if ("steering_wheel".equals(name)) {
                VehicleAnimationBinding bind;
                if (isTransporter) {
                    bind = STEER_TEL;
                } else if (isLightPlane) {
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
                (isTransporter ? DOOR_LEFT_TEL : (isLightPlane ? DOOR_LEFT_PLANE : (isLightHeli ? DOOR_LEFT_HELI : DOOR_LEFT_SEV))).apply(poseStack, doorOpen);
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

        // 2. Render installed modular parts (wheels, tracks, rotors, wings, propellers, landing gear, VTOL thrusters, motor, batteries, seats, cargo, instruments)
        float halfW = size == VehicleSizeClass.LARGE ? 1.62F : (size == VehicleSizeClass.MEDIUM ? 1.12F : 0.86F);
        float halfL = size == VehicleSizeClass.LARGE ? 4.20F : (size == VehicleSizeClass.MEDIUM ? 2.15F : 1.54F);
        float rotorRpm = entity.getRotorRpm();
        float rotorAngle = entity.clientRotorAngle + (float) (rotorRpm * (Math.PI / 600.0)) * partialTick;
        for (VehicleHardpoint hp : chassis.hardpoints()) {
            if (hp.type() == HardpointType.DASHBOARD) {
                continue;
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
            renderRocketTransporterStrongback(entity, chassisModel, poseStack, bufferSource, packedLight);
        }

        // 4. Defer translucent glass & rotor blur discs to WorldRenderEvents.AFTER_TRANSLUCENT (depth-write OFF)
        //    so launch platforms, docked rockets, BlockEntities, and water behind glass NEVER get Z-culled!
        if (worldEventsRegistered) {
            queueDeferredGlass(entity, partialTick, packedLight);
        } else {
            VertexConsumer glassConsumer = bufferSource.getBuffer(GCRenderTypes.entityTranslucentNoDepthWrite(ATLAS_TEX));
            ObjMeshModel.Group glassGroup = chassisModel.getGroup("glass");
            if (glassGroup != null) {
                glassGroup.render(poseStack, glassConsumer, 1.0F, 1.0F, 1.0F, 1.0F, packedLight);
            }
            ObjMeshModel.Group doorLeftGlass = chassisModel.getGroup("door_left_glass");
            if (doorLeftGlass != null) {
                poseStack.pushPose();
                (isTransporter ? DOOR_LEFT_TEL : (isLightPlane ? DOOR_LEFT_PLANE : (isLightHeli ? DOOR_LEFT_HELI : DOOR_LEFT_SEV))).apply(poseStack, doorOpen);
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
            if ((isRotorcraft || isFixedWing) && rotorRpm >= ModularVehicleEntity.BLUR_DISC_RPM_THRESHOLD) {
                float blurAlpha = Mth.clamp((rotorRpm - ModularVehicleEntity.BLUR_DISC_RPM_THRESHOLD) / 360.0F, 0.15F, 0.85F);
                VertexConsumer blurConsumer = bufferSource.getBuffer(GCRenderTypes.entityTranslucentNoDepthWrite(ROTOR_BLUR_TEX));
                for (VehicleHardpoint hp : chassis.hardpoints()) {
                    ResourceLocation partId = cfg.getPart(hp.id());
                    if (partId == null) {
                        continue;
                    }
                    if (hp.type() == HardpointType.ROTOR && !VehicleRegistry.PART_VTOL_THRUSTER.equals(partId)) {
                        renderRotorBlurDiscStatic(poseStack, blurConsumer, hp, chassisId, partId, rotorAngle, blurAlpha, packedLight);
                    } else if (hp.type() == HardpointType.PROPELLER) {
                        renderPropellerBlurDiscStatic(poseStack, blurConsumer, hp, chassisId, partId, rotorAngle, blurAlpha, packedLight);
                    }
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

        // 6. Active Astro Miner volumetric mining laser beam (world-relative, Sodium/Iris safe)
        if (entity.getAnimState() == VehicleAnimState.MINING_LASER && entity.getMiningTargetPos() != null) {
            renderMiningLaserBeam(entity, partialTick, poseStack, bufferSource, entity.getMiningTargetPos());
        }
    }

    private static void renderMiningLaserBeam(
            ModularVehicleEntity entity,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            net.minecraft.core.BlockPos targetPos
    ) {
        double ex = Mth.lerp(partialTick, entity.xo, entity.getX());
        double ey = Mth.lerp(partialTick, entity.yo, entity.getY());
        double ez = Mth.lerp(partialTick, entity.zo, entity.getZ());
        float yawRad = (float) Math.toRadians(Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot()));
        // Front laser emitter offset (0, 0.85, 2.32) rotated by vehicle yaw
        float startX = -Mth.sin(yawRad) * 2.32F;
        float startY = 0.85F;
        float startZ = Mth.cos(yawRad) * 2.32F;

        float endX = (float) (targetPos.getX() + 0.5 - ex);
        float endY = (float) (targetPos.getY() + 0.5 - ey);
        float endZ = (float) (targetPos.getZ() + 0.5 - ez);

        float dx = endX - startX;
        float dy = endY - startY;
        float dz = endZ - startZ;
        float len = Mth.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 0.05F) {
            return;
        }

        // Construct two perpendicular ribbon axes for volumetric cross-quad beam
        float ux = dx / len;
        float uy = dy / len;
        float uz = dz / len;
        float refX = Math.abs(uy) < 0.9F ? 0.0F : 1.0F;
        float refY = Math.abs(uy) < 0.9F ? 1.0F : 0.0F;
        float refZ = 0.0F;

        float px = uy * refZ - uz * refY;
        float py = uz * refX - ux * refZ;
        float pz = ux * refY - uy * refX;
        float pLen = Mth.sqrt(px * px + py * py + pz * pz);
        if (pLen > 1.0E-4F) {
            px /= pLen;
            py /= pLen;
            pz /= pLen;
        }
        float qx = uy * pz - uz * py;
        float qy = uz * px - ux * pz;
        float qz = ux * py - uy * px;

        float pulse = 0.85F + 0.15F * Mth.sin((entity.tickCount + partialTick) * 0.9F);
        VertexConsumer beam = bufferSource.getBuffer(RenderType.lightning());
        Matrix4f mat = poseStack.last().pose();

        // Outer cyan-blue energy sheath
        emitBeamRibbon(beam, mat, startX, startY, startZ, endX, endY, endZ, px * 0.11F * pulse, py * 0.11F * pulse, pz * 0.11F * pulse, 0.18F, 0.82F, 1.0F, 0.55F);
        emitBeamRibbon(beam, mat, startX, startY, startZ, endX, endY, endZ, qx * 0.11F * pulse, qy * 0.11F * pulse, qz * 0.11F * pulse, 0.18F, 0.82F, 1.0F, 0.55F);
        // Inner white-gold core
        emitBeamRibbon(beam, mat, startX, startY, startZ, endX, endY, endZ, px * 0.045F, py * 0.045F, pz * 0.045F, 1.0F, 0.95F, 0.70F, 0.95F);
        emitBeamRibbon(beam, mat, startX, startY, startZ, endX, endY, endZ, qx * 0.045F, qy * 0.045F, qz * 0.045F, 1.0F, 0.95F, 0.70F, 0.95F);
    }

    private static void emitBeamRibbon(
            VertexConsumer c, Matrix4f mat,
            float sx, float sy, float sz,
            float ex, float ey, float ez,
            float ox, float oy, float oz,
            float r, float g, float b, float a
    ) {
        c.addVertex(mat, sx - ox, sy - oy, sz - oz).setColor(r, g, b, a);
        c.addVertex(mat, sx + ox, sy + oy, sz + oz).setColor(r, g, b, a);
        c.addVertex(mat, ex + ox, ey + oy, ez + oz).setColor(r, g, b, a);
        c.addVertex(mat, ex - ox, ey - oy, ez - oz).setColor(r, g, b, a);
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
            case MINING_TOOL -> {
                // Multi-stage NASA industrial asteroid mining laser turret + gold MLI coils + glowing aperture
                boolean firing = animState == VehicleAnimState.MINING_LASER;
                boolean plasma = VehicleRegistry.PART_PLASMA_MINING_LASER.equals(part.id());
                int lensLight = firing ? LightTexture.FULL_BRIGHT : light;
                // Rear gimbal flange & power bus
                drawAtlasBox(ps, c, 2, 0, -0.22F, -0.20F, -0.10F, 0.22F, 0.20F, 0.14F, light);
                // Main stepped titanium shroud + gold MLI coil collar
                drawAtlasBox(ps, c, 1, 0, -0.15F, -0.14F, 0.14F, 0.15F, 0.14F, 0.44F, light);
                drawAtlasBox(ps, c, 3, 0, -0.18F, -0.17F, 0.20F, 0.18F, 0.17F, 0.30F, light);
                if (plasma) {
                    // Plasma dual focusing capacitor rails
                    drawAtlasBox(ps, c, 0, 2, -0.21F, -0.05F, 0.16F, -0.15F, 0.05F, 0.52F, lensLight);
                    drawAtlasBox(ps, c, 0, 2,  0.15F, -0.05F, 0.16F,  0.21F, 0.05F, 0.52F, lensLight);
                }
                // Focusing muzzle & emissive cyan lens
                drawAtlasBox(ps, c, 2, 0, -0.11F, -0.11F, 0.44F, 0.11F, 0.11F, 0.56F, light);
                drawAtlasBox(ps, c, 0, 2, -0.08F, -0.08F, 0.55F, 0.08F, 0.08F, 0.60F, lensLight);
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
                if (VehicleRegistry.PART_ORE_HOPPER_BAY.equals(part.id())) {
                    // Slim longitudinal vacuum ore hopper fitted cleanly inside the Astro Miner side cradle
                    drawAtlasBox(ps, c, 2, 0, -0.16F, 0.02F, -0.44F, 0.16F, 0.58F, 0.44F, light);
                    drawAtlasBox(ps, c, 3, 0, -0.18F, 0.56F, -0.46F, 0.18F, 0.64F, 0.46F, light);
                    drawAtlasBox(ps, c, 1, 0, -0.18F, 0.00F, -0.46F, 0.18F, 0.08F, 0.46F, light);
                    drawAtlasBox(ps, c, 0, 2, -0.17F, 0.24F, -0.22F, 0.17F, 0.42F, 0.22F, light);
                } else {
                    float cw = part.sizeClass() == VehicleSizeClass.LARGE ? 1.04F : 0.60F;
                    float ch = part.sizeClass() == VehicleSizeClass.LARGE ? 0.70F : 0.44F;
                    float cd = cw * 0.62F;
                    drawAtlasBox(ps, c, 3, 1, -cw, 0.02F, -cd, cw, ch, cd, light);
                    drawAtlasBox(ps, c, 2, 0, -cw - 0.03F, 0.0F, -cd - 0.03F, cw + 0.03F, 0.08F, cd + 0.03F, light);
                }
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

    private record CarriedRocketPartVisual(
            dev.galacticraft.mod.client.render.rocket.part.RocketPartRuntimeModel model,
            ResourceLocation texture,
            float rx,
            float ry,
            float rz,
            float shroudScaleY
    ) {
    }

    private record CarriedRocketRenderCache(
            net.minecraft.nbt.CompoundTag sourceTag,
            int maxDiam,
            float totalLength,
            float cradleCenterZ,
            java.util.List<CarriedRocketPartVisual> parts
    ) {
    }

    private static final java.util.Map<Integer, CarriedRocketRenderCache> CARRIED_ROCKET_CACHE = new it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap<>();

    private static CarriedRocketRenderCache resolveCarriedRocketVisuals(ModularVehicleEntity entity, net.minecraft.nbt.CompoundTag rocketTag) {
        CarriedRocketRenderCache existing = CARRIED_ROCKET_CACHE.get(entity.getId());
        if (existing != null && existing.sourceTag == rocketTag) {
            return existing;
        }
        net.minecraft.nbt.ListTag partsList = rocketTag.getList("Parts", net.minecraft.nbt.Tag.TAG_COMPOUND);
        int maxDiam = 1;
        float totalLength = 3.0F;
        java.util.List<CarriedRocketPartVisual> visuals = new java.util.ArrayList<>(partsList.size());
        for (int i = 0; i < partsList.size(); i++) {
            net.minecraft.nbt.CompoundTag pt = partsList.getCompound(i);
            net.minecraft.world.item.ItemStack stack = net.minecraft.world.item.ItemStack.parseOptional(entity.registryAccess(), pt.getCompound("Item"));
            if (stack.isEmpty() || !(stack.getItem() instanceof dev.galacticraft.mod.content.item.ModularRocketPartBlockItem partItem)) {
                continue;
            }
            dev.galacticraft.api.rocket.part.modular.RocketPartConfig partCfg = partItem.getConfig(stack);
            maxDiam = Math.max(maxDiam, Math.max(partCfg.diameter(), partCfg.topDiameter()));
            float rx = pt.getInt("RelX") + pt.getFloat("VisOffX");
            float ry = pt.getInt("RelY");
            float rz = pt.getInt("RelZ") + pt.getFloat("VisOffZ");
            totalLength = Math.max(totalLength, ry + Math.max(1.0F, (float) partCfg.heightBlocks()));
            var rm = dev.galacticraft.mod.client.render.rocket.part.RocketPartGuiPreviewRenderer.resolve(partCfg);
            if (rm == null) {
                continue;
            }
            float shroudScale = "interstage_engine_shroud".equals(partCfg.familyId()) ? 0.0F : 1.0F;
            visuals.add(new CarriedRocketPartVisual(rm.model(), rm.texture(), rx, ry, rz, shroudScale));
        }
        float cradleCenterZ = -(maxDiam * 0.5F + 0.44F);
        CarriedRocketRenderCache built = new CarriedRocketRenderCache(rocketTag, maxDiam, totalLength, cradleCenterZ, java.util.List.copyOf(visuals));
        if (CARRIED_ROCKET_CACHE.size() > 64) {
            CARRIED_ROCKET_CACHE.clear();
        }
        CARRIED_ROCKET_CACHE.put(entity.getId(), built);
        return built;
    }

    private static void renderRocketTransporterStrongback(
            ModularVehicleEntity entity,
            ObjMeshModel chassisModel,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight
    ) {
        VertexConsumer atlas = bufferSource.getBuffer(RenderType.entityCutoutNoCull(ATLAS_TEX));
        float erect = entity.getErectProgress();
        float tiltDeg = (1.0F - erect) * 90.0F;
        float tiltRad = (float) Math.toRadians(tiltDeg);

        // 1. Twin telescoping hydraulic lift cylinders connecting deck anchors (+-0.85, 1.42, 0.15)
        //    to boom lugs at distance L = 3.20 along the strongback (+Y in boom frame)
        float pivotY = 2.08F;
        float pivotZ = -3.85F;
        float lugDist = 3.20F;
        float lugWorldY = pivotY + lugDist * Mth.cos(tiltRad);
        float lugWorldZ = pivotZ + lugDist * Mth.sin(tiltRad);
        float baseY = 1.42F;
        float baseZ = 0.15F;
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

        // 2. Articulated Wavefront OBJ strongback truss boom, adaptive hydraulic clamp arms, and carried rocket
        poseStack.pushPose();
        poseStack.translate(0.0F, pivotY, pivotZ);
        poseStack.mulPose(Axis.XP.rotationDegrees(tiltDeg));

        ObjMeshModel.Group strongbackGroup = chassisModel.getGroup("strongback_boom");
        if (strongbackGroup != null) {
            strongbackGroup.render(poseStack, atlas, 1.0F, 1.0F, 1.0F, 1.0F, packedLight);
        }

        CarriedRocketRenderCache cached = null;
        if (entity.hasCarriedRocket()) {
            net.minecraft.nbt.CompoundTag rocketTag = entity.getCarriedRocketTag();
            if (rocketTag.contains("Parts", net.minecraft.nbt.Tag.TAG_LIST)) {
                cached = resolveCarriedRocketVisuals(entity, rocketTag);
            }
        }

        // 2b. Adaptive telescoping cross-beams + curved hydraulic clamp jaws closing/opening smoothly for 1x1..11x11 rockets!
        float clampRadius = Math.max(0.50F, entity.clientClampRadius);
        float openDeg = Mth.clamp(entity.clientClampOpenDeg, 0.0F, 35.0F);
        float armBaseX = Math.max(0.58F, clampRadius + 0.10F);
        float armScale = Mth.clamp(clampRadius * 0.92F, 0.52F, 4.80F);
        float armYScale = Mth.clamp(0.70F + clampRadius * 0.25F, 0.72F, 1.85F);
        float topStation = cached != null ? Mth.clamp(cached.totalLength - 0.85F, 2.80F, 6.45F) : 6.15F;
        float midStation = Mth.clamp((1.15F + topStation) * 0.5F, 1.95F, 3.85F);
        float botStation = Math.min(1.20F, midStation - 0.75F);

        ObjMeshModel.Group clampLeft = chassisModel.getGroup("clamp_arm_left");
        ObjMeshModel.Group clampRight = chassisModel.getGroup("clamp_arm_right");
        for (float stationY : new float[]{botStation, midStation, topStation}) {
            // Telescoping dark-steel saddle cross-beam extending from spine to +-armBaseX
            drawAtlasBox(poseStack, atlas, 1, 0, -armBaseX, stationY - 0.14F, -0.26F, armBaseX, stationY + 0.14F, 0.10F, packedLight);
            if (clampLeft != null) {
                poseStack.pushPose();
                poseStack.translate(-armBaseX, stationY, -0.18F);
                poseStack.mulPose(Axis.YP.rotationDegrees(openDeg));
                poseStack.scale(armScale, armYScale, armScale);
                clampLeft.render(poseStack, atlas, 1.0F, 1.0F, 1.0F, 1.0F, packedLight);
                poseStack.popPose();
            }
            if (clampRight != null) {
                poseStack.pushPose();
                poseStack.translate(armBaseX, stationY, -0.18F);
                poseStack.mulPose(Axis.YP.rotationDegrees(-openDeg));
                poseStack.scale(armScale, armYScale, armScale);
                clampRight.render(poseStack, atlas, 1.0F, 1.0F, 1.0F, 1.0F, packedLight);
                poseStack.popPose();
            }
        }

        if (cached != null) {
            float cradleCenterZ = cached.cradleCenterZ;
            for (CarriedRocketPartVisual part : cached.parts) {
                poseStack.pushPose();
                // -Z in boom frame is UP (+Y) when horizontal (tiltDeg = 90) and AFT (-Z) when upright (tiltDeg = 0)
                poseStack.translate(part.rx, part.ry + 0.22F, cradleCenterZ - part.rz);
                dev.galacticraft.mod.client.render.rocket.part.RocketPartMeshRenderer.render(
                        part.model,
                        part.texture,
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
                        part.shroudScaleY
                );
                poseStack.popPose();
            }
        }

        poseStack.popPose();
    }

    private static void renderScanLaserBeam(PoseStack ps, MultiBufferSource bufferSource) {
        VertexConsumer beam = bufferSource.getBuffer(GCRenderTypes.entityTranslucentNoDepthWrite(ROTOR_BLUR_TEX));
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
        if (VehicleRegistry.CHASSIS_ROCKET_TRANSPORTER.equals(chassisId)) {
            return MODEL_ROCKET_TRANSPORTER;
        }
        if (VehicleRegistry.CHASSIS_ASTRO_MINER.equals(chassisId)) {
            return MODEL_ASTRO_MINER;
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

    private static void renderPropellerBlurDiscStatic(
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

        if (VehicleRegistry.PART_VTOL_THRUSTER.equals(part.id()) || VehicleRegistry.PART_ION_THRUSTER.equals(part.id())) {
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

    private static void renderRotorBlurDiscStatic(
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
            ObjMeshModel trackObj = ObjModelLoader.getOrLoad(MODEL_HEAVY_TRACKS);
            float trackScale = size == VehicleSizeClass.LARGE ? 1.0F : (size == VehicleSizeClass.MEDIUM ? 0.68F : 0.54F);
            ps.pushPose();
            ps.translate(hubX, hubY, hubZ);
            ps.scale(trackScale, trackScale, trackScale);
            for (ObjMeshModel.Group g : trackObj.groups().values()) {
                g.render(ps, c, 1.0F, 1.0F, 1.0F, 1.0F, light);
            }
            ps.popPose();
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
