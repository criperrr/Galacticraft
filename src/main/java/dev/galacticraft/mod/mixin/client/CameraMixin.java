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

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.galacticraft.mod.client.render.astro.ClientTelescopeController;
import dev.galacticraft.mod.client.render.rocket.ClientRocketRemoteController;
import dev.galacticraft.mod.client.render.vehicle.ClientDroneRemoteController;
import dev.galacticraft.mod.content.block.entity.CryogenicChamberBlockEntity;
import dev.galacticraft.mod.content.block.entity.CryogenicChamberPartBlockEntity;
import dev.galacticraft.mod.content.block.special.CryogenicChamberBlock;
import dev.galacticraft.mod.tag.GCFluidTags;
import net.minecraft.client.Camera;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Shadow
    protected abstract void setPosition(Vec3 vec3);

    @Shadow
    protected abstract void move(float x, float y, float z);

    @Shadow
    protected abstract float getXRot();

    @Shadow
    protected abstract float getYRot();

    @Unique
    private static float sleepDirectionToRotationCryo(Direction direction) {
        return switch (direction) {
            default -> 0.0F;
            case EAST -> 90.0F;
            case SOUTH -> 180.0F;
            case WEST -> 270.0F;
        };
    }

    @Inject(method = "setup", at = @At("TAIL"))
    private void gc$rotateCamera(BlockGetter blockGetter, Entity entity, boolean detached, boolean thirdPersonReverse, float partialTicks, CallbackInfo ci) {
        if (ClientTelescopeController.isActive()) {
            this.setRotation(ClientTelescopeController.getAimYaw(), ClientTelescopeController.getAimPitch());
            this.setPosition(ClientTelescopeController.getCameraPosition());
            return;
        }
        if (ClientDroneRemoteController.isActive()) {
            this.setRotation(ClientDroneRemoteController.getCameraYaw(partialTicks), ClientDroneRemoteController.getCameraPitch(partialTicks));
            this.setPosition(ClientDroneRemoteController.getCameraPosition(partialTicks));
            return;
        }
        if (ClientRocketRemoteController.isActive()) {
            this.setRotation(ClientRocketRemoteController.getCameraYaw(partialTicks), ClientRocketRemoteController.getCameraPitch(partialTicks));
            this.setPosition(ClientRocketRemoteController.getCameraPosition(partialTicks));
            return;
        }
        if (entity instanceof Player player && player.isInCryoSleep()) {
            var x = Mth.floor(entity.getX());
            var y = Mth.floor(entity.getY());
            var z = Mth.floor(entity.getZ());
            var blockEntity = entity.level().getBlockEntity(new BlockPos(x, y, z));

            if (blockEntity instanceof CryogenicChamberPartBlockEntity partBlockEntity) {
                blockEntity = partBlockEntity.getLevel().getBlockEntity(partBlockEntity.basePos);
            }
            if (blockEntity instanceof CryogenicChamberBlockEntity) {
                var sleepTimer = player.getSleepTimer();
                var yRot = (sleepTimer - 50) + sleepDirectionToRotationCryo(blockEntity.getBlockState().getValue(CryogenicChamberBlock.FACING));

                if (sleepTimer < 100) {
                    yRot += partialTicks;
                }
                entity.xRotO = 45.0F;
                this.setRotation(yRot, 0.0F);
                this.move(-4.1F, 0.3F, 0.0F);
                return;
            }
        }

        // Pure rotational Trauma² planetary disaster vibration (never clips walls or fights mouse aim)
        if (entity != null
                && !entity.isSpectator()
                && !net.minecraft.client.Minecraft.getInstance().isPaused()
                && !dev.galacticraft.mod.client.gui.screen.manual.AstroCamController.isActive()
                && !(entity.getVehicle() instanceof dev.galacticraft.mod.content.entity.vehicle.ModularRocketFlightEntity)
                && dev.galacticraft.mod.client.disaster.DisasterCameraShake.hasActiveShake()) {
            float dYaw = dev.galacticraft.mod.client.disaster.DisasterCameraShake.getYawOffset(partialTicks);
            float dPitch = dev.galacticraft.mod.client.disaster.DisasterCameraShake.getPitchOffset(partialTicks);
            this.setRotation(this.getYRot() + dYaw, Mth.clamp(this.getXRot() + dPitch, -90.0F, 90.0F));
        }
    }

    @ModifyExpressionValue(method = "getFluidInCamera", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/material/FluidState;is(Lnet/minecraft/tags/TagKey;)Z", ordinal = 0))
    private boolean gc$getFluidInCamera(boolean original, @Local FluidState fluidState) {
        return original || fluidState.is(GCFluidTags.OIL) || fluidState.is(GCFluidTags.FUEL) || fluidState.is(GCFluidTags.SULFURIC_ACID);
    }
}