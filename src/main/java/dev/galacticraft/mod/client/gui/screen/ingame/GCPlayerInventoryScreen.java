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

package dev.galacticraft.mod.client.gui.screen.ingame;

import dev.galacticraft.api.gas.Gases;
import dev.galacticraft.api.suit.AcidProtection;
import dev.galacticraft.api.suit.SuitClass;
import dev.galacticraft.api.suit.SuitProtectionProfile;
import dev.galacticraft.api.wear.PartWearService;
import dev.galacticraft.api.wear.WearState;
import dev.galacticraft.mod.attachments.PlayerVisorAttachment;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.GCAccessorySlots;
import dev.galacticraft.mod.content.item.InfiniteOxygenTankItem;
import dev.galacticraft.mod.network.c2s.ToggleVisorPayload;
import dev.galacticraft.mod.screen.GCPlayerInventoryMenu;
import dev.galacticraft.mod.suit.SuitProtectionCalculator;
import dev.galacticraft.mod.util.DrawableUtil;
import dev.galacticraft.mod.util.TooltipUtil;
import dev.galacticraft.mod.util.Translations;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

/**
 * HUD Aeroespacial v4 player suit, life-support, and module bay inventory screen (248x194).
 * <p>
 * Layout coordinates are validated 1:1 via {@code scripts/verify_gui_layout.py} with 0 errors
 * across {@code en_us}, {@code pt_br}, and all standard Minecraft viewports.
 */
public class GCPlayerInventoryScreen extends AbstractContainerScreen<GCPlayerInventoryMenu> {
    private static final int PANEL_WIDTH = 248;
    private static final int PANEL_HEIGHT = 194;

    private static final int PAPERDOLL_X = 31;
    private static final int PAPERDOLL_Y = 21;
    private static final int PAPERDOLL_W = 56;
    private static final int PAPERDOLL_H = 68;

    private static final int VISOR_BTN_X = 31;
    private static final int VISOR_BTN_Y = 91;
    private static final int VISOR_BTN_W = 56;
    private static final int VISOR_BTN_H = 12;

    private static final int GAUGE_1_X = 133;
    private static final int GAUGE_2_X = 150;
    private static final int GAUGE_Y = 30;
    private static final int GAUGE_W = 14;
    private static final int GAUGE_H = 72;

    private static final int TELEMETRY_X = 168;
    private static final int TELEMETRY_Y = 21;
    private static final int TELEMETRY_W = 74;
    private static final int TELEMETRY_H = 82;

    public GCPlayerInventoryScreen(GCPlayerInventoryMenu handler, Inventory inv, Component title) {
        super(handler, inv, Component.empty());
        this.imageWidth = PANEL_WIDTH;
        this.imageHeight = PANEL_HEIGHT;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && this.minecraft != null && this.minecraft.player != null
                && DrawableUtil.mouseIn(mouseX, mouseY, this.leftPos + VISOR_BTN_X, this.topPos + VISOR_BTN_Y, VISOR_BTN_W, VISOR_BTN_H)) {
            SuitProtectionProfile profile = SuitProtectionCalculator.calculate(this.minecraft.player);
            if (profile.hasHelmet()) {
                ClientPlayNetworking.send(new ToggleVisorPayload(hasShiftDown()));
                this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderTooltip(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        if (DrawableUtil.mouseIn(mouseX, mouseY, this.leftPos + GAUGE_1_X, this.topPos + GAUGE_Y, GAUGE_W, GAUGE_H)) {
            renderTankTooltip(graphics, GCAccessorySlots.OXYGEN_TANK_1_SLOT, Translations.Ui.OXYGEN_TANK_1_LEVEL, mouseX, mouseY);
        } else if (DrawableUtil.mouseIn(mouseX, mouseY, this.leftPos + GAUGE_2_X, this.topPos + GAUGE_Y, GAUGE_W, GAUGE_H)) {
            renderTankTooltip(graphics, GCAccessorySlots.OXYGEN_TANK_2_SLOT, Translations.Ui.OXYGEN_TANK_2_LEVEL, mouseX, mouseY);
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }

    private void renderTankTooltip(GuiGraphics graphics, int slotIdx, String translationKey, int mouseX, int mouseY) {
        ItemStack stack = this.menu.inventory.getItem(slotIdx);
        if (stack.isEmpty()) {
            return;
        }
        if (stack.getItem() instanceof InfiniteOxygenTankItem) {
            graphics.renderTooltip(this.font, Component.translatable(translationKey, Component.literal("INFINITE")), mouseX, mouseY);
            return;
        }
        Storage<FluidVariant> storage = ContainerItemContext.withConstant(stack).find(FluidStorage.ITEM);
        if (storage != null) {
            long capacity = 0L;
            long amount = 0L;
            for (StorageView<FluidVariant> view : storage) {
                if (view.isResourceBlank() || view.getResource().getFluid() == Gases.OXYGEN) {
                    capacity += view.getCapacity();
                    amount += view.getAmount();
                }
            }
            graphics.renderTooltip(this.font, Component.translatable(translationKey, TooltipUtil.formatFluidRemaining(amount, capacity)), mouseX, mouseY);
        }
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float delta, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        float animSeconds = (this.minecraft != null && this.minecraft.level != null)
                ? ((this.minecraft.level.getGameTime() % 24000L) + delta) * 0.05F
                : 0.0F;

        SuitProtectionProfile profile = (this.minecraft != null && this.minecraft.player != null)
                ? SuitProtectionCalculator.calculate(this.minecraft.player)
                : null;

        // 1. Brushed machined titanium aerospace chassis + header bar
        GCGuiTheme.drawChassis(graphics, x, y, this.imageWidth, this.imageHeight);

        int ledColor = GCGuiTheme.TEXT_MUTED;
        if (profile != null && profile.equippedSuitPieces() > 0) {
            if (profile.hermeticSeal()) {
                ledColor = profile.vacuumRated() ? GCGuiTheme.CYAN : GCGuiTheme.EMERALD;
            } else {
                ledColor = GCGuiTheme.AMBER;
            }
        }
        GCGuiTheme.drawStatusLed(graphics, x + 8, y + 6, ledColor, animSeconds);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(Translations.Suit.GUI_TITLE),
                x + 16, y + 5, GCGuiTheme.TEXT_PRIMARY, 0.85F, 0, 156);

        // Class badge in header right corner
        if (profile != null) {
            Component classText;
            int badgeCol;
            if (profile.dominantClass() == SuitClass.EVA) {
                classText = Component.literal("EVA " + profile.equippedSuitPieces() + "/4");
                badgeCol = GCGuiTheme.CYAN;
            } else if (profile.dominantClass() == SuitClass.IVA) {
                classText = Component.literal("IVA " + profile.equippedSuitPieces() + "/4");
                badgeCol = GCGuiTheme.EMERALD;
            } else {
                classText = Component.translatable(Translations.Suit.GUI_NO_SUIT);
                badgeCol = GCGuiTheme.TEXT_MUTED;
            }
            GCGuiTheme.drawScaledText(graphics, this.font, classText, x + this.imageWidth - 10, y + 5, badgeCol, 0.78F, 2, 60);
        }

        // 2. Column micro-headers (aligned 1:1 with verified spec)
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("MOD"), x + 10, y + 22, GCGuiTheme.INDIGO, 0.70F, 0, 20);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("O2"), x + 94, y + 22, GCGuiTheme.CYAN, 0.70F, 0, 16);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("ACC"), x + 112, y + 22, GCGuiTheme.TEXT_MUTED, 0.70F, 0, 20);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("TNK"), x + 139, y + 22, GCGuiTheme.CYAN, 0.70F, 0, 24);

        // 3. Recessed Player Inventory Tray + all slot wells (0..11 role-colored + vanilla 9x4)
        GCGuiTheme.drawInventoryTray(graphics, x + GCPlayerInventoryMenu.PLAYER_INV_X, y + GCPlayerInventoryMenu.PLAYER_INV_Y);
        for (int i = 0; i < this.menu.slots.size(); i++) {
            Slot slot = this.menu.slots.get(i);
            GCGuiTheme.SlotRole role = GCGuiTheme.SlotRole.GENERIC;
            if (i < 4) {
                role = GCGuiTheme.SlotRole.INPUT;
            } else if (i >= 8 && i < 12) {
                role = GCGuiTheme.SlotRole.UPGRADE;
            }
            boolean hovered = DrawableUtil.mouseIn(mouseX, mouseY, x + slot.x - 1, y + slot.y - 1, 18, 18);
            GCGuiTheme.drawSlotWell(graphics, x + slot.x, y + slot.y, role, hovered);
        }

        // 4. Astronaut 3D Paperdoll OLED Bay
        GCGuiTheme.drawOledPanel(graphics, x + PAPERDOLL_X, y + PAPERDOLL_Y, PAPERDOLL_W, PAPERDOLL_H, GCGuiTheme.OLED_BORDER, true);
        if (this.minecraft != null && this.minecraft.player != null) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(
                    graphics,
                    x + PAPERDOLL_X + 2,
                    y + PAPERDOLL_Y + 2,
                    x + PAPERDOLL_X + PAPERDOLL_W - 2,
                    y + PAPERDOLL_Y + PAPERDOLL_H - 2,
                    28,
                    0.0625F,
                    mouseX,
                    mouseY,
                    this.minecraft.player
            );
        }

        // 5. Interactive Visor Toggle Button below Paperdoll
        boolean hasHelmet = profile != null && profile.hasHelmet();
        boolean visorOpen = this.minecraft != null && this.minecraft.player != null && PlayerVisorAttachment.isVisorOpen(this.minecraft.player);
        boolean visorHovered = hasHelmet && DrawableUtil.mouseIn(mouseX, mouseY, x + VISOR_BTN_X, y + VISOR_BTN_Y, VISOR_BTN_W, VISOR_BTN_H);
        int btnBorder = !hasHelmet ? GCGuiTheme.OLED_BORDER : (visorOpen ? GCGuiTheme.AMBER : GCGuiTheme.EMERALD);
        int btnBg = visorHovered ? 0xFF1F2B3C : 0xFF101722;
        graphics.fill(x + VISOR_BTN_X, y + VISOR_BTN_Y, x + VISOR_BTN_X + VISOR_BTN_W, y + VISOR_BTN_Y + VISOR_BTN_H, btnBg);
        GCGuiTheme.drawOutline(graphics, x + VISOR_BTN_X, y + VISOR_BTN_Y, VISOR_BTN_W, VISOR_BTN_H, btnBorder);
        Component btnText = !hasHelmet
                ? Component.literal("VISOR --")
                : Component.translatable(visorOpen ? Translations.Suit.GUI_VISOR_OPEN : Translations.Suit.GUI_VISOR_SEALED);
        int btnTextCol = !hasHelmet ? GCGuiTheme.TEXT_MUTED : (visorOpen ? GCGuiTheme.AMBER : GCGuiTheme.EMERALD);
        GCGuiTheme.drawScaledText(graphics, this.font, btnText, x + VISOR_BTN_X + VISOR_BTN_W / 2, y + VISOR_BTN_Y + 3, btnTextCol, 0.72F, 1, VISOR_BTN_W - 4);

        // 6. Dual O2 Tank Gauges (scissor-clipped fill inside glass bounds)
        renderOxygenGauge(graphics, x + GAUGE_1_X, y + GAUGE_Y, GCAccessorySlots.OXYGEN_TANK_1_SLOT);
        renderOxygenGauge(graphics, x + GAUGE_2_X, y + GAUGE_Y, GCAccessorySlots.OXYGEN_TANK_2_SLOT);

        // 7. Live Suit Telemetry Dark-OLED Panel
        GCGuiTheme.drawOledPanel(graphics, x + TELEMETRY_X, y + TELEMETRY_Y, TELEMETRY_W, TELEMETRY_H, GCGuiTheme.OLED_BORDER, true);
        renderSuitTelemetry(graphics, x + TELEMETRY_X + 3, y + TELEMETRY_Y + 3, TELEMETRY_W - 6, profile);
    }

    private void renderOxygenGauge(GuiGraphics graphics, int gx, int gy, int slotIdx) {
        GCGuiTheme.drawOledPanel(graphics, gx, gy, GAUGE_W, GAUGE_H, GCGuiTheme.OLED_BORDER, false);
        ItemStack stack = this.menu.inventory.getItem(slotIdx);
        float fillFrac = 0.0F;
        if (!stack.isEmpty()) {
            if (stack.getItem() instanceof InfiniteOxygenTankItem) {
                fillFrac = 1.0F;
            } else {
                Storage<FluidVariant> storage = ContainerItemContext.withConstant(stack).find(FluidStorage.ITEM);
                if (storage != null) {
                    long cap = 0L;
                    long amt = 0L;
                    for (StorageView<FluidVariant> view : storage) {
                        if (view.isResourceBlank() || view.getResource().getFluid() == Gases.OXYGEN) {
                            cap += view.getCapacity();
                            amt += view.getAmount();
                        }
                    }
                    if (cap > 0L) {
                        fillFrac = Mth.clamp((float) amt / (float) cap, 0.0F, 1.0F);
                    }
                }
            }
        }
        int innerX0 = gx + 2;
        int innerY0 = gy + 2;
        int innerX1 = gx + GAUGE_W - 2;
        int innerY1 = gy + GAUGE_H - 2;
        int innerH = innerY1 - innerY0;
        int fillH = Math.round(innerH * fillFrac);

        if (fillH > 0) {
            graphics.enableScissor(innerX0, innerY0, innerX1, innerY1);
            int topCol = fillFrac < 0.25F ? GCGuiTheme.CORAL : (fillFrac < 0.50F ? GCGuiTheme.AMBER : GCGuiTheme.CYAN);
            int botCol = fillFrac < 0.25F ? 0xFF8C2020 : (fillFrac < 0.50F ? 0xFF9C5E12 : 0xFF1A6E9E);
            graphics.fillGradient(innerX0, innerY1 - fillH, innerX1, innerY1, topCol, botCol);
            // Meniscus highlight
            graphics.fill(innerX0, innerY1 - fillH, innerX1, innerY1 - fillH + 1, 0xCCFFFFFF);
            graphics.disableScissor();
        }
        // Subtle 25% graduation ticks
        for (int t = 1; t <= 3; t++) {
            int ty = innerY0 + (innerH * t) / 4;
            graphics.fill(innerX0, ty, innerX0 + 3, ty + 1, 0x55FFFFFF);
        }
    }

    private void renderSuitTelemetry(GuiGraphics graphics, int tx, int ty, int maxW, SuitProtectionProfile profile) {
        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(Translations.Suit.GUI_TELEMETRY),
                tx, ty, GCGuiTheme.CYAN, 0.72F, 0, maxW);
        graphics.fill(tx, ty + 8, tx + maxW, ty + 9, 0x3338D9F5);

        if (profile == null) {
            return;
        }

        // Line 1: Seal status
        Component sealComp;
        int sealCol;
        if (profile.isProtectedFromVacuum()) {
            sealComp = Component.translatable(Translations.Suit.GUI_SEAL_HERMETIC);
            sealCol = GCGuiTheme.EMERALD;
        } else if (profile.hermeticSeal() && profile.vacuumBailoutMultiplier() > 1.0F) {
            sealComp = Component.translatable(Translations.Suit.GUI_SEAL_BAILOUT, String.format(Locale.ROOT, "%.0f", profile.vacuumBailoutMultiplier()));
            sealCol = GCGuiTheme.AMBER;
        } else {
            sealComp = Component.translatable(Translations.Suit.GUI_SEAL_BREACHED);
            sealCol = GCGuiTheme.CORAL;
        }
        GCGuiTheme.drawScaledText(graphics, this.font, sealComp, tx, ty + 12, sealCol, 0.75F, 0, maxW);

        // Line 2: Thermal range
        String tempStr = String.format(Locale.ROOT, "%+.0f..%+.0f\u00B0C", profile.minSafeTempC(), profile.maxSafeTempC());
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(tempStr), tx, ty + 23, GCGuiTheme.TEXT_PRIMARY, 0.72F, 0, maxW);

        // Line 3: Pressure range
        String presStr = profile.vacuumRated()
                ? String.format(Locale.ROOT, "0..%.0f atm", profile.maxSafePressureAtm())
                : String.format(Locale.ROOT, "%.2f..%.1f atm", profile.minSafePressureAtm(), profile.maxSafePressureAtm());
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(presStr), tx, ty + 34, GCGuiTheme.TEXT_PRIMARY, 0.72F, 0, maxW);

        // Line 4: Radiation attenuation
        String radStr = String.format(Locale.ROOT, "RAD: %d%%", Math.round(profile.radiationShielding() * 100.0F));
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(radStr), tx, ty + 45, GCGuiTheme.INDIGO, 0.72F, 0, maxW);

        // Line 5: Acid protection + live suit integrity % (compact right-aligned)
        String acidVal = profile.acidProtection() == AcidProtection.FULL ? "FULL"
                : (profile.acidProtection() == AcidProtection.PARTIAL ? "PART." : "NONE");
        int acidCol = profile.acidProtection() == AcidProtection.FULL ? GCGuiTheme.EMERALD
                : (profile.acidProtection() == AcidProtection.PARTIAL ? GCGuiTheme.AMBER : GCGuiTheme.TEXT_MUTED);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("ACID: " + acidVal), tx, ty + 56, acidCol, 0.70F, 0, maxW / 2 + 6);
        if (profile.equippedSuitPieces() > 0 && this.minecraft != null && this.minecraft.player != null) {
            float sumInt = 0.0F;
            int count = 0;
            for (ItemStack armor : this.minecraft.player.getArmorSlots()) {
                if (!armor.isEmpty() && armor.getItem() instanceof dev.galacticraft.api.suit.SpaceSuitPiece) {
                    sumInt += PartWearService.getIntegrity(armor);
                    count++;
                }
            }
            if (count > 0) {
                int avgPct = Math.round(sumInt / count);
                WearState ws = WearState.fromIntegrity(sumInt / count);
                GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(avgPct + "%"), tx + maxW, ty + 56, ws.argbColor(), 0.70F, 2, 24);
            }
        }

        // Line 6: Weight penalty at 1.0g
        int wtPct = Math.round(profile.weightPenaltyAt1G() * 100.0F);
        Component wtComp = wtPct > 0
                ? Component.translatable(Translations.Suit.GUI_WEIGHT, wtPct)
                : Component.translatable(Translations.Suit.GUI_WEIGHT, 0);
        int wtCol = wtPct > 0 ? GCGuiTheme.AMBER : GCGuiTheme.EMERALD;
        GCGuiTheme.drawScaledText(graphics, this.font, wtComp, tx, ty + 67, wtCol, 0.70F, 0, maxW);
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
    }
}
