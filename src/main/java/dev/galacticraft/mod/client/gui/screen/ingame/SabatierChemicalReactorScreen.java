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
import dev.galacticraft.mod.content.block.entity.machine.SabatierChemicalReactorBlockEntity;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockBlueprint;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry;
import dev.galacticraft.mod.content.block.multiblock.industrial.IoPortRole;
import dev.galacticraft.mod.content.block.multiblock.industrial.MultiblockPortMode;
import dev.galacticraft.mod.network.c2s.IndustrialMachineControlPayload;
import dev.galacticraft.mod.screen.SabatierChemicalReactorMenu;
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
 * Industrial V5 screen ({@code 232x220}) for the {@code 3x2x2} Sabatier Chemical Reactor multiblock.
 * Validated via {@code verify_gui_layout.py} with native {@code 1:1} {@code 102x74} focal 3D catalytic
 * reactor diagram (zero cropping), gradient thermal/synthesis progress bar, localized {@code en_us}/{@code pt_br}
 * controls, optimistic power toggle, tooltips, and Floor-Plan I/O configuration drawer.
 */
@Environment(EnvType.CLIENT)
public class SabatierChemicalReactorScreen extends GCMachineScreen<SabatierChemicalReactorBlockEntity, SabatierChemicalReactorMenu> {
    private static final int OLED_X = 71;
    private static final int OLED_Y = 18;
    private static final int OLED_W = 106;
    private static final int OLED_H = 88;
    private static final int BAR_X = 77;
    private static final int BAR_Y = 94;
    private static final int BAR_W = 94;
    private static final int BAR_H = 4;
    private static final int BTN_PWR_X = 88;
    private static final int BTN_PWR_Y = 109;
    private static final int BTN_PWR_W = 36;
    private static final int BTN_PWR_H = 16;
    private static final int BTN_IO_X = 128;
    private static final int BTN_IO_Y = 109;
    private static final int BTN_IO_W = 30;
    private static final int BTN_IO_H = 16;

    public SabatierChemicalReactorScreen(@NotNull SabatierChemicalReactorMenu handler, @NotNull Inventory inv, @NotNull Component title) {
        super(handler, title);
        this.imageWidth = 232;
        this.imageHeight = 220;
        this.capacitorX = 8;
        this.capacitorY = 22;
        this.capacitorHeight = 54;
        this.inventoryLabelX = 35;
        this.inventoryLabelY = 128;
    }

    @Override
    protected @Nullable IndustrialMultiblockBlueprint getMultiblockIoBlueprint() {
        return IndustrialMultiblockRegistry.get(IndustrialMultiblockRegistry.SABATIER_CHEMICAL_REACTOR_ID);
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
            case SabatierChemicalReactorBlockEntity.CHARGE_SLOT -> GCGuiTheme.SlotRole.ENERGY;
            case SabatierChemicalReactorBlockEntity.PRODUCT_A_CANISTER_SLOT,
                 SabatierChemicalReactorBlockEntity.PRODUCT_B_CANISTER_SLOT,
                 SabatierChemicalReactorBlockEntity.SOLID_PRODUCT_SLOT -> GCGuiTheme.SlotRole.OUTPUT;
            default -> GCGuiTheme.SlotRole.INPUT;
        };
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int lx = this.leftPos;
        int ty = this.topPos;
        boolean enabled = this.menu.isReactorEnabled();
        int react = this.menu.getActiveReactionId();
        boolean active = react != SabatierChemicalReactorBlockEntity.REACTION_NONE;
        float prog = Mth.clamp((float) this.menu.getProgress() / (float) Math.max(1, this.menu.getMaxProgress()), 0.0F, 1.0F);
        int reactColor = reactionColor(react);

        GCGuiTheme.drawPipeFlowH(graphics, lx + 66, ty + 50, 5, GCGuiTheme.AMBER_HOT, active, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, lx + 177, ty + 50, 5, GCGuiTheme.EMERALD, active, animSeconds, false);

        int bx = lx + OLED_X;
        int by = ty + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, active ? reactColor : GCGuiTheme.OLED_BORDER, true);

        // Exact 1:1 native 102x74 focal 3D Sabatier Catalytic Reactor diagram (zero cropping!)
        graphics.enableScissor(bx + 2, by + 1, bx + OLED_W - 2, by + 75);
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.SABATIER, bx + 2, by + 1, 102, 74);
        if (active) {
            float pulse = 0.55F + 0.45F * Mth.sin(animSeconds * 7.2F);
            int glowA = (int) (pulse * 64.0F);
            // Catalytic pellet bed exothermic glow inside central sight window of sabatier.png
            graphics.fill(bx + 32, by + 23, bx + 72, by + 54, (glowA << 24) | (reactColor & 0x00FFFFFF));
        }
        graphics.disableScissor();

        // Scissored gradient synthesis progress bar
        drawOledMeterBar(graphics, lx + BAR_X, ty + BAR_Y, BAR_W, BAR_H, prog, 0xFF8C4212, reactColor);

        String catLabel = switch (this.menu.getCatalystTier()) {
            case SabatierChemicalReactorBlockEntity.CATALYST_PALLADIUM -> "Pd 1.5x";
            case SabatierChemicalReactorBlockEntity.CATALYST_NIOBIUM -> "Nb 1.0x";
            default -> "NO CAT";
        };
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.literal(this.menu.getTemperatureC() + "C | " + catLabel),
                bx + OLED_W / 2, ty + 99, active ? reactColor : GCGuiTheme.TEXT_MUTED, 0.60F, 1, OLED_W - 6);

        boolean hovPwr = isOver(mouseX, mouseY, lx + BTN_PWR_X, ty + BTN_PWR_Y, BTN_PWR_W, BTN_PWR_H);
        GCGuiTheme.drawAerospaceButton(graphics, lx + BTN_PWR_X, ty + BTN_PWR_Y, BTN_PWR_W, BTN_PWR_H, hovPwr, enabled,
                enabled ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL);
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.translatable(enabled ? "gui.galacticraft.sabatier_chemical_reactor.power_on" : "gui.galacticraft.sabatier_chemical_reactor.power_off"),
                lx + BTN_PWR_X + BTN_PWR_W / 2, ty + BTN_PWR_Y + 5, enabled ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL, 0.64F, 1, BTN_PWR_W - 4);

        boolean ioOpen = this.isMultiblockIoDrawerOpen();
        boolean hovIo = isOver(mouseX, mouseY, lx + BTN_IO_X, ty + BTN_IO_Y, BTN_IO_W, BTN_IO_H);
        GCGuiTheme.drawAerospaceButton(graphics, lx + BTN_IO_X, ty + BTN_IO_Y, BTN_IO_W, BTN_IO_H, hovIo, ioOpen, GCGuiTheme.CYAN);
        GCGuiTheme.drawScaledText(graphics, this.font,
                Component.translatable("gui.galacticraft.industrial.io_button"),
                lx + BTN_IO_X + BTN_IO_W / 2, ty + BTN_IO_Y + 5, ioOpen || hovIo ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_PRIMARY, 0.64F, 1, BTN_IO_W - 4);
    }

    @Override
    protected void renderForeground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.renderForeground(graphics, mouseX, mouseY, delta);
        int lx = this.leftPos;
        int ty = this.topPos;
        if (isOver(mouseX, mouseY, lx + BAR_X, ty + BAR_Y, BAR_W, BAR_H + 10)) {
            graphics.renderTooltip(this.font,
                    Component.translatable("tooltip.galacticraft.sabatier_chemical_reactor.telemetry",
                            reactionLabel(this.menu.getActiveReactionId()),
                            this.menu.getTemperatureC(),
                            this.menu.getTargetTempC()),
                    mouseX, mouseY);
        } else if (isOver(mouseX, mouseY, lx + BTN_PWR_X, ty + BTN_PWR_Y, BTN_PWR_W, BTN_PWR_H)) {
            graphics.renderTooltip(this.font,
                    Component.translatable("tooltip.galacticraft.sabatier_chemical_reactor.power_hint"),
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
            if (isOver(mouseX, mouseY, lx + BTN_PWR_X, ty + BTN_PWR_Y, BTN_PWR_W, BTN_PWR_H)) {
                this.menu.setClientReactorEnabled(!this.menu.isReactorEnabled());
                ClientPlayNetworking.send(new IndustrialMachineControlPayload(this.menu.be.getBlockPos(), IndustrialMachineControlPayload.ACTION_TOGGLE_ACTIVE, 0));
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

    private static int reactionColor(int id) {
        return switch (id) {
            case SabatierChemicalReactorBlockEntity.REACTION_HYDRAZINE -> 0xFFFFC13B;
            case SabatierChemicalReactorBlockEntity.REACTION_SULFURIC -> 0xFFC2F53D;
            case SabatierChemicalReactorBlockEntity.REACTION_XENON -> GCGuiTheme.CYAN;
            case SabatierChemicalReactorBlockEntity.REACTION_N2O4 -> 0xFFFA5A28;
            default -> GCGuiTheme.AMBER_HOT;
        };
    }

    private static String reactionLabel(int id) {
        return switch (id) {
            case SabatierChemicalReactorBlockEntity.REACTION_METHALOX -> "CO2+4H2->CH4";
            case SabatierChemicalReactorBlockEntity.REACTION_HYDRAZINE -> "N2+2H2->N2H4";
            case SabatierChemicalReactorBlockEntity.REACTION_SULFURIC -> "H2O+HgS->H2SO4";
            case SabatierChemicalReactorBlockEntity.REACTION_XENON -> "Xe+LOX->LXe";
            case SabatierChemicalReactorBlockEntity.REACTION_N2O4 -> "N2+2O2->N2O4";
            case SabatierChemicalReactorBlockEntity.REACTION_SRB_GRAIN -> "S+POLY->SRB";
            default -> "STANDBY";
        };
    }

    private static boolean isOver(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
