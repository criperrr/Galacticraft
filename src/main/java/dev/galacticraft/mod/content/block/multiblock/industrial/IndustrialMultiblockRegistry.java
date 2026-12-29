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

package dev.galacticraft.mod.content.block.multiblock.industrial;

import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.entity.machine.IndustrialArcFurnaceBlockEntity;
import dev.galacticraft.mod.content.block.machine.IndustrialArcFurnaceBlock;
import dev.galacticraft.mod.difficulty.DifficultyProfileSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Central server-authoritative registry of all Immersive-Engineering-style industrial multiblock blueprints.
 */
public final class IndustrialMultiblockRegistry {
    public static final ResourceLocation INDUSTRIAL_ARC_FURNACE_ID = Constant.id(Constant.Block.INDUSTRIAL_ARC_FURNACE);

    private static final Map<ResourceLocation, IndustrialMultiblockBlueprint> BY_ID = new LinkedHashMap<>();
    private static boolean initialized = false;

    private IndustrialMultiblockRegistry() {
    }

    public static void ensureInitialized() {
        if (initialized) {
            return;
        }
        initialized = true;
        register(buildIndustrialArcFurnaceBlueprint());
    }

    public static void register(@NotNull IndustrialMultiblockBlueprint blueprint) {
        BY_ID.put(blueprint.id(), blueprint);
    }

    public static @Nullable IndustrialMultiblockBlueprint get(@NotNull ResourceLocation id) {
        ensureInitialized();
        return BY_ID.get(id);
    }

    public static @NotNull Collection<IndustrialMultiblockBlueprint> all() {
        ensureInitialized();
        return Collections.unmodifiableCollection(BY_ID.values());
    }

    public static @NotNull Block coreBlockFor(@NotNull IndustrialCoreCategory category) {
        return switch (category) {
            case METALLURGY -> GCBlocks.METALLURGY_CORE;
            case CHEMISTRY -> GCBlocks.CHEMISTRY_CORE;
            case MACHINING -> GCBlocks.MACHINING_CORE;
            case PROPULSION -> GCBlocks.PROPULSION_CORE;
            case SCIENCE -> GCBlocks.SCIENCE_CORE;
        };
    }

    /**
     * Attempts to form a matching multiblock anchored at the {@link IndustrialCoreBlock} at {@code corePos}.
     */
    public static boolean tryForm(@NotNull ServerLevel level, @NotNull BlockPos corePos, @Nullable Player player) {
        ensureInitialized();
        BlockState coreState = level.getBlockState(corePos);
        if (!(coreState.getBlock() instanceof IndustrialCoreBlock coreBlock)) {
            return false;
        }
        GCModDifficulty difficulty = DifficultyProfileSavedData.get(level).getDifficulty();
        Direction preferred = coreState.hasProperty(IndustrialCoreBlock.FACING)
                ? coreState.getValue(IndustrialCoreBlock.FACING)
                : Direction.NORTH;
        Direction[] order = new Direction[]{
                preferred,
                preferred.getClockWise(),
                preferred.getOpposite(),
                preferred.getCounterClockWise()
        };

        boolean instantCreative = player != null && player.isCreative();

        for (IndustrialMultiblockBlueprint blueprint : BY_ID.values()) {
            if (blueprint.category() != coreBlock.getCategory()) {
                continue;
            }
            for (Direction facing : order) {
                if (!blueprint.matches(level, corePos, facing, difficulty)) {
                    continue;
                }
                Map<BlockPos, BlockState> originalStates = new LinkedHashMap<>();
                for (IndustrialMultiblockBlueprint.CellRequirement cell : blueprint.cells()) {
                    BlockPos wp = blueprint.toWorldPos(corePos, facing, cell.localX(), cell.localY(), cell.localZ());
                    originalStates.put(wp.immutable(), level.getBlockState(wp));
                }
                if (blueprint.formationAction().form(level, corePos, facing, originalStates, instantCreative, player)) {
                    level.playSound(null, corePos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.8F, 1.15F);
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Server-validated Creative instant-build &amp; formation for a hologram-anchored blueprint.
     */
    public static boolean instantBuildAndForm(
            @NotNull ServerLevel level,
            @NotNull ResourceLocation blueprintId,
            @NotNull BlockPos masterPos,
            @NotNull Direction facing,
            @NotNull ServerPlayer player
    ) {
        if (!player.isCreative()) {
            return false;
        }
        if (player.blockPosition().distSqr(masterPos) > 16.0 * 16.0) {
            return false;
        }
        IndustrialMultiblockBlueprint blueprint = get(blueprintId);
        if (blueprint == null || facing.getAxis().isVertical()) {
            return false;
        }
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (IndustrialMultiblockBlueprint.CellRequirement cell : blueprint.cells()) {
            BlockPos wp = blueprint.toWorldPos(masterPos, facing, cell.localX(), cell.localY(), cell.localZ());
            minX = Math.min(minX, wp.getX());
            minY = Math.min(minY, wp.getY());
            minZ = Math.min(minZ, wp.getZ());
            maxX = Math.max(maxX, wp.getX());
            maxY = Math.max(maxY, wp.getY());
            maxZ = Math.max(maxZ, wp.getZ());
        }
        if (!level.hasChunksAt(new BlockPos(minX, minY, minZ), new BlockPos(maxX, maxY, maxZ))) {
            return false;
        }
        GCModDifficulty difficulty = DifficultyProfileSavedData.get(level).getDifficulty();
        Map<BlockPos, BlockState> originalStates = new LinkedHashMap<>();
        for (IndustrialMultiblockBlueprint.CellRequirement cell : blueprint.cells()) {
            BlockPos wp = blueprint.toWorldPos(masterPos, facing, cell.localX(), cell.localY(), cell.localZ());
            Block block = cell.displayBlock(blueprint.category(), difficulty);
            BlockState placed = block.defaultBlockState();
            if (placed.hasProperty(IndustrialCoreBlock.FACING)) {
                placed = placed.setValue(IndustrialCoreBlock.FACING, facing);
            }
            level.setBlock(wp, placed, Block.UPDATE_ALL);
            originalStates.put(wp.immutable(), placed);
        }
        if (blueprint.formationAction().form(level, masterPos, facing, originalStates, true, player)) {
            level.playSound(null, masterPos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.9F, 1.25F);
            return true;
        }
        return false;
    }

    /**
     * Pilot Phase 1B Multiblock: {@code 3x2x2} Industrial Arc Furnace ({@link IndustrialCoreCategory#METALLURGY}).
     *
     * <p>Master sits at center-front-bottom {@code (1, 0, 0)} so all 12 cells lie strictly inside
     * Minecraft's legal {@code [-16, 32]} JSON BlockModel bounds.
     */
    private static IndustrialMultiblockBlueprint buildIndustrialArcFurnaceBlueprint() {
        List<IndustrialMultiblockBlueprint.CellRequirement> cells = new ArrayList<>(12);
        IndustrialMultiblockBlueprint.IoPortSpec port1Energy = new IndustrialMultiblockBlueprint.IoPortSpec(
                1, 0, 0, 1, IoPortRole.ENERGY, "gui.galacticraft.io_port.energy");
        IndustrialMultiblockBlueprint.IoPortSpec port2Input = new IndustrialMultiblockBlueprint.IoPortSpec(
                2, 2, 0, 0, IoPortRole.ITEM_INPUT, "gui.galacticraft.io_port.item_in");
        IndustrialMultiblockBlueprint.IoPortSpec port3Output = new IndustrialMultiblockBlueprint.IoPortSpec(
                3, 2, 0, 1, IoPortRole.ITEM_OUTPUT, "gui.galacticraft.io_port.item_out");

        // Layer Y = 0 (Bottom 3x2)
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 0, 0, IndustrialMultiblockBlueprint.CellKind.HEAVY_ENGINEERING, null));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 0, 0, IndustrialMultiblockBlueprint.CellKind.CORE, null));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(2, 0, 0, IndustrialMultiblockBlueprint.CellKind.IO_PORT, port2Input));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 0, 1, IndustrialMultiblockBlueprint.CellKind.IO_PORT, port1Energy));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 0, 1, IndustrialMultiblockBlueprint.CellKind.HEAVY_ENGINEERING, null));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(2, 0, 1, IndustrialMultiblockBlueprint.CellKind.IO_PORT, port3Output));

        // Layer Y = 1 (Top 3x2)
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 1, 0, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 1, 0, IndustrialMultiblockBlueprint.CellKind.REINFORCED_GLASS, null));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(2, 1, 0, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 1, 1, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 1, 1, IndustrialMultiblockBlueprint.CellKind.HEAVY_ENGINEERING, null));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(2, 1, 1, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null));

        return new IndustrialMultiblockBlueprint(
                INDUSTRIAL_ARC_FURNACE_ID,
                "block.galacticraft.industrial_arc_furnace",
                IndustrialCoreCategory.METALLURGY,
                3, 2, 2,
                new Vec3i(1, 0, 0),
                cells,
                (level, masterPos, facing, originalStates, instantCreative, player) -> {
                    BlockState masterState = GCBlocks.INDUSTRIAL_ARC_FURNACE.defaultBlockState()
                            .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, facing)
                            .setValue(IndustrialArcFurnaceBlock.ASSEMBLING, !instantCreative);
                    level.setBlock(masterPos, masterState, Block.UPDATE_ALL);
                    if (level.getBlockEntity(masterPos) instanceof IndustrialArcFurnaceBlockEntity be) {
                        be.initializeFormedStructure(facing, originalStates, instantCreative);
                        return true;
                    }
                    return false;
                }
        );
    }
}
