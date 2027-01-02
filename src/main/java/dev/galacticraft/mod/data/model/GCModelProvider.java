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

package dev.galacticraft.mod.data.model;

import com.google.common.collect.Maps;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.galacticraft.machinelib.api.block.MachineBlock;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.content.GCBlockRegistry;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.decoration.FlagBlock;
import dev.galacticraft.mod.content.block.decoration.IronGratingBlock;
import dev.galacticraft.mod.content.block.environment.CavernousVines;
import dev.galacticraft.mod.content.block.environment.MoonTangleBlock;
import dev.galacticraft.mod.content.block.machine.CoalGeneratorBlock;
import dev.galacticraft.mod.content.block.machine.CompressorBlock;
import dev.galacticraft.mod.content.block.machine.FoodCannerBlock;
import dev.galacticraft.mod.content.block.machine.FuelLoaderBlock;
import dev.galacticraft.mod.content.block.machine.ResourceStorageBlock;
import dev.galacticraft.mod.content.block.platform.GantryCraneRailBlock;
import dev.galacticraft.mod.content.block.platform.HangarTerminalBlock;
import dev.galacticraft.mod.content.block.platform.PlatformUpgradeSocketBlock;
import dev.galacticraft.mod.content.block.platform.ReinforcedLaunchPadBlock;
import dev.galacticraft.mod.content.block.special.ParachestBlock;
import dev.galacticraft.mod.content.block.special.RocketWorkbench;
import dev.galacticraft.mod.content.block.special.launchpad.AbstractLaunchPad;
import dev.galacticraft.mod.content.item.FluidCanisterItem;
import dev.galacticraft.mod.content.item.GCItems;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricModelProvider;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.BlockFamily;
import net.minecraft.data.models.BlockModelGenerators;
import net.minecraft.data.models.ItemModelGenerators;
import net.minecraft.data.models.blockstates.*;
import net.minecraft.data.models.model.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Contract;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class GCModelProvider extends FabricModelProvider {
    private static final TexturedModel.Provider DETAILED_DECORATION = TexturedModel.createDefault(GCModelProvider::detailedTexture, ModelTemplates.CUBE_BOTTOM_TOP);
    private static final ModelTemplate BUILTIN_ENTITY = new ModelTemplate(Optional.of(ResourceLocation.withDefaultNamespace("builtin/entity")), Optional.empty());

    public GCModelProvider(FabricDataOutput output) {
        super(output);
    }

    @Override
    public void generateBlockStateModels(BlockModelGenerators generator) {
        // GENERATE ALL GCBlockFamilies
        generator.texturedModels = Maps.newHashMap(generator.texturedModels);
        generator.fullBlockModelCustomGenerators = Maps.newHashMap(generator.fullBlockModelCustomGenerators);

        generator.texturedModels.put(GCBlocks.LUNASLATE, TexturedModel.COLUMN_WITH_WALL.get(GCBlocks.LUNASLATE));
        generator.fullBlockModelCustomGenerators.put(GCBlocks.LUNASLATE, BlockModelGenerators::createMirroredColumnGenerator);

        List<GCBlockRegistry.DecorationSet> decorations = GCBlocks.BLOCKS.getDecorations();
        Set<Block> detailedWalls = new HashSet<>();

        decorations.forEach(decorationSet -> {
                generator.texturedModels.put(decorationSet.detailedBlock(), DETAILED_DECORATION.get(decorationSet.detailedBlock()));
                detailedWalls.add(decorationSet.detailedWall());
        });

        GCBlockFamilies.getAllFamilies()
                .filter(BlockFamily::shouldGenerateModel)
                .forEach(blockFamily -> {
                        var provider = generator.family(blockFamily.getBaseBlock());
                        provider.skipGeneratingModelsFor.addAll(detailedWalls);
                        provider.generateFor(blockFamily);
                });

        // DETAILED WALL - Special case!
        for (GCBlockRegistry.DecorationSet decorationSet : decorations) {
            this.detailedWall(generator, decorationSet.detailedBlock(), decorationSet.detailedWall());
        }

        // TORCHES
        generator.createNormalTorch(GCBlocks.GLOWSTONE_TORCH, GCBlocks.GLOWSTONE_WALL_TORCH);
        generator.createNormalTorch(GCBlocks.UNLIT_TORCH, GCBlocks.UNLIT_WALL_TORCH);
        generator.createNormalTorch(GCBlocks.UNLIT_SOUL_TORCH, GCBlocks.UNLIT_SOUL_WALL_TORCH);

        // LANTERNS
        generator.createLantern(GCBlocks.GLOWSTONE_LANTERN);
        generator.createLantern(GCBlocks.UNLIT_LANTERN);
        generator.createLantern(GCBlocks.UNLIT_SOUL_LANTERN);

        // MOON NATURAL
        this.createMoonTurf(generator);
        generator.createTrivialCube(GCBlocks.MOON_DIRT);
        createRotatedDelegate(generator, GCBlocks.MOON_DIRT_PATH);
        generator.createTrivialCube(GCBlocks.CHISELED_MOON_ROCK_BRICK);
        generator.createAxisAlignedPillarBlock(GCBlocks.MOON_ROCK_PILLAR, TexturedModel.COLUMN);
        generator.createAxisAlignedPillarBlock(GCBlocks.OLIVINE_BLOCK, TexturedModel.COLUMN);
        generator.createTrivialCube(GCBlocks.BUDDING_OLIVINE);

        // MARS NATURAL
        generator.createTrivialCube(GCBlocks.MARS_SURFACE_ROCK);
        generator.createTrivialCube(GCBlocks.MARS_SUB_SURFACE_ROCK);
        generator.createTrivialCube(GCBlocks.MARS_BASALT);
        generator.createTrivialCube(GCBlocks.MARS_SILTSTONE);
        generator.createTrivialCube(GCBlocks.MARS_BRECCIA);
        generator.createTrivialCube(GCBlocks.MARS_BASALTIC_SAND);
        generator.createTrivialCube(GCBlocks.MARS_FROST_REGOLITH);
        generator.createTrivialCube(GCBlocks.MARS_DEEP_STONE);

        // ASTEROID NATURAL
        generator.createTrivialCube(GCBlocks.ASTEROID_ROCK);
        generator.createTrivialCube(GCBlocks.ASTEROID_ROCK_1);
        generator.createTrivialCube(GCBlocks.ASTEROID_ROCK_2);
        generator.createTrivialCube(GCBlocks.DENSE_ICE);

        // VENUS NATURAL
        generator.createTrivialCube(GCBlocks.SOFT_VENUS_ROCK);
        generator.createTrivialCube(GCBlocks.HARD_VENUS_ROCK);
        generator.createTrivialCube(GCBlocks.SCORCHED_VENUS_ROCK);
        generator.createTrivialCube(GCBlocks.VOLCANIC_ROCK);
        generator.createTrivialCube(GCBlocks.PUMICE);
        this.createVaporSpout(generator);
        generator.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(GCBlocks.CRASHED_PROBE, Constant.id("block/crashed_probe")));
        generator.skipAutoItemBlock(GCBlocks.CRASHED_PROBE);

        // MERCURY NATURAL
        generator.createTrivialCube(GCBlocks.MERCURY_REGOLITH);
        generator.createTrivialCube(GCBlocks.MERCURY_COMPACTED_REGOLITH);
        generator.createTrivialCube(GCBlocks.MERCURY_FROST_REGOLITH);
        generator.createTrivialCube(GCBlocks.MERCURY_HOLLOW_DEPOSIT);
        generator.createTrivialCube(GCBlocks.MERCURY_BASALT);
        generator.createTrivialCube(GCBlocks.MERCURY_SHOCK_BRECCIA);
        generator.createTrivialCube(GCBlocks.MERCURY_GRAPHITE_ROCK);
        generator.createTrivialCube(GCBlocks.MERCURY_BASALT_BRICK);

        // MERCURY ORES
        generator.createTrivialCube(GCBlocks.MERCURY_ALUMINUM_ORE);
        generator.createTrivialCube(GCBlocks.MERCURY_COPPER_ORE);
        generator.createTrivialCube(GCBlocks.MERCURY_TITANIUM_ORE);
        generator.createTrivialCube(GCBlocks.MERCURY_NATIVE_IRON_ORE);
        generator.createTrivialCube(GCBlocks.MERCURY_GRAPHITE_ORE);
        generator.createTrivialCube(GCBlocks.MERCURY_SULFIDE_ORE);
        generator.createTrivialCube(GCBlocks.MERCURY_NIOBIUM_ORE);
        generator.createTrivialCube(GCBlocks.MERCURY_GOLD_ORE);
        generator.createTrivialCube(GCBlocks.MERCURY_LEAD_ORE);

        // GAS & ICE GIANT HYPERBARIC CORE FORMATIONS & EXOTIC ORES
        generator.createTrivialCube(GCBlocks.JUPITER_METALLIC_HYDROGEN_ROCK);
        generator.createTrivialCube(GCBlocks.JUPITER_CORE_BRECCIA);
        generator.createTrivialCube(GCBlocks.JUPITER_PALLADIUM_ORE);

        generator.createTrivialCube(GCBlocks.SATURN_HELIUM_MANTLE_ROCK);
        generator.createTrivialCube(GCBlocks.SATURN_MAGNESIUM_ORE);

        generator.createTrivialCube(GCBlocks.URANUS_SUPERIONIC_MANTLE_ROCK);
        generator.createTrivialCube(GCBlocks.URANUS_DIAMOND_BEARING_ROCK);
        generator.createTrivialCube(GCBlocks.URANUS_URANIUM_ORE);

        generator.createTrivialCube(GCBlocks.NEPTUNE_ABYSSAL_MANTLE_ROCK);

        // INNER & JOVIAN MOONS (PHASE 3)
        generator.createTrivialCube(GCBlocks.PHOBOS_REGOLITH);
        generator.createTrivialCube(GCBlocks.PHOBOS_ROCK);
        generator.createTrivialCube(GCBlocks.PHOBOS_BRECCIA);
        generator.createTrivialCube(GCBlocks.PHOBOS_SLATE);
        generator.createTrivialCube(GCBlocks.PHOBOS_GRAPHITE_ORE);
        generator.createTrivialCube(GCBlocks.PHOBOS_IRON_ORE);

        generator.createTrivialCube(GCBlocks.DEIMOS_REGOLITH);
        generator.createTrivialCube(GCBlocks.DEIMOS_ROCK);
        generator.createTrivialCube(GCBlocks.DEIMOS_SLATE);
        generator.createTrivialCube(GCBlocks.DEIMOS_SILICON_ORE);
        generator.createTrivialCube(GCBlocks.DEIMOS_ALUMINUM_ORE);
        generator.createTrivialCube(GCBlocks.DEIMOS_IRON_ORE);

        generator.createTrivialCube(GCBlocks.IO_SULFUR_CRUST);
        generator.createTrivialCube(GCBlocks.IO_VOLCANIC_ROCK);
        generator.createTrivialCube(GCBlocks.IO_SILICATE_BASALT);
        generator.createTrivialCube(GCBlocks.IO_MAGMA_CRUST);
        generator.createTrivialCube(GCBlocks.IO_PALLADIUM_ORE);
        generator.createTrivialCube(GCBlocks.IO_SULFUR_ORE);
        generator.createTrivialCube(GCBlocks.IO_TITANIUM_ORE);

        generator.createTrivialCube(GCBlocks.EUROPA_ICE_CRUST);
        generator.createTrivialCube(GCBlocks.EUROPA_LINEAE_ICE);
        generator.createTrivialCube(GCBlocks.EUROPA_SEABED_ROCK);
        generator.createTrivialCube(GCBlocks.EUROPA_NIOBIUM_ORE);
        generator.createTrivialCube(GCBlocks.EUROPA_IRON_ORE);

        generator.createTrivialCube(GCBlocks.GANYMEDE_SULCI_ROCK);
        generator.createTrivialCube(GCBlocks.GANYMEDE_REGIO_ROCK);
        generator.createTrivialCube(GCBlocks.GANYMEDE_SLATE);
        generator.createTrivialCube(GCBlocks.GANYMEDE_NIOBIUM_ORE);
        generator.createTrivialCube(GCBlocks.GANYMEDE_TITANIUM_ORE);
        generator.createTrivialCube(GCBlocks.GANYMEDE_PALLADIUM_ORE);

        generator.createTrivialCube(GCBlocks.CALLISTO_CRUST);
        generator.createTrivialCube(GCBlocks.CALLISTO_ROCK);
        generator.createTrivialCube(GCBlocks.CALLISTO_VALHALLA_BRECCIA);
        generator.createTrivialCube(GCBlocks.CALLISTO_IRON_ORE);
        generator.createTrivialCube(GCBlocks.CALLISTO_ALUMINUM_ORE);
        generator.createTrivialCube(GCBlocks.CALLISTO_NIOBIUM_ORE);
        // PHASE 4 OUTER MOONS: TITAN, ENCELADUS, TITANIA, OBERON, TRITON
        generator.createTrivialCube(GCBlocks.TITAN_THOLIN_SAND);
        generator.createTrivialCube(GCBlocks.TITAN_HYDROCARBON_CRUST);
        generator.createTrivialCube(GCBlocks.TITAN_WATER_ICE_ROCK);
        generator.createTrivialCube(GCBlocks.TITAN_MAGNESIUM_ORE);
        generator.createTrivialCube(GCBlocks.TITAN_IRON_ORE);
        generator.createTrivialCube(GCBlocks.TITAN_SILICON_ORE);

        generator.createTrivialCube(GCBlocks.ENCELADUS_ICE_CRUST);
        generator.createTrivialCube(GCBlocks.ENCELADUS_TIGER_STRIPE_ICE);
        generator.createTrivialCube(GCBlocks.ENCELADUS_SEABED_ROCK);
        generator.createTrivialCube(GCBlocks.ENCELADUS_MAGNESIUM_ORE);
        generator.createTrivialCube(GCBlocks.ENCELADUS_NIOBIUM_ORE);

        generator.createTrivialCube(GCBlocks.TITANIA_ICE_SILICATE);
        generator.createTrivialCube(GCBlocks.TITANIA_FROST_CRUST);
        generator.createTrivialCube(GCBlocks.TITANIA_CHASM_SLATE);
        generator.createTrivialCube(GCBlocks.TITANIA_URANIUM_ORE);
        generator.createTrivialCube(GCBlocks.TITANIA_LONSDALEITE_ORE);
        generator.createTrivialCube(GCBlocks.TITANIA_TITANIUM_ORE);

        generator.createTrivialCube(GCBlocks.OBERON_DARK_ROCK);
        generator.createTrivialCube(GCBlocks.OBERON_REDDISH_REGOLITH);
        generator.createTrivialCube(GCBlocks.OBERON_IMPACT_BRECCIA);
        generator.createTrivialCube(GCBlocks.OBERON_URANIUM_ORE);
        generator.createTrivialCube(GCBlocks.OBERON_NIOBIUM_ORE);

        generator.createTrivialCube(GCBlocks.TRITON_NITROGEN_ICE);
        generator.createTrivialCube(GCBlocks.TRITON_CANTALOUPE_CRUST);
        generator.createTrivialCube(GCBlocks.TRITON_CRYO_BASALT);
        generator.createTrivialCube(GCBlocks.TRITON_SUPERIONIC_ORE);
        generator.createTrivialCube(GCBlocks.TRITON_XENON_CLATHRATE_ORE);

        // MISC DECOR
        generator.createNonTemplateHorizontalBlock(GCBlocks.TIN_LADDER);
        generator.createSimpleFlatItemModel(GCBlocks.TIN_LADDER);
        this.createIronGrating(generator);

        // SPECIAL
        createWalkway(generator, GCBlocks.WALKWAY, Constant.BakedModel.WALKWAY_CONNECTOR_MARKER, Constant.BakedModel.WALKWAY_CENTER_MARKER);
        createWalkway(generator, GCBlocks.FLUID_PIPE_WALKWAY, ModelLocationUtils.getModelLocation(GCBlocks.GLASS_FLUID_PIPE), Constant.BakedModel.PIPE_WALKWAY_CENTER_MARKER);
        createWalkway(generator, GCBlocks.WIRE_WALKWAY, ModelLocationUtils.getModelLocation(GCBlocks.ALUMINUM_WIRE), Constant.BakedModel.WIRE_WALKWAY_CENTER_MARKER);
        createWalkway(generator, GCBlocks.HEAVY_WIRE_WALKWAY, Constant.BakedModel.HEAVY_WIRE_WALKWAY_MARKER, Constant.BakedModel.HEAVY_WIRE_WALKWAY_CENTER_MARKER, Constant.id("block/heavy_wire_walkway"));
        this.createAutoGeneratedModel(generator, GCBlocks.ALUMINUM_WIRE, ModelLocationUtils.getModelLocation(GCBlocks.ALUMINUM_WIRE));
        this.createAutoGeneratedModel(generator, GCBlocks.HEAVY_ALUMINUM_WIRE, ModelLocationUtils.getModelLocation(GCBlocks.HEAVY_ALUMINUM_WIRE));
        this.createAutoGeneratedModel(generator, GCBlocks.CANNED_FOOD, Constant.BakedModel.CANNED_FOOD);

        for (Block flag : GCBlocks.FLAGS.colorMap().values()) {
            generator.blockStateOutput.accept(
                    MultiVariantGenerator.multiVariant(flag).with(
                            PropertyDispatch.property(FlagBlock.SECTION)
                                    .select(FlagBlock.Section.BOTTOM, Variant.variant().with(VariantProperties.MODEL, Constant.id("block/flagpole_bottom")))
                                    .select(FlagBlock.Section.MIDDLE, Variant.variant().with(VariantProperties.MODEL, Constant.id("block/flagpole_middle")))
                                    .select(FlagBlock.Section.TOP, Variant.variant().with(VariantProperties.MODEL, Constant.id("block/flagpole_top")))
                    )
            );
        }

        for (Block pipe : GCBlocks.GLASS_FLUID_PIPES.values()) {
            this.createAutoGeneratedModel(generator, pipe, ModelLocationUtils.getModelLocation(pipe));
            generator.skipAutoItemBlock(pipe);
        }

//        //todo: generate these
        generator.skipAutoItemBlock(GCBlocks.ALUMINUM_WIRE);
        generator.skipAutoItemBlock(GCBlocks.HEAVY_ALUMINUM_WIRE);
//        generator.delegateItemModel(GCBlocks.ALUMINUM_WIRE, ModelLocationUtils.getModelLocation(GCBlocks.ALUMINUM_WIRE, "_inventory"));
//        generator.delegateItemModel(GCBlocks.GLASS_FLUID_PIPE, ModelLocationUtils.getModelLocation(GCBlocks.GLASS_FLUID_PIPE, "_inventory"));

        generator.createTrivialCube(GCBlocks.SEALABLE_ALUMINUM_WIRE);
        generator.createTrivialCube(GCBlocks.HEAVY_SEALABLE_ALUMINUM_WIRE);
        for (Block pipe : GCBlocks.SEALABLE_FLUID_PIPES.values()) {
            generator.createTrivialCube(pipe);
        }
        createLaunchPadBlock(GCBlocks.ROCKET_LAUNCH_PAD, generator);
        this.createReinforcedLaunchPad(generator);
        this.createHandcraftedModelBlock(generator, GCBlocks.GANTRY_TRUSS);
        this.createGantryCraneRail(generator);
        this.createHorizontalHandcraftedModelBlock(generator, GCBlocks.PLATFORM_UPGRADE_SOCKET);
        this.createHangarTerminal(generator);
        this.createLandingPadTerminal(generator);
        this.createVehiclePadTerminal(generator);
        generator.createAirLikeBlock(GCBlocks.PLATFORM_PROXY, GCItems.COMPRESSED_STEEL);
        generator.createAirLikeBlock(GCBlocks.INDUSTRIAL_MULTIBLOCK_PROXY, GCItems.COMPRESSED_STEEL);
        this.createIndustrialMultiblockModels(generator);
        this.createModularRocketPartBlock(generator, GCBlocks.ROCKET_PART_COMMAND);
        this.createModularRocketPartBlock(generator, GCBlocks.ROCKET_PART_ENGINE);
        this.createModularRocketPartBlock(generator, GCBlocks.ROCKET_PART_TANK);
        this.createModularRocketPartBlock(generator, GCBlocks.ROCKET_PART_ADAPTER);
        this.createModularRocketPartBlock(generator, GCBlocks.ROCKET_PART_PAYLOAD);
        this.createModularRocketPartBlock(generator, GCBlocks.ROCKET_PART_UTILITY);
        generator.createAirLikeBlock(GCBlocks.ROCKET_PART_BOUNDS, GCItems.COMPRESSED_STEEL);
        this.createShortRangeTelepad(generator);
        this.createRocketWorkbench(generator);
        generator.createNonTemplateModelBlock(GCBlocks.FALLEN_METEOR);

        // VACUUM GLASS
        this.createAutoGeneratedModel(generator, GCBlocks.VACUUM_GLASS, Constant.BakedModel.VACUUM_GLASS_MODEL);
        this.createAutoGeneratedModel(generator, GCBlocks.CLEAR_VACUUM_GLASS, Constant.BakedModel.VACUUM_GLASS_MODEL);
        this.createAutoGeneratedModel(generator, GCBlocks.STRONG_VACUUM_GLASS, Constant.BakedModel.VACUUM_GLASS_MODEL);
        ModelTemplates.CUBE_ALL.create(GCBlocks.VACUUM_GLASS, TextureMapping.cube(GCBlocks.VACUUM_GLASS), generator.modelOutput);
        ModelTemplates.CUBE_ALL.create(GCBlocks.CLEAR_VACUUM_GLASS, TextureMapping.cube(GCBlocks.CLEAR_VACUUM_GLASS), generator.modelOutput);
        ModelTemplates.CUBE_ALL.create(GCBlocks.STRONG_VACUUM_GLASS, TextureMapping.cube(GCBlocks.STRONG_VACUUM_GLASS), generator.modelOutput);

        // MOON GLASS
        generator.createGlassBlocks(GCBlocks.OLIVINE_GLASS, GCBlocks.OLIVINE_GLASS_PANE);
        generator.createGlassBlocks(GCBlocks.MOON_GLASS, GCBlocks.MOON_GLASS_PANE);

        // ORES
        generator.createTrivialCube(GCBlocks.MOON_IRON_ORE);
        generator.createTrivialCube(GCBlocks.MARS_IRON_ORE);
        generator.createTrivialCube(GCBlocks.ASTEROID_IRON_ORE);
        generator.createTrivialCube(GCBlocks.VENUS_IRON_ORE);

        generator.createTrivialCube(GCBlocks.MOON_COPPER_ORE);
        generator.createTrivialCube(GCBlocks.LUNASLATE_COPPER_ORE);
        generator.createTrivialCube(GCBlocks.MARS_COPPER_ORE);
        generator.createTrivialCube(GCBlocks.ASTEROID_COPPER_ORE);
        generator.createTrivialCube(GCBlocks.VENUS_COPPER_ORE);

        generator.createTrivialCube(GCBlocks.SILICON_ORE);
        generator.createTrivialCube(GCBlocks.DEEPSLATE_SILICON_ORE);
        generator.createTrivialCube(GCBlocks.MOON_SILICON_ORE);
        generator.createTrivialCube(GCBlocks.MARS_SILICON_ORE);
        generator.createTrivialCube(GCBlocks.ASTEROID_SILICON_ORE);
        generator.createTrivialCube(GCBlocks.VENUS_SILICON_ORE);

        generator.createTrivialCube(GCBlocks.TIN_ORE);
        generator.createTrivialCube(GCBlocks.DEEPSLATE_TIN_ORE);
        generator.createTrivialCube(GCBlocks.MOON_TIN_ORE);
        generator.createTrivialCube(GCBlocks.LUNASLATE_TIN_ORE);
        generator.createTrivialCube(GCBlocks.MARS_TIN_ORE);
        generator.createTrivialCube(GCBlocks.VENUS_TIN_ORE);

        generator.createTrivialCube(GCBlocks.ALUMINUM_ORE);
        generator.createTrivialCube(GCBlocks.DEEPSLATE_ALUMINUM_ORE);
        generator.createTrivialCube(GCBlocks.MOON_ALUMINUM_ORE);
        generator.createTrivialCube(GCBlocks.MARS_ALUMINUM_ORE);
        generator.createTrivialCube(GCBlocks.ASTEROID_ALUMINUM_ORE);
        generator.createTrivialCube(GCBlocks.VENUS_ALUMINUM_ORE);

        generator.createTrivialCube(GCBlocks.NIOBIUM_ORE);
        generator.createTrivialCube(GCBlocks.DEEPSLATE_NIOBIUM_ORE);
        generator.createTrivialCube(GCBlocks.MOON_NIOBIUM_ORE);
        generator.createTrivialCube(GCBlocks.MARS_NIOBIUM_ORE);
        generator.createTrivialCube(GCBlocks.ASTEROID_NIOBIUM_ORE);
        generator.createTrivialCube(GCBlocks.VENUS_NIOBIUM_ORE);

        generator.createTrivialCube(GCBlocks.MOON_GOLD_ORE);
        generator.createTrivialCube(GCBlocks.MARS_GOLD_ORE);
        generator.createTrivialCube(GCBlocks.ASTEROID_GOLD_ORE);
        generator.createTrivialCube(GCBlocks.VENUS_GOLD_ORE);

        generator.createTrivialCube(GCBlocks.MOON_REDSTONE_ORE);
        generator.createTrivialCube(GCBlocks.MARS_REDSTONE_ORE);
        generator.createTrivialCube(GCBlocks.ASTEROID_REDSTONE_ORE);
        generator.createTrivialCube(GCBlocks.VENUS_REDSTONE_ORE);

        generator.createTrivialCube(GCBlocks.MARS_GRAPHITE_ORE);
        generator.createTrivialCube(GCBlocks.ASTEROID_GRAPHITE_ORE);

        generator.createTrivialCube(GCBlocks.MOON_CHEESE_ORE);

        generator.createTrivialCube(GCBlocks.LUNAR_SAPPHIRE_ORE);

        generator.createTrivialCube(GCBlocks.DESH_ORE);

        generator.createTrivialCube(GCBlocks.ILMENITE_ORE);
        generator.createTrivialCube(GCBlocks.MOON_ILMENITE_ORE);
        generator.createTrivialCube(GCBlocks.MARS_TITANIUM_ORE);
        generator.createTrivialCube(GCBlocks.VENUS_TITANIUM_ORE);

        generator.createTrivialCube(GCBlocks.GALENA_ORE);

        generator.createTrivialCube(GCBlocks.SOLAR_ORE);

        this.createOlivineCluster(generator, GCBlocks.OLIVINE_CLUSTER);
        generator.createSimpleFlatItemModel(GCBlocks.OLIVINE_CLUSTER, "_vertical");
        generator.createTrivialCube(GCBlocks.OLIVINE_BASALT);
        generator.createTrivialCube(GCBlocks.RICH_OLIVINE_BASALT);

        // COMPACT MINERAL BLOCKS
        generator.createTrivialCube(GCBlocks.SILICON_BLOCK);
        generator.createTrivialCube(GCBlocks.METEORIC_IRON_BLOCK);
        generator.createTrivialCube(GCBlocks.DESH_BLOCK);
        generator.createTrivialCube(GCBlocks.ALUMINUM_BLOCK);
        generator.createTrivialCube(GCBlocks.TIN_BLOCK);
        generator.createTrivialCube(GCBlocks.TITANIUM_BLOCK);
        generator.createTrivialCube(GCBlocks.LEAD_BLOCK);
        generator.createTrivialCube(GCBlocks.NIOBIUM_BLOCK);
        generator.createTrivialCube(GCBlocks.FERRONIOBIUM_BLOCK);
        generator.createTrivialCube(GCBlocks.PALLADIUM_BLOCK);
        generator.createTrivialCube(GCBlocks.MAGNESIUM_BLOCK);
        generator.createTrivialCube(GCBlocks.URANIUM_BLOCK);
        generator.createTrivialCube(GCBlocks.LONSDALEITE_BLOCK);
        generator.createTrivialCube(GCBlocks.LUNAR_SAPPHIRE_BLOCK);
        generator.createTrivialCube(GCBlocks.RAW_METEORIC_IRON_BLOCK);
        generator.createTrivialCube(GCBlocks.RAW_DESH_BLOCK);
        generator.createTrivialCube(GCBlocks.RAW_ALUMINUM_BLOCK);
        generator.createTrivialCube(GCBlocks.RAW_TIN_BLOCK);
        generator.createTrivialCube(GCBlocks.RAW_TITANIUM_BLOCK);
        generator.createTrivialCube(GCBlocks.RAW_LEAD_BLOCK);
        generator.createTrivialCube(GCBlocks.RAW_NIOBIUM_BLOCK);
        generator.createTrivialCube(GCBlocks.RAW_PALLADIUM_BLOCK);
        generator.createTrivialCube(GCBlocks.RAW_MAGNESIUM_BLOCK);
        generator.createTrivialCube(GCBlocks.RAW_URANIUM_BLOCK);

        // CHEESE BLOCKS
        generator.createTrivialCube(GCBlocks.MOON_CHEESE_BLOCK);
        generator.createAxisAlignedPillarBlock(GCBlocks.MOON_CHEESE_LOG, TexturedModel.COLUMN);
        generator.createTrivialCube(GCBlocks.MOON_CHEESE_LEAVES);

        this.createCheeseWheel(generator);
        this.createCandleCheeseWheel(generator, Blocks.CANDLE, GCBlocks.CANDLE_MOON_CHEESE_WHEEL);
        this.createCandleCheeseWheel(generator, Blocks.WHITE_CANDLE, GCBlocks.WHITE_CANDLE_MOON_CHEESE_WHEEL);
        this.createCandleCheeseWheel(generator, Blocks.ORANGE_CANDLE, GCBlocks.ORANGE_CANDLE_MOON_CHEESE_WHEEL);
        this.createCandleCheeseWheel(generator, Blocks.MAGENTA_CANDLE, GCBlocks.MAGENTA_CANDLE_MOON_CHEESE_WHEEL);
        this.createCandleCheeseWheel(generator, Blocks.LIGHT_BLUE_CANDLE, GCBlocks.LIGHT_BLUE_CANDLE_MOON_CHEESE_WHEEL);
        this.createCandleCheeseWheel(generator, Blocks.YELLOW_CANDLE, GCBlocks.YELLOW_CANDLE_MOON_CHEESE_WHEEL);
        this.createCandleCheeseWheel(generator, Blocks.LIME_CANDLE, GCBlocks.LIME_CANDLE_MOON_CHEESE_WHEEL);
        this.createCandleCheeseWheel(generator, Blocks.PINK_CANDLE, GCBlocks.PINK_CANDLE_MOON_CHEESE_WHEEL);
        this.createCandleCheeseWheel(generator, Blocks.GRAY_CANDLE, GCBlocks.GRAY_CANDLE_MOON_CHEESE_WHEEL);
        this.createCandleCheeseWheel(generator, Blocks.LIGHT_GRAY_CANDLE, GCBlocks.LIGHT_GRAY_CANDLE_MOON_CHEESE_WHEEL);
        this.createCandleCheeseWheel(generator, Blocks.CYAN_CANDLE, GCBlocks.CYAN_CANDLE_MOON_CHEESE_WHEEL);
        this.createCandleCheeseWheel(generator, Blocks.PURPLE_CANDLE, GCBlocks.PURPLE_CANDLE_MOON_CHEESE_WHEEL);
        this.createCandleCheeseWheel(generator, Blocks.BLUE_CANDLE, GCBlocks.BLUE_CANDLE_MOON_CHEESE_WHEEL);
        this.createCandleCheeseWheel(generator, Blocks.BROWN_CANDLE, GCBlocks.BROWN_CANDLE_MOON_CHEESE_WHEEL);
        this.createCandleCheeseWheel(generator, Blocks.GREEN_CANDLE, GCBlocks.GREEN_CANDLE_MOON_CHEESE_WHEEL);
        this.createCandleCheeseWheel(generator, Blocks.RED_CANDLE, GCBlocks.RED_CANDLE_MOON_CHEESE_WHEEL);
        this.createCandleCheeseWheel(generator, Blocks.BLACK_CANDLE, GCBlocks.BLACK_CANDLE_MOON_CHEESE_WHEEL);

        // MOON VILLAGER SPECIAL
        generator.copyModel(Blocks.CARTOGRAPHY_TABLE, GCBlocks.LUNAR_CARTOGRAPHY_TABLE);

        // MISC WORLD GEN
        this.createCavernousVines(generator);
        this.createMoonShrubs(generator);
        this.createMoonWeed(generator);
        this.createMoonTangle(generator);
        generator.createTrivialCube(GCBlocks.MOON_MOSS);
        generator.createDoor(GCBlocks.METEORIC_IRON_DOOR);

        // DUMMY
        generator.createAirLikeBlock(GCBlocks.SOLAR_PANEL_PART, GCItems.COMPRESSED_STEEL);
        generator.createAirLikeBlock(GCBlocks.MACHINE_PART, GCItems.COMPRESSED_STEEL);

        // MISC MACHINES
        generator.createNonTemplateModelBlock(GCBlocks.PLAYER_TRANSPORT_TUBE);

        // =========================================================================
        // GC5 v4 100% 3D HIBRIDO NASA/SPACEX MACHINE FLEET (ALL 54 MACHINES)
        // =========================================================================
        createV4CoalGenerator(generator);
        createV4ActiveMachine(generator, GCBlocks.BASIC_SOLAR_PANEL);
        createV4ActiveMachine(generator, GCBlocks.ADVANCED_SOLAR_PANEL);
        createV4ActiveMachine(generator, GCBlocks.GEOTHERMAL_GENERATOR);
        createV4ResourceStorageBlock(generator, GCBlocks.ENERGY_STORAGE_MODULE);
        createV4FusionReactor(generator);
        createV4ActiveMachine(generator, GCBlocks.FUSION_CELL_SYNTHESIZER);

        createV4Compressor(generator);
        createV4ActiveMachine(generator, GCBlocks.ELECTRIC_COMPRESSOR);
        createV4ActiveMachine(generator, GCBlocks.ELECTRIC_FURNACE);
        createV4ActiveMachine(generator, GCBlocks.ELECTRIC_ARC_FURNACE);
        createV4ActiveMachine(generator, GCBlocks.CIRCUIT_FABRICATOR);
        createV4FoodCanner(generator);
        createV4ActiveMachine(generator, GCBlocks.ISOTOPIC_CENTRIFUGE);
        createV4ActiveMachine(generator, GCBlocks.WATER_PURIFIER);
        createV4StationWaterMonitor(generator);
        createV4WaterTank(generator);
        createV4BeamReceiver(generator);
        createV4BeamReflector(generator);
        createV4ActiveMachine(generator, GCBlocks.AERO_REFURBISHMENT_BENCH);

        createV4ActiveMachine(generator, GCBlocks.OXYGEN_COLLECTOR);
        createV4ActiveMachine(generator, GCBlocks.OXYGEN_COMPRESSOR);
        createV4ActiveMachine(generator, GCBlocks.OXYGEN_DECOMPRESSOR);
        createV4ResourceStorageBlock(generator, GCBlocks.OXYGEN_STORAGE_MODULE);
        createV4ActiveMachine(generator, GCBlocks.OXYGEN_SEALER);
        createV4ActiveMachine(generator, GCBlocks.OXYGEN_DETECTOR);
        generator.createTrivialCube(GCBlocks.TEMPORARY_SEALANT);
        createPressureGaugeModel(generator);
        createKlaxonAlarmModel(generator);
        createBulkheadDoorModel(generator);
        createMeteorDeflectorModel(generator);

        createV4ActiveMachine(generator, GCBlocks.RESEARCH_WORKBENCH);
        createV4ActiveMachine(generator, GCBlocks.OBSERVATORY_TELESCOPE);
        createV4ActiveMachine(generator, GCBlocks.GEOLOGICAL_ANALYZER);
        createV4ActiveMachine(generator, GCBlocks.ENVIRONMENTAL_TEST_CHAMBER);
        createV4ActiveMachine(generator, GCBlocks.ZERO_G_RESEARCH_CHAMBER);
        createV4ActiveMachine(generator, GCBlocks.AEROSPACE_RD_TERMINAL);
        createV4ActiveMachine(generator, GCBlocks.RESEARCH_DATA_LINK);
        createV4ActiveMachine(generator, GCBlocks.TELEMETRY_ANALYZER);

        createV4FuelLoader(generator);
        createV4ActiveMachine(generator, GCBlocks.CARGO_LOADER);
        createV4ActiveMachine(generator, GCBlocks.CARGO_UNLOADER);
        createV4ActiveMachine(generator, GCBlocks.LAUNCH_CONTROLLER);
        createV4ActiveMachine(generator, GCBlocks.STATION_CONTROLLER);
        createV4ActiveMachine(generator, GCBlocks.GRAVITY_NORMALIZER);
        this.createDockingPort(generator);

        generator.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(GCBlocks.FUSION_REACTOR_CASING, Constant.id("block/fusion_reactor_casing")));
        generator.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(GCBlocks.FUSION_MAGNET_COIL, Constant.id("block/fusion_magnet_coil")));
        generator.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(GCBlocks.FUSION_PLASMA_GLASS, Constant.id("block/fusion_plasma_glass")));

        generator.createNonTemplateModelBlock(GCBlocks.CRUDE_OIL);
        generator.createNonTemplateModelBlock(GCBlocks.FUEL);
        generator.createNonTemplateModelBlock(GCBlocks.SULFURIC_ACID);
        generator.createNonTemplateModelBlock(GCBlocks.LIQUID_OXYGEN);
        generator.createNonTemplateModelBlock(GCBlocks.LIQUID_HYDROGEN);
        generator.createNonTemplateModelBlock(GCBlocks.LIQUID_METHANE);
        generator.createNonTemplateModelBlock(GCBlocks.MONOPROPELLANT);
        generator.createNonTemplateModelBlock(GCBlocks.LIQUID_XENON);
        generator.createNonTemplateModelBlock(GCBlocks.LIQUID_N2O4);
        generator.createNonTemplateModelBlock(GCBlocks.LIQUID_NITROGEN);
        generator.createNonTemplateModelBlock(GCBlocks.LIQUID_HELIUM);
        generator.createNonTemplateModelBlock(GCBlocks.LIQUID_ARGON);
        generator.createNonTemplateModelBlock(GCBlocks.LIQUID_KRYPTON);
        generator.createAirLikeBlock(GCBlocks.PROPELLANT_GAS, GCItems.FLUID_CANISTER);

        generator.createTrivialCube(GCBlocks.AIR_LOCK_FRAME);
        this.createAirLockController(generator);

        this.createParachests(generator);
    }

    private static ResourceLocation machineV4Model(Block block, String suffix) {
        String id = BuiltInRegistries.BLOCK.getKey(block).getPath();
        return Constant.id("block/machine_v4/" + id + suffix);
    }

    private static void createV4ActiveMachine(BlockModelGenerators generator, Block block) {
        ResourceLocation idle = machineV4Model(block, "");
        ResourceLocation active = machineV4Model(block, "_active");
        ResourceLocation item = machineV4Model(block, "_item");
        PropertyDispatch.C2<Direction, Boolean> dispatch = PropertyDispatch.properties(
                BlockStateProperties.HORIZONTAL_FACING,
                MachineBlock.ACTIVE
        );
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            VariantProperties.Rotation rot = getRotationFromDirection(dir);
            dispatch.select(dir, false, Variant.variant().with(VariantProperties.MODEL, idle).with(VariantProperties.Y_ROT, rot));
            dispatch.select(dir, true, Variant.variant().with(VariantProperties.MODEL, active).with(VariantProperties.Y_ROT, rot));
        }
        generator.blockStateOutput.accept(MultiVariantGenerator.multiVariant(block).with(dispatch));
        generator.delegateItemModel(block, item);
    }

    private static void createV4StationWaterMonitor(BlockModelGenerators generator) {
        Block block = GCBlocks.STATION_WATER_MONITOR;
        ResourceLocation idle = machineV4Model(block, "");
        ResourceLocation active = machineV4Model(block, "_active");
        ResourceLocation item = machineV4Model(block, "_item");
        PropertyDispatch.C2<Direction, Boolean> dispatch = PropertyDispatch.properties(
                dev.galacticraft.mod.content.block.machine.StationWaterMonitorBlock.FACING,
                dev.galacticraft.mod.content.block.machine.StationWaterMonitorBlock.ACTIVE
        );
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            VariantProperties.Rotation rot = getRotationFromDirection(dir);
            dispatch.select(dir, false, Variant.variant().with(VariantProperties.MODEL, idle).with(VariantProperties.Y_ROT, rot));
            dispatch.select(dir, true, Variant.variant().with(VariantProperties.MODEL, active).with(VariantProperties.Y_ROT, rot));
        }
        generator.blockStateOutput.accept(MultiVariantGenerator.multiVariant(block).with(dispatch));
        generator.delegateItemModel(block, item);
    }

    private static void createV4WaterTank(BlockModelGenerators generator) {
        Block block = GCBlocks.WATER_TANK;
        MultiPartGenerator mp = MultiPartGenerator.multiPart(block)
                .with(Condition.condition().term(dev.galacticraft.mod.content.block.machine.WaterTankBlock.NORTH, false),
                        Variant.variant().with(VariantProperties.MODEL, Constant.id("block/machine_v4/water_tank_side_north")))
                .with(Condition.condition().term(dev.galacticraft.mod.content.block.machine.WaterTankBlock.SOUTH, false),
                        Variant.variant().with(VariantProperties.MODEL, Constant.id("block/machine_v4/water_tank_side_south")))
                .with(Condition.condition().term(dev.galacticraft.mod.content.block.machine.WaterTankBlock.EAST, false),
                        Variant.variant().with(VariantProperties.MODEL, Constant.id("block/machine_v4/water_tank_side_east")))
                .with(Condition.condition().term(dev.galacticraft.mod.content.block.machine.WaterTankBlock.WEST, false),
                        Variant.variant().with(VariantProperties.MODEL, Constant.id("block/machine_v4/water_tank_side_west")))
                .with(Condition.condition().term(dev.galacticraft.mod.content.block.machine.WaterTankBlock.UP, false),
                        Variant.variant().with(VariantProperties.MODEL, Constant.id("block/machine_v4/water_tank_cap_up")))
                .with(Condition.condition().term(dev.galacticraft.mod.content.block.machine.WaterTankBlock.DOWN, false),
                        Variant.variant().with(VariantProperties.MODEL, Constant.id("block/machine_v4/water_tank_cap_down")));
        generator.blockStateOutput.accept(mp);
        generator.delegateItemModel(block, Constant.id("block/machine_v4/water_tank_item"));
    }

    private static void createV4BeamReceiver(BlockModelGenerators generator) {
        Block block = GCBlocks.BEAM_RECEIVER;
        ResourceLocation idle = machineV4Model(block, "");
        ResourceLocation active = machineV4Model(block, "_active");
        ResourceLocation item = machineV4Model(block, "_item");
        PropertyDispatch.C2<Direction, Boolean> dispatch = PropertyDispatch.properties(
                dev.galacticraft.mod.content.block.machine.BeamReceiverBlock.FACING,
                dev.galacticraft.mod.content.block.machine.BeamReceiverBlock.ACTIVE
        );
        for (boolean isActive : new boolean[]{false, true}) {
            ResourceLocation model = isActive ? active : idle;
            dispatch.select(Direction.UP, isActive, Variant.variant().with(VariantProperties.MODEL, model));
            dispatch.select(Direction.DOWN, isActive, Variant.variant().with(VariantProperties.MODEL, model).with(VariantProperties.X_ROT, VariantProperties.Rotation.R180));
            dispatch.select(Direction.NORTH, isActive, Variant.variant().with(VariantProperties.MODEL, model).with(VariantProperties.X_ROT, VariantProperties.Rotation.R90));
            dispatch.select(Direction.SOUTH, isActive, Variant.variant().with(VariantProperties.MODEL, model).with(VariantProperties.X_ROT, VariantProperties.Rotation.R90).with(VariantProperties.Y_ROT, VariantProperties.Rotation.R180));
            dispatch.select(Direction.EAST, isActive, Variant.variant().with(VariantProperties.MODEL, model).with(VariantProperties.X_ROT, VariantProperties.Rotation.R90).with(VariantProperties.Y_ROT, VariantProperties.Rotation.R90));
            dispatch.select(Direction.WEST, isActive, Variant.variant().with(VariantProperties.MODEL, model).with(VariantProperties.X_ROT, VariantProperties.Rotation.R90).with(VariantProperties.Y_ROT, VariantProperties.Rotation.R270));
        }
        generator.blockStateOutput.accept(MultiVariantGenerator.multiVariant(block).with(dispatch));
        generator.delegateItemModel(block, item);
    }

    private static void createV4BeamReflector(BlockModelGenerators generator) {
        Block block = GCBlocks.BEAM_REFLECTOR;
        ResourceLocation idle = machineV4Model(block, "");
        ResourceLocation active = machineV4Model(block, "_active");
        ResourceLocation item = machineV4Model(block, "_item");
        PropertyDispatch.C1<Boolean> dispatch = PropertyDispatch.property(dev.galacticraft.mod.content.block.machine.BeamReflectorBlock.ACTIVE)
                .select(false, Variant.variant().with(VariantProperties.MODEL, idle))
                .select(true, Variant.variant().with(VariantProperties.MODEL, active));
        generator.blockStateOutput.accept(MultiVariantGenerator.multiVariant(block).with(dispatch));
        generator.delegateItemModel(block, item);
    }

    private static void createV4FusionReactor(BlockModelGenerators generator) {
        Block block = GCBlocks.HELIUM3_FUSION_REACTOR;
        ResourceLocation idle = machineV4Model(block, "");
        ResourceLocation active = machineV4Model(block, "_active");
        PropertyDispatch.C2<Direction, Boolean> dispatch = PropertyDispatch.properties(
                BlockStateProperties.HORIZONTAL_FACING,
                MachineBlock.ACTIVE
        );
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            VariantProperties.Rotation rot = getRotationFromDirection(dir);
            dispatch.select(dir, false, Variant.variant().with(VariantProperties.MODEL, idle).with(VariantProperties.Y_ROT, rot));
            dispatch.select(dir, true, Variant.variant().with(VariantProperties.MODEL, active).with(VariantProperties.Y_ROT, rot));
        }
        generator.blockStateOutput.accept(MultiVariantGenerator.multiVariant(block).with(dispatch));
        generator.delegateItemModel(block, idle);
    }

    private static void createV4CoalGenerator(BlockModelGenerators generator) {
        Block block = GCBlocks.COAL_GENERATOR;
        ResourceLocation idle = machineV4Model(block, "");
        ResourceLocation warming = machineV4Model(block, "_warming");
        ResourceLocation cooling = machineV4Model(block, "_cooling");
        ResourceLocation active = machineV4Model(block, "_active");
        PropertyDispatch.C3<Direction, Boolean, Boolean> dispatch = PropertyDispatch.properties(
                BlockStateProperties.HORIZONTAL_FACING,
                CoalGeneratorBlock.LIT,
                CoalGeneratorBlock.HOT
        );
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            VariantProperties.Rotation rot = getRotationFromDirection(dir);
            dispatch.select(dir, false, false, Variant.variant().with(VariantProperties.MODEL, idle).with(VariantProperties.Y_ROT, rot));
            dispatch.select(dir, true, false, Variant.variant().with(VariantProperties.MODEL, warming).with(VariantProperties.Y_ROT, rot));
            dispatch.select(dir, false, true, Variant.variant().with(VariantProperties.MODEL, cooling).with(VariantProperties.Y_ROT, rot));
            dispatch.select(dir, true, true, Variant.variant().with(VariantProperties.MODEL, active).with(VariantProperties.Y_ROT, rot));
        }
        generator.blockStateOutput.accept(MultiVariantGenerator.multiVariant(block).with(dispatch));
        generator.delegateItemModel(block, machineV4Model(block, "_item"));
    }

    private static void createV4Compressor(BlockModelGenerators generator) {
        Block block = GCBlocks.COMPRESSOR;
        ResourceLocation idle = machineV4Model(block, "");
        ResourceLocation lit = machineV4Model(block, "_lit");
        ResourceLocation active = machineV4Model(block, "_active");
        PropertyDispatch.C3<Direction, Boolean, Boolean> dispatch = PropertyDispatch.properties(
                BlockStateProperties.HORIZONTAL_FACING,
                MachineBlock.ACTIVE,
                CompressorBlock.LIT
        );
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            VariantProperties.Rotation rot = getRotationFromDirection(dir);
            dispatch.select(dir, false, false, Variant.variant().with(VariantProperties.MODEL, idle).with(VariantProperties.Y_ROT, rot));
            dispatch.select(dir, true, false, Variant.variant().with(VariantProperties.MODEL, idle).with(VariantProperties.Y_ROT, rot));
            dispatch.select(dir, false, true, Variant.variant().with(VariantProperties.MODEL, lit).with(VariantProperties.Y_ROT, rot));
            dispatch.select(dir, true, true, Variant.variant().with(VariantProperties.MODEL, active).with(VariantProperties.Y_ROT, rot));
        }
        generator.blockStateOutput.accept(MultiVariantGenerator.multiVariant(block).with(dispatch));
        generator.delegateItemModel(block, machineV4Model(block, "_item"));
    }

    private static void createV4FoodCanner(BlockModelGenerators generator) {
        Block block = GCBlocks.FOOD_CANNER;
        ResourceLocation empty = machineV4Model(block, "_empty");
        ResourceLocation can = machineV4Model(block, "_can");
        ResourceLocation active = machineV4Model(block, "_active");
        PropertyDispatch.C3<Direction, Boolean, Boolean> dispatch = PropertyDispatch.properties(
                BlockStateProperties.HORIZONTAL_FACING,
                MachineBlock.ACTIVE,
                FoodCannerBlock.CAN
        );
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            VariantProperties.Rotation rot = getRotationFromDirection(dir);
            dispatch.select(dir, false, false, Variant.variant().with(VariantProperties.MODEL, empty).with(VariantProperties.Y_ROT, rot));
            dispatch.select(dir, true, false, Variant.variant().with(VariantProperties.MODEL, empty).with(VariantProperties.Y_ROT, rot));
            dispatch.select(dir, false, true, Variant.variant().with(VariantProperties.MODEL, can).with(VariantProperties.Y_ROT, rot));
            dispatch.select(dir, true, true, Variant.variant().with(VariantProperties.MODEL, active).with(VariantProperties.Y_ROT, rot));
        }
        generator.blockStateOutput.accept(MultiVariantGenerator.multiVariant(block).with(dispatch));
        generator.delegateItemModel(block, machineV4Model(block, "_item"));
    }

    private static void createV4ResourceStorageBlock(BlockModelGenerators generator, Block block) {
        PropertyDispatch.C2<Direction, Integer> dispatch = PropertyDispatch.properties(
                BlockStateProperties.HORIZONTAL_FACING,
                ResourceStorageBlock.AMOUNT
        );
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            VariantProperties.Rotation rot = getRotationFromDirection(dir);
            for (int i = 0; i <= 8; i++) {
                ResourceLocation model = machineV4Model(block, i == 0 ? "_0" : "_" + i + "_active");
                dispatch.select(dir, i, Variant.variant().with(VariantProperties.MODEL, model).with(VariantProperties.Y_ROT, rot));
            }
        }
        generator.blockStateOutput.accept(MultiVariantGenerator.multiVariant(block).with(dispatch));
        generator.delegateItemModel(block, machineV4Model(block, "_item"));
    }

    private static void createV4FuelLoader(BlockModelGenerators generator) {
        Block block = GCBlocks.FUEL_LOADER;
        PropertyDispatch.C4<Direction, Integer, Boolean, Boolean> dispatch = PropertyDispatch.properties(
                BlockStateProperties.HORIZONTAL_FACING,
                FuelLoaderBlock.AMOUNT,
                MachineBlock.ACTIVE,
                FuelLoaderBlock.CONNECTED
        );
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            VariantProperties.Rotation rot = getRotationFromDirection(dir);
            for (int i = 0; i <= 9; i++) {
                ResourceLocation idleModel = machineV4Model(block, "_" + i);
                ResourceLocation activeModel = machineV4Model(block, "_" + i + "_active");
                dispatch.select(dir, i, false, false, Variant.variant().with(VariantProperties.MODEL, idleModel).with(VariantProperties.Y_ROT, rot));
                dispatch.select(dir, i, true, false, Variant.variant().with(VariantProperties.MODEL, activeModel).with(VariantProperties.Y_ROT, rot));
                dispatch.select(dir, i, false, true, Variant.variant().with(VariantProperties.MODEL, activeModel).with(VariantProperties.Y_ROT, rot));
                dispatch.select(dir, i, true, true, Variant.variant().with(VariantProperties.MODEL, activeModel).with(VariantProperties.Y_ROT, rot));
            }
        }
        generator.blockStateOutput.accept(MultiVariantGenerator.multiVariant(block).with(dispatch));
        generator.delegateItemModel(block, machineV4Model(block, "_item"));
    }

    private static void createWalkway(BlockModelGenerators generator, Block walkway, ResourceLocation pipeModel, ResourceLocation centerModel) {
        createWalkway(generator, walkway, pipeModel, centerModel, Constant.id("block/walkway"));
    }

    private static void createWalkway(BlockModelGenerators generator, Block walkway, ResourceLocation pipeModel, ResourceLocation centerModel, ResourceLocation walkwayPlatform) {
        MultiPartGenerator blockState = MultiPartGenerator.multiPart(walkway)
                .with(Variant.variant().with(VariantProperties.MODEL, pipeModel))
                .with(Variant.variant().with(VariantProperties.MODEL, centerModel))
                .with(Condition.condition().term(BlockStateProperties.FACING, Direction.UP), Variant.variant().with(VariantProperties.MODEL, walkwayPlatform))
                .with(Condition.condition().term(BlockStateProperties.FACING, Direction.DOWN), Variant.variant().with(VariantProperties.MODEL, walkwayPlatform).with(VariantProperties.X_ROT, VariantProperties.Rotation.R180))
                .with(Condition.condition().term(BlockStateProperties.FACING, Direction.NORTH), Variant.variant().with(VariantProperties.MODEL, walkwayPlatform).with(VariantProperties.X_ROT, VariantProperties.Rotation.R90))
                .with(Condition.condition().term(BlockStateProperties.FACING, Direction.SOUTH), Variant.variant().with(VariantProperties.MODEL, walkwayPlatform).with(VariantProperties.X_ROT, VariantProperties.Rotation.R270))
                .with(Condition.condition().term(BlockStateProperties.FACING, Direction.EAST), Variant.variant().with(VariantProperties.MODEL, walkwayPlatform).with(VariantProperties.Y_ROT, VariantProperties.Rotation.R90).with(VariantProperties.X_ROT, VariantProperties.Rotation.R90))
                .with(Condition.condition().term(BlockStateProperties.FACING, Direction.WEST), Variant.variant().with(VariantProperties.MODEL, walkwayPlatform).with(VariantProperties.Y_ROT, VariantProperties.Rotation.R90).with(VariantProperties.X_ROT, VariantProperties.Rotation.R270));
        generator.blockStateOutput.accept(blockState);
    }

    public static VariantProperties.Rotation getRotationFromDirection(Direction direction) {
        return switch (direction) {
            case DOWN, UP, NORTH -> VariantProperties.Rotation.R0;
            case SOUTH -> VariantProperties.Rotation.R180;
            case WEST -> VariantProperties.Rotation.R270;
            case EAST -> VariantProperties.Rotation.R90;
        };
    }

    private void createMoonTurf(BlockModelGenerators generator) {
        var block = GCBlocks.MOON_TURF;
        var textureMapping = new TextureMapping()
                .put(TextureSlot.BOTTOM, TextureMapping.getBlockTexture(GCBlocks.MOON_DIRT))
                .put(TextureSlot.TOP, TextureMapping.getBlockTexture(block, "_block_top"))
                .put(TextureSlot.SIDE, TextureMapping.getBlockTexture(block, "_block_side"));
        generator.createTrivialBlock(block, textureMapping, ModelTemplates.CUBE_BOTTOM_TOP);
    }

    private void createVaporSpout(BlockModelGenerators generator) {
        var textureMapping = new TextureMapping().put(TextureSlot.SIDE, TextureMapping.getBlockTexture(GCBlocks.SOFT_VENUS_ROCK)).put(TextureSlot.TOP, TextureMapping.getBlockTexture(GCBlocks.VAPOR_SPOUT, "_top"));
        generator.createTrivialBlock(GCBlocks.VAPOR_SPOUT, textureMapping, ModelTemplates.CUBE_TOP);
    }

    private void createAirLockController(BlockModelGenerators generator) {
        Block block = GCBlocks.AIR_LOCK_CONTROLLER;
        generator.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(block, Constant.id("block/machine_v4/air_lock_controller")));
        generator.delegateItemModel(block, Constant.id("block/machine_v4/air_lock_controller_item"));
    }

    private void createRocketWorkbench(BlockModelGenerators generator) {
        var block = GCBlocks.ROCKET_WORKBENCH;
        var textureMapping = new TextureMapping()
                .put(TextureSlot.BOTTOM, TextureMapping.getBlockTexture(block, "_bottom"))
                .put(TextureSlot.TOP, TextureMapping.getBlockTexture(block, "_top"))
                .put(TextureSlot.SIDE, TextureMapping.getBlockTexture(block, "_side"));
        ResourceLocation resourceLocation = ModelTemplates.CUBE_BOTTOM_TOP.create(block, textureMapping, generator.modelOutput);

        generator.blockStateOutput.accept(MultiVariantGenerator.multiVariant(block).with(PropertyDispatch.property(RocketWorkbench.FACING)
                .generate(dir -> Variant.variant()
                        .with(VariantProperties.Y_ROT, getRotationFromDirection(dir))
                        .with(VariantProperties.MODEL, resourceLocation))
        ));
        generator.skipAutoItemBlock(block);
    }

    private void createParachests(BlockModelGenerators generator) {
        var para = MultiPartGenerator.multiPart(GCBlocks.PARACHEST);
        Direction.Plane.HORIZONTAL.forEach(state -> {
            para.with(Condition.condition().term(ParachestBlock.FACING, state), Variant.variant()
                    .with(VariantProperties.Y_ROT, getRotationFromDirection(state))
                    .with(VariantProperties.MODEL, ResourceLocation.parse("galacticraft:block/parachest/parachest")));
        });
        GCBlocks.PARACHEST.getStateDefinition().getPossibleStates().forEach(state -> {
            para.with(Condition.condition().term(ParachestBlock.FACING, state.getValue(ParachestBlock.FACING)).term(ParachestBlock.COLOR, state.getValue(ParachestBlock.COLOR)), Variant.variant()
                    .with(VariantProperties.Y_ROT, getRotationFromDirection(state.getValue(ParachestBlock.FACING)))
                    .with(VariantProperties.MODEL, ResourceLocation.parse("galacticraft:block/parachest/" + state.getValue(ParachestBlock.COLOR) + "_chute")));
        });
        generator.blockStateOutput.accept(para);
    }

    private void createAutoGeneratedModel(BlockModelGenerators generator, Block block, ResourceLocation id) {
        generator.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(block, id));
    }

    private void createIronGrating(BlockModelGenerators generator) {
        var block = GCBlocks.IRON_GRATING;
        generator.blockStateOutput.accept(MultiVariantGenerator.multiVariant(block)
                .with(PropertyDispatch.property(IronGratingBlock.STATE)
                        .select(IronGratingBlock.State.LOWER, Variant.variant().with(VariantProperties.MODEL, ModelLocationUtils.getModelLocation(block, "_lower")))
                        .select(IronGratingBlock.State.UPPER, Variant.variant().with(VariantProperties.MODEL, ModelLocationUtils.getModelLocation(block, "_upper")))));
        generator.delegateItemModel(block, ModelLocationUtils.getModelLocation(block, "_lower"));
    }

    private void detailedWall(BlockModelGenerators generator, Block base, Block wall) {
        // TODO: unique textures for the top and bottom of walls rather than using the base block textures?
        var mapping = GCModelProvider.detailedTexture(base);
        var wallPost = GCModelTemplates.DETAILED_WALL_POST.create(wall, mapping, generator.modelOutput);
        var wallLowSide = GCModelTemplates.DETAILED_WALL_LOW_SIDE.create(wall, mapping, generator.modelOutput);
        var wallTallSide = GCModelTemplates.DETAILED_WALL_TALL_SIDE.create(wall, mapping, generator.modelOutput);
        generator.blockStateOutput.accept(BlockModelGenerators.createWall(wall, wallPost, wallLowSide, wallTallSide));
        var wallInventory = GCModelTemplates.DETAILED_WALL_INVENTORY.create(wall, mapping, generator.modelOutput);
        generator.delegateItemModel(wall, wallInventory);
    }

    private static void createRotatedDelegate(BlockModelGenerators generator, Block block) {
        generator.blockStateOutput.accept(BlockModelGenerators.createRotatedVariant(block, ModelLocationUtils.getModelLocation(block)));
    }

    public static ResourceLocation getMachineModelLocation(Block block) {
        ResourceLocation resourceLocation = BuiltInRegistries.BLOCK.getKey(block);
        return resourceLocation.withPrefix("machine/");
    }

    private static void createMachineDelegate(BlockModelGenerators generator, Block block) { //todo: look into why we need this prefix
        generator.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(block, getMachineModelLocation(block)));
    }

    @Override
    public void generateItemModels(ItemModelGenerators generator) {
        // MODULAR VEHICLES (PHASE 1) — dedicated bespoke 16x16 Jappa-style textures
        generator.generateFlatItem(GCItems.VEHICLE_CRATE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.VEHICLE_WRENCH, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.SCOUT_ROVER_CHASSIS, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.UTILITY_BUGGY_CHASSIS, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.HEAVY_HAULER_CHASSIS, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.ROCKET_TRANSPORTER_CHASSIS, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.STANDARD_WHEEL_SET, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.HEAVY_TRACKS, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.ROCKER_BOGIE_6X6, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.BATTERY_BANK, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.SOLAR_ARRAY_MODULE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.RTG_CORE_MODULE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.LOX_FUEL_ENGINE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.PILOT_COCKPIT_SEAT, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.PASSENGER_SEAT, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.CREW_BENCH_SEAT, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.CARGO_RACK_BAY, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.HEAVY_CARGO_CONTAINER, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.CAMERA_MAST_360, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.GEOLOGICAL_DRILL_ARM, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.AI_CORE_MODULE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.GAUGE_SPEEDOMETER, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.GAUGE_BATTERY_FUEL, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.GAUGE_ATMOSPHERE_O2, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.GAUGE_COMPASS_NAV, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.GAUGE_HORIZON_RADAR, ModelTemplates.FLAT_ITEM);

        // MODULAR VEHICLES (PHASE 2 ROTORCRAFT) — bespoke 16x16 Jappa-style textures
        generator.generateFlatItem(GCItems.DRONE_REMOTE_CONTROLLER, ModelTemplates.FLAT_ITEM);

        // ADAPTIVE PLATFORM UPGRADES (18 ITEMS) — inherit 3D industrial socket pedestal model until dedicated icon polish pass
        ResourceLocation socketModelId = ModelLocationUtils.getModelLocation(GCBlocks.PLATFORM_UPGRADE_SOCKET);
        for (var upgradeItem : GCItems.allPlatformUpgradeItems()) {
            generator.output.accept(
                    ModelLocationUtils.getModelLocation(upgradeItem),
                    new DelegatedModel(socketModelId)
            );
        }

        // ENDGAME T4 CAMPUS LAB CONSTRUCTION KITS
        ResourceLocation hangarModelId = ModelLocationUtils.getModelLocation(GCBlocks.HANGAR_TERMINAL);
        for (var labKit : GCItems.allCampusLabKitItems()) {
            generator.output.accept(
                    ModelLocationUtils.getModelLocation(labKit),
                    new DelegatedModel(hangarModelId)
            );
        }

        // AEROSPACE DATAPAD OS ANTENNA MODULES (MK I - MK III)
        generator.generateFlatItem(GCItems.DATAPAD_ANTENNA_MK1, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.DATAPAD_ANTENNA_MK2, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.DATAPAD_ANTENNA_MK3, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.MICRO_DRONE_CHASSIS, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.LIGHT_HELICOPTER_CHASSIS, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.HEAVY_VTOL_CHASSIS, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.COAXIAL_MARS_ROTOR, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.HEAVY_LIFT_ROTOR, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.VTOL_THRUSTER, ModelTemplates.FLAT_ITEM);

        // MODULAR VEHICLES (PHASE 3 FIXED-WING AIRPLANES) — bespoke 16x16 Jappa-style textures
        generator.generateFlatItem(GCItems.LIGHT_AIRPLANE_CHASSIS, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.CARGO_AIRPLANE_CHASSIS, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.STANDARD_AIRPLANE_WING, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.HIGH_ASPECT_MARS_WING, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.HEAVY_CARGO_WING, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.ELECTRIC_PROPELLER, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.HIGH_SPEED_DUCTED_FAN, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.RETRACTABLE_LANDING_GEAR, ModelTemplates.FLAT_ITEM);

        // MODULAR VEHICLES (PHASE 5 ASTRO MINER) — bespoke 16x16 Jappa-style textures
        generator.generateFlatItem(GCItems.ASTRO_MINER_CHASSIS, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.ION_THRUSTER_POD, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.MINING_LASER_MK1, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.PLASMA_MINING_LASER, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.ORE_HOPPER_BAY, ModelTemplates.FLAT_ITEM);

        // MATERIALS
        generator.generateFlatItem(GCItems.SILICON, ModelTemplates.FLAT_ITEM);

        generator.generateFlatItem(GCItems.RAW_METEORIC_IRON, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.METEORIC_IRON_INGOT, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.METEORIC_IRON_NUGGET, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.COMPRESSED_METEORIC_IRON, ModelTemplates.FLAT_ITEM);

        generator.generateFlatItem(GCItems.RAW_DESH, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.DESH_INGOT, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.DESH_NUGGET, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.COMPRESSED_DESH, ModelTemplates.FLAT_ITEM);

        generator.generateFlatItem(GCItems.RAW_LEAD, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.LEAD_INGOT, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.LEAD_NUGGET, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.COMPRESSED_LEAD, ModelTemplates.FLAT_ITEM);

        generator.generateFlatItem(GCItems.RAW_NIOBIUM, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.NIOBIUM_OXIDE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.FERRONIOBIUM_INGOT, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.COMPRESSED_FERRONIOBIUM, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.NIOBIUM_INGOT, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.NIOBIUM_NUGGET, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.COMPRESSED_NIOBIUM, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.SUPERCONDUCTING_COIL, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.CARBON_FIBER_PLATE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.ABLATIVE_HEAT_TILE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.SOFI_INSULATION, ModelTemplates.FLAT_ITEM);

        generator.generateFlatItem(GCItems.RAW_PALLADIUM, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.PALLADIUM_INGOT, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.COMPRESSED_PALLADIUM, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.METALLIC_HYDROGEN_CELL, ModelTemplates.FLAT_ITEM);

        generator.generateFlatItem(GCItems.RAW_MAGNESIUM, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.MAGNESIUM_INGOT, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.COMPRESSED_MAGNESIUM, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.HELIUM3_CELL, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.HELIUM3_FUSION_CELL, ModelTemplates.FLAT_ITEM);

        generator.generateFlatItem(GCItems.LONSDALEITE_GEM, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.RAW_URANIUM, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.URANIUM_INGOT, ModelTemplates.FLAT_ITEM);

        generator.generateFlatItem(GCItems.SUPERIONIC_ICE_CRYSTAL, ModelTemplates.FLAT_ITEM);

        generator.generateFlatItem(GCItems.RAW_ALUMINUM, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.ALUMINUM_INGOT, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.ALUMINUM_NUGGET, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.COMPRESSED_ALUMINUM, ModelTemplates.FLAT_ITEM);

        generator.generateFlatItem(GCItems.RAW_TIN, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.TIN_INGOT, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.TIN_NUGGET, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.COMPRESSED_TIN, ModelTemplates.FLAT_ITEM);

        generator.generateFlatItem(GCItems.RAW_TITANIUM, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.TITANIUM_INGOT, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.TITANIUM_NUGGET, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.COMPRESSED_TITANIUM, ModelTemplates.FLAT_ITEM);

        generator.generateFlatItem(GCItems.STEEL_INGOT, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.BRONZE_INGOT, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.COMPRESSED_BRONZE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.COMPRESSED_COPPER, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.COMPRESSED_IRON, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.COMPRESSED_STEEL, ModelTemplates.FLAT_ITEM);

        generator.generateFlatItem(GCItems.LUNAR_SAPPHIRE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.OLIVINE_SHARD, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.DESH_STICK, ModelTemplates.FLAT_HANDHELD_ITEM);
        generator.generateFlatItem(GCItems.CARBON_FRAGMENTS, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.SOLAR_DUST, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.BASIC_WAFER, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.ADVANCED_WAFER, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.BEAM_CORE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.CARBON_WATER_FILTER, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.COMPOSITE_RO_FILTER, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.ADVANCED_CERAMIC_FILTER, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.CANVAS, ModelTemplates.FLAT_ITEM);

        generator.generateFlatItem(GCItems.FLUID_MANIPULATOR, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.OXYGEN_CONCENTRATOR, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.OXYGEN_FAN, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.OXYGEN_VENT, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.SENSOR_LENS, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.BLUE_SOLAR_WAFER, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.SINGLE_SOLAR_MODULE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.FULL_SOLAR_PANEL, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.SOLAR_ARRAY_WAFER, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.SOLAR_ARRAY_PANEL, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.STEEL_POLE, ModelTemplates.FLAT_HANDHELD_ITEM);
        generator.generateFlatItem(GCItems.COPPER_CANISTER, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.TIN_CANISTER, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.THERMAL_CLOTH, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.ISOTHERMAL_FABRIC, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.ATMOSPHERIC_VALVE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.AMBIENT_THERMAL_CONTROLLER, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.THERMAL_HEATING_COIL, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.ACTUATOR_MODULE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.AEROSPACE_REPAIR_KIT, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.LEAK_DETECTOR, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.EMERGENCY_SEALANT, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.EM_SHIELDING_UPGRADE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCBlocks.BULKHEAD_DOOR.asItem(), ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.RADIOISOTOPE_CORE, ModelTemplates.FLAT_ITEM);

        // BENCH-SPECIFIC LABORATORY UPGRADES
        generator.generateFlatItem(GCItems.OPTICAL_ACHROMAT_LENS, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.SAPPHIRE_CASSEGRAIN_MIRROR, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.LONSDALEITE_PRIMARY_MIRROR, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.EQUATORIAL_SIDEREAL_DRIVE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.ADAPTIVE_OPTICS_ACTUATOR, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.INFRARED_BOLOMETER_ARRAY, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.PRECISION_VERNIER_CALIPER, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.OPTICAL_BLUEPRINT_PROJECTOR, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.CAD_HOLOGRAPHIC_STYLUS, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.TUNABLE_DIODE_LASER, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.UV_EXCIMER_LASER, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.DIFFRACTION_GRATING_PRISM, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.QUADRUPOLE_MASS_FILTER, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.TURBOMOLECULAR_VACUUM_PUMP, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.HYPERBARIC_PISTON_MANIFOLD, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.REGENERATIVE_THERMAL_EXCHANGER, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.ABLATIVE_ACID_LINER, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.ELECTROMAGNETIC_STABILIZER_RING, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.SUPERCONDUCTING_CONFINEMENT_COIL, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.GYROSCOPIC_DAMPENING_GIMBAL, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.HELIUM_DILUTION_CRYOSTAT, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.LOW_NOISE_RF_AMPLIFIER, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.DEEP_SPACE_KA_BAND_FEED, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.PHASE_LOCKED_LOOP_MODULE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.LASER_COMM_TRANSPONDER, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.TELEMETRY_COPROCESSOR_CARD, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.QUANTUM_ARCHIVE_CORE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.BLANK_DATA_DRIVE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.RECORDED_DATA_DRIVE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.BLANK_SCHEMATIC_DISC, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.ORBITAL_SURVEY_MAP, ModelTemplates.FLAT_ITEM);
        this.createBuiltinEntityItem(generator, GCItems.AEROSPACE_MANUAL);
        this.createBuiltinEntityItem(generator, GCItems.MULTIBLOCK_PREVIEW);

        for (Item flag : GCItems.FLAGS.colorMap().values()) {
            GCModelTemplates.FLAG_INVENTORY.create(ModelLocationUtils.getModelLocation(flag), new TextureMapping(), generator.output);
        }

        GCModelTemplates.PIPE_INVENTORY.create(ModelLocationUtils.getModelLocation(GCBlocks.ALUMINUM_WIRE.asItem()), TextureMapping.layer0(GCBlocks.ALUMINUM_WIRE), generator.output);
        GCModelTemplates.HEAVY_PIPE_INVENTORY.create(ModelLocationUtils.getModelLocation(GCBlocks.HEAVY_ALUMINUM_WIRE.asItem()), TextureMapping.layer0(GCBlocks.HEAVY_ALUMINUM_WIRE), generator.output);
        for (Block pipe : GCBlocks.GLASS_FLUID_PIPES.values()) {
            GCModelTemplates.PIPE_INVENTORY.create(ModelLocationUtils.getModelLocation(pipe.asItem()), TextureMapping.layer0(pipe), generator.output);
        }

        GCModelTemplates.WALKWAY_INVENTORY.create(ModelLocationUtils.getModelLocation(GCBlocks.WALKWAY.asItem()), TextureMapping.defaultTexture(Constant.id("block/walkway_connector")), generator.output);
        GCModelTemplates.WALKWAY_INVENTORY.create(ModelLocationUtils.getModelLocation(GCBlocks.FLUID_PIPE_WALKWAY.asItem()), TextureMapping.defaultTexture(Constant.id("block/glass_fluid_pipe")), generator.output);
        GCModelTemplates.WALKWAY_INVENTORY.create(ModelLocationUtils.getModelLocation(GCBlocks.WIRE_WALKWAY.asItem()), TextureMapping.defaultTexture(Constant.id("block/aluminum_wire")), generator.output);
        GCModelTemplates.HEAVY_WALKWAY_INVENTORY.create(ModelLocationUtils.getModelLocation(GCBlocks.HEAVY_WIRE_WALKWAY.asItem()), TextureMapping.defaultTexture(Constant.id("block/heavy_aluminum_wire")), generator.output);

        // FOOD
        generator.generateFlatItem(GCItems.MOON_CHEESE_CURD, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.MOON_CHEESE_SLICE, ModelTemplates.FLAT_ITEM);

        generator.generateFlatItem(GCItems.CRACKER, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.CHEESE_CRACKER, ModelTemplates.FLAT_ITEM);

        generator.generateFlatItem(GCItems.BURGER_BUN, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.GROUND_BEEF, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.BEEF_PATTY, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.CHEESEBURGER, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.MOON_TANGLE_FRUIT, ModelTemplates.FLAT_ITEM);

        // ROCKET PLATES
        generator.generateFlatItem(GCItems.TIER_1_HEAVY_DUTY_PLATE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.TIER_2_HEAVY_DUTY_PLATE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.TIER_3_HEAVY_DUTY_PLATE, ModelTemplates.FLAT_ITEM);

        generator.generateFlatItem(GCItems.THROWABLE_METEOR_CHUNK, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.HOT_THROWABLE_METEOR_CHUNK, ModelTemplates.FLAT_ITEM);

        // ARMOR
        for (var item : BuiltInRegistries.ITEM.asLookup().filterElements(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(Constant.MOD_ID)).listElements().map(Holder::value).toList()) {
            if (item == GCItems.SENSOR_GLASSES || item == GCItems.AEROSPACE_VISOR || item instanceof dev.galacticraft.mod.content.item.SpaceSuitArmorItem) {
                continue;
            }
            if (item instanceof ArmorItem armorItem) {
                generator.generateArmorTrims(armorItem);
            }
        }

        generator.generateFlatItem(GCItems.SENSOR_GLASSES, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.AEROSPACE_VISOR, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.EVA_RCS_TANK, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.INFINITE_RCS_TANK, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.NITROGEN_TANK, ModelTemplates.FLAT_ITEM);

        // DUAL-LINE 3D SPACE SUITS (2 IVA + 4 EVA)
        generator.generateFlatItem(GCItems.IVA_FLIGHT_HELMET, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.IVA_FLIGHT_CHESTPLATE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.IVA_FLIGHT_LEGGINGS, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.IVA_FLIGHT_BOOTS, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.IVA_ATMOS_HELMET, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.IVA_ATMOS_CHESTPLATE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.IVA_ATMOS_LEGGINGS, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.IVA_ATMOS_BOOTS, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.EVA_ORBITAL_HELMET, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.EVA_ORBITAL_CHESTPLATE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.EVA_ORBITAL_LEGGINGS, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.EVA_ORBITAL_BOOTS, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.CRYO_THERMAL_HELMET, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.CRYO_THERMAL_CHESTPLATE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.CRYO_THERMAL_LEGGINGS, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.CRYO_THERMAL_BOOTS, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.HYPERBARIC_HAZARD_HELMET, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.HYPERBARIC_HAZARD_CHESTPLATE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.HYPERBARIC_HAZARD_LEGGINGS, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.HYPERBARIC_HAZARD_BOOTS, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.MK4_DEEP_SPACE_HELMET, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.MK4_DEEP_SPACE_CHESTPLATE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.MK4_DEEP_SPACE_LEGGINGS, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.MK4_DEEP_SPACE_BOOTS, ModelTemplates.FLAT_ITEM);

        // SPACE SUIT MODULES & ANTI-RADIATION MEDICAL ITEMS
        generator.generateFlatItem(GCItems.PRESSURE_SEAL_MK1, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.PRESSURE_SEAL_MK2, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.THERMAL_REGULATOR_MK1, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.THERMAL_REGULATOR_MK2, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.CRYO_HEATER_MODULE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.RADIATION_SHIELD_MK1, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.RADIATION_SHIELD_MK2, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.ACID_NEUTRALIZER_MODULE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.SUIT_CAPACITOR_MODULE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.ANTI_RADIATION_PILL, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.RAD_AWAY_INJECTOR, ModelTemplates.FLAT_ITEM);

        // TOOLS + WEAPONS
        generator.generateFlatItem(GCItems.HEAVY_DUTY_SWORD, ModelTemplates.FLAT_HANDHELD_ITEM);
        generator.generateFlatItem(GCItems.HEAVY_DUTY_SHOVEL, ModelTemplates.FLAT_HANDHELD_ITEM);
        generator.generateFlatItem(GCItems.HEAVY_DUTY_PICKAXE, ModelTemplates.FLAT_HANDHELD_ITEM);
        generator.generateFlatItem(GCItems.HEAVY_DUTY_AXE, ModelTemplates.FLAT_HANDHELD_ITEM);
        generator.generateFlatItem(GCItems.HEAVY_DUTY_HOE, ModelTemplates.FLAT_HANDHELD_ITEM);

        generator.generateFlatItem(GCItems.DESH_SWORD, ModelTemplates.FLAT_HANDHELD_ITEM);
        generator.generateFlatItem(GCItems.DESH_SHOVEL, ModelTemplates.FLAT_HANDHELD_ITEM);
        generator.generateFlatItem(GCItems.DESH_PICKAXE, ModelTemplates.FLAT_HANDHELD_ITEM);
        generator.generateFlatItem(GCItems.DESH_AXE, ModelTemplates.FLAT_HANDHELD_ITEM);
        generator.generateFlatItem(GCItems.DESH_HOE, ModelTemplates.FLAT_HANDHELD_ITEM);

        generator.generateFlatItem(GCItems.TITANIUM_SWORD, ModelTemplates.FLAT_HANDHELD_ITEM);
        generator.generateFlatItem(GCItems.TITANIUM_SHOVEL, ModelTemplates.FLAT_HANDHELD_ITEM);
        generator.generateFlatItem(GCItems.TITANIUM_PICKAXE, ModelTemplates.FLAT_HANDHELD_ITEM);
        generator.generateFlatItem(GCItems.TITANIUM_AXE, ModelTemplates.FLAT_HANDHELD_ITEM);
        generator.generateFlatItem(GCItems.TITANIUM_HOE, ModelTemplates.FLAT_HANDHELD_ITEM);

        generator.generateFlatItem(GCItems.STANDARD_WRENCH, ModelTemplates.FLAT_HANDHELD_ITEM);
        generator.generateFlatItem(GCItems.GRAPPLE_HOOK, ModelTemplates.FLAT_HANDHELD_ITEM);

        this.generateFluidCanisterModels(generator);

        // SMITHING TEMPLATES
        generator.generateFlatItem(GCItems.TITANTIUM_UPGRADE_SMITHING_TEMPLATE, ModelTemplates.FLAT_HANDHELD_ITEM);

        // BATTERIES
        generator.generateFlatItem(GCItems.BATTERY, ModelTemplates.FLAT_ITEM);
        this.createLayeredItem(generator, GCItems.INFINITE_BATTERY, Constant.Item.INFINITE_INDICATOR);
        generator.generateFlatItem(GCItems.ATOMIC_BATTERY, ModelTemplates.FLAT_ITEM);

        // FLUID BUCKETS
        generator.generateFlatItem(GCItems.CRUDE_OIL_BUCKET, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.FUEL_BUCKET, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.SULFURIC_ACID_BUCKET, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.LIQUID_OXYGEN_BUCKET, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.LIQUID_HYDROGEN_BUCKET, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.LIQUID_METHANE_BUCKET, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.MONOPROPELLANT_BUCKET, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.LIQUID_XENON_BUCKET, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.LIQUID_N2O4_BUCKET, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.LIQUID_NITROGEN_BUCKET, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.LIQUID_HELIUM_BUCKET, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.LIQUID_ARGON_BUCKET, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.LIQUID_KRYPTON_BUCKET, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.SULFUR, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.POLYMER_RESIN, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.SRB_PROPELLANT_GRAIN, ModelTemplates.FLAT_ITEM);

        // GALACTICRAFT INVENTORY
        generator.generateFlatItem(GCItems.PARACHUTE, ModelTemplates.FLAT_ITEM);
        GCItems.DYED_PARACHUTES.colorMap().forEach((color, parachute) -> generator.generateFlatItem(parachute, ModelTemplates.FLAT_ITEM));

        generator.generateFlatItem(GCItems.OXYGEN_MASK, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.OXYGEN_GEAR, ModelTemplates.FLAT_ITEM);

        generator.generateFlatItem(GCItems.SMALL_OXYGEN_TANK, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.MEDIUM_OXYGEN_TANK, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.LARGE_OXYGEN_TANK, ModelTemplates.FLAT_ITEM);
        this.createLayeredItem(generator, GCItems.INFINITE_OXYGEN_TANK, Constant.Item.INFINITE_INDICATOR);

        generator.generateFlatItem(GCItems.SHIELD_CONTROLLER, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.FREQUENCY_MODULE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.EMERGENCY_KIT, ModelTemplates.FLAT_ITEM);

        generator.generateFlatItem(GCItems.THERMAL_PADDING_HELMET, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.THERMAL_PADDING_CHESTPIECE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.THERMAL_PADDING_LEGGINGS, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.THERMAL_PADDING_BOOTS, ModelTemplates.FLAT_ITEM);

        generator.generateFlatItem(GCItems.ISOTHERMAL_PADDING_HELMET, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.ISOTHERMAL_PADDING_CHESTPIECE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.ISOTHERMAL_PADDING_LEGGINGS, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.ISOTHERMAL_PADDING_BOOTS, ModelTemplates.FLAT_ITEM);

        // ORBITAL SPACE STATION MODULE
        generator.generateFlatItem(GCItems.STATION_CORE_MODULE, ModelTemplates.FLAT_ITEM);

        // SCHEMATICS
        generator.generateFlatItem(GCItems.PART_SCHEMATIC_COMMAND, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.PART_SCHEMATIC_ENGINE, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.PART_SCHEMATIC_TANK, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.PART_SCHEMATIC_ADAPTER, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.PART_SCHEMATIC_PAYLOAD, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.PART_SCHEMATIC_UTILITY, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.ASTRO_MINER_SCHEMATIC, ModelTemplates.FLAT_ITEM);

        // MODULAR ROCKET PART BLOCK ITEMS
        this.createBuiltinEntityItem(generator, GCBlocks.ROCKET_PART_COMMAND.asItem());
        this.createBuiltinEntityItem(generator, GCBlocks.ROCKET_PART_ENGINE.asItem());
        this.createBuiltinEntityItem(generator, GCBlocks.ROCKET_PART_TANK.asItem());
        this.createBuiltinEntityItem(generator, GCBlocks.ROCKET_PART_ADAPTER.asItem());
        this.createBuiltinEntityItem(generator, GCBlocks.ROCKET_PART_PAYLOAD.asItem());
        this.createBuiltinEntityItem(generator, GCBlocks.ROCKET_PART_UTILITY.asItem());

        // LEGACY MUSIC DISCS
        generator.generateFlatItem(GCItems.LEGACY_MUSIC_DISC_MARS, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.LEGACY_MUSIC_DISC_MIMAS, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.LEGACY_MUSIC_DISC_ORBIT, ModelTemplates.FLAT_ITEM);
        generator.generateFlatItem(GCItems.LEGACY_MUSIC_DISC_SPACERACE, ModelTemplates.FLAT_ITEM);

        // CANNED FOOD
        generator.generateFlatItem(GCItems.EMPTY_CAN, ModelTemplates.FLAT_ITEM);
        this.createLayeredItem(generator, GCItems.CANNED_FOOD, Constant.Item.CANNED_FOOD_LABEL);

        // SPAWN EGGS
        generator.generateFlatItem(GCItems.MOON_VILLAGER_SPAWN_EGG, GCModelTemplates.SPAWN_EGG);
        generator.generateFlatItem(GCItems.EVOLVED_ZOMBIE_SPAWN_EGG, GCModelTemplates.SPAWN_EGG);
        generator.generateFlatItem(GCItems.EVOLVED_CREEPER_SPAWN_EGG, GCModelTemplates.SPAWN_EGG);
        generator.generateFlatItem(GCItems.EVOLVED_SKELETON_SPAWN_EGG, GCModelTemplates.SPAWN_EGG);
        generator.generateFlatItem(GCItems.EVOLVED_SPIDER_SPAWN_EGG, GCModelTemplates.SPAWN_EGG);
        generator.generateFlatItem(GCItems.EVOLVED_ENDERMAN_SPAWN_EGG, GCModelTemplates.SPAWN_EGG);
        generator.generateFlatItem(GCItems.EVOLVED_WITCH_SPAWN_EGG, GCModelTemplates.SPAWN_EGG);
        generator.generateFlatItem(GCItems.EVOLVED_PILLAGER_SPAWN_EGG, GCModelTemplates.SPAWN_EGG);
        generator.generateFlatItem(GCItems.EVOLVED_EVOKER_SPAWN_EGG, GCModelTemplates.SPAWN_EGG);
        generator.generateFlatItem(GCItems.EVOLVED_VINDICATOR_SPAWN_EGG, GCModelTemplates.SPAWN_EGG);
        generator.generateFlatItem(GCItems.GAZER_SPAWN_EGG, GCModelTemplates.SPAWN_EGG);
        generator.generateFlatItem(GCItems.RUMBLER_SPAWN_EGG, GCModelTemplates.SPAWN_EGG);
        generator.generateFlatItem(GCItems.COMET_CUBE_SPAWN_EGG, GCModelTemplates.SPAWN_EGG);
        generator.generateFlatItem(GCItems.OLI_GRUB_SPAWN_EGG, GCModelTemplates.SPAWN_EGG);
        generator.generateFlatItem(GCItems.GREY_SPAWN_EGG, GCModelTemplates.SPAWN_EGG);
        generator.generateFlatItem(GCItems.ARCH_GREY_SPAWN_EGG, GCModelTemplates.SPAWN_EGG);
        generator.generateFlatItem(GCItems.SLIMELING_SPAWN_EGG, GCModelTemplates.SPAWN_EGG);
    }

    private void createLayeredItem(ItemModelGenerators generator, Item item, String overlay) {
        generator.generateLayeredItem(ModelLocationUtils.getModelLocation(item), TextureMapping.getItemTexture(item), Constant.id(overlay).withPrefix("item/"));
    }

    private void createModularRocketPartBlock(BlockModelGenerators generator, Block block) {
        generator.createAirLikeBlock(block, GCItems.COMPRESSED_STEEL);
        generator.skipAutoItemBlock(block);
    }

    private void createBuiltinEntityItem(ItemModelGenerators generator, Item item) {
        BUILTIN_ENTITY.create(ModelLocationUtils.getModelLocation(item), new TextureMapping(), generator.output);
    }

    private void createReusedFlatItem(ItemModelGenerators generator, Item item, String texturePath) {
        ModelTemplates.FLAT_ITEM.create(ModelLocationUtils.getModelLocation(item), TextureMapping.layer0(Constant.id(texturePath)), generator.output);
    }

    @Contract("_ -> new")
    private static TextureMapping detailedTexture(Block block) {
        return new TextureMapping()
                .put(TextureSlot.SIDE, TextureMapping.getBlockTexture(block, "_side"))
                .put(TextureSlot.TOP, TextureMapping.getBlockTexture(block, "_top"))
                .put(TextureSlot.BOTTOM, ResourceLocation.parse(TextureMapping.getBlockTexture(block).toString().replace("detailed_", "")));
    }

    private void createCheeseWheel(BlockModelGenerators generators) {
        var block = GCBlocks.MOON_CHEESE_WHEEL;
        generators.createSimpleFlatItemModel(GCItems.MOON_CHEESE_WHEEL); // Must be from GCItems as this is a special case
        generators.blockStateOutput.accept(MultiVariantGenerator.multiVariant(block).with(PropertyDispatch.property(BlockStateProperties.BITES)
                .select(0, Variant.variant().with(VariantProperties.MODEL, ModelLocationUtils.getModelLocation(block)))
                .select(1, Variant.variant().with(VariantProperties.MODEL, ModelLocationUtils.getModelLocation(block, "_slice1")))
                .select(2, Variant.variant().with(VariantProperties.MODEL, ModelLocationUtils.getModelLocation(block, "_slice2")))
                .select(3, Variant.variant().with(VariantProperties.MODEL, ModelLocationUtils.getModelLocation(block, "_slice3")))
                .select(4, Variant.variant().with(VariantProperties.MODEL, ModelLocationUtils.getModelLocation(block, "_slice4")))
                .select(5, Variant.variant().with(VariantProperties.MODEL, ModelLocationUtils.getModelLocation(block, "_slice5")))
                .select(6, Variant.variant().with(VariantProperties.MODEL, ModelLocationUtils.getModelLocation(block, "_slice6")))
        ));
        generators.skipAutoItemBlock(block);
    }

    private void createCandleCheeseWheel(BlockModelGenerators generators, Block candle, Block cheese) {
        var cheeseCake = ModelTemplates.CANDLE_CAKE.create(cheese, candleCheeseWheel(candle, false), generators.modelOutput);
        var litCheeseCake = ModelTemplates.CANDLE_CAKE.createWithSuffix(cheese, "_lit", candleCheeseWheel(candle, true), generators.modelOutput);
        generators.blockStateOutput.accept(MultiVariantGenerator.multiVariant(cheese).with(BlockModelGenerators.createBooleanModelDispatch(BlockStateProperties.LIT, litCheeseCake, cheeseCake)));
    }

    private void createLaunchPadBlock(Block pad, BlockModelGenerators generator) {
        var centerModel = ModelLocationUtils.getModelLocation(pad, "_center");
        var corner = GCModelTemplates.ROCKET_LAUNCH_PAD_PART.createWithSuffix(pad, "_corner", rocketLaunchPadPart(pad, "_corner"), generator.modelOutput);
        var side = GCModelTemplates.ROCKET_LAUNCH_PAD_PART.createWithSuffix(pad, "_side", rocketLaunchPadPart(pad, "_side"), generator.modelOutput);
        var defaultModel = Variant.variant().with(VariantProperties.MODEL, centerModel);

        generator.blockStateOutput.accept(MultiVariantGenerator.multiVariant(pad).with(PropertyDispatch.property(AbstractLaunchPad.PART)
                .select(AbstractLaunchPad.Part.NONE, defaultModel)
                .select(AbstractLaunchPad.Part.CENTER, defaultModel)
                .select(AbstractLaunchPad.Part.NORTH_WEST, Variant.variant().with(VariantProperties.MODEL, corner))
                .select(AbstractLaunchPad.Part.NORTH_EAST, Variant.variant().with(VariantProperties.Y_ROT, VariantProperties.Rotation.R90).with(VariantProperties.MODEL, corner))
                .select(AbstractLaunchPad.Part.SOUTH_WEST, Variant.variant().with(VariantProperties.Y_ROT, VariantProperties.Rotation.R270).with(VariantProperties.MODEL, corner))
                .select(AbstractLaunchPad.Part.SOUTH_EAST, Variant.variant().with(VariantProperties.Y_ROT, VariantProperties.Rotation.R180).with(VariantProperties.MODEL, corner))
                .select(AbstractLaunchPad.Part.NORTH, Variant.variant().with(VariantProperties.MODEL, side))
                .select(AbstractLaunchPad.Part.WEST, Variant.variant().with(VariantProperties.Y_ROT, VariantProperties.Rotation.R270).with(VariantProperties.MODEL, side))
                .select(AbstractLaunchPad.Part.SOUTH, Variant.variant().with(VariantProperties.Y_ROT, VariantProperties.Rotation.R180).with(VariantProperties.MODEL, side))
                .select(AbstractLaunchPad.Part.EAST, Variant.variant().with(VariantProperties.Y_ROT, VariantProperties.Rotation.R90).with(VariantProperties.MODEL, side))
        ));
        generator.delegateItemModel(pad, centerModel);
    }

    private void createReinforcedLaunchPad(BlockModelGenerators generator) {
        Block block = GCBlocks.REINFORCED_LAUNCH_PAD;
        ResourceLocation standaloneModel = Constant.id("block/reinforced_launch_pad");
        ResourceLocation centerModel = Constant.id("block/reinforced_launch_pad_center");
        ResourceLocation sideModel = Constant.id("block/reinforced_launch_pad_side");
        ResourceLocation cornerModel = Constant.id("block/reinforced_launch_pad_corner");

        ResourceLocation formedStandaloneModel = Constant.id("block/landing_pad_formed_standalone");
        ResourceLocation formedCenterModel = Constant.id("block/landing_pad_formed_center");
        ResourceLocation formedSideModel = Constant.id("block/landing_pad_formed_side");
        ResourceLocation formedCornerModel = Constant.id("block/landing_pad_formed_corner");

        PropertyDispatch.C3<ReinforcedLaunchPadBlock.PadPart, Direction, Boolean> dispatch = PropertyDispatch.properties(
                ReinforcedLaunchPadBlock.PART,
                ReinforcedLaunchPadBlock.FACING,
                ReinforcedLaunchPadBlock.LANDING_PAD
        );
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            VariantProperties.Rotation rot = getRotationFromDirection(direction);
            dispatch.select(ReinforcedLaunchPadBlock.PadPart.STANDALONE, direction, false, Variant.variant().with(VariantProperties.MODEL, standaloneModel));
            dispatch.select(ReinforcedLaunchPadBlock.PadPart.CENTER, direction, false, Variant.variant().with(VariantProperties.MODEL, centerModel));
            dispatch.select(ReinforcedLaunchPadBlock.PadPart.SIDE, direction, false, Variant.variant().with(VariantProperties.MODEL, sideModel).with(VariantProperties.Y_ROT, rot));
            dispatch.select(ReinforcedLaunchPadBlock.PadPart.CORNER, direction, false, Variant.variant().with(VariantProperties.MODEL, cornerModel).with(VariantProperties.Y_ROT, rot));

            dispatch.select(ReinforcedLaunchPadBlock.PadPart.STANDALONE, direction, true, Variant.variant().with(VariantProperties.MODEL, formedStandaloneModel));
            dispatch.select(ReinforcedLaunchPadBlock.PadPart.CENTER, direction, true, Variant.variant().with(VariantProperties.MODEL, formedCenterModel));
            dispatch.select(ReinforcedLaunchPadBlock.PadPart.SIDE, direction, true, Variant.variant().with(VariantProperties.MODEL, formedSideModel).with(VariantProperties.Y_ROT, rot));
            dispatch.select(ReinforcedLaunchPadBlock.PadPart.CORNER, direction, true, Variant.variant().with(VariantProperties.MODEL, formedCornerModel).with(VariantProperties.Y_ROT, rot));
        }
        generator.blockStateOutput.accept(MultiVariantGenerator.multiVariant(block).with(dispatch));
        generator.delegateItemModel(block, standaloneModel);
    }

    private void createHandcraftedModelBlock(BlockModelGenerators generator, Block block) {
        ResourceLocation model = ModelLocationUtils.getModelLocation(block);
        generator.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(block, model));
        generator.delegateItemModel(block, model);
    }

    private void createGantryCraneRail(BlockModelGenerators generator) {
        Block block = GCBlocks.GANTRY_CRANE_RAIL;
        ResourceLocation straightModel = Constant.id("block/gantry_crane_rail");
        ResourceLocation cornerModel = Constant.id("block/gantry_crane_rail_corner");

        PropertyDispatch.C2<Direction, Boolean> dispatch = PropertyDispatch.properties(
                GantryCraneRailBlock.FACING,
                GantryCraneRailBlock.CORNER
        );
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            VariantProperties.Rotation rot = getRotationFromDirection(direction);
            dispatch.select(direction, false, Variant.variant().with(VariantProperties.MODEL, straightModel).with(VariantProperties.Y_ROT, rot));
            dispatch.select(direction, true, Variant.variant().with(VariantProperties.MODEL, cornerModel).with(VariantProperties.Y_ROT, rot));
        }
        generator.blockStateOutput.accept(MultiVariantGenerator.multiVariant(block).with(dispatch));
        generator.delegateItemModel(block, straightModel);
    }

    private void createHorizontalHandcraftedModelBlock(BlockModelGenerators generator, Block block) {
        ResourceLocation model = ModelLocationUtils.getModelLocation(block);
        PropertyDispatch.C1<Direction> dispatch = PropertyDispatch.property(PlatformUpgradeSocketBlock.FACING);
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            dispatch.select(direction, Variant.variant()
                    .with(VariantProperties.MODEL, model)
                    .with(VariantProperties.Y_ROT, getRotationFromDirection(direction)));
        }
        generator.blockStateOutput.accept(MultiVariantGenerator.multiVariant(block).with(dispatch));
        generator.delegateItemModel(block, model);
    }

    private void createLandingPadTerminal(BlockModelGenerators generator) {
        Block block = GCBlocks.LANDING_PAD_TERMINAL;
        ResourceLocation idleModel = Constant.id("block/machine_v4/landing_pad_terminal");
        ResourceLocation activeModel = Constant.id("block/machine_v4/landing_pad_terminal_active");
        PropertyDispatch.C2<Direction, Boolean> dispatch = PropertyDispatch.properties(
                dev.galacticraft.mod.content.block.platform.LandingPadTerminalBlock.FACING,
                dev.galacticraft.mod.content.block.platform.LandingPadTerminalBlock.ACTIVE
        );
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            VariantProperties.Rotation rot = getRotationFromDirection(direction);
            dispatch.select(direction, false, Variant.variant().with(VariantProperties.MODEL, idleModel).with(VariantProperties.Y_ROT, rot));
            dispatch.select(direction, true, Variant.variant().with(VariantProperties.MODEL, activeModel).with(VariantProperties.Y_ROT, rot));
        }
        generator.blockStateOutput.accept(MultiVariantGenerator.multiVariant(block).with(dispatch));
        generator.delegateItemModel(block, Constant.id("block/machine_v4/landing_pad_terminal_item"));
    }

    private void createVehiclePadTerminal(BlockModelGenerators generator) {
        Block block = GCBlocks.VEHICLE_PAD_TERMINAL;
        ResourceLocation idleModel = Constant.id("block/machine_v4/vehicle_pad_terminal");
        ResourceLocation activeModel = Constant.id("block/machine_v4/vehicle_pad_terminal_active");
        PropertyDispatch.C2<Direction, Boolean> dispatch = PropertyDispatch.properties(
                dev.galacticraft.mod.content.block.platform.VehiclePadTerminalBlock.FACING,
                dev.galacticraft.mod.content.block.platform.VehiclePadTerminalBlock.ACTIVE
        );
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            VariantProperties.Rotation rot = getRotationFromDirection(direction);
            dispatch.select(direction, false, Variant.variant().with(VariantProperties.MODEL, idleModel).with(VariantProperties.Y_ROT, rot));
            dispatch.select(direction, true, Variant.variant().with(VariantProperties.MODEL, activeModel).with(VariantProperties.Y_ROT, rot));
        }
        generator.blockStateOutput.accept(MultiVariantGenerator.multiVariant(block).with(dispatch));
        generator.delegateItemModel(block, Constant.id("block/machine_v4/vehicle_pad_terminal_item"));
    }

    private void createHangarTerminal(BlockModelGenerators generator) {
        Block block = GCBlocks.HANGAR_TERMINAL;
        ResourceLocation idleModel = Constant.id("block/machine_v4/hangar_terminal");
        ResourceLocation activeModel = Constant.id("block/machine_v4/hangar_terminal_active");
        PropertyDispatch.C2<Direction, Boolean> dispatch = PropertyDispatch.properties(
                HangarTerminalBlock.FACING,
                HangarTerminalBlock.ACTIVE
        );
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            VariantProperties.Rotation rot = getRotationFromDirection(direction);
            dispatch.select(direction, false, Variant.variant().with(VariantProperties.MODEL, idleModel).with(VariantProperties.Y_ROT, rot));
            dispatch.select(direction, true, Variant.variant().with(VariantProperties.MODEL, activeModel).with(VariantProperties.Y_ROT, rot));
        }
        generator.blockStateOutput.accept(MultiVariantGenerator.multiVariant(block).with(dispatch));
        generator.delegateItemModel(block, Constant.id("block/machine_v4/hangar_terminal_item"));
    }

    private void createCavernousVines(BlockModelGenerators generator) {
        var cavernousVines = GCBlocks.CAVERNOUS_VINES;
        var cavernousVinesPlant = GCBlocks.CAVERNOUS_VINES_PLANT;
        generator.skipAutoItemBlock(cavernousVinesPlant);
        generator.createSimpleFlatItemModel(cavernousVines, "_plant");
        var resourceLocation = generator.createSuffixedVariant(cavernousVines, "", ModelTemplates.CROSS, TextureMapping::cross);
        var resourceLocation2 = generator.createSuffixedVariant(cavernousVines, "_poisonous", ModelTemplates.CROSS, TextureMapping::cross);
        generator.blockStateOutput.accept(MultiVariantGenerator.multiVariant(cavernousVines).with(BlockModelGenerators.createBooleanModelDispatch(CavernousVines.POISONOUS, resourceLocation2, resourceLocation)));
        var resourceLocation3 = generator.createSuffixedVariant(cavernousVinesPlant, "", ModelTemplates.CROSS, TextureMapping::cross);
        var resourceLocation4 = generator.createSuffixedVariant(cavernousVinesPlant, "_poisonous", ModelTemplates.CROSS, TextureMapping::cross);
        generator.blockStateOutput.accept(MultiVariantGenerator.multiVariant(cavernousVinesPlant).with(BlockModelGenerators.createBooleanModelDispatch(CavernousVines.POISONOUS, resourceLocation4, resourceLocation3)));
    }

    private ResourceLocation blockTextureWithSuffix(Block block, String suffix) {
        ResourceLocation resourceLocation = BuiltInRegistries.BLOCK.getKey(block);
        return resourceLocation.withPrefix("block/").withSuffix(suffix);
    }

    public final void createOlivineCluster(BlockModelGenerators generator, Block block) {
        ResourceLocation verticalModel = ModelTemplates.CROSS.createWithSuffix(block, "_vertical", TextureMapping.cross(blockTextureWithSuffix(block, "_vertical")), generator.modelOutput);
        ResourceLocation horizontalModel = ModelTemplates.CROSS.createWithSuffix(block, "_horizontal", TextureMapping.cross(blockTextureWithSuffix(block, "_horizontal")), generator.modelOutput);
        generator.skipAutoItemBlock(block);
        generator.blockStateOutput
                .accept(
                        MultiVariantGenerator.multiVariant(block)
                                .with(PropertyDispatch.property(BlockStateProperties.FACING)
                                        .select(Direction.DOWN, Variant.variant().with(VariantProperties.X_ROT, VariantProperties.Rotation.R180)
                                                .with(VariantProperties.MODEL, verticalModel))
                                        .select(Direction.UP, Variant.variant()
                                                .with(VariantProperties.MODEL, verticalModel))
                                        .select(Direction.NORTH, Variant.variant().with(VariantProperties.X_ROT, VariantProperties.Rotation.R90)
                                                .with(VariantProperties.MODEL, horizontalModel))
                                        .select(
                                                Direction.SOUTH,
                                                Variant.variant().with(VariantProperties.X_ROT, VariantProperties.Rotation.R90).with(VariantProperties.Y_ROT, VariantProperties.Rotation.R180)
                                                        .with(VariantProperties.MODEL, horizontalModel))
                                        .select(
                                                Direction.WEST,
                                                Variant.variant().with(VariantProperties.X_ROT, VariantProperties.Rotation.R90).with(VariantProperties.Y_ROT, VariantProperties.Rotation.R270)
                                                        .with(VariantProperties.MODEL, horizontalModel))
                                        .select(
                                                Direction.EAST,
                                                Variant.variant().with(VariantProperties.X_ROT, VariantProperties.Rotation.R90).with(VariantProperties.Y_ROT, VariantProperties.Rotation.R90)
                                                        .with(VariantProperties.MODEL, horizontalModel))
                                )
                );
    }

    public void generateFluidCanisterModels(ItemModelGenerators generator) {
        ResourceLocation resourceLocation = ModelLocationUtils.getModelLocation(GCItems.FLUID_CANISTER);
        ResourceLocation resourceLocationBase = resourceLocation.withSuffix("_base");

        ModelTemplates.FLAT_ITEM.create(
                resourceLocation,
                TextureMapping.layer0(resourceLocationBase),
                generator.output,
                (id, textures) -> this.generateFluidCanisterBase(id, textures)
        );

        for (int i = 1; i <= 6; i++) {
            generator.generateLayeredItem(
                    resourceLocation.withSuffix("_" + i),
                    resourceLocationBase,
                    resourceLocation.withSuffix("_overlay_" + i)
            );
        }
    }

    public JsonObject generateFluidCanisterBase(ResourceLocation id, Map<TextureSlot, ResourceLocation> textures) {
        JsonObject baseTemplate = ModelTemplates.TWO_LAYERED_ITEM.createBaseTemplate(id, textures);
        JsonArray overrides = new JsonArray();
        String fillLevel = FluidCanisterItem.FILL_LEVEL.toString();

        for (int i = 1; i <= 6; i++) {
            JsonObject override = new JsonObject();
            JsonObject predicate = new JsonObject();
            float value = (float) (Math.floor(i * 100.0 / 6.0) / 100.0);
            predicate.addProperty(fillLevel, value);
            override.add("predicate", predicate);
            override.addProperty("model", id.withSuffix("_" + i).toString());
            overrides.add(override);
        }

        baseTemplate.add("overrides", overrides);
        return baseTemplate;
    }

    private void createMoonWeed(BlockModelGenerators generator) {
        ResourceLocation weedModel = ModelTemplates.CROSS.create(
                GCBlocks.MOON_WEED,
                TextureMapping.cross(TextureMapping.getBlockTexture(GCBlocks.MOON_WEED)),
                generator.modelOutput
        );

        generator.blockStateOutput.accept(
                BlockModelGenerators.createRotatedVariant(GCBlocks.MOON_WEED, weedModel)
        );

        generator.createSimpleFlatItemModel(GCBlocks.MOON_WEED);
    }

    private void createMoonShrubs(BlockModelGenerators generator) {
        ResourceLocation shrubsModel = ModelLocationUtils.getModelLocation(GCBlocks.MOON_SHRUBS);

        generator.blockStateOutput.accept(
                BlockModelGenerators.createRotatedVariant(GCBlocks.MOON_SHRUBS, shrubsModel)
        );

        generator.delegateItemModel(GCBlocks.MOON_SHRUBS, shrubsModel);
    }

    private void createMoonTangle(BlockModelGenerators generator) {
        Block vine = GCBlocks.MOON_TANGLE;
        ResourceLocation midModel = ModelTemplates.CROSS.createWithSuffix(
                vine, "_middle", TextureMapping.cross(blockTextureWithSuffix(vine, "_middle")), generator.modelOutput);
        ResourceLocation endModel = ModelTemplates.CROSS.createWithSuffix(
                vine, "_end", TextureMapping.cross(blockTextureWithSuffix(vine, "_end")), generator.modelOutput);
        ResourceLocation fruitTopModel = ModelTemplates.CROSS.createWithSuffix(
                vine, "_fruit_top", TextureMapping.cross(blockTextureWithSuffix(vine, "_fruit_top")), generator.modelOutput);
        ResourceLocation fruitBottomModel = ModelTemplates.CROSS.createWithSuffix(
                vine, "_fruit_bottom", TextureMapping.cross(blockTextureWithSuffix(vine, "_fruit_bottom")), generator.modelOutput);

        generator.blockStateOutput.accept(
                MultiVariantGenerator.multiVariant(vine).with(
                        PropertyDispatch.property(MoonTangleBlock.PART)
                                .select(MoonTangleBlock.Part.MIDDLE, rotatedVariants(midModel))
                                .select(MoonTangleBlock.Part.END, rotatedVariants(endModel))
                                .select(MoonTangleBlock.Part.FRUIT_TOP, rotatedVariants(fruitTopModel))
                                .select(MoonTangleBlock.Part.FRUIT_BOTTOM, rotatedVariants(fruitBottomModel))
                )
        );

        generator.createSimpleFlatItemModel(vine, "_middle");
    }

    private static List<Variant> rotatedVariants(ResourceLocation model) {
        return List.of(
                Variant.variant().with(VariantProperties.MODEL, model).with(VariantProperties.UV_LOCK, true),
                Variant.variant().with(VariantProperties.MODEL, model).with(VariantProperties.UV_LOCK, true).with(VariantProperties.Y_ROT, VariantProperties.Rotation.R90),
                Variant.variant().with(VariantProperties.MODEL, model).with(VariantProperties.UV_LOCK, true).with(VariantProperties.Y_ROT, VariantProperties.Rotation.R180),
                Variant.variant().with(VariantProperties.MODEL, model).with(VariantProperties.UV_LOCK, true).with(VariantProperties.Y_ROT, VariantProperties.Rotation.R270)
        );
    }

    private static TextureMapping rocketLaunchPadPart(Block block, String suffix) {
        return new TextureMapping()
                .put(TextureSlot.PARTICLE, TextureMapping.getBlockTexture(block, suffix))
                .put(TextureSlot.TOP, TextureMapping.getBlockTexture(block, suffix))
                .put(TextureSlot.BOTTOM, TextureMapping.getBlockTexture(block))
                .put(TextureSlot.SIDE, TextureMapping.getBlockTexture(block));
    }

    private static TextureMapping candleCheeseWheel(Block candle, boolean lit) {
        return new TextureMapping()
                .put(TextureSlot.PARTICLE, TextureMapping.getBlockTexture(GCBlocks.MOON_CHEESE_WHEEL, "_side"))
                .put(TextureSlot.BOTTOM, TextureMapping.getBlockTexture(GCBlocks.MOON_CHEESE_WHEEL, "_bottom"))
                .put(TextureSlot.TOP, TextureMapping.getBlockTexture(GCBlocks.MOON_CHEESE_WHEEL, "_top"))
                .put(TextureSlot.SIDE, TextureMapping.getBlockTexture(GCBlocks.MOON_CHEESE_WHEEL, "_side"))
                .put(TextureSlot.CANDLE, TextureMapping.getBlockTexture(candle, lit ? "_lit" : ""));
    }

    private static TextureMapping color(ResourceLocation resourceLocation) {
        return new TextureMapping().put(GCTextureSlot.COLOR, resourceLocation);
    }

    private void createShortRangeTelepad(BlockModelGenerators generator) {
        generator.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(
                GCBlocks.SHORT_RANGE_TELEPAD, Constant.id("block/machine_v4/short_range_telepad_active")));
        generator.delegateItemModel(GCBlocks.SHORT_RANGE_TELEPAD, Constant.id("block/machine_v4/short_range_telepad_item"));

        // Vehicle Part Fabricator
        var fabricatorMapping = new TextureMapping()
                .put(TextureSlot.PARTICLE, Constant.id("block/titanium_block"))
                .put(TextureSlot.TOP, Constant.id("block/rocket_workbench_top"))
                .put(TextureSlot.BOTTOM, Constant.id("block/titanium_block"))
                .put(TextureSlot.SIDE, Constant.id("block/rocket_workbench_side"));
        var fabricatorModel = ModelTemplates.CUBE_BOTTOM_TOP.create(GCBlocks.VEHICLE_PART_FABRICATOR, fabricatorMapping, generator.modelOutput);
        generator.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(GCBlocks.VEHICLE_PART_FABRICATOR, fabricatorModel));
        generator.delegateItemModel(GCBlocks.VEHICLE_PART_FABRICATOR, fabricatorModel);

        // Specialized 2x1 Multiblock Aerospace Vehicle Benches (v4 sculpted 3D left/right + animated BER)
        this.createVehicleBench(generator, GCBlocks.CHASSIS_BENCH, "block/machine_v4/chassis_bench");
        this.createVehicleBench(generator, GCBlocks.ELECTRIC_MOTOR_BENCH, "block/machine_v4/electric_motor_bench");
        this.createVehicleBench(generator, GCBlocks.WHEEL_LOCOMOTION_BENCH, "block/machine_v4/wheel_locomotion_bench");
        this.createVehicleBench(generator, GCBlocks.VEHICLE_ACCESSORIES_BENCH, "block/machine_v4/vehicle_accessories_bench");

        // 2x2x2 Astro Miner Docking Base — v4 recessed 3D orbital hangar bay (directional master + 7 proxy parts)
        this.createAstroMinerDockingBase(generator);
    }

    private void createAstroMinerDockingBase(BlockModelGenerators generator) {
        PropertyDispatch.C1<Direction> masterDispatch = PropertyDispatch.property(
                dev.galacticraft.mod.content.block.machine.AstroMinerBaseBlock.FACING
        );
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            masterDispatch.select(facing, astroMinerCellVariant(0, 0, 0, facing));
        }
        generator.blockStateOutput.accept(MultiVariantGenerator.multiVariant(GCBlocks.ASTRO_MINER_BASE).with(masterDispatch));

        PropertyDispatch.C4<Integer, Integer, Integer, Direction> partDispatch = PropertyDispatch.properties(
                dev.galacticraft.mod.content.block.machine.AstroMinerBasePartBlock.OFFSET_X,
                dev.galacticraft.mod.content.block.machine.AstroMinerBasePartBlock.OFFSET_Y,
                dev.galacticraft.mod.content.block.machine.AstroMinerBasePartBlock.OFFSET_Z,
                dev.galacticraft.mod.content.block.machine.AstroMinerBasePartBlock.FACING
        );
        for (int ox = 0; ox <= 1; ox++) {
            for (int oy = 0; oy <= 1; oy++) {
                for (int oz = 0; oz <= 1; oz++) {
                    for (Direction facing : Direction.Plane.HORIZONTAL) {
                        partDispatch.select(ox, oy, oz, facing, astroMinerCellVariant(ox, oy, oz, facing));
                    }
                }
            }
        }
        generator.blockStateOutput.accept(MultiVariantGenerator.multiVariant(GCBlocks.ASTRO_MINER_BASE_PART).with(partDispatch));
        generator.delegateItemModel(GCBlocks.ASTRO_MINER_BASE, Constant.id("block/machine_v4/astro_miner_base_item"));
    }

    private static Variant astroMinerCellVariant(int ox, int oy, int oz, Direction facing) {
        boolean isFront;
        boolean isRight;
        VariantProperties.Rotation yRot;
        switch (facing) {
            case EAST -> {
                isFront = ox == 1;
                isRight = oz == 1;
                yRot = VariantProperties.Rotation.R90;
            }
            case SOUTH -> {
                isFront = oz == 1;
                isRight = ox == 0;
                yRot = VariantProperties.Rotation.R180;
            }
            case WEST -> {
                isFront = ox == 0;
                isRight = oz == 0;
                yRot = VariantProperties.Rotation.R270;
            }
            default -> {
                isFront = oz == 0;
                isRight = ox == 1;
                yRot = VariantProperties.Rotation.R0;
            }
        }
        String fb = isFront ? "f" : "b";
        String lr = isRight ? "r" : "l";
        String tb = oy == 1 ? "top" : "bot";
        ResourceLocation modelId = Constant.id("block/machine_v4/astro_miner_base_" + fb + lr + "_" + tb);
        return Variant.variant()
                .with(VariantProperties.MODEL, modelId)
                .with(VariantProperties.Y_ROT, yRot);
    }

    private void createVehicleBench(BlockModelGenerators generator, Block block, String basePath) {
        ResourceLocation leftModel = Constant.id(basePath + "_left");
        ResourceLocation rightModel = Constant.id(basePath + "_right");
        PropertyDispatch.C2<Direction, net.minecraft.world.level.block.state.properties.BedPart> dispatch = PropertyDispatch.properties(
                dev.galacticraft.mod.content.block.machine.VehiclePartFabricatorBlock.FACING,
                dev.galacticraft.mod.content.block.machine.VehiclePartFabricatorBlock.PART
        );
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            VariantProperties.Rotation rot = getRotationFromDirection(direction);
            dispatch.select(direction, net.minecraft.world.level.block.state.properties.BedPart.FOOT,
                    Variant.variant().with(VariantProperties.MODEL, leftModel).with(VariantProperties.Y_ROT, rot));
            dispatch.select(direction, net.minecraft.world.level.block.state.properties.BedPart.HEAD,
                    Variant.variant().with(VariantProperties.MODEL, rightModel).with(VariantProperties.Y_ROT, rot));
        }
        generator.blockStateOutput.accept(MultiVariantGenerator.multiVariant(block).with(dispatch));
        generator.delegateItemModel(block, Constant.id(basePath + "_item"));
    }

    private void createDockingPort(BlockModelGenerators generator) {
        ResourceLocation idleModel = Constant.id("block/machine_v4/docking_port");
        ResourceLocation approachingModel = Constant.id("block/machine_v4/docking_port_approaching");
        ResourceLocation dockedModel = Constant.id("block/machine_v4/docking_port_docked");

        PropertyDispatch.C2<Direction, dev.galacticraft.mod.content.block.station.DockingPortBlock.DockingStatus> dispatch = PropertyDispatch.properties(
                dev.galacticraft.mod.content.block.station.DockingPortBlock.FACING,
                dev.galacticraft.mod.content.block.station.DockingPortBlock.STATUS
        );
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            VariantProperties.Rotation rot = getRotationFromDirection(direction);
            dispatch.select(direction, dev.galacticraft.mod.content.block.station.DockingPortBlock.DockingStatus.IDLE,
                    Variant.variant().with(VariantProperties.MODEL, idleModel).with(VariantProperties.Y_ROT, rot));
            dispatch.select(direction, dev.galacticraft.mod.content.block.station.DockingPortBlock.DockingStatus.APPROACHING,
                    Variant.variant().with(VariantProperties.MODEL, approachingModel).with(VariantProperties.Y_ROT, rot));
            dispatch.select(direction, dev.galacticraft.mod.content.block.station.DockingPortBlock.DockingStatus.DOCKED,
                    Variant.variant().with(VariantProperties.MODEL, dockedModel).with(VariantProperties.Y_ROT, rot));
        }
        generator.blockStateOutput.accept(MultiVariantGenerator.multiVariant(GCBlocks.DOCKING_PORT).with(dispatch));
        generator.delegateItemModel(GCBlocks.DOCKING_PORT, Constant.id("block/machine_v4/docking_port_item"));
    }

    private void createPressureGaugeModel(BlockModelGenerators generator) {
        ResourceLocation side = Constant.id("block/pressure_gauge_side");
        ResourceLocation front = Constant.id("block/pressure_gauge_front");
        TextureMapping mapping = new TextureMapping()
                .put(TextureSlot.SIDE, side)
                .put(TextureSlot.TOP, side)
                .put(TextureSlot.FRONT, front);
        ResourceLocation modelId = ModelTemplates.CUBE_ORIENTABLE.create(GCBlocks.PRESSURE_GAUGE, mapping, generator.modelOutput);
        generator.blockStateOutput.accept(
                MultiVariantGenerator.multiVariant(GCBlocks.PRESSURE_GAUGE, Variant.variant().with(VariantProperties.MODEL, modelId))
                        .with(BlockModelGenerators.createHorizontalFacingDispatch())
        );
    }

    private void createKlaxonAlarmModel(BlockModelGenerators generator) {
        ResourceLocation side = Constant.id("block/klaxon_alarm_side");
        TextureMapping offMap = new TextureMapping()
                .put(TextureSlot.SIDE, side)
                .put(TextureSlot.TOP, side)
                .put(TextureSlot.FRONT, Constant.id("block/klaxon_alarm_off"));
        TextureMapping onMap = new TextureMapping()
                .put(TextureSlot.SIDE, side)
                .put(TextureSlot.TOP, side)
                .put(TextureSlot.FRONT, Constant.id("block/klaxon_alarm_on"));
        ResourceLocation offModel = ModelTemplates.CUBE_ORIENTABLE.create(GCBlocks.KLAXON_ALARM, offMap, generator.modelOutput);
        ResourceLocation onModel = ModelTemplates.CUBE_ORIENTABLE.createWithSuffix(GCBlocks.KLAXON_ALARM, "_on", onMap, generator.modelOutput);
        generator.blockStateOutput.accept(
                MultiVariantGenerator.multiVariant(GCBlocks.KLAXON_ALARM)
                        .with(BlockModelGenerators.createBooleanModelDispatch(
                                dev.galacticraft.mod.content.block.special.KlaxonAlarmBlock.ALARMING, onModel, offModel))
                        .with(BlockModelGenerators.createHorizontalFacingDispatch())
        );
    }

    private void createBulkheadDoorModel(BlockModelGenerators generator) {
        ResourceLocation closedLower = Constant.id("block/bulkhead_door_closed_lower");
        ResourceLocation closedUpper = Constant.id("block/bulkhead_door_closed_upper");
        ResourceLocation openLower = Constant.id("block/bulkhead_door_open_lower");
        ResourceLocation openUpper = Constant.id("block/bulkhead_door_open_upper");

        PropertyDispatch.C2<net.minecraft.world.level.block.state.properties.DoubleBlockHalf, Boolean> dispatch = PropertyDispatch.properties(
                dev.galacticraft.mod.content.block.special.BulkheadDoorBlock.HALF,
                dev.galacticraft.mod.content.block.special.BulkheadDoorBlock.OPEN
        );
        dispatch.select(net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER, false,
                Variant.variant().with(VariantProperties.MODEL, closedLower));
        dispatch.select(net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER, false,
                Variant.variant().with(VariantProperties.MODEL, closedUpper));
        dispatch.select(net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER, true,
                Variant.variant().with(VariantProperties.MODEL, openLower));
        dispatch.select(net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER, true,
                Variant.variant().with(VariantProperties.MODEL, openUpper));

        generator.blockStateOutput.accept(
                MultiVariantGenerator.multiVariant(GCBlocks.BULKHEAD_DOOR)
                        .with(dispatch)
                        .with(BlockModelGenerators.createHorizontalFacingDispatch())
        );
        generator.skipAutoItemBlock(GCBlocks.BULKHEAD_DOOR);
    }

    private void createMeteorDeflectorModel(BlockModelGenerators generator) {
        TextureMapping idleMap = new TextureMapping()
                .put(TextureSlot.SIDE, Constant.id("block/meteor_deflector_side"))
                .put(TextureSlot.TOP, Constant.id("block/meteor_deflector_top"))
                .put(TextureSlot.BOTTOM, Constant.id("block/meteor_deflector_bottom"));
        TextureMapping activeMap = new TextureMapping()
                .put(TextureSlot.SIDE, Constant.id("block/meteor_deflector_side"))
                .put(TextureSlot.TOP, Constant.id("block/meteor_deflector_top_active"))
                .put(TextureSlot.BOTTOM, Constant.id("block/meteor_deflector_bottom"));
        ResourceLocation idleModel = ModelTemplates.CUBE_BOTTOM_TOP.create(GCBlocks.METEOR_DEFLECTOR, idleMap, generator.modelOutput);
        ResourceLocation activeModel = ModelTemplates.CUBE_BOTTOM_TOP.createWithSuffix(GCBlocks.METEOR_DEFLECTOR, "_active", activeMap, generator.modelOutput);
        generator.blockStateOutput.accept(
                MultiVariantGenerator.multiVariant(GCBlocks.METEOR_DEFLECTOR)
                        .with(PropertyDispatch.property(dev.galacticraft.machinelib.api.block.MachineBlock.ACTIVE)
                                .select(false, Variant.variant().with(VariantProperties.MODEL, idleModel))
                                .select(true, Variant.variant().with(VariantProperties.MODEL, activeModel)))
                        .with(BlockModelGenerators.createHorizontalFacingDispatch())
        );
        generator.delegateItemModel(GCBlocks.METEOR_DEFLECTOR, idleModel);
    }

    private void createIndustrialMultiblockModels(BlockModelGenerators generator) {
        // 7 shared structural & I/O port blocks using native 16x16 machine_v5 textures
        createV5CubeBlock(generator, GCBlocks.AEROSPACE_CHASSIS, "aerospace_chassis");
        createV5CubeBlock(generator, GCBlocks.HEAVY_ENGINEERING_BLOCK, "heavy_engineering_block");
        createV5CubeBlock(generator, GCBlocks.UNIVERSAL_IO_PORT, "universal_io_port");
        createV5CubeBlock(generator, GCBlocks.ENERGY_IO_PORT, "energy_io_port");
        createV5CubeBlock(generator, GCBlocks.FLUID_IO_PORT, "fluid_io_port");
        createV5CubeBlock(generator, GCBlocks.ITEM_IO_PORT, "item_io_port");
        createV5CubeBlock(generator, GCBlocks.REINFORCED_CHAMBER_GLASS, "reinforced_chamber_glass");

        // 5 universal category Core blocks (oriented front face + clean steel casing)
        createV5CoreBlock(generator, GCBlocks.METALLURGY_CORE, "core_metallurgy");
        createV5CoreBlock(generator, GCBlocks.CHEMISTRY_CORE, "core_chemistry");
        createV5CoreBlock(generator, GCBlocks.MACHINING_CORE, "core_machining");
        createV5CoreBlock(generator, GCBlocks.PROPULSION_CORE, "core_propulsion");
        createV5CoreBlock(generator, GCBlocks.SCIENCE_CORE, "core_science");

        // Pilot 3x2x2 Industrial Arc Furnace formed master (assembling vs static v5 model)
        ResourceLocation assembledModel = Constant.id("block/machine_v5/industrial_arc_furnace");
        ResourceLocation assemblingModel = Constant.id("block/machine_v5/industrial_arc_furnace_assembling");
        generator.blockStateOutput.accept(
                MultiVariantGenerator.multiVariant(GCBlocks.INDUSTRIAL_ARC_FURNACE)
                        .with(PropertyDispatch.property(dev.galacticraft.mod.content.block.machine.IndustrialArcFurnaceBlock.ASSEMBLING)
                                .select(false, Variant.variant().with(VariantProperties.MODEL, assembledModel))
                                .select(true, Variant.variant().with(VariantProperties.MODEL, assemblingModel)))
                        .with(BlockModelGenerators.createHorizontalFacingDispatch())
        );

        // Phase 2A 3x2x2 IE Metallurgy & Chemistry multiblock masters (machine_v5)
        createV5MultiblockMaster(generator, GCBlocks.VACUUM_METALLURGIC_INFUSER, "vacuum_metallurgic_infuser");
        createV5MultiblockMaster(generator, GCBlocks.COMPOSITE_AUTOCLAVE, "composite_autoclave");
        createV5MultiblockMaster(generator, GCBlocks.CHEMICAL_LEACHING_PLANT, "chemical_leaching_plant");
        createV5MultiblockMaster(generator, GCBlocks.REGOLITH_THERMAL_DESORBER, "regolith_thermal_desorber");

        // Phase 2B Chemical IE multiblock masters (machine_v5)
        createV5MultiblockMaster(generator, GCBlocks.REFINERY, "refinery");
        createV5MultiblockMaster(generator, GCBlocks.CRYOGENIC_GAS_PLANT, "cryogenic_gas_plant");
        createV5MultiblockMaster(generator, GCBlocks.SABATIER_CHEMICAL_REACTOR, "sabatier_chemical_reactor");

        // Phase 2B Compact 2x1x1 Electrolytic Separator (FOOT left + HEAD right)
        ResourceLocation elecLeft = Constant.id("block/machine_v5/electrolytic_separator_left");
        ResourceLocation elecRight = Constant.id("block/machine_v5/electrolytic_separator_right");
        ResourceLocation elecItem = Constant.id("block/machine_v5/electrolytic_separator_item");
        PropertyDispatch.C2<Direction, net.minecraft.world.level.block.state.properties.BedPart> elecDispatch =
                PropertyDispatch.properties(BlockStateProperties.HORIZONTAL_FACING, BlockStateProperties.BED_PART);
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            VariantProperties.Rotation rot = getRotationFromDirection(dir);
            elecDispatch.select(dir, net.minecraft.world.level.block.state.properties.BedPart.FOOT,
                    Variant.variant().with(VariantProperties.MODEL, elecLeft).with(VariantProperties.Y_ROT, rot));
            elecDispatch.select(dir, net.minecraft.world.level.block.state.properties.BedPart.HEAD,
                    Variant.variant().with(VariantProperties.MODEL, elecRight).with(VariantProperties.Y_ROT, rot));
        }
        generator.blockStateOutput.accept(MultiVariantGenerator.multiVariant(GCBlocks.ELECTROLYTIC_SEPARATOR).with(elecDispatch));
        generator.delegateItemModel(GCBlocks.ELECTROLYTIC_SEPARATOR, elecItem);

        // Phase 2A Compact 2x1x1 Industrial Rolling Press (FOOT left + HEAD right)
        ResourceLocation pressLeft = Constant.id("block/machine_v5/industrial_rolling_press_left");
        ResourceLocation pressRight = Constant.id("block/machine_v5/industrial_rolling_press_right");
        ResourceLocation pressItem = Constant.id("block/machine_v5/industrial_rolling_press_item");
        PropertyDispatch.C2<Direction, net.minecraft.world.level.block.state.properties.BedPart> pressDispatch =
                PropertyDispatch.properties(BlockStateProperties.HORIZONTAL_FACING, BlockStateProperties.BED_PART);
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            VariantProperties.Rotation rot = getRotationFromDirection(dir);
            pressDispatch.select(dir, net.minecraft.world.level.block.state.properties.BedPart.FOOT,
                    Variant.variant().with(VariantProperties.MODEL, pressLeft).with(VariantProperties.Y_ROT, rot));
            pressDispatch.select(dir, net.minecraft.world.level.block.state.properties.BedPart.HEAD,
                    Variant.variant().with(VariantProperties.MODEL, pressRight).with(VariantProperties.Y_ROT, rot));
        }
        generator.blockStateOutput.accept(MultiVariantGenerator.multiVariant(GCBlocks.INDUSTRIAL_ROLLING_PRESS).with(pressDispatch));
        generator.delegateItemModel(GCBlocks.INDUSTRIAL_ROLLING_PRESS, pressItem);
    }

    private static void createV5MultiblockMaster(BlockModelGenerators generator, Block block, String id) {
        ResourceLocation assembledModel = Constant.id("block/machine_v5/" + id);
        ResourceLocation assemblingModel = Constant.id("block/machine_v5/" + id + "_assembling");
        generator.blockStateOutput.accept(
                MultiVariantGenerator.multiVariant(block)
                        .with(PropertyDispatch.property(dev.galacticraft.mod.content.block.machine.AbstractIndustrialMultiblockBlock.ASSEMBLING)
                                .select(false, Variant.variant().with(VariantProperties.MODEL, assembledModel))
                                .select(true, Variant.variant().with(VariantProperties.MODEL, assemblingModel)))
                        .with(BlockModelGenerators.createHorizontalFacingDispatch())
        );
    }

    private static void createV5CubeBlock(BlockModelGenerators generator, Block block, String texName) {
        ResourceLocation tex = Constant.id("block/machine_v5/" + texName);
        ResourceLocation modelId = ModelTemplates.CUBE_ALL.create(block, TextureMapping.cube(tex), generator.modelOutput);
        generator.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(block, modelId));
        generator.delegateItemModel(block, modelId);
    }

    private static void createV5CoreBlock(BlockModelGenerators generator, Block block, String frontTexName) {
        ResourceLocation front = Constant.id("block/machine_v5/" + frontTexName);
        ResourceLocation side = Constant.id("block/machine_v5/aerospace_chassis");
        ResourceLocation top = Constant.id("block/machine_v5/industrial_steel");
        TextureMapping mapping = new TextureMapping()
                .put(TextureSlot.FRONT, front)
                .put(TextureSlot.SIDE, side)
                .put(TextureSlot.TOP, top);
        ResourceLocation modelId = ModelTemplates.CUBE_ORIENTABLE.create(block, mapping, generator.modelOutput);
        generator.blockStateOutput.accept(
                MultiVariantGenerator.multiVariant(block, Variant.variant().with(VariantProperties.MODEL, modelId))
                        .with(BlockModelGenerators.createHorizontalFacingDispatch())
        );
        generator.delegateItemModel(block, modelId);
    }

    private void generateAliasedFlatItem(ItemModelGenerators generator, Item item, ResourceLocation texture) {
        ModelTemplates.FLAT_ITEM.create(ModelLocationUtils.getModelLocation(item), TextureMapping.layer0(texture), generator.output);
    }
}