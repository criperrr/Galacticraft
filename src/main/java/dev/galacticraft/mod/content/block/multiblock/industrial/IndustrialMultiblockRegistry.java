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
import dev.galacticraft.mod.content.block.entity.machine.AbstractIndustrialMultiblockBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.IndustrialArcFurnaceBlockEntity;
import dev.galacticraft.mod.content.block.machine.AbstractIndustrialMultiblockBlock;
import dev.galacticraft.mod.content.block.machine.ChemicalLeachingPlantBlock;
import dev.galacticraft.mod.content.block.machine.CompositeAutoclaveBlock;
import dev.galacticraft.mod.content.block.machine.CryogenicGasPlantBlock;
import dev.galacticraft.mod.content.block.machine.IndustrialArcFurnaceBlock;
import dev.galacticraft.mod.content.block.machine.RefineryBlock;
import dev.galacticraft.mod.content.block.machine.RegolithThermalDesorberBlock;
import dev.galacticraft.mod.content.block.machine.SabatierChemicalReactorBlock;
import dev.galacticraft.mod.content.block.machine.VacuumMetallurgicInfuserBlock;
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
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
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
    public static final ResourceLocation VACUUM_METALLURGIC_INFUSER_ID = Constant.id(Constant.Block.VACUUM_METALLURGIC_INFUSER);
    public static final ResourceLocation COMPOSITE_AUTOCLAVE_ID = Constant.id(Constant.Block.COMPOSITE_AUTOCLAVE);
    public static final ResourceLocation CHEMICAL_LEACHING_PLANT_ID = Constant.id(Constant.Block.CHEMICAL_LEACHING_PLANT);
    public static final ResourceLocation REGOLITH_THERMAL_DESORBER_ID = Constant.id(Constant.Block.REGOLITH_THERMAL_DESORBER);
    public static final ResourceLocation REFINERY_ID = Constant.id(Constant.Block.REFINERY);
    public static final ResourceLocation CRYOGENIC_GAS_PLANT_ID = Constant.id(Constant.Block.CRYOGENIC_GAS_PLANT);
    public static final ResourceLocation SABATIER_CHEMICAL_REACTOR_ID = Constant.id(Constant.Block.SABATIER_CHEMICAL_REACTOR);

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
        register(buildVacuumMetallurgicInfuserBlueprint());
        register(buildCompositeAutoclaveBlueprint());
        register(buildChemicalLeachingPlantBlueprint());
        register(buildRegolithThermalDesorberBlueprint());
        register(buildRefineryBlueprint());
        register(buildCryogenicGasPlantBlueprint());
        register(buildSabatierChemicalReactorBlueprint());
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

        // Layer Y = 0 (Bottom 3x2) — fitted to industrial_arc_furnace.json bounds
        VoxelShape shape000 = Shapes.or(
                Block.box(0.0, 0.0, 0.5, 16.0, 3.5, 16.0),
                Block.box(1.4, 3.5, 2.0, 10.6, 13.5, 16.0),
                Block.box(1.4, 13.5, 4.2, 10.6, 16.0, 16.0),
                Block.box(12.4, 3.5, 4.2, 16.0, 14.6, 16.0)
        );
        VoxelShape shape100 = IndustrialArcFurnaceBlock.MASTER_NORTH_SHAPE;
        VoxelShape shape200 = Shapes.or(
                Block.box(0.0, 0.0, 0.5, 16.0, 3.5, 16.0),
                Block.box(0.0, 3.5, 4.2, 2.0, 14.6, 16.0),
                Block.box(3.6, 3.5, 1.2, 13.8, 14.4, 8.5),
                Block.box(4.4, 3.5, 8.5, 13.0, 16.0, 16.0),
                Block.box(13.0, 4.0, 3.5, 16.0, 14.0, 13.5)
        );
        VoxelShape shape001 = Shapes.or(
                Block.box(0.0, 0.0, 0.0, 16.0, 3.5, 15.5),
                Block.box(1.0, 3.5, 0.0, 10.6, 14.0, 11.5),
                Block.box(2.0, 4.0, 11.5, 10.0, 14.0, 16.0),
                Block.box(10.4, 3.5, 1.5, 16.0, 16.0, 6.0),
                Block.box(14.5, 3.5, 0.0, 16.0, 14.6, 1.5),
                Block.box(15.5, 3.5, 6.0, 16.0, 16.0, 13.5),
                Block.box(4.0, 14.0, 6.0, 8.0, 16.0, 10.0)
        );
        VoxelShape shape101 = Shapes.or(
                Block.box(0.0, 0.0, 0.0, 16.0, 3.5, 15.5),
                Block.box(0.0, 3.5, 0.0, 16.0, 14.6, 3.5),
                Block.box(0.0, 3.5, 6.0, 16.0, 16.0, 15.6)
        );
        VoxelShape shape201 = Shapes.or(
                Block.box(0.0, 0.0, 0.0, 16.0, 3.5, 15.5),
                Block.box(0.0, 3.5, 0.0, 1.8, 14.6, 1.8),
                Block.box(0.0, 3.5, 1.8, 4.5, 16.0, 5.6),
                Block.box(4.4, 3.5, 0.0, 13.0, 16.0, 12.5),
                Block.box(13.0, 4.0, 2.5, 16.0, 14.0, 12.5)
        );

        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 0, 0, IndustrialMultiblockBlueprint.CellKind.HEAVY_ENGINEERING, null, shape000));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 0, 0, IndustrialMultiblockBlueprint.CellKind.CORE, null, shape100));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(2, 0, 0, IndustrialMultiblockBlueprint.CellKind.IO_PORT, port2Input, shape200));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 0, 1, IndustrialMultiblockBlueprint.CellKind.IO_PORT, port1Energy, shape001));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 0, 1, IndustrialMultiblockBlueprint.CellKind.HEAVY_ENGINEERING, null, shape101));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(2, 0, 1, IndustrialMultiblockBlueprint.CellKind.IO_PORT, port3Output, shape201));

        // Layer Y = 1 (Top 3x2) — fitted to low console hood, blast shield, electrode gantry, oil conservator and side drum
        VoxelShape shape010 = Shapes.or(
                Block.box(1.4, 0.0, 3.6, 10.5, 7.0, 16.0),
                Block.box(2.4, 7.0, 5.2, 4.6, 8.5, 7.4),
                Block.box(14.2, 9.0, 3.0, 16.0, 11.0, 16.0),
                Block.box(15.2, 11.0, 3.2, 16.0, 12.4, 4.6),
                Block.box(11.8, 6.5, 15.5, 13.8, 14.4, 16.0)
        );
        VoxelShape shape110 = Shapes.or(
                Block.box(0.0, 3.2, 2.2, 16.0, 9.2, 3.4),
                Block.box(0.0, 9.0, 3.0, 16.0, 11.0, 4.8),
                Block.box(0.0, 11.0, 3.2, 0.8, 12.4, 4.6),
                Block.box(15.2, 11.0, 3.2, 16.0, 12.4, 4.6),
                Block.box(2.2, 9.5, 5.5, 5.8, 14.4, 16.0),
                Block.box(6.2, 9.5, 7.7, 9.8, 14.4, 16.0),
                Block.box(10.2, 9.5, 5.5, 13.8, 14.4, 16.0)
        );
        VoxelShape shape210 = Shapes.or(
                Block.box(0.0, 9.0, 3.0, 1.8, 11.0, 16.0),
                Block.box(0.0, 11.0, 3.2, 0.8, 12.4, 4.6),
                Block.box(4.6, 0.0, 9.6, 13.0, 7.9, 16.0),
                Block.box(7.3, 2.5, 8.6, 10.3, 5.5, 9.6),
                Block.box(12.6, 1.6, 14.6, 13.7, 6.4, 16.0),
                Block.box(7.4, 7.9, 14.1, 10.2, 10.0, 16.0)
        );
        VoxelShape shape011 = Shapes.or(
                Block.box(4.0, 0.0, 0.0, 8.0, 4.4, 10.0),
                Block.box(7.2, 2.0, 6.5, 16.0, 4.4, 9.0),
                Block.box(10.4, 0.0, 1.0, 16.0, 16.0, 6.5),
                Block.box(14.2, 9.2, 0.0, 15.6, 11.0, 1.8),
                Block.box(15.5, 0.0, 6.0, 16.0, 5.5, 13.5)
        );
        VoxelShape shape111 = Shapes.or(
                Block.box(0.0, 12.0, 1.8, 16.0, 16.0, 5.6),
                Block.box(2.8, 11.0, 0.0, 13.2, 14.4, 1.8),
                Block.box(0.0, 0.0, 6.0, 16.0, 7.2, 13.5),
                Block.box(0.5, 0.0, 13.5, 15.5, 4.0, 15.6),
                Block.box(1.4, 7.2, 11.9, 14.6, 10.4, 14.3),
                Block.box(2.2, 7.2, 5.6, 5.8, 13.8, 11.8),
                Block.box(6.2, 7.2, 5.6, 9.8, 13.8, 11.8),
                Block.box(10.2, 7.2, 5.6, 13.8, 13.8, 11.8)
        );
        VoxelShape shape211 = Shapes.or(
                Block.box(0.0, 0.0, 1.4, 4.8, 16.0, 6.0),
                Block.box(0.4, 9.2, 0.0, 1.8, 11.0, 1.8),
                Block.box(4.6, 0.0, 0.0, 13.0, 7.9, 10.4),
                Block.box(7.4, 7.9, 0.0, 10.2, 10.0, 0.9)
        );

        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 1, 0, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null, shape010));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 1, 0, IndustrialMultiblockBlueprint.CellKind.REINFORCED_GLASS, null, shape110));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(2, 1, 0, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null, shape210));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 1, 1, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null, shape011));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 1, 1, IndustrialMultiblockBlueprint.CellKind.HEAVY_ENGINEERING, null, shape111));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(2, 1, 1, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null, shape211));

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

    private static IndustrialMultiblockBlueprint.FormationAction standardFormation(@NotNull Block masterBlock) {
        return (level, masterPos, facing, originalStates, instantCreative, player) -> {
            BlockState masterState = masterBlock.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, facing)
                    .setValue(AbstractIndustrialMultiblockBlock.ASSEMBLING, !instantCreative);
            level.setBlock(masterPos, masterState, Block.UPDATE_ALL);
            if (level.getBlockEntity(masterPos) instanceof AbstractIndustrialMultiblockBlockEntity be) {
                be.initializeFormedStructure(facing, originalStates, instantCreative);
                return true;
            }
            return false;
        };
    }

    /**
     * {@code 2x3x2} Vacuum Metallurgical Infuser ({@link IndustrialCoreCategory#METALLURGY}).
     * Vertical RF induction tower with master core at eye level {@code (0, 1, 0)} and 3 lower I/O ports.
     */
    private static IndustrialMultiblockBlueprint buildVacuumMetallurgicInfuserBlueprint() {
        List<IndustrialMultiblockBlueprint.CellRequirement> cells = new ArrayList<>(12);
        var p1 = new IndustrialMultiblockBlueprint.IoPortSpec(1, 0, 0, 1, IoPortRole.ENERGY, "gui.galacticraft.io_port.energy");
        var p2 = new IndustrialMultiblockBlueprint.IoPortSpec(2, 1, 0, 0, IoPortRole.ITEM_INPUT, "gui.galacticraft.io_port.item_in");
        var p3 = new IndustrialMultiblockBlueprint.IoPortSpec(3, 1, 0, 1, IoPortRole.ITEM_OUTPUT, "gui.galacticraft.io_port.item_out");

        // Layer Y = 0 (Base RF Power & Vacuum Pump Plinth)
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 0, 0, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null, Block.box(0.4, 0.0, 0.0, 16.0, 16.0, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 0, 0, IndustrialMultiblockBlueprint.CellKind.IO_PORT, p2, Block.box(0.0, 0.0, 0.2, 16.0, 16.0, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 0, 1, IndustrialMultiblockBlueprint.CellKind.IO_PORT, p1, Block.box(0.1, 0.0, 0.0, 16.0, 16.0, 15.8)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 0, 1, IndustrialMultiblockBlueprint.CellKind.IO_PORT, p3, Block.box(0.0, 0.0, 0.0, 16.0, 16.0, 15.8)));

        // Layer Y = 1 (Tall Quartz Vacuum Chamber + Copper Induction Coils; Master at (0,1,0))
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 1, 0, IndustrialMultiblockBlueprint.CellKind.CORE, null, VacuumMetallurgicInfuserBlock.MASTER_NORTH_SHAPE));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 1, 0, IndustrialMultiblockBlueprint.CellKind.REINFORCED_GLASS, null, Block.box(0.0, 0.0, 0.6, 15.0, 16.0, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 1, 1, IndustrialMultiblockBlueprint.CellKind.REINFORCED_GLASS, null, Block.box(1.0, 0.0, 0.0, 16.0, 16.0, 15.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 1, 1, IndustrialMultiblockBlueprint.CellKind.REINFORCED_GLASS, null, Block.box(0.0, 0.0, 0.0, 15.0, 16.0, 15.0)));

        // Layer Y = 2 (Bolted Vacuum Bell Lid & Twin Turbo-Pumps)
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 2, 0, IndustrialMultiblockBlueprint.CellKind.HEAVY_ENGINEERING, null, Block.box(2.0, 0.0, 2.8, 16.0, 15.6, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 2, 0, IndustrialMultiblockBlueprint.CellKind.HEAVY_ENGINEERING, null, Block.box(0.0, 0.0, 2.8, 13.2, 15.6, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 2, 1, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null, Block.box(2.0, 0.0, 0.0, 16.0, 15.6, 15.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 2, 1, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null, Block.box(0.0, 0.0, 0.0, 13.2, 15.6, 15.0)));

        return new IndustrialMultiblockBlueprint(
                VACUUM_METALLURGIC_INFUSER_ID,
                "block.galacticraft.vacuum_metallurgic_infuser",
                IndustrialCoreCategory.METALLURGY,
                2, 3, 2,
                new Vec3i(0, 1, 0),
                cells,
                standardFormation(GCBlocks.VACUUM_METALLURGIC_INFUSER)
        );
    }

    /**
     * {@code 2x2x3} Composite Autoclave ({@link IndustrialCoreCategory#METALLURGY}).
     * Elongated horizontal cylindrical pressure vessel with master at {@code (0, 0, 1)} and 4 discrete I/O ports.
     */
    private static IndustrialMultiblockBlueprint buildCompositeAutoclaveBlueprint() {
        List<IndustrialMultiblockBlueprint.CellRequirement> cells = new ArrayList<>(12);
        var p1 = new IndustrialMultiblockBlueprint.IoPortSpec(1, 0, 0, 2, IoPortRole.FLUID, "gui.galacticraft.io_port.fluid");
        var p2 = new IndustrialMultiblockBlueprint.IoPortSpec(2, 1, 0, 2, IoPortRole.ENERGY, "gui.galacticraft.io_port.energy");
        var p3 = new IndustrialMultiblockBlueprint.IoPortSpec(3, 1, 0, 0, IoPortRole.ITEM_INPUT, "gui.galacticraft.io_port.item_in");
        var p4 = new IndustrialMultiblockBlueprint.IoPortSpec(4, 1, 0, 1, IoPortRole.ITEM_OUTPUT, "gui.galacticraft.io_port.item_out");

        // Layer Y = 0 (2x3 Foundation Skid, Saddle Cradles & I/O Bays; Master at (0,0,1))
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 0, 0, IndustrialMultiblockBlueprint.CellKind.HEAVY_ENGINEERING, null, Block.box(1.2, 0.0, 0.8, 16.0, 16.0, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 0, 0, IndustrialMultiblockBlueprint.CellKind.IO_PORT, p3, Block.box(0.0, 0.0, 0.6, 16.0, 16.0, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 0, 1, IndustrialMultiblockBlueprint.CellKind.CORE, null, CompositeAutoclaveBlock.MASTER_NORTH_SHAPE));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 0, 1, IndustrialMultiblockBlueprint.CellKind.IO_PORT, p4, Block.box(0.0, 0.0, 0.0, 16.0, 16.0, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 0, 2, IndustrialMultiblockBlueprint.CellKind.IO_PORT, p1, Block.box(0.0, 0.0, 0.0, 16.0, 16.0, 14.8)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 0, 2, IndustrialMultiblockBlueprint.CellKind.IO_PORT, p2, Block.box(0.0, 0.0, 0.0, 14.8, 16.0, 15.8)));

        // Layer Y = 1 (Upper Horizontal Cylindrical Pressure Vessel & Front Porthole Hatch)
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 1, 0, IndustrialMultiblockBlueprint.CellKind.REINFORCED_GLASS, null, Block.box(3.6, 0.0, 0.8, 16.0, 15.6, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 1, 0, IndustrialMultiblockBlueprint.CellKind.REINFORCED_GLASS, null, Block.box(0.0, 0.0, 1.1, 12.4, 15.6, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 1, 1, IndustrialMultiblockBlueprint.CellKind.HEAVY_ENGINEERING, null, Block.box(1.4, 0.0, 0.0, 16.0, 16.0, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 1, 1, IndustrialMultiblockBlueprint.CellKind.HEAVY_ENGINEERING, null, Block.box(0.0, 0.0, 0.0, 12.4, 16.0, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 1, 2, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null, Block.box(3.6, 0.0, 0.0, 16.0, 15.6, 14.2)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 1, 2, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null, Block.box(0.0, 0.0, 0.0, 12.4, 15.8, 14.8)));

        return new IndustrialMultiblockBlueprint(
                COMPOSITE_AUTOCLAVE_ID,
                "block.galacticraft.composite_autoclave",
                IndustrialCoreCategory.METALLURGY,
                2, 2, 3,
                new Vec3i(0, 0, 1),
                cells,
                standardFormation(GCBlocks.COMPOSITE_AUTOCLAVE)
        );
    }

    /**
     * {@code 3x3x2} Chemical Leaching Plant ({@link IndustrialCoreCategory#CHEMISTRY}).
     * Tall {@code 2x3x2} cylindrical reactor vat paired with a left reagent dosing column; master at {@code (1, 1, 0)}.
     */
    private static IndustrialMultiblockBlueprint buildChemicalLeachingPlantBlueprint() {
        List<IndustrialMultiblockBlueprint.CellRequirement> cells = new ArrayList<>(18);
        var p1 = new IndustrialMultiblockBlueprint.IoPortSpec(1, 0, 0, 0, IoPortRole.FLUID, "gui.galacticraft.io_port.fluid");
        var p2 = new IndustrialMultiblockBlueprint.IoPortSpec(2, 0, 0, 1, IoPortRole.ENERGY, "gui.galacticraft.io_port.energy");
        var p3 = new IndustrialMultiblockBlueprint.IoPortSpec(3, 2, 0, 0, IoPortRole.ITEM_INPUT, "gui.galacticraft.io_port.item_in");
        var p4 = new IndustrialMultiblockBlueprint.IoPortSpec(4, 2, 0, 1, IoPortRole.ITEM_OUTPUT, "gui.galacticraft.io_port.item_out");

        // Layer Y = 0 (Containment Sump Basin & 4 Lower I/O Bays)
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 0, 0, IndustrialMultiblockBlueprint.CellKind.IO_PORT, p1, Block.box(0.0, 0.0, 0.1, 16.0, 16.0, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 0, 0, IndustrialMultiblockBlueprint.CellKind.HEAVY_ENGINEERING, null, Block.box(0.0, 0.0, 0.2, 16.0, 16.0, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(2, 0, 0, IndustrialMultiblockBlueprint.CellKind.IO_PORT, p3, Block.box(0.0, 0.0, 0.2, 16.0, 16.0, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 0, 1, IndustrialMultiblockBlueprint.CellKind.IO_PORT, p2, Block.box(0.2, 0.0, 0.0, 16.0, 16.0, 15.8)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 0, 1, IndustrialMultiblockBlueprint.CellKind.HEAVY_ENGINEERING, null, Block.box(0.0, 0.0, 0.0, 16.0, 16.0, 15.8)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(2, 0, 1, IndustrialMultiblockBlueprint.CellKind.IO_PORT, p4, Block.box(0.0, 0.0, 0.0, 16.0, 16.0, 15.8)));

        // Layer Y = 1 (Main Borosilicate Reactor Vat & Left Reagent Sight Column; Master at (1,1,0))
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 1, 0, IndustrialMultiblockBlueprint.CellKind.REINFORCED_GLASS, null, Block.box(1.0, 0.0, 0.0, 15.0, 16.0, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 1, 0, IndustrialMultiblockBlueprint.CellKind.CORE, null, ChemicalLeachingPlantBlock.MASTER_NORTH_SHAPE));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(2, 1, 0, IndustrialMultiblockBlueprint.CellKind.REINFORCED_GLASS, null, Block.box(0.0, 0.0, 2.7, 12.9, 16.0, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 1, 1, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null, Block.box(1.0, 0.0, 0.0, 15.0, 16.0, 14.6)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 1, 1, IndustrialMultiblockBlueprint.CellKind.REINFORCED_GLASS, null, Block.box(2.2, 0.0, 0.0, 16.0, 16.0, 13.4)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(2, 1, 1, IndustrialMultiblockBlueprint.CellKind.REINFORCED_GLASS, null, Block.box(0.0, 0.0, 0.0, 12.9, 16.0, 13.4)));

        // Layer Y = 2 (Upper Vat Cap, Overhead Reagent Pipe Bridge, Agitator Gearbox & Safety Handrails)
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 2, 0, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null, Block.box(3.2, 0.0, 5.1, 16.0, 10.2, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 2, 0, IndustrialMultiblockBlueprint.CellKind.HEAVY_ENGINEERING, null, Block.box(0.0, 0.0, 2.7, 16.0, 15.8, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(2, 2, 0, IndustrialMultiblockBlueprint.CellKind.HEAVY_ENGINEERING, null, Block.box(0.0, 0.0, 2.7, 12.9, 15.8, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 2, 1, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null, Block.box(2.4, 0.0, 0.0, 12.8, 9.6, 12.2)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 2, 1, IndustrialMultiblockBlueprint.CellKind.HEAVY_ENGINEERING, null, Block.box(2.2, 0.0, 0.0, 16.0, 15.6, 13.4)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(2, 2, 1, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null, Block.box(0.0, 0.0, 0.0, 12.9, 15.6, 13.4)));

        return new IndustrialMultiblockBlueprint(
                CHEMICAL_LEACHING_PLANT_ID,
                "block.galacticraft.chemical_leaching_plant",
                IndustrialCoreCategory.CHEMISTRY,
                3, 3, 2,
                new Vec3i(1, 1, 0),
                cells,
                standardFormation(GCBlocks.CHEMICAL_LEACHING_PLANT)
        );
    }

    /**
     * {@code 4x2x2} Regolith Thermal Desorber ({@link IndustrialCoreCategory#METALLURGY}).
     * Four-block horizontal rotary kiln: open 3D feed hopper on left {@code x=0}, 2-block rotary kiln drum
     * {@code x=1..2}, and stitched vertical dual cryo-condenser tower on far right {@code x=3}.
     */
    private static IndustrialMultiblockBlueprint buildRegolithThermalDesorberBlueprint() {
        List<IndustrialMultiblockBlueprint.CellRequirement> cells = new ArrayList<>(16);
        var p1 = new IndustrialMultiblockBlueprint.IoPortSpec(1, 0, 0, 1, IoPortRole.ENERGY, "gui.galacticraft.io_port.energy");
        var p2 = new IndustrialMultiblockBlueprint.IoPortSpec(2, 2, 0, 1, IoPortRole.ITEM_OUTPUT, "gui.galacticraft.io_port.item_out");
        var p3 = new IndustrialMultiblockBlueprint.IoPortSpec(3, 3, 0, 1, IoPortRole.FLUID, "gui.galacticraft.io_port.fluid");
        var p4 = new IndustrialMultiblockBlueprint.IoPortSpec(4, 0, 1, 0, IoPortRole.ITEM_INPUT, "gui.galacticraft.io_port.item_in");
        var p5 = new IndustrialMultiblockBlueprint.IoPortSpec(5, 3, 1, 1, IoPortRole.FLUID, "gui.galacticraft.io_port.fluid");

        // Layer Y = 0 (4x2 Base Skid, Firebox Hearth, Discharge Hood & Lower Condenser Cabinet; Master at (1,0,0))
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 0, 0, IndustrialMultiblockBlueprint.CellKind.HEAVY_ENGINEERING, null, Block.box(0.4, 0.0, 0.0, 16.0, 16.0, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 0, 0, IndustrialMultiblockBlueprint.CellKind.CORE, null, RegolithThermalDesorberBlock.MASTER_NORTH_SHAPE));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(2, 0, 0, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null, Block.box(0.0, 0.0, 0.2, 16.0, 16.0, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(3, 0, 0, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null, Block.box(0.0, 0.0, 0.2, 15.6, 16.0, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 0, 1, IndustrialMultiblockBlueprint.CellKind.IO_PORT, p1, Block.box(0.2, 0.0, 0.0, 16.0, 16.0, 15.8)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 0, 1, IndustrialMultiblockBlueprint.CellKind.HEAVY_ENGINEERING, null, Block.box(0.0, 0.0, 0.0, 16.0, 16.0, 15.8)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(2, 0, 1, IndustrialMultiblockBlueprint.CellKind.IO_PORT, p2, Block.box(0.0, 0.0, 0.0, 16.0, 16.0, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(3, 0, 1, IndustrialMultiblockBlueprint.CellKind.IO_PORT, p3, Block.box(0.0, 0.0, 0.0, 16.0, 16.0, 15.8)));

        // Layer Y = 1 (Open Feed Hopper (0,1,0), 2-Block Rotary Kiln Drum, Twin Cryo-Condenser Tower)
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 1, 0, IndustrialMultiblockBlueprint.CellKind.IO_PORT, p4, Block.box(0.0, 0.0, 1.4, 16.0, 15.6, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 1, 0, IndustrialMultiblockBlueprint.CellKind.HEAVY_ENGINEERING, null, Block.box(0.0, 0.0, 6.4, 16.0, 14.3, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(2, 1, 0, IndustrialMultiblockBlueprint.CellKind.HEAVY_ENGINEERING, null, Block.box(0.0, 0.0, 4.4, 16.0, 14.0, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(3, 1, 0, IndustrialMultiblockBlueprint.CellKind.REINFORCED_GLASS, null, Block.box(0.0, 0.0, 3.6, 12.5, 15.9, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 1, 1, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null, Block.box(1.0, 0.0, 0.0, 16.0, 9.4, 14.6)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 1, 1, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null, Block.box(0.0, 0.0, 0.0, 16.0, 14.3, 9.6)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(2, 1, 1, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null, Block.box(0.0, 0.0, 0.0, 16.0, 14.0, 11.6)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(3, 1, 1, IndustrialMultiblockBlueprint.CellKind.IO_PORT, p5, Block.box(0.0, 0.0, 0.0, 16.0, 15.8, 12.8)));

        return new IndustrialMultiblockBlueprint(
                REGOLITH_THERMAL_DESORBER_ID,
                "block.galacticraft.regolith_thermal_desorber",
                IndustrialCoreCategory.METALLURGY,
                4, 2, 2,
                new Vec3i(1, 0, 0),
                cells,
                standardFormation(GCBlocks.REGOLITH_THERMAL_DESORBER)
        );
    }

    /**
     * {@code 2x3x2} Distillation Refinery ({@link IndustrialCoreCategory#CHEMISTRY}).
     * Vertical fractional distillation tower with boiler hearth, glass tray column, and reflux condenser; master at {@code (0, 1, 0)}.
     */
    private static IndustrialMultiblockBlueprint buildRefineryBlueprint() {
        List<IndustrialMultiblockBlueprint.CellRequirement> cells = new ArrayList<>(12);
        var p1 = new IndustrialMultiblockBlueprint.IoPortSpec(1, 0, 0, 0, IoPortRole.FLUID, "gui.galacticraft.io_port.fluid");
        var p2 = new IndustrialMultiblockBlueprint.IoPortSpec(2, 1, 0, 0, IoPortRole.FLUID, "gui.galacticraft.io_port.fluid");
        var p3 = new IndustrialMultiblockBlueprint.IoPortSpec(3, 1, 0, 1, IoPortRole.ITEM_OUTPUT, "gui.galacticraft.io_port.item_out");
        var p4 = new IndustrialMultiblockBlueprint.IoPortSpec(4, 0, 0, 1, IoPortRole.ENERGY, "gui.galacticraft.io_port.energy");

        // Layer Y = 0 (Reboiler Hearth, Pump Skid & 4 I/O Ports)
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 0, 0, IndustrialMultiblockBlueprint.CellKind.IO_PORT, p1, Block.box(0.1, 0.0, 0.4, 16.0, 16.0, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 0, 0, IndustrialMultiblockBlueprint.CellKind.IO_PORT, p2, Block.box(0.0, 0.0, 0.4, 15.9, 16.0, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 0, 1, IndustrialMultiblockBlueprint.CellKind.IO_PORT, p4, Block.box(0.3, 0.0, 0.0, 16.0, 16.0, 15.6)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 0, 1, IndustrialMultiblockBlueprint.CellKind.IO_PORT, p3, Block.box(0.0, 0.0, 0.0, 15.9, 16.0, 15.6)));

        // Layer Y = 1 (Core Console, Glass Fractionating Column & Heat Exchanger)
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 1, 0, IndustrialMultiblockBlueprint.CellKind.CORE, null, RefineryBlock.MASTER_NORTH_SHAPE));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 1, 0, IndustrialMultiblockBlueprint.CellKind.REINFORCED_GLASS, null, Block.box(0.0, 0.0, 0.6, 15.2, 16.0, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 1, 1, IndustrialMultiblockBlueprint.CellKind.HEAVY_ENGINEERING, null, Block.box(0.8, 0.0, 0.0, 16.0, 16.0, 15.4)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 1, 1, IndustrialMultiblockBlueprint.CellKind.REINFORCED_GLASS, null, Block.box(0.0, 0.0, 0.0, 15.2, 16.0, 15.4)));

        // Layer Y = 2 (Upper Glass Column, Overhead Reflux Condenser & Vapor Vent)
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 2, 0, IndustrialMultiblockBlueprint.CellKind.REINFORCED_GLASS, null, Block.box(1.5, 0.0, 8.8, 16.0, 14.2, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 2, 0, IndustrialMultiblockBlueprint.CellKind.REINFORCED_GLASS, null, Block.box(0.0, 0.0, 7.8, 13.8, 15.8, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 2, 1, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null, Block.box(1.5, 0.0, 0.0, 16.0, 14.2, 13.6)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 2, 1, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null, Block.box(0.0, 0.0, 0.0, 13.8, 15.6, 12.2)));

        return new IndustrialMultiblockBlueprint(
                REFINERY_ID,
                "block.galacticraft.refinery",
                IndustrialCoreCategory.CHEMISTRY,
                2, 3, 2,
                new Vec3i(0, 1, 0),
                cells,
                standardFormation(GCBlocks.REFINERY)
        );
    }

    /**
     * {@code 3x2x2} Cryogenic Gas Plant ({@link IndustrialCoreCategory#CHEMISTRY}).
     * Left atmospheric intake turbine {@code x=0}, central heat exchanger/console {@code x=1},
     * and right twin cryogenic dewar sight tanks {@code x=2}; master at {@code (1, 0, 0)}.
     */
    private static IndustrialMultiblockBlueprint buildCryogenicGasPlantBlueprint() {
        List<IndustrialMultiblockBlueprint.CellRequirement> cells = new ArrayList<>(12);
        var p1 = new IndustrialMultiblockBlueprint.IoPortSpec(1, 0, 0, 1, IoPortRole.ENERGY, "gui.galacticraft.io_port.energy");
        var p2 = new IndustrialMultiblockBlueprint.IoPortSpec(2, 2, 0, 1, IoPortRole.FLUID, "gui.galacticraft.io_port.fluid");
        var p3 = new IndustrialMultiblockBlueprint.IoPortSpec(3, 0, 0, 0, IoPortRole.FLUID, "gui.galacticraft.io_port.fluid");
        var p4 = new IndustrialMultiblockBlueprint.IoPortSpec(4, 2, 0, 0, IoPortRole.FLUID, "gui.galacticraft.io_port.fluid");
        var p5 = new IndustrialMultiblockBlueprint.IoPortSpec(5, 1, 0, 1, IoPortRole.ITEM_INPUT, "gui.galacticraft.io_port.item_in");

        // Layer Y = 0 (Heavy Cryo Skid & 5 I/O Ports; Master at (1,0,0))
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 0, 0, IndustrialMultiblockBlueprint.CellKind.IO_PORT, p3, Block.box(0.1, 0.0, 0.6, 16.0, 16.0, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 0, 0, IndustrialMultiblockBlueprint.CellKind.CORE, null, CryogenicGasPlantBlock.MASTER_NORTH_SHAPE));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(2, 0, 0, IndustrialMultiblockBlueprint.CellKind.IO_PORT, p4, Block.box(0.0, 0.0, 0.6, 15.9, 16.0, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 0, 1, IndustrialMultiblockBlueprint.CellKind.IO_PORT, p1, Block.box(0.3, 0.0, 0.0, 16.0, 16.0, 15.4)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 0, 1, IndustrialMultiblockBlueprint.CellKind.IO_PORT, p5, Block.box(0.0, 0.0, 0.0, 16.0, 16.0, 15.9)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(2, 0, 1, IndustrialMultiblockBlueprint.CellKind.IO_PORT, p2, Block.box(0.0, 0.0, 0.0, 15.9, 16.0, 15.4)));

        // Layer Y = 1 (Player Left +X Intake Turbine & Gas Feed, Center Cold Box Coils, Player Right -X 4 Cryo Dewars)
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 1, 0, IndustrialMultiblockBlueprint.CellKind.HEAVY_ENGINEERING, null, Block.box(2.0, 0.0, 6.6, 16.0, 13.9, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 1, 0, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null, Block.box(0.0, 0.0, 3.6, 16.0, 15.4, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(2, 1, 0, IndustrialMultiblockBlueprint.CellKind.REINFORCED_GLASS, null, Block.box(0.0, 0.0, 2.8, 13.0, 14.4, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 1, 1, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null, Block.box(1.0, 0.0, 0.0, 16.0, 13.6, 11.2)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 1, 1, IndustrialMultiblockBlueprint.CellKind.HEAVY_ENGINEERING, null, Block.box(0.0, 0.0, 0.0, 16.0, 15.4, 13.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(2, 1, 1, IndustrialMultiblockBlueprint.CellKind.REINFORCED_GLASS, null, Block.box(0.0, 0.0, 0.0, 15.0, 14.8, 13.0)));

        return new IndustrialMultiblockBlueprint(
                CRYOGENIC_GAS_PLANT_ID,
                "block.galacticraft.cryogenic_gas_plant",
                IndustrialCoreCategory.CHEMISTRY,
                3, 2, 2,
                new Vec3i(1, 0, 0),
                cells,
                standardFormation(GCBlocks.CRYOGENIC_GAS_PLANT)
        );
    }

    /**
     * {@code 3x2x2} Sabatier Chemical Reactor ({@link IndustrialCoreCategory#CHEMISTRY}).
     * Player Left (+X, {@code x=2}) twin reagent sight columns and inlet valves, central fixed-bed catalytic
     * pressure vessel ({@code x=1}), and Player Right (-X, {@code x=0}) twin product sight columns and condenser;
     * master at {@code (1, 0, 0)}.
     */
    private static IndustrialMultiblockBlueprint buildSabatierChemicalReactorBlueprint() {
        List<IndustrialMultiblockBlueprint.CellRequirement> cells = new ArrayList<>(12);
        var p1 = new IndustrialMultiblockBlueprint.IoPortSpec(1, 0, 0, 0, IoPortRole.FLUID, "gui.galacticraft.io_port.fluid");
        var p2 = new IndustrialMultiblockBlueprint.IoPortSpec(2, 2, 0, 0, IoPortRole.FLUID, "gui.galacticraft.io_port.fluid");
        var p3 = new IndustrialMultiblockBlueprint.IoPortSpec(3, 0, 0, 1, IoPortRole.ENERGY, "gui.galacticraft.io_port.energy");
        var p4 = new IndustrialMultiblockBlueprint.IoPortSpec(4, 1, 0, 1, IoPortRole.ITEM_INPUT, "gui.galacticraft.io_port.item_in");
        var p5 = new IndustrialMultiblockBlueprint.IoPortSpec(5, 2, 0, 1, IoPortRole.ITEM_OUTPUT, "gui.galacticraft.io_port.item_out");

        // Layer Y = 0 (Reactor Base Skid & 5 I/O Ports; Master at (1,0,0))
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 0, 0, IndustrialMultiblockBlueprint.CellKind.IO_PORT, p1, Block.box(0.1, 0.0, 0.6, 16.0, 16.0, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 0, 0, IndustrialMultiblockBlueprint.CellKind.CORE, null, SabatierChemicalReactorBlock.MASTER_NORTH_SHAPE));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(2, 0, 0, IndustrialMultiblockBlueprint.CellKind.IO_PORT, p2, Block.box(0.0, 0.0, 0.6, 15.9, 16.0, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 0, 1, IndustrialMultiblockBlueprint.CellKind.IO_PORT, p3, Block.box(0.3, 0.0, 0.0, 16.0, 16.0, 15.4)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 0, 1, IndustrialMultiblockBlueprint.CellKind.IO_PORT, p4, Block.box(0.0, 0.0, 0.0, 16.0, 16.0, 15.9)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(2, 0, 1, IndustrialMultiblockBlueprint.CellKind.IO_PORT, p5, Block.box(0.0, 0.0, 0.0, 15.9, 16.0, 15.4)));

        // Layer Y = 1 (Player Left +X Reagent Columns, Center Catalytic Sight Vessel, Player Right -X Product Columns)
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 1, 0, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null, Block.box(2.6, 0.0, 5.6, 16.0, 14.0, 13.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 1, 0, IndustrialMultiblockBlueprint.CellKind.REINFORCED_GLASS, null, Block.box(0.0, 0.0, 7.2, 16.0, 15.4, 16.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(2, 1, 0, IndustrialMultiblockBlueprint.CellKind.HEAVY_ENGINEERING, null, Block.box(0.0, 0.0, 5.6, 13.4, 14.0, 12.2)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(0, 1, 1, IndustrialMultiblockBlueprint.CellKind.HEAVY_ENGINEERING, null, Block.box(1.0, 0.0, 1.0, 16.0, 9.4, 11.0)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(1, 1, 1, IndustrialMultiblockBlueprint.CellKind.HEAVY_ENGINEERING, null, Block.box(0.0, 0.0, 0.0, 16.0, 15.4, 12.6)));
        cells.add(new IndustrialMultiblockBlueprint.CellRequirement(2, 1, 1, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null, Block.box(0.0, 0.0, 1.0, 14.8, 12.8, 11.0)));

        return new IndustrialMultiblockBlueprint(
                SABATIER_CHEMICAL_REACTOR_ID,
                "block.galacticraft.sabatier_chemical_reactor",
                IndustrialCoreCategory.CHEMISTRY,
                3, 2, 2,
                new Vec3i(1, 0, 0),
                cells,
                standardFormation(GCBlocks.SABATIER_CHEMICAL_REACTOR)
        );
    }
}
