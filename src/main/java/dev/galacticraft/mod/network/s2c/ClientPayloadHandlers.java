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

package dev.galacticraft.mod.network.s2c;

import dev.galacticraft.impl.client.accessor.ClientResearchAccessor;
import dev.galacticraft.machinelib.client.api.util.DisplayUtil;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.attachments.GCClientPlayer;
import dev.galacticraft.mod.client.gui.screen.ingame.CelestialSelectionScreen;
import dev.galacticraft.mod.client.gui.screen.ingame.HangarTerminalScreen;
import dev.galacticraft.mod.client.render.FootprintRenderer;
import dev.galacticraft.mod.config.ConfigImpl;
import dev.galacticraft.mod.content.block.entity.machine.OxygenBubbleDistributorBlockEntity;
import dev.galacticraft.mod.content.block.machine.FoodCannerBlock;
import dev.galacticraft.mod.content.item.CannedFoodItem;
import dev.galacticraft.mod.misc.cape.CapesClientState;
import dev.galacticraft.mod.misc.footprint.Footprint;
import dev.galacticraft.mod.misc.footprint.FootprintManager;
import dev.galacticraft.mod.research.ClientResearchCache;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

@Environment(EnvType.CLIENT)
public final class ClientPayloadHandlers {
    public static void registerAll() {
        ConfigImpl.CLIENT_RESOURCE_RELOAD_HOOK = () -> Minecraft.getInstance().reloadResourcePacks();
        FoodCannerBlock.CLIENT_TOOLTIP_HANDLER = (descriptionId, tooltip) -> {
            if (Screen.hasShiftDown()) {
                tooltip.addAll(DisplayUtil.wrapText(Component.translatable(descriptionId + ".description", CannedFoodItem.MAX_FOOD).withStyle(Constant.Text.GRAY_STYLE), 150));
            } else {
                tooltip.add(FoodCannerBlock.pressShiftComponent());
            }
        };

        OpenCelestialScreenPayload.CLIENT_HANDLER = ClientPayloadHandlers::openCelestialScreen;
        OpenUnmannedCelestialScreenPayload.CLIENT_HANDLER = ClientPayloadHandlers::openUnmannedCelestialScreen;
        SyncActiveUnmannedRocketsPayload.CLIENT_HANDLER = HangarTerminalScreen::setActiveUnmannedRockets;

        BubbleSizePayload.CLIENT_HANDLER = payload -> {
            ClientLevel level = Minecraft.getInstance().level;
            if (level != null && level.hasChunk(SectionPos.blockToSectionCoord(payload.pos().getX()), SectionPos.blockToSectionCoord(payload.pos().getZ()))) {
                BlockEntity entity = level.getBlockEntity(payload.pos());
                if (entity instanceof OxygenBubbleDistributorBlockEntity machine) {
                    machine.setSize(payload.size());
                }
            }
        };

        BubbleUpdatePayload.CLIENT_HANDLER = payload -> {
            ClientLevel level = Minecraft.getInstance().level;
            if (level != null && level.hasChunk(SectionPos.blockToSectionCoord(payload.pos().getX()), SectionPos.blockToSectionCoord(payload.pos().getZ()))) {
                if (level.getBlockEntity(payload.pos()) instanceof OxygenBubbleDistributorBlockEntity machine) {
                    machine.setTargetSize(payload.maxSize());
                    machine.setSize(payload.size());
                    machine.setBubbleVisible(payload.visible());
                }
            }
        };

        ResetPerspectivePacket.CLIENT_HANDLER = () -> {
            var player = Minecraft.getInstance().player;
            if (player != null) {
                Minecraft.getInstance().options.setCameraType(GCClientPlayer.get(player).getCameraType());
            }
        };

        FootprintPacket.CLIENT_HANDLER = payload -> FootprintRenderer.setFootprints(payload.chunk(), payload.footprints());

        FootprintRemovedPacket.CLIENT_HANDLER = payload -> {
            ClientLevel level = Minecraft.getInstance().level;
            if (level == null) {
                return;
            }
            BlockPos pos = payload.pos();
            FootprintManager manager = level.galacticraft$getFootprintManager();
            List<Footprint> footprintList = manager.getFootprints().get(payload.chunk());
            if (footprintList == null) {
                return;
            }
            List<Footprint> toRemove = new ArrayList<>();
            for (Footprint footprint : footprintList) {
                if (footprint.position.x > pos.getX() && footprint.position.x < pos.getX() + 1
                        && footprint.position.z > pos.getZ() && footprint.position.z < pos.getZ() + 1) {
                    toRemove.add(footprint);
                }
            }
            if (!toRemove.isEmpty()) {
                footprintList.removeAll(toRemove);
                manager.getFootprints().put(payload.chunk(), footprintList);
            }
        };

        CapeAssignmentsPacket.CLIENT_HANDLER = payload -> {
            var map = new HashMap<String, CapesClientState.Entry>(payload.entries().size());
            for (var e : payload.entries()) {
                map.put(
                        e.uuid.toLowerCase(Locale.ROOT),
                        new CapesClientState.Entry(e.mode, e.gcCapeId)
                );
            }
            CapesClientState.apply(map);
        };

        SyncResearchProgressPayload.CLIENT_HANDLER = payload -> {
            List<ResourceLocation> newlyUnlocked = ClientResearchCache.applySnapshot(
                    payload.sciencePoints(),
                    payload.totalScienceEarned(),
                    payload.quantumArchiveBoost(),
                    payload.unlockedNodes(),
                    payload.domainPoints(),
                    payload.completedMilestones(),
                    payload.mappedBodies(),
                    payload.scienceArchives(),
                    payload.astroAtlas(),
                    payload.activeRelayCount(),
                    payload.networkBonusPct(),
                    payload.relaySummaries(),
                    payload.experimentLog()
            );
            var player = Minecraft.getInstance().player;
            if (player != null && (Object) player instanceof ClientResearchAccessor accessor) {
                accessor.galacticraft$applyResearchSnapshot(
                        new LinkedHashSet<>(payload.unlockedNodes()),
                        ClientResearchCache.domainPointsById(),
                        new LinkedHashSet<>(payload.mappedBodies())
                );
            }
            if (!newlyUnlocked.isEmpty()) {
                dev.galacticraft.mod.manual.ManualClientBridge.onResearchNodesUnlocked(newlyUnlocked);
            }
        };
    }

    public static void openCelestialScreen(OpenCelestialScreenPayload payload) {
        Minecraft.getInstance().setScreen(new CelestialSelectionScreen(
                false,
                false,
                payload.data(),
                payload.canCreateStations(),
                payload.celestialBody().value(),
                payload.disabledDestinations(),
                payload.rocketStationCoreCount()
        ));
    }

    public static void openUnmannedCelestialScreen(OpenUnmannedCelestialScreenPayload payload) {
        dev.galacticraft.mod.client.render.rocket.ClientRocketRemoteController.exitControl();
        Minecraft.getInstance().setScreen(new CelestialSelectionScreen(
                false,
                true,
                payload.data(),
                false,
                payload.celestialBody().value(),
                payload.disabledDestinations()
        ));
    }

    private ClientPayloadHandlers() {
    }
}