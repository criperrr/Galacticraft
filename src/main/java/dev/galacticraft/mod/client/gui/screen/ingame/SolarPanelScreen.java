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

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import dev.galacticraft.api.wear.WearState;
import dev.galacticraft.machinelib.api.block.entity.MachineBlockEntity;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.api.block.entity.SolarPanel;
import dev.galacticraft.mod.api.block.entity.SolarPanel.SolarPanelSource;
import dev.galacticraft.mod.api.solarpanel.LightSource;
import dev.galacticraft.mod.api.solarpanel.SolarPanelRegistry;
import dev.galacticraft.mod.client.gui.screen.base.GCMachineScreen;
import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.network.c2s.SwapMachinePartPayload;
import dev.galacticraft.mod.screen.SolarPanelMenu;
import dev.galacticraft.mod.util.DrawableUtil;
import dev.galacticraft.mod.util.Translations;
import dev.galacticraft.mod.wear.MachineMaintenanceSnapshot;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Modernized aerospace screen for Basic and Advanced Solar Panels featuring the 3x3 sapphire
 * wafer matrix with per-cell blockage telemetry, animated energy conduit, and a scissor-clipped
 * multi-band atmospheric sky dome with Sun corona and articulated 3D miniature solar wing tracker.
 */
@Environment(EnvType.CLIENT)
public class SolarPanelScreen<Machine extends MachineBlockEntity & SolarPanel, Menu extends SolarPanelMenu<Machine>> extends GCMachineScreen<Machine, Menu> {
    private static final int GRID_X = 34;
    private static final int GRID_Y = 22;
    private static final int CELL_OFFSET = 4;
    private static final int CELL_STRIDE = 20;
    private static final int CELL_SIZE = 18;

    private static final int DOME_X = 108;
    private static final int DOME_Y = 22;
    private static final int DOME_W = 110;
    private static final int DOME_H = 80;
    private static final int SKY_H = 56;

    private static final Component DAY = Component.translatable(Translations.SolarPanel.DAY).setStyle(Constant.Text.YELLOW_STYLE);
    private static final Component NIGHT = Component.translatable(Translations.SolarPanel.NIGHT).setStyle(Constant.Text.WHITE_STYLE);
    private static final Component OVERCAST = Component.translatable(Translations.SolarPanel.OVERCAST).setStyle(Constant.Text.BLUE_STYLE);
    private static final Component STORMY = Component.translatable(Translations.SolarPanel.STORMY).setStyle(Constant.Text.DARK_GRAY_STYLE);
    private static final Component BLOCKED = Component.translatable(Translations.SolarPanel.BLOCKED).setStyle(Constant.Text.DARK_RED_STYLE);
    private static final Component MISSING_SOURCE = Component.translatable(Translations.SolarPanel.MISSING_SOURCE).setStyle(Constant.Text.RED_STYLE);

    private final Map<SolarPanelSource, LightSource> lightSources;
    private final List<Component> lightSourceTooltip = new ArrayList<>(5);
    private final List<Component> cellTooltipBuffer = new ArrayList<>(4);

    public SolarPanelScreen(Menu menu, Inventory inv, Component title) {
        super(menu, title);
        this.imageWidth = 226;
        this.imageHeight = 200;
        this.capacitorX = 8;
        this.capacitorY = 22;
        this.capacitorHeight = 48;
        this.lightSources = SolarPanelRegistry.getLightSources(this.menu.playerInventory.player.level().dimension());
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        return GCGuiTheme.SlotRole.ENERGY;
    }

    @Override
    protected boolean showMaintenanceSideTab() {
        // Solar panels expose their photovoltaic wafers directly inside the central 3x3 matrix.
        return false;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        SolarPanelSource source = this.menu.getSource();
        long gen = this.menu.getCurrentEnergyGeneration();
        boolean generating = gen > 0;
        MachineMaintenanceSnapshot maintSnap = this.getMaintenanceSnapshot();
        boolean interactiveParts = maintSnap.supported() && !maintSnap.slots().isEmpty() && !maintSnap.wearDisabled();
        boolean hardcoreGrid = interactiveParts && maintSnap.hardcoreLayout() && maintSnap.slots().size() >= 9;
        boolean alert = source == SolarPanelSource.NO_LIGHT_SOURCE
                || source == SolarPanelSource.STORMY
                || this.hasBlockedCells()
                || (interactiveParts && !maintSnap.wearDisabled() && maintSnap.installedCount() == 0);
        boolean advanced = this.menu.followsSun();

        // Exact edge-to-edge energy conduit from wafer matrix left edge (34) into capacitor right edge (24)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 24, this.topPos + 48, 10, GCGuiTheme.AMBER_HOT, generating, animSeconds, true);

        // 1. 3x3 Chamfered Sapphire Wafer Matrix (directly interactive replaceable wafer slots!)
        int sx = this.leftPos + GRID_X;
        int sy = this.topPos + GRID_Y;
        graphics.blit(GCGuiSprites.SOLAR_WAFER_GRID, sx, sy, 0, 0, 66, 66, 66, 66);

        boolean[] blockage = this.menu.getBlockage();
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                int idx = row * 3 + col;
                int cx = sx + CELL_OFFSET + col * CELL_STRIDE;
                int cy = sy + CELL_OFFSET + row * CELL_STRIDE;
                boolean blocked = blockage[idx];
                MachineMaintenanceSnapshot.SlotSnapshot slot = interactiveParts
                        ? maintSnap.slots().get(hardcoreGrid ? idx : 0)
                        : null;
                boolean installed = slot == null || maintSnap.wearDisabled() || slot.installed();

                if (!installed) {
                    // Recessed dark empty wafer bay with dimmed ghost wafer icon
                    graphics.fill(cx, cy, cx + CELL_SIZE, cy + CELL_SIZE, 0xFF0B111C);
                    GCGuiTheme.drawOutline(graphics, cx, cy, CELL_SIZE, CELL_SIZE, 0xFF283444);
                    Item expectedItem = BuiltInRegistries.ITEM.get(slot.expectedItemId());
                    RenderSystem.enableBlend();
                    RenderSystem.setShaderColor(0.55F, 0.60F, 0.72F, 0.34F);
                    graphics.renderItem(new ItemStack(expectedItem), cx + 1, cy + 1);
                    RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                    RenderSystem.disableBlend();
                } else {
                    if (slot != null && !maintSnap.wearDisabled()) {
                        WearState ws = slot.wearState();
                        if (ws == WearState.WORN) {
                            graphics.fill(cx, cy, cx + CELL_SIZE, cy + CELL_SIZE, 0x48F5A623);
                        } else if (ws == WearState.CRITICAL) {
                            graphics.fill(cx, cy, cx + CELL_SIZE, cy + CELL_SIZE, 0x78A82228);
                        }
                    }
                    if (!blocked && generating && (slot == null || maintSnap.wearDisabled() || slot.integrityPct() > 0 || !hardcoreGrid)) {
                        int pY = Math.floorMod(Math.round(animSeconds * 24.0F + row * 7 + col * 5), 15);
                        graphics.fill(cx + 5, cy + 1 + pY, cx + 6, cy + 3 + pY, 0xFFFFF29C);
                        graphics.fill(cx + 12, cy + 1 + ((pY + 8) % 15), cx + 13, cy + 3 + ((pY + 8) % 15), 0xFFFFF29C);
                    }
                    // Bottom 2px integrity micro-bar inside each installed cell
                    if (slot != null && !maintSnap.wearDisabled()) {
                        int barX = cx + 2;
                        int barY = cy + CELL_SIZE - 3;
                        int barW = CELL_SIZE - 4;
                        graphics.fill(barX, barY, barX + barW, barY + 2, 0xCC090E16);
                        int fillW = Math.max(1, Math.round(barW * (slot.integrityPct() / 100.0F)));
                        graphics.fill(barX, barY, barX + fillW, barY + 2, slot.wearState().argbColor());
                    }
                }

                if (blocked) {
                    graphics.fill(cx, cy, cx + CELL_SIZE, cy + CELL_SIZE, 0x70F24848);
                    GCGuiTheme.drawOutline(graphics, cx + 1, cy + 1, CELL_SIZE - 2, CELL_SIZE - 2, 0xFFFF6B6B);
                }
                if (DrawableUtil.mouseIn(mouseX, mouseY, cx, cy, CELL_SIZE, CELL_SIZE)) {
                    graphics.fill(cx, cy, cx + CELL_SIZE, cy + CELL_SIZE, 0x38FFFFFF);
                    int hoverBorder = (blocked || !installed) ? GCGuiTheme.CORAL : GCGuiTheme.CYAN;
                    GCGuiTheme.drawOutline(graphics, cx, cy, CELL_SIZE, CELL_SIZE, hoverBorder);
                }
            }
        }

        // Compact tracking status badge + [ALL] quick-fill button under 3x3 wafer matrix (matches verified layout 1:1)
        int badgeY = sy + 69;
        int ledColor = alert ? GCGuiTheme.CORAL : (generating ? GCGuiTheme.EMERALD : 0xFF425268);
        Component modeLabel = Component.translatable(advanced ? Translations.Ui.SOLAR_TRACKER_MPPT : Translations.Ui.SOLAR_TRACKER_FIXED);
        if (interactiveParts && !maintSnap.wearDisabled()) {
            int badgeX = sx;
            int badgeW = 40;
            graphics.fill(badgeX, badgeY, badgeX + badgeW, badgeY + 11, 0xFF18202C);
            GCGuiTheme.drawOutline(graphics, badgeX, badgeY, badgeW, 11, 0xFF3D4E66);
            graphics.fill(badgeX + 3, badgeY + 4, badgeX + 6, badgeY + 7, ledColor);
            GCGuiTheme.drawScaledText(graphics, this.font, modeLabel, badgeX + 23, badgeY + 3, GCGuiTheme.TEXT_PRIMARY, 0.70F, 1, 30);

            int allX = sx + 42;
            int allW = 24;
            boolean allHovered = DrawableUtil.mouseIn(mouseX, mouseY, allX, badgeY, allW, 11);
            GCGuiTheme.drawAerospaceButton(graphics, allX, badgeY, allW, 11, allHovered, false, GCGuiTheme.CYAN);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable("ui.galacticraft.maintenance.all_short"),
                    allX + allW / 2, badgeY + 3, allHovered ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_PRIMARY, 0.68F, 1, 20);
        } else {
            int badgeX = sx + 10;
            graphics.fill(badgeX, badgeY, badgeX + 46, badgeY + 11, 0xFF18202C);
            GCGuiTheme.drawOutline(graphics, badgeX, badgeY, 46, 11, 0xFF3D4E66);
            graphics.fill(badgeX + 3, badgeY + 4, badgeX + 6, badgeY + 7, ledColor);
            GCGuiTheme.drawScaledText(graphics, this.font, modeLabel, badgeX + 26, badgeY + 3, GCGuiTheme.TEXT_PRIMARY, 0.72F, 1);
        }

        // 2. Right-hand Multi-Band Atmospheric Sky Dome + Articulated Miniature Solar Wing Tracker
        int dx = this.leftPos + DOME_X;
        int dy = this.topPos + DOME_Y;
        int domeBorder = alert ? GCGuiTheme.CORAL : (generating ? GCGuiTheme.AMBER : GCGuiTheme.OLED_BORDER);
        GCGuiTheme.drawOledPanel(graphics, dx, dy, DOME_W, DOME_H, domeBorder, false);

        graphics.enableScissor(dx + 1, dy + 1, dx + DOME_W - 1, dy + 1 + SKY_H);
        this.renderSkyDomeScene(graphics, dx, dy, source, generating, advanced, animSeconds);
        graphics.disableScissor();

        // Bottom telemetry strip inside Sky Dome OLED
        graphics.fill(dx + 1, dy + 1 + SKY_H, dx + DOME_W - 1, dy + 2 + SKY_H, 0xFF263952);
        int displayPct = (interactiveParts && !maintSnap.wearDisabled())
                ? maintSnap.averageIntegrityPct()
                : Math.round((this.countUnblockedCells() / 9.0F) * 100.0F);
        int pctColor = (interactiveParts && !maintSnap.wearDisabled())
                ? (displayPct <= 0 ? GCGuiTheme.CORAL : WearState.fromIntegrity(displayPct).argbColor())
                : GCGuiTheme.AMBER_HOT;
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.literal((gen > 0 ? "+" : "") + gen + " gJ/t"),
                dx + 5, dy + 61,
                alert ? GCGuiTheme.CORAL : (generating ? GCGuiTheme.EMERALD : GCGuiTheme.TEXT_MUTED),
                0.78F, 0);
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.literal(displayPct + "%"),
                dx + DOME_W - 5, dy + 61,
                pctColor,
                0.78F, 2);
        LightSource lightSource = this.lightSources.get(source);
        if (lightSource != null) {
            GCGuiTheme.drawScaledText(graphics, this.font, lightSource.name(), dx + 5, dy + 71, GCGuiTheme.TEXT_MUTED, 0.68F, 0, DOME_W - 10);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        MachineMaintenanceSnapshot maintSnap = this.getMaintenanceSnapshot();
        boolean interactiveParts = maintSnap.supported() && !maintSnap.slots().isEmpty() && !maintSnap.wearDisabled();
        if (interactiveParts) {
            boolean hardcoreGrid = maintSnap.hardcoreLayout() && maintSnap.slots().size() >= 9;
            int sx = this.leftPos + GRID_X;
            int sy = this.topPos + GRID_Y;
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 3; col++) {
                    int cx = sx + CELL_OFFSET + col * CELL_STRIDE;
                    int cy = sy + CELL_OFFSET + row * CELL_STRIDE;
                    if (DrawableUtil.mouseIn(mouseX, mouseY, cx, cy, CELL_SIZE, CELL_SIZE)) {
                        int slotIdx = hardcoreGrid ? (row * 3 + col) : 0;
                        boolean quickExtract = hasShiftDown() || button == 1;
                        ClientPlayNetworking.send(new SwapMachinePartPayload(this.menu.be.getBlockPos(), slotIdx, quickExtract));
                        this.playUiClick();
                        return true;
                    }
                }
            }
            if (!maintSnap.wearDisabled() && DrawableUtil.mouseIn(mouseX, mouseY, sx + 42, sy + 69, 24, 11)) {
                ClientPlayNetworking.send(new SwapMachinePartPayload(this.menu.be.getBlockPos(), -1, false));
                this.playUiClick();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void playUiClick() {
        if (this.minecraft != null) {
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
    }

    private void renderSkyDomeScene(GuiGraphics graphics, int dx, int dy, SolarPanelSource source, boolean generating, boolean advanced, float animSeconds) {
        int innerW = DOME_W - 2;
        int skyTop;
        int skyMid;
        int skyBot;
        if (source == SolarPanelSource.DAY) {
            skyTop = 0xFF051024;
            skyMid = 0xFF0F2A54;
            skyBot = 0xFF456D94;
        } else if (source == SolarPanelSource.OVERCAST || source == SolarPanelSource.STORMY) {
            skyTop = 0xFF14121D;
            skyMid = 0xFF282230;
            skyBot = 0xFF3E3442;
        } else {
            skyTop = 0xFF03060E;
            skyMid = 0xFF0A1426;
            skyBot = 0xFF13243E;
        }
        graphics.fillGradient(dx + 1, dy + 1, dx + 1 + innerW, dy + 28, skyTop, skyMid);
        graphics.fillGradient(dx + 1, dy + 28, dx + 1 + innerW, dy + 1 + SKY_H, skyMid, skyBot);

        // Twinkling stars
        int starColor = source == SolarPanelSource.DAY ? 0x33E1F4FF : 0xBBE1F4FF;
        for (int i = 0; i < 18; i++) {
            int stX = dx + 4 + ((i * 19 + 7) % (innerW - 8));
            int stY = dy + 3 + ((i * 11 + 3) % 24);
            graphics.fill(stX, stY, stX + 1, stY + 1, starColor);
        }

        // Compute sun orbital arc position from real world sun angle
        float sunAngleWorld = this.minecraft != null && this.minecraft.level != null
                ? this.minecraft.level.getSunAngle(1.0F)
                : 0.0F;
        float sunNorm = Mth.clamp(0.5F + 0.45F * Mth.sin(sunAngleWorld), 0.1F, 0.9F);
        float arcAngle = (float) Math.PI + 0.28F + sunNorm * ((float) Math.PI - 0.56F);
        float dcx = dx + DOME_W * 0.5F;
        float dcy = dy + 50.0F;
        float sunX = dcx + Mth.cos(arcAngle) * 42.0F;
        float sunY = dcy + Mth.sin(arcAngle) * 34.0F;

        // Dashed orbital sun path arc
        for (int step = 0; step < 18; step++) {
            float a = (float) Math.PI + (step / 17.0F) * (float) Math.PI;
            int ax = Math.round(dcx + Mth.cos(a) * 42.0F);
            int ay = Math.round(dcy + Mth.sin(a) * 34.0F);
            graphics.fill(ax, ay, ax + 1, ay + 1, 0x3DFFE084);
        }

        // Sun glow, rotating corona rays, and shaded Sun sprite
        if (source == SolarPanelSource.DAY || source == SolarPanelSource.OVERCAST) {
            int isx = Math.round(sunX);
            int isy = Math.round(sunY);
            graphics.fill(isx - 11, isy - 11, isx + 11, isy + 11, 0x22FFD86E);
            graphics.fill(isx - 8, isy - 8, isx + 8, isy + 8, 0x38FFF29C);
            for (int r = 0; r < 8; r++) {
                float ra = animSeconds * 0.9F + r * (Mth.TWO_PI / 8.0F);
                float rLen = (r % 2 == 0) ? 11.0F : 9.0F;
                GCGuiTheme.drawSegment(graphics,
                        sunX + Mth.cos(ra) * 6.0F, sunY + Mth.sin(ra) * 6.0F,
                        sunX + Mth.cos(ra) * rLen, sunY + Mth.sin(ra) * rLen,
                        1, 0xCCFFEC84);
            }
            RenderSystem.enableBlend();
            graphics.pose().pushPose();
            graphics.pose().translate(sunX - 9.0F, sunY - 9.0F, 0.0F);
            graphics.pose().scale(18.0F / 26.0F, 18.0F / 26.0F, 1.0F);
            graphics.blit(GCGuiSprites.SOLAR_SUN, 0, 0, 0, 0, 26, 26, 26, 26);
            graphics.pose().popPose();
            RenderSystem.disableBlend();
        }

        // Drifting clouds (bright wispy clouds on Day, dark clouds on Overcast/Stormy)
        int cloudCount = (source == SolarPanelSource.OVERCAST || source == SolarPanelSource.STORMY) ? 4 : (source == SolarPanelSource.DAY ? 2 : 0);
        for (int cl = 0; cl < cloudCount; cl++) {
            int clx = dx + 3 + Math.floorMod(Math.round(animSeconds * (5.0F + cl * 2.0F) + cl * 31.0F), Math.max(10, innerW - 24));
            int cly = dy + 10 + cl * 7;
            int cloudCol = (source == SolarPanelSource.DAY) ? 0x45C3DAF2 : 0xDD383044;
            int cloudTop = (source == SolarPanelSource.DAY) ? 0x55FFF4D0 : 0xDD524662;
            graphics.fill(clx, cly, clx + 22, cly + 4, cloudCol);
            graphics.fill(clx + 4, cly - 2, clx + 18, cly, cloudTop);
        }

        // Planetary horizon mountains & pad floor
        int horizonY = dy + 50;
        for (int mx = 0; mx < innerW; mx++) {
            int ridge = 4 + Math.round(Mth.sin(mx * 0.14F) * 3.0F + Mth.cos(mx * 0.07F) * 2.0F);
            graphics.fill(dx + 1 + mx, horizonY - ridge, dx + 2 + mx, horizonY, 0xFF18283E);
        }
        graphics.fill(dx + 1, horizonY, dx + 1 + innerW, dy + 1 + SKY_H, 0xFF111A28);
        graphics.fill(dx + 1, horizonY, dx + 1 + innerW, horizonY + 1, 0xFF314764);

        // Miniature articulated 3D solar tracker mast & twin photovoltaic wings
        int icx = Math.round(dcx);
        int icy = Math.round(dcy);
        graphics.fill(icx - 10, icy + 1, icx + 10, icy + 5, 0xFF2A3648);
        graphics.fill(icx - 2, icy - 10, icx + 2, icy + 1, 0xFF768EA8);
        if (Mth.sin(animSeconds * 6.5F) > 0.0F) {
            graphics.fill(icx - 1, icy - 13, icx + 1, icy - 11, GCGuiTheme.CORAL);
        }

        float tilt = (generating && advanced) ? (arcAngle - (float) (Math.PI * 1.5)) * 0.58F : 0.0F;
        graphics.pose().pushPose();
        graphics.pose().translate(dcx, dcy - 10.0F, 0.0F);
        graphics.pose().mulPose(Axis.ZP.rotation(tilt));
        graphics.fill(-19, 1, 19, 3, 0xFF4E627A);
        drawMiniWing(graphics, -18, -4, generating);
        drawMiniWing(graphics, 2, -4, generating);
        graphics.pose().popPose();
    }

    private static void drawMiniWing(GuiGraphics graphics, int wx, int wy, boolean generating) {
        graphics.fill(wx, wy, wx + 16, wy + 5, 0xFF0F3670);
        GCGuiTheme.drawOutline(graphics, wx, wy, 16, 5, 0xFFB4D0EC);
        graphics.fill(wx + 1, wy + 1, wx + 15, wy + 4, generating ? 0xFF2882D8 : 0xFF163664);
        graphics.fill(wx + 5, wy + 1, wx + 6, wy + 4, 0xFFD8F0FF);
        graphics.fill(wx + 10, wy + 1, wx + 11, wy + 4, 0xFFD8F0FF);
    }

    private boolean hasBlockedCells() {
        for (boolean blocked : this.menu.getBlockage()) {
            if (blocked) {
                return true;
            }
        }
        return false;
    }

    private int countUnblockedCells() {
        int count = 0;
        for (boolean blocked : this.menu.getBlockage()) {
            if (!blocked) {
                count++;
            }
        }
        return count;
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        int sx = this.leftPos + GRID_X;
        int sy = this.topPos + GRID_Y;
        boolean[] blockage = this.menu.getBlockage();
        MachineMaintenanceSnapshot maintSnap = this.getMaintenanceSnapshot();
        boolean interactiveParts = maintSnap.supported() && !maintSnap.slots().isEmpty() && !maintSnap.wearDisabled();
        boolean hardcoreGrid = interactiveParts && maintSnap.hardcoreLayout() && maintSnap.slots().size() >= 9;

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                int idx = row * 3 + col;
                int cx = sx + CELL_OFFSET + col * CELL_STRIDE;
                int cy = sy + CELL_OFFSET + row * CELL_STRIDE;
                if (DrawableUtil.mouseIn(mouseX, mouseY, cx, cy, CELL_SIZE, CELL_SIZE)) {
                    Component statusComp;
                    if (blockage[idx]) {
                        statusComp = BLOCKED;
                    } else {
                        statusComp = switch (this.menu.getSource()) {
                            case DAY -> DAY;
                            case OVERCAST -> OVERCAST;
                            case STORMY -> STORMY;
                            case NIGHT -> NIGHT;
                            case NO_LIGHT_SOURCE -> MISSING_SOURCE;
                        };
                    }
                    this.cellTooltipBuffer.clear();
                    this.cellTooltipBuffer.add(Component.translatable(Translations.SolarPanel.STATUS).setStyle(Constant.Text.GRAY_STYLE).append(statusComp));
                    if (interactiveParts && !maintSnap.wearDisabled()) {
                        MachineMaintenanceSnapshot.SlotSnapshot slot = maintSnap.slots().get(hardcoreGrid ? idx : 0);
                        Item expected = BuiltInRegistries.ITEM.get(slot.expectedItemId());
                        this.cellTooltipBuffer.add(expected.getDescription().copy().withStyle(ChatFormatting.WHITE));
                        if (!slot.installed()) {
                            this.cellTooltipBuffer.add(Component.translatable("ui.galacticraft.maintenance.slot_empty").withStyle(ChatFormatting.RED));
                            this.cellTooltipBuffer.add(Component.translatable("ui.galacticraft.maintenance.click_install").withStyle(ChatFormatting.DARK_GRAY));
                        } else {
                            WearState ws = slot.wearState();
                            Component stateComp = Component.translatable(ws.translationKey()).withStyle(ws.chatFormatting());
                            this.cellTooltipBuffer.add(Component.translatable("tooltip.galacticraft.part_wear", slot.integrityPct(), stateComp).withStyle(ChatFormatting.GRAY));
                            if (!maintSnap.wearDisabled()) {
                                this.cellTooltipBuffer.add(Component.translatable("ui.galacticraft.maintenance.click_swap").withStyle(ChatFormatting.DARK_GRAY));
                            }
                        }
                    }
                    graphics.renderComponentTooltip(this.font, this.cellTooltipBuffer, mouseX, mouseY);
                    return;
                }
            }
        }

        if (interactiveParts && !maintSnap.wearDisabled() && DrawableUtil.mouseIn(mouseX, mouseY, sx + 42, sy + 69, 24, 11)) {
            graphics.renderTooltip(this.font, Component.translatable("ui.galacticraft.maintenance.swap_all_tip"), mouseX, mouseY);
            return;
        }

        if (DrawableUtil.mouseIn(mouseX, mouseY, this.leftPos + DOME_X, this.topPos + DOME_Y, DOME_W, DOME_H)) {
            LightSource source = this.lightSources.get(this.menu.getSource());
            if (source != null) {
                this.lightSourceTooltip.clear();
                this.lightSourceTooltip.add(Component.translatable(Translations.SolarPanel.LIGHT_SOURCE).setStyle(Constant.Text.AQUA_STYLE).append(source.name()));
                this.lightSourceTooltip.add(Component.translatable(Translations.SolarPanel.STRENGTH, source.strength()).setStyle(Constant.Text.GREEN_STYLE));
                this.lightSourceTooltip.add(Component.translatable(Translations.SolarPanel.ATMOSPHERIC_INTERFERENCE, source.atmosphericInterference()).setStyle(Constant.Text.LIGHT_PURPLE_STYLE));
                if (interactiveParts && !maintSnap.wearDisabled()) {
                    this.lightSourceTooltip.add(Component.translatable("ui.galacticraft.maintenance.tooltip_integrity", maintSnap.averageIntegrityPct()).withStyle(ChatFormatting.GRAY));
                    this.lightSourceTooltip.add(Component.translatable("ui.galacticraft.maintenance.tooltip_eff", maintSnap.efficiencyPct()).withStyle(ChatFormatting.YELLOW));
                }
                graphics.renderComponentTooltip(this.font, this.lightSourceTooltip, mouseX, mouseY);
            }
        }
    }

    @Override
    public void appendEnergyTooltip(List<Component> list) {
        super.appendEnergyTooltip(list);
        if (this.menu.be.isActive()) {
            list.add(Component.translatable(Translations.Ui.GJT, DrawableUtil.getEnergyDisplay(this.menu.getCurrentEnergyGeneration())).setStyle(Constant.Text.LIGHT_PURPLE_STYLE));
        }
    }
}
