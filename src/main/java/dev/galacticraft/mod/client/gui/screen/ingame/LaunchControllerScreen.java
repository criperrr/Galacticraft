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

import dev.galacticraft.machinelib.client.api.screen.MachineScreen;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.content.block.entity.machine.AutoLaunchMode;
import dev.galacticraft.mod.content.block.entity.machine.LaunchControllerBlockEntity;
import dev.galacticraft.mod.network.c2s.UpdateLaunchControllerPayload;
import dev.galacticraft.mod.screen.LaunchControllerMenu;
import dev.galacticraft.mod.util.Translations;
import dev.galacticraft.mod.world.data.LaunchFrequencySavedData;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.lwjgl.glfw.GLFW;

@Environment(EnvType.CLIENT)
public class LaunchControllerScreen extends MachineScreen<LaunchControllerBlockEntity, LaunchControllerMenu> {
    private EditBox localFreqBox;
    private EditBox destFreqBox;
    private Button applyBtn;
    private Button autoLaunchBtn;
    private Button chunkLoadBtn;
    private Button modeBtn;
    private Button launchNowBtn;

    private int lastSyncedLocal = Integer.MIN_VALUE;
    private int lastSyncedDest = Integer.MIN_VALUE;

    public LaunchControllerScreen(LaunchControllerMenu handler, Inventory inv, Component title) {
        super(handler, title, Constant.ScreenTexture.LAUNCH_CONTROLLER_SCREEN);
    }

    @Override
    protected void init() {
        super.init();

        this.localFreqBox = new EditBox(this.font, this.leftPos + 54, this.topPos + 15, 36, 13, Component.translatable(Translations.Ui.LAUNCH_CONTROLLER_LOCAL_FREQ));
        this.localFreqBox.setMaxLength(6);
        this.localFreqBox.setFilter(s -> s.isEmpty() || s.chars().allMatch(Character::isDigit));
        this.localFreqBox.setValue(String.valueOf(this.menu.localFrequency));
        this.addRenderableWidget(this.localFreqBox);

        this.destFreqBox = new EditBox(this.font, this.leftPos + 114, this.topPos + 15, 36, 13, Component.translatable(Translations.Ui.LAUNCH_CONTROLLER_DEST_FREQ));
        this.destFreqBox.setMaxLength(6);
        this.destFreqBox.setFilter(s -> s.isEmpty() || s.chars().allMatch(Character::isDigit));
        this.destFreqBox.setValue(String.valueOf(this.menu.destinationFrequency));
        this.addRenderableWidget(this.destFreqBox);

        this.applyBtn = Button.builder(Component.literal("OK"), btn -> this.sendUpdate(
                        this.menu.autoLaunchEnabled,
                        this.menu.getAutoLaunchMode(),
                        this.menu.chunkLoadEnabled,
                        false
                ))
                .bounds(this.leftPos + 152, this.topPos + 15, 18, 13)
                .build();
        this.addRenderableWidget(this.applyBtn);

        this.autoLaunchBtn = Button.builder(Component.empty(), btn -> this.sendUpdate(
                        !this.menu.autoLaunchEnabled,
                        this.menu.getAutoLaunchMode(),
                        this.menu.chunkLoadEnabled,
                        false
                ))
                .bounds(this.leftPos + 33, this.topPos + 31, 66, 14)
                .build();
        this.addRenderableWidget(this.autoLaunchBtn);

        this.chunkLoadBtn = Button.builder(Component.empty(), btn -> this.sendUpdate(
                        this.menu.autoLaunchEnabled,
                        this.menu.getAutoLaunchMode(),
                        !this.menu.chunkLoadEnabled,
                        false
                ))
                .bounds(this.leftPos + 101, this.topPos + 31, 69, 14)
                .build();
        this.addRenderableWidget(this.chunkLoadBtn);

        this.modeBtn = Button.builder(Component.empty(), btn -> this.sendUpdate(
                        this.menu.autoLaunchEnabled,
                        this.menu.getAutoLaunchMode().next(),
                        this.menu.chunkLoadEnabled,
                        false
                ))
                .bounds(this.leftPos + 33, this.topPos + 48, 105, 14)
                .build();
        this.addRenderableWidget(this.modeBtn);

        this.launchNowBtn = Button.builder(Component.translatable(Translations.Ui.LAUNCH_CONTROLLER_LAUNCH_NOW), btn -> this.sendUpdate(
                        this.menu.autoLaunchEnabled,
                        this.menu.getAutoLaunchMode(),
                        this.menu.chunkLoadEnabled,
                        true
                ))
                .bounds(this.leftPos + 140, this.topPos + 48, 30, 14)
                .build();
        this.addRenderableWidget(this.launchNowBtn);

        this.lastSyncedLocal = this.menu.localFrequency;
        this.lastSyncedDest = this.menu.destinationFrequency;
        this.refreshWidgetLabels();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (!this.localFreqBox.isFocused() && this.menu.localFrequency != this.lastSyncedLocal) {
            this.localFreqBox.setValue(String.valueOf(this.menu.localFrequency));
            this.lastSyncedLocal = this.menu.localFrequency;
        }
        if (!this.destFreqBox.isFocused() && this.menu.destinationFrequency != this.lastSyncedDest) {
            this.destFreqBox.setValue(String.valueOf(this.menu.destinationFrequency));
            this.lastSyncedDest = this.menu.destinationFrequency;
        }
        this.refreshWidgetLabels();
    }

    private void refreshWidgetLabels() {
        if (this.autoLaunchBtn != null) {
            this.autoLaunchBtn.setMessage(Component.translatable(
                    Translations.Ui.LAUNCH_CONTROLLER_AUTO_LAUNCH,
                    this.menu.autoLaunchEnabled ? "ON" : "OFF"
            ));
        }
        if (this.chunkLoadBtn != null) {
            this.chunkLoadBtn.setMessage(Component.translatable(
                    Translations.Ui.LAUNCH_CONTROLLER_CHUNK_LOAD,
                    this.menu.chunkLoadEnabled ? "ON" : "OFF"
            ));
        }
        if (this.modeBtn != null) {
            this.modeBtn.setMessage(Component.translatable(this.menu.getAutoLaunchMode().translationKey()));
        }
        if (this.launchNowBtn != null) {
            int parsedDest = parseFreq(this.destFreqBox != null ? this.destFreqBox.getValue() : "", this.menu.destinationFrequency);
            this.launchNowBtn.active = this.menu.rocketPresent
                    && !this.menu.rocketLaunching
                    && parsedDest > LaunchFrequencySavedData.UNSET_FREQUENCY
                    && parsedDest != this.menu.localFrequency;
        }
    }

    private void sendUpdate(boolean autoLaunch, AutoLaunchMode mode, boolean chunkLoad, boolean manualLaunch) {
        int localFreq = parseFreq(this.localFreqBox != null ? this.localFreqBox.getValue() : "", this.menu.localFrequency);
        int destFreq = parseFreq(this.destFreqBox != null ? this.destFreqBox.getValue() : "", this.menu.destinationFrequency);
        this.lastSyncedLocal = localFreq;
        this.lastSyncedDest = destFreq;
        ClientPlayNetworking.send(new UpdateLaunchControllerPayload(
                localFreq,
                destFreq,
                autoLaunch,
                mode.ordinal(),
                chunkLoad,
                manualLaunch
        ));
    }

    private static int parseFreq(String raw, int fallback) {
        if (raw == null || raw.isBlank()) {
            return LaunchFrequencySavedData.UNSET_FREQUENCY;
        }
        try {
            return LaunchFrequencySavedData.clampFrequency(Integer.parseInt(raw.trim()));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            if ((this.localFreqBox != null && this.localFreqBox.isFocused())
                    || (this.destFreqBox != null && this.destFreqBox.isFocused())) {
                this.sendUpdate(this.menu.autoLaunchEnabled, this.menu.getAutoLaunchMode(), this.menu.chunkLoadEnabled, false);
                return true;
            }
        }
        if (keyCode != GLFW.GLFW_KEY_ESCAPE) {
            if (this.localFreqBox != null && this.localFreqBox.isFocused()) {
                return this.localFreqBox.keyPressed(keyCode, scanCode, modifiers) || true;
            }
            if (this.destFreqBox != null && this.destFreqBox.isFocused()) {
                return this.destFreqBox.keyPressed(keyCode, scanCode, modifiers) || true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    protected void renderMachineBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.renderMachineBackground(graphics, mouseX, mouseY, delta);

        // Frequency field labels
        graphics.drawString(this.font, Component.translatable(Translations.Ui.LAUNCH_CONTROLLER_LOCAL_FREQ), this.leftPos + 33, this.topPos + 18, 0xFFBFD4E8, false);
        graphics.drawString(this.font, Component.translatable(Translations.Ui.LAUNCH_CONTROLLER_DEST_FREQ), this.leftPos + 93, this.topPos + 18, 0xFFBFD4E8, false);

        // Bottom telemetry strip inside the recessed console
        int stripX = this.leftPos + 34;
        int stripY = this.topPos + 66;
        int ledColor;
        Component statusText;
        int textColor;

        if (this.menu.frequencyConflict) {
            ledColor = 0xFFE84545;
            statusText = Component.translatable(Translations.Ui.LAUNCH_CONTROLLER_FREQ_CONFLICT);
            textColor = 0xFFFF6B6B;
        } else if (!this.menu.padLinked) {
            ledColor = 0xFF8C3B3B;
            statusText = Component.literal("NO PAD");
            textColor = 0xFFCC6666;
        } else if (this.menu.rocketLaunching) {
            ledColor = 0xFF4CC4F0;
            statusText = Component.literal("LAUNCHING...");
            textColor = 0xFF7ADCF8;
        } else if (this.menu.destinationFrequency <= LaunchFrequencySavedData.UNSET_FREQUENCY) {
            ledColor = this.menu.rocketPresent ? 0xFFE6B84C : 0xFF94A3B8;
            statusText = Component.translatable(Translations.Ui.LAUNCH_CONTROLLER_ORBIT_HOLD);
            textColor = 0xFFF2C96B;
        } else if (this.menu.destinationValid) {
            ledColor = this.menu.rocketPresent ? 0xFF3FD87D : 0xFFE6B84C;
            statusText = Component.translatable(Translations.Ui.LAUNCH_CONTROLLER_DEST_OK, this.menu.destinationFrequency);
            textColor = this.menu.rocketPresent ? 0xFF6EF0A2 : 0xFFF2C96B;
        } else {
            ledColor = 0xFFE69138;
            statusText = Component.translatable(Translations.Ui.LAUNCH_CONTROLLER_DEST_MISSING, this.menu.destinationFrequency);
            textColor = 0xFFF5B76E;
        }

        graphics.fill(stripX, stripY + 2, stripX + 4, stripY + 10, ledColor);
        graphics.drawString(this.font, statusText, stripX + 7, stripY + 2, textColor, false);

        if (this.menu.chunkTicketActive) {
            int clX = this.leftPos + 154;
            graphics.fill(clX, stripY + 1, clX + 15, stripY + 11, 0xFF1A4B3C);
            graphics.drawString(this.font, "CL", clX + 2, stripY + 2, 0xFF56F0A0, false);
        }
    }
}
