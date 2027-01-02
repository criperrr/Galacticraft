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

package dev.galacticraft.mod.content.item;

import dev.galacticraft.api.component.GCDataComponents;
import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockBlueprint;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Non-placeable virtual multiblock blueprint display item used across JEI, REI, and EMI so every
 * formed industrial multiblock is directly searchable by its localized name with a live 3D miniature
 * icon, shows its exact block bill of materials on {@code R}, and links directly to its machine
 * recipes on {@code U}.
 */
public class IndustrialMultiblockPreviewItem extends Item {
    public IndustrialMultiblockPreviewItem(Properties properties) {
        super(properties);
    }

    public static @NotNull ItemStack createStack(@NotNull ResourceLocation blueprintId) {
        ItemStack stack = new ItemStack(GCItems.MULTIBLOCK_PREVIEW);
        stack.set(GCDataComponents.MULTIBLOCK_ID, blueprintId);
        return stack;
    }

    public static @Nullable ResourceLocation getBlueprintId(@NotNull ItemStack stack) {
        return stack.get(GCDataComponents.MULTIBLOCK_ID);
    }

    public static @Nullable IndustrialMultiblockBlueprint getBlueprint(@NotNull ItemStack stack) {
        ResourceLocation id = getBlueprintId(stack);
        return id != null ? IndustrialMultiblockRegistry.get(id) : null;
    }

    public static @NotNull List<ItemStack> allStacks() {
        List<ItemStack> out = new ArrayList<>();
        for (IndustrialMultiblockBlueprint bp : IndustrialMultiblockRegistry.all()) {
            out.add(createStack(bp.id()));
        }
        return out;
    }

    /**
     * Aggregates the exact structural block bill of materials required to assemble the given
     * multiblock in Normal/Easy difficulty (Core + Structural Chassis + Heavy Engineering +
     * Universal I/O Ports + Reinforced Chamber Glass).
     */
    public static @NotNull Map<Block, Integer> billOfMaterials(@NotNull IndustrialMultiblockBlueprint bp) {
        Map<Block, Integer> counts = new LinkedHashMap<>();
        for (IndustrialMultiblockBlueprint.CellRequirement cell : bp.cells()) {
            Block block = cell.displayBlock(bp.category(), GCModDifficulty.NORMAL);
            counts.merge(block, 1, Integer::sum);
        }
        return counts;
    }

    @Override
    public @NotNull Component getName(@NotNull ItemStack stack) {
        IndustrialMultiblockBlueprint bp = getBlueprint(stack);
        if (bp != null) {
            return Component.translatable(bp.nameKey());
        }
        return super.getName(stack);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        IndustrialMultiblockBlueprint bp = getBlueprint(stack);
        if (bp == null) {
            tooltip.add(Component.translatable("tooltip.galacticraft.multiblock_blueprint.generic").withStyle(ChatFormatting.GRAY));
            return;
        }
        Block core = IndustrialMultiblockRegistry.coreBlockFor(bp.category());
        tooltip.add(Component.translatable("tooltip.galacticraft.multiblock_blueprint.size",
                bp.sizeX(), bp.sizeY(), bp.sizeZ(), core.getName()).withStyle(ChatFormatting.AQUA));
        for (Map.Entry<Block, Integer> entry : billOfMaterials(bp).entrySet()) {
            tooltip.add(Component.literal("  " + entry.getValue() + "x ")
                    .append(entry.getKey().getName())
                    .withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("tooltip.galacticraft.multiblock_blueprint.assemble_hint")
                .withStyle(ChatFormatting.GOLD));
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            IndustrialMultiblockBlueprint bp = getBlueprint(stack);
            if (bp != null) {
                Block core = IndustrialMultiblockRegistry.coreBlockFor(bp.category());
                player.displayClientMessage(
                        Component.translatable("tooltip.galacticraft.multiblock_blueprint.size",
                                bp.sizeX(), bp.sizeY(), bp.sizeZ(), core.getName()).withStyle(ChatFormatting.AQUA),
                        true
                );
            }
        }
        return InteractionResultHolder.pass(stack);
    }
}
