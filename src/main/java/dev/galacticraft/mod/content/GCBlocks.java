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

package dev.galacticraft.mod.content;

import dev.galacticraft.api.rocket.part.modular.RocketPartCategory;
import dev.galacticraft.machinelib.api.block.SimpleMachineBlock;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.api.block.entity.PipeColor;
import dev.galacticraft.mod.content.GCBlockRegistry.DecorationSet;
import dev.galacticraft.mod.content.block.decoration.*;
import dev.galacticraft.mod.content.block.environment.*;
import dev.galacticraft.mod.content.block.machine.*;
import dev.galacticraft.mod.content.block.multiblock.PlatformProxyBlock;
import dev.galacticraft.mod.content.block.multiblock.RocketPartBoundsBlock;
import dev.galacticraft.mod.content.block.platform.GantryCraneRailBlock;
import dev.galacticraft.mod.content.block.platform.GantryTrussBlock;
import dev.galacticraft.mod.content.block.platform.HangarTerminalBlock;
import dev.galacticraft.mod.content.block.platform.PlatformUpgradeSocketBlock;
import dev.galacticraft.mod.content.block.platform.ReinforcedLaunchPadBlock;
import dev.galacticraft.mod.content.block.rocket.ModularRocketPartBlock;
import dev.galacticraft.mod.content.block.special.*;
import dev.galacticraft.mod.content.block.special.aluminumwire.tier1.AluminumWireBlock;
import dev.galacticraft.mod.content.block.special.aluminumwire.tier1.SealableAluminumWireBlock;
import dev.galacticraft.mod.content.block.special.aluminumwire.tier2.HeavyAluminumWireBlock;
import dev.galacticraft.mod.content.block.special.aluminumwire.tier2.HeavySealableAluminumWireBlock;
import dev.galacticraft.mod.content.block.special.fluidpipe.GlassFluidPipeBlock;
import dev.galacticraft.mod.content.block.special.fluidpipe.SealableFluidPipeBlock;
import dev.galacticraft.mod.content.block.special.launchpad.LaunchPadBlock;
import dev.galacticraft.mod.content.block.special.telepad.ShortRangeTelepadBlock;
import dev.galacticraft.mod.content.block.special.walkway.GlassFluidPipeWalkwayBlock;
import dev.galacticraft.mod.content.block.special.walkway.HeavyWireWalkwayBlock;
import dev.galacticraft.mod.content.block.special.walkway.WalkwayBlock;
import dev.galacticraft.mod.content.block.special.walkway.WireWalkwayBlock;
import dev.galacticraft.mod.util.MultiBlockUtil;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.fabricmc.fabric.api.registry.FlattenableBlockRegistry;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ColorRGBA;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.ToIntFunction;

@SuppressWarnings("unused")
public class GCBlocks {
    public static final GCBlockRegistry BLOCKS = new GCBlockRegistry();

    // FLUIDS
    public static final LiquidBlock CRUDE_OIL = BLOCKS.register(Constant.Block.CRUDE_OIL,
            new CrudeOilBlock(GCFluids.CRUDE_OIL, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK)
                    .noCollission().pushReaction(PushReaction.DESTROY).ignitedByLava().replaceable().liquid()
                    .strength(100.0F, 1000.0F).noLootTable()));

    public static final LiquidBlock FUEL = BLOCKS.register(Constant.Block.FUEL,
            new LiquidBlock(GCFluids.FUEL, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW)
                    .noCollission().pushReaction(PushReaction.DESTROY).ignitedByLava().replaceable().liquid()
                    .strength(50.0F, 50.0F).noLootTable()));

    public static final LiquidBlock SULFURIC_ACID = BLOCKS.register(Constant.Block.SULFURIC_ACID,
            new LiquidBlock(GCFluids.SULFURIC_ACID, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GREEN)
                    .noCollission().pushReaction(PushReaction.DESTROY).replaceable().liquid()
                    .strength(50.0F, 50.0F).noLootTable()));

    public static final LiquidBlock LIQUID_OXYGEN = BLOCKS.register(Constant.Block.LIQUID_OXYGEN,
            new CryogenicFluidBlock(GCFluids.LIQUID_OXYGEN, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .noCollission().pushReaction(PushReaction.DESTROY).replaceable().liquid()
                    .strength(50.0F, 50.0F).noLootTable(), 4, PropellantGasBlock.GasKind.OXYGEN, -183.0));

    public static final LiquidBlock LIQUID_HYDROGEN = BLOCKS.register(Constant.Block.LIQUID_HYDROGEN,
            new CryogenicFluidBlock(GCFluids.LIQUID_HYDROGEN, BlockBehaviour.Properties.of().mapColor(MapColor.ICE)
                    .noCollission().pushReaction(PushReaction.DESTROY).ignitedByLava().replaceable().liquid()
                    .strength(50.0F, 50.0F).noLootTable(), 6, PropellantGasBlock.GasKind.HYDROGEN, -253.0));

    public static final LiquidBlock LIQUID_METHANE = BLOCKS.register(Constant.Block.LIQUID_METHANE,
            new CryogenicFluidBlock(GCFluids.LIQUID_METHANE, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN)
                    .noCollission().pushReaction(PushReaction.DESTROY).ignitedByLava().replaceable().liquid()
                    .strength(50.0F, 50.0F).noLootTable(), 3, PropellantGasBlock.GasKind.METHANE, -161.5));

    public static final LiquidBlock MONOPROPELLANT = BLOCKS.register(Constant.Block.MONOPROPELLANT,
            new HypergolicFluidBlock(GCFluids.MONOPROPELLANT, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA)
                    .noCollission().pushReaction(PushReaction.DESTROY).ignitedByLava().replaceable().liquid()
                    .strength(50.0F, 50.0F).noLootTable(), PropellantGasBlock.GasKind.HYDRAZINE, 113.5));

    public static final LiquidBlock LIQUID_XENON = BLOCKS.register(Constant.Block.LIQUID_XENON,
            new CryogenicFluidBlock(GCFluids.LIQUID_XENON, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE)
                    .noCollission().pushReaction(PushReaction.DESTROY).replaceable().liquid()
                    .strength(50.0F, 50.0F).noLootTable(), 3, PropellantGasBlock.GasKind.XENON, -108.0));

    public static final LiquidBlock LIQUID_N2O4 = BLOCKS.register(Constant.Block.LIQUID_N2O4,
            new HypergolicFluidBlock(GCFluids.LIQUID_N2O4, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE)
                    .noCollission().pushReaction(PushReaction.DESTROY).replaceable().liquid()
                    .strength(50.0F, 50.0F).noLootTable(), PropellantGasBlock.GasKind.N2O4, 21.15));

    public static final LiquidBlock LIQUID_NITROGEN = BLOCKS.register(Constant.Block.LIQUID_NITROGEN,
            new CryogenicFluidBlock(GCFluids.LIQUID_NITROGEN, BlockBehaviour.Properties.of().mapColor(MapColor.ICE)
                    .noCollission().pushReaction(PushReaction.DESTROY).replaceable().liquid()
                    .strength(50.0F, 50.0F).noLootTable(), 4, PropellantGasBlock.GasKind.NITROGEN, -196.0));

    public static final LiquidBlock LIQUID_HELIUM = BLOCKS.register(Constant.Block.LIQUID_HELIUM,
            new CryogenicFluidBlock(GCFluids.LIQUID_HELIUM, BlockBehaviour.Properties.of().mapColor(MapColor.SNOW)
                    .noCollission().pushReaction(PushReaction.DESTROY).replaceable().liquid()
                    .strength(50.0F, 50.0F).noLootTable(), 6, PropellantGasBlock.GasKind.HELIUM, -269.0));

    public static final LiquidBlock LIQUID_ARGON = BLOCKS.register(Constant.Block.LIQUID_ARGON,
            new CryogenicFluidBlock(GCFluids.LIQUID_ARGON, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .noCollission().pushReaction(PushReaction.DESTROY).replaceable().liquid()
                    .strength(50.0F, 50.0F).noLootTable(), 3, PropellantGasBlock.GasKind.ARGON, -186.0));

    public static final LiquidBlock LIQUID_KRYPTON = BLOCKS.register(Constant.Block.LIQUID_KRYPTON,
            new CryogenicFluidBlock(GCFluids.LIQUID_KRYPTON, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN)
                    .noCollission().pushReaction(PushReaction.DESTROY).replaceable().liquid()
                    .strength(50.0F, 50.0F).noLootTable(), 3, PropellantGasBlock.GasKind.KRYPTON, -153.0));

    public static final Block PROPELLANT_GAS = BLOCKS.register(Constant.Block.PROPELLANT_GAS,
            new PropellantGasBlock(BlockBehaviour.Properties.of()
                    .noCollission().replaceable().air().noLootTable().randomTicks()));

    // DECORATION BLOCKS
    public static final DecorationSet ALUMINUM_DECORATION = BLOCKS.registerDecoration(Constant.Block.ALUMINUM_DECORATION, BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).instrument(NoteBlockInstrument.BASEDRUM).strength(2.0F, 3.0F).requiresCorrectToolForDrops(), 2.5F, 3.0F);
    public static final DecorationSet BRONZE_DECORATION = BLOCKS.registerDecoration(Constant.Block.BRONZE_DECORATION, BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).instrument(NoteBlockInstrument.BASEDRUM).strength(2.0F, 3.0F).requiresCorrectToolForDrops(), 2.5F, 3.0F);
    public static final DecorationSet COPPER_DECORATION = BLOCKS.registerDecoration(Constant.Block.COPPER_DECORATION, BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_RED).instrument(NoteBlockInstrument.BASEDRUM).strength(2.0F, 3.0F).requiresCorrectToolForDrops(), 2.5F, 3.0F);
    public static final DecorationSet IRON_DECORATION = BLOCKS.registerDecoration(Constant.Block.IRON_DECORATION, BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).instrument(NoteBlockInstrument.BASEDRUM).strength(2.0F, 3.0F).requiresCorrectToolForDrops(), 2.5F, 3.0F);
    public static final DecorationSet METEORIC_IRON_DECORATION = BLOCKS.registerDecoration(Constant.Block.METEORIC_IRON_DECORATION, BlockBehaviour.Properties.ofFullCopy(IRON_DECORATION.block()).mapColor(MapColor.RAW_IRON), 2.5F, 3.0F);
    public static final DecorationSet STEEL_DECORATION = BLOCKS.registerDecoration(Constant.Block.STEEL_DECORATION, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).instrument(NoteBlockInstrument.BASEDRUM).strength(2.0F, 3.0F).requiresCorrectToolForDrops(), 2.5F, 3.0F);
    public static final DecorationSet TIN_DECORATION = BLOCKS.registerDecoration(Constant.Block.TIN_DECORATION, BlockBehaviour.Properties.of().mapColor(MapColor.GLOW_LICHEN).instrument(NoteBlockInstrument.BASEDRUM).strength(2.0F, 3.0F).requiresCorrectToolForDrops(), 2.5F, 3.0F);
    public static final DecorationSet TITANIUM_DECORATION = BLOCKS.registerDecoration(Constant.Block.TITANIUM_DECORATION, BlockBehaviour.Properties.of().mapColor(MapColor.CLAY).instrument(NoteBlockInstrument.BASEDRUM).strength(2.0F, 3.0F).requiresCorrectToolForDrops(), 2.5F, 3.0F);
    public static final DecorationSet DARK_DECORATION = BLOCKS.registerDecoration(Constant.Block.DARK_DECORATION, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).instrument(NoteBlockInstrument.BASEDRUM).strength(2.0F, 3.0F).requiresCorrectToolForDrops(), 2.5F, 3.0F);

    public static final Block CANNED_FOOD = BLOCKS.register(Constant.Block.CANNED_FOOD, new CannedFoodBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).strength(0.5F, 0.5F).sound(SoundType.METAL).noOcclusion().forceSolidOn().pushReaction(PushReaction.DESTROY)));
    public static final GCRegistry.ColorSet<Block> FLAGS = BLOCKS.registerColored(Constant.Block.FLAG, color -> new FlagBlock(color, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).strength(0.5f, 0.5f)));

    // MOON NATURAL
    public static final Block MOON_SURFACE_ROCK = BLOCKS.registerWithItem(Constant.Block.MOON_SURFACE_ROCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).instrument(NoteBlockInstrument.BASEDRUM).strength(1.5F, 6.0F).requiresCorrectToolForDrops()));
    public static final Block MOON_SURFACE_ROCK_STAIRS = BLOCKS.registerWithItem(Constant.Block.MOON_SURFACE_ROCK_STAIRS, new StairBlock(MOON_SURFACE_ROCK.defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(MOON_SURFACE_ROCK)));
    public static final Block MOON_SURFACE_ROCK_SLAB = BLOCKS.registerWithItem(Constant.Block.MOON_SURFACE_ROCK_SLAB, new SlabBlock(BlockBehaviour.Properties.ofFullCopy(MOON_SURFACE_ROCK)));
    public static final Block MOON_SURFACE_ROCK_WALL = BLOCKS.registerWithItem(Constant.Block.MOON_SURFACE_ROCK_WALL, new WallBlock(BlockBehaviour.Properties.ofFullCopy(MOON_SURFACE_ROCK)));
    public static final Block MOON_TURF = BLOCKS.registerWithItem(Constant.Block.MOON_TURF, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).strength(0.5F, 0.5F)));
    public static final Block MOON_DIRT = BLOCKS.registerWithItem(Constant.Block.MOON_DIRT, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).strength(0.5F, 0.5F).sound(SoundType.GRAVEL)));
    public static final Block MOON_DIRT_PATH = BLOCKS.registerWithItem(Constant.Block.MOON_DIRT_PATH, new MoonDirtPathBlock(BlockBehaviour.Properties.ofFullCopy(MOON_DIRT).strength(0.5F, 0.5F)));

    public static final Block MOON_ROCK = BLOCKS.registerWithItem(Constant.Block.MOON_ROCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).instrument(NoteBlockInstrument.BASEDRUM).strength(2.0F, 6.0F).requiresCorrectToolForDrops()));
    public static final Block MOON_ROCK_STAIRS = BLOCKS.registerWithItem(Constant.Block.MOON_ROCK_STAIRS, new StairBlock(MOON_ROCK.defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(MOON_ROCK)));
    public static final Block MOON_ROCK_SLAB = BLOCKS.registerWithItem(Constant.Block.MOON_ROCK_SLAB, new SlabBlock(BlockBehaviour.Properties.ofFullCopy(MOON_ROCK).strength(2.5F, 6.0F)));
    public static final Block MOON_ROCK_WALL = BLOCKS.registerWithItem(Constant.Block.MOON_ROCK_WALL, new WallBlock(BlockBehaviour.Properties.ofFullCopy(MOON_ROCK)));

    public static final Block MOON_ROCK_BRICK = BLOCKS.registerWithItem(Constant.Block.MOON_ROCK_BRICK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).instrument(NoteBlockInstrument.BASEDRUM).strength(2.0F, 6.0F).requiresCorrectToolForDrops()));
    public static final Block MOON_ROCK_BRICK_STAIRS = BLOCKS.registerWithItem(Constant.Block.MOON_ROCK_BRICK_STAIRS, new StairBlock(MOON_ROCK_BRICK.defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(MOON_ROCK_BRICK)));
    public static final Block MOON_ROCK_BRICK_SLAB = BLOCKS.registerWithItem(Constant.Block.MOON_ROCK_BRICK_SLAB, new SlabBlock(BlockBehaviour.Properties.ofFullCopy(MOON_ROCK_BRICK).strength(2.5F, 6.0F)));
    public static final Block MOON_ROCK_BRICK_WALL = BLOCKS.registerWithItem(Constant.Block.MOON_ROCK_BRICK_WALL, new WallBlock(BlockBehaviour.Properties.ofFullCopy(MOON_ROCK_BRICK)));

    public static final Block CRACKED_MOON_ROCK_BRICK = BLOCKS.registerWithItem(Constant.Block.CRACKED_MOON_ROCK_BRICK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).instrument(NoteBlockInstrument.BASEDRUM).strength(2.0F, 6.0F).requiresCorrectToolForDrops()));
    public static final Block CRACKED_MOON_ROCK_BRICK_STAIRS = BLOCKS.registerWithItem(Constant.Block.CRACKED_MOON_ROCK_BRICK_STAIRS, new StairBlock(CRACKED_MOON_ROCK_BRICK.defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(CRACKED_MOON_ROCK_BRICK)));
    public static final Block CRACKED_MOON_ROCK_BRICK_SLAB = BLOCKS.registerWithItem(Constant.Block.CRACKED_MOON_ROCK_BRICK_SLAB, new SlabBlock(BlockBehaviour.Properties.ofFullCopy(CRACKED_MOON_ROCK_BRICK).strength(2.5F, 6.0F)));
    public static final Block CRACKED_MOON_ROCK_BRICK_WALL = BLOCKS.registerWithItem(Constant.Block.CRACKED_MOON_ROCK_BRICK_WALL, new WallBlock(BlockBehaviour.Properties.ofFullCopy(CRACKED_MOON_ROCK_BRICK)));

    public static final Block POLISHED_MOON_ROCK = BLOCKS.registerWithItem(Constant.Block.POLISHED_MOON_ROCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).instrument(NoteBlockInstrument.BASEDRUM).strength(2.0F, 6.0F).requiresCorrectToolForDrops()));
    public static final Block POLISHED_MOON_ROCK_STAIRS = BLOCKS.registerWithItem(Constant.Block.POLISHED_MOON_ROCK_STAIRS, new StairBlock(POLISHED_MOON_ROCK.defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(POLISHED_MOON_ROCK)));
    public static final Block POLISHED_MOON_ROCK_SLAB = BLOCKS.registerWithItem(Constant.Block.POLISHED_MOON_ROCK_SLAB, new SlabBlock(BlockBehaviour.Properties.ofFullCopy(POLISHED_MOON_ROCK).strength(2.5F, 6.0F)));
    public static final Block POLISHED_MOON_ROCK_WALL = BLOCKS.registerWithItem(Constant.Block.POLISHED_MOON_ROCK_WALL, new WallBlock(BlockBehaviour.Properties.ofFullCopy(POLISHED_MOON_ROCK)));

    public static final Block CHISELED_MOON_ROCK_BRICK = BLOCKS.registerWithItem(Constant.Block.CHISELED_MOON_ROCK_BRICK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).instrument(NoteBlockInstrument.BASEDRUM).strength(2.0F, 6.0F).requiresCorrectToolForDrops()));
    public static final Block MOON_ROCK_PILLAR = BLOCKS.registerWithItem(Constant.Block.MOON_ROCK_PILLAR, new RotatedPillarBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).instrument(NoteBlockInstrument.BASEDRUM).strength(2.0F, 6.0F).requiresCorrectToolForDrops()));

    public static final Block COBBLED_MOON_ROCK = BLOCKS.registerWithItem(Constant.Block.COBBLED_MOON_ROCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).instrument(NoteBlockInstrument.BASEDRUM).strength(2.0F, 6.0F).requiresCorrectToolForDrops()));
    public static final Block COBBLED_MOON_ROCK_STAIRS = BLOCKS.registerWithItem(Constant.Block.COBBLED_MOON_ROCK_STAIRS, new StairBlock(COBBLED_MOON_ROCK.defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(COBBLED_MOON_ROCK)));
    public static final Block COBBLED_MOON_ROCK_SLAB = BLOCKS.registerWithItem(Constant.Block.COBBLED_MOON_ROCK_SLAB, new SlabBlock(BlockBehaviour.Properties.ofFullCopy(COBBLED_MOON_ROCK).strength(2.5F, 6.0F)));
    public static final Block COBBLED_MOON_ROCK_WALL = BLOCKS.registerWithItem(Constant.Block.COBBLED_MOON_ROCK_WALL, new WallBlock(BlockBehaviour.Properties.ofFullCopy(COBBLED_MOON_ROCK)));

    public static final Block LUNASLATE = BLOCKS.registerWithItem(Constant.Block.LUNASLATE, new RotatedPillarBlock(BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).instrument(NoteBlockInstrument.BASEDRUM).strength(3.0F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE)));
    public static final Block LUNASLATE_STAIRS = BLOCKS.registerWithItem(Constant.Block.LUNASLATE_STAIRS, new StairBlock(LUNASLATE.defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(LUNASLATE)));
    public static final Block LUNASLATE_SLAB = BLOCKS.registerWithItem(Constant.Block.LUNASLATE_SLAB, new SlabBlock(BlockBehaviour.Properties.ofFullCopy(LUNASLATE)));
    public static final Block LUNASLATE_WALL = BLOCKS.registerWithItem(Constant.Block.LUNASLATE_WALL, new WallBlock(BlockBehaviour.Properties.ofFullCopy(LUNASLATE)));

    public static final Block COBBLED_LUNASLATE = BLOCKS.registerWithItem(Constant.Block.COBBLED_LUNASLATE, new Block(BlockBehaviour.Properties.ofFullCopy(LUNASLATE).strength(3.5F, 6.0F)));
    public static final Block COBBLED_LUNASLATE_STAIRS = BLOCKS.registerWithItem(Constant.Block.COBBLED_LUNASLATE_STAIRS, new StairBlock(COBBLED_LUNASLATE.defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(COBBLED_LUNASLATE)));
    public static final Block COBBLED_LUNASLATE_SLAB = BLOCKS.registerWithItem(Constant.Block.COBBLED_LUNASLATE_SLAB, new SlabBlock(BlockBehaviour.Properties.ofFullCopy(COBBLED_LUNASLATE)));
    public static final Block COBBLED_LUNASLATE_WALL = BLOCKS.registerWithItem(Constant.Block.COBBLED_LUNASLATE_WALL, new WallBlock(BlockBehaviour.Properties.ofFullCopy(COBBLED_LUNASLATE)));

    public static final Block MOON_BASALT = BLOCKS.registerWithItem(Constant.Block.MOON_BASALT, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).instrument(NoteBlockInstrument.BASEDRUM).strength(2.0F, 6.0F).requiresCorrectToolForDrops()));
    public static final Block MOON_BASALT_STAIRS = BLOCKS.registerWithItem(Constant.Block.MOON_BASALT_STAIRS, new StairBlock(MOON_BASALT.defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(MOON_BASALT)));
    public static final Block MOON_BASALT_SLAB = BLOCKS.registerWithItem(Constant.Block.MOON_BASALT_SLAB, new SlabBlock(BlockBehaviour.Properties.ofFullCopy(MOON_BASALT).strength(2.5F, 6.0F)));
    public static final Block MOON_BASALT_WALL = BLOCKS.registerWithItem(Constant.Block.MOON_BASALT_WALL, new WallBlock(BlockBehaviour.Properties.ofFullCopy(MOON_BASALT)));

    public static final Block MOON_BASALT_BRICK = BLOCKS.registerWithItem(Constant.Block.MOON_BASALT_BRICK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).instrument(NoteBlockInstrument.BASEDRUM).strength(2.5F, 6.0F).requiresCorrectToolForDrops()));
    public static final Block MOON_BASALT_BRICK_STAIRS = BLOCKS.registerWithItem(Constant.Block.MOON_BASALT_BRICK_STAIRS, new StairBlock(MOON_BASALT_BRICK.defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(MOON_BASALT_BRICK)));
    public static final Block MOON_BASALT_BRICK_SLAB = BLOCKS.registerWithItem(Constant.Block.MOON_BASALT_BRICK_SLAB, new SlabBlock(BlockBehaviour.Properties.ofFullCopy(MOON_BASALT_BRICK).strength(3.0F, 6.0F)));
    public static final Block MOON_BASALT_BRICK_WALL = BLOCKS.registerWithItem(Constant.Block.MOON_BASALT_BRICK_WALL, new WallBlock(BlockBehaviour.Properties.ofFullCopy(MOON_BASALT_BRICK)));

    public static final Block CRACKED_MOON_BASALT_BRICK = BLOCKS.registerWithItem(Constant.Block.CRACKED_MOON_BASALT_BRICK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).instrument(NoteBlockInstrument.BASEDRUM).strength(2.0F, 6.0F).requiresCorrectToolForDrops()));
    public static final Block CRACKED_MOON_BASALT_BRICK_STAIRS = BLOCKS.registerWithItem(Constant.Block.CRACKED_MOON_BASALT_BRICK_STAIRS, new StairBlock(CRACKED_MOON_BASALT_BRICK.defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(CRACKED_MOON_BASALT_BRICK)));
    public static final Block CRACKED_MOON_BASALT_BRICK_SLAB = BLOCKS.registerWithItem(Constant.Block.CRACKED_MOON_BASALT_BRICK_SLAB, new SlabBlock(BlockBehaviour.Properties.ofFullCopy(CRACKED_MOON_BASALT_BRICK).strength(2.5F, 6.0F)));
    public static final Block CRACKED_MOON_BASALT_BRICK_WALL = BLOCKS.registerWithItem(Constant.Block.CRACKED_MOON_BASALT_BRICK_WALL, new WallBlock(BlockBehaviour.Properties.ofFullCopy(CRACKED_MOON_BASALT_BRICK)));

    // MOON PLANTS
    public static final Block MOON_WEED = BLOCKS.registerWithItem(Constant.Block.MOON_WEED, new MoonWeedBlock(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).replaceable().noCollission().instabreak().sound(SoundType.MOSS).offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.DESTROY).emissiveRendering(Blocks::always).lightLevel((state) -> 5)));
    public static final Block MOON_SHRUBS = BLOCKS.registerWithItem(Constant.Block.MOON_SHRUBS, new MoonShrubsBlock(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).replaceable().noCollission().instabreak().sound(SoundType.MOSS).offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.DESTROY).emissiveRendering(Blocks::always).lightLevel((state) -> 3)));
    public static final Block MOON_MOSS = BLOCKS.registerWithItem(Constant.Block.MOON_MOSS, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).sound(SoundType.MOSS).emissiveRendering(Blocks::always)));
    public static final Block MOON_TANGLE = BLOCKS.registerWithItem(Constant.Block.MOON_TANGLE, new MoonTangleBlock(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).sound(SoundType.MOSS).emissiveRendering(Blocks::always).lightLevel((state) -> 3).pushReaction(PushReaction.DESTROY).noCollission().instabreak().replaceable().noCollission().randomTicks()));

    // MARS NATURAL
    public static final Block MARS_SURFACE_ROCK = BLOCKS.registerWithItem(Constant.Block.MARS_SURFACE_ROCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).instrument(NoteBlockInstrument.BASEDRUM).destroyTime(2.2F).requiresCorrectToolForDrops()));
    public static final Block MARS_SUB_SURFACE_ROCK = BLOCKS.registerWithItem(Constant.Block.MARS_SUB_SURFACE_ROCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).instrument(NoteBlockInstrument.BASEDRUM).destroyTime(2.6F).requiresCorrectToolForDrops()));

    public static final Block MARS_STONE = BLOCKS.registerWithItem(Constant.Block.MARS_STONE, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).instrument(NoteBlockInstrument.BASEDRUM).destroyTime(3.0F).requiresCorrectToolForDrops()));
    public static final Block MARS_STONE_STAIRS = BLOCKS.registerWithItem(Constant.Block.MARS_STONE_STAIRS, new StairBlock(MARS_STONE.defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(MARS_STONE)));
    public static final Block MARS_STONE_SLAB = BLOCKS.registerWithItem(Constant.Block.MARS_STONE_SLAB, new SlabBlock(BlockBehaviour.Properties.ofFullCopy(MARS_STONE).strength(3.5F, 6.0F)));
    public static final Block MARS_STONE_WALL = BLOCKS.registerWithItem(Constant.Block.MARS_STONE_WALL, new WallBlock(BlockBehaviour.Properties.ofFullCopy(MARS_STONE)));

    public static final Block MARS_COBBLESTONE = BLOCKS.registerWithItem(Constant.Block.MARS_COBBLESTONE, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).instrument(NoteBlockInstrument.BASEDRUM).destroyTime(3.0F).requiresCorrectToolForDrops()));
    public static final Block MARS_COBBLESTONE_STAIRS = BLOCKS.registerWithItem(Constant.Block.MARS_COBBLESTONE_STAIRS, new StairBlock(MARS_COBBLESTONE.defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(MARS_COBBLESTONE)));
    public static final Block MARS_COBBLESTONE_SLAB = BLOCKS.registerWithItem(Constant.Block.MARS_COBBLESTONE_SLAB, new SlabBlock(BlockBehaviour.Properties.ofFullCopy(MARS_COBBLESTONE).strength(3.5F, 6.0F)));
    public static final Block MARS_COBBLESTONE_WALL = BLOCKS.registerWithItem(Constant.Block.MARS_COBBLESTONE_WALL, new WallBlock(BlockBehaviour.Properties.ofFullCopy(MARS_COBBLESTONE)));
    public static final Block MARS_BASALT = BLOCKS.registerWithItem(Constant.Block.MARS_BASALT, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).instrument(NoteBlockInstrument.BASEDRUM).strength(3.2F, 6.0F).sound(SoundType.BASALT).requiresCorrectToolForDrops()));
    public static final Block MARS_SILTSTONE = BLOCKS.registerWithItem(Constant.Block.MARS_SILTSTONE, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).instrument(NoteBlockInstrument.BASEDRUM).strength(2.4F, 4.5F).requiresCorrectToolForDrops()));
    public static final Block MARS_BRECCIA = BLOCKS.registerWithItem(Constant.Block.MARS_BRECCIA, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_RED).instrument(NoteBlockInstrument.BASEDRUM).strength(2.8F, 5.5F).requiresCorrectToolForDrops()));
    public static final Block MARS_BASALTIC_SAND = BLOCKS.registerWithItem(Constant.Block.MARS_BASALTIC_SAND, new ColoredFallingBlock(new ColorRGBA(0x4A332C), BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).instrument(NoteBlockInstrument.SNARE).strength(0.6F).sound(SoundType.SAND)));
    public static final Block MARS_FROST_REGOLITH = BLOCKS.registerWithItem(Constant.Block.MARS_FROST_REGOLITH, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).instrument(NoteBlockInstrument.BASEDRUM).strength(1.8F, 3.0F).sound(SoundType.SNOW)));
    public static final Block MARS_DEEP_STONE = BLOCKS.registerWithItem(Constant.Block.MARS_DEEP_STONE, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).instrument(NoteBlockInstrument.BASEDRUM).strength(4.2F, 7.0F).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));

    // ASTEROID NATURAL
    public static final Block ASTEROID_ROCK = BLOCKS.registerWithItem(Constant.Block.ASTEROID_ROCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BLACK).instrument(NoteBlockInstrument.BASEDRUM).destroyTime(3.0F).requiresCorrectToolForDrops()));
    public static final Block ASTEROID_ROCK_1 = BLOCKS.registerWithItem(Constant.Block.ASTEROID_ROCK_1, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).instrument(NoteBlockInstrument.BASEDRUM).destroyTime(3.0F).requiresCorrectToolForDrops())); // todo naming
    public static final Block ASTEROID_ROCK_2 = BLOCKS.registerWithItem(Constant.Block.ASTEROID_ROCK_2, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).instrument(NoteBlockInstrument.BASEDRUM).destroyTime(3.0F).requiresCorrectToolForDrops()));
    public static final Block DENSE_ICE = BLOCKS.registerWithItem(Constant.Block.DENSE_ICE, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.ICE).instrument(NoteBlockInstrument.BASEDRUM).destroyTime(1.0F).requiresCorrectToolForDrops()));

    // VENUS NATURAL
    public static final Block SOFT_VENUS_ROCK = BLOCKS.registerWithItem(Constant.Block.SOFT_VENUS_ROCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.PODZOL).instrument(NoteBlockInstrument.BASEDRUM).strength(1.5F, 6.0F)));
    public static final Block HARD_VENUS_ROCK = BLOCKS.registerWithItem(Constant.Block.HARD_VENUS_ROCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).instrument(NoteBlockInstrument.BASEDRUM).strength(1.5F, 6.0F).requiresCorrectToolForDrops()));
    public static final Block SCORCHED_VENUS_ROCK = BLOCKS.registerWithItem(Constant.Block.SCORCHED_VENUS_ROCK, new ScorchedRockBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).instrument(NoteBlockInstrument.BASEDRUM).strength(1.5F, 6.0F).requiresCorrectToolForDrops()));
    public static final Block VOLCANIC_ROCK = BLOCKS.registerWithItem(Constant.Block.VOLCANIC_ROCK, new VolcanicRockBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).instrument(NoteBlockInstrument.BASEDRUM).strength(2.2F, 0.5F).requiresCorrectToolForDrops()));
    public static final Block PUMICE = BLOCKS.registerWithItem(Constant.Block.PUMICE, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_YELLOW).instrument(NoteBlockInstrument.BASEDRUM).strength(1.5F, 6.0F).requiresCorrectToolForDrops()));
    public static final Block VAPOR_SPOUT = BLOCKS.registerWithItem(Constant.Block.VAPOR_SPOUT, new VaporSpoutBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).instrument(NoteBlockInstrument.BASEDRUM).strength(1.5F, 2.0F).requiresCorrectToolForDrops()));

    // MERCURY NATURAL
    public static final Block MERCURY_REGOLITH = BLOCKS.registerWithItem(Constant.Block.MERCURY_REGOLITH, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).instrument(NoteBlockInstrument.BASEDRUM).strength(1.8F, 3.0F).sound(SoundType.SAND)));
    public static final Block MERCURY_COMPACTED_REGOLITH = BLOCKS.registerWithItem(Constant.Block.MERCURY_COMPACTED_REGOLITH, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).instrument(NoteBlockInstrument.BASEDRUM).strength(2.4F, 4.0F).requiresCorrectToolForDrops()));
    public static final Block MERCURY_FROST_REGOLITH = BLOCKS.registerWithItem(Constant.Block.MERCURY_FROST_REGOLITH, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).instrument(NoteBlockInstrument.BASEDRUM).strength(1.8F, 3.0F).sound(SoundType.SNOW)));
    public static final Block MERCURY_HOLLOW_DEPOSIT = BLOCKS.registerWithItem(Constant.Block.MERCURY_HOLLOW_DEPOSIT, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).instrument(NoteBlockInstrument.BASEDRUM).strength(2.0F, 3.5F).requiresCorrectToolForDrops()));
    public static final Block MERCURY_BASALT = BLOCKS.registerWithItem(Constant.Block.MERCURY_BASALT, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).instrument(NoteBlockInstrument.BASEDRUM).strength(3.2F, 6.0F).sound(SoundType.BASALT).requiresCorrectToolForDrops()));
    public static final Block MERCURY_SHOCK_BRECCIA = BLOCKS.registerWithItem(Constant.Block.MERCURY_SHOCK_BRECCIA, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).instrument(NoteBlockInstrument.BASEDRUM).strength(4.5F, 7.5F).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
    public static final Block MERCURY_GRAPHITE_ROCK = BLOCKS.registerWithItem(Constant.Block.MERCURY_GRAPHITE_ROCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).instrument(NoteBlockInstrument.BASEDRUM).strength(3.0F, 5.0F).requiresCorrectToolForDrops()));
    public static final Block MERCURY_BASALT_BRICK = BLOCKS.registerWithItem(Constant.Block.MERCURY_BASALT_BRICK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).instrument(NoteBlockInstrument.BASEDRUM).strength(3.5F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops()));

    // MERCURY ORES
    public static final Block MERCURY_ALUMINUM_ORE = BLOCKS.registerWithItem(Constant.Block.MERCURY_ALUMINUM_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(MERCURY_BASALT, 3.5F, 3.0F)));
    public static final Block MERCURY_COPPER_ORE = BLOCKS.registerWithItem(Constant.Block.MERCURY_COPPER_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(MERCURY_BASALT, 3.5F, 3.0F)));
    public static final Block MERCURY_TITANIUM_ORE = BLOCKS.registerWithItem(Constant.Block.MERCURY_TITANIUM_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(MERCURY_BASALT, 4.0F, 4.0F)));
    public static final Block MERCURY_NATIVE_IRON_ORE = BLOCKS.registerWithItem(Constant.Block.MERCURY_NATIVE_IRON_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(MERCURY_SHOCK_BRECCIA, 5.0F, 5.0F)));
    public static final Block MERCURY_GRAPHITE_ORE = BLOCKS.registerWithItem(Constant.Block.MERCURY_GRAPHITE_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(MERCURY_BASALT, 3.0F, 3.0F)));
    public static final Block MERCURY_SULFIDE_ORE = BLOCKS.registerWithItem(Constant.Block.MERCURY_SULFIDE_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(MERCURY_SHOCK_BRECCIA, 4.5F, 4.5F)));
    public static final Block MERCURY_NIOBIUM_ORE = BLOCKS.registerWithItem(Constant.Block.MERCURY_NIOBIUM_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(MERCURY_BASALT, 4.0F, 4.0F)));
    public static final Block MERCURY_GOLD_ORE = BLOCKS.registerWithItem(Constant.Block.MERCURY_GOLD_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(MERCURY_BASALT, 3.8F, 4.0F)));
    public static final Block MERCURY_LEAD_ORE = BLOCKS.registerWithItem(Constant.Block.MERCURY_LEAD_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(MERCURY_BASALT, 3.5F, 3.5F)));

    // JUPITER HYPERBARIC ABYSSAL CORE & EXOTIC ORE
    public static final Block JUPITER_METALLIC_HYDROGEN_ROCK = BLOCKS.registerWithItem(Constant.Block.JUPITER_METALLIC_HYDROGEN_ROCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).instrument(NoteBlockInstrument.BASEDRUM).strength(4.0F, 7.5F).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
    public static final Block JUPITER_CORE_BRECCIA = BLOCKS.registerWithItem(Constant.Block.JUPITER_CORE_BRECCIA, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).instrument(NoteBlockInstrument.BASEDRUM).strength(4.5F, 8.0F).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
    public static final Block JUPITER_PALLADIUM_ORE = BLOCKS.registerWithItem(Constant.Block.JUPITER_PALLADIUM_ORE, new DropExperienceBlock(UniformInt.of(2, 5), oreSettings(JUPITER_CORE_BRECCIA, 5.0F, 6.5F)));

    // SATURN HYPERBARIC ABYSSAL CORE & EXOTIC ORE
    public static final Block SATURN_HELIUM_MANTLE_ROCK = BLOCKS.registerWithItem(Constant.Block.SATURN_HELIUM_MANTLE_ROCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).instrument(NoteBlockInstrument.BASEDRUM).strength(4.0F, 7.5F).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
    public static final Block SATURN_MAGNESIUM_ORE = BLOCKS.registerWithItem(Constant.Block.SATURN_MAGNESIUM_ORE, new DropExperienceBlock(UniformInt.of(1, 4), oreSettings(SATURN_HELIUM_MANTLE_ROCK, 4.0F, 5.5F)));

    // URANUS HYPERBARIC ABYSSAL CORE & EXOTIC ORE
    public static final Block URANUS_SUPERIONIC_MANTLE_ROCK = BLOCKS.registerWithItem(Constant.Block.URANUS_SUPERIONIC_MANTLE_ROCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).instrument(NoteBlockInstrument.BASEDRUM).strength(4.0F, 7.5F).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
    public static final Block URANUS_DIAMOND_BEARING_ROCK = BLOCKS.registerWithItem(Constant.Block.URANUS_DIAMOND_BEARING_ROCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.DIAMOND).instrument(NoteBlockInstrument.BASEDRUM).strength(4.5F, 8.0F).sound(SoundType.DEEPSLATE).lightLevel(s -> 3).requiresCorrectToolForDrops()));
    public static final Block URANUS_URANIUM_ORE = BLOCKS.registerWithItem(Constant.Block.URANUS_URANIUM_ORE, new DropExperienceBlock(UniformInt.of(2, 6), oreSettings(URANUS_SUPERIONIC_MANTLE_ROCK, 5.0F, 6.5F).lightLevel(s -> 4)));

    // NEPTUNE HYPERBARIC ABYSSAL CORE
    public static final Block NEPTUNE_ABYSSAL_MANTLE_ROCK = BLOCKS.registerWithItem(Constant.Block.NEPTUNE_ABYSSAL_MANTLE_ROCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).instrument(NoteBlockInstrument.BASEDRUM).strength(4.5F, 8.0F).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));

    // PHOBOS NATURAL & ORES
    public static final Block PHOBOS_REGOLITH = BLOCKS.registerWithItem(Constant.Block.PHOBOS_REGOLITH, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_GRAY).instrument(NoteBlockInstrument.SNARE).strength(0.9F, 2.0F).sound(SoundType.GRAVEL)));
    public static final Block PHOBOS_ROCK = BLOCKS.registerWithItem(Constant.Block.PHOBOS_ROCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).instrument(NoteBlockInstrument.BASEDRUM).strength(2.4F, 5.5F).sound(SoundType.STONE).requiresCorrectToolForDrops()));
    public static final Block PHOBOS_BRECCIA = BLOCKS.registerWithItem(Constant.Block.PHOBOS_BRECCIA, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BROWN).instrument(NoteBlockInstrument.BASEDRUM).strength(3.0F, 6.0F).sound(SoundType.BASALT).requiresCorrectToolForDrops()));
    public static final Block PHOBOS_SLATE = BLOCKS.registerWithItem(Constant.Block.PHOBOS_SLATE, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).instrument(NoteBlockInstrument.BASEDRUM).strength(3.4F, 6.5F).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
    public static final Block PHOBOS_GRAPHITE_ORE = BLOCKS.registerWithItem(Constant.Block.PHOBOS_GRAPHITE_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(PHOBOS_ROCK, 3.2F, 4.0F)));
    public static final Block PHOBOS_IRON_ORE = BLOCKS.registerWithItem(Constant.Block.PHOBOS_IRON_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(PHOBOS_ROCK, 3.5F, 4.5F)));

    // DEIMOS NATURAL & ORES
    public static final Block DEIMOS_REGOLITH = BLOCKS.registerWithItem(Constant.Block.DEIMOS_REGOLITH, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).instrument(NoteBlockInstrument.SNARE).strength(0.8F, 1.8F).sound(SoundType.SAND)));
    public static final Block DEIMOS_ROCK = BLOCKS.registerWithItem(Constant.Block.DEIMOS_ROCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).instrument(NoteBlockInstrument.BASEDRUM).strength(2.2F, 5.0F).sound(SoundType.STONE).requiresCorrectToolForDrops()));
    public static final Block DEIMOS_SLATE = BLOCKS.registerWithItem(Constant.Block.DEIMOS_SLATE, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).instrument(NoteBlockInstrument.BASEDRUM).strength(3.2F, 6.0F).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
    public static final Block DEIMOS_SILICON_ORE = BLOCKS.registerWithItem(Constant.Block.DEIMOS_SILICON_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(DEIMOS_ROCK, 3.2F, 4.0F)));
    public static final Block DEIMOS_ALUMINUM_ORE = BLOCKS.registerWithItem(Constant.Block.DEIMOS_ALUMINUM_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(DEIMOS_ROCK, 3.4F, 4.2F)));
    public static final Block DEIMOS_IRON_ORE = BLOCKS.registerWithItem(Constant.Block.DEIMOS_IRON_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(DEIMOS_ROCK, 3.5F, 4.5F)));

    // IO NATURAL & ORES
    public static final Block IO_SULFUR_CRUST = BLOCKS.registerWithItem(Constant.Block.IO_SULFUR_CRUST, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).instrument(NoteBlockInstrument.BASEDRUM).strength(1.8F, 3.5F).sound(SoundType.STONE).requiresCorrectToolForDrops()));
    public static final Block IO_VOLCANIC_ROCK = BLOCKS.registerWithItem(Constant.Block.IO_VOLCANIC_ROCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).instrument(NoteBlockInstrument.BASEDRUM).strength(3.0F, 6.0F).sound(SoundType.BASALT).requiresCorrectToolForDrops()));
    public static final Block IO_SILICATE_BASALT = BLOCKS.registerWithItem(Constant.Block.IO_SILICATE_BASALT, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).instrument(NoteBlockInstrument.BASEDRUM).strength(3.5F, 6.5F).sound(SoundType.BASALT).requiresCorrectToolForDrops()));
    public static final Block IO_MAGMA_CRUST = BLOCKS.registerWithItem(Constant.Block.IO_MAGMA_CRUST, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_RED).instrument(NoteBlockInstrument.BASEDRUM).strength(3.8F, 7.0F).sound(SoundType.DEEPSLATE).lightLevel(s -> 3).requiresCorrectToolForDrops()));
    public static final Block IO_PALLADIUM_ORE = BLOCKS.registerWithItem(Constant.Block.IO_PALLADIUM_ORE, new DropExperienceBlock(UniformInt.of(2, 5), oreSettings(IO_VOLCANIC_ROCK, 4.8F, 6.0F)));
    public static final Block IO_SULFUR_ORE = BLOCKS.registerWithItem(Constant.Block.IO_SULFUR_ORE, new DropExperienceBlock(UniformInt.of(1, 3), oreSettings(IO_VOLCANIC_ROCK, 3.4F, 4.5F)));
    public static final Block IO_TITANIUM_ORE = BLOCKS.registerWithItem(Constant.Block.IO_TITANIUM_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(IO_VOLCANIC_ROCK, 4.5F, 5.5F)));

    // EUROPA NATURAL & ORES
    public static final Block EUROPA_ICE_CRUST = BLOCKS.registerWithItem(Constant.Block.EUROPA_ICE_CRUST, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.ICE).instrument(NoteBlockInstrument.CHIME).friction(0.96F).strength(2.0F, 4.0F).sound(SoundType.GLASS).requiresCorrectToolForDrops()));
    public static final Block EUROPA_LINEAE_ICE = BLOCKS.registerWithItem(Constant.Block.EUROPA_LINEAE_ICE, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).instrument(NoteBlockInstrument.CHIME).friction(0.92F).strength(2.4F, 4.5F).sound(SoundType.GLASS).requiresCorrectToolForDrops()));
    public static final Block EUROPA_SEABED_ROCK = BLOCKS.registerWithItem(Constant.Block.EUROPA_SEABED_ROCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).instrument(NoteBlockInstrument.BASEDRUM).strength(3.5F, 6.5F).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
    public static final Block EUROPA_NIOBIUM_ORE = BLOCKS.registerWithItem(Constant.Block.EUROPA_NIOBIUM_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(EUROPA_SEABED_ROCK, 4.2F, 5.0F)));
    public static final Block EUROPA_IRON_ORE = BLOCKS.registerWithItem(Constant.Block.EUROPA_IRON_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(EUROPA_SEABED_ROCK, 3.8F, 4.5F)));

    // GANYMEDE NATURAL & ORES
    public static final Block GANYMEDE_SULCI_ROCK = BLOCKS.registerWithItem(Constant.Block.GANYMEDE_SULCI_ROCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).instrument(NoteBlockInstrument.BASEDRUM).strength(2.4F, 5.0F).sound(SoundType.STONE).requiresCorrectToolForDrops()));
    public static final Block GANYMEDE_REGIO_ROCK = BLOCKS.registerWithItem(Constant.Block.GANYMEDE_REGIO_ROCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_GRAY).instrument(NoteBlockInstrument.BASEDRUM).strength(2.8F, 5.5F).sound(SoundType.BASALT).requiresCorrectToolForDrops()));
    public static final Block GANYMEDE_SLATE = BLOCKS.registerWithItem(Constant.Block.GANYMEDE_SLATE, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).instrument(NoteBlockInstrument.BASEDRUM).strength(3.4F, 6.5F).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
    public static final Block GANYMEDE_NIOBIUM_ORE = BLOCKS.registerWithItem(Constant.Block.GANYMEDE_NIOBIUM_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(GANYMEDE_SLATE, 4.2F, 5.0F)));
    public static final Block GANYMEDE_TITANIUM_ORE = BLOCKS.registerWithItem(Constant.Block.GANYMEDE_TITANIUM_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(GANYMEDE_SLATE, 4.5F, 5.5F)));
    public static final Block GANYMEDE_PALLADIUM_ORE = BLOCKS.registerWithItem(Constant.Block.GANYMEDE_PALLADIUM_ORE, new DropExperienceBlock(UniformInt.of(2, 5), oreSettings(GANYMEDE_SLATE, 4.8F, 6.0F)));

    // CALLISTO NATURAL & ORES
    public static final Block CALLISTO_CRUST = BLOCKS.registerWithItem(Constant.Block.CALLISTO_CRUST, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).instrument(NoteBlockInstrument.BASEDRUM).strength(2.4F, 5.0F).sound(SoundType.STONE).requiresCorrectToolForDrops()));
    public static final Block CALLISTO_ROCK = BLOCKS.registerWithItem(Constant.Block.CALLISTO_ROCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_GRAY).instrument(NoteBlockInstrument.BASEDRUM).strength(3.0F, 6.0F).sound(SoundType.BASALT).requiresCorrectToolForDrops()));
    public static final Block CALLISTO_VALHALLA_BRECCIA = BLOCKS.registerWithItem(Constant.Block.CALLISTO_VALHALLA_BRECCIA, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).instrument(NoteBlockInstrument.BASEDRUM).strength(3.4F, 6.5F).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
    public static final Block CALLISTO_IRON_ORE = BLOCKS.registerWithItem(Constant.Block.CALLISTO_IRON_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(CALLISTO_ROCK, 3.8F, 4.5F)));
    public static final Block CALLISTO_ALUMINUM_ORE = BLOCKS.registerWithItem(Constant.Block.CALLISTO_ALUMINUM_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(CALLISTO_ROCK, 3.8F, 4.5F)));
    public static final Block CALLISTO_NIOBIUM_ORE = BLOCKS.registerWithItem(Constant.Block.CALLISTO_NIOBIUM_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(CALLISTO_ROCK, 4.2F, 5.0F)));
    // PHASE 4 OUTER MOONS: TITAN, ENCELADUS, TITANIA, OBERON, TRITON
    public static final Block TITAN_THOLIN_SAND = BLOCKS.registerWithItem(Constant.Block.TITAN_THOLIN_SAND, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(0.6F).sound(SoundType.SAND)));
    public static final Block TITAN_HYDROCARBON_CRUST = BLOCKS.registerWithItem(Constant.Block.TITAN_HYDROCARBON_CRUST, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).instrument(NoteBlockInstrument.BASEDRUM).strength(1.8F, 4.5F).sound(SoundType.BASALT).requiresCorrectToolForDrops()));
    public static final Block TITAN_WATER_ICE_ROCK = BLOCKS.registerWithItem(Constant.Block.TITAN_WATER_ICE_ROCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BROWN).instrument(NoteBlockInstrument.BASEDRUM).strength(2.5F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops()));
    public static final Block TITAN_MAGNESIUM_ORE = BLOCKS.registerWithItem(Constant.Block.TITAN_MAGNESIUM_ORE, new DropExperienceBlock(UniformInt.of(1, 4), oreSettings(TITAN_WATER_ICE_ROCK, 3.8F, 5.5F)));
    public static final Block TITAN_IRON_ORE = BLOCKS.registerWithItem(Constant.Block.TITAN_IRON_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(TITAN_WATER_ICE_ROCK, 3.2F, 5.0F)));
    public static final Block TITAN_SILICON_ORE = BLOCKS.registerWithItem(Constant.Block.TITAN_SILICON_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(TITAN_WATER_ICE_ROCK, 3.2F, 5.0F)));

    public static final Block ENCELADUS_ICE_CRUST = BLOCKS.registerWithItem(Constant.Block.ENCELADUS_ICE_CRUST, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.ICE).instrument(NoteBlockInstrument.CHIME).strength(2.0F, 5.0F).friction(0.92F).sound(SoundType.GLASS).requiresCorrectToolForDrops()));
    public static final Block ENCELADUS_TIGER_STRIPE_ICE = BLOCKS.registerWithItem(Constant.Block.ENCELADUS_TIGER_STRIPE_ICE, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).instrument(NoteBlockInstrument.CHIME).strength(2.4F, 5.5F).friction(0.90F).lightLevel(s -> 3).sound(SoundType.GLASS).requiresCorrectToolForDrops()));
    public static final Block ENCELADUS_SEABED_ROCK = BLOCKS.registerWithItem(Constant.Block.ENCELADUS_SEABED_ROCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).instrument(NoteBlockInstrument.BASEDRUM).strength(3.4F, 6.5F).sound(SoundType.BASALT).requiresCorrectToolForDrops()));
    public static final Block ENCELADUS_MAGNESIUM_ORE = BLOCKS.registerWithItem(Constant.Block.ENCELADUS_MAGNESIUM_ORE, new DropExperienceBlock(UniformInt.of(1, 4), oreSettings(ENCELADUS_ICE_CRUST, 3.8F, 5.5F)));
    public static final Block ENCELADUS_NIOBIUM_ORE = BLOCKS.registerWithItem(Constant.Block.ENCELADUS_NIOBIUM_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(ENCELADUS_ICE_CRUST, 3.6F, 5.0F)));

    public static final Block TITANIA_ICE_SILICATE = BLOCKS.registerWithItem(Constant.Block.TITANIA_ICE_SILICATE, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).instrument(NoteBlockInstrument.BASEDRUM).strength(2.8F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops()));
    public static final Block TITANIA_FROST_CRUST = BLOCKS.registerWithItem(Constant.Block.TITANIA_FROST_CRUST, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(1.2F, 3.5F).sound(SoundType.PACKED_MUD).requiresCorrectToolForDrops()));
    public static final Block TITANIA_CHASM_SLATE = BLOCKS.registerWithItem(Constant.Block.TITANIA_CHASM_SLATE, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).instrument(NoteBlockInstrument.BASEDRUM).strength(3.6F, 7.0F).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
    public static final Block TITANIA_URANIUM_ORE = BLOCKS.registerWithItem(Constant.Block.TITANIA_URANIUM_ORE, new DropExperienceBlock(UniformInt.of(2, 6), oreSettings(TITANIA_ICE_SILICATE, 4.6F, 6.0F).lightLevel(s -> 4)));
    public static final Block TITANIA_LONSDALEITE_ORE = BLOCKS.registerWithItem(Constant.Block.TITANIA_LONSDALEITE_ORE, new DropExperienceBlock(UniformInt.of(3, 7), oreSettings(TITANIA_ICE_SILICATE, 5.0F, 6.5F).lightLevel(s -> 3)));
    public static final Block TITANIA_TITANIUM_ORE = BLOCKS.registerWithItem(Constant.Block.TITANIA_TITANIUM_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(TITANIA_ICE_SILICATE, 4.0F, 5.5F)));

    public static final Block OBERON_DARK_ROCK = BLOCKS.registerWithItem(Constant.Block.OBERON_DARK_ROCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).instrument(NoteBlockInstrument.BASEDRUM).strength(3.2F, 6.5F).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
    public static final Block OBERON_REDDISH_REGOLITH = BLOCKS.registerWithItem(Constant.Block.OBERON_REDDISH_REGOLITH, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_RED).strength(1.4F, 3.5F).sound(SoundType.GRAVEL).requiresCorrectToolForDrops()));
    public static final Block OBERON_IMPACT_BRECCIA = BLOCKS.registerWithItem(Constant.Block.OBERON_IMPACT_BRECCIA, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).instrument(NoteBlockInstrument.BASEDRUM).strength(3.6F, 7.0F).sound(SoundType.BASALT).requiresCorrectToolForDrops()));
    public static final Block OBERON_URANIUM_ORE = BLOCKS.registerWithItem(Constant.Block.OBERON_URANIUM_ORE, new DropExperienceBlock(UniformInt.of(2, 6), oreSettings(OBERON_DARK_ROCK, 4.8F, 6.0F).lightLevel(s -> 4)));
    public static final Block OBERON_NIOBIUM_ORE = BLOCKS.registerWithItem(Constant.Block.OBERON_NIOBIUM_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(OBERON_DARK_ROCK, 4.0F, 5.5F)));

    public static final Block TRITON_NITROGEN_ICE = BLOCKS.registerWithItem(Constant.Block.TRITON_NITROGEN_ICE, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).instrument(NoteBlockInstrument.CHIME).strength(2.2F, 5.5F).friction(0.90F).sound(SoundType.GLASS).requiresCorrectToolForDrops()));
    public static final Block TRITON_CANTALOUPE_CRUST = BLOCKS.registerWithItem(Constant.Block.TRITON_CANTALOUPE_CRUST, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_PINK).instrument(NoteBlockInstrument.BASEDRUM).strength(2.6F, 6.0F).sound(SoundType.CALCITE).requiresCorrectToolForDrops()));
    public static final Block TRITON_CRYO_BASALT = BLOCKS.registerWithItem(Constant.Block.TRITON_CRYO_BASALT, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).instrument(NoteBlockInstrument.BASEDRUM).strength(3.8F, 7.5F).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
    public static final Block TRITON_SUPERIONIC_ORE = BLOCKS.registerWithItem(Constant.Block.TRITON_SUPERIONIC_ORE, new DropExperienceBlock(UniformInt.of(3, 7), oreSettings(TRITON_NITROGEN_ICE, 4.8F, 6.5F).lightLevel(s -> 5)));
    public static final Block TRITON_XENON_CLATHRATE_ORE = BLOCKS.registerWithItem(Constant.Block.TRITON_XENON_CLATHRATE_ORE, new DropExperienceBlock(UniformInt.of(2, 5), oreSettings(TRITON_NITROGEN_ICE, 4.4F, 6.0F).lightLevel(s -> 3)));

    // ORES
    public static final Block SILICON_ORE = BLOCKS.registerWithItem(Constant.Block.SILICON_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(Blocks.STONE, 3.0F, 3.0F)));
    public static final Block DEEPSLATE_SILICON_ORE = BLOCKS.registerWithItem(Constant.Block.DEEPSLATE_SILICON_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(Blocks.DEEPSLATE, 4.5F, 3.0F)));
    public static final Block TIN_ORE = BLOCKS.registerWithItem(Constant.Block.TIN_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(Blocks.STONE, 3.0F, 3.0F)));
    public static final Block DEEPSLATE_TIN_ORE = BLOCKS.registerWithItem(Constant.Block.DEEPSLATE_TIN_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(Blocks.DEEPSLATE, 4.5F, 3.0F)));
    public static final Block ALUMINUM_ORE = BLOCKS.registerWithItem(Constant.Block.ALUMINUM_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(Blocks.STONE, 3.0F, 3.0F)));
    public static final Block DEEPSLATE_ALUMINUM_ORE = BLOCKS.registerWithItem(Constant.Block.DEEPSLATE_ALUMINUM_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(Blocks.DEEPSLATE, 3.5F, 3.0F)));
    public static final Block NIOBIUM_ORE = BLOCKS.registerWithItem(Constant.Block.NIOBIUM_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(Blocks.STONE, 3.5F, 3.5F)));
    public static final Block DEEPSLATE_NIOBIUM_ORE = BLOCKS.registerWithItem(Constant.Block.DEEPSLATE_NIOBIUM_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(Blocks.DEEPSLATE, 5.0F, 4.0F)));

    public static final Block MOON_COPPER_ORE = BLOCKS.registerWithItem(Constant.Block.MOON_COPPER_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(MOON_ROCK, 3.0F, 5.0F)));
    public static final Block LUNASLATE_COPPER_ORE = BLOCKS.registerWithItem(Constant.Block.LUNASLATE_COPPER_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(LUNASLATE, 5.0F, 5.0F)));
    public static final Block MOON_TIN_ORE = BLOCKS.registerWithItem(Constant.Block.MOON_TIN_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(MOON_ROCK, 3.0F, 5.0F)));
    public static final Block LUNASLATE_TIN_ORE = BLOCKS.registerWithItem(Constant.Block.LUNASLATE_TIN_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(LUNASLATE, 5.0F, 5.0F)));
    public static final Block MOON_ALUMINUM_ORE = BLOCKS.registerWithItem(Constant.Block.MOON_ALUMINUM_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(MOON_ROCK, 3.0F, 5.0F)));
    public static final Block MOON_SILICON_ORE = BLOCKS.registerWithItem(Constant.Block.MOON_SILICON_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(MOON_ROCK, 3.2F, 5.0F)));
    public static final Block MOON_ILMENITE_ORE = BLOCKS.registerWithItem(Constant.Block.MOON_ILMENITE_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(MOON_BASALT, 4.0F, 6.0F)));
    public static final Block MOON_NIOBIUM_ORE = BLOCKS.registerWithItem(Constant.Block.MOON_NIOBIUM_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(MOON_ROCK, 3.5F, 5.0F)));
    public static final Block MOON_GOLD_ORE = BLOCKS.registerWithItem(Constant.Block.MOON_GOLD_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(MOON_ROCK, 3.5F, 5.0F)));
    public static final Block MOON_REDSTONE_ORE = BLOCKS.registerWithItem(Constant.Block.MOON_REDSTONE_ORE, new DropExperienceBlock(UniformInt.of(1, 5), oreSettings(MOON_ROCK, 3.0F, 5.0F)));
    public static final Block MOON_IRON_ORE = BLOCKS.registerWithItem(Constant.Block.MOON_IRON_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(MOON_ROCK, 3.0F, 5.0F)));
    public static final Block MOON_CHEESE_ORE = BLOCKS.registerWithItem(Constant.Block.MOON_CHEESE_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(MOON_ROCK, 3.0F, 5.0F)));
    public static final Block LUNAR_SAPPHIRE_ORE = BLOCKS.registerWithItem(Constant.Block.LUNAR_SAPPHIRE_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(MOON_ROCK, 3.0F, 5.0F)));
    public static final Block FALLEN_METEOR = BLOCKS.registerWithItem(Constant.Block.FALLEN_METEOR, new FallenMeteorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).instrument(NoteBlockInstrument.BASEDRUM).strength(2.0F, 6.0F).randomTicks().noOcclusion().sound(SoundType.BASALT).requiresCorrectToolForDrops()));

    public static final Block MARS_IRON_ORE = BLOCKS.registerWithItem(Constant.Block.MARS_IRON_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(MARS_STONE, 3.5F, 3.0F)));
    public static final Block MARS_COPPER_ORE = BLOCKS.registerWithItem(Constant.Block.MARS_COPPER_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(MARS_STONE, 5.0F, 5.0F)));
    public static final Block MARS_TIN_ORE = BLOCKS.registerWithItem(Constant.Block.MARS_TIN_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(MARS_STONE, 5.0F, 5.0F)));
    public static final Block MARS_SILICON_ORE = BLOCKS.registerWithItem(Constant.Block.MARS_SILICON_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(MARS_STONE, 3.5F, 4.0F)));
    public static final Block MARS_ALUMINUM_ORE = BLOCKS.registerWithItem(Constant.Block.MARS_ALUMINUM_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(MARS_STONE, 3.5F, 4.0F)));
    public static final Block MARS_NIOBIUM_ORE = BLOCKS.registerWithItem(Constant.Block.MARS_NIOBIUM_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(MARS_STONE, 4.0F, 4.5F)));
    public static final Block MARS_GOLD_ORE = BLOCKS.registerWithItem(Constant.Block.MARS_GOLD_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(MARS_STONE, 3.5F, 4.0F)));
    public static final Block MARS_REDSTONE_ORE = BLOCKS.registerWithItem(Constant.Block.MARS_REDSTONE_ORE, new DropExperienceBlock(UniformInt.of(1, 5), oreSettings(MARS_STONE, 3.5F, 4.0F)));
    public static final Block MARS_TITANIUM_ORE = BLOCKS.registerWithItem(Constant.Block.MARS_TITANIUM_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(MARS_STONE, 4.5F, 5.0F)));
    public static final Block MARS_GRAPHITE_ORE = BLOCKS.registerWithItem(Constant.Block.MARS_GRAPHITE_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(MARS_STONE, 3.0F, 3.5F)));
    public static final Block DESH_ORE = BLOCKS.registerWithItem(Constant.Block.DESH_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(MARS_STONE, 3.0F, 5.0F)));

    public static final Block ASTEROID_IRON_ORE = BLOCKS.registerWithItem(Constant.Block.ASTEROID_IRON_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(ASTEROID_ROCK, 3.5F, 3.0F)));
    public static final Block ASTEROID_ALUMINUM_ORE = BLOCKS.registerWithItem(Constant.Block.ASTEROID_ALUMINUM_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(ASTEROID_ROCK, 3.5F, 3.0F)));
    public static final Block ILMENITE_ORE = BLOCKS.registerWithItem(Constant.Block.ILMENITE_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(ASTEROID_ROCK, 3.0F, 5.0F)));
    public static final Block ASTEROID_SILICON_ORE = BLOCKS.registerWithItem(Constant.Block.ASTEROID_SILICON_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(ASTEROID_ROCK, 3.5F, 3.0F)));
    public static final Block ASTEROID_NIOBIUM_ORE = BLOCKS.registerWithItem(Constant.Block.ASTEROID_NIOBIUM_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(ASTEROID_ROCK, 4.0F, 4.5F)));
    public static final Block ASTEROID_GOLD_ORE = BLOCKS.registerWithItem(Constant.Block.ASTEROID_GOLD_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(ASTEROID_ROCK, 3.5F, 4.0F)));
    public static final Block ASTEROID_GRAPHITE_ORE = BLOCKS.registerWithItem(Constant.Block.ASTEROID_GRAPHITE_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(ASTEROID_ROCK, 3.0F, 3.5F)));
    public static final Block ASTEROID_COPPER_ORE = BLOCKS.registerWithItem(Constant.Block.ASTEROID_COPPER_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(ASTEROID_ROCK, 3.5F, 3.5F)));
    public static final Block ASTEROID_REDSTONE_ORE = BLOCKS.registerWithItem(Constant.Block.ASTEROID_REDSTONE_ORE, new DropExperienceBlock(UniformInt.of(1, 5), oreSettings(ASTEROID_ROCK, 3.5F, 3.5F)));

    public static final Block VENUS_COPPER_ORE = BLOCKS.registerWithItem(Constant.Block.VENUS_COPPER_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(SOFT_VENUS_ROCK, 5.0F, 5.0F)));
    public static final Block VENUS_TIN_ORE = BLOCKS.registerWithItem(Constant.Block.VENUS_TIN_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(SOFT_VENUS_ROCK, 5.0F, 5.0F)));
    public static final Block VENUS_ALUMINUM_ORE = BLOCKS.registerWithItem(Constant.Block.VENUS_ALUMINUM_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(SOFT_VENUS_ROCK, 3.5F, 3.0F)));
    public static final Block VENUS_IRON_ORE = BLOCKS.registerWithItem(Constant.Block.VENUS_IRON_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(SOFT_VENUS_ROCK, 3.5F, 3.5F)));
    public static final Block VENUS_NIOBIUM_ORE = BLOCKS.registerWithItem(Constant.Block.VENUS_NIOBIUM_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(HARD_VENUS_ROCK, 4.0F, 4.5F)));
    public static final Block VENUS_GOLD_ORE = BLOCKS.registerWithItem(Constant.Block.VENUS_GOLD_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(SOFT_VENUS_ROCK, 3.5F, 4.0F)));
    public static final Block VENUS_REDSTONE_ORE = BLOCKS.registerWithItem(Constant.Block.VENUS_REDSTONE_ORE, new DropExperienceBlock(UniformInt.of(1, 5), oreSettings(SOFT_VENUS_ROCK, 3.5F, 4.0F)));
    public static final Block VENUS_SILICON_ORE = BLOCKS.registerWithItem(Constant.Block.VENUS_SILICON_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(SOFT_VENUS_ROCK, 3.5F, 4.0F)));
    public static final Block VENUS_TITANIUM_ORE = BLOCKS.registerWithItem(Constant.Block.VENUS_TITANIUM_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(HARD_VENUS_ROCK, 4.5F, 5.0F)));
    public static final Block GALENA_ORE = BLOCKS.registerWithItem(Constant.Block.GALENA_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(HARD_VENUS_ROCK, 3.0F, 5.0F)));
    public static final Block SOLAR_ORE = BLOCKS.registerWithItem(Constant.Block.SOLAR_ORE, new DropExperienceBlock(ConstantInt.of(0), oreSettings(SOFT_VENUS_ROCK, 3.0F, 5.0F)));
    public static final Block BUDDING_OLIVINE = BLOCKS.registerWithItem(Constant.Block.BUDDING_OLIVINE, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GREEN).strength(1.5F, 1.5F).sound(SoundType.AMETHYST).requiresCorrectToolForDrops()));
    public static final Block OLIVINE_CLUSTER = BLOCKS.registerWithItem(Constant.Block.OLIVINE_CLUSTER, new OlivineClusterBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_CLUSTER).mapColor(MapColor.COLOR_LIGHT_GREEN)));
    public static final Block OLIVINE_BASALT = BLOCKS.registerWithItem(Constant.Block.OLIVINE_BASALT, new Block(BlockBehaviour.Properties.ofFullCopy(MOON_BASALT).strength(3.5F, 6.0F)));
    public static final Block RICH_OLIVINE_BASALT = BLOCKS.registerWithItem(Constant.Block.RICH_OLIVINE_BASALT, new Block(BlockBehaviour.Properties.ofFullCopy(OLIVINE_BASALT)));

    // COMPACT MINERAL BLOCKS
    public static final Block SILICON_BLOCK = BLOCKS.registerWithItem(Constant.Block.SILICON_BLOCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BLUE).strength(5.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final Block METEORIC_IRON_BLOCK = BLOCKS.registerWithItem(Constant.Block.METEORIC_IRON_BLOCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.RAW_IRON).strength(5.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final Block DESH_BLOCK = BLOCKS.registerWithItem(Constant.Block.DESH_BLOCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(5.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final Block ALUMINUM_BLOCK = BLOCKS.registerWithItem(Constant.Block.ALUMINUM_BLOCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(5.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final Block TIN_BLOCK = BLOCKS.registerWithItem(Constant.Block.TIN_BLOCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.GLOW_LICHEN).strength(5.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final Block TITANIUM_BLOCK = BLOCKS.registerWithItem(Constant.Block.TITANIUM_BLOCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.CLAY).strength(5.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final Block LEAD_BLOCK = BLOCKS.registerWithItem(Constant.Block.LEAD_BLOCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BLUE).strength(5.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final Block NIOBIUM_BLOCK = BLOCKS.registerWithItem(Constant.Block.NIOBIUM_BLOCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_CYAN).strength(5.5F, 7.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final Block FERRONIOBIUM_BLOCK = BLOCKS.registerWithItem(Constant.Block.FERRONIOBIUM_BLOCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).strength(5.5F, 7.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final Block PALLADIUM_BLOCK = BLOCKS.registerWithItem(Constant.Block.PALLADIUM_BLOCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(6.0F, 8.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final Block MAGNESIUM_BLOCK = BLOCKS.registerWithItem(Constant.Block.MAGNESIUM_BLOCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(4.5F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final Block URANIUM_BLOCK = BLOCKS.registerWithItem(Constant.Block.URANIUM_BLOCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GREEN).strength(6.0F, 8.0F).sound(SoundType.METAL).lightLevel(s -> 5).requiresCorrectToolForDrops()));
    public static final Block LONSDALEITE_BLOCK = BLOCKS.registerWithItem(Constant.Block.LONSDALEITE_BLOCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.DIAMOND).strength(8.0F, 12.0F).sound(SoundType.AMETHYST).lightLevel(s -> 4).requiresCorrectToolForDrops()));
    public static final Block LUNAR_SAPPHIRE_BLOCK = BLOCKS.registerWithItem(Constant.Block.LUNAR_SAPPHIRE_BLOCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).strength(5.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops()));
    public static final Block OLIVINE_BLOCK = BLOCKS.registerWithItem(Constant.Block.OLIVINE_BLOCK, new RotatedPillarBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GREEN).strength(1.5F, 1.5F).sound(SoundType.AMETHYST).requiresCorrectToolForDrops()));
    public static final Block RAW_METEORIC_IRON_BLOCK = BLOCKS.registerWithItem(Constant.Block.RAW_METEORIC_IRON_BLOCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).strength(5.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops()));
    public static final Block RAW_DESH_BLOCK = BLOCKS.registerWithItem(Constant.Block.RAW_DESH_BLOCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(5.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops()));
    public static final Block RAW_ALUMINUM_BLOCK = BLOCKS.registerWithItem(Constant.Block.RAW_ALUMINUM_BLOCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).strength(5.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops()));
    public static final Block RAW_TIN_BLOCK = BLOCKS.registerWithItem(Constant.Block.RAW_TIN_BLOCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.GLOW_LICHEN).strength(5.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops()));
    public static final Block RAW_TITANIUM_BLOCK = BLOCKS.registerWithItem(Constant.Block.RAW_TITANIUM_BLOCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.CLAY).strength(5.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops()));
    public static final Block RAW_LEAD_BLOCK = BLOCKS.registerWithItem(Constant.Block.RAW_LEAD_BLOCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BLUE).strength(5.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops()));
    public static final Block RAW_NIOBIUM_BLOCK = BLOCKS.registerWithItem(Constant.Block.RAW_NIOBIUM_BLOCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(5.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops()));
    public static final Block RAW_PALLADIUM_BLOCK = BLOCKS.registerWithItem(Constant.Block.RAW_PALLADIUM_BLOCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(5.5F, 7.0F).sound(SoundType.STONE).requiresCorrectToolForDrops()));
    public static final Block RAW_MAGNESIUM_BLOCK = BLOCKS.registerWithItem(Constant.Block.RAW_MAGNESIUM_BLOCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(4.5F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops()));
    public static final Block RAW_URANIUM_BLOCK = BLOCKS.registerWithItem(Constant.Block.RAW_URANIUM_BLOCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GREEN).strength(5.5F, 7.0F).sound(SoundType.STONE).lightLevel(s -> 4).requiresCorrectToolForDrops()));

    // CHEESE BLOCKS
    public static final Block MOON_CHEESE_BLOCK = BLOCKS.registerWithItem(Constant.Block.MOON_CHEESE_BLOCK, new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(0.5F).sound(SoundType.WOOL)));
    public static final Block MOON_CHEESE_LOG = BLOCKS.registerWithItem(Constant.Block.MOON_CHEESE_LOG, new RotatedPillarBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(0.5F).sound(SoundType.WOOL)));
    public static final Block MOON_CHEESE_LEAVES = BLOCKS.registerWithItem(Constant.Block.MOON_CHEESE_LEAVES, new LeavesBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(0.2F).randomTicks().sound(SoundType.GRASS).noOcclusion().isSuffocating(GCBlocks::never).isViewBlocking(GCBlocks::never).ignitedByLava().pushReaction(PushReaction.DESTROY).isRedstoneConductor(GCBlocks::never)));

    public static final Block MOON_CHEESE_WHEEL = BLOCKS.register(Constant.Block.MOON_CHEESE_WHEEL, new MoonCheeseWheel(BlockBehaviour.Properties.of().forceSolidOn().strength(0.5F).sound(SoundType.WOOL).pushReaction(PushReaction.DESTROY)));
    public static final Block CANDLE_MOON_CHEESE_WHEEL = BLOCKS.register(Constant.Block.CANDLE_MOON_CHEESE_WHEEL, new CandleMoonCheeseWheel(Blocks.CANDLE, BlockBehaviour.Properties.ofFullCopy(MOON_CHEESE_WHEEL).lightLevel(litBlockEmission(3))));
    public static final Block WHITE_CANDLE_MOON_CHEESE_WHEEL = BLOCKS.register(Constant.Block.WHITE_CANDLE_MOON_CHEESE_WHEEL, new CandleMoonCheeseWheel(Blocks.WHITE_CANDLE, BlockBehaviour.Properties.ofFullCopy(CANDLE_MOON_CHEESE_WHEEL)));
    public static final Block ORANGE_CANDLE_MOON_CHEESE_WHEEL = BLOCKS.register(Constant.Block.ORANGE_CANDLE_MOON_CHEESE_WHEEL, new CandleMoonCheeseWheel(Blocks.ORANGE_CANDLE, BlockBehaviour.Properties.ofFullCopy(CANDLE_MOON_CHEESE_WHEEL)));
    public static final Block MAGENTA_CANDLE_MOON_CHEESE_WHEEL = BLOCKS.register(Constant.Block.MAGENTA_CANDLE_MOON_CHEESE_WHEEL, new CandleMoonCheeseWheel(Blocks.MAGENTA_CANDLE, BlockBehaviour.Properties.ofFullCopy(CANDLE_MOON_CHEESE_WHEEL)));
    public static final Block LIGHT_BLUE_CANDLE_MOON_CHEESE_WHEEL = BLOCKS.register(Constant.Block.LIGHT_BLUE_CANDLE_MOON_CHEESE_WHEEL, new CandleMoonCheeseWheel(Blocks.LIGHT_BLUE_CANDLE, BlockBehaviour.Properties.ofFullCopy(CANDLE_MOON_CHEESE_WHEEL)));
    public static final Block YELLOW_CANDLE_MOON_CHEESE_WHEEL = BLOCKS.register(Constant.Block.YELLOW_CANDLE_MOON_CHEESE_WHEEL, new CandleMoonCheeseWheel(Blocks.YELLOW_CANDLE, BlockBehaviour.Properties.ofFullCopy(CANDLE_MOON_CHEESE_WHEEL)));
    public static final Block LIME_CANDLE_MOON_CHEESE_WHEEL = BLOCKS.register(Constant.Block.LIME_CANDLE_MOON_CHEESE_WHEEL, new CandleMoonCheeseWheel(Blocks.LIME_CANDLE, BlockBehaviour.Properties.ofFullCopy(CANDLE_MOON_CHEESE_WHEEL)));
    public static final Block PINK_CANDLE_MOON_CHEESE_WHEEL = BLOCKS.register(Constant.Block.PINK_CANDLE_MOON_CHEESE_WHEEL, new CandleMoonCheeseWheel(Blocks.PINK_CANDLE, BlockBehaviour.Properties.ofFullCopy(CANDLE_MOON_CHEESE_WHEEL)));
    public static final Block GRAY_CANDLE_MOON_CHEESE_WHEEL = BLOCKS.register(Constant.Block.GRAY_CANDLE_MOON_CHEESE_WHEEL, new CandleMoonCheeseWheel(Blocks.GRAY_CANDLE, BlockBehaviour.Properties.ofFullCopy(CANDLE_MOON_CHEESE_WHEEL)));
    public static final Block LIGHT_GRAY_CANDLE_MOON_CHEESE_WHEEL = BLOCKS.register(Constant.Block.LIGHT_GRAY_CANDLE_MOON_CHEESE_WHEEL, new CandleMoonCheeseWheel(Blocks.LIGHT_GRAY_CANDLE, BlockBehaviour.Properties.ofFullCopy(CANDLE_MOON_CHEESE_WHEEL)));
    public static final Block CYAN_CANDLE_MOON_CHEESE_WHEEL = BLOCKS.register(Constant.Block.CYAN_CANDLE_MOON_CHEESE_WHEEL, new CandleMoonCheeseWheel(Blocks.CYAN_CANDLE, BlockBehaviour.Properties.ofFullCopy(CANDLE_MOON_CHEESE_WHEEL)));
    public static final Block PURPLE_CANDLE_MOON_CHEESE_WHEEL = BLOCKS.register(Constant.Block.PURPLE_CANDLE_MOON_CHEESE_WHEEL, new CandleMoonCheeseWheel(Blocks.PURPLE_CANDLE, BlockBehaviour.Properties.ofFullCopy(CANDLE_MOON_CHEESE_WHEEL)));
    public static final Block BLUE_CANDLE_MOON_CHEESE_WHEEL = BLOCKS.register(Constant.Block.BLUE_CANDLE_MOON_CHEESE_WHEEL, new CandleMoonCheeseWheel(Blocks.BLUE_CANDLE, BlockBehaviour.Properties.ofFullCopy(CANDLE_MOON_CHEESE_WHEEL)));
    public static final Block BROWN_CANDLE_MOON_CHEESE_WHEEL = BLOCKS.register(Constant.Block.BROWN_CANDLE_MOON_CHEESE_WHEEL, new CandleMoonCheeseWheel(Blocks.BROWN_CANDLE, BlockBehaviour.Properties.ofFullCopy(CANDLE_MOON_CHEESE_WHEEL)));
    public static final Block GREEN_CANDLE_MOON_CHEESE_WHEEL = BLOCKS.register(Constant.Block.GREEN_CANDLE_MOON_CHEESE_WHEEL, new CandleMoonCheeseWheel(Blocks.GREEN_CANDLE, BlockBehaviour.Properties.ofFullCopy(CANDLE_MOON_CHEESE_WHEEL)));
    public static final Block RED_CANDLE_MOON_CHEESE_WHEEL = BLOCKS.register(Constant.Block.RED_CANDLE_MOON_CHEESE_WHEEL, new CandleMoonCheeseWheel(Blocks.RED_CANDLE, BlockBehaviour.Properties.ofFullCopy(CANDLE_MOON_CHEESE_WHEEL)));
    public static final Block BLACK_CANDLE_MOON_CHEESE_WHEEL = BLOCKS.register(Constant.Block.BLACK_CANDLE_MOON_CHEESE_WHEEL, new CandleMoonCheeseWheel(Blocks.BLACK_CANDLE, BlockBehaviour.Properties.ofFullCopy(CANDLE_MOON_CHEESE_WHEEL)));

    // MOON VILLAGER SPECIAL
    public static final Block LUNAR_CARTOGRAPHY_TABLE = BLOCKS.registerWithItem(Constant.Block.LUNAR_CARTOGRAPHY_TABLE, new LunarCartographyTableBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).ignitedByLava().instrument(NoteBlockInstrument.BASS).strength(2.5F).sound(SoundType.WOOD)));

    public static final Block METEORIC_IRON_DOOR = BLOCKS.registerWithItem(Constant.Block.METEORIC_IRON_DOOR, new DoorBlock(BlockSetType.IRON, BlockBehaviour.Properties.of().strength(5.0F, 6.0F).noOcclusion().sound(SoundType.METAL).requiresCorrectToolForDrops()));

    // SPECIAL
    public static final Block ROCKET_LAUNCH_PAD = BLOCKS.registerWithItem(Constant.Block.ROCKET_LAUNCH_PAD, new LaunchPadBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).instrument(NoteBlockInstrument.BASEDRUM).strength(1.5F, 10.0F).requiresCorrectToolForDrops()));
    public static final Block REINFORCED_LAUNCH_PAD = BLOCKS.registerWithItem(Constant.Block.REINFORCED_LAUNCH_PAD, new ReinforcedLaunchPadBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).instrument(NoteBlockInstrument.BASEDRUM).strength(4.0F, 12.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
    public static final Block GANTRY_TRUSS = BLOCKS.registerWithItem(Constant.Block.GANTRY_TRUSS, new GantryTrussBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 8.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
    public static final Block GANTRY_CRANE_RAIL = BLOCKS.registerWithItem(Constant.Block.GANTRY_CRANE_RAIL, new GantryCraneRailBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 8.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
    public static final Block PLATFORM_UPGRADE_SOCKET = BLOCKS.registerWithItem(Constant.Block.PLATFORM_UPGRADE_SOCKET, new PlatformUpgradeSocketBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.5F, 8.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
    public static final Block HANGAR_TERMINAL = BLOCKS.registerWithItem(Constant.Block.HANGAR_TERMINAL, new HangarTerminalBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(4.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
    public static final Block VEHICLE_PART_FABRICATOR = BLOCKS.registerWithItem("vehicle_part_fabricator", new VehiclePartFabricatorBlock(dev.galacticraft.api.vehicle.VehicleBenchCategory.UNIVERSAL, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(4.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final Block CHASSIS_BENCH = BLOCKS.registerWithItem("chassis_bench", new VehiclePartFabricatorBlock(dev.galacticraft.api.vehicle.VehicleBenchCategory.CHASSIS, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(4.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
    public static final Block ELECTRIC_MOTOR_BENCH = BLOCKS.registerWithItem("electric_motor_bench", new VehiclePartFabricatorBlock(dev.galacticraft.api.vehicle.VehicleBenchCategory.POWERPLANT, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(4.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
    public static final Block WHEEL_LOCOMOTION_BENCH = BLOCKS.registerWithItem("wheel_locomotion_bench", new VehiclePartFabricatorBlock(dev.galacticraft.api.vehicle.VehicleBenchCategory.LOCOMOTION, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(4.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
    public static final Block VEHICLE_ACCESSORIES_BENCH = BLOCKS.registerWithItem("vehicle_accessories_bench", new VehiclePartFabricatorBlock(dev.galacticraft.api.vehicle.VehicleBenchCategory.ACCESSORIES, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(4.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
    public static final Block ASTRO_MINER_BASE = BLOCKS.registerWithItem("astro_miner_base", new AstroMinerBaseBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(4.5F, 12.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
    public static final Block ASTRO_MINER_BASE_PART = BLOCKS.register("astro_miner_base_part", new AstroMinerBasePartBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(4.5F, 12.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion().noLootTable()));
    public static final Block PLATFORM_PROXY = BLOCKS.register(Constant.Block.PLATFORM_PROXY, new PlatformProxyBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F, 6.0F).sound(SoundType.METAL).noOcclusion().noLootTable().dynamicShape().lightLevel(state -> state.getValue(PlatformProxyBlock.LIGHT_LEVEL)).pushReaction(PushReaction.BLOCK)));
    public static final Block INDUSTRIAL_MULTIBLOCK_PROXY = BLOCKS.register(Constant.Block.INDUSTRIAL_MULTIBLOCK_PROXY, new dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockProxyBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 8.0F).sound(SoundType.METAL).noOcclusion().noLootTable().dynamicShape().pushReaction(PushReaction.BLOCK)));

    // IE-style Industrial Multiblock Cores (5 universal categories across all difficulties)
    public static final Block METALLURGY_CORE = BLOCKS.registerWithItem(Constant.Block.METALLURGY_CORE, new dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialCoreBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(4.0F, 9.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK), dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialCoreCategory.METALLURGY));
    public static final Block CHEMISTRY_CORE = BLOCKS.registerWithItem(Constant.Block.CHEMISTRY_CORE, new dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialCoreBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(4.0F, 9.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK), dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialCoreCategory.CHEMISTRY));
    public static final Block MACHINING_CORE = BLOCKS.registerWithItem(Constant.Block.MACHINING_CORE, new dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialCoreBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(4.0F, 9.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK), dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialCoreCategory.MACHINING));
    public static final Block PROPULSION_CORE = BLOCKS.registerWithItem(Constant.Block.PROPULSION_CORE, new dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialCoreBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(4.0F, 9.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK), dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialCoreCategory.PROPULSION));
    public static final Block SCIENCE_CORE = BLOCKS.registerWithItem(Constant.Block.SCIENCE_CORE, new dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialCoreBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(4.0F, 9.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK), dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialCoreCategory.SCIENCE));

    // IE-style Shared Industrial Multiblock Structural & I/O Port Blocks
    public static final Block AEROSPACE_CHASSIS = BLOCKS.registerWithItem(Constant.Block.AEROSPACE_CHASSIS, new dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialStructuralBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 8.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK), "tooltip.galacticraft.structural.chassis", false));
    public static final Block HEAVY_ENGINEERING_BLOCK = BLOCKS.registerWithItem(Constant.Block.HEAVY_ENGINEERING_BLOCK, new dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialStructuralBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(4.5F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK), "tooltip.galacticraft.structural.heavy_engineering", false));
    public static final Block UNIVERSAL_IO_PORT = BLOCKS.registerWithItem(Constant.Block.UNIVERSAL_IO_PORT, new dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialStructuralBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 8.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK), "tooltip.galacticraft.structural.universal_io", false));
    public static final Block ENERGY_IO_PORT = BLOCKS.registerWithItem(Constant.Block.ENERGY_IO_PORT, new dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialStructuralBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(3.5F, 8.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK), "tooltip.galacticraft.structural.energy_io", false));
    public static final Block FLUID_IO_PORT = BLOCKS.registerWithItem(Constant.Block.FLUID_IO_PORT, new dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialStructuralBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(3.5F, 8.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK), "tooltip.galacticraft.structural.fluid_io", false));
    public static final Block ITEM_IO_PORT = BLOCKS.registerWithItem(Constant.Block.ITEM_IO_PORT, new dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialStructuralBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(3.5F, 8.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK), "tooltip.galacticraft.structural.item_io", false));
    public static final Block REINFORCED_CHAMBER_GLASS = BLOCKS.registerWithItem(Constant.Block.REINFORCED_CHAMBER_GLASS, new dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialStructuralBlock(BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(3.0F, 8.0F).sound(SoundType.GLASS).requiresCorrectToolForDrops().noOcclusion().pushReaction(PushReaction.BLOCK), "tooltip.galacticraft.structural.chamber_glass", true));
    public static final Block ROCKET_PART_COMMAND = BLOCKS.register(Constant.Block.ROCKET_PART_COMMAND, new ModularRocketPartBlock(RocketPartCategory.COMMAND, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 9.0F).sound(SoundType.METAL).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK)));
    public static final Block ROCKET_PART_ENGINE = BLOCKS.register(Constant.Block.ROCKET_PART_ENGINE, new ModularRocketPartBlock(RocketPartCategory.ENGINE, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 9.0F).sound(SoundType.METAL).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK)));
    public static final Block ROCKET_PART_TANK = BLOCKS.register(Constant.Block.ROCKET_PART_TANK, new ModularRocketPartBlock(RocketPartCategory.TANK, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 9.0F).sound(SoundType.METAL).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK)));
    public static final Block ROCKET_PART_ADAPTER = BLOCKS.register(Constant.Block.ROCKET_PART_ADAPTER, new ModularRocketPartBlock(RocketPartCategory.ADAPTER, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 9.0F).sound(SoundType.METAL).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK)));
    public static final Block ROCKET_PART_PAYLOAD = BLOCKS.register(Constant.Block.ROCKET_PART_PAYLOAD, new ModularRocketPartBlock(RocketPartCategory.PAYLOAD, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 9.0F).sound(SoundType.METAL).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK)));
    public static final Block ROCKET_PART_UTILITY = BLOCKS.register(Constant.Block.ROCKET_PART_UTILITY, new ModularRocketPartBlock(RocketPartCategory.UTILITY, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 9.0F).sound(SoundType.METAL).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK)));
    public static final Block ROCKET_PART_BOUNDS = BLOCKS.register(Constant.Block.ROCKET_PART_BOUNDS, new RocketPartBoundsBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 9.0F).sound(SoundType.METAL).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK)));
    public static final Block SHORT_RANGE_TELEPAD = BLOCKS.registerWithItem(Constant.Block.SHORT_RANGE_TELEPAD, new ShortRangeTelepadBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
    public static final Block ROCKET_WORKBENCH = BLOCKS.registerWithItem(Constant.Block.ROCKET_WORKBENCH, new RocketWorkbench(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).instrument(NoteBlockInstrument.BASEDRUM).strength(1.5F, 6.0F).requiresCorrectToolForDrops()));
    public static final Block PARACHEST = BLOCKS.registerWithItem(Constant.Block.PARACHEST, new ParachestBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CHEST)));
    public static final Block CRASHED_PROBE = BLOCKS.registerWithItem(Constant.Block.CRASHED_PROBE_BLOCK, new CrashedProbeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).instrument(NoteBlockInstrument.BASEDRUM).strength(2.5F, 5.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
    public static final Block ALUMINUM_WIRE = BLOCKS.registerWithItem(Constant.Block.ALUMINUM_WIRE, new AluminumWireBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHITE_WOOL).forceSolidOn()));
    public static final Block HEAVY_ALUMINUM_WIRE = BLOCKS.registerWithItem(Constant.Block.HEAVY_ALUMINUM_WIRE, new HeavyAluminumWireBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHITE_WOOL).forceSolidOn()));
    public static final Block SEALABLE_ALUMINUM_WIRE = BLOCKS.registerWithItem(Constant.Block.SEALABLE_ALUMINUM_WIRE, new SealableAluminumWireBlock(BlockBehaviour.Properties.ofFullCopy(TIN_DECORATION.block())));
    public static final Block HEAVY_SEALABLE_ALUMINUM_WIRE = BLOCKS.registerWithItem(Constant.Block.HEAVY_SEALABLE_ALUMINUM_WIRE, new HeavySealableAluminumWireBlock(BlockBehaviour.Properties.ofFullCopy(TIN_DECORATION.block())));

    // GLASS FLUID PIPES
    public static final Block GLASS_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.GLASS_FLUID_PIPE, new GlassFluidPipeBlock(BlockBehaviour.Properties.of().instrument(NoteBlockInstrument.HAT).sound(SoundType.GLASS).requiresCorrectToolForDrops().forceSolidOn(), PipeColor.CLEAR));
    public static final Block WHITE_GLASS_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.WHITE_GLASS_FLUID_PIPE, new GlassFluidPipeBlock(GLASS_FLUID_PIPE.properties(), PipeColor.WHITE));
    public static final Block ORANGE_GLASS_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.ORANGE_GLASS_FLUID_PIPE, new GlassFluidPipeBlock(GLASS_FLUID_PIPE.properties(), PipeColor.ORANGE));
    public static final Block MAGENTA_GLASS_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.MAGENTA_GLASS_FLUID_PIPE, new GlassFluidPipeBlock(GLASS_FLUID_PIPE.properties(), PipeColor.MAGENTA));
    public static final Block LIGHT_BLUE_GLASS_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.LIGHT_BLUE_GLASS_FLUID_PIPE, new GlassFluidPipeBlock(GLASS_FLUID_PIPE.properties(), PipeColor.LIGHT_BLUE));
    public static final Block YELLOW_GLASS_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.YELLOW_GLASS_FLUID_PIPE, new GlassFluidPipeBlock(GLASS_FLUID_PIPE.properties(), PipeColor.YELLOW));
    public static final Block LIME_GLASS_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.LIME_GLASS_FLUID_PIPE, new GlassFluidPipeBlock(GLASS_FLUID_PIPE.properties(), PipeColor.LIME));
    public static final Block PINK_GLASS_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.PINK_GLASS_FLUID_PIPE, new GlassFluidPipeBlock(GLASS_FLUID_PIPE.properties(), PipeColor.PINK));
    public static final Block GRAY_GLASS_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.GRAY_GLASS_FLUID_PIPE, new GlassFluidPipeBlock(GLASS_FLUID_PIPE.properties(), PipeColor.GRAY));
    public static final Block LIGHT_GRAY_GLASS_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.LIGHT_GRAY_GLASS_FLUID_PIPE, new GlassFluidPipeBlock(GLASS_FLUID_PIPE.properties(), PipeColor.LIGHT_GRAY));
    public static final Block CYAN_GLASS_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.CYAN_GLASS_FLUID_PIPE, new GlassFluidPipeBlock(GLASS_FLUID_PIPE.properties(), PipeColor.CYAN));
    public static final Block PURPLE_GLASS_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.PURPLE_GLASS_FLUID_PIPE, new GlassFluidPipeBlock(GLASS_FLUID_PIPE.properties(), PipeColor.PURPLE));
    public static final Block BLUE_GLASS_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.BLUE_GLASS_FLUID_PIPE, new GlassFluidPipeBlock(GLASS_FLUID_PIPE.properties(), PipeColor.BLUE));
    public static final Block BROWN_GLASS_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.BROWN_GLASS_FLUID_PIPE, new GlassFluidPipeBlock(GLASS_FLUID_PIPE.properties(), PipeColor.BROWN));
    public static final Block GREEN_GLASS_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.GREEN_GLASS_FLUID_PIPE, new GlassFluidPipeBlock(GLASS_FLUID_PIPE.properties(), PipeColor.GREEN));
    public static final Block RED_GLASS_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.RED_GLASS_FLUID_PIPE, new GlassFluidPipeBlock(GLASS_FLUID_PIPE.properties(), PipeColor.RED));
    public static final Block BLACK_GLASS_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.BLACK_GLASS_FLUID_PIPE, new GlassFluidPipeBlock(GLASS_FLUID_PIPE.properties(), PipeColor.BLACK));

    public static final Map<PipeColor, Block> GLASS_FLUID_PIPES = Util.make(new EnumMap<>(PipeColor.class), map -> {
        map.put(PipeColor.CLEAR, GLASS_FLUID_PIPE);
        map.put(PipeColor.WHITE, WHITE_GLASS_FLUID_PIPE);
        map.put(PipeColor.ORANGE, ORANGE_GLASS_FLUID_PIPE);
        map.put(PipeColor.MAGENTA, MAGENTA_GLASS_FLUID_PIPE);
        map.put(PipeColor.LIGHT_BLUE, LIGHT_BLUE_GLASS_FLUID_PIPE);
        map.put(PipeColor.YELLOW, YELLOW_GLASS_FLUID_PIPE);
        map.put(PipeColor.LIME, LIME_GLASS_FLUID_PIPE);
        map.put(PipeColor.PINK, PINK_GLASS_FLUID_PIPE);
        map.put(PipeColor.GRAY, GRAY_GLASS_FLUID_PIPE);
        map.put(PipeColor.LIGHT_GRAY, LIGHT_GRAY_GLASS_FLUID_PIPE);
        map.put(PipeColor.CYAN, CYAN_GLASS_FLUID_PIPE);
        map.put(PipeColor.PURPLE, PURPLE_GLASS_FLUID_PIPE);
        map.put(PipeColor.BLUE, BLUE_GLASS_FLUID_PIPE);
        map.put(PipeColor.BROWN, BROWN_GLASS_FLUID_PIPE);
        map.put(PipeColor.GREEN, GREEN_GLASS_FLUID_PIPE);
        map.put(PipeColor.RED, RED_GLASS_FLUID_PIPE);
        map.put(PipeColor.BLACK, BLACK_GLASS_FLUID_PIPE);
    });

    // SEALABLE FLUID PIPES
    public static final Block SEALABLE_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.SEALABLE_FLUID_PIPE, new SealableFluidPipeBlock(BlockBehaviour.Properties.ofFullCopy(TIN_DECORATION.block()), PipeColor.CLEAR));
    public static final Block WHITE_SEALABLE_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.WHITE_SEALABLE_FLUID_PIPE, new SealableFluidPipeBlock(SEALABLE_FLUID_PIPE.properties(), PipeColor.WHITE));
    public static final Block ORANGE_SEALABLE_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.ORANGE_SEALABLE_FLUID_PIPE, new SealableFluidPipeBlock(SEALABLE_FLUID_PIPE.properties(), PipeColor.ORANGE));
    public static final Block MAGENTA_SEALABLE_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.MAGENTA_SEALABLE_FLUID_PIPE, new SealableFluidPipeBlock(SEALABLE_FLUID_PIPE.properties(), PipeColor.MAGENTA));
    public static final Block LIGHT_BLUE_SEALABLE_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.LIGHT_BLUE_SEALABLE_FLUID_PIPE, new SealableFluidPipeBlock(SEALABLE_FLUID_PIPE.properties(), PipeColor.LIGHT_BLUE));
    public static final Block YELLOW_SEALABLE_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.YELLOW_SEALABLE_FLUID_PIPE, new SealableFluidPipeBlock(SEALABLE_FLUID_PIPE.properties(), PipeColor.YELLOW));
    public static final Block LIME_SEALABLE_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.LIME_SEALABLE_FLUID_PIPE, new SealableFluidPipeBlock(SEALABLE_FLUID_PIPE.properties(), PipeColor.LIME));
    public static final Block PINK_SEALABLE_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.PINK_SEALABLE_FLUID_PIPE, new SealableFluidPipeBlock(SEALABLE_FLUID_PIPE.properties(), PipeColor.PINK));
    public static final Block GRAY_SEALABLE_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.GRAY_SEALABLE_FLUID_PIPE, new SealableFluidPipeBlock(SEALABLE_FLUID_PIPE.properties(), PipeColor.GRAY));
    public static final Block LIGHT_GRAY_SEALABLE_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.LIGHT_GRAY_SEALABLE_FLUID_PIPE, new SealableFluidPipeBlock(SEALABLE_FLUID_PIPE.properties(), PipeColor.LIGHT_GRAY));
    public static final Block CYAN_SEALABLE_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.CYAN_SEALABLE_FLUID_PIPE, new SealableFluidPipeBlock(SEALABLE_FLUID_PIPE.properties(), PipeColor.CYAN));
    public static final Block PURPLE_SEALABLE_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.PURPLE_SEALABLE_FLUID_PIPE, new SealableFluidPipeBlock(SEALABLE_FLUID_PIPE.properties(), PipeColor.PURPLE));
    public static final Block BLUE_SEALABLE_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.BLUE_SEALABLE_FLUID_PIPE, new SealableFluidPipeBlock(SEALABLE_FLUID_PIPE.properties(), PipeColor.BLUE));
    public static final Block BROWN_SEALABLE_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.BROWN_SEALABLE_FLUID_PIPE, new SealableFluidPipeBlock(SEALABLE_FLUID_PIPE.properties(), PipeColor.BROWN));
    public static final Block GREEN_SEALABLE_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.GREEN_SEALABLE_FLUID_PIPE, new SealableFluidPipeBlock(SEALABLE_FLUID_PIPE.properties(), PipeColor.GREEN));
    public static final Block RED_SEALABLE_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.RED_SEALABLE_FLUID_PIPE, new SealableFluidPipeBlock(SEALABLE_FLUID_PIPE.properties(), PipeColor.RED));
    public static final Block BLACK_SEALABLE_FLUID_PIPE = BLOCKS.registerWithItem(Constant.Block.BLACK_SEALABLE_FLUID_PIPE, new SealableFluidPipeBlock(SEALABLE_FLUID_PIPE.properties(), PipeColor.BLACK));

    public static final Map<PipeColor, Block> SEALABLE_FLUID_PIPES = Util.make(new EnumMap<>(PipeColor.class), map -> {
        map.put(PipeColor.CLEAR, SEALABLE_FLUID_PIPE);
        map.put(PipeColor.WHITE, WHITE_SEALABLE_FLUID_PIPE);
        map.put(PipeColor.ORANGE, ORANGE_SEALABLE_FLUID_PIPE);
        map.put(PipeColor.MAGENTA, MAGENTA_SEALABLE_FLUID_PIPE);
        map.put(PipeColor.LIGHT_BLUE, LIGHT_BLUE_SEALABLE_FLUID_PIPE);
        map.put(PipeColor.YELLOW, YELLOW_SEALABLE_FLUID_PIPE);
        map.put(PipeColor.LIME, LIME_SEALABLE_FLUID_PIPE);
        map.put(PipeColor.PINK, PINK_SEALABLE_FLUID_PIPE);
        map.put(PipeColor.GRAY, GRAY_SEALABLE_FLUID_PIPE);
        map.put(PipeColor.LIGHT_GRAY, LIGHT_GRAY_SEALABLE_FLUID_PIPE);
        map.put(PipeColor.CYAN, CYAN_SEALABLE_FLUID_PIPE);
        map.put(PipeColor.PURPLE, PURPLE_SEALABLE_FLUID_PIPE);
        map.put(PipeColor.BLUE, BLUE_SEALABLE_FLUID_PIPE);
        map.put(PipeColor.BROWN, BROWN_SEALABLE_FLUID_PIPE);
        map.put(PipeColor.GREEN, GREEN_SEALABLE_FLUID_PIPE);
        map.put(PipeColor.RED, RED_SEALABLE_FLUID_PIPE);
        map.put(PipeColor.BLACK, BLACK_SEALABLE_FLUID_PIPE);
    });

    // MISC DECOR
    public static final Block WALKWAY = BLOCKS.registerWithItem(Constant.Block.WALKWAY, new WalkwayBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(5.0f, 5.0f).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
    public static final Block FLUID_PIPE_WALKWAY = BLOCKS.registerWithItem(Constant.Block.FLUID_PIPE_WALKWAY, new GlassFluidPipeWalkwayBlock(BlockBehaviour.Properties.ofFullCopy(WALKWAY), PipeColor.CLEAR));
    public static final Block WIRE_WALKWAY = BLOCKS.registerWithItem(Constant.Block.WIRE_WALKWAY, new WireWalkwayBlock(BlockBehaviour.Properties.ofFullCopy(WALKWAY)));
    public static final Block HEAVY_WIRE_WALKWAY = BLOCKS.registerWithItem(Constant.Block.HEAVY_WIRE_WALKWAY, new HeavyWireWalkwayBlock(BlockBehaviour.Properties.ofFullCopy(WALKWAY)));
    public static final Block TIN_LADDER = BLOCKS.registerWithItem(Constant.Block.TIN_LADDER, new TinLadderBlock(BlockBehaviour.Properties.of().forceSolidOff().noOcclusion().pushReaction(PushReaction.DESTROY).strength(1.0f, 1.0f).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final Block IRON_GRATING = BLOCKS.registerWithItem(Constant.Block.IRON_GRATING, new IronGratingBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.5f, 6.0f).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));

    // VACUUM GLASS
    public static final Block VACUUM_GLASS = BLOCKS.registerWithItem(Constant.Block.VACUUM_GLASS, new VacuumGlassBlock(BlockBehaviour.Properties.of().strength(2.5F, 8.0F).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.GLASS)));
    public static final Block CLEAR_VACUUM_GLASS = BLOCKS.registerWithItem(Constant.Block.CLEAR_VACUUM_GLASS, new VacuumGlassBlock(BlockBehaviour.Properties.of().strength(2.5F, 8.0F).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.GLASS)));
    public static final Block STRONG_VACUUM_GLASS = BLOCKS.registerWithItem(Constant.Block.STRONG_VACUUM_GLASS, new VacuumGlassBlock(BlockBehaviour.Properties.of().strength(5.0F, 15.0F).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.GLASS)));

    // MOON GLASSES
    public static final Block OLIVINE_GLASS = BLOCKS.registerWithItem(Constant.Block.OLIVINE_GLASS, new StainedGlassBlock(DyeColor.LIME, BlockBehaviour.Properties.ofFullCopy(Blocks.OBSIDIAN).noOcclusion().sound(SoundType.AMETHYST)));

    public static final Block OLIVINE_GLASS_PANE = BLOCKS.registerWithItem(Constant.Block.OLIVINE_GLASS_PANE, new StainedGlassPaneBlock(DyeColor.LIME, BlockBehaviour.Properties.ofFullCopy(OLIVINE_GLASS)));

    public static final Block MOON_GLASS = BLOCKS.registerWithItem(Constant.Block.MOON_GLASS, new StainedGlassBlock(DyeColor.WHITE, BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS)));

    public static final Block MOON_GLASS_PANE = BLOCKS.registerWithItem(Constant.Block.MOON_GLASS_PANE, new StainedGlassPaneBlock(DyeColor.WHITE, BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS)));

    // MISC WORLD GEN
    public static final Block CAVERNOUS_VINES = BLOCKS.registerWithItem(Constant.Block.CAVERNOUS_VINES, new CavernousVinesBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).randomTicks().noCollission().lightLevel(CavernousVines.emission(8)).instabreak().sound(SoundType.CAVE_VINES).pushReaction(PushReaction.DESTROY)));
    public static final Block CAVERNOUS_VINES_PLANT = BLOCKS.register(Constant.Block.CAVERNOUS_VINES_PLANT, new CavernousVinesPlantBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).noCollission().lightLevel(CavernousVines.emission(8)).instabreak().sound(SoundType.CAVE_VINES).pushReaction(PushReaction.DESTROY).dropsLike(CAVERNOUS_VINES)));

    // MUTLIBLOCK PARTS
    public static final BaseEntityBlock SOLAR_PANEL_PART = BLOCKS.register(Constant.Block.SOLAR_PANEL_PART, new SolarPanelPartBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).strength(-1.0F, 5.0F).noLootTable().sound(SoundType.METAL)));
    public static final BaseEntityBlock MACHINE_PART = BLOCKS.register("machine_part", new MachinePartBlock(BlockBehaviour.Properties.of().noOcclusion().isSuffocating(GCBlocks::never).isViewBlocking(GCBlocks::never).mapColor(MapColor.COLOR_GRAY).strength(3.0F, 5.0F).noLootTable().sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final BaseEntityBlock CRYOGENIC_CHAMBER_PART = BLOCKS.register(Constant.Block.CRYOGENIC_CHAMBER_PART, new CryogenicChamberPart(BlockBehaviour.Properties.of().noOcclusion().isSuffocating(GCBlocks::never).isViewBlocking(GCBlocks::never).mapColor(MapColor.COLOR_GRAY).strength(3.0F, 5.0F).noLootTable().sound(SoundType.METAL).requiresCorrectToolForDrops()));

    // MISC MACHINES
    public static final Block CRYOGENIC_CHAMBER = BLOCKS.registerWithItem(Constant.Block.CRYOGENIC_CHAMBER, new CryogenicChamberBlock(BlockBehaviour.Properties.of().noOcclusion().isSuffocating(GCBlocks::never).isViewBlocking(GCBlocks::never).mapColor(MapColor.COLOR_GRAY).strength(3.0F, 5.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final Block PLAYER_TRANSPORT_TUBE = BLOCKS.registerWithItem(Constant.Block.PLAYER_TRANSPORT_TUBE, new TransportTube(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 5.0F).sound(SoundType.METAL).noCollission().forceSolidOn()));

    // MACHINES
    public static final Block CIRCUIT_FABRICATOR = BLOCKS.registerWithItem(Constant.Block.CIRCUIT_FABRICATOR, new ElectricGrillBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0F, 5.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion(), Constant.id(Constant.Block.CIRCUIT_FABRICATOR)));
    public static final Block COMPRESSOR = BLOCKS.registerWithItem(Constant.Block.COMPRESSOR, new CompressorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0F, 5.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion().lightLevel(state -> state.getValue(CompressorBlock.LIT) ? 13 : 0)));
    public static final Block ELECTRIC_COMPRESSOR = BLOCKS.registerWithItem(Constant.Block.ELECTRIC_COMPRESSOR, new ElectricGrillBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0F, 5.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion(), Constant.id(Constant.Block.ELECTRIC_COMPRESSOR)));
    public static final Block COAL_GENERATOR = BLOCKS.registerWithItem(Constant.Block.COAL_GENERATOR, new CoalGeneratorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0F, 5.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion().lightLevel(state -> state.getValue(CoalGeneratorBlock.LIT) ? 13 : 0)));
    public static final Block GEOTHERMAL_GENERATOR = BLOCKS.registerWithItem(Constant.Block.GEOTHERMAL_GENERATOR, new GeothermalGeneratorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0F, 5.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion().lightLevel(state -> state.getValue(GeothermalGeneratorBlock.ACTIVE) ? 11 : 0)));
    public static final Block BASIC_SOLAR_PANEL = BLOCKS.registerWithItem(Constant.Block.BASIC_SOLAR_PANEL, SimpleMultiBlockMachineBlock.create(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0F, 5.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion(), Constant.id(Constant.Block.BASIC_SOLAR_PANEL), MultiBlockUtil.generateSolarPanelParts(), SOLAR_PANEL_PART));
    public static final Block ADVANCED_SOLAR_PANEL = BLOCKS.registerWithItem(Constant.Block.ADVANCED_SOLAR_PANEL, SimpleMultiBlockMachineBlock.create(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0F, 5.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion(), Constant.id(Constant.Block.ADVANCED_SOLAR_PANEL), MultiBlockUtil.generateSolarPanelParts(), SOLAR_PANEL_PART));
    public static final Block ENERGY_STORAGE_MODULE = BLOCKS.registerWithItem(Constant.Block.ENERGY_STORAGE_MODULE, new ResourceStorageBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0F, 5.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion(), Constant.id(Constant.Block.ENERGY_STORAGE_MODULE)));
    public static final Block ELECTRIC_FURNACE = BLOCKS.registerWithItem(Constant.Block.ELECTRIC_FURNACE, new CookingMachineBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0F, 5.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion(), Constant.id(Constant.Block.ELECTRIC_FURNACE)));
    public static final Block ELECTRIC_ARC_FURNACE = BLOCKS.registerWithItem(Constant.Block.ELECTRIC_ARC_FURNACE, new CookingMachineBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0F, 5.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion(), Constant.id(Constant.Block.ELECTRIC_ARC_FURNACE)));
    public static final Block INDUSTRIAL_ARC_FURNACE = BLOCKS.register(Constant.Block.INDUSTRIAL_ARC_FURNACE, new IndustrialArcFurnaceBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(4.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK).lightLevel(state -> state.getValue(IndustrialArcFurnaceBlock.ACTIVE) ? 13 : 0)));
    public static final Block INDUSTRIAL_ROLLING_PRESS = BLOCKS.registerWithItem(Constant.Block.INDUSTRIAL_ROLLING_PRESS, new IndustrialRollingPressBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.5F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion().pushReaction(PushReaction.BLOCK)));
    public static final Block REFINERY = BLOCKS.register(Constant.Block.REFINERY, new RefineryBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(4.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK).lightLevel(state -> state.getValue(RefineryBlock.ACTIVE) ? 9 : 0)));
    public static final Block REGOLITH_THERMAL_DESORBER = BLOCKS.register(Constant.Block.REGOLITH_THERMAL_DESORBER, new RegolithThermalDesorberBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(4.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK).lightLevel(state -> state.getValue(RegolithThermalDesorberBlock.ACTIVE) ? 10 : 0)));
    public static final Block ISOTOPIC_CENTRIFUGE = BLOCKS.registerWithItem(Constant.Block.ISOTOPIC_CENTRIFUGE, new IsotopicCentrifugeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.5F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion().lightLevel(state -> state.getValue(IsotopicCentrifugeBlock.ACTIVE) ? 9 : 0)));
    public static final Block HELIUM3_FUSION_REACTOR = BLOCKS.registerWithItem(Constant.Block.HELIUM3_FUSION_REACTOR, new Helium3FusionReactorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).strength(5.0F, 12.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion().lightLevel(state -> state.getValue(Helium3FusionReactorBlock.ACTIVE) ? 15 : 0)));
    public static final Block FUSION_CELL_SYNTHESIZER = BLOCKS.registerWithItem(Constant.Block.FUSION_CELL_SYNTHESIZER, new FusionCellSynthesizerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).strength(4.5F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion().lightLevel(state -> state.getValue(FusionCellSynthesizerBlock.ACTIVE) ? 12 : 0)));
    public static final Block VACUUM_METALLURGIC_INFUSER = BLOCKS.register(Constant.Block.VACUUM_METALLURGIC_INFUSER, new VacuumMetallurgicInfuserBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(4.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK).lightLevel(state -> state.getValue(VacuumMetallurgicInfuserBlock.ACTIVE) ? 10 : 0)));
    public static final Block CHEMICAL_LEACHING_PLANT = BLOCKS.register(Constant.Block.CHEMICAL_LEACHING_PLANT, new ChemicalLeachingPlantBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(4.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK).lightLevel(state -> state.getValue(ChemicalLeachingPlantBlock.ACTIVE) ? 8 : 0)));
    public static final Block COMPOSITE_AUTOCLAVE = BLOCKS.register(Constant.Block.COMPOSITE_AUTOCLAVE, new CompositeAutoclaveBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(4.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK).lightLevel(state -> state.getValue(CompositeAutoclaveBlock.ACTIVE) ? 9 : 0)));
    public static final Block ELECTROLYTIC_SEPARATOR = BLOCKS.registerWithItem(Constant.Block.ELECTROLYTIC_SEPARATOR, new ElectrolyticSeparatorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.5F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion().pushReaction(PushReaction.BLOCK).lightLevel(state -> state.getValue(ElectrolyticSeparatorBlock.ACTIVE) ? 9 : 0)));
    public static final Block WATER_PURIFIER = BLOCKS.registerWithItem(Constant.Block.WATER_PURIFIER, new WaterPurifierBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.5F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion().lightLevel(state -> state.getValue(WaterPurifierBlock.ACTIVE) ? 9 : 0)));
    public static final Block STATION_WATER_MONITOR = BLOCKS.registerWithItem(Constant.Block.STATION_WATER_MONITOR, new StationWaterMonitorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.5F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion().lightLevel(state -> state.getValue(StationWaterMonitorBlock.ACTIVE) ? 7 : 0)));
    public static final Block WATER_TANK = BLOCKS.registerWithItem(Constant.Block.WATER_TANK, new WaterTankBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(3.0F, 6.0F).sound(SoundType.GLASS).requiresCorrectToolForDrops().noOcclusion().isViewBlocking(GCBlocks::never).isSuffocating(GCBlocks::never)));
    public static final Block BEAM_RECEIVER = BLOCKS.registerWithItem(Constant.Block.BEAM_RECEIVER, new BeamReceiverBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.5F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion().lightLevel(state -> state.getValue(BeamReceiverBlock.ACTIVE) ? 10 : 0)));
    public static final Block BEAM_REFLECTOR = BLOCKS.registerWithItem(Constant.Block.BEAM_REFLECTOR, new BeamReflectorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.5F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion().lightLevel(state -> state.getValue(BeamReflectorBlock.ACTIVE) ? 8 : 0)));
    public static final Block CRYOGENIC_GAS_PLANT = BLOCKS.register(Constant.Block.CRYOGENIC_GAS_PLANT, new CryogenicGasPlantBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(4.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK).lightLevel(state -> state.getValue(CryogenicGasPlantBlock.ACTIVE) ? 8 : 0)));
    public static final Block SABATIER_CHEMICAL_REACTOR = BLOCKS.register(Constant.Block.SABATIER_CHEMICAL_REACTOR, new SabatierChemicalReactorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(4.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK).lightLevel(state -> state.getValue(SabatierChemicalReactorBlock.ACTIVE) ? 11 : 0)));
    public static final Block AERO_REFURBISHMENT_BENCH = BLOCKS.registerWithItem(Constant.Block.AERO_REFURBISHMENT_BENCH, new AeroRefurbishmentBenchBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.5F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion().lightLevel(state -> state.getValue(AeroRefurbishmentBenchBlock.ACTIVE) ? 9 : 0)));
    public static final Block RESEARCH_WORKBENCH = BLOCKS.registerWithItem(Constant.Block.RESEARCH_WORKBENCH, new ResearchWorkbenchBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(2.5F, 5.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops().lightLevel(state -> state.getValue(ResearchWorkbenchBlock.ACTIVE) ? 6 : 0)));
    public static final Block OBSERVATORY_TELESCOPE = BLOCKS.registerWithItem(Constant.Block.OBSERVATORY_TELESCOPE, new ObservatoryTelescopeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops().lightLevel(state -> state.getValue(ObservatoryTelescopeBlock.ACTIVE) ? 8 : 0)));
    public static final Block GEOLOGICAL_ANALYZER = BLOCKS.registerWithItem(Constant.Block.GEOLOGICAL_ANALYZER, new GeologicalAnalyzerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops().lightLevel(state -> state.getValue(GeologicalAnalyzerBlock.ACTIVE) ? 8 : 0)));
    public static final Block ENVIRONMENTAL_TEST_CHAMBER = BLOCKS.registerWithItem(Constant.Block.ENVIRONMENTAL_TEST_CHAMBER, new EnvironmentalTestChamberBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(4.0F, 8.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops().lightLevel(state -> state.getValue(EnvironmentalTestChamberBlock.ACTIVE) ? 9 : 0)));
    public static final Block ZERO_G_RESEARCH_CHAMBER = BLOCKS.registerWithItem(Constant.Block.ZERO_G_RESEARCH_CHAMBER, new ZeroGResearchChamberBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).strength(4.0F, 8.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops().lightLevel(state -> state.getValue(ZeroGResearchChamberBlock.ACTIVE) ? 11 : 0)));
    public static final Block AEROSPACE_RD_TERMINAL = BLOCKS.registerWithItem(Constant.Block.AEROSPACE_RD_TERMINAL, new AerospaceRdTerminalBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops().lightLevel(state -> state.getValue(AerospaceRdTerminalBlock.ACTIVE) ? 10 : 0)));
    public static final Block RESEARCH_DATA_LINK = BLOCKS.registerWithItem(Constant.Block.RESEARCH_DATA_LINK, new ResearchDataLinkBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops().lightLevel(state -> state.getValue(ResearchDataLinkBlock.ACTIVE) ? 9 : 0)));
    public static final Block TELEMETRY_ANALYZER = BLOCKS.registerWithItem(Constant.Block.TELEMETRY_ANALYZER, new TelemetryAnalyzerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).strength(3.5F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops().lightLevel(state -> state.getValue(TelemetryAnalyzerBlock.ACTIVE) ? 9 : 0)));
    public static final Block FUSION_REACTOR_CASING = BLOCKS.registerWithItem(Constant.Block.FUSION_REACTOR_CASING, new FusionReactorPartBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).strength(5.0F, 12.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()));
    public static final Block FUSION_MAGNET_COIL = BLOCKS.registerWithItem(Constant.Block.FUSION_MAGNET_COIL, new FusionReactorPartBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(5.0F, 12.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops().lightLevel(state -> 4)));
    public static final Block FUSION_PLASMA_GLASS = BLOCKS.registerWithItem(Constant.Block.FUSION_PLASMA_GLASS, new FusionReactorPartBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(4.0F, 10.0F).sound(SoundType.GLASS).noOcclusion().isValidSpawn(GCBlocks::never).isRedstoneConductor(GCBlocks::never).isSuffocating(GCBlocks::never).isViewBlocking(GCBlocks::never).requiresCorrectToolForDrops()));
    public static final Block FUEL_LOADER = BLOCKS.registerWithItem(Constant.Block.FUEL_LOADER, new FuelLoaderBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0F, 5.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
    public static final Block CARGO_LOADER = BLOCKS.registerWithItem(Constant.Block.CARGO_LOADER, new CargoLoaderBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0F, 5.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
    public static final Block CARGO_UNLOADER = BLOCKS.registerWithItem(Constant.Block.CARGO_UNLOADER, new CargoUnloaderBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0F, 5.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
    public static final Block LAUNCH_CONTROLLER = BLOCKS.registerWithItem(Constant.Block.LAUNCH_CONTROLLER, new LaunchControllerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0F, 5.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
    public static final Block LANDING_PAD_TERMINAL = BLOCKS.registerWithItem(Constant.Block.LANDING_PAD_TERMINAL, new dev.galacticraft.mod.content.block.platform.LandingPadTerminalBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0F, 5.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
    public static final Block VEHICLE_PAD_TERMINAL = BLOCKS.registerWithItem(Constant.Block.VEHICLE_PAD_TERMINAL, new dev.galacticraft.mod.content.block.platform.VehiclePadTerminalBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.5F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
    public static final Block OXYGEN_COLLECTOR = BLOCKS.registerWithItem(Constant.Block.OXYGEN_COLLECTOR, new OxygenCollectorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0F, 5.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
    public static final Block OXYGEN_SEALER = BLOCKS.registerWithItem(Constant.Block.OXYGEN_SEALER, new SimpleMachineBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0F, 5.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion(), Constant.id(Constant.Block.OXYGEN_SEALER)));
    public static final Block GRAVITY_NORMALIZER = BLOCKS.registerWithItem(Constant.Block.GRAVITY_NORMALIZER, new SimpleMachineBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.5F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion(), Constant.id(Constant.Block.GRAVITY_NORMALIZER)));
    public static final Block STATION_CONTROLLER = BLOCKS.registerWithItem(Constant.Block.STATION_CONTROLLER, new StationControllerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.5F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
    public static final Block DOCKING_PORT = BLOCKS.registerWithItem(Constant.Block.DOCKING_PORT, new dev.galacticraft.mod.content.block.station.DockingPortBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(4.0F, 8.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion().lightLevel(state -> switch (state.getValue(dev.galacticraft.mod.content.block.station.DockingPortBlock.STATUS)) {
        case DOCKED -> 12;
        case APPROACHING -> 7;
        case IDLE -> 0;
    })));
    public static final Block OXYGEN_DECOMPRESSOR = BLOCKS.registerWithItem(Constant.Block.OXYGEN_DECOMPRESSOR, new SimpleMachineBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0F, 5.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion(), Constant.id(Constant.Block.OXYGEN_DECOMPRESSOR)));
    public static final Block OXYGEN_COMPRESSOR = BLOCKS.registerWithItem(Constant.Block.OXYGEN_COMPRESSOR, new SimpleMachineBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0F, 5.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion(), Constant.id(Constant.Block.OXYGEN_COMPRESSOR)));
    public static final Block OXYGEN_DETECTOR = BLOCKS.registerWithItem(Constant.Block.OXYGEN_DETECTOR, new OxygenDetectorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0F, 5.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
    public static final Block PRESSURE_GAUGE = BLOCKS.registerWithItem(Constant.Block.PRESSURE_GAUGE, new dev.galacticraft.mod.content.block.special.PressureGaugeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(2.5F, 4.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final Block KLAXON_ALARM = BLOCKS.registerWithItem(Constant.Block.KLAXON_ALARM, new dev.galacticraft.mod.content.block.special.KlaxonAlarmBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(2.5F, 4.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().lightLevel(state -> state.getValue(dev.galacticraft.mod.content.block.special.KlaxonAlarmBlock.ALARMING) ? 12 : 0)));
    public static final Block TEMPORARY_SEALANT = BLOCKS.register(Constant.Block.TEMPORARY_SEALANT, new dev.galacticraft.mod.content.block.special.TemporarySealantBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(0.6F, 1.0F).sound(SoundType.SLIME_BLOCK)));
    public static final Block OXYGEN_STORAGE_MODULE = BLOCKS.registerWithItem(Constant.Block.OXYGEN_STORAGE_MODULE, new ResourceStorageBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0F, 5.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion(), Constant.id(Constant.Block.OXYGEN_STORAGE_MODULE)));
    public static final Block FOOD_CANNER = BLOCKS.registerWithItem(Constant.Block.FOOD_CANNER, new FoodCannerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 5.0F).sound(SoundType.METAL).mapColor(MapColor.COLOR_GRAY).requiresCorrectToolForDrops().noOcclusion()));

    public static final AirlockBlock AIR_LOCK_FRAME = BLOCKS.registerWithItem(Constant.Block.AIR_LOCK_FRAME, new AirlockBlock(false, BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).mapColor(MapColor.COLOR_GRAY)));
    public static final AirlockBlock AIR_LOCK_CONTROLLER = BLOCKS.registerWithItem(Constant.Block.AIR_LOCK_CONTROLLER, new AirlockBlock(true, BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).mapColor(MapColor.COLOR_GRAY).noOcclusion()));
    public static final Block AIR_LOCK_SEAL = BLOCKS.register(Constant.Block.AIR_LOCK_SEAL, new AirlockSealBlock(BlockBehaviour.Properties.ofFullCopy(AIR_LOCK_FRAME).strength(-1.0f, 3600000.0f).noLootTable().isValidSpawn(GCBlocks::never)));
    public static final Block BULKHEAD_DOOR = BLOCKS.registerWithItem(Constant.Block.BULKHEAD_DOOR, new dev.galacticraft.mod.content.block.special.BulkheadDoorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(4.0F, 8.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
    public static final Block METEOR_DEFLECTOR = BLOCKS.registerWithItem(Constant.Block.METEOR_DEFLECTOR, new dev.galacticraft.mod.content.block.machine.MeteorDeflectorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(4.0F, 12.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));

    // TORCHES
    public static final Block GLOWSTONE_TORCH = BLOCKS.register(Constant.Block.GLOWSTONE_TORCH, new GlowstoneTorchBlock(BlockBehaviour.Properties.of().noCollission().instabreak().lightLevel(blockStatex -> 14).sound(SoundType.WOOD).pushReaction(PushReaction.DESTROY)));
    public static final Block UNLIT_TORCH = BLOCKS.register(Constant.Block.UNLIT_TORCH, new UnlitTorchBlock(Blocks.TORCH, BlockBehaviour.Properties.of().noCollission().instabreak().lightLevel(blockStatex -> 0).sound(SoundType.WOOD).pushReaction(PushReaction.DESTROY)));
    public static final Block UNLIT_SOUL_TORCH = BLOCKS.register(Constant.Block.UNLIT_SOUL_TORCH, new UnlitTorchBlock(Blocks.SOUL_TORCH, BlockBehaviour.Properties.of().noCollission().instabreak().lightLevel(blockStatex -> 0).sound(SoundType.WOOD).pushReaction(PushReaction.DESTROY)));
    public static final Block GLOWSTONE_WALL_TORCH = BLOCKS.register(Constant.Block.GLOWSTONE_WALL_TORCH, new GlowstoneWallTorchBlock(BlockBehaviour.Properties.ofFullCopy(GLOWSTONE_TORCH).dropsLike(GLOWSTONE_TORCH)));
    public static final Block UNLIT_WALL_TORCH = BLOCKS.register(Constant.Block.UNLIT_WALL_TORCH, new UnlitWallTorchBlock(Blocks.WALL_TORCH, BlockBehaviour.Properties.ofFullCopy(UNLIT_TORCH).dropsLike(UNLIT_TORCH)));
    public static final Block UNLIT_SOUL_WALL_TORCH = BLOCKS.register(Constant.Block.UNLIT_SOUL_WALL_TORCH, new UnlitWallTorchBlock(Blocks.SOUL_WALL_TORCH, BlockBehaviour.Properties.ofFullCopy(UNLIT_SOUL_TORCH).dropsLike(UNLIT_SOUL_TORCH)));

    // LANTERNS - Don't use registerWithItem in order for the torches to be before the lanterns
    public static final Block GLOWSTONE_LANTERN = BLOCKS.register(Constant.Block.GLOWSTONE_LANTERN, new GlowstoneLanternBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.LANTERN)));
    public static final Block UNLIT_LANTERN = BLOCKS.register(Constant.Block.UNLIT_LANTERN, new UnlitLanternBlock(Blocks.LANTERN, BlockBehaviour.Properties.ofFullCopy(Blocks.LANTERN).lightLevel(state -> 0)));
    public static final Block UNLIT_SOUL_LANTERN = BLOCKS.register(Constant.Block.UNLIT_SOUL_LANTERN, new UnlitLanternBlock(Blocks.SOUL_LANTERN, BlockBehaviour.Properties.ofFullCopy(Blocks.SOUL_LANTERN).lightLevel(state -> 0)));

    public static void register() {
        FlammableBlockRegistry.getDefaultInstance().add(FUEL, 80, 130);
        FlammableBlockRegistry.getDefaultInstance().add(CRUDE_OIL, 60, 100);
        FlammableBlockRegistry.getDefaultInstance().add(CAVERNOUS_VINES, 15, 60);
        FlammableBlockRegistry.getDefaultInstance().add(CAVERNOUS_VINES_PLANT, 15, 60);
        FlattenableBlockRegistry.register(MOON_TURF, MOON_DIRT_PATH.defaultBlockState());
        FlattenableBlockRegistry.register(MOON_DIRT, MOON_DIRT_PATH.defaultBlockState());
    }

    private static BlockBehaviour.Properties oreSettings(Block ground, float hardness, float resistance) {
        return BlockBehaviour.Properties.ofFullCopy(ground).strength(hardness, resistance).requiresCorrectToolForDrops();
    }

    private static boolean never(BlockState blockState, BlockGetter blockGetter, BlockPos blockPos) {
        return false;
    }

    private static boolean never(BlockState blockState, BlockGetter blockGetter, BlockPos blockPos, EntityType<?> entityType) {
        return false;
    }

    private static ToIntFunction<BlockState> litBlockEmission(int i) {
        return blockState -> blockState.getValue(BlockStateProperties.LIT) ? i : 0;
    }
}