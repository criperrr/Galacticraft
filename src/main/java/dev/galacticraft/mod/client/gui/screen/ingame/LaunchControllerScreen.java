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
import dev.galacticraft.api.registry.AddonRegistries;
import dev.galacticraft.api.universe.celestialbody.CelestialBody;
import dev.galacticraft.api.universe.celestialbody.landable.Landable;
import dev.galacticraft.impl.universe.display.config.IconCelestialDisplayConfig;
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
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Clean, streamlined GC5 Mission-Control HUD ({@code 224x226}) for {@code LAUNCH_CONTROLLER}:
 * hides raw frequency numbers behind automatic channel assignment and provides a 4-level
 * hierarchical celestial destination selector with real planet/moon/station icons
 * ({@code System -> Planet -> Moon/Station -> Pad}), concise timer controls, and manual/auto launch.
 */
@Environment(EnvType.CLIENT)
public class LaunchControllerScreen extends MachineScreen<LaunchControllerBlockEntity, LaunchControllerMenu> {
    private static final int SCREEN_W = 224;
    private static final int SCREEN_H = 226;

    private static final int CARD2_Y = 75;
    private static final int CARD3_Y = 117;

    // Hierarchical Destination Picker Modal geometry (inside screen bounds)
    private static final int MODAL_X = 6;
    private static final int MODAL_Y = 18;
    private static final int MODAL_W = 212;
    private static final int MODAL_H = 202;
    private static final int MODAL_VISIBLE_ROWS = 7;
    private static final int MODAL_ROW_H = 22;

    private static final int[] PRESET_SECONDS = new int[]{10, 30, 60, 300, 600};
    private static final String[] PRESET_LABELS = new String[]{"10s", "30s", "1m", "5m", "10m"};
    private static final int[] PRESET_X = new int[]{35, 58, 81, 101, 121};
    private static final int[] PRESET_W = new int[]{21, 21, 18, 18, 22};

    private static final ResourceLocation ICON_SOL = Constant.id("textures/gui/celestialbodies/sol.png");
    private static final ResourceLocation ICON_EARTH = Constant.id("textures/gui/celestialbodies/earth.png");
    private static final ResourceLocation ICON_MOON = Constant.id("textures/gui/celestialbodies/moon.png");
    private static final ResourceLocation ICON_MARS = Constant.id("textures/gui/celestialbodies/mars.png");
    private static final ResourceLocation ICON_VENUS = Constant.id("textures/gui/celestialbodies/venus.png");
    private static final ResourceLocation ICON_ASTEROID = Constant.id("textures/gui/celestialbodies/asteroid.png");
    private static final ResourceLocation ICON_STATION = Constant.id("textures/gui/celestialbodies/space_station.png");

    private static volatile String cachedLocalPadName = "";
    private static volatile List<SyncLaunchDestinationsPayload.DestinationEntry> cachedDestinations = List.of();
    private static volatile int cacheVersion = 0;

    private EditBox padNameBox;
    private int appliedCacheVersion = -1;

    // Hierarchical Picker State: SYSTEM -> PLANET -> SUB_BODY (planet surface / moons / stations) -> PAD
    private enum PickerStep {
        SYSTEM,
        PLANET,
        SUB_BODY,
        PAD
    }

    private record PickerRow(
            @NotNull String title,
            @NotNull String subtitle,
            @NotNull ResourceLocation icon,
            int padCount,
            boolean hasChildren,
            boolean isSubEntry,
            boolean isLandingPadOnly,
            boolean isSelected,
            @Nullable CelestialBody<?, ?> body,
            @Nullable ResourceLocation dimensionId,
            @Nullable SyncLaunchDestinationsPayload.DestinationEntry padEntry
    ) {
    }

    private boolean pickerOpen = false;
    private PickerStep pickerStep = PickerStep.SYSTEM;
    private @Nullable CelestialBody<?, ?> selectedSystem = null;
    private boolean selectedOtherDimensions = false;
    private @Nullable CelestialBody<?, ?> selectedPlanet = null;
    private @Nullable ResourceLocation selectedTargetDim = null;
    private @NotNull String selectedTargetName = "";
    private @NotNull ResourceLocation selectedTargetIcon = ICON_SOL;
    private int pickerScroll = 0;

    public LaunchControllerScreen(LaunchControllerMenu handler, Inventory inv, Component title) {
        super(handler, title, Constant.ScreenTexture.LAUNCH_CONTROLLER_SCREEN);
        this.imageWidth = SCREEN_W;
        this.imageHeight = SCREEN_H;
        this.capacitorX = 8;
        this.capacitorY = 22;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 32;
        this.inventoryLabelY = 132;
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
        if (this.getFocused() instanceof EditBox) {
            this.setFocused(null);
        }
    }

    private void openDestinationPicker() {
        this.clearTextBoxFocus();
        if (this.padNameBox != null) {
            this.padNameBox.setVisible(false);
        }
        this.pickerOpen = true;
        this.pickerStep = PickerStep.SYSTEM;
        this.selectedSystem = null;
        this.selectedOtherDimensions = false;
        this.selectedPlanet = null;
        this.selectedTargetDim = null;
        this.pickerScroll = 0;
    }

    private void closeDestinationPicker() {
        this.pickerOpen = false;
        if (this.padNameBox != null) {
            this.padNameBox.setVisible(true);
        }
    }

    @Override
    protected void init() {
        super.init();

        this.padNameBox = new EditBox(this.font, this.leftPos + 64, this.topPos + 25, 115, 11, Component.translatable(Translations.Ui.LANDING_PAD_NAME));
        this.padNameBox.setMaxLength(ModularPadHost.MAX_PAD_NAME_LENGTH);
        this.padNameBox.setValue(cachedLocalPadName);
        this.padNameBox.setHint(Component.literal("Nome do Pad..."));
        this.padNameBox.setTextColor(0xFFEAF6FF);
        this.padNameBox.setVisible(!this.pickerOpen);
        this.addRenderableWidget(this.padNameBox);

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
        }
    }

    private void sendUpdate(int destOverride, boolean useDestOverride, boolean autoLaunch, AutoLaunchMode mode, int customSeconds, boolean chunkLoad, boolean manualLaunch) {
        String name = this.padNameBox != null ? ModularPadHost.sanitizePadName(this.padNameBox.getValue()) : cachedLocalPadName;
        int localFreq = this.menu.localFrequency;
        int destFreq = useDestOverride ? LaunchFrequencySavedData.clampFrequency(destOverride) : this.menu.destinationFrequency;
        int clampedSec = LaunchControllerBlockEntity.clampCustomDelaySeconds(customSeconds);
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

    // =========================================================================
    // CELESTIAL HIERARCHY & ICON RESOLUTION
    // =========================================================================

    private @Nullable Registry<CelestialBody<?, ?>> getCelestialRegistry() {
        if (this.minecraft == null || this.minecraft.level == null) {
            return null;
        }
        return this.minecraft.level.registryAccess().registry(AddonRegistries.CELESTIAL_BODY).orElse(null);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static @Nullable ResourceLocation getWorldIdForBody(@NotNull CelestialBody<?, ?> body) {
        if (body.type() instanceof Landable landable) {
            ResourceKey<Level> key = landable.world(body.config());
            return key != null ? key.location() : null;
        }
        return null;
    }

    private static @NotNull ResourceLocation getIconForBody(@NotNull CelestialBody<?, ?> body) {
        if (body.display().config() instanceof IconCelestialDisplayConfig cfg && cfg.texture() != null) {
            return cfg.texture();
        }
        if (body.isSatellite()) {
            return ICON_STATION;
        }
        if (body.isStar()) {
            return ICON_SOL;
        }
        ResourceLocation worldId = getWorldIdForBody(body);
        return worldId != null ? getIconForDimension(worldId, null) : ICON_EARTH;
    }

    private static @NotNull ResourceLocation getIconForDimension(@NotNull ResourceLocation dimId, @Nullable Registry<CelestialBody<?, ?>> reg) {
        if (reg != null) {
            for (CelestialBody<?, ?> body : reg) {
                ResourceLocation w = getWorldIdForBody(body);
                if (dimId.equals(w)) {
                    return getIconForBody(body);
                }
            }
        }
        String path = dimId.getPath();
        if ("overworld".equals(path)) return ICON_EARTH;
        if ("moon".equals(path)) return ICON_MOON;
        if ("mars".equals(path)) return ICON_MARS;
        if ("venus".equals(path)) return ICON_VENUS;
        if ("asteroids".equals(path)) return ICON_ASTEROID;
        if (path.startsWith("space_station")) return ICON_STATION;
        return ICON_SOL;
    }

    private @NotNull String getDisplayNameForDimension(@NotNull ResourceLocation dimId, @Nullable Registry<CelestialBody<?, ?>> reg) {
        if (reg != null) {
            for (CelestialBody<?, ?> body : reg) {
                ResourceLocation w = getWorldIdForBody(body);
                if (dimId.equals(w)) {
                    return body.name().getString();
                }
            }
        }
        return SyncLaunchDestinationsPayload.DestinationEntry.shortDimensionLabel(dimId);
    }

    private @NotNull List<SyncLaunchDestinationsPayload.DestinationEntry> allSelectablePads() {
        List<SyncLaunchDestinationsPayload.DestinationEntry> out = new ArrayList<>();
        for (SyncLaunchDestinationsPayload.DestinationEntry entry : cachedDestinations) {
            if (entry.frequency() != this.menu.localFrequency) {
                out.add(entry);
            }
        }
        return out;
    }

    private @NotNull List<SyncLaunchDestinationsPayload.DestinationEntry> padsInDimension(@Nullable ResourceLocation dimId) {
        if (dimId == null) {
            return List.of();
        }
        List<SyncLaunchDestinationsPayload.DestinationEntry> out = new ArrayList<>();
        for (SyncLaunchDestinationsPayload.DestinationEntry entry : this.allSelectablePads()) {
            if (dimId.equals(entry.dimensionId())) {
                out.add(entry);
            }
        }
        return out;
    }

    private @Nullable CelestialBody<?, ?> getParentBody(@NotNull CelestialBody<?, ?> body, @NotNull Registry<CelestialBody<?, ?>> reg) {
        Optional<ResourceKey<Object>> parentOpt = body.parent();
        if (parentOpt.isEmpty()) {
            return null;
        }
        return parentOpt.get().cast(AddonRegistries.CELESTIAL_BODY).map(reg::get).orElse(null);
    }

    private @NotNull List<CelestialBody<?, ?>> getDirectChildren(@NotNull CelestialBody<?, ?> parent, @NotNull Registry<CelestialBody<?, ?>> reg, boolean includeSatellites) {
        List<CelestialBody<?, ?>> out = new ArrayList<>();
        for (CelestialBody<?, ?> body : reg) {
            if (body == parent) {
                continue;
            }
            if (!includeSatellites && body.isSatellite()) {
                continue;
            }
            if (this.getParentBody(body, reg) == parent) {
                out.add(body);
            }
        }
        out.sort(Comparator.comparing((CelestialBody<?, ?> b) -> b.isSatellite() ? 1 : 0)
                .thenComparing(b -> b.name().getString()));
        return out;
    }

    private int countPadsUnderBody(@NotNull CelestialBody<?, ?> root, @NotNull Registry<CelestialBody<?, ?>> reg) {
        int total = 0;
        ResourceLocation ownDim = getWorldIdForBody(root);
        if (ownDim != null) {
            total += this.padsInDimension(ownDim).size();
        }
        for (CelestialBody<?, ?> child : this.getDirectChildren(root, reg, true)) {
            total += this.countPadsUnderBody(child, reg);
        }
        return total;
    }

    private @NotNull Set<ResourceLocation> getUnmappedPadDimensions(@Nullable Registry<CelestialBody<?, ?>> reg) {
        Set<ResourceLocation> mapped = new LinkedHashSet<>();
        if (reg != null) {
            for (CelestialBody<?, ?> body : reg) {
                ResourceLocation w = getWorldIdForBody(body);
                if (w != null) {
                    mapped.add(w);
                }
            }
        }
        Set<ResourceLocation> unmapped = new LinkedHashSet<>();
        for (SyncLaunchDestinationsPayload.DestinationEntry entry : this.allSelectablePads()) {
            if (!mapped.contains(entry.dimensionId())) {
                unmapped.add(entry.dimensionId());
            }
        }
        return unmapped;
    }

    private @NotNull List<PickerRow> buildPickerRows() {
        Registry<CelestialBody<?, ?>> reg = this.getCelestialRegistry();
        List<PickerRow> rows = new ArrayList<>();

        switch (this.pickerStep) {
            case SYSTEM -> {
                if (reg != null) {
                    List<CelestialBody<?, ?>> stars = new ArrayList<>();
                    for (CelestialBody<?, ?> body : reg) {
                        if (body.isStar() || body.parent().isEmpty()) {
                            stars.add(body);
                        }
                    }
                    stars.sort(Comparator.comparingInt((CelestialBody<?, ?> s) -> -this.countPadsUnderBody(s, reg))
                            .thenComparing(s -> s.name().getString()));
                    for (CelestialBody<?, ?> star : stars) {
                        int count = this.countPadsUnderBody(star, reg);
                        rows.add(new PickerRow(
                                star.name().getString(),
                                count == 1 ? "1 plataforma" : (count + " plataformas"),
                                getIconForBody(star),
                                count,
                                true,
                                false,
                                false,
                                false,
                                star,
                                null,
                                null
                        ));
                    }
                }
                Set<ResourceLocation> others = this.getUnmappedPadDimensions(reg);
                if (!others.isEmpty()) {
                    int totalOther = 0;
                    for (ResourceLocation dim : others) {
                        totalOther += this.padsInDimension(dim).size();
                    }
                    rows.add(new PickerRow(
                            "Outras Dimensões",
                            totalOther + " plataformas",
                            ICON_ASTEROID,
                            totalOther,
                            true,
                            false,
                            false,
                            false,
                            null,
                            null,
                            null
                    ));
                }
            }
            case PLANET -> {
                if (this.selectedOtherDimensions) {
                    for (ResourceLocation dim : this.getUnmappedPadDimensions(reg)) {
                        int count = this.padsInDimension(dim).size();
                        String label = SyncLaunchDestinationsPayload.DestinationEntry.shortDimensionLabel(dim);
                        rows.add(new PickerRow(
                                label,
                                count == 1 ? "1 plataforma" : (count + " plataformas"),
                                getIconForDimension(dim, reg),
                                count,
                                true,
                                false,
                                false,
                                false,
                                null,
                                dim,
                                null
                        ));
                    }
                } else if (reg != null && this.selectedSystem != null) {
                    List<CelestialBody<?, ?>> planets = this.getDirectChildren(this.selectedSystem, reg, false);
                    planets.sort(Comparator.comparingInt((CelestialBody<?, ?> p) -> -this.countPadsUnderBody(p, reg))
                            .thenComparing(p -> p.name().getString()));
                    for (CelestialBody<?, ?> planet : planets) {
                        int count = this.countPadsUnderBody(planet, reg);
                        List<CelestialBody<?, ?>> moonsAndStations = this.getDirectChildren(planet, reg, true);
                        boolean hasSub = !moonsAndStations.isEmpty();
                        String sub = (count == 1 ? "1 pad" : (count + " pads"))
                                + (hasSub ? " • " + moonsAndStations.size() + " lua/est." : "");
                        rows.add(new PickerRow(
                                planet.name().getString(),
                                sub,
                                getIconForBody(planet),
                                count,
                                true,
                                false,
                                false,
                                false,
                                planet,
                                getWorldIdForBody(planet),
                                null
                        ));
                    }
                }
            }
            case SUB_BODY -> {
                if (reg != null && this.selectedPlanet != null) {
                    // 1. The planet's own surface (if landable)
                    ResourceLocation planetDim = getWorldIdForBody(this.selectedPlanet);
                    if (planetDim != null) {
                        int surfacePads = this.padsInDimension(planetDim).size();
                        rows.add(new PickerRow(
                                this.selectedPlanet.name().getString() + " (Superfície)",
                                surfacePads == 1 ? "1 plataforma" : (surfacePads + " plataformas"),
                                getIconForBody(this.selectedPlanet),
                                surfacePads,
                                true,
                                false,
                                false,
                                false,
                                this.selectedPlanet,
                                planetDim,
                                null
                        ));
                    }
                    // 2. Moons & Space Stations orbiting this planet
                    for (CelestialBody<?, ?> child : this.getDirectChildren(this.selectedPlanet, reg, true)) {
                        ResourceLocation childDim = getWorldIdForBody(child);
                        int childPads = childDim != null ? this.padsInDimension(childDim).size() : 0;
                        String kind = child.isSatellite() ? "Estação Espacial" : "Lua";
                        rows.add(new PickerRow(
                                child.name().getString(),
                                kind + " • " + (childPads == 1 ? "1 pad" : (childPads + " pads")),
                                getIconForBody(child),
                                childPads,
                                true,
                                true,
                                false,
                                false,
                                child,
                                childDim,
                                null
                        ));
                    }
                }
            }
            case PAD -> {
                List<SyncLaunchDestinationsPayload.DestinationEntry> pads = this.padsInDimension(this.selectedTargetDim);
                for (SyncLaunchDestinationsPayload.DestinationEntry entry : pads) {
                    String padTitle = !entry.name().isBlank() ? entry.name() : ("Plataforma #" + entry.frequency());
                    String sub = (entry.landingPadOnly() ? "Pad de Pouso" : "Hangar VAB") + " • #" + entry.frequency();
                    rows.add(new PickerRow(
                            padTitle,
                            sub,
                            this.selectedTargetIcon,
                            1,
                            false,
                            false,
                            entry.landingPadOnly(),
                            entry.frequency() == this.menu.destinationFrequency,
                            null,
                            entry.dimensionId(),
                            entry
                    ));
                }
            }
        }
        return rows;
    }

    private void stepPickerBack() {
        switch (this.pickerStep) {
            case SYSTEM -> this.closeDestinationPicker();
            case PLANET -> {
                this.pickerStep = PickerStep.SYSTEM;
                this.selectedSystem = null;
                this.selectedOtherDimensions = false;
                this.pickerScroll = 0;
            }
            case SUB_BODY -> {
                this.pickerStep = PickerStep.PLANET;
                this.selectedPlanet = null;
                this.pickerScroll = 0;
            }
            case PAD -> {
                Registry<CelestialBody<?, ?>> reg = this.getCelestialRegistry();
                if (this.selectedPlanet != null && reg != null && !this.getDirectChildren(this.selectedPlanet, reg, true).isEmpty()) {
                    this.pickerStep = PickerStep.SUB_BODY;
                } else {
                    this.pickerStep = PickerStep.PLANET;
                }
                this.selectedTargetDim = null;
                this.pickerScroll = 0;
            }
        }
    }

    private void onPickerRowClicked(@NotNull PickerRow row) {
        Registry<CelestialBody<?, ?>> reg = this.getCelestialRegistry();
        switch (this.pickerStep) {
            case SYSTEM -> {
                if (row.body() != null) {
                    this.selectedSystem = row.body();
                    this.selectedOtherDimensions = false;
                } else {
                    this.selectedSystem = null;
                    this.selectedOtherDimensions = true;
                }
                this.pickerStep = PickerStep.PLANET;
                this.pickerScroll = 0;
            }
            case PLANET -> {
                if (this.selectedOtherDimensions && row.dimensionId() != null) {
                    this.selectedPlanet = null;
                    this.selectedTargetDim = row.dimensionId();
                    this.selectedTargetName = row.title();
                    this.selectedTargetIcon = row.icon();
                    this.pickerStep = PickerStep.PAD;
                    this.pickerScroll = 0;
                } else if (row.body() != null && reg != null) {
                    this.selectedPlanet = row.body();
                    List<CelestialBody<?, ?>> children = this.getDirectChildren(row.body(), reg, true);
                    if (!children.isEmpty()) {
                        this.pickerStep = PickerStep.SUB_BODY;
                    } else {
                        this.selectedTargetDim = row.dimensionId();
                        this.selectedTargetName = row.title();
                        this.selectedTargetIcon = row.icon();
                        this.pickerStep = PickerStep.PAD;
                    }
                    this.pickerScroll = 0;
                }
            }
            case SUB_BODY -> {
                this.selectedTargetDim = row.dimensionId();
                this.selectedTargetName = row.title();
                this.selectedTargetIcon = row.icon();
                this.pickerStep = PickerStep.PAD;
                this.pickerScroll = 0;
            }
            case PAD -> {
                if (row.padEntry() != null) {
                    int freq = row.padEntry().frequency();
                    this.closeDestinationPicker();
                    this.sendUpdate(
                            freq,
                            true,
                            this.menu.autoLaunchEnabled,
                            this.menu.getAutoLaunchMode(),
                            this.menu.customDelaySeconds,
                            this.menu.chunkLoadEnabled,
                            false
                    );
                }
            }
        }
    }

    private @Nullable SyncLaunchDestinationsPayload.DestinationEntry findDestinationEntry(int frequency) {
        for (SyncLaunchDestinationsPayload.DestinationEntry entry : cachedDestinations) {
            if (entry.frequency() == frequency) {
                return entry;
            }
        }
        return null;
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
        return this.menu.rocketPresent
                && !this.menu.rocketLaunching
                && !this.menu.frequencyConflict
                && this.menu.destinationFrequency > LaunchFrequencySavedData.UNSET_FREQUENCY
                && this.menu.destinationFrequency != this.menu.localFrequency;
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

    // =========================================================================
    // INPUT HANDLING
    // =========================================================================

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.pickerOpen) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                this.stepPickerBack();
                return true;
            }
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            if (this.padNameBox != null && this.padNameBox.isFocused()) {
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
        if (keyCode != GLFW.GLFW_KEY_ESCAPE && this.padNameBox != null && this.padNameBox.isFocused()) {
            return this.padNameBox.keyPressed(keyCode, scanCode, modifiers) || true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.pickerOpen) {
            int mx = this.leftPos + MODAL_X;
            int my = this.topPos + MODAL_Y;
            if (mouseIn(mouseX, mouseY, mx, my, MODAL_W, MODAL_H)) {
                int maxScroll = Math.max(0, this.buildPickerRows().size() - MODAL_VISIBLE_ROWS);
                int delta = scrollY > 0 ? -1 : 1;
                this.pickerScroll = Mth.clamp(this.pickerScroll + delta, 0, maxScroll);
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private boolean handlePickerMouseClick(double mouseX, double mouseY, int button) {
        int mx = this.leftPos + MODAL_X;
        int my = this.topPos + MODAL_Y;
        if (!mouseIn(mouseX, mouseY, mx, my, MODAL_W, MODAL_H)) {
            this.closeDestinationPicker();
            return true;
        }
        if (button == 1) {
            this.stepPickerBack();
            return true;
        }
        if (button != 0) {
            return true;
        }

        // Back button (<)
        if (this.pickerStep != PickerStep.SYSTEM && mouseIn(mouseX, mouseY, mx + 4, my + 4, 14, 12)) {
            this.stepPickerBack();
            return true;
        }
        // Close button (X)
        if (mouseIn(mouseX, mouseY, mx + MODAL_W - 16, my + 4, 12, 12)) {
            this.closeDestinationPicker();
            return true;
        }

        List<PickerRow> rows = this.buildPickerRows();
        int maxScroll = Math.max(0, rows.size() - MODAL_VISIBLE_ROWS);
        this.pickerScroll = Mth.clamp(this.pickerScroll, 0, maxScroll);

        // Scroll arrows
        if (mouseIn(mouseX, mouseY, mx + MODAL_W - 15, my + 30, 11, 14)) {
            this.pickerScroll = Math.max(0, this.pickerScroll - 1);
            return true;
        }
        if (mouseIn(mouseX, mouseY, mx + MODAL_W - 15, my + 168, 11, 14)) {
            this.pickerScroll = Math.min(maxScroll, this.pickerScroll + 1);
            return true;
        }

        // Row clicks
        int listX = mx + 5;
        int listY = my + 30;
        int listW = MODAL_W - 23;
        for (int i = 0; i < MODAL_VISIBLE_ROWS; i++) {
            int idx = this.pickerScroll + i;
            if (idx >= rows.size()) {
                break;
            }
            int ry = listY + i * MODAL_ROW_H;
            if (mouseIn(mouseX, mouseY, listX, ry, listW, MODAL_ROW_H - 2)) {
                this.onPickerRowClicked(rows.get(idx));
                return true;
            }
        }
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.pickerOpen) {
            return this.handlePickerMouseClick(mouseX, mouseY, button);
        }

        if (button == 0) {
            int x = this.leftPos;
            int y = this.topPos;

            // OK button (save platform name)
            if (mouseIn(mouseX, mouseY, x + 183, y + 25, 29, 11)) {
                this.clearTextBoxFocus();
                this.sendUpdate(this.menu.autoLaunchEnabled, this.menu.getAutoLaunchMode(), this.menu.customDelaySeconds, this.menu.chunkLoadEnabled, false);
                return true;
            }

            // Main Destination Selector Button (with planet icon + name)
            if (mouseIn(mouseX, mouseY, x + 35, y + 40, 177, 20)) {
                this.openDestinationPicker();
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

    // =========================================================================
    // RENDERING
    // =========================================================================

    private static void drawCelestialIcon(GuiGraphics graphics, ResourceLocation texture, int x, int y, int size) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.blit(texture, x, y, size, size, 0.0F, 0.0F, 1, 1, 1, 1);
        RenderSystem.disableBlend();
    }

    @Override
    protected void renderMachineBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        int x = this.leftPos;
        int y = this.topPos;
        int effMx = this.pickerOpen ? -9999 : mouseX;
        int effMy = this.pickerOpen ? -9999 : mouseY;

        ResearchWorkbenchScreen.drawChassis(graphics, x, y, SCREEN_W, SCREEN_H);
        this.drawHeaderStatusBadge(graphics, x, y);

        // Energy bar frame + Battery slot
        graphics.fill(x + 7, y + 21, x + 25, y + 71, 0xFF0B111A);
        graphics.renderOutline(x + 7, y + 21, 18, 50, 0xFF2E435A);
        ResearchWorkbenchScreen.drawSlot(graphics, x + 7, y + 74, 0xFF2B3D52);

        // Player inventory grid (matches LaunchControllerMenu player inv at 32, 142)
        ResearchWorkbenchScreen.drawPlayerInvGrid(graphics, x + 31, y + 141);

        // =====================================================================
        // CARD 1: PLATFORM NAME & DESTINATION BUTTON WITH PLANET ICON (y+22..72)
        // =====================================================================
        int card1Border = this.menu.frequencyConflict ? 0xFFE84545 : (this.menu.destinationValid ? 0xFF2D6A56 : 0xFF28435C);
        graphics.fill(x + 31, y + 22, x + 216, y + 72, 0xFF0A131E);
        graphics.renderOutline(x + 31, y + 22, 185, 50, card1Border);

        // Row 1: Platform Name + OK
        graphics.drawString(this.font, Component.translatable(Translations.Ui.LANDING_PAD_NAME), x + 35, y + 27, 0xFF9AC2D8, false);
        this.drawAerospaceBtn(graphics, x + 183, y + 25, 29, 11, "OK", effMx, effMy, false, 0xFF15344E, 0xFF38BDF8);

        // Row 2: Main Destination Button with Planet Icon + Pad Name
        int btnX = x + 35;
        int btnY = y + 40;
        int btnW = 177;
        int btnH = 20;
        boolean destHov = mouseIn(effMx, effMy, btnX, btnY, btnW, btnH);
        SyncLaunchDestinationsPayload.DestinationEntry destEntry = this.menu.destinationFrequency > 0
                ? this.findDestinationEntry(this.menu.destinationFrequency)
                : null;
        Registry<CelestialBody<?, ?>> reg = this.getCelestialRegistry();

        int btnFill = destEntry != null ? (destHov ? 0xFF164336 : 0xFF0E2F26) : (destHov ? 0xFF17314A : 0xFF102030);
        int btnBorder = destHov ? 0xFF7BE8FF : (destEntry != null ? 0xFF34D399 : 0xFF2B4662);
        graphics.fill(btnX, btnY, btnX + btnW, btnY + btnH, btnFill);
        graphics.renderOutline(btnX, btnY, btnW, btnH, btnBorder);

        ResourceLocation destIcon = destEntry != null ? getIconForDimension(destEntry.dimensionId(), reg) : ICON_SOL;
        drawCelestialIcon(graphics, destIcon, btnX + 3, btnY + 3, 14);

        if (destEntry != null) {
            String padLabel = !destEntry.name().isBlank() ? destEntry.name() : ("Pad #" + destEntry.frequency());
            String worldName = this.getDisplayNameForDimension(destEntry.dimensionId(), reg);
            String sub = worldName + " • " + (destEntry.landingPadOnly() ? "Pouso" : "Hangar VAB");
            graphics.drawString(this.font, this.font.plainSubstrByWidth(padLabel, btnW - 34), btnX + 21, btnY + 2, 0xFFEAF6FF, false);
            graphics.drawString(this.font, this.font.plainSubstrByWidth(sub, btnW - 34), btnX + 21, btnY + 11, 0xFF68F5B2, false);
        } else {
            graphics.drawString(this.font, "Selecionar Destino...", btnX + 21, btnY + 2, 0xFFEAF6FF, false);
            int totalPads = this.allSelectablePads().size();
            String sub = totalPads == 0 ? "Nenhum outro pad registrado" : (totalPads + " plataforma(s) disponível(is)");
            graphics.drawString(this.font, this.font.plainSubstrByWidth(sub, btnW - 34), btnX + 21, btnY + 11, 0xFF94A3B8, false);
        }
        graphics.drawString(this.font, ">", btnX + btnW - 9, btnY + 6, 0xFF7BE8FF, false);

        // Row 3: Compact Rocket Telemetry
        String rocketStat;
        int rocketStatColor;
        if (this.menu.rocketLaunching) {
            rocketStat = "LANÇANDO...";
            rocketStatColor = 0xFF38BDF8;
        } else if (this.menu.rocketPresent) {
            rocketStat = "Comb: " + this.menu.rocketFuelPercent + "%  Carga: " + this.menu.rocketCargoOccupied + "/" + this.menu.rocketCargoCapacity;
            rocketStatColor = 0xFF7BE8FF;
        } else if (this.menu.padLinked) {
            rocketStat = "Pad pronto — aguardando foguete";
            rocketStatColor = 0xFFFBBF24;
        } else {
            rocketStat = "Encoste num Hangar ou Pad de Pouso";
            rocketStatColor = 0xFFCC6666;
        }
        graphics.drawString(this.font, this.font.plainSubstrByWidth(rocketStat, 176), x + 36, y + 62, rocketStatColor, false);

        // =====================================================================
        // CARD 2: TRIGGER MODE, QUICK TIMERS & COMPACT PROGRESS BAR (y+75..113)
        // =====================================================================
        AutoLaunchMode mode = this.menu.getAutoLaunchMode();
        graphics.fill(x + 31, y + CARD2_Y, x + 216, y + CARD2_Y + 38, 0xFF0A131E);
        graphics.renderOutline(x + 31, y + CARD2_Y, 185, 38, mode.isTimed() ? 0xFF2E5D7E : 0xFF28435C);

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

        // Sleek 3px countdown progress bar along bottom edge of Card 2
        int barX = x + 35;
        int barY = y + CARD2_Y + 33;
        int barW = 177;
        graphics.fill(barX, barY, barX + barW, barY + 3, 0xFF060C14);
        if (mode.isTimed() && this.menu.effectiveDelayTicks > 0 && this.menu.rocketPresent) {
            float progress = Mth.clamp((float) this.menu.dockedTicks / (float) this.menu.effectiveDelayTicks, 0.0F, 1.0F);
            int fillW = Math.round(barW * progress);
            if (fillW > 0) {
                graphics.fill(barX, barY, barX + fillW, barY + 3, this.menu.autoLaunchEnabled ? 0xFF10B981 : 0xFF38BDF8);
            }
        }

        // =====================================================================
        // CARD 3: SYSTEM TOGGLES & MANUAL LAUNCH COMMAND (y+117..134)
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

        if (!this.pickerOpen) {
            this.renderControlTooltips(mouseX, mouseY);
        }
    }

    @Override
    protected void renderForeground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.renderForeground(graphics, mouseX, mouseY, delta);
        if (this.pickerOpen) {
            graphics.pose().pushPose();
            graphics.pose().translate(0.0F, 0.0F, 350.0F);
            this.renderHierarchicalPickerModal(graphics, mouseX, mouseY);
            graphics.pose().popPose();
        }
    }

    @Override
    protected void renderTooltip(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        if (this.pickerOpen) {
            return;
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }

    private void renderHierarchicalPickerModal(GuiGraphics graphics, int mouseX, int mouseY) {
        int mx = this.leftPos + MODAL_X;
        int my = this.topPos + MODAL_Y;

        // Scrim + sleek aerospace modal chassis
        graphics.fill(mx - 3, my - 3, mx + MODAL_W + 3, my + MODAL_H + 3, 0xBB02060B);
        graphics.fill(mx, my, mx + MODAL_W, my + MODAL_H, 0xFC08111B);
        graphics.renderOutline(mx, my, MODAL_W, MODAL_H, 0xFF38BDF8);

        // Header bar with Back (<), Step Title / Breadcrumb, Close (X)
        graphics.fill(mx + 1, my + 1, mx + MODAL_W - 1, my + 18, 0xFF102438);
        int titleX = mx + 6;
        if (this.pickerStep != PickerStep.SYSTEM) {
            this.drawAerospaceBtn(graphics, mx + 4, my + 4, 14, 12, "<", mouseX, mouseY, true, 0xFF16354E, 0xFF38BDF8);
            titleX = mx + 22;
        }
        String headerTitle = switch (this.pickerStep) {
            case SYSTEM -> "1. Escolha o Sistema";
            case PLANET -> (this.selectedSystem != null ? this.selectedSystem.name().getString() : "Outras") + " > Planeta";
            case SUB_BODY -> (this.selectedPlanet != null ? this.selectedPlanet.name().getString() : "Planeta") + " > Astro / Lua";
            case PAD -> this.selectedTargetName + " > Plataforma";
        };
        graphics.drawString(this.font, this.font.plainSubstrByWidth(headerTitle, MODAL_W - (titleX - mx) - 20), titleX, my + 6, 0xFFEAF6FF, false);
        this.drawAerospaceBtn(graphics, mx + MODAL_W - 16, my + 4, 12, 12, "X", mouseX, mouseY, true, 0xFF4C1D1D, 0xFFF87171);

        // Step indicator strip
        String stepHint = switch (this.pickerStep) {
            case SYSTEM -> "Sistema Estelar  >  Planeta  >  Lua/Estação  >  Pad";
            case PLANET -> "Selecione o planeta de destino";
            case SUB_BODY -> "Superfície do planeta, lua ou estação orbital";
            case PAD -> "Clique na plataforma para definir como destino";
        };
        graphics.drawString(this.font, this.font.plainSubstrByWidth(stepHint, MODAL_W - 10), mx + 5, my + 20, 0xFF7FA6C4, false);

        List<PickerRow> rows = this.buildPickerRows();
        int maxScroll = Math.max(0, rows.size() - MODAL_VISIBLE_ROWS);
        this.pickerScroll = Mth.clamp(this.pickerScroll, 0, maxScroll);

        // Scroll track + buttons
        this.drawAerospaceBtn(graphics, mx + MODAL_W - 15, my + 30, 11, 14, "^", mouseX, mouseY, this.pickerScroll > 0, 0xFF112334, 0xFF38BDF8);
        graphics.fill(mx + MODAL_W - 12, my + 46, mx + MODAL_W - 7, my + 166, 0xFF0F1D2B);
        if (maxScroll > 0) {
            int trackH = 120;
            int thumbH = Math.max(16, trackH * MODAL_VISIBLE_ROWS / Math.max(1, rows.size()));
            int thumbY = my + 46 + Math.round((float) (trackH - thumbH) * ((float) this.pickerScroll / (float) maxScroll));
            graphics.fill(mx + MODAL_W - 13, thumbY, mx + MODAL_W - 6, thumbY + thumbH, 0xFF38BDF8);
        }
        this.drawAerospaceBtn(graphics, mx + MODAL_W - 15, my + 168, 11, 14, "v", mouseX, mouseY, this.pickerScroll < maxScroll, 0xFF112334, 0xFF38BDF8);

        int listX = mx + 5;
        int listY = my + 30;
        int listW = MODAL_W - 23;

        if (rows.isEmpty()) {
            String emptyMsg = this.pickerStep == PickerStep.PAD
                    ? "Nenhuma plataforma registrada aqui"
                    : "Nenhum astro encontrado";
            graphics.drawString(this.font, this.font.plainSubstrByWidth(emptyMsg, listW - 6), listX + 4, listY + 56, 0xFF94A3B8, false);
            graphics.drawString(this.font, "Coloque um Launch Controller no pad!", listX + 4, listY + 70, 0xFF64748B, false);
        } else {
            for (int i = 0; i < MODAL_VISIBLE_ROWS; i++) {
                int idx = this.pickerScroll + i;
                if (idx >= rows.size()) {
                    break;
                }
                PickerRow row = rows.get(idx);
                int ry = listY + i * MODAL_ROW_H;
                boolean hov = mouseIn(mouseX, mouseY, listX, ry, listW, MODAL_ROW_H - 2);
                int bg = row.isSelected() ? 0xFF12362B : (hov ? 0xFF152E47 : 0xFF0C1724);
                int bd = row.isSelected() ? 0xFF34D399 : (hov ? 0xFF7BE8FF : (row.padCount() > 0 ? 0xFF285549 : 0xFF1E3044));
                graphics.fill(listX, ry, listX + listW, ry + MODAL_ROW_H - 2, bg);
                graphics.renderOutline(listX, ry, listW, MODAL_ROW_H - 2, bd);

                int contentX = listX + 4;
                if (row.isSubEntry()) {
                    graphics.drawString(this.font, "└", contentX, ry + 6, 0xFF47637E, false);
                    contentX += 8;
                }

                // Real Celestial Body Icon (14x14)
                drawCelestialIcon(graphics, row.icon(), contentX, ry + 3, 14);
                int textX = contentX + 18;

                // Right-side badge or arrow
                int rightLimit = listX + listW - 4;
                if (this.pickerStep == PickerStep.PAD) {
                    String badge = row.isLandingPadOnly() ? "POUSO" : "VAB";
                    int bBg = row.isLandingPadOnly() ? 0xFF134E3A : 0xFF11354D;
                    int bFg = row.isLandingPadOnly() ? 0xFF68F5B2 : 0xFF7BE8FF;
                    int bw = this.font.width(badge) + 6;
                    int bx = rightLimit - bw;
                    graphics.fill(bx, ry + 5, bx + bw, ry + 15, bBg);
                    graphics.drawString(this.font, badge, bx + 3, ry + 6, bFg, false);
                    rightLimit = bx - 4;
                } else {
                    String countBadge = String.valueOf(row.padCount());
                    int bw = this.font.width(countBadge) + 6;
                    int bx = rightLimit - bw - 8;
                    int bBg = row.padCount() > 0 ? 0xFF134E3A : 0xFF16202C;
                    int bFg = row.padCount() > 0 ? 0xFF68F5B2 : 0xFF64748B;
                    graphics.fill(bx, ry + 5, bx + bw, ry + 15, bBg);
                    graphics.drawString(this.font, countBadge, bx + 3, ry + 6, bFg, false);
                    graphics.drawString(this.font, ">", rightLimit - 5, ry + 6, 0xFF7BE8FF, false);
                    rightLimit = bx - 4;
                }

                int maxTextW = Math.max(24, rightLimit - textX);
                graphics.drawString(this.font, this.font.plainSubstrByWidth(row.title(), maxTextW), textX, ry + 2, 0xFFEAF6FF, false);
                graphics.drawString(this.font, this.font.plainSubstrByWidth(row.subtitle(), maxTextW), textX, ry + 11, row.padCount() > 0 ? 0xFF93C5FD : 0xFF64748B, false);
            }
        }

        // Footer bar
        graphics.drawString(this.font, "Clique direito / ESC: voltar • Scroll: rolar", mx + 5, my + MODAL_H - 11, 0xFF64748B, false);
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
        if (mouseIn(mouseX, mouseY, x + 35, y + 40, 177, 20)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Selecionar Destino").withStyle(ChatFormatting.GREEN).getVisualOrderText(),
                    Component.literal("Sistema > Planeta > Lua/Estação > Plataforma").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (mouseIn(mouseX, mouseY, x + 35, y + 25, 145, 11)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Nome desta Plataforma").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Aparece automaticamente na lista dos outros Launch Controllers").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (mouseIn(mouseX, mouseY, x + 147, y + CARD2_Y + 19, 18, 12) || mouseIn(mouseX, mouseY, x + 197, y + CARD2_Y + 19, 15, 12)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Ajuste de Tempo").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Clique: +/-10s | Shift+Clique: +/-60s (1s..1h)").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (mouseIn(mouseX, mouseY, x + 96, y + CARD3_Y + 2, 62, 13)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Chunkloader (3x3 chunks)").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Mantém o pad e foguetes carregados (+40 gJ/t)").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        }
    }
}
