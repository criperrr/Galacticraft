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

import dev.galacticraft.api.vehicle.VehicleBenchCategory;
import dev.galacticraft.mod.client.gui.theme.GCGuiAnimator;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.entity.VehiclePartFabricatorBlockEntity;
import dev.galacticraft.mod.content.vehicle.VehicleFabricatorRecipes;
import dev.galacticraft.mod.network.c2s.CraftVehiclePartPayload;
import dev.galacticraft.mod.screen.VehiclePartFabricatorMenu;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

/**
 * Modernized V4 NASA CAD Console HUD ({@code 236x216}) for specialized vehicle workbenches.
 * Displays the blueprints belonging to this bench's {@link VehicleBenchCategory} inside recessed
 * Dark-OLED bays with animated category CAD wireframes, metallic scroll and fabricate buttons,
 * and chamfered role-colored material/output wells.
 */
public class VehiclePartFabricatorScreen extends AbstractContainerScreen<VehiclePartFabricatorMenu> {
    private static final int VISIBLE_ROWS = 5;
    private static final int ROW_HEIGHT = 17;
    private static final int LIST_X = 8;
    private static final int LIST_Y = 20;
    private static final int LIST_W = 98;

    private List<VehicleFabricatorRecipes.Blueprint> blueprints = List.of();
    private int selectedIndex = 0;
    private int scrollOffset = 0;
    private boolean draggingListScroll = false;

    public VehiclePartFabricatorScreen(VehiclePartFabricatorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 236;
        this.imageHeight = 216;
    }

    @Override
    protected void init() {
        super.init();
        this.blueprints = VehicleFabricatorRecipes.forCategory(this.menu.getBenchCategory());
        this.selectedIndex = Math.min(this.selectedIndex, Math.max(0, this.blueprints.size() - 1));
        this.scrollOffset = Math.min(this.scrollOffset, Math.max(0, this.blueprints.size() - VISIBLE_ROWS));

        this.titleLabelX = 16;
        this.titleLabelY = 5;
        this.inventoryLabelX = 38;
        this.inventoryLabelY = 123;
    }

    private static boolean inBox(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int x = this.leftPos;
            int y = this.topPos;

            // Draggable scrollbar track on right edge of catalog list
            int listH = VISIBLE_ROWS * ROW_HEIGHT + 2;
            if (this.blueprints.size() > VISIBLE_ROWS && inBox(mouseX, mouseY, x + LIST_X + LIST_W - 8, y + LIST_Y + 2, 8, listH - 4)) {
                this.draggingListScroll = true;
                updateListScrollFromMouse(mouseY, y + LIST_Y + 2, listH - 4);
                return true;
            }

            // Blueprint list selection
            if (!this.blueprints.isEmpty()) {
                int lx = x + LIST_X;
                int ly = y + LIST_Y;
                if (inBox(mouseX, mouseY, lx, ly, LIST_W - 6, VISIBLE_ROWS * ROW_HEIGHT)) {
                    int row = (int) ((mouseY - ly) / ROW_HEIGHT);
                    int idx = this.scrollOffset + row;
                    if (idx >= 0 && idx < this.blueprints.size()) {
                        this.selectedIndex = idx;
                        return true;
                    }
                }
            }

            // Scroll up [^] / down [v] metallic buttons
            int scrollBtnY = y + LIST_Y + VISIBLE_ROWS * ROW_HEIGHT + 3;
            if (inBox(mouseX, mouseY, x + LIST_X, scrollBtnY, 18, 12)) {
                if (this.scrollOffset > 0) {
                    this.scrollOffset--;
                }
                return true;
            }
            if (inBox(mouseX, mouseY, x + LIST_X + 20, scrollBtnY, 18, 12)) {
                int maxScroll = Math.max(0, this.blueprints.size() - VISIBLE_ROWS);
                if (this.scrollOffset < maxScroll) {
                    this.scrollOffset++;
                }
                return true;
            }

            // Metallic CRAFT / FABRICATE button
            if (inBox(mouseX, mouseY, x + 112, y + 81, 116, 15) && !this.blueprints.isEmpty()) {
                VehicleFabricatorRecipes.Blueprint bp = this.blueprints.get(this.selectedIndex);
                ClientPlayNetworking.send(new CraftVehiclePartPayload(this.menu.blockPos, bp.id()));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void updateListScrollFromMouse(double mouseY, int trackY, int trackH) {
        int maxScroll = Math.max(0, this.blueprints.size() - VISIBLE_ROWS);
        if (maxScroll <= 0) {
            this.scrollOffset = 0;
            return;
        }
        float frac = (float) Math.max(0.0, Math.min(1.0, (mouseY - trackY) / Math.max(1.0, trackH)));
        this.scrollOffset = Math.round(frac * maxScroll);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0 && this.draggingListScroll) {
            int listH = VISIBLE_ROWS * ROW_HEIGHT + 2;
            updateListScrollFromMouse(mouseY, this.topPos + LIST_Y + 2, listH - 4);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && this.draggingListScroll) {
            this.draggingListScroll = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.blueprints.size() > VISIBLE_ROWS) {
            int maxScroll = this.blueprints.size() - VISIBLE_ROWS;
            this.scrollOffset = Math.max(0, Math.min(maxScroll, this.scrollOffset - (int) Math.signum(scrollY)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        float animSeconds = GCGuiAnimator.getCalmSeconds(this.minecraft != null ? this.minecraft.level : null, partialTick);
        VehicleBenchCategory category = this.menu.getBenchCategory();
        int accent = category.accentColor();

        // Brushed machined titanium chassis + breathing status LED
        GCGuiTheme.drawChassis(graphics, x, y, this.imageWidth, this.imageHeight);
        GCGuiTheme.drawStatusLed(graphics, x + 8, y + 6, accent, animSeconds);

        // Left Dark-OLED Blueprint Catalog Bay
        int listH = VISIBLE_ROWS * ROW_HEIGHT + 2;
        GCGuiTheme.drawOledPanel(graphics, x + LIST_X, y + LIST_Y, LIST_W, listH, accent, false);

        for (int row = 0; row < VISIBLE_ROWS; row++) {
            int idx = this.scrollOffset + row;
            if (idx >= this.blueprints.size()) {
                break;
            }
            VehicleFabricatorRecipes.Blueprint bp = this.blueprints.get(idx);
            int ry = y + LIST_Y + 1 + row * ROW_HEIGHT;
            boolean selected = idx == this.selectedIndex;
            boolean hovered = inBox(mouseX, mouseY, x + LIST_X + 1, ry, LIST_W - 6, ROW_HEIGHT);

            int rowBg = selected ? 0xFF172C42 : (hovered ? 0xFF121E2D : 0xFF0A111B);
            graphics.fill(x + LIST_X + 2, ry + 1, x + LIST_X + LIST_W - 7, ry + ROW_HEIGHT - 1, rowBg);
            if (selected) {
                graphics.fill(x + LIST_X + 2, ry + 1, x + LIST_X + 4, ry + ROW_HEIGHT - 1, accent);
                GCGuiTheme.drawOutline(graphics, x + LIST_X + 2, ry + 1, LIST_W - 9, ROW_HEIGHT - 2, accent);
            }

            graphics.renderItem(bp.resultSupplier().get(), x + LIST_X + 5, ry);
            String label = Component.translatable(bp.translationKey()).getString();
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(label),
                    x + LIST_X + 23, ry + 5, selected ? 0xFFFFFFFF : 0xFFB5C2D4, 0.78F, 0, LIST_W - 30);
        }

        // Draggable scrollbar track
        if (this.blueprints.size() > VISIBLE_ROWS) {
            int trackX = x + LIST_X + LIST_W - 6;
            int trackH = listH - 4;
            int thumbH = Math.max(14, trackH * VISIBLE_ROWS / this.blueprints.size());
            int maxScroll = this.blueprints.size() - VISIBLE_ROWS;
            int thumbY = y + LIST_Y + 2 + (trackH - thumbH) * this.scrollOffset / Math.max(1, maxScroll);
            graphics.fill(trackX, y + LIST_Y + 2, trackX + 4, y + LIST_Y + 2 + trackH, 0xFF0B111A);
            GCGuiTheme.drawOutline(graphics, trackX, y + LIST_Y + 2, 4, trackH, 0xFF24354C);
            graphics.fill(trackX + 1, thumbY, trackX + 3, thumbY + thumbH, this.draggingListScroll ? 0xFFFFFFFF : accent);
        }

        // Metallic Scroll Buttons [^] and [v]
        int scrollBtnY = y + LIST_Y + VISIBLE_ROWS * ROW_HEIGHT + 3;
        boolean upHov = inBox(mouseX, mouseY, x + LIST_X, scrollBtnY, 18, 12);
        boolean dnHov = inBox(mouseX, mouseY, x + LIST_X + 20, scrollBtnY, 18, 12);
        GCGuiTheme.drawAerospaceButton(graphics, x + LIST_X, scrollBtnY, 18, 12, upHov && this.scrollOffset > 0, false, accent);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("^"), x + LIST_X + 9, scrollBtnY + 3, this.scrollOffset > 0 ? GCGuiTheme.TEXT_PRIMARY : GCGuiTheme.TEXT_MUTED, 0.80F, 1, 14);
        GCGuiTheme.drawAerospaceButton(graphics, x + LIST_X + 20, scrollBtnY, 18, 12, dnHov && this.scrollOffset < Math.max(0, this.blueprints.size() - VISIBLE_ROWS), false, accent);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("v"), x + LIST_X + 29, scrollBtnY + 3, this.scrollOffset < Math.max(0, this.blueprints.size() - VISIBLE_ROWS) ? GCGuiTheme.TEXT_PRIMARY : GCGuiTheme.TEXT_MUTED, 0.80F, 1, 14);

        // Right Dark-OLED CAD Schematic & Ingredients Bay (112, 20, 116x58)
        int cadX = x + 112;
        int cadY = y + 20;
        int cadW = 116;
        int cadH = 58;
        GCGuiTheme.drawOledPanel(graphics, cadX, cadY, cadW, cadH, accent, true);
        for (int gx = cadX + 12; gx < cadX + cadW; gx += 16) {
            graphics.fill(gx, cadY + 1, gx + 1, cadY + cadH - 1, 0x162ED1FF);
        }
        for (int gy = cadY + 12; gy < cadY + cadH; gy += 16) {
            graphics.fill(cadX + 1, gy, cadX + cadW - 1, gy + 1, 0x162ED1FF);
        }

        // Subtle animated category CAD wireframe watermark on right edge of viewport
        drawCategoryWireframe(graphics, cadX + cadW - 22, cadY + 36, category, accent, animSeconds);

        boolean canCraft = false;
        if (!this.blueprints.isEmpty()) {
            VehicleFabricatorRecipes.Blueprint bp = this.blueprints.get(this.selectedIndex);
            graphics.renderItem(bp.resultSupplier().get(), cadX + 4, cadY + 3);

            boolean creative = this.minecraft != null && this.minecraft.player != null && this.minecraft.player.getAbilities().instabuild;
            boolean allEnough = true;
            int costY = cadY + 21;
            for (VehicleFabricatorRecipes.IngredientCost cost : bp.costs()) {
                int have = VehicleFabricatorRecipes.countIngredient(this.menu.getFabricatorContainer(), VehiclePartFabricatorBlockEntity.INPUT_SLOTS, cost.item());
                boolean enough = creative || have >= cost.count();
                if (!enough) {
                    allEnough = false;
                }
                int color = enough ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL;
                String itemName = cost.item().getDescription().getString();
                GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(cost.count() + "x " + itemName),
                        cadX + 6, costY, color, 0.72F, 0, cadW - 38);
                costY += 9;
            }
            canCraft = allEnough;
        }

        // Elevated Metallic Fabricate Button (112, 81, 116x15)
        boolean craftHov = inBox(mouseX, mouseY, x + 112, y + 81, 116, 15);
        GCGuiTheme.drawAerospaceButton(graphics, x + 112, y + 81, 116, 15, craftHov, canCraft, canCraft ? GCGuiTheme.EMERALD : accent);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable("gui.galacticraft.vehicle_fabricator.craft"),
                x + 170, y + 86, canCraft ? GCGuiTheme.EMERALD : GCGuiTheme.TEXT_PRIMARY, 0.80F, 1, 108);

        // Edge-to-edge animated conduit from 4th input slot (191) to output slot (207)
        GCGuiTheme.drawPipeFlowH(graphics, x + 191, y + 108, 16, accent, canCraft, animSeconds, false);

        // 4 Chamfered Material Input Wells + 1 Accent Output Well
        for (int i = 0; i < VehiclePartFabricatorBlockEntity.INPUT_SLOTS; i++) {
            GCGuiTheme.drawSlotWell(graphics, x + 114 + i * 20, y + 102, GCGuiTheme.SlotRole.INPUT, false);
        }
        GCGuiTheme.drawSlotWell(graphics, x + 208, y + 102, GCGuiTheme.SlotRole.OUTPUT, false);

        // Recessed Player Inventory Tray + Chamfered Wells
        GCGuiTheme.drawInventoryTray(graphics, x + 38, y + 134);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                GCGuiTheme.drawSlotWell(graphics, x + 38 + col * 18, y + 134 + row * 18, GCGuiTheme.SlotRole.GENERIC, false);
            }
        }
        for (int col = 0; col < 9; col++) {
            GCGuiTheme.drawSlotWell(graphics, x + 38 + col * 18, y + 192, GCGuiTheme.SlotRole.GENERIC, false);
        }
    }

    private void drawCategoryWireframe(GuiGraphics g, int cx, int cy, VehicleBenchCategory cat, int accent, float animSeconds) {
        int col = (0x55 << 24) | (accent & 0x00FFFFFF);
        int ord = cat.ordinal();
        if (ord == 0) {
            GCGuiTheme.drawOutline(g, cx - 14, cy - 5, 28, 8, col);
            GCGuiTheme.drawOutline(g, cx - 8, cy - 10, 16, 5, col);
            GCGuiTheme.drawEllipseOutline(g, cx - 9, cy + 5, 4, 4, 0, 12, col);
            GCGuiTheme.drawEllipseOutline(g, cx + 9, cy + 5, 4, 4, 0, 12, col);
        } else if (ord == 1) {
            GCGuiTheme.drawOutline(g, cx - 12, cy - 8, 24, 16, col);
            for (int i = -6; i <= 6; i += 6) {
                g.fill(cx + i, cy - 8, cx + i + 1, cy + 8, col);
            }
        } else if (ord == 2) {
            GCGuiTheme.drawEllipseOutline(g, cx, cy, 11, 11, 0, 20, col);
            GCGuiTheme.drawSpinnerBlades(g, cx, cy, 6, 9, animSeconds * 0.9F, col, col, accent);
        } else {
            GCGuiTheme.drawEllipseOutline(g, cx, cy, 11, 11, animSeconds * 0.6F, 6, col);
            GCGuiTheme.drawEllipseOutline(g, cx, cy, 6, 6, -animSeconds * 0.6F, 6, col);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        VehicleBenchCategory category = this.menu.getBenchCategory();
        graphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, GCGuiTheme.TEXT_PRIMARY, false);

        Component badge = Component.translatable(category.translationKey());
        int badgeW = Math.min(68, this.font.width(badge) + 8);
        int bx = this.imageWidth - badgeW - 6;
        graphics.fill(bx, 3, bx + badgeW, 14, 0xFF0D1520);
        GCGuiTheme.drawOutline(graphics, bx, 3, badgeW, 11, category.accentColor());
        GCGuiTheme.drawScaledText(graphics, this.font, badge, bx + badgeW / 2, 5, category.accentColor(), 0.72F, 1, badgeW - 4);

        if (!this.blueprints.isEmpty()) {
            VehicleFabricatorRecipes.Blueprint bp = this.blueprints.get(this.selectedIndex);
            String label = Component.translatable(bp.translationKey()).getString();
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(label), 134, 26, 0xFFFFDF8A, 0.80F, 0, 90);
            String pageText = (this.selectedIndex + 1) + "/" + this.blueprints.size();
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(pageText), LIST_X + 68, LIST_Y + VISIBLE_ROWS * ROW_HEIGHT + 6, category.accentColor(), 0.78F, 1, 52);
        }
        graphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, GCGuiTheme.TEXT_MUTED, false);
    }
}
