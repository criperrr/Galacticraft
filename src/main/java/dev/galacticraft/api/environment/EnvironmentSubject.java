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

package dev.galacticraft.api.environment;

import dev.galacticraft.api.difficulty.GCModDifficulty;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/**
 * Unified survival environment evaluation contract shared by players and any
 * {@link LivingEntity} equipped with Galacticraft space suits and oxygen gear.
 */
@ApiStatus.Experimental
public interface EnvironmentSubject {
    /**
     * Immutable summary of an entity's evaluated planetary environment and suit protection.
     */
    record Evaluation(
            @NotNull GCModDifficulty difficulty,
            float ambientTempC,
            float pressureAtm,
            float radiationMSvPerHour,
            boolean sheltered,
            boolean vacuum,
            boolean hyperbaric,
            float suitMinSafeTempC,
            float suitMaxSafeTempC,
            boolean suitVacuumRated,
            float suitMaxPressureAtm,
            float suitRadiationShielding
    ) {
        public boolean isThermallySafe() {
            return this.sheltered || (this.ambientTempC >= this.suitMinSafeTempC && this.ambientTempC <= this.suitMaxSafeTempC);
        }

        public boolean isPressureSafe() {
            if (this.sheltered) {
                return true;
            }
            if (this.vacuum) {
                return this.suitVacuumRated;
            }
            if (this.hyperbaric) {
                return this.pressureAtm <= this.suitMaxPressureAtm;
            }
            return true;
        }

        public float effectiveRadiationMSvPerHour() {
            return Math.max(0.0F, this.radiationMSvPerHour * (1.0F - this.suitRadiationShielding));
        }
    }

    @FunctionalInterface
    interface Evaluator {
        @NotNull Evaluation evaluate(@NotNull ServerLevel level, @NotNull LivingEntity entity);
    }

    @NotNull LivingEntity asEntity();

    @NotNull Evaluation evaluateEnvironment(@NotNull ServerLevel level);

    /**
     * Evaluates planetary hazards and space-suit protection for any {@link LivingEntity}
     * (including {@code ServerPlayer} and non-player entities) with identical physics parity.
     */
    static @NotNull Evaluation evaluate(@NotNull ServerLevel level, @NotNull LivingEntity entity) {
        return Holder.evaluator.evaluate(level, entity);
    }

    /**
     * Wraps any {@link LivingEntity} in an {@link EnvironmentSubject} adapter.
     */
    static @NotNull EnvironmentSubject of(@NotNull LivingEntity entity) {
        return new EnvironmentSubject() {
            @Override
            public @NotNull LivingEntity asEntity() {
                return entity;
            }

            @Override
            public @NotNull Evaluation evaluateEnvironment(@NotNull ServerLevel level) {
                return evaluate(level, entity);
            }
        };
    }

    @ApiStatus.Internal
    final class Holder {
        private static volatile @NotNull Evaluator evaluator = (level, entity) -> new Evaluation(
                GCModDifficulty.NORMAL, 20.0F, 1.0F, 0.0F, true, false, false, 0.0F, 40.0F, false, 1.5F, 0.0F
        );

        private Holder() {
        }

        public static void setEvaluator(@NotNull Evaluator newEvaluator) {
            evaluator = newEvaluator;
        }
    }
}
