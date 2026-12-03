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
import dev.galacticraft.mod.client.gui.theme.GCGuiAnimator;
import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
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
 * Modernized V4 Aerospace HUD ({@code 248x174}) for the standalone {@code LANDING_PAD_TERMINAL}
 * with brushed titanium chassis, recessed Dark-OLED telemetry cards, illuminated pad beacon
 * preview sprite, and elevated metallic controls.
 */
@Environment(EnvType.CLIENT)
public class LandingPadTerminalScreen extends AbstractContainerScreen<LandingPadTerminalMenu> {
    private static final int SCREEN_W = 248;
    private static final int SCREEN_H = 174;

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
            if (this.mouseIn(mouseX, mouseY, x + 198, y + 27, 38, 12)) {
                this.saveNameAndBlur();
                return true;
            }

            // Pad size < / > (only when unformed)
            if (!be.isPadFormed()) {
                PlatformSize[] sizes = PlatformSize.values();
                int idx = be.getPadSize().ordinal();
                if (this.mouseIn(mouseX, mouseY, x + 14, y + 60, 16, 15)) {
                    this.sendAction(LandingPadTerminalActionPayload.ACTION_SET_SIZE, (idx - 1 + sizes.length) % sizes.length, "");
                    return true;
                }
                if (this.mouseIn(mouseX, mouseY, x + 98, y + 60, 16, 15)) {
                    this.sendAction(LandingPadTerminalActionPayload.ACTION_SET_SIZE, (idx + 1) % sizes.length, "");
                    return true;
                }
            }

            // Form / Disassemble Pad
            if (this.mouseIn(mouseX, mouseY, x + 120, y + 60, 74, 15)) {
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
                    if (this.mouseIn(mouseX, mouseY, x + 162, y + 144, 72, 16)) {
                        this.sendAction(LandingPadTerminalActionPayload.ACTION_ABORT_LAUNCH, 0, "");
                        return true;
                    }
                } else {
                    if (this.mouseIn(mouseX, mouseY, x + 14, y + 144, 68, 16)
                            && this.minecraft != null && this.minecraft.player != null && this.minecraft.player.isCreative()) {
                        this.sendAction(LandingPadTerminalActionPayload.ACTION_CREATIVE_FILL, 0, "");
                        return true;
                    }
                    if (this.mouseIn(mouseX, mouseY, x + 88, y + 144, 68, 16)) {
                        this.sendAction(LandingPadTerminalActionPayload.ACTION_INSPECT_CARGO, 0, "");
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

        // Top-right status badge inside header bar
        String badge = this.statusBadgeText(be);
        int bw = this.font.width(badge) + 8;
        graphics.fill(x + SCREEN_W - bw - 8, y + 3, x + SCREEN_W - 8, y + 14, 0xFF0D1520);
        GCGuiTheme.drawOutline(graphics, x + SCREEN_W - bw - 8, y + 3, bw, 11, statusCol);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(badge), x + SCREEN_W - bw / 2 - 8, y + 5, statusCol, 0.78F, 1, bw - 4);

        // Card 1: Name + OK (y+21..44)
        GCGuiTheme.drawOledPanel(graphics, x + 8, y + 21, SCREEN_W - 16, 23, GCGuiTheme.OLED_BORDER, false);
        graphics.drawString(this.font, Component.translatable(Translations.Ui.LANDING_PAD_NAME), x + 14, y + 29, GCGuiTheme.CYAN, false);
        this.drawBtn(graphics, x + 198, y + 27, 38, 12, "OK", mouseX, mouseY, true, GCGuiTheme.EMERALD);

        // Card 2: Deck Size + Form/Disassemble + Illuminated Pad Beacon Preview (y+48..86)
        GCGuiTheme.drawOledPanel(graphics, x + 8, y + 48, SCREEN_W - 16, 38, formed ? GCGuiTheme.EMERALD : GCGuiTheme.OLED_BORDER, false);
        PlatformSize size = be != null ? be.getPadSize() : PlatformSize.SIZE_3X3;
        int deckSpan = size.padDeckWidth();
        this.drawBtn(graphics, x + 14, y + 60, 16, 15, "<", mouseX, mouseY, !formed, GCGuiTheme.CYAN);
        String sizeLabel = "Deck " + deckSpan + "x" + deckSpan;
        graphics.fill(x + 32, y + 60, x + 96, y + 75, 0xFF09111C);
        GCGuiTheme.drawOutline(graphics, x + 32, y + 60, 64, 15, 0xFF2A3E58);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(sizeLabel), x + 64, y + 64, GCGuiTheme.CYAN, 0.80F, 1, 60);
        this.drawBtn(graphics, x + 98, y + 60, 16, 15, ">", mouseX, mouseY, !formed, GCGuiTheme.CYAN);

        String formLbl = Component.translatable(formed ? Translations.Ui.LANDING_PAD_DISASSEMBLE : Translations.Ui.LANDING_PAD_FORM).getString();
        boolean canToggleForm = !formed || (!docked && !launching);
        this.drawBtn(graphics, x + 120, y + 60, 74, 15, formLbl, mouseX, mouseY, canToggleForm, formed ? GCGuiTheme.CORAL : GCGuiTheme.EMERALD);

        // Illuminated 3x3 pad beacon sprite on right of Card 2
        GCGuiTheme.drawBlendedSpriteScaled(graphics, GCGuiSprites.LANDING_PAD, x + 200, y + 52, 36, 30, 104, 74);

        // Card 3: Docked Rocket Telemetry, Launch Countdown & Action Buttons (y+90..166)
        GCGuiTheme.drawOledPanel(graphics, x + 8, y + 90, SCREEN_W - 16, 76, launching ? GCGuiTheme.AMBER_HOT : (docked ? GCGuiTheme.EMERALD : GCGuiTheme.OLED_BORDER), true);

        if (be != null && docked) {
            int fuelPct = Math.round(be.getRocketFuelPercent());
            int cap = be.getRocketCargoSlotCapacity();
            int occ = SpatialRocketCargoHelper.countOccupiedCells(be.getRocketCargo(), cap);
            graphics.drawString(this.font, "COMBUSTÍVEL: " + fuelPct + "%", x + 14, y + 97, GCGuiTheme.AMBER_HOT, false);
            int fuelBarX = x + 124;
            int fuelBarW = 108;
            graphics.fill(fuelBarX, y + 98, fuelBarX + fuelBarW, y + 104, 0xFF101824);
            graphics.fill(fuelBarX, y + 98, fuelBarX + Math.round(fuelBarW * Mth.clamp(fuelPct / 100.0F, 0.0F, 1.0F)), y + 104, GCGuiTheme.AMBER_HOT);
            graphics.drawString(this.font, "CARGA: " + occ + " / " + cap + " slots  •  BEACON ATIVO", x + 14, y + 110, GCGuiTheme.CYAN, false);
            if (launching) {
                int ticksLeft = be.getLaunchCountdownTicks();
                float frac = Mth.clamp(1.0F - (float) ticksLeft / (float) LandingPadTerminalBlockEntity.LAUNCH_COUNTDOWN_TOTAL_TICKS, 0.0F, 1.0F);
                int barX = x + 14;
                int barY = y + 124;
                int barW = SCREEN_W - 28;
                graphics.fill(barX, barY, barX + barW, barY + 12, 0xFF1D140A);
                GCGuiTheme.drawOutline(graphics, barX, barY, barW, 12, GCGuiTheme.AMBER_HOT);
                int fillW = Math.round((barW - 2) * frac);
                if (fillW > 0) {
                    graphics.fill(barX + 1, barY + 1, barX + 1 + fillW, barY + 11, 0x99F5A623);
                }
                String cd = String.format(Locale.ROOT, "IGNIÇÃO T-%.1fs", ticksLeft / 20.0F);
                graphics.drawString(this.font, cd, barX + (barW - this.font.width(cd)) / 2, barY + 2, 0xFFFFFFFF, false);
            } else {
                graphics.drawString(this.font, "Pad de Pouso aberto (sem torre VAB)", x + 14, y + 125, GCGuiTheme.TEXT_MUTED, false);
            }
        } else {
            Component hint = Component.translatable(formed ? Translations.Ui.LANDING_PAD_WAITING : Translations.Ui.LANDING_PAD_UNFORMED_HINT);
            graphics.drawString(this.font, this.font.plainSubstrByWidth(hint.getString(), SCREEN_W - 28), x + 14, y + 104, 0xFF94A3B8, false);
            graphics.drawString(this.font, "Conecte Launch Controller / Fuel / Cargo", x + 14, y + 118, GCGuiTheme.CYAN, false);
        }

        boolean creative = this.minecraft != null && this.minecraft.player != null && this.minecraft.player.isCreative();
        this.drawBtn(graphics, x + 14, y + 144, 68, 16, "FUEL 100%", mouseX, mouseY, docked && creative && !launching, GCGuiTheme.CYAN);
        this.drawBtn(graphics, x + 88, y + 144, 68, 16, "CARGA", mouseX, mouseY, docked && !launching, GCGuiTheme.EMERALD);
        if (launching) {
            this.drawBtn(graphics, x + 162, y + 144, 72, 16, "ABORTAR", mouseX, mouseY, true, GCGuiTheme.CORAL);
        }

        this.renderControlTooltips(mouseX, mouseY, size);
    }

    private void renderControlTooltips(int mouseX, int mouseY, PlatformSize size) {
        int x = this.leftPos;
        int y = this.topPos;
        int deckSpan = size.padDeckWidth();
        if (this.mouseIn(mouseX, mouseY, x + 14, y + 60, 100, 15)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Tamanho do Deck: " + deckSpan + "x" + deckSpan + " blocos").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Recebe foguetes de diâmetro até " + size.getSerializedName()).withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (this.mouseIn(mouseX, mouseY, x + 48, y + 27, 188, 12)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Nome da Plataforma de Pouso").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Sincroniza automaticamente com Launch Controllers ligados a este pad").withStyle(ChatFormatting.GRAY).getVisualOrderText()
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
