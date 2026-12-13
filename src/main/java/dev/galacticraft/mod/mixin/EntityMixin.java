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

package dev.galacticraft.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.galacticraft.api.universe.celestialbody.CelestialBody;
import dev.galacticraft.mod.accessor.EntityAccessor;
import dev.galacticraft.mod.content.entity.damage.GCDamageTypes;
import dev.galacticraft.mod.events.GCEventHandlers;
import dev.galacticraft.mod.misc.footprint.Footprint;
import dev.galacticraft.mod.suit.SuitProtectionCalculator;
import dev.galacticraft.mod.tag.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(Entity.class)
public abstract class EntityMixin implements EntityAccessor {
    private @Unique double distanceSinceLastStep;
    private @Unique int lastStep = -1;
    private @Unique int timeInAcid = 0;
    private @Unique byte gc$lastCustomFluidMask = 0;
    private @Unique final BlockPos.MutableBlockPos gc$fluidScanPos = new BlockPos.MutableBlockPos();

    @Shadow
    public abstract AABB getBoundingBox();

    @Shadow
    public abstract Vec3 getDeltaMovement();

    @Shadow
    private float yRot;

    @Shadow
    private float xRot;

    @Shadow
    private Level level;

//    @Inject(method = "findDimensionEntryPoint", at = @At("HEAD"), cancellable = true)
//    private void getTeleportTargetGC(ServerLevel destination, CallbackInfoReturnable<PortalInfo> cir) {
//        if (destination.dimension().equals(GCDimensions.MOON) || this.level.dimension().equals(GCDimensions.MOON)) { //TODO lander/parachute stuff
//            BlockPos pos = destination.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, destination.getSharedSpawnPos());
//            cir.setReturnValue(new PortalInfo(new Vec3((double) pos.getX() + 0.5D, pos.getY(), (double) pos.getZ() + 0.5D), this.getDeltaMovement(), this.yRot, this.xRot));
//        }
//    }

    @Shadow
    public abstract boolean updateFluidHeightAndDoFluidPushing(TagKey<Fluid> tag, double d);

    @Shadow
    public abstract boolean isOnFire();

    @Shadow
    private Vec3 position;

    @Shadow
    protected UUID uuid;

    @Shadow
    public abstract boolean isAlwaysTicking();

    @Shadow
    private int id;

    @Shadow
    public abstract DamageSources damageSources();

    @Shadow
    public abstract boolean hurt(DamageSource source, float amount);

    @Shadow
    public abstract void playSound(SoundEvent sound, float volume, float pitch);

    @Shadow
    public abstract double getX();

    @Shadow
    public abstract double getY();

    @Shadow
    public abstract double getZ();

    @Shadow
    public abstract Level level();

    @Shadow
    public abstract @Nullable Entity getVehicle();

    @Shadow
    public abstract float getYRot();

    @Shadow
    public abstract UUID getUUID();

    @Shadow
    @Final
    protected RandomSource random;

    @Shadow
    public abstract Vec3 position();

    @Shadow
    public abstract EntityType<?> getType();

    @Shadow
    @Final
    protected abstract void discard();

    @Unique
    private static final byte GC$FLUID_OIL = 1;
    @Unique
    private static final byte GC$FLUID_FUEL = 2;
    @Unique
    private static final byte GC$FLUID_ACID = 4;

    @Unique
    private byte gc$scanCustomFluidsInBox() {
        AABB box = this.getBoundingBox().deflate(0.001D);
        int minX = Mth.floor(box.minX);
        int maxX = Mth.ceil(box.maxX);
        int minY = Mth.floor(box.minY);
        int maxY = Mth.ceil(box.maxY);
        int minZ = Mth.floor(box.minZ);
        int maxZ = Mth.ceil(box.maxZ);
        if (!this.level.hasChunksAt(minX, minZ, maxX, maxZ)) {
            return 0;
        }
        byte mask = 0;
        BlockPos.MutableBlockPos cursor = this.gc$fluidScanPos;
        for (int x = minX; x < maxX; x++) {
            for (int y = minY; y < maxY; y++) {
                for (int z = minZ; z < maxZ; z++) {
                    cursor.set(x, y, z);
                    FluidState fs = this.level.getFluidState(cursor);
                    if (fs.isEmpty()) {
                        continue;
                    }
                    Fluid type = fs.getType();
                    if (type == Fluids.WATER || type == Fluids.FLOWING_WATER || type == Fluids.LAVA || type == Fluids.FLOWING_LAVA) {
                        continue;
                    }
                    if ((mask & GC$FLUID_OIL) == 0 && fs.is(GCFluidTags.OIL)) {
                        mask |= GC$FLUID_OIL;
                    }
                    if ((mask & GC$FLUID_FUEL) == 0 && fs.is(GCFluidTags.FUEL)) {
                        mask |= GC$FLUID_FUEL;
                    }
                    if ((mask & GC$FLUID_ACID) == 0 && fs.is(GCFluidTags.SULFURIC_ACID)) {
                        mask |= GC$FLUID_ACID;
                    }
                    if (mask == (GC$FLUID_OIL | GC$FLUID_FUEL | GC$FLUID_ACID)) {
                        return mask;
                    }
                }
            }
        }
        return mask;
    }

    @Inject(method = "updateInWaterStateAndDoWaterCurrentPushing", at = @At("TAIL"))
    private void checkWaterStateGC(CallbackInfo ci) {
        byte presentMask = this.gc$scanCustomFluidsInBox();
        byte checkMask = (byte) (presentMask | this.gc$lastCustomFluidMask);
        this.gc$lastCustomFluidMask = presentMask;
        if (checkMask == 0) {
            this.timeInAcid = 0;
            return;
        }

        boolean invulnerable = (Object) this instanceof Player p && p.getAbilities().invulnerable;
        boolean inOil = (checkMask & GC$FLUID_OIL) != 0 && this.updateFluidHeightAndDoFluidPushing(GCFluidTags.OIL, 0.0028d);
        boolean inFuel = (checkMask & GC$FLUID_FUEL) != 0 && this.updateFluidHeightAndDoFluidPushing(GCFluidTags.FUEL, 0.0028d);
        if (inOil || inFuel) {
            if (!this.level.isClientSide && this.isOnFire()) {
                this.level.explode((Entity) (Object) this, position.x, position.y, position.z, 0f, Level.ExplosionInteraction.NONE);
                if (!invulnerable) {
                    this.hurt(this.damageSources().source(GCDamageTypes.OIL_BOOM), 20.0F);
                }
            }
        }

        boolean inAcid = (checkMask & GC$FLUID_ACID) != 0 && this.updateFluidHeightAndDoFluidPushing(GCFluidTags.SULFURIC_ACID, 0.0028d);
        if (inAcid) {
            boolean suitProtected = (Object) this instanceof LivingEntity living
                    && SuitProtectionCalculator.calculate(living).isProtectedFromAcid(false);
            // The entity enters an acid fluid, this entity needs to take damage unless protected
            if (!invulnerable && !suitProtected && !this.getType().is(GCEntityTypeTags.IMMUNE_TO_ACID)) {
                boolean damage = this.timeInAcid >= 30;
                boolean playSound = true;
                if (!this.level.isClientSide && damage && ((Object) this instanceof Projectile || this.getType().is(GCEntityTypeTags.SENSITIVE_TO_ACID))) {
                    this.discard();
                    return;
                }

                if ((Object) this instanceof ItemEntity itemEntity) {
                    ItemStack itemStack = itemEntity.getItem();
                    if (itemStack.is(GCItemTags.ACID_RESISTANT)) {
                        damage = false;
                        playSound = false;
                    } else if (damage && !this.level.isClientSide) {
                        damage = !GCEventHandlers.sulfuricAcidTransformItem(itemEntity, itemStack);
                    }
                } else {
                    damage = true;
                }

                if (!this.level.isClientSide && damage) {
                    this.hurt(this.damageSources().source(GCDamageTypes.SULFURIC_ACID), 2.0F);
                }
                if (playSound && this.timeInAcid % 5 == 0) {
                    this.sulfuricAcidEffects();
                }
            }
            ++this.timeInAcid;
        } else {
            this.timeInAcid = 0;
        }
    }

    @Unique
    private void sulfuricAcidEffects() {
        this.playSound(SoundEvents.LAVA_EXTINGUISH, 0.7F, 1.6F + (level.getRandom().nextFloat() - level.getRandom().nextFloat()) * 0.4F);
        for (int i = 0; i < 4; i++) {
            level.addParticle(ParticleTypes.WHITE_SMOKE, true, this.getX() + level.random.nextDouble() - 0.5, Mth.ceil(this.getY()), this.getZ() + level.random.nextDouble() - 0.5, 0.0D, 0.0D, 0.0D);
        }
    }

    // GC 4 ticks footprints on the client and server, however we will just do it on the server
    @Inject(method = "move", at = @At("HEAD"))
    private void tickFootprints(MoverType type, Vec3 motion, CallbackInfo ci) {
        if (!this.getType().is(GCEntityTypeTags.HAS_FOOTPRINTS)) {
            return;
        } else if ((Object) this instanceof Player player && player.getAbilities().flying) {
            return;
        } else if (this.getVehicle() != null) {
            return;
        }
        // The entity has footprints, is not flying and is not riding anything

        double motionSqrd = motion.horizontalDistanceSqr();
        Holder<DimensionType> dimensionType = this.level.dimensionTypeRegistration();

        // Check that the entity is moving fast enough and is in a footprint dimension
        if (motionSqrd > 0.001D && dimensionType.is(GCDimensionTypeTags.FOOTPRINTS_DIMENSIONS)) {
            // If it has been long enough since the last step
            if (this.galacticraft$getDistanceSinceLastStep() > 0.35D) {
                float rotation = this.getYRot() * Mth.DEG_TO_RAD;

                // Set the footprint position to the block below
                Vector3d pos = new Vector3d(
                        this.getX() + this.galacticraft$getLastStep() * Mth.cos(rotation) * 0.25D,
                        Math.floor(this.getY()),
                        this.getZ() + this.galacticraft$getLastStep() * Mth.sin(rotation) * 0.25D
                );
                pos = Footprint.getFootprintPosition(this.level, rotation - Mth.PI, pos, this.position());

                BlockPos blockPos = new BlockPos(Mth.floor(pos.x), Mth.floor(pos.y - 0.05D), Mth.floor(pos.z));
                BlockState state = this.level.getBlockState(blockPos);

                // If the block below is the moon block
                if (state.is(GCBlockTags.FOOTPRINTS)) {
                    long chunkKey = ChunkPos.asLong(SectionPos.blockToSectionCoord(pos.x), SectionPos.blockToSectionCoord(pos.z));
                    short age = (short) (this.level.getGameTime() % 20);
                    this.level.galacticraft$getFootprintManager().addFootprint(chunkKey, new Footprint(dimensionType.unwrapKey().get().location(), pos, rotation, age, this.getUUID()));
                }

                // Change the sign of the lastStep variable
                this.galacticraft$swapLastStep();
                this.galacticraft$setDistanceSinceLastStep(0);
            } else {
                this.galacticraft$setDistanceSinceLastStep(this.galacticraft$getDistanceSinceLastStep() + motionSqrd);
            }
        }
    }

    @Override
    public double galacticraft$getDistanceSinceLastStep() {
        return this.distanceSinceLastStep;
    }

    @Override
    public void galacticraft$setDistanceSinceLastStep(double distanceSinceLastStep) {
        this.distanceSinceLastStep = distanceSinceLastStep;
    }

    @Override
    public int galacticraft$getLastStep() {
        return this.lastStep;
    }

    @Override
    public void galacticraft$swapLastStep() {
        this.lastStep = -this.lastStep;
    }

    @WrapOperation(
            method = "checkBelowWorld",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/Entity;onBelowWorld()V"
            )
    )
    @SuppressWarnings({"rawtypes", "unchecked"})
    private void galacticraft$onBelowWorld(
            Entity entity,
            Operation<Void> original
    ) {
        if (!entity.getType().is(GCEntityTypeTags.CAN_REENTER_ATMOSPHERE)) {
            original.call(entity);
            return;
        }

        if (!(entity.level() instanceof ServerLevel currentLevel)) {
            original.call(entity);
            return;
        }

        Holder<CelestialBody<?, ?>> holder = currentLevel.galacticraft$getCelestialBody();

        CelestialBody<?, ?> fromBody = holder != null ? holder.value() : null;

        if (fromBody == null || !fromBody.isSatellite()) {
            original.call(entity);
            return;
        }

        // Orbital space stations operate in zero-g vacuum: players never drop back to the parent planet
        // or take void damage; the orbital safety envelope gently returns them toward the station core.
        if (entity instanceof Player) {
            entity.resetFallDistance();
            return;
        }

        original.call(entity);
    }
}
