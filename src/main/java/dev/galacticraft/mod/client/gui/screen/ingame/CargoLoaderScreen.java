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
import dev.galacticraft.mod.content.block.entity.machine.CargoLoaderBlockEntity;
import dev.galacticraft.mod.screen.CargoLoaderMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Modernized aerospace screen for the Cargo Loader featuring the 1:1 uncropped overhead gantry
 * loading crane sprite, moving trolley and cargo crate hoist, analog crane gauge, live docked
 * rocket cargo occupancy telemetry, and 7x2 cargo staging buffer below.
 */
@Environment(EnvType.CLIENT)
public class CargoLoaderScreen extends GCMachineScreen<CargoLoaderBlockEntity, CargoLoaderMenu> {
    private static final int OLED_X = 32;
    private static final int OLED_Y = 18;
    private static final int OLED_W = 186;
    private static final int OLED_H = 74;

    public CargoLoaderScreen(CargoLoaderMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 226;
        this.imageHeight = 218;
        this.capacitorX = 8;
        this.capacitorY = 22;
        this.capacitorHeight = 48;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        return slot.index == CargoLoaderBlockEntity.CHARGE_SLOT ? GCGuiTheme.SlotRole.ENERGY : GCGuiTheme.SlotRole.INPUT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        boolean active = this.menu.rocketPresent && this.isMachineActive();

        // Exact energy conduit Cap (24) -> Gantry Console OLED (32)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 24, this.topPos + 46, 8, GCGuiTheme.CYAN, active, animSeconds, false);

        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        int accent = this.menu.rocketPresent ? GCGuiTheme.CYAN : (this.menu.padLinked ? GCGuiTheme.AMBER : GCGuiTheme.CORAL);
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, accent, true);

        // 1:1 uncropped 116x76 overhead cargo loading gantry sprite clipped cleanly inside 74px OLED
        int sx = bx + 3;
        int sy = by + 1;
        graphics.enableScissor(bx + 1, by + 1, bx + OLED_W - 1, by + OLED_H - 1);
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.CARGO_LOADER, sx, sy, 116, 76);

        // Animated overhead gantry trolley + hanging cargo crate moving left -> right
        float u = active ? ((animSeconds * 0.42F) % 1.0F) : 0.40F;
        int hx = sx + Math.round(26.0F + u * 58.0F);
        graphics.fill(hx - 4, sy + 13, hx + 4, sy + 17, 0xFFC8DCF2);
        graphics.fill(hx, sy + 17, hx + 1, sy + 22, 0xFF9AB0CA);
        graphics.fill(hx - 6, sy + 22, hx + 6, sy + 30, 0xFFC88E3C);
        GCGuiTheme.drawOutline(graphics, hx - 6, sy + 22, 12, 8, 0xFF5E3A0E);
        GCGuiTheme.drawDialNeedle(graphics, sx + 58.0F, sy + 65.0F, 3.8F, active ? -0.7F : -2.3F, GCGuiTheme.CYAN);
        graphics.disableScissor();

        // Right-side Live Gantry & Rocket Cargo Bay Telemetry Column inside OLED
        int tx = bx + 124;
        GCGuiTheme.drawStatusLed(graphics, tx, by + 10, accent, animSeconds);
        String stateKey = this.menu.rocketPresent
                ? "gui.galacticraft.cargo_loader.rocket_ok"
                : (this.menu.padLinked ? "gui.galacticraft.cargo_loader.pad_ready" : "gui.galacticraft.cargo_loader.no_pad");
        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(stateKey), tx + 8, by + 9, accent, 0.72F, 0, 50);

        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable("gui.galacticraft.cargo_loader.cargo_bay"), tx, by + 24, GCGuiTheme.TEXT_MUTED, 0.66F, 0, 56);
        String occ = this.menu.rocketPresent ? (this.menu.rocketOccupiedSlots + " / " + this.menu.rocketTotalSlots) : "-- / --";
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(occ), tx, by + 34, GCGuiTheme.CYAN, 0.86F, 0, 56);

        int barW = 54;
        graphics.fill(tx, by + 47, tx + barW, by + 52, 0xFF0E1520);
        if (this.menu.rocketPresent && this.menu.rocketTotalSlots > 0) {
            float fill = Mth.clamp((float) this.menu.rocketOccupiedSlots / (float) this.menu.rocketTotalSlots, 0.0F, 1.0F);
            graphics.fillGradient(tx, by + 47, tx + Math.round(barW * fill), by + 52, GCGuiTheme.CYAN, GCGuiTheme.EMERALD);
        }
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.translatable(active ? "gui.galacticraft.cargo_loader.loading" : "gui.galacticraft.cargo_loader.staging"),
                tx, by + 58, active ? GCGuiTheme.EMERALD : GCGuiTheme.TEXT_MUTED, 0.68F, 0, 56);
    }
}
