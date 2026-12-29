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

package dev.galacticraft.mod;

import dev.galacticraft.api.component.AlloyFormulation;
import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.mod.content.block.entity.machine.IndustrialArcFurnaceBlockEntity;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneDefinition;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneMatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class IndustrialMultiblockUnitTest {
    @Test
    void subZoneDefinitionRejectsSmallerThan4x4Px() {
        assertThrows(IllegalArgumentException.class, () -> new SubZoneDefinition(
                "tiny",
                new AABB(0.0, 0.0, 0.0, 0.125, 0.5, 0.5),
                SubZoneDefinition.Role.LEVER,
                "label",
                "hint"
        ));
    }

    @Test
    void subZoneMatcherRoundTripsAllFourHorizontalFacings() {
        BlockPos origin = new BlockPos(10, 64, -20);
        Vec3 localSample = new Vec3(-0.6, 1.2, 0.35);

        for (Direction facing : new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
            Vec3 world = SubZoneMatcher.localToWorld(origin, facing, localSample);
            Vec3 back = SubZoneMatcher.worldToLocal(origin, facing, world);
            assertEquals(localSample.x, back.x, 1.0e-5, "X mismatch for " + facing);
            assertEquals(localSample.y, back.y, 1.0e-5, "Y mismatch for " + facing);
            assertEquals(localSample.z, back.z, 1.0e-5, "Z mismatch for " + facing);
        }
    }

    @Test
    void subZoneMatcherRayClipsRecessedArcFurnaceZones() {
        BlockPos origin = new BlockPos(0, 70, 0);
        List<SubZoneDefinition> zones = IndustrialArcFurnaceBlockEntity.SUB_ZONES;

        // Player standing in front (-Z) aiming at the left upper arc lever
        Vec3 eye = new Vec3(-0.60, 71.25, -2.5);
        Vec3 end = new Vec3(-0.60, 71.25, 2.0);
        SubZoneDefinition leverHit = SubZoneMatcher.matchRay(origin, Direction.NORTH, eye, end, zones);
        assertNotNull(leverHit);
        assertEquals(IndustrialArcFurnaceBlockEntity.ZONE_ARC_LEVER, leverHit.id());

        // Aiming at center open crucible bay
        Vec3 crucEye = new Vec3(0.50, 70.85, -2.5);
        Vec3 crucEnd = new Vec3(0.50, 70.85, 2.0);
        SubZoneDefinition crucibleHit = SubZoneMatcher.matchRay(origin, Direction.NORTH, crucEye, crucEnd, zones);
        assertNotNull(crucibleHit);
        assertEquals(IndustrialArcFurnaceBlockEntity.ZONE_CRUCIBLE, crucibleHit.id());

        // Aiming at right quench drawer
        Vec3 quenchEye = new Vec3(1.55, 70.55, -2.5);
        Vec3 quenchEnd = new Vec3(1.55, 70.55, 2.0);
        SubZoneDefinition quenchHit = SubZoneMatcher.matchRay(origin, Direction.NORTH, quenchEye, quenchEnd, zones);
        assertNotNull(quenchHit);
        assertEquals(IndustrialArcFurnaceBlockEntity.ZONE_QUENCH_DRAWER, quenchHit.id());
    }

    @Test
    void alloyFormulationComputesDistinctPhysicalPillars() {
        AlloyFormulation annealed = new AlloyFormulation("iron", "carbon", AlloyFormulation.Ratio.R80_20, AlloyFormulation.Treatment.ANNEALED);
        AlloyFormulation tempered = new AlloyFormulation("iron", "carbon", AlloyFormulation.Ratio.R60_40, AlloyFormulation.Treatment.TEMPERED);

        assertTrue(annealed.massMultiplier() < 1.0F, "Annealed must reduce mass");
        assertTrue(tempered.pressureMultiplier() > annealed.pressureMultiplier(), "Tempered 60/40 must increase pressure resistance");
        assertTrue(tempered.thermalBonusK() > annealed.thermalBonusK(), "Tempered 60/40 must raise thermal ceiling");
    }

    @Test
    void arcFurnaceDurationScalesAcrossDifficulties() {
        assertEquals(80, IndustrialArcFurnaceBlockEntity.computeDurationTicks(GCModDifficulty.EASY));
        assertEquals(160, IndustrialArcFurnaceBlockEntity.computeDurationTicks(GCModDifficulty.NORMAL));
        assertEquals(320, IndustrialArcFurnaceBlockEntity.computeDurationTicks(GCModDifficulty.HARDCORE));
    }

    @Test
    void subZoneMatcherDoesNotXRayThroughRearWall() {
        BlockPos origin = new BlockPos(0, 70, 0);
        // Player standing behind the multiblock (+Z) hitting the back wall at z=2.0 with clamped ray (+0.35b)
        Vec3 rearEye = new Vec3(0.50, 70.85, 4.0);
        Vec3 clampedEnd = new Vec3(0.50, 70.85, 1.65);
        SubZoneDefinition hit = SubZoneMatcher.matchRay(origin, Direction.NORTH, rearEye, clampedEnd, IndustrialArcFurnaceBlockEntity.SUB_ZONES);
        assertNull(hit, "Clamped ray hitting the solid rear wall must not x-ray match front crucible/controls");
    }
}
