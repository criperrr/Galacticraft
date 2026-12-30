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

import dev.galacticraft.api.alloy.AlloyPillars;
import dev.galacticraft.api.component.AlloyFormulation;
import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.mod.alloy.AlloyBaseSpec;
import dev.galacticraft.mod.alloy.AlloyDopantSpec;
import dev.galacticraft.mod.alloy.AlloyRegistry;
import dev.galacticraft.mod.alloy.CanonicalAlloySpec;
import dev.galacticraft.mod.content.block.entity.machine.IndustrialArcFurnaceBlockEntity;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialCoreCategory;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockBlueprint;
import dev.galacticraft.mod.content.block.multiblock.industrial.IoPortRole;
import dev.galacticraft.mod.content.block.multiblock.industrial.MultiblockPortMode;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneDefinition;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneMatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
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
    void subZoneMatcherRayClipsPurposefulArcFurnaceZones() {
        BlockPos origin = new BlockPos(0, 70, 0);
        List<SubZoneDefinition> zones = IndustrialArcFurnaceBlockEntity.SUB_ZONES;
        assertEquals(2, zones.size(), "Only practical 3D sub-zones (crucible + control panel) should be registered");

        // Aiming at center open crucible bay
        Vec3 crucEye = new Vec3(0.50, 70.85, -2.5);
        Vec3 crucEnd = new Vec3(0.50, 70.85, 2.0);
        SubZoneDefinition crucibleHit = SubZoneMatcher.matchRay(origin, Direction.NORTH, crucEye, crucEnd, zones);
        assertNotNull(crucibleHit);
        assertEquals(IndustrialArcFurnaceBlockEntity.ZONE_CRUCIBLE, crucibleHit.id());

        // Aiming at left ergonomic operator control panel
        Vec3 panelEye = new Vec3(-0.60, 70.50, -2.5);
        Vec3 panelEnd = new Vec3(-0.60, 70.50, 2.0);
        SubZoneDefinition panelHit = SubZoneMatcher.matchRay(origin, Direction.NORTH, panelEye, panelEnd, zones);
        assertNotNull(panelHit);
        assertEquals(IndustrialArcFurnaceBlockEntity.ZONE_CONTROL_PANEL, panelHit.id());
    }

    @Test
    void multiblockPortModePacksUnpacksAndCyclesCleanly() {
        int packed = IndustrialArcFurnaceBlockEntity.DEFAULT_PACKED_PORT_MODES;
        assertEquals(MultiblockPortMode.ENERGY_IN, MultiblockPortMode.unpackMode(packed, 1, IoPortRole.ENERGY));
        assertEquals(MultiblockPortMode.ITEM_IN, MultiblockPortMode.unpackMode(packed, 2, IoPortRole.ITEM_INPUT));
        assertEquals(MultiblockPortMode.ITEM_OUT, MultiblockPortMode.unpackMode(packed, 3, IoPortRole.ITEM_OUTPUT));

        int updated = MultiblockPortMode.packMode(packed, 1, MultiblockPortMode.ITEM_BOTH);
        assertEquals(MultiblockPortMode.ITEM_BOTH, MultiblockPortMode.unpackMode(updated, 1, IoPortRole.ENERGY));
        assertEquals(MultiblockPortMode.ITEM_IN, MultiblockPortMode.unpackMode(updated, 2, IoPortRole.ITEM_INPUT));
        assertEquals(MultiblockPortMode.ITEM_OUT, MultiblockPortMode.unpackMode(updated, 3, IoPortRole.ITEM_OUTPUT));

        MultiblockPortMode next = MultiblockPortMode.cycle(MultiblockPortMode.ENERGY_IN, IndustrialArcFurnaceBlockEntity.SUPPORTED_PORT_MODES, false);
        assertEquals(MultiblockPortMode.ITEM_IN, next);
        MultiblockPortMode prev = MultiblockPortMode.cycle(MultiblockPortMode.ENERGY_IN, IndustrialArcFurnaceBlockEntity.SUPPORTED_PORT_MODES, true);
        assertEquals(MultiblockPortMode.DISABLED, prev);
    }

    @Test
    void alloyFormulationComputesDistinctPhysicalPillars() {
        AlloyFormulation annealed = new AlloyFormulation("iron", "carbon", AlloyFormulation.Ratio.R80_20, AlloyFormulation.Treatment.ANNEALED);
        AlloyFormulation tempered = new AlloyFormulation("iron", "carbon", AlloyFormulation.Ratio.R60_40, AlloyFormulation.Treatment.TEMPERED);

        assertTrue(annealed.massMultiplier() < 1.0F, "Annealed must reduce mass");
        assertTrue(tempered.pressureMultiplier() > annealed.pressureMultiplier(), "Tempered 60/40 must increase pressure resistance");
        assertTrue(tempered.thermalBonusK() > annealed.thermalBonusK(), "Tempered 60/40 must raise thermal ceiling");

        // Verify distinct stoichiometric batch quantities for 80/20 (4:1), 70/30 (7:3), 60/40 (3:2)
        assertEquals(4, AlloyFormulation.Ratio.R80_20.baseCost());
        assertEquals(1, AlloyFormulation.Ratio.R80_20.dopantCost());
        assertEquals("4:1", AlloyFormulation.Ratio.R80_20.costLabel());
        assertEquals(7, AlloyFormulation.Ratio.R70_30.baseCost());
        assertEquals(3, AlloyFormulation.Ratio.R70_30.dopantCost());
        assertEquals("7:3", AlloyFormulation.Ratio.R70_30.costLabel());
        assertEquals(3, AlloyFormulation.Ratio.R60_40.baseCost());
        assertEquals(2, AlloyFormulation.Ratio.R60_40.dopantCost());
        assertEquals("3:2", AlloyFormulation.Ratio.R60_40.costLabel());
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

    @Test
    void rotateShapeMatchesHorizontalBlockStateConventionAcrossAllFourFacings() {
        // Asymmetric box in NORTH space: x in [2/16, 6/16], y in [0, 8/16], z in [0, 4/16] (front-left)
        VoxelShape north = Shapes.box(0.125, 0.0, 0.0, 0.375, 0.5, 0.25);

        AABB bNorth = IndustrialMultiblockBlueprint.rotateShape(north, Direction.NORTH).bounds();
        assertEquals(new AABB(0.125, 0.0, 0.0, 0.375, 0.5, 0.25), bNorth);

        // EAST (90 deg CW): [1 - maxZ, minY, minX] -> [1 - minZ, maxY, maxX] = [0.75, 0, 0.125] -> [1.0, 0.5, 0.375]
        AABB bEast = IndustrialMultiblockBlueprint.rotateShape(north, Direction.EAST).bounds();
        assertEquals(new AABB(0.75, 0.0, 0.125, 1.0, 0.5, 0.375), bEast);

        // SOUTH (180 deg): [1 - maxX, minY, 1 - maxZ] -> [1 - minX, maxY, 1 - minZ] = [0.625, 0, 0.75] -> [0.875, 0.5, 1.0]
        AABB bSouth = IndustrialMultiblockBlueprint.rotateShape(north, Direction.SOUTH).bounds();
        assertEquals(new AABB(0.625, 0.0, 0.75, 0.875, 0.5, 1.0), bSouth);

        // WEST (270 deg CW): [minZ, minY, 1 - maxX] -> [maxZ, maxY, 1 - minX] = [0.0, 0, 0.625] -> [0.25, 0.5, 0.875]
        AABB bWest = IndustrialMultiblockBlueprint.rotateShape(north, Direction.WEST).bounds();
        assertEquals(new AABB(0.0, 0.0, 0.625, 0.25, 0.5, 0.875), bWest);
    }

    @Test
    void blueprintToLocalPosAndResolveShapeRoundTripAllFourFacings() {
        VoxelShape lowConsoleCap = Shapes.box(0.125, 0.0, 0.25, 0.625, 0.4375, 1.0);
        VoxelShape masterShape = Shapes.box(0.0, 0.0, 0.0, 1.0, 0.875, 1.0);
        IndustrialMultiblockBlueprint bp = new IndustrialMultiblockBlueprint(
                ResourceLocation.fromNamespaceAndPath("galacticraft", "test_hitbox_bp"),
                "test.bp",
                IndustrialCoreCategory.METALLURGY,
                3, 2, 2,
                new Vec3i(1, 0, 0),
                List.of(
                        new IndustrialMultiblockBlueprint.CellRequirement(1, 0, 0, IndustrialMultiblockBlueprint.CellKind.CORE, null, masterShape),
                        new IndustrialMultiblockBlueprint.CellRequirement(0, 1, 0, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null, lowConsoleCap)
                ),
                (level, masterPos, facing, originalStates, instantCreative, player) -> true
        );

        BlockPos masterPos = new BlockPos(42, 70, -15);
        for (Direction facing : new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
            BlockPos consoleWorld = bp.toWorldPos(masterPos, facing, 0, 1, 0);
            Vec3i back = bp.toLocalPos(masterPos, facing, consoleWorld);
            assertEquals(new Vec3i(0, 1, 0), back, "toLocalPos must round-trip for " + facing);

            VoxelShape resolved = bp.resolveShape(masterPos, facing, consoleWorld);
            assertNotNull(resolved, "resolveShape must return cached shape for " + facing);
            assertEquals(
                    IndustrialMultiblockBlueprint.rotateShape(lowConsoleCap, facing).bounds(),
                    resolved.bounds(),
                    "resolveShape must match rotated canonical shape for " + facing
            );
            assertEquals(0.4375, resolved.bounds().maxY, 1.0e-5, "Low console cap must stay 7px tall for " + facing);
            assertNull(bp.resolveShape(masterPos, facing, masterPos.above(5)), "Out-of-bounds cell must return null");
        }
    }

    @Test
    void nonUniformFootprintsWithElevatedMasterAndFourBlockWidthRoundTripAllFourFacings() {
        VoxelShape hopperShape = Shapes.box(0.0, 0.0, 0.0625, 1.0, 0.9375, 1.0);
        VoxelShape condenserShape = Shapes.box(0.0, 0.0, 0.0, 0.9375, 1.0, 0.875);
        IndustrialMultiblockBlueprint desorberBp = new IndustrialMultiblockBlueprint(
                ResourceLocation.fromNamespaceAndPath("galacticraft", "test_4x2x2"),
                "test.4x2x2",
                IndustrialCoreCategory.METALLURGY,
                4, 2, 2,
                new Vec3i(1, 0, 0),
                List.of(
                        new IndustrialMultiblockBlueprint.CellRequirement(0, 1, 0, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null, hopperShape),
                        new IndustrialMultiblockBlueprint.CellRequirement(3, 1, 1, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null, condenserShape)
                ),
                (level, masterPos, facing, originalStates, instantCreative, player) -> true
        );
        IndustrialMultiblockBlueprint tallBp = new IndustrialMultiblockBlueprint(
                ResourceLocation.fromNamespaceAndPath("galacticraft", "test_2x3x2"),
                "test.2x3x2",
                IndustrialCoreCategory.METALLURGY,
                2, 3, 2,
                new Vec3i(0, 1, 0),
                List.of(
                        new IndustrialMultiblockBlueprint.CellRequirement(0, 0, 0, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null, Shapes.block()),
                        new IndustrialMultiblockBlueprint.CellRequirement(1, 2, 1, IndustrialMultiblockBlueprint.CellKind.CHASSIS, null, condenserShape)
                ),
                (level, masterPos, facing, originalStates, instantCreative, player) -> true
        );

        BlockPos masterPos = new BlockPos(10, 64, 20);
        for (Direction facing : new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
            BlockPos farCondenser = desorberBp.toWorldPos(masterPos, facing, 3, 1, 1);
            assertEquals(new Vec3i(3, 1, 1), desorberBp.toLocalPos(masterPos, facing, farCondenser));
            assertNotNull(desorberBp.resolveShape(masterPos, facing, farCondenser));

            BlockPos lowerPlinth = tallBp.toWorldPos(masterPos, facing, 0, 0, 0);
            assertEquals(masterPos.below(), lowerPlinth, "masterLocalPos.y=1 must place localY=0 directly below master");
            assertEquals(new Vec3i(0, 0, 0), tallBp.toLocalPos(masterPos, facing, lowerPlinth));

            BlockPos topCap = tallBp.toWorldPos(masterPos, facing, 1, 2, 1);
            assertEquals(new Vec3i(1, 2, 1), tallBp.toLocalPos(masterPos, facing, topCap));
            assertNotNull(tallBp.resolveShape(masterPos, facing, topCap));
        }
    }

    @Test
    void alloyCatalogContains13Bases14Dopants13CanonicalsAndEnforcesChemicalRules() {
        AlloyRegistry.resetToDefaults();
        assertEquals(13, AlloyRegistry.allBases().size(), "Must ship 13 base metals");
        assertEquals(14, AlloyRegistry.allDopants().size(), "Must ship 14 dopants (5 non-metallic + 9 metallic)");
        assertEquals(13, AlloyRegistry.allCanonicals().size(), "Must ship 13 canonical alloy names");

        long nonMetallic = AlloyRegistry.allDopants().stream().filter(d -> !d.metallic()).count();
        long metallic = AlloyRegistry.allDopants().stream().filter(AlloyDopantSpec::metallic).count();
        assertEquals(5, nonMetallic, "Must have exactly 5 non-metallic dopants");
        assertEquals(9, metallic, "Must have exactly 9 metallic dopants");

        // Mass conservation vs 1:1 yield
        assertEquals(4, AlloyFormulation.Ratio.R80_20.outputCount(false), "Non-metallic 80/20 must yield 4 (base only)");
        assertEquals(5, AlloyFormulation.Ratio.R80_20.outputCount(true), "Metallic 80/20 must yield 5 (4 base + 1 dopant)");
        assertEquals(7, AlloyFormulation.Ratio.R70_30.outputCount(false), "Non-metallic 70/30 must yield 7");
        assertEquals(10, AlloyFormulation.Ratio.R70_30.outputCount(true), "Metallic 70/30 must yield 10 (7+3)");
        assertEquals(3, AlloyFormulation.Ratio.R60_40.outputCount(false), "Non-metallic 60/40 must yield 3");
        assertEquals(5, AlloyFormulation.Ratio.R60_40.outputCount(true), "Metallic 60/40 must yield 5 (3+2)");

        // Chemical compatibility blocks
        AlloyDopantSpec carbon = AlloyRegistry.getDopant("carbon");
        assertNotNull(carbon);
        assertTrue(carbon.isAllowedForBase("iron"), "Carbon must alloy with Iron (Steel)");
        assertFalse(carbon.isAllowedForBase("copper"), "Carbon must be chemically blocked with Copper");
        assertFalse(carbon.isAllowedForBase("aluminum"), "Carbon must be chemically blocked with Aluminum");
        assertFalse(carbon.isAllowedForBase("lead"), "Carbon must be chemically blocked with Lead");

        // 60/40 integrity penalty (-15%) & REFRACTORY treatment vs ANNEALED / TEMPERED
        AlloyPillars r70 = AlloyRegistry.evaluate(new AlloyFormulation("titanium", "aluminum", AlloyFormulation.Ratio.R70_30, AlloyFormulation.Treatment.ANNEALED));
        AlloyPillars r60 = AlloyRegistry.evaluate(new AlloyFormulation("titanium", "aluminum", AlloyFormulation.Ratio.R60_40, AlloyFormulation.Treatment.ANNEALED));
        assertTrue(r60.integrityMultiplier() < r70.integrityMultiplier(), "60/40 must apply -15% integrity penalty");

        AlloyPillars refractory = AlloyRegistry.evaluate(new AlloyFormulation("niobium", "titanium", AlloyFormulation.Ratio.R80_20, AlloyFormulation.Treatment.REFRACTORY));
        assertNotNull(refractory.canonicalNameKey(), "Niobium+Titanium must resolve to canonical C-103 key");
        assertTrue(refractory.thermalWearMultiplier() <= 0.75, "REFRACTORY must cut thermal wear >=25%");
        assertTrue(refractory.chamberBonus() <= AlloyPillars.MAX_CHAMBER_BONUS + 1.0e-6, "Chamber bonus must never exceed +8%");

        // Exhaustive chamber bonus hard ceiling across every valid base x dopant x ratio x treatment
        for (AlloyBaseSpec base : AlloyRegistry.allBases()) {
            for (AlloyDopantSpec dopant : AlloyRegistry.allDopants()) {
                if (!dopant.isAllowedForBase(base.id())) {
                    continue;
                }
                for (AlloyFormulation.Ratio ratio : AlloyFormulation.Ratio.values()) {
                    for (AlloyFormulation.Treatment treatment : AlloyFormulation.Treatment.values()) {
                        AlloyPillars p = AlloyRegistry.evaluate(new AlloyFormulation(base.id(), dopant.id(), ratio, treatment));
                        assertTrue(p.chamberBonus() <= AlloyPillars.MAX_CHAMBER_BONUS + 1.0e-6,
                                "Chamber bonus exceeded +8% for " + base.id() + "+" + dopant.id() + ": " + p.chamberBonus());
                    }
                }
            }
        }

        // RollForm preservation
        AlloyFormulation ingot = new AlloyFormulation("iron", "carbon", AlloyFormulation.Ratio.R70_30, AlloyFormulation.Treatment.TEMPERED);
        assertEquals(AlloyFormulation.RollForm.INGOT, ingot.form());
        AlloyFormulation plate = ingot.withForm(AlloyFormulation.RollForm.PLATE);
        assertEquals(AlloyFormulation.RollForm.PLATE, plate.form());
        assertEquals(ingot.baseMetal(), plate.baseMetal());
        assertEquals(ingot.dopant(), plate.dopant());
        assertEquals(ingot.ratio(), plate.ratio());
        assertEquals(ingot.treatment(), plate.treatment());

        // Verify all 13 canonical specs resolve cleanly via evaluate()
        for (CanonicalAlloySpec spec : AlloyRegistry.allCanonicals()) {
            String dopantId = spec.dopantIds().getFirst();
            AlloyPillars p = AlloyRegistry.evaluate(new AlloyFormulation(spec.baseMetal(), dopantId, AlloyFormulation.Ratio.R80_20, AlloyFormulation.Treatment.ANNEALED));
            assertEquals(spec.translationKey(), p.canonicalNameKey(), "Canonical alloy translation key mismatch for " + spec.id());
        }
    }

    @Test
    void hologramAnchoringGroundsElevatedMastersFlushOnFloorAcrossAllFacings() {
        IndustrialMultiblockBlueprint elevatedBp = new IndustrialMultiblockBlueprint(
                ResourceLocation.fromNamespaceAndPath("galacticraft", "test_elevated_3x3x2"),
                "test.elevated",
                IndustrialCoreCategory.CHEMISTRY,
                3, 3, 2,
                new Vec3i(1, 1, 0),
                List.of(),
                (level, pos, facing, orig, instant, player) -> true
        );
        IndustrialMultiblockBlueprint groundMasterBp = new IndustrialMultiblockBlueprint(
                ResourceLocation.fromNamespaceAndPath("galacticraft", "test_ground_4x2x2"),
                "test.ground",
                IndustrialCoreCategory.METALLURGY,
                4, 2, 2,
                new Vec3i(1, 0, 0),
                List.of(),
                (level, pos, facing, orig, instant, player) -> true
        );

        BlockPos grassFloor = new BlockPos(12, 63, -8);
        BlockPos airAboveFloor = grassFloor.above(); // Y = 64

        // Clicking the top of a floor block must place local layer Y=0 at Y=64 (never Y=63 inside the grass!)
        BlockPos elevatedAnchor = elevatedBp.computeAnchoredMasterPos(grassFloor, Direction.UP);
        assertEquals(65, elevatedAnchor.getY(), "Elevated master (localY=1) must anchor 1 block above floor air");
        BlockPos groundAnchor = groundMasterBp.computeAnchoredMasterPos(grassFloor, Direction.UP);
        assertEquals(64, groundAnchor.getY(), "Ground master (localY=0) must anchor directly at floor air");

        // Projecting from manual in front of standing player feet at Y=64 must also keep localY=0 at Y=64
        assertEquals(65, elevatedBp.computeGroundedMasterPos(airAboveFloor).getY());
        assertEquals(64, groundMasterBp.computeGroundedMasterPos(airAboveFloor).getY());

        for (Direction facing : new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
            assertEquals(64, elevatedBp.toWorldPos(elevatedAnchor, facing, 0, 0, 0).getY(),
                    "Bottom cell of 3x3x2 must rest flush on floor (Y=64) for facing " + facing);
            assertEquals(66, elevatedBp.toWorldPos(elevatedAnchor, facing, 2, 2, 1).getY(),
                    "Top cell of 3x3x2 must sit at Y=66 for facing " + facing);
            assertEquals(64, groundMasterBp.toWorldPos(groundAnchor, facing, 3, 0, 1).getY(),
                    "Bottom cell of 4x2x2 must rest flush on floor (Y=64) for facing " + facing);
        }

        // Clicking the underside of a ceiling block (Y=70) must place top layer flush at Y=69
        BlockPos ceilingBlock = new BlockPos(12, 70, -8);
        BlockPos ceilingAnchor = elevatedBp.computeAnchoredMasterPos(ceilingBlock, Direction.DOWN);
        assertEquals(69, elevatedBp.toWorldPos(ceilingAnchor, Direction.NORTH, 1, 2, 0).getY(),
                "Top layer must sit flush directly beneath clicked ceiling");
        assertEquals(67, elevatedBp.toWorldPos(ceilingAnchor, Direction.NORTH, 1, 0, 0).getY(),
                "Bottom layer must extend 2 blocks below top layer");
    }

    @Test
    void menuOpenAnimatorTracksViewersSmoothlyAndGatesByGameTime() {
        var animator = new dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMenuOpenAnimator();
        var p1 = java.util.UUID.randomUUID();
        var p2 = java.util.UUID.randomUUID();

        assertTrue(animator.addViewer(p1));
        assertFalse(animator.addViewer(p1), "Duplicate viewer UUID must be ignored");
        assertTrue(animator.addViewer(p2));
        assertEquals(2, animator.getServerViewerCount());
        assertTrue(animator.removeViewer(p1));
        assertEquals(1, animator.getServerViewerCount(), "Second viewer still open must keep count > 0");
        assertTrue(animator.removeViewer(p2));
        assertEquals(0, animator.getServerViewerCount());

        // Client sync + one-shot open burst + tick-rate-locked interpolation
        animator.setClientViewerCount(1);
        assertTrue(animator.consumeOpenBurst(), "0 -> 1 transition must trigger one-shot open burst");
        assertFalse(animator.consumeOpenBurst(), "Open burst must fire strictly once per opening");

        animator.stepClient(100L);
        float afterOneTick = animator.getOpenProgress(1.0F);
        assertTrue(afterOneTick > 0.10F && afterOneTick < 0.50F, "First tick must smoothly advance open progress");
        // Repeating the same gameTime tick (high FPS / Iris shadow pass) must NOT double-advance!
        animator.stepClient(100L);
        assertEquals(afterOneTick, animator.getOpenProgress(1.0F), 1.0e-6F,
                "Same gameTime tick must never double-step animation");

        for (long tick = 101L; tick <= 140L; tick++) {
            animator.stepClient(tick);
        }
        assertEquals(1.0F, animator.getSmoothOpenProgress(1.0F), 1.0e-4F,
                "Open progress must converge cleanly to 1.0");

        animator.setClientViewerCount(0);
        for (long tick = 141L; tick <= 190L; tick++) {
            animator.stepClient(tick);
        }
        assertEquals(0.0F, animator.getSmoothOpenProgress(1.0F), 1.0e-4F,
                "Closing all viewers must converge cleanly back to 0.0");
    }
}
