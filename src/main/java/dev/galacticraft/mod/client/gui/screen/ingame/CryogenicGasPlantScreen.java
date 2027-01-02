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
import dev.galacticraft.mod.content.block.entity.machine.CryogenicGasPlantBlockEntity;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockBlueprint;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry;
import dev.galacticraft.mod.content.block.multiblock.industrial.IoPortRole;
import dev.galacticraft.mod.content.block.multiblock.industrial.MultiblockPortMode;
import dev.galacticraft.mod.network.c2s.IndustrialMachineControlPayload;
import dev.galacticraft.mod.screen.CryogenicGasPlantMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Industrial V5 screen ({@code 236x212}) for the {@code 3x2x2} Cryogenic Gas Plant multiblock.
 * Validated via {@code verify_gui_layout.py} with native {@code 1:1} {@code 80x42} focal 3D machine
 * diagram (zero cropping), gradient progress meter, localized {@code en_us}/{@code pt_br} controls,
 * optimistic mode toggle, tooltips, and Floor-Plan I/O configuration drawer.
 */
@Environment(EnvType.CLIENT)
public class CryogenicGasPlantScreen extends GCMachineScreen<CryogenicGasPlantBlockEntity, CryogenicGasPlantMenu> {
    private static final int OLED_X = 52;
    private static final int OLED_Y = 20;
    private static final int OLED_W = 84;
    private static final int OLED_H = 60;
    private static final int BAR_X = 56;
    private static final int BAR_Y = 65;
    private static final int BAR_W = 76;
    private static final int BAR_H = 5;
    private static final int BTN_MODE_X = 72;
    private static final int BTN_MODE_Y = 84;
    private static final int BTN_MODE_W = 34;
    private static final int BTN_MODE_H = 18;
    private static final int BTN_IO_X = 108;
    private static final int BTN_IO_Y = 84;
    private static final int BTN_IO_W = 26;
    private static final int BTN_IO_H = 18;

    public CryogenicGasPlantScreen(@NotNull CryogenicGasPlantMenu handler, @NotNull Inventory inv, @NotNull Component title) {
        super(handler, title);
        this.imageWidth = 236;
        this.imageHeight = 212;
        this.capacitorX = 8;
        this.capacitorY = 22;
        this.capacitorHeight = 54;
        this.inventoryLabelX = 37;
        this.inventoryLabelY = 114;
    }

    @Override
    protected @Nullable IndustrialMultiblockBlueprint getMultiblockIoBlueprint() {
        return IndustrialMultiblockRegistry.get(IndustrialMultiblockRegistry.CRYOGENIC_GAS_PLANT_ID);
    }

    @Override
    protected @NotNull MultiblockPortMode getMultiblockIoPortMode(int portNumber, @NotNull IoPortRole defaultRole) {
        return this.menu.getPortMode(portNumber, defaultRole);
    }

    @Override
    protected void onMultiblockIoPortClicked(int portNumber, int mouseButton) {
        int encoded = mouseButton == 1 ? -portNumber : portNumber;
        ClientPlayNetworking.send(new IndustrialMachineControlPayload(
                this.menu.be.getBlockPos(), IndustrialMachineControlPayload.ACTION_CYCLE_IO_PORT, encoded));
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        return switch (slot.getContainerSlot()) {
            case CryogenicGasPlantBlockEntity.CHARGE_SLOT -> GCGuiTheme.SlotRole.ENERGY;
            case CryogenicGasPlantBlockEntity.OUTPUT_CANISTER_0,
                 CryogenicGasPlantBlockEntity.OUTPUT_CANISTER_1,
                 CryogenicGasPlantBlockEntity.OUTPUT_CANISTER_2,
                 CryogenicGasPlantBlockEntity.OUTPUT_CANISTER_3 -> GCGuiTheme.SlotRole.OUTPUT;
            default -> GCGuiTheme.SlotRole.INPUT;
        };
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int lx = this.leftPos;
        int ty = this.topPos;
        boolean liqMode = this.menu.getOperatingMode() == CryogenicGasPlantBlockEntity.MODE_LIQUEFY_GAS;
        float ratio = Mth.clamp((float) this.menu.getProgress() / (float) CryogenicGasPlantBlockEntity.CYCLE_TICKS, 0.0F, 1.0F);
        boolean active = this.menu.getProgress() > 0 || (this.menu.be != null && this.menu.be.isActiveCryo());

        GCGuiTheme.drawPipeFlowH(graphics, lx + 44, ty + 48, 8, GCGuiTheme.CYAN, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, lx + 136, ty + 48, 6, liqMode ? 0xFFA78BFA : GCGuiTheme.CYAN, active, animSeconds, false);

        int bx = lx + OLED_X;
        int by = ty + OLED_Y;
        int accent = liqMode ? 0xFFA78BFA : GCGuiTheme.CYAN;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, active ? accent : GCGuiTheme.OLED_BORDER, true);

        // Exact 1:1 native 80x42 focal 3D Cryogenic Gas Plant sprite (zero cropping!)
        graphics.enableScissor(bx + 2, by + 1, bx + OLED_W - 2, by + 43);
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.CRYOGENIC_GAS_PLANT, bx + 2, by + 1, 80, 42);
        if (active) {
            float pulse = 0.50F + 0.50F * Mth.sin(animSeconds * 6.5F);
            int glowA = (int) (pulse * 48.0F);
            int rgb = liqMode ? 0xA78BFA : 0x38D9F5;
            // Frost shimmer across central copper cold-box coils
            graphics.fill(bx + 30, by + 14, bx + 48, by + 32, (glowA << 24) | rgb);
        }
        graphics.disableScissor();

        // Scissored gradient liquefaction/extraction progress bar
        drawOledMeterBar(graphics, lx + BAR_X, ty + BAR_Y, BAR_W, BAR_H, ratio,
                liqMode ? 0xFF5B3FA8 : 0xFF1F7FA8, accent);

        double atm = this.menu.getPressureMilliAtm() / 1000.0;
        String telemetry = liqMode
                ? "LIQ -183C"
                : planetName(this.menu.getPlanetCode()) + " " + String.format("%.2fa", atm);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(telemetry),
                bx + OLED_W / 2, ty + 72, active ? accent : GCGuiTheme.TEXT_MUTED, 0.62F, 1, OLED_W - 6);

        boolean hovMode = isOver(mouseX, mouseY, lx + BTN_MODE_X, ty + BTN_MODE_Y, BTN_MODE_W, BTN_MODE_H);
        GCGuiTheme.drawAerospaceButton(graphics, lx + BTN_MODE_X, ty + BTN_MODE_Y, BTN_MODE_W, BTN_MODE_H, hovMode, true, accent);
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.translatable(liqMode ? "gui.galacticraft.cryogenic_gas_plant.mode_liq" : "gui.galacticraft.cryogenic_gas_plant.mode_atmo"),
                lx + BTN_MODE_X + BTN_MODE_W / 2, ty + BTN_MODE_Y + 6, accent, 0.66F, 1, BTN_MODE_W - 4);

        boolean ioOpen = this.isMultiblockIoDrawerOpen();
        boolean hovIo = isOver(mouseX, mouseY, lx + BTN_IO_X, ty + BTN_IO_Y, BTN_IO_W, BTN_IO_H);
        GCGuiTheme.drawAerospaceButton(graphics, lx + BTN_IO_X, ty + BTN_IO_Y, BTN_IO_W, BTN_IO_H, hovIo, ioOpen, GCGuiTheme.CYAN);
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.translatable("gui.galacticraft.industrial.io_button"),
                lx + BTN_IO_X + BTN_IO_W / 2, ty + BTN_IO_Y + 6, ioOpen || hovIo ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_PRIMARY, 0.66F, 1, BTN_IO_W - 4);
    }

    @Override
    protected void renderForeground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.renderForeground(graphics, mouseX, mouseY, delta);
        int lx = this.leftPos;
        int ty = this.topPos;
        if (isOver(mouseX, mouseY, lx + BAR_X, ty + BAR_Y, BAR_W, BAR_H + 10)) {
            boolean liqMode = this.menu.getOperatingMode() == CryogenicGasPlantBlockEntity.MODE_LIQUEFY_GAS;
            double atm = this.menu.getPressureMilliAtm() / 1000.0;
            graphics.renderTooltip(this.font,
                    Component.translatable(
                            liqMode ? "tooltip.galacticraft.cryogenic_gas_plant.telemetry_liq" : "tooltip.galacticraft.cryogenic_gas_plant.telemetry_atmo",
                            planetName(this.menu.getPlanetCode()), String.format("%.2f", atm)),
                    mouseX, mouseY);
        } else if (isOver(mouseX, mouseY, lx + BTN_MODE_X, ty + BTN_MODE_Y, BTN_MODE_W, BTN_MODE_H)) {
            graphics.renderTooltip(this.font,
                    Component.translatable("tooltip.galacticraft.cryogenic_gas_plant.mode_hint"),
                    mouseX, mouseY);
        } else if (isOver(mouseX, mouseY, lx + BTN_IO_X, ty + BTN_IO_Y, BTN_IO_W, BTN_IO_H)) {
            graphics.renderTooltip(this.font,
                    Component.translatable("tooltip.galacticraft.industrial.io_hint"),
                    mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int lx = this.leftPos;
        int ty = this.topPos;
        if (button == 0) {
            if (isOver(mouseX, mouseY, lx + BTN_MODE_X, ty + BTN_MODE_Y, BTN_MODE_W, BTN_MODE_H)) {
                int nextMode = (this.menu.getOperatingMode() + 1) % 2;
                this.menu.setClientOperatingMode(nextMode);
                ClientPlayNetworking.send(new IndustrialMachineControlPayload(this.menu.be.getBlockPos(), IndustrialMachineControlPayload.ACTION_CYCLE_MODE_A, 0));
                this.playButtonSound();
                return true;
            }
            if (isOver(mouseX, mouseY, lx + BTN_IO_X, ty + BTN_IO_Y, BTN_IO_W, BTN_IO_H)) {
                this.toggleMultiblockIoDrawer();
                this.playButtonSound();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static void drawOledMeterBar(GuiGraphics graphics, int x, int y, int w, int h, float ratio, int colorLow, int colorHigh) {
        graphics.fill(x, y, x + w, y + h, GCGuiTheme.OLED_BORDER);
        graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF0A101A);
        int fillW = Math.round(Math.max(0, w - 2) * Mth.clamp(ratio, 0.0F, 1.0F));
        if (fillW > 0) {
            graphics.enableScissor(x + 1, y + 1, x + 1 + fillW, y + h - 1);
            graphics.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, colorHigh, colorLow);
            graphics.disableScissor();
        }
        graphics.fill(x + 1, y + 1, x + w - 1, y + 2, 0x24FFFFFF);
    }

    private static String planetName(int code) {
        return switch (code) {
            case CryogenicGasPlantBlockEntity.PLANET_EARTH -> "EARTH";
            case CryogenicGasPlantBlockEntity.PLANET_MARS -> "MARS";
            case CryogenicGasPlantBlockEntity.PLANET_VENUS -> "VENUS";
            case CryogenicGasPlantBlockEntity.PLANET_TITAN -> "TITAN";
            case CryogenicGasPlantBlockEntity.PLANET_JUPITER -> "JUPITER";
            case CryogenicGasPlantBlockEntity.PLANET_SATURN -> "SATURN";
            case CryogenicGasPlantBlockEntity.PLANET_URANUS -> "URANUS";
            case CryogenicGasPlantBlockEntity.PLANET_NEPTUNE -> "NEPTUNE";
            case CryogenicGasPlantBlockEntity.PLANET_EXO -> "EXO";
            default -> "VACUUM";
        };
    }

    private static boolean isOver(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
