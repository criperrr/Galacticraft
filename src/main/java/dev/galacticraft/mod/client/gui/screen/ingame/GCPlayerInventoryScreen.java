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
import dev.galacticraft.mod.content.item.EvaRcsTankItem;
import dev.galacticraft.mod.content.item.InfiniteOxygenTankItem;
import dev.galacticraft.mod.content.item.OxygenTankItem;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Modern 2-tab Aerospace Suit Rig &amp; 3D PLSS Backpack Motherboard screen ({@code 248x196}):
 * <ul>
 *   <li><b>Tab 0 (Gear):</b> Interactive 360-degree 3D astronaut preview, Visor toggle, O2/Accessory bays,
 *       dual O2 capsules, and clean minimal suit status.</li>
 *   <li><b>Tab 1 (PLSS Board):</b> Layered 3D backpack PCB motherboard where the 4 suit upgrade modules
 *       (slots 8 to 11) seat like IC chips into pin-header sockets with live lit circuit traces into the
 *       central PLSS Core, alongside a 3D rotatable rear view of the player's backpack and tanks.</li>
 * </ul>
 */
public class GCPlayerInventoryScreen extends AbstractContainerScreen<GCPlayerInventoryMenu> {
    private static final int PANEL_WIDTH = 248;
    private static final int PANEL_HEIGHT = 196;

    // Top sub-tabs inside header
    private static final int TAB_GEAR_X = 8;
    private static final int TAB_PLSS_X = 96;
    private static final int TAB_Y = 4;
    private static final int TAB_W = 84;
    private static final int TAB_H = 14;

    // Tab 0 (Gear) layout
    private static final int DOLL_X = 12;
    private static final int DOLL_Y = 24;
    private static final int DOLL_W = 66;
    private static final int DOLL_H = 66;
    private static final int FLIP_BTN_X = DOLL_X + DOLL_W - 14;
    private static final int FLIP_BTN_Y = DOLL_Y + 3;
    private static final int VISOR_BTN_X = 12;
    private static final int VISOR_BTN_Y = 92;
    private static final int VISOR_BTN_W = 66;
    private static final int VISOR_BTN_H = 12;

    private static final int GAUGE_1_X = 132;
    private static final int GAUGE_2_X = 148;
    private static final int GAUGE_Y = 32;
    private static final int GAUGE_W = 13;
    private static final int GAUGE_H = 70;

    private static final int TELEMETRY_X = 166;
    private static final int TELEMETRY_Y = 24;
    private static final int TELEMETRY_W = 74;
    private static final int TELEMETRY_H = 80;

    // Tab 1 (3D PLSS Backpack PCB Motherboard) layout
    private static final int PCB_X = 10;
    private static final int PCB_Y = 24;
    private static final int PCB_W = 148;
    private static final int PCB_H = 82;

    private static final int REAR_3D_X = 164;
    private static final int REAR_3D_Y = 24;
    private static final int REAR_3D_W = 76;
    private static final int REAR_3D_H = 82;

    private static final int[] CHIP_COLORS = {
            GCGuiTheme.CYAN,   // Slot 8: Pressure Seal
            GCGuiTheme.AMBER,  // Slot 9: Thermal Regulator
            GCGuiTheme.EMERALD,// Slot 10: Radiation Shield
            0xFFC084FC         // Slot 11: Acid / Auxiliary
    };
    private static final String[] CHIP_CODES = {"PRS", "THM", "RAD", "AUX"};

    private SuitProtectionProfile cachedProfile = null;
    private long cachedProfileTick = Long.MIN_VALUE;

    // Interactive 3D turntable rotation (Tab 0 defaults front 18 deg, Tab 1 defaults rear 198 deg)
    private float gearPreviewYawDeg = 18.0F;
    private float plssPreviewYawDeg = 198.0F;
    private boolean draggingPreview = false;
    private double lastDragX = 0.0D;

    public GCPlayerInventoryScreen(GCPlayerInventoryMenu handler, Inventory inv, Component title) {
        super(handler, inv, Component.empty());
        this.imageWidth = PANEL_WIDTH;
        this.imageHeight = PANEL_HEIGHT;
    }

    private SuitProtectionProfile getCachedProfile() {
        if (this.minecraft == null || this.minecraft.player == null || this.minecraft.level == null) {
            return null;
        }
        long tick = this.minecraft.level.getGameTime();
        if (this.cachedProfile == null || tick != this.cachedProfileTick) {
            this.cachedProfile = SuitProtectionCalculator.calculate(this.minecraft.player);
            this.cachedProfileTick = tick;
        }
        return this.cachedProfile;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            // Sub-tab switching
            if (DrawableUtil.mouseIn(mouseX, mouseY, this.leftPos + TAB_GEAR_X, this.topPos + TAB_Y, TAB_W, TAB_H)) {
                if (this.menu.getActiveTab() != GCPlayerInventoryMenu.TAB_GEAR) {
                    this.menu.setActiveTab(GCPlayerInventoryMenu.TAB_GEAR);
                    playClick(1.05F);
                }
                return true;
            }
            if (DrawableUtil.mouseIn(mouseX, mouseY, this.leftPos + TAB_PLSS_X, this.topPos + TAB_Y, TAB_W, TAB_H)) {
                if (this.menu.getActiveTab() != GCPlayerInventoryMenu.TAB_PLSS_BOARD) {
                    this.menu.setActiveTab(GCPlayerInventoryMenu.TAB_PLSS_BOARD);
                    playClick(1.18F);
                }
                return true;
            }

            if (this.menu.getActiveTab() == GCPlayerInventoryMenu.TAB_GEAR) {
                // Quick 180-deg flip button inside Tab 0 preview
                if (DrawableUtil.mouseIn(mouseX, mouseY, this.leftPos + FLIP_BTN_X, this.topPos + FLIP_BTN_Y, 12, 11)) {
                    this.gearPreviewYawDeg = (this.gearPreviewYawDeg + 180.0F) % 360.0F;
                    playClick(1.25F);
                    return true;
                }
                // Drag 3D astronaut preview
                if (DrawableUtil.mouseIn(mouseX, mouseY, this.leftPos + DOLL_X, this.topPos + DOLL_Y, DOLL_W, DOLL_H)) {
                    this.draggingPreview = true;
                    this.lastDragX = mouseX;
                    return true;
                }
                // Visor toggle button
                if (this.minecraft != null && this.minecraft.player != null
                        && DrawableUtil.mouseIn(mouseX, mouseY, this.leftPos + VISOR_BTN_X, this.topPos + VISOR_BTN_Y, VISOR_BTN_W, VISOR_BTN_H)) {
                    SuitProtectionProfile profile = SuitProtectionCalculator.calculate(this.minecraft.player);
                    if (profile.hasHelmet()) {
                        ClientPlayNetworking.send(new ToggleVisorPayload(hasShiftDown()));
                        playClick(1.0F);
                        return true;
                    }
                }
            } else {
                // Drag 3D rear backpack preview in Tab 1
                if (DrawableUtil.mouseIn(mouseX, mouseY, this.leftPos + REAR_3D_X, this.topPos + REAR_3D_Y, REAR_3D_W, REAR_3D_H)) {
                    this.draggingPreview = true;
                    this.lastDragX = mouseX;
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.draggingPreview && button == 0) {
            float deltaYaw = (float) (mouseX - this.lastDragX) * 2.4F;
            this.lastDragX = mouseX;
            if (this.menu.getActiveTab() == GCPlayerInventoryMenu.TAB_GEAR) {
                this.gearPreviewYawDeg = (this.gearPreviewYawDeg + deltaYaw) % 360.0F;
            } else {
                this.plssPreviewYawDeg = (this.plssPreviewYawDeg + deltaYaw) % 360.0F;
            }
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && this.draggingPreview) {
            this.draggingPreview = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void playClick(float pitch) {
        if (this.minecraft != null) {
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, pitch));
        }
    }

    @Override
    protected void renderTooltip(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        if (this.menu.getActiveTab() == GCPlayerInventoryMenu.TAB_GEAR) {
            if (DrawableUtil.mouseIn(mouseX, mouseY, this.leftPos + GAUGE_1_X, this.topPos + GAUGE_Y, GAUGE_W, GAUGE_H)) {
                renderTankTooltip(graphics, GCAccessorySlots.OXYGEN_TANK_1_SLOT, Translations.Ui.OXYGEN_TANK_1_LEVEL, mouseX, mouseY);
            } else if (DrawableUtil.mouseIn(mouseX, mouseY, this.leftPos + GAUGE_2_X, this.topPos + GAUGE_Y, GAUGE_W, GAUGE_H)) {
                renderTankTooltip(graphics, GCAccessorySlots.OXYGEN_TANK_2_SLOT, Translations.Ui.OXYGEN_TANK_2_LEVEL, mouseX, mouseY);
            } else if (this.minecraft != null && this.minecraft.player != null
                    && DrawableUtil.mouseIn(mouseX, mouseY, this.leftPos + VISOR_BTN_X, this.topPos + VISOR_BTN_Y, VISOR_BTN_W, VISOR_BTN_H)) {
                boolean autoOn = PlayerVisorAttachment.get(this.minecraft.player).autoVisor();
                graphics.renderTooltip(this.font, List.of(
                        Component.translatable("tooltip.galacticraft.suit.visor_button.toggle"),
                        Component.translatable(autoOn ? "tooltip.galacticraft.suit.visor_button.auto_on" : "tooltip.galacticraft.suit.visor_button.auto_off")
                ), Optional.empty(), mouseX, mouseY);
            } else if (DrawableUtil.mouseIn(mouseX, mouseY, this.leftPos + FLIP_BTN_X, this.topPos + FLIP_BTN_Y, 12, 11)) {
                graphics.renderTooltip(this.font, Component.translatable("ui.galacticraft.suit.rotate_hint"), mouseX, mouseY);
            }
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }

    private void renderTankTooltip(GuiGraphics graphics, int slotIdx, String translationKey, int mouseX, int mouseY) {
        ItemStack stack = this.menu.inventory.getItem(slotIdx);
        if (stack.isEmpty()) {
            return;
        }
        if (stack.getItem() instanceof InfiniteOxygenTankItem) {
            graphics.renderTooltip(this.font, Component.translatable(translationKey, Component.translatable("tooltip.galacticraft.infinite")), mouseX, mouseY);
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
            int bar = OxygenTankItem.getCurrentPressureBar(stack, amount, capacity);
            String dur = OxygenTankItem.formatEstimatedDuration(amount);
            graphics.renderTooltip(this.font, List.of(
                    Component.translatable(translationKey, TooltipUtil.formatFluidRemaining(amount, capacity)),
                    Component.translatable("tooltip.galacticraft.oxygen_tank.hud_bar_time", bar, dur)
            ), Optional.empty(), mouseX, mouseY);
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

        SuitProtectionProfile profile = getCachedProfile();
        int activeTab = this.menu.getActiveTab();

        // 1. Clean aerospace chassis
        GCGuiTheme.drawChassis(graphics, x, y, this.imageWidth, this.imageHeight);

        // 2. Two clean sub-tabs inside header: [EQUIPAMENTO] & [MOCHILA PLSS]
        drawSubTab(graphics, x + TAB_GEAR_X, y + TAB_Y, TAB_W, TAB_H,
                Component.translatable("ui.galacticraft.suit.tab_gear"),
                activeTab == GCPlayerInventoryMenu.TAB_GEAR,
                DrawableUtil.mouseIn(mouseX, mouseY, x + TAB_GEAR_X, y + TAB_Y, TAB_W, TAB_H),
                GCGuiTheme.CYAN);

        int installedChips = countInstalledChips();
        Component plssLabel = Component.translatable("ui.galacticraft.suit.tab_plss", installedChips);
        drawSubTab(graphics, x + TAB_PLSS_X, y + TAB_Y, TAB_W, TAB_H,
                plssLabel,
                activeTab == GCPlayerInventoryMenu.TAB_PLSS_BOARD,
                DrawableUtil.mouseIn(mouseX, mouseY, x + TAB_PLSS_X, y + TAB_Y, TAB_W, TAB_H),
                GCGuiTheme.EMERALD);

        // Compact class badge on header right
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
            GCGuiTheme.drawScaledText(graphics, this.font, classText, x + this.imageWidth - 10, y + 7, badgeCol, 0.74F, 2, 56);
        }

        // 3. Player inventory tray (shared across both tabs)
        GCGuiTheme.drawInventoryTray(graphics, x + GCPlayerInventoryMenu.PLAYER_INV_X, y + GCPlayerInventoryMenu.PLAYER_INV_Y);
        for (int i = 12; i < this.menu.slots.size(); i++) {
            Slot slot = this.menu.slots.get(i);
            boolean hovered = DrawableUtil.mouseIn(mouseX, mouseY, x + slot.x - 1, y + slot.y - 1, 18, 18);
            GCGuiTheme.drawSlotWell(graphics, x + slot.x, y + slot.y, GCGuiTheme.SlotRole.GENERIC, hovered);
        }

        // 4. Active tab content
        if (activeTab == GCPlayerInventoryMenu.TAB_GEAR) {
            renderGearTab(graphics, x, y, mouseX, mouseY, profile);
        } else {
            renderPlssBoardTab(graphics, x, y, mouseX, mouseY, animSeconds, profile);
        }
    }

    private void drawSubTab(GuiGraphics graphics, int tx, int ty, int tw, int th, Component label, boolean active, boolean hovered, int accent) {
        int bg = active ? 0xFF142233 : (hovered ? 0xFF121A26 : 0xFF0A1018);
        int border = active ? accent : (hovered ? 0xFF47607E : 0xFF253244);
        graphics.fill(tx, ty, tx + tw, ty + th, bg);
        GCGuiTheme.drawOutline(graphics, tx, ty, tw, th, border);
        if (active) {
            graphics.fill(tx + 1, ty + th - 2, tx + tw - 1, ty + th - 1, accent);
        }
        int textCol = active ? GCGuiTheme.TEXT_PRIMARY : (hovered ? 0xFFBFD4EC : GCGuiTheme.TEXT_MUTED);
        GCGuiTheme.drawScaledText(graphics, this.font, label, tx + tw / 2, ty + 4, textCol, 0.70F, 1, tw - 6);
    }

    private void renderGearTab(GuiGraphics graphics, int x, int y, int mouseX, int mouseY, SuitProtectionProfile profile) {
        // Column headers
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("O2"), x + 90, y + 23, GCGuiTheme.CYAN, 0.68F, 0, 16);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("ACC"), x + 110, y + 23, GCGuiTheme.TEXT_MUTED, 0.68F, 0, 20);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("TNK"), x + 138, y + 23, GCGuiTheme.CYAN, 0.68F, 0, 24);

        // Gear slots 0..7
        for (int i = 0; i < 8; i++) {
            Slot slot = this.menu.slots.get(i);
            GCGuiTheme.SlotRole role = i < 4 ? GCGuiTheme.SlotRole.INPUT : GCGuiTheme.SlotRole.GENERIC;
            boolean hovered = DrawableUtil.mouseIn(mouseX, mouseY, x + slot.x - 1, y + slot.y - 1, 18, 18);
            GCGuiTheme.drawSlotWell(graphics, x + slot.x, y + slot.y, role, hovered);
        }

        // Subtle "INT" integrated badges over Mask (slot 0) / O2 Gear (slot 1)
        if (this.minecraft != null && this.minecraft.player != null) {
            if (this.menu.inventory.getItem(GCAccessorySlots.OXYGEN_MASK_SLOT).isEmpty() && profile != null && profile.visorClosed()) {
                Slot s0 = this.menu.slots.get(GCAccessorySlots.OXYGEN_MASK_SLOT);
                GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("INT"), x + s0.x + 8, y + s0.y + 10, GCGuiTheme.EMERALD, 0.52F, 1, 16);
            }
            if (this.menu.inventory.getItem(GCAccessorySlots.OXYGEN_GEAR_SLOT).isEmpty()
                    && EvaRcsTankItem.isWearingEvaChestplate(this.minecraft.player)) {
                Slot s1 = this.menu.slots.get(GCAccessorySlots.OXYGEN_GEAR_SLOT);
                GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("INT"), x + s1.x + 8, y + s1.y + 10, GCGuiTheme.CYAN, 0.52F, 1, 16);
            }
        }

        // Interactive 360-degree 3D Astronaut Preview Bay
        GCGuiTheme.drawOledPanel(graphics, x + DOLL_X, y + DOLL_Y, DOLL_W, DOLL_H, GCGuiTheme.OLED_BORDER, true);
        if (this.minecraft != null && this.minecraft.player != null) {
            renderRotatableAstronaut(
                    graphics,
                    x + DOLL_X + 2, y + DOLL_Y + 2,
                    DOLL_W - 4, DOLL_H - 4,
                    27.0F, this.gearPreviewYawDeg, this.minecraft.player
            );
        }
        // Small 180-deg flip icon button in top-right of preview
        boolean flipHover = DrawableUtil.mouseIn(mouseX, mouseY, x + FLIP_BTN_X, y + FLIP_BTN_Y, 12, 11);
        graphics.fill(x + FLIP_BTN_X, y + FLIP_BTN_Y, x + FLIP_BTN_X + 12, y + FLIP_BTN_Y + 11, flipHover ? 0xCC1E344A : 0x990D1622);
        GCGuiTheme.drawOutline(graphics, x + FLIP_BTN_X, y + FLIP_BTN_Y, 12, 11, flipHover ? GCGuiTheme.CYAN : 0xFF334A66);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("<>"), x + FLIP_BTN_X + 6, y + FLIP_BTN_Y + 3, flipHover ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED, 0.60F, 1, 10);

        // Visor button
        boolean hasHelmet = profile != null && profile.hasHelmet();
        boolean visorOpen = this.minecraft != null && this.minecraft.player != null && PlayerVisorAttachment.isVisorOpen(this.minecraft.player);
        boolean visorHovered = hasHelmet && DrawableUtil.mouseIn(mouseX, mouseY, x + VISOR_BTN_X, y + VISOR_BTN_Y, VISOR_BTN_W, VISOR_BTN_H);
        int btnBorder = !hasHelmet ? GCGuiTheme.OLED_BORDER : (visorOpen ? GCGuiTheme.AMBER : GCGuiTheme.EMERALD);
        graphics.fill(x + VISOR_BTN_X, y + VISOR_BTN_Y, x + VISOR_BTN_X + VISOR_BTN_W, y + VISOR_BTN_Y + VISOR_BTN_H, visorHovered ? 0xFF1F2B3C : 0xFF101722);
        GCGuiTheme.drawOutline(graphics, x + VISOR_BTN_X, y + VISOR_BTN_Y, VISOR_BTN_W, VISOR_BTN_H, btnBorder);
        Component btnText = !hasHelmet
                ? Component.translatable("ui.galacticraft.suit.visor_none")
                : Component.translatable(visorOpen ? Translations.Suit.GUI_VISOR_OPEN : Translations.Suit.GUI_VISOR_SEALED);
        GCGuiTheme.drawScaledText(graphics, this.font, btnText, x + VISOR_BTN_X + VISOR_BTN_W / 2, y + VISOR_BTN_Y + 3,
                !hasHelmet ? GCGuiTheme.TEXT_MUTED : (visorOpen ? GCGuiTheme.AMBER : GCGuiTheme.EMERALD), 0.70F, 1, VISOR_BTN_W - 4);

        // Dual O2 Gauges
        renderOxygenGauge(graphics, x + GAUGE_1_X, y + GAUGE_Y, GCAccessorySlots.OXYGEN_TANK_1_SLOT);
        renderOxygenGauge(graphics, x + GAUGE_2_X, y + GAUGE_Y, GCAccessorySlots.OXYGEN_TANK_2_SLOT);

        // Clean minimal Suit Status Card
        GCGuiTheme.drawOledPanel(graphics, x + TELEMETRY_X, y + TELEMETRY_Y, TELEMETRY_W, TELEMETRY_H, GCGuiTheme.OLED_BORDER, true);
        renderSuitTelemetry(graphics, x + TELEMETRY_X + 4, y + TELEMETRY_Y + 4, TELEMETRY_W - 8, profile);
    }

    /**
     * Renders Tab 1: a 3D layered PLSS Backpack PCB Motherboard where the 4 Suit Upgrade Modules
     * (slots 8..11) seat like IC chips into gold-pinned sockets with animated glowing bus traces
     * leading into the central PLSS Core processor, next to a 3D rotatable rear backpack viewer.
     */
    private void renderPlssBoardTab(GuiGraphics graphics, int x, int y, int mouseX, int mouseY, float animSeconds, SuitProtectionProfile profile) {
        int bx = x + PCB_X;
        int by = y + PCB_Y;

        // 1. 3D cast drop-shadow + metallic beveled PLSS outer backpack housing
        graphics.fill(bx + 3, by + 3, bx + PCB_W + 2, by + PCB_H + 2, 0x66000000);
        graphics.fillGradient(bx, by, bx + PCB_W, by + PCB_H, 0xFF283546, 0xFF151E2A);
        GCGuiTheme.drawOutline(graphics, bx, by, PCB_W, PCB_H, 0xFF4C6380);
        // 3D top/left highlight bevel + bottom/right shade bevel
        graphics.fill(bx + 1, by + 1, bx + PCB_W - 1, by + 2, 0x55A8C8E8);
        graphics.fill(bx + 1, by + 1, bx + 2, by + PCB_H - 1, 0x33A8C8E8);
        graphics.fill(bx + 1, by + PCB_H - 2, bx + PCB_W - 1, by + PCB_H - 1, 0x7705080D);

        // Recessed dark green-slate aerospace PCB substrate
        int px0 = bx + 6;
        int py0 = by + 6;
        int pw = PCB_W - 12;
        int ph = PCB_H - 12;
        graphics.fillGradient(px0, py0, px0 + pw, py0 + ph, 0xFF0A1A20, 0xFF061116);
        GCGuiTheme.drawOutline(graphics, px0, py0, pw, ph, 0xFF1A3A44);

        // Subtle PCB grid silk-screen lines & corner hex mounting standoffs
        for (int gx = px0 + 12; gx < px0 + pw; gx += 14) {
            graphics.fill(gx, py0 + 1, gx + 1, py0 + ph - 1, 0x1238D9F5);
        }
        for (int gy = py0 + 10; gy < py0 + ph; gy += 12) {
            graphics.fill(px0 + 1, gy, px0 + pw - 1, gy + 1, 0x1238D9F5);
        }
        drawHexBolt(graphics, bx + 3, by + 3);
        drawHexBolt(graphics, bx + PCB_W - 6, by + 3);
        drawHexBolt(graphics, bx + 3, by + PCB_H - 6);
        drawHexBolt(graphics, bx + PCB_W - 6, by + PCB_H - 6);

        // Top cooling louver vents on backpack casing
        for (int vx = bx + 44; vx <= bx + PCB_W - 48; vx += 6) {
            graphics.fill(vx, by + 2, vx + 4, by + 4, 0xFF0A0F16);
        }

        // Central 3D PLSS Core Bus Processor
        int coreCx = bx + PCB_W / 2;
        int coreCy = by + PCB_H / 2;
        int coreHalf = 14;
        int installedCount = countInstalledChips();

        // 2. Animated glowing PCB bus traces from each of the 4 IC sockets -> central PLSS Core
        for (int c = 0; c < 4; c++) {
            Slot slot = this.menu.slots.get(8 + c);
            ItemStack chip = slot.getItem();
            boolean seated = !chip.isEmpty();
            int sx = x + slot.x + 8;
            int sy = y + slot.y + 8;
            int col = CHIP_COLORS[c];
            int traceCol = seated ? col : 0xFF1A3038;
            int glowCol = (col & 0x00FFFFFF) | 0x55000000;

            int midX = (c < 2) ? (sx + 24) : (sx - 24);
            // Horizontal trace from socket to bus elbow
            drawTraceH(graphics, Math.min(sx, midX), Math.max(sx, midX), sy, traceCol, seated ? glowCol : 0);
            // Vertical trace to core bus height
            int coreYTarget = (c % 2 == 0) ? (coreCy - 5) : (coreCy + 5);
            drawTraceV(graphics, midX, Math.min(sy, coreYTarget), Math.max(sy, coreYTarget), traceCol, seated ? glowCol : 0);
            // Horizontal trace into core chip pins
            drawTraceH(graphics, Math.min(midX, coreCx), Math.max(midX, coreCx), coreYTarget, traceCol, seated ? glowCol : 0);

            // Animated data pulse traveling along lit trace when chip is seated
            if (seated) {
                float phase = (animSeconds * 0.9F + c * 0.25F) % 1.0F;
                int pulseX = Math.round(Mth.lerp(phase, (float) sx, (float) coreCx));
                int pulseY = phase < 0.45F ? sy : coreYTarget;
                graphics.fill(pulseX - 1, pulseY - 1, pulseX + 2, pulseY + 2, 0xEEFFFFFF);
            }
        }

        // 3. Draw Central 3D PLSS Core Processor Chip (layered beveled IC package)
        graphics.fill(coreCx - coreHalf + 2, coreCy - coreHalf + 2, coreCx + coreHalf + 2, coreCy + coreHalf + 2, 0x77000000);
        // Gold IC pins around core chip
        for (int p = -10; p <= 10; p += 5) {
            graphics.fill(coreCx + p - 1, coreCy - coreHalf - 2, coreCx + p + 1, coreCy + coreHalf + 2, 0xFFD4A742);
            graphics.fill(coreCx - coreHalf - 2, coreCy + p - 1, coreCx + coreHalf + 2, coreCy + p + 1, 0xFFD4A742);
        }
        graphics.fillGradient(coreCx - coreHalf, coreCy - coreHalf, coreCx + coreHalf, coreCy + coreHalf, 0xFF1F2B38, 0xFF0E1520);
        GCGuiTheme.drawOutline(graphics, coreCx - coreHalf, coreCy - coreHalf, coreHalf * 2, coreHalf * 2,
                installedCount > 0 ? GCGuiTheme.CYAN : 0xFF3A4D62);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("PLSS"), coreCx, coreCy - 7, GCGuiTheme.CYAN, 0.65F, 1, 24);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(installedCount + "/4"), coreCx, coreCy + 1,
                installedCount > 0 ? GCGuiTheme.EMERALD : GCGuiTheme.TEXT_MUTED, 0.68F, 1, 24);

        // 4. Draw the 4 Physical IC Chip Sockets (slots 8..11) with gold pin headers, code labels & wear bar
        for (int c = 0; c < 4; c++) {
            Slot slot = this.menu.slots.get(8 + c);
            int sx = x + slot.x;
            int sy = y + slot.y;
            ItemStack chip = slot.getItem();
            boolean seated = !chip.isEmpty();
            boolean hovered = DrawableUtil.mouseIn(mouseX, mouseY, sx - 2, sy - 2, 20, 20);
            int accent = CHIP_COLORS[c];

            // Outer 3D IC socket cradle + gold pins on top/bottom/sides
            for (int p = 2; p <= 13; p += 4) {
                graphics.fill(sx + p, sy - 3, sx + p + 2, sy + 19, seated ? 0xFFE5B94C : 0xFF5A4E32);
                graphics.fill(sx - 3, sy + p, sx + 19, sy + p + 2, seated ? 0xFFE5B94C : 0xFF5A4E32);
            }
            graphics.fill(sx - 2, sy - 2, sx + 18, sy + 18, hovered ? 0xFF1B2E3E : (seated ? 0xFF11202E : 0xFF081118));
            GCGuiTheme.drawOutline(graphics, sx - 2, sy - 2, 20, 20, hovered ? 0xFFFFFFFF : (seated ? accent : 0xFF284250));

            // Socket code micro-label above socket
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(CHIP_CODES[c]),
                    sx + 8, sy - 9, seated ? accent : GCGuiTheme.TEXT_MUTED, 0.58F, 1, 22);

            // Live integrity bar below seated chip
            if (seated) {
                float pct = PartWearService.getIntegrity(chip);
                WearState ws = PartWearService.getState(chip);
                graphics.fill(sx, sy + 19, sx + 16, sy + 21, 0xCC060A10);
                int fw = Math.max(1, Math.round(16.0F * (pct / 100.0F)));
                graphics.fill(sx, sy + 19, sx + fw, sy + 21, ws.argbColor());
            }
        }

        // 5. Right Panel: Live 3D Rotatable Rear Backpack View + Compact Envelope Strip
        GCGuiTheme.drawOledPanel(graphics, x + REAR_3D_X, y + REAR_3D_Y, REAR_3D_W, REAR_3D_H, GCGuiTheme.OLED_BORDER, true);
        if (this.minecraft != null && this.minecraft.player != null) {
            renderRotatableAstronaut(
                    graphics,
                    x + REAR_3D_X + 2, y + REAR_3D_Y + 2,
                    REAR_3D_W - 4, REAR_3D_H - 18,
                    29.0F, this.plssPreviewYawDeg, this.minecraft.player
            );
        }
        // Bottom compact envelope readout inside right 3D panel
        graphics.fill(x + REAR_3D_X + 2, y + REAR_3D_Y + REAR_3D_H - 15, x + REAR_3D_X + REAR_3D_W - 2, y + REAR_3D_Y + REAR_3D_H - 2, 0xCC09111B);
        if (profile != null) {
            String envLine = String.format(Locale.ROOT, "%+.0f/%+.0fC  %.0fatm",
                    profile.minSafeTempC(), profile.maxSafeTempC(), profile.maxSafePressureAtm());
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(envLine),
                    x + REAR_3D_X + REAR_3D_W / 2, y + REAR_3D_Y + REAR_3D_H - 11, GCGuiTheme.CYAN, 0.58F, 1, REAR_3D_W - 6);
        }
    }

    private static void drawHexBolt(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 3, y + 3, 0xFF6A7D94);
        graphics.fill(x + 1, y + 1, x + 2, y + 2, 0xFF1F2833);
    }

    private static void drawTraceH(GuiGraphics graphics, int x0, int x1, int y, int col, int glow) {
        if (glow != 0) {
            graphics.fill(x0, y - 1, x1 + 1, y + 2, glow);
        }
        graphics.fill(x0, y, x1 + 1, y + 1, col);
    }

    private static void drawTraceV(GuiGraphics graphics, int x, int y0, int y1, int col, int glow) {
        if (glow != 0) {
            graphics.fill(x - 1, y0, x + 2, y1 + 1, glow);
        }
        graphics.fill(x, y0, x + 1, y1 + 1, col);
    }

    /**
     * Renders the player's actual 3D character + Space Suit + 3D O2 Tanks + SAFER RCS pod inside a
     * scissor-clipped viewport with free 360-degree yaw rotation.
     */
    private static void renderRotatableAstronaut(
            GuiGraphics graphics,
            int vx,
            int vy,
            int vw,
            int vh,
            float scale,
            float yawDeg,
            LivingEntity entity
    ) {
        float prevBodyRot = entity.yBodyRot;
        float prevYRot = entity.getYRot();
        float prevXRot = entity.getXRot();
        float prevHeadRotO = entity.yHeadRotO;
        float prevHeadRot = entity.yHeadRot;

        entity.yBodyRot = 180.0F + yawDeg;
        entity.setYRot(180.0F + yawDeg);
        entity.setXRot(0.0F);
        entity.yHeadRot = entity.getYRot();
        entity.yHeadRotO = entity.getYRot();

        Quaternionf pose = new Quaternionf().rotateZ(Mth.PI);
        Quaternionf camTilt = new Quaternionf().rotateX(0.10F);
        pose.mul(camTilt);

        graphics.enableScissor(vx, vy, vx + vw, vy + vh);
        try {
            InventoryScreen.renderEntityInInventory(
                    graphics,
                    vx + vw * 0.5F,
                    vy + vh * 0.88F,
                    scale,
                    new Vector3f(0.0F, 0.06F, 0.0F),
                    pose,
                    camTilt,
                    entity
            );
        } finally {
            graphics.disableScissor();
            entity.yBodyRot = prevBodyRot;
            entity.setYRot(prevYRot);
            entity.setXRot(prevXRot);
            entity.yHeadRotO = prevHeadRotO;
            entity.yHeadRot = prevHeadRot;
        }
    }

    private int countInstalledChips() {
        int count = 0;
        for (int i = 8; i < 12; i++) {
            if (!this.menu.inventory.getItem(i).isEmpty()) {
                count++;
            }
        }
        return count;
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
            graphics.fill(innerX0, innerY1 - fillH, innerX1, innerY1 - fillH + 1, 0xCCFFFFFF);
            graphics.disableScissor();
        }
        for (int t = 1; t <= 3; t++) {
            int ty = innerY0 + (innerH * t) / 4;
            graphics.fill(innerX0, ty, innerX0 + 3, ty + 1, 0x55FFFFFF);
        }
    }

    private void renderSuitTelemetry(GuiGraphics graphics, int tx, int ty, int maxW, SuitProtectionProfile profile) {
        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(Translations.Suit.GUI_TELEMETRY),
                tx, ty, GCGuiTheme.CYAN, 0.70F, 0, maxW);
        graphics.fill(tx, ty + 8, tx + maxW, ty + 9, 0x3338D9F5);

        if (profile == null) {
            return;
        }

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
        GCGuiTheme.drawScaledText(graphics, this.font, sealComp, tx, ty + 12, sealCol, 0.72F, 0, maxW);

        String tempStr = String.format(Locale.ROOT, "%+.0f..%+.0f\u00B0C", profile.minSafeTempC(), profile.maxSafeTempC());
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(tempStr), tx, ty + 23, GCGuiTheme.TEXT_PRIMARY, 0.70F, 0, maxW);

        String presStr = profile.vacuumRated()
                ? String.format(Locale.ROOT, "0..%.0f atm", profile.maxSafePressureAtm())
                : String.format(Locale.ROOT, "%.2f..%.1f atm", profile.minSafePressureAtm(), profile.maxSafePressureAtm());
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(presStr), tx, ty + 34, GCGuiTheme.TEXT_PRIMARY, 0.70F, 0, maxW);

        Component radComp = Component.translatable("ui.galacticraft.suit.telemetry_rad", Math.round(profile.radiationShielding() * 100.0F));
        GCGuiTheme.drawScaledText(graphics, this.font, radComp, tx, ty + 45, GCGuiTheme.INDIGO, 0.70F, 0, maxW);

        String acidKey = profile.acidProtection() == AcidProtection.FULL ? "ui.galacticraft.suit.acid_full"
                : (profile.acidProtection() == AcidProtection.PARTIAL ? "ui.galacticraft.suit.acid_part" : "ui.galacticraft.suit.acid_none");
        int acidCol = profile.acidProtection() == AcidProtection.FULL ? GCGuiTheme.EMERALD
                : (profile.acidProtection() == AcidProtection.PARTIAL ? GCGuiTheme.AMBER : GCGuiTheme.TEXT_MUTED);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(acidKey), tx, ty + 56, acidCol, 0.68F, 0, maxW / 2 + 6);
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
                GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(avgPct + "%"), tx + maxW, ty + 56, ws.argbColor(), 0.68F, 2, 24);
            }
        }

        // Bottom line: RCS status pill (H to toggle)
        if (this.minecraft != null && this.minecraft.player != null) {
            boolean hasRcs = !EvaRcsTankItem.findEquippedRcsTank(this.minecraft.player).isEmpty();
            boolean rcsOn = hasRcs && PlayerVisorAttachment.isRcsEnabled(this.minecraft.player);
            String rcsText = !hasRcs ? "RCS: ---" : (rcsOn ? "RCS: ON [H]" : "RCS: OFF [H]");
            int rcsCol = !hasRcs ? GCGuiTheme.TEXT_MUTED : (rcsOn ? GCGuiTheme.CYAN : GCGuiTheme.AMBER);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(rcsText), tx, ty + 66, rcsCol, 0.66F, 0, maxW);
        }
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
    }
}
