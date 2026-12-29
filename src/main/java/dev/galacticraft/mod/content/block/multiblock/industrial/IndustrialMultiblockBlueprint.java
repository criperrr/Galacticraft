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
            @Nullable IoPortSpec ioPort
    ) {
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
        for (CellRequirement cell : cells) {
            if (cell.ioPort() != null) {
                ports.add(cell.ioPort());
            }
        }
        this.ioPorts = List.copyOf(ports);
        this.formationAction = formationAction;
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
