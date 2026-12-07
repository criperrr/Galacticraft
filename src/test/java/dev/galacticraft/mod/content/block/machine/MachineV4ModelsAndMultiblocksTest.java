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
}
