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

package dev.galacticraft.mod.content.block;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.decoration.FlagBlock;
import dev.galacticraft.mod.content.block.decoration.VacuumGlassBlock;
import dev.galacticraft.mod.content.block.environment.MoonTangleBlock;
import dev.galacticraft.mod.content.block.machine.GCMachineShapes;
import dev.galacticraft.mod.content.block.platform.GantryCraneRailBlock;
import dev.galacticraft.mod.content.block.platform.ReinforcedLaunchPadBlock;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies exact model-aligned {@link VoxelShape} hitboxes, zero-allocation static caching,
 * glass transparency rendering overrides, and {@code GCBlockTags.SEALABLE} airtightness preservation.
 */
class BlockHitboxIntegrityTest {
    private static final double EPS = 1.0e-5;

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        GCBlocks.register();
    }

    @Test
    void vacuumGlassHitboxMatches8PxPaneAcrossAllConnectionTopologies() {
        VacuumGlassBlock glass = (VacuumGlassBlock) GCBlocks.VACUUM_GLASS;
        BlockState base = glass.defaultBlockState();

        // Isolated (0 connections) -> 8px thick centered pane along X axis (Z: 4..12)
        BlockState isoX = base.setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X);
        VoxelShape shapeIsoX = isoX.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        AABB boxIsoX = shapeIsoX.bounds();
        assertEquals(0.25, boxIsoX.minZ, EPS);
        assertEquals(0.75, boxIsoX.maxZ, EPS);
        assertEquals(0.0, boxIsoX.minX, EPS);
        assertEquals(1.0, boxIsoX.maxX, EPS);
        assertNotEquals(Shapes.block(), shapeIsoX, "VacuumGlass must not fall back to a 16x16x16 cube");
        assertSame(shapeIsoX, isoX.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO), "VacuumGlass shape must be statically cached");

        // Isolated Z axis -> 8px thick along Z (X: 4..12)
        BlockState isoZ = base.setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.Z);
        AABB boxIsoZ = isoZ.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).bounds();
        assertEquals(0.25, boxIsoZ.minX, EPS);
        assertEquals(0.75, boxIsoZ.maxX, EPS);
        assertEquals(0.0, boxIsoZ.minZ, EPS);
        assertEquals(1.0, boxIsoZ.maxZ, EPS);

        // Straight N+S connection -> X in [0.25, 0.75], Z in [0, 1]
        BlockState straightNS = base.setValue(BlockStateProperties.NORTH, true).setValue(BlockStateProperties.SOUTH, true);
        AABB boxNS = straightNS.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).bounds();
        assertEquals(0.25, boxNS.minX, EPS);
        assertEquals(0.75, boxNS.maxX, EPS);
        assertEquals(0.0, boxNS.minZ, EPS);
        assertEquals(1.0, boxNS.maxZ, EPS);

        // 45-degree L-corner N+E -> spans N (minZ=0) and E (maxX=1), leaves SW quadrant open
        BlockState cornerNE = base.setValue(BlockStateProperties.NORTH, true).setValue(BlockStateProperties.EAST, true);
        AABB boxNE = cornerNE.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).bounds();
        assertEquals(0.25, boxNE.minX, EPS);
        assertEquals(1.0, boxNE.maxX, EPS);
        assertEquals(0.0, boxNE.minZ, EPS);
        assertEquals(0.75, boxNE.maxZ, EPS);

        // 4-way cross -> reaches all 4 edges without being a solid 16x16 cube
        BlockState cross = base
                .setValue(BlockStateProperties.NORTH, true)
                .setValue(BlockStateProperties.SOUTH, true)
                .setValue(BlockStateProperties.EAST, true)
                .setValue(BlockStateProperties.WEST, true);
        VoxelShape crossShape = cross.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        assertNotEquals(Shapes.block(), crossShape);
        assertEquals(Shapes.empty(), cross.getVisualShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, CollisionContext.empty()));
        assertEquals(1.0F, cross.getShadeBrightness(EmptyBlockGetter.INSTANCE, BlockPos.ZERO), 1e-5F);
        assertTrue(cross.propagatesSkylightDown(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
    }

    @Test
    void vacuumGlassVariantsAreRegisteredInSealableTagJson() throws Exception {
        InputStream in = BlockHitboxIntegrityTest.class.getResourceAsStream("/data/galacticraft/tags/block/sealable.json");
        assertNotNull(in, "Generated sealable.json tag must be packaged on the classpath");
        JsonObject root;
        try (InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            root = new Gson().fromJson(reader, JsonObject.class);
        }
        JsonArray values = root.getAsJsonArray("values");
        Set<String> ids = new HashSet<>();
        values.forEach(e -> ids.add(e.getAsString()));
        assertTrue(ids.contains("galacticraft:vacuum_glass"), "vacuum_glass must be in galacticraft:sealable");
        assertTrue(ids.contains("galacticraft:vacuum_glass_clear"), "vacuum_glass_clear must be in galacticraft:sealable");
        assertTrue(ids.contains("galacticraft:vacuum_glass_strong"), "vacuum_glass_strong must be in galacticraft:sealable");
    }

    @Test
    void reinforcedLaunchPadAndGantryHitboxesMatchModelsAndCacheStatically() {
        BlockState unformedCenter = GCBlocks.REINFORCED_LAUNCH_PAD.defaultBlockState()
                .setValue(ReinforcedLaunchPadBlock.LANDING_PAD, false)
                .setValue(ReinforcedLaunchPadBlock.PART, ReinforcedLaunchPadBlock.PadPart.CENTER);
        VoxelShape s1 = unformedCenter.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        assertEquals(4.0 / 16.0, s1.bounds().maxY, EPS);
        assertSame(s1, unformedCenter.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));

        BlockState formedCurb = GCBlocks.REINFORCED_LAUNCH_PAD.defaultBlockState()
                .setValue(ReinforcedLaunchPadBlock.LANDING_PAD, true)
                .setValue(ReinforcedLaunchPadBlock.PART, ReinforcedLaunchPadBlock.PadPart.SIDE)
                .setValue(ReinforcedLaunchPadBlock.FACING, Direction.NORTH);
        assertEquals(9.0 / 16.0, formedCurb.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).bounds().maxY, EPS);

        BlockState formedCorner = GCBlocks.REINFORCED_LAUNCH_PAD.defaultBlockState()
                .setValue(ReinforcedLaunchPadBlock.LANDING_PAD, true)
                .setValue(ReinforcedLaunchPadBlock.PART, ReinforcedLaunchPadBlock.PadPart.CORNER)
                .setValue(ReinforcedLaunchPadBlock.FACING, Direction.NORTH);
        assertEquals(10.0 / 16.0, formedCorner.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).bounds().maxY, EPS);

        // Gantry truss: 14x16x14 inset frame (1..15)
        BlockState truss = GCBlocks.GANTRY_TRUSS.defaultBlockState();
        AABB trussBox = truss.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).bounds();
        assertEquals(1.0 / 16.0, trussBox.minX, EPS);
        assertEquals(15.0 / 16.0, trussBox.maxX, EPS);
        assertEquals(1.0, trussBox.maxY, EPS);

        // Gantry crane rail: distinct rotated shapes & cached
        BlockState railN = GCBlocks.GANTRY_CRANE_RAIL.defaultBlockState()
                .setValue(GantryCraneRailBlock.FACING, Direction.NORTH)
                .setValue(GantryCraneRailBlock.CORNER, false);
        BlockState railE = railN.setValue(GantryCraneRailBlock.FACING, Direction.EAST);
        VoxelShape railNShape = railN.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        assertSame(railNShape, railN.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
        assertNotEquals(railNShape.bounds(), railE.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).bounds());
    }

    @Test
    void solarPanelCrashedProbeFloraFlagDetectorAndWalkwayHitboxesAreAccurateAndCached() {
        // Solar Panel Part inspects BlockGetter for pole (y+1) and top array (y+2)
        BlockPos basePos = new BlockPos(0, 64, 0);
        BlockPos polePos = basePos.above();
        BlockPos topPos = basePos.above(2);
        BlockGetter solarWorld = new MapBlockGetter(Map.of(
                basePos, GCBlocks.BASIC_SOLAR_PANEL.defaultBlockState(),
                polePos, GCBlocks.SOLAR_PANEL_PART.defaultBlockState(),
                topPos, GCBlocks.SOLAR_PANEL_PART.defaultBlockState()
        ));

        AABB poleBox = GCBlocks.SOLAR_PANEL_PART.defaultBlockState().getShape(solarWorld, polePos).bounds();
        assertEquals(4.0 / 16.0, poleBox.minX, EPS);
        assertEquals(12.0 / 16.0, poleBox.maxX, EPS);

        AABB topBox = GCBlocks.SOLAR_PANEL_PART.defaultBlockState().getShape(solarWorld, topPos).bounds();
        assertEquals(5.0 / 16.0, topBox.maxY, EPS);

        // Crashed Probe
        BlockState probe = GCBlocks.CRASHED_PROBE.defaultBlockState();
        assertEquals(11.0 / 16.0, probe.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).bounds().maxY, EPS);

        // Moon Shrubs & Moon Weed
        BlockState shrub = GCBlocks.MOON_SHRUBS.defaultBlockState();
        assertEquals(3.0 / 16.0, shrub.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).bounds().maxY, EPS);
        BlockState weed = GCBlocks.MOON_WEED.defaultBlockState();
        assertEquals(13.0 / 16.0, weed.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).bounds().maxY, EPS);

        // Flag & Moon Tangle static caching
        BlockState flag = GCBlocks.FLAGS.get(DyeColor.WHITE).defaultBlockState()
                .setValue(FlagBlock.SECTION, FlagBlock.Section.BOTTOM);
        assertSame(flag.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO), flag.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
        BlockState tangle = GCBlocks.MOON_TANGLE.defaultBlockState().setValue(MoonTangleBlock.PART, MoonTangleBlock.Part.END);
        assertSame(tangle.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO), tangle.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));

        // Oxygen Detector rotated shapes
        VoxelShape detN = GCMachineShapes.detectorForFacing(Direction.NORTH);
        VoxelShape detE = GCMachineShapes.detectorForFacing(Direction.EAST);
        assertSame(detN, GCMachineShapes.detectorForFacing(Direction.NORTH));
        assertNotEquals(detN.bounds(), detE.bounds());

        // Walkway thread-safe cached lookup
        BlockState walkway = GCBlocks.WALKWAY.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.DOWN);
        assertSame(walkway.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO), walkway.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
    }

    private static final class MapBlockGetter implements BlockGetter {
        private final Map<BlockPos, BlockState> blocks;

        private MapBlockGetter(Map<BlockPos, BlockState> blocks) {
            this.blocks = new HashMap<>(blocks);
        }

        @Override
        public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
            return null;
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            return this.blocks.getOrDefault(pos, Blocks.AIR.defaultBlockState());
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return Fluids.EMPTY.defaultFluidState();
        }

        @Override
        public int getHeight() {
            return 256;
        }

        @Override
        public int getMinBuildHeight() {
            return 0;
        }
    }
}
