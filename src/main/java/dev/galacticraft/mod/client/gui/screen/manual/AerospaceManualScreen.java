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

package dev.galacticraft.mod.client.gui.screen.manual;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.galacticraft.api.component.DataPadFlightOpsData;
import dev.galacticraft.api.component.GCDataComponents;
import dev.galacticraft.api.rocket.part.data.RocketMaterialProfile;
import dev.galacticraft.mod.attachments.ManualReaderAttachment;
import dev.galacticraft.mod.client.GCKeyBinds;
import dev.galacticraft.mod.client.gui.theme.GCGuiAnimator;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.platform.FlightOpsService;
import dev.galacticraft.mod.content.item.AerospaceManualItem;
import dev.galacticraft.mod.content.item.DataPadAntennaItem;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.content.rocket.part.RocketMaterialRegistry;
import dev.galacticraft.mod.content.rocket.physics.PlanetaryEnvironment;
import dev.galacticraft.mod.manual.ManualCatalog;
import dev.galacticraft.mod.manual.ManualEntry;
import dev.galacticraft.mod.manual.ManualManager;
import dev.galacticraft.mod.manual.ManualPage;
import dev.galacticraft.mod.manual.ManualProgressionCatalog;
import dev.galacticraft.mod.manual.ManualTab;
import dev.galacticraft.mod.manual.PlanetarySurveyPrecision;
import dev.galacticraft.mod.network.c2s.FlightOpsActionPayload;
import dev.galacticraft.mod.network.c2s.UpdateManualStatePayload;
import dev.galacticraft.mod.network.s2c.FlightOpsSnapshotPayload;
import dev.galacticraft.mod.research.ClientResearchCache;
import dev.galacticraft.mod.research.ResearchCatalog;
import dev.galacticraft.mod.research.ResearchNode;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.text.Normalizer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Aerospace Pad OS — Minecraft Aerospace Datapad Screen ({@code AEROSPACE_MANUAL}):
 * <ul>
 *   <li><b>Home:</b> 8 real-image space wallpapers (or custom player camera photos), 2 beveled
 *       progress/planet widgets, 3x2 beveled app launcher, Hotbar-style dock, and Spotlight search.</li>
 *   <li><b>Progression:</b> Interactive Solar System map with 8 shaded 3D voxel planet cubes +
 *       animated player ship + slide-out side drawer with 60 branching Tech Tree missions.</li>
 *   <li><b>Atlas:</b> Shaded 3D voxel planet grid (known / {@code AQUI} / {@code ?}) + interactive
 *       top-down isometric 3D planet inspector and Ore Stratigraphy charts.</li>
 *   <li><b>Workshop 3D:</b> Ponder-style 3D multiblock viewer, live 3x3 crafting recipes &amp; flows.</li>
 *   <li><b>AstroCam (Photos):</b> Real fullscreen optical viewfinder camera + expedition gallery +
 *       set-as-wallpaper integration.</li>
 *   <li><b>Research:</b> Exact 1:1 {@link ResearchTerminalViewWidget} (360-deg 55-hex constellation,
 *       Science Archives, and Atlas &amp; CommNet).</li>
 *   <li><b>Settings:</b> Persisted client themes, accents, HUD toggles, and device telemetry.</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
@SuppressWarnings("UnstableApiUsage")
public class AerospaceManualScreen extends Screen {
    public enum TabletApp {
        HOME,
        PROGRESSION,
        ATLAS,
        PLANET_INSPECTOR,
        MACHINES,
        WORKSHOP,
        FLIGHT_OPS,
        CAMERA,
        RESEARCH,
        SETTINGS
    }

    private record ClickZone(int x, int y, int w, int h, @NotNull Runnable action) {
        boolean contains(double mx, double my) {
            return mx >= this.x && mx < this.x + this.w && my >= this.y && my < this.y + this.h;
        }
    }

    private record SpotlightHit(
            @NotNull String tag,
            int tagColor,
            @NotNull String title,
            @NotNull String subtitle,
            @NotNull String normalizedHaystack,
            @NotNull Runnable onSelect
    ) {
    }

    private static final Pattern DIACRITICS = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");

    // Preserved static session APIs (mirrored onto the 3D handheld tablet item renderer!)
    private static ManualTab sessionTab = ManualTab.MISSION;
    private static @Nullable ResourceLocation sessionEntryId = ManualCatalog.ENTRY_MISSION_OVERVIEW;
    private static String lastFlightSummary = "Terra -> Lua | Ready";

    public static @NotNull ManualTab getSessionTab() {
        return sessionTab;
    }

    public static @Nullable ManualEntry getSessionEntry() {
        ManualEntry entry = ManualManager.INSTANCE.get(sessionEntryId);
        if (entry != null) {
            return entry;
        }
        List<ManualEntry> entries = ManualManager.INSTANCE.entriesForTab(sessionTab);
        return entries.isEmpty() ? null : entries.getFirst();
    }

    public static int getCurrentEra() {
        int maxEra = 1;
        for (ResourceLocation id : ClientResearchCache.unlockedNodes()) {
            ResearchNode node = ResearchCatalog.get(id);
            if (node != null) {
                maxEra = Math.max(maxEra, node.era());
            }
        }
        return maxEra;
    }

    public static @NotNull String getLastFlightSummary() {
        return lastFlightSummary;
    }

    public static void updateLastFlightSummary(@NotNull String summary) {
        lastFlightSummary = summary;
    }

    public static @NotNull AerospaceManualScreen openCameraResult(@Nullable String capturedPhotoId) {
        AerospaceManualScreen screen = new AerospaceManualScreen((ResourceLocation) null);
        screen.activeApp = TabletApp.CAMERA;
        screen.cameraGalleryMode = capturedPhotoId != null;
        screen.selectedPhotoId = capturedPhotoId;
        screen.camFilter = AstroCamController.currentFilter();
        screen.camGrid = AstroCamController.isGridEnabled();
        screen.camStamp = AstroCamController.isStampEnabled();
        screen.camSelfie = AstroCamController.isSelfieEnabled();
        return screen;
    }

    // Navigation & layout state
    private final @Nullable ResourceLocation initialEntryId;
    private TabletApp activeApp = TabletApp.HOME;
    private final Deque<TabletApp> navHistory = new ArrayDeque<>();
    private int lastResearchRevision = -1;
    private float animSeconds = 0.0F;

    // Frame geometry
    private int frameX, frameY, frameW, frameH;
    private int dispX, dispY, dispW, dispH;
    private int bodyX, bodyY, bodyW, bodyH;
    private int dockY;

    // Click zones: separated so TopBar/Dock ALWAYS win before viewport clicks!
    private final List<ClickZone> chromeZones = new ArrayList<>();
    private final List<ClickZone> contentZones = new ArrayList<>();
    private @Nullable List<FormattedCharSequence> pendingTooltip = null;

    // Progression (Solar System Map + Slide-Out Mission Tech Tree Drawer)
    private int solarSelectedStageIdx = 0;
    private boolean solarDrawerOpen = false;
    private String selectedMissionId = "t1";
    private float missionDetailScroll = 0.0F;
    private final Map<String, MissionStatus> frameStatusCache = new HashMap<>();

    // Atlas & 3D Planet Inspector
    private @Nullable ResourceLocation selectedAtlasEntryId = ManualCatalog.ENTRY_ATLAS_MOON;
    private float atlasGridScroll = 0.0F;
    private float planetInspectorYawOffset = 0.0F;
    private boolean draggingPlanetCube = false;
    private double planetDragLastX = 0.0;
    private float planetRightScroll = 0.0F;
    private final Map<ResourceLocation, OreStratigraphyChartWidget> stratWidgets = new HashMap<>();

    // Dedicated Machines & Multiblocks App (ManualTab.MACHINES)
    private @Nullable ResourceLocation selectedMachinesEntryId = ManualCatalog.ENTRY_MULTIBLOCK_INDUSTRIAL_ARC_FURNACE;
    private int machinesFilter = 0; // 0=All, 1=Industrial Holo, 2=3D Multiblocks, 3=Chains/Machines
    private float machinesListScroll = 0.0F;
    private float machinesDetailScroll = 0.0F;

    // Workshop 3D
    private @Nullable ResourceLocation selectedWorkshopEntryId = ManualCatalog.ENTRY_MULTIBLOCK_LAUNCH_PAD;
    private int workshopFilter = 0; // 0=All, 1=3D Multiblocks, 2=Machines/Flows, 3=Materials
    private float workshopListScroll = 0.0F;
    private float workshopDetailScroll = 0.0F;
    private final Map<ResourceLocation, Multiblock3DRendererWidget> multiblockWidgets = new HashMap<>();
    private final FlightViabilityCalculatorWidget flightCalc = new FlightViabilityCalculatorWidget();

    // AstroCam (Camera & Gallery)
    private boolean cameraGalleryMode = false;
    private TabletPhotoAlbumManager.OpticalFilter camFilter = TabletPhotoAlbumManager.OpticalFilter.NORMAL;
    private boolean camGrid = true;
    private boolean camStamp = true;
    private boolean camSelfie = false;
    private String galleryFilter = "ALL";
    private @Nullable String selectedPhotoId = null;
    private float galleryScroll = 0.0F;

    // Research (Exact 1:1 AerospaceRdTerminalScreen replica)
    private final ResearchTerminalViewWidget researchWidget = new ResearchTerminalViewWidget();

    // Settings
    private int settingsSubTab = 0; // 0=Appearance, 1=HUD & Controls, 2=About, 3=Antenna & Flight Ops

    // Flight Ops
    private int flightOpsSelectedIdx = 0;
    private float flightOpsListScroll = 0.0F;

    // Spotlight Search Overlay (Ctrl+F, accent-insensitive!)
    private boolean spotlightOpen = false;
    private @Nullable EditBox spotlightBox;
    private int spotlightSelectedIdx = 0;
    private List<SpotlightHit> spotlightResults = List.of();

    public AerospaceManualScreen() {
        this(null);
    }

    public AerospaceManualScreen(@Nullable ResourceLocation initialEntryId) {
        super(Component.translatable("manual.galacticraft.title"));
        this.initialEntryId = initialEntryId;
    }

    @Override
    protected void init() {
        super.init();
        TabletPreferences.ensureLoaded();
        TabletPhotoAlbumManager.ensureLoaded();
        AerospaceTabletAnimator.beginOpen();

        computeLayout();

        // Spotlight search EditBox (toggles BOTH visible & active!)
        int boxW = Math.min(260, this.dispW - 40);
        int boxX = this.dispX + (this.dispW - boxW) / 2;
        int boxY = this.dispY + 30;
        this.spotlightBox = new EditBox(this.font, boxX + 6, boxY + 6, boxW - 28, 14, Component.translatable("manual.galacticraft.search.placeholder"));
        this.spotlightBox.setBordered(false);
        this.spotlightBox.setMaxLength(64);
        this.spotlightBox.setResponder(q -> {
            this.spotlightSelectedIdx = 0;
            rebuildSpotlightResults(q);
        });
        this.spotlightBox.setVisible(this.spotlightOpen);
        this.spotlightBox.active = this.spotlightOpen;
        this.addRenderableWidget(this.spotlightBox);

        // Apply deep-link if opened via [G] tooltip or toast!
        if (this.initialEntryId != null && this.navHistory.isEmpty() && this.activeApp == TabletApp.HOME) {
            openManualEntry(this.initialEntryId);
        }

        // Default progression focus to current frontier planet
        this.solarSelectedStageIdx = computeFrontierStageIndex();
        ManualProgressionCatalog.PlanetStage stage = ManualProgressionCatalog.stages().get(this.solarSelectedStageIdx);
        this.selectedMissionId = pickDefaultMissionForStage(stage);
        this.lastResearchRevision = ClientResearchCache.revision();
    }

    private void computeLayout() {
        boolean compact = TabletPreferences.compactLayout() || this.width < 420 || this.height < 250;
        int marginX = compact ? 6 : 16;
        int marginY = compact ? 6 : 12;
        this.frameW = Mth.clamp(this.width - marginX * 2, 306, compact ? 420 : 560);
        this.frameH = Mth.clamp(this.height - marginY * 2, 168, compact ? 256 : 338);
        this.frameX = (this.width - this.frameW) / 2;
        this.frameY = (this.height - this.frameH) / 2;

        int bezelX = compact ? 8 : 10;
        int bezelTop = compact ? 8 : 10;
        int bezelBot = compact ? 7 : 9;
        this.dispX = this.frameX + bezelX;
        this.dispY = this.frameY + bezelTop;
        this.dispW = this.frameW - bezelX * 2;
        this.dispH = this.frameH - bezelTop - bezelBot;

        int statusH = 15;
        int dockH = 30;
        this.bodyX = this.dispX + 6;
        this.bodyY = this.dispY + statusH + 2;
        this.bodyW = this.dispW - 12;
        this.bodyH = Math.max(80, this.dispH - statusH - dockH - 4);
        this.dockY = this.dispY + this.dispH - dockH + 2;

        if (this.spotlightBox != null) {
            int boxW = Math.min(260, this.dispW - 40);
            int boxX = this.dispX + (this.dispW - boxW) / 2;
            int boxY = this.dispY + 30;
            this.spotlightBox.setX(boxX + 6);
            this.spotlightBox.setY(boxY + 6);
            this.spotlightBox.setWidth(boxW - 28);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Override default MC 1.21.1 renderBlurredBackground() so the tablet glass renders 100% razor-sharp!
    }

    @Override
    public void tick() {
        super.tick();
        if (this.activeApp == TabletApp.FLIGHT_OPS) {
            ClientFlightOpsState.tickAutoRefresh();
        }
        int rev = ClientResearchCache.revision();
        if (rev != this.lastResearchRevision) {
            this.lastResearchRevision = rev;
            this.stratWidgets.clear();
            if (this.spotlightOpen && this.spotlightBox != null) {
                rebuildSpotlightResults(this.spotlightBox.getValue());
            }
        }
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.chromeZones.clear();
        this.contentZones.clear();
        this.frameStatusCache.clear();
        this.pendingTooltip = null;
        this.researchWidget.resetBounds();
        this.flightCalc.resetBounds();
        for (Multiblock3DRendererWidget mb : this.multiblockWidgets.values()) {
            mb.resetBounds();
        }

        Minecraft mc = this.minecraft;
        this.animSeconds = GCGuiAnimator.getCalmSeconds(mc != null ? mc.level : null, partialTick);
        int accent = TabletPreferences.accentColor();

        float revealAlpha = AerospaceTabletAnimator.screenRevealAlpha();
        if (revealAlpha <= 0.02F) {
            return;
        }

        // Darkened world backdrop fading in smoothly as the 3D handheld tablet locks into eye level
        int backdropAlpha = Math.round(0x99 * revealAlpha);
        g.fill(0, 0, this.width, this.height, (backdropAlpha << 24) | 0x040812);

        float zoom = AerospaceTabletAnimator.screenZoomScale();
        boolean scaled = zoom < 0.999F;
        if (scaled) {
            g.pose().pushPose();
            float cx = this.width * 0.5F;
            float cy = this.height * 0.5F;
            g.pose().translate(cx, cy, 0.0F);
            g.pose().scale(zoom, zoom, 1.0F);
            g.pose().translate(-cx, -cy, 0.0F);
        }

        // 1. Physical Minecraft Aerospace Datapad Chassis
        ManualTabletTheme.drawDatapadChassis(g, this.frameX, this.frameY, this.frameW, this.frameH, accent, this.animSeconds);

        // 2. Display Wallpaper (8 real space PNGs OR custom player AstroCam photo!)
        ResourceLocation customPhotoTex = TabletPhotoAlbumManager.activeCustomWallpaperTexture();
        ManualTabletTheme.drawWallpaperBackdrop(g, this.dispX, this.dispY, this.dispW, this.dispH, customPhotoTex, accent, this.animSeconds);

        // 3. Status Bar (Time, Current Planet, Era/SP, Signal, Battery)
        renderStatusBar(g, accent);

        // 4. Active App Body
        if (this.activeApp == TabletApp.HOME) {
            renderHomeScreen(g, mouseX, mouseY, accent);
        } else {
            renderAppWindowShell(g, mouseX, mouseY, accent);
        }

        // 5. Floating Hotbar-Style Aerospace Dock
        renderHotbarDock(g, mouseX, mouseY, accent);

        // 6. Spotlight Search Modal (Ctrl+F) on top of everything
        if (this.spotlightOpen) {
            renderSpotlightModal(g, mouseX, mouseY, accent);
        }

        super.render(g, mouseX, mouseY, partialTick);

        if (scaled) {
            g.pose().popPose();
        }

        if (this.pendingTooltip != null && !this.pendingTooltip.isEmpty()) {
            g.renderTooltip(this.font, this.pendingTooltip, mouseX, mouseY);
        }
    }

    private void renderStatusBar(GuiGraphics g, int accent) {
        Minecraft mc = this.minecraft;
        g.fillGradient(this.dispX, this.dispY, this.dispX + this.dispW, this.dispY + 15, 0xA8040812, 0x20040812);

        long dayTime = (mc != null && mc.level != null) ? mc.level.getDayTime() : 6000L;
        int hour = (int) (((dayTime / 1000L) + 6) % 24);
        int min = (int) (((dayTime % 1000L) * 60) / 1000);
        long sol = (dayTime / 24000L) + 1L;
        PlanetaryEnvironment env = (mc != null && mc.level != null) ? PlanetaryEnvironment.fromLevel(mc.level) : PlanetaryEnvironment.EARTH;
        String bodyLabel = localizedBodyName(env);

        String leftTxt = String.format(Locale.ROOT, "%02d:%02d  Sol %d • %s (%.2fg)", hour, min, sol, bodyLabel, env.gravityG());
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(leftTxt), this.dispX + 7, this.dispY + 4, 0xFFE2E8F0, 0.72F, 0, this.dispW / 2 + 20);

        String eraPill = "ERA " + getCurrentEra() + " • " + ClientResearchCache.sciencePoints() + " SP";
        int pillW = Math.round(this.font.width(eraPill) * 0.70F) + 10;
        int pillX = this.dispX + this.dispW - pillW - 28;
        g.fill(pillX, this.dispY + 3, pillX + pillW, this.dispY + 12, 0xCC0C1422);
        GCGuiTheme.drawOutline(g, pillX, this.dispY + 3, pillW, 9, ManualTabletTheme.withAlpha(accent, 0x88));
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(eraPill), pillX + pillW / 2, this.dispY + 5, accent, 0.70F, 1, pillW - 4);

        // Battery glyph right
        int batX = this.dispX + this.dispW - 22;
        GCGuiTheme.drawOutline(g, batX, this.dispY + 4, 15, 7, 0xCCCBD5E1);
        g.fill(batX + 2, this.dispY + 6, batX + 12, this.dispY + 9, GCGuiTheme.EMERALD);
        g.fill(batX + 15, this.dispY + 6, batX + 17, this.dispY + 9, 0xCCCBD5E1);
    }

    // =========================================================================
    // HOME SCREEN (2 BEVELED WIDGETS + 3x2 BEVELED 64x64 APP ICONS)
    // =========================================================================
    private void renderHomeScreen(GuiGraphics g, int mouseX, int mouseY, int accent) {
        int leftW = Math.round(this.bodyW * 0.47F);
        int rightX = this.bodyX + leftW + 10;
        int rightW = this.bodyW - leftW - 10;

        // Widget 1: Space Program Progression
        int w1H = Math.round(this.bodyH * 0.59F);
        boolean w1Hov = inRect(mouseX, mouseY, this.bodyX, this.bodyY + 2, leftW, w1H);
        ManualTabletTheme.drawBevelPane(g, this.bodyX, this.bodyY + 2, leftW, w1H, 0xC40B121E, w1Hov ? accent : 0x667DA5D2);
        int frontierIdx = computeFrontierStageIndex();
        ManualProgressionCatalog.PlanetStage stage = ManualProgressionCatalog.stages().get(frontierIdx);
        int totalDone = countCompletedMissionsTotal();
        int totalAll = ManualProgressionCatalog.totalMissionCount();
        int pct = totalAll > 0 ? Math.round((totalDone * 100.0F) / totalAll) : 0;

        GCGuiTheme.drawScaledText(g, this.font, Component.literal(stage.code() + " • " + stage.label()), this.bodyX + 8, this.bodyY + 8, accent, 0.72F, 0, leftW - 44);
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(stage.twist()), this.bodyX + 8, this.bodyY + 17, 0xFFFFFFFF, 0.78F, 0, leftW - 40);
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(pct + "%"), this.bodyX + leftW - 8, this.bodyY + 10, GCGuiTheme.EMERALD, 0.76F, 2, 32);

        // Mini orbit rail (all 8 Solar System stages!)
        int railY = this.bodyY + 32;
        g.fill(this.bodyX + 12, railY + 3, this.bodyX + leftW - 12, railY + 5, 0x33FFFFFF);
        int dots = ManualProgressionCatalog.stages().size();
        int stepX = Math.max(10, (leftW - 28) / Math.max(1, dots - 1));
        for (int i = 0; i < dots; i++) {
            int dx = this.bodyX + 14 + i * stepX;
            boolean done = isStageComplete(i);
            boolean now = i == frontierIdx;
            int col = done ? GCGuiTheme.EMERALD : (now ? accent : 0xFF334155);
            g.fill(dx - 3, railY, dx + 4, railY + 7, now ? col : 0xFF0E1726);
            GCGuiTheme.drawOutline(g, dx - 3, railY, 7, 7, col);
        }

        // Dynamic concrete mission rows inside widget (fills cleanly with no awkward blank gap)
        int my = this.bodyY + 46;
        int maxRows = Math.max(2, (w1H - 58) / 16);
        List<ManualProgressionCatalog.MissionNode> preview = collectPreviewMissions(stage, Math.min(5, maxRows));
        for (ManualProgressionCatalog.MissionNode nd : preview) {
            if (my + 15 > this.bodyY + w1H - 12) {
                break;
            }
            MissionStatus st = evaluateMissionStatus(nd);
            boolean rowHov = inRect(mouseX, mouseY, this.bodyX + 7, my, leftW - 14, 14);
            int bg = st == MissionStatus.AVAILABLE ? ManualTabletTheme.withAlpha(accent, rowHov ? 0x48 : 0x2E) : (rowHov ? 0x44FFFFFF : 0x66060B14);
            g.fill(this.bodyX + 7, my, this.bodyX + leftW - 7, my + 14, bg);
            GCGuiTheme.drawOutline(g, this.bodyX + 7, my, leftW - 14, 14, st == MissionStatus.AVAILABLE ? accent : 0x33FFFFFF);
            String sym = st == MissionStatus.DONE ? "✔" : (st == MissionStatus.AVAILABLE ? "▶" : "·");
            int sCol = st == MissionStatus.DONE ? GCGuiTheme.EMERALD : (st == MissionStatus.AVAILABLE ? accent : GCGuiTheme.AMBER);
            GCGuiTheme.drawScaledText(g, this.font, Component.literal(sym + " " + nd.title()), this.bodyX + 11, my + 4, sCol, 0.68F, 0, leftW - 26);
            this.contentZones.add(new ClickZone(this.bodyX + 7, my, leftW - 14, 14, () -> {
                this.solarSelectedStageIdx = nd.stageIdx();
                this.selectedMissionId = nd.id();
                this.solarDrawerOpen = true;
                navigateTo(TabletApp.PROGRESSION);
            }));
            my += 16;
        }
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(totalDone + "/" + totalAll + " missões  •  Abrir Mapa ›"), this.bodyX + 8, this.bodyY + w1H - 10, 0xFF94A3B8, 0.66F, 0, leftW - 16);
        this.contentZones.add(new ClickZone(this.bodyX, this.bodyY + 2, leftW, w1H, () -> {
            this.solarDrawerOpen = false;
            navigateTo(TabletApp.PROGRESSION);
        }));

        // Widget 2: Current Planet with live shaded 3D Voxel Planet Cube!
        int w2Y = this.bodyY + w1H + 7;
        int w2H = Math.max(44, this.bodyH - w1H - 9);
        boolean w2Hov = inRect(mouseX, mouseY, this.bodyX, w2Y, leftW, w2H);
        ManualTabletTheme.drawBevelPane(g, this.bodyX, w2Y, leftW, w2H, 0xC40B121E, w2Hov ? accent : 0x667DA5D2);
        Minecraft mc = this.minecraft;
        PlanetaryEnvironment curEnv = (mc != null && mc.level != null) ? PlanetaryEnvironment.fromLevel(mc.level) : PlanetaryEnvironment.EARTH;
        String curPath = curEnv.id().getPath();
        String curName = localizedBodyName(curEnv);

        int cubeBox = Math.min(38, w2H - 10);
        int cbx = this.bodyX + 7;
        int cby = w2Y + (w2H - cubeBox) / 2;
        g.fill(cbx, cby, cbx + cubeBox, cby + cubeBox, 0xBB050A14);
        GCGuiTheme.drawOutline(g, cbx, cby, cubeBox, cubeBox, 0x557DA5D2);
        PlanetVoxelCubeRenderer.renderPlanetCube(g, this.font, curPath, cbx + cubeBox * 0.5F, cby + cubeBox * 0.5F + 1.0F, cubeBox * 0.28F, 0.785F + this.animSeconds * 0.35F, true, false);

        int tx = cbx + cubeBox + 8;
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(curName), tx, w2Y + 8, 0xFFFFFFFF, 0.84F, 0, leftW - cubeBox - 46);
        GCGuiTheme.drawScaledText(g, this.font, Component.translatable("manual.galacticraft.home.here"), this.bodyX + leftW - 8, w2Y + 9, GCGuiTheme.EMERALD, 0.68F, 2, 34);
        String statsLine = String.format(Locale.ROOT, "%.2fg • %.2f atm", curEnv.gravityG(), curEnv.pressureAtm());
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(statsLine), tx, w2Y + 20, 0xFFCBD5E1, 0.68F, 0, leftW - cubeBox - 18);
        GCGuiTheme.drawScaledText(g, this.font, Component.translatable("manual.galacticraft.home.open_atlas_3d"), tx, w2Y + 30, accent, 0.64F, 0, leftW - cubeBox - 18);
        this.contentZones.add(new ClickZone(this.bodyX, w2Y, leftW, w2H, () -> openPlanetInspectorByPath(curPath)));

        // Right 4x2 App Launcher Grid (8 crisp Minecraft beveled 64x64 PNG icons)
        record AppTile(TabletApp app, ResourceLocation icon, String labelKey, @Nullable String badge) {}
        int photosCount = TabletPhotoAlbumManager.photos().size();
        int multiblocksCount = (int) ManualManager.INSTANCE.entriesForTab(ManualTab.MACHINES).stream()
                .filter(AerospaceManualScreen::hasMultiblockPage)
                .count();
        DataPadFlightOpsData localOps = this.readLocalDataPadOps();
        String flightOpsBadge = !localOps.pairedTerminals().isEmpty()
                ? String.valueOf(localOps.pairedTerminals().size())
                : (this.isFlightOpsUnlockedClient() ? null : "E5");
        List<AppTile> tiles = List.of(
                new AppTile(TabletApp.PROGRESSION, ManualTabletTheme.ICON_ROUTE, "manual.galacticraft.app.progression", String.valueOf(countStageRemaining(frontierIdx))),
                new AppTile(TabletApp.ATLAS, ManualTabletTheme.ICON_ATLAS, "manual.galacticraft.app.atlas", null),
                new AppTile(TabletApp.MACHINES, ManualTabletTheme.ICON_MULTIBLOCKS, "manual.galacticraft.app.machines", multiblocksCount > 0 ? multiblocksCount + " 3D" : null),
                new AppTile(TabletApp.WORKSHOP, ManualTabletTheme.ICON_MACHINES, "manual.galacticraft.app.workshop", null),
                new AppTile(TabletApp.FLIGHT_OPS, ManualTabletTheme.ICON_FLIGHT_OPS, "manual.galacticraft.app.flight_ops", flightOpsBadge),
                new AppTile(TabletApp.CAMERA, ManualTabletTheme.ICON_CAMERA, "manual.galacticraft.app.camera", photosCount > 0 ? String.valueOf(photosCount) : null),
                new AppTile(TabletApp.RESEARCH, ManualTabletTheme.ICON_LAB, "manual.galacticraft.app.research", ClientResearchCache.unlockedNodes().size() + "/" + ResearchCatalog.totalNodeCount()),
                new AppTile(TabletApp.SETTINGS, ManualTabletTheme.ICON_SETTINGS, "manual.galacticraft.app.settings", null)
        );

        int cols = 4;
        int iconSize = Mth.clamp(Math.min(rightW / 5, this.bodyH / 3 - 12), 24, 36);
        int cellW = rightW / cols;
        int cellH = this.bodyH / 2;
        for (int i = 0; i < tiles.size(); i++) {
            AppTile t = tiles.get(i);
            int col = i % cols;
            int row = i / cols;
            int cx = rightX + col * cellW + cellW / 2;
            int cy = this.bodyY + row * cellH + cellH / 2 - 4;
            int ix = cx - iconSize / 2;
            int iy = cy - iconSize / 2;
            boolean hov = inRect(mouseX, mouseY, ix - 4, iy - 4, iconSize + 8, iconSize + 18);
            int lift = hov ? -2 : 0;
            ManualTabletTheme.drawAppIconTile(g, t.icon(), ix, iy + lift, iconSize, false, hov, accent);

            if (t.badge() != null && !t.badge().isEmpty()) {
                int bw = Math.max(12, Math.round(this.font.width(t.badge()) * 0.62F) + 6);
                int bx = ix + iconSize - bw + 3;
                int by = iy + lift - 3;
                g.fill(bx, by, bx + bw, by + 10, 0xFF0284C7);
                GCGuiTheme.drawOutline(g, bx, by, bw, 10, 0xFF7DD3FC);
                GCGuiTheme.drawScaledText(g, this.font, Component.literal(t.badge()), bx + bw / 2, by + 2, 0xFFFFFFFF, 0.62F, 1, bw - 2);
            }
            GCGuiTheme.drawScaledText(g, this.font, Component.translatable(t.labelKey()), cx, iy + iconSize + 4 + lift, 0xFFFFFFFF, 0.70F, 1, cellW - 4);
            this.contentZones.add(new ClickZone(ix - 6, iy - 4, iconSize + 12, iconSize + 18, () -> {
                if (t.app() == TabletApp.PROGRESSION) {
                    this.solarDrawerOpen = false;
                }
                navigateTo(t.app());
            }));
        }
    }

    // =========================================================================
    // APP WINDOW SHELL + TOP BAR
    // =========================================================================
    private void renderAppWindowShell(GuiGraphics g, int mouseX, int mouseY, int accent) {
        ManualTabletTheme.drawBevelPane(g, this.bodyX, this.bodyY, this.bodyW, this.bodyH, 0xEA0A111D, 0x887DA5D2);

        // Top Bar (height 20px)
        int topH = 20;
        g.fill(this.bodyX + 1, this.bodyY + 1, this.bodyX + this.bodyW - 1, this.bodyY + topH, 0xDD070C16);
        g.fill(this.bodyX + 1, this.bodyY + topH, this.bodyX + this.bodyW - 1, this.bodyY + topH + 1, 0x557DA5D2);

        // Back button
        int backW = 42;
        boolean backHov = inRect(mouseX, mouseY, this.bodyX + 5, this.bodyY + 3, backW, 14);
        ManualTabletTheme.drawActionButton(g, this.bodyX + 5, this.bodyY + 3, backW, 14, backHov, false, accent);
        GCGuiTheme.drawScaledText(g, this.font, Component.translatable("manual.galacticraft.back"), this.bodyX + 5 + backW / 2, this.bodyY + 7, 0xFFF8FAFC, 0.70F, 1, backW - 4);
        this.chromeZones.add(new ClickZone(this.bodyX + 5, this.bodyY + 3, backW, 14, this::navigateBack));

        Component title = switch (this.activeApp) {
            case PROGRESSION -> Component.translatable("manual.galacticraft.app.progression");
            case ATLAS -> Component.translatable("manual.galacticraft.app.atlas");
            case PLANET_INSPECTOR -> Component.translatable("manual.galacticraft.atlas.inspector_title");
            case MACHINES -> Component.translatable("manual.galacticraft.app.machines");
            case WORKSHOP -> Component.translatable("manual.galacticraft.app.workshop");
            case FLIGHT_OPS -> Component.translatable("manual.galacticraft.app.flight_ops");
            case CAMERA -> Component.translatable("manual.galacticraft.app.camera");
            case RESEARCH -> Component.translatable("manual.galacticraft.app.research");
            case SETTINGS -> Component.translatable("manual.galacticraft.app.settings");
            default -> Component.translatable("manual.galacticraft.title");
        };
        GCGuiTheme.drawScaledText(g, this.font, title, this.bodyX + backW + 12, this.bodyY + 7, 0xFFFFFFFF, 0.80F, 0, this.bodyW - backW - 120);

        // Right topbar slot: Camera/Gallery toggle when in CAMERA, otherwise Spotlight button
        if (this.activeApp == TabletApp.CAMERA) {
            int segW = 104;
            int segX = this.bodyX + this.bodyW - segW - 5;
            boolean camHov = inRect(mouseX, mouseY, segX, this.bodyY + 3, 50, 14);
            boolean galHov = inRect(mouseX, mouseY, segX + 52, this.bodyY + 3, 52, 14);
            ManualTabletTheme.drawActionButton(g, segX, this.bodyY + 3, 50, 14, camHov, !this.cameraGalleryMode, accent);
            GCGuiTheme.drawScaledText(g, this.font, Component.translatable("manual.galacticraft.camera.tab_camera"), segX + 25, this.bodyY + 7, 0xFFFFFFFF, 0.68F, 1, 46);
            ManualTabletTheme.drawActionButton(g, segX + 52, this.bodyY + 3, 52, 14, galHov, this.cameraGalleryMode, accent);
            GCGuiTheme.drawScaledText(g, this.font, Component.translatable("manual.galacticraft.camera.tab_gallery"), segX + 78, this.bodyY + 7, 0xFFFFFFFF, 0.68F, 1, 48);
            this.chromeZones.add(new ClickZone(segX, this.bodyY + 3, 50, 14, () -> {
                this.cameraGalleryMode = false;
                this.selectedPhotoId = null;
            }));
            this.chromeZones.add(new ClickZone(segX + 52, this.bodyY + 3, 52, 14, () -> this.cameraGalleryMode = true));
        } else {
            int sBtnW = 54;
            int sBtnX = this.bodyX + this.bodyW - sBtnW - 5;
            boolean sHov = inRect(mouseX, mouseY, sBtnX, this.bodyY + 3, sBtnW, 14);
            ManualTabletTheme.drawActionButton(g, sBtnX, this.bodyY + 3, sBtnW, 14, sHov, false, accent);
            GCGuiTheme.drawScaledText(g, this.font, Component.translatable("manual.galacticraft.search.btn"), sBtnX + sBtnW / 2, this.bodyY + 7, 0xFFE2E8F0, 0.68F, 1, sBtnW - 4);
            this.chromeZones.add(new ClickZone(sBtnX, this.bodyY + 3, sBtnW, 14, () -> setSpotlightOpen(true)));
        }

        int cx = this.bodyX + 6;
        int cy = this.bodyY + topH + 5;
        int cw = this.bodyW - 12;
        int ch = Math.max(40, this.bodyH - topH - 10);

        switch (this.activeApp) {
            case PROGRESSION -> renderProgressionApp(g, cx, cy, cw, ch, mouseX, mouseY, accent);
            case ATLAS -> renderAtlasApp(g, cx, cy, cw, ch, mouseX, mouseY, accent);
            case PLANET_INSPECTOR -> renderPlanetInspectorApp(g, cx, cy, cw, ch, mouseX, mouseY, accent);
            case MACHINES -> renderMachinesApp(g, cx, cy, cw, ch, mouseX, mouseY, accent);
            case WORKSHOP -> renderWorkshopApp(g, cx, cy, cw, ch, mouseX, mouseY, accent);
            case FLIGHT_OPS -> renderFlightOpsApp(g, cx, cy, cw, ch, mouseX, mouseY, accent);
            case CAMERA -> renderCameraApp(g, cx, cy, cw, ch, mouseX, mouseY, accent);
            case RESEARCH -> {
                this.researchWidget.render(g, this.font, cx, cy, cw, ch, mouseX, mouseY, this.animSeconds);
                this.pendingTooltip = this.researchWidget.takeTooltip();
            }
            case SETTINGS -> renderSettingsApp(g, cx, cy, cw, ch, mouseX, mouseY, accent);
            default -> {
            }
        }
    }

    // =========================================================================
    // APP 1: PROGRESSION — SOLAR SYSTEM MAP + SLIDE-OUT TECH TREE SIDE DRAWER
    // =========================================================================
    private void renderProgressionApp(GuiGraphics g, int x, int y, int w, int h, int mouseX, int mouseY, int accent) {
        int drawerW = this.solarDrawerOpen ? Math.max(150, Math.round(w * 0.50F)) : 0;
        int mapW = this.solarDrawerOpen ? (w - drawerW - 6) : w;
        int frontierIdx = computeFrontierStageIndex();

        // LEFT / FULL: Interactive Solar System Map
        ManualTabletTheme.drawBevelPane(g, x, y, mapW, h, 0xEE040814, 0x667DA5D2);
        g.flush();
        g.enableScissor(x + 1, y + 1, x + mapW - 1, y + h - 1);
        try {
            GCGuiTheme.drawStarfield(g, x + 2, y + 2, mapW - 4, h - 4, 19, 55, this.animSeconds);
            float sunX = x - mapW * 0.04F;
            float sunY = y + h * 0.52F;
            // Warm glowing Sun on left edge
            GCGuiTheme.drawEllipseOutline(g, sunX, sunY, 22, 22, 0.0F, 24, 0x44FBBF24);
            GCGuiTheme.drawEllipseOutline(g, sunX, sunY, 14, 14, 0.0F, 20, 0xCCFDE047);

            List<ManualProgressionCatalog.PlanetStage> stages = ManualProgressionCatalog.stages();
            int[] px = new int[stages.size()];
            int[] py = new int[stages.size()];
            for (int i = 0; i < stages.size(); i++) {
                ManualProgressionCatalog.PlanetStage st = stages.get(i);
                px[i] = x + Math.round(st.solarX() * mapW);
                py[i] = y + Math.round(st.solarY() * h);
                float r = (float) Math.hypot(px[i] - sunX, py[i] - sunY);
                GCGuiTheme.drawEllipseArc(g, sunX, sunY, r, r, 0.0F, -0.82F, 0.82F, 24, i == 4, i == 4 ? 0x38CBD5E1 : 0x2238BDF8);
            }

            // Progression path segments connecting planets in order
            for (int i = 0; i < stages.size() - 1; i++) {
                boolean done = isStageComplete(i);
                boolean active = i == frontierIdx;
                int segCol = done ? 0xCC34D399 : (active ? ManualTabletTheme.withAlpha(accent, 0xDD) : 0x4494A3B8);
                GCGuiTheme.drawSegment(g, px[i], py[i], px[i + 1], py[i + 1], active ? 2 : 1, segCol);
            }

            // 8 Spinning 3D Voxel Planet Cubes + Badges + Little Spaceship
            int boxSz = this.solarDrawerOpen ? 24 : 30;
            for (int i = 0; i < stages.size(); i++) {
                ManualProgressionCatalog.PlanetStage st = stages.get(i);
                int cx = px[i];
                int cy = py[i];
                int rem = countStageRemaining(i);
                boolean done = rem == 0;
                boolean here = i == frontierIdx;
                boolean sel = this.solarDrawerOpen && i == this.solarSelectedStageIdx;
                boolean hov = inRect(mouseX, mouseY, cx - boxSz / 2 - 2, cy - boxSz / 2 - 2, boxSz + 4, boxSz + 14);

                int borderCol = sel ? 0xFFFFFFFF : (done ? GCGuiTheme.EMERALD : (here ? accent : (hov ? 0xFF93C5FD : 0xFF475569)));
                g.fill(cx - boxSz / 2, cy - boxSz / 2, cx + boxSz / 2, cy + boxSz / 2, 0xCC070D1A);
                GCGuiTheme.drawOutline(g, cx - boxSz / 2, cy - boxSz / 2, boxSz, boxSz, borderCol);

                PlanetVoxelCubeRenderer.renderPlanetCube(
                        g, this.font, st.planetVisualId(), cx, cy + 1.0F, boxSz * 0.28F,
                        0.785F + this.animSeconds * 0.34F + i * 0.5F, true, false
                );

                // Badge corner
                String bTxt = done ? "✔" : String.valueOf(rem);
                int bCol = done ? GCGuiTheme.EMERALD : accent;
                g.fill(cx + boxSz / 2 - 9, cy + boxSz / 2 - 8, cx + boxSz / 2 + 1, cy + boxSz / 2 + 1, bCol);
                GCGuiTheme.drawScaledText(g, this.font, Component.literal(bTxt), cx + boxSz / 2 - 4, cy + boxSz / 2 - 6, 0xFF041320, 0.58F, 1, 10);

                // Planet short label below
                GCGuiTheme.drawScaledText(g, this.font, Component.literal(st.shortLabel()), cx, cy + boxSz / 2 + 3, sel ? accent : 0xFFE2E8F0, 0.64F, 1, 46);

                // Animated little spaceship hovering above player's frontier planet
                if (here) {
                    int bob = Math.round(Mth.sin(this.animSeconds * 3.0F) * 2.0F);
                    RenderSystem.enableBlend();
                    RenderSystem.defaultBlendFunc();
                    g.blit(ManualTabletTheme.MINI_SHIP, cx - 7, cy - boxSz / 2 - 15 + bob, 14, 14, 0, 0, 32, 32, 32, 32);
                    RenderSystem.disableBlend();
                }

                final int stageIndex = i;
                addClampedZone(this.contentZones, cx - boxSz / 2 - 2, cy - boxSz / 2 - 2, boxSz + 4, boxSz + 14, x, y, mapW, h, () -> {
                    this.solarSelectedStageIdx = stageIndex;
                    this.solarDrawerOpen = true;
                    this.selectedMissionId = pickDefaultMissionForStage(stages.get(stageIndex));
                    this.missionDetailScroll = 0.0F;
                });
            }

            // Top & bottom hint pills inside solar map
            int totalDone = countCompletedMissionsTotal();
            int totalAll = ManualProgressionCatalog.totalMissionCount();
            GCGuiTheme.drawScaledText(g, this.font, Component.literal(totalDone + "/" + totalAll + " missões"), x + 7, y + 5, GCGuiTheme.EMERALD, 0.68F, 0, mapW - 14);
            Component bottomHint = Component.translatable(this.solarDrawerOpen
                    ? "manual.galacticraft.prog.hint_open"
                    : "manual.galacticraft.prog.hint_closed");
            GCGuiTheme.drawScaledText(g, this.font, bottomHint, x + 7, y + h - 10, 0xFF94A3B8, 0.62F, 0, mapW - 14);
            g.flush();
        } finally {
            g.disableScissor();
        }

        // RIGHT SLIDE-OUT DRAWER: Planet Tech Tree (Top Half) + Compact Mission Detail (Bottom Half)
        if (this.solarDrawerOpen) {
            int dx = x + mapW + 6;
            renderProgressionSideDrawer(g, dx, y, drawerW, h, mouseX, mouseY, accent);
        }
    }

    private void renderProgressionSideDrawer(GuiGraphics g, int dx, int dy, int dw, int dh, int mouseX, int mouseY, int accent) {
        ManualProgressionCatalog.PlanetStage stage = ManualProgressionCatalog.stages().get(Mth.clamp(this.solarSelectedStageIdx, 0, ManualProgressionCatalog.stages().size() - 1));
        ManualTabletTheme.drawBevelPane(g, dx, dy, dw, dh, 0xEE0B1322, accent);

        // Header (24px)
        int done = stage.nodes().size() - countStageRemaining(this.solarSelectedStageIdx);
        float pct = stage.nodes().isEmpty() ? 1.0F : (float) done / stage.nodes().size();
        g.fill(dx + 1, dy + 1, dx + dw - 1, dy + 24, 0xDD070D19);
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(stage.label() + " (" + done + "/" + stage.nodes().size() + ")"), dx + 7, dy + 4, 0xFFFFFFFF, 0.78F, 0, dw - 44);
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(stage.twist()), dx + 7, dy + 14, accent, 0.64F, 0, dw - 44);
        ManualTabletTheme.drawProgressRing(g, dx + dw - 28, dy + 12, 8.0F, pct, pct >= 0.99F ? GCGuiTheme.EMERALD : accent);

        // Close drawer [X]
        int clX = dx + dw - 16;
        boolean clHov = inRect(mouseX, mouseY, clX, dy + 5, 12, 12);
        ManualTabletTheme.drawActionButton(g, clX, dy + 5, 12, 12, clHov, false, 0xFFF87171);
        GCGuiTheme.drawScaledText(g, this.font, Component.literal("x"), clX + 6, dy + 8, 0xFFE2E8F0, 0.68F, 1, 10);
        this.contentZones.add(new ClickZone(clX, dy + 5, 12, 12, () -> this.solarDrawerOpen = false));

        // Top Half: Planet Branching Tech Tree (FTB Quests / Advancements style!)
        int treeY = dy + 25;
        int treeH = Math.max(66, Math.round((dh - 25) * 0.48F));
        g.fill(dx + 2, treeY, dx + dw - 2, treeY + treeH, 0xFF060B15);
        g.fill(dx + 2, treeY + treeH, dx + dw - 2, treeY + treeH + 1, 0x557DA5D2);

        Map<String, ManualProgressionCatalog.MissionNode> stageMap = new HashMap<>();
        for (ManualProgressionCatalog.MissionNode nd : stage.nodes()) {
            stageMap.put(nd.id(), nd);
        }

        // Draw prerequisite connectors inside this planet's tree
        for (ManualProgressionCatalog.MissionNode nd : stage.nodes()) {
            int bx = dx + 10 + Math.round((nd.gx() / 100.0F) * (dw - 20));
            int by = treeY + 10 + Math.round((nd.gy() / 100.0F) * (treeH - 22));
            MissionStatus bSt = evaluateMissionStatus(nd);
            for (String reqId : nd.prerequisites()) {
                ManualProgressionCatalog.MissionNode pre = stageMap.get(reqId);
                if (pre == null) {
                    continue;
                }
                int ax = dx + 10 + Math.round((pre.gx() / 100.0F) * (dw - 20));
                int ay = treeY + 10 + Math.round((pre.gy() / 100.0F) * (treeH - 22));
                int lCol = bSt == MissionStatus.DONE ? GCGuiTheme.EMERALD : (bSt == MissionStatus.AVAILABLE ? accent : 0x5594A3B8);
                GCGuiTheme.drawSegment(g, ax, ay, bx, by, bSt == MissionStatus.LOCKED ? 1 : 2, lCol);
            }
        }

        // Draw clickable quest nodes
        ManualProgressionCatalog.MissionNode selected = stageMap.getOrDefault(this.selectedMissionId, stage.nodes().getFirst());
        for (ManualProgressionCatalog.MissionNode nd : stage.nodes()) {
            int nx = dx + 10 + Math.round((nd.gx() / 100.0F) * (dw - 20));
            int ny = treeY + 10 + Math.round((nd.gy() / 100.0F) * (treeH - 22));
            int nSz = nd.major() ? 18 : 15;
            MissionStatus st = evaluateMissionStatus(nd);
            boolean isSel = nd.id().equals(selected.id());
            boolean hov = inRect(mouseX, mouseY, nx - nSz / 2 - 1, ny - nSz / 2 - 1, nSz + 2, nSz + 2);

            int fillCol = st == MissionStatus.DONE ? 0xFF0E3427 : (st == MissionStatus.AVAILABLE ? 0xFF0F2D49 : 0xFF121A29);
            int bordCol = isSel ? 0xFFFFFFFF : (st == MissionStatus.DONE ? GCGuiTheme.EMERALD : (st == MissionStatus.AVAILABLE ? accent : 0xFF475569));
            if (nd.major()) {
                GCGuiTheme.drawOutline(g, nx - nSz / 2 - 2, ny - nSz / 2 - 2, nSz + 4, nSz + 4, 0x66FACC15);
            }
            g.fill(nx - nSz / 2, ny - nSz / 2, nx + nSz / 2, ny + nSz / 2, fillCol);
            GCGuiTheme.drawOutline(g, nx - nSz / 2, ny - nSz / 2, nSz, nSz, bordCol);

            Item iconItem = BuiltInRegistries.ITEM.get(nd.iconItemId());
            float iScale = nd.major() ? 0.72F : 0.62F;
            g.pose().pushPose();
            g.pose().translate(nx - 8.0F * iScale, ny - 8.0F * iScale, 0);
            g.pose().scale(iScale, iScale, 1.0F);
            g.renderFakeItem(new ItemStack(iconItem == Items.AIR ? Items.COMPASS : iconItem), 0, 0);
            g.pose().popPose();

            if (hov) {
                this.pendingTooltip = List.of(Component.literal(nd.title()).getVisualOrderText());
            }
            this.contentZones.add(new ClickZone(nx - nSz / 2 - 2, ny - nSz / 2 - 2, nSz + 4, nSz + 4, () -> {
                this.selectedMissionId = nd.id();
                this.missionDetailScroll = 0.0F;
            }));
        }

        // Bottom Half: Scrollable Selected Mission Detail Card
        int detY = treeY + treeH + 4;
        int btnY = dy + dh - 19;
        int detScrollH = Math.max(24, btnY - detY - 4);
        MissionStatus selSt = evaluateMissionStatus(selected);
        int stCol = selSt == MissionStatus.DONE ? GCGuiTheme.EMERALD : (selSt == MissionStatus.AVAILABLE ? accent : GCGuiTheme.AMBER);
        String stLabel = selSt == MissionStatus.DONE ? "✔ CONCLUÍDA" : (selSt == MissionStatus.AVAILABLE ? "▶ DISPONÍVEL" : "[X] BLOQUEADA");

        int detailContentH = 22 + selected.checklist().size() * 12 + 30;
        float maxDetailScroll = Math.max(0.0F, detailContentH - detScrollH);
        this.missionDetailScroll = Mth.clamp(this.missionDetailScroll, 0.0F, maxDetailScroll);

        g.flush();
        g.enableScissor(dx + 2, detY, dx + dw - 2, detY + detScrollH);
        try {
            int cy = detY - Math.round(this.missionDetailScroll);
            GCGuiTheme.drawScaledText(g, this.font, Component.literal(stLabel), dx + 7, cy, stCol, 0.64F, 0, dw - 18);
            GCGuiTheme.drawScaledText(g, this.font, Component.literal(selected.title()), dx + 7, cy + 9, 0xFFFFFFFF, 0.76F, 0, dw - 18);
            cy += 21;

            // Live checklist items (checks REAL player inventory + ClientResearchCache!)
            for (ManualProgressionCatalog.CheckItem item : selected.checklist()) {
                int owned = evaluateCheckProgress(item);
                boolean ok = owned >= item.needCount();
                int rowCol = ok ? GCGuiTheme.EMERALD : (item.critical() ? 0xFFFCA5A5 : 0xFFCBD5E1);
                g.fill(dx + 6, cy, dx + dw - 9, cy + 10, 0x5508101E);
                String prefix = ok ? "✔ " : (item.critical() ? "! " : "○ ");
                GCGuiTheme.drawScaledText(g, this.font, Component.literal(prefix + item.label()), dx + 9, cy + 2, rowCol, 0.64F, 0, dw - 46);
                GCGuiTheme.drawScaledText(g, this.font, Component.literal(Math.min(owned, item.needCount()) + "/" + item.needCount()), dx + dw - 12, cy + 2, ok ? GCGuiTheme.EMERALD : GCGuiTheme.AMBER, 0.64F, 2, 26);
                cy += 12;
            }

            g.fill(dx + 6, cy, dx + 8, cy + 12, GCGuiTheme.AMBER);
            GCGuiTheme.drawScaledText(g, this.font, Component.literal(selected.whyGate()), dx + 11, cy + 2, 0xFFCBD5E1, 0.62F, 0, dw - 22);
            cy += 14;
            GCGuiTheme.drawScaledText(g, this.font, Component.literal("✦ " + selected.unlocksToy()), dx + 7, cy, 0xFFA7F3D0, 0.62F, 0, dw - 18);
            g.flush();
        } finally {
            g.disableScissor();
        }
        if (maxDetailScroll > 1.0F) {
            ManualTabletTheme.drawScrollbar(g, dx + dw - 5, detY, detScrollH, this.missionDetailScroll / maxDetailScroll, (float) detScrollH / detailContentH, false, accent);
        }

        // Bottom action buttons: Primary Action + Pin HUD
        int pinW = 38;
        int actW = Math.max(40, dw - pinW - 16);
        boolean actHov = inRect(mouseX, mouseY, dx + 6, btnY, actW, 14);
        ManualTabletTheme.drawActionButton(g, dx + 6, btnY, actW, 14, actHov, true, accent);
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(selected.actionLabel()), dx + 6 + actW / 2, btnY + 4, 0xFFFFFFFF, 0.68F, 1, actW - 6);
        this.contentZones.add(new ClickZone(dx + 6, btnY, actW, 14, () -> executeMissionAction(selected)));

        int pinX = dx + 10 + actW;
        boolean pinHov = inRect(mouseX, mouseY, pinX, btnY, pinW, 14);
        ManualTabletTheme.drawActionButton(g, pinX, btnY, pinW, 14, pinHov, false, accent);
        GCGuiTheme.drawScaledText(g, this.font, Component.literal("+ HUD"), pinX + pinW / 2, btnY + 4, 0xFFE2E8F0, 0.66F, 1, pinW - 4);
        this.contentZones.add(new ClickZone(pinX, btnY, pinW, 14, () -> pinMissionToHud(selected)));
    }

    // =========================================================================
    // APP 2: ATLAS ESTELAR (3D VOXEL PLANET GRID + ISOMETRIC INSPECTOR)
    // =========================================================================
    private void renderAtlasApp(GuiGraphics g, int x, int y, int w, int h, int mouseX, int mouseY, int accent) {
        List<ManualEntry> entries = ManualManager.INSTANCE.entriesForTab(ManualTab.ATLAS);
        Minecraft mc = this.minecraft;
        String currentBodyPath = (mc != null && mc.level != null) ? PlanetaryEnvironment.fromLevel(mc.level).id().getPath() : "earth";

        int cols = w >= 380 ? 4 : (w >= 260 ? 3 : 2);
        int gap = 6;
        int cardW = (w - gap * (cols - 1) - 8) / cols;
        int cardH = 56;
        int rows = (entries.size() + cols - 1) / cols;
        int totalH = rows * (cardH + gap);
        float maxScroll = Math.max(0.0F, totalH - h);
        this.atlasGridScroll = Mth.clamp(this.atlasGridScroll, 0.0F, maxScroll);

        g.flush();
        g.enableScissor(x, y, x + w, y + h);
        try {
            for (int i = 0; i < entries.size(); i++) {
                ManualEntry entry = entries.get(i);
                Optional<ManualPage.PlanetStratigraphyPage> stratOpt = findStratigraphyPage(entry);
                String bodyPath = stratOpt.map(p -> p.bodyId().getPath()).orElse("moon");
                ResourceLocation bodyId = stratOpt.map(ManualPage.PlanetStratigraphyPage::bodyId).orElse(PlanetaryEnvironment.MOON.id());

                int col = i % cols;
                int row = i / cols;
                int cx = x + col * (cardW + gap);
                int cy = y + row * (cardH + gap) - Math.round(this.atlasGridScroll);
                if (cy + cardH < y || cy > y + h) {
                    continue;
                }

                boolean isHere = bodyPath.equalsIgnoreCase(currentBodyPath) || ("overworld".equals(currentBodyPath) && "earth".equals(bodyPath));
                PlanetarySurveyPrecision prec = PlanetarySurveyPrecision.evaluateLive(bodyId);
                boolean discovered = isHere || prec.precisionPct() > 25 || "earth".equals(bodyPath);
                boolean hov = inRect(mouseX, mouseY, cx, cy, cardW, cardH) && inRect(mouseX, mouseY, x, y, w, h);

                ManualTabletTheme.drawBevelPane(g, cx, cy, cardW, cardH, hov ? 0xE618263C : 0xCC0D1727, isHere ? GCGuiTheme.EMERALD : (discovered ? (hov ? accent : 0x667DA5D2) : 0x88F59E0B));

                int cubeSz = 30;
                g.fill(cx + 5, cy + 5, cx + 5 + cubeSz, cy + 5 + cubeSz, 0xCC050A14);
                GCGuiTheme.drawOutline(g, cx + 5, cy + 5, cubeSz, cubeSz, 0x447DA5D2);
                PlanetVoxelCubeRenderer.renderPlanetCube(
                        g, this.font, bodyPath, cx + 5 + cubeSz * 0.5F, cy + 5 + cubeSz * 0.5F + 1.0F,
                        cubeSz * 0.28F, 0.785F + this.animSeconds * 0.30F + i * 0.35F, discovered, false
                );

                String title = Component.translatable(entry.titleKey()).getString();
                int tx = cx + 10 + cubeSz;
                GCGuiTheme.drawScaledText(g, this.font, Component.literal(title), tx, cy + 7, 0xFFFFFFFF, 0.74F, 0, cardW - cubeSz - 14);
                String status = isHere ? Component.translatable("manual.galacticraft.home.here").getString() : (discovered ? prec.precisionPct() + "%" : "?");
                int sCol = isHere ? GCGuiTheme.EMERALD : (discovered ? accent : GCGuiTheme.AMBER);
                GCGuiTheme.drawScaledText(g, this.font, Component.literal(status), tx, cy + 18, sCol, 0.68F, 0, cardW - cubeSz - 14);

                ManualTabletTheme.drawProgressBar(g, cx + 5, cy + cardH - 11, cardW - 10, 5, prec.precisionPct() / 100.0F, prec.precisionPct() >= 100 ? GCGuiTheme.EMERALD : sCol);

                addClampedZone(this.contentZones, cx, cy, cardW, cardH, x, y, w, h, () -> {
                    this.selectedAtlasEntryId = entry.id();
                    this.planetRightScroll = 0.0F;
                    this.planetInspectorYawOffset = 0.0F;
                    navigateTo(TabletApp.PLANET_INSPECTOR);
                });
            }
            g.flush();
        } finally {
            g.disableScissor();
        }

        if (maxScroll > 1.0F) {
            ManualTabletTheme.drawScrollbar(g, x + w - 5, y, h, this.atlasGridScroll / maxScroll, (float) h / totalH, false, accent);
        }
    }

    private void renderPlanetInspectorApp(GuiGraphics g, int x, int y, int w, int h, int mouseX, int mouseY, int accent) {
        ManualEntry entry = ManualManager.INSTANCE.get(this.selectedAtlasEntryId);
        if (entry == null) {
            entry = ManualManager.INSTANCE.get(ManualCatalog.ENTRY_ATLAS_MOON);
        }
        if (entry == null) {
            return;
        }
        Optional<ManualPage.PlanetStratigraphyPage> stratOpt = findStratigraphyPage(entry);
        String bodyPath = stratOpt.map(p -> p.bodyId().getPath()).orElse("moon");
        ResourceLocation bodyId = stratOpt.map(ManualPage.PlanetStratigraphyPage::bodyId).orElse(PlanetaryEnvironment.MOON.id());
        Minecraft mc = this.minecraft;
        String currentBodyPath = (mc != null && mc.level != null) ? PlanetaryEnvironment.fromLevel(mc.level).id().getPath() : "earth";
        boolean isHere = bodyPath.equalsIgnoreCase(currentBodyPath) || ("overworld".equals(currentBodyPath) && "earth".equals(bodyPath));
        PlanetarySurveyPrecision prec = PlanetarySurveyPrecision.evaluateLive(bodyId);
        boolean discovered = isHere || prec.precisionPct() > 25 || "earth".equals(bodyPath);

        // Left 38%: Large Draggable Top-Down Isometric 3D Shaded Planet Cube Stage
        int leftW = Math.max(96, Math.round(w * 0.38F));
        ManualTabletTheme.drawBevelPane(g, x, y, leftW, h, 0xEE050A14, accent);
        GCGuiTheme.drawStarfield(g, x + 2, y + 2, leftW - 4, h - 4, 73, 42, this.animSeconds);
        GCGuiTheme.drawScaledText(g, this.font, Component.translatable(entry.titleKey()), x + leftW / 2, y + 6, 0xFFFFFFFF, 0.84F, 1, leftW - 10);

        float cubeHalf = Mth.clamp(Math.min(leftW, h - 34) * 0.24F, 16.0F, 36.0F);
        PlanetVoxelCubeRenderer.renderPlanetCube(
                g, this.font, bodyPath, x + leftW * 0.5F, y + h * 0.5F + 2.0F, cubeHalf,
                0.785F + this.animSeconds * 0.26F + this.planetInspectorYawOffset, discovered, true
        );
        GCGuiTheme.drawScaledText(g, this.font, Component.translatable("manual.galacticraft.atlas.drag_hint"), x + leftW / 2, y + h - 12, 0xFF94A3B8, 0.62F, 1, leftW - 8);

        // Right 62%: Ore Stratigraphy & Live Telemetry Chart
        int rx = x + leftW + 6;
        int rw = w - leftW - 6;
        ManualTabletTheme.drawBevelPane(g, rx, y, rw, h, 0xDD0B1322, 0x667DA5D2);
        if (stratOpt.isPresent()) {
            OreStratigraphyChartWidget widget = this.stratWidgets.computeIfAbsent(entry.id(), k -> new OreStratigraphyChartWidget(stratOpt.get()));
            int totalH = widget.preferredHeight() + 8;
            float maxScroll = Math.max(0.0F, totalH - h);
            this.planetRightScroll = Mth.clamp(this.planetRightScroll, 0.0F, maxScroll);
            List<Component> tip = new ArrayList<>();
            g.flush();
            g.enableScissor(rx + 2, y + 2, rx + rw - 2, y + h - 2);
            try {
                widget.render(g, this.font, rx + 4, y + 4 - Math.round(this.planetRightScroll), rw - 10, mouseX, mouseY, tip);
                g.flush();
            } finally {
                g.disableScissor();
            }
            if (!tip.isEmpty() && inRect(mouseX, mouseY, rx, y, rw, h)) {
                this.pendingTooltip = tip.stream().map(Component::getVisualOrderText).toList();
            }
            if (maxScroll > 1.0F) {
                ManualTabletTheme.drawScrollbar(g, rx + rw - 5, y + 2, h - 4, this.planetRightScroll / maxScroll, (float) h / totalH, false, accent);
            }
        }
    }

    // =========================================================================
    // APP 3A: MACHINES & MULTIBLOCKS (DEDICATED ManualTab.MACHINES HUB)
    // =========================================================================
    private void renderMachinesApp(GuiGraphics g, int x, int y, int w, int h, int mouseX, int mouseY, int accent) {
        List<ManualEntry> allEntries = new ArrayList<>(ManualManager.INSTANCE.entriesForTab(ManualTab.MACHINES));
        if (allEntries.isEmpty()) {
            return;
        }
        // Highlight Industrial Hologram Multiblocks first, then other 3D multiblocks, then single machines/chains
        allEntries.sort((a, b) -> {
            int pa = hasHologramBlueprint(a) ? 0 : (hasMultiblockPage(a) ? 1 : 2);
            int pb = hasHologramBlueprint(b) ? 0 : (hasMultiblockPage(b) ? 1 : 2);
            return Integer.compare(pa, pb);
        });
        List<ManualEntry> entries = allEntries.stream().filter(e -> switch (this.machinesFilter) {
            case 1 -> hasHologramBlueprint(e);
            case 2 -> hasMultiblockPage(e);
            case 3 -> !hasMultiblockPage(e);
            default -> true;
        }).toList();
        if (entries.isEmpty()) {
            entries = allEntries;
        }

        ManualEntry selected = ManualManager.INSTANCE.get(this.selectedMachinesEntryId);
        if (selected == null || !entries.contains(selected)) {
            selected = entries.getFirst();
            this.selectedMachinesEntryId = selected.id();
        }

        String[] filterKeys = {
                "manual.galacticraft.machines.filter.all",
                "manual.galacticraft.machines.filter.industrial",
                "manual.galacticraft.machines.filter.multiblocks",
                "manual.galacticraft.machines.filter.chains"
        };
        renderCatalogSplitView(g, x, y, w, h, mouseX, mouseY, accent, entries, selected, filterKeys, true);
    }

    // =========================================================================
    // APP 3B: OFICINA 3D (3D MULTIBLOCKS, LIVE RECIPES, INFUSERS & MATERIALS)
    // =========================================================================
    private void renderWorkshopApp(GuiGraphics g, int x, int y, int w, int h, int mouseX, int mouseY, int accent) {
        List<ManualEntry> allEntries = new ArrayList<>(ManualManager.INSTANCE.entriesForTab(ManualTab.MACHINES));
        allEntries.addAll(ManualManager.INSTANCE.entriesForTab(ManualTab.MATERIALS));
        if (allEntries.isEmpty()) {
            return;
        }
        List<ManualEntry> entries = allEntries.stream().filter(e -> switch (this.workshopFilter) {
            case 1 -> hasMultiblockPage(e);
            case 2 -> e.tab() == ManualTab.MACHINES && !hasMultiblockPage(e);
            case 3 -> e.tab() == ManualTab.MATERIALS;
            default -> true;
        }).toList();
        if (entries.isEmpty()) {
            entries = allEntries;
        }

        ManualEntry selected = ManualManager.INSTANCE.get(this.selectedWorkshopEntryId);
        if (selected == null || !entries.contains(selected)) {
            selected = entries.getFirst();
            this.selectedWorkshopEntryId = selected.id();
        }

        String[] filterKeys = {
                "manual.galacticraft.workshop.filter.all",
                "manual.galacticraft.workshop.filter.multiblocks",
                "manual.galacticraft.workshop.filter.machines",
                "manual.galacticraft.workshop.filter.alloys"
        };
        renderCatalogSplitView(g, x, y, w, h, mouseX, mouseY, accent, entries, selected, filterKeys, false);
    }

    private void renderCatalogSplitView(
            GuiGraphics g,
            int x,
            int y,
            int w,
            int h,
            int mouseX,
            int mouseY,
            int accent,
            List<ManualEntry> entries,
            ManualEntry selected,
            String[] filterKeys,
            boolean machinesMode
    ) {
        // Left 34%: Category Filter Bar + Entry List
        int leftW = Math.max(96, Math.round(w * 0.34F));
        ManualTabletTheme.drawBevelPane(g, x, y, leftW, h, 0xDD0B1322, 0x667DA5D2);

        int activeFilter = machinesMode ? this.machinesFilter : this.workshopFilter;
        int fGap = 2;
        int fW = (leftW - 8 - fGap * (filterKeys.length - 1)) / filterKeys.length;
        for (int i = 0; i < filterKeys.length; i++) {
            int fx = x + 4 + i * (fW + fGap);
            int fy = y + 4;
            boolean act = activeFilter == i;
            boolean hov = inRect(mouseX, mouseY, fx, fy, fW, 12);
            ManualTabletTheme.drawActionButton(g, fx, fy, fW, 12, hov, act, accent);
            GCGuiTheme.drawScaledText(g, this.font, Component.translatable(filterKeys[i]), fx + fW / 2, fy + 3, act ? 0xFFFFFFFF : 0xFFCBD5E1, 0.62F, 1, fW - 2);
            final int filterIdx = i;
            this.contentZones.add(new ClickZone(fx, fy, fW, 12, () -> {
                if (machinesMode) {
                    this.machinesFilter = filterIdx;
                    this.machinesListScroll = 0.0F;
                    this.machinesDetailScroll = 0.0F;
                } else {
                    this.workshopFilter = filterIdx;
                    this.workshopListScroll = 0.0F;
                    this.workshopDetailScroll = 0.0F;
                }
            }));
        }

        int listY = y + 20;
        int listH = Math.max(30, h - 22);
        int rowH = 18;
        int listTotalH = entries.size() * (rowH + 3) + 4;
        float listMaxScroll = Math.max(0.0F, listTotalH - listH);
        float listScroll = Mth.clamp(machinesMode ? this.machinesListScroll : this.workshopListScroll, 0.0F, listMaxScroll);
        if (machinesMode) {
            this.machinesListScroll = listScroll;
        } else {
            this.workshopListScroll = listScroll;
        }

        g.flush();
        g.enableScissor(x + 2, listY, x + leftW - 2, listY + listH);
        try {
            for (int i = 0; i < entries.size(); i++) {
                ManualEntry e = entries.get(i);
                int ry = listY + 2 + i * (rowH + 3) - Math.round(listScroll);
                if (ry + rowH < listY || ry > listY + listH) {
                    continue;
                }
                boolean act = e.id().equals(selected.id());
                boolean hov = inRect(mouseX, mouseY, x + 4, ry, leftW - 10, rowH) && inRect(mouseX, mouseY, x, listY, leftW, listH);
                g.fill(x + 4, ry, x + leftW - 6, ry + rowH, act ? ManualTabletTheme.withAlpha(accent, 0x44) : (hov ? 0x33FFFFFF : 0x55060B14));
                GCGuiTheme.drawOutline(g, x + 4, ry, leftW - 10, rowH, act ? accent : 0x33FFFFFF);
                Item iconItem = BuiltInRegistries.ITEM.get(e.iconItem());
                g.pose().pushPose();
                g.pose().translate(x + 6, ry + 2, 0);
                g.pose().scale(0.80F, 0.80F, 1.0F);
                g.renderFakeItem(new ItemStack(iconItem == Items.AIR ? Items.CRAFTING_TABLE : iconItem), 0, 0);
                g.pose().popPose();

                boolean isHolo = hasHologramBlueprint(e);
                boolean is3d = hasMultiblockPage(e);
                int badgeW = isHolo ? 22 : (is3d ? 14 : 0);
                if (isHolo) {
                    g.fill(x + leftW - 29, ry + 4, x + leftW - 8, ry + 13, 0xCC78350F);
                    GCGuiTheme.drawScaledText(g, this.font, Component.literal("HOLO"), x + leftW - 18, ry + 6, GCGuiTheme.AMBER, 0.54F, 1, 20);
                } else if (is3d) {
                    g.fill(x + leftW - 21, ry + 4, x + leftW - 8, ry + 13, 0xCC064E3B);
                    GCGuiTheme.drawScaledText(g, this.font, Component.literal("3D"), x + leftW - 14, ry + 6, GCGuiTheme.EMERALD, 0.56F, 1, 12);
                }
                GCGuiTheme.drawScaledText(g, this.font, Component.translatable(e.titleKey()), x + 22, ry + 6, act ? 0xFFFFFFFF : 0xFFCBD5E1, 0.68F, 0, leftW - 30 - badgeW);
                addClampedZone(this.contentZones, x + 4, ry, leftW - 10, rowH, x, listY, leftW, listH, () -> {
                    if (machinesMode) {
                        this.selectedMachinesEntryId = e.id();
                        this.machinesDetailScroll = 0.0F;
                    } else {
                        this.selectedWorkshopEntryId = e.id();
                        this.workshopDetailScroll = 0.0F;
                    }
                });
            }
            g.flush();
        } finally {
            g.disableScissor();
        }
        if (listMaxScroll > 1.0F) {
            ManualTabletTheme.drawScrollbar(g, x + leftW - 5, listY, listH, listScroll / listMaxScroll, (float) listH / listTotalH, false, accent);
        }

        // Right 66%: Entry Pages (3D Multiblock, Crafting Grid, Infuser, Materials/Simulator, Flowchart, Text)
        int rx = x + leftW + 6;
        int rw = w - leftW - 6;
        ManualTabletTheme.drawBevelPane(g, rx, y, rw, h, 0xDD0B1322, 0x667DA5D2);

        int contentTotalH = estimateWorkshopHeight(selected, rw - 16);
        float maxScroll = Math.max(0.0F, contentTotalH - h);
        float detailScroll = Mth.clamp(machinesMode ? this.machinesDetailScroll : this.workshopDetailScroll, 0.0F, maxScroll);
        if (machinesMode) {
            this.machinesDetailScroll = detailScroll;
        } else {
            this.workshopDetailScroll = detailScroll;
        }

        g.flush();
        g.enableScissor(rx + 2, y + 2, rx + rw - 2, y + h - 2);
        try {
            int cy = y + 6 - Math.round(detailScroll);
            GCGuiTheme.drawScaledText(g, this.font, Component.translatable(selected.titleKey()), rx + 8, cy, accent, 0.86F, 0, rw - 18);
            cy += 15;

            for (ManualPage page : selected.pages()) {
                if (page instanceof ManualPage.Multiblock3DPage mbPage) {
                    Multiblock3DRendererWidget mb = this.multiblockWidgets.computeIfAbsent(selected.id(), k -> new Multiblock3DRendererWidget(mbPage));
                    mb.render(g, this.font, rx + 6, cy, rw - 14, mouseX, mouseY);
                    cy += mb.preferredHeight() + 4;
                    // Pin Multiblock materials to HUD button
                    int pinW = Math.min(130, rw - 16);
                    boolean pinHov = inRect(mouseX, mouseY, rx + 6, cy, pinW, 14) && inRect(mouseX, mouseY, rx, y, rw, h);
                    ManualTabletTheme.drawActionButton(g, rx + 6, cy, pinW, 14, pinHov, false, accent);
                    GCGuiTheme.drawScaledText(g, this.font, Component.translatable("manual.galacticraft.multiblock.pin"), rx + 6 + pinW / 2, cy + 4, 0xFFE2E8F0, 0.66F, 1, pinW - 6);
                    final ManualEntry pinEntry = selected;
                    addClampedZone(this.contentZones, rx + 6, cy, pinW, 14, rx + 2, y + 2, rw - 4, h - 4, () -> pinMultiblockToHud(pinEntry, mb));
                    cy += 20;
                } else if (page instanceof ManualPage.CraftingPage craftPage) {
                    cy += renderCraftingPage(g, craftPage, rx + 6, cy, rw - 14, mouseX, mouseY, rx, y, rw, h) + 8;
                } else if (page instanceof ManualPage.InfuserPage infPage) {
                    cy += renderInfuserPage(g, infPage, rx + 6, cy, rw - 14, accent, mouseX, mouseY, rx, y, rw, h) + 8;
                } else if (page instanceof ManualPage.PartMaterialPage matPage) {
                    cy += renderPartMaterialPage(g, matPage, rx + 6, cy, rw - 14, mouseX, mouseY, accent) + 8;
                } else if (page instanceof ManualPage.FlowchartPage flowPage) {
                    cy += renderFlowchartPage(g, flowPage, rx + 6, cy, rw - 14, accent, mouseX, mouseY, rx, y, rw, h) + 8;
                } else if (page instanceof ManualPage.TextPage textPage) {
                    cy += renderWorkshopTextPage(g, textPage, rx + 6, cy, rw - 14, accent) + 6;
                }
            }
            g.flush();
        } finally {
            g.disableScissor();
        }
        if (maxScroll > 1.0F) {
            ManualTabletTheme.drawScrollbar(g, rx + rw - 5, y + 2, h - 4, detailScroll / maxScroll, (float) h / contentTotalH, false, accent);
        }
    }

    private static boolean hasMultiblockPage(@NotNull ManualEntry entry) {
        for (ManualPage p : entry.pages()) {
            if (p instanceof ManualPage.Multiblock3DPage) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasHologramBlueprint(@NotNull ManualEntry entry) {
        for (ManualPage p : entry.pages()) {
            if (p instanceof ManualPage.Multiblock3DPage mb && mb.blueprintId().isPresent()) {
                return true;
            }
        }
        return false;
    }

    private void pinMultiblockToHud(@NotNull ManualEntry entry, @NotNull Multiblock3DRendererWidget mb) {
        TabletPreferences.setShowPinnedHud(true);
        if (ClientPlayNetworking.canSend(UpdateManualStatePayload.TYPE)) {
            ClientPlayNetworking.send(UpdateManualStatePayload.setPin(
                    new ManualReaderAttachment.PinnedMission(
                            entry.id(),
                            Component.translatable(entry.titleKey()).getString(),
                            mb.materialSummaryLines(),
                            mb.materialBlockIds(),
                            false
                    )
            ));
        }
    }

    private int estimateWorkshopHeight(ManualEntry entry, int availW) {
        int h = 24;
        for (ManualPage page : entry.pages()) {
            if (page instanceof ManualPage.Multiblock3DPage mbPage) {
                Multiblock3DRendererWidget mb = this.multiblockWidgets.computeIfAbsent(entry.id(), k -> new Multiblock3DRendererWidget(mbPage));
                h += mb.preferredHeight() + 24;
            } else if (page instanceof ManualPage.CraftingPage craftPage) {
                h += craftPage.captionKey().isEmpty() ? 86 : 98;
            } else if (page instanceof ManualPage.InfuserPage infPage) {
                h += infPage.processNoteKey().isEmpty() ? 66 : 78;
            } else if (page instanceof ManualPage.PartMaterialPage matPage) {
                if (matPage.includeFlightSimulator()) {
                    h += this.flightCalc.preferredHeight() + 10;
                }
                if (!matPage.materialIds().isEmpty()) {
                    h += 22 + matPage.materialIds().size() * 34;
                }
            } else if (page instanceof ManualPage.FlowchartPage flowPage) {
                int rows = flowPage.steps().size() > 3 ? 2 : 1;
                h += 24 + rows * 44 + (flowPage.captionKey().isEmpty() ? 6 : 16);
            } else if (page instanceof ManualPage.TextPage textPage) {
                h += 16 + this.font.split(Component.translatable(textPage.bodyKey()), Math.max(80, availW - 6)).size() * 10;
                if (!textPage.calloutKey().isEmpty()) {
                    h += 10 + this.font.split(Component.translatable(textPage.calloutKey()), Math.max(70, availW - 16)).size() * 9;
                }
                if (!textPage.showcaseItems().isEmpty()) {
                    h += 22;
                }
            }
        }
        return h + 16;
    }

    private int renderWorkshopTextPage(GuiGraphics g, ManualPage.TextPage page, int x, int y, int w, int accent) {
        int startY = y;
        if (!page.headingKey().isEmpty()) {
            GCGuiTheme.drawScaledText(g, this.font, Component.translatable(page.headingKey()), x + 2, y, GCGuiTheme.EMERALD, 0.78F, 0, w - 4);
            y += 12;
        }
        List<FormattedCharSequence> lines = this.font.split(Component.translatable(page.bodyKey()), Math.max(80, w - 6));
        for (FormattedCharSequence line : lines) {
            g.drawString(this.font, line, x + 2, y, 0xFFCBD5E1, false);
            y += 10;
        }
        if (!page.calloutKey().isEmpty()) {
            y += 3;
            int barCol = "warn".equalsIgnoreCase(page.calloutStyle()) ? GCGuiTheme.AMBER
                    : ("tip".equalsIgnoreCase(page.calloutStyle()) ? GCGuiTheme.EMERALD : accent);
            List<FormattedCharSequence> cLines = this.font.split(Component.translatable(page.calloutKey()), Math.max(70, w - 16));
            int cH = Math.max(14, cLines.size() * 9 + 6);
            g.fill(x + 2, y, x + w - 2, y + cH, 0x77060C16);
            g.fill(x + 2, y, x + 4, y + cH, barCol);
            int cy = y + 3;
            for (FormattedCharSequence cl : cLines) {
                g.drawString(this.font, cl, x + 8, cy, 0xFFE2E8F0, false);
                cy += 9;
            }
            y += cH + 3;
        }
        if (!page.showcaseItems().isEmpty()) {
            int ix = x + 2;
            for (ResourceLocation itemId : page.showcaseItems()) {
                if (ix + 18 > x + w - 2) {
                    break;
                }
                Item it = BuiltInRegistries.ITEM.get(itemId);
                if (it != Items.AIR) {
                    g.fill(ix, y, ix + 16, y + 16, 0xFF0E1726);
                    GCGuiTheme.drawOutline(g, ix, y, 16, 16, 0xFF2B3F59);
                    g.renderFakeItem(new ItemStack(it), ix, y);
                    ix += 19;
                }
            }
            y += 19;
        }
        return y - startY;
    }

    private int renderCraftingPage(GuiGraphics g, ManualPage.CraftingPage page, int x, int y, int w, int mouseX, int mouseY, int cx, int cy, int cw, int ch) {
        int boxH = page.captionKey().isEmpty() ? 78 : 90;
        g.fill(x, y, x + w, y + boxH, 0xCC09111E);
        GCGuiTheme.drawOutline(g, x, y, w, boxH, 0xFF28415C);
        GCGuiTheme.drawScaledText(g, this.font, Component.translatable(page.titleKey()), x + 6, y + 4, GCGuiTheme.AMBER, 0.74F, 0, w - 12);

        ClientLevel level = this.minecraft != null ? this.minecraft.level : null;
        Optional<RecipeHolder<?>> holderOpt = Optional.empty();
        if (level != null) {
            holderOpt = level.getRecipeManager().byKey(page.recipeId());
            if (holderOpt.isEmpty()) {
                Item targetItem = BuiltInRegistries.ITEM.get(page.recipeId());
                if (targetItem != Items.AIR) {
                    RegistryAccess access = level.registryAccess();
                    for (RecipeHolder<?> rh : level.getRecipeManager().getRecipes()) {
                        ItemStack res = rh.value().getResultItem(access);
                        if (!res.isEmpty() && res.is(targetItem) && !rh.value().getIngredients().isEmpty()) {
                            holderOpt = Optional.of(rh);
                            break;
                        }
                    }
                }
            }
        }

        int gx = x + 10;
        int gy = y + 17;
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                int sx = gx + c * 18;
                int sy = gy + r * 18;
                g.fill(sx, sy, sx + 16, sy + 16, 0xFF0E1726);
                GCGuiTheme.drawOutline(g, sx, sy, 16, 16, 0xFF2B3F59);
            }
        }
        boolean inClip = inRect(mouseX, mouseY, cx, cy, cw, ch);
        if (holderOpt.isPresent()) {
            Recipe<?> rec = holderOpt.get().value();
            RegistryAccess access = level.registryAccess();
            List<Ingredient> ings = rec.getIngredients();
            int cols = (rec instanceof ShapedRecipe shaped) ? shaped.getWidth() : 3;
            for (int i = 0; i < Math.min(9, ings.size()); i++) {
                ItemStack[] matching = ings.get(i).getItems();
                if (matching.length > 0) {
                    int r = i / Math.max(1, cols);
                    int c = i % Math.max(1, cols);
                    int idx = (int) (this.animSeconds * 0.8F) % matching.length;
                    int sx = gx + c * 18;
                    int sy = gy + r * 18;
                    g.renderFakeItem(matching[idx], sx, sy);
                    if (inClip && inRect(mouseX, mouseY, sx, sy, 16, 16)) {
                        this.pendingTooltip = List.of(matching[idx].getHoverName().getVisualOrderText());
                    }
                }
            }
            GCGuiTheme.drawScaledText(g, this.font, Component.literal("==>"), gx + 60, gy + 22, GCGuiTheme.CYAN, 0.86F, 0, 24);
            int ox = gx + 88;
            int oy = gy + 18;
            g.fill(ox - 2, oy - 2, ox + 18, oy + 18, 0xFF13273D);
            GCGuiTheme.drawOutline(g, ox - 2, oy - 2, 20, 20, GCGuiTheme.CYAN);
            ItemStack out = rec.getResultItem(access);
            g.renderFakeItem(out, ox, oy);
            g.renderItemDecorations(this.font, out, ox, oy);
            if (inClip && inRect(mouseX, mouseY, ox, oy, 16, 16)) {
                this.pendingTooltip = List.of(out.getHoverName().getVisualOrderText());
            }
            if (ox + 26 < x + w - 8) {
                GCGuiTheme.drawScaledText(g, this.font, out.getHoverName(), ox + 24, oy + 4, 0xFFFFFFFF, 0.68F, 0, x + w - ox - 30);
            }
        }
        if (!page.captionKey().isEmpty()) {
            GCGuiTheme.drawScaledText(g, this.font, Component.translatable(page.captionKey()), x + 8, y + boxH - 11, 0xFF94A3B8, 0.64F, 0, w - 16);
        }
        return boxH;
    }

    private int renderInfuserPage(GuiGraphics g, ManualPage.InfuserPage page, int x, int y, int w, int accent, int mouseX, int mouseY, int cx, int cy, int cw, int ch) {
        int boxH = page.processNoteKey().isEmpty() ? 58 : 70;
        g.fill(x, y, x + w, y + boxH, 0xCC09111E);
        GCGuiTheme.drawOutline(g, x, y, w, boxH, 0xFF28415C);
        g.fill(x, y, x + w, y + 1, accent);
        GCGuiTheme.drawScaledText(g, this.font, Component.translatable(page.titleKey()), x + 6, y + 4, accent, 0.74F, 0, w - 12);
        GCGuiTheme.drawScaledText(g, this.font, Component.translatable(page.machineKey()), x + 6, y + 14, 0xFF94A3B8, 0.62F, 0, w - 12);

        boolean inClip = inRect(mouseX, mouseY, cx, cy, cw, ch);
        int ix = x + 8;
        int iy = y + 28;
        for (int i = 0; i < page.inputItems().size(); i++) {
            Item inItem = BuiltInRegistries.ITEM.get(page.inputItems().get(i));
            ItemStack st = new ItemStack(inItem == Items.AIR ? Items.IRON_INGOT : inItem);
            g.fill(ix, iy, ix + 18, iy + 18, 0xFF0E1726);
            GCGuiTheme.drawOutline(g, ix, iy, 18, 18, 0xFF2B3F59);
            g.renderFakeItem(st, ix + 1, iy + 1);
            if (inClip && inRect(mouseX, mouseY, ix, iy, 18, 18)) {
                this.pendingTooltip = List.of(st.getHoverName().getVisualOrderText());
            }
            ix += 21;
            if (i < page.inputItems().size() - 1) {
                GCGuiTheme.drawScaledText(g, this.font, Component.literal("+"), ix - 2, iy + 5, 0xFF94A3B8, 0.74F, 1, 8);
                ix += 8;
            }
        }
        GCGuiTheme.drawScaledText(g, this.font, Component.literal("==>"), ix + 4, iy + 5, GCGuiTheme.EMERALD, 0.80F, 0, 22);
        int ox = ix + 28;
        Item outItem = BuiltInRegistries.ITEM.get(page.outputItem());
        ItemStack outStack = new ItemStack(outItem == Items.AIR ? Items.IRON_INGOT : outItem);
        g.fill(ox, iy - 1, ox + 20, iy + 19, 0xFF13273D);
        GCGuiTheme.drawOutline(g, ox, iy - 1, 20, 20, GCGuiTheme.EMERALD);
        g.renderFakeItem(outStack, ox + 2, iy + 1);
        if (inClip && inRect(mouseX, mouseY, ox, iy - 1, 20, 20)) {
            this.pendingTooltip = List.of(outStack.getHoverName().getVisualOrderText());
        }
        if (ox + 26 < x + w - 6) {
            GCGuiTheme.drawScaledText(g, this.font, outStack.getHoverName(), ox + 24, iy + 5, 0xFFFFFFFF, 0.68F, 0, x + w - ox - 30);
        }
        if (!page.processNoteKey().isEmpty()) {
            GCGuiTheme.drawScaledText(g, this.font, Component.translatable(page.processNoteKey()), x + 8, y + boxH - 11, 0xFFCBD5E1, 0.62F, 0, w - 16);
        }
        return boxH;
    }

    private int renderPartMaterialPage(GuiGraphics g, ManualPage.PartMaterialPage page, int x, int y, int w, int mouseX, int mouseY, int accent) {
        int startY = y;
        if (page.includeFlightSimulator()) {
            this.flightCalc.render(g, this.font, x, y, w, mouseX, mouseY);
            y += this.flightCalc.preferredHeight() + 6;
        }
        if (!page.materialIds().isEmpty()) {
            if (!page.titleKey().isEmpty()) {
                GCGuiTheme.drawScaledText(g, this.font, Component.translatable(page.titleKey()), x + 2, y, GCGuiTheme.AMBER, 0.76F, 0, w - 4);
                y += 13;
            }
            for (ResourceLocation matId : page.materialIds()) {
                Optional<RocketMaterialProfile> profOpt = RocketMaterialRegistry.getById(matId);
                g.fill(x, y, x + w, y + 30, 0xCC09111E);
                GCGuiTheme.drawOutline(g, x, y, w, 30, 0xFF28415C);
                if (profOpt.isPresent()) {
                    RocketMaterialProfile p = profOpt.get();
                    ItemStack icon = RocketMaterialRegistry.createDisplayStack(p);
                    g.fill(x + 4, y + 6, x + 22, y + 24, 0xFF101C2E);
                    GCGuiTheme.drawOutline(g, x + 4, y + 6, 18, 18, accent);
                    g.renderFakeItem(icon, x + 5, y + 7);
                    GCGuiTheme.drawScaledText(g, this.font, Component.literal(p.displayName()), x + 27, y + 5, 0xFFFFFFFF, 0.76F, 0, w - 34);
                    String stats = String.format(Locale.ROOT, "Massa %+.0f%% • Empuxo %+.0f%% • +%dK • %.1fx atm",
                            p.massModifier() * 100.0, p.thrustBonus() * 100.0, Math.round(p.thermalBonusKelvin()), p.pressureMultiplier());
                    GCGuiTheme.drawScaledText(g, this.font, Component.literal(stats), x + 27, y + 17, GCGuiTheme.CYAN, 0.62F, 0, w - 34);
                } else {
                    Item it = BuiltInRegistries.ITEM.get(matId);
                    ItemStack icon = new ItemStack(it == Items.AIR ? Items.IRON_INGOT : it);
                    g.renderFakeItem(icon, x + 5, y + 7);
                    GCGuiTheme.drawScaledText(g, this.font, icon.getHoverName(), x + 27, y + 10, 0xFFE2E8F0, 0.74F, 0, w - 34);
                }
                y += 34;
            }
        }
        return y - startY;
    }

    private int renderFlowchartPage(GuiGraphics g, ManualPage.FlowchartPage page, int x, int y, int w, int accent, int mouseX, int mouseY, int cx, int cy, int cw, int ch) {
        List<ManualPage.FlowchartPage.FlowStep> steps = page.steps();
        int total = steps.size();
        int perRow = total > 3 ? (int) Math.ceil(total / 2.0) : Math.max(1, total);
        int rows = total > 3 ? 2 : 1;
        int boxH = 22 + rows * 44 + (page.captionKey().isEmpty() ? 4 : 14);

        g.fill(x, y, x + w, y + boxH, 0xCC09111E);
        GCGuiTheme.drawOutline(g, x, y, w, boxH, 0xFF28415C);
        GCGuiTheme.drawScaledText(g, this.font, Component.translatable(page.titleKey()), x + 6, y + 4, accent, 0.74F, 0, w - 12);

        boolean inClip = inRect(mouseX, mouseY, cx, cy, cw, ch);
        int gap = 9;
        for (int row = 0; row < rows; row++) {
            int startIdx = row * perRow;
            int endIdx = Math.min(total, startIdx + perRow);
            int count = Math.max(1, endIdx - startIdx);
            int sw = Math.max(36, (w - 14 - (count - 1) * gap) / count);
            int sy = y + 17 + row * 44;
            for (int k = 0; k < count; k++) {
                int i = startIdx + k;
                ManualPage.FlowchartPage.FlowStep st = steps.get(i);
                int sx = x + 7 + k * (sw + gap);
                g.fill(sx, sy, sx + sw, sy + 38, 0xFF121E32);
                GCGuiTheme.drawOutline(g, sx, sy, sw, 38, st.accentColor() != 0 ? st.accentColor() : 0xFF334E6E);
                Item item = BuiltInRegistries.ITEM.get(st.iconItem());
                ItemStack stack = new ItemStack(item == Items.AIR ? Items.IRON_INGOT : item);
                g.renderFakeItem(stack, sx + sw / 2 - 8, sy + 2);
                GCGuiTheme.drawScaledText(g, this.font, Component.translatable(st.titleKey()), sx + sw / 2, sy + 20, 0xFFFFFFFF, 0.60F, 1, sw - 4);
                if (!st.detailKey().isEmpty()) {
                    GCGuiTheme.drawScaledText(g, this.font, Component.translatable(st.detailKey()), sx + sw / 2, sy + 29, 0xFF94A3B8, 0.54F, 1, sw - 4);
                }
                if (inClip && inRect(mouseX, mouseY, sx, sy, sw, 38)) {
                    List<FormattedCharSequence> tip = new ArrayList<>();
                    tip.add(Component.translatable(st.titleKey()).getVisualOrderText());
                    if (!st.detailKey().isEmpty()) {
                        tip.add(Component.translatable(st.detailKey()).getVisualOrderText());
                    }
                    this.pendingTooltip = tip;
                }
                if (i < total - 1 && k < count - 1) {
                    GCGuiTheme.drawScaledText(g, this.font, Component.literal("→"), sx + sw + gap / 2, sy + 15, accent, 0.76F, 1, gap);
                }
            }
        }
        if (!page.captionKey().isEmpty()) {
            GCGuiTheme.drawScaledText(g, this.font, Component.translatable(page.captionKey()), x + 8, y + boxH - 11, 0xFF94A3B8, 0.62F, 0, w - 16);
        }
        return boxH;
    }

    // =========================================================================
    // APP 4: ASTROCAM (LIVE VIEWFINDER LAUNCHER + EXPEDITION PHOTO GALLERY)
    // =========================================================================
    private void renderCameraApp(GuiGraphics g, int x, int y, int w, int h, int mouseX, int mouseY, int accent) {
        List<TabletPhotoAlbumManager.PhotoRecord> allPhotos = TabletPhotoAlbumManager.photos();

        // MODE 1: CAMERA LAUNCHER & OPTICAL CONTROLS
        if (!this.cameraGalleryMode) {
            int ctrlW = Math.min(168, Math.round(w * 0.44F));
            int prevW = w - ctrlW - 6;

            // Left: Viewfinder preview box (shows latest photo or current planet wallpaper!)
            ManualTabletTheme.drawBevelPane(g, x, y, prevW, h, 0xFF040811, accent);
            ResourceLocation previewTex = !allPhotos.isEmpty()
                    ? TabletPhotoAlbumManager.textureFor(allPhotos.getFirst().id())
                    : TabletPreferences.activeWallpaper().texture();
            if (previewTex != null) {
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
                g.blit(previewTex, x + 2, y + 2, prevW - 4, h - 4, 0, 0, 640, 360, 640, 360);
                RenderSystem.disableBlend();
            }
            g.fill(x + 2, y + 2, x + prevW - 2, y + h - 2, 0x44040812);
            if (this.camGrid) {
                g.fill(x + prevW / 3, y + 4, x + prevW / 3 + 1, y + h - 4, 0x38FFFFFF);
                g.fill(x + (prevW * 2) / 3, y + 4, x + (prevW * 2) / 3 + 1, y + h - 4, 0x38FFFFFF);
                g.fill(x + 4, y + h / 3, x + prevW - 4, y + h / 3 + 1, 0x38FFFFFF);
                g.fill(x + 4, y + (h * 2) / 3, x + prevW - 4, y + (h * 2) / 3 + 1, 0x38FFFFFF);
            }
            GCGuiTheme.drawScaledText(g, this.font, Component.translatable("manual.galacticraft.camera.ready_hint"), x + prevW / 2, y + h / 2 - 4, 0xFFFFFFFF, 0.78F, 1, prevW - 16);

            // Right: Optical Settings + Launch Fullscreen Camera Shutter (adaptive for compact heights)
            int cx = x + prevW + 6;
            ManualTabletTheme.drawBevelPane(g, cx, y, ctrlW, h, 0xDD0B1322, 0x667DA5D2);
            boolean tight = h < 155;
            int cy = y + (tight ? 5 : 8);
            GCGuiTheme.drawScaledText(g, this.font, Component.translatable("manual.galacticraft.camera.filter"), cx + 7, cy, 0xFF94A3B8, 0.66F, 0, ctrlW - 14);
            cy += tight ? 9 : 11;
            int fx = cx + 7;
            for (TabletPhotoAlbumManager.OpticalFilter f : TabletPhotoAlbumManager.OpticalFilter.values()) {
                int fw = Math.max(26, Math.round(this.font.width(f.label()) * 0.62F) + 7);
                if (fx + fw > cx + ctrlW - 6) {
                    fx = cx + 7;
                    cy += tight ? 13 : 15;
                }
                boolean act = f == this.camFilter;
                boolean hov = inRect(mouseX, mouseY, fx, cy, fw, 12);
                ManualTabletTheme.drawActionButton(g, fx, cy, fw, 12, hov, act, accent);
                GCGuiTheme.drawScaledText(g, this.font, Component.literal(f.label()), fx + fw / 2, cy + 3, 0xFFFFFFFF, 0.60F, 1, fw - 4);
                this.contentZones.add(new ClickZone(fx, cy, fw, 12, () -> this.camFilter = f));
                fx += fw + 3;
            }
            cy += tight ? 15 : 18;

            int btnY = y + h - (tight ? 20 : 24);
            int rowStep = tight ? 15 : 19;
            if (cy + 14 <= btnY) {
                drawCompactToggleRow(g, cx + 7, cy, ctrlW - 14, tight ? 13 : 16, Component.translatable("manual.galacticraft.camera.grid"), this.camGrid, () -> this.camGrid = !this.camGrid);
                cy += rowStep;
            }
            if (cy + 14 <= btnY) {
                drawCompactToggleRow(g, cx + 7, cy, ctrlW - 14, tight ? 13 : 16, Component.translatable("manual.galacticraft.camera.stamp"), this.camStamp, () -> this.camStamp = !this.camStamp);
                cy += rowStep;
            }
            if (cy + 14 <= btnY) {
                drawCompactToggleRow(g, cx + 7, cy, ctrlW - 14, tight ? 13 : 16, Component.translatable("manual.galacticraft.camera.selfie"), this.camSelfie, () -> this.camSelfie = !this.camSelfie);
            }

            int btnH = tight ? 16 : 18;
            boolean openHov = inRect(mouseX, mouseY, cx + 7, btnY, ctrlW - 14, btnH);
            ManualTabletTheme.drawActionButton(g, cx + 7, btnY, ctrlW - 14, btnH, openHov, true, accent);
            GCGuiTheme.drawScaledText(g, this.font, Component.translatable("manual.galacticraft.camera.launch_btn"), cx + ctrlW / 2, btnY + (btnH - 6) / 2, 0xFFFFFFFF, 0.72F, 1, ctrlW - 20);
            this.contentZones.add(new ClickZone(cx + 7, btnY, ctrlW - 14, btnH, () -> {
                AstroCamController.enter(this.camFilter, this.camGrid, this.camStamp, this.camSelfie);
            }));
            return;
        }

        // MODE 2A: SINGLE PHOTO FULL VIEWER (with Use as Tablet Wallpaper!)
        TabletPhotoAlbumManager.PhotoRecord openPhoto = TabletPhotoAlbumManager.byId(this.selectedPhotoId);
        if (openPhoto != null) {
            int infoW = Math.min(162, Math.round(w * 0.42F));
            int imgW = w - infoW - 6;
            ManualTabletTheme.drawBevelPane(g, x, y, imgW, h, 0xFF040811, accent);
            ResourceLocation tex = TabletPhotoAlbumManager.textureFor(openPhoto.id());
            if (tex != null) {
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
                g.blit(tex, x + 2, y + 2, imgW - 4, h - 4, 0, 0, 640, 360, 640, 360);
                RenderSystem.disableBlend();
            }
            if (openPhoto.stamped()) {
                g.fill(x + 6, y + h - 24, x + Math.min(imgW - 6, 174), y + h - 5, 0xBB050A14);
                g.fill(x + 6, y + h - 24, x + 8, y + h - 5, accent);
                GCGuiTheme.drawScaledText(g, this.font, Component.literal(openPhoto.planetName() + " • " + openPhoto.gravity() + " • " + openPhoto.temperature()), x + 11, y + h - 21, accent, 0.64F, 0, imgW - 20);
                GCGuiTheme.drawScaledText(g, this.font, Component.literal(openPhoto.coords() + " • " + openPhoto.solLabel()), x + 11, y + h - 12, 0xFFCBD5E1, 0.62F, 0, imgW - 20);
            }

            int ix = x + imgW + 6;
            ManualTabletTheme.drawBevelPane(g, ix, y, infoW, h, 0xDD0B1322, 0x667DA5D2);
            boolean backHov = inRect(mouseX, mouseY, ix + 6, y + 6, 62, 13);
            ManualTabletTheme.drawActionButton(g, ix + 6, y + 6, 62, 13, backHov, false, accent);
            GCGuiTheme.drawScaledText(g, this.font, Component.translatable("manual.galacticraft.camera.all_photos"), ix + 37, y + 10, 0xFFE2E8F0, 0.64F, 1, 56);
            this.contentZones.add(new ClickZone(ix + 6, y + 6, 62, 13, () -> this.selectedPhotoId = null));

            GCGuiTheme.drawScaledText(g, this.font, Component.literal(openPhoto.caption()), ix + 7, y + 25, 0xFFFFFFFF, 0.76F, 0, infoW - 14);
            GCGuiTheme.drawScaledText(g, this.font, Component.literal(openPhoto.planetName() + " • " + openPhoto.solLabel()), ix + 7, y + 36, accent, 0.66F, 0, infoW - 14);
            GCGuiTheme.drawScaledText(g, this.font, Component.literal(openPhoto.coords()), ix + 7, y + 47, 0xFFCBD5E1, 0.64F, 0, infoW - 14);
            GCGuiTheme.drawScaledText(g, this.font, Component.literal(openPhoto.gravity() + " • " + openPhoto.temperature()), ix + 7, y + 57, 0xFF94A3B8, 0.64F, 0, infoW - 14);

            // Set as Tablet Wallpaper button!
            boolean isCurrentWp = openPhoto.id().equals(TabletPreferences.customPhotoId());
            int wpBtnY = y + h - 42;
            boolean wpHov = inRect(mouseX, mouseY, ix + 6, wpBtnY, infoW - 12, 15);
            ManualTabletTheme.drawActionButton(g, ix + 6, wpBtnY, infoW - 12, 15, wpHov, true, isCurrentWp ? GCGuiTheme.EMERALD : accent);
            GCGuiTheme.drawScaledText(g, this.font, Component.translatable(isCurrentWp ? "manual.galacticraft.camera.wp_active" : "manual.galacticraft.camera.set_wp"), ix + infoW / 2, wpBtnY + 5, 0xFFFFFFFF, 0.64F, 1, infoW - 18);
            this.contentZones.add(new ClickZone(ix + 6, wpBtnY, infoW - 12, 15, () -> TabletPreferences.setCustomPhotoId(openPhoto.id())));

            // Favorite, Open Folder, Delete row
            int rowY = y + h - 22;
            int subW = (infoW - 18) / 3;
            boolean favHov = inRect(mouseX, mouseY, ix + 6, rowY, subW, 15);
            ManualTabletTheme.drawActionButton(g, ix + 6, rowY, subW, 15, favHov, openPhoto.favorite(), GCGuiTheme.AMBER);
            GCGuiTheme.drawScaledText(g, this.font, Component.literal(openPhoto.favorite() ? "★" : "☆"), ix + 6 + subW / 2, rowY + 4, 0xFFFDE047, 0.78F, 1, subW - 2);
            this.contentZones.add(new ClickZone(ix + 6, rowY, subW, 15, () -> TabletPhotoAlbumManager.toggleFavorite(openPhoto.id())));

            boolean dirHov = inRect(mouseX, mouseY, ix + 9 + subW, rowY, subW, 15);
            ManualTabletTheme.drawActionButton(g, ix + 9 + subW, rowY, subW, 15, dirHov, false, accent);
            GCGuiTheme.drawScaledText(g, this.font, Component.translatable("manual.galacticraft.camera.folder"), ix + 9 + subW + subW / 2, rowY + 5, 0xFFE2E8F0, 0.62F, 1, subW - 2);
            this.contentZones.add(new ClickZone(ix + 9 + subW, rowY, subW, 15, TabletPhotoAlbumManager::openAlbumFolder));

            boolean delHov = inRect(mouseX, mouseY, ix + 12 + subW * 2, rowY, subW, 15);
            ManualTabletTheme.drawActionButton(g, ix + 12 + subW * 2, rowY, subW, 15, delHov, false, 0xFFF87171);
            GCGuiTheme.drawScaledText(g, this.font, Component.translatable("manual.galacticraft.camera.delete"), ix + 12 + subW * 2 + subW / 2, rowY + 5, 0xFFFCA5A5, 0.62F, 1, subW - 2);
            this.contentZones.add(new ClickZone(ix + 12 + subW * 2, rowY, subW, 15, () -> {
                TabletPhotoAlbumManager.deletePhoto(openPhoto.id());
                this.selectedPhotoId = null;
            }));
            return;
        }

        // MODE 2B: GALLERY GRID
        List<TabletPhotoAlbumManager.PhotoRecord> filtered = allPhotos.stream()
                .filter(p -> "ALL".equals(this.galleryFilter) || ("FAV".equals(this.galleryFilter) ? p.favorite() : p.planetName().equals(this.galleryFilter)))
                .toList();

        // Filter bar
        int fx = x;
        String[] baseFilters = {"ALL", "FAV"};
        for (String f : baseFilters) {
            String lbl = "ALL".equals(f) ? "Todas" : "★ Favoritas";
            int fw = Math.round(this.font.width(lbl) * 0.68F) + 10;
            boolean act = f.equals(this.galleryFilter);
            ManualTabletTheme.drawActionButton(g, fx, y, fw, 13, inRect(mouseX, mouseY, fx, y, fw, 13), act, accent);
            GCGuiTheme.drawScaledText(g, this.font, Component.literal(lbl), fx + fw / 2, y + 4, 0xFFFFFFFF, 0.66F, 1, fw - 4);
            this.contentZones.add(new ClickZone(fx, y, fw, 13, () -> {
                this.galleryFilter = f;
                this.galleryScroll = 0.0F;
            }));
            fx += fw + 4;
        }

        int gridY = y + 18;
        int gridH = Math.max(30, h - 18);
        if (filtered.isEmpty()) {
            ManualTabletTheme.drawBevelPane(g, x, gridY, w, gridH, 0xAA08101C, 0x447DA5D2);
            GCGuiTheme.drawScaledText(g, this.font, Component.translatable("manual.galacticraft.camera.empty_gallery"), x + w / 2, gridY + gridH / 2 - 4, 0xFF94A3B8, 0.76F, 1, w - 20);
            return;
        }

        int cols = w >= 340 ? 3 : 2;
        int gap = 6;
        int cardW = (w - gap * (cols - 1) - 8) / cols;
        int cardH = 68;
        int rows = (filtered.size() + cols - 1) / cols;
        int totalH = rows * (cardH + gap);
        float maxScroll = Math.max(0.0F, totalH - gridH);
        this.galleryScroll = Mth.clamp(this.galleryScroll, 0.0F, maxScroll);

        g.flush();
        g.enableScissor(x, gridY, x + w, gridY + gridH);
        try {
            for (int i = 0; i < filtered.size(); i++) {
                TabletPhotoAlbumManager.PhotoRecord ph = filtered.get(i);
                int col = i % cols;
                int row = i / cols;
                int cx = x + col * (cardW + gap);
                int cy = gridY + row * (cardH + gap) - Math.round(this.galleryScroll);
                if (cy + cardH < gridY || cy > gridY + gridH) {
                    continue;
                }
                boolean hov = inRect(mouseX, mouseY, cx, cy, cardW, cardH) && inRect(mouseX, mouseY, x, gridY, w, gridH);
                ManualTabletTheme.drawBevelPane(g, cx, cy, cardW, cardH, 0xDD0B1322, hov ? accent : 0x667DA5D2);
                ResourceLocation tex = TabletPhotoAlbumManager.textureFor(ph.id());
                if (tex != null) {
                    RenderSystem.enableBlend();
                    RenderSystem.defaultBlendFunc();
                    g.blit(tex, cx + 2, cy + 2, cardW - 4, cardH - 20, 0, 0, 640, 360, 640, 360);
                    RenderSystem.disableBlend();
                }
                if (ph.favorite()) {
                    GCGuiTheme.drawScaledText(g, this.font, Component.literal("★"), cx + cardW - 8, cy + 4, 0xFFFDE047, 0.74F, 1, 10);
                }
                GCGuiTheme.drawScaledText(g, this.font, Component.literal(ph.caption()), cx + 5, cy + cardH - 14, 0xFFFFFFFF, 0.64F, 0, cardW - 10);
                addClampedZone(this.contentZones, cx, cy, cardW, cardH, x, gridY, w, gridH, () -> this.selectedPhotoId = ph.id());
            }
            g.flush();
        } finally {
            g.disableScissor();
        }
        if (maxScroll > 1.0F) {
            ManualTabletTheme.drawScrollbar(g, x + w - 5, gridY, gridH, this.galleryScroll / maxScroll, (float) gridH / totalH, false, accent);
        }
    }

    // =========================================================================
    // APP 5B: FLIGHT OPS — REMOTE TELEMETRY, ANTENNA SLOT, DISASTERS & LAUNCH
    // =========================================================================
    private DataPadFlightOpsData readLocalDataPadOps() {
        Minecraft mc = this.minecraft;
        if (mc == null || mc.player == null) {
            return DataPadFlightOpsData.EMPTY;
        }
        ItemStack main = mc.player.getMainHandItem();
        if (main.getItem() instanceof AerospaceManualItem) {
            return main.getOrDefault(GCDataComponents.DATAPAD_FLIGHT_OPS, DataPadFlightOpsData.EMPTY);
        }
        ItemStack off = mc.player.getOffhandItem();
        if (off.getItem() instanceof AerospaceManualItem) {
            return off.getOrDefault(GCDataComponents.DATAPAD_FLIGHT_OPS, DataPadFlightOpsData.EMPTY);
        }
        var inv = mc.player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.getItem() instanceof AerospaceManualItem) {
                return st.getOrDefault(GCDataComponents.DATAPAD_FLIGHT_OPS, DataPadFlightOpsData.EMPTY);
            }
        }
        return DataPadFlightOpsData.EMPTY;
    }

    private boolean isFlightOpsUnlockedClient() {
        Minecraft mc = this.minecraft;
        if (mc != null && mc.player != null && mc.player.isCreative()) {
            return true;
        }
        FlightOpsSnapshotPayload snap = ClientFlightOpsState.getLatest();
        if (snap != null && snap.researchUnlocked()) {
            return true;
        }
        return ClientResearchCache.isUnlocked(FlightOpsService.REQUIRED_RESEARCH_NODE);
    }

    private int findNextInventoryAntennaSlot(int currentTier) {
        Minecraft mc = this.minecraft;
        if (mc == null || mc.player == null) {
            return -1;
        }
        var inv = mc.player.getInventory();
        int bestSlot = -1;
        int bestTier = -1;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (!st.isEmpty() && st.getItem() instanceof DataPadAntennaItem ant && ant.getTierLevel() != currentTier) {
                if (ant.getTierLevel() > bestTier) {
                    bestTier = ant.getTierLevel();
                    bestSlot = i;
                }
            }
        }
        return bestSlot;
    }

    private static String antennaRangeLabel(int tier) {
        return switch (tier) {
            case 1 -> "Mk I (512b)";
            case 2 -> "Mk II (Dimensão)";
            case 3 -> "Mk III (Interpl.)";
            default -> "Sem Antena";
        };
    }

    private static String formatGj(long gj) {
        if (gj >= 1_000_000L) {
            return String.format(Locale.ROOT, "%.2fM", gj / 1_000_000.0);
        }
        if (gj >= 1_000L) {
            return String.format(Locale.ROOT, "%.1fk", gj / 1_000.0);
        }
        return Long.toString(gj);
    }

    private void renderFlightOpsApp(GuiGraphics g, int x, int y, int w, int h, int mouseX, int mouseY, int accent) {
        FlightOpsSnapshotPayload snap = ClientFlightOpsState.getLatest();
        DataPadFlightOpsData localOps = this.readLocalDataPadOps();
        int antennaTier = snap != null ? snap.installedAntennaTier() : localOps.antennaTier();
        boolean unlocked = this.isFlightOpsUnlockedClient();

        // Top Bar (h=24): Dedicated Antenna Slot (left) + Local Planet Forecast & Sync (right)
        int topH = 24;
        int antW = Math.min(176, Math.round(w * 0.46F));
        ManualTabletTheme.drawBevelPane(g, x, y, antW, topH, 0xDD0B1322, antennaTier > 0 ? GCGuiTheme.EMERALD : 0x667DA5D2);

        int slotBtnW = antennaTier > 0 ? (antW - 34) : (antW - 6);
        int nextInvAntSlot = this.findNextInventoryAntennaSlot(antennaTier);
        boolean slotHov = inRect(mouseX, mouseY, x + 3, y + 3, slotBtnW, 18);
        g.fill(x + 3, y + 3, x + 3 + slotBtnW, y + 21, slotHov ? 0xFF192B42 : 0xFF070D17);
        GCGuiTheme.drawOutline(g, x + 3, y + 3, slotBtnW, 18, antennaTier > 0 ? GCGuiTheme.CYAN : (nextInvAntSlot >= 0 ? GCGuiTheme.AMBER_HOT : 0xFF334155));

        if (antennaTier > 0) {
            g.renderItem(new ItemStack(GCItems.getDataPadAntennaItem(antennaTier)), x + 4, y + 4);
            GCGuiTheme.drawScaledText(g, this.font, Component.literal("Antena " + antennaRangeLabel(antennaTier)), x + 22, y + 8, 0xFFFFFFFF, 0.66F, 0, slotBtnW - 24);
        } else {
            String emptyTxt = nextInvAntSlot >= 0 ? "+ Instalar Antena do Inv." : "Slot Antena Vazio (Mk I-III)";
            GCGuiTheme.drawScaledText(g, this.font, Component.literal(emptyTxt), x + 7, y + 8, nextInvAntSlot >= 0 ? GCGuiTheme.AMBER_HOT : 0xFF94A3B8, 0.66F, 0, slotBtnW - 8);
        }
        if (nextInvAntSlot >= 0) {
            final int installSlot = nextInvAntSlot;
            this.contentZones.add(new ClickZone(x + 3, y + 3, slotBtnW, 18, () -> ClientPlayNetworking.send(FlightOpsActionPayload.installAntenna(installSlot))));
        }
        if (antennaTier > 0) {
            int remX = x + antW - 29;
            boolean remHov = inRect(mouseX, mouseY, remX, y + 3, 26, 18);
            ManualTabletTheme.drawActionButton(g, remX, y + 3, 26, 18, remHov, false, GCGuiTheme.CORAL);
            GCGuiTheme.drawScaledText(g, this.font, Component.literal("Rem"), remX + 13, y + 9, 0xFFFFFFFF, 0.64F, 1, 22);
            this.contentZones.add(new ClickZone(remX, y + 3, 26, 18, () -> ClientPlayNetworking.send(FlightOpsActionPayload.removeAntenna())));
        }

        int fcX = x + antW + 4;
        int fcW = w - antW - 4;
        int localCat = snap != null ? snap.localDisasterCategory() : 0;
        String localFc = (snap != null && !snap.localDisasterSummary().isEmpty())
                ? snap.localDisasterSummary()
                : (antennaTier > 0 ? "Clima Local: Aguardando Sync..." : "Instale Antena p/ Previsão Cat I-IV");
        ManualTabletTheme.drawBevelPane(g, fcX, y, fcW, topH, 0xDD0B1322, localCat > 0 ? GCGuiTheme.AMBER_HOT : 0x667DA5D2);
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(localFc), fcX + 6, y + 8,
                localCat >= 3 ? GCGuiTheme.CORAL : (localCat > 0 ? GCGuiTheme.AMBER_HOT : GCGuiTheme.CYAN), 0.66F, 0, fcW - 56);
        int syncW = 44;
        int syncX = fcX + fcW - syncW - 3;
        boolean syncHov = inRect(mouseX, mouseY, syncX, y + 3, syncW, 18);
        ManualTabletTheme.drawActionButton(g, syncX, y + 3, syncW, 18, syncHov, false, accent);
        GCGuiTheme.drawScaledText(g, this.font, Component.translatable("manual.galacticraft.flight_ops.sync"), syncX + syncW / 2, y + 9, 0xFFFFFFFF, 0.66F, 1, syncW - 4);
        this.contentZones.add(new ClickZone(syncX, y + 3, syncW, 18, ClientFlightOpsState::requestRefreshNow));

        int bodyTop = y + topH + 4;
        int bodyHeight = Math.max(40, h - topH - 4);

        // Endgame Research Lock Screen
        if (!unlocked) {
            ManualTabletTheme.drawBevelPane(g, x, bodyTop, w, bodyHeight, 0xDD0B1322, GCGuiTheme.AMBER_HOT);
            GCGuiTheme.drawScaledText(g, this.font, Component.translatable("manual.galacticraft.flight_ops.locked_title"), x + w / 2, bodyTop + 16, GCGuiTheme.AMBER_HOT, 0.86F, 1, w - 16);
            GCGuiTheme.drawScaledText(g, this.font, Component.translatable("manual.galacticraft.flight_ops.locked_desc"), x + w / 2, bodyTop + 32, 0xFFCBD5E1, 0.70F, 1, w - 20);
            GCGuiTheme.drawScaledText(g, this.font, Component.literal("Pesquisa: Quantum Telemetry & Archive Cores (Era 5)"), x + w / 2, bodyTop + 46, GCGuiTheme.CYAN, 0.72F, 1, w - 20);
            int btnW = 132;
            int btnX = x + (w - btnW) / 2;
            int btnY = bodyTop + Math.min(bodyHeight - 24, 66);
            boolean btnHov = inRect(mouseX, mouseY, btnX, btnY, btnW, 18);
            ManualTabletTheme.drawActionButton(g, btnX, btnY, btnW, 18, btnHov, true, accent);
            GCGuiTheme.drawScaledText(g, this.font, Component.translatable("manual.galacticraft.flight_ops.open_research"), btnX + btnW / 2, btnY + 6, 0xFFFFFFFF, 0.70F, 1, btnW - 8);
            this.contentZones.add(new ClickZone(btnX, btnY, btnW, 18, () -> navigateTo(TabletApp.RESEARCH)));
            return;
        }

        // Main 2-column Flight Ops Layout: Left Paired Terminals List | Right Live Telemetry & Remote Command
        int listW = Math.min(148, Math.round(w * 0.38F));
        int detailX = x + listW + 4;
        int detailW = w - listW - 4;
        ManualTabletTheme.drawBevelPane(g, x, bodyTop, listW, bodyHeight, 0xDD0B1322, 0x667DA5D2);
        ManualTabletTheme.drawBevelPane(g, detailX, bodyTop, detailW, bodyHeight, 0xDD0B1322, 0x667DA5D2);

        List<FlightOpsSnapshotPayload.TerminalTelemetry> terminals = snap != null ? snap.terminals() : List.of();
        if (terminals.isEmpty()) {
            GCGuiTheme.drawScaledText(g, this.font, Component.translatable("manual.galacticraft.flight_ops.no_paired"), x + listW / 2, bodyTop + 26, 0xFF94A3B8, 0.68F, 1, listW - 10);
            GCGuiTheme.drawScaledText(g, this.font, Component.translatable("manual.galacticraft.flight_ops.pair_hint"), detailX + detailW / 2, bodyTop + 32, GCGuiTheme.CYAN, 0.72F, 1, detailW - 16);
            GCGuiTheme.drawScaledText(g, this.font, Component.translatable("manual.galacticraft.flight_ops.pair_hint_sub"), detailX + detailW / 2, bodyTop + 46, 0xFFCBD5E1, 0.66F, 1, detailW - 16);
            return;
        }

        this.flightOpsSelectedIdx = Mth.clamp(this.flightOpsSelectedIdx, 0, terminals.size() - 1);
        int rowH = 22;
        int rowGap = 2;
        int totalListH = terminals.size() * (rowH + rowGap) + 4;
        int maxListScroll = Math.max(0, totalListH - (bodyHeight - 6));
        this.flightOpsListScroll = Mth.clamp(this.flightOpsListScroll, 0.0F, maxListScroll);

        g.enableScissor(x + 2, bodyTop + 2, x + listW - 2, bodyTop + bodyHeight - 2);
        try {
            for (int i = 0; i < terminals.size(); i++) {
                FlightOpsSnapshotPayload.TerminalTelemetry t = terminals.get(i);
                int ry = bodyTop + 3 + i * (rowH + rowGap) - Math.round(this.flightOpsListScroll);
                if (ry + rowH < bodyTop || ry > bodyTop + bodyHeight) {
                    continue;
                }
                boolean sel = i == this.flightOpsSelectedIdx;
                boolean hov = inRect(mouseX, mouseY, x + 3, ry, listW - 6, rowH) && inRect(mouseX, mouseY, x + 2, bodyTop + 2, listW - 4, bodyHeight - 4);
                int ledCol = t.launching() ? GCGuiTheme.AMBER_HOT : (t.online() && t.inRange() ? GCGuiTheme.EMERALD : (t.online() ? GCGuiTheme.AMBER : GCGuiTheme.CORAL));
                g.fill(x + 3, ry, x + listW - 3, ry + rowH, sel ? ManualTabletTheme.withAlpha(accent, 0x42) : (hov ? 0x26FFFFFF : 0x88060B15));
                GCGuiTheme.drawOutline(g, x + 3, ry, listW - 6, rowH, sel ? accent : 0x33FFFFFF);
                g.fill(x + 4, ry + 1, x + 6, ry + rowH - 1, ledCol);

                String tag = DataPadFlightOpsData.KIND_VEHICLE.equals(t.kind()) ? "[V]"
                        : (DataPadFlightOpsData.KIND_LANDING.equals(t.kind()) ? "[P]" : "[H]");
                GCGuiTheme.drawScaledText(g, this.font, Component.literal(tag + " " + t.name()), x + 9, ry + 3, 0xFFFFFFFF, 0.66F, 0, listW - 32);
                String freqSub = "#" + t.frequency() + " · " + (t.inRange() ? ("Mk" + t.effectiveLinkTier()) : "OFF");
                GCGuiTheme.drawScaledText(g, this.font, Component.literal(freqSub), x + 9, ry + 13, ledCol, 0.60F, 0, listW - 16);

                final int idx = i;
                addClampedZone(this.contentZones, x + 3, ry, listW - 6, rowH, x + 2, bodyTop + 2, listW - 4, bodyHeight - 4, () -> this.flightOpsSelectedIdx = idx);
            }
            g.flush();
        } finally {
            g.disableScissor();
        }

        // Right Detail Telemetry Panel
        FlightOpsSnapshotPayload.TerminalTelemetry sel = terminals.get(this.flightOpsSelectedIdx);
        int dx = detailX + 6;
        int dw = detailW - 12;
        int dy = bodyTop + 5;

        String kindTitle = DataPadFlightOpsData.KIND_VEHICLE.equals(sel.kind()) ? "VEHICLE PAD"
                : (DataPadFlightOpsData.KIND_LANDING.equals(sel.kind()) ? "LANDING PAD" : "HANGAR");
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(sel.name() + "  #" + sel.frequency()), dx, dy, 0xFFFFFFFF, 0.78F, 0, dw - 58);
        String linkTag = sel.inRange() ? ("LINK Mk " + "I".repeat(Math.max(1, sel.effectiveLinkTier()))) : "SEM LINK";
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(linkTag), dx + dw, dy + 1, sel.inRange() ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL, 0.66F, 2, 56);
        dy += 11;

        String distStr = sel.distanceBlocks() >= 0 ? (sel.distanceBlocks() + "b") : "Interplanetário";
        String meta = kindTitle + " • " + sel.dimension().getPath() + " • " + distStr + " • Plat. Mk" + sel.platformTelemetryTier();
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(meta), dx, dy, 0xFF94A3B8, 0.62F, 0, dw);
        dy += 10;

        // Bar 1: 64-bit TRE Energy (no 16-bit truncation!)
        long capGj = Math.max(sel.energyCapacityGj(), sel.energyGj());
        float eFrac = capGj > 0L ? Mth.clamp((float) ((double) sel.energyGj() / (double) capGj), 0.0F, 1.0F) : 0.0F;
        g.fill(dx, dy, dx + dw, dy + 11, 0xFF0A111D);
        GCGuiTheme.drawOutline(g, dx, dy, dw, 11, 0xFF334155);
        if (sel.inRange() && eFrac > 0.0F) {
            g.fill(dx + 1, dy + 1, dx + 1 + Math.round((dw - 2) * eFrac), dy + 10, 0xCCFAC815);
        }
        String eText = sel.inRange()
                ? (sel.energyCapacityGj() > 0L ? ("TRE: " + formatGj(sel.energyGj()) + " / " + formatGj(sel.energyCapacityGj()) + " GJ") : ("TRE Foguete: " + formatGj(sel.energyGj()) + " GJ"))
                : "TRE: ---";
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(eText), dx + dw / 2, dy + 3, 0xFFFFFFFF, 0.64F, 1, dw - 6);
        dy += 14;

        // Bar 2: Fuel % (Rocket) or Battery % + Integrity % (Vehicle)
        boolean isVehicle = DataPadFlightOpsData.KIND_VEHICLE.equals(sel.kind());
        float fFrac = sel.inRange() ? Mth.clamp(sel.fuelPercent() / 100.0F, 0.0F, 1.0F) : 0.0F;
        g.fill(dx, dy, dx + dw, dy + 11, 0xFF0A111D);
        GCGuiTheme.drawOutline(g, dx, dy, dw, 11, 0xFF334155);
        if (sel.inRange() && fFrac > 0.0F) {
            g.fill(dx + 1, dy + 1, dx + 1 + Math.round((dw - 2) * fFrac), dy + 10, isVehicle ? 0xCC22D3EE : 0xCCF59E0B);
        }
        String fText;
        if (!sel.inRange()) {
            fText = isVehicle ? "Veículo: ---" : "Propelente: ---";
        } else if (isVehicle) {
            fText = sel.unitDocked() ? ("Bateria: " + sel.fuelPercent() + "% • Integridade: " + sel.integrityPercent() + "%") : "Nenhum veículo estacionado";
        } else {
            String delugeTxt = sel.delugeWaterCapacity() > 0L ? (" • Água: " + (sel.delugeWaterDroplets() / 81_000L) + "/" + (sel.delugeWaterCapacity() / 81_000L) + "B") : "";
            fText = "Propelente: " + sel.fuelPercent() + "%" + delugeTxt;
        }
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(fText), dx + dw / 2, dy + 3, 0xFFFFFFFF, 0.64F, 1, dw - 6);
        dy += 14;

        // Status & Disaster Forecast lines
        int stCol = sel.launching() ? GCGuiTheme.AMBER_HOT : (sel.canRemoteLaunch() ? GCGuiTheme.EMERALD : (sel.inRange() ? GCGuiTheme.CYAN : GCGuiTheme.CORAL));
        GCGuiTheme.drawScaledText(g, this.font, Component.literal("Status: " + sel.statusLine()), dx, dy, stCol, 0.66F, 0, dw);
        dy += 10;
        if (!sel.disasterForecast().isEmpty()) {
            int dCol = sel.disasterCategory() >= 3 ? GCGuiTheme.CORAL : (sel.disasterCategory() > 0 ? GCGuiTheme.AMBER_HOT : GCGuiTheme.EMERALD);
            GCGuiTheme.drawScaledText(g, this.font, Component.literal("Clima Pad: " + sel.disasterForecast()), dx, dy, dCol, 0.64F, 0, dw);
        }

        // Bottom Remote Command Buttons
        int btnY = bodyTop + bodyHeight - 20;
        int unpairW = 64;
        int launchW = dw - unpairW - 4;
        if (!isVehicle) {
            boolean abortMode = sel.launching() && sel.inRange();
            boolean launchEnabled = abortMode || (sel.inRange() && sel.canRemoteLaunch());
            boolean lHov = launchEnabled && inRect(mouseX, mouseY, dx, btnY, launchW, 16);
            int lAcc = abortMode ? GCGuiTheme.CORAL : (launchEnabled ? GCGuiTheme.EMERALD : 0xFF334155);
            ManualTabletTheme.drawActionButton(g, dx, btnY, launchW, 16, lHov, launchEnabled, lAcc);
            Component lLbl = Component.translatable(abortMode ? "manual.galacticraft.flight_ops.abort_launch" : "manual.galacticraft.flight_ops.remote_launch");
            GCGuiTheme.drawScaledText(g, this.font, lLbl, dx + launchW / 2, btnY + 5, launchEnabled ? 0xFFFFFFFF : 0xFF64748B, 0.68F, 1, launchW - 6);
            if (launchEnabled) {
                final ResourceLocation tDim = sel.dimension();
                final net.minecraft.core.BlockPos tPos = sel.pos();
                this.contentZones.add(new ClickZone(dx, btnY, launchW, 16, () -> ClientPlayNetworking.send(
                        abortMode ? FlightOpsActionPayload.remoteAbort(tDim, tPos) : FlightOpsActionPayload.remoteLaunch(tDim, tPos))));
            }
        } else {
            g.fill(dx, btnY, dx + launchW, btnY + 16, 0x66060B15);
            GCGuiTheme.drawOutline(g, dx, btnY, launchW, 16, 0x337DA5D2);
            GCGuiTheme.drawScaledText(g, this.font, Component.literal("Telemetria de Serviço Ativa"), dx + launchW / 2, btnY + 5, 0xFF94A3B8, 0.64F, 1, launchW - 6);
        }

        int uX = dx + launchW + 4;
        boolean uHov = inRect(mouseX, mouseY, uX, btnY, unpairW, 16);
        ManualTabletTheme.drawActionButton(g, uX, btnY, unpairW, 16, uHov, false, GCGuiTheme.CORAL);
        GCGuiTheme.drawScaledText(g, this.font, Component.translatable("manual.galacticraft.flight_ops.unpair"), uX + unpairW / 2, btnY + 5, 0xFFFFFFFF, 0.66F, 1, unpairW - 4);
        final ResourceLocation uDim = sel.dimension();
        final net.minecraft.core.BlockPos uPos = sel.pos();
        this.contentZones.add(new ClickZone(uX, btnY, unpairW, 16, () -> ClientPlayNetworking.send(FlightOpsActionPayload.unpairTerminal(uDim, uPos))));
    }

    // =========================================================================
    // APP 6: SETTINGS (8 REAL IMAGE WALLPAPERS, 7 ACCENTS, HUD TOGGLES, ABOUT)
    // =========================================================================
    private void renderSettingsApp(GuiGraphics g, int x, int y, int w, int h, int mouseX, int mouseY, int accent) {
        int leftW = Math.min(114, Math.round(w * 0.28F));
        ManualTabletTheme.drawBevelPane(g, x, y, leftW, h, 0xDD0B1322, 0x667DA5D2);
        String[] tabKeys = {
                "manual.galacticraft.settings.appearance",
                "manual.galacticraft.settings.hud",
                "manual.galacticraft.settings.about",
                "manual.galacticraft.settings.antenna"
        };
        for (int i = 0; i < tabKeys.length; i++) {
            int ty = y + 5 + i * 20;
            boolean act = this.settingsSubTab == i;
            boolean hov = inRect(mouseX, mouseY, x + 4, ty, leftW - 8, 17);
            g.fill(x + 4, ty, x + leftW - 4, ty + 17, act ? ManualTabletTheme.withAlpha(accent, 0x44) : (hov ? 0x2AFFFFFF : 0x55060B14));
            GCGuiTheme.drawOutline(g, x + 4, ty, leftW - 8, 17, act ? accent : 0x33FFFFFF);
            GCGuiTheme.drawScaledText(g, this.font, Component.translatable(tabKeys[i]), x + 8, ty + 6, act ? 0xFFFFFFFF : 0xFFCBD5E1, 0.68F, 0, leftW - 16);
            final int idx = i;
            this.contentZones.add(new ClickZone(x + 4, ty, leftW - 8, 17, () -> this.settingsSubTab = idx));
        }

        int rx = x + leftW + 6;
        int rw = w - leftW - 6;
        ManualTabletTheme.drawBevelPane(g, rx, y, rw, h, 0xDD0B1322, 0x667DA5D2);

        if (this.settingsSubTab == 0) {
            GCGuiTheme.drawScaledText(g, this.font, Component.translatable("manual.galacticraft.settings.wallpapers"), rx + 8, y + 7, 0xFF94A3B8, 0.68F, 0, rw - 16);
            int cols = 4;
            int gap = 5;
            int swW = (rw - 16 - gap * (cols - 1)) / cols;
            int swH = Math.min(32, Math.max(18, (h - 86) / 2));
            for (int i = 0; i < TabletPreferences.WALLPAPERS.size(); i++) {
                TabletPreferences.WallpaperPreset wp = TabletPreferences.WALLPAPERS.get(i);
                int sx = rx + 8 + (i % cols) * (swW + gap);
                int sy = y + 18 + (i / cols) * (swH + gap);
                boolean act = wp.id().equals(TabletPreferences.wallpaperId());
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
                g.blit(wp.texture(), sx, sy, swW, swH, 0, 0, 640, 360, 640, 360);
                RenderSystem.disableBlend();
                g.fillGradient(sx, sy + swH / 2, sx + swW, sy + swH, 0x00000000, 0xBB000000);
                GCGuiTheme.drawOutline(g, sx, sy, swW, swH, act ? accent : 0x66CBD5E1);
                GCGuiTheme.drawScaledText(g, this.font, Component.translatable(wp.labelKey()), sx + 3, sy + swH - 8, 0xFFFFFFFF, 0.58F, 0, swW - 6);
                this.contentZones.add(new ClickZone(sx, sy, swW, swH, () -> TabletPreferences.setWallpaperId(wp.id())));
            }

            int accY = y + 22 + (swH + gap) * 2;
            GCGuiTheme.drawScaledText(g, this.font, Component.translatable("manual.galacticraft.settings.accent"), rx + 8, accY, 0xFF94A3B8, 0.68F, 0, rw - 16);
            int dotY = accY + 10;
            for (int i = 0; i < TabletPreferences.ACCENT_PALETTE.length; i++) {
                int col = TabletPreferences.ACCENT_PALETTE[i];
                int dx = rx + 8 + i * 20;
                boolean act = col == TabletPreferences.accentColor();
                g.fill(dx, dotY, dx + 14, dotY + 14, col);
                GCGuiTheme.drawOutline(g, dx - 1, dotY - 1, 16, 16, act ? 0xFFFFFFFF : 0xFF090E17);
                this.contentZones.add(new ClickZone(dx - 1, dotY - 1, 16, 16, () -> TabletPreferences.setAccentColor(col)));
            }

            int compY = dotY + 19;
            if (compY + 15 < y + h) {
                drawCompactToggleRow(g, rx + 8, compY, rw - 16, 15, Component.translatable("manual.galacticraft.settings.compact"), TabletPreferences.compactLayout(), () -> {
                    TabletPreferences.setCompactLayout(!TabletPreferences.compactLayout());
                    computeLayout();
                });
            }
        } else if (this.settingsSubTab == 1) {
            int cy = y + 10;
            cy = drawSettingsToggleRow(g, rx + 8, cy, rw - 16, Component.translatable("manual.galacticraft.settings.pinned_hud"), TabletPreferences.showPinnedHud(), () -> TabletPreferences.setShowPinnedHud(!TabletPreferences.showPinnedHud()));
            cy = drawSettingsToggleRow(g, rx + 8, cy, rw - 16, Component.translatable("manual.galacticraft.settings.tooltip_hint"), TabletPreferences.tooltipKeyHint(), () -> TabletPreferences.setTooltipKeyHint(!TabletPreferences.tooltipKeyHint()));
            cy = drawSettingsToggleRow(g, rx + 8, cy, rw - 16, Component.translatable("manual.galacticraft.settings.ui_sounds"), TabletPreferences.uiSounds(), () -> TabletPreferences.setUiSounds(!TabletPreferences.uiSounds()));
            drawSettingsToggleRow(g, rx + 8, cy, rw - 16, Component.translatable("manual.galacticraft.settings.compact"), TabletPreferences.compactLayout(), () -> {
                TabletPreferences.setCompactLayout(!TabletPreferences.compactLayout());
                computeLayout();
            });
        } else if (this.settingsSubTab == 2) {
            int cy = y + 10;
            cy = drawAboutRow(g, rx + 8, cy, rw - 16, "Modelo", "Aerospace Pad Mk.V", 0xFFFFFFFF);
            cy = drawAboutRow(g, rx + 8, cy, rw - 16, "Sistema", "GC-OS 5.0 (MC 1.21.1 Fabric)", accent);
            cy = drawAboutRow(g, rx + 8, cy, rw - 16, "Progresso", "Era " + getCurrentEra() + " • " + countCompletedMissionsTotal() + "/" + ManualProgressionCatalog.totalMissionCount() + " Missões", GCGuiTheme.EMERALD);
            cy = drawAboutRow(g, rx + 8, cy, rw - 16, "Pesquisa", ClientResearchCache.unlockedNodes().size() + "/" + ResearchCatalog.totalNodeCount() + " Nós • " + ClientResearchCache.sciencePoints() + " SP", 0xFFF472B6);
            drawAboutRow(g, rx + 8, cy, rw - 16, "AstroCam", TabletPhotoAlbumManager.photos().size() + " Foto(s) Salvas", 0xFF7DD3FC);
        } else {
            DataPadFlightOpsData ops = this.readLocalDataPadOps();
            int antTier = ops.antennaTier();
            int cy = y + 8;
            GCGuiTheme.drawScaledText(g, this.font, Component.translatable("manual.galacticraft.settings.antenna_header"), rx + 8, cy, GCGuiTheme.CYAN, 0.74F, 0, rw - 16);
            cy += 14;
            g.fill(rx + 8, cy, rx + rw - 8, cy + 24, 0x99060B15);
            GCGuiTheme.drawOutline(g, rx + 8, cy, rw - 16, 24, antTier > 0 ? GCGuiTheme.EMERALD : 0x557DA5D2);
            if (antTier > 0) {
                g.renderItem(new ItemStack(GCItems.getDataPadAntennaItem(antTier)), rx + 12, cy + 4);
                GCGuiTheme.drawScaledText(g, this.font, Component.literal("Instalada: Antena " + antennaRangeLabel(antTier)), rx + 32, cy + 8, 0xFFFFFFFF, 0.72F, 0, rw - 86);
                boolean rHov = inRect(mouseX, mouseY, rx + rw - 48, cy + 4, 36, 16);
                ManualTabletTheme.drawActionButton(g, rx + rw - 48, cy + 4, 36, 16, rHov, false, GCGuiTheme.CORAL);
                GCGuiTheme.drawScaledText(g, this.font, Component.literal("Rem"), rx + rw - 30, cy + 9, 0xFFFFFFFF, 0.66F, 1, 32);
                this.contentZones.add(new ClickZone(rx + rw - 48, cy + 4, 36, 16, () -> ClientPlayNetworking.send(FlightOpsActionPayload.removeAntenna())));
            } else {
                GCGuiTheme.drawScaledText(g, this.font, Component.literal("Nenhuma Antena instalada (Slot Vazio)"), rx + 14, cy + 8, 0xFF94A3B8, 0.70F, 0, rw - 28);
            }
            cy += 29;
            int invAntSlot = this.findNextInventoryAntennaSlot(antTier);
            if (invAntSlot >= 0) {
                boolean iHov = inRect(mouseX, mouseY, rx + 8, cy, rw - 16, 18);
                ManualTabletTheme.drawActionButton(g, rx + 8, cy, rw - 16, 18, iHov, true, GCGuiTheme.EMERALD);
                GCGuiTheme.drawScaledText(g, this.font, Component.literal("Instalar / Trocar Antena do Inventário"), rx + rw / 2, cy + 6, 0xFFFFFFFF, 0.68F, 1, rw - 24);
                final int slotToInstall = invAntSlot;
                this.contentZones.add(new ClickZone(rx + 8, cy, rw - 16, 18, () -> ClientPlayNetworking.send(FlightOpsActionPayload.installAntenna(slotToInstall))));
                cy += 22;
            }
            cy = drawAboutRow(g, rx + 8, cy, rw - 16, "Terminais Pareados", ops.pairedTerminals().size() + " (ilimitado)", GCGuiTheme.CYAN);
            cy = drawAboutRow(g, rx + 8, cy, rw - 16, "Regra de Alcance", "min(Antena, Telemetria)", GCGuiTheme.AMBER);
            if (cy + 18 <= y + h - 4) {
                boolean fHov = inRect(mouseX, mouseY, rx + 8, cy, rw - 16, 18);
                ManualTabletTheme.drawActionButton(g, rx + 8, cy, rw - 16, 18, fHov, true, accent);
                GCGuiTheme.drawScaledText(g, this.font, Component.literal("Abrir App Flight Ops ›"), rx + rw / 2, cy + 6, 0xFFFFFFFF, 0.70F, 1, rw - 24);
                this.contentZones.add(new ClickZone(rx + 8, cy, rw - 16, 18, () -> navigateTo(TabletApp.FLIGHT_OPS)));
            }
        }
    }

    private int drawSettingsToggleRow(GuiGraphics g, int x, int y, int w, Component label, boolean on, Runnable onToggle) {
        drawCompactToggleRow(g, x, y, w, 17, label, on, onToggle);
        return y + 21;
    }

    private void drawCompactToggleRow(GuiGraphics g, int x, int y, int w, int h, Component label, boolean on, Runnable onToggle) {
        g.fill(x, y, x + w, y + h, 0x88060B15);
        GCGuiTheme.drawOutline(g, x, y, w, h, 0x447DA5D2);
        GCGuiTheme.drawScaledText(g, this.font, label, x + 6, y + (h - 6) / 2, 0xFFE2E8F0, 0.68F, 0, w - 38);
        ManualTabletTheme.drawToggleSwitch(g, x + w - 28, y + (h - 11) / 2, on);
        this.contentZones.add(new ClickZone(x, y, w, h, onToggle));
    }

    private int drawAboutRow(GuiGraphics g, int x, int y, int w, String k, String v, int valCol) {
        g.fill(x, y, x + w, y + 16, 0x88060B15);
        GCGuiTheme.drawOutline(g, x, y, w, 16, 0x447DA5D2);
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(k), x + 6, y + 5, 0xFF94A3B8, 0.68F, 0, w / 2);
        GCGuiTheme.drawScaledText(g, this.font, Component.literal(v), x + w - 6, y + 5, valCol, 0.68F, 2, w / 2 + 24);
        return y + 19;
    }

    // =========================================================================
    // FLOATING HOTBAR-STYLE DOCK
    // =========================================================================
    private void renderHotbarDock(GuiGraphics g, int mouseX, int mouseY, int accent) {
        record DockItem(@Nullable TabletApp app, ResourceLocation icon, String tooltipKey, Runnable onClick) {}
        List<DockItem> items = List.of(
                new DockItem(TabletApp.HOME, ManualTabletTheme.ICON_HOME, "manual.galacticraft.app.home", () -> navigateTo(TabletApp.HOME)),
                new DockItem(TabletApp.PROGRESSION, ManualTabletTheme.ICON_ROUTE, "manual.galacticraft.app.progression", () -> {
                    this.solarDrawerOpen = false;
                    navigateTo(TabletApp.PROGRESSION);
                }),
                new DockItem(TabletApp.ATLAS, ManualTabletTheme.ICON_ATLAS, "manual.galacticraft.app.atlas", () -> navigateTo(TabletApp.ATLAS)),
                new DockItem(TabletApp.MACHINES, ManualTabletTheme.ICON_MULTIBLOCKS, "manual.galacticraft.app.machines", () -> navigateTo(TabletApp.MACHINES)),
                new DockItem(TabletApp.WORKSHOP, ManualTabletTheme.ICON_MACHINES, "manual.galacticraft.app.workshop", () -> navigateTo(TabletApp.WORKSHOP)),
                new DockItem(TabletApp.FLIGHT_OPS, ManualTabletTheme.ICON_FLIGHT_OPS, "manual.galacticraft.app.flight_ops", () -> navigateTo(TabletApp.FLIGHT_OPS)),
                new DockItem(TabletApp.CAMERA, ManualTabletTheme.ICON_CAMERA, "manual.galacticraft.app.camera", () -> navigateTo(TabletApp.CAMERA)),
                new DockItem(TabletApp.RESEARCH, ManualTabletTheme.ICON_LAB, "manual.galacticraft.app.research", () -> navigateTo(TabletApp.RESEARCH)),
                new DockItem(null, ManualTabletTheme.ICON_SEARCH, "manual.galacticraft.search.btn", () -> setSpotlightOpen(!this.spotlightOpen)),
                new DockItem(TabletApp.SETTINGS, ManualTabletTheme.ICON_SETTINGS, "manual.galacticraft.app.settings", () -> navigateTo(TabletApp.SETTINGS))
        );

        int iconSz = 18;
        int gap = 4;
        int dockW = items.size() * iconSz + (items.size() - 1) * gap + 12;
        int dockX = this.dispX + (this.dispW - dockW) / 2;
        ManualTabletTheme.drawBevelPane(g, dockX, this.dockY, dockW, 24, 0xD80B121F, 0x777DA5D2);

        for (int i = 0; i < items.size(); i++) {
            DockItem item = items.get(i);
            int ix = dockX + 6 + i * (iconSz + gap);
            int iy = this.dockY + 3;
            boolean act = item.app() != null && (item.app() == this.activeApp || (item.app() == TabletApp.ATLAS && this.activeApp == TabletApp.PLANET_INSPECTOR));
            boolean hov = inRect(mouseX, mouseY, ix, iy, iconSz, iconSz);
            ManualTabletTheme.drawAppIconTile(g, item.icon(), ix, iy + (hov ? -2 : 0), iconSz, act, hov, accent);
            if (hov) {
                this.pendingTooltip = List.of(Component.translatable(item.tooltipKey()).getVisualOrderText());
            }
            this.chromeZones.add(new ClickZone(ix - 1, iy - 2, iconSz + 2, iconSz + 4, item.onClick()));
        }
    }

    // =========================================================================
    // SPOTLIGHT GLOBAL SEARCH OVERLAY (Ctrl+F, DIACRITIC-INSENSITIVE!)
    // =========================================================================
    private void setSpotlightOpen(boolean open) {
        this.spotlightOpen = open;
        if (this.spotlightBox != null) {
            this.spotlightBox.setVisible(open);
            this.spotlightBox.active = open;
            this.spotlightBox.setFocused(open);
            if (open) {
                this.setFocused(this.spotlightBox);
                this.spotlightSelectedIdx = 0;
                rebuildSpotlightResults(this.spotlightBox.getValue());
            }
        }
    }

    private void rebuildSpotlightResults(@NotNull String rawQuery) {
        String q = normalizeSearch(rawQuery);
        List<SpotlightHit> all = new ArrayList<>();

        for (ManualProgressionCatalog.PlanetStage st : ManualProgressionCatalog.stages()) {
            all.add(new SpotlightHit("PLANETA", 0xFF38BDF8, st.label(), st.code() + " • " + st.twist(),
                    normalizeSearch(st.label() + " " + st.shortLabel() + " " + st.twist()),
                    () -> {
                        this.solarSelectedStageIdx = ManualProgressionCatalog.stages().indexOf(st);
                        this.solarDrawerOpen = true;
                        this.selectedMissionId = pickDefaultMissionForStage(st);
                        navigateTo(TabletApp.PROGRESSION);
                    }));
            for (ManualProgressionCatalog.MissionNode nd : st.nodes()) {
                all.add(new SpotlightHit("MISSÃO", 0xFF34D399, nd.title(), st.label() + " • " + nd.shortLabel(),
                        normalizeSearch(nd.title() + " " + nd.shortLabel() + " " + nd.whyGate() + " " + nd.unlocksToy()),
                        () -> {
                            this.solarSelectedStageIdx = nd.stageIdx();
                            this.selectedMissionId = nd.id();
                            this.solarDrawerOpen = true;
                            navigateTo(TabletApp.PROGRESSION);
                        }));
            }
        }
        for (ManualEntry e : ManualManager.INSTANCE.entriesForTab(ManualTab.ATLAS)) {
            String title = Component.translatable(e.titleKey()).getString();
            all.add(new SpotlightHit("ATLAS", 0xFFA78BFA, title, "Atlas Estelar 3D", normalizeSearch(title + " " + e.id().getPath()),
                    () -> {
                        this.selectedAtlasEntryId = e.id();
                        navigateTo(TabletApp.PLANET_INSPECTOR);
                    }));
        }
        for (ResearchNode rn : ResearchCatalog.allNodes()) {
            String title = rn.localizedTitle().getString();
            all.add(new SpotlightHit("P&D", 0xFFF472B6, title, "Era " + rn.era() + " • " + rn.spCost() + " SP",
                    normalizeSearch(title + " " + rn.sourceLabName() + " " + String.join(" ", rn.unlocks())),
                    () -> {
                        this.researchWidget.focusNode(rn.id());
                        navigateTo(TabletApp.RESEARCH);
                    }));
        }
        for (ManualEntry e : ManualManager.INSTANCE.entriesForTab(ManualTab.MACHINES)) {
            String title = Component.translatable(e.titleKey()).getString();
            all.add(new SpotlightHit("MÁQUINA", 0xFFF59E0B, title, "Máquinas & Multiblocos 3D", normalizeSearch(title + " " + e.id().getPath()),
                    () -> {
                        this.machinesFilter = 0;
                        this.selectedMachinesEntryId = e.id();
                        this.machinesDetailScroll = 0.0F;
                        navigateTo(TabletApp.MACHINES);
                    }));
        }
        for (ManualEntry e : ManualManager.INSTANCE.entriesForTab(ManualTab.MATERIALS)) {
            String title = Component.translatable(e.titleKey()).getString();
            all.add(new SpotlightHit("LIGAS", 0xFF34D399, title, "Materiais & Simulador", normalizeSearch(title + " " + e.id().getPath()),
                    () -> {
                        this.workshopFilter = 0;
                        this.selectedWorkshopEntryId = e.id();
                        this.workshopDetailScroll = 0.0F;
                        navigateTo(TabletApp.WORKSHOP);
                    }));
        }
        for (TabletPhotoAlbumManager.PhotoRecord ph : TabletPhotoAlbumManager.photos()) {
            all.add(new SpotlightHit("FOTO", 0xFF7DD3FC, ph.caption(), ph.planetName() + " • " + ph.solLabel(),
                    normalizeSearch(ph.caption() + " " + ph.planetName() + " foto camera"),
                    () -> {
                        this.cameraGalleryMode = true;
                        this.selectedPhotoId = ph.id();
                        navigateTo(TabletApp.CAMERA);
                    }));
        }

        List<SpotlightHit> matched = new ArrayList<>();
        for (SpotlightHit hit : all) {
            if (q.isEmpty() || hit.normalizedHaystack().contains(q)) {
                matched.add(hit);
                if (matched.size() >= 8) {
                    break;
                }
            }
        }
        this.spotlightResults = matched;
        if (this.spotlightSelectedIdx >= this.spotlightResults.size()) {
            this.spotlightSelectedIdx = 0;
        }
    }

    private void renderSpotlightModal(GuiGraphics g, int mouseX, int mouseY, int accent) {
        g.fill(this.dispX, this.dispY, this.dispX + this.dispW, this.dispY + this.dispH, 0xAA040812);
        int boxW = Math.min(260, this.dispW - 40);
        int boxH = Math.min(182, this.dispH - 54);
        int boxX = this.dispX + (this.dispW - boxW) / 2;
        int boxY = this.dispY + 30;
        ManualTabletTheme.drawBevelPane(g, boxX, boxY, boxW, boxH, 0xF50A1220, accent);
        g.fill(boxX + 2, boxY + 23, boxX + boxW - 2, boxY + 24, 0x557DA5D2);

        // Close [x]
        int clX = boxX + boxW - 16;
        ManualTabletTheme.drawActionButton(g, clX, boxY + 5, 12, 12, inRect(mouseX, mouseY, clX, boxY + 5, 12, 12), false, 0xFFF87171);
        GCGuiTheme.drawScaledText(g, this.font, Component.literal("x"), clX + 6, boxY + 8, 0xFFFFFFFF, 0.68F, 1, 10);
        this.chromeZones.add(new ClickZone(clX, boxY + 5, 12, 12, () -> setSpotlightOpen(false)));

        int ry = boxY + 28;
        if (this.spotlightResults.isEmpty()) {
            GCGuiTheme.drawScaledText(g, this.font, Component.translatable("manual.galacticraft.search.empty"), boxX + boxW / 2, ry + 18, 0xFF94A3B8, 0.72F, 1, boxW - 16);
            return;
        }
        for (int i = 0; i < this.spotlightResults.size() && ry + 17 < boxY + boxH - 4; i++) {
            SpotlightHit hit = this.spotlightResults.get(i);
            boolean sel = i == this.spotlightSelectedIdx;
            boolean hov = inRect(mouseX, mouseY, boxX + 5, ry, boxW - 10, 17);
            g.fill(boxX + 5, ry, boxX + boxW - 5, ry + 17, sel ? ManualTabletTheme.withAlpha(accent, 0x44) : (hov ? 0x26FFFFFF : 0x55060B15));
            GCGuiTheme.drawOutline(g, boxX + 5, ry, boxW - 10, 17, sel ? accent : 0x22FFFFFF);

            g.fill(boxX + 8, ry + 3, boxX + 42, ry + 13, 0xCC0D1829);
            GCGuiTheme.drawScaledText(g, this.font, Component.literal(hit.tag()), boxX + 25, ry + 5, hit.tagColor(), 0.58F, 1, 32);
            GCGuiTheme.drawScaledText(g, this.font, Component.literal(hit.title()), boxX + 46, ry + 3, 0xFFFFFFFF, 0.68F, 0, boxW - 60);
            GCGuiTheme.drawScaledText(g, this.font, Component.literal(hit.subtitle()), boxX + 46, ry + 11, 0xFF94A3B8, 0.58F, 0, boxW - 60);

            this.chromeZones.add(new ClickZone(boxX + 5, ry, boxW - 10, 17, () -> {
                setSpotlightOpen(false);
                hit.onSelect().run();
            }));
            ry += 19;
        }
    }

    // =========================================================================
    // INPUT HANDLING (CHROME FIRST, SCISSOR-SAFE, REVEAL-ALPHA GATED)
    // =========================================================================
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (AerospaceTabletAnimator.screenRevealAlpha() < 0.5F) {
            return true;
        }
        if (this.spotlightOpen && super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (button == 0) {
            // 1. TopBar, Dock & Spotlight Modal ALWAYS processed first
            for (ClickZone z : this.chromeZones) {
                if (z.contains(mouseX, mouseY)) {
                    playUiClick();
                    z.action().run();
                    return true;
                }
            }
            if (this.spotlightOpen) {
                setSpotlightOpen(false);
                return true;
            }
            // 2. App-specific interactive widgets
            if (this.activeApp == TabletApp.RESEARCH) {
                if (this.researchWidget.mouseClicked(mouseX, mouseY, button, this.font, this::openPlanetInspectorByPath)) {
                    playUiClick();
                    return true;
                }
            } else if (this.activeApp == TabletApp.WORKSHOP || this.activeApp == TabletApp.MACHINES) {
                int cw = this.bodyW - 12;
                int leftW = Math.max(96, Math.round(cw * 0.34F));
                int rx = this.bodyX + 6 + leftW + 6;
                int rw = cw - leftW - 6;
                int ry = this.bodyY + 25;
                int rh = Math.max(40, this.bodyH - 30);
                if (inRect(mouseX, mouseY, rx, ry, rw, rh)) {
                    if (this.flightCalc.mouseClicked(mouseX, mouseY, button)) {
                        playUiClick();
                        return true;
                    }
                    ResourceLocation activeEntryId = this.activeApp == TabletApp.MACHINES
                            ? this.selectedMachinesEntryId
                            : this.selectedWorkshopEntryId;
                    Multiblock3DRendererWidget mb = this.multiblockWidgets.get(activeEntryId);
                    if (mb != null && mb.mouseClicked(mouseX, mouseY, button)) {
                        playUiClick();
                        return true;
                    }
                }
            } else if (this.activeApp == TabletApp.PLANET_INSPECTOR) {
                int leftW = Math.max(96, Math.round((this.bodyW - 12) * 0.38F));
                if (inRect(mouseX, mouseY, this.bodyX + 6, this.bodyY + 25, leftW, this.bodyH - 30)) {
                    this.draggingPlanetCube = true;
                    this.planetDragLastX = mouseX;
                    return true;
                }
            }
            // 3. Content zones
            for (ClickZone z : this.contentZones) {
                if (z.contains(mouseX, mouseY)) {
                    playUiClick();
                    z.action().run();
                    return true;
                }
            }
        }
        if (button == 1 && !this.spotlightOpen && (this.activeApp == TabletApp.WORKSHOP || this.activeApp == TabletApp.MACHINES)) {
            int cw = this.bodyW - 12;
            int leftW = Math.max(96, Math.round(cw * 0.34F));
            int rx = this.bodyX + 6 + leftW + 6;
            int rw = cw - leftW - 6;
            int ry = this.bodyY + 25;
            int rh = Math.max(40, this.bodyH - 30);
            if (inRect(mouseX, mouseY, rx, ry, rw, rh) && this.flightCalc.mouseClicked(mouseX, mouseY, button)) {
                playUiClick();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.draggingPlanetCube && button == 0) {
            this.planetInspectorYawOffset += (float) ((mouseX - this.planetDragLastX) * 0.025);
            this.planetDragLastX = mouseX;
            return true;
        }
        if (this.activeApp == TabletApp.RESEARCH && this.researchWidget.mouseDragged(mouseX, mouseY, button)) {
            return true;
        }
        if (this.activeApp == TabletApp.WORKSHOP || this.activeApp == TabletApp.MACHINES) {
            ResourceLocation activeEntryId = this.activeApp == TabletApp.MACHINES
                    ? this.selectedMachinesEntryId
                    : this.selectedWorkshopEntryId;
            Multiblock3DRendererWidget mb = this.multiblockWidgets.get(activeEntryId);
            if (mb != null && mb.mouseDragged(dragX, dragY)) {
                return true;
            }
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        this.draggingPlanetCube = false;
        this.researchWidget.mouseReleased(button);
        for (Multiblock3DRendererWidget mb : this.multiblockWidgets.values()) {
            mb.mouseReleased();
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.spotlightOpen) {
            return true;
        }
        float delta = (float) (-scrollY * 18.0);
        if (this.activeApp == TabletApp.RESEARCH && this.researchWidget.mouseScrolled(mouseX, mouseY, scrollY)) {
            return true;
        }
        if (this.activeApp == TabletApp.PROGRESSION && this.solarDrawerOpen) {
            this.missionDetailScroll = Math.max(0.0F, this.missionDetailScroll + delta);
            return true;
        }
        if (this.activeApp == TabletApp.ATLAS) {
            this.atlasGridScroll = Math.max(0.0F, this.atlasGridScroll + delta);
            return true;
        }
        if (this.activeApp == TabletApp.PLANET_INSPECTOR) {
            this.planetRightScroll = Math.max(0.0F, this.planetRightScroll + delta);
            return true;
        }
        if (this.activeApp == TabletApp.MACHINES) {
            int leftW = Math.max(96, Math.round((this.bodyW - 12) * 0.34F));
            if (mouseX < this.bodyX + 6 + leftW) {
                this.machinesListScroll = Math.max(0.0F, this.machinesListScroll + delta);
            } else {
                this.machinesDetailScroll = Math.max(0.0F, this.machinesDetailScroll + delta);
            }
            return true;
        }
        if (this.activeApp == TabletApp.WORKSHOP) {
            int leftW = Math.max(96, Math.round((this.bodyW - 12) * 0.34F));
            if (mouseX < this.bodyX + 6 + leftW) {
                this.workshopListScroll = Math.max(0.0F, this.workshopListScroll + delta);
            } else {
                this.workshopDetailScroll = Math.max(0.0F, this.workshopDetailScroll + delta);
            }
            return true;
        }
        if (this.activeApp == TabletApp.CAMERA && this.cameraGalleryMode && this.selectedPhotoId == null) {
            this.galleryScroll = Math.max(0.0F, this.galleryScroll + delta);
            return true;
        }
        if (this.activeApp == TabletApp.FLIGHT_OPS) {
            this.flightOpsListScroll = Math.max(0.0F, this.flightOpsListScroll + delta);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if ((modifiers & GLFW.GLFW_MOD_CONTROL) != 0 && keyCode == GLFW.GLFW_KEY_F) {
            setSpotlightOpen(!this.spotlightOpen);
            return true;
        }
        if (this.spotlightOpen) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                setSpotlightOpen(false);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_DOWN && !this.spotlightResults.isEmpty()) {
                this.spotlightSelectedIdx = (this.spotlightSelectedIdx + 1) % this.spotlightResults.size();
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_UP && !this.spotlightResults.isEmpty()) {
                this.spotlightSelectedIdx = (this.spotlightSelectedIdx - 1 + this.spotlightResults.size()) % this.spotlightResults.size();
                return true;
            }
            if ((keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) && !this.spotlightResults.isEmpty()) {
                SpotlightHit hit = this.spotlightResults.get(this.spotlightSelectedIdx);
                setSpotlightOpen(false);
                hit.onSelect().run();
                return true;
            }
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        if (keyCode == GLFW.GLFW_KEY_BACKSPACE && this.activeApp != TabletApp.HOME) {
            navigateBack();
            return true;
        }
        if (GCKeyBinds.OPEN_AEROSPACE_MANUAL.matches(keyCode, scanCode)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        AerospaceTabletAnimator.beginClose();
        persistSession();
        super.onClose();
    }

    @Override
    public void removed() {
        AerospaceTabletAnimator.beginClose();
        persistSession();
        super.removed();
    }

    // =========================================================================
    // NAVIGATION, PROGRESSION EVALUATION & HELPERS
    // =========================================================================
    private void navigateTo(@NotNull TabletApp next) {
        if (this.activeApp != next) {
            this.navHistory.push(this.activeApp);
            this.activeApp = next;
        }
        if (next == TabletApp.FLIGHT_OPS || next == TabletApp.SETTINGS) {
            ClientFlightOpsState.requestRefreshNow();
        }
        syncSessionFromApp();
    }

    private void navigateBack() {
        this.activeApp = this.navHistory.isEmpty() ? TabletApp.HOME : this.navHistory.pop();
        syncSessionFromApp();
    }

    private void syncSessionFromApp() {
        switch (this.activeApp) {
            case ATLAS, PLANET_INSPECTOR -> {
                sessionTab = ManualTab.ATLAS;
                sessionEntryId = this.selectedAtlasEntryId;
            }
            case MACHINES -> {
                sessionTab = ManualTab.MACHINES;
                sessionEntryId = this.selectedMachinesEntryId;
            }
            case WORKSHOP -> {
                sessionTab = ManualTab.MACHINES;
                sessionEntryId = this.selectedWorkshopEntryId;
            }
            case RESEARCH -> sessionTab = ManualTab.LAB_LOG;
            default -> {
                sessionTab = ManualTab.MISSION;
                sessionEntryId = ManualCatalog.ENTRY_MISSION_OVERVIEW;
            }
        }
    }

    private void persistSession() {
        syncSessionFromApp();
    }

    private void openManualEntry(@NotNull ResourceLocation entryId) {
        ManualEntry entry = ManualManager.INSTANCE.get(entryId);
        if (entry == null) {
            return;
        }
        if (entry.tab() == ManualTab.ATLAS) {
            this.selectedAtlasEntryId = entry.id();
            navigateTo(TabletApp.PLANET_INSPECTOR);
        } else if (entry.tab() == ManualTab.MACHINES) {
            this.machinesFilter = 0;
            this.selectedMachinesEntryId = entry.id();
            this.machinesDetailScroll = 0.0F;
            navigateTo(TabletApp.MACHINES);
        } else if (entry.tab() == ManualTab.MATERIALS) {
            this.workshopFilter = 0;
            this.selectedWorkshopEntryId = entry.id();
            this.workshopDetailScroll = 0.0F;
            navigateTo(TabletApp.WORKSHOP);
        } else if (entry.tab() == ManualTab.LAB_LOG) {
            navigateTo(TabletApp.RESEARCH);
        } else {
            this.solarDrawerOpen = true;
            navigateTo(TabletApp.PROGRESSION);
        }
    }

    private void openPlanetInspectorByPath(@NotNull String bodyPath) {
        String norm = "overworld".equalsIgnoreCase(bodyPath) ? "earth"
                : ("asteroids".equalsIgnoreCase(bodyPath) ? "asteroid" : bodyPath);
        for (ManualEntry e : ManualManager.INSTANCE.entriesForTab(ManualTab.ATLAS)) {
            Optional<ManualPage.PlanetStratigraphyPage> st = findStratigraphyPage(e);
            if (st.isPresent() && (st.get().bodyId().getPath().equalsIgnoreCase(norm) || st.get().bodyId().getPath().equalsIgnoreCase(bodyPath))) {
                this.selectedAtlasEntryId = e.id();
                this.planetRightScroll = 0.0F;
                this.planetInspectorYawOffset = 0.0F;
                navigateTo(TabletApp.PLANET_INSPECTOR);
                return;
            }
        }
        navigateTo(TabletApp.ATLAS);
    }

    private void executeMissionAction(@NotNull ManualProgressionCatalog.MissionNode node) {
        switch (node.actionTarget()) {
            case ATLAS_PLANET -> openPlanetInspectorByPath(node.actionArg());
            case WORKSHOP -> {
                ResourceLocation id = ResourceLocation.tryParse(node.actionArg());
                if (id != null && ManualManager.INSTANCE.get(id) != null) {
                    openManualEntry(id);
                } else {
                    navigateTo(TabletApp.WORKSHOP);
                }
            }
            case RESEARCH_NODE -> {
                ResourceLocation id = ResourceLocation.tryParse(node.actionArg());
                if (id != null) {
                    this.researchWidget.focusNode(id);
                }
                navigateTo(TabletApp.RESEARCH);
            }
            case CAMERA -> navigateTo(TabletApp.CAMERA);
        }
    }

    private void pinMissionToHud(@NotNull ManualProgressionCatalog.MissionNode node) {
        TabletPreferences.setShowPinnedHud(true);
        List<String> lines = new ArrayList<>();
        List<ResourceLocation> tracked = new ArrayList<>();
        for (ManualProgressionCatalog.CheckItem c : node.checklist()) {
            lines.add("• " + c.label());
            if (c.itemId() != null) {
                tracked.add(c.itemId());
            }
        }
        ManualProgressionCatalog.PlanetStage stage = ManualProgressionCatalog.stages().get(Mth.clamp(node.stageIdx(), 0, ManualProgressionCatalog.stages().size() - 1));
        if (ClientPlayNetworking.canSend(UpdateManualStatePayload.TYPE)) {
            ClientPlayNetworking.send(UpdateManualStatePayload.setPin(
                    new ManualReaderAttachment.PinnedMission(stage.atlasEntryId(), node.title(), lines, tracked, false)
            ));
        }
    }

    private enum MissionStatus {
        DONE,
        AVAILABLE,
        LOCKED
    }

    private int evaluateCheckProgress(@NotNull ManualProgressionCatalog.CheckItem item) {
        if (item.requiredResearch() != null) {
            return ClientResearchCache.isUnlocked(item.requiredResearch()) ? 1 : 0;
        }
        if (item.requiredMilestone() != null) {
            return ClientResearchCache.hasMilestone(item.requiredMilestone()) ? 1 : 0;
        }
        if (item.itemId() != null && this.minecraft != null && this.minecraft.player != null) {
            Item mcItem = BuiltInRegistries.ITEM.get(item.itemId());
            if (mcItem != Items.AIR) {
                return PinnedMissionHudOverlay.countItemInPlayer(this.minecraft.player, mcItem);
            }
        }
        return 0;
    }

    private MissionStatus evaluateMissionStatus(@NotNull ManualProgressionCatalog.MissionNode node) {
        MissionStatus cached = this.frameStatusCache.get(node.id());
        if (cached != null) {
            return cached;
        }
        boolean allChecksMet = !node.checklist().isEmpty();
        for (ManualProgressionCatalog.CheckItem item : node.checklist()) {
            if (evaluateCheckProgress(item) < item.needCount()) {
                allChecksMet = false;
                break;
            }
        }
        MissionStatus result;
        if (allChecksMet) {
            result = MissionStatus.DONE;
        } else {
            result = MissionStatus.AVAILABLE;
            for (String reqId : node.prerequisites()) {
                ManualProgressionCatalog.MissionNode pre = ManualProgressionCatalog.nodeById(reqId);
                if (pre != null && evaluateMissionStatus(pre) != MissionStatus.DONE) {
                    result = MissionStatus.LOCKED;
                    break;
                }
            }
        }
        this.frameStatusCache.put(node.id(), result);
        return result;
    }

    private int countStageRemaining(int stageIdx) {
        ManualProgressionCatalog.PlanetStage stage = ManualProgressionCatalog.stages().get(stageIdx);
        int rem = 0;
        for (ManualProgressionCatalog.MissionNode nd : stage.nodes()) {
            if (evaluateMissionStatus(nd) != MissionStatus.DONE) {
                rem++;
            }
        }
        return rem;
    }

    private boolean isStageComplete(int stageIdx) {
        return countStageRemaining(stageIdx) == 0;
    }

    private int countCompletedMissionsTotal() {
        int done = 0;
        for (ManualProgressionCatalog.MissionNode nd : ManualProgressionCatalog.allNodes()) {
            if (evaluateMissionStatus(nd) == MissionStatus.DONE) {
                done++;
            }
        }
        return done;
    }

    private int computeFrontierStageIndex() {
        List<ManualProgressionCatalog.PlanetStage> stages = ManualProgressionCatalog.stages();
        for (int i = 0; i < stages.size(); i++) {
            if (countStageRemaining(i) > 0) {
                return i;
            }
        }
        return stages.size() - 1;
    }

    private String pickDefaultMissionForStage(@NotNull ManualProgressionCatalog.PlanetStage stage) {
        for (ManualProgressionCatalog.MissionNode nd : stage.nodes()) {
            if (evaluateMissionStatus(nd) == MissionStatus.AVAILABLE) {
                return nd.id();
            }
        }
        for (ManualProgressionCatalog.MissionNode nd : stage.nodes()) {
            if (evaluateMissionStatus(nd) != MissionStatus.DONE) {
                return nd.id();
            }
        }
        return stage.nodes().getFirst().id();
    }

    private List<ManualProgressionCatalog.MissionNode> collectPreviewMissions(@NotNull ManualProgressionCatalog.PlanetStage stage, int max) {
        List<ManualProgressionCatalog.MissionNode> out = new ArrayList<>();
        for (ManualProgressionCatalog.MissionNode nd : stage.nodes()) {
            if (evaluateMissionStatus(nd) == MissionStatus.AVAILABLE && out.size() < max) {
                out.add(nd);
            }
        }
        for (ManualProgressionCatalog.MissionNode nd : stage.nodes()) {
            if (evaluateMissionStatus(nd) == MissionStatus.LOCKED && out.size() < max) {
                out.add(nd);
            }
        }
        for (ManualProgressionCatalog.MissionNode nd : stage.nodes()) {
            if (evaluateMissionStatus(nd) == MissionStatus.DONE && out.size() < max) {
                out.add(nd);
            }
        }
        return out;
    }

    private static Optional<ManualPage.PlanetStratigraphyPage> findStratigraphyPage(@NotNull ManualEntry entry) {
        for (ManualPage p : entry.pages()) {
            if (p instanceof ManualPage.PlanetStratigraphyPage strat) {
                return Optional.of(strat);
            }
        }
        return Optional.empty();
    }

    public static @NotNull String normalizeSearch(@Nullable String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        String decomposed = Normalizer.normalize(text, Normalizer.Form.NFD);
        return DIACRITICS.matcher(decomposed).replaceAll("").toLowerCase(Locale.ROOT).trim();
    }

    private void playUiClick() {
        if (this.minecraft != null && TabletPreferences.uiSounds()) {
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
    }

    private static void addClampedZone(List<ClickZone> zones, int x, int y, int w, int h, int cx, int cy, int cw, int ch, Runnable action) {
        int x0 = Math.max(x, cx);
        int y0 = Math.max(y, cy);
        int x1 = Math.min(x + w, cx + cw);
        int y1 = Math.min(y + h, cy + ch);
        if (x1 > x0 && y1 > y0) {
            zones.add(new ClickZone(x0, y0, x1 - x0, y1 - y0, action));
        }
    }

    private static String localizedBodyName(@NotNull PlanetaryEnvironment env) {
        String path = env.id().getPath();
        return Component.translatableWithFallback("planet.galacticraft." + path,
                Component.translatableWithFallback("moon.galacticraft." + path, env.displayName()).getString()).getString();
    }

    private static boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
