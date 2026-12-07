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
import net.fabricmc.fabric.api.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.ByteArrayTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.function.Supplier;

/**
 * FRAPI {@link ForwardingBakedModel} wrapper for all Galacticraft 5 v4 3D machine models.
 * <p>
 * Provides two zero-overhead chunk-mesh upgrades while keeping 100% of sculpted 3D JSON geometry:
 * <ol>
 *   <li>Native FRAPI full-bright emissive and translucent per-quad materials (Sodium 0.6 + Iris safe)
 *       detected via {@code _emissive} and {@code _glass} sprite name conventions.</li>
 *   <li>Worker-thread-safe dynamic MachineLib {@link IOConfig} port connector overlays read exclusively
 *       from {@link BlockAndTintGetter#getBlockEntityRenderData(BlockPos)} ({@link MachineRenderData}).</li>
 * </ol>
 */
@Environment(EnvType.CLIENT)
public final class GCMachineBakedModel extends ForwardingBakedModel {
    private static final Set<String> V4_MACHINE_IDS = Set.of(
            "coal_generator", "basic_solar_panel", "advanced_solar_panel", "geothermal_generator",
            "energy_storage_module", "helium3_fusion_reactor",
            "compressor", "electric_compressor", "electric_furnace", "electric_arc_furnace",
            "circuit_fabricator", "refinery", "food_canner", "regolith_thermal_desorber",
            "isotopic_centrifuge", "vacuum_metallurgic_infuser", "chemical_leaching_plant",
            "composite_autoclave", "electrolytic_separator", "atmospheric_fractionator",
            "sabatier_chemical_reactor", "aero_refurbishment_bench",
            "chassis_bench", "electric_motor_bench", "wheel_locomotion_bench", "vehicle_accessories_bench",
            "oxygen_collector", "oxygen_compressor", "oxygen_decompressor", "oxygen_storage_module",
            "oxygen_sealer", "oxygen_bubble_distributor", "oxygen_detector", "cryogenic_chamber",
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
    private static final ResourceLocation IO_SOCKET = Constant.id("block/machine_v4/io_socket");
    private static final ResourceLocation IO_ENERGY_IN = Constant.id("block/machine_v4/io_energy_in_emissive");
    private static final ResourceLocation IO_ENERGY_OUT = Constant.id("block/machine_v4/io_energy_out_emissive");
    private static final ResourceLocation IO_ENERGY_BOTH = Constant.id("block/machine_v4/io_energy_both_emissive");
    private static final ResourceLocation IO_ITEM_IN = Constant.id("block/machine_v4/io_item_in_emissive");
    private static final ResourceLocation IO_ITEM_OUT = Constant.id("block/machine_v4/io_item_out_emissive");
    private static final ResourceLocation IO_ITEM_BOTH = Constant.id("block/machine_v4/io_item_both_emissive");
    private static final ResourceLocation IO_FLUID_IN = Constant.id("block/machine_v4/io_fluid_in_emissive");
    private static final ResourceLocation IO_FLUID_OUT = Constant.id("block/machine_v4/io_fluid_out_emissive");
    private static final ResourceLocation IO_FLUID_BOTH = Constant.id("block/machine_v4/io_fluid_both_emissive");
    private static final ResourceLocation IO_ANY_IN = Constant.id("block/machine_v4/io_any_in_emissive");
    private static final ResourceLocation IO_ANY_OUT = Constant.id("block/machine_v4/io_any_out_emissive");
    private static final ResourceLocation IO_ANY_BOTH = Constant.id("block/machine_v4/io_any_both_emissive");

    private static final Object MATERIAL_LOCK = new Object();
    private static volatile boolean materialsInitialized = false;
    private static @Nullable RenderMaterial emissiveSolidMaterial;
    private static @Nullable RenderMaterial translucentMaterial;
    private static @Nullable RenderMaterial emissiveTranslucentMaterial;
    private static @Nullable RenderMaterial cutoutSocketMaterial;
    private static @Nullable RenderMaterial emissiveCutoutMaterial;

    public GCMachineBakedModel(BakedModel wrapped) {
        this.wrapped = wrapped;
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
            cutoutSocketMaterial = finder.clear()
                    .blendMode(BlendMode.CUTOUT)
                    .find();
            emissiveCutoutMaterial = finder.clear()
                    .blendMode(BlendMode.CUTOUT)
                    .emissive(true)
                    .disableDiffuse(true)
                    .ambientOcclusion(TriState.FALSE)
                    .find();
            materialsInitialized = true;
        }
    }

    @Override
    public boolean isVanillaAdapter() {
        return false;
    }

    @Override
    public void emitBlockQuads(BlockAndTintGetter blockView, BlockState state, BlockPos pos, Supplier<RandomSource> randomSupplier, RenderContext context) {
        ensureMaterials();
        TextureAtlas atlas = Minecraft.getInstance().getModelManager().getAtlas(InventoryMenu.BLOCK_ATLAS);
        var spriteFinder = net.fabricmc.fabric.api.renderer.v1.model.SpriteFinder.get(atlas);

        context.pushTransform(quad -> applyMaterialOverrides(quad, spriteFinder));
        super.emitBlockQuads(blockView, state, pos, randomSupplier, context);
        context.popTransform();

        if (state.getBlock() instanceof MachineBlock && state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            Object data = blockView.getBlockEntityRenderData(pos);
            if (data instanceof MachineRenderData renderData) {
                IOConfig config = renderData.getIOConfig();
                if (config != null) {
                    emitIoPortOverlays(context.getEmitter(), atlas, state.getValue(BlockStateProperties.HORIZONTAL_FACING), config);
                }
            }
        }
    }

    @Override
    public void emitItemQuads(ItemStack stack, Supplier<RandomSource> randomSupplier, RenderContext context) {
        ensureMaterials();
        TextureAtlas atlas = Minecraft.getInstance().getModelManager().getAtlas(InventoryMenu.BLOCK_ATLAS);
        var spriteFinder = net.fabricmc.fabric.api.renderer.v1.model.SpriteFinder.get(atlas);

        context.pushTransform(quad -> applyMaterialOverrides(quad, spriteFinder));
        super.emitItemQuads(stack, randomSupplier, context);
        context.popTransform();

        if (stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof MachineBlock) {
            CustomData customData = stack.getOrDefault(DataComponents.BLOCK_ENTITY_DATA, CustomData.EMPTY);
            if (!customData.isEmpty()) {
                @SuppressWarnings("deprecation")
                CompoundTag nbt = customData.getUnsafe();
                if (nbt.contains(dev.galacticraft.machinelib.impl.Constant.Nbt.CONFIGURATION, Tag.TAG_BYTE_ARRAY)) {
                    IOConfig config = new IOConfig();
                    config.readTag(new ByteArrayTag(nbt.getByteArray(dev.galacticraft.machinelib.impl.Constant.Nbt.CONFIGURATION)));
                    emitIoPortOverlays(context.getEmitter(), atlas, Direction.NORTH, config);
                }
            }
        }
    }

    private static boolean applyMaterialOverrides(MutableQuadView quad, net.fabricmc.fabric.api.renderer.v1.model.SpriteFinder spriteFinder) {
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
        if (!path.startsWith(MACHINE_V4_PREFIX)) {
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

    private static void emitIoPortOverlays(QuadEmitter emitter, TextureAtlas atlas, Direction facing, IOConfig config) {
        TextureAtlasSprite socketSprite = atlas.getSprite(IO_SOCKET);
        for (Direction worldDir : DIRECTIONS) {
            BlockFace face = BlockFace.from(facing, worldDir);
            if (face == null || face == BlockFace.FRONT) {
                continue;
            }
            IOFace ioFace = config.get(face);
            ResourceType type = ioFace.getType();
            if (type == ResourceType.NONE || type == ResourceType.OVERRIDE) {
                continue;
            }
            ResourceLocation ledId = getIoLedTexture(type, ioFace.getFlow());
            if (ledId == null) {
                continue;
            }
            TextureAtlasSprite ledSprite = atlas.getSprite(ledId);

            // Recessed aerospace socket flush near the outer face boundary (0.28..0.72 = 7px square centered)
            emitter.square(worldDir, 0.28125F, 0.28125F, 0.71875F, 0.71875F, 0.004F);
            emitter.spriteBake(socketSprite, MutableQuadView.BAKE_LOCK_UV);
            emitter.color(-1, -1, -1, -1);
            if (cutoutSocketMaterial != null) {
                emitter.material(cutoutSocketMaterial);
            }
            emitter.emit();

            // Glowing semantic flow LED slightly proud of the socket (zero Z-fighting)
            emitter.square(worldDir, 0.28125F, 0.28125F, 0.71875F, 0.71875F, 0.002F);
            emitter.spriteBake(ledSprite, MutableQuadView.BAKE_LOCK_UV);
            emitter.color(-1, -1, -1, -1);
            if (emissiveCutoutMaterial != null) {
                emitter.material(emissiveCutoutMaterial);
            }
            emitter.emit();
        }
    }

    private static @Nullable ResourceLocation getIoLedTexture(ResourceType type, ResourceFlow flow) {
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
