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
import dev.galacticraft.mod.content.block.entity.ModularPadHost;
import dev.galacticraft.mod.content.block.entity.machine.AutoLaunchMode;
import dev.galacticraft.mod.content.block.entity.machine.LaunchControllerBlockEntity;
import dev.galacticraft.mod.network.c2s.UpdateLaunchControllerPayload;
import dev.galacticraft.mod.network.s2c.SyncLaunchDestinationsPayload;
import dev.galacticraft.mod.screen.LaunchControllerMenu;
import dev.galacticraft.mod.util.Translations;
import dev.galacticraft.mod.world.data.LaunchFrequencySavedData;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Modern GC5 Aerospace Mission-Control HUD ({@code 224x250}) for {@code LAUNCH_CONTROLLER}:
 * lets players name each platform, filter registered destinations by planet via both quick-cycle
 * controls and a scrollable Mission-Control destination picker overlay (showing {@code [POUSO]}
 * vs {@code [VAB]} badges, platform name, frequency, and planet), monitor live rocket fuel and
 * cargo, configure 10 trigger policies with 5 quick time presets ({@code 10s/30s/1m/5m/10m}) plus
 * fine/coarse custom timer controls ({@code 1s..3600s}, Shift-click {@code +/-60s}), toggle
 * chunkloading, and launch manually.
 */
@Environment(EnvType.CLIENT)
public class LaunchControllerScreen extends MachineScreen<LaunchControllerBlockEntity, LaunchControllerMenu> {
    private static final int SCREEN_W = 224;
    private static final int SCREEN_H = 250;

    private static final int CARD2_Y = 85;
    private static final int CARD3_Y = 135;

    private static final int PICKER_X = 28;
    private static final int PICKER_Y = 67;
    private static final int PICKER_W = 190;
    private static final int PICKER_H = 175;
    private static final int PICKER_VISIBLE_ROWS = 6;
    private static final int PICKER_ROW_H = 21;

    private static final int[] PRESET_SECONDS = new int[]{10, 30, 60, 300, 600};
    private static final String[] PRESET_LABELS = new String[]{"10s", "30s", "1m", "5m", "10m"};
    private static final int[] PRESET_X = new int[]{35, 58, 81, 101, 121};
    private static final int[] PRESET_W = new int[]{21, 21, 18, 18, 22};

    private static volatile String cachedLocalPadName = "";
    private static volatile List<SyncLaunchDestinationsPayload.DestinationEntry> cachedDestinations = List.of();
    private static volatile int cacheVersion = 0;

    private EditBox padNameBox;
    private EditBox localFreqBox;
    private EditBox destFreqBox;

    private int lastSyncedLocal = Integer.MIN_VALUE;
    private int lastSyncedDest = Integer.MIN_VALUE;
    private int appliedCacheVersion = -1;

    // Planet filter & interactive destination picker overlay state
    private @Nullable ResourceLocation selectedPlanetFilter = null;
    private boolean destinationPickerOpen = false;
    private int pickerScrollOffset = 0;
    private int planetTabStartIndex = 0;

    public LaunchControllerScreen(LaunchControllerMenu handler, Inventory inv, Component title) {
        super(handler, title, Constant.ScreenTexture.LAUNCH_CONTROLLER_SCREEN);
        this.imageWidth = SCREEN_W;
        this.imageHeight = SCREEN_H;
        this.capacitorX = 8;
        this.capacitorY = 24;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 32;
        this.inventoryLabelY = 156;
    }

    public static void onDestinationsSynced(@NotNull SyncLaunchDestinationsPayload payload) {
        cachedLocalPadName = payload.localPadName();
        cachedDestinations = List.copyOf(payload.destinations());
        cacheVersion++;
    }

    @Override
    protected void drawTitle(@NotNull GuiGraphics graphics) {
        int badgeW = this.font.width(this.currentStatusBadgeLabel()) + 8;
        int maxTitleW = Math.max(40, SCREEN_W - badgeW - 18);
        String clipped = this.font.plainSubstrByWidth(this.title.getString(), maxTitleW);
        graphics.drawString(this.font, clipped, 8, 6, 0xFFEAF6FF, true);
    }

    private String currentStatusBadgeLabel() {
        if (this.menu.frequencyConflict) {
            return "CONFLICT";
        }
        if (this.menu.rocketLaunching) {
            return "LAUNCHING";
        }
        if (this.menu.rocketPresent) {
            return "ARMED";
        }
        if (this.menu.padLinked) {
            return "STANDBY";
        }
        return "NO PAD";
    }

    private void clearTextBoxFocus() {
        if (this.padNameBox != null) {
            this.padNameBox.setFocused(false);
        }
        if (this.localFreqBox != null) {
            this.localFreqBox.setFocused(false);
        }
        if (this.destFreqBox != null) {
            this.destFreqBox.setFocused(false);
        }
        if (this.getFocused() instanceof EditBox) {
            this.setFocused(null);
        }
    }

    @Override
    protected void init() {
        super.init();

        this.padNameBox = new EditBox(this.font, this.leftPos + 64, this.topPos + 25, 115, 11, Component.translatable(Translations.Ui.LANDING_PAD_NAME));
        this.padNameBox.setMaxLength(ModularPadHost.MAX_PAD_NAME_LENGTH);
        this.padNameBox.setValue(cachedLocalPadName);
        this.padNameBox.setTextColor(0xFFEAF6FF);
        this.addRenderableWidget(this.padNameBox);

        this.localFreqBox = new EditBox(this.font, this.leftPos + 54, this.topPos + 39, 36, 11, Component.translatable(Translations.Ui.LAUNCH_CONTROLLER_LOCAL_FREQ));
        this.localFreqBox.setMaxLength(6);
        this.localFreqBox.setFilter(s -> s.isEmpty() || s.chars().allMatch(Character::isDigit));
        this.localFreqBox.setValue(String.valueOf(this.menu.localFrequency));
        this.localFreqBox.setTextColor(0xFF7BE8FF);
        this.addRenderableWidget(this.localFreqBox);

        this.destFreqBox = new EditBox(this.font, this.leftPos + 123, this.topPos + 39, 36, 11, Component.translatable(Translations.Ui.LAUNCH_CONTROLLER_DEST_FREQ));
        this.destFreqBox.setMaxLength(6);
        this.destFreqBox.setFilter(s -> s.isEmpty() || s.chars().allMatch(Character::isDigit));
        this.destFreqBox.setValue(String.valueOf(this.menu.destinationFrequency));
        this.destFreqBox.setTextColor(0xFF68F5B2);
        this.addRenderableWidget(this.destFreqBox);

        this.lastSyncedLocal = this.menu.localFrequency;
        this.lastSyncedDest = this.menu.destinationFrequency;
        this.appliedCacheVersion = cacheVersion;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (this.appliedCacheVersion != cacheVersion) {
            this.appliedCacheVersion = cacheVersion;
            if (this.padNameBox != null && !this.padNameBox.isFocused()) {
                this.padNameBox.setValue(cachedLocalPadName);
            }
            this.validatePlanetFilter();
        }
        if (!this.localFreqBox.isFocused() && this.menu.localFrequency != this.lastSyncedLocal) {
            this.localFreqBox.setValue(String.valueOf(this.menu.localFrequency));
            this.lastSyncedLocal = this.menu.localFrequency;
            this.validatePlanetFilter();
        }
        if (!this.destFreqBox.isFocused() && this.menu.destinationFrequency != this.lastSyncedDest) {
            this.destFreqBox.setValue(String.valueOf(this.menu.destinationFrequency));
            this.lastSyncedDest = this.menu.destinationFrequency;
        }
    }

    private void sendUpdate(int destOverride, boolean useDestOverride, boolean autoLaunch, AutoLaunchMode mode, int customSeconds, boolean chunkLoad, boolean manualLaunch) {
        String name = this.padNameBox != null ? ModularPadHost.sanitizePadName(this.padNameBox.getValue()) : cachedLocalPadName;
        int localFreq = parseFreq(this.localFreqBox != null ? this.localFreqBox.getValue() : "", this.menu.localFrequency);
        int destFreq = useDestOverride
                ? LaunchFrequencySavedData.clampFrequency(destOverride)
                : parseFreq(this.destFreqBox != null ? this.destFreqBox.getValue() : "", this.menu.destinationFrequency);
        int clampedSec = LaunchControllerBlockEntity.clampCustomDelaySeconds(customSeconds);
        this.lastSyncedLocal = localFreq;
        this.lastSyncedDest = destFreq;
        if (useDestOverride && this.destFreqBox != null) {
            this.destFreqBox.setValue(String.valueOf(destFreq));
        }
        ClientPlayNetworking.send(new UpdateLaunchControllerPayload(
                name,
                localFreq,
                destFreq,
                autoLaunch,
                mode.ordinal(),
                clampedSec,
                chunkLoad,
                manualLaunch
        ));
    }

    private void sendUpdate(boolean autoLaunch, AutoLaunchMode mode, int customSeconds, boolean chunkLoad, boolean manualLaunch) {
        this.sendUpdate(0, false, autoLaunch, mode, customSeconds, chunkLoad, manualLaunch);
    }

    private @NotNull List<SyncLaunchDestinationsPayload.DestinationEntry> allSelectableDestinations() {
        List<SyncLaunchDestinationsPayload.DestinationEntry> out = new ArrayList<>();
        for (SyncLaunchDestinationsPayload.DestinationEntry entry : cachedDestinations) {
            if (entry.frequency() != this.menu.localFrequency) {
                out.add(entry);
            }
        }
        return out;
    }

    private @NotNull List<ResourceLocation> availablePlanetDimensions() {
        Set<ResourceLocation> unique = new LinkedHashSet<>();
        for (SyncLaunchDestinationsPayload.DestinationEntry entry : this.allSelectableDestinations()) {
            unique.add(entry.dimensionId());
        }
        List<ResourceLocation> sorted = new ArrayList<>(unique);
        sorted.sort(Comparator.comparingInt(LaunchControllerScreen::planetSortOrder)
                .thenComparing(dim -> SyncLaunchDestinationsPayload.DestinationEntry.shortDimensionLabel(dim)));
        return sorted;
    }

    private static int planetSortOrder(@NotNull ResourceLocation dimId) {
        return switch (dimId.getPath()) {
            case "overworld" -> 0;
            case "moon" -> 1;
            case "mars" -> 2;
            case "venus" -> 3;
            case "asteroids" -> 4;
            case "the_nether" -> 8;
            case "the_end" -> 9;
            default -> dimId.getPath().startsWith("space_station") ? 5 : 6;
        };
    }

    private static int planetAccentColor(@Nullable ResourceLocation dimId) {
        if (dimId == null) {
            return 0xFF7BE8FF;
        }
        String path = dimId.getPath();
        return switch (path) {
            case "overworld" -> 0xFF38BDF8;
            case "moon" -> 0xFFCBD5E1;
            case "mars" -> 0xFFF97316;
            case "venus" -> 0xFFFACC15;
            case "asteroids" -> 0xFFA78BFA;
            case "the_nether" -> 0xFFEF4444;
            case "the_end" -> 0xFFC084FC;
            default -> path.startsWith("space_station") ? 0xFF2DD4BF : 0xFF34D399;
        };
    }

    private static String planetFilterLabel(@Nullable ResourceLocation dimId) {
        return dimId == null
                ? "Todos"
                : SyncLaunchDestinationsPayload.DestinationEntry.shortDimensionLabel(dimId);
    }

    private void validatePlanetFilter() {
        if (this.selectedPlanetFilter != null) {
            List<ResourceLocation> planets = this.availablePlanetDimensions();
            if (!planets.contains(this.selectedPlanetFilter)) {
                this.selectedPlanetFilter = null;
                this.pickerScrollOffset = 0;
            }
        }
        int maxScroll = Math.max(0, this.filteredDestinations().size() - PICKER_VISIBLE_ROWS);
        this.pickerScrollOffset = Mth.clamp(this.pickerScrollOffset, 0, maxScroll);
    }

    private @NotNull List<SyncLaunchDestinationsPayload.DestinationEntry> filteredDestinations() {
        List<SyncLaunchDestinationsPayload.DestinationEntry> all = this.allSelectableDestinations();
        if (this.selectedPlanetFilter == null) {
            return all;
        }
        List<SyncLaunchDestinationsPayload.DestinationEntry> out = new ArrayList<>();
        for (SyncLaunchDestinationsPayload.DestinationEntry entry : all) {
            if (this.selectedPlanetFilter.equals(entry.dimensionId())) {
                out.add(entry);
            }
        }
        return out;
    }

    private void setPlanetFilter(@Nullable ResourceLocation planet) {
        this.selectedPlanetFilter = planet;
        this.pickerScrollOffset = 0;
    }

    private void cyclePlanetFilter(int delta) {
        List<ResourceLocation> planets = this.availablePlanetDimensions();
        if (planets.isEmpty()) {
            this.selectedPlanetFilter = null;
            return;
        }
        // Options list is: [null ("Todos"), planet0, planet1, ...]
        int total = planets.size() + 1;
        int curIdx = this.selectedPlanetFilter == null ? 0 : (planets.indexOf(this.selectedPlanetFilter) + 1);
        if (curIdx < 0) {
            curIdx = 0;
        }
        int nextIdx = Math.floorMod(curIdx + delta, total);
        this.setPlanetFilter(nextIdx == 0 ? null : planets.get(nextIdx - 1));
    }

    private @Nullable SyncLaunchDestinationsPayload.DestinationEntry findDestinationEntry(int frequency) {
        for (SyncLaunchDestinationsPayload.DestinationEntry entry : cachedDestinations) {
            if (entry.frequency() == frequency) {
                return entry;
            }
        }
        return null;
    }

    private void cycleDestination(int delta) {
        this.validatePlanetFilter();
        List<SyncLaunchDestinationsPayload.DestinationEntry> choices = this.filteredDestinations();
        if (choices.isEmpty()) {
            return;
        }
        int curFreq = parseFreq(this.destFreqBox != null ? this.destFreqBox.getValue() : "", this.menu.destinationFrequency);
        int curIdx = -1;
        for (int i = 0; i < choices.size(); i++) {
            if (choices.get(i).frequency() == curFreq) {
                curIdx = i;
                break;
            }
        }
        int nextIdx = curIdx < 0
                ? (delta >= 0 ? 0 : choices.size() - 1)
                : Math.floorMod(curIdx + delta, choices.size());
        int nextFreq = choices.get(nextIdx).frequency();
        this.sendUpdate(nextFreq, true, this.menu.autoLaunchEnabled, this.menu.getAutoLaunchMode(), this.menu.customDelaySeconds, this.menu.chunkLoadEnabled, false);
    }

    private int activeDisplayDelaySeconds() {
        AutoLaunchMode mode = this.menu.getAutoLaunchMode();
        if (mode == AutoLaunchMode.CUSTOM_DELAY) {
            return this.menu.customDelaySeconds;
        }
        if (mode.isTimed()) {
            return Math.max(1, mode.delayTicks() / 20);
        }
        return this.menu.customDelaySeconds;
    }

    private boolean canManualLaunch() {
        int parsedLocal = parseFreq(this.localFreqBox != null ? this.localFreqBox.getValue() : "", this.menu.localFrequency);
        int parsedDest = parseFreq(this.destFreqBox != null ? this.destFreqBox.getValue() : "", this.menu.destinationFrequency);
        return this.menu.rocketPresent
                && !this.menu.rocketLaunching
                && !this.menu.frequencyConflict
                && parsedDest > LaunchFrequencySavedData.UNSET_FREQUENCY
                && parsedDest != parsedLocal;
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

    private static String formatDuration(int totalSeconds) {
        int clamped = Math.max(0, totalSeconds);
        int mins = clamped / 60;
        int secs = clamped % 60;
        if (mins >= 60) {
            int hrs = mins / 60;
            return String.format("%dh%02dm", hrs, mins % 60);
        }
        if (mins > 0) {
            return String.format("%02d:%02d", mins, secs);
        }
        return secs + "s";
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE && this.destinationPickerOpen) {
            this.destinationPickerOpen = false;
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            if ((this.padNameBox != null && this.padNameBox.isFocused())
                    || (this.localFreqBox != null && this.localFreqBox.isFocused())
                    || (this.destFreqBox != null && this.destFreqBox.isFocused())) {
                this.clearTextBoxFocus();
                this.sendUpdate(
                        this.menu.autoLaunchEnabled,
                        this.menu.getAutoLaunchMode(),
                        this.menu.customDelaySeconds,
                        this.menu.chunkLoadEnabled,
                        false
                );
                return true;
            }
        }
        if (keyCode != GLFW.GLFW_KEY_ESCAPE) {
            if (this.padNameBox != null && this.padNameBox.isFocused()) {
                return this.padNameBox.keyPressed(keyCode, scanCode, modifiers) || true;
            }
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
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.destinationPickerOpen) {
            int px = this.leftPos + PICKER_X;
            int py = this.topPos + PICKER_Y;
            if (mouseIn(mouseX, mouseY, px, py, PICKER_W, PICKER_H)) {
                int maxScroll = Math.max(0, this.filteredDestinations().size() - PICKER_VISIBLE_ROWS);
                int delta = scrollY > 0 ? -1 : 1;
                this.pickerScrollOffset = Mth.clamp(this.pickerScrollOffset + delta, 0, maxScroll);
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private List<ResourceLocation> pickerTabOptions() {
        List<ResourceLocation> options = new ArrayList<>();
        options.add(null); // "Todos"
        options.addAll(this.availablePlanetDimensions());
        return options;
    }

    private boolean handlePickerMouseClick(double mouseX, double mouseY, int button) {
        int px = this.leftPos + PICKER_X;
        int py = this.topPos + PICKER_Y;

        // Allow toggling the LISTA button at y+39 even while open
        if (mouseIn(mouseX, mouseY, this.leftPos + 163, this.topPos + 39, 49, 11)) {
            this.destinationPickerOpen = false;
            return true;
        }
        if (!mouseIn(mouseX, mouseY, px, py, PICKER_W, PICKER_H)) {
            this.destinationPickerOpen = false;
            return true;
        }
        if (button != 0) {
            return true;
        }

        // Close [X] button
        if (mouseIn(mouseX, mouseY, px + PICKER_W - 15, py + 3, 12, 11)) {
            this.destinationPickerOpen = false;
            return true;
        }

        // Planet filter tabs row (py + 18, h = 13)
        List<ResourceLocation> tabs = this.pickerTabOptions();
        int maxVisibleTabs = 4;
        int maxTabStart = Math.max(0, tabs.size() - maxVisibleTabs);
        this.planetTabStartIndex = Mth.clamp(this.planetTabStartIndex, 0, maxTabStart);

        if (tabs.size() > maxVisibleTabs) {
            if (mouseIn(mouseX, mouseY, px + 4, py + 18, 10, 13)) {
                this.planetTabStartIndex = Math.max(0, this.planetTabStartIndex - 1);
                return true;
            }
            if (mouseIn(mouseX, mouseY, px + PICKER_W - 14, py + 18, 10, 13)) {
                this.planetTabStartIndex = Math.min(maxTabStart, this.planetTabStartIndex + 1);
                return true;
            }
        }

        int tabsAreaX = tabs.size() > maxVisibleTabs ? (px + 16) : (px + 5);
        int tabsAreaW = tabs.size() > maxVisibleTabs ? (PICKER_W - 32) : (PICKER_W - 10);
        int shown = Math.min(maxVisibleTabs, tabs.size() - this.planetTabStartIndex);
        if (shown > 0) {
            int gap = 2;
            int chipW = (tabsAreaW - gap * (shown - 1)) / shown;
            for (int i = 0; i < shown; i++) {
                int cx = tabsAreaX + i * (chipW + gap);
                if (mouseIn(mouseX, mouseY, cx, py + 18, chipW, 13)) {
                    this.setPlanetFilter(tabs.get(this.planetTabStartIndex + i));
                    return true;
                }
            }
        }

        // Scroll up / down buttons on right side of list
        List<SyncLaunchDestinationsPayload.DestinationEntry> items = this.filteredDestinations();
        int maxScroll = Math.max(0, items.size() - PICKER_VISIBLE_ROWS);
        if (mouseIn(mouseX, mouseY, px + PICKER_W - 14, py + 35, 10, 14)) {
            this.pickerScrollOffset = Math.max(0, this.pickerScrollOffset - 1);
            return true;
        }
        if (mouseIn(mouseX, mouseY, px + PICKER_W - 14, py + 147, 10, 14)) {
            this.pickerScrollOffset = Math.min(maxScroll, this.pickerScrollOffset + 1);
            return true;
        }

        // Destination list rows
        int listX = px + 5;
        int listW = PICKER_W - 22;
        int listY = py + 35;
        for (int row = 0; row < PICKER_VISIBLE_ROWS; row++) {
            int idx = this.pickerScrollOffset + row;
            if (idx >= items.size()) {
                break;
            }
            int ry = listY + row * PICKER_ROW_H;
            if (mouseIn(mouseX, mouseY, listX, ry, listW, PICKER_ROW_H - 2)) {
                SyncLaunchDestinationsPayload.DestinationEntry chosen = items.get(idx);
                this.destinationPickerOpen = false;
                this.clearTextBoxFocus();
                this.sendUpdate(
                        chosen.frequency(),
                        true,
                        this.menu.autoLaunchEnabled,
                        this.menu.getAutoLaunchMode(),
                        this.menu.customDelaySeconds,
                        this.menu.chunkLoadEnabled,
                        false
                );
                return true;
            }
        }
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.destinationPickerOpen) {
            return this.handlePickerMouseClick(mouseX, mouseY, button);
        }

        int x = this.leftPos;
        int y = this.topPos;

        // Right-click on planet filter chip cycles backwards
        if (button == 1 && mouseIn(mouseX, mouseY, x + 48, y + 53, 78, 12)) {
            this.clearTextBoxFocus();
            this.cyclePlanetFilter(-1);
            return true;
        }

        if (button == 0) {
            // OK button (save platform name + frequencies)
            if (mouseIn(mouseX, mouseY, x + 183, y + 25, 29, 11)) {
                this.clearTextBoxFocus();
                this.sendUpdate(this.menu.autoLaunchEnabled, this.menu.getAutoLaunchMode(), this.menu.customDelaySeconds, this.menu.chunkLoadEnabled, false);
                return true;
            }

            // LISTA button (opens planet-filtered destination picker overlay)
            if (mouseIn(mouseX, mouseY, x + 163, y + 39, 49, 11)) {
                this.clearTextBoxFocus();
                this.validatePlanetFilter();
                this.destinationPickerOpen = !this.destinationPickerOpen;
                return true;
            }

            // Planet filter bar: < [Planet] >
            if (mouseIn(mouseX, mouseY, x + 35, y + 53, 12, 12)) {
                this.clearTextBoxFocus();
                this.cyclePlanetFilter(-1);
                return true;
            }
            if (mouseIn(mouseX, mouseY, x + 48, y + 53, 78, 12)) {
                this.clearTextBoxFocus();
                this.cyclePlanetFilter(1);
                return true;
            }
            if (mouseIn(mouseX, mouseY, x + 127, y + 53, 12, 12)) {
                this.clearTextBoxFocus();
                this.cyclePlanetFilter(1);
                return true;
            }

            // Filtered destination <D / D> buttons (cycles only pads in selected planet)
            if (mouseIn(mouseX, mouseY, x + 142, y + 53, 33, 12)) {
                this.clearTextBoxFocus();
                this.cycleDestination(-1);
                return true;
            }
            if (mouseIn(mouseX, mouseY, x + 178, y + 53, 34, 12)) {
                this.clearTextBoxFocus();
                this.cycleDestination(1);
                return true;
            }

            // Clicking the destination readout row also opens the planet-filtered picker
            if (mouseIn(mouseX, mouseY, x + 35, y + 68, 110, 11)) {
                this.clearTextBoxFocus();
                this.validatePlanetFilter();
                this.destinationPickerOpen = true;
                return true;
            }

            // Mode selector (Card 2 Row A)
            if (mouseIn(mouseX, mouseY, x + 35, y + CARD2_Y + 3, 14, 13)) {
                this.clearTextBoxFocus();
                this.sendUpdate(this.menu.autoLaunchEnabled, this.menu.getAutoLaunchMode().previous(), this.menu.customDelaySeconds, this.menu.chunkLoadEnabled, false);
                return true;
            }
            if (mouseIn(mouseX, mouseY, x + 51, y + CARD2_Y + 3, 145, 13) || mouseIn(mouseX, mouseY, x + 198, y + CARD2_Y + 3, 14, 13)) {
                this.clearTextBoxFocus();
                this.sendUpdate(this.menu.autoLaunchEnabled, this.menu.getAutoLaunchMode().next(), this.menu.customDelaySeconds, this.menu.chunkLoadEnabled, false);
                return true;
            }

            // 5 Quick Time Presets (Card 2 Row B)
            for (int i = 0; i < PRESET_SECONDS.length; i++) {
                if (mouseIn(mouseX, mouseY, x + PRESET_X[i], y + CARD2_Y + 19, PRESET_W[i], 12)) {
                    this.clearTextBoxFocus();
                    int sec = PRESET_SECONDS[i];
                    AutoLaunchMode targetMode = switch (sec) {
                        case 10 -> AutoLaunchMode.TEN_SECOND_DELAY;
                        case 30 -> AutoLaunchMode.THIRTY_SECOND_DELAY;
                        case 60 -> AutoLaunchMode.ONE_MINUTE_DELAY;
                        case 300 -> AutoLaunchMode.FIVE_MINUTE_DELAY;
                        default -> AutoLaunchMode.CUSTOM_DELAY;
                    };
                    this.sendUpdate(this.menu.autoLaunchEnabled, targetMode, sec, this.menu.chunkLoadEnabled, false);
                    return true;
                }
            }

            // Fine/coarse timer steppers (Card 2 Row B)
            int coarseDelta = Screen.hasShiftDown() ? 60 : 10;
            if (mouseIn(mouseX, mouseY, x + 147, y + CARD2_Y + 19, 18, 12)) {
                this.clearTextBoxFocus();
                int next = LaunchControllerBlockEntity.clampCustomDelaySeconds(this.activeDisplayDelaySeconds() - coarseDelta);
                this.sendUpdate(this.menu.autoLaunchEnabled, AutoLaunchMode.CUSTOM_DELAY, next, this.menu.chunkLoadEnabled, false);
                return true;
            }
            if (mouseIn(mouseX, mouseY, x + 167, y + CARD2_Y + 19, 13, 12)) {
                this.clearTextBoxFocus();
                int next = LaunchControllerBlockEntity.clampCustomDelaySeconds(this.activeDisplayDelaySeconds() - 1);
                this.sendUpdate(this.menu.autoLaunchEnabled, AutoLaunchMode.CUSTOM_DELAY, next, this.menu.chunkLoadEnabled, false);
                return true;
            }
            if (mouseIn(mouseX, mouseY, x + 182, y + CARD2_Y + 19, 13, 12)) {
                this.clearTextBoxFocus();
                int next = LaunchControllerBlockEntity.clampCustomDelaySeconds(this.activeDisplayDelaySeconds() + 1);
                this.sendUpdate(this.menu.autoLaunchEnabled, AutoLaunchMode.CUSTOM_DELAY, next, this.menu.chunkLoadEnabled, false);
                return true;
            }
            if (mouseIn(mouseX, mouseY, x + 197, y + CARD2_Y + 19, 15, 12)) {
                this.clearTextBoxFocus();
                int next = LaunchControllerBlockEntity.clampCustomDelaySeconds(this.activeDisplayDelaySeconds() + coarseDelta);
                this.sendUpdate(this.menu.autoLaunchEnabled, AutoLaunchMode.CUSTOM_DELAY, next, this.menu.chunkLoadEnabled, false);
                return true;
            }

            // Card 3 controls
            if (mouseIn(mouseX, mouseY, x + 35, y + CARD3_Y + 2, 58, 13)) {
                this.clearTextBoxFocus();
                this.sendUpdate(!this.menu.autoLaunchEnabled, this.menu.getAutoLaunchMode(), this.menu.customDelaySeconds, this.menu.chunkLoadEnabled, false);
                return true;
            }
            if (mouseIn(mouseX, mouseY, x + 96, y + CARD3_Y + 2, 62, 13)) {
                this.clearTextBoxFocus();
                this.sendUpdate(this.menu.autoLaunchEnabled, this.menu.getAutoLaunchMode(), this.menu.customDelaySeconds, !this.menu.chunkLoadEnabled, false);
                return true;
            }
            if (mouseIn(mouseX, mouseY, x + 161, y + CARD3_Y + 2, 51, 13) && this.canManualLaunch()) {
                this.clearTextBoxFocus();
                this.sendUpdate(this.menu.autoLaunchEnabled, this.menu.getAutoLaunchMode(), this.menu.customDelaySeconds, this.menu.chunkLoadEnabled, true);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderMachineBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        int x = this.leftPos;
        int y = this.topPos;
        int effMx = this.destinationPickerOpen ? -9999 : mouseX;
        int effMy = this.destinationPickerOpen ? -9999 : mouseY;

        ResearchWorkbenchScreen.drawChassis(graphics, x, y, SCREEN_W, SCREEN_H);
        this.drawHeaderStatusBadge(graphics, x, y);

        // Energy bar frame + Battery slot
        graphics.fill(x + 7, y + 23, x + 25, y + 73, 0xFF0B111A);
        graphics.renderOutline(x + 7, y + 23, 18, 50, 0xFF2E435A);
        ResearchWorkbenchScreen.drawSlot(graphics, x + 7, y + 79, 0xFF2B3D52);

        // Player inventory grid (matches LaunchControllerMenu player inv at 32, 166)
        ResearchWorkbenchScreen.drawPlayerInvGrid(graphics, x + 31, y + 165);

        // =====================================================================
        // CARD 1: NAME, FREQUENCIES, PLANET FILTER & DESTINATION PICKER (y+22..82)
        // =====================================================================
        int card1Border = this.menu.frequencyConflict ? 0xFFE84545 : (this.menu.destinationValid ? 0xFF2D6A56 : 0xFF28435C);
        graphics.fill(x + 31, y + 22, x + 216, y + 82, 0xFF0A131E);
        graphics.renderOutline(x + 31, y + 22, 185, 60, card1Border);

        // Row 1: Platform Name + OK
        graphics.drawString(this.font, Component.translatable(Translations.Ui.LANDING_PAD_NAME), x + 35, y + 27, 0xFF9AC2D8, false);
        this.drawAerospaceBtn(graphics, x + 183, y + 25, 29, 11, "OK", effMx, effMy, false, 0xFF15344E, 0xFF38BDF8);

        // Row 2: LOC -> DST + LISTA ▼ toggle
        graphics.drawString(this.font, Component.translatable(Translations.Ui.LAUNCH_CONTROLLER_LOCAL_FREQ), x + 35, y + 41, 0xFF7BE8FF, false);
        graphics.drawString(this.font, "->", x + 92, y + 41, 0xFF47637E, false);
        graphics.drawString(this.font, Component.translatable(Translations.Ui.LAUNCH_CONTROLLER_DEST_FREQ), x + 104, y + 41, 0xFF68F5B2, false);
        this.drawAerospaceBtn(
                graphics, x + 163, y + 39, 49, 11,
                this.destinationPickerOpen ? "FECHAR" : "LISTA v",
                mouseX, mouseY,
                this.destinationPickerOpen,
                this.destinationPickerOpen ? 0xFF155E75 : 0xFF123044,
                this.destinationPickerOpen ? 0xFF38BDF8 : 0xFF34D399
        );

        // Row 3: Planet Filter Bar (< [● Planet (N)] >) + Filtered Destination Steppers (<D / D>)
        this.validatePlanetFilter();
        List<SyncLaunchDestinationsPayload.DestinationEntry> filtered = this.filteredDestinations();
        boolean hasPlanets = !this.availablePlanetDimensions().isEmpty();
        boolean hasFilteredChoices = !filtered.isEmpty();
        int planetCol = planetAccentColor(this.selectedPlanetFilter);

        this.drawAerospaceBtn(graphics, x + 35, y + 53, 12, 12, "<", effMx, effMy, hasPlanets, hasPlanets ? 0xFF122334 : 0xFF141B24, hasPlanets ? planetCol : 0xFF283545);
        boolean chipHov = hasPlanets && mouseIn(effMx, effMy, x + 48, y + 53, 78, 12);
        graphics.fill(x + 48, y + 53, x + 126, y + 65, chipHov ? 0xFF1A334B : 0xFF0E1D2D);
        graphics.renderOutline(x + 48, y + 53, 78, 12, chipHov ? 0xFF7BE8FF : (hasPlanets ? planetCol : 0xFF283545));
        graphics.fill(x + 51, y + 57, x + 55, y + 61, planetCol);
        String planetText = planetFilterLabel(this.selectedPlanetFilter) + " (" + filtered.size() + ")";
        String clippedPlanet = this.font.plainSubstrByWidth(planetText, 66);
        graphics.drawString(this.font, clippedPlanet, x + 58, y + 55, 0xFFEAF6FF, false);
        this.drawAerospaceBtn(graphics, x + 127, y + 53, 12, 12, ">", effMx, effMy, hasPlanets, hasPlanets ? 0xFF122334 : 0xFF141B24, hasPlanets ? planetCol : 0xFF283545);

        this.drawAerospaceBtn(graphics, x + 142, y + 53, 33, 12, "< PAD", effMx, effMy, hasFilteredChoices, hasFilteredChoices ? 0xFF123044 : 0xFF141B24, hasFilteredChoices ? 0xFF34D399 : 0xFF2B3A4B);
        this.drawAerospaceBtn(graphics, x + 178, y + 53, 34, 12, "PAD >", effMx, effMy, hasFilteredChoices, hasFilteredChoices ? 0xFF123044 : 0xFF141B24, hasFilteredChoices ? 0xFF34D399 : 0xFF2B3A4B);

        // Row 4: Named Destination Readout + Live Rocket Fuel/Cargo
        int ledColor;
        String linkLabel;
        int linkColor;
        if (this.menu.frequencyConflict) {
            ledColor = 0xFFE84545;
            linkLabel = Component.translatable(Translations.Ui.LAUNCH_CONTROLLER_FREQ_CONFLICT).getString();
            linkColor = 0xFFFF6B6B;
        } else if (this.menu.destinationFrequency <= LaunchFrequencySavedData.UNSET_FREQUENCY) {
            ledColor = 0xFF64748B;
            linkLabel = Component.translatable(Translations.Ui.LAUNCH_CONTROLLER_ORBIT_HOLD).getString();
            linkColor = 0xFF94A3B8;
        } else {
            SyncLaunchDestinationsPayload.DestinationEntry destEntry = this.findDestinationEntry(this.menu.destinationFrequency);
            if (destEntry != null) {
                ledColor = 0xFF34D399;
                linkLabel = destEntry.displayLabel();
                linkColor = 0xFF68F5B2;
            } else if (this.menu.destinationValid) {
                ledColor = 0xFF34D399;
                linkLabel = Component.translatable(Translations.Ui.LAUNCH_CONTROLLER_DEST_OK, this.menu.destinationFrequency).getString();
                linkColor = 0xFF68F5B2;
            } else {
                ledColor = 0xFFF59E0B;
                linkLabel = Component.translatable(Translations.Ui.LAUNCH_CONTROLLER_DEST_MISSING, this.menu.destinationFrequency).getString();
                linkColor = 0xFFFBBF24;
            }
        }

        String rocketStat;
        int rocketStatColor;
        if (this.menu.rocketLaunching) {
            rocketStat = "T-LAUNCH";
            rocketStatColor = 0xFF38BDF8;
        } else if (this.menu.rocketPresent) {
            rocketStat = "F:" + this.menu.rocketFuelPercent + "% C:" + this.menu.rocketCargoOccupied + "/" + this.menu.rocketCargoCapacity;
            rocketStatColor = 0xFF7BE8FF;
        } else if (this.menu.padLinked) {
            rocketStat = "PAD OK";
            rocketStatColor = 0xFFFBBF24;
        } else {
            rocketStat = "NO PAD";
            rocketStatColor = 0xFFCC6666;
        }
        int statW = this.font.width(rocketStat);
        int maxLinkW = Math.max(40, 166 - statW);
        graphics.fill(x + 35, y + 70, x + 39, y + 76, ledColor);
        graphics.drawString(this.font, this.font.plainSubstrByWidth(linkLabel, maxLinkW), x + 42, y + 69, linkColor, false);
        graphics.drawString(this.font, rocketStat, x + 213 - statW, y + 69, rocketStatColor, false);

        // =====================================================================
        // CARD 2: TRIGGER MODE, TIME PRESETS, STEPPERS & COUNTDOWN (y+85..132)
        // =====================================================================
        AutoLaunchMode mode = this.menu.getAutoLaunchMode();
        graphics.fill(x + 31, y + CARD2_Y, x + 216, y + CARD2_Y + 47, 0xFF0A131E);
        graphics.renderOutline(x + 31, y + CARD2_Y, 185, 47, mode.isTimed() ? 0xFF2E5D7E : 0xFF28435C);

        this.drawAerospaceBtn(graphics, x + 35, y + CARD2_Y + 3, 14, 13, "<", effMx, effMy, false, 0xFF122334, 0xFF38BDF8);
        Component modeText = mode == AutoLaunchMode.CUSTOM_DELAY
                ? Component.translatable(mode.translationKey(), formatDuration(this.menu.customDelaySeconds))
                : Component.translatable(mode.translationKey());
        boolean modeHov = mouseIn(effMx, effMy, x + 51, y + CARD2_Y + 3, 145, 13);
        graphics.fill(x + 51, y + CARD2_Y + 3, x + 196, y + CARD2_Y + 16, modeHov ? 0xFF17314A : 0xFF102030);
        graphics.renderOutline(x + 51, y + CARD2_Y + 3, 145, 13, modeHov ? 0xFF38BDF8 : 0xFF2B4662);
        String modeStr = this.font.plainSubstrByWidth(modeText.getString(), 138);
        graphics.drawString(this.font, modeStr, x + 51 + (145 - this.font.width(modeStr)) / 2, y + CARD2_Y + 6, 0xFFEAF6FF, false);
        this.drawAerospaceBtn(graphics, x + 198, y + CARD2_Y + 3, 14, 13, ">", effMx, effMy, false, 0xFF122334, 0xFF38BDF8);

        int activeDelaySec = this.activeDisplayDelaySeconds();
        for (int i = 0; i < PRESET_SECONDS.length; i++) {
            boolean selected = mode.isTimed() && activeDelaySec == PRESET_SECONDS[i];
            this.drawAerospaceBtn(
                    graphics,
                    x + PRESET_X[i], y + CARD2_Y + 19, PRESET_W[i], 12,
                    PRESET_LABELS[i],
                    effMx, effMy,
                    selected,
                    selected ? 0xFF155E75 : 0xFF112130,
                    selected ? 0xFF38BDF8 : 0xFF29435C
            );
        }
        this.drawAerospaceBtn(graphics, x + 147, y + CARD2_Y + 19, 18, 12, "-10", effMx, effMy, false, 0xFF1D2432, 0xFF60A5FA);
        this.drawAerospaceBtn(graphics, x + 167, y + CARD2_Y + 19, 13, 12, "-", effMx, effMy, false, 0xFF1D2432, 0xFF60A5FA);
        this.drawAerospaceBtn(graphics, x + 182, y + CARD2_Y + 19, 13, 12, "+", effMx, effMy, false, 0xFF1D2432, 0xFF60A5FA);
        this.drawAerospaceBtn(graphics, x + 197, y + CARD2_Y + 19, 15, 12, "+10", effMx, effMy, false, 0xFF1D2432, 0xFF60A5FA);

        int barX = x + 35;
        int barY = y + CARD2_Y + 34;
        int barW = 177;
        int barH = 10;
        graphics.fill(barX, barY, barX + barW, barY + barH, 0xFF060C14);
        graphics.renderOutline(barX, barY, barW, barH, 0xFF21374D);

        String timerSummary;
        int timerTextCol;
        if (mode.isTimed() && this.menu.effectiveDelayTicks > 0) {
            float progress = this.menu.rocketPresent
                    ? Mth.clamp((float) this.menu.dockedTicks / (float) this.menu.effectiveDelayTicks, 0.0F, 1.0F)
                    : 0.0F;
            int fillW = Math.round((barW - 2) * progress);
            if (fillW > 0) {
                int barFill = this.menu.autoLaunchEnabled ? 0xFF10B981 : 0xFF0284C7;
                graphics.fill(barX + 1, barY + 1, barX + 1 + fillW, barY + barH - 1, barFill);
            }
            int elapsedSec = Math.min(this.menu.dockedTicks / 20, this.menu.effectiveDelayTicks / 20);
            int totalSec = this.menu.effectiveDelayTicks / 20;
            timerSummary = this.menu.rocketPresent
                    ? "T: " + formatDuration(elapsedSec) + " / " + formatDuration(totalSec)
                    : "TIMER: " + formatDuration(totalSec);
            timerTextCol = 0xFFEAF6FF;
        } else {
            timerSummary = "TIMER: " + formatDuration(this.menu.customDelaySeconds) + " (PRESET / +/-)";
            timerTextCol = 0xFF64748B;
        }
        graphics.drawString(this.font, timerSummary, barX + (barW - this.font.width(timerSummary)) / 2, barY + 1, timerTextCol, false);

        // =====================================================================
        // CARD 3: SYSTEM TOGGLES & MANUAL LAUNCH COMMAND (y+135..152)
        // =====================================================================
        graphics.fill(x + 31, y + CARD3_Y, x + 216, y + CARD3_Y + 17, 0xFF0A131E);
        graphics.renderOutline(x + 31, y + CARD3_Y, 185, 17, 0xFF28435C);

        String autoLbl = Component.translatable(Translations.Ui.LAUNCH_CONTROLLER_AUTO_LAUNCH, this.menu.autoLaunchEnabled ? "ON" : "OFF").getString();
        this.drawAerospaceBtn(
                graphics, x + 35, y + CARD3_Y + 2, 58, 13, autoLbl, effMx, effMy,
                this.menu.autoLaunchEnabled,
                this.menu.autoLaunchEnabled ? 0xFF14532D : 0xFF182230,
                this.menu.autoLaunchEnabled ? 0xFF34D399 : 0xFF475569
        );

        String chunkLbl = Component.translatable(Translations.Ui.LAUNCH_CONTROLLER_CHUNK_LOAD, this.menu.chunkLoadEnabled ? "ON" : "OFF").getString();
        this.drawAerospaceBtn(
                graphics, x + 96, y + CARD3_Y + 2, 62, 13, chunkLbl, effMx, effMy,
                this.menu.chunkLoadEnabled,
                this.menu.chunkTicketActive ? 0xFF0F4C5C : 0xFF182230,
                this.menu.chunkTicketActive ? 0xFF38BDF8 : 0xFF475569
        );
        if (this.menu.chunkTicketActive) {
            graphics.fill(x + 152, y + CARD3_Y + 5, x + 155, y + CARD3_Y + 12, 0xFF34D399);
        }

        boolean canLaunch = this.canManualLaunch();
        String launchLbl = Component.translatable(Translations.Ui.LAUNCH_CONTROLLER_LAUNCH_NOW).getString();
        this.drawAerospaceBtn(
                graphics, x + 161, y + CARD3_Y + 2, 51, 13, launchLbl, effMx, effMy,
                canLaunch,
                canLaunch ? 0xFF9A3412 : 0xFF171E29,
                canLaunch ? 0xFFF97316 : 0xFF334155
        );

        if (!this.destinationPickerOpen) {
            this.renderControlTooltips(mouseX, mouseY);
        }
    }

    @Override
    protected void renderForeground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.renderForeground(graphics, mouseX, mouseY, delta);
        if (this.destinationPickerOpen) {
            graphics.pose().pushPose();
            graphics.pose().translate(0.0F, 0.0F, 350.0F);
            this.renderDestinationPickerOverlay(graphics, mouseX, mouseY);
            graphics.pose().popPose();
        }
    }

    @Override
    protected void renderTooltip(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        if (this.destinationPickerOpen) {
            return;
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }

    private void renderDestinationPickerOverlay(GuiGraphics graphics, int mouseX, int mouseY) {
        int px = this.leftPos + PICKER_X;
        int py = this.topPos + PICKER_Y;

        // Drop shadow + solid dark aerospace modal chassis
        graphics.fill(px - 2, py - 2, px + PICKER_W + 2, py + PICKER_H + 2, 0xAA02060B);
        graphics.fill(px, py, px + PICKER_W, py + PICKER_H, 0xFA08111B);
        graphics.renderOutline(px, py, PICKER_W, PICKER_H, 0xFF38BDF8);

        // Header bar
        graphics.fill(px + 1, py + 1, px + PICKER_W - 1, py + 15, 0xFF112438);
        List<SyncLaunchDestinationsPayload.DestinationEntry> items = this.filteredDestinations();
        String header = "DESTINOS (" + items.size() + ") • " + planetFilterLabel(this.selectedPlanetFilter);
        graphics.drawString(this.font, this.font.plainSubstrByWidth(header, PICKER_W - 24), px + 5, py + 4, 0xFFEAF6FF, false);
        this.drawAerospaceBtn(graphics, px + PICKER_W - 15, py + 3, 12, 11, "X", mouseX, mouseY, true, 0xFF4C1D1D, 0xFFF87171);

        // Planet filter tabs row
        List<ResourceLocation> tabs = this.pickerTabOptions();
        int maxVisibleTabs = 4;
        int maxTabStart = Math.max(0, tabs.size() - maxVisibleTabs);
        this.planetTabStartIndex = Mth.clamp(this.planetTabStartIndex, 0, maxTabStart);

        if (tabs.size() > maxVisibleTabs) {
            this.drawAerospaceBtn(graphics, px + 4, py + 18, 10, 13, "<", mouseX, mouseY, this.planetTabStartIndex > 0, 0xFF102131, 0xFF38BDF8);
            this.drawAerospaceBtn(graphics, px + PICKER_W - 14, py + 18, 10, 13, ">", mouseX, mouseY, this.planetTabStartIndex < maxTabStart, 0xFF102131, 0xFF38BDF8);
        }
        int tabsAreaX = tabs.size() > maxVisibleTabs ? (px + 16) : (px + 5);
        int tabsAreaW = tabs.size() > maxVisibleTabs ? (PICKER_W - 32) : (PICKER_W - 10);
        int shown = Math.min(maxVisibleTabs, tabs.size() - this.planetTabStartIndex);
        if (shown > 0) {
            int gap = 2;
            int chipW = (tabsAreaW - gap * (shown - 1)) / shown;
            for (int i = 0; i < shown; i++) {
                ResourceLocation tabDim = tabs.get(this.planetTabStartIndex + i);
                boolean active = Objects.equals(tabDim, this.selectedPlanetFilter);
                int cx = tabsAreaX + i * (chipW + gap);
                int accent = planetAccentColor(tabDim);
                boolean hov = mouseIn(mouseX, mouseY, cx, py + 18, chipW, 13);
                graphics.fill(cx, py + 18, cx + chipW, py + 31, active ? 0xFF163750 : (hov ? 0xFF14283D : 0xFF0D1824));
                graphics.renderOutline(cx, py + 18, chipW, 13, active ? accent : (hov ? 0xFF7BE8FF : 0xFF24394E));
                graphics.fill(cx + 2, py + 22, cx + 5, py + 27, accent);
                String lbl = this.font.plainSubstrByWidth(planetFilterLabel(tabDim), Math.max(12, chipW - 8));
                graphics.drawString(this.font, lbl, cx + 7, py + 21, active ? 0xFFFFFFFF : 0xFFCBD5E1, false);
            }
        }

        // Scrollable list area
        int listX = px + 5;
        int listY = py + 35;
        int listW = PICKER_W - 22;
        int maxScroll = Math.max(0, items.size() - PICKER_VISIBLE_ROWS);
        this.pickerScrollOffset = Mth.clamp(this.pickerScrollOffset, 0, maxScroll);

        // Scroll track + buttons
        this.drawAerospaceBtn(graphics, px + PICKER_W - 14, py + 35, 10, 14, "^", mouseX, mouseY, this.pickerScrollOffset > 0, 0xFF112334, 0xFF38BDF8);
        graphics.fill(px + PICKER_W - 11, py + 51, px + PICKER_W - 7, py + 145, 0xFF0F1D2B);
        if (maxScroll > 0) {
            int trackH = 94;
            int thumbH = Math.max(14, trackH * PICKER_VISIBLE_ROWS / Math.max(1, items.size()));
            int thumbY = py + 51 + Math.round((float) (trackH - thumbH) * ((float) this.pickerScrollOffset / (float) maxScroll));
            graphics.fill(px + PICKER_W - 12, thumbY, px + PICKER_W - 6, thumbY + thumbH, 0xFF38BDF8);
        }
        this.drawAerospaceBtn(graphics, px + PICKER_W - 14, py + 147, 10, 14, "v", mouseX, mouseY, this.pickerScrollOffset < maxScroll, 0xFF112334, 0xFF38BDF8);

        if (items.isEmpty()) {
            String empty = "Nenhuma plataforma em " + planetFilterLabel(this.selectedPlanetFilter);
            graphics.drawString(this.font, this.font.plainSubstrByWidth(empty, listW - 6), listX + 4, listY + 46, 0xFF94A3B8, false);
            graphics.drawString(this.font, "Nomeie/registre outro pad!", listX + 4, listY + 60, 0xFF64748B, false);
        } else {
            int curDest = parseFreq(this.destFreqBox != null ? this.destFreqBox.getValue() : "", this.menu.destinationFrequency);
            for (int row = 0; row < PICKER_VISIBLE_ROWS; row++) {
                int idx = this.pickerScrollOffset + row;
                if (idx >= items.size()) {
                    break;
                }
                SyncLaunchDestinationsPayload.DestinationEntry entry = items.get(idx);
                int ry = listY + row * PICKER_ROW_H;
                boolean selected = entry.frequency() == curDest;
                boolean hov = mouseIn(mouseX, mouseY, listX, ry, listW, PICKER_ROW_H - 2);
                int rowBg = selected ? 0xFF12362B : (hov ? 0xFF152D44 : 0xFF0C1724);
                int rowBd = selected ? 0xFF34D399 : (hov ? 0xFF7BE8FF : 0xFF21364B);
                graphics.fill(listX, ry, listX + listW, ry + PICKER_ROW_H - 2, rowBg);
                graphics.renderOutline(listX, ry, listW, PICKER_ROW_H - 2, rowBd);

                int pColor = planetAccentColor(entry.dimensionId());
                graphics.fill(listX + 3, ry + 3, listX + 6, ry + 15, pColor);

                // Right-side pad type badge: [POUSO] vs [VAB]
                String badge = entry.landingPadOnly() ? "POUSO" : "VAB";
                int badgeBg = entry.landingPadOnly() ? 0xFF134E3A : 0xFF11354D;
                int badgeFg = entry.landingPadOnly() ? 0xFF68F5B2 : 0xFF7BE8FF;
                int bw = this.font.width(badge) + 6;
                int bx = listX + listW - bw - 3;
                graphics.fill(bx, ry + 2, bx + bw, ry + 11, badgeBg);
                graphics.drawString(this.font, badge, bx + 3, ry + 3, badgeFg, false);

                // Line 1: Platform name
                String padTitle = !entry.name().isBlank() ? entry.name() : ("Pad #" + entry.frequency());
                int maxTitleW = Math.max(30, bx - (listX + 10));
                graphics.drawString(this.font, this.font.plainSubstrByWidth(padTitle, maxTitleW), listX + 9, ry + 2, 0xFFEAF6FF, false);

                // Line 2: #Freq • Planet
                String meta = "#" + entry.frequency() + " • " + entry.shortDimensionLabel();
                graphics.drawString(this.font, this.font.plainSubstrByWidth(meta, listW - 14), listX + 9, ry + 11, pColor, false);
            }
        }

        // Footer hint
        graphics.drawString(this.font, "Clique p/ selecionar • ESC fecha", px + 5, py + PICKER_H - 10, 0xFF64748B, false);
    }

    private void drawHeaderStatusBadge(GuiGraphics graphics, int x, int y) {
        String badge = this.currentStatusBadgeLabel();
        int bg;
        int fg;
        if (this.menu.frequencyConflict) {
            bg = 0xFF4C1414;
            fg = 0xFFFF6B6B;
        } else if (this.menu.rocketLaunching) {
            bg = 0xFF0C3B5E;
            fg = 0xFF38BDF8;
        } else if (this.menu.rocketPresent) {
            bg = 0xFF123F2E;
            fg = 0xFF34D399;
        } else if (this.menu.padLinked) {
            bg = 0xFF3B2E12;
            fg = 0xFFFBBF24;
        } else {
            bg = 0xFF3B1A1A;
            fg = 0xFFF87171;
        }
        int bw = this.font.width(badge) + 8;
        int bx = x + SCREEN_W - bw - 6;
        graphics.fill(bx, y + 4, bx + bw, y + 15, bg);
        graphics.renderOutline(bx, y + 4, bw, 11, fg);
        graphics.drawString(this.font, badge, bx + 4, y + 6, fg, false);
    }

    private void drawAerospaceBtn(
            GuiGraphics g,
            int x,
            int y,
            int w,
            int h,
            String label,
            int mx,
            int my,
            boolean highlighted,
            int fillColor,
            int borderColor
    ) {
        boolean hov = mouseIn(mx, my, x, y, w, h);
        int bg = hov ? brighten(fillColor) : fillColor;
        int border = hov ? 0xFF7BE8FF : borderColor;
        g.fill(x, y, x + w, y + h, bg);
        g.renderOutline(x, y, w, h, border);
        int textCol = highlighted || hov ? 0xFFFFFFFF : 0xFFCBD5E1;
        String clipped = this.font.plainSubstrByWidth(label, w - 4);
        g.drawString(this.font, clipped, x + (w - this.font.width(clipped)) / 2, y + (h - 7) / 2, textCol, false);
    }

    private static int brighten(int argb) {
        int a = (argb >>> 24) & 0xFF;
        int r = Math.min(255, ((argb >>> 16) & 0xFF) + 22);
        int g = Math.min(255, ((argb >>> 8) & 0xFF) + 22);
        int b = Math.min(255, (argb & 0xFF) + 22);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private void renderControlTooltips(int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        if (mouseIn(mouseX, mouseY, x + 163, y + 39, 49, 11)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Lista de Destinos por Planeta").withStyle(ChatFormatting.GREEN).getVisualOrderText(),
                    Component.literal("Abre o painel com abas de planeta e seleção em 1 clique").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (mouseIn(mouseX, mouseY, x + 35, y + 53, 104, 12)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Filtro de Planeta").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Filtra os destinos exibidos em < PAD / PAD > e na Lista").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (mouseIn(mouseX, mouseY, x + 142, y + 53, 70, 12)) {
            List<SyncLaunchDestinationsPayload.DestinationEntry> choices = this.filteredDestinations();
            String sub = choices.isEmpty()
                    ? "Nenhuma outra plataforma registrada nesse filtro!"
                    : "Alterna entre " + choices.size() + " plataforma(s) em " + planetFilterLabel(this.selectedPlanetFilter);
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Seletor de Plataforma").withStyle(ChatFormatting.GREEN).getVisualOrderText(),
                    Component.literal(sub).withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (mouseIn(mouseX, mouseY, x + 35, y + 25, 145, 11)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Nome da Plataforma").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Se LOC for 0, gera frequência automática ao salvar (OK)").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (mouseIn(mouseX, mouseY, x + 147, y + CARD2_Y + 19, 18, 12) || mouseIn(mouseX, mouseY, x + 197, y + CARD2_Y + 19, 15, 12)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Ajuste de Tempo / Timer Step").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Clique: +/-10s | Shift+Clique: +/-60s (1s..3600s)").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (mouseIn(mouseX, mouseY, x + 96, y + CARD3_Y + 2, 62, 13)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Chunkloader (TicketType 3x3)").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Mantém o pad e foguetes ativos (+40 gJ/t)").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        }
    }
}
