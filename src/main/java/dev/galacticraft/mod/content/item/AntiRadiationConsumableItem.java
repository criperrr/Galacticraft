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

import dev.galacticraft.mod.environment.PlayerEnvironmentManager;
import dev.galacticraft.mod.util.Translations;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;
import java.util.function.DoubleSupplier;

/**
 * Medical anti-radiation consumable (Anti-Radiation Pill or Rad-Away Injector) that purges
 * accumulated ionizing radiation dose in mSv and optionally clears radiation sickness debuffs.
 */
public class AntiRadiationConsumableItem extends Item {
    /**
     * Client-side hook wired by {@code GalacticraftClient} so the client mirrors the server's
     * {@code < 1.0 mSv} guard without importing client-only classes in common code.
     */
    public static volatile DoubleSupplier CLIENT_DOSE_SUPPLIER = () -> Double.MAX_VALUE;

    private final float doseReductionMSv;
    private final boolean clearsDebuffs;
    private final int useDurationTicks;

    public AntiRadiationConsumableItem(
            @NotNull Properties properties,
            float doseReductionMSv,
            boolean clearsDebuffs,
            int useDurationTicks
    ) {
        super(properties);
        this.doseReductionMSv = doseReductionMSv;
        this.clearsDebuffs = clearsDebuffs;
        this.useDurationTicks = useDurationTicks;
    }

    public float getDoseReductionMSv() {
        return this.doseReductionMSv;
    }

    public boolean clearsDebuffs() {
        return this.clearsDebuffs;
    }

    @Override
    public int getUseDuration(@NotNull ItemStack stack, @NotNull LivingEntity entity) {
        return this.useDurationTicks;
    }

    @Override
    public @NotNull UseAnim getUseAnimation(@NotNull ItemStack stack) {
        return this.clearsDebuffs ? UseAnim.DRINK : UseAnim.EAT;
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(
            @NotNull Level level,
            @NotNull Player player,
            @NotNull InteractionHand hand
    ) {
        ItemStack held = player.getItemInHand(hand);
        if (level.isClientSide) {
            if (CLIENT_DOSE_SUPPLIER.getAsDouble() < 1.0D) {
                return InteractionResultHolder.pass(held);
            }
        } else if (player instanceof ServerPlayer serverPlayer) {
            float dose = PlayerEnvironmentManager.getState(serverPlayer).accumulatedDoseMSv();
            if (dose < 1.0F) {
                serverPlayer.displayClientMessage(
                        Component.translatable("message.galacticraft.antirad.no_dose").withStyle(ChatFormatting.GRAY),
                        true
                );
                return InteractionResultHolder.pass(held);
            }
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(held);
    }

    @Override
    public @NotNull ItemStack finishUsingItem(
            @NotNull ItemStack stack,
            @NotNull Level level,
            @NotNull LivingEntity entity
    ) {
        if (!level.isClientSide && entity instanceof ServerPlayer serverPlayer) {
            float removed = PlayerEnvironmentManager.applyRadiationTreatment(serverPlayer, this.doseReductionMSv, this.clearsDebuffs);
            float remaining = PlayerEnvironmentManager.getState(serverPlayer).accumulatedDoseMSv();
            level.playSound(null, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
                    this.clearsDebuffs ? dev.galacticraft.mod.content.GCSounds.SUIT_VISOR_SEAL : SoundEvents.GENERIC_EAT,
                    SoundSource.PLAYERS, 0.65F, this.clearsDebuffs ? 1.35F : 1.05F);
            serverPlayer.getCooldowns().addCooldown(this, 20);
            serverPlayer.displayClientMessage(
                    Component.translatable(
                            Translations.Suit.RAD_TREATED,
                            String.format(Locale.ROOT, "-%.0f mSv", removed),
                            String.format(Locale.ROOT, "%.0f mSv", remaining)
                    ).withStyle(ChatFormatting.GREEN),
                    true
            );
            if (!serverPlayer.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return stack;
    }

    @Override
    public void appendHoverText(
            @NotNull ItemStack stack,
            @NotNull TooltipContext context,
            @NotNull List<Component> tooltip,
            @NotNull TooltipFlag flag
    ) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable(
                Translations.Suit.TOOLTIP_RAD_REDUCTION,
                Math.round(this.doseReductionMSv)
        ).withStyle(ChatFormatting.GREEN));
        if (this.clearsDebuffs) {
            tooltip.add(Component.translatable(Translations.Suit.TOOLTIP_RAD_CLEAR_DEBUFFS).withStyle(ChatFormatting.AQUA));
        }
    }
}
