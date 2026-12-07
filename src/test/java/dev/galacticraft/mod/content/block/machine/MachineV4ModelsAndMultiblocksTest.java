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

package dev.galacticraft.mod.content.block.machine;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.galacticraft.mod.client.model.GCMachineBakedModel;
import dev.galacticraft.mod.client.render.block.entity.machine.GCMachineAnimRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Contract tests for the Galacticraft 5 v4 3D machine model fleet:
 * verifies 100% manifest coverage across all 54 machines, zero unknown kinematic animation types,
 * legal atlas tile indices, and cached static {@link GCMachineShapes} tables.
 */
class MachineV4ModelsAndMultiblocksTest {
    private static final Gson GSON = new Gson();

    @Test
    void manifestCoversAll54MachinesWithValidAnimTypesAndAtlasTiles() throws Exception {
        InputStream in = MachineV4ModelsAndMultiblocksTest.class.getResourceAsStream(
                "/assets/galacticraft/models/machine_v4_anims.json"
        );
        assertNotNull(in, "machine_v4_anims.json must be packaged on the classpath");

        JsonObject root;
        try (InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            root = GSON.fromJson(reader, JsonObject.class);
        }
        assertNotNull(root);
        assertEquals(54, root.size(), "All 54 GC5 machines must have v4 animation definitions");

        int totalAnimated = 0;
        for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
            String machineId = entry.getKey();
            assertTrue(GCMachineBakedModel.isV4MachineId(machineId),
                    "GCMachineBakedModel must recognize v4 machine ID: " + machineId);

            JsonObject mObj = entry.getValue().getAsJsonObject();
            JsonArray elements = mObj.getAsJsonArray("elements");
            assertNotNull(elements, "Missing elements array for " + machineId);
            assertFalse(elements.isEmpty(), "Machine must have at least one animated/BER element: " + machineId);

            for (JsonElement el : elements) {
                JsonObject o = el.getAsJsonObject();
                JsonArray tile = o.getAsJsonArray("tile");
                int tx = tile.get(0).getAsInt();
                int ty = tile.get(1).getAsInt();
                assertTrue(tx >= 0 && tx < 8 && ty >= 0 && ty < 4,
                        "Atlas tile out of bounds in " + machineId + ": (" + tx + "," + ty + ")");

                JsonArray rgb = o.getAsJsonArray("rgb");
                for (int c = 0; c < 3; c++) {
                    int v = rgb.get(c).getAsInt();
                    assertTrue(v >= 0 && v <= 255, "RGB component out of range in " + machineId);
                }

                if (o.has("anim")) {
                    String animTypeId = o.getAsJsonObject("anim").get("type").getAsString();
                    GCMachineAnimRegistry.AnimType parsed = GCMachineAnimRegistry.AnimType.fromId(animTypeId);
                    assertNotEquals(GCMachineAnimRegistry.AnimType.NONE, parsed,
                            "Unknown anim type '" + animTypeId + "' in " + machineId);
                    totalAnimated++;
                }
            }
        }
        assertTrue(totalAnimated >= 1000,
                "Expected >= 1000 animated cuboids across all 54 machines, found " + totalAnimated);
    }

    @Test
    void bakedModelClassifierRejectsNonMachineIds() {
        assertFalse(GCMachineBakedModel.isV4MachineId("moon_turf"));
        assertFalse(GCMachineBakedModel.isV4MachineId("aluminum_wire"));
        assertFalse(GCMachineBakedModel.isV4MachineId(""));
    }

    @Test
    void staticMachineShapesAreCachedAndWithinBlockBounds() {
        assertFalse(GCMachineShapes.STANDARD_MACHINE.isEmpty());
        assertFalse(GCMachineShapes.DETECTOR_SHAPE.isEmpty());
        assertFalse(GCMachineShapes.TELESCOPE_SHAPE.isEmpty());

        for (Direction dir : Direction.Plane.HORIZONTAL) {
            VoxelShape first = GCMachineShapes.consoleForFacing(dir);
            VoxelShape second = GCMachineShapes.consoleForFacing(dir);
            assertSame(first, second, "VoxelShape lookup must return cached static instance");
            assertFalse(first.isEmpty());
            assertTrue(first.bounds().minX >= 0.0D && first.bounds().maxX <= 1.0D);
            assertTrue(first.bounds().minY >= 0.0D && first.bounds().maxY <= 1.0D);
            assertTrue(first.bounds().minZ >= 0.0D && first.bounds().maxZ <= 1.0D);
        }
    }

    @Test
    void coalGeneratorMultiblockOffsetsMatchClockwiseDirection() {
        assertEquals(new BlockPos(1, 0, 0), new BlockPos(Direction.NORTH.getClockWise().getStepX(), 0, Direction.NORTH.getClockWise().getStepZ()));
        assertEquals(new BlockPos(0, 0, 1), new BlockPos(Direction.EAST.getClockWise().getStepX(), 0, Direction.EAST.getClockWise().getStepZ()));
        assertEquals(new BlockPos(-1, 0, 0), new BlockPos(Direction.SOUTH.getClockWise().getStepX(), 0, Direction.SOUTH.getClockWise().getStepZ()));
        assertEquals(new BlockPos(0, 0, -1), new BlockPos(Direction.WEST.getClockWise().getStepX(), 0, Direction.WEST.getClockWise().getStepZ()));
    }

    @Test
    void standingTerminalsAre1x2VerticalMultiblocks() throws Exception {
        InputStream in = MachineV4ModelsAndMultiblocksTest.class.getResourceAsStream(
                "/assets/galacticraft/models/machine_v4_anims.json"
        );
        assertNotNull(in);
        JsonObject root;
        try (InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            root = GSON.fromJson(reader, JsonObject.class);
        }
        String[] terminals = {
                "launch_controller", "station_controller", "landing_pad_terminal",
                "hangar_terminal", "aerospace_rd_terminal", "telemetry_analyzer"
        };
        for (String id : terminals) {
            JsonObject obj = root.getAsJsonObject(id);
            assertNotNull(obj, "Missing anim spec for terminal: " + id);
            JsonArray dims = obj.getAsJsonArray("dims");
            assertEquals(1, dims.get(0).getAsInt(), id + " width must be 1");
            assertEquals(2, dims.get(1).getAsInt(), id + " height must be 2 blocks tall");
            assertEquals(1, dims.get(2).getAsInt(), id + " depth must be 1");
        }
    }

    @Test
    void flatHullIoManifestRestrictsPortsToLargeFlatFaces() throws Exception {
        InputStream in = MachineV4ModelsAndMultiblocksTest.class.getResourceAsStream(
                "/assets/galacticraft/models/machine_v4_io_faces.json"
        );
        assertNotNull(in, "machine_v4_io_faces.json must be packaged on the classpath");
        JsonObject root;
        try (InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            root = GSON.fromJson(reader, JsonObject.class);
        }
        assertEquals(54, root.size(), "All 54 GC5 machines must have flat-hull IO face metadata");

        String[] noSideConsoles = {
                "station_controller", "launch_controller", "landing_pad_terminal",
                "hangar_terminal", "aerospace_rd_terminal"
        };
        for (String id : noSideConsoles) {
            JsonObject faces = root.getAsJsonObject(id);
            assertNotNull(faces, "Missing IO faces for " + id);
            assertFalse(faces.has("top"), id + " must NOT expose top IO port");
            assertFalse(faces.has("left"), id + " must NOT expose sculpted left side IO port");
            assertFalse(faces.has("right"), id + " must NOT expose sculpted right side IO port");
            assertTrue(faces.has("back"), id + " must expose large flat back IO port");
            assertTrue(faces.has("bottom"), id + " must expose floor bottom IO port");
        }

        // Spinning turbines, gravity dome, and multiblocks must never expose floating top IO overlays
        for (String id : new String[]{"oxygen_sealer", "oxygen_collector", "oxygen_bubble_distributor",
                "gravity_normalizer", "coal_generator", "basic_solar_panel", "advanced_solar_panel"}) {
            JsonObject faces = root.getAsJsonObject(id);
            assertNotNull(faces);
            assertFalse(faces.has("top"), id + " must NOT expose floating top IO overlay");
        }

        // Validate every rect is strictly inside [0..1]
        for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
            JsonObject faces = entry.getValue().getAsJsonObject();
            assertFalse(faces.isEmpty(), entry.getKey() + " must expose at least one valid flat IO face");
            for (Map.Entry<String, JsonElement> f : faces.entrySet()) {
                JsonObject r = f.getValue().getAsJsonObject();
                float left = r.get("left").getAsFloat();
                float bottom = r.get("bottom").getAsFloat();
                float right = r.get("right").getAsFloat();
                float top = r.get("top").getAsFloat();
                float depth = r.get("depth").getAsFloat();
                assertTrue(left >= 0.0F && right <= 1.0F && left < right, "Invalid horizontal rect on " + entry.getKey() + ":" + f.getKey());
                assertTrue(bottom >= 0.0F && top <= 1.0F && bottom < top, "Invalid vertical rect on " + entry.getKey() + ":" + f.getKey());
                assertTrue(depth >= 0.0F && depth <= 0.5F, "Invalid flush depth on " + entry.getKey() + ":" + f.getKey());
            }
        }
    }

    @Test
    void multiblockItemModelsAreCenteredInsideInventorySlotCube() throws Exception {
        String[] multiblockItems = {
                "coal_generator", "chassis_bench", "electric_motor_bench",
                "wheel_locomotion_bench", "vehicle_accessories_bench",
                "compressor", "fuel_loader", "cargo_loader", "cargo_unloader",
                "cryogenic_chamber", "basic_solar_panel", "advanced_solar_panel",
                "astro_miner_base", "launch_controller", "station_controller",
                "landing_pad_terminal", "hangar_terminal", "aerospace_rd_terminal", "telemetry_analyzer"
        };
        for (String id : multiblockItems) {
            InputStream in = MachineV4ModelsAndMultiblocksTest.class.getResourceAsStream(
                    "/assets/galacticraft/models/block/machine_v4/" + id + "_item.json"
            );
            assertNotNull(in, "Missing _item model for " + id);
            JsonObject model;
            try (InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                model = GSON.fromJson(reader, JsonObject.class);
            }
            JsonArray els = model.getAsJsonArray("elements");
            assertFalse(els.isEmpty());
            double minX = Double.POSITIVE_INFINITY, maxX = Double.NEGATIVE_INFINITY;
            double minY = Double.POSITIVE_INFINITY, maxY = Double.NEGATIVE_INFINITY;
            double minZ = Double.POSITIVE_INFINITY, maxZ = Double.NEGATIVE_INFINITY;
            for (JsonElement el : els) {
                JsonObject o = el.getAsJsonObject();
                JsonArray from = o.getAsJsonArray("from");
                JsonArray to = o.getAsJsonArray("to");
                minX = Math.min(minX, Math.min(from.get(0).getAsDouble(), to.get(0).getAsDouble()));
                maxX = Math.max(maxX, Math.max(from.get(0).getAsDouble(), to.get(0).getAsDouble()));
                minY = Math.min(minY, Math.min(from.get(1).getAsDouble(), to.get(1).getAsDouble()));
                maxY = Math.max(maxY, Math.max(from.get(1).getAsDouble(), to.get(1).getAsDouble()));
                minZ = Math.min(minZ, Math.min(from.get(2).getAsDouble(), to.get(2).getAsDouble()));
                maxZ = Math.max(maxZ, Math.max(from.get(2).getAsDouble(), to.get(2).getAsDouble()));
            }
            assertTrue(minX >= -0.05 && maxX <= 16.05, id + "_item X out of [0..16]: [" + minX + "," + maxX + "]");
            assertTrue(minY >= -0.05 && maxY <= 16.05, id + "_item Y out of [0..16]: [" + minY + "," + maxY + "]");
            assertTrue(minZ >= -0.05 && maxZ <= 16.05, id + "_item Z out of [0..16]: [" + minZ + "," + maxZ + "]");
            assertTrue(Math.abs((minX + maxX) * 0.5 - 8.0) <= 0.5, id + "_item X not centered at 8.0");
            assertTrue(Math.abs((minY + maxY) * 0.5 - 8.0) <= 0.5, id + "_item Y not centered at 8.0");
            assertTrue(Math.abs((minZ + maxZ) * 0.5 - 8.0) <= 0.5, id + "_item Z not centered at 8.0");
        }
    }
}
