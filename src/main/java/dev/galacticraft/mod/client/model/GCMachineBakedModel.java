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

package dev.galacticraft.mod.client.model;

import dev.galacticraft.machinelib.api.block.MachineBlock;
import dev.galacticraft.machinelib.api.machine.MachineRenderData;
import dev.galacticraft.machinelib.api.machine.configuration.IOConfig;
import dev.galacticraft.machinelib.api.machine.configuration.IOFace;
import dev.galacticraft.machinelib.api.transfer.ResourceFlow;
import dev.galacticraft.machinelib.api.transfer.ResourceType;
import dev.galacticraft.machinelib.api.util.BlockFace;
import dev.galacticraft.mod.Constant;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.renderer.v1.Renderer;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.material.BlendMode;
import net.fabricmc.fabric.api.renderer.v1.material.MaterialFinder;
import net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial;
import net.fabricmc.fabric.api.renderer.v1.mesh.Mesh;
import net.fabricmc.fabric.api.renderer.v1.mesh.MeshBuilder;
import net.fabricmc.fabric.api.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.model.SpriteFinder;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * FRAPI {@link ForwardingBakedModel} wrapper for all Galacticraft 5 v4 3D machine models.
 * <p>
 * Provides two zero-overhead chunk-mesh upgrades while keeping 100% of sculpted 3D JSON geometry:
 * <ol>
 *   <li>Native FRAPI full-bright emissive and translucent per-quad materials (Sodium 0.6 + Iris safe)
 *       detected via {@code _emissive} and {@code _glass} sprite name conventions.</li>
 *   <li>Worker-thread-safe, ultra-discreet flush MachineLib {@link IOConfig} port indicators emitted
 *       strictly on verified large flat solid hull faces from {@link GCMachineIoFaceRegistry}.</li>
 * </ol>
 */
@Environment(EnvType.CLIENT)
public final class GCMachineBakedModel extends ForwardingBakedModel {
    private static final Set<String> V4_MACHINE_IDS = Set.of(
            "coal_generator", "basic_solar_panel", "advanced_solar_panel", "geothermal_generator",
            "energy_storage_module", "helium3_fusion_reactor", "fusion_cell_synthesizer",
            "compressor", "electric_compressor", "electric_furnace", "electric_arc_furnace",
            "circuit_fabricator", "refinery", "food_canner", "regolith_thermal_desorber",
            "isotopic_centrifuge", "vacuum_metallurgic_infuser", "chemical_leaching_plant",
            "composite_autoclave", "electrolytic_separator", "atmospheric_fractionator",
            "sabatier_chemical_reactor", "aero_refurbishment_bench",
            "chassis_bench", "electric_motor_bench", "wheel_locomotion_bench", "vehicle_accessories_bench",
            "oxygen_collector", "oxygen_compressor", "gas_compressor", "oxygen_decompressor", "oxygen_storage_module",
            "oxygen_sealer", "oxygen_detector", "cryogenic_chamber",
            "research_workbench", "observatory_telescope", "geological_analyzer",
            "environmental_test_chamber", "zero_g_research_chamber", "aerospace_rd_terminal",
            "research_data_link", "telemetry_analyzer",
            "fuel_loader", "cargo_loader", "cargo_unloader", "launch_controller",
            "station_controller", "gravity_normalizer", "landing_pad_terminal",
            "air_lock_controller", "docking_port", "hangar_terminal",
            "short_range_telepad", "astro_miner_base"
    );

    public static boolean isV4MachineId(String path) {
        return V4_MACHINE_IDS.contains(path);
    }

    private static final Direction[] DIRECTIONS = Direction.values();
    private static final String MACHINE_V4_PREFIX = "block/machine_v4/";
    private static final ResourceLocation IO_ENERGY_IN = Constant.id("block/machine_v4/io_energy_in");
    private static final ResourceLocation IO_ENERGY_OUT = Constant.id("block/machine_v4/io_energy_out");
    private static final ResourceLocation IO_ENERGY_BOTH = Constant.id("block/machine_v4/io_energy_both");
    private static final ResourceLocation IO_ITEM_IN = Constant.id("block/machine_v4/io_item_in");
    private static final ResourceLocation IO_ITEM_OUT = Constant.id("block/machine_v4/io_item_out");
    private static final ResourceLocation IO_ITEM_BOTH = Constant.id("block/machine_v4/io_item_both");
    private static final ResourceLocation IO_FLUID_IN = Constant.id("block/machine_v4/io_fluid_in");
    private static final ResourceLocation IO_FLUID_OUT = Constant.id("block/machine_v4/io_fluid_out");
    private static final ResourceLocation IO_FLUID_BOTH = Constant.id("block/machine_v4/io_fluid_both");
    private static final ResourceLocation IO_ANY_IN = Constant.id("block/machine_v4/io_any_in");
    private static final ResourceLocation IO_ANY_OUT = Constant.id("block/machine_v4/io_any_out");
    private static final ResourceLocation IO_ANY_BOTH = Constant.id("block/machine_v4/io_any_both");

    private static final Object MATERIAL_LOCK = new Object();
    private static volatile boolean materialsInitialized = false;
    private static @Nullable RenderMaterial standardMaterial;
    private static @Nullable RenderMaterial emissiveSolidMaterial;
    private static @Nullable RenderMaterial translucentMaterial;
    private static @Nullable RenderMaterial emissiveTranslucentMaterial;
    private static @Nullable RenderMaterial cutoutPortMaterial;
    private static volatile @Nullable TextureAtlas cachedIoAtlas;
    private static final Map<ResourceLocation, TextureAtlasSprite> IO_SPRITE_CACHE = new ConcurrentHashMap<>();

    private final @Nullable BakedModel extraPart;
    private final float extraDx;
    private final float extraDy;
    private final float extraDz;
    private volatile @Nullable Mesh cachedPhaseAMesh;
    private volatile boolean phaseABakeAttempted;

    public GCMachineBakedModel(BakedModel wrapped) {
        this(wrapped, null, 0.0F, 0.0F, 0.0F);
    }

    public GCMachineBakedModel(BakedModel wrapped, @Nullable BakedModel extraPart, float extraDx, float extraDy, float extraDz) {
        this.wrapped = wrapped;
        this.extraPart = extraPart;
        this.extraDx = extraDx;
        this.extraDy = extraDy;
        this.extraDz = extraDz;
    }

    public static void clearStaticCaches() {
        cachedIoAtlas = null;
        IO_SPRITE_CACHE.clear();
    }

    private static void ensureMaterials() {
        if (materialsInitialized) {
            return;
        }
        synchronized (MATERIAL_LOCK) {
            if (materialsInitialized) {
                return;
            }
            Renderer renderer = RendererAccess.INSTANCE.getRenderer();
            if (renderer == null) {
                return;
            }
            MaterialFinder finder = renderer.materialFinder();
            standardMaterial = finder.clear().find();
            emissiveSolidMaterial = finder.clear()
                    .blendMode(BlendMode.SOLID)
                    .emissive(true)
                    .disableDiffuse(true)
                    .ambientOcclusion(TriState.FALSE)
                    .find();
            translucentMaterial = finder.clear()
                    .blendMode(BlendMode.TRANSLUCENT)
                    .find();
            emissiveTranslucentMaterial = finder.clear()
                    .blendMode(BlendMode.TRANSLUCENT)
                    .emissive(true)
                    .disableDiffuse(true)
                    .ambientOcclusion(TriState.FALSE)
                    .find();
            cutoutPortMaterial = finder.clear()
                    .blendMode(BlendMode.CUTOUT)
                    .find();
            materialsInitialized = true;
        }
    }

    private @Nullable Mesh getOrBakePhaseAMesh(TextureAtlas atlas) {
        if (this.phaseABakeAttempted) {
            return this.cachedPhaseAMesh;
        }
        if (!(this.wrapped instanceof net.minecraft.client.resources.model.SimpleBakedModel)) {
            this.phaseABakeAttempted = true;
            return null;
        }
        synchronized (this) {
            if (this.phaseABakeAttempted) {
                return this.cachedPhaseAMesh;
            }
            Renderer renderer = RendererAccess.INSTANCE.getRenderer();
            if (renderer == null || !materialsInitialized || standardMaterial == null) {
                return null;
            }
            MeshBuilder builder = renderer.meshBuilder();
            QuadEmitter emitter = builder.getEmitter();
            SpriteFinder spriteFinder = SpriteFinder.get(atlas);
            RandomSource rand = RandomSource.create(42L);

            for (Direction side : DIRECTIONS) {
                bakeSideQuads(emitter, this.wrapped.getQuads(null, side, rand), side, spriteFinder, 0.0F, 0.0F, 0.0F);
            }
            bakeSideQuads(emitter, this.wrapped.getQuads(null, null, rand), null, spriteFinder, 0.0F, 0.0F, 0.0F);

            if (this.extraPart != null) {
                for (Direction side : DIRECTIONS) {
                    bakeSideQuads(emitter, this.extraPart.getQuads(null, side, rand), null, spriteFinder, this.extraDx, this.extraDy, this.extraDz);
                }
                bakeSideQuads(emitter, this.extraPart.getQuads(null, null, rand), null, spriteFinder, this.extraDx, this.extraDy, this.extraDz);
            }

            Mesh mesh = builder.build();
            this.cachedPhaseAMesh = mesh;
            this.phaseABakeAttempted = true;
            return mesh;
        }
    }

    private static void bakeSideQuads(
            QuadEmitter emitter,
            List<BakedQuad> quads,
            @Nullable Direction cullFace,
            SpriteFinder spriteFinder,
            float dx,
            float dy,
            float dz
    ) {
        boolean translate = dx != 0.0F || dy != 0.0F || dz != 0.0F;
        for (int i = 0; i < quads.size(); i++) {
            BakedQuad quad = quads.get(i);
            emitter.fromVanilla(quad, standardMaterial, cullFace);
            if (translate) {
                for (int v = 0; v < 4; v++) {
                    emitter.pos(v, emitter.x(v) + dx, emitter.y(v) + dy, emitter.z(v) + dz);
                }
            }
            applyMaterialOverrides(emitter, spriteFinder);
            emitter.emit();
        }
    }

    private static TextureAtlasSprite getCachedIoSprite(TextureAtlas atlas, ResourceLocation portId) {
        if (cachedIoAtlas != atlas) {
            synchronized (MATERIAL_LOCK) {
                if (cachedIoAtlas != atlas) {
                    IO_SPRITE_CACHE.clear();
                    cachedIoAtlas = atlas;
                }
            }
        }
        return IO_SPRITE_CACHE.computeIfAbsent(portId, atlas::getSprite);
    }

    @Override
    public boolean isVanillaAdapter() {
        return false;
    }

    @Override
    public void emitBlockQuads(BlockAndTintGetter blockView, BlockState state, BlockPos pos, Supplier<RandomSource> randomSupplier, RenderContext context) {
        ensureMaterials();
        TextureAtlas atlas = Minecraft.getInstance().getModelManager().getAtlas(InventoryMenu.BLOCK_ATLAS);

        // Phase A: Pre-baked static geometry with _emissive / _glass materials (zero SpriteFinder per chunk rebuild)
        Mesh phaseAMesh = getOrBakePhaseAMesh(atlas);
        if (phaseAMesh != null) {
            phaseAMesh.outputTo(context.getEmitter());
        } else {
            SpriteFinder spriteFinder = SpriteFinder.get(atlas);
            context.pushTransform(quad -> applyMaterialOverrides(quad, spriteFinder));
            super.emitBlockQuads(blockView, state, pos, randomSupplier, context);
            context.popTransform();
        }

        // Phase B: Dynamic per-BlockPos MachineLib IOConfig flush port overlays (skip on IE multiblocks with physical world I/O ports)
        if (state.getBlock() instanceof MachineBlock
                && !(state.getBlock() instanceof dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockMasterBlock)
                && state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            Object data = blockView.getBlockEntityRenderData(pos);
            if (data instanceof MachineRenderData renderData) {
                IOConfig config = renderData.getIOConfig();
                if (config != null) {
                    String machineId = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
                    emitIoPortOverlays(context.getEmitter(), atlas, machineId, state.getValue(BlockStateProperties.HORIZONTAL_FACING), config);
                }
            }
        }
    }

    @Override
    public void emitItemQuads(ItemStack stack, Supplier<RandomSource> randomSupplier, RenderContext context) {
        ensureMaterials();
        TextureAtlas atlas = Minecraft.getInstance().getModelManager().getAtlas(InventoryMenu.BLOCK_ATLAS);

        // Phase A: Pre-baked static mesh (eliminates 300-900 SpriteFinder lookups per frame in GUI/hand)
        Mesh phaseAMesh = getOrBakePhaseAMesh(atlas);
        if (phaseAMesh != null) {
            phaseAMesh.outputTo(context.getEmitter());
        } else {
            SpriteFinder spriteFinder = SpriteFinder.get(atlas);
            context.pushTransform(quad -> applyMaterialOverrides(quad, spriteFinder));
            super.emitItemQuads(stack, randomSupplier, context);
            context.popTransform();
        }
    }

    private static boolean applyMaterialOverrides(MutableQuadView quad, SpriteFinder spriteFinder) {
        if (!materialsInitialized) {
            return true;
        }
        float u = (quad.u(0) + quad.u(1) + quad.u(2) + quad.u(3)) * 0.25F;
        float v = (quad.v(0) + quad.v(1) + quad.v(2) + quad.v(3)) * 0.25F;
        TextureAtlasSprite sprite = spriteFinder.find(u, v);
        if (sprite == null) {
            return true;
        }
        String path = sprite.contents().name().getPath();
        if (!path.startsWith(MACHINE_V4_PREFIX) && !path.startsWith("block/machine_v5/")) {
            return true;
        }
        boolean isGlass = path.contains("_glass");
        boolean isEmissive = path.endsWith("_emissive");
        if (isGlass && isEmissive && emissiveTranslucentMaterial != null) {
            quad.material(emissiveTranslucentMaterial);
        } else if (isGlass && translucentMaterial != null) {
            quad.material(translucentMaterial);
        } else if (isEmissive && emissiveSolidMaterial != null) {
            quad.material(emissiveSolidMaterial);
        }
        return true;
    }

    private static void emitIoPortOverlays(QuadEmitter emitter, TextureAtlas atlas, String machineId, Direction facing, IOConfig config) {
        for (Direction worldDir : DIRECTIONS) {
            BlockFace face = BlockFace.from(facing, worldDir);
            if (face == null || face == BlockFace.FRONT) {
                continue;
            }
            GCMachineIoFaceRegistry.PortRect rect = GCMachineIoFaceRegistry.getPort(machineId, face);
            if (rect == null) {
                continue;
            }
            IOFace ioFace = config.get(face);
            ResourceType type = ioFace.getType();
            if (type == ResourceType.NONE || type == ResourceType.OVERRIDE) {
                continue;
            }
            ResourceLocation portId = getIoPortTexture(type, ioFace.getFlow());
            if (portId == null) {
                continue;
            }
            TextureAtlasSprite portSprite = getCachedIoSprite(atlas, portId);

            float left = rect.left();
            float bottom = rect.bottom();
            float right = rect.right();
            float top = rect.top();
            if (worldDir == Direction.UP || worldDir == Direction.DOWN) {
                // Rotate top/bottom UV rectangle cleanly around (0.5, 0.5) to match horizontal block facing
                float l = left;
                float b = bottom;
                float r = right;
                float t = top;
                boolean up = (worldDir == Direction.UP);
                switch (facing) {
                    case EAST -> {
                        if (up) {
                            left = b;
                            bottom = 1.0F - r;
                            right = t;
                            top = 1.0F - l;
                        } else {
                            left = 1.0F - t;
                            bottom = l;
                            right = 1.0F - b;
                            top = r;
                        }
                    }
                    case SOUTH -> {
                        left = 1.0F - r;
                        bottom = 1.0F - t;
                        right = 1.0F - l;
                        top = 1.0F - b;
                    }
                    case WEST -> {
                        if (up) {
                            left = 1.0F - t;
                            bottom = l;
                            right = 1.0F - b;
                            top = r;
                        } else {
                            left = b;
                            bottom = 1.0F - r;
                            right = t;
                            top = 1.0F - l;
                        }
                    }
                    default -> {
                    }
                }
            }

            // Single ultra-discreet shaded cutout port plate seated flush on the real solid hull face
            emitter.square(worldDir, left, bottom, right, top, rect.depth());
            emitter.spriteBake(portSprite, MutableQuadView.BAKE_LOCK_UV);
            emitter.color(-1, -1, -1, -1);
            if (cutoutPortMaterial != null) {
                emitter.material(cutoutPortMaterial);
            }
            emitter.emit();
        }
    }

    private static @Nullable ResourceLocation getIoPortTexture(ResourceType type, ResourceFlow flow) {
        return switch (type) {
            case ENERGY -> switch (flow) {
                case INPUT -> IO_ENERGY_IN;
                case OUTPUT -> IO_ENERGY_OUT;
                case BOTH -> IO_ENERGY_BOTH;
            };
            case ITEM -> switch (flow) {
                case INPUT -> IO_ITEM_IN;
                case OUTPUT -> IO_ITEM_OUT;
                case BOTH -> IO_ITEM_BOTH;
            };
            case FLUID -> switch (flow) {
                case INPUT -> IO_FLUID_IN;
                case OUTPUT -> IO_FLUID_OUT;
                case BOTH -> IO_FLUID_BOTH;
            };
            case ANY -> switch (flow) {
                case INPUT -> IO_ANY_IN;
                case OUTPUT -> IO_ANY_OUT;
                case BOTH -> IO_ANY_BOTH;
            };
            default -> null;
        };
    }
}
