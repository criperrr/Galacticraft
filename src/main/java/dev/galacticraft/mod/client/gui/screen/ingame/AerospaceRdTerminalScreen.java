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

import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.client.gui.screen.base.GCMachineScreen;
import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.entity.machine.AerospaceRdTerminalBlockEntity;
import dev.galacticraft.mod.network.c2s.ResearchTerminalActionPayload;
import dev.galacticraft.mod.research.AstroDiscovery;
import dev.galacticraft.mod.research.ClientResearchCache;
import dev.galacticraft.mod.research.ExperimentRecord;
import dev.galacticraft.mod.research.ResearchBranch;
import dev.galacticraft.mod.research.ResearchCatalog;
import dev.galacticraft.mod.research.ResearchMilestone;
import dev.galacticraft.mod.research.ResearchNode;
import dev.galacticraft.mod.screen.AerospaceRdTerminalMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Approved V9 Aerospace R&amp;D Command Terminal HUD ({@code 416x254}) with 360-degree hexagonal
 * radial constellation tech tree, animated prerequisite data pulses, Earth core hub and planetary
 * destination sectors, accordion Science Archives, live Solar System CommNet Relay Map with
 * rainbow optical spectroscopy inspector, and dedicated Research / Etch Schematic actions.
 */
@Environment(EnvType.CLIENT)
public class AerospaceRdTerminalScreen extends GCMachineScreen<AerospaceRdTerminalBlockEntity, AerospaceRdTerminalMenu> {
    private static final int SCREEN_W = 416;
    private static final int SCREEN_H = 254;

    private static final int VIEW_TREE = 0;
    private static final int VIEW_ARCHIVES = 1;
    private static final int VIEW_ATLAS = 2;

    // Top 3 tabs below header bar (y=18..30)
    private static final int TAB_Y = 18;
    private static final int TAB_W = 90;
    private static final int TAB_H = 12;

    // Main left Dark-OLED viewport (y=32..164)
    private static final int VP_X = 6;
    private static final int VP_Y = 32;
    private static final int VP_W = 276;
    private static final int VP_H = 132;

    // Full-height Right Engineering Inspector Panel (y=18..248)
    private static final int INS_X = 286;
    private static final int INS_Y = 18;
    private static final int INS_W = 124;
    private static final int INS_H = 230;

    // World-space Radial Constellation spacing (compact enough to show all 5 wings + giant outer planets)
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
            new AtlasBody("venus", "VÊNUS", GCGuiSprites.VENUS, 28, "0.90g", "465 °C", "243d", "CO2 96%", "18ms", "94%", "+190 SP", "ISO 200 • 08s"),
            new AtlasBody("earth", "TERRA", GCGuiSprites.EARTH, 36, "1.00g", "15 °C", "24h", "N2 78% O2", "0ms", "100%", "+80 SP", "ISO 400 • 12s"),
            new AtlasBody("mars", "MARTE", GCGuiSprites.MARS, 28, "0.38g", "-63 °C", "24.6h", "CO2 95%", "42ms", "86%", "+140 SP", "ISO 800 • 28s"),
            new AtlasBody("jupiter", "JÚPITER", GCGuiSprites.JUPITER, 32, "2.53g", "-110 °C", "9.9h", "H2 89% He", "185ms", "58%", "+320 SP", "ISO 1600 • 64s")
    );

    private int activeView = VIEW_TREE;
    private int branchFilterIdx = 0;
    private @Nullable ResourceLocation selectedNodeId = ResearchCatalog.EARTH_PROTOTYPING;

    // Pan & Zoom camera centered on (0, 0) Earth Core Hub
    private float zoom = DEFAULT_ZOOM;
    private float panX = VP_W * 0.5F;
    private float panY = VP_H * 0.5F;
    private boolean draggingTree = false;
    private double dragStartMouseX;
    private double dragStartMouseY;
    private float dragStartPanX;
    private float dragStartPanY;

    // Archives filter, accordion open index, scroll & draggable scrollbar
    private int planetFilterIdx = 0;
    private int archiveScroll = 0;
    private int expandedArchiveIdx = 0;
    private boolean draggingArchiveScroll = false;

    // Atlas selected celestial body (0=Venus, 1=Earth, 2=Mars, 3=Jupiter)
    private int selectedAtlasIdx = 2;

    public AerospaceRdTerminalScreen(AerospaceRdTerminalMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = SCREEN_W;
        this.imageHeight = SCREEN_H;
        this.capacitorX = 176;
        this.capacitorY = 172;
        this.titleLabelX = 16;
        this.titleLabelY = 5;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 164;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        int idx = slot.getContainerSlot();
        if (idx == AerospaceRdTerminalBlockEntity.CHARGE_SLOT) {
            return GCGuiTheme.SlotRole.ENERGY;
        }
        if (idx == AerospaceRdTerminalBlockEntity.SCHEMATIC_MEDIA_SLOT) {
            return GCGuiTheme.SlotRole.INPUT;
        }
        if (idx == AerospaceRdTerminalBlockEntity.SCHEMATIC_OUTPUT_SLOT) {
            return GCGuiTheme.SlotRole.OUTPUT;
        }
        if (idx == AerospaceRdTerminalBlockEntity.UPGRADE_SLOT) {
            return GCGuiTheme.SlotRole.UPGRADE;
        }
        return GCGuiTheme.SlotRole.GENERIC;
    }

    @Override
    protected boolean isSlotMounted(Slot slot) {
        int idx = slot.getContainerSlot();
        return idx == AerospaceRdTerminalBlockEntity.SCHEMATIC_MEDIA_SLOT
                || idx == AerospaceRdTerminalBlockEntity.SCHEMATIC_OUTPUT_SLOT
                || idx == AerospaceRdTerminalBlockEntity.UPGRADE_SLOT;
    }

    @Override
    protected void drawTitle(@NotNull GuiGraphics graphics) {
        GCGuiTheme.drawStatusLed(graphics, 8, 6, this.getStatusLedColor(), this.lastAnimSeconds);
        String header = "TERMINAL DE P&D AEROESPACIAL • " + ClientResearchCache.sciencePoints() + " SP";
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(header), 16, 5, GCGuiTheme.TEXT_PRIMARY, 0.86F, 0, SCREEN_W - 28);
    }

    @Override
    protected void renderForeground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.renderForeground(graphics, mouseX, mouseY, delta);
        if (this.menu.itemStorage.slot(AerospaceRdTerminalBlockEntity.SCHEMATIC_MEDIA_SLOT).isEmpty()) {
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("DOC"), this.leftPos + 212, this.topPos + 197, 0xFF536B85, 0.72F, 1, 16);
        }
        if (this.menu.itemStorage.slot(AerospaceRdTerminalBlockEntity.SCHEMATIC_OUTPUT_SLOT).isEmpty()) {
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("SCH"), this.leftPos + 252, this.topPos + 197, 0xFF536B85, 0.72F, 1, 16);
        }
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int x = this.leftPos;
        int y = this.topPos;

        // 3 Top Mode Tabs (y+18..30)
        drawTopTab(graphics, x + 6, y + TAB_Y, TAB_W, TAB_H, "ÁRVORE 360°", this.activeView == VIEW_TREE, GCGuiTheme.CYAN, mouseX, mouseY);
        drawTopTab(graphics, x + 99, y + TAB_Y, TAB_W, TAB_H, "ARQUIVOS CIÊNCIA", this.activeView == VIEW_ARCHIVES, GCGuiTheme.EMERALD, mouseX, mouseY);
        drawTopTab(graphics, x + 192, y + TAB_Y, TAB_W, TAB_H, "ATLAS & COMMNET", this.activeView == VIEW_ATLAS, GCGuiTheme.INDIGO, mouseX, mouseY);

        // Main Left Dark-OLED Viewport (6, 32, 276x132)
        int vpX = x + VP_X;
        int vpY = y + VP_Y;
        GCGuiTheme.drawOledPanel(graphics, vpX, vpY, VP_W, VP_H, GCGuiTheme.OLED_BORDER, false);

        switch (this.activeView) {
            case VIEW_TREE -> renderHexConstellationTree(graphics, vpX, vpY, VP_W, VP_H, mouseX, mouseY, animSeconds);
            case VIEW_ARCHIVES -> renderScienceArchives(graphics, vpX, vpY, VP_W, VP_H, mouseX, mouseY, animSeconds);
            case VIEW_ATLAS -> renderAtlasAndCommNet(graphics, vpX, vpY, VP_W, VP_H, mouseX, mouseY, animSeconds);
            default -> {
            }
        }

        // Full-Height Right Engineering Inspector Column (286, 18, 124x230)
        renderInspectorPanel(graphics, x + INS_X, y + INS_Y, INS_W, INS_H, mouseX, mouseY, animSeconds);

        // Bottom-Right Etch & Archive Core Dark-OLED Bay (198, 170, 82x76)
        GCGuiTheme.drawOledPanel(graphics, x + 198, y + 170, 82, 76, GCGuiTheme.OLED_BORDER, true);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("ETCH & CORE"), x + 239, y + 175, GCGuiTheme.CYAN, 0.74F, 1, 74);
        GCGuiTheme.drawPipeFlowH(graphics, x + 221, y + 197, 22, GCGuiTheme.CYAN,
                !this.menu.itemStorage.slot(AerospaceRdTerminalBlockEntity.SCHEMATIC_MEDIA_SLOT).isEmpty(), animSeconds, false);

        int upTier = this.menu.getUpgradeTier();
        String upTxt = upTier == 2 ? "QUANTUM" : (upTier == 1 ? "COPROC" : "NO CORE");
        int upCol = upTier == 2 ? GCGuiTheme.INDIGO : (upTier == 1 ? GCGuiTheme.EMERALD : GCGuiTheme.TEXT_MUTED);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(upTxt), x + 225, y + 232, upCol, 0.74F, 0, 52);
        String unlockedSummary = ClientResearchCache.unlockedNodes().size() + "/" + ResearchCatalog.totalNodeCount();
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(unlockedSummary), x + 225, y + 217, GCGuiTheme.EMERALD, 0.74F, 0, 52);
    }

    private void renderHexConstellationTree(GuiGraphics graphics, int vpX, int vpY, int vpW, int vpH, int mouseX, int mouseY, float animSeconds) {
        graphics.enableScissor(vpX + 1, vpY + 1, vpX + vpW - 1, vpY + vpH - 1);

        // Deep-space gradient backdrop + 90 twinkling stars
        graphics.fillGradient(vpX + 1, vpY + 1, vpX + vpW - 1, vpY + vpH - 1, 0xFF0A1628, 0xFF04070D);
        GCGuiTheme.drawStarfield(graphics, vpX + 1, vpY + 1, vpW - 2, vpH - 2, 29, 90, animSeconds);

        int hubX = worldToScreenX(vpX, 0.0F);
        int hubY = worldToScreenY(vpY, 0.0F);

        // Concentric Dashed Era Rings around (0, 0) Earth Core Hub (Era 1..6)
        float[] ringRadii = {130.0F, 265.0F, 415.0F, 575.0F, 740.0F, 905.0F};
        for (int ri = 0; ri < ringRadii.length; ri++) {
            int rPx = Math.round(ringRadii[ri] * this.zoom);
            if (rPx >= 12 && rPx <= 1600) {
                GCGuiTheme.drawEllipseArc(graphics, hubX, hubY, rPx, rPx, 0.0F, 0.0F, Mth.TWO_PI, Math.min(84, Math.max(24, rPx / 4)), true, 0x2A38D9F5);
                if (hubY - rPx - 6 >= vpY + 14 && hubY - rPx <= vpY + vpH - 14) {
                    GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("T" + (ri + 1)), hubX, hubY - rPx - 7, 0x999BC6EE, 0.68F, 1, 18);
                }
            }
        }

        // Radial spokes from Earth Core (0,0) to independent starter anchors so the constellation radiates cleanly
        ResearchNode hubNode = ResearchCatalog.get(ResearchCatalog.EARTH_PROTOTYPING);
        if (hubNode != null) {
            for (ResourceLocation anchorId : List.of(ResearchCatalog.BASIC_OXYGEN_GEAR, ResearchCatalog.EARTH_LUNAR_EPHEMERIS)) {
                ResearchNode anchor = ResearchCatalog.get(anchorId);
                if (anchor != null) {
                    boolean anchorUnlocked = ClientResearchCache.isUnlocked(anchorId);
                    GCGuiTheme.drawSegment(graphics, hubX, hubY, nodeCenterX(vpX, anchor), nodeCenterY(vpY, anchor), 1, anchorUnlocked ? GCGuiTheme.EMERALD : 0x6638D9F5);
                }
            }
        }

        // 5 Large Destination Planets anchored past the EXACT outer tips of all 5 ResearchCatalog wings
        drawWingTipPlanet(graphics, vpX, vpY, 0.0F, -13.0F, 0.0F, -15.8F, GCGuiSprites.SOLAR_SUN, 26, 86.0F, "SOL • ENERGIA & FUSÃO", GCGuiTheme.AMBER_HOT, animSeconds);
        drawWingTipPlanet(graphics, vpX, vpY, 14.0F, -3.0F, 16.8F, -3.6F, GCGuiSprites.VENUS, 28, 90.0F, "VÊNUS • METALURGIA", 0xFFFF9E44, animSeconds);
        drawWingTipPlanet(graphics, vpX, vpY, 14.0F, 4.0F, 16.8F, 4.8F, GCGuiSprites.JUPITER, 32, 104.0F, "JÚPITER • PROPULSÃO", GCGuiTheme.CYAN, animSeconds);
        drawWingTipPlanet(graphics, vpX, vpY, -15.0F, -3.0F, -17.8F, -3.6F, GCGuiSprites.MARS, 28, 92.0F, "MARTE • VIDA & BASES", GCGuiTheme.EMERALD, animSeconds);
        drawWingTipPlanet(graphics, vpX, vpY, -15.0F, 3.0F, -17.8F, 3.8F, GCGuiSprites.MOON, 26, 84.0F, "LUA • TRAJES & ÓPTICA", 0xFFC8D8EC, animSeconds);

        // Luminous prerequisite links + animated white traveling data pulses
        for (ResearchNode node : ResearchCatalog.allNodes()) {
            int ncx = nodeCenterX(vpX, node);
            int ncy = nodeCenterY(vpY, node);
            boolean nodeUnlocked = ClientResearchCache.isUnlocked(node.id());
            boolean nodeAvail = canResearchNow(node);

            for (ResourceLocation prereqId : node.prerequisites()) {
                ResearchNode prereq = ResearchCatalog.get(prereqId);
                if (prereq == null) {
                    continue;
                }
                int pcx = nodeCenterX(vpX, prereq);
                int pcy = nodeCenterY(vpY, prereq);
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

        // Large Central Earth Core Emblem at (0, 0)
        int earthSz = Mth.clamp(Math.round(78.0F * this.zoom), 24, 92);
        GCGuiTheme.drawEllipseOutline(graphics, hubX, hubY, earthSz * 0.56F, earthSz * 0.56F, 0.0F, 24, 0x4438D9F5);
        GCGuiTheme.drawBlendedSpriteScaled(graphics, GCGuiSprites.EARTH, hubX - earthSz / 2, hubY - earthSz / 2, earthSz, earthSz, 36, 36);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("TERRA"), hubX, hubY + earthSz / 2 + 2, GCGuiTheme.CYAN, 0.74F, 1, 48);

        // Draw all 55 real ResearchCatalog nodes as crisp HEXAGONS!
        ResearchBranch activeBranchFilter = this.branchFilterIdx > 0
                ? ResearchBranch.values()[this.branchFilterIdx - 1]
                : null;
        float hexR = Mth.clamp(HEX_BASE_RADIUS * this.zoom, 6.0F, 22.0F);
        int hitR = Math.max(6, Math.round(hexR));

        for (ResearchNode node : ResearchCatalog.allNodes()) {
            int ncx = nodeCenterX(vpX, node);
            int ncy = nodeCenterY(vpY, node);
            if (ncx + hitR < vpX || ncx - hitR > vpX + vpW || ncy + hitR < vpY || ncy - hitR > vpY + vpH) {
                continue;
            }

            boolean branchMatched = activeBranchFilter == null || node.branch() == activeBranchFilter || (node.gridX() == 0 && node.gridY() == 0);
            boolean unlocked = ClientResearchCache.isUnlocked(node.id());
            boolean selected = node.id().equals(this.selectedNodeId);
            boolean canResearch = canResearchNow(node);
            boolean prereqsMet = arePrereqsMet(node);

            int col;
            if (!branchMatched) {
                col = 0xFF283446;
            } else if (unlocked) {
                col = GCGuiTheme.EMERALD;
            } else if (canResearch) {
                col = node.branch().accentColor();
            } else if (prereqsMet) {
                col = GCGuiTheme.AMBER;
            } else {
                col = 0xFF4A5970;
            }

            // Drop shadow hexagon + selection glow + outer bevel hex + dark core hex
            GCGuiTheme.drawHexagon(graphics, ncx + 1.0F, ncy + 2.0F, hexR, 0x99000000, 0);
            if (selected) {
                GCGuiTheme.drawHexagon(graphics, ncx, ncy, hexR + 3.0F, 0x38FFFFFF, 0x99FFFFFF);
            }
            GCGuiTheme.drawHexagon(graphics, ncx, ncy, hexR, branchMatched ? 0xFF1A2434 : 0xFF0C121B, selected ? 0xFFFFFFFF : col);
            if (hexR >= 8.0F) {
                GCGuiTheme.drawHexagon(graphics, ncx, ncy, hexR - 2.5F, 0xFF09101A, 0x22FFFFFF);
            }

            // Smooth zoom-scaled item icon centered inside hexagon
            Item iconItem = BuiltInRegistries.ITEM.get(node.iconItemId());
            float iconScale = Mth.clamp(this.zoom * 1.05F, 0.40F, 0.95F);
            float iconDrawSize = 16.0F * iconScale;
            graphics.pose().pushPose();
            graphics.pose().translate(ncx - iconDrawSize * 0.5F, ncy - iconDrawSize * 0.5F, 0.0F);
            graphics.pose().scale(iconScale, iconScale, 1.0F);
            graphics.renderItem(new ItemStack(iconItem == Items.AIR ? Items.PAPER : iconItem), 0, 0);
            graphics.pose().popPose();

            // Milestone indicator dot at top of hexagon
            if (node.hasMilestoneRequirement() && hexR >= 8.0F) {
                boolean msDone = ClientResearchCache.hasMilestone(node.requiredMilestone());
                graphics.fill(ncx - 1, Math.round(ncy - hexR) + 1, ncx + 2, Math.round(ncy - hexR) + 4, msDone ? GCGuiTheme.EMERALD : GCGuiTheme.AMBER_HOT);
            }

            if (mouseIn(mouseX, mouseY, vpX, vpY, vpW, vpH) && mouseIn(mouseX, mouseY, ncx - hitR, ncy - hitR, hitR * 2, hitR * 2)) {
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
                this.setTooltipForNextRenderPass(tip.stream().map(Component::getVisualOrderText).toList());
            }
        }

        graphics.disableScissor();

        // Top 5-Branch Filter Pill Strip
        int bfx = vpX + 3;
        int bfy = vpY + 3;
        ResearchBranch[] branches = ResearchBranch.values();
        for (int i = 0; i <= branches.length; i++) {
            String lbl = i == 0 ? "ALL" : branches[i - 1].tabLabel();
            int accent = i == 0 ? GCGuiTheme.CYAN : branches[i - 1].accentColor();
            int bw = Math.max(20, this.font.width(lbl) + 6);
            boolean active = this.branchFilterIdx == i;
            boolean hov = mouseIn(mouseX, mouseY, bfx, bfy, bw, 10);
            graphics.fill(bfx, bfy, bfx + bw, bfy + 10, active ? 0xEE143248 : (hov ? 0xDD112334 : 0xCC0A131E));
            GCGuiTheme.drawOutline(graphics, bfx, bfy, bw, 10, active ? accent : 0xFF283A52);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(lbl), bfx + bw / 2, bfy + 2, active ? accent : GCGuiTheme.TEXT_MUTED, 0.72F, 1, bw - 4);
            bfx += bw + 2;
        }

        // Bottom HUD overlay: zoom info + [+][-][R] camera controls
        Component hint = Component.translatable("ui.galacticraft.rd_terminal.zoom_hint", ResearchCatalog.totalNodeCount(), Math.round(this.zoom * 100.0F));
        GCGuiTheme.drawScaledText(graphics, this.font, hint, vpX + 5, vpY + vpH - 10, 0xCC9BB9DC, 0.68F, 0, vpW - 60);

        String[] zBtns = {"+", "-", "R"};
        for (int i = 0; i < 3; i++) {
            int zx = vpX + vpW - 44 + i * 14;
            int zy = vpY + vpH - 14;
            boolean hov = mouseIn(mouseX, mouseY, zx, zy, 12, 11);
            GCGuiTheme.drawAerospaceButton(graphics, zx, zy, 12, 11, hov, false, GCGuiTheme.CYAN);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(zBtns[i]), zx + 6, zy + 2, GCGuiTheme.CYAN, 0.76F, 1, 10);
        }
    }

    private void drawWingTipPlanet(GuiGraphics g, int vpX, int vpY, float tipGridX, float tipGridY, float planetGridX, float planetGridY, ResourceLocation tex, int texSize, float worldSize, String label, int col, float animSeconds) {
        int tx = worldToScreenX(vpX, tipGridX * COL_STEP);
        int ty = worldToScreenY(vpY, tipGridY * ROW_STEP);
        int cx = worldToScreenX(vpX, planetGridX * COL_STEP);
        int cy = worldToScreenY(vpY, planetGridY * ROW_STEP) + Math.round(Mth.sin(animSeconds * 1.3F + planetGridX) * 1.5F);
        int sz = Mth.clamp(Math.round(worldSize * this.zoom), 20, 108);

        // Dashed vector tether connecting the outermost branch node to its destination planet
        GCGuiTheme.drawSegment(g, tx, ty, cx, cy, 1, (0x66 << 24) | (col & 0x00FFFFFF));

        if (cx + sz < vpX - 30 || cx - sz > vpX + VP_W + 30 || cy + sz < vpY - 30 || cy - sz > vpY + VP_H + 30) {
            return;
        }
        // Soft orbital halo around the giant destination planet
        int haloCol = (0x55 << 24) | (col & 0x00FFFFFF);
        GCGuiTheme.drawEllipseOutline(g, cx, cy, sz * 0.58F, sz * 0.58F, 0.0F, 28, haloCol);
        GCGuiTheme.drawBlendedSpriteScaled(g, tex, cx - sz / 2, cy - sz / 2, sz, sz, texSize, texSize);
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(label), cx, cy + sz / 2 + 3, col, 0.72F, 1, 96);
    }

    private void renderScienceArchives(GuiGraphics graphics, int vpX, int vpY, int vpW, int vpH, int mouseX, int mouseY, float animSeconds) {
        graphics.fillGradient(vpX + 1, vpY + 1, vpX + vpW - 1, vpY + vpH - 1, 0xFF0A1320, 0xFF050910);
        GCGuiTheme.drawStarfield(graphics, vpX + 1, vpY + 1, vpW - 2, vpH - 2, 17, 28, animSeconds);

        // Planet filter strip across top
        int fx = vpX + 4;
        int fy = vpY + 4;
        for (int i = 0; i < PLANET_FILTERS.length; i++) {
            String lbl = PLANET_FILTERS[i];
            int fw = Math.max(24, this.font.width(lbl) + 8);
            boolean active = i == this.planetFilterIdx;
            boolean hov = mouseIn(mouseX, mouseY, fx, fy, fw, 11);
            graphics.fill(fx, fy, fx + fw, fy + 11, active ? 0xFF1A3A4F : (hov ? 0xFF142436 : 0xFF101824));
            GCGuiTheme.drawOutline(graphics, fx, fy, fw, 11, active ? GCGuiTheme.CYAN : 0xFF25354A);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(lbl), fx + fw / 2, fy + 2, active ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED, 0.72F, 1, fw - 4);
            fx += fw + 2;
        }

        String totalLine = "LIFETIME: " + ClientResearchCache.totalScienceEarned() + " SP"
                + (ClientResearchCache.quantumArchiveBoost() ? " • QUANTUM 50%" : " • DIM 35%");
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(totalLine), vpX + 5, vpY + 18, GCGuiTheme.CYAN, 0.70F, 0, vpW - 10);

        List<ExperimentRecord> filtered = filteredArchives();
        int listX = vpX + 5;
        int listW = vpW - 18;
        if (filtered.isEmpty()) {
            GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable("ui.galacticraft.rd_terminal.no_archives"), listX + 6, vpY + 46, GCGuiTheme.TEXT_MUTED, 0.78F, 0, listW - 12);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable("ui.galacticraft.rd_terminal.no_archives_hint"), listX + 6, vpY + 60, GCGuiTheme.CYAN, 0.72F, 0, listW - 12);
            return;
        }

        int maxScroll = Math.max(0, filtered.size() - 3);
        this.archiveScroll = Mth.clamp(this.archiveScroll, 0, maxScroll);
        int cy = vpY + 28;
        for (int i = this.archiveScroll; i < filtered.size() && cy < vpY + vpH - 18; i++) {
            ExperimentRecord rec = filtered.get(i);
            boolean open = i == this.expandedArchiveIdx;
            int cardH = open ? 38 : 21;
            if (cy + cardH > vpY + vpH - 3) {
                break;
            }
            int col = rec.domain().colorArgb();
            graphics.fill(listX, cy, listX + listW, cy + cardH, open ? 0xFF101C2C : 0xFF0C1420);
            GCGuiTheme.drawOutline(graphics, listX, cy, listW, cardH, open ? col : 0xFF22334A);
            graphics.fill(listX, cy, listX + 3, cy + cardH, col);

            String title = (open ? "▼ " : "▶ ") + rec.planetLabel() + " • " + rec.title();
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(title), listX + 7, cy + 4, GCGuiTheme.TEXT_PRIMARY, 0.72F, 0, listW - 66);
            String spStr = rec.collectedSp() + "/" + rec.maxSpPool() + " SP";
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(spStr), listX + listW - 5, cy + 4, col, 0.72F, 2, 56);

            int barW = listW - 14;
            graphics.fill(listX + 7, cy + 13, listX + 7 + barW, cy + 17, 0xFF131D2B);
            float frac = rec.maxSpPool() > 0 ? Mth.clamp((float) rec.collectedSp() / rec.maxSpPool(), 0.0F, 1.0F) : 1.0F;
            int fillW = Math.round(barW * frac);
            if (fillW > 0) {
                graphics.fill(listX + 7, cy + 13, listX + 7 + fillW, cy + 17, frac >= 0.99F ? GCGuiTheme.EMERALD : col);
            }

            if (open) {
                int nextPct = rec.nextDiminishingPct(ClientResearchCache.quantumArchiveBoost());
                String det = "DOMÍNIO: " + rec.domain().shortCode() + "   •   PRÓXIMA COLETA: " + (nextPct > 0 ? nextPct + "% RENDIMENTO" : "MAXIMIZADO");
                GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(det), listX + 7, cy + 23, GCGuiTheme.CYAN, 0.68F, 0, listW - 14);
            }
            cy += cardH + 3;
        }

        // Interactive draggable scrollbar track on right edge of Archives viewport
        int sbX = vpX + vpW - 9;
        int sbY = vpY + 28;
        int sbH = vpH - 33;
        graphics.fill(sbX, sbY, sbX + 5, sbY + sbH, 0xFF0E1622);
        GCGuiTheme.drawOutline(graphics, sbX, sbY, 5, sbH, 0xFF24354C);
        int thumbH = maxScroll > 0 ? Math.max(14, (sbH - 2) * 3 / Math.max(3, filtered.size())) : (sbH - 2);
        int thumbY = sbY + 1 + (maxScroll > 0 ? Math.round((sbH - 2 - thumbH) * ((float) this.archiveScroll / (float) maxScroll)) : 0);
        graphics.fill(sbX + 1, thumbY, sbX + 4, thumbY + thumbH, this.draggingArchiveScroll ? 0xFFFFFFFF : GCGuiTheme.CYAN);
    }

    private void renderAtlasAndCommNet(GuiGraphics graphics, int vpX, int vpY, int vpW, int vpH, int mouseX, int mouseY, float animSeconds) {
        // Top Panel: LIVE SOLAR SYSTEM COMMNET RELAY MAP (vpX+4, vpY+4, 268x66)
        int mx = vpX + 4;
        int my = vpY + 4;
        int mw = vpW - 8;
        int mh = 66;
        graphics.fill(mx, my, mx + mw, my + mh, 0xFF040811);
        GCGuiTheme.drawOutline(graphics, mx, my, mw, mh, 0xFF1F344E);
        graphics.enableScissor(mx + 1, my + 1, mx + mw - 1, my + mh - 1);
        GCGuiTheme.drawStarfield(graphics, mx, my, mw, mh, 7, 45, animSeconds);

        int relays = ClientResearchCache.relaySummaries().size();
        String hdr = "REDE COMMNET • " + relays + " RELÉ(S) • BONUS +" + ClientResearchCache.networkBonusPct() + "%";
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(hdr), mx + 5, my + 3, GCGuiTheme.EMERALD, 0.68F, 0, mw - 10);

        // Concentric solar orbital arcs + Solar Sun on left
        int[] arcR = {48, 96, 152, 210};
        for (int r : arcR) {
            GCGuiTheme.drawEllipseArc(graphics, mx + 18.0F, my + 38.0F, r, r, 0.0F, -0.55F, 0.55F, 18, false, 0x2238D9F5);
        }
        GCGuiTheme.drawBlendedSpriteScaled(graphics, GCGuiSprites.SOLAR_SUN, mx + 6, my + 27, 22, 22, 26, 26);

        // 4 Clickable Planet Nodes along CommNet backbone with animated white data packets
        int[] px = {mx + 68, mx + 116, mx + 170, mx + 230};
        int[] py = {my + 38, my + 32, my + 44, my + 32};
        int[] psz = {16, 18, 16, 20};

        for (int i = 0; i < 3; i++) {
            int lineCol = i < 2 ? 0xCC3AD984 : 0xCCF5A623;
            GCGuiTheme.drawSegment(graphics, px[i], py[i], px[i + 1], py[i + 1], 1, lineCol);
            for (int k = 0; k < 2; k++) {
                float t = (animSeconds * 0.70F + i * 0.2F + k * 0.5F) % 1.0F;
                int dotX = Math.round(Mth.lerp(t, px[i], px[i + 1]));
                int dotY = Math.round(Mth.lerp(t, py[i], py[i + 1]));
                graphics.fill(dotX - 1, dotY - 1, dotX + 2, dotY + 2, 0xFFFFFFFF);
            }
        }

        for (int i = 0; i < ATLAS_BODIES.size(); i++) {
            AtlasBody b = ATLAS_BODIES.get(i);
            boolean sel = this.selectedAtlasIdx == i;
            if (sel) {
                GCGuiTheme.drawEllipseOutline(graphics, px[i], py[i], psz[i] * 0.5F + 3.0F, psz[i] * 0.5F + 3.0F, 0.0F, 18, GCGuiTheme.CYAN);
            }
            GCGuiTheme.drawBlendedSpriteScaled(graphics, b.sprite(), px[i] - psz[i] / 2, py[i] - psz[i] / 2, psz[i], psz[i], b.texSize(), b.texSize());
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(b.name()), px[i], py[i] + psz[i] / 2 + 2, sel ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_PRIMARY, 0.62F, 1, 44);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(b.sig() + " • " + b.lat()), px[i], py[i] - psz[i] / 2 - 7, GCGuiTheme.EMERALD, 0.58F, 1, 48);
        }
        graphics.disableScissor();

        // Bottom Strip: 4 Observatory Telescope Spectroscopy Capture Cards (vpY+73..128)
        List<AstroDiscovery> atlas = ClientResearchCache.astroAtlas();
        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable("ui.galacticraft.rd_terminal.atlas_captures", atlas.size()), vpX + 5, vpY + 73, GCGuiTheme.CYAN, 0.66F, 0, vpW - 10);

        for (int i = 0; i < ATLAS_BODIES.size(); i++) {
            AtlasBody b = ATLAS_BODIES.get(i);
            int cx = vpX + 4 + i * 67;
            int cy = vpY + 82;
            int cw = 65;
            int ch = 46;
            boolean sel = this.selectedAtlasIdx == i;
            boolean hov = mouseIn(mouseX, mouseY, cx, cy, cw, ch);
            graphics.fill(cx, cy, cx + cw, cy + ch, 0xFF0B121D);
            GCGuiTheme.drawOutline(graphics, cx, cy, cw, ch, sel ? GCGuiTheme.CYAN : (hov ? 0xFF3A5878 : 0xFF25374F));
            graphics.fill(cx + 3, cy + 3, cx + cw - 3, cy + 25, 0xFF03060C);
            GCGuiTheme.drawStarfield(graphics, cx + 3, cy + 3, cw - 6, 22, i * 17 + 3, 10, animSeconds);
            GCGuiTheme.drawBlendedSpriteScaled(graphics, b.sprite(), cx + (cw - 18) / 2, cy + 5, 18, 18, b.texSize(), b.texSize());
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(b.name()), cx + cw / 2, cy + 27, GCGuiTheme.TEXT_PRIMARY, 0.64F, 1, cw - 4);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(b.grav() + " • " + b.temp()), cx + cw / 2, cy + 34, GCGuiTheme.TEXT_MUTED, 0.56F, 1, cw - 4);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(b.spLabel()), cx + cw / 2, cy + 40, GCGuiTheme.EMERALD, 0.58F, 1, cw - 4);
        }
    }

    private void renderInspectorPanel(GuiGraphics graphics, int x, int y, int w, int h, int mouseX, int mouseY, float animSeconds) {
        GCGuiTheme.drawOledPanel(graphics, x, y, w, h, GCGuiTheme.OLED_BORDER, false);

        if (this.activeView == VIEW_ATLAS) {
            AtlasBody b = ATLAS_BODIES.get(Mth.clamp(this.selectedAtlasIdx, 0, ATLAS_BODIES.size() - 1));
            // Top Large Planet Space Preview (114x52)
            graphics.fill(x + 5, y + 5, x + w - 5, y + 57, 0xFF040811);
            GCGuiTheme.drawOutline(graphics, x + 5, y + 5, w - 10, 52, GCGuiTheme.CYAN);
            GCGuiTheme.drawStarfield(graphics, x + 5, y + 5, w - 10, 52, 41, 22, animSeconds);
            GCGuiTheme.drawBlendedSpriteScaled(graphics, b.sprite(), x + (w - 32) / 2, y + 15, 32, 32, b.texSize(), b.texSize());

            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(b.name()), x + w / 2, y + 61, GCGuiTheme.TEXT_PRIMARY, 0.84F, 1, w - 10);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(b.iso()), x + w / 2, y + 71, GCGuiTheme.CYAN, 0.68F, 1, w - 10);
            graphics.fill(x + 7, y + 80, x + w - 7, y + 81, 0xFF24344A);

            drawInspectorRow(graphics, x, y + 85, w, Component.translatable("ui.galacticraft.rd_terminal.gravity").getString(), b.grav(), GCGuiTheme.TEXT_PRIMARY);
            drawInspectorRow(graphics, x, y + 96, w, Component.translatable("ui.galacticraft.rd_terminal.temp").getString(), b.temp(), GCGuiTheme.AMBER_HOT);
            drawInspectorRow(graphics, x, y + 107, w, Component.translatable("ui.galacticraft.rd_terminal.solar_day").getString(), b.day(), GCGuiTheme.TEXT_MUTED);
            drawInspectorRow(graphics, x, y + 118, w, Component.translatable("ui.galacticraft.rd_terminal.atmosphere").getString(), b.atmo(), GCGuiTheme.CYAN);
            drawInspectorRow(graphics, x, y + 129, w, Component.translatable("ui.galacticraft.rd_terminal.signal_lat").getString(), b.sig() + " (" + b.lat() + ")", GCGuiTheme.EMERALD);
            drawInspectorRow(graphics, x, y + 140, w, Component.translatable("ui.galacticraft.rd_terminal.active_relays").getString(), ClientResearchCache.relaySummaries().size() + " SAT", GCGuiTheme.INDIGO);

            // Rainbow Optical Spectroscopy Bar with Dark Fraunhofer Absorption Lines
            int spX = x + 7;
            int spY = y + 155;
            int spW = w - 14;
            for (int sx = 0; sx < spW - 2; sx++) {
                boolean absorb = (sx % 15 == 0) || (sx % 29 == 0);
                int col = absorb ? 0xFF101822 : spectrumColor((float) sx / (float) (spW - 2));
                graphics.fill(spX + 1 + sx, spY + 1, spX + 2 + sx, spY + 10, col);
            }
            GCGuiTheme.drawOutline(graphics, spX, spY, spW, 11, 0xFF2A3F59);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable("ui.galacticraft.rd_terminal.science_label", b.spLabel()), x + w / 2, y + 171, GCGuiTheme.EMERALD, 0.76F, 1, w - 10);

            int btnX = x + 8;
            int btnY = y + h - 26;
            int btnW = w - 16;
            boolean hov = mouseIn(mouseX, mouseY, btnX, btnY, btnW, 18);
            GCGuiTheme.drawAerospaceButton(graphics, btnX, btnY, btnW, 18, hov, true, GCGuiTheme.EMERALD);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable("ui.galacticraft.rd_terminal.sync_data"), btnX + btnW / 2, btnY + 6, GCGuiTheme.EMERALD, 0.76F, 1, btnW - 6);
            return;
        }

        // Tech Tree / Archives Node Inspector
        ResearchNode sel = ResearchCatalog.get(this.selectedNodeId);
        if (sel == null) {
            return;
        }
        boolean unlocked = ClientResearchCache.isUnlocked(sel.id());
        boolean canResearch = canResearchNow(sel);
        int ncol = unlocked ? GCGuiTheme.EMERALD : (canResearch ? sel.branch().accentColor() : GCGuiTheme.TEXT_MUTED);

        // Top Hexagonal Node Header Card (114x30)
        graphics.fill(x + 5, y + 5, x + w - 5, y + 35, 0xFF101927);
        GCGuiTheme.drawOutline(graphics, x + 5, y + 5, w - 10, 30, 0xFF263850);
        GCGuiTheme.drawHexagon(graphics, x + 19.0F, y + 20.0F, 11.0F, 0xFF0A1019, ncol);
        Item iconItem = BuiltInRegistries.ITEM.get(sel.iconItemId());
        graphics.pose().pushPose();
        graphics.pose().translate(x + 12.0F, y + 13.0F, 0.0F);
        graphics.pose().scale(0.85F, 0.85F, 1.0F);
        graphics.renderItem(new ItemStack(iconItem == Items.AIR ? Items.PAPER : iconItem), 0, 0);
        graphics.pose().popPose();

        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("ERA " + sel.era() + " • " + sel.branch().tabLabel()), x + 34, y + 9, ncol, 0.66F, 0, w - 42);
        GCGuiTheme.drawScaledText(graphics, this.font, sel.localizedTitle(), x + 34, y + 19, GCGuiTheme.TEXT_PRIMARY, 0.72F, 0, w - 42);

        // 3 Stat Boxes: SP, DOMAIN, ERA
        drawStatCard(graphics, x + 6, y + 39, 35, 18, "SP", String.valueOf(sel.spCost()),
                ClientResearchCache.sciencePoints() >= sel.spCost() || unlocked ? GCGuiTheme.AMBER_HOT : GCGuiTheme.CORAL);
        drawStatCard(graphics, x + 44, y + 39, 35, 18, sel.domain().shortCode(),
                sel.requiredDomainPoints() > 0 ? String.valueOf(sel.requiredDomainPoints()) : "-",
                ClientResearchCache.domainPoints(sel.domain()) >= sel.requiredDomainPoints() || unlocked ? sel.domain().colorArgb() : GCGuiTheme.CORAL);
        drawStatCard(graphics, x + 82, y + 39, 35, 18, "ERA", "T" + sel.era(), GCGuiTheme.CYAN);

        Component stTxt = Component.translatable(unlocked
                ? "ui.galacticraft.rd_terminal.status_unlocked"
                : (canResearch ? "ui.galacticraft.rd_terminal.status_ready" : "ui.galacticraft.rd_terminal.status_locked"));
        GCGuiTheme.drawScaledText(graphics, this.font, stTxt, x + 7, y + 63, ncol, 0.72F, 0, w - 14);

        int cy = y + 75;
        if (sel.hasMilestoneRequirement()) {
            boolean msOk = ClientResearchCache.hasMilestone(sel.requiredMilestone());
            Component msLine = Component.literal(msOk ? "[OK] " : "[!] ").append(ResearchMilestone.localizedLabel(sel.requiredMilestone()));
            GCGuiTheme.drawScaledText(graphics, this.font, msLine, x + 7, cy, msOk ? GCGuiTheme.EMERALD : GCGuiTheme.AMBER_HOT, 0.68F, 0, w - 14);
            cy += 11;
        }

        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("Lab: " + sel.sourceLabName()), x + 7, cy, 0xFF9AC2D8, 0.68F, 0, w - 14);
        cy += 10;
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("@ " + sel.locationRequirement().label()), x + 7, cy, GCGuiTheme.TEXT_MUTED, 0.66F, 0, w - 14);
        cy += 13;

        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable("ui.galacticraft.rd_terminal.unlocks_header"), x + 7, cy, GCGuiTheme.CYAN, 0.70F, 0, w - 14);
        cy += 10;
        for (int k = 0; k < Math.min(4, sel.unlocks().size()); k++) {
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("- " + sel.unlocks().get(k)), x + 7, cy + k * 10, unlocked ? GCGuiTheme.EMERALD : 0xFFCBD5E1, 0.68F, 0, w - 14);
        }

        // 2 Dedicated Elevated Metallic Action Buttons
        int btnX = x + 8;
        int btnW = w - 16;

        int resY = y + h - 46;
        boolean resHov = mouseIn(mouseX, mouseY, btnX, resY, btnW, 18);
        GCGuiTheme.drawAerospaceButton(graphics, btnX, resY, btnW, 18, resHov && canResearch, canResearch, canResearch ? GCGuiTheme.CYAN : 0xFF3E4C60);
        Component resLbl = Component.translatable(unlocked
                ? "ui.galacticraft.rd_terminal.btn_researched"
                : (canResearch ? "ui.galacticraft.rd_terminal.btn_research" : "ui.galacticraft.rd_terminal.btn_requirements"));
        GCGuiTheme.drawScaledText(graphics, this.font, resLbl, btnX + btnW / 2, resY + 6,
                unlocked ? GCGuiTheme.EMERALD : (canResearch ? 0xFFFFFFFF : GCGuiTheme.TEXT_MUTED), 0.76F, 1, btnW - 6);

        int etchY = y + h - 24;
        boolean etchHov = mouseIn(mouseX, mouseY, btnX, etchY, btnW, 18);
        GCGuiTheme.drawAerospaceButton(graphics, btnX, etchY, btnW, 18, etchHov && unlocked, unlocked, unlocked ? GCGuiTheme.EMERALD : 0xFF3E4C60);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable("ui.galacticraft.rd_terminal.btn_etch"), btnX + btnW / 2, etchY + 6,
                unlocked ? GCGuiTheme.EMERALD : GCGuiTheme.TEXT_MUTED, 0.76F, 1, btnW - 6);
    }

    private void drawInspectorRow(GuiGraphics g, int x, int y, int w, String key, String val, int col) {
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(key), x + 7, y, GCGuiTheme.TEXT_MUTED, 0.66F, 0, w / 2);
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(val), x + w - 7, y, col, 0.66F, 2, w / 2 + 8);
    }

    private void drawStatCard(GuiGraphics g, int x, int y, int w, int h, String k, String v, int col) {
        g.fill(x, y, x + w, y + h, 0xFF0E1622);
        GCGuiTheme.drawOutline(g, x, y, w, h, 0xFF24354C);
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(k), x + w / 2, y + 2, GCGuiTheme.TEXT_MUTED, 0.62F, 1, w - 4);
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(v), x + w / 2, y + 9, col, 0.74F, 1, w - 4);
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

    private boolean canResearchNow(@NotNull ResearchNode node) {
        if (ClientResearchCache.isUnlocked(node.id()) || !arePrereqsMet(node)) {
            return false;
        }
        if (this.minecraft != null && this.minecraft.player != null && this.minecraft.player.isCreative()) {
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
            String pl = rec.planetLabel().toLowerCase(Locale.ROOT);
            if ("outer".equals(low)) {
                if (pl.contains("jupiter") || pl.contains("saturn") || pl.contains("uranus") || pl.contains("neptune")) {
                    out.add(rec);
                }
            } else if ("orbit".equals(low)) {
                if (pl.contains("orbit") || pl.contains("station") || pl.contains("asteroid")) {
                    out.add(rec);
                }
            } else if (pl.contains(low)) {
                out.add(rec);
            }
        }
        return out;
    }

    private void focusBranch(@Nullable ResearchBranch branch) {
        if (branch == null) {
            this.zoom = DEFAULT_ZOOM;
            this.panX = VP_W * 0.5F;
            this.panY = VP_H * 0.5F;
            return;
        }
        List<ResearchNode> nodes = ResearchCatalog.nodesForBranch(branch);
        if (nodes.isEmpty()) {
            return;
        }
        float sumX = 0.0F;
        float sumY = 0.0F;
        for (ResearchNode n : nodes) {
            sumX += n.gridX() * COL_STEP;
            sumY += n.gridY() * ROW_STEP;
        }
        float avgX = sumX / nodes.size();
        float avgY = sumY / nodes.size();
        this.zoom = 0.54F;
        this.panX = Mth.clamp(VP_W * 0.5F - avgX * this.zoom, -1350.0F, 1350.0F);
        this.panY = Mth.clamp(VP_H * 0.5F - avgY * this.zoom, -980.0F, 980.0F);
        this.selectedNodeId = nodes.get(0).id();
    }

    private int worldToScreenX(int vpX, float worldX) {
        return vpX + Math.round(worldX * this.zoom + this.panX);
    }

    private int worldToScreenY(int vpY, float worldY) {
        return vpY + Math.round(worldY * this.zoom + this.panY);
    }

    private int nodeCenterX(int vpX, @NotNull ResearchNode node) {
        return worldToScreenX(vpX, node.gridX() * COL_STEP);
    }

    private int nodeCenterY(int vpY, @NotNull ResearchNode node) {
        return worldToScreenY(vpY, node.gridY() * ROW_STEP);
    }

    private void drawTopTab(GuiGraphics graphics, int x, int y, int w, int h, String label, boolean active, int accent, int mouseX, int mouseY) {
        boolean hov = mouseIn(mouseX, mouseY, x, y, w, h);
        GCGuiTheme.drawAerospaceButton(graphics, x, y, w, h, hov, active, accent);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(label), x + w / 2, y + 3, active ? accent : GCGuiTheme.TEXT_MUTED, 0.72F, 1, w - 6);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int mx = (int) mouseX;
            int my = (int) mouseY;
            int x = this.leftPos;
            int y = this.topPos;

            // 3 Top Mode Tabs
            if (mouseIn(mx, my, x + 6, y + TAB_Y, TAB_W, TAB_H)) {
                this.activeView = VIEW_TREE;
                this.playButtonSound();
                return true;
            }
            if (mouseIn(mx, my, x + 99, y + TAB_Y, TAB_W, TAB_H)) {
                this.activeView = VIEW_ARCHIVES;
                this.playButtonSound();
                return true;
            }
            if (mouseIn(mx, my, x + 192, y + TAB_Y, TAB_W, TAB_H)) {
                this.activeView = VIEW_ATLAS;
                ClientPlayNetworking.send(new ResearchTerminalActionPayload(this.menu.be.getBlockPos(), ResearchTerminalActionPayload.ACTION_SYNC_NOW, Constant.id("sync")));
                this.playButtonSound();
                return true;
            }

            // Right Inspector Action Buttons
            int insBtnX = x + INS_X + 8;
            int insBtnW = INS_W - 16;
            if (this.activeView == VIEW_ATLAS) {
                if (mouseIn(mx, my, insBtnX, y + INS_Y + INS_H - 26, insBtnW, 18)) {
                    ClientPlayNetworking.send(new ResearchTerminalActionPayload(this.menu.be.getBlockPos(), ResearchTerminalActionPayload.ACTION_SYNC_NOW, Constant.id("sync")));
                    this.playButtonSound();
                    return true;
                }
            } else if (this.selectedNodeId != null) {
                if (mouseIn(mx, my, insBtnX, y + INS_Y + INS_H - 46, insBtnW, 18)) {
                    if (!ClientResearchCache.isUnlocked(this.selectedNodeId)) {
                        ClientPlayNetworking.send(new ResearchTerminalActionPayload(this.menu.be.getBlockPos(), ResearchTerminalActionPayload.ACTION_UNLOCK_NODE, this.selectedNodeId));
                        this.playButtonSound();
                    }
                    return true;
                }
                if (mouseIn(mx, my, insBtnX, y + INS_Y + INS_H - 24, insBtnW, 18)) {
                    if (ClientResearchCache.isUnlocked(this.selectedNodeId)) {
                        ClientPlayNetworking.send(new ResearchTerminalActionPayload(this.menu.be.getBlockPos(), ResearchTerminalActionPayload.ACTION_ETCH_SCHEMATIC, this.selectedNodeId));
                        this.playButtonSound();
                    }
                    return true;
                }
            }

            int vpX = x + VP_X;
            int vpY = y + VP_Y;
            if (this.activeView == VIEW_TREE && mouseIn(mx, my, vpX, vpY, VP_W, VP_H)) {
                // Branch filter pills
                int bfx = vpX + 3;
                int bfy = vpY + 3;
                ResearchBranch[] branches = ResearchBranch.values();
                for (int i = 0; i <= branches.length; i++) {
                    String lbl = i == 0 ? "ALL" : branches[i - 1].tabLabel();
                    int bw = Math.max(20, this.font.width(lbl) + 6);
                    if (mouseIn(mx, my, bfx, bfy, bw, 10)) {
                        this.branchFilterIdx = i;
                        focusBranch(i == 0 ? null : branches[i - 1]);
                        this.playButtonSound();
                        return true;
                    }
                    bfx += bw + 2;
                }
                // Bottom-right [+][-][R] buttons
                for (int i = 0; i < 3; i++) {
                    int zx = vpX + VP_W - 44 + i * 14;
                    int zy = vpY + VP_H - 14;
                    if (mouseIn(mx, my, zx, zy, 12, 11)) {
                        if (i == 0) {
                            this.zoom = Mth.clamp(this.zoom + 0.10F, MIN_ZOOM, MAX_ZOOM);
                        } else if (i == 1) {
                            this.zoom = Mth.clamp(this.zoom - 0.10F, MIN_ZOOM, MAX_ZOOM);
                        } else {
                            this.branchFilterIdx = 0;
                            this.zoom = DEFAULT_ZOOM;
                            this.panX = VP_W * 0.5F;
                            this.panY = VP_H * 0.5F;
                        }
                        this.playButtonSound();
                        return true;
                    }
                }
                // Hexagonal node hit test
                int hitR = Math.max(7, Math.round(Mth.clamp(HEX_BASE_RADIUS * this.zoom, 6.0F, 22.0F)));
                for (ResearchNode node : ResearchCatalog.allNodes()) {
                    int ncx = nodeCenterX(vpX, node);
                    int ncy = nodeCenterY(vpY, node);
                    if (mouseIn(mx, my, ncx - hitR, ncy - hitR, hitR * 2, hitR * 2)) {
                        this.selectedNodeId = node.id();
                        this.playButtonSound();
                        return true;
                    }
                }
                // Drag pan
                this.draggingTree = true;
                this.dragStartMouseX = mouseX;
                this.dragStartMouseY = mouseY;
                this.dragStartPanX = this.panX;
                this.dragStartPanY = this.panY;
                return true;
            } else if (this.activeView == VIEW_ARCHIVES && mouseIn(mx, my, vpX, vpY, VP_W, VP_H)) {
                int fx = vpX + 4;
                int fy = vpY + 4;
                for (int i = 0; i < PLANET_FILTERS.length; i++) {
                    int fw = Math.max(24, this.font.width(PLANET_FILTERS[i]) + 8);
                    if (mouseIn(mx, my, fx, fy, fw, 11)) {
                        this.planetFilterIdx = i;
                        this.archiveScroll = 0;
                        this.expandedArchiveIdx = 0;
                        this.playButtonSound();
                        return true;
                    }
                    fx += fw + 2;
                }
                // Archives draggable scrollbar hit check
                int sbX = vpX + VP_W - 11;
                int sbY = vpY + 28;
                int sbH = VP_H - 33;
                if (mouseIn(mx, my, sbX, sbY, 9, sbH)) {
                    this.draggingArchiveScroll = true;
                    updateArchiveScrollFromMouse(mouseY, sbY, sbH);
                    return true;
                }
                // Accordion expand/collapse clicks
                List<ExperimentRecord> filtered = filteredArchives();
                int cy = vpY + 28;
                for (int i = this.archiveScroll; i < filtered.size() && cy < vpY + VP_H - 18; i++) {
                    int cardH = (i == this.expandedArchiveIdx) ? 38 : 21;
                    if (mouseIn(mx, my, vpX + 5, cy, VP_W - 18, cardH)) {
                        this.expandedArchiveIdx = (this.expandedArchiveIdx == i) ? -1 : i;
                        this.playButtonSound();
                        return true;
                    }
                    cy += cardH + 3;
                }
            } else if (this.activeView == VIEW_ATLAS && mouseIn(mx, my, vpX, vpY, VP_W, VP_H)) {
                // Clickable planet nodes on CommNet map
                int mapX = vpX + 4;
                int mapY = vpY + 4;
                int[] px = {mapX + 68, mapX + 116, mapX + 170, mapX + 230};
                int[] py = {mapY + 38, mapY + 32, mapY + 44, mapY + 32};
                for (int i = 0; i < ATLAS_BODIES.size(); i++) {
                    if (mouseIn(mx, my, px[i] - 14, py[i] - 14, 28, 28)) {
                        this.selectedAtlasIdx = i;
                        this.playButtonSound();
                        return true;
                    }
                }
                // Clickable spectroscopy capture cards at bottom
                for (int i = 0; i < ATLAS_BODIES.size(); i++) {
                    int cx = vpX + 4 + i * 67;
                    int cy = vpY + 82;
                    if (mouseIn(mx, my, cx, cy, 65, 46)) {
                        this.selectedAtlasIdx = i;
                        this.playButtonSound();
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void updateArchiveScrollFromMouse(double mouseY, int sbY, int sbH) {
        int maxScroll = Math.max(0, filteredArchives().size() - 3);
        if (maxScroll <= 0) {
            this.archiveScroll = 0;
            return;
        }
        float frac = Mth.clamp((float) ((mouseY - sbY) / Math.max(1.0, sbH)), 0.0F, 1.0F);
        this.archiveScroll = Math.round(frac * maxScroll);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.draggingArchiveScroll && button == 0 && this.activeView == VIEW_ARCHIVES) {
            updateArchiveScrollFromMouse(mouseY, this.topPos + VP_Y + 28, VP_H - 33);
            return true;
        }
        if (this.draggingTree && button == 0 && this.activeView == VIEW_TREE) {
            this.panX = Mth.clamp(this.dragStartPanX + (float) (mouseX - this.dragStartMouseX), -1350.0F, 1350.0F);
            this.panY = Mth.clamp(this.dragStartPanY + (float) (mouseY - this.dragStartMouseY), -980.0F, 980.0F);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && this.draggingArchiveScroll) {
            this.draggingArchiveScroll = false;
            return true;
        }
        if (button == 0 && this.draggingTree) {
            this.draggingTree = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int vpX = this.leftPos + VP_X;
        int vpY = this.topPos + VP_Y;
        if (mouseIn(mouseX, mouseY, vpX, vpY, VP_W, VP_H)) {
            if (this.activeView == VIEW_TREE) {
                float oldZoom = this.zoom;
                float nextZoom = Mth.clamp(oldZoom + (float) scrollY * 0.07F, MIN_ZOOM, MAX_ZOOM);
                if (nextZoom != oldZoom) {
                    float localX = (float) mouseX - vpX;
                    float localY = (float) mouseY - vpY;
                    float worldX = (localX - this.panX) / oldZoom;
                    float worldY = (localY - this.panY) / oldZoom;
                    this.zoom = nextZoom;
                    this.panX = Mth.clamp(localX - worldX * nextZoom, -1350.0F, 1350.0F);
                    this.panY = Mth.clamp(localY - worldY * nextZoom, -980.0F, 980.0F);
                }
                return true;
            } else if (this.activeView == VIEW_ARCHIVES) {
                int maxScroll = Math.max(0, filteredArchives().size() - 3);
                this.archiveScroll = Mth.clamp(this.archiveScroll - (scrollY > 0 ? 1 : -1), 0, maxScroll);
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
}
