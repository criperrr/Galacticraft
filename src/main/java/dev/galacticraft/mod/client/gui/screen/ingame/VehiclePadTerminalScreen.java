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

import dev.galacticraft.mod.client.gui.theme.GCGuiAnimator;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.entity.ModularPadHost;
import dev.galacticraft.mod.content.block.entity.VehiclePadTerminalBlockEntity;
import dev.galacticraft.mod.content.block.platform.PlatformUpgradeSlotState;
import dev.galacticraft.mod.content.block.platform.VehiclePadSize;
import dev.galacticraft.mod.content.item.PlatformUpgradeItem;
import dev.galacticraft.mod.network.c2s.VehiclePadTerminalActionPayload;
import dev.galacticraft.mod.screen.VehiclePadTerminalMenu;
import dev.galacticraft.mod.util.Translations;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Locale;

/**
 * V4 Aerospace HUD ({@code 248x178}) for the {@code VEHICLE_PAD_TERMINAL} with pad formation
 * controls ({@code 3x3} / {@code 5x5}), TRE buffer bar, docked vehicle telemetry (energy, partWear
 * integrity, cargo buffer), and 2 internal upgrade slots ({@code POWER_LOGISTICS} / {@code MAINTENANCE},
 * hard-capped at {@code Mk II}).
 */
@Environment(EnvType.CLIENT)
public class VehiclePadTerminalScreen extends AbstractContainerScreen<VehiclePadTerminalMenu> {
    private static final int SCREEN_W = 248;
    private static final int SCREEN_H = 178;

    private EditBox nameBox;
    private String lastSyncedName = null;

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
        this.nameBox = new EditBox(this.font, this.leftPos + 48, this.topPos + 27, 146, 12, Component.translatable(Translations.Ui.LANDING_PAD_NAME));
        this.nameBox.setMaxLength(ModularPadHost.MAX_PAD_NAME_LENGTH);
        this.nameBox.setValue(initialName);
        this.nameBox.setTextColor(0xFF7BE8FF);
        this.addRenderableWidget(this.nameBox);
        this.lastSyncedName = initialName;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        VehiclePadTerminalBlockEntity be = this.menu.getTerminal();
        if (be != null && !this.nameBox.isFocused()) {
            String cur = be.getPadName();
            if (!cur.equals(this.lastSyncedName)) {
                this.nameBox.setValue(cur);
                this.lastSyncedName = cur;
            }
        }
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
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            VehiclePadTerminalBlockEntity be = this.menu.getTerminal();
            if (be == null) {
                return super.mouseClicked(mouseX, mouseY, button);
            }
            int x = this.leftPos;
            int y = this.topPos;

            if (this.mouseIn(mouseX, mouseY, x + 198, y + 27, 38, 12)) {
                this.saveNameAndBlur();
                return true;
            }

            if (!be.isPadFormed()) {
                VehiclePadSize[] sizes = VehiclePadSize.values();
                int idx = be.getPadSize().ordinal();
                if (this.mouseIn(mouseX, mouseY, x + 14, y + 58, 16, 15)) {
                    this.sendAction(VehiclePadTerminalActionPayload.ACTION_SET_SIZE, (idx - 1 + sizes.length) % sizes.length, "");
                    return true;
                }
                if (this.mouseIn(mouseX, mouseY, x + 106, y + 58, 16, 15)) {
                    this.sendAction(VehiclePadTerminalActionPayload.ACTION_SET_SIZE, (idx + 1) % sizes.length, "");
                    return true;
                }
            }

            if (this.mouseIn(mouseX, mouseY, x + 128, y + 58, 106, 15)) {
                this.sendAction(be.isPadFormed()
                        ? VehiclePadTerminalActionPayload.ACTION_DISASSEMBLE_PAD
                        : VehiclePadTerminalActionPayload.ACTION_FORM_PAD, 0, "");
                return true;
            }

            if (be.isPadFormed()) {
                if (this.mouseIn(mouseX, mouseY, x + 14, y + 148, 106, 16)) {
                    this.handleUpgradeSlotClick(be, 0);
                    return true;
                }
                if (this.mouseIn(mouseX, mouseY, x + 126, y + 148, 108, 16)) {
                    this.handleUpgradeSlotClick(be, 1);
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void handleUpgradeSlotClick(VehiclePadTerminalBlockEntity be, int slotIndex) {
        PlatformUpgradeSlotState slot = be.getUpgradeSlot(slotIndex);
        if (slot != null && !slot.isEmpty()) {
            this.sendAction(VehiclePadTerminalActionPayload.ACTION_REMOVE_UPGRADE, slotIndex, "");
            return;
        }
        if (this.minecraft == null || this.minecraft.player == null) {
            return;
        }
        Inventory inv = this.minecraft.player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (!st.isEmpty() && st.getItem() instanceof PlatformUpgradeItem upg
                    && VehiclePadTerminalBlockEntity.isUpgradeFamilyAllowed(upg.getFamily())
                    && upg.getTier().level() <= be.getMaxAllowedUpgradeTier().level()) {
                int packed = (i & 0xFFFF) | ((slotIndex + 1) << 16);
                this.sendAction(VehiclePadTerminalActionPayload.ACTION_INSTALL_UPGRADE, packed, "");
                return;
            }
        }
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

        // Card 1: Name
        GCGuiTheme.drawOledPanel(graphics, x + 8, y + 21, 232, 23, GCGuiTheme.OLED_BORDER, false);
        graphics.drawString(this.font, Component.translatable(Translations.Ui.LANDING_PAD_NAME), x + 14, y + 29, GCGuiTheme.CYAN, false);
        this.drawBtn(graphics, x + 198, y + 27, 38, 12, "OK", mouseX, mouseY, true, GCGuiTheme.EMERALD);

        // Card 2: Size + Form/Disassemble
        GCGuiTheme.drawOledPanel(graphics, x + 8, y + 48, 232, 36, formed ? GCGuiTheme.EMERALD : GCGuiTheme.OLED_BORDER, false);
        VehiclePadSize size = be != null ? be.getPadSize() : VehiclePadSize.SIZE_3X3;
        this.drawBtn(graphics, x + 14, y + 58, 16, 15, "<", mouseX, mouseY, !formed, GCGuiTheme.CYAN);
        graphics.fill(x + 32, y + 58, x + 104, y + 73, 0xFF09111C);
        GCGuiTheme.drawOutline(graphics, x + 32, y + 58, 72, 15, 0xFF2A3E58);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("Pad " + size.getSerializedName()), x + 68, y + 62, GCGuiTheme.CYAN, 0.80F, 1, 66);
        this.drawBtn(graphics, x + 106, y + 58, 16, 15, ">", mouseX, mouseY, !formed, GCGuiTheme.CYAN);

        String formLbl = Component.translatable(formed ? Translations.Ui.LANDING_PAD_DISASSEMBLE : Translations.Ui.LANDING_PAD_FORM).getString();
        this.drawBtn(graphics, x + 128, y + 58, 106, 15, formLbl, mouseX, mouseY, true, formed ? GCGuiTheme.CORAL : GCGuiTheme.EMERALD);

        // Card 3: TRE Buffer, Vehicle Telemetry & 2 Internal Upgrade Slots
        GCGuiTheme.drawOledPanel(graphics, x + 8, y + 88, 232, 82, servicing ? GCGuiTheme.AMBER_HOT : (docked ? GCGuiTheme.EMERALD : GCGuiTheme.OLED_BORDER), true);

        long treAmt = be != null ? be.getEnergyBufferGj() : 0L;
        long treCap = be != null ? be.getEnergyCapacityGj() : VehiclePadTerminalBlockEntity.BASE_ENERGY_CAPACITY_GJ;
        float treFrac = treCap > 0L ? Mth.clamp((float) treAmt / (float) treCap, 0.0F, 1.0F) : 0.0F;
        graphics.fill(x + 14, y + 94, x + 234, y + 104, 0xFF101824);
        GCGuiTheme.drawOutline(graphics, x + 14, y + 94, 220, 10, 0xFF334155);
        int fillW = Math.round(218 * treFrac);
        if (fillW > 0) {
            graphics.fill(x + 15, y + 95, x + 15 + fillW, y + 103, 0xFFF5D020);
        }
        String treLabel = String.format(Locale.ROOT, "TRE %d / %d GJ", treAmt, treCap);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(treLabel), x + 124, y + 96, 0xFFFFFFFF, 0.72F, 1, 212);

        if (be != null && docked) {
            int batPct = be.getDockedVehicleEnergyCap() > 0L
                    ? Math.round((float) be.getDockedVehicleEnergy() * 100.0F / (float) be.getDockedVehicleEnergyCap())
                    : 0;
            int intPct = Math.round(be.getDockedVehicleMinIntegrity());
            String line1 = this.font.plainSubstrByWidth("VEÍCULO: " + be.getDockedVehicleName(), 220);
            graphics.drawString(this.font, line1, x + 14, y + 108, GCGuiTheme.CYAN, false);
            graphics.drawString(this.font, "BAT: " + batPct + "%  •  INTEGRIDADE: " + intPct + "%", x + 14, y + 120,
                    intPct < 100 ? GCGuiTheme.AMBER_HOT : GCGuiTheme.EMERALD, false);
            graphics.drawString(this.font, "CARGA PAD: " + be.countCargoBufferItems() + " itens (porta verde)", x + 14, y + 132, GCGuiTheme.TEXT_MUTED, false);
        } else {
            String hint = formed ? "Estacione um Veículo / Astro Miner no pad" : "Forme o pad (3x3 ou 5x5) para iniciar serviço";
            graphics.drawString(this.font, this.font.plainSubstrByWidth(hint, 220), x + 14, y + 112, 0xFF94A3B8, false);
            graphics.drawString(this.font, "Portas: Amarela=TRE · Verde=Carga", x + 14, y + 126, GCGuiTheme.CYAN, false);
        }

        this.drawUpgradeChip(graphics, be, 0, x + 14, y + 148, 106, 16, mouseX, mouseY);
        this.drawUpgradeChip(graphics, be, 1, x + 126, y + 148, 108, 16, mouseX, mouseY);

        this.renderControlTooltips(mouseX, mouseY, be, size);
    }

    private void drawUpgradeChip(GuiGraphics g, VehiclePadTerminalBlockEntity be, int idx, int bx, int by, int bw, int bh, int mx, int my) {
        boolean formed = be != null && be.isPadFormed();
        PlatformUpgradeSlotState slot = be != null ? be.getUpgradeSlot(idx) : null;
        String label;
        int accent;
        if (slot == null || slot.isEmpty() || slot.family() == null || slot.tier() == null) {
            label = "S" + (idx + 1) + ": + UPGRADE";
            accent = GCGuiTheme.CYAN;
        } else if (slot.isWorkInProgress()) {
            int pct = Math.round(slot.workFraction() * 100.0F);
            label = "S" + (idx + 1) + ": " + pct + "%";
            accent = GCGuiTheme.AMBER_HOT;
        } else {
            String shortFam = slot.family().getSerializedName().startsWith("power") ? "ENERGIA" : "MANUT";
            label = "S" + (idx + 1) + ": " + shortFam + " " + slot.tier().displayLabel();
            accent = GCGuiTheme.EMERALD;
        }
        this.drawBtn(g, bx, by, bw, bh, label, mx, my, formed, accent);
    }

    private void renderControlTooltips(int mouseX, int mouseY, VehiclePadTerminalBlockEntity be, VehiclePadSize size) {
        int x = this.leftPos;
        int y = this.topPos;
        if (this.mouseIn(mouseX, mouseY, x + 14, y + 58, 108, 15)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Porte do Pad de Veículos: " + size.getSerializedName()).withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Teto de Upgrade: " + size.maxUpgradeTier().displayLabel() + " (máximo global Mk II)").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (be != null && be.isPadFormed()
                && (this.mouseIn(mouseX, mouseY, x + 14, y + 148, 106, 16) || this.mouseIn(mouseX, mouseY, x + 126, y + 148, 108, 16))) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Slot Interno de Upgrade (2 slots)").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Aceita Energia/Logística ou Manutenção (até " + size.maxUpgradeTier().displayLabel() + ")").withStyle(ChatFormatting.GRAY).getVisualOrderText(),
                    Component.literal("Clique com módulo no inventário para instalar, ou para remover").withStyle(ChatFormatting.YELLOW).getVisualOrderText()
            ));
        }
    }

    private void drawBtn(GuiGraphics g, int x, int y, int w, int h, String lbl, int mx, int my, boolean enabled, int accent) {
        boolean hov = enabled && this.mouseIn(mx, my, x, y, w, h);
        GCGuiTheme.drawAerospaceButton(g, x, y, w, h, hov, enabled, enabled ? accent : 0xFF283545);
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(lbl), x + w / 2, y + (h - 6) / 2,
                enabled ? (hov ? 0xFFFFFFFF : accent) : 0xFF475569, 0.78F, 1, w - 6);
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
