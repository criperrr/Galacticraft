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
import dev.galacticraft.mod.content.block.entity.machine.OxygenBubbleDistributorBlockEntity;
import dev.galacticraft.mod.network.c2s.BubbleMaxPayload;
import dev.galacticraft.mod.network.c2s.BubbleVisibilityPayload;
import dev.galacticraft.mod.screen.OxygenBubbleDistributorMenu;
import dev.galacticraft.mod.util.DrawableUtil;
import dev.galacticraft.mod.util.Translations;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.text.DecimalFormat;

/**
 * Modernized aerospace screen for the Oxygen Bubble Distributor featuring the 1:1 uncropped
 * front-facing turbine blower sprite, spinning 8-blade central fan blowing expanding O2 air
 * streams, dual analog pressure needles, and clean bottom visibility and radius controls.
 */
@Environment(EnvType.CLIENT)
public class OxygenBubbleDistributorScreen extends GCMachineScreen<OxygenBubbleDistributorBlockEntity, OxygenBubbleDistributorMenu> {
    private static final DecimalFormat FORMAT = new DecimalFormat("0.0");

    private static final int OLED_X = 52;
    private static final int OLED_Y = 18;
    private static final int OLED_W = 136;
    private static final int OLED_H = 94;

    private static final int VIS_BTN_X = 56;
    private static final int VIS_BTN_Y = 97;
    private static final int VIS_BTN_W = 58;
    private static final int VIS_BTN_H = 12;

    private static final int FIELD_X = 120;
    private static final int FIELD_Y = 97;
    private static final int FIELD_W = 28;
    private static final int FIELD_H = 12;

    private static final int UP_X = 152;
    private static final int UP_Y = 97;
    private static final int DOWN_X = 166;
    private static final int DOWN_Y = 97;
    private static final int STEP_SIZE = 12;

    private final EditBox textField;

    public OxygenBubbleDistributorScreen(OxygenBubbleDistributorMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 196;
        this.imageHeight = 200;
        this.capacitorX = 8;
        this.capacitorY = 22;
        this.capacitorHeight = 48;

        this.textField = new EditBox(Minecraft.getInstance().font, this.leftPos + FIELD_X, this.topPos + FIELD_Y, FIELD_W, FIELD_H, Component.literal(String.valueOf(this.menu.targetSize)));
        this.textField.setResponder(s -> {
            try {
                byte val = Byte.parseByte(s);
                if (val < 1) {
                    this.textField.setValue(String.valueOf(this.menu.targetSize));
                }
            } catch (NumberFormatException ignore) {
                this.textField.setValue(String.valueOf(this.menu.targetSize));
            }
        });
        this.textField.setFilter(s -> {
            if (s.isEmpty()) {
                return true;
            }
            try {
                return Byte.parseByte(s) >= 1;
            } catch (NumberFormatException ignore) {
                return false;
            }
        });
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        return slot.index == 0 ? GCGuiTheme.SlotRole.ENERGY : GCGuiTheme.SlotRole.INPUT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        boolean active = this.isMachineActive();
        boolean alert = this.isMachineAlert();

        // Exact edge-to-edge O2 conduit from Tank (46) to OLED (52)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 46, this.topPos + 44, 6, GCGuiTheme.CYAN, active, animSeconds, false);

        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, alert ? GCGuiTheme.CORAL : (active ? GCGuiTheme.CYAN : GCGuiTheme.OLED_BORDER), true);

        // 1:1 uncropped 104x74 central blower housing
        int sx = bx + 16;
        int sy = by + 2;
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.OXYGEN_BUBBLE, sx, sy, 104, 74);

        // Central 8-blade industrial turbine fan + expanding O2 air streams clipped inside blower bay
        int fcx = sx + 52;
        int fcy = sy + 36;
        graphics.enableScissor(bx + 1, by + 1, bx + OLED_W - 1, by + 76);
        GCGuiTheme.drawSpinnerBlades(graphics, fcx, fcy, 8, 19.0F, active ? animSeconds * 6.0F : 0.2F, 0xFFA8E8FF, 0xFF4E82A8, 0xFFE4F4FF);
        GCGuiTheme.drawRotatedSprite(graphics, GCGuiSprites.OXYGEN_FAN, fcx, fcy, 22, 22, active ? animSeconds * 6.0F : 0.2F);

        if (active) {
            for (int p = 0; p < 12; p++) {
                float pl = ((animSeconds * 0.95F + p * 0.083F) % 1.0F);
                float ang = p * (Mth.PI / 6.0F) + animSeconds * 0.7F;
                int px = Math.round(fcx + Mth.cos(ang) * (8.0F + pl * 42.0F));
                int py = Math.round(fcy + Mth.sin(ang) * (8.0F + pl * 26.0F));
                int alpha = Math.round((1.0F - pl) * (this.menu.bubbleVisible ? 225.0F : 90.0F));
                graphics.fill(px, py, px + 2, py + 2, (alpha << 24) | 0xB6FAFF);
            }
        }
        graphics.disableScissor();

        // Dual analog manifold pressure needles
        GCGuiTheme.drawDialNeedle(graphics, sx + 12.0F, sy + 54.0F, 3.8F, active ? -0.6F : -2.3F, GCGuiTheme.CYAN);
        GCGuiTheme.drawDialNeedle(graphics, sx + 92.0F, sy + 54.0F, 3.8F, active ? -0.7F : -2.3F, GCGuiTheme.EMERALD);

        // Live bubble size + status badges in top corners
        String currentSize = this.menu.state.isActive() ? FORMAT.format(this.menu.size) : "0";
        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(Translations.Ui.BUBBLE_CURRENT_SIZE, currentSize),
                bx + 4, by + 3, active ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED, 0.68F, 0, 62);
        GCGuiTheme.drawScaledText(graphics, this.font, this.menu.state.getStatusText(this.menu.redstoneMode),
                bx + OLED_W - 4, by + 3, this.getStatusLedColor(), 0.68F, 2, 56);

        // Bottom interactive controls strictly below the 74px sprite
        int vx = this.leftPos + VIS_BTN_X;
        int vy = this.topPos + VIS_BTN_Y;
        boolean visHover = DrawableUtil.mouseIn(mouseX, mouseY, vx, vy, VIS_BTN_W, VIS_BTN_H);
        GCGuiTheme.drawAerospaceButton(graphics, vx, vy, VIS_BTN_W, VIS_BTN_H, visHover, this.menu.bubbleVisible, this.menu.bubbleVisible ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL);
        Component visLabel = Component.translatable(this.menu.bubbleVisible ? Translations.Ui.BUBBLE_VISIBLE : Translations.Ui.BUBBLE_NOT_VISIBLE);
        GCGuiTheme.drawScaledText(graphics, this.font, visLabel, vx + VIS_BTN_W / 2, vy + 3, this.menu.bubbleVisible ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL, 0.7F, 1, VIS_BTN_W - 4);

        int ux = this.leftPos + UP_X;
        int uy = this.topPos + UP_Y;
        int dx = this.leftPos + DOWN_X;
        int dy = this.topPos + DOWN_Y;
        GCGuiTheme.drawAerospaceButton(graphics, ux, uy, STEP_SIZE, STEP_SIZE, DrawableUtil.mouseIn(mouseX, mouseY, ux, uy, STEP_SIZE, STEP_SIZE), false, GCGuiTheme.CYAN);
        GCGuiTheme.drawAerospaceButton(graphics, dx, dy, STEP_SIZE, STEP_SIZE, DrawableUtil.mouseIn(mouseX, mouseY, dx, dy, STEP_SIZE, STEP_SIZE), false, GCGuiTheme.CYAN);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("+"), ux + 6, uy + 3, GCGuiTheme.TEXT_PRIMARY, 0.85F, 1);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("-"), dx + 6, dy + 3, GCGuiTheme.TEXT_PRIMARY, 0.85F, 1);
    }

    @Override
    protected void renderForeground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.renderForeground(graphics, mouseX, mouseY, delta);
        this.textField.setX(this.leftPos + FIELD_X);
        this.textField.setY(this.topPos + FIELD_Y);
        if (!this.textField.isFocused()) {
            this.textField.setValue(String.valueOf(this.menu.targetSize));
        }
        this.textField.render(graphics, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return this.checkClick(mouseX, mouseY, button) | this.textField.mouseClicked(mouseX, mouseY, button) | super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.textField.isFocused() && this.textField.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        return this.textField.keyReleased(keyCode, scanCode, modifiers) | super.keyReleased(keyCode, scanCode, modifiers);
    }

    private boolean checkClick(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return false;
        }
        if (DrawableUtil.mouseIn(mouseX, mouseY, this.leftPos + VIS_BTN_X, this.topPos + VIS_BTN_Y, VIS_BTN_W, VIS_BTN_H)) {
            this.menu.bubbleVisible = !this.menu.bubbleVisible;
            ClientPlayNetworking.send(new BubbleVisibilityPayload(this.menu.bubbleVisible));
            this.playButtonSound();
            return true;
        }
        if (DrawableUtil.mouseIn(mouseX, mouseY, this.leftPos + UP_X, this.topPos + UP_Y, STEP_SIZE, STEP_SIZE)) {
            if (this.menu.targetSize != Byte.MAX_VALUE) {
                this.menu.targetSize = (byte) (this.menu.targetSize + 1);
                this.textField.setValue(String.valueOf(this.menu.targetSize));
                ClientPlayNetworking.send(new BubbleMaxPayload(this.menu.targetSize));
                this.playButtonSound();
                return true;
            }
        }
        if (DrawableUtil.mouseIn(mouseX, mouseY, this.leftPos + DOWN_X, this.topPos + DOWN_Y, STEP_SIZE, STEP_SIZE)) {
            if (this.menu.targetSize > 1) {
                this.menu.targetSize = (byte) (this.menu.targetSize - 1);
                this.textField.setValue(String.valueOf(this.menu.targetSize));
                ClientPlayNetworking.send(new BubbleMaxPayload(this.menu.targetSize));
                this.playButtonSound();
                return true;
            }
        }
        return false;
    }
}
