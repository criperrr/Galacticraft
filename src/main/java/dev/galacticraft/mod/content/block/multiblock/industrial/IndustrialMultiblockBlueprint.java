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
import dev.galacticraft.mod.content.GCBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Rotation-aware structural blueprint for an Immersive-Engineering-style industrial multiblock.
 *
 * <p>Canonical orientation assumes the machine front faces {@link Direction#NORTH} ({@code -Z} front,
 * {@code +X} right, {@code +Y} up). Every cell is positioned relative to {@link #masterLocalPos}
 * so multi-block JSON models can stay centered within Minecraft's legal {@code [-16, 32]} bounds.
 */
public final class IndustrialMultiblockBlueprint {
    public enum CellKind {
        CORE,
        CHASSIS,
        HEAVY_ENGINEERING,
        REINFORCED_GLASS,
        IO_PORT
    }

    public record IoPortSpec(
            int portNumber,
            int localX,
            int localY,
            int localZ,
            @NotNull IoPortRole role,
            @NotNull String labelKey
    ) {
    }

    public record CellRequirement(
            int localX,
            int localY,
            int localZ,
            @NotNull CellKind kind,
            @Nullable IoPortSpec ioPort,
            @Nullable VoxelShape canonicalShape
    ) {
        public CellRequirement(
                int localX,
                int localY,
                int localZ,
                @NotNull CellKind kind,
                @Nullable IoPortSpec ioPort
        ) {
            this(localX, localY, localZ, kind, ioPort, null);
        }

        public boolean matches(@NotNull Block block, @NotNull IndustrialCoreCategory category, @NotNull GCModDifficulty difficulty) {
            return switch (this.kind) {
                case CORE -> block instanceof IndustrialCoreBlock core && core.getCategory() == category;
                case CHASSIS -> block == GCBlocks.AEROSPACE_CHASSIS;
                case HEAVY_ENGINEERING -> block == GCBlocks.HEAVY_ENGINEERING_BLOCK;
                case REINFORCED_GLASS -> block == GCBlocks.REINFORCED_CHAMBER_GLASS;
                case IO_PORT -> this.ioPort != null && this.ioPort.role().matchesBlock(block, difficulty);
            };
        }

        public @NotNull Block displayBlock(@NotNull IndustrialCoreCategory category, @NotNull GCModDifficulty difficulty) {
            return switch (this.kind) {
                case CORE -> IndustrialMultiblockRegistry.coreBlockFor(category);
                case CHASSIS -> GCBlocks.AEROSPACE_CHASSIS;
                case HEAVY_ENGINEERING -> GCBlocks.HEAVY_ENGINEERING_BLOCK;
                case REINFORCED_GLASS -> GCBlocks.REINFORCED_CHAMBER_GLASS;
                case IO_PORT -> this.ioPort != null
                        ? this.ioPort.role().preferredBlock(difficulty)
                        : GCBlocks.UNIVERSAL_IO_PORT;
            };
        }
    }

    @FunctionalInterface
    public interface FormationAction {
        boolean form(
                @NotNull ServerLevel level,
                @NotNull BlockPos masterPos,
                @NotNull Direction facing,
                @NotNull Map<BlockPos, BlockState> originalStates,
                boolean instantCreative,
                @Nullable Player player
        );
    }

    private final ResourceLocation id;
    private final String nameKey;
    private final IndustrialCoreCategory category;
    private final int sizeX;
    private final int sizeY;
    private final int sizeZ;
    private final Vec3i masterLocalPos;
    private final List<CellRequirement> cells;
    private final List<IoPortSpec> ioPorts;
    private final FormationAction formationAction;
    private final VoxelShape[][] rotatedCellShapes;

    public IndustrialMultiblockBlueprint(
            @NotNull ResourceLocation id,
            @NotNull String nameKey,
            @NotNull IndustrialCoreCategory category,
            int sizeX,
            int sizeY,
            int sizeZ,
            @NotNull Vec3i masterLocalPos,
            @NotNull List<CellRequirement> cells,
            @NotNull FormationAction formationAction
    ) {
        this.id = id;
        this.nameKey = nameKey;
        this.category = category;
        this.sizeX = sizeX;
        this.sizeY = sizeY;
        this.sizeZ = sizeZ;
        this.masterLocalPos = masterLocalPos;
        this.cells = List.copyOf(cells);
        List<IoPortSpec> ports = new ArrayList<>();
        int totalCells = Math.max(1, sizeX * sizeY * sizeZ);
        this.rotatedCellShapes = new VoxelShape[4][totalCells];
        for (CellRequirement cell : cells) {
            if (cell.ioPort() != null) {
                ports.add(cell.ioPort());
            }
            int idx = cellIndex(cell.localX(), cell.localY(), cell.localZ());
            if (idx >= 0 && idx < totalCells) {
                VoxelShape base = cell.canonicalShape() != null ? cell.canonicalShape() : Shapes.block();
                VoxelShape[] rotated = buildHorizontalShapes(base);
                for (int d = 0; d < 4; d++) {
                    this.rotatedCellShapes[d][idx] = rotated[d];
                }
            }
        }
        this.ioPorts = List.copyOf(ports);
        this.formationAction = formationAction;
    }

    private int cellIndex(int lx, int ly, int lz) {
        if (lx < 0 || ly < 0 || lz < 0 || lx >= this.sizeX || ly >= this.sizeY || lz >= this.sizeZ) {
            return -1;
        }
        return (ly * this.sizeZ + lz) * this.sizeX + lx;
    }

    /**
     * Maps any horizontal {@link Direction} to a dense {@code 0..3} array index (defaults to {@code NORTH = 0}).
     */
    public static int horizontalIndex(@NotNull Direction facing) {
        return switch (facing) {
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> 0; // NORTH
        };
    }

    /**
     * Rotates a canonical {@link Direction#NORTH}-facing {@link VoxelShape} around block center {@code (0.5, y, 0.5)}
     * matching Minecraft's horizontal blockstate rotation ({@code NORTH=0}, {@code EAST=90}, {@code SOUTH=180}, {@code WEST=270}).
     */
    public static @NotNull VoxelShape rotateShape(@NotNull VoxelShape northShape, @NotNull Direction facing) {
        if (facing == Direction.NORTH || facing.getAxis().isVertical() || northShape.isEmpty()) {
            return northShape;
        }
        VoxelShape[] accumulator = new VoxelShape[]{Shapes.empty()};
        northShape.forAllBoxes((minX, minY, minZ, maxX, maxY, maxZ) -> {
            VoxelShape rotatedBox = switch (facing) {
                case EAST -> Shapes.box(1.0 - maxZ, minY, minX, 1.0 - minZ, maxY, maxX);
                case SOUTH -> Shapes.box(1.0 - maxX, minY, 1.0 - maxZ, 1.0 - minX, maxY, 1.0 - minZ);
                case WEST -> Shapes.box(minZ, minY, 1.0 - maxX, maxZ, maxY, 1.0 - minX);
                default -> Shapes.box(minX, minY, minZ, maxX, maxY, maxZ);
            };
            accumulator[0] = Shapes.joinUnoptimized(accumulator[0], rotatedBox, BooleanOp.OR);
        });
        return accumulator[0].optimize();
    }

    /**
     * Precomputes a 4-entry array of rotated {@link VoxelShape}s indexed by {@link #horizontalIndex(Direction)}.
     */
    public static @NotNull VoxelShape[] buildHorizontalShapes(@NotNull VoxelShape northShape) {
        VoxelShape optimizedNorth = northShape.optimize();
        return new VoxelShape[]{
                optimizedNorth,
                rotateShape(optimizedNorth, Direction.EAST),
                rotateShape(optimizedNorth, Direction.SOUTH),
                rotateShape(optimizedNorth, Direction.WEST)
        };
    }

    public @NotNull ResourceLocation id() {
        return this.id;
    }

    public @NotNull String nameKey() {
        return this.nameKey;
    }

    public @NotNull IndustrialCoreCategory category() {
        return this.category;
    }

    public int sizeX() {
        return this.sizeX;
    }

    public int sizeY() {
        return this.sizeY;
    }

    public int sizeZ() {
        return this.sizeZ;
    }

    public @NotNull Vec3i masterLocalPos() {
        return this.masterLocalPos;
    }

    public @NotNull List<CellRequirement> cells() {
        return this.cells;
    }

    public @NotNull List<IoPortSpec> ioPorts() {
        return this.ioPorts;
    }

    public @NotNull FormationAction formationAction() {
        return this.formationAction;
    }

    /**
     * Converts a blueprint-local cell coordinate into world {@link BlockPos} relative to {@code masterPos}.
     */
    public @NotNull BlockPos toWorldPos(@NotNull BlockPos masterPos, @NotNull Direction facing, int localX, int localY, int localZ) {
        int dx = localX - this.masterLocalPos.getX();
        int dy = localY - this.masterLocalPos.getY();
        int dz = localZ - this.masterLocalPos.getZ();
        return switch (facing) {
            case SOUTH -> masterPos.offset(-dx, dy, -dz);
            case EAST -> masterPos.offset(-dz, dy, dx);
            case WEST -> masterPos.offset(dz, dy, -dx);
            default -> masterPos.offset(dx, dy, dz); // NORTH
        };
    }

    /**
     * Computes the world master anchor position so that local bottom layer {@code localY == 0}
     * rests flush at {@code groundAirPos.getY()} instead of sinking below floor level when
     * {@code masterLocalPos.getY() > 0} (e.g. {@code 2x3x2} VIM or {@code 3x3x2} Leaching Plant).
     */
    public @NotNull BlockPos computeGroundedMasterPos(@NotNull BlockPos groundAirPos) {
        return groundAirPos.above(this.masterLocalPos.getY());
    }

    /**
     * Computes the world master anchor position from a player right-click on {@code clickedPos}
     * along {@code clickedFace}. Clicking the ground ({@link Direction#UP}) or any horizontal side
     * aligns local layer {@code 0} flush with {@code clickedPos.relative(clickedFace).getY()};
     * clicking a ceiling ({@link Direction#DOWN}) aligns the top layer {@code sizeY - 1} flush below it.
     */
    public @NotNull BlockPos computeAnchoredMasterPos(@NotNull BlockPos clickedPos, @NotNull Direction clickedFace) {
        BlockPos adjacentPos = clickedPos.relative(clickedFace);
        if (clickedFace == Direction.DOWN) {
            int layersAboveMaster = Math.max(0, (this.sizeY - 1) - this.masterLocalPos.getY());
            return adjacentPos.below(layersAboveMaster);
        }
        return this.computeGroundedMasterPos(adjacentPos);
    }

    /**
     * Converts a world {@link BlockPos} back into canonical blueprint-local coordinates, or returns
     * {@code null} if {@code worldPos} lies outside this blueprint's bounding grid.
     */
    public @Nullable Vec3i toLocalPos(@NotNull BlockPos masterPos, @NotNull Direction facing, @NotNull BlockPos worldPos) {
        int wx = worldPos.getX() - masterPos.getX();
        int wy = worldPos.getY() - masterPos.getY();
        int wz = worldPos.getZ() - masterPos.getZ();
        int dx;
        int dz;
        switch (facing) {
            case SOUTH -> {
                dx = -wx;
                dz = -wz;
            }
            case EAST -> {
                dx = wz;
                dz = -wx;
            }
            case WEST -> {
                dx = -wz;
                dz = wx;
            }
            default -> {
                dx = wx;
                dz = wz;
            }
        }
        int lx = this.masterLocalPos.getX() + dx;
        int ly = this.masterLocalPos.getY() + wy;
        int lz = this.masterLocalPos.getZ() + dz;
        if (cellIndex(lx, ly, lz) < 0) {
            return null;
        }
        return new Vec3i(lx, ly, lz);
    }

    /**
     * Returns the pre-rotated {@link VoxelShape} for a blueprint-local cell in O(1) without allocation,
     * or {@code null} if the coordinate is outside the blueprint.
     */
    public @Nullable VoxelShape getCellShape(@NotNull Direction facing, int localX, int localY, int localZ) {
        int idx = cellIndex(localX, localY, localZ);
        if (idx < 0) {
            return null;
        }
        return this.rotatedCellShapes[horizontalIndex(facing)][idx];
    }

    /**
     * Returns the pre-rotated {@link VoxelShape} for the master cell at {@link #masterLocalPos}.
     */
    public @NotNull VoxelShape getMasterShape(@NotNull Direction facing) {
        VoxelShape shape = getCellShape(facing, this.masterLocalPos.getX(), this.masterLocalPos.getY(), this.masterLocalPos.getZ());
        return shape != null ? shape : Shapes.block();
    }

    /**
     * Zero-allocation O(1) lookup of the pre-rotated {@link VoxelShape} for any world cell
     * belonging to a formed multiblock anchored at {@code masterPos} with orientation {@code facing}.
     */
    public @Nullable VoxelShape resolveShape(@NotNull BlockPos masterPos, @NotNull Direction facing, @NotNull BlockPos worldPos) {
        int wx = worldPos.getX() - masterPos.getX();
        int wy = worldPos.getY() - masterPos.getY();
        int wz = worldPos.getZ() - masterPos.getZ();
        int dx;
        int dz;
        switch (facing) {
            case SOUTH -> {
                dx = -wx;
                dz = -wz;
            }
            case EAST -> {
                dx = wz;
                dz = -wx;
            }
            case WEST -> {
                dx = -wz;
                dz = wx;
            }
            default -> {
                dx = wx;
                dz = wz;
            }
        }
        int idx = cellIndex(this.masterLocalPos.getX() + dx, this.masterLocalPos.getY() + wy, this.masterLocalPos.getZ() + dz);
        return idx >= 0 ? this.rotatedCellShapes[horizontalIndex(facing)][idx] : null;
    }

    /**
     * Finds the {@link IoPortSpec} located at {@code worldPos}, or {@code null} if none.
     */
    public @Nullable IoPortSpec findPortAt(@NotNull BlockPos masterPos, @NotNull Direction facing, @NotNull BlockPos worldPos) {
        for (IoPortSpec port : this.ioPorts) {
            if (toWorldPos(masterPos, facing, port.localX(), port.localY(), port.localZ()).equals(worldPos)) {
                return port;
            }
        }
        return null;
    }

    /**
     * Checks chunk safety and validates every block in the blueprint against {@code difficulty}.
     */
    public boolean matches(@NotNull LevelReader level, @NotNull BlockPos masterPos, @NotNull Direction facing, @NotNull GCModDifficulty difficulty) {
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;

        for (CellRequirement cell : this.cells) {
            BlockPos wp = toWorldPos(masterPos, facing, cell.localX(), cell.localY(), cell.localZ());
            if (wp.getX() < minX) minX = wp.getX();
            if (wp.getY() < minY) minY = wp.getY();
            if (wp.getZ() < minZ) minZ = wp.getZ();
            if (wp.getX() > maxX) maxX = wp.getX();
            if (wp.getY() > maxY) maxY = wp.getY();
            if (wp.getZ() > maxZ) maxZ = wp.getZ();
        }
        if (!level.hasChunksAt(new BlockPos(minX, minY, minZ), new BlockPos(maxX, maxY, maxZ))) {
            return false;
        }
        for (CellRequirement cell : this.cells) {
            BlockPos wp = toWorldPos(masterPos, facing, cell.localX(), cell.localY(), cell.localZ());
            BlockState state = level.getBlockState(wp);
            if (!cell.matches(state.getBlock(), this.category, difficulty)) {
                return false;
            }
        }
        return true;
    }
}
