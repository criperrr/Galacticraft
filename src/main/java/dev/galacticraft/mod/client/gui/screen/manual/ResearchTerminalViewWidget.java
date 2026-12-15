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

package dev.galacticraft.mod.client.gui.screen.manual;

import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.research.AstroDiscovery;
import dev.galacticraft.mod.research.ClientResearchCache;
import dev.galacticraft.mod.research.ExperimentRecord;
import dev.galacticraft.mod.research.ResearchBranch;
import dev.galacticraft.mod.research.ResearchCatalog;
import dev.galacticraft.mod.research.ResearchMilestone;
import dev.galacticraft.mod.research.ResearchNode;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Exact 1:1 visual and interactive replica of {@code AerospaceRdTerminalScreen}'s 3-mode R&amp;D
 * interface embedded inside the Aerospace Tablet's Research app:
 * <ul>
 *   <li><b>360-deg Hexagonal Radial Constellation</b> (all 55 real {@link ResearchCatalog} nodes,
 *       pan/zoom, concentric T1..T6 Era rings, Earth core hub, 5 outer destination planets,
 *       animated white data pulses, and 5-branch filter pills)</li>
 *   <li><b>Science Archives</b> (planet filter strip + accordion experiment cards)</li>
 *   <li><b>Atlas &amp; CommNet</b> (live Solar System relay map + Fraunhofer spectroscopy bar)</li>
 *   <li><b>Right Engineering Inspector Column</b></li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class ResearchTerminalViewWidget {
    public static final int VIEW_TREE = 0;
    public static final int VIEW_ARCHIVES = 1;
    public static final int VIEW_ATLAS = 2;

    private static final float COL_STEP = 56.0F;
    private static final float ROW_STEP = 48.0F;
    private static final float HEX_BASE_RADIUS = 16.0F;
    private static final float DEFAULT_ZOOM = 0.44F;
    private static final float MIN_ZOOM = 0.12F;
    private static final float MAX_ZOOM = 1.45F;

    private static final String[] PLANET_FILTERS = {"ALL", "Earth", "Moon", "Mars", "Venus", "Orbit", "Outer"};

    private record AtlasBody(String id, String name, ResourceLocation sprite, int texSize, String grav, String temp, String day, String atmo, String lat, String sig, String spLabel, String iso) {
    }

    private static final List<AtlasBody> ATLAS_BODIES = List.of(
            new AtlasBody("venus", "VÊNUS", GCGuiSprites.VENUS, 28, "0.90g", "462 °C", "243d", "CO2 96%", "18ms", "94%", "+190 SP", "ISO 200 • 08s"),
            new AtlasBody("earth", "TERRA", GCGuiSprites.EARTH, 36, "1.00g", "15 °C", "24h", "N2 78% O2", "0ms", "100%", "+80 SP", "ISO 400 • 12s"),
            new AtlasBody("mars", "MARTE", GCGuiSprites.MARS, 28, "0.38g", "-63 °C", "24.6h", "CO2 95%", "42ms", "86%", "+140 SP", "ISO 800 • 28s"),
            new AtlasBody("jupiter", "JÚPITER", GCGuiSprites.JUPITER, 32, "2.36g", "-110 °C", "9.9h", "H2 89% He", "185ms", "58%", "+320 SP", "ISO 1600 • 64s")
    );

    private int activeView = VIEW_TREE;
    private int branchFilterIdx = 0;
    private @Nullable ResourceLocation selectedNodeId = ResearchCatalog.EARTH_PROTOTYPING;
    private @Nullable ResourceLocation pendingFocusNodeId = null;
    private float zoom = DEFAULT_ZOOM;
    private float panX = 0.0F;
    private float panY = 0.0F;
    private boolean panInited = false;
    private boolean draggingTree = false;
    private double dragStartMouseX;
    private double dragStartMouseY;
    private float dragStartPanX;
    private float dragStartPanY;

    private int planetFilterIdx = 0;
    private int archiveScroll = 0;
    private int expandedArchiveIdx = 0;
    private int selectedAtlasIdx = 2;

    // Last rendered bounds (reset cleanly on render)
    private int lastX, lastY, lastW, lastH;
    private int vpX, vpY, vpW, vpH;
    private int insX, insY, insW, insH;
    private @Nullable List<FormattedCharSequence> pendingTooltip = null;

    public void resetBounds() {
        this.lastW = 0;
        this.pendingTooltip = null;
    }

    public @Nullable List<FormattedCharSequence> takeTooltip() {
        List<FormattedCharSequence> out = this.pendingTooltip;
        this.pendingTooltip = null;
        return out;
    }

    public void focusNode(@NotNull ResourceLocation nodeId) {
        ResearchNode node = ResearchCatalog.get(nodeId);
        if (node == null) {
            return;
        }
        this.selectedNodeId = nodeId;
        this.activeView = VIEW_TREE;
        this.branchFilterIdx = 0;
        this.zoom = 0.68F;
        if (this.vpW > 0 && this.vpH > 0) {
            this.panX = this.vpW * 0.5F - node.gridX() * COL_STEP * this.zoom;
            this.panY = this.vpH * 0.5F - node.gridY() * ROW_STEP * this.zoom;
            this.panInited = true;
            this.pendingFocusNodeId = null;
        } else {
            this.pendingFocusNodeId = nodeId;
            this.panInited = false;
        }
    }

    public void render(
            @NotNull GuiGraphics graphics,
            @NotNull Font font,
            int x,
            int y,
            int w,
            int h,
            int mouseX,
            int mouseY,
            float animSeconds
    ) {
        this.lastX = x;
        this.lastY = y;
        this.lastW = w;
        this.lastH = h;
        this.pendingTooltip = null;

        this.insW = Mth.clamp(Math.round(w * 0.31F), 104, 140);
        this.vpX = x;
        this.vpY = y + 15;
        this.vpW = Math.max(80, w - this.insW - 5);
        this.vpH = Math.max(60, h - 15);
        this.insX = this.vpX + this.vpW + 5;
        this.insY = y;
        this.insW = w - this.vpW - 5;
        this.insH = h;

        if (!this.panInited) {
            ResearchNode focusNode = this.pendingFocusNodeId != null ? ResearchCatalog.get(this.pendingFocusNodeId) : null;
            if (focusNode != null) {
                this.panX = this.vpW * 0.5F - focusNode.gridX() * COL_STEP * this.zoom;
                this.panY = this.vpH * 0.5F - focusNode.gridY() * ROW_STEP * this.zoom;
                this.pendingFocusNodeId = null;
            } else {
                this.panX = this.vpW * 0.5F;
                this.panY = this.vpH * 0.5F;
            }
            this.panInited = true;
        }

        // Top 3 Mode Tabs (exact match to AerospaceRdTerminalScreen)
        int tabW = Math.max(24, (this.vpW - 6) / 3);
        drawTopTab(graphics, font, this.vpX, y, tabW, 12, "ÁRVORE 360°", this.activeView == VIEW_TREE, GCGuiTheme.CYAN, mouseX, mouseY);
        drawTopTab(graphics, font, this.vpX + tabW + 3, y, tabW, 12, "ARQUIVOS", this.activeView == VIEW_ARCHIVES, GCGuiTheme.EMERALD, mouseX, mouseY);
        drawTopTab(graphics, font, this.vpX + (tabW + 3) * 2, y, this.vpW - (tabW + 3) * 2, 12, "ATLAS & COMMNET", this.activeView == VIEW_ATLAS, GCGuiTheme.INDIGO, mouseX, mouseY);

        GCGuiTheme.drawOledPanel(graphics, this.vpX, this.vpY, this.vpW, this.vpH, GCGuiTheme.OLED_BORDER, false);
        switch (this.activeView) {
            case VIEW_TREE -> renderHexConstellationTree(graphics, font, mouseX, mouseY, animSeconds);
            case VIEW_ARCHIVES -> renderScienceArchives(graphics, font, mouseX, mouseY, animSeconds);
            case VIEW_ATLAS -> renderAtlasAndCommNet(graphics, font, mouseX, mouseY, animSeconds);
            default -> {
            }
        }

        renderInspectorPanel(graphics, font, mouseX, mouseY, animSeconds);
    }

    private void renderHexConstellationTree(GuiGraphics graphics, Font font, int mouseX, int mouseY, float animSeconds) {
        graphics.flush();
        graphics.enableScissor(this.vpX + 1, this.vpY + 1, this.vpX + this.vpW - 1, this.vpY + this.vpH - 1);
        try {
            graphics.fillGradient(this.vpX + 1, this.vpY + 1, this.vpX + this.vpW - 1, this.vpY + this.vpH - 1, 0xFF0A1628, 0xFF04070D);
            GCGuiTheme.drawStarfield(graphics, this.vpX + 1, this.vpY + 1, this.vpW - 2, this.vpH - 2, 29, 90, animSeconds);

            int hubX = worldToScreenX(0.0F);
            int hubY = worldToScreenY(0.0F);

            // Concentric Dashed Era Rings T1..T6
            float[] ringRadii = {130.0F, 265.0F, 415.0F, 575.0F, 740.0F, 905.0F};
            for (int ri = 0; ri < ringRadii.length; ri++) {
                int rPx = Math.round(ringRadii[ri] * this.zoom);
                if (rPx >= 12 && rPx <= 1600) {
                    GCGuiTheme.drawEllipseArc(graphics, hubX, hubY, rPx, rPx, 0.0F, 0.0F, Mth.TWO_PI, Math.min(84, Math.max(24, rPx / 4)), true, 0x2A38D9F5);
                    if (hubY - rPx - 6 >= this.vpY + 14 && hubY - rPx <= this.vpY + this.vpH - 14) {
                        GCGuiTheme.drawScaledText(graphics, font, Component.literal("T" + (ri + 1)), hubX, hubY - rPx - 7, 0x999BC6EE, 0.68F, 1, 18);
                    }
                }
            }

            // Radial spokes from Earth Core (0,0) to starter anchors
            for (ResourceLocation anchorId : List.of(ResearchCatalog.BASIC_OXYGEN_GEAR, ResearchCatalog.EARTH_LUNAR_EPHEMERIS)) {
                ResearchNode anchor = ResearchCatalog.get(anchorId);
                if (anchor != null) {
                    boolean anchorUnlocked = ClientResearchCache.isUnlocked(anchorId);
                    GCGuiTheme.drawSegment(graphics, hubX, hubY, nodeCenterX(anchor), nodeCenterY(anchor), 1, anchorUnlocked ? GCGuiTheme.EMERALD : 0x6638D9F5);
                }
            }

            // 5 Giant Destination Planets anchored past the outer tips of the 5 ResearchCatalog wings
            drawWingTipPlanet(graphics, font, 0.0F, -13.0F, 0.0F, -15.8F, GCGuiSprites.SOLAR_SUN, 26, 86.0F, "SOL • ENERGIA", GCGuiTheme.AMBER_HOT, animSeconds);
            drawWingTipPlanet(graphics, font, 14.0F, -3.0F, 16.8F, -3.6F, GCGuiSprites.VENUS, 28, 90.0F, "VÊNUS • METAL", 0xFFFF9E44, animSeconds);
            drawWingTipPlanet(graphics, font, 14.0F, 4.0F, 16.8F, 4.8F, GCGuiSprites.JUPITER, 32, 104.0F, "JÚPITER • AERO", GCGuiTheme.CYAN, animSeconds);
            drawWingTipPlanet(graphics, font, -15.0F, -3.0F, -17.8F, -3.6F, GCGuiSprites.MARS, 28, 92.0F, "MARTE • VIDA", GCGuiTheme.EMERALD, animSeconds);
            drawWingTipPlanet(graphics, font, -15.0F, 3.0F, -17.8F, 3.8F, GCGuiSprites.MOON, 26, 84.0F, "LUA • TRAJES", 0xFFC8D8EC, animSeconds);

            // Luminous prerequisite links + animated white traveling data pulses
            for (ResearchNode node : ResearchCatalog.allNodes()) {
                int ncx = nodeCenterX(node);
                int ncy = nodeCenterY(node);
                boolean nodeUnlocked = ClientResearchCache.isUnlocked(node.id());
                boolean nodeAvail = canResearchNow(node);

                for (ResourceLocation prereqId : node.prerequisites()) {
                    ResearchNode prereq = ResearchCatalog.get(prereqId);
                    if (prereq == null) {
                        continue;
                    }
                    int pcx = nodeCenterX(prereq);
                    int pcy = nodeCenterY(prereq);
                    boolean prereqUnlocked = ClientResearchCache.isUnlocked(prereqId);
                    int lineCol = (nodeUnlocked && prereqUnlocked) ? GCGuiTheme.EMERALD
                            : (prereqUnlocked ? node.branch().accentColor() : 0xFF24334A);

                    GCGuiTheme.drawSegment(graphics, pcx, pcy, ncx, ncy, 1, lineCol);
                    if (prereqUnlocked || nodeUnlocked || nodeAvail) {
                        float t = (animSeconds * 0.65F + Math.abs(node.gridX() * 0.17F + node.gridY() * 0.23F)) % 1.0F;
                        int px = Math.round(Mth.lerp(t, pcx, ncx));
                        int py = Math.round(Mth.lerp(t, pcy, ncy));
                        graphics.fill(px - 1, py - 1, px + 2, py + 2, 0xFFFFFFFF);
                    }
                }
            }

            // Central Earth Core Emblem at (0,0)
            int earthSz = Mth.clamp(Math.round(78.0F * this.zoom), 24, 92);
            GCGuiTheme.drawEllipseOutline(graphics, hubX, hubY, earthSz * 0.56F, earthSz * 0.56F, 0.0F, 24, 0x4438D9F5);
            GCGuiTheme.drawBlendedSpriteScaled(graphics, GCGuiSprites.EARTH, hubX - earthSz / 2, hubY - earthSz / 2, earthSz, earthSz, 36, 36);
            GCGuiTheme.drawScaledText(graphics, font, Component.literal("TERRA"), hubX, hubY + earthSz / 2 + 2, GCGuiTheme.CYAN, 0.74F, 1, 48);

            // All 55 real ResearchCatalog nodes as crisp HEXAGONS
            ResearchBranch activeBranchFilter = this.branchFilterIdx > 0 ? ResearchBranch.values()[this.branchFilterIdx - 1] : null;
            float hexR = Mth.clamp(HEX_BASE_RADIUS * this.zoom, 6.0F, 22.0F);
            int hitR = Math.max(6, Math.round(hexR));

            for (ResearchNode node : ResearchCatalog.allNodes()) {
                int ncx = nodeCenterX(node);
                int ncy = nodeCenterY(node);
                if (ncx + hitR < this.vpX || ncx - hitR > this.vpX + this.vpW || ncy + hitR < this.vpY || ncy - hitR > this.vpY + this.vpH) {
                    continue;
                }

                boolean branchMatched = activeBranchFilter == null || node.branch() == activeBranchFilter || (node.gridX() == 0 && node.gridY() == 0);
                boolean unlocked = ClientResearchCache.isUnlocked(node.id());
                boolean selected = node.id().equals(this.selectedNodeId);
                boolean canResearch = canResearchNow(node);
                boolean prereqsMet = arePrereqsMet(node);

                int col = !branchMatched ? 0xFF283446
                        : (unlocked ? GCGuiTheme.EMERALD
                        : (canResearch ? node.branch().accentColor()
                        : (prereqsMet ? GCGuiTheme.AMBER : 0xFF4A5970)));

                GCGuiTheme.drawHexagon(graphics, ncx + 1.0F, ncy + 2.0F, hexR, 0x99000000, 0);
                if (selected) {
                    GCGuiTheme.drawHexagon(graphics, ncx, ncy, hexR + 3.0F, 0x38FFFFFF, 0x99FFFFFF);
                }
                GCGuiTheme.drawHexagon(graphics, ncx, ncy, hexR, branchMatched ? 0xFF1A2434 : 0xFF0C121B, selected ? 0xFFFFFFFF : col);
                if (hexR >= 8.0F) {
                    GCGuiTheme.drawHexagon(graphics, ncx, ncy, hexR - 2.5F, 0xFF09101A, 0x22FFFFFF);
                }

                Item iconItem = BuiltInRegistries.ITEM.get(node.iconItemId());
                float iconScale = Mth.clamp(this.zoom * 1.05F, 0.40F, 0.95F);
                float iconDrawSize = 16.0F * iconScale;
                graphics.pose().pushPose();
                graphics.pose().translate(ncx - iconDrawSize * 0.5F, ncy - iconDrawSize * 0.5F, 0.0F);
                graphics.pose().scale(iconScale, iconScale, 1.0F);
                graphics.renderItem(new ItemStack(iconItem == Items.AIR ? Items.PAPER : iconItem), 0, 0);
                graphics.pose().popPose();

                if (node.hasMilestoneRequirement() && hexR >= 8.0F) {
                    boolean msDone = ClientResearchCache.hasMilestone(node.requiredMilestone());
                    graphics.fill(ncx - 1, Math.round(ncy - hexR) + 1, ncx + 2, Math.round(ncy - hexR) + 4, msDone ? GCGuiTheme.EMERALD : GCGuiTheme.AMBER_HOT);
                }

                if (inRect(mouseX, mouseY, this.vpX, this.vpY, this.vpW, this.vpH) && inRect(mouseX, mouseY, ncx - hitR, ncy - hitR, hitR * 2, hitR * 2)) {
                    List<Component> tip = new ArrayList<>();
                    tip.add(node.localizedTitle().copy().append(" [Era " + node.era() + "]").withStyle(unlocked ? ChatFormatting.GREEN : ChatFormatting.AQUA));
                    tip.add(Component.translatable("ui.galacticraft.rd_terminal.cost",
                            node.spCost() + " SP" + (node.requiredDomainPoints() > 0 ? " + " + node.requiredDomainPoints() + " " + node.domain().shortCode() : ""))
                            .withStyle(ChatFormatting.YELLOW));
                    if (node.hasMilestoneRequirement()) {
                        boolean msDone = ClientResearchCache.hasMilestone(node.requiredMilestone());
                        tip.add(Component.translatable("ui.galacticraft.rd_terminal.milestone", ResearchMilestone.localizedLabel(node.requiredMilestone()))
                                .withStyle(msDone ? ChatFormatting.GREEN : ChatFormatting.GOLD));
                    }
                    this.pendingTooltip = tip.stream().map(Component::getVisualOrderText).toList();
                }
            }
            graphics.flush();
        } finally {
            graphics.disableScissor();
        }

        // Top 5-Branch Filter Pill Strip
        int bfx = this.vpX + 3;
        int bfy = this.vpY + 3;
        ResearchBranch[] branches = ResearchBranch.values();
        for (int i = 0; i <= branches.length; i++) {
            String lbl = i == 0 ? "ALL" : branches[i - 1].tabLabel();
            int accent = i == 0 ? GCGuiTheme.CYAN : branches[i - 1].accentColor();
            int bw = Math.max(18, font.width(lbl) + 6);
            if (bfx + bw > this.vpX + this.vpW - 3) {
                break;
            }
            boolean active = this.branchFilterIdx == i;
            boolean hov = inRect(mouseX, mouseY, bfx, bfy, bw, 10);
            graphics.fill(bfx, bfy, bfx + bw, bfy + 10, active ? 0xEE143248 : (hov ? 0xDD112334 : 0xCC0A131E));
            GCGuiTheme.drawOutline(graphics, bfx, bfy, bw, 10, active ? accent : 0xFF283A52);
            GCGuiTheme.drawScaledText(graphics, font, Component.literal(lbl), bfx + bw / 2, bfy + 2, active ? accent : GCGuiTheme.TEXT_MUTED, 0.70F, 1, bw - 4);
            bfx += bw + 2;
        }

        // Bottom Zoom HUD + [+][-][R] buttons
        Component hint = Component.translatable("ui.galacticraft.rd_terminal.zoom_hint", ResearchCatalog.totalNodeCount(), Math.round(this.zoom * 100.0F));
        GCGuiTheme.drawScaledText(graphics, font, hint, this.vpX + 5, this.vpY + this.vpH - 10, 0xCC9BB9DC, 0.66F, 0, this.vpW - 56);

        String[] zBtns = {"+", "-", "R"};
        for (int i = 0; i < 3; i++) {
            int zx = this.vpX + this.vpW - 44 + i * 14;
            int zy = this.vpY + this.vpH - 14;
            boolean hov = inRect(mouseX, mouseY, zx, zy, 12, 11);
            GCGuiTheme.drawAerospaceButton(graphics, zx, zy, 12, 11, hov, false, GCGuiTheme.CYAN);
            GCGuiTheme.drawScaledText(graphics, font, Component.literal(zBtns[i]), zx + 6, zy + 2, GCGuiTheme.CYAN, 0.76F, 1, 10);
        }
    }

    private void drawWingTipPlanet(GuiGraphics g, Font font, float tipGridX, float tipGridY, float planetGridX, float planetGridY, ResourceLocation tex, int texSize, float worldSize, String label, int col, float animSeconds) {
        int tx = worldToScreenX(tipGridX * COL_STEP);
        int ty = worldToScreenY(tipGridY * ROW_STEP);
        int cx = worldToScreenX(planetGridX * COL_STEP);
        int cy = worldToScreenY(planetGridY * ROW_STEP) + Math.round(Mth.sin(animSeconds * 1.3F + planetGridX) * 1.5F);
        int sz = Mth.clamp(Math.round(worldSize * this.zoom), 18, 96);
        GCGuiTheme.drawSegment(g, tx, ty, cx, cy, 1, (0x66 << 24) | (col & 0x00FFFFFF));
        if (cx + sz < this.vpX - 30 || cx - sz > this.vpX + this.vpW + 30 || cy + sz < this.vpY - 30 || cy - sz > this.vpY + this.vpH + 30) {
            return;
        }
        GCGuiTheme.drawEllipseOutline(g, cx, cy, sz * 0.58F, sz * 0.58F, 0.0F, 24, (0x55 << 24) | (col & 0x00FFFFFF));
        GCGuiTheme.drawBlendedSpriteScaled(g, tex, cx - sz / 2, cy - sz / 2, sz, sz, texSize, texSize);
        GCGuiTheme.drawScaledText(g, font, Component.literal(label), cx, cy + sz / 2 + 3, col, 0.68F, 1, 88);
    }

    private void renderScienceArchives(GuiGraphics graphics, Font font, int mouseX, int mouseY, float animSeconds) {
        graphics.fillGradient(this.vpX + 1, this.vpY + 1, this.vpX + this.vpW - 1, this.vpY + this.vpH - 1, 0xFF0A1320, 0xFF050910);
        GCGuiTheme.drawStarfield(graphics, this.vpX + 1, this.vpY + 1, this.vpW - 2, this.vpH - 2, 17, 28, animSeconds);

        int fx = this.vpX + 4;
        int fy = this.vpY + 4;
        for (int i = 0; i < PLANET_FILTERS.length; i++) {
            String lbl = PLANET_FILTERS[i];
            int fw = Math.max(20, font.width(lbl) + 6);
            if (fx + fw > this.vpX + this.vpW - 4) {
                break;
            }
            boolean active = i == this.planetFilterIdx;
            boolean hov = inRect(mouseX, mouseY, fx, fy, fw, 11);
            graphics.fill(fx, fy, fx + fw, fy + 11, active ? 0xFF1A3A4F : (hov ? 0xFF142436 : 0xFF101824));
            GCGuiTheme.drawOutline(graphics, fx, fy, fw, 11, active ? GCGuiTheme.CYAN : 0xFF25354A);
            GCGuiTheme.drawScaledText(graphics, font, Component.literal(lbl), fx + fw / 2, fy + 2, active ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED, 0.68F, 1, fw - 4);
            fx += fw + 2;
        }

        String totalLine = "LIFETIME: " + ClientResearchCache.totalScienceEarned() + " SP • "
                + ClientResearchCache.unlockedNodes().size() + "/" + ResearchCatalog.totalNodeCount();
        GCGuiTheme.drawScaledText(graphics, font, Component.literal(totalLine), this.vpX + 5, this.vpY + 18, GCGuiTheme.CYAN, 0.68F, 0, this.vpW - 10);

        List<ExperimentRecord> filtered = filteredArchives();
        int listX = this.vpX + 5;
        int listW = this.vpW - 10;
        if (filtered.isEmpty()) {
            GCGuiTheme.drawScaledText(graphics, font, Component.translatable("ui.galacticraft.rd_terminal.no_archives"), listX + 4, this.vpY + 44, GCGuiTheme.TEXT_MUTED, 0.74F, 0, listW - 8);
            GCGuiTheme.drawScaledText(graphics, font, Component.translatable("ui.galacticraft.rd_terminal.no_archives_hint"), listX + 4, this.vpY + 58, GCGuiTheme.CYAN, 0.68F, 0, listW - 8);
            return;
        }

        int maxScroll = Math.max(0, filtered.size() - 3);
        this.archiveScroll = Mth.clamp(this.archiveScroll, 0, maxScroll);
        int cy = this.vpY + 28;
        for (int i = this.archiveScroll; i < filtered.size() && cy < this.vpY + this.vpH - 22; i++) {
            ExperimentRecord rec = filtered.get(i);
            boolean open = i == this.expandedArchiveIdx;
            int cardH = open ? 36 : 21;
            if (cy + cardH > this.vpY + this.vpH - 3) {
                break;
            }
            int col = rec.domain().colorArgb();
            graphics.fill(listX, cy, listX + listW, cy + cardH, open ? 0xFF101C2C : 0xFF0C1420);
            GCGuiTheme.drawOutline(graphics, listX, cy, listW, cardH, open ? col : 0xFF22334A);
            graphics.fill(listX, cy, listX + 3, cy + cardH, col);

            String title = (open ? "▼ " : "▶ ") + rec.planetLabel() + " • " + rec.title();
            GCGuiTheme.drawScaledText(graphics, font, Component.literal(title), listX + 7, cy + 4, GCGuiTheme.TEXT_PRIMARY, 0.70F, 0, listW - 60);
            String spStr = rec.collectedSp() + "/" + rec.maxSpPool() + " SP";
            GCGuiTheme.drawScaledText(graphics, font, Component.literal(spStr), listX + listW - 5, cy + 4, col, 0.70F, 2, 54);

            int barW = listW - 14;
            float frac = rec.maxSpPool() > 0 ? Mth.clamp((float) rec.collectedSp() / rec.maxSpPool(), 0.0F, 1.0F) : 1.0F;
            ManualTabletTheme.drawProgressBar(graphics, listX + 7, cy + 13, barW, 5, frac, frac >= 0.99F ? GCGuiTheme.EMERALD : col);

            if (open) {
                int nextPct = rec.nextDiminishingPct(ClientResearchCache.quantumArchiveBoost());
                String det = rec.domain().shortCode() + " • " + (nextPct > 0 ? nextPct + "%" : "MAX");
                GCGuiTheme.drawScaledText(graphics, font, Component.literal(det), listX + 7, cy + 23, GCGuiTheme.CYAN, 0.66F, 0, listW - 14);
            }
            cy += cardH + 3;
        }
        if (maxScroll > 0) {
            ManualTabletTheme.drawScrollbar(graphics, this.vpX + this.vpW - 5, this.vpY + 28, Math.max(20, this.vpH - 32),
                    (float) this.archiveScroll / maxScroll, Math.min(1.0F, 3.0F / Math.max(1, filtered.size())), false, GCGuiTheme.CYAN);
        }
    }

    private void renderAtlasAndCommNet(GuiGraphics graphics, Font font, int mouseX, int mouseY, float animSeconds) {
        int mx = this.vpX + 4;
        int my = this.vpY + 4;
        int mw = this.vpW - 8;
        int mh = Math.max(54, (this.vpH - 12) / 2);
        graphics.fill(mx, my, mx + mw, my + mh, 0xFF040811);
        GCGuiTheme.drawOutline(graphics, mx, my, mw, mh, 0xFF1F344E);
        graphics.flush();
        graphics.enableScissor(mx + 1, my + 1, mx + mw - 1, my + mh - 1);
        try {
            GCGuiTheme.drawStarfield(graphics, mx, my, mw, mh, 7, 45, animSeconds);
            int relays = ClientResearchCache.relaySummaries().size();
            String hdr = "COMMNET • " + relays + " RELÉ(S) • +" + ClientResearchCache.networkBonusPct() + "%";
            GCGuiTheme.drawScaledText(graphics, font, Component.literal(hdr), mx + 5, my + 3, GCGuiTheme.EMERALD, 0.66F, 0, mw - 10);

            GCGuiTheme.drawBlendedSpriteScaled(graphics, GCGuiSprites.SOLAR_SUN, mx + 6, my + mh / 2 - 9, 18, 18, 26, 26);

            int[] px = {mx + Math.round(mw * 0.25F), mx + Math.round(mw * 0.45F), mx + Math.round(mw * 0.66F), mx + Math.round(mw * 0.87F)};
            int[] py = {my + Math.round(mh * 0.56F), my + Math.round(mh * 0.46F), my + Math.round(mh * 0.62F), my + Math.round(mh * 0.46F)};

            for (int i = 0; i < 3; i++) {
                int lineCol = i < 2 ? 0xCC3AD984 : 0xCCF5A623;
                GCGuiTheme.drawSegment(graphics, px[i], py[i], px[i + 1], py[i + 1], 1, lineCol);
                for (int k = 0; k < 2; k++) {
                    float t = (animSeconds * 0.70F + i * 0.2F + k * 0.5F) % 1.0F;
                    int dx = Math.round(Mth.lerp(t, px[i], px[i + 1]));
                    int dy = Math.round(Mth.lerp(t, py[i], py[i + 1]));
                    graphics.fill(dx - 1, dy - 1, dx + 2, dy + 2, 0xFFFFFFFF);
                }
            }

            for (int i = 0; i < ATLAS_BODIES.size(); i++) {
                AtlasBody b = ATLAS_BODIES.get(i);
                boolean sel = this.selectedAtlasIdx == i;
                if (sel) {
                    GCGuiTheme.drawEllipseOutline(graphics, px[i], py[i], 11.0F, 11.0F, 0.0F, 18, GCGuiTheme.CYAN);
                }
                GCGuiTheme.drawBlendedSpriteScaled(graphics, b.sprite(), px[i] - 8, py[i] - 8, 16, 16, b.texSize(), b.texSize());
                GCGuiTheme.drawScaledText(graphics, font, Component.literal(b.name()), px[i], py[i] + 10, sel ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_PRIMARY, 0.60F, 1, 42);
            }
            graphics.flush();
        } finally {
            graphics.disableScissor();
        }

        // Bottom 4 capture cards
        List<AstroDiscovery> atlas = ClientResearchCache.astroAtlas();
        int stripY = my + mh + 4;
        GCGuiTheme.drawScaledText(graphics, font, Component.translatable("ui.galacticraft.rd_terminal.atlas_captures", atlas.size()), this.vpX + 5, stripY, GCGuiTheme.CYAN, 0.64F, 0, this.vpW - 10);
        int cardY = stripY + 9;
        int cardH = Math.max(36, this.vpY + this.vpH - cardY - 4);
        int cardW = Math.max(36, (this.vpW - 14) / 4);
        for (int i = 0; i < ATLAS_BODIES.size(); i++) {
            AtlasBody b = ATLAS_BODIES.get(i);
            int cx = this.vpX + 4 + i * (cardW + 2);
            boolean sel = this.selectedAtlasIdx == i;
            boolean hov = inRect(mouseX, mouseY, cx, cardY, cardW, cardH);
            graphics.fill(cx, cardY, cx + cardW, cardY + cardH, 0xFF0B121D);
            GCGuiTheme.drawOutline(graphics, cx, cardY, cardW, cardH, sel ? GCGuiTheme.CYAN : (hov ? 0xFF3A5878 : 0xFF25374F));
            GCGuiTheme.drawBlendedSpriteScaled(graphics, b.sprite(), cx + (cardW - 16) / 2, cardY + 4, 16, 16, b.texSize(), b.texSize());
            GCGuiTheme.drawScaledText(graphics, font, Component.literal(b.name()), cx + cardW / 2, cardY + 23, GCGuiTheme.TEXT_PRIMARY, 0.60F, 1, cardW - 4);
            GCGuiTheme.drawScaledText(graphics, font, Component.literal(b.spLabel()), cx + cardW / 2, cardY + 31, GCGuiTheme.EMERALD, 0.56F, 1, cardW - 4);
        }
    }

    private void renderInspectorPanel(GuiGraphics graphics, Font font, int mouseX, int mouseY, float animSeconds) {
        int x = this.insX;
        int y = this.insY;
        int w = this.insW;
        int h = this.insH;
        GCGuiTheme.drawOledPanel(graphics, x, y, w, h, GCGuiTheme.OLED_BORDER, false);

        if (this.activeView == VIEW_ATLAS) {
            AtlasBody b = ATLAS_BODIES.get(Mth.clamp(this.selectedAtlasIdx, 0, ATLAS_BODIES.size() - 1));
            graphics.fill(x + 5, y + 5, x + w - 5, y + 48, 0xFF040811);
            GCGuiTheme.drawOutline(graphics, x + 5, y + 5, w - 10, 43, GCGuiTheme.CYAN);
            GCGuiTheme.drawStarfield(graphics, x + 5, y + 5, w - 10, 43, 41, 18, animSeconds);
            GCGuiTheme.drawBlendedSpriteScaled(graphics, b.sprite(), x + (w - 28) / 2, y + 12, 28, 28, b.texSize(), b.texSize());
            GCGuiTheme.drawScaledText(graphics, font, Component.literal(b.name()), x + w / 2, y + 52, GCGuiTheme.TEXT_PRIMARY, 0.80F, 1, w - 10);
            GCGuiTheme.drawScaledText(graphics, font, Component.literal(b.iso()), x + w / 2, y + 61, GCGuiTheme.CYAN, 0.64F, 1, w - 10);

            drawInspectorRow(graphics, font, x, y + 73, w, "Grav", b.grav(), GCGuiTheme.TEXT_PRIMARY);
            drawInspectorRow(graphics, font, x, y + 83, w, "Temp", b.temp(), GCGuiTheme.AMBER_HOT);
            drawInspectorRow(graphics, font, x, y + 93, w, "Atmo", b.atmo(), GCGuiTheme.CYAN);
            drawInspectorRow(graphics, font, x, y + 103, w, "Sinal", b.sig() + " " + b.lat(), GCGuiTheme.EMERALD);

            // Rainbow Optical Spectroscopy Bar with Dark Fraunhofer Absorption Lines
            int spX = x + 6;
            int spY = y + 118;
            int spW = w - 12;
            for (int sx = 0; sx < spW - 2; sx++) {
                boolean absorb = (sx % 15 == 0) || (sx % 29 == 0);
                int col = absorb ? 0xFF101822 : spectrumColor((float) sx / Math.max(1, spW - 2));
                graphics.fill(spX + 1 + sx, spY + 1, spX + 2 + sx, spY + 9, col);
            }
            GCGuiTheme.drawOutline(graphics, spX, spY, spW, 10, 0xFF2A3F59);
            GCGuiTheme.drawScaledText(graphics, font, Component.literal(b.spLabel()), x + w / 2, spY + 14, GCGuiTheme.EMERALD, 0.72F, 1, w - 10);

            int openBtnY = Math.min(y + h - 18, spY + 26);
            boolean openHov = inRect(mouseX, mouseY, x + 6, openBtnY, w - 12, 13);
            ManualTabletTheme.drawActionButton(graphics, x + 6, openBtnY, w - 12, 13, openHov, true, GCGuiTheme.CYAN);
            GCGuiTheme.drawScaledText(graphics, font, Component.translatable("manual.galacticraft.home.open_atlas_3d"), x + w / 2, openBtnY + 4, 0xFFFFFFFF, 0.62F, 1, w - 16);
            return;
        }

        ResearchNode sel = ResearchCatalog.get(this.selectedNodeId);
        if (sel == null) {
            return;
        }
        boolean unlocked = ClientResearchCache.isUnlocked(sel.id());
        boolean canResearch = canResearchNow(sel);
        int ncol = unlocked ? GCGuiTheme.EMERALD : (canResearch ? sel.branch().accentColor() : GCGuiTheme.TEXT_MUTED);

        // Top Hexagonal Node Header Card
        graphics.fill(x + 4, y + 4, x + w - 4, y + 32, 0xFF101927);
        GCGuiTheme.drawOutline(graphics, x + 4, y + 4, w - 8, 28, 0xFF263850);
        GCGuiTheme.drawHexagon(graphics, x + 17.0F, y + 18.0F, 10.0F, 0xFF0A1019, ncol);
        Item iconItem = BuiltInRegistries.ITEM.get(sel.iconItemId());
        graphics.pose().pushPose();
        graphics.pose().translate(x + 11.0F, y + 12.0F, 0.0F);
        graphics.pose().scale(0.75F, 0.75F, 1.0F);
        graphics.renderItem(new ItemStack(iconItem == Items.AIR ? Items.PAPER : iconItem), 0, 0);
        graphics.pose().popPose();

        GCGuiTheme.drawScaledText(graphics, font, Component.literal("ERA " + sel.era() + " • " + sel.branch().tabLabel()), x + 31, y + 8, ncol, 0.62F, 0, w - 37);
        GCGuiTheme.drawScaledText(graphics, font, sel.localizedTitle(), x + 31, y + 17, GCGuiTheme.TEXT_PRIMARY, 0.68F, 0, w - 37);

        // 3 Stat Cards: SP, DOMAIN, ERA
        int cardW = Math.max(24, (w - 14) / 3);
        drawStatCard(graphics, font, x + 5, y + 36, cardW, 18, "SP", String.valueOf(sel.spCost()),
                ClientResearchCache.sciencePoints() >= sel.spCost() || unlocked ? GCGuiTheme.AMBER_HOT : GCGuiTheme.CORAL);
        drawStatCard(graphics, font, x + 7 + cardW, y + 36, cardW, 18, sel.domain().shortCode(),
                sel.requiredDomainPoints() > 0 ? String.valueOf(sel.requiredDomainPoints()) : "-",
                ClientResearchCache.domainPoints(sel.domain()) >= sel.requiredDomainPoints() || unlocked ? sel.domain().colorArgb() : GCGuiTheme.CORAL);
        drawStatCard(graphics, font, x + 9 + cardW * 2, y + 36, Math.max(20, w - 14 - cardW * 2), 18, "ERA", "T" + sel.era(), GCGuiTheme.CYAN);

        Component stTxt = Component.translatable(unlocked
                ? "ui.galacticraft.rd_terminal.status_unlocked"
                : (canResearch ? "ui.galacticraft.rd_terminal.status_ready" : "ui.galacticraft.rd_terminal.status_locked"));
        GCGuiTheme.drawScaledText(graphics, font, stTxt, x + 6, y + 58, ncol, 0.68F, 0, w - 12);

        int cy = y + 69;
        if (sel.hasMilestoneRequirement()) {
            boolean msOk = ClientResearchCache.hasMilestone(sel.requiredMilestone());
            Component msLine = Component.literal(msOk ? "[OK] " : "[!] ").append(ResearchMilestone.localizedLabel(sel.requiredMilestone()));
            GCGuiTheme.drawScaledText(graphics, font, msLine, x + 6, cy, msOk ? GCGuiTheme.EMERALD : GCGuiTheme.AMBER_HOT, 0.64F, 0, w - 12);
            cy += 10;
        }
        GCGuiTheme.drawScaledText(graphics, font, Component.literal("Lab: " + sel.sourceLabName()), x + 6, cy, 0xFF9AC2D8, 0.64F, 0, w - 12);
        cy += 9;
        GCGuiTheme.drawScaledText(graphics, font, Component.literal("@ " + sel.locationRequirement().label()), x + 6, cy, GCGuiTheme.TEXT_MUTED, 0.62F, 0, w - 12);
        cy += 12;

        GCGuiTheme.drawScaledText(graphics, font, Component.translatable("ui.galacticraft.rd_terminal.unlocks_header"), x + 6, cy, GCGuiTheme.CYAN, 0.66F, 0, w - 12);
        cy += 9;
        for (int k = 0; k < Math.min(4, sel.unlocks().size()) && cy + k * 9 < y + h - 22; k++) {
            GCGuiTheme.drawScaledText(graphics, font, Component.literal("- " + sel.unlocks().get(k)), x + 6, cy + k * 9, unlocked ? GCGuiTheme.EMERALD : 0xFFCBD5E1, 0.64F, 0, w - 12);
        }

        // Bottom hint pointing to physical R&D Terminal block to spend SP
        int footY = y + h - 18;
        graphics.fill(x + 5, footY, x + w - 5, footY + 13, 0xFF0D1828);
        GCGuiTheme.drawOutline(graphics, x + 5, footY, w - 10, 13, unlocked ? GCGuiTheme.EMERALD : 0xFF28435C);
        Component footLbl = unlocked
                ? Component.translatable("ui.galacticraft.rd_terminal.btn_researched")
                : Component.translatable("manual.galacticraft.lab.unlock_at_terminal");
        GCGuiTheme.drawScaledText(graphics, font, footLbl, x + w / 2, footY + 4, unlocked ? GCGuiTheme.EMERALD : GCGuiTheme.CYAN, 0.64F, 1, w - 14);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button, @NotNull Font font, @NotNull Consumer<String> onOpenAtlasBody) {
        if (this.lastW <= 0 || button != 0) {
            return false;
        }
        // Top 3 tabs
        int tabW = Math.max(24, (this.vpW - 6) / 3);
        if (inRect(mouseX, mouseY, this.vpX, this.lastY, tabW, 12)) {
            this.activeView = VIEW_TREE;
            return true;
        }
        if (inRect(mouseX, mouseY, this.vpX + tabW + 3, this.lastY, tabW, 12)) {
            this.activeView = VIEW_ARCHIVES;
            return true;
        }
        if (inRect(mouseX, mouseY, this.vpX + (tabW + 3) * 2, this.lastY, this.vpW - (tabW + 3) * 2, 12)) {
            this.activeView = VIEW_ATLAS;
            return true;
        }

        if (this.activeView == VIEW_TREE) {
            // Zoom buttons [+][-][R]
            for (int i = 0; i < 3; i++) {
                int zx = this.vpX + this.vpW - 44 + i * 14;
                int zy = this.vpY + this.vpH - 14;
                if (inRect(mouseX, mouseY, zx, zy, 12, 11)) {
                    if (i == 0) {
                        this.zoom = Mth.clamp(this.zoom + 0.14F, MIN_ZOOM, MAX_ZOOM);
                    } else if (i == 1) {
                        this.zoom = Mth.clamp(this.zoom - 0.14F, MIN_ZOOM, MAX_ZOOM);
                    } else {
                        this.zoom = DEFAULT_ZOOM;
                        this.panX = this.vpW * 0.5F;
                        this.panY = this.vpH * 0.5F;
                    }
                    return true;
                }
            }
            // Branch filter pills (respect exact viewport right clip)
            int bfx = this.vpX + 3;
            int bfy = this.vpY + 3;
            ResearchBranch[] branches = ResearchBranch.values();
            for (int i = 0; i <= branches.length; i++) {
                String lbl = i == 0 ? "ALL" : branches[i - 1].tabLabel();
                int bw = Math.max(18, font.width(lbl) + 6);
                if (bfx + bw > this.vpX + this.vpW - 3) {
                    break;
                }
                if (inRect(mouseX, mouseY, bfx, bfy, bw, 10)) {
                    this.branchFilterIdx = i;
                    return true;
                }
                bfx += bw + 2;
            }
            // Hexagon click or drag pan
            if (inRect(mouseX, mouseY, this.vpX, this.vpY, this.vpW, this.vpH)) {
                int hitR = Math.max(7, Math.round(Mth.clamp(HEX_BASE_RADIUS * this.zoom, 6.0F, 22.0F)));
                for (ResearchNode node : ResearchCatalog.allNodes()) {
                    int ncx = nodeCenterX(node);
                    int ncy = nodeCenterY(node);
                    if (inRect(mouseX, mouseY, ncx - hitR, ncy - hitR, hitR * 2, hitR * 2)) {
                        this.selectedNodeId = node.id();
                        return true;
                    }
                }
                this.draggingTree = true;
                this.dragStartMouseX = mouseX;
                this.dragStartMouseY = mouseY;
                this.dragStartPanX = this.panX;
                this.dragStartPanY = this.panY;
                return true;
            }
        } else if (this.activeView == VIEW_ARCHIVES) {
            int fx = this.vpX + 4;
            int fy = this.vpY + 4;
            for (int i = 0; i < PLANET_FILTERS.length; i++) {
                int fw = Math.max(20, font.width(PLANET_FILTERS[i]) + 6);
                if (fx + fw > this.vpX + this.vpW - 4) {
                    break;
                }
                if (inRect(mouseX, mouseY, fx, fy, fw, 11)) {
                    this.planetFilterIdx = i;
                    this.archiveScroll = 0;
                    this.expandedArchiveIdx = 0;
                    return true;
                }
                fx += fw + 2;
            }
            List<ExperimentRecord> filtered = filteredArchives();
            int cy = this.vpY + 28;
            for (int i = this.archiveScroll; i < filtered.size() && cy < this.vpY + this.vpH - 22; i++) {
                int cardH = i == this.expandedArchiveIdx ? 36 : 21;
                if (cy + cardH > this.vpY + this.vpH - 3) {
                    break;
                }
                if (inRect(mouseX, mouseY, this.vpX + 5, cy, this.vpW - 10, cardH)) {
                    this.expandedArchiveIdx = i;
                    return true;
                }
                cy += cardH + 3;
            }
        } else if (this.activeView == VIEW_ATLAS) {
            int mh = Math.max(54, (this.vpH - 12) / 2);
            int cardY = this.vpY + 4 + mh + 13;
            int cardH = Math.max(36, this.vpY + this.vpH - cardY - 4);
            int cardW = Math.max(36, (this.vpW - 14) / 4);
            for (int i = 0; i < ATLAS_BODIES.size(); i++) {
                int cx = this.vpX + 4 + i * (cardW + 2);
                if (inRect(mouseX, mouseY, cx, cardY, cardW, cardH)) {
                    this.selectedAtlasIdx = i;
                    return true;
                }
            }
            int spY = this.insY + 118;
            int openBtnY = Math.min(this.insY + this.insH - 18, spY + 26);
            if (inRect(mouseX, mouseY, this.insX + 5, this.insY + 5, this.insW - 10, 48)
                    || inRect(mouseX, mouseY, this.insX + 6, openBtnY, this.insW - 12, 13)) {
                AtlasBody b = ATLAS_BODIES.get(Mth.clamp(this.selectedAtlasIdx, 0, ATLAS_BODIES.size() - 1));
                onOpenAtlasBody.accept(b.id());
                return true;
            }
        }
        return false;
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button) {
        if (this.draggingTree && button == 0) {
            this.panX = this.dragStartPanX + (float) (mouseX - this.dragStartMouseX);
            this.panY = this.dragStartPanY + (float) (mouseY - this.dragStartMouseY);
            return true;
        }
        return false;
    }

    public boolean mouseReleased(int button) {
        if (this.draggingTree && button == 0) {
            this.draggingTree = false;
            return true;
        }
        return false;
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
        if (this.lastW <= 0 || !inRect(mouseX, mouseY, this.vpX, this.vpY, this.vpW, this.vpH)) {
            return false;
        }
        if (this.activeView == VIEW_TREE) {
            float oldZoom = this.zoom;
            float nextZoom = Mth.clamp(oldZoom * (scrollY > 0 ? 1.15F : 0.87F), MIN_ZOOM, MAX_ZOOM);
            float localX = (float) (mouseX - this.vpX);
            float localY = (float) (mouseY - this.vpY);
            this.panX = localX - (localX - this.panX) * (nextZoom / oldZoom);
            this.panY = localY - (localY - this.panY) * (nextZoom / oldZoom);
            this.zoom = nextZoom;
            return true;
        }
        if (this.activeView == VIEW_ARCHIVES) {
            this.archiveScroll = Math.max(0, this.archiveScroll - (scrollY > 0 ? 1 : -1));
            return true;
        }
        return false;
    }

    private int worldToScreenX(float wx) {
        return this.vpX + Math.round(this.panX + wx * this.zoom);
    }

    private int worldToScreenY(float wy) {
        return this.vpY + Math.round(this.panY + wy * this.zoom);
    }

    private int nodeCenterX(ResearchNode node) {
        return worldToScreenX(node.gridX() * COL_STEP);
    }

    private int nodeCenterY(ResearchNode node) {
        return worldToScreenY(node.gridY() * ROW_STEP);
    }

    private static void drawTopTab(GuiGraphics g, Font font, int x, int y, int w, int h, String label, boolean active, int accent, int mx, int my) {
        boolean hov = inRect(mx, my, x, y, w, h);
        g.fill(x, y, x + w, y + h, active ? 0xFF12283C : (hov ? 0xFF142236 : 0xFF0D1624));
        GCGuiTheme.drawOutline(g, x, y, w, h, active ? accent : 0xFF24364D);
        GCGuiTheme.drawScaledText(g, font, Component.literal(label), x + w / 2, y + 3, active ? accent : GCGuiTheme.TEXT_MUTED, 0.70F, 1, w - 4);
    }

    private static void drawInspectorRow(GuiGraphics g, Font font, int x, int y, int w, String key, String val, int col) {
        GCGuiTheme.drawScaledText(g, font, Component.literal(key), x + 6, y, GCGuiTheme.TEXT_MUTED, 0.64F, 0, w / 2);
        GCGuiTheme.drawScaledText(g, font, Component.literal(val), x + w - 6, y, col, 0.64F, 2, w / 2 + 8);
    }

    private static void drawStatCard(GuiGraphics g, Font font, int x, int y, int w, int h, String k, String v, int col) {
        g.fill(x, y, x + w, y + h, 0xFF0E1622);
        GCGuiTheme.drawOutline(g, x, y, w, h, 0xFF24354C);
        GCGuiTheme.drawScaledText(g, font, Component.literal(k), x + w / 2, y + 2, GCGuiTheme.TEXT_MUTED, 0.60F, 1, w - 4);
        GCGuiTheme.drawScaledText(g, font, Component.literal(v), x + w / 2, y + 9, col, 0.72F, 1, w - 4);
    }

    private static int spectrumColor(float t) {
        if (t < 0.20F) {
            return 0xFF7B5CFF;
        }
        if (t < 0.42F) {
            return 0xFF38BDF8;
        }
        if (t < 0.64F) {
            return 0xFF3AD984;
        }
        if (t < 0.82F) {
            return 0xFFFACC15;
        }
        return 0xFFF25C5C;
    }

    private static boolean canResearchNow(@NotNull ResearchNode node) {
        if (ClientResearchCache.isUnlocked(node.id()) || !arePrereqsMet(node)) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.isCreative()) {
            return true;
        }
        return ClientResearchCache.sciencePoints() >= node.spCost()
                && ClientResearchCache.domainPoints(node.domain()) >= node.requiredDomainPoints()
                && ClientResearchCache.hasMilestone(node.requiredMilestone());
    }

    private static boolean arePrereqsMet(@NotNull ResearchNode node) {
        for (ResourceLocation prereq : node.prerequisites()) {
            if (!ClientResearchCache.isUnlocked(prereq)) {
                return false;
            }
        }
        return true;
    }

    private @NotNull List<ExperimentRecord> filteredArchives() {
        String filter = PLANET_FILTERS[this.planetFilterIdx];
        List<ExperimentRecord> all = ClientResearchCache.scienceArchives();
        if ("ALL".equals(filter)) {
            return all;
        }
        String low = filter.toLowerCase(Locale.ROOT);
        List<ExperimentRecord> out = new ArrayList<>();
        for (ExperimentRecord rec : all) {
            if (rec.planetLabel().toLowerCase(Locale.ROOT).contains(low)) {
                out.add(rec);
            }
        }
        return out;
    }

    private static boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
