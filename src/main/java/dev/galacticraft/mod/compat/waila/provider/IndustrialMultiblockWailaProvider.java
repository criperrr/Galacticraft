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

package dev.galacticraft.mod.compat.waila.provider;

import dev.galacticraft.mod.attachments.MultiblockLinkManager;
import dev.galacticraft.mod.content.block.machine.ElectrolyticSeparatorBlock;
import dev.galacticraft.mod.content.block.machine.IndustrialRollingPressBlock;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockProxyBlock;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneProvider;
import mcp.mobius.waila.api.IBlockAccessor;
import mcp.mobius.waila.api.IBlockComponentProvider;
import mcp.mobius.waila.api.IPluginConfig;
import mcp.mobius.waila.api.ITargetRedirector;
import mcp.mobius.waila.api.ITooltip;
import mcp.mobius.waila.api.ITooltipComponent;
import mcp.mobius.waila.api.component.ItemComponent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * WTHIT provider for formed GC5 industrial multiblocks and 2x1x1 compact industrial machines.
 *
 * <p>Redirects any aimed {@link IndustrialMultiblockProxyBlock} cell (via
 * {@link MultiblockLinkManager#getMasterPos(Level, BlockPos)}) and the {@code HEAD} extension cell of
 * {@link IndustrialRollingPressBlock} straight to the master {@link BlockPos}, so WTHIT always displays
 * the real formed machine name, icon, and live telemetry regardless of which cell is targeted.
 */
public enum IndustrialMultiblockWailaProvider implements IBlockComponentProvider {
    INSTANCE;

    @SuppressWarnings("UnstableApiUsage")
    @Override
    public ITargetRedirector.@Nullable Result redirect(ITargetRedirector redirect, IBlockAccessor accessor, IPluginConfig config) {
        Level level = accessor.getWorld();
        BlockPos pos = accessor.getPosition();
        BlockState state = accessor.getBlockState();
        BlockPos masterPos = resolveMasterPos(level, pos, state);
        if (masterPos != null && !masterPos.equals(pos)) {
            BlockHitResult hit = new BlockHitResult(
                    masterPos.getCenter(),
                    accessor.getSide(),
                    masterPos,
                    accessor.getBlockHitResult().isInside()
            );
            return redirect.to(hit);
        }
        return null;
    }

    /**
     * Resolves a proxy or extension cell back to its owning machine master position, or {@code null}
     * if {@code pos} is already the master or is unlinked.
     */
    public static @Nullable BlockPos resolveMasterPos(Level level, BlockPos pos, BlockState state) {
        Block block = state.getBlock();
        if (block instanceof IndustrialMultiblockProxyBlock) {
            BlockPos masterPos = MultiblockLinkManager.getMasterPos(level, pos);
            if (masterPos != null && !masterPos.equals(pos)) {
                BlockState masterState = level.getBlockState(masterPos);
                if (!masterState.isAir() && !(masterState.getBlock() instanceof IndustrialMultiblockProxyBlock)) {
                    return masterPos;
                }
            }
            return null;
        }
        if (block instanceof IndustrialRollingPressBlock
                && state.hasProperty(IndustrialRollingPressBlock.PART)
                && state.getValue(IndustrialRollingPressBlock.PART) == BedPart.HEAD) {
            BlockPos footPos = IndustrialRollingPressBlock.resolveFootPos(pos, state);
            if (!footPos.equals(pos) && level.getBlockState(footPos).getBlock() instanceof IndustrialRollingPressBlock) {
                return footPos;
            }
        }
        if (block instanceof ElectrolyticSeparatorBlock
                && state.hasProperty(ElectrolyticSeparatorBlock.PART)
                && state.getValue(ElectrolyticSeparatorBlock.PART) == BedPart.HEAD) {
            BlockPos footPos = ElectrolyticSeparatorBlock.resolveFootPos(pos, state);
            if (!footPos.equals(pos) && level.getBlockState(footPos).getBlock() instanceof ElectrolyticSeparatorBlock) {
                return footPos;
            }
        }
        return null;
    }

    @Override
    public @Nullable ITooltipComponent getIcon(IBlockAccessor accessor, IPluginConfig config) {
        BlockState state = accessor.getBlockState();
        Block block = state.getBlock();
        if (block.asItem() == Items.AIR) {
            ItemStack clone = block.getCloneItemStack(accessor.getWorld(), accessor.getPosition(), state);
            if (!clone.isEmpty()) {
                return new ItemComponent(clone);
            }
        }
        return null;
    }

    @Override
    public void appendBody(ITooltip tooltip, IBlockAccessor accessor, IPluginConfig config) {
        if (!(accessor.getBlockEntity() instanceof SubZoneProvider provider)) {
            return;
        }
        SubZoneProvider.VisorTelemetry t = provider.getVisorTelemetry(null);
        if (t.assembling()) {
            tooltip.addLine(Component.translatable("tooltip.galacticraft.waila.assembling", t.progressPercent())
                    .withStyle(ChatFormatting.GOLD));
            return;
        }
        ChatFormatting statusColor = t.active() ? ChatFormatting.GREEN : ChatFormatting.GRAY;
        String statusKey = t.active() ? "tooltip.galacticraft.waila.status_active" : "tooltip.galacticraft.waila.status_idle";
        tooltip.addLine(Component.translatable(statusKey, t.progressPercent()).withStyle(statusColor));
        if (!t.summaryLine().isEmpty()) {
            tooltip.addLine(Component.literal(t.summaryLine()).withStyle(ChatFormatting.AQUA));
        }
    }
}
