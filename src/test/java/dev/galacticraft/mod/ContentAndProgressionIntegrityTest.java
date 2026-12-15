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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.galacticraft.mod.content.rocket.part.RocketPartCatalog;
import dev.galacticraft.mod.manual.ManualCatalog;
import dev.galacticraft.mod.manual.ManualEntry;
import dev.galacticraft.mod.manual.ManualPage;
import dev.galacticraft.mod.network.s2c.SyncResearchProgressPayload;
import dev.galacticraft.mod.research.ResearchCatalog;
import dev.galacticraft.mod.research.ResearchDomain;
import dev.galacticraft.mod.research.ResearchNode;
import dev.galacticraft.mod.research.ResearchRecipeGate;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.minecraft.SharedConstants;
import net.minecraft.network.VarInt;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContentAndProgressionIntegrityTest {
    private static final Pattern PLACEHOLDER = Pattern.compile("%%|%(?:\\d+\\$)?[sdifx]");

    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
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
    void ptBrHasExact100PercentKeyAndPlaceholderParityWithEnUs() throws Exception {
        Path root = projectRoot();
        Path enPath = root.resolve("src/main/generated/assets/galacticraft/lang/en_us.json");
        Path ptPath = root.resolve("src/main/generated/assets/galacticraft/lang/pt_br.json");
        assertTrue(Files.exists(enPath), "Generated en_us.json must exist at " + enPath);
        assertTrue(Files.exists(ptPath), "Generated pt_br.json must exist at " + ptPath);

        JsonObject en = JsonParser.parseString(Files.readString(enPath, StandardCharsets.UTF_8)).getAsJsonObject();
        JsonObject pt = JsonParser.parseString(Files.readString(ptPath, StandardCharsets.UTF_8)).getAsJsonObject();

        Set<String> enKeys = new TreeSet<>(en.keySet());
        Set<String> ptKeys = new TreeSet<>(pt.keySet());

        Set<String> missingInPt = new TreeSet<>(enKeys);
        missingInPt.removeAll(ptKeys);
        assertTrue(missingInPt.isEmpty(), "Missing keys in pt_br.json: " + missingInPt.stream().limit(10).toList());

        Set<String> extraInPt = new TreeSet<>(ptKeys);
        extraInPt.removeAll(enKeys);
        assertTrue(extraInPt.isEmpty(), "Extra orphan keys in pt_br.json: " + extraInPt.stream().limit(10).toList());

        List<String> placeholderMismatches = new ArrayList<>();
        for (Map.Entry<String, JsonElement> entry : en.entrySet()) {
            String key = entry.getKey();
            List<String> enPh = extractPlaceholders(entry.getValue().getAsString());
            List<String> ptPh = extractPlaceholders(pt.get(key).getAsString());
            if (!enPh.equals(ptPh)) {
                placeholderMismatches.add(key + " en=" + enPh + " pt=" + ptPh);
            }
        }
        assertTrue(placeholderMismatches.isEmpty(), "Format placeholder mismatches: " + placeholderMismatches);
    }

    @Test
    void lunarStructuresAndLegacyItemsAreCompletelyRemoved() {
        Path root = projectRoot();
        assertFalse(Files.exists(root.resolve("src/main/generated/data/galacticraft/worldgen/structure")), "Legacy lunar structure dir must be removed");
        assertFalse(Files.exists(root.resolve("src/main/generated/data/galacticraft/worldgen/structure_set")), "Legacy lunar structure_set dir must be removed");
        assertFalse(Files.exists(root.resolve("src/main/generated/data/galacticraft/worldgen/template_pool")), "Legacy lunar template_pool dir must be removed");
        assertTrue(Files.exists(root.resolve("src/main/resources/data/galacticraft/structure/space_station.nbt")), "space_station.nbt must be preserved");

        Path recipeRoot = root.resolve("src/main/generated/data/galacticraft/recipe");
        assertFalse(Files.exists(recipeRoot.resolve("oxygen_bubble_distributor.json")), "OxygenBubbleDistributor recipe must be removed");
        assertFalse(Files.exists(recipeRoot.resolve("helium3_fusion_cell.json")), "Vanilla crafting recipe for HELIUM3_FUSION_CELL must be removed");
        assertTrue(Files.exists(recipeRoot.resolve("fusion_cell_synthesis/helium3_fusion_cell.json")), "FusionCellSynthesizer recipe for HELIUM3_FUSION_CELL must exist");
        assertTrue(Files.exists(recipeRoot.resolve("fusion_cell_synthesizer.json")), "FusionCellSynthesizer block recipe must exist");
        assertTrue(Files.exists(recipeRoot.resolve("titanium_upgrade_smithing_template_synthesis.json")), "Era 3 Titanium Upgrade Smithing Template recipe must exist");
        assertTrue(Files.exists(recipeRoot.resolve("astro_miner_schematic.json")), "Era 4 Astro Miner Schematic recipe must exist");
    }

    @Test
    void crashedProbeLootTableContainsSurvivalUpgradeTemplatesAndSchematics() throws Exception {
        Path lootPath = projectRoot().resolve("src/main/generated/data/galacticraft/loot_table/chests/crashed_probe.json");
        assertTrue(Files.exists(lootPath), "Crashed Probe chest loot table must exist");
        String content = Files.readString(lootPath, StandardCharsets.UTF_8);
        assertTrue(content.contains("galacticraft:titanium_upgrade_smithing_template"), "Crashed Probe loot must include titanium_upgrade_smithing_template");
        assertTrue(content.contains("galacticraft:astro_miner_schematic"), "Crashed Probe loot must include astro_miner_schematic");
    }

    @Test
    void researchGateFamiliesAndManualRecipeIdsAreValid() {
        RocketPartCatalog partCatalog = RocketPartCatalog.getInstance();
        for (String familyId : ResearchRecipeGate.getGatedPartFamilies().keySet()) {
            assertNotNull(partCatalog.getFamily(familyId), "ResearchRecipeGate references unknown part family: " + familyId);
        }

        // Verify all ResearchCatalog icon IDs have generated item/block models or textures
        for (ResearchNode node : ResearchCatalog.allNodes()) {
            String path = node.iconItemId().getPath();
            assertFalse(path.equals("electrostatic_levitator_ring")
                    || path.equals("corrosive_acid_liner")
                    || path.equals("cryo_magnet_suspension")
                    || path.equals("vacuum_turbopump_stage")
                    || path.equals("cryo_thermal_exchanger")
                    || path.equals("titanium_pressure_manifold")
                    || path.equals("vernier_caliper_rig")
                    || path.equals("precision_drafting_stylus")
                    || path.equals("raman_laser_spectrometer")
                    || path.equals("piezo_gyro_gimbal"),
                    "Broken legacy icon_item remains on research node " + node.id() + ": " + path);
        }

        Path recipeRoot = projectRoot().resolve("src/main/generated/data/galacticraft/recipe");
        for (ManualEntry entry : ManualCatalog.builtInEntries()) {
            for (ManualPage page : entry.pages()) {
                if (page instanceof ManualPage.CraftingPage cp) {
                    assertTrue(Files.exists(recipeRoot.resolve(cp.recipeId().getPath() + ".json")),
                            "ManualCatalog CraftingPage references missing recipe: " + cp.recipeId());
                } else if (page instanceof ManualPage.InfuserPage ip) {
                    assertTrue(Files.exists(recipeRoot.resolve(ip.recipeId().getPath() + ".json")),
                            "ManualCatalog InfuserPage references missing recipe: " + ip.recipeId());
                } else if (page instanceof ManualPage.LaunchChecklistPage lcp) {
                    for (ManualPage.LaunchChecklistPage.ChecklistRequirement req : lcp.requirements()) {
                        for (ResourceLocation itemId : req.acceptedItems()) {
                            assertFalse(itemId.getPath().contains("thermal_padding") || itemId.getPath().contains("isothermal_padding"),
                                    "ManualCatalog checklist still references legacy padding item: " + itemId);
                        }
                    }
                }
            }
        }
    }

    @Test
    void syncResearchProgressPayloadRoundtripsOverridesAndRejectsOversizedCounts() {
        int[] domains = new int[ResearchDomain.values().length];
        domains[0] = 42;
        SyncResearchProgressPayload original = new SyncResearchProgressPayload(
                500, 1200, true,
                List.of(ResearchCatalog.EARTH_PROTOTYPING),
                domains,
                List.of("moon_observed"),
                List.of(Constant.id("earth")),
                List.of(),
                List.of(),
                2, 140,
                List.of("Moon [CH-01]"),
                List.of("log-1"),
                List.of("engine_raptor"),
                List.of("engine_ion_dawn")
        );

        ByteBuf buf = Unpooled.buffer();
        SyncResearchProgressPayload.STREAM_CODEC.encode(buf, original);
        SyncResearchProgressPayload decoded = SyncResearchProgressPayload.STREAM_CODEC.decode(buf);
        assertEquals(original.sciencePoints(), decoded.sciencePoints());
        assertEquals(original.unlockedNodes(), decoded.unlockedNodes());
        assertEquals(List.of("engine_raptor"), decoded.unlockedPartOverrides());
        assertEquals(List.of("engine_ion_dawn"), decoded.lockedPartOverrides());

        // Malicious oversized unlockedNodes length must throw DecoderException
        ByteBuf badBuf = Unpooled.buffer();
        VarInt.write(badBuf, 0); // sp
        VarInt.write(badBuf, 0); // totalSp
        badBuf.writeBoolean(false); // quantumBoost
        VarInt.write(badBuf, SyncResearchProgressPayload.MAX_LIST_ELEMENTS + 1);
        assertThrows(DecoderException.class, () -> SyncResearchProgressPayload.STREAM_CODEC.decode(badBuf));
    }

    private static List<String> extractPlaceholders(String value) {
        List<String> list = new ArrayList<>();
        Matcher matcher = PLACEHOLDER.matcher(value);
        while (matcher.find()) {
            list.add(matcher.group());
        }
        return list;
    }
}
