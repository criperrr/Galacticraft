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

import dev.galacticraft.mod.content.block.decoration.FlagBlock;
import dev.galacticraft.mod.content.block.entity.decoration.FlagBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.BeamNode;
import dev.galacticraft.mod.content.block.entity.machine.BeamReceiverBlockEntity;
import dev.galacticraft.mod.content.block.entity.machine.LaserWavelength;
import dev.galacticraft.mod.content.block.entity.machine.OpticalBeamPhysics;
import dev.galacticraft.mod.content.block.special.CryogenicChamberBlock;
import dev.galacticraft.mod.content.block.special.CryogenicChamberPart;
import dev.galacticraft.mod.util.TooltipUtil;
import dev.galacticraft.mod.util.Translations;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.RailShape;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class StandardWrenchItem extends Item {
    private record PendingBeamLink(int worldIdentity, net.minecraft.resources.ResourceKey<Level> dimension, BlockPos sourcePos) {
    }

    private static final java.util.Map<java.util.UUID, PendingBeamLink> PENDING_BEAM_LINKS = new java.util.concurrent.ConcurrentHashMap<>();

    public StandardWrenchItem(Properties settings) {
        super(settings);
    }

    private static <T extends Comparable<T>> BlockState cycle(BlockState state, Property<T> property, Iterable<T> values, boolean reverse) {
        return state.setValue(property, cycle(values, state.getValue(property), reverse));
    }

    private static <T extends Comparable<T>> BlockState cycle(BlockState state, Property<T> property, boolean reverse) {
        return state.setValue(property, cycle(property.getPossibleValues(), state.getValue(property), reverse));
    }

    private static <T> T cycle(Iterable<T> values, T obj, boolean reverse) {
        return reverse ? Util.findPreviousInIterable(values, obj) : Util.findNextInIterable(values, obj);
    }

    @Override
    public @NotNull InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        Level world = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = world.getBlockState(pos);
        Block block = state.getBlock();

        if (world.isClientSide && player != null) {
            if (dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialHologramClientBridge.handleWrenchClient(context)) {
                return InteractionResult.SUCCESS;
            }
            if (block instanceof dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialCoreBlock) {
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        }

        if (!world.isClientSide && player != null) {
            if (block instanceof dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialCoreBlock
                    && world instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                if (dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry.tryForm(serverLevel, pos, player)) {
                    if (!player.isCreative()) {
                        context.getItemInHand().hurtAndBreak(1, player, net.minecraft.world.entity.LivingEntity.getSlotForHand(context.getHand()));
                    }
                    return InteractionResult.SUCCESS;
                }
            }
            // Guard formed multi-voxel masters & proxies from generic in-place facing rotation
            if (world.getBlockEntity(pos) instanceof dev.galacticraft.api.multiblock.MultiVoxelMaster
                    || block instanceof dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockProxyBlock) {
                return InteractionResult.PASS;
            }
            if (world.getBlockEntity(pos) instanceof BeamNode clickedNode) {
                return handleBeamNodeLinking(world, pos, player, clickedNode);
            }
            boolean handled = false;

            if (block.getStateDefinition().getProperty("facing") instanceof EnumProperty property) {
                if (block instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                    BlockPos otherPos = pos.relative(ChestBlock.getConnectedDirection(state));
                    BlockState otherState = world.getBlockState(otherPos);
                    Direction facing = state.getValue(ChestBlock.FACING).getOpposite();
                    world.setBlock(otherPos, state.setValue(ChestBlock.FACING, facing), Block.UPDATE_ALL);
                    world.setBlock(pos, otherState.setValue(ChestBlock.FACING, facing), Block.UPDATE_ALL);
                    handled = true;
                } else if (block instanceof BedBlock) {
                    BlockPos otherPos = pos.relative(BedBlock.getConnectedDirection(state));
                    BlockState otherState = world.getBlockState(otherPos);
                    Direction facing = state.getValue(BedBlock.FACING).getOpposite();
                    world.setBlock(otherPos, state.setValue(BedBlock.FACING, facing), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    world.setBlock(pos, otherState.setValue(BedBlock.FACING, facing), Block.UPDATE_ALL);
                    handled = true;
                } else if (block instanceof CryogenicChamberBlock || block instanceof CryogenicChamberPart) {
                    int offset = (block instanceof CryogenicChamberPart && state.getValue(CryogenicChamberPart.TOP)) ? -2 :
                            (block instanceof CryogenicChamberPart) ? -1 : 0;
                    for (int i = 0; i < 3; i++) {
                        BlockPos partPos = pos.above(i + offset);
                        BlockState newState = cycle(world.getBlockState(partPos), property, player.isShiftKeyDown());
                        world.setBlock(partPos, newState, Block.UPDATE_ALL);
                    }
                    handled = true;
                } else {
                    Collection<?> possibleValues = property.getPossibleValues();
                    if (possibleValues.stream().allMatch(Direction.class::isInstance)) {
                        Collection<Direction> sortedValues = ((Collection<Direction>) possibleValues).stream()
                                .sorted(Comparator.comparingInt(Direction::get2DDataValue))
                                .filter(dir -> state.setValue(property, dir).canSurvive(world, pos))
                                .collect(Collectors.toList());

                        BlockState newState = cycle(state, property, sortedValues, player.isShiftKeyDown());
                        world.setBlock(pos, newState, Block.UPDATE_ALL);
                        handled = true;
                    }
                }
            } else if (block.getStateDefinition().getProperty("axis") instanceof EnumProperty property) {
                BlockState newState = cycle(state, property, player.isShiftKeyDown());
                world.setBlock(pos, newState, Block.UPDATE_ALL);
                handled = true;
            } else if (block.getStateDefinition().getProperty("rotation") instanceof IntegerProperty property) {
                BlockState newState = cycle(state, property, player.isShiftKeyDown());
                world.setBlock(pos, newState, Block.UPDATE_ALL);
                handled = true;
            } else if (block instanceof BaseRailBlock && block.getStateDefinition().getProperty("shape") instanceof EnumProperty property) {
                Collection<?> possibleValues = property.getPossibleValues();
                if (possibleValues.stream().allMatch(RailShape.class::isInstance)) {
                    Collection<RailShape> sortedValues = ((Collection<RailShape>) possibleValues).stream()
                            .filter(shape -> !BaseRailBlock.shouldBeRemoved(pos, world, shape))
                            .collect(Collectors.toList());

                    BlockState newState = cycle(state, property, sortedValues, player.isShiftKeyDown());
                    world.setBlock(pos, newState, Block.UPDATE_ALL);
                    handled = true;
                }
            } else if (FlagBlock.getBaseBlockEntity(world, pos) instanceof FlagBlockEntity flag) {
                int rotation = player.isShiftKeyDown() ? -1 : 1;
                float yaw = flag.getYaw();
                yaw = (Math.round(yaw / 22.5) + rotation) * 22.5f;
                flag.setYaw(yaw % 360);
                handled = true;
            }

            if (handled) {
                context.getItemInHand().hurtAndBreak(1, player,
                        context.getHand() == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
                return InteractionResult.SUCCESS;
            }
        }

        // Fallback
        return super.useOn(context);
    }

    private static InteractionResult handleBeamNodeLinking(Level world, BlockPos pos, Player player, BeamNode clickedNode) {
        if (player.isShiftKeyDown()) {
            clickedNode.setTargetPos(null);
            PENDING_BEAM_LINKS.remove(player.getUUID());
            player.displayClientMessage(Component.literal("Optical laser link cleared."), true);
            return InteractionResult.SUCCESS;
        }
        PendingBeamLink pending = PENDING_BEAM_LINKS.get(player.getUUID());
        int worldId = System.identityHashCode(world);
        if (pending == null || pending.worldIdentity() != worldId || !pending.dimension().equals(world.dimension())
                || pending.sourcePos().equals(pos) || !world.isLoaded(pending.sourcePos())
                || !(world.getBlockEntity(pending.sourcePos()) instanceof BeamNode sourceNode)) {
            PENDING_BEAM_LINKS.put(player.getUUID(), new PendingBeamLink(worldId, world.dimension(), pos.immutable()));
            player.displayClientMessage(Component.literal(String.format(
                    "Laser link source locked [%d, %d, %d] — right-click target Receiver/Reflector",
                    pos.getX(), pos.getY(), pos.getZ())), true);
            return InteractionResult.SUCCESS;
        }

        LaserWavelength wl = sourceNode instanceof BeamReceiverBlockEntity tx ? tx.getWavelength() : LaserWavelength.CYAN_488NM;
        OpticalBeamPhysics.EnvironmentProfile env = OpticalBeamPhysics.resolveEnvironment(world);
        double dist = Math.sqrt(pending.sourcePos().distSqr(pos));
        double maxRange = OpticalBeamPhysics.computeMaxRange(env, wl);

        if (dist > maxRange) {
            player.displayClientMessage(Component.literal(String.format(
                    "Out of range (%.1fm > %.0fm max for %s in %s) — use longer wavelength or add a Reflector!",
                    dist, maxRange, wl.getLabel(), env.label())), true);
            return InteractionResult.SUCCESS;
        }

        if (sourceNode instanceof BeamReceiverBlockEntity sourceTx) {
            sourceTx.setMode(BeamReceiverBlockEntity.Mode.TRANSMIT);
        }
        if (clickedNode instanceof BeamReceiverBlockEntity targetRx && targetRx.getTargetPos() == null) {
            targetRx.setMode(BeamReceiverBlockEntity.Mode.RECEIVE);
        }
        sourceNode.setTargetPos(pos);
        PENDING_BEAM_LINKS.remove(player.getUUID());
        world.playSound(null, pos, net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP,
                net.minecraft.sounds.SoundSource.BLOCKS, 0.65F, 1.35F);

        OpticalBeamPhysics.RayResult ray = OpticalBeamPhysics.traceLineOfSight(world, pending.sourcePos(), pos);
        double hopEff = OpticalBeamPhysics.computeHopEfficiency(env, wl, dist, ray.glassCount(), false);
        player.displayClientMessage(Component.literal(String.format(
                "Laser Linked! %.1fm / %.0fm • Eff: %.1f%% • LoS: %s",
                dist, maxRange, hopEff * 100.0D, ray.clear() ? "CLEAR" : "OBSTRUCTED")), true);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag options) {
        TooltipUtil.appendLshiftTooltip(Translations.Tooltip.STANDARD_WRENCH, tooltip);
        super.appendHoverText(stack, context, tooltip, options);
    }
}
