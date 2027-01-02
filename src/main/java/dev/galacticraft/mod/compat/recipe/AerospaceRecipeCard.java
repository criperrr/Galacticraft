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

package dev.galacticraft.mod.compat.recipe;

import dev.galacticraft.mod.client.gui.theme.GCGuiAnimator;
import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCatalog.ProcessEntry;
import dev.galacticraft.mod.compat.recipe.AerospaceRecipeCatalog.ProcessKind;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Shared Aerospace V4 ("Hibrido NASA/SpaceX") rendering primitives and exact verified layout geometry
 * for REI, JEI, and EMI recipe viewer cards.
 *
 * <p>All coordinates are expressed in card-local pixels relative to card origin {@code (0, 0)} and
 * use 16x16 item top-left coordinates for slots (with 18x18 recessed wells drawn at {@code x-1, y-1}).
 */
@Environment(EnvType.CLIENT)
public final class AerospaceRecipeCard {
    // -------------------------------------------------------------------------
    // Core machine card dimensions & coordinates (verified zero-overlap)
    // -------------------------------------------------------------------------

    // Circuit Fabricator (202x112)
    public static final int FAB_W = 202;
    public static final int FAB_H = 112;
    public static final int FAB_DIAMOND_X = 31, FAB_DIAMOND_Y = 29;
    public static final int FAB_SILICON1_X = 31, FAB_SILICON1_Y = 52;
    public static final int FAB_REDSTONE_X = 31, FAB_REDSTONE_Y = 75;
    public static final int FAB_SILICON2_X = 84, FAB_SILICON2_Y = 27;
    public static final int FAB_EXTRA_X = 135, FAB_EXTRA_Y = 29;
    public static final int FAB_OUT_X = 177, FAB_OUT_Y = 51;

    // Compressor (206x112)
    public static final int COMP_W = 206;
    public static final int COMP_H = 112;
    public static final int COMP_GRID_X = 8, COMP_GRID_Y = 29;
    public static final int COMP_FUEL_X = 86, COMP_FUEL_Y = 55;
    public static final int COMP_OUT_X = 185, COMP_OUT_Y = 47;

    // Electric Compressor (212x112)
    public static final int ECOMP_W = 212;
    public static final int ECOMP_H = 112;
    public static final int ECOMP_GRID_X = 22, ECOMP_GRID_Y = 29;
    public static final int ECOMP_OUT1_X = 189, ECOMP_OUT1_Y = 37;
    public static final int ECOMP_OUT2_X = 189, ECOMP_OUT2_Y = 59;

    // Electric Furnace & Electric Arc Furnace (186x112)
    public static final int FURN_W = 186;
    public static final int FURN_H = 112;
    public static final int FURN_IN_X = 26, FURN_IN_Y = 47;
    public static final int FURN_OUT_X = 159, FURN_OUT_Y = 47;
    public static final int ARC_OUT1_X = 159, ARC_OUT1_Y = 36;
    public static final int ARC_OUT2_X = 159, ARC_OUT2_Y = 58;

    // Food Canner (208x116)
    public static final int CAN_W = 208;
    public static final int CAN_H = 116;
    public static final int CAN_EMPTY_X = 24, CAN_EMPTY_Y = 25;
    public static final int CAN_PREVIEW_X = 24, CAN_PREVIEW_Y = 52;
    public static final int CAN_OUT_X = 24, CAN_OUT_Y = 79;
    public static final int CAN_GRID_X = 133, CAN_GRID_Y = 24;

    private AerospaceRecipeCard() {
    }

    /**
     * Exact card-local slot/tank coordinate specification for a {@link ProcessEntry}.
     */
    public record SlotPos(int x, int y, @NotNull GCGuiTheme.SlotRole role) {
    }

    public record TankRect(int x, int y, int w, int h, boolean gas) {
    }

    public record ProcessLayout(
            @NotNull List<SlotPos> itemInputs,
            @NotNull List<TankRect> fluidInputs,
            @NotNull List<SlotPos> catalysts,
            @NotNull List<SlotPos> itemOutputs,
            @NotNull List<TankRect> fluidOutputs
    ) {
    }

    /**
     * Clears any cached client recipe card session state on disconnect or resource reload.
     */
    public static void clearSession() {
    }

    /**
     * Pause-safe calm animation clock in seconds (never uses {@code System.currentTimeMillis()}).
     */
    public static float calmSeconds() {
        Minecraft mc = Minecraft.getInstance();
        float partial = mc.getTimer().getGameTimeDeltaPartialTick(true);
        return GCGuiAnimator.getCalmSeconds(mc.level, partial);
    }

    /**
     * Computes cyclic normalized progress in {@code [0, 1]} for a recipe duration in ticks.
     */
    public static float cycleProgress(int processingTicks) {
        float period = Math.max(1.5F, (processingTicks / 20.0F) * 0.45F);
        float t = calmSeconds();
        return (t % period) / period;
    }

    // -------------------------------------------------------------------------
    // Core Drawing Primitives
    // -------------------------------------------------------------------------

    public static void drawCard(
            GuiGraphics graphics,
            int x,
            int y,
            int w,
            int h,
            Component title,
            Component footer,
            int accentColor,
            float animSeconds
    ) {
        Font font = Minecraft.getInstance().font;
        GCGuiTheme.drawChassis(graphics, x, y, w, h);
        GCGuiTheme.drawStatusLed(graphics, x + 6, y + 6, accentColor, animSeconds);
        GCGuiTheme.drawScaledText(graphics, font, title, x + 16, y + 5, GCGuiTheme.TEXT_PRIMARY, 1.0F, 0, w - 24);

        // Recessed Dark-OLED telemetry footer pill
        int footX = x + 6;
        int footY = y + h - 14;
        int footW = w - 12;
        int footH = 11;
        GCGuiTheme.drawOledPanel(graphics, footX, footY, footW, footH, GCGuiTheme.OLED_BORDER, false);
        GCGuiTheme.drawScaledText(graphics, font, footer, x + w / 2, footY + 2, GCGuiTheme.TEXT_PRIMARY, 0.85F, 1, footW - 8);
    }

    public static void drawHardwareOled(
            GuiGraphics graphics,
            int x,
            int y,
            int w,
            int h,
            ResourceLocation sprite,
            int drawW,
            int drawH,
            int texW,
            int texH,
            int borderColor,
            float progress,
            int accentColor
    ) {
        GCGuiTheme.drawOledPanel(graphics, x, y, w, h, borderColor, true);
        int sx = x + (w - drawW) / 2;
        int sy = y + Math.max(1, (h - 6 - drawH) / 2);
        if (drawW == texW && drawH == texH) {
            GCGuiTheme.drawBlendedSprite(graphics, sprite, sx, sy, drawW, drawH);
        } else {
            GCGuiTheme.drawBlendedSpriteScaled(graphics, sprite, sx, sy, drawW, drawH, texW, texH);
        }

        // Compact recessed progress gauge along bottom inner edge of OLED
        int barX = x + 5;
        int barY = y + h - 5;
        int barW = w - 10;
        graphics.fill(barX, barY, barX + barW, barY + 3, 0xFF101722);
        int fillW = Math.round(barW * Mth.clamp(progress, 0.0F, 1.0F));
        if (fillW > 0) {
            graphics.fill(barX, barY, barX + fillW, barY + 3, accentColor);
            graphics.fill(barX + Math.max(0, fillW - 2), barY, barX + fillW, barY + 3, 0xAAFFFFFF);
        }
    }

    public static void drawSlot(GuiGraphics graphics, int x, int y, GCGuiTheme.SlotRole role) {
        GCGuiTheme.drawSlotWell(graphics, x, y, role, false);
    }

    public static void drawMountedSlot(GuiGraphics graphics, int x, int y, GCGuiTheme.SlotRole role) {
        GCGuiTheme.drawMountedSlotWell(graphics, x, y, role, false);
    }

    public static void drawTankBezel(GuiGraphics graphics, int x, int y, int w, int h) {
        GCGuiTheme.drawTankFrame(graphics, x, y, w, h, false);
    }

    public static void drawTankGlass(GuiGraphics graphics, int x, int y, int w, int h, float fillRatio, boolean gas, float animSeconds) {
        GCGuiTheme.drawTankOverlay(graphics, x, y, w, h, fillRatio, gas, true, true, animSeconds);
    }

    public static void drawCapacitor(GuiGraphics graphics, int x, int y, int w, int h, float fill, float animSeconds) {
        GCGuiTheme.drawCapacitor(graphics, x, y, w, h, fill, false, true, animSeconds);
    }

    public static void drawFlowH(GuiGraphics graphics, int x, int y, int len, int color, float animSeconds) {
        GCGuiTheme.drawPipeFlowH(graphics, x, y, len, color, true, animSeconds, false);
    }

    public static void drawCadSpecOled(
            GuiGraphics graphics,
            int x,
            int y,
            int w,
            int h,
            Component header,
            List<Component> lines,
            int accentColor,
            float progress
    ) {
        Font font = Minecraft.getInstance().font;
        GCGuiTheme.drawOledPanel(graphics, x, y, w, h, accentColor, true);
        GCGuiTheme.drawScaledText(graphics, font, header, x + w / 2, y + 6, accentColor, 0.85F, 1, w - 8);
        graphics.fill(x + 4, y + 16, x + w - 4, y + 17, 0x6638D9F5);

        int ly = y + 22;
        for (int i = 0; i < lines.size() && ly + 8 < y + h - 10; i++) {
            int color = (i == 0) ? GCGuiTheme.TEXT_PRIMARY : GCGuiTheme.TEXT_MUTED;
            GCGuiTheme.drawScaledText(graphics, font, lines.get(i), x + w / 2, ly, color, 0.8F, 1, w - 8);
            ly += 11;
        }

        int barX = x + 5;
        int barY = y + h - 7;
        int barW = w - 10;
        graphics.fill(barX, barY, barX + barW, barY + 3, 0xFF101722);
        int fillW = Math.round(barW * Mth.clamp(progress, 0.0F, 1.0F));
        if (fillW > 0) {
            graphics.fill(barX, barY, barX + fillW, barY + 3, accentColor);
        }
    }

    // -------------------------------------------------------------------------
    // Core Legacy Machine Card Renderers (Shared by REI, JEI, EMI)
    // -------------------------------------------------------------------------

    public static void drawCircuitFabricatorCard(GuiGraphics graphics, int x, int y, Component title, int processingTicks) {
        float anim = calmSeconds();
        float prog = cycleProgress(processingTicks);
        Component footer = Component.translatable("ui.galacticraft.recipe.time_energy", AerospaceRecipeCatalog.formatSeconds(processingTicks), 20);
        drawCard(graphics, x, y, FAB_W, FAB_H, title, footer, GCGuiTheme.CYAN, anim);
        drawCapacitor(graphics, x + 6, y + 22, 10, 58, 0.82F, anim);
        GCGuiTheme.drawOledPanel(graphics, x + 22, y + 20, 140, 76, GCGuiTheme.CYAN, false);
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.CIRCUIT_PCB, x + 24, y + 20, 136, 76);

        // Animated progress shimmer along the PCB trace
        int traceW = Math.round(92.0F * prog);
        if (traceW > 0) {
            graphics.fill(x + 48, y + 58, x + 48 + traceW, y + 60, 0xAA38D9F5);
        }
        drawMountedSlot(graphics, x + FAB_DIAMOND_X, y + FAB_DIAMOND_Y, GCGuiTheme.SlotRole.INPUT);
        drawMountedSlot(graphics, x + FAB_SILICON1_X, y + FAB_SILICON1_Y, GCGuiTheme.SlotRole.INPUT);
        drawMountedSlot(graphics, x + FAB_REDSTONE_X, y + FAB_REDSTONE_Y, GCGuiTheme.SlotRole.INPUT);
        drawMountedSlot(graphics, x + FAB_SILICON2_X, y + FAB_SILICON2_Y, GCGuiTheme.SlotRole.INPUT);
        drawMountedSlot(graphics, x + FAB_EXTRA_X, y + FAB_EXTRA_Y, GCGuiTheme.SlotRole.INPUT);

        drawFlowH(graphics, x + 162, y + 57, 14, GCGuiTheme.EMERALD, anim);
        drawSlot(graphics, x + FAB_OUT_X, y + FAB_OUT_Y, GCGuiTheme.SlotRole.OUTPUT);
    }

    public static void drawCompressorCard(GuiGraphics graphics, int x, int y, Component title, int processingTicks) {
        float anim = calmSeconds();
        float prog = cycleProgress(processingTicks);
        Component footer = Component.translatable("ui.galacticraft.recipe.time_fuel", AerospaceRecipeCatalog.formatSeconds(processingTicks));
        drawCard(graphics, x, y, COMP_W, COMP_H, title, footer, GCGuiTheme.AMBER, anim);
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                drawSlot(graphics, x + COMP_GRID_X + c * 18, y + COMP_GRID_Y + r * 18, GCGuiTheme.SlotRole.INPUT);
            }
        }
        drawFlowH(graphics, x + 62, y + 53, 7, GCGuiTheme.AMBER, anim);
        drawHardwareOled(graphics, x + 69, y + 20, 108, 76, GCGuiSprites.COMPRESSOR, 104, 74, 104, 74, GCGuiTheme.AMBER, prog, GCGuiTheme.AMBER);
        drawMountedSlot(graphics, x + COMP_FUEL_X, y + COMP_FUEL_Y, GCGuiTheme.SlotRole.FUEL);

        // Animated thermal ember indicator above mounted fuel bay
        float ember = GCGuiAnimator.pulse(anim, 6.0F);
        int flameH = 3 + Math.round(ember * 6.0F);
        graphics.fill(x + 90, y + 48 - flameH, x + 98, y + 48, GCGuiTheme.AMBER_HOT);

        drawFlowH(graphics, x + 177, y + 53, 7, GCGuiTheme.EMERALD, anim);
        drawSlot(graphics, x + COMP_OUT_X, y + COMP_OUT_Y, GCGuiTheme.SlotRole.OUTPUT);
    }

    public static void drawElectricCompressorCard(GuiGraphics graphics, int x, int y, Component title, int processingTicks) {
        float anim = calmSeconds();
        float prog = cycleProgress(processingTicks);
        Component footer = Component.translatable("ui.galacticraft.recipe.time_energy", AerospaceRecipeCatalog.formatSeconds(processingTicks), 75);
        drawCard(graphics, x, y, ECOMP_W, ECOMP_H, title, footer, GCGuiTheme.CYAN, anim);
        drawCapacitor(graphics, x + 6, y + 22, 10, 58, 0.85F, anim);
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                drawSlot(graphics, x + ECOMP_GRID_X + c * 18, y + ECOMP_GRID_Y + r * 18, GCGuiTheme.SlotRole.INPUT);
            }
        }
        drawFlowH(graphics, x + 76, y + 53, 6, GCGuiTheme.CYAN, anim);
        drawHardwareOled(graphics, x + 82, y + 20, 98, 76, GCGuiSprites.ELECTRIC_COMPRESSOR, 94, 67, 104, 74, GCGuiTheme.CYAN, prog, GCGuiTheme.CYAN);
        drawFlowH(graphics, x + 180, y + 53, 8, GCGuiTheme.EMERALD, anim);
        drawSlot(graphics, x + ECOMP_OUT1_X, y + ECOMP_OUT1_Y, GCGuiTheme.SlotRole.OUTPUT);
        drawSlot(graphics, x + ECOMP_OUT2_X, y + ECOMP_OUT2_Y, GCGuiTheme.SlotRole.OUTPUT);
    }

    public static void drawElectricFurnaceCard(GuiGraphics graphics, int x, int y, Component title, int processingTicks, float xp, boolean arcFurnace, int bonusPercent) {
        float anim = calmSeconds();
        float prog = cycleProgress(processingTicks);
        int accent = arcFurnace ? GCGuiTheme.CYAN : GCGuiTheme.AMBER;
        Component footer = arcFurnace && bonusPercent > 0
                ? Component.translatable("ui.galacticraft.recipe.time_xp_bonus",
                        AerospaceRecipeCatalog.formatSeconds(processingTicks),
                        AerospaceRecipeCatalog.formatNumber(xp),
                        bonusPercent)
                : Component.translatable("ui.galacticraft.recipe.time_xp_energy",
                        AerospaceRecipeCatalog.formatSeconds(processingTicks),
                        AerospaceRecipeCatalog.formatNumber(xp),
                        arcFurnace ? 80 : 50);
        drawCard(graphics, x, y, FURN_W, FURN_H, title, footer, accent, anim);
        drawCapacitor(graphics, x + 6, y + 22, 10, 58, 0.80F, anim);
        drawSlot(graphics, x + FURN_IN_X, y + FURN_IN_Y, GCGuiTheme.SlotRole.INPUT);
        drawFlowH(graphics, x + 44, y + 53, 8, accent, anim);
        drawHardwareOled(
                graphics,
                x + 52, y + 20, 96, 76,
                arcFurnace ? GCGuiSprites.ELECTRIC_ARC_FURNACE : GCGuiSprites.ELECTRIC_FURNACE,
                92, 66, 104, 74,
                accent,
                prog,
                accent
        );
        drawFlowH(graphics, x + 148, y + 53, 10, GCGuiTheme.EMERALD, anim);
        if (arcFurnace) {
            drawSlot(graphics, x + ARC_OUT1_X, y + ARC_OUT1_Y, GCGuiTheme.SlotRole.OUTPUT);
            drawSlot(graphics, x + ARC_OUT2_X, y + ARC_OUT2_Y, GCGuiTheme.SlotRole.OUTPUT);
        } else {
            drawSlot(graphics, x + FURN_OUT_X, y + FURN_OUT_Y, GCGuiTheme.SlotRole.OUTPUT);
        }
    }

    public static void drawFoodCannerCard(GuiGraphics graphics, int x, int y, Component title) {
        float anim = calmSeconds();
        float prog = cycleProgress(80);
        Component footer = Component.translatable("ui.galacticraft.recipe.canning_footer");
        drawCard(graphics, x, y, CAN_W, CAN_H, title, footer, GCGuiTheme.EMERALD, anim);
        drawCapacitor(graphics, x + 6, y + 22, 10, 58, 0.78F, anim);
        drawSlot(graphics, x + CAN_EMPTY_X, y + CAN_EMPTY_Y, GCGuiTheme.SlotRole.INPUT);
        drawSlot(graphics, x + CAN_PREVIEW_X, y + CAN_PREVIEW_Y, GCGuiTheme.SlotRole.GENERIC);
        drawSlot(graphics, x + CAN_OUT_X, y + CAN_OUT_Y, GCGuiTheme.SlotRole.OUTPUT);

        drawFlowH(graphics, x + 42, y + 58, 8, GCGuiTheme.EMERALD, anim);
        drawHardwareOled(graphics, x + 50, y + 20, 76, 78, GCGuiSprites.FOOD_CANNER, 72, 54, 96, 72, GCGuiTheme.EMERALD, prog, GCGuiTheme.EMERALD);
        drawFlowH(graphics, x + 126, y + 58, 6, GCGuiTheme.CYAN, anim);

        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 4; c++) {
                drawSlot(graphics, x + CAN_GRID_X + c * 18, y + CAN_GRID_Y + r * 18, GCGuiTheme.SlotRole.INPUT);
            }
        }
    }

    // -------------------------------------------------------------------------
    // Universal Process Layout Engine (17 Modern Aerospace Process Categories)
    // -------------------------------------------------------------------------

    public static @NotNull ProcessLayout layoutFor(@NotNull ProcessEntry entry) {
        return switch (entry.kind()) {
            case THERMAL_DESORPTION -> new ProcessLayout(
                    List.of(new SlotPos(24, 47, GCGuiTheme.SlotRole.INPUT)),
                    List.of(),
                    List.of(),
                    List.of(
                            new SlotPos(182, 32, GCGuiTheme.SlotRole.OUTPUT),
                            new SlotPos(182, 58, GCGuiTheme.SlotRole.OUTPUT)
                    ),
                    List.of(new TankRect(158, 24, 16, 52, true))
            );
            case ISOTOPIC_CENTRIFUGE -> {
                boolean gasMode = !entry.fluidInputs().isEmpty();
                if (gasMode) {
                    yield new ProcessLayout(
                            List.of(),
                            List.of(new TankRect(22, 22, 16, 44, true)),
                            List.of(new SlotPos(22, 74, GCGuiTheme.SlotRole.UPGRADE)),
                            List.of(),
                            List.of(
                                    new TankRect(160, 24, 16, 52, true),
                                    new TankRect(182, 24, 16, 52, true)
                            )
                    );
                }
                yield new ProcessLayout(
                        List.of(new SlotPos(22, 32, GCGuiTheme.SlotRole.INPUT)),
                        List.of(),
                        List.of(new SlotPos(22, 60, GCGuiTheme.SlotRole.UPGRADE)),
                        List.of(new SlotPos(182, 47, GCGuiTheme.SlotRole.OUTPUT)),
                        List.of(new TankRect(160, 24, 16, 52, true))
                );
            }
            case FUSION_REACTOR -> new ProcessLayout(
                    List.of(),
                    List.of(
                            new TankRect(8, 24, 16, 48, true),
                            new TankRect(28, 24, 16, 48, true)
                    ),
                    List.of(new SlotPos(162, 28, GCGuiTheme.SlotRole.UPGRADE)),
                    List.of(new SlotPos(162, 56, GCGuiTheme.SlotRole.OUTPUT)),
                    List.of()
            );
            case METALLURGIC_INFUSING, AERO_REFURBISHMENT, ZERO_G_RESEARCH -> new ProcessLayout(
                    List.of(
                            new SlotPos(20, 32, GCGuiTheme.SlotRole.INPUT),
                            new SlotPos(20, 60, GCGuiTheme.SlotRole.INPUT)
                    ),
                    List.of(),
                    List.of(),
                    List.of(new SlotPos(170, 47, GCGuiTheme.SlotRole.OUTPUT)),
                    List.of()
            );
            case TELEMETRY_ANALYSIS -> new ProcessLayout(
                    List.of(
                            new SlotPos(18, 24, GCGuiTheme.SlotRole.UPGRADE),
                            new SlotPos(18, 47, GCGuiTheme.SlotRole.INPUT),
                            new SlotPos(18, 70, GCGuiTheme.SlotRole.INPUT)
                    ),
                    List.of(),
                    List.of(),
                    List.of(new SlotPos(170, 47, GCGuiTheme.SlotRole.OUTPUT)),
                    List.of()
            );
            case CHEMICAL_LEACHING -> new ProcessLayout(
                    List.of(new SlotPos(28, 47, GCGuiTheme.SlotRole.INPUT)),
                    List.of(new TankRect(8, 24, 16, 52, false)),
                    List.of(),
                    List.of(
                            new SlotPos(170, 34, GCGuiTheme.SlotRole.OUTPUT),
                            new SlotPos(170, 60, GCGuiTheme.SlotRole.OUTPUT)
                    ),
                    List.of()
            );
            case COMPOSITE_AUTOCLAVE -> new ProcessLayout(
                    List.of(
                            new SlotPos(8, 36, GCGuiTheme.SlotRole.INPUT),
                            new SlotPos(26, 36, GCGuiTheme.SlotRole.INPUT),
                            new SlotPos(8, 54, GCGuiTheme.SlotRole.INPUT),
                            new SlotPos(26, 54, GCGuiTheme.SlotRole.INPUT)
                    ),
                    List.of(),
                    List.of(),
                    List.of(new SlotPos(170, 47, GCGuiTheme.SlotRole.OUTPUT)),
                    List.of()
            );
            case FUSION_CELL_SYNTHESIS -> new ProcessLayout(
                    List.of(
                            new SlotPos(14, 24, GCGuiTheme.SlotRole.INPUT),
                            new SlotPos(14, 46, GCGuiTheme.SlotRole.INPUT),
                            new SlotPos(14, 68, GCGuiTheme.SlotRole.INPUT)
                    ),
                    List.of(),
                    List.of(),
                    List.of(new SlotPos(170, 47, GCGuiTheme.SlotRole.OUTPUT)),
                    List.of()
            );
            case ELECTROLYTIC -> new ProcessLayout(
                    List.of(new SlotPos(8, 74, GCGuiTheme.SlotRole.INPUT)),
                    List.of(new TankRect(8, 22, 16, 44, false)),
                    List.of(),
                    List.of(),
                    List.of(
                            new TankRect(135, 24, 16, 52, true),
                            new TankRect(159, 24, 16, 52, true),
                            new TankRect(183, 24, 16, 52, true)
                    )
            );
            case SABATIER -> new ProcessLayout(
                    List.of(new SlotPos(28, 74, GCGuiTheme.SlotRole.INPUT)),
                    List.of(
                            new TankRect(8, 22, 16, 44, true),
                            new TankRect(28, 22, 16, 44, true)
                    ),
                    List.of(new SlotPos(8, 74, GCGuiTheme.SlotRole.UPGRADE)),
                    List.of(),
                    List.of(
                            new TankRect(164, 24, 16, 52, true),
                            new TankRect(184, 24, 16, 52, false)
                    )
            );
            case GAS_PRESSURIZATION -> new ProcessLayout(
                    List.of(new SlotPos(24, 74, GCGuiTheme.SlotRole.INPUT)),
                    List.of(new TankRect(24, 22, 16, 44, true)),
                    List.of(),
                    List.of(new SlotPos(164, 47, GCGuiTheme.SlotRole.OUTPUT)),
                    List.of()
            );
            case REFINING -> new ProcessLayout(
                    List.of(),
                    List.of(new TankRect(24, 24, 16, 52, false)),
                    List.of(),
                    List.of(),
                    List.of(new TankRect(162, 24, 16, 52, false))
            );
            case WATER_PURIFICATION -> {
                boolean acidMode = !entry.fluidInputs().isEmpty();
                if (acidMode) {
                    yield new ProcessLayout(
                            List.of(),
                            List.of(new TankRect(22, 22, 16, 44, false)),
                            List.of(new SlotPos(22, 74, GCGuiTheme.SlotRole.UPGRADE)),
                            List.of(new SlotPos(178, 47, GCGuiTheme.SlotRole.OUTPUT)),
                            List.of(new TankRect(154, 24, 16, 52, false))
                    );
                }
                yield new ProcessLayout(
                        List.of(new SlotPos(22, 32, GCGuiTheme.SlotRole.INPUT)),
                        List.of(),
                        List.of(new SlotPos(22, 60, GCGuiTheme.SlotRole.UPGRADE)),
                        List.of(new SlotPos(178, 47, GCGuiTheme.SlotRole.OUTPUT)),
                        List.of(new TankRect(154, 24, 16, 52, false))
                );
            }
            case ATMOSPHERIC_FRACTIONATION -> new ProcessLayout(
                    List.of(),
                    List.of(),
                    List.of(),
                    List.of(),
                    List.of(
                            new TankRect(124, 24, 16, 52, true),
                            new TankRect(144, 24, 16, 52, true),
                            new TankRect(164, 24, 16, 52, true),
                            new TankRect(184, 24, 16, 52, true)
                    )
            );
            case PART_ASSEMBLER -> new ProcessLayout(
                    List.of(
                            new SlotPos(32, 28, GCGuiTheme.SlotRole.INPUT),
                            new SlotPos(50, 28, GCGuiTheme.SlotRole.INPUT),
                            new SlotPos(68, 28, GCGuiTheme.SlotRole.INPUT),
                            new SlotPos(32, 46, GCGuiTheme.SlotRole.INPUT),
                            new SlotPos(50, 46, GCGuiTheme.SlotRole.INPUT),
                            new SlotPos(68, 46, GCGuiTheme.SlotRole.INPUT),
                            new SlotPos(32, 64, GCGuiTheme.SlotRole.INPUT),
                            new SlotPos(50, 64, GCGuiTheme.SlotRole.INPUT),
                            new SlotPos(68, 64, GCGuiTheme.SlotRole.INPUT)
                    ),
                    List.of(),
                    List.of(new SlotPos(8, 28, GCGuiTheme.SlotRole.UPGRADE)),
                    List.of(
                            new SlotPos(106, 46, GCGuiTheme.SlotRole.OUTPUT),
                            new SlotPos(8, 64, GCGuiTheme.SlotRole.OUTPUT)
                    ),
                    List.of()
            );
            case VEHICLE_FABRICATOR -> new ProcessLayout(
                    List.of(
                            new SlotPos(10, 36, GCGuiTheme.SlotRole.INPUT),
                            new SlotPos(28, 36, GCGuiTheme.SlotRole.INPUT),
                            new SlotPos(10, 54, GCGuiTheme.SlotRole.INPUT),
                            new SlotPos(28, 54, GCGuiTheme.SlotRole.INPUT)
                    ),
                    List.of(),
                    List.of(),
                    List.of(new SlotPos(66, 45, GCGuiTheme.SlotRole.OUTPUT)),
                    List.of()
            );
            case MULTIBLOCK_ASSEMBLY -> new ProcessLayout(
                    List.of(
                            new SlotPos(8, 28, GCGuiTheme.SlotRole.INPUT),
                            new SlotPos(26, 28, GCGuiTheme.SlotRole.INPUT),
                            new SlotPos(44, 28, GCGuiTheme.SlotRole.INPUT),
                            new SlotPos(8, 48, GCGuiTheme.SlotRole.INPUT),
                            new SlotPos(26, 48, GCGuiTheme.SlotRole.INPUT),
                            new SlotPos(44, 48, GCGuiTheme.SlotRole.INPUT)
                    ),
                    List.of(),
                    List.of(new SlotPos(26, 68, GCGuiTheme.SlotRole.UPGRADE)),
                    List.of(new SlotPos(82, 46, GCGuiTheme.SlotRole.OUTPUT)),
                    List.of()
            );
            case ALLOY_SMELTING -> new ProcessLayout(
                    List.of(
                            new SlotPos(14, 34, GCGuiTheme.SlotRole.INPUT),
                            new SlotPos(14, 58, GCGuiTheme.SlotRole.INPUT)
                    ),
                    List.of(),
                    List.of(),
                    List.of(new SlotPos(170, 46, GCGuiTheme.SlotRole.OUTPUT)),
                    List.of()
            );
        };
    }

    public static int accentColorFor(@NotNull ProcessKind kind) {
        return switch (kind) {
            case THERMAL_DESORPTION, METALLURGIC_INFUSING, COMPOSITE_AUTOCLAVE, SABATIER, REFINING, ALLOY_SMELTING -> GCGuiTheme.AMBER;
            case FUSION_REACTOR -> GCGuiTheme.AMBER_HOT;
            case CHEMICAL_LEACHING -> 0xFFA6F548;
            case TELEMETRY_ANALYSIS, ZERO_G_RESEARCH -> GCGuiTheme.INDIGO;
            case VEHICLE_FABRICATOR -> GCGuiTheme.EMERALD;
            case MULTIBLOCK_ASSEMBLY -> GCGuiTheme.CYAN;
            default -> GCGuiTheme.CYAN;
        };
    }

    /**
     * Draws the full Aerospace V4 card chrome, OLED hardware sprite, capacitors, flow pipes,
     * slot wells, and tank bezels behind REI/JEI/EMI interactive widgets.
     */
    public static void drawProcessCard(GuiGraphics graphics, int x, int y, @NotNull ProcessEntry entry, @NotNull ProcessLayout layout) {
        ProcessKind kind = entry.kind();
        float anim = calmSeconds();
        float prog = cycleProgress(entry.processingTicks());
        int accent = accentColorFor(kind);

        drawCard(graphics, x, y, kind.width, kind.height, kind.title(), entry.footer(), accent, anim);

        switch (kind) {
            case THERMAL_DESORPTION -> {
                drawCapacitor(graphics, x + 6, y + 22, 10, 58, 0.80F, anim);
                drawHardwareOled(graphics, x + 46, y + 20, 106, 76, GCGuiSprites.REGOLITH_DESORBER, 102, 67, 116, 76, accent, prog, accent);
            }
            case ISOTOPIC_CENTRIFUGE -> {
                drawCapacitor(graphics, x + 6, y + 22, 10, 58, 0.84F, anim);
                drawHardwareOled(graphics, x + 44, y + 20, 108, 76, GCGuiSprites.ISOTOPIC_CENTRIFUGE, 104, 70, 104, 74, accent, prog, accent);
            }
            case FUSION_REACTOR -> {
                drawHardwareOled(graphics, x + 50, y + 20, 104, 76, GCGuiSprites.FUSION, 96, 68, 96, 72, accent, prog, accent);
                drawCapacitor(graphics, x + 188, y + 24, 12, 54, 0.96F, anim);
            }
            case FUSION_CELL_SYNTHESIS -> {
                drawHardwareOled(graphics, x + 48, y + 20, 104, 76, GCGuiSprites.FUSION, 96, 68, 96, 72, accent, prog, accent);
                drawFlowH(graphics, x + 152, y + 53, 14, GCGuiTheme.EMERALD, anim);
                drawCapacitor(graphics, x + 192, y + 24, 8, 54, 0.90F, anim);
            }
            case METALLURGIC_INFUSING -> {
                drawHardwareOled(graphics, x + 48, y + 20, 104, 76, GCGuiSprites.INFUSER, 98, 68, 98, 72, accent, prog, accent);
                drawFlowH(graphics, x + 152, y + 53, 14, GCGuiTheme.EMERALD, anim);
                drawCapacitor(graphics, x + 192, y + 24, 8, 54, 0.78F, anim);
            }
            case CHEMICAL_LEACHING -> {
                drawHardwareOled(graphics, x + 48, y + 20, 104, 76, GCGuiSprites.CHEMICAL_LEACHING, 100, 66, 116, 76, accent, prog, accent);
                drawFlowH(graphics, x + 152, y + 53, 14, accent, anim);
                drawCapacitor(graphics, x + 192, y + 24, 8, 54, 0.76F, anim);
            }
            case COMPOSITE_AUTOCLAVE -> {
                drawHardwareOled(graphics, x + 48, y + 20, 104, 76, GCGuiSprites.COMPOSITE_AUTOCLAVE, 98, 68, 104, 74, accent, prog, accent);
                drawFlowH(graphics, x + 152, y + 53, 14, accent, anim);
                drawCapacitor(graphics, x + 192, y + 24, 8, 54, 0.80F, anim);
            }
            case TELEMETRY_ANALYSIS -> {
                drawHardwareOled(graphics, x + 48, y + 20, 104, 76, GCGuiSprites.TELEMETRY_ANALYZER, 100, 66, 116, 76, accent, prog, accent);
                drawFlowH(graphics, x + 152, y + 53, 14, accent, anim);
                drawCapacitor(graphics, x + 192, y + 24, 8, 54, 0.82F, anim);
            }
            case AERO_REFURBISHMENT -> {
                drawHardwareOled(graphics, x + 48, y + 20, 104, 76, GCGuiSprites.AERO_REFURB, 100, 66, 116, 76, accent, prog, accent);
                drawFlowH(graphics, x + 152, y + 53, 14, GCGuiTheme.EMERALD, anim);
                drawCapacitor(graphics, x + 192, y + 24, 8, 54, 0.80F, anim);
            }
            case ZERO_G_RESEARCH -> {
                drawHardwareOled(graphics, x + 48, y + 20, 104, 76, GCGuiSprites.ZEROG_CHAMBER, 100, 66, 116, 76, accent, prog, accent);
                drawFlowH(graphics, x + 152, y + 53, 14, accent, anim);
                drawCapacitor(graphics, x + 192, y + 24, 8, 54, 0.85F, anim);
            }
            case ELECTROLYTIC -> {
                drawHardwareOled(graphics, x + 30, y + 20, 98, 74, GCGuiSprites.ELECTROLYZER, 94, 66, 94, 66, accent, prog, accent);
            }
            case SABATIER -> {
                drawHardwareOled(graphics, x + 50, y + 20, 108, 76, GCGuiSprites.SABATIER, 102, 70, 102, 74, accent, prog, accent);
            }
            case GAS_PRESSURIZATION -> {
                drawCapacitor(graphics, x + 6, y + 22, 10, 58, 0.80F, anim);
                drawHardwareOled(graphics, x + 46, y + 20, 108, 76, GCGuiSprites.OXYGEN_COMPRESSOR, 104, 70, 104, 74, accent, prog, accent);
            }
            case REFINING -> {
                drawCapacitor(graphics, x + 6, y + 22, 10, 58, 0.82F, anim);
                drawHardwareOled(graphics, x + 48, y + 20, 104, 76, GCGuiSprites.REFINERY_PROCESS, 96, 66, 96, 66, accent, prog, accent);
            }
            case WATER_PURIFICATION -> {
                drawCapacitor(graphics, x + 6, y + 22, 10, 58, 0.78F, anim);
                drawHardwareOled(graphics, x + 44, y + 20, 102, 76, GCGuiSprites.WATER_PURIFIER, 96, 68, 96, 72, accent, prog, accent);
            }
            case ATMOSPHERIC_FRACTIONATION -> {
                drawCapacitor(graphics, x + 6, y + 22, 10, 58, 0.82F, anim);
                drawHardwareOled(graphics, x + 22, y + 20, 96, 76, GCGuiSprites.OXYGEN_COMPRESSOR, 92, 64, 106, 74, accent, prog, accent);
            }
            case PART_ASSEMBLER -> {
                drawFlowH(graphics, x + 87, y + 52, 16, accent, anim);
                drawCadSpecOled(graphics, x + 128, y + 22, 74, 70, Component.translatable("ui.galacticraft.recipe.cad_spec"), entry.cadLines(), accent, prog);
            }
            case VEHICLE_FABRICATOR -> {
                drawFlowH(graphics, x + 48, y + 51, 14, accent, anim);
                drawCadSpecOled(graphics, x + 90, y + 22, 112, 70, Component.translatable("ui.galacticraft.recipe.cad_spec"), entry.cadLines(), accent, prog);
            }
            case MULTIBLOCK_ASSEMBLY -> {
                drawFlowH(graphics, x + 64, y + 52, 14, accent, anim);
                drawCadSpecOled(graphics, x + 106, y + 22, 96, 70, Component.translatable("ui.galacticraft.recipe.cad_spec"), entry.cadLines(), accent, prog);
            }
            case ALLOY_SMELTING -> {
                drawHardwareOled(graphics, x + 48, y + 20, 104, 76, GCGuiSprites.INDUSTRIAL_ARC_FURNACE, 100, 68, 104, 74, accent, prog, accent);
                drawFlowH(graphics, x + 152, y + 53, 14, accent, anim);
                drawCapacitor(graphics, x + 192, y + 24, 8, 54, 0.85F, anim);
            }
        }

        // Draw slot wells strictly for active or structured grid slots
        for (int i = 0; i < layout.itemInputs().size(); i++) {
            boolean show = (kind == ProcessKind.PART_ASSEMBLER || kind == ProcessKind.COMPOSITE_AUTOCLAVE || kind == ProcessKind.VEHICLE_FABRICATOR)
                    || i < entry.itemInputs().size();
            if (show) {
                SlotPos sp = layout.itemInputs().get(i);
                drawSlot(graphics, x + sp.x(), y + sp.y(), sp.role());
            }
        }
        for (int i = 0; i < layout.catalysts().size() && i < entry.catalysts().size(); i++) {
            SlotPos sp = layout.catalysts().get(i);
            drawSlot(graphics, x + sp.x(), y + sp.y(), sp.role());
        }
        for (int i = 0; i < layout.itemOutputs().size() && i < entry.itemOutputs().size(); i++) {
            SlotPos sp = layout.itemOutputs().get(i);
            drawSlot(graphics, x + sp.x(), y + sp.y(), sp.role());
        }
        for (int i = 0; i < layout.fluidInputs().size() && i < entry.fluidInputs().size(); i++) {
            TankRect tr = layout.fluidInputs().get(i);
            drawTankBezel(graphics, x + tr.x(), y + tr.y(), tr.w(), tr.h());
        }
        for (int i = 0; i < layout.fluidOutputs().size() && i < entry.fluidOutputs().size(); i++) {
            TankRect tr = layout.fluidOutputs().get(i);
            drawTankBezel(graphics, x + tr.x(), y + tr.y(), tr.w(), tr.h());
        }
    }

    /**
     * Draws glass specular overlays and calibration ticks over rendered fluid tanks (call after tank contents draw,
     * or inside a top-layer overlay widget in REI/EMI).
     */
    public static void drawProcessTankOverlays(GuiGraphics graphics, int x, int y, @NotNull ProcessEntry entry, @NotNull ProcessLayout layout) {
        float anim = calmSeconds();
        for (int i = 0; i < layout.fluidInputs().size() && i < entry.fluidInputs().size(); i++) {
            TankRect tr = layout.fluidInputs().get(i);
            drawTankGlass(graphics, x + tr.x(), y + tr.y(), tr.w(), tr.h(), 0.72F, tr.gas(), anim);
        }
        for (int i = 0; i < layout.fluidOutputs().size() && i < entry.fluidOutputs().size(); i++) {
            TankRect tr = layout.fluidOutputs().get(i);
            drawTankGlass(graphics, x + tr.x(), y + tr.y(), tr.w(), tr.h(), 0.78F, tr.gas(), anim);
        }
    }
}
