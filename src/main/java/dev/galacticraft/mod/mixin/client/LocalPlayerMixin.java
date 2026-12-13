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

package dev.galacticraft.mod.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.authlib.GameProfile;
import dev.galacticraft.api.entity.ControllableEntity;
import dev.galacticraft.api.entity.IgnoreShift;
import dev.galacticraft.api.entity.orbital.ZeroGPropulsionProvider;
import dev.galacticraft.api.gravity.GravityFieldLookup;
import dev.galacticraft.mod.client.render.astro.ClientTelescopeController;
import dev.galacticraft.mod.client.render.rocket.ClientRocketRemoteController;
import dev.galacticraft.mod.client.render.vehicle.ClientDroneRemoteController;
import dev.galacticraft.mod.content.entity.orbital.OrbitalZeroGMovementHelper;
import dev.galacticraft.mod.content.entity.vehicle.AbstractLanderEntity;
import dev.galacticraft.mod.content.entity.vehicle.AdvancedVehicle;
import dev.galacticraft.mod.content.entity.vehicle.ModularRocketFlightEntity;
import dev.galacticraft.mod.content.entity.vehicle.RocketEntity;
import dev.galacticraft.mod.content.item.RocketItem;
import dev.galacticraft.mod.network.c2s.ControlEntityPayload;
import dev.galacticraft.mod.network.c2s.ModularRocketControlPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(EnvType.CLIENT)
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin extends AbstractClientPlayer {
    @Shadow
    @Final
    protected Minecraft minecraft;
    @Shadow
    public Input input;

    @Unique
    private boolean gc$wasFlying = false;
    @Unique
    private boolean gc$ignoreJumpUntilRelease = false;
    @Unique
    private boolean gc$wasSendingModularInput = false;
    @Unique
    private boolean gc$wasSendingControlInput = false;
    @Unique
    private int gc$lastControlledEntityId = -1;
    @Unique
    private int gc$rcsPacketCooldown = 0;

    public LocalPlayerMixin(ClientLevel clientLevel, GameProfile gameProfile) {
        super(clientLevel, gameProfile);
    }

    @Inject(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/AbstractClientPlayer;aiStep()V"))
    private void gc$handleZeroGPreTravel(CallbackInfo ci) {
        if (ClientTelescopeController.isActive() || ClientDroneRemoteController.isActive() || ClientRocketRemoteController.isActive()) {
            this.input.forwardImpulse = 0.0F;
            this.input.leftImpulse = 0.0F;
            this.input.up = false;
            this.input.down = false;
            this.input.left = false;
            this.input.right = false;
            this.input.jumping = false;
            this.input.shiftKeyDown = false;
            Vec3 dm = this.getDeltaMovement();
            this.setDeltaMovement(0.0, Math.min(0.0, dm.y), 0.0);
            return;
        }
        boolean isZeroG = GravityFieldLookup.isZeroGravity(this.level(), this.getX(), this.getY() + 0.5D, this.getZ());
        boolean isFlying = this.getAbilities().flying;
        if (isZeroG) {
            if (this.gc$wasFlying && !isFlying) {
                Vec3 dm = this.getDeltaMovement();
                if (dm.y > 0.0D) {
                    this.setDeltaMovement(dm.x, 0.0D, dm.z);
                }
                this.gc$ignoreJumpUntilRelease = true;
            }
            if (!this.input.jumping) {
                this.gc$ignoreJumpUntilRelease = false;
            }
            if (!isFlying && !this.onGround() && !this.isPassenger() && !ZeroGPropulsionProvider.isAnyMagneticallyAnchored(this)) {
                boolean insideStation = OrbitalZeroGMovementHelper.isInsideStationContext(this.level(), this);
                boolean hasOpenVacuumRcs = !insideStation && ZeroGPropulsionProvider.canAnyPropelInOpenVacuum(this);
                boolean canPropel = insideStation || hasOpenVacuumRcs || ZeroGPropulsionProvider.hasAnyActiveTether(this);
                if (this.gc$rcsPacketCooldown > 0) {
                    this.gc$rcsPacketCooldown--;
                }
                if (canPropel) {
                    boolean stabilizeHeld = this.minecraft.screen == null && dev.galacticraft.mod.client.GCKeyBinds.RCS_STABILIZE.isDown();
                    double forward = this.input.forwardImpulse;
                    double strafe = this.input.leftImpulse;
                    double vertical = ((this.input.jumping && !this.gc$ignoreJumpUntilRelease) ? 1.0D : 0.0D)
                            - (this.input.shiftKeyDown ? 1.0D : 0.0D);
                    boolean thrustInput = (forward != 0.0D || strafe != 0.0D || vertical != 0.0D);
                    if (stabilizeHeld && ZeroGPropulsionProvider.canAnyPropelInOpenVacuum(this)) {
                        Vec3 dm = this.getDeltaMovement();
                        double speedSq = dm.lengthSqr();
                        if (speedSq > 0.00015D) {
                            this.setDeltaMovement(dm.x * 0.80D, dm.y * 0.80D, dm.z * 0.80D);
                            dev.galacticraft.mod.client.sounds.ClientHazardAudioController.setRcsFiring(true);
                            if (this.gc$rcsPacketCooldown == 0) {
                                this.gc$rcsPacketCooldown = 4;
                                ClientPlayNetworking.send(new dev.galacticraft.mod.network.c2s.RcsThrustPayload(
                                        dev.galacticraft.mod.network.c2s.RcsThrustPayload.MODE_STABILIZE,
                                        (float) Mth.clamp(Math.sqrt(speedSq) * 2.5D, 0.35D, 1.25D)
                                ));
                            }
                        } else if (speedSq > 0.0D) {
                            this.setDeltaMovement(0.0D, 0.0D, 0.0D);
                        }
                    } else if (thrustInput) {
                        float yawRad = this.getYRot() * Mth.DEG_TO_RAD;
                        float pitchRad = this.getXRot() * Mth.DEG_TO_RAD;
                        float cosPitch = Mth.cos(pitchRad);
                        double fx = -Mth.sin(yawRad) * cosPitch;
                        double fy = -Mth.sin(pitchRad);
                        double fz = Mth.cos(yawRad) * cosPitch;
                        double lx = Mth.cos(yawRad);
                        double lz = Mth.sin(yawRad);

                        double thrust = hasOpenVacuumRcs ? 0.025D : 0.022D;
                        double verticalThrust = hasOpenVacuumRcs ? 0.020D : 0.016D;
                        double ax = (fx * forward + lx * strafe) * thrust;
                        double ay = (fy * forward) * thrust + vertical * verticalThrust;
                        double az = (fz * forward + lz * strafe) * thrust;

                        Vec3 dm = this.getDeltaMovement();
                        this.setDeltaMovement(
                                Mth.clamp(dm.x + ax, -0.7D, 0.7D),
                                Mth.clamp(dm.y + ay, -0.7D, 0.7D),
                                Mth.clamp(dm.z + az, -0.7D, 0.7D)
                        );
                        if (hasOpenVacuumRcs) {
                            dev.galacticraft.mod.client.sounds.ClientHazardAudioController.setRcsFiring(true);
                            if (this.gc$rcsPacketCooldown == 0) {
                                this.gc$rcsPacketCooldown = 4;
                                float mag = (float) Math.sqrt(forward * forward + strafe * strafe + vertical * vertical);
                                ClientPlayNetworking.send(new dev.galacticraft.mod.network.c2s.RcsThrustPayload(
                                        dev.galacticraft.mod.network.c2s.RcsThrustPayload.MODE_THRUST,
                                        Mth.clamp(mag, 0.40F, 1.40F)
                                ));
                            }
                        }
                    }
                    // Zero vanilla horizontal impulses so LivingEntity#travel does not double-accelerate.
                    this.input.forwardImpulse = 0.0F;
                    this.input.leftImpulse = 0.0F;
                } else {
                    // Open vacuum outside station without active EVA propulsion: keep swimming pose, block propulsion.
                    this.input.forwardImpulse = 0.0F;
                    this.input.leftImpulse = 0.0F;
                }
            }
        } else {
            this.gc$ignoreJumpUntilRelease = false;
            if (this.gc$rcsPacketCooldown > 0) {
                this.gc$rcsPacketCooldown--;
            }
            // Low-gravity cold-gas EVA RCS thruster assist (Moon 0.16g, Mars/Mercury 0.38g, outer moons <= 0.45g)
            if (!isFlying
                    && !this.onGround()
                    && !this.isPassenger()
                    && !this.isInWater()
                    && dev.galacticraft.mod.attachments.PlayerVisorAttachment.isRcsEnabled(this)
                    && ZeroGPropulsionProvider.canAnyPropelInOpenVacuum(this)) {
                float effGrav = GravityFieldLookup.getEffectiveGravity(this.level(), this.getX(), this.getY() + 0.5D, this.getZ());
                if (effGrav > 0.005F && effGrav <= dev.galacticraft.mod.network.c2s.RcsThrustPayload.MAX_LOW_G_OPERATING_GRAVITY) {
                    boolean stabilizeHeld = this.minecraft.screen == null && dev.galacticraft.mod.client.GCKeyBinds.RCS_STABILIZE.isDown();
                    boolean jetpackHeld = this.input.jumping && !this.gc$ignoreJumpUntilRelease;
                    if (stabilizeHeld) {
                        Vec3 dm = this.getDeltaMovement();
                        if (dm.y < -0.06D || dm.horizontalDistanceSqr() > 0.002D) {
                            this.setDeltaMovement(dm.x * 0.86D, Math.max(dm.y + 0.045D, -0.06D), dm.z * 0.86D);
                            dev.galacticraft.mod.client.sounds.ClientHazardAudioController.setRcsFiring(true);
                            if (this.gc$rcsPacketCooldown == 0) {
                                this.gc$rcsPacketCooldown = 4;
                                ClientPlayNetworking.send(new dev.galacticraft.mod.network.c2s.RcsThrustPayload(
                                        dev.galacticraft.mod.network.c2s.RcsThrustPayload.MODE_STABILIZE,
                                        0.85F
                                ));
                            }
                        }
                    } else if (jetpackHeld) {
                        Vec3 dm = this.getDeltaMovement();
                        // Scale lift smoothly against local gravity (stronger margin on Moon 0.16g, controlled climb on Mars 0.38g)
                        double lift = 0.052D + (0.45D - effGrav) * 0.045D;
                        double nextVy = Math.min(dm.y + lift, 0.34D);

                        float yawRad = this.getYRot() * Mth.DEG_TO_RAD;
                        double forward = this.input.forwardImpulse;
                        double strafe = this.input.leftImpulse;
                        double fx = -Mth.sin(yawRad);
                        double fz = Mth.cos(yawRad);
                        double lx = Mth.cos(yawRad);
                        double lz = Mth.sin(yawRad);
                        double ax = (fx * forward + lx * strafe) * 0.018D;
                        double az = (fz * forward + lz * strafe) * 0.018D;

                        this.setDeltaMovement(
                                Mth.clamp(dm.x + ax, -0.45D, 0.45D),
                                nextVy,
                                Mth.clamp(dm.z + az, -0.45D, 0.45D)
                        );
                        dev.galacticraft.mod.client.sounds.ClientHazardAudioController.setRcsFiring(true);
                        if (this.gc$rcsPacketCooldown == 0) {
                            this.gc$rcsPacketCooldown = 4;
                            ClientPlayNetworking.send(new dev.galacticraft.mod.network.c2s.RcsThrustPayload(
                                    dev.galacticraft.mod.network.c2s.RcsThrustPayload.MODE_THRUST,
                                    1.0F
                            ));
                        }
                    }
                }
            }
        }
        this.gc$wasFlying = isFlying;
    }

    @Inject(method = "aiStep", at = @At("RETURN"))
    private void gcRocketJumpCheck(CallbackInfo ci) {
        if (this.isPassenger() && this.getVehicle() instanceof ControllableEntity controllable) {
            Entity vehicle = this.getVehicle();
            if (vehicle != null && vehicle.getId() != this.gc$lastControlledEntityId) {
                this.gc$lastControlledEntityId = vehicle.getId();
                this.gc$wasSendingControlInput = false;
            }
            boolean invertControls = this.minecraft.options.getCameraType().isFirstPerson();
            controllable.inputTick(input.leftImpulse, input.forwardImpulse, input.up, input.down, input.left, input.right, input.jumping, input.shiftKeyDown, invertControls);
            boolean hasActiveInput = Math.abs(input.leftImpulse) > 0.01F
                    || Math.abs(input.forwardImpulse) > 0.01F
                    || input.up || input.down || input.left || input.right
                    || input.jumping || input.shiftKeyDown;
            if (hasActiveInput || this.gc$wasSendingControlInput) {
                ClientPlayNetworking.send(new ControlEntityPayload(input.leftImpulse, input.forwardImpulse, input.up, input.down, input.left, input.right, input.jumping, input.shiftKeyDown, invertControls));
                this.gc$wasSendingControlInput = hasActiveInput;
            }
            this.gc$wasSendingModularInput = false;
        } else if (this.isPassenger() && this.getVehicle() instanceof ModularRocketFlightEntity modularRocket && this.minecraft.screen == null) {
            this.gc$wasSendingControlInput = false;
            this.gc$lastControlledEntityId = -1;
            float pitchInput = (this.input.up ? 1.0F : 0.0F) - (this.input.down ? 1.0F : 0.0F);
            float yawInput = (this.input.right ? 1.0F : 0.0F) - (this.input.left ? 1.0F : 0.0F);
            float throttleDelta = (this.input.jumping ? 1.0F : 0.0F) - (this.input.shiftKeyDown ? 1.0F : 0.0F);
            int flags = this.input.jumping ? ModularRocketControlPayload.FLAG_RETRO_BURN : 0;
            if (modularRocket.isOrbitalDockingPhase()) {
                long window = this.minecraft.getWindow().getWindow();
                if (org.lwjgl.glfw.GLFW.glfwGetKey(window, org.lwjgl.glfw.GLFW.GLFW_KEY_Q) == org.lwjgl.glfw.GLFW.GLFW_PRESS) {
                    flags |= ModularRocketControlPayload.FLAG_ROLL_LEFT;
                }
                if (org.lwjgl.glfw.GLFW.glfwGetKey(window, org.lwjgl.glfw.GLFW.GLFW_KEY_E) == org.lwjgl.glfw.GLFW.GLFW_PRESS) {
                    flags |= ModularRocketControlPayload.FLAG_ROLL_RIGHT;
                }
            }
            boolean hasActiveInput = Math.abs(pitchInput) > 0.01F || Math.abs(yawInput) > 0.01F || Math.abs(throttleDelta) > 0.01F || flags != 0;
            if (hasActiveInput || this.gc$wasSendingModularInput) {
                ClientPlayNetworking.send(new ModularRocketControlPayload(modularRocket.getId(), pitchInput, yawInput, throttleDelta, flags));
                this.gc$wasSendingModularInput = hasActiveInput;
            }
        } else {
            this.gc$wasSendingModularInput = false;
            this.gc$wasSendingControlInput = false;
            this.gc$lastControlledEntityId = -1;
        }
    }

    @ModifyReturnValue(method = "isCrouching", at = @At("RETURN"))
    private boolean gc$isCrouching(boolean original) {
        if (this.isPassenger() && this.getVehicle() instanceof IgnoreShift ignoreShift && ignoreShift.shouldIgnoreShiftExit()) {
            return false;
        }
        return this.isHoldingRocket() || original;
    }

    @ModifyReturnValue(method = "isShiftKeyDown", at = @At("RETURN"))
    private boolean gc$isShiftKeyDown(boolean original) {
        if (this.isPassenger() && this.getVehicle() instanceof IgnoreShift ignoreShift && ignoreShift.shouldIgnoreShiftExit()) {
            return false;
        }
        return this.isHoldingRocket() || original;
    }

    @Unique
    private boolean isHoldingRocket() {
        return this.getVehicle() == null && (this.getItemInHand(InteractionHand.MAIN_HAND).getItem() instanceof RocketItem || this.getItemInHand(InteractionHand.OFF_HAND).getItem() instanceof RocketItem);
    }

    @Inject(method = "move", at = @At("TAIL"))
    private void gc$footprints(MoverType type, Vec3 motion, CallbackInfo ci) {

    }

    @Inject(method = "startRiding", at = @At("TAIL"), cancellable = true)
    private void gc$enterAdvancedVehicle(Entity vehicle, boolean bl, CallbackInfoReturnable<Boolean> cir) {
        if (vehicle instanceof RocketEntity) {
            this.minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        } else if (vehicle instanceof AbstractLanderEntity || vehicle instanceof ModularRocketFlightEntity) {
            this.minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
    }

    @Inject(method = "removeVehicle", at = @At("HEAD"), cancellable = true)
    private void gc$exitAdvancedVehicle(CallbackInfo ci) {
        Entity vehicle = this.getVehicle();
        if (vehicle instanceof AdvancedVehicle || vehicle instanceof ModularRocketFlightEntity) {
            this.minecraft.options.setCameraType(CameraType.FIRST_PERSON);
        }
    }
}