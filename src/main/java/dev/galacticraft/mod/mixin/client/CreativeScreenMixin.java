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

package dev.galacticraft.mod.mixin.client;

import dev.galacticraft.mod.Galacticraft;
import dev.galacticraft.mod.accessor.GCCreativeGuiSlots;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.network.c2s.OpenGcInventoryPayload;
import dev.galacticraft.mod.util.DrawableUtil;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Replaces the legacy Creative gear overlay with a clean Aerospace Dark-OLED {@code EVA / PLSS}
 * quick-launch button on the Creative Inventory tab that opens the unified 2-tab 3D
 * {@code GCPlayerInventoryScreen} directly.
 */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeScreenMixin extends EffectRenderingInventoryScreen implements GCCreativeGuiSlots {
    @Shadow
    private static CreativeModeTab selectedTab;

    @Unique
    private static final int GC_BTN_W = 54;
    @Unique
    private static final int GC_BTN_H = 14;

    private CreativeScreenMixin(AbstractContainerMenu abstractContainerMenu, Inventory inventory, Component component) {
        super(null, null, null);
    }

    @Unique
    private boolean gc$showModernButton() {
        return Galacticraft.CONFIG.enableCreativeGearInv()
                && selectedTab != null
                && selectedTab.getType() == CreativeModeTab.Type.INVENTORY;
    }

    @Unique
    private int gc$btnX() {
        return this.leftPos + this.imageWidth - GC_BTN_W - 6;
    }

    @Unique
    private int gc$btnY() {
        return this.topPos + 6;
    }

    @Inject(method = "renderBg", at = @At("TAIL"))
    private void gc$renderModernSuitButton(GuiGraphics graphics, float delta, int mouseX, int mouseY, CallbackInfo ci) {
        if (!gc$showModernButton()) {
            return;
        }
        int bx = gc$btnX();
        int by = gc$btnY();
        boolean hovered = DrawableUtil.mouseIn(mouseX, mouseY, bx, by, GC_BTN_W, GC_BTN_H);
        graphics.fill(bx, by, bx + GC_BTN_W, by + GC_BTN_H, hovered ? 0xEE142638 : 0xDD0A1320);
        GCGuiTheme.drawOutline(graphics, bx, by, GC_BTN_W, GC_BTN_H, hovered ? GCGuiTheme.CYAN : 0xFF345675);
        graphics.fill(bx + 1, by + 1, bx + 3, by + GC_BTN_H - 1, GCGuiTheme.CYAN);
        GCGuiTheme.drawScaledText(
                graphics,
                this.font,
                Component.translatable("ui.galacticraft.suit.creative_btn"),
                bx + GC_BTN_W / 2 + 1,
                by + 4,
                hovered ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_PRIMARY,
                0.68F,
                1,
                GC_BTN_W - 6
        );
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void gc$onModernSuitButtonClick(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        if (button == 0 && gc$showModernButton() && DrawableUtil.mouseIn(mouseX, mouseY, gc$btnX(), gc$btnY(), GC_BTN_W, GC_BTN_H)) {
            if (this.minecraft != null) {
                this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.15F));
            }
            ClientPlayNetworking.send(OpenGcInventoryPayload.INSTANCE);
            cir.setReturnValue(true);
        }
    }

    @Override
    public void gc$renderGcSlots(GuiGraphics graphics, int mouseX, int mouseY) {
        // Legacy inline Creative slots retired in favor of the unified 2-tab 3D GCPlayerInventoryScreen
    }
}
