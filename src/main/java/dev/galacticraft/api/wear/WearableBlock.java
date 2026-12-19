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

package dev.galacticraft.api.wear;

import dev.galacticraft.api.APIConstants;
import dev.galacticraft.api.difficulty.GCModDifficulty;
import net.fabricmc.fabric.api.lookup.v1.block.BlockApiLookup;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Block-level maintenance and part-wear contract extending {@code dev.galacticraft.api.wear}.
 * Exposed on maintained machines and multiblock proxy voxels via Fabric {@link BlockApiLookup}
 * so disasters, tools, and autonomous repair systems can inspect, wear, and repair blocks
 * without depending on internal machine classes or requiring a {@code Player}.
 */
@ApiStatus.Experimental
public interface WearableBlock {
    BlockApiLookup<WearableBlock, @Nullable Direction> LOOKUP = BlockApiLookup.get(
            APIConstants.id("wearable_block"),
            WearableBlock.class,
            Direction.class
    );

    enum RepairContext {
        /** Field repair capped at {@link PartWearService#FIELD_REPAIR_CAP} (85%). */
        FIELD,
        /** Full workshop or hangar refurbishment restoring up to 100% integrity. */
        HANGAR
    }

    /**
     * Returns aggregate component integrity in the range {@code 0.0..100.0}.
     */
    float integrity();

    /**
     * Returns representative replacement parts required to service this block under {@code difficulty}.
     */
    @NotNull List<ItemStack> requiredRepairParts(@NotNull GCModDifficulty difficulty);

    /**
     * Applies environmental or disaster wear scaled by {@code difficulty}.
     *
     * @return {@code true} if wear was applied to at least one component
     */
    boolean applyWear(float baseWearAmount, @NotNull GCModDifficulty difficulty);

    /**
     * Performs a player-independent repair of worn components in this block.
     *
     * @param suppliedParts optional spare parts list (may be empty for field tool repair)
     * @param context repair ceiling context ({@link RepairContext#FIELD} or {@link RepairContext#HANGAR})
     * @return {@code true} if integrity increased
     */
    boolean repair(@NotNull List<ItemStack> suppliedParts, @NotNull RepairContext context);
}
