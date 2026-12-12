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

package dev.galacticraft.mod.network.c2s;

import dev.galacticraft.api.accessor.SatelliteAccessor;
import dev.galacticraft.api.registry.AddonRegistries;
import dev.galacticraft.api.universe.celestialbody.CelestialBody;
import dev.galacticraft.api.universe.celestialbody.satellite.Orbitable;
import dev.galacticraft.api.util.StreamCodecs;
import dev.galacticraft.impl.network.c2s.C2SPayload;
import dev.galacticraft.impl.universe.celestialbody.type.SatelliteType;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.Galacticraft;
import dev.galacticraft.mod.attachments.GCServerPlayer;
import dev.galacticraft.mod.config.GCConfigUtil;
import dev.galacticraft.mod.content.advancements.GCTriggers;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.content.rocket.launch.UnmannedOrbitalDispatchManager;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;


public record SatelliteCreationPayload(ResourceKey<CelestialBody<?, ?>> body) implements C2SPayload {
    public static final StreamCodec<RegistryFriendlyByteBuf, SatelliteCreationPayload> STREAM_CODEC =
            StreamCodecs.ofResourceKey(AddonRegistries.CELESTIAL_BODY)
                    .map(SatelliteCreationPayload::new, SatelliteCreationPayload::body);

    public static final ResourceLocation ID = Constant.id("create_satellite");
    public static final Type<SatelliteCreationPayload> TYPE = new Type<>(ID);

    private enum CoreConsumeSource {
        NONE,
        MANNED_ROCKET,
        UNMANNED_ORBITAL
    }

    @Override
    public void handle(ServerPlayNetworking.@NotNull Context context) {
        if (!Galacticraft.CONFIG.enableSpaceStationCreation()) {
            Constant.LOGGER.warn(
                    "Blocked space station creation from {} because space station creation is disabled in the server config.",
                    context.player().getScoreboardName()
            );
            return;
        }

        ServerPlayer player = context.player();
        if (!player.galacticraft$isCelestialScreenActive()
                && !UnmannedOrbitalDispatchManager.hasActiveSelection(player.getUUID())) {
            Constant.LOGGER.warn(
                    "Blocked space station creation from {} because celestial selection screen is not active.",
                    player.getScoreboardName()
            );
            return;
        }

        CoreConsumeSource consumeSource = CoreConsumeSource.NONE;
        try {
            Registry<CelestialBody<?, ?>> celestialBodies = context.server()
                    .registryAccess()
                    .registryOrThrow(AddonRegistries.CELESTIAL_BODY);

            CelestialBody parentBody = celestialBodies.getOrThrow(body);

            if (!(parentBody.type() instanceof Orbitable orbitable)) {
                Constant.LOGGER.warn(
                        "Blocked invalid satellite creation request from {} for non-orbitable body {}.",
                        player.getScoreboardName(),
                        body.location()
                );
                return;
            }

            var existingSatellites = ((SatelliteAccessor) context.server()).galacticraft$getSatellites();
            int existingAtBody = SatelliteType.countStationsForParent(existingSatellites, this.body);
            if (existingAtBody >= SatelliteType.MAX_STATIONS_PER_BODY) {
                player.displayClientMessage(
                        Component.translatable("ui.galacticraft.station_limit_reached", SatelliteType.MAX_STATIONS_PER_BODY)
                                .withStyle(ChatFormatting.RED),
                        true
                );
                Constant.LOGGER.info(
                        "Blocked space station creation for {} around {} because limit of {} stations was reached.",
                        player.getScoreboardName(),
                        this.body.location(),
                        SatelliteType.MAX_STATIONS_PER_BODY
                );
                return;
            }

            ResourceLocation satelliteId = SatelliteType.allocateSatelliteId(
                    this.body,
                    player.getScoreboardName(),
                    existingSatellites.keySet()
            );

            if (GCConfigUtil.isDimensionDisabled(
                    context.server(),
                    satelliteId
            )) {
                Constant.LOGGER.warn(
                        "Blocked space station creation for {} because dimension {} " +
                                "is disabled.",
                        player.getScoreboardName(),
                        satelliteId
                );
                return;
            }

            consumeSource = consumeStationCoreModuleSource(context.server(), player);
            if (consumeSource == CoreConsumeSource.NONE && !player.hasInfiniteMaterials()) {
                player.displayClientMessage(
                        Component.translatable("ui.galacticraft.station_core_required").withStyle(ChatFormatting.RED),
                        true
                );
                Constant.LOGGER.info(
                        "Blocked space station creation for {} because no Station Core Module was found in rocket cargo bay.",
                        player.getScoreboardName()
                );
                return;
            }

            SatelliteType.registerSatellite(
                    context.server(),
                    player,
                    this.body,
                    context.server().getStructureManager().get(Constant.Structure.SPACE_STATION).orElseThrow(),
                    celestialBodies
            );
            consumeSource = CoreConsumeSource.NONE;

            GCTriggers.CREATE_SPACE_STATION.trigger(player);
        } catch (Exception e) {
            if (consumeSource == CoreConsumeSource.MANNED_ROCKET) {
                refundStationCoreToMannedRocket(player);
            } else if (consumeSource == CoreConsumeSource.UNMANNED_ORBITAL) {
                UnmannedOrbitalDispatchManager.refundCargoItemForOwner(context.server(), player.getUUID(), GCItems.STATION_CORE_MODULE);
            }
            Constant.LOGGER.error(
                    "Failed to create space station for player {}.",
                    player.getScoreboardName(),
                    e
            );
        }
    }

    /**
     * Option A station deployment: consumes one {@code station_core_module} strictly from the
     * launched rocket's cargo bay (manned rocket stacks or orbiting unmanned rocket).
     */
    public static boolean consumeStationCoreModuleFromRocket(@NotNull MinecraftServer server, @NotNull ServerPlayer player) {
        return consumeStationCoreModuleSource(server, player) != CoreConsumeSource.NONE;
    }

    private static CoreConsumeSource consumeStationCoreModuleSource(@NotNull MinecraftServer server, @NotNull ServerPlayer player) {
        GCServerPlayer gcPlayer = GCServerPlayer.get(player);
        NonNullList<ItemStack> rocketStacks = gcPlayer.getRocketStacks();
        for (int i = 0; i < rocketStacks.size(); i++) {
            ItemStack stack = rocketStacks.get(i);
            if (!stack.isEmpty() && stack.is(GCItems.STATION_CORE_MODULE)) {
                stack.shrink(1);
                if (stack.isEmpty()) {
                    rocketStacks.set(i, ItemStack.EMPTY);
                }
                return CoreConsumeSource.MANNED_ROCKET;
            }
        }

        return UnmannedOrbitalDispatchManager.consumeCargoItemForOwner(server, player.getUUID(), GCItems.STATION_CORE_MODULE)
                ? CoreConsumeSource.UNMANNED_ORBITAL
                : CoreConsumeSource.NONE;
    }

    private static void refundStationCoreToMannedRocket(@NotNull ServerPlayer player) {
        NonNullList<ItemStack> rocketStacks = GCServerPlayer.get(player).getRocketStacks();
        for (int i = 0; i < rocketStacks.size(); i++) {
            ItemStack stack = rocketStacks.get(i);
            if (!stack.isEmpty() && stack.is(GCItems.STATION_CORE_MODULE) && stack.getCount() < stack.getMaxStackSize()) {
                stack.grow(1);
                return;
            }
        }
        for (int i = 0; i < rocketStacks.size(); i++) {
            if (rocketStacks.get(i).isEmpty()) {
                rocketStacks.set(i, new ItemStack(GCItems.STATION_CORE_MODULE));
                return;
            }
        }
        player.getInventory().placeItemBackInInventory(new ItemStack(GCItems.STATION_CORE_MODULE));
    }

    /**
     * Counts how many {@code station_core_module} items are currently loaded in the player's
     * launched rocket cargo bay.
     */
    public static int countStationCoreModulesInRocket(@NotNull ServerPlayer player) {
        int count = 0;
        NonNullList<ItemStack> rocketStacks = GCServerPlayer.get(player).getRocketStacks();
        for (int i = 0; i < rocketStacks.size(); i++) {
            ItemStack stack = rocketStacks.get(i);
            if (!stack.isEmpty() && stack.is(GCItems.STATION_CORE_MODULE)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
