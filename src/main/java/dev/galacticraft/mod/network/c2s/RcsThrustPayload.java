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

import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.gravity.GravityFieldLookup;
import dev.galacticraft.impl.network.c2s.C2SPayload;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.attachments.PlayerVisorAttachment;
import dev.galacticraft.mod.content.GCSounds;
import dev.galacticraft.mod.content.item.EvaRcsTankItem;
import dev.galacticraft.mod.difficulty.DifficultyProfileSavedData;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Throttled (up to 5 Hz) C2S payload handling EVA RCS activation toggle ({@code H}) and active
 * SAFER cold-gas thruster burns / inertial brakes in zero-gravity and low-gravity worlds
 * ({@code g <= 0.45g}: Moon, Mars, Mercury, Asteroids, outer moons, and Space Stations).
 */
public record RcsThrustPayload(byte mode, float intensity) implements C2SPayload {
    public static final byte MODE_THRUST = 1;
    public static final byte MODE_STABILIZE = 2;
    public static final byte MODE_TOGGLE = 3;

    /** Maximum local gravity (in Earth g) where cold-gas EVA RCS thrusters provide usable lift. */
    public static final float MAX_LOW_G_OPERATING_GRAVITY = 0.45F;

    private static final long MIN_INTERVAL_TICKS = 3L;
    private static final Map<UUID, Long> LAST_PULSE_TICK = new ConcurrentHashMap<>();

    public static void clearPlayer(@NotNull UUID playerId) {
        LAST_PULSE_TICK.remove(playerId);
    }

    public static void clearAll() {
        LAST_PULSE_TICK.clear();
    }

    public static final ResourceLocation ID = Constant.id("eva_rcs_thrust");
    public static final Type<RcsThrustPayload> TYPE = new Type<>(ID);
    public static final StreamCodec<FriendlyByteBuf, RcsThrustPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeByte(payload.mode);
                buf.writeFloat(payload.intensity);
            },
            buf -> new RcsThrustPayload(buf.readByte(), buf.readFloat())
    );

    @Override
    public void handle(ServerPlayNetworking.@NotNull Context context) {
        if ((this.mode != MODE_THRUST && this.mode != MODE_STABILIZE && this.mode != MODE_TOGGLE)
                || !Float.isFinite(this.intensity)) {
            return;
        }
        ServerPlayer player = context.player();
        if (player.isSpectator()) {
            return;
        }
        ServerLevel level = player.serverLevel();

        if (this.mode == MODE_TOGGLE) {
            handleToggle(level, player);
            return;
        }

        if (player.getAbilities().flying || !PlayerVisorAttachment.isRcsEnabled(player)) {
            return;
        }
        long nowTick = level.getGameTime();
        Long lastTick = LAST_PULSE_TICK.get(player.getUUID());
        if (lastTick != null && nowTick - lastTick < MIN_INTERVAL_TICKS && nowTick >= lastTick) {
            return;
        }
        LAST_PULSE_TICK.put(player.getUUID(), nowTick);

        boolean zeroG = GravityFieldLookup.isZeroGravity(level, player.getX(), player.getY() + 0.5D, player.getZ());
        float effGrav = zeroG ? 0.0F : GravityFieldLookup.getEffectiveGravity(level, player.getX(), player.getY() + 0.5D, player.getZ());
        if (!zeroG && effGrav > MAX_LOW_G_OPERATING_GRAVITY) {
            return;
        }
        if (!EvaRcsTankItem.isWearingEvaChestplate(player)) {
            return;
        }
        GCModDifficulty difficulty = DifficultyProfileSavedData.get(level).getDifficulty();
        boolean stabilizing = this.mode == MODE_STABILIZE;
        float clampedIntensity = Mth.clamp(this.intensity, 0.25F, 1.50F);

        boolean powered = player.isCreative()
                || EvaRcsTankItem.consumePropellant(player, clampedIntensity, stabilizing, difficulty);
        if (!powered) {
            return;
        }

        // Cushion fall distance during active low-g jetpack thrust or descent stabilization
        player.resetFallDistance();

        // Spawn crisp cold-gas nitrogen micro-plume behind the astronaut's PLSS pack
        float yawRad = player.getYRot() * Mth.DEG_TO_RAD;
        double backX = Mth.sin(yawRad) * 0.45D;
        double backZ = -Mth.cos(yawRad) * 0.45D;
        double px = player.getX() + backX;
        double py = player.getY() + player.getBbHeight() * (zeroG ? 0.58D : 0.42D);
        double pz = player.getZ() + backZ;
        level.sendParticles(
                ParticleTypes.CLOUD,
                px, py, pz,
                stabilizing ? 3 : 2,
                0.12D, 0.12D, 0.12D,
                0.025D
        );
    }

    private static void handleToggle(@NotNull ServerLevel level, @NotNull ServerPlayer player) {
        if (!EvaRcsTankItem.isWearingEvaChestplate(player) || EvaRcsTankItem.findEquippedRcsTank(player).isEmpty()) {
            player.displayClientMessage(
                    Component.translatable("message.galacticraft.rcs.missing_hardware").withStyle(ChatFormatting.YELLOW),
                    true
            );
            return;
        }
        boolean next = !PlayerVisorAttachment.isRcsEnabled(player);
        PlayerVisorAttachment.setRcsEnabled(player, next);
        level.playSound(
                null,
                player.getX(), player.getY() + player.getEyeHeight(), player.getZ(),
                GCSounds.SUIT_VISOR_SEAL,
                SoundSource.PLAYERS,
                0.45F,
                next ? 1.45F : 0.85F
        );
        if (!next) {
            player.displayClientMessage(
                    Component.translatable("message.galacticraft.rcs.disabled").withStyle(ChatFormatting.GRAY),
                    true
            );
            return;
        }
        boolean zeroG = GravityFieldLookup.isZeroGravity(level, player.getX(), player.getY() + 0.5D, player.getZ());
        float effGrav = zeroG ? 0.0F : GravityFieldLookup.getEffectiveGravity(level, player.getX(), player.getY() + 0.5D, player.getZ());
        if (zeroG) {
            player.displayClientMessage(
                    Component.translatable("message.galacticraft.rcs.enabled_zerog").withStyle(ChatFormatting.AQUA),
                    true
            );
        } else if (effGrav <= MAX_LOW_G_OPERATING_GRAVITY) {
            player.displayClientMessage(
                    Component.translatable("message.galacticraft.rcs.enabled_lowg").withStyle(ChatFormatting.GREEN),
                    true
            );
        } else {
            player.displayClientMessage(
                    Component.translatable("message.galacticraft.rcs.enabled_highg").withStyle(ChatFormatting.GOLD),
                    true
            );
        }
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
