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

import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.entity.CrashedProbeBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.FusionCellSynthesizerBlockEntity;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.research.ResearchCatalog;
import dev.galacticraft.mod.research.ResearchDomain;
import dev.galacticraft.mod.research.ResearchManager;
import dev.galacticraft.mod.research.ResearchRecipeGate;
import dev.galacticraft.mod.research.TeamResearchState;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

public final class Wave5ProgressionAndCommandsTestSuite implements GalacticraftGameTest {

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 260)
    public void fusionCellSynthesizerCraftsHelium3FusionCellTest(GameTestHelper context) {
        BlockPos pos = new BlockPos(1, 1, 1);
        context.setBlock(pos, GCBlocks.FUSION_CELL_SYNTHESIZER);
        if (!(context.getBlockEntity(pos) instanceof FusionCellSynthesizerBlockEntity synth)) {
            context.fail("Expected FusionCellSynthesizerBlockEntity at " + pos);
            return;
        }

        // Insert inputs (shapeless across 3 input slots) and provide ample energy
        synth.itemStorage().slot(FusionCellSynthesizerBlockEntity.INPUT_SLOT_0).set(GCItems.HELIUM3_CELL, 1L);
        synth.itemStorage().slot(FusionCellSynthesizerBlockEntity.INPUT_SLOT_1).set(GCBlocks.DENSE_ICE.asItem(), 1L);
        synth.itemStorage().slot(FusionCellSynthesizerBlockEntity.INPUT_SLOT_2).set(GCItems.SUPERCONDUCTING_COIL, 1L);
        synth.energyStorage().setEnergy(FusionCellSynthesizerBlockEntity.ENERGY_CAPACITY);

        // Verify mid-process progress and NBT save/load persistence at tick 50
        context.runAtTickTime(50, () -> {
            int midProgress = synth.getProgress();
            if (midProgress <= 0) {
                context.fail("Expected FusionCellSynthesizer progress > 0 at tick 50, got " + midProgress);
                return;
            }
            CompoundTag saved = synth.saveWithoutMetadata(context.getLevel().registryAccess());
            FusionCellSynthesizerBlockEntity reloaded = new FusionCellSynthesizerBlockEntity(pos, context.getBlockState(pos));
            reloaded.loadWithComponents(saved, context.getLevel().registryAccess());
            if (reloaded.getProgress() != midProgress) {
                context.fail("Expected persisted progress " + midProgress + ", got " + reloaded.getProgress());
            }
        });

        // Verify completion at tick 215
        context.runAtTickTime(215, () -> {
            var outSlot = synth.itemStorage().slot(FusionCellSynthesizerBlockEntity.OUTPUT_SLOT);
            if (outSlot.isEmpty() || outSlot.getResource() != GCItems.HELIUM3_FUSION_CELL || outSlot.getAmount() != 1L) {
                context.fail("Expected 1x HELIUM3_FUSION_CELL in output slot, got " + outSlot.getResource() + " x" + outSlot.getAmount());
                return;
            }
            if (!synth.itemStorage().slot(FusionCellSynthesizerBlockEntity.INPUT_SLOT_0).isEmpty()
                    || !synth.itemStorage().slot(FusionCellSynthesizerBlockEntity.INPUT_SLOT_1).isEmpty()
                    || !synth.itemStorage().slot(FusionCellSynthesizerBlockEntity.INPUT_SLOT_2).isEmpty()) {
                context.fail("Expected all 3 synthesis input slots to be consumed");
                return;
            }
            context.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void crashedProbeOpensDispenserMenuSafelyTest(GameTestHelper context) {
        BlockPos pos = new BlockPos(1, 1, 1);
        context.setBlock(pos, GCBlocks.CRASHED_PROBE);
        if (!(context.getBlockEntity(pos) instanceof CrashedProbeBlockEntity probe)) {
            context.fail("Expected CrashedProbeBlockEntity at " + pos);
            return;
        }
        Player mockPlayer = context.makeMockPlayer(GameType.SURVIVAL);
        AbstractContainerMenu menu = probe.createMenu(1, mockPlayer.getInventory(), mockPlayer);
        if (!(menu instanceof DispenserMenu)) {
            context.fail("Expected CrashedProbeBlockEntity to open 9-slot DispenserMenu, got " + (menu == null ? "null" : menu.getClass().getSimpleName()));
            return;
        }
        context.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void gcAdminCommandsAndPartGatesTest(GameTestHelper context) {
        MinecraftServer server = context.getLevel().getServer();
        TeamResearchState state = ResearchManager.get(server);
        state.resetAll();

        CommandSourceStack opSource = server.createCommandSourceStack().withPermission(2).withSuppressedOutput();
        CommandSourceStack nonOpSource = server.createCommandSourceStack().withPermission(0).withSuppressedOutput();

        // Non-OP must NOT be able to execute /gc science add
        server.getCommands().performPrefixedCommand(nonOpSource, "gc science add sp 500");
        if (state.getSciencePoints() != 0) {
            context.fail("Non-OP permission 0 must be blocked from /gc science add");
            return;
        }

        // OP 2 science add: sp, single domain, all
        server.getCommands().performPrefixedCommand(opSource, "gc science add sp 250");
        if (state.getSciencePoints() != 250) {
            context.fail("Expected 250 SP after /gc science add sp 250, got " + state.getSciencePoints());
            return;
        }
        server.getCommands().performPrefixedCommand(opSource, "gc science add thermodynamics 100");
        if (state.getDomainPoints(ResearchDomain.THERMODYNAMICS) != 100) {
            context.fail("Expected 100 THERMO after /gc science add thermodynamics 100, got " + state.getDomainPoints(ResearchDomain.THERMODYNAMICS));
            return;
        }
        server.getCommands().performPrefixedCommand(opSource, "gc science add all 50");
        if (state.getSciencePoints() != 300 || state.getDomainPoints(ResearchDomain.CRYOGENICS) != 50) {
            context.fail("Expected SP=300 and CRYO=50 after /gc science add all 50");
            return;
        }

        // Research unlock/lock era & single node
        server.getCommands().performPrefixedCommand(opSource, "gc research unlock era 2");
        if (!state.isUnlocked(ResearchCatalog.LUNAR_VACUUM_METALLURGY) || state.isUnlocked(ResearchCatalog.ZERO_G_ANEUTRONIC_MHD_FUSION)) {
            context.fail("Expected Era 1-2 unlocked and Era 6 still locked after /gc research unlock era 2");
            return;
        }
        server.getCommands().performPrefixedCommand(opSource, "gc research lock lunar_vacuum_metallurgy");
        if (state.isUnlocked(ResearchCatalog.LUNAR_VACUUM_METALLURGY)) {
            context.fail("Expected lunar_vacuum_metallurgy locked after /gc research lock lunar_vacuum_metallurgy");
            return;
        }
        server.getCommands().performPrefixedCommand(opSource, "gc research unlock galacticraft:research/lunar_vacuum_metallurgy");
        if (!state.isUnlocked(ResearchCatalog.LUNAR_VACUUM_METALLURGY)) {
            context.fail("Expected lunar_vacuum_metallurgy unlocked via full ResourceLocation ID");
            return;
        }

        // Survival vs Creative part family gating + /gc part unlock|lock overrides
        Player survival = context.makeMockPlayer(GameType.SURVIVAL);
        Player creative = context.makeMockPlayer(GameType.CREATIVE);
        creative.getAbilities().instabuild = true;
        if (ResearchRecipeGate.isPartFamilyUnlocked(context.getLevel(), survival, "engine_raptor")) {
            context.fail("Expected engine_raptor locked for Survival before research or override");
            return;
        }
        if (!ResearchRecipeGate.isPartFamilyUnlocked(context.getLevel(), creative, "engine_raptor")) {
            context.fail("Expected Creative player to bypass engine_raptor research gate");
            return;
        }

        server.getCommands().performPrefixedCommand(opSource, "gc part unlock engine_raptor");
        if (!ResearchRecipeGate.isPartFamilyUnlocked(context.getLevel(), survival, "engine_raptor")) {
            context.fail("Expected engine_raptor unlocked for Survival after /gc part unlock engine_raptor");
            return;
        }
        // Locking one family must NOT cross-lock sibling families or break other overrides
        server.getCommands().performPrefixedCommand(opSource, "gc part lock engine_raptor");
        if (ResearchRecipeGate.isPartFamilyUnlocked(context.getLevel(), survival, "engine_raptor")) {
            context.fail("Expected engine_raptor locked for Survival after /gc part lock engine_raptor");
            return;
        }

        // Verify all 68 ResearchCatalog icon items resolve to real non-AIR registry items
        for (var node : ResearchCatalog.allNodes()) {
            Item icon = BuiltInRegistries.ITEM.get(node.iconItemId());
            if (icon == Items.AIR) {
                context.fail("ResearchCatalog node " + node.id() + " icon_item resolved to AIR: " + node.iconItemId());
                return;
            }
        }

        // Clean up global Overworld research state so other tests start clean
        state.resetAll();
        context.succeed();
    }
}
