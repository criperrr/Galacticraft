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

import dev.galacticraft.api.platform.PlatformIoPortType;
import dev.galacticraft.api.platform.PlatformSize;
import dev.galacticraft.api.platform.PlatformUpgradeFamily;
import dev.galacticraft.api.platform.PlatformUpgradeTier;
import dev.galacticraft.mod.client.gui.theme.GCGuiAnimator;
import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.entity.LandingPadTerminalBlockEntity;
import dev.galacticraft.mod.content.block.entity.ModularPadHost;
import dev.galacticraft.mod.content.block.platform.PlatformUpgradeSlotState;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.content.item.PlatformUpgradeItem;
import dev.galacticraft.mod.content.rocket.cargo.SpatialRocketCargoHelper;
import dev.galacticraft.mod.network.c2s.LandingPadTerminalActionPayload;
import dev.galacticraft.mod.screen.LandingPadTerminalMenu;
import dev.galacticraft.mod.util.Translations;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Unified V4 Aerospace HUD ({@code 320x196}) for {@code LANDING_PAD_TERMINAL} with 2 tabs:
 * <ul>
 *   <li><b>OPERAÇÃO:</b> Name, deck size, pad formation, frequency badge, docked rocket telemetry, cargo &amp; manual launch/abort.</li>
 *   <li><b>UPGRADES &amp; DIAGNÓSTICO:</b> Unified 3-column module installer, 2 internal upgrade slots ({@code PROPELLANT}/{@code TELEMETRY}/{@code SAFETY}),
 *       live timed construction progress, interlocks, disaster forecast, and 4 color-coded lateral perimeter I/O ports.</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public class LandingPadTerminalScreen extends AbstractContainerScreen<LandingPadTerminalMenu> {
    private static final int SCREEN_W = 320;
    private static final int SCREEN_H = 196;

    private static final int TAB_OPS = 0;
    private static final int TAB_UPGRADES = 1;

    private static final int UPG_INV_X = 8;
    private static final int UPG_INV_Y = 37;
    private static final int UPG_INV_W = 104;
    private static final int UPG_INV_H = 151;
    private static final int UPG_INV_ROW_H = 28;
    private static final int UPG_INV_VISIBLE_ROWS = 4;

    private static final int UPG_SLOTS_X = 116;
    private static final int UPG_SLOTS_Y = 37;
    private static final int UPG_SLOTS_W = 104;
    private static final int UPG_SLOTS_H = 151;
    private static final int UPG_SLOT_ROW_H = 34;

    private static final int UPG_DIAG_X = 224;
    private static final int UPG_DIAG_Y = 37;
    private static final int UPG_DIAG_W = 88;
    private static final int UPG_DIAG_H = 151;

    private record InventoryUpgradeEntry(int invSlot, ItemStack stack, PlatformUpgradeFamily family, PlatformUpgradeTier tier) {
    }

    private EditBox nameBox;
    private String lastSyncedName = null;
    private int activeTab = TAB_OPS;
    private int selectedUpgradeSlot = -1;
    private int upgradeInvScroll = 0;
    private final List<InventoryUpgradeEntry> inventoryUpgrades = new ArrayList<>();

    public LandingPadTerminalScreen(LandingPadTerminalMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = SCREEN_W;
        this.imageHeight = SCREEN_H;
    }

    @Override
    protected void init() {
        super.init();
        LandingPadTerminalBlockEntity be = this.menu.getTerminal();
        String initialName = be != null ? be.getPadName() : "";
        this.nameBox = new EditBox(this.font, this.leftPos + 52, this.topPos + 42, 206, 12, Component.translatable(Translations.Ui.LANDING_PAD_NAME));
        this.nameBox.setMaxLength(ModularPadHost.MAX_PAD_NAME_LENGTH);
        this.nameBox.setValue(initialName);
        this.nameBox.setTextColor(0xFF7BE8FF);
        this.addRenderableWidget(this.nameBox);
        this.lastSyncedName = initialName;
        this.syncTabWidgets();
    }

    private void syncTabWidgets() {
        if (this.nameBox != null) {
            boolean ops = this.activeTab == TAB_OPS;
            this.nameBox.setVisible(ops);
            this.nameBox.active = ops;
            if (!ops) {
                this.nameBox.setFocused(false);
            }
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        LandingPadTerminalBlockEntity be = this.menu.getTerminal();
        if (be != null && this.nameBox != null && !this.nameBox.isFocused()) {
            String cur = be.getPadName();
            if (!cur.equals(this.lastSyncedName)) {
                this.nameBox.setValue(cur);
                this.lastSyncedName = cur;
            }
        }
    }

    private void refreshInventoryUpgrades() {
        this.inventoryUpgrades.clear();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        Inventory inv = mc.player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (!st.isEmpty() && st.getItem() instanceof PlatformUpgradeItem upg) {
                this.inventoryUpgrades.add(new InventoryUpgradeEntry(i, st.copy(), upg.getFamily(), upg.getTier()));
            }
        }
        int maxScroll = Math.max(0, this.inventoryUpgrades.size() - UPG_INV_VISIBLE_ROWS);
        this.upgradeInvScroll = Mth.clamp(this.upgradeInvScroll, 0, maxScroll);
    }

    private void saveNameAndBlur() {
        String clean = ModularPadHost.sanitizePadName(this.nameBox.getValue());
        this.nameBox.setValue(clean);
        this.nameBox.setFocused(false);
        if (this.getFocused() == this.nameBox) {
            this.setFocused(null);
        }
        this.sendAction(LandingPadTerminalActionPayload.ACTION_SET_NAME, 0, clean);
        this.lastSyncedName = clean;
    }

    private void sendAction(int action, int value, String name) {
        ClientPlayNetworking.send(new LandingPadTerminalActionPayload(this.menu.getTerminalPos(), action, value, name));
    }

    private boolean mouseIn(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private String statusBadgeText(LandingPadTerminalBlockEntity be) {
        if (be == null) {
            return "UNFORMED";
        }
        if (be.isLaunchSequenceActive()) {
            return "LAUNCH";
        }
        if (be.isRocketDocked()) {
            return "DOCKED";
        }
        return be.isPadFormed() ? "READY" : "UNFORMED";
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            if (this.nameBox != null && this.nameBox.isFocused()) {
                this.saveNameAndBlur();
                return true;
            }
        }
        if (keyCode != GLFW.GLFW_KEY_ESCAPE && this.nameBox != null && this.nameBox.isFocused()) {
            return this.nameBox.keyPressed(keyCode, scanCode, modifiers) || true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.activeTab == TAB_UPGRADES
                && this.mouseIn(mouseX, mouseY, this.leftPos + UPG_INV_X, this.topPos + UPG_INV_Y, UPG_INV_W, UPG_INV_H)) {
            int maxScroll = Math.max(0, this.inventoryUpgrades.size() - UPG_INV_VISIBLE_ROWS);
            if (maxScroll > 0) {
                this.upgradeInvScroll = Mth.clamp(this.upgradeInvScroll + (scrollY < 0 ? 1 : -1), 0, maxScroll);
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            LandingPadTerminalBlockEntity be = this.menu.getTerminal();
            if (be == null) {
                return super.mouseClicked(mouseX, mouseY, button);
            }
            int x = this.leftPos;
            int y = this.topPos;

            // Top tab buttons
            if (this.mouseIn(mouseX, mouseY, x + 8, y + 18, 148, 15)) {
                this.activeTab = TAB_OPS;
                this.syncTabWidgets();
                return true;
            }
            if (this.mouseIn(mouseX, mouseY, x + 160, y + 18, 152, 15)) {
                this.activeTab = TAB_UPGRADES;
                this.syncTabWidgets();
                return true;
            }

            if (this.activeTab == TAB_OPS) {
                return this.handleOpsClick(mouseX, mouseY, x, y, be) || super.mouseClicked(mouseX, mouseY, button);
            }
            if (this.handleUpgradesClick(mouseX, mouseY, x, y, be)) {
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean handleOpsClick(double mouseX, double mouseY, int x, int y, LandingPadTerminalBlockEntity be) {
        if (this.mouseIn(mouseX, mouseY, x + 264, y + 42, 42, 12)) {
            this.saveNameAndBlur();
            return true;
        }
        if (!be.isPadFormed()) {
            PlatformSize[] sizes = PlatformSize.values();
            int idx = be.getPadSize().ordinal();
            if (this.mouseIn(mouseX, mouseY, x + 14, y + 75, 16, 15)) {
                this.sendAction(LandingPadTerminalActionPayload.ACTION_SET_SIZE, (idx - 1 + sizes.length) % sizes.length, "");
                return true;
            }
            if (this.mouseIn(mouseX, mouseY, x + 106, y + 75, 16, 15)) {
                this.sendAction(LandingPadTerminalActionPayload.ACTION_SET_SIZE, (idx + 1) % sizes.length, "");
                return true;
            }
        }
        if (this.mouseIn(mouseX, mouseY, x + 128, y + 75, 88, 15)) {
            if (be.isPadFormed()) {
                if (!be.isRocketDocked() && !be.isLaunchSequenceActive()) {
                    this.sendAction(LandingPadTerminalActionPayload.ACTION_DISASSEMBLE_PAD, 0, "");
                }
            } else {
                this.sendAction(LandingPadTerminalActionPayload.ACTION_FORM_PAD, 0, "");
            }
            return true;
        }
        if (be.isRocketDocked()) {
            if (be.isLaunchSequenceActive()) {
                if (this.mouseIn(mouseX, mouseY, x + 164, y + 164, 142, 16)) {
                    this.sendAction(LandingPadTerminalActionPayload.ACTION_ABORT_LAUNCH, 0, "");
                    return true;
                }
            } else {
                if (this.mouseIn(mouseX, mouseY, x + 14, y + 164, 70, 16)
                        && this.minecraft != null && this.minecraft.player != null && this.minecraft.player.isCreative()) {
                    this.sendAction(LandingPadTerminalActionPayload.ACTION_CREATIVE_FILL, 0, "");
                    return true;
                }
                if (this.mouseIn(mouseX, mouseY, x + 90, y + 164, 68, 16)) {
                    this.sendAction(LandingPadTerminalActionPayload.ACTION_INSPECT_CARGO, 0, "");
                    return true;
                }
                if (this.mouseIn(mouseX, mouseY, x + 164, y + 164, 142, 16)) {
                    this.sendAction(LandingPadTerminalActionPayload.ACTION_MANUAL_LAUNCH, 0, "");
                    return true;
                }
            }
        }
        return false;
    }

    private boolean handleUpgradesClick(double mouseX, double mouseY, int x, int y, LandingPadTerminalBlockEntity be) {
        this.refreshInventoryUpgrades();

        // 1. Inventory module list clicks
        int rowX = x + UPG_INV_X + 4;
        int rowW = UPG_INV_W - 8;
        int end = Math.min(this.inventoryUpgrades.size(), this.upgradeInvScroll + UPG_INV_VISIBLE_ROWS);
        for (int idx = this.upgradeInvScroll; idx < end; idx++) {
            int row = idx - this.upgradeInvScroll;
            int ry = y + UPG_INV_Y + 19 + row * UPG_INV_ROW_H;
            if (this.mouseIn(mouseX, mouseY, rowX, ry, rowW, UPG_INV_ROW_H - 2)) {
                InventoryUpgradeEntry entry = this.inventoryUpgrades.get(idx);
                int pref = this.selectedUpgradeSlot >= 0 ? (this.selectedUpgradeSlot + 1) : 0;
                int packed = (entry.invSlot() & 0xFFFF) | (pref << 16);
                this.sendAction(LandingPadTerminalActionPayload.ACTION_INSTALL_UPGRADE, packed, "");
                return true;
            }
        }

        // 2. Internal slots (2 active)
        int slotX = x + UPG_SLOTS_X + 4;
        int slotW = UPG_SLOTS_W - 8;
        for (int i = 0; i < LandingPadTerminalBlockEntity.MAX_UPGRADE_SLOTS; i++) {
            int sy = y + UPG_SLOTS_Y + 19 + i * (UPG_SLOT_ROW_H + 4);
            PlatformUpgradeSlotState slot = be.getUpgradeSlot(i);
            if (slot != null && !slot.isEmpty()) {
                int btnX = slotX + slotW - 26;
                int btnY = sy + 9;
                if (this.mouseIn(mouseX, mouseY, btnX, btnY, 24, 15)) {
                    this.sendAction(LandingPadTerminalActionPayload.ACTION_REMOVE_UPGRADE, i, "");
                    return true;
                }
            }
            if (this.mouseIn(mouseX, mouseY, slotX, sy, slotW, UPG_SLOT_ROW_H)) {
                this.selectedUpgradeSlot = (this.selectedUpgradeSlot == i) ? -1 : i;
                return true;
            }
        }
        return false;
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        String badge = this.statusBadgeText(this.menu.getTerminal());
        int bw = this.font.width(badge) + 8;
        int maxTitleW = Math.max(40, SCREEN_W - bw - 26);
        String clipped = this.font.plainSubstrByWidth(this.title.getString(), maxTitleW);
        graphics.drawString(this.font, clipped, 16, 5, GCGuiTheme.TEXT_PRIMARY, false);
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        float animSeconds = GCGuiAnimator.getCalmSeconds(this.minecraft != null ? this.minecraft.level : null, partialTick);
        LandingPadTerminalBlockEntity be = this.menu.getTerminal();

        boolean formed = be != null && be.isPadFormed();
        boolean docked = be != null && be.isRocketDocked();
        boolean launching = be != null && be.isLaunchSequenceActive();

        int statusCol = launching ? GCGuiTheme.AMBER_HOT : (docked ? GCGuiTheme.EMERALD : (formed ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED));
        GCGuiTheme.drawChassis(graphics, x, y, SCREEN_W, SCREEN_H);
        GCGuiTheme.drawStatusLed(graphics, x + 8, y + 6, statusCol, animSeconds);

        // Top-right status badge
        String badge = this.statusBadgeText(be);
        int bw = this.font.width(badge) + 8;
        graphics.fill(x + SCREEN_W - bw - 8, y + 3, x + SCREEN_W - 8, y + 14, 0xFF0D1520);
        GCGuiTheme.drawOutline(graphics, x + SCREEN_W - bw - 8, y + 3, bw, 11, statusCol);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(badge), x + SCREEN_W - bw / 2 - 8, y + 5, statusCol, 0.78F, 1, bw - 4);

        // Unified 2-Tab Bar
        this.drawTabBtn(graphics, x + 8, y + 18, 148, 15, Component.translatable("gui.galacticraft.terminal.tab.operations").getString(), this.activeTab == TAB_OPS, mouseX, mouseY);
        this.drawTabBtn(graphics, x + 160, y + 18, 152, 15, Component.translatable("gui.galacticraft.terminal.tab.upgrades").getString(), this.activeTab == TAB_UPGRADES, mouseX, mouseY);

        if (this.activeTab == TAB_OPS) {
            this.renderOperationsTab(graphics, x, y, mouseX, mouseY, be, formed, docked, launching);
        } else {
            this.renderUpgradesTab(graphics, x, y, mouseX, mouseY, be);
        }
    }

    private void renderOperationsTab(
            GuiGraphics graphics, int x, int y, int mouseX, int mouseY,
            LandingPadTerminalBlockEntity be, boolean formed, boolean docked, boolean launching
    ) {
        // Card 1: Name + OK
        GCGuiTheme.drawOledPanel(graphics, x + 8, y + 37, 304, 22, GCGuiTheme.OLED_BORDER, false);
        graphics.drawString(this.font, Component.translatable(Translations.Ui.LANDING_PAD_NAME), x + 14, y + 44, GCGuiTheme.CYAN, false);
        this.drawBtn(graphics, x + 264, y + 42, 42, 12, "OK", mouseX, mouseY, true, GCGuiTheme.EMERALD);

        // Card 2: Deck Size + Form/Disassemble + Freq Badge + Pad Beacon Sprite
        GCGuiTheme.drawOledPanel(graphics, x + 8, y + 63, 304, 38, formed ? GCGuiTheme.EMERALD : GCGuiTheme.OLED_BORDER, false);
        PlatformSize size = be != null ? be.getPadSize() : PlatformSize.SIZE_3X3;
        int deckSpan = size.padDeckWidth();
        this.drawBtn(graphics, x + 14, y + 75, 16, 15, "<", mouseX, mouseY, !formed, GCGuiTheme.CYAN);
        graphics.fill(x + 32, y + 75, x + 104, y + 90, 0xFF09111C);
        GCGuiTheme.drawOutline(graphics, x + 32, y + 75, 72, 15, 0xFF2A3E58);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("Deck " + deckSpan + "x" + deckSpan), x + 68, y + 79, GCGuiTheme.CYAN, 0.80F, 1, 66);
        this.drawBtn(graphics, x + 106, y + 75, 16, 15, ">", mouseX, mouseY, !formed, GCGuiTheme.CYAN);

        String formLbl = Component.translatable(formed ? Translations.Ui.LANDING_PAD_DISASSEMBLE : Translations.Ui.LANDING_PAD_FORM).getString();
        boolean canToggleForm = !formed || (!docked && !launching);
        this.drawBtn(graphics, x + 128, y + 75, 88, 15, formLbl, mouseX, mouseY, canToggleForm, formed ? GCGuiTheme.CORAL : GCGuiTheme.EMERALD);

        int freq = be != null ? be.getPadFrequency() : 0;
        String freqTxt = freq > 0 ? ("#" + freq) : "S/FREQ";
        graphics.fill(x + 220, y + 75, x + 264, y + 90, 0xFF09111C);
        GCGuiTheme.drawOutline(graphics, x + 220, y + 75, 44, 15, freq > 0 ? GCGuiTheme.CYAN : 0xFF334155);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(freqTxt), x + 242, y + 79, freq > 0 ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED, 0.74F, 1, 40);

        GCGuiTheme.drawBlendedSpriteScaled(graphics, GCGuiSprites.LANDING_PAD, x + 270, y + 67, 36, 30, 104, 74);

        // Card 3: Docked Rocket Telemetry, Forecast, Countdown & Action Buttons
        GCGuiTheme.drawOledPanel(graphics, x + 8, y + 105, 304, 83, launching ? GCGuiTheme.AMBER_HOT : (docked ? GCGuiTheme.EMERALD : GCGuiTheme.OLED_BORDER), true);

        if (be != null && docked) {
            int fuelPct = Math.round(be.getRocketFuelPercent());
            int cap = be.getRocketCargoSlotCapacity();
            int occ = SpatialRocketCargoHelper.countOccupiedCells(be.getRocketCargo(), cap);
            graphics.drawString(this.font, "COMBUSTÍVEL: " + fuelPct + "%", x + 14, y + 112, GCGuiTheme.AMBER_HOT, false);
            int fuelBarX = x + 132;
            int fuelBarW = 172;
            graphics.fill(fuelBarX, y + 113, fuelBarX + fuelBarW, y + 120, 0xFF101824);
            graphics.fill(fuelBarX, y + 113, fuelBarX + Math.round(fuelBarW * Mth.clamp(fuelPct / 100.0F, 0.0F, 1.0F)), y + 120, GCGuiTheme.AMBER_HOT);
            graphics.drawString(this.font, "CARGA: " + occ + " / " + cap + " slots  •  BEACON ATIVO", x + 14, y + 126, GCGuiTheme.CYAN, false);

            if (launching) {
                int ticksLeft = be.getLaunchCountdownTicks();
                float frac = Mth.clamp(1.0F - (float) ticksLeft / (float) LandingPadTerminalBlockEntity.LAUNCH_COUNTDOWN_TOTAL_TICKS, 0.0F, 1.0F);
                int barX = x + 14;
                int barY = y + 142;
                int barW = 292;
                graphics.fill(barX, barY, barX + barW, barY + 13, 0xFF1D140A);
                GCGuiTheme.drawOutline(graphics, barX, barY, barW, 13, GCGuiTheme.AMBER_HOT);
                int fillW = Math.round((barW - 2) * frac);
                if (fillW > 0) {
                    graphics.fill(barX + 1, barY + 1, barX + 1 + fillW, barY + 12, 0x99F5A623);
                }
                String cd = String.format(Locale.ROOT, "IGNIÇÃO T-%.1fs", ticksLeft / 20.0F);
                graphics.drawString(this.font, cd, barX + (barW - this.font.width(cd)) / 2, barY + 3, 0xFFFFFFFF, false);
            } else {
                String fc = be.getTelemetryForecastSummary();
                String sub = !fc.isEmpty() ? ("TELEMETRIA: " + fc) : "Pad de Pouso pronto · Clique DataPad no Terminal p/ parear";
                int subCol = be.getTelemetryForecastCategory() > 0 ? GCGuiTheme.AMBER_HOT : GCGuiTheme.TEXT_MUTED;
                graphics.drawString(this.font, this.font.plainSubstrByWidth(sub, 292), x + 14, y + 143, subCol, false);
            }
        } else {
            Component hint = Component.translatable(formed ? Translations.Ui.LANDING_PAD_WAITING : Translations.Ui.LANDING_PAD_UNFORMED_HINT);
            graphics.drawString(this.font, this.font.plainSubstrByWidth(hint.getString(), 292), x + 14, y + 116, 0xFF94A3B8, false);
            graphics.drawString(this.font, "Portas laterais automáticas · Clique c/ DataPad para parear", x + 14, y + 130, GCGuiTheme.CYAN, false);
            if (be != null && !be.getTelemetryForecastSummary().isEmpty()) {
                graphics.drawString(this.font, this.font.plainSubstrByWidth("CLIMA: " + be.getTelemetryForecastSummary(), 292), x + 14, y + 144,
                        be.getTelemetryForecastCategory() > 0 ? GCGuiTheme.AMBER_HOT : GCGuiTheme.EMERALD, false);
            }
        }

        boolean creative = this.minecraft != null && this.minecraft.player != null && this.minecraft.player.isCreative();
        this.drawBtn(graphics, x + 14, y + 164, 70, 16, "FUEL 100%", mouseX, mouseY, docked && creative && !launching, GCGuiTheme.CYAN);
        this.drawBtn(graphics, x + 90, y + 164, 68, 16, "CARGA", mouseX, mouseY, docked && !launching, GCGuiTheme.EMERALD);
        if (launching) {
            this.drawBtn(graphics, x + 164, y + 164, 142, 16, "ABORTAR", mouseX, mouseY, true, GCGuiTheme.CORAL);
        } else {
            boolean canLaunch = docked && be != null && !be.hasBlockingUpgradeConstruction();
            this.drawBtn(graphics, x + 164, y + 164, 142, 16, "DECOLAR", mouseX, mouseY, canLaunch, GCGuiTheme.AMBER_HOT);
        }

        this.renderOpsTooltips(mouseX, mouseY, size);
    }

    private void renderUpgradesTab(GuiGraphics graphics, int x, int y, int mouseX, int mouseY, LandingPadTerminalBlockEntity be) {
        this.refreshInventoryUpgrades();
        PlatformSize size = be != null ? be.getPadSize() : PlatformSize.SIZE_3X3;
        PlatformUpgradeTier maxTier = be != null ? be.getMaxAllowedUpgradeTier() : LandingPadTerminalBlockEntity.maxUpgradeTierForSize(size);
        String blockReason = be != null ? be.getUpgradeModificationBlockReason() : "Pad não formado";

        // 1. Left Column — Inventory Upgrade Modules
        int lx = x + UPG_INV_X;
        int ly = y + UPG_INV_Y;
        GCGuiTheme.drawOledPanel(graphics, lx, ly, UPG_INV_W, UPG_INV_H, GCGuiTheme.OLED_BORDER, false);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("MÓDULOS INV."), lx + 5, ly + 5, GCGuiTheme.CYAN, 0.78F, 0, UPG_INV_W - 10);
        graphics.fill(lx + 4, ly + 15, lx + UPG_INV_W - 4, ly + 16, 0xFF25374D);

        if (this.inventoryUpgrades.isEmpty()) {
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("Nenhum módulo"), lx + UPG_INV_W / 2, ly + 64, GCGuiTheme.TEXT_MUTED, 0.74F, 1, UPG_INV_W - 8);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("no inventário."), lx + UPG_INV_W / 2, ly + 74, GCGuiTheme.TEXT_MUTED, 0.74F, 1, UPG_INV_W - 8);
        } else {
            int rowX = lx + 4;
            int rowW = UPG_INV_W - 8;
            int end = Math.min(this.inventoryUpgrades.size(), this.upgradeInvScroll + UPG_INV_VISIBLE_ROWS);
            for (int idx = this.upgradeInvScroll; idx < end; idx++) {
                InventoryUpgradeEntry entry = this.inventoryUpgrades.get(idx);
                int row = idx - this.upgradeInvScroll;
                int ry = ly + 19 + row * UPG_INV_ROW_H;
                boolean hovered = this.mouseIn(mouseX, mouseY, rowX, ry, rowW, UPG_INV_ROW_H - 2);
                boolean familyOk = LandingPadTerminalBlockEntity.isUpgradeFamilyAllowed(entry.family());
                boolean tierOk = entry.tier().level() <= maxTier.level();
                boolean dupFamily = false;
                if (be != null) {
                    for (int s = 0; s < be.getUpgradeSlotCount(); s++) {
                        PlatformUpgradeSlotState st = be.getUpgradeSlot(s);
                        if (st != null && !st.isEmpty() && st.family() == entry.family()) {
                            dupFamily = true;
                            break;
                        }
                    }
                }
                boolean canInstall = familyOk && tierOk && !dupFamily && blockReason == null;
                graphics.fill(rowX, ry, rowX + rowW, ry + UPG_INV_ROW_H - 2, hovered ? 0xFF1E2D42 : 0xFF0A111B);
                GCGuiTheme.drawOutline(graphics, rowX, ry, rowW, UPG_INV_ROW_H - 2, canInstall ? (hovered ? GCGuiTheme.CYAN : 0xFF28435C) : 0xFF42282B);

                graphics.renderItem(entry.stack(), rowX + 2, ry + 5);
                GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(shortFamilyName(entry.family())), rowX + 20, ry + 4, GCGuiTheme.TEXT_PRIMARY, 0.72F, 0, rowW - 42);
                GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(entry.tier().displayLabel()), rowX + rowW - 3, ry + 4, tierOk ? GCGuiTheme.AMBER_HOT : GCGuiTheme.CORAL, 0.70F, 2, 24);

                String sub;
                int subCol;
                if (!familyOk) {
                    sub = "Incompatível";
                    subCol = GCGuiTheme.CORAL;
                } else if (!tierOk) {
                    sub = "Teto " + maxTier.displayLabel();
                    subCol = GCGuiTheme.CORAL;
                } else if (dupFamily) {
                    sub = "Já instalado";
                    subCol = GCGuiTheme.AMBER_HOT;
                } else if (blockReason != null) {
                    sub = "Interlock";
                    subCol = GCGuiTheme.CORAL;
                } else {
                    sub = "Instalar · " + (entry.tier().baseConstructionTicks() / 20) + "s";
                    subCol = GCGuiTheme.EMERALD;
                }
                GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(sub), rowX + 20, ry + 15, subCol, 0.68F, 0, rowW - 22);
            }
        }
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("Clique p/ instalar"), lx + 5, ly + UPG_INV_H - 11, GCGuiTheme.TEXT_MUTED, 0.66F, 0, UPG_INV_W - 10);

        // 2. Center Column — 2 Internal Slots
        int cx = x + UPG_SLOTS_X;
        int cy = y + UPG_SLOTS_Y;
        GCGuiTheme.drawOledPanel(graphics, cx, cy, UPG_SLOTS_W, UPG_SLOTS_H, GCGuiTheme.OLED_BORDER, false);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("SLOTS (2 ATIVOS)"), cx + 5, cy + 5, GCGuiTheme.CYAN, 0.78F, 0, UPG_SLOTS_W - 10);
        graphics.fill(cx + 4, cy + 15, cx + UPG_SLOTS_W - 4, cy + 16, 0xFF25374D);

        int slotX = cx + 4;
        int slotW = UPG_SLOTS_W - 8;
        for (int i = 0; i < LandingPadTerminalBlockEntity.MAX_UPGRADE_SLOTS; i++) {
            int sy = cy + 19 + i * (UPG_SLOT_ROW_H + 4);
            PlatformUpgradeSlotState slot = be != null ? be.getUpgradeSlot(i) : null;
            boolean empty = slot == null || slot.isEmpty();
            boolean selected = this.selectedUpgradeSlot == i;
            boolean hovered = this.mouseIn(mouseX, mouseY, slotX, sy, slotW, UPG_SLOT_ROW_H);
            graphics.fill(slotX, sy, slotX + slotW, sy + UPG_SLOT_ROW_H, selected ? 0xFF19283D : 0xFF0A111B);
            GCGuiTheme.drawOutline(graphics, slotX, sy, slotW, UPG_SLOT_ROW_H, selected ? GCGuiTheme.CYAN : (hovered ? 0xFF476485 : 0xFF25374D));

            int ledCol = empty ? 0xFF475569 : (slot.isOperational() ? GCGuiTheme.EMERALD : (slot.workState() == PlatformUpgradeSlotState.WorkState.INSTALLING ? GCGuiTheme.CYAN : GCGuiTheme.AMBER_HOT));
            graphics.fill(slotX + 1, sy + 1, slotX + 4, sy + UPG_SLOT_ROW_H - 1, ledCol);

            if (empty) {
                GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("#" + (i + 1) + " Slot Vazio"), slotX + 7, sy + 7, GCGuiTheme.TEXT_MUTED, 0.74F, 0, slotW - 10);
                GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(selected ? "Selecionado" : ("Máx " + maxTier.displayLabel())), slotX + 7, sy + 18, selected ? GCGuiTheme.CYAN : 0xFF5D7288, 0.68F, 0, slotW - 10);
            } else {
                ItemStack icon = new ItemStack(GCItems.getPlatformUpgradeItem(slot.family(), slot.tier()));
                graphics.renderItem(icon, slotX + 5, sy + 9);
                String lbl = shortFamilyName(slot.family()) + " " + slot.tier().displayLabel();
                GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(lbl), slotX + 23, sy + 5, GCGuiTheme.TEXT_PRIMARY, 0.70F, 0, slotW - 50);

                if (slot.isWorkInProgress()) {
                    float frac = slot.workFraction();
                    int remSec = Math.max(0, (slot.workTotalTicks() - slot.workProgressTicks() + 19) / 20);
                    String verb = slot.workState() == PlatformUpgradeSlotState.WorkState.INSTALLING ? "Obra " : "Rem. ";
                    GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(verb + Math.round(frac * 100.0F) + "% " + remSec + "s"), slotX + 23, sy + 15, ledCol, 0.66F, 0, slotW - 50);
                    int barW = slotW - 52;
                    graphics.fill(slotX + 23, sy + 26, slotX + 23 + barW, sy + 29, 0xFF1E293B);
                    graphics.fill(slotX + 23, sy + 26, slotX + 23 + Math.max(2, Math.round(barW * frac)), sy + 29, ledCol);
                } else {
                    GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("Operacional"), slotX + 23, sy + 16, GCGuiTheme.EMERALD, 0.68F, 0, slotW - 50);
                }

                int btnX = slotX + slotW - 26;
                int btnY = sy + 9;
                boolean btnHov = this.mouseIn(mouseX, mouseY, btnX, btnY, 24, 15);
                graphics.fill(btnX, btnY, btnX + 24, btnY + 15, btnHov ? 0xFF5A242B : 0xFF331B20);
                GCGuiTheme.drawOutline(graphics, btnX, btnY, 24, 15, btnHov ? GCGuiTheme.CORAL : 0xFF6B323A);
                GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(slot.isWorkInProgress() ? "X" : "Rem"), btnX + 12, btnY + 4, 0xFFFFFFFF, 0.70F, 1, 20);
            }
        }

        // Allowed families legend box
        int infoY = cy + 97;
        graphics.fill(slotX, infoY, slotX + slotW, infoY + 38, 0xFF09101A);
        GCGuiTheme.drawOutline(graphics, slotX, infoY, slotW, 38, 0xFF1F3047);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("ACEITA NESTE PAD:"), slotX + 4, infoY + 4, GCGuiTheme.CYAN, 0.66F, 0, slotW - 8);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("• Propelente & Crio"), slotX + 4, infoY + 13, GCGuiTheme.TEXT_PRIMARY, 0.64F, 0, slotW - 8);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("• Telemetria & Cmd"), slotX + 4, infoY + 21, GCGuiTheme.TEXT_PRIMARY, 0.64F, 0, slotW - 8);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("• Segurança & Defesa"), slotX + 4, infoY + 29, GCGuiTheme.TEXT_PRIMARY, 0.64F, 0, slotW - 8);

        // 3. Right Column — Diagnostics & 4 Lateral I/O Ports
        int rx = x + UPG_DIAG_X;
        int ry = y + UPG_DIAG_Y;
        GCGuiTheme.drawOledPanel(graphics, rx, ry, UPG_DIAG_W, UPG_DIAG_H, GCGuiTheme.OLED_BORDER, false);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("DIAGNÓSTICO"), rx + 5, ry + 5, GCGuiTheme.CYAN, 0.78F, 0, UPG_DIAG_W - 10);
        graphics.fill(rx + 4, ry + 15, rx + UPG_DIAG_W - 4, ry + 16, 0xFF25374D);

        int dy = ry + 19;
        int freq = be != null ? be.getPadFrequency() : 0;
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("Porte: " + size.getSerializedName()), rx + 5, dy, GCGuiTheme.TEXT_PRIMARY, 0.70F, 0, UPG_DIAG_W - 10);
        dy += 9;
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("Teto: " + maxTier.displayLabel() + (freq > 0 ? (" #" + freq) : "")), rx + 5, dy, GCGuiTheme.AMBER_HOT, 0.70F, 0, UPG_DIAG_W - 10);
        dy += 11;

        boolean fuelBlock = be != null && be.isRocketDocked() && be.getRocketFuelPercent() > 0.0F;
        boolean workBlock = be != null && be.hasBlockingUpgradeConstruction();
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(fuelBlock ? "Fuel: TRAVA" : "Fuel: OK"), rx + 5, dy, fuelBlock ? GCGuiTheme.CORAL : GCGuiTheme.EMERALD, 0.68F, 0, UPG_DIAG_W - 10);
        dy += 9;
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(workBlock ? "T-0: OBRA!" : "T-0: LIVRE"), rx + 5, dy, workBlock ? GCGuiTheme.AMBER_HOT : GCGuiTheme.EMERALD, 0.68F, 0, UPG_DIAG_W - 10);
        dy += 11;

        PlatformUpgradeTier telTier = be != null ? be.getOperationalUpgradeTier(PlatformUpgradeFamily.TELEMETRY) : null;
        String telTxt = telTier == null ? "Link: Sem Mod." : (telTier == PlatformUpgradeTier.MK1 ? "Link: 512b" : (telTier == PlatformUpgradeTier.MK2 ? "Link: Dim." : "Link: Interpl."));
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(telTxt), rx + 5, dy, telTier != null ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED, 0.68F, 0, UPG_DIAG_W - 10);
        dy += 9;
        int flow = be != null ? be.getFuelTransferMultiplier() : 1;
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("Vazão Fuel: " + flow + "x"), rx + 5, dy, GCGuiTheme.TEXT_PRIMARY, 0.68F, 0, UPG_DIAG_W - 10);
        dy += 11;

        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("PORTAS I/O"), rx + 5, dy, GCGuiTheme.CYAN, 0.68F, 0, UPG_DIAG_W - 10);
        dy += 9;
        this.drawIoLegend(graphics, rx + 5, dy, PlatformIoPortType.WATER, "Azul: Água");
        dy += 9;
        this.drawIoLegend(graphics, rx + 5, dy, PlatformIoPortType.PROPELLANT, "Lar.: Fuel/O2");
        dy += 9;
        this.drawIoLegend(graphics, rx + 5, dy, PlatformIoPortType.ENERGY, "Amar.: TRE");
        dy += 9;
        this.drawIoLegend(graphics, rx + 5, dy, PlatformIoPortType.CARGO, "Verde: Carga");
        dy += 11;

        if (be != null && !be.getTelemetryForecastSummary().isEmpty()) {
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(be.getTelemetryForecastSummary()), rx + 5, dy,
                    be.getTelemetryForecastCategory() > 0 ? GCGuiTheme.AMBER_HOT : GCGuiTheme.EMERALD, 0.64F, 0, UPG_DIAG_W - 10);
        }
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("0 inputs Term."), rx + 5, ry + UPG_DIAG_H - 11, GCGuiTheme.TEXT_MUTED, 0.64F, 0, UPG_DIAG_W - 10);
    }

    private void drawIoLegend(GuiGraphics g, int x, int y, PlatformIoPortType type, String label) {
        g.fill(x, y + 1, x + 5, y + 6, type.argbColor());
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(label), x + 8, y, GCGuiTheme.TEXT_PRIMARY, 0.66F, 0, UPG_DIAG_W - 16);
    }

    private void renderOpsTooltips(int mouseX, int mouseY, PlatformSize size) {
        int x = this.leftPos;
        int y = this.topPos;
        int deckSpan = size.padDeckWidth();
        if (this.mouseIn(mouseX, mouseY, x + 14, y + 75, 108, 15)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Tamanho do Deck: " + deckSpan + "x" + deckSpan + " blocos").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Teto de Upgrade: " + LandingPadTerminalBlockEntity.maxUpgradeTierForSize(size).displayLabel()).withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (this.mouseIn(mouseX, mouseY, x + 220, y + 75, 44, 15)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Frequência de Pareamento").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Clique no Terminal com o Aerospace DataPad para parear no Flight Ops").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        }
    }

    private void drawTabBtn(GuiGraphics g, int x, int y, int w, int h, String lbl, boolean active, int mx, int my) {
        boolean hov = this.mouseIn(mx, my, x, y, w, h);
        g.fill(x, y, x + w, y + h, active ? 0xFF15273D : (hov ? 0xFF111D2D : 0xFF0A111B));
        GCGuiTheme.drawOutline(g, x, y, w, h, active ? GCGuiTheme.CYAN : (hov ? 0xFF476485 : 0xFF25374D));
        if (active) {
            g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, GCGuiTheme.CYAN);
        }
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(lbl), x + w / 2, y + 4,
                active ? 0xFFFFFFFF : (hov ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED), 0.74F, 1, w - 8);
    }

    private void drawBtn(GuiGraphics g, int x, int y, int w, int h, String lbl, int mx, int my, boolean enabled, int accent) {
        boolean hov = enabled && this.mouseIn(mx, my, x, y, w, h);
        GCGuiTheme.drawAerospaceButton(g, x, y, w, h, hov, enabled, enabled ? accent : 0xFF283545);
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(lbl), x + w / 2, y + (h - 6) / 2,
                enabled ? (hov ? 0xFFFFFFFF : accent) : 0xFF475569, 0.76F, 1, w - 6);
    }

    private static String shortFamilyName(PlatformUpgradeFamily family) {
        return switch (family) {
            case ASSEMBLY -> "Montagem";
            case PROPELLANT -> "Propelente";
            case SAFETY -> "Segurança";
            case MAINTENANCE -> "Manutenção";
            case TELEMETRY -> "Telemetria";
            case POWER_LOGISTICS -> "Energia";
        };
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
