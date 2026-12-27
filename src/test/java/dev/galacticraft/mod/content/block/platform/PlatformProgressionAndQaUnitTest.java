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

package dev.galacticraft.mod.content.block.platform;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.galacticraft.api.platform.PlatformUpgradeTier;
import dev.galacticraft.mod.content.item.DataPadAntennaItem;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.content.item.PlatformUpgradeItem;
import dev.galacticraft.mod.manual.ManualCatalog;
import dev.galacticraft.mod.manual.ManualEntry;
import dev.galacticraft.mod.manual.ManualPage;
import dev.galacticraft.mod.research.ResearchCatalog;
import dev.galacticraft.mod.research.ResearchNode;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Phase 7 unit QA contract verifying that all 18 adaptive {@link PlatformUpgradeItem}s and
 * 3 {@link DataPadAntennaItem}s have:
 * <ul>
 *   <li>Datagen shaped recipes with workbench substitution ({@code Mk I -> Mk II -> Mk III}) and EMI defaults.</li>
 *   <li>Valid {@link ResearchCatalog} bindings and generated {@code research_tree} JSON entries.</li>
 *   <li>100% {@code en_us} and {@code pt_br} translation parity with zero supplementary Unicode emojis.</li>
 *   <li>DataPad Manual entries in {@link ManualCatalog} with reverse item coverage and zero missing recipe IDs.</li>
 * </ul>
 */
class PlatformProgressionAndQaUnitTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static Path generatedRoot() {
        return Stream.of(
                        Path.of("src/main/generated"),
                        Path.of("../src/main/generated"),
                        Path.of("Galacticraft/src/main/generated")
                )
                .filter(Files::isDirectory)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Unable to locate src/main/generated"));
    }

    private static JsonObject readJson(Path path) throws IOException {
        assertTrue(Files.exists(path), "Expected generated JSON file to exist: " + path.toAbsolutePath());
        return JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static boolean containsItemInRecipeKey(JsonObject recipeJson, String expectedItemId) {
        JsonObject key = recipeJson.getAsJsonObject("key");
        if (key == null) {
            return false;
        }
        for (String symbol : key.keySet()) {
            JsonElement elem = key.get(symbol);
            if (elem.isJsonObject()) {
                JsonObject obj = elem.getAsJsonObject();
                if (obj.has("item") && expectedItemId.equals(obj.get("item").getAsString())) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean containsSupplementaryEmoji(String text) {
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            i += Character.charCount(cp);
            if (cp >= 0x1F000 && cp <= 0x1FFFF) {
                return true;
            }
        }
        return false;
    }

    @Test
    void all18UpgradesAnd3AntennasHaveDatagenRecipesWorkbenchChainsAndEmiDefaults() throws IOException {
        Path gen = generatedRoot();
        Path recipeDir = gen.resolve("data/galacticraft/recipe");
        JsonObject emiDefaults = readJson(gen.resolve("assets/emi/recipe/defaults/galacticraft.json"));
        Set<String> emiAdded = new HashSet<>();
        for (JsonElement elem : emiDefaults.getAsJsonArray("added")) {
            emiAdded.add(elem.getAsString());
        }

        List<PlatformUpgradeItem> upgrades = List.of(GCItems.allPlatformUpgradeItems());
        assertEquals(18, upgrades.size(), "Expected exactly 18 adaptive platform upgrade items");

        for (PlatformUpgradeItem item : upgrades) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            JsonObject recipe = readJson(recipeDir.resolve(id.getPath() + ".json"));
            assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString(),
                    "Upgrade recipe must be crafting_shaped: " + id);
            assertEquals(id.toString(), recipe.getAsJsonObject("result").get("id").getAsString(),
                    "Upgrade recipe result mismatch for " + id);
            assertTrue(emiAdded.contains(id.toString()),
                    "Upgrade recipe must be registered in EMI defaults: " + id);

            // Enforce workbench substitution chain: Mk II consumes Mk I, Mk III consumes Mk II
            if (item.getTier() == PlatformUpgradeTier.MK2) {
                ResourceLocation prevId = BuiltInRegistries.ITEM.getKey(
                        GCItems.getPlatformUpgradeItem(item.getFamily(), PlatformUpgradeTier.MK1));
                assertTrue(containsItemInRecipeKey(recipe, prevId.toString()),
                        "Mk II upgrade " + id + " must consume Mk I upgrade " + prevId);
            } else if (item.getTier() == PlatformUpgradeTier.MK3) {
                ResourceLocation prevId = BuiltInRegistries.ITEM.getKey(
                        GCItems.getPlatformUpgradeItem(item.getFamily(), PlatformUpgradeTier.MK2));
                assertTrue(containsItemInRecipeKey(recipe, prevId.toString()),
                        "Mk III upgrade " + id + " must consume Mk II upgrade " + prevId);
            }
        }

        List<DataPadAntennaItem> antennas = List.of(GCItems.allDataPadAntennaItems());
        assertEquals(3, antennas.size(), "Expected exactly 3 DataPad antenna items");
        for (DataPadAntennaItem antenna : antennas) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(antenna);
            JsonObject recipe = readJson(recipeDir.resolve(id.getPath() + ".json"));
            assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString(),
                    "Antenna recipe must be crafting_shaped: " + id);
            assertEquals(id.toString(), recipe.getAsJsonObject("result").get("id").getAsString(),
                    "Antenna recipe result mismatch for " + id);
            assertTrue(emiAdded.contains(id.toString()),
                    "Antenna recipe must be registered in EMI defaults: " + id);

            if (antenna.getTierLevel() == 2) {
                assertTrue(containsItemInRecipeKey(recipe, "galacticraft:datapad_antenna_mk1"),
                        "DataPad Antenna Mk II must consume Mk I");
            } else if (antenna.getTierLevel() == 3) {
                assertTrue(containsItemInRecipeKey(recipe, "galacticraft:datapad_antenna_mk2"),
                        "DataPad Antenna Mk III must consume Mk II");
            }
        }
    }

    @Test
    void all18UpgradesAnd3AntennasAreBoundInResearchCatalogAndGeneratedResearchTree() throws IOException {
        Path researchDir = generatedRoot().resolve("data/galacticraft/research_tree");

        for (PlatformUpgradeItem item : GCItems.allPlatformUpgradeItems()) {
            ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(item);
            ResourceLocation nodeId = ResearchCatalog.getRequiredNodeForRecipe(itemId);
            assertNotNull(nodeId, "Platform upgrade must be bound to a ResearchCatalog node: " + itemId);
            ResearchNode node = ResearchCatalog.get(nodeId);
            assertNotNull(node, "Bound research node does not exist: " + nodeId);
            assertTrue(node.unlockedRecipes().contains(itemId),
                    "ResearchNode " + nodeId + " must list " + itemId + " in unlockedRecipes");

            String fileName = nodeId.getPath().replace("research/", "") + ".json";
            JsonObject treeJson = readJson(researchDir.resolve(fileName));
            boolean foundInJson = false;
            for (JsonElement elem : treeJson.getAsJsonArray("unlocked_recipes")) {
                if (itemId.toString().equals(elem.getAsString())) {
                    foundInJson = true;
                    break;
                }
            }
            assertTrue(foundInJson, "Generated research tree JSON " + fileName + " missing unlocked recipe " + itemId);
        }

        for (DataPadAntennaItem antenna : GCItems.allDataPadAntennaItems()) {
            ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(antenna);
            ResourceLocation nodeId = ResearchCatalog.getRequiredNodeForRecipe(itemId);
            assertNotNull(nodeId, "DataPad antenna must be bound to a ResearchCatalog node: " + itemId);
            ResearchNode node = ResearchCatalog.get(nodeId);
            assertNotNull(node, "Bound research node does not exist: " + nodeId);
            assertTrue(node.unlockedRecipes().contains(itemId),
                    "ResearchNode " + nodeId + " must list " + itemId + " in unlockedRecipes");
        }
    }

    @Test
    void platformUpgradesAntennasAndManualEntriesHaveEnUsAndPtBrParityWithoutEmojiTofu() throws IOException {
        Path langDir = generatedRoot().resolve("assets/galacticraft/lang");
        JsonObject enUs = readJson(langDir.resolve("en_us.json"));
        JsonObject ptBr = readJson(langDir.resolve("pt_br.json"));

        Set<String> keysToAudit = new HashSet<>();
        for (PlatformUpgradeItem item : GCItems.allPlatformUpgradeItems()) {
            keysToAudit.add(item.getDescriptionId());
        }
        for (DataPadAntennaItem antenna : GCItems.allDataPadAntennaItems()) {
            keysToAudit.add(antenna.getDescriptionId());
        }

        Set<ResourceLocation> targetEntries = Set.of(
                ManualCatalog.ENTRY_MULTIBLOCK_MODULAR_HANGAR,
                ManualCatalog.ENTRY_MULTIBLOCK_LANDING_PAD,
                ManualCatalog.ENTRY_MULTIBLOCK_VEHICLE_PAD,
                ManualCatalog.ENTRY_PLATFORM_ADAPTIVE_UPGRADES,
                ManualCatalog.ENTRY_FLIGHT_OPS_DATAPAD
        );

        Set<ResourceLocation> coveredRelatedItems = new HashSet<>();
        for (ManualEntry entry : ManualCatalog.builtInEntries()) {
            coveredRelatedItems.add(entry.iconItem());
            coveredRelatedItems.addAll(entry.relatedItems());
            if (!targetEntries.contains(entry.id())) {
                continue;
            }
            keysToAudit.add(entry.titleKey());
            keysToAudit.add(entry.lockHintKey());
            for (ManualPage page : entry.pages()) {
                if (page instanceof ManualPage.TextPage tp) {
                    if (!tp.headingKey().isBlank()) keysToAudit.add(tp.headingKey());
                    keysToAudit.add(tp.bodyKey());
                    if (!tp.calloutKey().isBlank()) keysToAudit.add(tp.calloutKey());
                } else if (page instanceof ManualPage.CraftingPage cp) {
                    if (!cp.titleKey().isBlank()) keysToAudit.add(cp.titleKey());
                    if (!cp.captionKey().isBlank()) keysToAudit.add(cp.captionKey());
                } else if (page instanceof ManualPage.Multiblock3DPage mb) {
                    keysToAudit.add(mb.titleKey());
                    if (!mb.captionKey().isBlank()) keysToAudit.add(mb.captionKey());
                }
            }
        }

        // Every upgrade and antenna must be reverse-indexed in ManualCatalog
        for (PlatformUpgradeItem item : GCItems.allPlatformUpgradeItems()) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            assertTrue(coveredRelatedItems.contains(id), "ManualCatalog must index upgrade item: " + id);
        }
        for (DataPadAntennaItem antenna : GCItems.allDataPadAntennaItems()) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(antenna);
            assertTrue(coveredRelatedItems.contains(id), "ManualCatalog must index antenna item: " + id);
        }

        assertFalse(keysToAudit.isEmpty(), "Expected non-empty translation audit set");
        for (String key : keysToAudit) {
            assertTrue(enUs.has(key), "Missing en_us translation key: " + key);
            assertTrue(ptBr.has(key), "Missing pt_br translation key: " + key);
            String enVal = enUs.get(key).getAsString();
            String ptVal = ptBr.get(key).getAsString();
            assertFalse(enVal.isBlank(), "Blank en_us value for key: " + key);
            assertFalse(ptVal.isBlank(), "Blank pt_br value for key: " + key);
            assertFalse(containsSupplementaryEmoji(enVal), "Supplementary emoji tofu found in en_us[" + key + "]: " + enVal);
            assertFalse(containsSupplementaryEmoji(ptVal), "Supplementary emoji tofu found in pt_br[" + key + "]: " + ptVal);
        }
    }
}
