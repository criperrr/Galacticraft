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

import dev.galacticraft.api.platform.PlatformSize;
import dev.galacticraft.mod.content.block.entity.LandingPadTerminalBlockEntity;
import dev.galacticraft.mod.content.block.entity.ModularPadHost;
import dev.galacticraft.mod.content.rocket.cargo.SpatialRocketCargoHelper;
import dev.galacticraft.mod.network.c2s.LandingPadTerminalActionPayload;
import dev.galacticraft.mod.screen.LandingPadTerminalMenu;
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
import org.jetbrains.annotations.NotNull;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Locale;

/**
 * Sleek dark-slate Aerospace HUD ({@code 232x162}) for the standalone {@code LANDING_PAD_TERMINAL}
 * (dedicated open-sky flat landing pad separate from the VAB rocket assembly hangar).
 */
@Environment(EnvType.CLIENT)
public class LandingPadTerminalScreen extends AbstractContainerScreen<LandingPadTerminalMenu> {
    private static final int SCREEN_W = 232;
    private static final int SCREEN_H = 162;

    private EditBox nameBox;
    private String lastSyncedName = null;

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
        this.nameBox = new EditBox(this.font, this.leftPos + 48, this.topPos + 27, 134, 12, Component.translatable(Translations.Ui.LANDING_PAD_NAME));
        this.nameBox.setMaxLength(ModularPadHost.MAX_PAD_NAME_LENGTH);
        this.nameBox.setValue(initialName);
        this.nameBox.setTextColor(0xFF7BE8FF);
        this.addRenderableWidget(this.nameBox);
        this.lastSyncedName = initialName;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        LandingPadTerminalBlockEntity be = this.menu.getTerminal();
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
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            LandingPadTerminalBlockEntity be = this.menu.getTerminal();
            if (be == null) {
                return super.mouseClicked(mouseX, mouseY, button);
            }
            int x = this.leftPos;
            int y = this.topPos;

            // Save name
            if (this.mouseIn(mouseX, mouseY, x + 186, y + 27, 36, 12)) {
                this.saveNameAndBlur();
                return true;
            }

            // Pad size < / > (only when unformed)
            if (!be.isPadFormed()) {
                PlatformSize[] sizes = PlatformSize.values();
                int idx = be.getPadSize().ordinal();
                if (this.mouseIn(mouseX, mouseY, x + 12, y + 58, 16, 14)) {
                    this.sendAction(LandingPadTerminalActionPayload.ACTION_SET_SIZE, (idx - 1 + sizes.length) % sizes.length, "");
                    return true;
                }
                if (this.mouseIn(mouseX, mouseY, x + 108, y + 58, 16, 14)) {
                    this.sendAction(LandingPadTerminalActionPayload.ACTION_SET_SIZE, (idx + 1) % sizes.length, "");
                    return true;
                }
            }

            // Form / Disassemble Pad
            if (this.mouseIn(mouseX, mouseY, x + 130, y + 58, 92, 14)) {
                if (be.isPadFormed()) {
                    if (!be.isRocketDocked() && !be.isLaunchSequenceActive()) {
                        this.sendAction(LandingPadTerminalActionPayload.ACTION_DISASSEMBLE_PAD, 0, "");
                    }
                } else {
                    this.sendAction(LandingPadTerminalActionPayload.ACTION_FORM_PAD, 0, "");
                }
                return true;
            }

            // Docked rocket actions
            if (be.isRocketDocked()) {
                if (be.isLaunchSequenceActive()) {
                    if (this.mouseIn(mouseX, mouseY, x + 154, y + 134, 68, 16)) {
                        this.sendAction(LandingPadTerminalActionPayload.ACTION_ABORT_LAUNCH, 0, "");
                        return true;
                    }
                } else {
                    if (this.mouseIn(mouseX, mouseY, x + 12, y + 134, 66, 16)
                            && this.minecraft != null && this.minecraft.player != null && this.minecraft.player.isCreative()) {
                        this.sendAction(LandingPadTerminalActionPayload.ACTION_CREATIVE_FILL, 0, "");
                        return true;
                    }
                    if (this.mouseIn(mouseX, mouseY, x + 83, y + 134, 66, 16)) {
                        this.sendAction(LandingPadTerminalActionPayload.ACTION_INSPECT_CARGO, 0, "");
                        return true;
                    }
                    if (this.mouseIn(mouseX, mouseY, x + 154, y + 134, 68, 16)) {
                        this.sendAction(LandingPadTerminalActionPayload.ACTION_MANUAL_LAUNCH, 0, "");
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        String badge = this.statusBadgeText(this.menu.getTerminal());
        int bw = this.font.width(badge) + 8;
        int maxTitleW = Math.max(40, SCREEN_W - bw - 18);
        String clipped = this.font.plainSubstrByWidth(this.title.getString(), maxTitleW);
        graphics.drawString(this.font, clipped, 8, 6, 0xFFEAF6FF, true);
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        LandingPadTerminalBlockEntity be = this.menu.getTerminal();

        ResearchWorkbenchScreen.drawChassis(graphics, x, y, SCREEN_W, SCREEN_H);

        boolean formed = be != null && be.isPadFormed();
        boolean docked = be != null && be.isRocketDocked();
        boolean launching = be != null && be.isLaunchSequenceActive();

        // Top-right badge
        String badge = this.statusBadgeText(be);
        int badgeFg = launching ? 0xFF38BDF8 : (docked ? 0xFF34D399 : (formed ? 0xFF7BE8FF : 0xFFFBBF24));
        int bw = this.font.width(badge) + 8;
        graphics.fill(x + SCREEN_W - bw - 6, y + 4, x + SCREEN_W - 6, y + 15, 0xFF0E1B29);
        graphics.renderOutline(x + SCREEN_W - bw - 6, y + 4, bw, 11, badgeFg);
        graphics.drawString(this.font, badge, x + SCREEN_W - bw - 2, y + 6, badgeFg, false);

        // Card 1: Name
        graphics.fill(x + 8, y + 22, x + SCREEN_W - 8, y + 45, 0xFF0A131E);
        graphics.renderOutline(x + 8, y + 22, SCREEN_W - 16, 23, 0xFF28435C);
        graphics.drawString(this.font, Component.translatable(Translations.Ui.LANDING_PAD_NAME), x + 12, y + 29, 0xFF7BE8FF, false);
        this.drawBtn(graphics, x + 186, y + 27, 36, 12, "OK", mouseX, mouseY, true, 0xFF15344E, 0xFF38BDF8);

        // Card 2: Flat Landing Deck Size & Formation
        graphics.fill(x + 8, y + 49, x + SCREEN_W - 8, y + 82, 0xFF0A131E);
        graphics.renderOutline(x + 8, y + 49, SCREEN_W - 16, 33, formed ? 0xFF2D6A56 : 0xFF28435C);

        PlatformSize size = be != null ? be.getPadSize() : PlatformSize.SIZE_3X3;
        int deckSpan = size.padDeckWidth();
        this.drawBtn(graphics, x + 12, y + 58, 16, 14, "<", mouseX, mouseY, !formed, 0xFF122334, 0xFF38BDF8);
        String sizeLabel = "Deck " + deckSpan + "x" + deckSpan;
        graphics.fill(x + 30, y + 58, x + 106, y + 72, 0xFF0E1B29);
        graphics.renderOutline(x + 30, y + 58, 76, 14, 0xFF2B4662);
        graphics.drawString(this.font, sizeLabel, x + 30 + (76 - this.font.width(sizeLabel)) / 2, y + 61, 0xFFEAF6FF, false);
        this.drawBtn(graphics, x + 108, y + 58, 16, 14, ">", mouseX, mouseY, !formed, 0xFF122334, 0xFF38BDF8);

        String formLbl = Component.translatable(formed ? Translations.Ui.LANDING_PAD_DISASSEMBLE : Translations.Ui.LANDING_PAD_FORM).getString();
        boolean canToggleForm = !formed || (!docked && !launching);
        this.drawBtn(
                graphics, x + 130, y + 58, 92, 14, formLbl, mouseX, mouseY, canToggleForm,
                formed ? 0xFF4C1D1D : 0xFF14532D,
                formed ? 0xFFF87171 : 0xFF34D399
        );

        // Card 3: Docked Rocket Telemetry, Launch Countdown & Actions
        graphics.fill(x + 8, y + 86, x + SCREEN_W - 8, y + 154, 0xFF0A131E);
        graphics.renderOutline(x + 8, y + 86, SCREEN_W - 16, 68, launching ? 0xFF38BDF8 : (docked ? 0xFF34D399 : 0xFF28435C));

        if (be != null && docked) {
            int fuelPct = Math.round(be.getRocketFuelPercent());
            int cap = be.getRocketCargoSlotCapacity();
            int occ = SpatialRocketCargoHelper.countOccupiedCells(be.getRocketCargo(), cap);
            graphics.drawString(this.font, "COMBUSTÍVEL: " + fuelPct + "%", x + 14, y + 93, 0xFF7BE8FF, false);
            graphics.drawString(this.font, "CARGA: " + occ + " / " + cap + " slots", x + 14, y + 105, 0xFF68F5B2, false);
            if (launching) {
                int ticksLeft = be.getLaunchCountdownTicks();
                float frac = Mth.clamp(1.0F - (float) ticksLeft / (float) LandingPadTerminalBlockEntity.LAUNCH_COUNTDOWN_TOTAL_TICKS, 0.0F, 1.0F);
                int barX = x + 14;
                int barY = y + 118;
                int barW = SCREEN_W - 28;
                graphics.fill(barX, barY, barX + barW, barY + 10, 0xFF060C14);
                graphics.renderOutline(barX, barY, barW, 10, 0xFF38BDF8);
                int fillW = Math.round((barW - 2) * frac);
                if (fillW > 0) {
                    graphics.fill(barX + 1, barY + 1, barX + 1 + fillW, barY + 9, 0xFFF97316);
                }
                String cd = String.format(Locale.ROOT, "IGNIÇÃO T-%.1fs", ticksLeft / 20.0F);
                graphics.drawString(this.font, cd, barX + (barW - this.font.width(cd)) / 2, barY + 1, 0xFFFFFFFF, false);
            } else {
                graphics.drawString(this.font, "Pad de Pouso aberto (sem torre VAB)", x + 14, y + 118, 0xFF64748B, false);
            }
        } else {
            Component hint = Component.translatable(formed ? Translations.Ui.LANDING_PAD_WAITING : Translations.Ui.LANDING_PAD_UNFORMED_HINT);
            graphics.drawString(this.font, this.font.plainSubstrByWidth(hint.getString(), SCREEN_W - 28), x + 14, y + 98, 0xFF94A3B8, false);
            graphics.drawString(this.font, "Conecte Launch Controller / Fuel / Cargo", x + 14, y + 112, 0xFF64748B, false);
        }

        boolean creative = this.minecraft != null && this.minecraft.player != null && this.minecraft.player.isCreative();
        this.drawBtn(graphics, x + 12, y + 134, 66, 16, "FUEL 100%", mouseX, mouseY, docked && creative && !launching, 0xFF155E75, 0xFF38BDF8);
        this.drawBtn(graphics, x + 83, y + 134, 66, 16, "CARGA", mouseX, mouseY, docked && !launching, 0xFF1E3A5F, 0xFF60A5FA);
        if (launching) {
            this.drawBtn(graphics, x + 154, y + 134, 68, 16, "ABORTAR", mouseX, mouseY, true, 0xFF7F1D1D, 0xFFF87171);
        } else {
            this.drawBtn(graphics, x + 154, y + 134, 68, 16, "DECOLAR", mouseX, mouseY, docked, 0xFF9A3412, 0xFFF97316);
        }

        this.renderControlTooltips(mouseX, mouseY, size);
    }

    private void renderControlTooltips(int mouseX, int mouseY, PlatformSize size) {
        int x = this.leftPos;
        int y = this.topPos;
        int deckSpan = size.padDeckWidth();
        if (this.mouseIn(mouseX, mouseY, x + 12, y + 58, 112, 14)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Tamanho do Deck: " + deckSpan + "x" + deckSpan + " blocos").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Recebe foguetes de diâmetro até " + size.getSerializedName()).withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (this.mouseIn(mouseX, mouseY, x + 48, y + 27, 174, 12)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Nome da Plataforma de Pouso").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Sincroniza automaticamente com Launch Controllers ligados a este pad").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        }
    }

    private void drawBtn(
            GuiGraphics g,
            int x,
            int y,
            int w,
            int h,
            String lbl,
            int mx,
            int my,
            boolean enabled,
            int fill,
            int border
    ) {
        boolean hov = enabled && this.mouseIn(mx, my, x, y, w, h);
        int bg = enabled ? (hov ? brighten(fill) : fill) : 0xFF141B24;
        int bd = enabled ? (hov ? 0xFF7BE8FF : border) : 0xFF283545;
        g.fill(x, y, x + w, y + h, bg);
        g.renderOutline(x, y, w, h, bd);
        String clipped = this.font.plainSubstrByWidth(lbl, w - 4);
        g.drawString(this.font, clipped, x + (w - this.font.width(clipped)) / 2, y + (h - 7) / 2, enabled ? 0xFFFFFFFF : 0xFF475569, false);
    }

    private static int brighten(int argb) {
        int a = (argb >>> 24) & 0xFF;
        int r = Math.min(255, ((argb >>> 16) & 0xFF) + 22);
        int g = Math.min(255, ((argb >>> 8) & 0xFF) + 22);
        int b = Math.min(255, (argb & 0xFF) + 22);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
