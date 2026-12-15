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

package dev.galacticraft.mod.world.gen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.galacticraft.mod.world.biome.GCBiomes;
import dev.galacticraft.mod.world.biome.source.GCMultiNoiseBiomeSourceParameterLists;
import dev.galacticraft.mod.world.gen.density.AnalyticalErosionDensity;
import dev.galacticraft.mod.world.gen.density.CraterFieldDensityFunction;
import dev.galacticraft.mod.world.gen.density.SmoothMinDensityFunction;
import net.minecraft.SharedConstants;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.DensityFunction;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldgenIntegrityTest {
    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void nestedSmoothMinFillArrayDoesNotAliasScratchBuffer() {
        DensityFunction a = new AnalyticalErosionDensity(0.005, 3, 0.14, 0.12, 0.65);
        DensityFunction b = new CraterFieldDensityFunction(240.0, 0.18, 0.06, 0.05, 0.48, 12345L);
        DensityFunction c = new CraterFieldDensityFunction(180.0, 0.14, 0.05, 0.04, 0.40, 67890L);
        DensityFunction nested = new SmoothMinDensityFunction(
                new SmoothMinDensityFunction(a, b, 0.15),
                new SmoothMinDensityFunction(b, c, 0.20),
                0.12
        );

        int count = 128;
        DensityFunction.SinglePointContext[] points = new DensityFunction.SinglePointContext[count];
        for (int i = 0; i < count; i++) {
            points[i] = new DensityFunction.SinglePointContext(i * 19 - 500, 40 + (i % 64), i * 31 - 700);
        }

        double[] bulk = new double[count];
        nested.fillArray(bulk, new DensityFunction.ContextProvider() {
            @Override
            public DensityFunction.FunctionContext forIndex(int idx) {
                return points[idx];
            }

            @Override
            public void fillAllDirectly(double[] densities, DensityFunction densityFunction) {
                for (int i = 0; i < densities.length; i++) {
                    densities[i] = densityFunction.compute(points[i]);
                }
            }
        });

        for (int i = 0; i < count; i++) {
            double expected = nested.compute(points[i]);
            assertEquals(expected, bulk[i], 1e-12, "Nested SmoothMin fillArray mismatch at index " + i);
        }
    }

    private static Path projectRoot() {
        Path cur = Path.of("").toAbsolutePath().normalize();
        for (int i = 0; i < 6 && cur != null; i++) {
            if (Files.isDirectory(cur.resolve("src/main/generated"))) {
                return cur;
            }
            if (Files.isDirectory(cur.resolve("Galacticraft/src/main/generated"))) {
                return cur.resolve("Galacticraft");
            }
            cur = cur.getParent();
        }
        return Path.of("").toAbsolutePath().normalize();
    }

    @Test
    void moonDimensionUsesGeneratedPresetNotStaticOverride() throws Exception {
        Path root = projectRoot();
        Path staticMoon = root.resolve("src/main/resources/data/galacticraft/dimension/moon.json");
        assertFalse(Files.exists(staticMoon), "Static resources moon.json override must remain deleted");

        Path genMoon = root.resolve("src/main/generated/data/galacticraft/dimension/moon.json");
        assertTrue(Files.exists(genMoon), "Datagen moon.json must exist");
        String json = Files.readString(genMoon, StandardCharsets.UTF_8);
        assertTrue(json.contains("galacticraft:moon"), "Generated moon.json must reference galacticraft:moon biome preset");
    }

    @Test
    void ioVolcanoAndNeptuneDiamondGeodeAreProperlyPlaced() throws Exception {
        Path projectDir = projectRoot();
        Path ioCaldera = projectDir.resolve("src/main/generated/data/galacticraft/worldgen/biome/io_volcanic_caldera.json");
        assertTrue(Files.exists(ioCaldera), "Io volcanic caldera biome must exist");
        String ioJson = Files.readString(ioCaldera, StandardCharsets.UTF_8);
        assertTrue(ioJson.contains("galacticraft:io_volcano"), "Io volcanic caldera must place galacticraft:io_volcano");

        Path neptuneDiamond = projectDir.resolve("src/main/generated/data/galacticraft/worldgen/biome/neptune_diamond_rain_caverns.json");
        assertTrue(Files.exists(neptuneDiamond), "Neptune diamond rain caverns biome must exist");
        JsonObject root = JsonParser.parseString(Files.readString(neptuneDiamond, StandardCharsets.UTF_8)).getAsJsonObject();
        JsonArray features = root.getAsJsonArray("features");
        assertTrue(features.size() > 7, "Neptune biome must have UNDERGROUND_DECORATION step (index 7)");
        String step6 = features.get(6).toString();
        String step7 = features.get(7).toString();
        assertFalse(step6.contains("neptune_diamond_rain_geode"), "Neptune diamond geode must not sit in UNDERGROUND_ORES");
        assertTrue(step7.contains("neptune_diamond_rain_geode"), "Neptune diamond geode must sit in UNDERGROUND_DECORATION");
    }

    @Test
    void moonOlivineSpikesRemovedAndSurfacePresetsHaveZeroCaveLeaks() {
        Path root = projectRoot();
        assertFalse(Files.exists(root.resolve("src/main/generated/data/galacticraft/worldgen/biome/olivine_spikes.json")),
                "olivine_spikes biome json must be removed");
        assertFalse(Files.exists(root.resolve("src/main/generated/data/galacticraft/worldgen/placed_feature/moon_olivine_spike_surface.json")),
                "moon_olivine_spike_surface placed feature must be removed");

        // Verify Moon preset uses exactly the 4 realistic lunar biomes
        Climate.ParameterList<ResourceKey<Biome>> moonList = GCMultiNoiseBiomeSourceParameterLists.MOON_PRESET.provider().apply(k -> k);
        Set<ResourceKey<Biome>> moonBiomes = Set.of(
                GCBiomes.Moon.BASALTIC_MARE,
                GCBiomes.Moon.LUNAR_LOWLANDS,
                GCBiomes.Moon.LUNAR_HIGHLANDS,
                GCBiomes.Moon.COMET_TUNDRA
        );
        for (float t : new float[]{-0.9f, -0.6f, -0.3f, 0.0f, 0.5f, 0.9f}) {
            for (float c : new float[]{-0.9f, -0.4f, -0.1f, 0.1f, 0.5f, 0.9f}) {
                ResourceKey<Biome> found = moonList.findValue(Climate.target(t, 0.0f, c, 0.0f, 0.0f, 0.0f));
                assertTrue(moonBiomes.contains(found), "Unexpected Moon biome: " + found);
            }
        }

        // Verify Mercury surface (depth <= 0.10) never leaks subterranean 3D cave biomes
        Climate.ParameterList<ResourceKey<Biome>> mercuryList = GCMultiNoiseBiomeSourceParameterLists.MERCURY_PRESET.provider().apply(k -> k);
        Set<ResourceKey<Biome>> mercurySurface = Set.of(
                GCBiomes.Mercury.POLAR_DARK_CRATERS,
                GCBiomes.Mercury.CALORIS_BASIN,
                GCBiomes.Mercury.SMOOTH_LAVA_PLAINS,
                GCBiomes.Mercury.INTER_CRATER_PLAINS,
                GCBiomes.Mercury.CHAOTIC_TERRAIN
        );
        for (float t : new float[]{-0.9f, -0.5f, -0.1f, 0.4f, 0.9f}) {
            for (float h : new float[]{-0.8f, 0.0f, 0.8f}) {
                for (float c : new float[]{-0.9f, -0.5f, -0.2f, 0.2f, 0.6f, 0.9f}) {
                    for (float e : new float[]{-0.8f, 0.0f, 0.8f}) {
                        for (float w : new float[]{-0.8f, 0.0f, 0.8f}) {
                            ResourceKey<Biome> found = mercuryList.findValue(Climate.target(t, h, c, e, 0.0f, w));
                            assertTrue(mercurySurface.contains(found),
                                    "Mercury subterranean cave biome leaked onto surface: " + found
                                            + " at (t=" + t + ", h=" + h + ", c=" + c + ", e=" + e + ", w=" + w + ")");
                        }
                    }
                }
            }
        }

        // Verify Mars surface (depth = 0.0) never leaks subterranean 3D cave biomes
        Climate.ParameterList<ResourceKey<Biome>> marsList = GCMultiNoiseBiomeSourceParameterLists.MARS_PRESET.provider().apply(k -> k);
        Set<ResourceKey<Biome>> marsCaves = Set.of(
                GCBiomes.Mars.MARS_ICE_CAVERNS,
                GCBiomes.Mars.MARS_LAVA_TUBES,
                GCBiomes.Mars.MARS_DEEP_CAVERNS
        );
        for (float t : new float[]{-0.9f, -0.3f, 0.3f, 0.9f}) {
            for (float h : new float[]{-0.8f, 0.0f, 0.8f}) {
                for (float c : new float[]{-0.8f, -0.1f, 0.5f, 0.9f}) {
                    for (float e : new float[]{-0.8f, 0.0f, 0.8f}) {
                        for (float w : new float[]{-0.8f, 0.0f, 0.8f}) {
                            ResourceKey<Biome> found = marsList.findValue(Climate.target(t, h, c, e, 0.0f, w));
                            assertFalse(marsCaves.contains(found),
                                    "Mars subterranean cave biome leaked onto surface: " + found);
                        }
                    }
                }
            }
        }
    }
}
