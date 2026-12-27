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

package dev.galacticraft.mod.gametest;

import com.mojang.authlib.GameProfile;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.item.DataPadAntennaItem;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.content.item.PlatformUpgradeItem;
import dev.galacticraft.mod.manual.ManualCatalog;
import dev.galacticraft.mod.manual.ManualEntry;
import dev.galacticraft.mod.manual.ManualManager;
import dev.galacticraft.mod.manual.ManualPage;
import dev.galacticraft.mod.research.ResearchManager;
import dev.galacticraft.mod.research.ResearchRecipeGate;
import dev.galacticraft.mod.research.TeamResearchState;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Phase 7 E2E GameTest regression suite validating live runtime progression for all
 * 18 adaptive platform upgrades, 3 DataPad antennas, Vehicle/Landing/Hangar terminals,
 * {@link ResearchRecipeGate} enforcement on real Survival players, and zero-ghost-ID
 * integrity across {@link ManualCatalog} / {@link ManualManager}.
 */
public class PlatformProgressionE2ETestSuite implements GalacticraftGameTest {

    private static ServerPlayer createTestPlayer(ServerLevel level, GameType gameType, String name) {
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(
                new GameProfile(UUID.randomUUID(), name), false
        );
        ServerPlayer player = new ServerPlayer(
                level.getServer(),
                level,
                cookie.gameProfile(),
                cookie.clientInformation()
        );
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        new ServerGamePacketListenerImpl(level.getServer(), connection, player, cookie);
        player.gameMode.changeGameModeForPlayer(gameType);
        return player;
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "platformProgressionE2E", timeoutTicks = 80)
    public void testAllPlatformUpgradesAndAntennasHaveLiveRecipesAndResearchGates(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RecipeManager recipeManager = level.getRecipeManager();

        List<Item> requiredCraftables = new ArrayList<>();
        requiredCraftables.addAll(List.of(GCItems.allPlatformUpgradeItems()));
        requiredCraftables.addAll(List.of(GCItems.allDataPadAntennaItems()));
        requiredCraftables.add(GCBlocks.HANGAR_TERMINAL.asItem());
        requiredCraftables.add(GCBlocks.LANDING_PAD_TERMINAL.asItem());
        requiredCraftables.add(GCBlocks.VEHICLE_PAD_TERMINAL.asItem());

        for (Item item : requiredCraftables) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            Optional<RecipeHolder<?>> recipe = recipeManager.byKey(id);
            helper.assertTrue(recipe.isPresent(),
                    "Live RecipeManager is missing generated recipe for " + id);
        }

        ServerPlayer survival = createTestPlayer(level, GameType.SURVIVAL, "Phase7Survival");
        ServerPlayer creative = createTestPlayer(level, GameType.CREATIVE, "Phase7Creative");
        TeamResearchState researchState = ResearchManager.get(level);

        // Track nodes we mutate so global TeamResearchState is cleanly restored in finally
        Set<ResourceLocation> initiallyUnlocked = new HashSet<>(researchState.getUnlockedNodes());
        try {
            // Test T1 -> T4 upgrade & antenna progression gates
            List<Item> gatedSamples = List.of(
                    GCItems.PLATFORM_UPGRADE_ASSEMBLY_MK1,
                    GCItems.PLATFORM_UPGRADE_PROPELLANT_MK2,
                    GCItems.PLATFORM_UPGRADE_SAFETY_MK3,
                    GCItems.PLATFORM_UPGRADE_TELEMETRY_MK3,
                    GCItems.DATAPAD_ANTENNA_MK1,
                    GCItems.DATAPAD_ANTENNA_MK2,
                    GCItems.DATAPAD_ANTENNA_MK3
            );

            for (Item item : gatedSamples) {
                ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
                ResourceLocation requiredNode = ResearchRecipeGate.getRequiredNodeForItem(item);
                helper.assertTrue(requiredNode != null, "Expected ResearchRecipeGate node for " + id);

                // Ensure node is locked before testing Survival gate
                researchState.lockNode(requiredNode);
                ItemStack stack = new ItemStack(item);
                helper.assertFalse(ResearchRecipeGate.isRecipeUnlocked(level, survival, id, stack),
                        "Survival player must be gated before unlocking " + requiredNode + " for " + id);
                helper.assertTrue(ResearchRecipeGate.isRecipeUnlocked(level, creative, id, stack),
                        "Creative player must always bypass ResearchRecipeGate for " + id);

                // Unlocking the research node must immediately unlock the recipe in Survival
                researchState.unlockNode(requiredNode);
                helper.assertTrue(ResearchRecipeGate.isRecipeUnlocked(level, survival, id, stack),
                        "Survival player must unlock " + id + " once " + requiredNode + " is researched");
            }
        } finally {
            for (ResourceLocation node : new HashSet<>(researchState.getUnlockedNodes())) {
                if (!initiallyUnlocked.contains(node)) {
                    researchState.lockNode(node);
                }
            }
            for (ResourceLocation node : initiallyUnlocked) {
                if (!researchState.isUnlocked(node)) {
                    researchState.unlockNode(node);
                }
            }
        }

        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "platformProgressionE2E", timeoutTicks = 80)
    public void testManualCatalogAndManagerZeroGhostIdsAndReverseItemIndex(GameTestHelper helper) {
        // 1. Verify Phase 7 manual entries loaded into ManualManager from generated JSONs
        helper.assertTrue(ManualManager.INSTANCE.get(ManualCatalog.ENTRY_MULTIBLOCK_VEHICLE_PAD) != null,
                "ManualManager must load ENTRY_MULTIBLOCK_VEHICLE_PAD");
        helper.assertTrue(ManualManager.INSTANCE.get(ManualCatalog.ENTRY_PLATFORM_ADAPTIVE_UPGRADES) != null,
                "ManualManager must load ENTRY_PLATFORM_ADAPTIVE_UPGRADES");
        helper.assertTrue(ManualManager.INSTANCE.get(ManualCatalog.ENTRY_FLIGHT_OPS_DATAPAD) != null,
                "ManualManager must load ENTRY_FLIGHT_OPS_DATAPAD");

        // 2. Verify reverse item-to-entry lookup works for every upgrade, antenna, and terminal
        for (PlatformUpgradeItem upgrade : GCItems.allPlatformUpgradeItems()) {
            Optional<ResourceLocation> found = ManualManager.INSTANCE.findEntryForItem(upgrade);
            helper.assertTrue(found.isPresent(),
                    "ManualManager reverse lookup missing for upgrade " + BuiltInRegistries.ITEM.getKey(upgrade));
        }
        for (DataPadAntennaItem antenna : GCItems.allDataPadAntennaItems()) {
            Optional<ResourceLocation> found = ManualManager.INSTANCE.findEntryForItem(antenna);
            helper.assertTrue(found.isPresent(),
                    "ManualManager reverse lookup missing for antenna " + BuiltInRegistries.ITEM.getKey(antenna));
        }
        helper.assertTrue(ManualManager.INSTANCE.findEntryForItem(GCBlocks.HANGAR_TERMINAL.asItem()).isPresent(),
                "ManualManager reverse lookup missing for hangar_terminal");
        helper.assertTrue(ManualManager.INSTANCE.findEntryForItem(GCBlocks.LANDING_PAD_TERMINAL.asItem()).isPresent(),
                "ManualManager reverse lookup missing for landing_pad_terminal");
        helper.assertTrue(ManualManager.INSTANCE.findEntryForItem(GCBlocks.VEHICLE_PAD_TERMINAL.asItem()).isPresent(),
                "ManualManager reverse lookup missing for vehicle_pad_terminal");

        // 3. Anti-ghost-ID sweep across ALL built-in ManualCatalog entries
        RecipeManager recipeManager = helper.getLevel().getRecipeManager();
        for (ManualEntry entry : ManualCatalog.builtInEntries()) {
            helper.assertTrue(BuiltInRegistries.ITEM.get(entry.iconItem()) != Items.AIR,
                    "Ghost iconItem on manual entry " + entry.id() + ": " + entry.iconItem());
            for (ResourceLocation related : entry.relatedItems()) {
                helper.assertTrue(BuiltInRegistries.ITEM.get(related) != Items.AIR,
                        "Ghost relatedItem on manual entry " + entry.id() + ": " + related);
            }
            for (ManualPage page : entry.pages()) {
                if (page instanceof ManualPage.TextPage tp) {
                    for (ResourceLocation itemId : tp.showcaseItems()) {
                        helper.assertTrue(BuiltInRegistries.ITEM.get(itemId) != Items.AIR,
                                "Ghost showcaseItem on " + entry.id() + ": " + itemId);
                    }
                    for (ResourceLocation linkId : tp.linkEntries()) {
                        helper.assertTrue(ManualManager.INSTANCE.get(linkId) != null,
                                "Broken manual linkEntry on " + entry.id() + ": " + linkId);
                    }
                } else if (page instanceof ManualPage.CraftingPage cp) {
                    helper.assertTrue(recipeManager.byKey(cp.recipeId()).isPresent(),
                            "Ghost CraftingPage recipeId on " + entry.id() + ": " + cp.recipeId());
                } else if (page instanceof ManualPage.Multiblock3DPage mb) {
                    for (ResourceLocation blockId : mb.palette().values()) {
                        helper.assertTrue(BuiltInRegistries.BLOCK.get(blockId) != Blocks.AIR,
                                "Ghost Multiblock3DPage blockId on " + entry.id() + ": " + blockId);
                    }
                } else if (page instanceof ManualPage.InfuserPage ip) {
                    helper.assertTrue(BuiltInRegistries.ITEM.get(ip.outputItem()) != Items.AIR,
                            "Ghost InfuserPage outputItem on " + entry.id() + ": " + ip.outputItem());
                    for (ResourceLocation inputId : ip.inputItems()) {
                        helper.assertTrue(BuiltInRegistries.ITEM.get(inputId) != Items.AIR,
                                "Ghost InfuserPage inputItem on " + entry.id() + ": " + inputId);
                    }
                } else if (page instanceof ManualPage.FlowchartPage fp) {
                    for (ManualPage.FlowchartPage.FlowStep step : fp.steps()) {
                        helper.assertTrue(BuiltInRegistries.ITEM.get(step.iconItem()) != Items.AIR,
                                "Ghost FlowchartPage step icon on " + entry.id() + ": " + step.iconItem());
                    }
                } else if (page instanceof ManualPage.LaunchChecklistPage lcp) {
                    for (ManualPage.LaunchChecklistPage.ChecklistRequirement req : lcp.requirements()) {
                        for (ResourceLocation itemId : req.acceptedItems()) {
                            helper.assertTrue(BuiltInRegistries.ITEM.get(itemId) != Items.AIR,
                                    "Ghost LaunchChecklistPage item on " + entry.id() + ": " + itemId);
                        }
                    }
                }
            }
        }

        helper.succeed();
    }
}
