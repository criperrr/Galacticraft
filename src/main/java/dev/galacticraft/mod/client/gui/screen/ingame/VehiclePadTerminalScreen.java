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
import dev.galacticraft.api.platform.PlatformUpgradeFamily;
import dev.galacticraft.api.platform.PlatformUpgradeTier;
import dev.galacticraft.mod.client.gui.theme.GCGuiAnimator;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.entity.ModularPadHost;
import dev.galacticraft.mod.content.block.entity.VehiclePadTerminalBlockEntity;
import dev.galacticraft.mod.content.block.platform.PlatformUpgradeSlotState;
import dev.galacticraft.mod.content.block.platform.VehiclePadSize;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.content.item.PlatformUpgradeItem;
import dev.galacticraft.mod.network.c2s.VehiclePadTerminalActionPayload;
import dev.galacticraft.mod.screen.VehiclePadTerminalMenu;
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
 * Unified V4 Aerospace HUD ({@code 320x196}) for {@code VEHICLE_PAD_TERMINAL} with 2 tabs:
 * <ul>
 *   <li><b>SERVIÇO:</b> Name, pad size ({@code 3x3}/{@code 5x5}), formation, frequency badge, TRE buffer bar, docked vehicle battery/integrity/cargo &amp; live service indicators.</li>
 *   <li><b>UPGRADES &amp; DIAGNÓSTICO:</b> Unified 3-column module installer, 2 internal upgrade slots ({@code POWER_LOGISTICS}/{@code MAINTENANCE}, hard-capped at {@code Mk II}),
 *       timed construction bars, throughput diagnostics, and Yellow/Green lateral perimeter I/O port legend.</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public class VehiclePadTerminalScreen extends AbstractContainerScreen<VehiclePadTerminalMenu> {
    private static final int SCREEN_W = 320;
    private static final int SCREEN_H = 196;

    private static final int TAB_SERVICE = 0;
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
    private int activeTab = TAB_SERVICE;
    private int selectedUpgradeSlot = -1;
    private int upgradeInvScroll = 0;
    private final List<InventoryUpgradeEntry> inventoryUpgrades = new ArrayList<>();

    public VehiclePadTerminalScreen(VehiclePadTerminalMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = SCREEN_W;
        this.imageHeight = SCREEN_H;
    }

    @Override
    protected void init() {
        super.init();
        VehiclePadTerminalBlockEntity be = this.menu.getTerminal();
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
            boolean svc = this.activeTab == TAB_SERVICE;
            this.nameBox.setVisible(svc);
            this.nameBox.active = svc;
            if (!svc) {
                this.nameBox.setFocused(false);
            }
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        VehiclePadTerminalBlockEntity be = this.menu.getTerminal();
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
        this.sendAction(VehiclePadTerminalActionPayload.ACTION_SET_NAME, 0, clean);
        this.lastSyncedName = clean;
    }

    private void sendAction(int action, int value, String name) {
        ClientPlayNetworking.send(new VehiclePadTerminalActionPayload(this.menu.getTerminalPos(), action, value, name));
    }

    private boolean mouseIn(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private String statusBadgeText(VehiclePadTerminalBlockEntity be) {
        if (be == null || !be.isPadFormed()) {
            return "UNFORMED";
        }
        if (be.isChargingActive() || be.isRepairingActive() || be.isUnloadingActive()) {
            return "SERVICING";
        }
        return be.isVehicleDocked() ? "DOCKED" : "READY";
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
            VehiclePadTerminalBlockEntity be = this.menu.getTerminal();
            if (be == null) {
                return super.mouseClicked(mouseX, mouseY, button);
            }
            int x = this.leftPos;
            int y = this.topPos;

            if (this.mouseIn(mouseX, mouseY, x + 8, y + 18, 148, 15)) {
                this.activeTab = TAB_SERVICE;
                this.syncTabWidgets();
                return true;
            }
            if (this.mouseIn(mouseX, mouseY, x + 160, y + 18, 152, 15)) {
                this.activeTab = TAB_UPGRADES;
                this.syncTabWidgets();
                return true;
            }

            if (this.activeTab == TAB_SERVICE) {
                return this.handleServiceClick(mouseX, mouseY, x, y, be) || super.mouseClicked(mouseX, mouseY, button);
            }
            if (this.handleUpgradesClick(mouseX, mouseY, x, y, be)) {
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean handleServiceClick(double mouseX, double mouseY, int x, int y, VehiclePadTerminalBlockEntity be) {
        if (this.mouseIn(mouseX, mouseY, x + 264, y + 42, 42, 12)) {
            this.saveNameAndBlur();
            return true;
        }
        if (!be.isPadFormed()) {
            VehiclePadSize[] sizes = VehiclePadSize.values();
            int idx = be.getPadSize().ordinal();
            if (this.mouseIn(mouseX, mouseY, x + 14, y + 73, 16, 15)) {
                this.sendAction(VehiclePadTerminalActionPayload.ACTION_SET_SIZE, (idx - 1 + sizes.length) % sizes.length, "");
                return true;
            }
            if (this.mouseIn(mouseX, mouseY, x + 106, y + 73, 16, 15)) {
                this.sendAction(VehiclePadTerminalActionPayload.ACTION_SET_SIZE, (idx + 1) % sizes.length, "");
                return true;
            }
        }
        if (this.mouseIn(mouseX, mouseY, x + 128, y + 73, 96, 15)) {
            this.sendAction(be.isPadFormed()
                    ? VehiclePadTerminalActionPayload.ACTION_DISASSEMBLE_PAD
                    : VehiclePadTerminalActionPayload.ACTION_FORM_PAD, 0, "");
            return true;
        }
        return false;
    }

    private boolean handleUpgradesClick(double mouseX, double mouseY, int x, int y, VehiclePadTerminalBlockEntity be) {
        this.refreshInventoryUpgrades();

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
                this.sendAction(VehiclePadTerminalActionPayload.ACTION_INSTALL_UPGRADE, packed, "");
                return true;
            }
        }

        int slotX = x + UPG_SLOTS_X + 4;
        int slotW = UPG_SLOTS_W - 8;
        for (int i = 0; i < VehiclePadTerminalBlockEntity.MAX_UPGRADE_SLOTS; i++) {
            int sy = y + UPG_SLOTS_Y + 19 + i * (UPG_SLOT_ROW_H + 4);
            PlatformUpgradeSlotState slot = be.getUpgradeSlot(i);
            if (slot != null && !slot.isEmpty()) {
                int btnX = slotX + slotW - 26;
                int btnY = sy + 9;
                if (this.mouseIn(mouseX, mouseY, btnX, btnY, 24, 15)) {
                    this.sendAction(VehiclePadTerminalActionPayload.ACTION_REMOVE_UPGRADE, i, "");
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
        VehiclePadTerminalBlockEntity be = this.menu.getTerminal();

        boolean formed = be != null && be.isPadFormed();
        boolean docked = be != null && be.isVehicleDocked();
        boolean servicing = be != null && (be.isChargingActive() || be.isRepairingActive() || be.isUnloadingActive());

        int statusCol = servicing ? GCGuiTheme.AMBER_HOT : (docked ? GCGuiTheme.EMERALD : (formed ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED));
        GCGuiTheme.drawChassis(graphics, x, y, SCREEN_W, SCREEN_H);
        GCGuiTheme.drawStatusLed(graphics, x + 8, y + 6, statusCol, animSeconds);

        String badge = this.statusBadgeText(be);
        int bw = this.font.width(badge) + 8;
        graphics.fill(x + SCREEN_W - bw - 8, y + 3, x + SCREEN_W - 8, y + 14, 0xFF0D1520);
        GCGuiTheme.drawOutline(graphics, x + SCREEN_W - bw - 8, y + 3, bw, 11, statusCol);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(badge), x + SCREEN_W - bw / 2 - 8, y + 5, statusCol, 0.78F, 1, bw - 4);

        // Unified 2-Tab Bar
        this.drawTabBtn(graphics, x + 8, y + 18, 148, 15, Component.translatable("gui.galacticraft.terminal.tab.service").getString(), this.activeTab == TAB_SERVICE, mouseX, mouseY);
        this.drawTabBtn(graphics, x + 160, y + 18, 152, 15, Component.translatable("gui.galacticraft.terminal.tab.upgrades").getString(), this.activeTab == TAB_UPGRADES, mouseX, mouseY);

        if (this.activeTab == TAB_SERVICE) {
            this.renderServiceTab(graphics, x, y, mouseX, mouseY, be, formed, docked, servicing);
        } else {
            this.renderUpgradesTab(graphics, x, y, mouseX, mouseY, be);
        }
    }

    private void renderServiceTab(
            GuiGraphics graphics, int x, int y, int mouseX, int mouseY,
            VehiclePadTerminalBlockEntity be, boolean formed, boolean docked, boolean servicing
    ) {
        // Card 1: Name + OK
        GCGuiTheme.drawOledPanel(graphics, x + 8, y + 37, 304, 22, GCGuiTheme.OLED_BORDER, false);
        graphics.drawString(this.font, Component.translatable(Translations.Ui.LANDING_PAD_NAME), x + 14, y + 44, GCGuiTheme.CYAN, false);
        this.drawBtn(graphics, x + 264, y + 42, 42, 12, "OK", mouseX, mouseY, true, GCGuiTheme.EMERALD);

        // Card 2: Size + Form/Disassemble + Freq Badge
        GCGuiTheme.drawOledPanel(graphics, x + 8, y + 63, 304, 36, formed ? GCGuiTheme.EMERALD : GCGuiTheme.OLED_BORDER, false);
        VehiclePadSize size = be != null ? be.getPadSize() : VehiclePadSize.SIZE_3X3;
        this.drawBtn(graphics, x + 14, y + 73, 16, 15, "<", mouseX, mouseY, !formed, GCGuiTheme.CYAN);
        graphics.fill(x + 32, y + 73, x + 104, y + 88, 0xFF09111C);
        GCGuiTheme.drawOutline(graphics, x + 32, y + 73, 72, 15, 0xFF2A3E58);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("Pad " + size.getSerializedName()), x + 68, y + 77, GCGuiTheme.CYAN, 0.80F, 1, 66);
        this.drawBtn(graphics, x + 106, y + 73, 16, 15, ">", mouseX, mouseY, !formed, GCGuiTheme.CYAN);

        String formLbl = Component.translatable(formed ? Translations.Ui.LANDING_PAD_DISASSEMBLE : Translations.Ui.LANDING_PAD_FORM).getString();
        this.drawBtn(graphics, x + 128, y + 73, 96, 15, formLbl, mouseX, mouseY, true, formed ? GCGuiTheme.CORAL : GCGuiTheme.EMERALD);

        int freq = be != null ? be.getPadFrequency() : 0;
        graphics.fill(x + 230, y + 73, x + 306, y + 88, 0xFF09111C);
        GCGuiTheme.drawOutline(graphics, x + 230, y + 73, 76, 15, GCGuiTheme.CYAN);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("Freq #" + freq), x + 268, y + 77, GCGuiTheme.CYAN, 0.76F, 1, 70);

        // Card 3: TRE Buffer, Vehicle Telemetry & 3 Live Service Pills
        GCGuiTheme.drawOledPanel(graphics, x + 8, y + 103, 304, 85, servicing ? GCGuiTheme.AMBER_HOT : (docked ? GCGuiTheme.EMERALD : GCGuiTheme.OLED_BORDER), true);

        long treAmt = be != null ? be.getEnergyBufferGj() : 0L;
        long treCap = be != null ? be.getEnergyCapacityGj() : VehiclePadTerminalBlockEntity.BASE_ENERGY_CAPACITY_GJ;
        float treFrac = treCap > 0L ? Mth.clamp((float) treAmt / (float) treCap, 0.0F, 1.0F) : 0.0F;
        graphics.fill(x + 14, y + 110, x + 306, y + 122, 0xFF101824);
        GCGuiTheme.drawOutline(graphics, x + 14, y + 110, 292, 12, 0xFF334155);
        int fillW = Math.round(290 * treFrac);
        if (fillW > 0) {
            graphics.fill(x + 15, y + 111, x + 15 + fillW, y + 121, 0xFFF5D020);
        }
        String treLabel = String.format(Locale.ROOT, "TRE %d / %d GJ", treAmt, treCap);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(treLabel), x + 160, y + 113, 0xFFFFFFFF, 0.74F, 1, 280);

        if (be != null && docked) {
            int batPct = be.getDockedVehicleEnergyCap() > 0L
                    ? Math.round((float) be.getDockedVehicleEnergy() * 100.0F / (float) be.getDockedVehicleEnergyCap())
                    : 0;
            int intPct = Math.round(be.getDockedVehicleMinIntegrity());
            graphics.drawString(this.font, this.font.plainSubstrByWidth("VEÍCULO: " + be.getDockedVehicleName(), 292), x + 14, y + 128, GCGuiTheme.CYAN, false);
            graphics.drawString(this.font, "BATERIA: " + batPct + "%   •   INTEGRIDADE: " + intPct + "%", x + 14, y + 140,
                    intPct < 100 ? GCGuiTheme.AMBER_HOT : GCGuiTheme.EMERALD, false);
            graphics.drawString(this.font, "CARGA PAD: " + be.countCargoBufferItems() + " itens (porta lateral verde)", x + 14, y + 152, GCGuiTheme.TEXT_MUTED, false);
        } else {
            String hint = formed ? "Estacione um Veículo / Astro Miner no pad para recarga e reparo" : "Forme o pad (3x3 ou 5x5) para iniciar serviço";
            graphics.drawString(this.font, this.font.plainSubstrByWidth(hint, 292), x + 14, y + 130, 0xFF94A3B8, false);
            graphics.drawString(this.font, "Portas: Amarela=TRE · Verde=Carga · DataPad pareia por Freq", x + 14, y + 145, GCGuiTheme.CYAN, false);
        }

        this.drawStatusPill(graphics, x + 14, y + 166, 94, 15, "CARGA TRE", be != null && be.isChargingActive(), 0xFFF5D020);
        this.drawStatusPill(graphics, x + 113, y + 166, 94, 15, "REPARO 100%", be != null && be.isRepairingActive(), GCGuiTheme.EMERALD);
        this.drawStatusPill(graphics, x + 212, y + 166, 94, 15, "DESCARGA", be != null && be.isUnloadingActive(), GCGuiTheme.CYAN);

        this.renderServiceTooltips(mouseX, mouseY, size);
    }

    private void renderUpgradesTab(GuiGraphics graphics, int x, int y, int mouseX, int mouseY, VehiclePadTerminalBlockEntity be) {
        this.refreshInventoryUpgrades();
        VehiclePadSize size = be != null ? be.getPadSize() : VehiclePadSize.SIZE_3X3;
        PlatformUpgradeTier maxTier = be != null ? be.getMaxAllowedUpgradeTier() : size.maxUpgradeTier();
        boolean formed = be != null && be.isPadFormed();

        // 1. Left Column — Inventory Modules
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
                boolean familyOk = VehiclePadTerminalBlockEntity.isUpgradeFamilyAllowed(entry.family());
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
                boolean canInstall = formed && familyOk && tierOk && !dupFamily;
                graphics.fill(rowX, ry, rowX + rowW, ry + UPG_INV_ROW_H - 2, hovered ? 0xFF1E2D42 : 0xFF0A111B);
                GCGuiTheme.drawOutline(graphics, rowX, ry, rowW, UPG_INV_ROW_H - 2, canInstall ? (hovered ? GCGuiTheme.CYAN : 0xFF28435C) : 0xFF42282B);

                graphics.renderItem(entry.stack(), rowX + 2, ry + 5);
                GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(shortFamilyName(entry.family())), rowX + 20, ry + 4, GCGuiTheme.TEXT_PRIMARY, 0.72F, 0, rowW - 42);
                GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(entry.tier().displayLabel()), rowX + rowW - 3, ry + 4, tierOk ? GCGuiTheme.AMBER_HOT : GCGuiTheme.CORAL, 0.70F, 2, 24);

                String sub;
                int subCol;
                if (!formed) {
                    sub = "Forme o pad";
                    subCol = GCGuiTheme.CORAL;
                } else if (!familyOk) {
                    sub = "Incompatível";
                    subCol = GCGuiTheme.CORAL;
                } else if (!tierOk) {
                    sub = "Teto " + maxTier.displayLabel();
                    subCol = GCGuiTheme.CORAL;
                } else if (dupFamily) {
                    sub = "Já instalado";
                    subCol = GCGuiTheme.AMBER_HOT;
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
        for (int i = 0; i < VehiclePadTerminalBlockEntity.MAX_UPGRADE_SLOTS; i++) {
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

        int infoY = cy + 97;
        graphics.fill(slotX, infoY, slotX + slotW, infoY + 38, 0xFF09101A);
        GCGuiTheme.drawOutline(graphics, slotX, infoY, slotW, 38, 0xFF1F3047);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("ACEITA (TETO MK II):"), slotX + 4, infoY + 4, GCGuiTheme.CYAN, 0.64F, 0, slotW - 8);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("• Energia TRE & Log."), slotX + 4, infoY + 14, GCGuiTheme.TEXT_PRIMARY, 0.64F, 0, slotW - 8);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("• Manutenção & GSE"), slotX + 4, infoY + 24, GCGuiTheme.TEXT_PRIMARY, 0.64F, 0, slotW - 8);

        // 3. Right Column — Diagnostics & Throughput
        int rx = x + UPG_DIAG_X;
        int ry = y + UPG_DIAG_Y;
        GCGuiTheme.drawOledPanel(graphics, rx, ry, UPG_DIAG_W, UPG_DIAG_H, GCGuiTheme.OLED_BORDER, false);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("DIAGNÓSTICO"), rx + 5, ry + 5, GCGuiTheme.CYAN, 0.78F, 0, UPG_DIAG_W - 10);
        graphics.fill(rx + 4, ry + 15, rx + UPG_DIAG_W - 4, ry + 16, 0xFF25374D);

        int dy = ry + 19;
        int freq = be != null ? be.getPadFrequency() : 0;
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("Pad: " + size.getSerializedName() + " #" + freq), rx + 5, dy, GCGuiTheme.TEXT_PRIMARY, 0.68F, 0, UPG_DIAG_W - 10);
        dy += 9;
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("Teto: " + maxTier.displayLabel() + " (global II)"), rx + 5, dy, GCGuiTheme.AMBER_HOT, 0.66F, 0, UPG_DIAG_W - 10);
        dy += 12;

        long treRate = be != null ? be.getEnergyTransferRatePerTick() : VehiclePadTerminalBlockEntity.BASE_ENERGY_TRANSFER_PER_TICK;
        float repRate = be != null ? be.getRepairIntegrityPerTick() : VehiclePadTerminalBlockEntity.BASE_REPAIR_INTEGRITY_PER_TICK;
        int batch = be != null ? be.getCargoUnloadBatchSize() : VehiclePadTerminalBlockEntity.BASE_CARGO_UNLOAD_BATCH;
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("Carga: " + treRate + " GJ/t"), rx + 5, dy, 0xFFF5D020, 0.68F, 0, UPG_DIAG_W - 10);
        dy += 9;
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(String.format(Locale.ROOT, "Reparo: %.2f%%/t", repRate)), rx + 5, dy, GCGuiTheme.EMERALD, 0.68F, 0, UPG_DIAG_W - 10);
        dy += 9;
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("Desc.: " + batch + " it/ciclo"), rx + 5, dy, GCGuiTheme.CYAN, 0.68F, 0, UPG_DIAG_W - 10);
        dy += 11;

        int telTier = be != null ? be.getTelemetryTierForFlightOps() : 0;
        String linkTxt = telTier >= 2 ? "Link: Dim. (Mk II)" : (telTier == 1 ? "Link: 512b (Mk I)" : "Link: Offline");
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(linkTxt), rx + 5, dy, telTier > 0 ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED, 0.66F, 0, UPG_DIAG_W - 10);
        dy += 12;

        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("PORTAS I/O"), rx + 5, dy, GCGuiTheme.CYAN, 0.68F, 0, UPG_DIAG_W - 10);
        dy += 10;
        this.drawIoLegend(graphics, rx + 5, dy, PlatformIoPortType.ENERGY, "Amar.: TRE");
        dy += 10;
        this.drawIoLegend(graphics, rx + 5, dy, PlatformIoPortType.CARGO, "Verde: Carga");
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("0 inputs Term."), rx + 5, ry + UPG_DIAG_H - 11, GCGuiTheme.TEXT_MUTED, 0.64F, 0, UPG_DIAG_W - 10);
    }

    private void drawIoLegend(GuiGraphics g, int x, int y, PlatformIoPortType type, String label) {
        g.fill(x, y + 1, x + 5, y + 6, type.argbColor());
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(label), x + 8, y, GCGuiTheme.TEXT_PRIMARY, 0.66F, 0, UPG_DIAG_W - 16);
    }

    private void drawStatusPill(GuiGraphics g, int x, int y, int w, int h, String lbl, boolean active, int accent) {
        g.fill(x, y, x + w, y + h, active ? 0xFF132235 : 0xFF0A1018);
        GCGuiTheme.drawOutline(g, x, y, w, h, active ? accent : 0xFF283545);
        g.fill(x + 3, y + 4, x + 6, y + h - 4, active ? accent : 0xFF334155);
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(lbl), x + w / 2 + 2, y + 4, active ? 0xFFFFFFFF : GCGuiTheme.TEXT_MUTED, 0.72F, 1, w - 12);
    }

    private void renderServiceTooltips(int mouseX, int mouseY, VehiclePadSize size) {
        int x = this.leftPos;
        int y = this.topPos;
        if (this.mouseIn(mouseX, mouseY, x + 14, y + 73, 108, 15)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Porte do Pad de Veículos: " + size.getSerializedName()).withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Teto de Upgrade: " + size.maxUpgradeTier().displayLabel() + " (máximo global Mk II)").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (this.mouseIn(mouseX, mouseY, x + 230, y + 73, 76, 15)) {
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
