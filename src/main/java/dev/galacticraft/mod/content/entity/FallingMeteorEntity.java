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

package dev.galacticraft.mod.content.entity;

import dev.galacticraft.mod.disaster.DisasterDamagePipeline;
import net.minecraft.core.Position;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import static dev.galacticraft.mod.content.entity.damage.GCDamageTypes.METEOR_STRIKE;

public class FallingMeteorEntity extends Entity {
    private static final EntityDataAccessor<Integer> DATA_SIZE = SynchedEntityData.defineId(FallingMeteorEntity.class, EntityDataSerializers.INT);
    private ResourceLocation sourceDisasterId = DisasterDamagePipeline.NATURAL_METEOR_ID;

    public FallingMeteorEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public int getSize() {
        return this.entityData.get(DATA_SIZE);
    }

    public void setSize(int size) {
        this.entityData.set(DATA_SIZE, Mth.clamp(size, 1, 7));
    }

    public @NotNull ResourceLocation getSourceDisasterId() {
        return this.sourceDisasterId;
    }

    public void setSourceDisasterId(@NotNull ResourceLocation sourceDisasterId) {
        this.sourceDisasterId = sourceDisasterId;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        // Ensure falling meteors remain visible across wide render distances up to 352 blocks away
        return distance < 123904.0;
    }

    private void fallTo(Position position) {
        if (this.level() instanceof ServerLevel serverLevel) {
            DisasterDamagePipeline.handleMeteorImpact(serverLevel, this, position, this.getSize(), this.sourceDisasterId);
        } else {
            this.discard();
        }
    }

    private void onImpact(HitResult hitResult) {
        if (hitResult instanceof EntityHitResult entityHitResult) {
            float directDamage = 12.0F + this.getSize() * 6.0F;
            entityHitResult.getEntity().hurt(this.damageSources().source(METEOR_STRIKE), directDamage);
        }

        this.fallTo(hitResult.getLocation());
    }

    private void spawnParticles() {
        if (this.level().isClientSide && this.isAlive()) {
            int size = this.getSize();
            Vec3 motion = this.getDeltaMovement();
            double x = this.getX();
            double y = this.getY() + 0.5;
            double z = this.getZ();
            int steps = Math.min(8, 2 + size);
            double spread = 0.35 + size * 0.16;

            // Long-range fiery contrail scaled to meteor size class (1..7)
            for (int i = 0; i < steps; i++) {
                double progress = (double) i / (double) steps;
                double px = x - motion.x * progress + (this.random.nextDouble() - 0.5) * spread;
                double py = y - motion.y * progress + (this.random.nextDouble() - 0.5) * spread;
                double pz = z - motion.z * progress + (this.random.nextDouble() - 0.5) * spread;

                this.level().addAlwaysVisibleParticle(
                        ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        true,
                        px, py, pz,
                        -motion.x * 0.08 + (this.random.nextDouble() - 0.5) * 0.04,
                        0.04 + size * 0.008,
                        -motion.z * 0.08 + (this.random.nextDouble() - 0.5) * 0.04
                );
                if (i % 2 == 0 || size >= 4) {
                    this.level().addAlwaysVisibleParticle(
                            ParticleTypes.LARGE_SMOKE,
                            true,
                            px, py, pz,
                            -motion.x * 0.15,
                            -motion.y * 0.1,
                            -motion.z * 0.15
                    );
                }
                this.level().addAlwaysVisibleParticle(
                        ParticleTypes.FLAME,
                        true,
                        px, py, pz,
                        -motion.x * 0.22 + (this.random.nextDouble() - 0.5) * 0.10,
                        -motion.y * 0.16,
                        -motion.z * 0.22 + (this.random.nextDouble() - 0.5) * 0.10
                );
            }
            if (size >= 3 || this.random.nextInt(2) == 0) {
                this.level().addAlwaysVisibleParticle(
                        ParticleTypes.LAVA,
                        true,
                        x + (this.random.nextDouble() - 0.5) * spread * 0.5,
                        y,
                        z + (this.random.nextDouble() - 0.5) * spread * 0.5,
                        (this.random.nextDouble() - 0.5) * 0.25,
                        0.12,
                        (this.random.nextDouble() - 0.5) * 0.25
                );
            }
        }
    }

    @Override
    protected double getDefaultGravity() {
        return 0.035;
    }

    @Override
    public void tick() {
        super.tick();

        if (!this.level().isClientSide) {
            if (this.tickCount > 400) {
                this.discard();
                return;
            }
            if (this.tickCount % 12 == 1) {
                var body = this.level().galacticraft$getCelestialBody();
                boolean hasAtmosphere = body == null || body.value().atmosphere().pressure() >= 0.005F;
                if (hasAtmosphere) {
                    this.level().playSound(
                            null,
                            this.getX(), this.getY(), this.getZ(),
                            SoundEvents.FIREWORK_ROCKET_LAUNCH,
                            SoundSource.WEATHER,
                            2.5F,
                            0.45F + this.random.nextFloat() * 0.15F
                    );
                }
            }
            HitResult hitResult = ProjectileUtil.getHitResultOnMoveVector(this, Entity::canBeHitByProjectile);
            if (hitResult.getType() != HitResult.Type.MISS) {
                this.onImpact(hitResult);
                return;
            } else if (this.onGround() || this.verticalCollision || this.horizontalCollision) {
                this.fallTo(this.position());
                return;
            }
        }

        this.setRot(this.getYRot() + 4.5f, this.getXRot() + 5.5f);

        this.applyGravity();
        this.move(MoverType.SELF, this.getDeltaMovement());
        this.handlePortal();

        this.spawnParticles();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder compositeStateBuilder) {
        compositeStateBuilder.define(DATA_SIZE, 1);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {
        if (compound.contains("Size")) {
            this.setSize(compound.getInt("Size"));
        }
        if (compound.contains("SourceDisaster")) {
            ResourceLocation parsed = ResourceLocation.tryParse(compound.getString("SourceDisaster"));
            if (parsed != null) {
                this.sourceDisasterId = parsed;
            }
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
        compound.putInt("Size", this.getSize());
        compound.putString("SourceDisaster", this.sourceDisasterId.toString());
    }
}
