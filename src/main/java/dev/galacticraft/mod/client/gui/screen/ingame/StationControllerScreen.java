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

import dev.galacticraft.mod.client.gui.screen.base.GCMachineScreen;
import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.entity.machine.StationControllerBlockEntity;
import dev.galacticraft.mod.network.c2s.StationControllerActionPayload;
import dev.galacticraft.mod.screen.StationControllerMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Approved V8 Orbital Command Center HUD ({@code 320x216}) for {@link StationControllerBlockEntity}
 * with 5 interactive command tabs ({@code ORBITAL}, {@code SISTEMAS}, {@code DOCAGEM},
 * {@code TRIPULACAO}, {@code LOGS}), live 3D front/back orbital trajectory viewport around Earth,
 * animated radiation shield and gravity waves schematic, connected dock inspector, crew roster
 * with pixel avatars and access control, and hazard-striped 5-second hold-to-deorbit bar.
 */
@Environment(EnvType.CLIENT)
public class StationControllerScreen extends GCMachineScreen<StationControllerBlockEntity, StationControllerMenu> {
    private static final int SCREEN_W = 320;
    private static final int SCREEN_H = 216;

    private static final int OLED_X = 30;
    private static final int OLED_Y = 20;
    private static final int OLED_W = 282;
    private static final int OLED_H = 106;

    private static final int TAB_ORBITAL = 0;
    private static final int TAB_SYSTEMS = 1;
    private static final int TAB_DOCKING = 2;
    private static final int TAB_CREW = 3;
    private static final int TAB_LOGS = 4;

    private static final String[] TAB_LABELS = {"ORBITAL", "SISTEMAS", "DOCAGEM", "TRIPULAÇÃO", "LOGS"};
    private static final String[] LOG_CATS = {"TODOS", "DOCAGEM", "ENERGIA", "OXIGÊNIO", "ACESSO"};

    public static final long HOLD_CONFIRM_DURATION_MS = 5000L;

    private int activeTab = TAB_ORBITAL;
    private int selectedDockIdx = 0;
    private int dockScrollOffset = 0;
    private int logCatIdx = 0;
    private int logScrollOffset = 0;
    private boolean logsCleared = false;
    private int draggingScrollBar = 0; // 0=none, 1=dock, 2=logs
    private boolean nameInputFocused = false;
    private boolean teamInputFocused = false;
    private String nameDraft = "";
    private String teamDraft = "";
    private boolean initializedDraft = false;
    private boolean wasPowered = false;
    private int teamScrollOffset = 0;
    private boolean destroyHolding = false;
    private long destroyHoldStartMs = 0L;
    private boolean destroySent = false;

    private record LogEntry(String cat, String sev, String msg, int color) {
    }

    public StationControllerScreen(StationControllerMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = SCREEN_W;
        this.imageHeight = SCREEN_H;
        this.capacitorX = 8;
        this.capacitorY = 22;
        this.capacitorHeight = 58;
        this.titleLabelX = 16;
        this.titleLabelY = 5;
        this.inventoryLabelX = 79;
        this.inventoryLabelY = 126;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        return GCGuiTheme.SlotRole.ENERGY;
    }

    @Override
    protected void drawTitle(@NotNull GuiGraphics graphics) {
        GCGuiTheme.drawStatusLed(graphics, 8, 6, this.menu.powered ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL, this.lastAnimSeconds);
        String stName = this.menu.stationName.isEmpty() ? "ESTAÇÃO ORBITAL" : this.menu.stationName.toUpperCase(Locale.ROOT);
        String header = "CENTRO DE COMANDO ORBITAL • " + stName;
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(header), 16, 5, GCGuiTheme.TEXT_PRIMARY, 0.85F, 0, SCREEN_W - 28);
    }

    @Override
    protected void init() {
        super.init();
        ClientPlayNetworking.send(new StationControllerActionPayload(
                this.menu.blockPos,
                StationControllerActionPayload.ACTION_REQUEST_SYNC,
                ""
        ));
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;

        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 25, this.topPos + 48, 5, GCGuiTheme.CYAN, this.menu.powered, animSeconds, false);
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, this.menu.powered ? GCGuiTheme.CYAN : GCGuiTheme.CORAL, false);

        // 5 Top Command Tabs inside OLED (bx+3 + i*55, 53x11)
        for (int i = 0; i < TAB_LABELS.length; i++) {
            int tx = bx + 3 + i * 55;
            boolean sel = this.activeTab == i;
            boolean hov = this.menu.powered && this.menu.isStationDimension && inBox(mouseX, mouseY, tx, by + 3, 53, 11);
            graphics.fill(tx, by + 3, tx + 53, by + 14, sel ? 0xFF1A344A : (hov ? 0xFF152436 : 0xFF101824));
            GCGuiTheme.drawOutline(graphics, tx, by + 3, 53, 11, sel ? GCGuiTheme.CYAN : (hov ? 0xFF3E5A7A : 0xFF26364C));
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(TAB_LABELS[i]), tx + 26, by + 6, sel ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED, 0.68F, 1, 49);
        }

        if (!this.menu.powered) {
            this.wasPowered = false;
            this.nameInputFocused = false;
            this.teamInputFocused = false;
            this.resetDestroyConfirm();
            GCGuiTheme.drawStarfield(graphics, bx + 2, by + 16, OLED_W - 4, OLED_H - 18, 5, 35, animSeconds);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("⚠ FALHA CRÍTICA DE ENERGIA NA ESTAÇÃO"), bx + OLED_W / 2, by + 44, GCGuiTheme.CORAL, 0.90F, 1, OLED_W - 16);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable("ui.galacticraft.station_controller.insert_battery"), bx + OLED_W / 2, by + 62, GCGuiTheme.AMBER_HOT, 0.78F, 1, OLED_W - 16);
            return;
        }

        if (!this.wasPowered) {
            this.wasPowered = true;
            ClientPlayNetworking.send(new StationControllerActionPayload(
                    this.menu.blockPos,
                    StationControllerActionPayload.ACTION_REQUEST_SYNC,
                    ""
            ));
        }

        if (this.menu.metadataSynced && !this.initializedDraft) {
            this.nameDraft = this.menu.stationName;
            this.initializedDraft = true;
        }

        if (!this.menu.isStationDimension) {
            GCGuiTheme.drawStarfield(graphics, bx + 2, by + 16, OLED_W - 4, OLED_H - 18, 9, 32, animSeconds);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable("ui.galacticraft.station_controller.not_in_station"), bx + OLED_W / 2, by + 54, GCGuiTheme.AMBER_HOT, 0.88F, 1, OLED_W - 16);
            return;
        }

        switch (this.activeTab) {
            case TAB_ORBITAL -> renderOrbitalTab(graphics, bx, by, animSeconds);
            case TAB_SYSTEMS -> renderSystemsTab(graphics, bx, by, mouseX, mouseY, animSeconds);
            case TAB_DOCKING -> renderDockingTab(graphics, bx, by, mouseX, mouseY);
            case TAB_CREW -> renderCrewTab(graphics, bx, by, mouseX, mouseY);
            case TAB_LOGS -> renderLogsTab(graphics, bx, by, mouseX, mouseY);
            default -> renderOrbitalTab(graphics, bx, by, animSeconds);
        }
    }

    private void renderOrbitalTab(GuiGraphics graphics, int bx, int by, float animSeconds) {
        // Left: Live 3D-Tilted Earth + Orbiting Station Viewport (134x85)
        int ox = bx + 4;
        int oy = by + 17;
        int ow = 134;
        int oh = 85;
        graphics.fill(ox, oy, ox + ow, oy + oh, 0xFF05080F);
        GCGuiTheme.drawOutline(graphics, ox, oy, ow, oh, 0xFF1E3148);
        graphics.enableScissor(ox + 1, oy + 1, ox + ow - 1, oy + oh - 1);
        GCGuiTheme.drawStarfield(graphics, ox, oy, ow, oh, 11, 48, animSeconds);

        float pcx = ox + 67.0F;
        float pcy = oy + 42.0F;
        float rx = 50.0F;
        float ry = 17.0F;
        float tilt = -0.22F;
        float orbitAng = animSeconds * 0.95F;
        float sinA = Mth.sin(orbitAng);
        float cosA = Mth.cos(orbitAng);
        float sx = pcx + (cosA * rx * Mth.cos(tilt) - sinA * ry * Mth.sin(tilt));
        float sy = pcy + (cosA * rx * Mth.sin(tilt) + sinA * ry * Mth.cos(tilt));
        boolean behind = sinA < 0.0F;

        // Back dashed orbit half
        GCGuiTheme.drawEllipseArc(graphics, pcx, pcy, rx, ry, tilt, Mth.PI, Mth.TWO_PI, 24, true, 0x4438D9F5);
        if (behind) {
            drawOrbitingStation(graphics, sx, sy, sinA, animSeconds);
        }
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.EARTH, Math.round(pcx) - 18, Math.round(pcy) - 18, 36, 36);
        // Front bright solid orbit half
        GCGuiTheme.drawEllipseArc(graphics, pcx, pcy, rx, ry, tilt, 0.0F, Mth.PI, 24, false, 0xD038D9F5);
        if (!behind) {
            drawOrbitingStation(graphics, sx, sy, sinA, animSeconds);
        }
        graphics.disableScissor();

        // Viewfinder corner brackets + caption
        graphics.fill(ox + 2, oy + 2, ox + 7, oy + 3, GCGuiTheme.CYAN);
        graphics.fill(ox + 2, oy + 2, ox + 3, oy + 7, GCGuiTheme.CYAN);
        graphics.fill(ox + ow - 7, oy + oh - 3, ox + ow - 2, oy + oh - 2, GCGuiTheme.CYAN);
        graphics.fill(ox + ow - 3, oy + oh - 7, ox + ow - 2, oy + oh - 2, GCGuiTheme.CYAN);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("CORPO: TERRA (LEO)"), ox + 5, oy + oh - 9, 0xD88CD2F5, 0.68F, 0, ow - 12);

        // Right: PARÂMETROS ORBITAIS (8 live telemetry rows)
        int tx = bx + 143;
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("PARÂMETROS ORBITAIS"), tx, by + 18, GCGuiTheme.CYAN, 0.74F, 0, 134);
        graphics.fill(tx, by + 25, tx + 134, by + 26, 0xFF223349);

        int netEnergy = this.menu.energyGenPerTick - this.menu.energyUsePerTick;
        long o2GenMbS = Math.round((this.menu.oxygenGenPerTick * 20.0D) / 81.0D);
        long o2UseMbS = Math.round((this.menu.oxygenUsePerTick * 20.0D) / 81.0D);
        boolean sealedOk = this.menu.sealedSealerCount > 0;

        drawParamRow(graphics, tx, by + 29, "ESTAÇÃO", this.menu.stationName.isEmpty() ? "Station" : this.menu.stationName, GCGuiTheme.TEXT_PRIMARY);
        drawParamRow(graphics, tx, by + 38, "TEMPO ÓRBITA", formatOrbitDuration(this.menu.orbitSeconds), GCGuiTheme.CYAN);
        drawParamRow(graphics, tx, by + 47, "VELOCIDADE", "7.66 km/s", GCGuiTheme.TEXT_PRIMARY);
        drawParamRow(graphics, tx, by + 56, "ENERGIA", String.format(Locale.ROOT, "+%d / -%d gJ/t", this.menu.energyGenPerTick, this.menu.energyUsePerTick), netEnergy >= 0 ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL);
        drawParamRow(graphics, tx, by + 65, "OXIGÊNIO", String.format(Locale.ROOT, "+%d / -%d mB/s", o2GenMbS, o2UseMbS), o2GenMbS >= o2UseMbS ? GCGuiTheme.CYAN : GCGuiTheme.AMBER_HOT);
        drawParamRow(graphics, tx, by + 74, "DOCAS", this.menu.dockedRocketCount + " / " + this.menu.dockingPortCount + " ATIVAS", GCGuiTheme.AMBER_HOT);
        drawParamRow(graphics, tx, by + 83, "HERMETICIDADE", sealedOk ? (this.menu.sealedSealerCount + "/" + this.menu.totalSealerCount + " SELADO") : "DESPRESSURIZ.", sealedOk ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL);
        drawParamRow(graphics, tx, by + 92, "ACESSO", this.menu.stationPublic ? "PÚBLICO" : "PRIVADO", this.menu.stationPublic ? GCGuiTheme.EMERALD : GCGuiTheme.CYAN);
    }

    private void drawOrbitingStation(GuiGraphics graphics, float sx, float sy, float sinA, float animSeconds) {
        float sc = 0.85F + 0.25F * ((sinA + 1.0F) * 0.5F);
        int sw = Math.round(22.0F * sc);
        int sh = Math.round(12.0F * sc);
        int ix = Math.round(sx - sw * 0.5F);
        int iy = Math.round(sy - sh * 0.5F);
        GCGuiTheme.drawBlendedSpriteScaled(graphics, GCGuiSprites.STATION_MINI, ix, iy, sw, sh, 22, 12);
        if (Mth.sin(animSeconds * 7.0F) > 0.0F) {
            graphics.fill(Math.round(sx), iy - 1, Math.round(sx) + 2, iy + 1, GCGuiTheme.EMERALD);
        }
    }

    private void drawParamRow(GuiGraphics graphics, int tx, int y, String key, String value, int valueColor) {
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(key), tx, y, GCGuiTheme.TEXT_MUTED, 0.68F, 0, 62);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(value), tx + 134, y, valueColor, 0.68F, 2, 72);
    }

    private void renderSystemsTab(GuiGraphics graphics, int bx, int by, int mouseX, int mouseY, float animSeconds) {
        // Left: Animated Station Systems Diagram (104x85)
        int sx = bx + 4;
        int sy = by + 17;
        int sw = 104;
        int sh = 85;
        graphics.fill(sx, sy, sx + sw, sy + sh, 0xFF050911);
        GCGuiTheme.drawOutline(graphics, sx, sy, sw, sh, 0xFF1E3148);
        graphics.enableScissor(sx + 1, sy + 1, sx + sw - 1, sy + sh - 1);
        GCGuiTheme.drawStarfield(graphics, sx, sy, sw, sh, 33, 30, animSeconds);

        float scx = sx + 52.0F;
        float scy = sy + 41.0F;
        // Pulsing indigo radiation shield ring
        GCGuiTheme.drawEllipseArc(graphics, scx, scy, 33.0F, 33.0F, 0.0F, 0.0F, Mth.TWO_PI, 28, true, 0xBB9B8CFF);
        // Expanding emerald artificial gravity wave
        float gravR = 14.0F + ((animSeconds * 11.0F) % 15.0F);
        GCGuiTheme.drawEllipseOutline(graphics, scx, scy, gravR, gravR, 0.0F, 24, 0x803AD984);
        // Hovering large station sprite (54x30)
        int bob = Math.round(Mth.sin(animSeconds * 1.8F) * 1.5F);
        GCGuiTheme.drawBlendedSpriteScaled(graphics, GCGuiSprites.STATION_MINI, Math.round(scx) - 27, Math.round(scy) - 15 + bob, 54, 30, 22, 12);
        graphics.disableScissor();

        boolean sealed = this.menu.sealedSealerCount > 0;
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(sealed ? "ATMOSFERA: SELADA" : "ATMOSFERA: VÁCUO"),
                sx + sw / 2, sy + sh - 9, sealed ? GCGuiTheme.CYAN : GCGuiTheme.CORAL, 0.68F, 1, sw - 6);

        // Right: 3 System Telemetry & Config Cards + Live Power Bar (rx=bx+113, w=164)
        int rx = bx + 113;
        int rw = 164;

        // Card 1: Suporte à Vida O2
        long o2GenMbS = Math.round((this.menu.oxygenGenPerTick * 20.0D) / 81.0D);
        long o2UseMbS = Math.round((this.menu.oxygenUsePerTick * 20.0D) / 81.0D);
        drawSystemCard(graphics, rx, by + 17, rw, 18, "SUPORTE À VIDA (O₂)",
                this.menu.sealedSealerCount + "/" + this.menu.totalSealerCount + " seladores • +" + o2GenMbS + "/-" + o2UseMbS + " mB/s",
                sealed ? "ON" : "OFF", sealed, GCGuiTheme.CYAN);

        // Card 2: Rede Orbital & Docas
        boolean hasDocks = this.menu.dockingPortCount > 0;
        drawSystemCard(graphics, rx, by + 37, rw, 18, "PORTAS DE DOCAGEM",
                this.menu.dockedRocketCount + " acoplada(s) • " + this.menu.dockingPortCount + " instalada(s)",
                hasDocks ? "OK" : "0", hasDocks, GCGuiTheme.EMERALD);

        // Card 3: Callsign / Rename inline control
        int cy = by + 57;
        graphics.fill(rx, cy, rx + rw, cy + 18, 0xFF101C2A);
        GCGuiTheme.drawOutline(graphics, rx, cy, rw, 18, this.nameInputFocused ? GCGuiTheme.CYAN : 0xFF2A3B52);
        graphics.fill(rx + 4, cy + 3, rx + 116, cy + 15, 0xFF060B12);
        GCGuiTheme.drawOutline(graphics, rx + 4, cy + 3, 112, 12, this.nameInputFocused ? GCGuiTheme.CYAN : 0xFF283A52);
        String shown = this.nameDraft + (this.nameInputFocused && ((Util.getMillis() / 500L) % 2L == 0L) ? "_" : "");
        graphics.drawString(this.font, trimTailToWidth(shown, 106), rx + 7, cy + 5, GCGuiTheme.TEXT_PRIMARY, false);
        drawSmallBtn(graphics, rx + 119, cy + 3, 41, 12, "SALVAR", mouseX, mouseY, this.menu.canManage, GCGuiTheme.EMERALD);

        // Bottom Power Balance Box (by+79, 164x23)
        int gen = Math.max(0, this.menu.energyGenPerTick);
        int cons = Math.max(0, this.menu.energyUsePerTick);
        graphics.fill(rx, by + 79, rx + rw, by + 102, 0xFF080E17);
        GCGuiTheme.drawOutline(graphics, rx, by + 79, rw, 23, 0xFF223349);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("GERAÇÃO: +" + gen + " gJ/t"), rx + 5, by + 82, GCGuiTheme.EMERALD, 0.68F, 0, 80);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("USO: -" + cons + " gJ/t"), rx + rw - 5, by + 82, GCGuiTheme.AMBER_HOT, 0.68F, 2, 76);
        graphics.fill(rx + 5, by + 92, rx + rw - 5, by + 98, 0xFF131D2B);
        float loadRatio = gen <= 0 ? (cons > 0 ? 1.0F : 0.0F) : Mth.clamp((float) cons / (float) gen, 0.0F, 1.0F);
        int barFill = Math.round((rw - 10) * loadRatio);
        if (barFill > 0) {
            graphics.fill(rx + 5, by + 92, rx + 5 + barFill, by + 98, loadRatio > 0.85F ? GCGuiTheme.CORAL : GCGuiTheme.CYAN);
        }
    }

    private void drawSystemCard(GuiGraphics g, int x, int y, int w, int h, String title, String sub, String pill, boolean on, int accent) {
        g.fill(x, y, x + w, y + h, on ? 0xFF102030 : 0xFF0D121B);
        GCGuiTheme.drawOutline(g, x, y, w, h, on ? accent : 0xFF2A364A);
        g.fill(x + 4, y + 4, x + 8, y + h - 4, on ? accent : 0xFF2E394A);
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(title), x + 12, y + 3, on ? GCGuiTheme.TEXT_PRIMARY : GCGuiTheme.TEXT_MUTED, 0.68F, 0, w - 42);
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(sub), x + 12, y + 10, on ? accent : GCGuiTheme.TEXT_MUTED, 0.64F, 0, w - 42);
        g.fill(x + w - 26, y + 4, x + w - 5, y + 14, on ? 0xFF184231 : 0xFF26181C);
        GCGuiTheme.drawOutline(g, x + w - 26, y + 4, 21, 10, on ? accent : GCGuiTheme.CORAL);
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(pill), x + w - 15, y + 6, on ? accent : GCGuiTheme.CORAL, 0.68F, 1, 19);
    }

    private void renderDockingTab(GuiGraphics graphics, int bx, int by, int mouseX, int mouseY) {
        int lx = bx + 4;
        int ly = by + 17;
        int totalPorts = this.menu.dockingPortCount;
        int docked = this.menu.dockedRocketCount;
        int totalRows = Math.max(4, totalPorts);
        int maxDockScroll = Math.max(0, totalRows - 4);
        this.dockScrollOffset = Mth.clamp(this.dockScrollOffset, 0, maxDockScroll);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("DOCAS CONECTADAS (" + totalPorts + ")"), lx + 2, ly, GCGuiTheme.CYAN, 0.72F, 0, 128);

        for (int row = 0; row < 4; row++) {
            int i = this.dockScrollOffset + row;
            int dy = ly + 9 + row * 19;
            boolean exists = i < totalPorts;
            boolean isDocked = i < docked;
            boolean sel = this.selectedDockIdx == i;
            boolean hov = inBox(mouseX, mouseY, lx, dy, 128, 17);
            int dCol = isDocked ? GCGuiTheme.EMERALD : (exists ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED);
            String stTxt = isDocked ? "ACOPLADO" : (exists ? "DISPONÍVEL" : "VAZIO");
            String tagTxt = isDocked ? "FOGUETE ATIVO" : (exists ? "LIVRE" : "SEM PORTA");

            graphics.fill(lx, dy, lx + 128, dy + 17, sel ? 0xFF183047 : (hov ? 0xFF122234 : 0xFF0D1521));
            GCGuiTheme.drawOutline(graphics, lx, dy, 128, 17, sel ? GCGuiTheme.CYAN : 0xFF22334A);
            graphics.fill(lx + 1, dy + 1, lx + 4, dy + 16, dCol);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("DOCA #" + String.format("%02d", i + 1)), lx + 8, dy + 3, GCGuiTheme.TEXT_PRIMARY, 0.70F, 0, 62);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(tagTxt), lx + 8, dy + 10, dCol, 0.62F, 0, 68);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(stTxt), lx + 124, dy + 6, dCol, 0.64F, 2, 50);
        }

        // Interactive draggable scrollbar track (lx+131, ly+9, 5x74)
        int sbX = lx + 131;
        int sbY = ly + 9;
        int sbH = 74;
        graphics.fill(sbX, sbY, sbX + 5, sbY + sbH, 0xFF0E1622);
        GCGuiTheme.drawOutline(graphics, sbX, sbY, 5, sbH, 0xFF24354C);
        int thumbH = maxDockScroll > 0 ? Math.max(14, (sbH - 2) * 4 / totalRows) : 20;
        float dockFrac = maxDockScroll > 0
                ? ((float) this.dockScrollOffset / (float) maxDockScroll)
                : ((float) Mth.clamp(this.selectedDockIdx, 0, 3) / 3.0F);
        int thumbY = sbY + 1 + Math.round((sbH - 2 - thumbH) * dockFrac);
        graphics.fill(sbX + 1, thumbY, sbX + 4, thumbY + thumbH, this.draggingScrollBar == 1 ? 0xFFFFFFFF : GCGuiTheme.CYAN);

        // Right Selected Dock Inspector (rx=bx+144, ly+9, 133x74)
        boolean selExists = this.selectedDockIdx < totalPorts;
        boolean selDocked = this.selectedDockIdx < docked;
        int sCol = selDocked ? GCGuiTheme.EMERALD : (selExists ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED);
        int rx = bx + 144;
        graphics.fill(rx, ly + 9, rx + 133, ly + 83, 0xFF0A121D);
        GCGuiTheme.drawOutline(graphics, rx, ly + 9, 133, 74, sCol);

        String title = "DOCA #0" + (this.selectedDockIdx + 1) + " • " + (selDocked ? "ACOPLADO" : (selExists ? "LIVRE" : "OFFLINE"));
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(title), rx + 6, ly + 14, sCol, 0.74F, 0, 121);
        graphics.fill(rx + 6, ly + 23, rx + 127, ly + 24, 0xFF223349);

        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("NAVE: " + (selDocked ? "FOGUETE ORBITAL" : "NENHUMA")), rx + 6, ly + 29, GCGuiTheme.TEXT_PRIMARY, 0.70F, 0, 121);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("PORTAS TOTAIS: " + totalPorts), rx + 6, ly + 40, GCGuiTheme.TEXT_MUTED, 0.68F, 0, 121);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("ACOPLADOS: " + docked), rx + 6, ly + 51, GCGuiTheme.AMBER_HOT, 0.68F, 0, 121);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("ESTAÇÃO: " + (this.menu.stationName.isEmpty() ? "-" : this.menu.stationName)), rx + 6, ly + 66, GCGuiTheme.CYAN, 0.68F, 0, 121);
    }

    private void renderCrewTab(GuiGraphics graphics, int bx, int by, int mouseX, int mouseY) {
        int lx = bx + 5;
        int ly = by + 17;

        // Add player input field (124x15) + [+ ADICIONAR] (50x15)
        graphics.fill(lx, ly, lx + 124, ly + 15, 0xFF070C14);
        GCGuiTheme.drawOutline(graphics, lx, ly, 124, 15, this.teamInputFocused ? GCGuiTheme.CYAN : 0xFF2E4461);
        String shown = this.teamDraft + (this.teamInputFocused && ((Util.getMillis() / 500L) % 2L == 0L) ? "_" : "");
        if (shown.isEmpty() && !this.teamInputFocused) {
            GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable("ui.galacticraft.station_controller.player_hint"), lx + 5, ly + 5, 0xFF566A85, 0.72F, 0, 114);
        } else {
            graphics.drawString(this.font, trimTailToWidth(shown, 114), lx + 5, ly + 4, GCGuiTheme.TEXT_PRIMARY, false);
        }
        drawSmallBtn(graphics, lx + 127, ly, 50, 15, "+ ADICIONAR", mouseX, mouseY, this.menu.canManage, GCGuiTheme.EMERALD);

        // Crew roster cards (Owner + Trusted players, 3 visible rows)
        List<String> rosterNames = new ArrayList<>();
        List<Boolean> rosterOwner = new ArrayList<>();
        if (!this.menu.ownerName.isEmpty()) {
            rosterNames.add(this.menu.ownerName);
            rosterOwner.add(true);
        }
        for (String name : this.menu.trustedNames) {
            if (!name.equalsIgnoreCase(this.menu.ownerName)) {
                rosterNames.add(name);
                rosterOwner.add(false);
            }
        }

        int total = rosterNames.size();
        this.teamScrollOffset = Math.max(0, Math.min(this.teamScrollOffset, Math.max(0, total - 3)));
        for (int row = 0; row < 3; row++) {
            int idx = this.teamScrollOffset + row;
            if (idx >= total) {
                break;
            }
            int cy = ly + 20 + row * 22;
            String member = rosterNames.get(idx);
            boolean isOwner = rosterOwner.get(idx);
            graphics.fill(lx, cy, lx + 177, cy + 19, 0xFF0D1521);
            GCGuiTheme.drawOutline(graphics, lx, cy, 177, 19, 0xFF22334A);
            drawPixelAvatar(graphics, lx + 4, cy + 3, member.hashCode());
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(member), lx + 22, cy + 6, GCGuiTheme.TEXT_PRIMARY, 0.80F, 0, 96);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(isOwner ? "DONO" : "MEMBRO"), lx + 150, cy + 6, isOwner ? GCGuiTheme.AMBER_HOT : GCGuiTheme.TEXT_MUTED, 0.68F, 2, 42);
            if (!isOwner && this.menu.canManage) {
                drawSmallBtn(graphics, lx + 158, cy + 4, 14, 11, "X", mouseX, mouseY, true, GCGuiTheme.CORAL);
            }
        }

        // Right: ACESSO ORBITAL Panel (bx+187, ly, 90x84)
        int sx = bx + 187;
        graphics.fill(sx, ly, sx + 90, ly + 84, 0xFF0B121D);
        GCGuiTheme.drawOutline(graphics, sx, ly, 90, 84, 0xFF22334A);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("ACESSO ORBITAL"), sx + 45, ly + 5, GCGuiTheme.CYAN, 0.70F, 1, 82);

        drawAccessOption(graphics, sx + 6, ly + 19, 78, 16, "PÚBLICO", this.menu.stationPublic, mouseX, mouseY, this.menu.canManage);
        drawAccessOption(graphics, sx + 6, ly + 39, 78, 16, "PRIVADO", !this.menu.stationPublic, mouseX, mouseY, this.menu.canManage);

        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("EQUIPE: " + this.menu.trustedNames.size()), sx + 45, ly + 62, GCGuiTheme.TEXT_MUTED, 0.70F, 1, 80);
        if (total > 3) {
            drawSmallBtn(graphics, sx + 12, ly + 71, 30, 10, "^", mouseX, mouseY, this.teamScrollOffset > 0, GCGuiTheme.CYAN);
            drawSmallBtn(graphics, sx + 48, ly + 71, 30, 10, "v", mouseX, mouseY, (this.teamScrollOffset + 3) < total, GCGuiTheme.CYAN);
        }
    }

    private void drawAccessOption(GuiGraphics g, int x, int y, int w, int h, String label, boolean selected, int mx, int my, boolean enabled) {
        boolean hov = enabled && inBox(mx, my, x, y, w, h);
        g.fill(x, y, x + w, y + h, selected ? 0xFF184231 : (hov ? 0xFF182638 : 0xFF111A26));
        GCGuiTheme.drawOutline(g, x, y, w, h, selected ? GCGuiTheme.EMERALD : (hov ? GCGuiTheme.CYAN : 0xFF283A52));
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(label), x + w / 2, y + 5, selected ? GCGuiTheme.EMERALD : GCGuiTheme.TEXT_MUTED, 0.72F, 1, w - 6);
    }

    private static void drawPixelAvatar(GuiGraphics g, int x, int y, int seed) {
        int face = (seed & 1) == 0 ? 0xFFC69572 : 0xFFE0B28F;
        int hair = (seed & 2) == 0 ? 0xFF3B281A : 0xFF283042;
        int eye = (seed & 4) == 0 ? 0xFF3B4DB5 : 0xFF3B8C46;
        g.fill(x, y, x + 12, y + 12, face);
        g.fill(x, y, x + 12, y + 3, hair);
        g.fill(x, y + 3, x + 2, y + 5, hair);
        g.fill(x + 10, y + 3, x + 12, y + 5, hair);
        g.fill(x + 2, y + 5, x + 4, y + 7, 0xFFFFFFFF);
        g.fill(x + 3, y + 5, x + 4, y + 7, eye);
        g.fill(x + 8, y + 5, x + 10, y + 7, 0xFFFFFFFF);
        g.fill(x + 8, y + 5, x + 9, y + 7, eye);
        g.fill(x + 4, y + 9, x + 8, y + 10, 0xFF7A4E38);
        GCGuiTheme.drawOutline(g, x - 1, y - 1, 14, 14, 0xFF2E3F57);
    }

    private void renderLogsTab(GuiGraphics graphics, int bx, int by, int mouseX, int mouseY) {
        int lx = bx + 5;
        int ly = by + 17;

        // 5 Category Filter Pills
        for (int i = 0; i < LOG_CATS.length; i++) {
            int cx = lx + i * 54;
            boolean sel = this.logCatIdx == i;
            boolean hov = inBox(mouseX, mouseY, cx, ly, 52, 11);
            graphics.fill(cx, ly, cx + 52, ly + 11, sel ? 0xFF1A364C : (hov ? 0xFF142436 : 0xFF0E1622));
            GCGuiTheme.drawOutline(graphics, cx, ly, 52, 11, sel ? GCGuiTheme.CYAN : 0xFF24354C);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(LOG_CATS[i]), cx + 26, ly + 3, sel ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED, 0.66F, 1, 48);
        }

        // Event log viewport (266x52)
        graphics.fill(lx, ly + 14, lx + 266, ly + 66, 0xFF070C14);
        GCGuiTheme.drawOutline(graphics, lx, ly + 14, 266, 52, 0xFF1F3148);

        List<LogEntry> entries = buildLiveLogs();
        String activeCat = LOG_CATS[this.logCatIdx];
        List<LogEntry> allFiltered = this.logsCleared ? List.of() : entries.stream()
                .filter(e -> "TODOS".equals(activeCat) || e.cat().equals(activeCat))
                .toList();
        int maxLogScroll = Math.max(0, allFiltered.size() - 4);
        this.logScrollOffset = Mth.clamp(this.logScrollOffset, 0, maxLogScroll);

        if (allFiltered.isEmpty()) {
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("Nenhum evento registrado nesta categoria."), lx + 133, ly + 36, GCGuiTheme.TEXT_MUTED, 0.72F, 1, 250);
        } else {
            for (int row = 0; row < 4 && (this.logScrollOffset + row) < allFiltered.size(); row++) {
                LogEntry e = allFiltered.get(this.logScrollOffset + row);
                int ry = ly + 17 + row * 12;
                graphics.fill(lx + 4, ry, lx + 34, ry + 9, 0xFF121C2A);
                GCGuiTheme.drawOutline(graphics, lx + 4, ry, 30, 9, e.color());
                GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(e.sev()), lx + 19, ry + 2, e.color(), 0.62F, 1, 26);
                GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(e.msg()), lx + 38, ry + 1, GCGuiTheme.TEXT_PRIMARY, 0.70F, 0, 224);
            }
        }

        // Interactive draggable log scrollbar (lx+267, ly+14, 5x52)
        int lsbX = lx + 267;
        int lsbY = ly + 14;
        int lsbH = 52;
        graphics.fill(lsbX, lsbY, lsbX + 5, lsbY + lsbH, 0xFF0E1622);
        GCGuiTheme.drawOutline(graphics, lsbX, lsbY, 5, lsbH, 0xFF24354C);
        int lThumbH = maxLogScroll > 0 ? Math.max(12, (lsbH - 2) * 4 / allFiltered.size()) : (lsbH - 2);
        int lThumbY = lsbY + 1 + (maxLogScroll > 0 ? Math.round((lsbH - 2 - lThumbH) * ((float) this.logScrollOffset / (float) maxLogScroll)) : 0);
        graphics.fill(lsbX + 1, lThumbY, lsbX + 4, lThumbY + lThumbH, this.draggingScrollBar == 2 ? 0xFFFFFFFF : GCGuiTheme.CYAN);

        // Bottom Left: Clear/Restore Log Button
        drawSmallBtn(graphics, lx, ly + 70, 74, 14, this.logsCleared ? "RESTAURAR" : "LIMPAR LOG", mouseX, mouseY, true, GCGuiTheme.CYAN);

        // Bottom Right: Hazard-Striped 5-Second Hold-To-Deorbit Safety Bar (192x14)
        int dx = lx + 80;
        int dy = ly + 70;
        int dw = 192;
        int dh = 14;
        float progress = 0.0F;
        if (this.destroyHolding && this.menu.canManage) {
            boolean mouseStillDown = this.minecraft != null
                    && GLFW.glfwGetMouseButton(this.minecraft.getWindow().getWindow(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
            if (!mouseStillDown || !inBox(mouseX, mouseY, dx, dy, dw, dh)) {
                this.destroyHolding = false;
                this.destroyHoldStartMs = 0L;
            } else {
                long elapsedMs = Util.getMillis() - this.destroyHoldStartMs;
                progress = computeHoldProgress(elapsedMs);
                if (elapsedMs >= HOLD_CONFIRM_DURATION_MS && !this.destroySent) {
                    this.destroySent = true;
                    this.resetDestroyConfirm();
                    sendAction(
                            StationControllerActionPayload.ACTION_DESTROY_STATION,
                            StationControllerActionPayload.CONFIRM_DESTROY_TOKEN
                    );
                    if (this.minecraft != null) {
                        this.minecraft.setScreen(null);
                    }
                    return;
                }
            }
        }

        boolean dHov = this.menu.canManage && inBox(mouseX, mouseY, dx, dy, dw, dh);
        graphics.fill(dx, dy, dx + dw, dy + dh, this.destroyHolding ? 0xFF6B1C1C : (dHov ? 0xFF5A1A1E : 0xFF471515));
        if (progress > 0.0F) {
            int barW = Math.max(1, Math.min(dw - 2, Math.round((dw - 2) * progress)));
            graphics.fill(dx + 1, dy + 1, dx + 1 + barW, dy + dh - 1, 0xFFE53935);
        }
        // Yellow/black hazard caution strip along top edge
        for (int hx = 0; hx < dw; hx += 12) {
            int seg = Math.min(6, dw - hx);
            graphics.fill(dx + hx, dy, dx + hx + seg, dy + 2, 0xFFE0A826);
        }
        GCGuiTheme.drawOutline(graphics, dx, dy, dw, dh, progress > 0.0F ? GCGuiTheme.AMBER_HOT : GCGuiTheme.CORAL);

        String deorbitLabel;
        if (!this.menu.canManage) {
            deorbitLabel = "SOMENTE O DONO PODE DESORBITAR";
        } else if (this.destroyHolding) {
            double rem = Math.max(0.0D, (HOLD_CONFIRM_DURATION_MS - (Util.getMillis() - this.destroyHoldStartMs)) / 1000.0D);
            deorbitLabel = String.format(Locale.ROOT, "⚠ DESORBITANDO EM %.1fs...", rem);
        } else {
            deorbitLabel = "⚠ SEGURE 5s: DESORBITAR ESTAÇÃO";
        }
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(deorbitLabel), dx + dw / 2, dy + 5, 0xFFFFD4D4, 0.70F, 1, dw - 8);
    }

    private List<LogEntry> buildLiveLogs() {
        List<LogEntry> list = new ArrayList<>();
        if (this.menu.dockedRocketCount > 0) {
            list.add(new LogEntry("DOCAGEM", "OK", this.menu.dockedRocketCount + " foguete(s) acoplado(s) em " + this.menu.dockingPortCount + " porta(s)", GCGuiTheme.EMERALD));
        } else {
            list.add(new LogEntry("DOCAGEM", "INFO", this.menu.dockingPortCount + " porta(s) de docagem em prontidão", GCGuiTheme.CYAN));
        }
        if (this.menu.sealedSealerCount > 0) {
            list.add(new LogEntry("OXIGÊNIO", "OK", this.menu.sealedSealerCount + "/" + this.menu.totalSealerCount + " seladores mantendo atmosfera", GCGuiTheme.EMERALD));
        } else {
            list.add(new LogEntry("OXIGÊNIO", "AVISO", "Nenhum selador ativo — atmosfera em vácuo", GCGuiTheme.AMBER_HOT));
        }
        int netE = this.menu.energyGenPerTick - this.menu.energyUsePerTick;
        list.add(new LogEntry("ENERGIA", netE >= 0 ? "OK" : "CRIT",
                String.format(Locale.ROOT, "Balanço orbital: +%d / -%d gJ/t", this.menu.energyGenPerTick, this.menu.energyUsePerTick),
                netE >= 0 ? GCGuiTheme.CYAN : GCGuiTheme.CORAL));
        list.add(new LogEntry("ACESSO", "INFO",
                "Estação " + (this.menu.stationPublic ? "PÚBLICA" : "PRIVADA") + " • " + this.menu.trustedNames.size() + " membro(s)",
                GCGuiTheme.CYAN));
        long o2GenMbS = Math.round((this.menu.oxygenGenPerTick * 20.0D) / 81.0D);
        long o2UseMbS = Math.round((this.menu.oxygenUsePerTick * 20.0D) / 81.0D);
        list.add(new LogEntry("OXIGÊNIO", o2GenMbS >= o2UseMbS ? "INFO" : "AVISO",
                String.format(Locale.ROOT, "Fluxo O2: +%d / -%d mB/s", o2GenMbS, o2UseMbS),
                o2GenMbS >= o2UseMbS ? GCGuiTheme.CYAN : GCGuiTheme.AMBER_HOT));
        list.add(new LogEntry("ACESSO", "OK",
                "Comandante: " + (this.menu.ownerName.isEmpty() ? "-" : this.menu.ownerName) + " • Tempo: " + formatOrbitDuration(this.menu.orbitSeconds),
                GCGuiTheme.EMERALD));
        return list;
    }

    private void drawSmallBtn(GuiGraphics g, int x, int y, int w, int h, String label, int mx, int my, boolean enabled, int accent) {
        boolean hov = enabled && inBox(mx, my, x, y, w, h);
        GCGuiTheme.drawAerospaceButton(g, x, y, w, h, hov, enabled, enabled ? accent : 0xFF334155);
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(label), x + w / 2, y + (h - 6) / 2, enabled ? (hov ? 0xFFFFFFFF : accent) : GCGuiTheme.TEXT_MUTED, 0.68F, 1, w - 4);
    }

    private void resetDestroyConfirm() {
        this.destroyHolding = false;
        this.destroyHoldStartMs = 0L;
    }

    public static float computeHoldProgress(long elapsedMs) {
        if (elapsedMs <= 0L) {
            return 0.0F;
        }
        if (elapsedMs >= HOLD_CONFIRM_DURATION_MS) {
            return 1.0F;
        }
        return (float) elapsedMs / (float) HOLD_CONFIRM_DURATION_MS;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && this.menu.powered && this.menu.isStationDimension) {
            int bx = this.leftPos + OLED_X;
            int by = this.topPos + OLED_Y;

            // 5 Top Command Tabs
            for (int i = 0; i < TAB_LABELS.length; i++) {
                int tx = bx + 3 + i * 55;
                if (inBox(mouseX, mouseY, tx, by + 3, 53, 11)) {
                    this.activeTab = i;
                    this.nameInputFocused = false;
                    this.teamInputFocused = false;
                    this.resetDestroyConfirm();
                    this.playButtonSound();
                    return true;
                }
            }

            if (this.activeTab == TAB_SYSTEMS) {
                int rx = bx + 113;
                int cy = by + 57;
                this.nameInputFocused = inBox(mouseX, mouseY, rx + 4, cy + 3, 112, 12) && this.menu.canManage;
                if (this.nameInputFocused) {
                    return true;
                }
                if (this.menu.canManage && inBox(mouseX, mouseY, rx + 119, cy + 3, 41, 12)) {
                    sendAction(StationControllerActionPayload.ACTION_RENAME, this.nameDraft);
                    this.nameInputFocused = false;
                    this.playButtonSound();
                    return true;
                }
            } else if (this.activeTab == TAB_DOCKING) {
                int lx = bx + 4;
                int ly = by + 17;
                if (inBox(mouseX, mouseY, lx + 129, ly + 9, 9, 74)) {
                    this.draggingScrollBar = 1;
                    updateDockScrollFromMouse(mouseY, ly + 9, 74);
                    return true;
                }
                for (int row = 0; row < 4; row++) {
                    int dy = ly + 9 + row * 19;
                    if (inBox(mouseX, mouseY, lx, dy, 128, 17)) {
                        this.selectedDockIdx = this.dockScrollOffset + row;
                        this.playButtonSound();
                        return true;
                    }
                }
            } else if (this.activeTab == TAB_CREW) {
                int lx = bx + 5;
                int ly = by + 17;
                this.teamInputFocused = inBox(mouseX, mouseY, lx, ly, 124, 15) && this.menu.canManage;
                if (this.teamInputFocused) {
                    return true;
                }
                if (this.menu.canManage && inBox(mouseX, mouseY, lx + 127, ly, 50, 15)) {
                    if (!this.teamDraft.trim().isEmpty()) {
                        sendAction(StationControllerActionPayload.ACTION_TRUST_PLAYER, this.teamDraft.trim());
                        this.teamDraft = "";
                    }
                    this.teamInputFocused = false;
                    this.playButtonSound();
                    return true;
                }
                // Access toggles on right panel
                int sx = bx + 187;
                if (this.menu.canManage && inBox(mouseX, mouseY, sx + 6, ly + 19, 78, 16) && !this.menu.stationPublic) {
                    sendAction(StationControllerActionPayload.ACTION_TOGGLE_VISIBILITY, "");
                    this.playButtonSound();
                    return true;
                }
                if (this.menu.canManage && inBox(mouseX, mouseY, sx + 6, ly + 39, 78, 16) && this.menu.stationPublic) {
                    sendAction(StationControllerActionPayload.ACTION_TOGGLE_VISIBILITY, "");
                    this.playButtonSound();
                    return true;
                }
                // Crew list scroll & remove buttons
                List<String> rosterNames = new ArrayList<>();
                List<Boolean> rosterOwner = new ArrayList<>();
                if (!this.menu.ownerName.isEmpty()) {
                    rosterNames.add(this.menu.ownerName);
                    rosterOwner.add(true);
                }
                for (String name : this.menu.trustedNames) {
                    if (!name.equalsIgnoreCase(this.menu.ownerName)) {
                        rosterNames.add(name);
                        rosterOwner.add(false);
                    }
                }
                if (inBox(mouseX, mouseY, sx + 12, ly + 71, 30, 10) && this.teamScrollOffset > 0) {
                    this.teamScrollOffset--;
                    this.playButtonSound();
                    return true;
                }
                if (inBox(mouseX, mouseY, sx + 48, ly + 71, 30, 10) && (this.teamScrollOffset + 3) < rosterNames.size()) {
                    this.teamScrollOffset++;
                    this.playButtonSound();
                    return true;
                }
                if (this.menu.canManage) {
                    for (int row = 0; row < 3; row++) {
                        int idx = this.teamScrollOffset + row;
                        if (idx >= rosterNames.size()) {
                            break;
                        }
                        if (!rosterOwner.get(idx)) {
                            int cy = ly + 20 + row * 22;
                            if (inBox(mouseX, mouseY, lx + 158, cy + 4, 14, 11)) {
                                sendAction(StationControllerActionPayload.ACTION_DISTRUST_PLAYER, rosterNames.get(idx));
                                this.playButtonSound();
                                return true;
                            }
                        }
                    }
                }
            } else if (this.activeTab == TAB_LOGS) {
                int lx = bx + 5;
                int ly = by + 17;
                if (inBox(mouseX, mouseY, lx + 265, ly + 14, 9, 52)) {
                    this.draggingScrollBar = 2;
                    updateLogScrollFromMouse(mouseY, ly + 14, 52);
                    return true;
                }
                for (int i = 0; i < LOG_CATS.length; i++) {
                    int cx = lx + i * 54;
                    if (inBox(mouseX, mouseY, cx, ly, 52, 11)) {
                        this.logCatIdx = i;
                        this.logScrollOffset = 0;
                        this.playButtonSound();
                        return true;
                    }
                }
                if (inBox(mouseX, mouseY, lx, ly + 70, 74, 14)) {
                    this.logsCleared = !this.logsCleared;
                    this.playButtonSound();
                    return true;
                }
                if (this.menu.canManage && inBox(mouseX, mouseY, lx + 80, ly + 70, 192, 14)) {
                    this.destroyHolding = true;
                    this.destroyHoldStartMs = Util.getMillis();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void updateDockScrollFromMouse(double mouseY, int sbY, int sbH) {
        int totalRows = Math.max(4, this.menu.dockingPortCount);
        int maxDockScroll = Math.max(0, totalRows - 4);
        float frac = Mth.clamp((float) ((mouseY - sbY) / Math.max(1.0, sbH)), 0.0F, 1.0F);
        if (maxDockScroll > 0) {
            this.dockScrollOffset = Math.round(frac * maxDockScroll);
        } else {
            this.selectedDockIdx = Math.round(frac * 3.0F);
        }
    }

    private void updateLogScrollFromMouse(double mouseY, int sbY, int sbH) {
        String activeCat = LOG_CATS[this.logCatIdx];
        int total = this.logsCleared ? 0 : (int) buildLiveLogs().stream()
                .filter(e -> "TODOS".equals(activeCat) || e.cat().equals(activeCat))
                .count();
        int maxScroll = Math.max(0, total - 4);
        float frac = Mth.clamp((float) ((mouseY - sbY) / Math.max(1.0, sbH)), 0.0F, 1.0F);
        this.logScrollOffset = Math.round(frac * maxScroll);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0 && this.draggingScrollBar == 1 && this.activeTab == TAB_DOCKING) {
            updateDockScrollFromMouse(mouseY, this.topPos + OLED_Y + 26, 74);
            return true;
        }
        if (button == 0 && this.draggingScrollBar == 2 && this.activeTab == TAB_LOGS) {
            updateLogScrollFromMouse(mouseY, this.topPos + OLED_Y + 31, 52);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.menu.powered && this.menu.isStationDimension
                && inBox(mouseX, mouseY, this.leftPos + OLED_X, this.topPos + OLED_Y, OLED_W, OLED_H)) {
            int delta = scrollY > 0 ? -1 : 1;
            if (this.activeTab == TAB_DOCKING) {
                int maxDockScroll = Math.max(0, Math.max(4, this.menu.dockingPortCount) - 4);
                if (maxDockScroll > 0) {
                    this.dockScrollOffset = Mth.clamp(this.dockScrollOffset + delta, 0, maxDockScroll);
                } else {
                    this.selectedDockIdx = Mth.clamp(this.selectedDockIdx + delta, 0, 3);
                }
                return true;
            }
            if (this.activeTab == TAB_CREW) {
                int total = this.menu.trustedNames.size() + (this.menu.ownerName.isEmpty() ? 0 : 1);
                this.teamScrollOffset = Mth.clamp(this.teamScrollOffset + delta, 0, Math.max(0, total - 3));
                return true;
            }
            if (this.activeTab == TAB_LOGS) {
                String activeCat = LOG_CATS[this.logCatIdx];
                int total = this.logsCleared ? 0 : (int) buildLiveLogs().stream()
                        .filter(e -> "TODOS".equals(activeCat) || e.cat().equals(activeCat))
                        .count();
                this.logScrollOffset = Mth.clamp(this.logScrollOffset + delta, 0, Math.max(0, total - 4));
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && this.draggingScrollBar != 0) {
            this.draggingScrollBar = 0;
        }
        if (button == 0 && this.destroyHolding) {
            this.destroyHolding = false;
            this.destroyHoldStartMs = 0L;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.nameInputFocused || this.teamInputFocused) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                this.nameInputFocused = false;
                this.teamInputFocused = false;
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                if (this.nameInputFocused) {
                    sendAction(StationControllerActionPayload.ACTION_RENAME, this.nameDraft);
                    this.nameInputFocused = false;
                } else if (this.teamInputFocused && !this.teamDraft.trim().isEmpty()) {
                    sendAction(StationControllerActionPayload.ACTION_TRUST_PLAYER, this.teamDraft.trim());
                    this.teamDraft = "";
                    this.teamInputFocused = false;
                }
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                if (this.nameInputFocused && !this.nameDraft.isEmpty()) {
                    this.nameDraft = this.nameDraft.substring(0, this.nameDraft.length() - 1);
                } else if (this.teamInputFocused && !this.teamDraft.isEmpty()) {
                    this.teamDraft = this.teamDraft.substring(0, this.teamDraft.length() - 1);
                }
                return true;
            }
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (this.nameInputFocused && StringUtil.isAllowedChatCharacter(codePoint)) {
            if (this.nameDraft.length() < 32) {
                this.nameDraft += codePoint;
            }
            return true;
        }
        if (this.teamInputFocused && StringUtil.isAllowedChatCharacter(codePoint)) {
            if (this.teamDraft.length() < 24) {
                this.teamDraft += codePoint;
            }
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    private void sendAction(byte action, String value) {
        ClientPlayNetworking.send(new StationControllerActionPayload(this.menu.blockPos, action, value));
    }

    public static String formatOrbitDuration(int totalSeconds) {
        int secs = Math.max(0, totalSeconds);
        int days = secs / 86400;
        int hours = (secs % 86400) / 3600;
        int minutes = (secs % 3600) / 60;
        int remSecs = secs % 60;
        if (days > 0) {
            return String.format(Locale.ROOT, "%dd %02dh %02dm", days, hours, minutes);
        }
        return String.format(Locale.ROOT, "%02dh %02dm %02ds", hours, minutes, remSecs);
    }

    private String trimTailToWidth(String value, int maxWidth) {
        String out = value;
        while (!out.isEmpty() && this.font.width(out) > maxWidth) {
            out = out.substring(1);
        }
        return out;
    }

    private static boolean inBox(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
