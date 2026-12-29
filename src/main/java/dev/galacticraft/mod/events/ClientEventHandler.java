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

package dev.galacticraft.mod.events;

import dev.galacticraft.api.universe.celestialbody.CelestialBody;
import dev.galacticraft.machinelib.client.api.event.MachineStatusEvents;
import dev.galacticraft.mod.client.GCKeyBinds;
import dev.galacticraft.mod.client.difficulty.ClientDifficultyState;
import dev.galacticraft.mod.client.gui.overlay.CountdownOverlay;
import dev.galacticraft.mod.client.gui.overlay.EnvironmentHudOverlay;
import dev.galacticraft.mod.client.gui.overlay.LanderOverlay;
import dev.galacticraft.mod.client.gui.overlay.OxygenOverlay;
import dev.galacticraft.mod.client.gui.overlay.RocketOverlay;
import dev.galacticraft.mod.client.render.FootprintRenderer;
import dev.galacticraft.mod.client.render.GCBlockOutlineRenderer;
import dev.galacticraft.mod.client.render.dimension.SatelliteSkyRenderer;
import dev.galacticraft.mod.client.render.platform.PlatformHologramRenderer;
import dev.galacticraft.mod.client.render.rocket.part.RocketPartPlacementPreviewRenderer;
import dev.galacticraft.mod.client.sounds.GCSoundManager;
import dev.galacticraft.mod.content.block.entity.HangarTerminalBlockEntity;
import dev.galacticraft.mod.misc.footprint.FootprintManager;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientWorldEvents;
import net.fabricmc.fabric.api.client.rendering.v1.DimensionRenderingRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;

public class ClientEventHandler {
    public static void init() {
        ClientWorldEvents.AFTER_CLIENT_WORLD_CHANGE.register(ClientEventHandler::initializeSatelliteSkybox);
        ClientTickEvents.END_CLIENT_TICK.register(ClientEventHandler::clientTick);
        WorldRenderEvents.BLOCK_OUTLINE.register(GCBlockOutlineRenderer::renderBlockOutlines);
        WorldRenderEvents.LAST.register(FootprintRenderer::renderFootprints);
        WorldRenderEvents.AFTER_TRANSLUCENT.register(PlatformHologramRenderer::render);
        WorldRenderEvents.AFTER_TRANSLUCENT.register(dev.galacticraft.mod.client.render.multiblock.IndustrialMultiblockHologramRenderer::render);
        WorldRenderEvents.AFTER_TRANSLUCENT.register(RocketPartPlacementPreviewRenderer::render);
        WorldRenderEvents.AFTER_ENTITIES.register(dev.galacticraft.mod.client.disaster.PlanetaryDisasterWorldRenderer::renderSkyOvercast);
        WorldRenderEvents.AFTER_TRANSLUCENT.register(dev.galacticraft.mod.client.disaster.PlanetaryDisasterWorldRenderer::render);
        ClientTickEvents.END_WORLD_TICK.register(ClientEventHandler::tickFootprints);
        MachineStatusEvents.MACHINE_STATUS_CHANGED.register(GCSoundManager::onStatusChanged);
        HudRenderCallback.EVENT.register(dev.galacticraft.mod.client.gui.overlay.VisorVignetteOverlay::onHudRender);
        HudRenderCallback.EVENT.register(OxygenOverlay::onHudRender);
        HudRenderCallback.EVENT.register(EnvironmentHudOverlay::onHudRender);
        HudRenderCallback.EVENT.register(dev.galacticraft.mod.client.gui.overlay.SensorGogglesHudOverlay::onHudRender);
        HudRenderCallback.EVENT.register(dev.galacticraft.mod.client.gui.overlay.AerospaceVisorHudOverlay::render);
        HudRenderCallback.EVENT.register(RocketOverlay::onHudRender);
        HudRenderCallback.EVENT.register(LanderOverlay::onRenderHud);
        HudRenderCallback.EVENT.register(CountdownOverlay::renderCountdown);
        HudRenderCallback.EVENT.register(RocketPartPlacementPreviewRenderer::renderHud);
        HudRenderCallback.EVENT.register(dev.galacticraft.mod.client.gui.screen.manual.PinnedMissionHudOverlay::onHudRender);
        dev.galacticraft.mod.client.gui.screen.manual.AstroCamController.registerEvents();
    }

    public static void initializeSatelliteSkybox(Minecraft minecraft, ClientLevel level) {
        PlatformHologramRenderer.clearCache();
        HangarTerminalBlockEntity.clearClientTerminals();
        dev.galacticraft.mod.client.gui.screen.manual.AerospaceTabletAnimator.reset();
        dev.galacticraft.mod.client.gui.screen.manual.AstroCamController.exit(false);
        dev.galacticraft.mod.client.gui.overlay.VisorVignetteOverlay.reset();
        dev.galacticraft.mod.client.gui.overlay.EnvironmentHudOverlay.reset();
        dev.galacticraft.mod.client.disaster.ClientDisasterAtmosphere.reset();
        dev.galacticraft.mod.client.gui.overlay.SensorGogglesHudOverlay.reset();
        dev.galacticraft.mod.client.gui.overlay.AerospaceVisorHudOverlay.reset();
        dev.galacticraft.mod.client.render.multiblock.IndustrialMultiblockHologramRenderer.clear();
        dev.galacticraft.mod.client.sounds.ClientAcousticController.reset();
        dev.galacticraft.mod.client.sounds.ClientHazardAudioController.reset();
        Holder<CelestialBody<?, ?>> holder = level.galacticraft$getCelestialBody();
        if (holder != null && holder.value().isSatellite()) {
            DimensionRenderingRegistry.registerSkyRenderer(level.dimension(), SatelliteSkyRenderer.INSTANCE);
        }
    }

    public static void clientTick(Minecraft client) {
        OxygenOverlay.clientTick();
        LanderOverlay.clientTick();
        ClientDifficultyState.clientTick(client);
        dev.galacticraft.mod.client.disaster.ClientDisasterAtmosphere.clientTick(client);
        dev.galacticraft.mod.client.sounds.ClientAcousticController.clientTick(client);
        dev.galacticraft.mod.client.sounds.ClientHazardAudioController.clientTick(client);
        dev.galacticraft.mod.client.gui.overlay.SensorGogglesHudOverlay.clientTick(client);
        GCKeyBinds.handleKeybinds(client);
    }

    public static void tickFootprints(ClientLevel level) {
        FootprintManager footprintManager = level.galacticraft$getFootprintManager();
        footprintManager.getFootprints().forEach((packedPos, footprints) -> {
            footprintManager.tick(level, packedPos);
        });
    }
}