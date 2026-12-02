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

import com.google.common.collect.Lists;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import dev.galacticraft.api.accessor.SatelliteAccessor;
import dev.galacticraft.api.client.accessor.ClientSatelliteAccessor;
import dev.galacticraft.api.registry.AddonRegistries;
import dev.galacticraft.api.satellite.Satellite;
import dev.galacticraft.api.universe.celestialbody.CelestialBody;
import dev.galacticraft.api.universe.celestialbody.star.Star;
import dev.galacticraft.api.universe.galaxy.Galaxy;
import dev.galacticraft.api.universe.position.CelestialPosition;
import dev.galacticraft.impl.universe.celestialbody.type.SatelliteType;
import dev.galacticraft.impl.universe.position.config.SatelliteConfig;
import dev.galacticraft.mod.client.util.Graphics;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.glfw.GLFW;

import java.util.*;

import static dev.galacticraft.mod.Constant.CelestialScreen.*;
import static dev.galacticraft.mod.Constant.REENTRY_HEIGHT;

@SuppressWarnings({"DataFlowIssue"})
@Environment(EnvType.CLIENT)
public class CelestialScreen extends Screen implements ClientSatelliteAccessor.SatelliteListener {
    protected int borderSize = 0;
    protected int borderEdgeSize = 0;

    protected final RegistryAccess manager = Minecraft.getInstance().level.registryAccess();
    protected final Registry<CelestialBody<?, ?>> celestialBodies = this.manager.registryOrThrow(AddonRegistries.CELESTIAL_BODY);
    protected final Registry<Galaxy> galaxies = this.manager.registryOrThrow(AddonRegistries.GALAXY);
    protected final List<CelestialBody<?, ?>> bodiesToRender = new ArrayList<>();

    protected float zoom = 0.0F;
    protected float planetZoom = 0.0F;
    protected boolean doneZooming = false;

    protected float preSelectZoom = 0.0F;
    protected Vec2 preSelectPosition = Vec2.ZERO;

    protected float ticksSinceSelectionF = 0.0F;
    protected float ticksSinceUnselectionF = -1.0F;
    protected float ticksSinceMenuOpenF = 0.0F;
    protected float ticksTotalF = 0.0F;

    protected int animateGrandchildren = 0;
    protected Vec2 position = Vec2.ZERO;
    protected final Map<CelestialBody<?, ?>, Vec3> planetPositions = new IdentityHashMap<>();

    protected @Nullable CelestialBody<?, ?> selectedBody;
    protected @Nullable CelestialBody<?, ?> selectedParent = this.celestialBodies.get(SOL);
    protected @Nullable CelestialBody<?, ?> lastSelectedBody;

    protected EnumSelection selectionState = EnumSelection.UNSELECTED;
    protected float translationX = 0.0F;
    protected float translationY = 0.0F;
    protected boolean mouseDragging = false;

    private static final int SPACE_BASE_COLOR = FastColor.ARGB32.color(255, 4, 6, 14);
    private final BackgroundStar[] backgroundStars = createBackgroundStars();

    private record BackgroundStar(float normX, float normY, float size, int layer, int r, int g, int b, float twinkleSpeed, float phase, boolean cross) {
    }

    private static BackgroundStar[] createBackgroundStars() {
        Random random = new Random(1969L);
        int total = 240;
        BackgroundStar[] stars = new BackgroundStar[total];
        int[][] tints = {
                {255, 255, 255},
                {205, 230, 255},
                {255, 240, 200},
                {255, 212, 180}
        };
        for (int i = 0; i < total; i++) {
            int layer;
            float size;
            boolean cross = false;
            if (i < 145) {
                layer = 0;
                size = 1.0F;
            } else if (i < 222) {
                layer = 1;
                size = random.nextFloat() < 0.35F ? 2.0F : 1.0F;
            } else {
                layer = 2;
                size = 1.5F;
                cross = true;
            }
            int[] tint = layer == 0 ? tints[1] : tints[random.nextInt(tints.length)];
            stars[i] = new BackgroundStar(
                    random.nextFloat(),
                    random.nextFloat(),
                    size,
                    layer,
                    tint[0],
                    tint[1],
                    tint[2],
                    0.04F + random.nextFloat() * 0.09F,
                    random.nextFloat() * Mth.TWO_PI,
                    cross
            );
        }
        return stars;
    }

    public CelestialScreen(Component title) {
        super(title);

        for (CelestialBody<?, ?> body : this.celestialBodies) {
            if (!body.isSatellite()) {
                this.bodiesToRender.add(body);
            }
        }

        ClientSatelliteAccessor accessor = (ClientSatelliteAccessor) Objects.requireNonNull(Minecraft.getInstance().getConnection());
        this.bodiesToRender.addAll(((SatelliteAccessor) accessor).galacticraft$getSatellites().values());
        this.sortBodiesToRender();

        accessor.addListener(this);
    }

    protected void sortBodiesToRender() {
        this.bodiesToRender.sort((o1, o2) -> {
            int layerCmp = Integer.compare(this.renderLayerOrder(o1), this.renderLayerOrder(o2));
            return layerCmp != 0 ? layerCmp : Float.compare(o1.position().lineScale(), o2.position().lineScale());
        });
    }

    private int renderLayerOrder(CelestialBody<?, ?> body) {
        if (this.isStar(body)) {
            return 0;
        }
        if (this.isPlanet(body)) {
            return 1;
        }
        if (this.isSatellite(body)) {
            return 3;
        }
        return 2;
    }

    @Override
    public void init() {
        assert this.minecraft != null;

        this.borderSize = this.width / 65;
        this.borderEdgeSize = this.borderSize / 4;
    }

    @Override
    public void onClose() {
        super.onClose();
        assert this.minecraft != null;
        ((ClientSatelliteAccessor) Objects.requireNonNull(this.minecraft.getConnection())).removeListener(this);
    }

    protected boolean isStar(@Nullable CelestialBody<?, ?> body) {
        return body != null && body.type() instanceof Star;
    }

    protected boolean isPlanet(@Nullable CelestialBody<?, ?> body) {
        return body != null && body.parent().isPresent() && body.parentValue(this.celestialBodies).type() instanceof Star;
    }

    protected boolean isGrandchildBody(@Nullable CelestialBody<?, ?> body) {
        return body != null && (body.parent().isPresent() && body.parentValue(this.celestialBodies).parent().isPresent());
    }

    protected boolean isSatellite(@Nullable CelestialBody<?, ?> body) {
        return body != null && body.isSatellite();
    }

    protected float lineScale(CelestialBody<?, ?> body) {
        if (Float.isNaN(body.position().lineScale())) return Float.NaN;
        return 3.0F * body.position().lineScale() * (this.isPlanet(body) ? 25.0F : 0.2F);
    }

    protected List<CelestialBody<?, ?>> getSiblings(@Nullable CelestialBody<?, ?> body) {
        if (body == null) return Collections.emptyList();
        List<CelestialBody<?, ?>> bodyList = Lists.newArrayList();

        Optional<ResourceKey<CelestialBody<?, ?>>> parent = body.parent();
        if (parent.isEmpty()) return Collections.emptyList();

        for (CelestialBody<?, ?> planet : this.celestialBodies) {
            if (planet.parent().isPresent() && planet.parent().equals(parent)) {
                bodyList.add(planet);
            }
        }

        bodyList.sort((o1, o2) -> Float.compare(o1.position().lineScale(), o2.position().lineScale()));
        return bodyList;
    }

    protected float getZoomAdvanced() {
        float scale;
        if (this.ticksTotalF < 30.0F) {
            scale = Mth.clamp(this.ticksTotalF / 30.0F, 0.0F, 1.0F);
            return Mth.lerp(Mth.sqrt(scale), -0.75F, 0.0F);
        }

        if (this.selectedBody == null || this.selectionState != EnumSelection.ZOOMED) {
            if (this.doneZooming) return this.zoom;

            scale = Mth.lerp(Mth.clamp(this.ticksSinceUnselectionF / 100.0F, 0.0F, 1.0F), this.zoom, this.preSelectZoom);
            if (scale <= this.preSelectZoom + 0.05F) {
                this.zoom = this.preSelectZoom;
                // this.preSelectZoom = 0.0F;
                this.ticksSinceUnselectionF = -1.0F;
                this.doneZooming = true;
            }
            return scale;
        }

        if (!this.doneZooming) {
            scale = Mth.lerp(Mth.clamp((this.ticksSinceSelectionF - 20.0F) / 40.0F, 0.0F, 1.0F), this.zoom, 12.0F);
            if (scale >= 11.95F) {
                this.doneZooming = true;
            }
            return scale;
        }

        return 12.0F + this.planetZoom;
    }

    protected Vec2 getTranslationAdvanced(float delta) {
        if (this.selectedBody == null) {
            if (this.ticksSinceUnselectionF > 0.0F) {
                float f0 = Mth.clamp(this.ticksSinceUnselectionF / 100.0F, 0.0F, 1.0F);
                if (f0 >= 0.999999F) {
                    this.ticksSinceUnselectionF = 0.0F;
                }
                return this.lerpVec2(f0, this.position, this.preSelectPosition);
            }

            return new Vec2(this.position.x + this.translationX, this.position.y + this.translationY);
        }

        if (!this.isZoomed()) {
            if (this.isGrandchildBody(this.selectedBody)) {
                Vector3f posVec = this.getCelestialBodyPosition(this.selectedBody.parentValue(this.celestialBodies), delta);
                return new Vec2(posVec.x(), posVec.y());
            }

            return new Vec2(this.position.x + this.translationX, this.position.y + this.translationY);
        }

        if (this.lastSelectedBody != null) {
            Vector3f pos3 = this.getCelestialBodyPosition(this.lastSelectedBody, delta);
            this.position = new Vec2(pos3.x(), pos3.y());
        }

        Vector3f celestialBodyPosition = this.getCelestialBodyPosition(this.selectedBody, delta);

        return this.lerpVec2(Mth.clamp((this.ticksSinceSelectionF - 18.0F) / 7.5F, 0.0F, 1.0F), this.position, new Vec2(celestialBodyPosition.x(), celestialBodyPosition.y()));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (this.selectedBody != null) {
                this.unselectCelestialBody();
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    protected void unselectCelestialBody() {
        this.selectionState = EnumSelection.UNSELECTED;
        this.ticksSinceUnselectionF = 0.0F;
        this.lastSelectedBody = this.selectedBody;
        this.selectedBody = null;
        this.doneZooming = false;
        this.animateGrandchildren = 0;
    }

    @Override
    public void tick() {
        this.translationX = 0.0F;
        this.translationY = 0.0F;
        if (this.minecraft.player != null && this.minecraft.player.getY() >= REENTRY_HEIGHT) {
            this.minecraft.player.setDeltaMovement(new Vec3(0.0D, 0.0D, 0.0D));
        }
        this.keyboardTranslation();
    }

    protected void keyboardTranslation() {
        if (this.selectedBody == null || !this.isZoomed()) {
            assert this.minecraft != null;
            long window = this.minecraft.getWindow().getWindow();

            if (InputConstants.isKeyDown(window, GLFW.GLFW_KEY_LEFT)) {
                this.translationX -= 2.0F;
                this.translationY -= 2.0F;
            }

            if (InputConstants.isKeyDown(window, GLFW.GLFW_KEY_RIGHT)) {
                this.translationX += 2.0F;
                this.translationY += 2.0F;
            }

            if (InputConstants.isKeyDown(window, GLFW.GLFW_KEY_UP)) {
                this.translationX += 2.0F;
                this.translationY -= 2.0F;
            }

            if (InputConstants.isKeyDown(window, GLFW.GLFW_KEY_DOWN)) {
                this.translationX -= 2.0F;
                this.translationY += 2.0F;
            }
        }
    }

    @Override
    public boolean mouseDragged(double x, double y, int activeButton, double dragX, double dragY) {
        if (activeButton == GLFW.GLFW_MOUSE_BUTTON_MIDDLE || (this.mouseDragging && activeButton == GLFW.GLFW_MOUSE_BUTTON_LEFT)) {
            float scrollMultiplier = Math.abs(this.zoom);
            if (this.zoom == -1.0F) {
                scrollMultiplier = 1.5F;
            } else if (-0.25F <= this.zoom && this.zoom <= 0.15F) {
                scrollMultiplier = 0.2F;
            } else if (this.zoom >= 0.15F) {
                scrollMultiplier = 0.15F;
            }
            this.translationX -= (float) ((dragX - dragY) * scrollMultiplier * 0.4F);
            this.translationY -= (float) ((dragY + dragX) * scrollMultiplier * 0.4F);
        }

        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        super.mouseReleased(x, y, button);

        this.mouseDragging = false;

        this.translationX = 0.0F;
        this.translationY = 0.0F;
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;

        boolean clickHandled = this.tryClickCelestialBody(mouseX, mouseY);

        if (!clickHandled) {
            if (this.selectedBody != null) {
                this.unselectCelestialBody();
                this.planetZoom = 0.0F;
            }

            this.mouseDragging = true;
        }

        CelestialBody<?, ?> selectedParent;

        if (this.selectedBody == null || this.selectedBody.parent().isEmpty()) {
            selectedParent = this.celestialBodies.get(SOL);
        } else {
            selectedParent = this.selectedBody.parentValue(this.celestialBodies);
        }

        if (this.selectedParent != selectedParent) {
            this.selectedParent = selectedParent;
        }

        return clickHandled;
    }

    protected boolean tryClickCelestialBody(double mouseX, double mouseY) {
        CelestialBody<?, ?> closestHit = null;
        double closestDistSqr = Double.MAX_VALUE;
        for (Map.Entry<CelestialBody<?, ?>, Vec3> entry : this.planetPositions.entrySet()) {
            CelestialBody<?, ?> candidate = entry.getKey();
            if (this.selectedBody == null && this.isGrandchildBody(candidate) && !this.isSatellite(candidate)) {
                continue;
            }

            double halfIconSize = Math.max(8.0D, entry.getValue().z * 0.5D); // Z-value holds GUI-scaled size on-screen
            double dx = mouseX - entry.getValue().x;
            double dy = mouseY - entry.getValue().y;
            if (Math.abs(dx) <= halfIconSize && Math.abs(dy) <= halfIconSize) {
                double distSqr = dx * dx + dy * dy;
                if (distSqr < closestDistSqr) {
                    closestDistSqr = distSqr;
                    closestHit = candidate;
                }
            }
        }

        if (closestHit != null) {
            CelestialBody<?, ?> bodyClicked = closestHit;
            if (!this.isSameCelestialBody(this.selectedBody, bodyClicked) || !this.isZoomed()) {
                if (this.isSelected() && !this.isSameCelestialBody(this.selectedBody, bodyClicked)) {
                    if (this.isZoomed()) {
                        this.selectionState = EnumSelection.SELECTED;
                    }
                }

                if (!this.isSameCelestialBody(bodyClicked, this.selectedBody)) {
                    this.lastSelectedBody = this.selectedBody;
                    this.animateGrandchildren = 0;
                    if (!this.isGrandchildBody(this.selectedBody) || !this.isSameCelestialBody(this.selectedBody.parentValue(this.celestialBodies), bodyClicked)) {
                        // Only unzoom if the new selected body is not the child of the previously selected body
                        this.selectionState = EnumSelection.UNSELECTED;
                    }
                } else {
                    this.doneZooming = false;
                    this.planetZoom = 0.0F;
                }

                this.selectedBody = bodyClicked;
                this.ticksSinceSelectionF = 0.0F;
                this.selectionState = EnumSelection.values()[this.selectionState.ordinal() + 1];

                if (this.selectionState == EnumSelection.UNSELECTED) {
                    this.preSelectZoom = this.zoom;
                    this.preSelectPosition = this.position;
                }

                if (this.isGrandchildBody(bodyClicked)) {
                    this.selectionState = EnumSelection.ZOOMED;
                }

                if (this.isZoomed()) {
                    this.ticksSinceMenuOpenF = 0.0F;
                }

                return true;
            }
        }
        return false;
    }

    protected boolean isSameCelestialBody(@Nullable CelestialBody<?, ?> a, @Nullable CelestialBody<?, ?> b) {
        if (a == b) {
            return true;
        }
        if (a == null || b == null) {
            return false;
        }
        if (a.isSatellite() && b.isSatellite()) {
            return ((SatelliteConfig) a.config()).getId().equals(((SatelliteConfig) b.config()).getId());
        }
        return a.equals(b);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY == 0.0D) return false;
        float wheel = (float) (scrollY / (this.selectedBody == null ? 5.0D : 2.5D));
        if (this.selectedBody == null || !this.isZoomed()) {
            // Minimum zoom increased from 0.55F to 1F to allow zoom out to see other solar systems
            this.zoom = Mth.clamp(this.zoom + wheel * (this.zoom + 2.0F) / 10.0F, 0.01F, 10.0F);
        } else {
            this.planetZoom = Mth.clamp(this.planetZoom + wheel, -8.0F, 8.0F); // +12 (4x-20x)
        }
        return true;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        this.ticksSinceMenuOpenF += delta;
        this.ticksTotalF += delta;

        if (this.selectedBody != null) {
            this.ticksSinceSelectionF += delta;
        }

        if (this.selectedBody == null && this.ticksSinceUnselectionF >= 0.0F) {
            this.ticksSinceUnselectionF += delta;
        }

        PoseStack matrices = graphics.pose();

        matrices.pushPose();
        RenderSystem.disableBlend();

        RenderSystem.depthMask(false);
        this.drawSpaceBackground(graphics, delta);

        this.setIsometric(delta, matrices);
        float gridSize = 7000.0F; // 194.4F;
        // TODO: Add dynamic map sizing, to allow the map to be small by default and expand when more distant solar systems are added.
        this.drawGrid(graphics, gridSize, this.height / 10.5F);

        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);

        RenderSystem.enableBlend();
        this.drawOrbitRings(graphics, mouseX, mouseY, delta);
        RenderSystem.disableBlend();

        this.drawCelestialBodies(graphics, mouseX, mouseY, delta);
        this.drawSelectionCursor(matrices, delta);

        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);

        matrices.popPose();
        this.drawBorder(graphics);
    }

    protected void drawSelectionCursor(PoseStack matrices, float delta) {
        if (this.selectedBody != null) {
            float scale = 0.0F;
            int size = 0;
            int color = 0;
            float colMod = this.getZoomAdvanced() < 4.9F ? (Mth.sin(this.ticksSinceSelectionF * 0.5F) * 0.5F + 0.5F) : 1.0F;
            switch (this.selectionState) {
                case SELECTED -> {
                    scale = 1.0F / 15.0F;
                    size = Mth.floor(0.5F * this.getWidthForCelestialBody(this.selectedBody) * (this.isGrandchildBody(this.selectedBody) ? 18.0F : 60.0F));
                    color = FastColor.ARGB32.color((int) (255.0F * colMod), 255, 255, 0);
                }
                case ZOOMED -> {
                    scale = Math.max(0.6F, 15.0F / this.ticksSinceSelectionF) / (this.zoom + 1.0F - this.planetZoom);
                    size = this.getWidthForCelestialBody(this.selectedBody) * 26;
                    color = FastColor.ARGB32.color((int) (255.0F * colMod), 102, 204, 255);
                }
            }
            matrices.pushPose();
            this.setupMatrix(this.selectedBody, matrices, scale, delta);
            Graphics.blitCentered(matrices.last().pose(), 0.0F, 0.0F, size, size, 0.0F, SELECTION_CURSOR_U, SELECTION_CURSOR_V, SELECTION_CURSOR_SIZE, SELECTION_CURSOR_SIZE, SELECTION_CURSOR_SIZE, SELECTION_CURSOR_SIZE, SELECTION_CURSOR, color);
            matrices.popPose();
        }
    }

    protected Vector3f getCelestialBodyPosition(CelestialBody<?, ?> body, float delta) {
        if (body == null) {
            return new Vector3f();
        }
        assert this.minecraft != null;
        assert this.minecraft.level != null;
        long time = this.minecraft.level.getGameTime();
        Vector3f bodyPos = new Vector3f((float) body.position().x(time, delta), (float) body.position().y(time, delta), 0.0F);

        if (body.parent().isPresent()) {
            bodyPos.add(this.getCelestialBodyPosition(body.parentValue(this.celestialBodies), delta));
        } else {
            CelestialPosition<?, ?> galaxyPos = body.galaxyValue(this.galaxies, this.celestialBodies).position();
            bodyPos.add((float) galaxyPos.x(time, delta), (float) galaxyPos.y(time, delta), 0.0F);
        }
        return bodyPos;
    }

    public int getWidthForCelestialBody(CelestialBody<?, ?> celestialBody) {
        boolean zoomed = this.isSameCelestialBody(celestialBody, this.selectedBody) && this.selectionState == EnumSelection.SELECTED;
        if (this.isStar(celestialBody)) {
            return zoomed ? 16 : 12;
        } else if (this.isSatellite(celestialBody)) {
            return this.isSameCelestialBody(celestialBody, this.selectedBody) ? 14 : 11;
        } else if (this.isPlanet(celestialBody) || this.isGrandchildBody(celestialBody)) {
            return zoomed ? 11 : 8;
        }
        return 4;
    }

    public void drawCelestialBodies(GuiGraphics graphics, double mouseX, double mouseY, float delta) {
        PoseStack matrices = graphics.pose();
        this.planetPositions.clear();

        for (CelestialBody<?, ?> body : this.bodiesToRender) {
            float alpha = this.getAlpha(body);
            if (alpha > 0.0F) {
                matrices.pushPose();
                float bodyScale = this.isSatellite(body)
                        ? (this.isZoomed() ? 0.26F : 0.60F)
                        : (this.isGrandchildBody(body) ? 0.25F : 1.0F);
                this.setupMatrix(body, matrices, bodyScale, delta);

                if (this.isStar(body)) {
                    this.drawSolarCorona(matrices, this.getWidthForCelestialBody(body), alpha);
                } else if (this.isSatellite(body)) {
                    this.drawStationBeaconHalo(matrices, body, this.getWidthForCelestialBody(body), alpha);
                }

                float pulseScale = this.isSameCelestialBody(body, this.selectedBody)
                        ? 1.0F + 0.06F * Mth.sin(this.ticksSinceSelectionF * 0.22F)
                        : (this.isSatellite(body)
                                ? 1.0F + 0.04F * Mth.sin(this.ticksTotalF * 0.14F + ((SatelliteConfig) body.config()).getId().hashCode())
                                : 1.0F);
                if (pulseScale != 1.0F) {
                    matrices.scale(pulseScale, pulseScale, 1.0F);
                }

                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
                body.display().render(graphics, this.getWidthForCelestialBody(body), mouseX, mouseY, delta);

                Matrix4f planetMatrix = matrices.last().pose();
                Matrix4f projectionMatrix = RenderSystem.getProjectionMatrix().mul(planetMatrix, planetMatrix);
                Matrix4f scaleVec = new Matrix4f();
                scaleVec.m00(projectionMatrix.m00());
                scaleVec.m11(projectionMatrix.m11());
                scaleVec.m22(projectionMatrix.m22());
                Vector4f newVec = scaleVec.transform(new Vector4f(2.0F, -2.0F, 0.0F, 0.0F), new Vector4f());

                double planetX = 0.5D * (1.0D + projectionMatrix.m30()) * this.minecraft.getWindow().getGuiScaledWidth();
                double planetY = 0.5D * (1.0D - projectionMatrix.m31()) * this.minecraft.getWindow().getGuiScaledHeight();
                double iconSize = Math.abs(newVec.y) * 0.5D * (double) this.minecraft.getWindow().getGuiScaledHeight();
                iconSize *= ((body.type() instanceof Star ? 2.2D : 1.5D) + (this.isSameCelestialBody(body, this.selectedBody) ? 0.35D : 0.0D));
                iconSize = Mth.clamp(iconSize, 12.0D, 48.0D);

                this.planetPositions.put(body, new Vec3(planetX, planetY, iconSize)); // Store size on-screen in Z-value for ease
                matrices.popPose();
            }
        }
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /**
     * Draws border around gui
     */
    public void drawBorder(GuiGraphics graphics) {
        graphics.fill(0, 0, this.borderSize, this.height, BORDER_Z, BORDER_GREY);
        graphics.fill(this.width - this.borderSize, 0, this.width, this.height, BORDER_Z, BORDER_GREY);
        graphics.fill(0, 0, this.width, this.borderSize, BORDER_Z, BORDER_GREY);
        graphics.fill(0, this.height - this.borderSize, this.width, this.height, BORDER_Z, BORDER_GREY);
        graphics.fill(this.borderSize, this.borderSize, this.borderSize + this.borderEdgeSize, this.height - this.borderSize, BORDER_Z, BORDER_EDGE_TOP_LEFT);
        graphics.fill(this.borderSize, this.borderSize, this.width - this.borderSize, this.borderSize + this.borderEdgeSize, BORDER_Z, BORDER_EDGE_TOP_LEFT);
        graphics.fill(this.width - this.borderSize - this.borderEdgeSize, this.borderSize, this.width - this.borderSize, this.height - this.borderSize, BORDER_Z, BORDER_EDGE_BOTTOM_RIGHT);
        graphics.fill(this.borderSize + this.borderEdgeSize, this.height - this.borderSize - this.borderEdgeSize, this.width - this.borderSize, this.height - this.borderSize, BORDER_Z, BORDER_EDGE_BOTTOM_RIGHT);
    }

    /**
     * Rotates/translates/scales to appropriate values before drawing celestial bodies
     */
    public void setIsometric(float delta, PoseStack matrices) {
        matrices.setIdentity();
        matrices.translate(0.5F * this.width, 0.5F * this.height, 0.0F);
        matrices.mulPose(Axis.XP.rotationDegrees(55.0F));
        matrices.mulPose(Axis.ZN.rotationDegrees(45.0F));

        this.position = this.getTranslationAdvanced(delta);
        this.zoom = this.getZoomAdvanced();
        float scale = this.zoom + 1.1F;
        matrices.scale(scale, scale, scale);
        matrices.translate(-this.position.x, -this.position.y, 0.0F);
    }

    /**
     * Draw animated pixel-art deep space nebula, parallax twinkling stars, and occasional shooting stars
     */
    protected void drawSpaceBackground(GuiGraphics graphics, float delta) {
        graphics.fill(0, 0, this.width, this.height, 0, SPACE_BASE_COLOR);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        // Pixel-art nebula backdrop with subtle parallax drift & gentle breathing glow
        float driftX = Mth.clamp(-this.position.x * 0.04F, -24.0F, 24.0F);
        float driftY = Mth.clamp(-this.position.y * 0.04F, -16.0F, 16.0F);
        float nebulaPulse = 0.88F + 0.12F * Mth.sin(this.ticksTotalF * 0.025F);
        int nebulaColor = FastColor.ARGB32.color((int) (235.0F * nebulaPulse), 255, 255, 255);
        Graphics.blitRaw(
                graphics.pose().last().pose(),
                -28.0F + driftX, -20.0F + driftY,
                this.width + 28.0F + driftX, this.height + 20.0F + driftY,
                0.0F, 0.0F, 0.0F, 1.0F, 1.0F,
                CELESTIAL_SPACE_BG, nebulaColor
        );

        // Multi-layer parallax twinkling pixel stars
        Matrix4f matrix = graphics.pose().last().pose();
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float[] parallaxFactors = {0.04F, 0.10F, 0.18F};

        for (BackgroundStar star : this.backgroundStars) {
            float p = parallaxFactors[star.layer];
            float sx = wrapCoord(star.normX * this.width - this.position.x * p, this.width);
            float sy = wrapCoord(star.normY * this.height - this.position.y * p, this.height);

            float twinkle = 0.55F + 0.45F * Mth.sin(this.ticksTotalF * star.twinkleSpeed + star.phase);
            int baseAlpha = switch (star.layer) {
                case 0 -> (int) (115.0F * twinkle);
                case 1 -> (int) (210.0F * twinkle);
                default -> (int) (255.0F * (0.72F + 0.28F * twinkle));
            };

            float s = star.size;
            addQuad(buffer, matrix, sx, sy, s, s, star.r, star.g, star.b, baseAlpha);

            if (star.cross) {
                int armAlpha = (int) (baseAlpha * (0.35F + 0.35F * twinkle));
                float arm = s;
                addQuad(buffer, matrix, sx - arm, sy, arm, s, star.r, star.g, star.b, armAlpha);
                addQuad(buffer, matrix, sx + s, sy, arm, s, star.r, star.g, star.b, armAlpha);
                addQuad(buffer, matrix, sx, sy - arm, s, arm, star.r, star.g, star.b, armAlpha);
                addQuad(buffer, matrix, sx, sy + s, s, arm, star.r, star.g, star.b, armAlpha);
            }
        }

        // Occasional animated shooting star streaking across deep space
        float cycle = this.ticksTotalF % 160.0F;
        if (cycle < 22.0F) {
            int burstIdx = (int) (this.ticksTotalF / 160.0F);
            float h1 = Mth.sin(burstIdx * 19.19F) * 43758.5453F;
            float f1 = h1 - Mth.floor(h1);
            float h2 = Mth.sin(burstIdx * 47.73F) * 24634.6345F;
            float f2 = h2 - Mth.floor(h2);

            float t = cycle / 22.0F;
            float startX = (0.15F + f1 * 0.65F) * this.width;
            float startY = (0.08F + f2 * 0.35F) * this.height;
            float headX = startX + t * 110.0F;
            float headY = startY + t * 52.0F;
            float fade = Mth.sin(t * Mth.PI);

            for (int seg = 0; seg < 6; seg++) {
                float segFade = fade * (1.0F - seg / 6.0F);
                int a = (int) (220.0F * segFade);
                float px = headX - seg * 5.0F;
                float py = headY - seg * 2.35F;
                float sz = seg == 0 ? 2.0F : 1.5F;
                addQuad(buffer, matrix, px, py, sz, sz, 220, 240, 255, a);
            }
        }

        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.disableBlend();
    }

    private static float wrapCoord(float value, int max) {
        if (max <= 0) {
            return 0.0F;
        }
        float mod = value % max;
        return mod < 0.0F ? mod + max : mod;
    }

    private static void addQuad(BufferBuilder buffer, Matrix4f matrix, float x, float y, float w, float h, int r, int g, int b, int a) {
        if (a <= 0) {
            return;
        }
        buffer.addVertex(matrix, x, y, 0.0F).setColor(r, g, b, a)
                .addVertex(matrix, x, y + h, 0.0F).setColor(r, g, b, a)
                .addVertex(matrix, x + w, y + h, 0.0F).setColor(r, g, b, a)
                .addVertex(matrix, x + w, y, 0.0F).setColor(r, g, b, a);
    }

    /**
     * Draw pulsing pixel-art solar corona glow behind stars
     */
    protected void drawSolarCorona(PoseStack matrices, int starSize, float alpha) {
        float pulse = 1.0F + 0.10F * Mth.sin(this.ticksTotalF * 0.08F);
        float coronaSize = starSize * 2.8F * pulse;
        float rotation = (this.ticksTotalF * 0.35F) % 360.0F;
        int color = FastColor.ARGB32.color((int) (alpha * 220.0F), 255, 255, 255);

        matrices.pushPose();
        matrices.mulPose(Axis.ZP.rotationDegrees(rotation));
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        Graphics.blitCentered(matrices.last().pose(), 0.0F, 0.0F, coronaSize, coronaSize, 0.0F, 0, 0, 32, 32, 32, 32, CELESTIAL_SOLAR_CORONA, color);
        RenderSystem.disableBlend();
        matrices.popPose();
    }

    /**
     * Draws an animated pulsing orbital radar/transponder halo behind each accessible space station
     * icon so stations read clearly against the starfield and animate smoothly while orbiting.
     */
    protected void drawStationBeaconHalo(PoseStack matrices, CelestialBody<?, ?> station, int iconWidth, float alpha) {
        SatelliteConfig cfg = (SatelliteConfig) station.config();
        boolean isSelected = this.isSameCelestialBody(station, this.selectedBody);
        boolean isPublic = cfg.getOwnershipData().open();
        float phase = (Math.abs(cfg.getId().hashCode()) % 360) * Mth.DEG_TO_RAD;
        float cycle = (this.ticksTotalF * 0.045F + phase) % 1.0F;

        float baseRadius = iconWidth * 0.62F;
        float pulseRadius = baseRadius * (0.95F + cycle * 0.85F);
        float ringAlpha = alpha * (1.0F - cycle) * (isSelected ? 0.85F : 0.60F);

        int r = isSelected ? 120 : (isPublic ? 90 : 80);
        int g = isSelected ? 245 : (isPublic ? 235 : 210);
        int b = isSelected ? 255 : (isPublic ? 155 : 255);

        Matrix4f model = matrices.last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        // Soft glowing transponder diamond backdrop
        float glowHalf = iconWidth * (0.58F + 0.08F * Mth.sin(this.ticksTotalF * 0.16F + phase));
        int glowA = (int) (alpha * (isSelected ? 110.0F : 72.0F));
        BufferBuilder glow = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        glow.addVertex(model, 0.0F, -glowHalf, 0.0F).setColor(r, g, b, glowA)
                .addVertex(model, -glowHalf, 0.0F, 0.0F).setColor(r, g, b, glowA)
                .addVertex(model, 0.0F, glowHalf, 0.0F).setColor(r, g, b, glowA)
                .addVertex(model, glowHalf, 0.0F, 0.0F).setColor(r, g, b, glowA);
        BufferUploader.drawWithShader(glow.buildOrThrow());

        // Expanding animated radar ping ring (24-segment quad annulus for consistent GPU/Sodium rendering)
        if (ringAlpha > 0.02F) {
            int segs = 24;
            int a = (int) (255.0F * ringAlpha);
            float innerR = Math.max(0.5F, pulseRadius - 0.45F);
            float outerR = pulseRadius + 0.45F;
            BufferBuilder ring = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            for (int i = 0; i < segs; i++) {
                float t0 = (float) (i * (Math.PI * 2.0D / segs));
                float t1 = (float) ((i + 1) * (Math.PI * 2.0D / segs));
                float c0 = Mth.cos(t0);
                float s0 = Mth.sin(t0);
                float c1 = Mth.cos(t1);
                float s1 = Mth.sin(t1);
                ring.addVertex(model, c0 * innerR, s0 * innerR, 0.0F).setColor(r, g, b, a)
                        .addVertex(model, c0 * outerR, s0 * outerR, 0.0F).setColor(r, g, b, a)
                        .addVertex(model, c1 * outerR, s1 * outerR, 0.0F).setColor(r, g, b, a)
                        .addVertex(model, c1 * innerR, s1 * innerR, 0.0F).setColor(r, g, b, a);
            }
            BufferUploader.drawWithShader(ring.buildOrThrow());
        }

        RenderSystem.disableBlend();
    }

    /**
     * Draw background grid
     */
    public void drawGrid(GuiGraphics graphics, float gridSize, float gridScale) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        VertexConsumer buffer = graphics.bufferSource().getBuffer(RenderType.LINES);
        Matrix4f model = graphics.pose().last().pose();

        RenderSystem.lineWidth(1.5F);
        gridSize += 0.5F * gridScale;
        float gridPulse = 0.88F + 0.12F * Mth.sin(this.ticksTotalF * 0.03F);

        int idx = 0;
        for (float v = -gridSize; v <= gridSize; v += gridScale) {
            boolean major = (idx % 2 == 0);
            int r = major ? 24 : 12;
            int g = major ? 96 : 60;
            int b = major ? 184 : 130;
            int a = (int) ((major ? 92 : 42) * gridPulse);
            buffer.addVertex(model, v, -gridSize, 0.0F).setColor(r, g, b, a).setNormal(1.0F, 1.0F, 1.0F)
                    .addVertex(model, v, gridSize, 0.0F).setColor(r, g, b, a).setNormal(1.0F, 1.0F, 1.0F)
                    .addVertex(model, -gridSize, v, 0.0F).setColor(r, g, b, a).setNormal(1.0F, 0.0F, 1.0F)
                    .addVertex(model, gridSize, v, 0.0F).setColor(r, g, b, a).setNormal(1.0F, 0.0F, 1.0F);
            idx++;
        }

        graphics.bufferSource().endBatch();
        RenderSystem.disableBlend();
    }

    /**
     * Draw orbit circles on gui
     */
    public void drawOrbitRings(GuiGraphics graphics, double mouseX, double mouseY, float delta) {
        RenderSystem.lineWidth(4.0F);
        int count = 0;

        for (CelestialBody<?, ?> body : this.bodiesToRender) {
            if (this.isSatellite(body) && this.selectedBody == null) {
                continue;
            }
            Vector3f systemOffset = new Vector3f();
            if (body.parent().isPresent()) {
                systemOffset = this.getCelestialBodyPosition(body.parentValue(this.celestialBodies), delta);
            }
            if (body.ring().render(body, graphics, count, systemOffset, this.getAlpha(body), this.lineScale(body), mouseX, mouseY, delta))
                count++;
        }
        RenderSystem.lineWidth(1.0F);
    }

    /**
     * Returns the transparency of the selected body.
     * <p>
     * Hidden bodies will return 0.0, opaque bodies will return 1.0, and ones fading in/out will pass between those two values
     */
    public float getAlpha(CelestialBody<?, ?> body) {
        float alpha = 1.0F;

        if (this.isSatellite(body)) {
            boolean isPossible = ((Satellite) body.type()).ownershipData(body.config()).canAccess(Objects.requireNonNull(this.minecraft).player);
            if (!isPossible) {
                return 0.0F;
            }
            if (this.selectedBody == null) {
                return 0.95F;
            }
            boolean selected = this.isSameCelestialBody(body, this.selectedBody)
                    || this.isSameCelestialBody(body.parentValue(this.celestialBodies), this.selectedBody);
            boolean isSibling = this.selectedBody.parent().isPresent()
                    && body.parent().equals(this.selectedBody.parent());
            return (selected || isSibling) ? 1.0F : 0.0F;
        }

        if (this.isGrandchildBody(body)) {
            boolean isSelectedStationParent = this.selectedBody != null
                    && this.isSatellite(this.selectedBody)
                    && this.selectedBody.parent().isPresent()
                    && this.isSameCelestialBody(body, this.selectedBody.parentValue(this.celestialBodies));
            boolean selected = this.isSameCelestialBody(body, this.selectedBody)
                    || isSelectedStationParent
                    || (this.isSameCelestialBody(body.parentValue(this.celestialBodies), this.selectedBody) && this.selectionState != EnumSelection.SELECTED);
            boolean ready = this.lastSelectedBody != null || this.ticksSinceSelectionF > 35.0F;
            boolean isSibling = this.selectedBody != null
                    && this.selectedBody.parent().isPresent()
                    && body.parent().equals(this.selectedBody.parent());
            if (!selected && !isSibling) {
                alpha = 0.0F;
            } else if (this.isZoomed() && (!selected || !ready) && !isSibling) {
                alpha = Mth.clamp((this.ticksSinceSelectionF - 30.0F) / 15.0F, 0.0F, 1.0F);
            }
        } else {
            boolean isSelected = this.selectedBody == body;
            boolean isChildSelected = this.isGrandchildBody(this.selectedBody);
            boolean isOwnChildSelected = isChildSelected && this.selectedBody.parentValue(this.celestialBodies) == body;

            if (!isSelected && !isOwnChildSelected && (this.isZoomed() || isChildSelected)) {
                if (this.lastSelectedBody != null || isChildSelected) {
                    alpha = 0.0F;
                } else {
                    alpha = 1.0F - Math.min(this.ticksSinceSelectionF / 25.0F, 1.0F);
                }
            }
        }

        return alpha;
    }

    protected boolean isZoomed() {
        return this.selectionState == EnumSelection.ZOOMED;
    }

    protected boolean isSelected() {
        return this.selectionState != EnumSelection.UNSELECTED;
    }

    protected void setupMatrix(CelestialBody<?, ?> body, PoseStack matrices, float scaleXZ, float delta) {
        Vector3f celestialBodyPosition = this.getCelestialBodyPosition(body, delta);
        matrices.translate(celestialBodyPosition.x(), celestialBodyPosition.y(), celestialBodyPosition.z());
        matrices.mulPose(Axis.ZP.rotationDegrees(45.0F));
        matrices.mulPose(Axis.XN.rotationDegrees(55.0F));
        if (scaleXZ != 1.0F) {
            matrices.scale(scaleXZ, scaleXZ, 1.0F);
        }
    }

    @Contract("_, _, _ -> new")
    protected static @NotNull Vec2 lerpVec2(float delta, @NotNull Vec2 start, @NotNull Vec2 end) {
        return new Vec2(Mth.lerp(delta, start.x, end.x), Mth.lerp(delta, start.y, end.y));
    }

    @Override
    public void onSatelliteUpdated(CelestialBody<SatelliteConfig, SatelliteType> satellite, boolean added) {
        if (satellite == null) {
            return;
        }
        net.minecraft.resources.ResourceLocation id = satellite.config().getId();
        this.bodiesToRender.removeIf(b -> b.isSatellite() && ((SatelliteConfig) b.config()).getId().equals(id));
        if (added) {
            this.bodiesToRender.add(satellite);
        }

        this.sortBodiesToRender();
    }

    protected enum EnumSelection {
        UNSELECTED,
        SELECTED,
        ZOOMED
    }
}
