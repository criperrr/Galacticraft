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

package dev.galacticraft.mod.content.block.platform;

import dev.galacticraft.mod.network.s2c.OpenPlatformLightingPanelPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Shared lighting control contract implemented by all formed platform terminals
 * ({@code HangarTerminalBlockEntity}, {@code LandingPadTerminalBlockEntity},
 * {@code VehiclePadTerminalBlockEntity}) for physical light switches and the central
 * lighting breaker cabinet UI.
 */
public interface PlatformLightingHost {
    boolean isPlatformFormed();

    @NotNull String getPlatformModelKey();

    @Nullable BlockPos getPadCenterPos();

    @NotNull Direction getPlatformFacing();

    int getLightingZoneMask();

    boolean isLightingAutoNight();

    boolean isLightingAutoNightDark();

    int getAvailableLightingZoneMask();

    default int getEffectiveLightingZoneMask() {
        return PlatformLightingZone.computeEffectiveMask(
                this.getLightingZoneMask(),
                this.isLightingAutoNight(),
                this.isLightingAutoNightDark()
        );
    }

    boolean toggleLightingZone(@NotNull PlatformLightingZone zone, @Nullable Player player);

    void setLightingAll(boolean on, @Nullable Player player);

    void setLightingAutoNight(boolean autoNight, @Nullable Player player);

    static void openBreakerPanel(@NotNull ServerPlayer player, @NotNull BlockPos terminalPos, @NotNull PlatformLightingHost host) {
        ServerPlayNetworking.send(player, new OpenPlatformLightingPanelPayload(
                terminalPos,
                host.getPlatformModelKey(),
                host.getAvailableLightingZoneMask(),
                host.getLightingZoneMask(),
                host.isLightingAutoNight(),
                host.isLightingAutoNightDark()
        ));
    }

    static void playSwitchFeedback(@Nullable Level level, @NotNull BlockPos pos, boolean enabled) {
        if (level != null && !level.isClientSide) {
            level.playSound(
                    null,
                    pos,
                    SoundEvents.LEVER_CLICK,
                    SoundSource.BLOCKS,
                    0.7F,
                    enabled ? 1.15F : 0.82F
            );
        }
    }

    static void notifyZoneState(@Nullable Player player, @NotNull PlatformLightingZone zone, boolean enabled) {
        if (player != null) {
            player.displayClientMessage(
                    Component.translatable(
                            enabled ? "ui.galacticraft.lighting.zone_on" : "ui.galacticraft.lighting.zone_off",
                            Component.translatable(zone.translationKey())
                    ),
                    true
            );
        }
    }

    static void notifyAllState(@Nullable Player player, boolean enabled) {
        if (player != null) {
            player.displayClientMessage(
                    Component.translatable(enabled ? "ui.galacticraft.lighting.all_on" : "ui.galacticraft.lighting.all_off"),
                    true
            );
        }
    }

    static void notifyAutoNightState(@Nullable Player player, boolean enabled) {
        if (player != null) {
            player.displayClientMessage(
                    Component.translatable(enabled ? "ui.galacticraft.lighting.auto_on" : "ui.galacticraft.lighting.auto_off"),
                    true
            );
        }
    }
}
