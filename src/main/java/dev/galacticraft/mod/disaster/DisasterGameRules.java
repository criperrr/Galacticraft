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

package dev.galacticraft.mod.disaster;

import dev.galacticraft.api.disaster.DisasterBlockDamageMode;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleFactory;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleRegistry;
import net.fabricmc.fabric.api.gamerule.v1.rule.EnumRule;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import org.jetbrains.annotations.NotNull;

/**
 * Galacticraft disaster-related world gamerules.
 */
public final class DisasterGameRules {
    private DisasterGameRules() {
    }

    public static final GameRules.Key<EnumRule<DisasterBlockDamageMode>> DISASTER_BLOCK_DAMAGE =
            GameRuleRegistry.register(
                    "gcDisasterBlockDamage",
                    GameRules.Category.MISC,
                    GameRuleFactory.createEnumRule(DisasterBlockDamageMode.TERRAIN_AND_GLASS)
            );

    public static @NotNull DisasterBlockDamageMode getBlockDamageMode(@NotNull ServerLevel level) {
        return level.getGameRules().getRule(DISASTER_BLOCK_DAMAGE).get();
    }

    public static void setBlockDamageMode(@NotNull ServerLevel level, @NotNull DisasterBlockDamageMode mode) {
        level.getGameRules().getRule(DISASTER_BLOCK_DAMAGE).set(mode, level.getServer());
    }

    public static void init() {
        // Ensures static GameRule registration during mod initialization.
    }
}
