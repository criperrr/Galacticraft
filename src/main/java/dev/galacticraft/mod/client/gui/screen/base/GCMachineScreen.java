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

package dev.galacticraft.mod.client.gui.screen.base;

import com.google.common.collect.Lists;
import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.galacticraft.api.wear.WearState;
import dev.galacticraft.machinelib.api.block.entity.MachineBlockEntity;
import dev.galacticraft.machinelib.api.machine.MachineStatus;
import dev.galacticraft.machinelib.api.machine.configuration.AccessLevel;
import dev.galacticraft.machinelib.api.machine.configuration.IOConfig;
import dev.galacticraft.machinelib.api.machine.configuration.RedstoneMode;
import dev.galacticraft.machinelib.api.menu.MachineMenu;
import dev.galacticraft.machinelib.api.menu.Tank;
import dev.galacticraft.machinelib.api.transfer.TransferType;
import dev.galacticraft.machinelib.api.util.BlockFace;
import dev.galacticraft.machinelib.client.api.screen.MachineScreen;
import dev.galacticraft.machinelib.client.api.util.GraphicsUtil;
import dev.galacticraft.machinelib.client.impl.model.MachineBakedModel;
import dev.galacticraft.machinelib.impl.Constant;
import dev.galacticraft.machinelib.impl.compat.vanilla.StorageSlot;
import dev.galacticraft.mod.client.gui.theme.GCGuiAnimator;
import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockBlueprint;
import dev.galacticraft.mod.content.block.multiblock.industrial.IoPortRole;
import dev.galacticraft.mod.content.block.multiblock.industrial.MultiblockPortMode;
import dev.galacticraft.mod.network.c2s.DumpMachineTankPayload;
import dev.galacticraft.mod.network.c2s.SwapMachinePartPayload;
import dev.galacticraft.mod.util.Translations;
import dev.galacticraft.mod.wear.MachineMaintenanceMenuHost;
import dev.galacticraft.mod.wear.MachineMaintenanceSnapshot;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.renderer.v1.model.WrapperBakedModel;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static dev.galacticraft.machinelib.impl.Constant.TextureCoordinate.*;

/**
 * Shared aerospace base screen for all Galacticraft 5 machines using MachineLib.
 * Renders the brushed machined titanium chassis, recessed Dark-OLED panels, breathing header LED,
 * strict scissor-clipped tanks and energy capacitor, role-colored and hardware-mounted slot wells,
 * all 4 restyled MachineLib icon side tabs, and the 5th Aerospace Upgrade PCB Motherboard drawer.
 *
 * @param <Machine> the machine block entity type
 * @param <Menu> the machine menu type
 */
@Environment(EnvType.CLIENT)
public abstract class GCMachineScreen<Machine extends MachineBlockEntity, Menu extends MachineMenu<Machine>> extends MachineScreen<Machine, Menu> {
    protected static final int UPG_DRAWER_WIDTH = 96;
    protected static final int UPG_DRAWER_HEIGHT = 122;
    protected static final int MNT_DRAWER_WIDTH = 104;
    protected static final int MNT_DRAWER_HEIGHT = 126;
    protected static final int FLOORPLAN_DRAWER_WIDTH = 108;
    protected static final int FLOORPLAN_DRAWER_HEIGHT = 136;
    private boolean floorPlanIoDrawerOpen = false;

    private static int computeFloorPlanCellSize(IndustrialMultiblockBlueprint blueprint) {
        int byWidth = (FLOORPLAN_DRAWER_WIDTH - 22) / Math.max(1, blueprint.sizeX());
        int byDepth = 38 / Math.max(1, blueprint.sizeZ());
        return Math.min(16, Math.max(10, Math.min(byWidth, byDepth)));
    }

    // Exact MachineLib internal control positions so checkConfigurationPanelClick and handleSlotHighlight match 1:1
    private static final int REDSTONE_IGNORE_X = 14;
    private static final int REDSTONE_IGNORE_Y = 26;
    private static final int REDSTONE_LOW_X = 41;
    private static final int REDSTONE_LOW_Y = 26;
    private static final int REDSTONE_HIGH_X = 68;
    private static final int REDSTONE_HIGH_Y = 26;

    private static final int SECURITY_PUBLIC_X = 12;
    private static final int SECURITY_PUBLIC_Y = 26;
    private static final int SECURITY_TEAM_X = 39;
    private static final int SECURITY_TEAM_Y = 26;
    private static final int SECURITY_PRIVATE_X = 66;
    private static final int SECURITY_PRIVATE_Y = 26;

    private static final int TOP_FACE_X = 33;
    private static final int TOP_FACE_Y = 26;
    private static final int LEFT_FACE_X = 52;
    private static final int LEFT_FACE_Y = 45;
    private static final int FRONT_FACE_X = 33;
    private static final int FRONT_FACE_Y = 45;
    private static final int RIGHT_FACE_X = 14;
    private static final int RIGHT_FACE_Y = 45;
    private static final int BACK_FACE_X = 71;
    private static final int BACK_FACE_Y = 45;
    private static final int BOTTOM_FACE_X = 33;
    private static final int BOTTOM_FACE_Y = 64;

    private static final int OWNER_FACE_X = 33;
    private static final int OWNER_FACE_Y = 30;

    private static final String[] UPG_SOCKET_KEYS = {
            Translations.Ui.UPGRADE_BAY_SPEED,
            Translations.Ui.UPGRADE_BAY_EFFICIENCY,
            Translations.Ui.UPGRADE_BAY_CAPACITY,
            Translations.Ui.UPGRADE_BAY_STABILIZER
    };

    private static final ResourceLocation[] UPG_CARD_TEXTURES = {
            GCGuiSprites.UPG_SPEED,
            GCGuiSprites.UPG_EFFICIENCY,
            GCGuiSprites.UPG_CAPACITY,
            GCGuiSprites.UPG_STABILIZER
    };

    private static final int[] UPG_SOCKET_ACCENTS = {
            GCGuiTheme.CYAN,
            GCGuiTheme.EMERALD,
            GCGuiTheme.AMBER,
            GCGuiTheme.INDIGO
    };

    private final CompletableFuture<PlayerSkin> gcOwnerSkin;
    private @Nullable MachineBakedModel gcModel;
    private @Nullable BlockState gcPreviousState;

    protected boolean upgradeDrawerOpen = false;
    protected boolean maintenanceDrawerOpen = false;
    private float smoothedEnergyRatio = -1.0F;
    protected float lastAnimSeconds = 0.0F;
    private static final int TANK_DUMP_HEIGHT = 6;
    private static final Component TANK_DUMP_LABEL = Component.translatable("ui.galacticraft.tank.dump_short");

    private final List<Component> energyTooltipBuffer = new ArrayList<>(4);
    private final List<Component> upgradeTooltipBuffer = new ArrayList<>(3);
    private final List<Component> maintenanceTooltipBuffer = new ArrayList<>(5);
    private final List<Component> dumpTooltipBuffer = new ArrayList<>(3);
    private final List<Component> ioPortTooltipBuffer = new ArrayList<>(3);

    protected GCMachineScreen(@NotNull Menu menu, @NotNull Component title) {
        super(menu, title, GCGuiSprites.TRANSPARENT);
        UUID ownerUuid = this.menu.security.getOwner() != null ? this.menu.security.getOwner() : this.menu.player.getUUID();
        CompletableFuture<GameProfile> profileFuture = SkullBlockEntity.fetchGameProfile(ownerUuid)
                .thenApply(o -> o.orElse(new GameProfile(ownerUuid, "???")));
        this.gcOwnerSkin = profileFuture.thenCompose(profile -> Minecraft.getInstance().getSkinManager().getOrLoad(profile));
    }

    @Override
    protected void init() {
        super.init();
        if (this.useV5DesignSystem()) {
            this.titleLabelX = 18;
            this.titleLabelY = 8;
        } else {
            this.titleLabelX = 16;
            this.titleLabelY = 5;
        }
        this.refreshMachineModel();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        BlockState current = this.menu.be.getBlockState();
        if (!current.equals(this.gcPreviousState)) {
            this.refreshMachineModel();
        }
    }

    private void refreshMachineModel() {
        if (this.minecraft == null) {
            return;
        }
        BlockState state = this.menu.be.getBlockState();
        this.gcPreviousState = state;
        BakedModel baked = this.minecraft.getModelManager().getBlockModelShaper().getBlockModel(state);
        if (WrapperBakedModel.unwrap(baked) instanceof MachineBakedModel machineModel) {
            this.gcModel = machineModel;
        }
    }

    /**
     * {@return whether this machine is currently actively working}
     */
    protected boolean isMachineActive() {
        if (!this.menu.redstoneMode.isActive(this.menu.state.isPowered())) {
            return false;
        }
        MachineStatus status = this.menu.state.getStatus();
        return status != null && status.getType().isActive();
    }

    /**
     * {@return whether the energy capacitor specifically is in a starved/missing-energy state}
     */
    protected boolean isEnergyAlert() {
        MachineStatus status = this.menu.state.getStatus();
        return status != null && status.getType() == MachineStatus.Type.MISSING_ENERGY;
    }

    /**
     * {@return whether this machine is currently in an alert or starved error state}
     */
    protected boolean isMachineAlert() {
        if (!this.menu.redstoneMode.isActive(this.menu.state.isPowered())) {
            return true;
        }
        MachineStatus status = this.menu.state.getStatus();
        if (status == null) {
            return false;
        }
        MachineStatus.Type type = status.getType();
        return type == MachineStatus.Type.MISSING_ENERGY || type == MachineStatus.Type.OUTPUT_FULL;
    }

    /**
     * {@return the semantic ARGB color for the breathing header status LED}
     */
    protected int getStatusLedColor() {
        if (!this.menu.redstoneMode.isActive(this.menu.state.isPowered())) {
            return GCGuiTheme.CORAL;
        }
        MachineStatus status = this.menu.state.getStatus();
        if (status == null) {
            return GCGuiTheme.TEXT_MUTED;
        }
        return switch (status.getType()) {
            case WORKING -> GCGuiTheme.EMERALD;
            case PARTIALLY_WORKING -> GCGuiTheme.AMBER;
            case MISSING_ENERGY, OUTPUT_FULL -> GCGuiTheme.CORAL;
            default -> GCGuiTheme.TEXT_MUTED;
        };
    }

    /**
     * Determines the visual slot role color for a given container slot.
     * Subclasses may override this to highlight fuel, catalyst, or upgrade slots specifically.
     */
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        if (slot instanceof StorageSlot storageSlot) {
            TransferType mode = storageSlot.getWrapped().transferMode();
            return switch (mode) {
                case INPUT, STRICT_INPUT -> GCGuiTheme.SlotRole.INPUT;
                case OUTPUT, STRICT_OUTPUT -> GCGuiTheme.SlotRole.OUTPUT;
                case TRANSFER -> GCGuiTheme.SlotRole.ENERGY;
                default -> GCGuiTheme.SlotRole.GENERIC;
            };
        }
        return GCGuiTheme.SlotRole.GENERIC;
    }

    /**
     * {@return whether the given slot is mounted directly on a focal hardware sprite inside an OLED panel}
     */
    protected boolean isSlotMounted(Slot slot) {
        return false;
    }

    /**
     * Renders machine-specific OLED displays, focal hardware sprites, animated pipes, and kinematics.
     * Mounted slots are drawn automatically right after this hook so items sit cleanly above the hardware.
     */
    /**
     * Opt-in switch for the Design System v5 ({@code <= 256x220}, 9-slice dual Industrial/Aerospace theme).
     * Defaults to {@code false} so legacy v4 screens remain untouched until their scheduled overhaul phase.
     */
    protected boolean useV5DesignSystem() {
        return false;
    }

    protected GCGuiTheme.Theme getV5Theme() {
        return GCGuiTheme.Theme.AEROSPACE;
    }

    /**
     * When non-null, replaces the legacy 1x1 6-face {@code Tab.CONFIGURATION} panel with a retractable
     * right-side multiblock floor-plan I/O drawer displaying numbered world ports.
     */
    protected @Nullable IndustrialMultiblockBlueprint getMultiblockIoBlueprint() {
        return null;
    }

    protected int getMultiblockIoPortMask() {
        return ~0;
    }

    protected @NotNull MultiblockPortMode getMultiblockIoPortMode(int portNumber, @NotNull IoPortRole defaultRole) {
        boolean enabled = (this.getMultiblockIoPortMask() & (1 << (portNumber - 1))) != 0;
        return enabled ? MultiblockPortMode.fromDefaultRole(defaultRole) : MultiblockPortMode.DISABLED;
    }

    protected void onMultiblockIoPortClicked(int portNumber, int mouseButton) {
    }

    protected boolean isMultiblockIoDrawerOpen() {
        return this.floorPlanIoDrawerOpen;
    }

    protected void toggleMultiblockIoDrawer() {
        this.floorPlanIoDrawerOpen = !this.floorPlanIoDrawerOpen;
        if (this.floorPlanIoDrawerOpen) {
            if (Tab.STATS.isOpen()) {
                Tab.STATS.toggle();
            }
            if (Tab.SECURITY.isOpen()) {
                Tab.SECURITY.toggle();
            }
            this.upgradeDrawerOpen = false;
        }
    }

    protected abstract void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds);

    @Override
    protected void renderMachineBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        float animSeconds = GCGuiAnimator.getCalmSeconds(this.minecraft != null ? this.minecraft.level : null, delta);
        this.lastAnimSeconds = animSeconds;

        boolean v5 = this.useV5DesignSystem();
        GCGuiTheme.Theme v5Theme = this.getV5Theme();

        // 1. Chassis (v5 9-slice Dual Theme OR legacy v4 brushed titanium)
        if (v5) {
            GCGuiTheme.drawV5NineSlicePanel(graphics, this.leftPos, this.topPos, this.imageWidth, this.imageHeight, v5Theme);
        } else {
            GCGuiTheme.drawChassis(graphics, this.leftPos, this.topPos, this.imageWidth, this.imageHeight);
        }

        // 2. Recessed player inventory tray detected from live player inventory slots
        int invX = -1;
        int invY = -1;
        for (Slot slot : this.menu.slots) {
            if (slot.container == this.menu.playerInventory && slot.getContainerSlot() == 9) {
                invX = slot.x;
                invY = slot.y;
                break;
            }
        }
        if (invX >= 0) {
            if (v5) {
                GCGuiTheme.drawV5RecessedTray(graphics, this.leftPos + invX - 4, this.topPos + invY - 4, 9 * 18 + 8, 76 + 8, v5Theme, false);
            } else {
                GCGuiTheme.drawInventoryTray(graphics, this.leftPos + invX, this.topPos + invY);
            }
        }

        // 3. Draw standard (non-mounted) slot wells behind hardware layer
        for (Slot slot : this.menu.slots) {
            if (slot.container == this.menu.playerInventory) {
                boolean hovered = mouseIn(mouseX, mouseY, this.leftPos + slot.x - 1, this.topPos + slot.y - 1, 18, 18);
                if (v5) {
                    GCGuiTheme.drawV5SlotWell(graphics, this.leftPos + slot.x, this.topPos + slot.y, GCGuiTheme.SlotRole.GENERIC, hovered, v5Theme);
                } else {
                    GCGuiTheme.drawSlotWell(graphics, this.leftPos + slot.x, this.topPos + slot.y, GCGuiTheme.SlotRole.GENERIC, hovered);
                }
            } else if (!this.isSlotMounted(slot)) {
                boolean hovered = mouseIn(mouseX, mouseY, this.leftPos + slot.x - 1, this.topPos + slot.y - 1, 18, 18);
                if (v5) {
                    GCGuiTheme.drawV5SlotWell(graphics, this.leftPos + slot.x, this.topPos + slot.y, this.getSlotRole(slot), hovered, v5Theme);
                } else {
                    GCGuiTheme.drawSlotWell(graphics, this.leftPos + slot.x, this.topPos + slot.y, this.getSlotRole(slot), hovered);
                }
            }
        }

        // 4. Machine-specific OLEDs, sprites, pipes, and calm 0.45x animations
        this.renderAerospaceContent(graphics, mouseX, mouseY, delta, animSeconds);

        // 5. Draw hardware-mounted slot bezels ON TOP of hardware sprites so slots sit cleanly embedded
        for (Slot slot : this.menu.slots) {
            if (slot.container != this.menu.playerInventory && this.isSlotMounted(slot)) {
                boolean hovered = mouseIn(mouseX, mouseY, this.leftPos + slot.x - 1, this.topPos + slot.y - 1, 18, 18);
                if (v5) {
                    GCGuiTheme.drawV5SlotWell(graphics, this.leftPos + slot.x, this.topPos + slot.y, this.getSlotRole(slot), hovered, v5Theme);
                } else {
                    GCGuiTheme.drawMountedSlotWell(graphics, this.leftPos + slot.x, this.topPos + slot.y, this.getSlotRole(slot), hovered);
                }
            }
        }
    }

    @Override
    protected void drawTitle(@NotNull GuiGraphics graphics) {
        // Header breathing LED at top-left inside dark header bar (local coords)
        GCGuiTheme.drawStatusLed(graphics, 8, this.useV5DesignSystem() ? 8 : 6, this.getStatusLedColor(), this.lastAnimSeconds);
        int titleColor = this.useV5DesignSystem() ? this.getV5Theme().headerText : GCGuiTheme.TEXT_PRIMARY;
        graphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, titleColor, false);
    }

    @Override
    protected void drawCapacitor(GuiGraphics graphics, int mouseX, int mouseY) {
        long capacity = this.menu.energyStorage.getCapacity();
        if (capacity <= 0 || this.capacitorHeight <= 0) {
            return;
        }
        int x = this.leftPos + this.capacitorX;
        int y = this.topPos + this.capacitorY;
        float targetRatio = Mth.clamp((float) ((double) this.menu.energyStorage.getAmount() / (double) capacity), 0.0F, 1.0F);
        if (this.smoothedEnergyRatio < 0.0F) {
            this.smoothedEnergyRatio = targetRatio;
        } else {
            this.smoothedEnergyRatio = GCGuiAnimator.smooth(this.smoothedEnergyRatio, targetRatio, 0.22F);
        }

        GCGuiTheme.drawCapacitor(graphics, x, y, OVERLAY_WIDTH, this.capacitorHeight, this.smoothedEnergyRatio, this.isEnergyAlert(), this.isMachineActive(), this.lastAnimSeconds);

        if (mouseIn(mouseX, mouseY, x - 1, y - 1, OVERLAY_WIDTH + 2, this.capacitorHeight + 2)) {
            this.energyTooltipBuffer.clear();
            this.appendEnergyTooltip(this.energyTooltipBuffer);
            this.setTooltipForNextRenderPass(Lists.transform(this.energyTooltipBuffer, Component::getVisualOrderText));
        }
    }

    @Override
    protected void drawTanks(GuiGraphics graphics, int mouseX, int mouseY) {
        this.hoveredTank = null;
        boolean active = this.isMachineActive();
        for (Tank tank : this.menu.tanks) {
            int tw = tank.getWidth();
            int th = tank.getHeight();
            if (tw <= 0 || th <= 0) {
                continue;
            }
            int tx = this.leftPos + tank.getX();
            int ty = this.topPos + tank.getY();
            boolean hovered = this.hoveredTank == null && mouseIn(mouseX, mouseY, tx - 1, ty - 1, tw + 2, th + 2);
            if (hovered) {
                this.hoveredTank = tank;
            }

            GCGuiTheme.drawTankFrame(graphics, tx, ty, tw, th, hovered);

            long amount = tank.getAmount();
            long capacity = Math.max(1L, tank.getCapacity());
            boolean fillFromTop = false;
            if (amount > 0) {
                FluidVariant variant = tank.createVariant();
                fillFromTop = FluidVariantAttributes.isLighterThanAir(variant);
                // Strict scissor clipping matching the inner glass viewport 1:1 (zero fluid leakage!)
                graphics.enableScissor(tx, ty, tx + tw, ty + th);
                GraphicsUtil.drawFluid(graphics, tx, ty, tw, th, capacity, variant, amount);
                graphics.disableScissor();
            }

            float ratio = (float) ((double) amount / (double) capacity);
            GCGuiTheme.drawTankOverlay(graphics, tx, ty, tw, th, ratio, fillFromTop, tank.isMarked(), active && amount > 0, this.lastAnimSeconds);

            if (hovered) {
                RenderSystem.disableDepthTest();
                graphics.fill(tx, ty, tx + tw, ty + th, 0x33FFFFFF);
                RenderSystem.enableDepthTest();
                this.setTooltipForNextRenderPass(Lists.transform(tank.getTooltip(), Component::getVisualOrderText));
            }

            if (this.showTankDumpButtons()) {
                this.drawTankDumpButton(graphics, tank, tx, ty, tw, th, mouseX, mouseY);
            }
        }
    }

    /**
     * Subclasses may override this to hide the compact per-tank {@code DUMP} buttons.
     */
    protected boolean showTankDumpButtons() {
        return true;
    }

    private int resolveTankDumpY(Tank tank, int bx, int bw) {
        int ty = this.topPos + tank.getY();
        int th = tank.getHeight();
        int invTrayTop = this.findPlayerInventoryTrayTop();

        // Preferred position: directly underneath the tank frame
        int yBelowTank = ty + th + 2;
        Slot blockingBelowTank = this.findIntersectingSlot(bx, yBelowTank, bw, TANK_DUMP_HEIGHT);
        if (blockingBelowTank == null && yBelowTank + TANK_DUMP_HEIGHT <= invTrayTop) {
            return yBelowTank;
        }

        // If a canister/bucket slot sits right beneath the tank, tuck cleanly below that slot
        if (blockingBelowTank != null && blockingBelowTank.container != this.menu.playerInventory) {
            int yBelowSlot = this.topPos + blockingBelowTank.y + 18;
            if (yBelowSlot + TANK_DUMP_HEIGHT <= invTrayTop
                    && this.findIntersectingSlot(bx, yBelowSlot, bw, TANK_DUMP_HEIGHT) == null) {
                return yBelowSlot;
            }
            int yTightBelowSlot = this.topPos + blockingBelowTank.y + 17;
            if (yTightBelowSlot + TANK_DUMP_HEIGHT <= invTrayTop + 1
                    && this.findIntersectingSlot(bx, yTightBelowSlot, bw, TANK_DUMP_HEIGHT) == null) {
                return yTightBelowSlot;
            }
        }

        // Fallback: above the tank if bottom region is completely occupied
        int yAboveTank = ty - TANK_DUMP_HEIGHT - 2;
        if (yAboveTank >= this.topPos + 17
                && this.findIntersectingSlot(bx, yAboveTank, bw, TANK_DUMP_HEIGHT) == null) {
            return yAboveTank;
        }

        return ty + th - TANK_DUMP_HEIGHT;
    }

    private int findPlayerInventoryTrayTop() {
        for (Slot slot : this.menu.slots) {
            if (slot.container == this.menu.playerInventory && slot.getContainerSlot() == 9) {
                return this.topPos + slot.y - 3;
            }
        }
        return this.topPos + this.imageHeight - 4;
    }

    private @Nullable Slot findIntersectingSlot(int rx, int ry, int rw, int rh) {
        for (Slot slot : this.menu.slots) {
            int sx = this.leftPos + slot.x - 1;
            int sy = this.topPos + slot.y - 1;
            if (rx < sx + 18 && rx + rw > sx && ry < sy + 18 && ry + rh > sy) {
                return slot;
            }
        }
        return null;
    }

    private void drawTankDumpButton(GuiGraphics graphics, Tank tank, int tx, int ty, int tw, int th, int mouseX, int mouseY) {
        int bx = tx - 1;
        int bw = tw + 2;
        int by = this.resolveTankDumpY(tank, bx, bw);
        boolean hasContent = tank.getAmount() > 0L;
        boolean dumpHovered = mouseIn(mouseX, mouseY, bx, by, bw, TANK_DUMP_HEIGHT);

        int bgColor;
        int borderColor;
        int textColor;
        if (!hasContent) {
            bgColor = 0xFF131821;
            borderColor = 0xFF273140;
            textColor = 0xFF475468;
        } else if (dumpHovered) {
            bgColor = 0xFF471822;
            borderColor = GCGuiTheme.CORAL;
            textColor = 0xFFFFFFFF;
        } else {
            bgColor = 0xFF1E1821;
            borderColor = 0xFF6B3540;
            textColor = 0xFFE08C8C;
        }

        graphics.fill(bx + 1, by + 1, bx + bw - 1, by + TANK_DUMP_HEIGHT - 1, bgColor);
        GCGuiTheme.drawOutline(graphics, bx, by, bw, TANK_DUMP_HEIGHT, borderColor);
        GCGuiTheme.drawScaledText(graphics, this.font, TANK_DUMP_LABEL,
                bx + bw / 2, by + 1, textColor, 0.48F, 1, bw - 2);

        if (dumpHovered) {
            this.dumpTooltipBuffer.clear();
            this.dumpTooltipBuffer.add(Component.translatable("ui.galacticraft.tank.dump_title")
                    .withStyle(hasContent ? ChatFormatting.RED : ChatFormatting.DARK_GRAY));
            if (hasContent) {
                FluidVariant variant = tank.createVariant();
                long mb = Math.max(1L, (tank.getAmount() * 1000L) / FluidConstants.BUCKET);
                this.dumpTooltipBuffer.add(FluidVariantAttributes.getName(variant).copy()
                        .append(Component.literal(" (" + mb + " mB)"))
                        .withStyle(ChatFormatting.GRAY));
                this.dumpTooltipBuffer.add(Component.translatable("ui.galacticraft.tank.dump_hint")
                        .withStyle(ChatFormatting.YELLOW));
            } else {
                this.dumpTooltipBuffer.add(Component.translatable("ui.galacticraft.tank.dump_empty")
                        .withStyle(ChatFormatting.DARK_GRAY));
            }
            this.setTooltipForNextRenderPass(Lists.transform(this.dumpTooltipBuffer, Component::getVisualOrderText));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && this.showTankDumpButtons()) {
            for (Tank tank : this.menu.tanks) {
                int tw = tank.getWidth();
                int th = tank.getHeight();
                if (tw <= 0 || th <= 0) {
                    continue;
                }
                int bx = this.leftPos + tank.getX() - 1;
                int bw = tw + 2;
                int by = this.resolveTankDumpY(tank, bx, bw);
                if (mouseIn(mouseX, mouseY, bx, by, bw, TANK_DUMP_HEIGHT)) {
                    if (tank.getAmount() > 0L) {
                        ClientPlayNetworking.send(new DumpMachineTankPayload(this.menu.be.getBlockPos(), tank.getIndex()));
                        this.playButtonSound();
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private int getUpgradeTabY() {
        int y = this.topPos + SPACING;
        y += (Tab.STATS.isOpen() ? PANEL_HEIGHT : TAB_HEIGHT) + SPACING;
        y += (Tab.SECURITY.isOpen() ? PANEL_HEIGHT : TAB_HEIGHT) + SPACING;
        return y;
    }

    private int getMaintenanceTabY() {
        int y = this.topPos + SPACING;
        y += (Tab.REDSTONE.isOpen() ? PANEL_HEIGHT : TAB_HEIGHT) + SPACING;
        y += (Tab.CONFIGURATION.isOpen() ? PANEL_HEIGHT : TAB_HEIGHT) + SPACING;
        return y;
    }

    protected @NotNull MachineMaintenanceSnapshot getMaintenanceSnapshot() {
        if (this.menu instanceof MachineMaintenanceMenuHost host) {
            return host.gc$getMaintenanceSnapshot();
        }
        return MachineMaintenanceSnapshot.EMPTY;
    }

    /**
     * Subclasses such as {@code SolarPanelScreen} can embed component interaction directly into
     * their primary machine canvas and suppress the redundant left-rail {@code PARTS} drawer.
     */
    protected boolean showMaintenanceSideTab() {
        return true;
    }

    @Override
    protected void drawConfigurationPanels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        PoseStack poseStack = graphics.pose();
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.0F, 10.0F);

        int leftX = this.leftPos;
        int rightX = this.leftPos + this.imageWidth;
        int leftY = this.topPos + SPACING;
        int rightY = this.topPos + SPACING;

        // Draw 4 restyled MachineLib side tabs / drawer frames (suppressing 1x1 Tab.CONFIGURATION on multiblocks)
        dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockBlueprint multiblockBp = this.getMultiblockIoBlueprint();
        if (multiblockBp != null && Tab.CONFIGURATION.isOpen()) {
            Tab.CONFIGURATION.toggle();
        }
        for (Tab tab : Tab.values()) {
            if (multiblockBp != null && tab == Tab.CONFIGURATION) {
                continue;
            }
            boolean open = tab.isOpen();
            int w = open ? PANEL_WIDTH : TAB_WIDTH;
            int h = open ? PANEL_HEIGHT : TAB_HEIGHT;
            int accent = this.getTabAccent(tab);
            ResourceLocation icon = this.getTabIcon(tab);

            if (tab.isLeft()) {
                int x = leftX - w;
                this.drawAerospaceTabShell(graphics, x, leftY, w, h, true, open, accent);
                GCGuiTheme.drawBlendedSprite(graphics, icon, x + 6, leftY + 6, 10, 10);
                leftY += h + SPACING;
            } else {
                int x = rightX;
                this.drawAerospaceTabShell(graphics, x, rightY, w, h, false, open, accent);
                GCGuiTheme.drawBlendedSprite(graphics, icon, open ? x + 5 : x + 6, rightY + 6, 10, 10);
                rightY += h + SPACING;
            }
        }

        // Draw 5th Side Tab: UPG Aerospace Upgrade PCB Motherboard Drawer on Right Rail
        int upgY = this.getUpgradeTabY();
        if (this.upgradeDrawerOpen) {
            this.drawUpgradePcbDrawer(graphics, rightX, upgY, mouseX, mouseY);
        } else {
            this.drawAerospaceTabShell(graphics, rightX, upgY, TAB_WIDTH, TAB_HEIGHT, false, false, GCGuiTheme.AMBER_HOT);
            GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.TAB_UPGRADE, rightX + 6, upgY + 6, 10, 10);
        }

        // Draw Multiblock Retractable Floor-Plan I/O Drawer cleanly below UPG on Right Rail
        if (multiblockBp != null) {
            int fpY = upgY + (this.upgradeDrawerOpen ? UPG_DRAWER_HEIGHT : TAB_HEIGHT) + SPACING;
            if (this.floorPlanIoDrawerOpen) {
                if (this.useV5DesignSystem()) {
                    GCGuiTheme.drawV5FloorPlanDrawer(
                            graphics, this.font, rightX, fpY, FLOORPLAN_DRAWER_WIDTH, FLOORPLAN_DRAWER_HEIGHT,
                            multiblockBp, this.getMultiblockIoPortMask(), mouseX, mouseY, this.getV5Theme());
                } else {
                    this.drawFloorPlanIoDrawer(graphics, rightX, fpY, mouseX, mouseY, multiblockBp);
                }
            } else {
                int tabAccent = this.useV5DesignSystem() ? this.getV5Theme().primaryAccent : GCGuiTheme.CYAN;
                this.drawAerospaceTabShell(graphics, rightX, fpY, TAB_WIDTH, TAB_HEIGHT, false, false, tabAccent);
                GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.TAB_IO, rightX + 6, fpY + 6, 10, 10);
            }
        }

        // Draw Left-Rail Maintenance (MNT) Tab / Interactive Component Drawer (zero impact on center 54 OLED layouts!)
        MachineMaintenanceSnapshot maintSnap = this.getMaintenanceSnapshot();
        if (this.showMaintenanceSideTab() && maintSnap.supported()) {
            int mntY = this.getMaintenanceTabY();
            if (this.maintenanceDrawerOpen) {
                this.drawMaintenanceDrawer(graphics, leftX - MNT_DRAWER_WIDTH, mntY, mouseX, mouseY, maintSnap);
            } else {
                int mntAccent = maintSnap.hasAttentionNeeded()
                        ? (maintSnap.efficiencyPct() <= 0 ? GCGuiTheme.CORAL : GCGuiTheme.AMBER)
                        : GCGuiTheme.EMERALD;
                this.drawAerospaceTabShell(graphics, leftX - TAB_WIDTH, mntY, TAB_WIDTH, TAB_HEIGHT, true, false, mntAccent);
                GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.TAB_MAINTENANCE, leftX - TAB_WIDTH + 6, mntY + 6, 10, 10);
                if (maintSnap.hasAttentionNeeded()) {
                    GCGuiTheme.drawStatusLed(graphics, leftX - 6, mntY + 3, mntAccent, this.lastAnimSeconds);
                }
            }
        }

        // Draw open MachineLib drawer contents in local coordinates matching MachineLib click bounds 1:1
        poseStack.translate(this.leftPos, this.topPos, 0.0F);

        if (Tab.REDSTONE.isOpen()) {
            poseStack.pushPose();
            poseStack.translate(-PANEL_WIDTH, SPACING, 0.0F);
            int localMx = mouseX + PANEL_WIDTH - this.leftPos;
            int localMy = mouseY - SPACING - this.topPos;

            GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(Constant.TranslationKey.REDSTONE_MODE), 20, 7, GCGuiTheme.TEXT_PRIMARY, 0.85F, 0, 74);

            this.drawRedstoneOptionButton(graphics, REDSTONE_IGNORE_X, REDSTONE_IGNORE_Y, localMx, localMy, this.menu.redstoneMode == RedstoneMode.IGNORE, "IGN");
            this.drawRedstoneOptionButton(graphics, REDSTONE_LOW_X, REDSTONE_LOW_Y, localMx, localMy, this.menu.redstoneMode == RedstoneMode.LOW, "LOW");
            this.drawRedstoneOptionButton(graphics, REDSTONE_HIGH_X, REDSTONE_HIGH_Y, localMx, localMy, this.menu.redstoneMode == RedstoneMode.HIGH, "HI");

            GCGuiTheme.drawOledPanel(graphics, 8, 50, PANEL_WIDTH - 16, 34, GCGuiTheme.OLED_BORDER, false);
            GCGuiTheme.drawScaledText(graphics, this.font,
                    Component.translatable(Constant.TranslationKey.REDSTONE_STATE, this.menu.redstoneMode.getName()),
                    12, 55, GCGuiTheme.TEXT_MUTED, 0.78F, 0, 76);
            boolean rsActive = this.menu.redstoneMode.isActive(this.menu.state.isPowered());
            Component statusLabel = Component.translatable(Constant.TranslationKey.REDSTONE_STATUS,
                    rsActive ? Component.translatable(Constant.TranslationKey.REDSTONE_ACTIVE)
                            : Component.translatable(Constant.TranslationKey.REDSTONE_DISABLED));
            GCGuiTheme.drawScaledText(graphics, this.font, statusLabel, 12, 68, rsActive ? GCGuiTheme.EMERALD : GCGuiTheme.CORAL, 0.78F, 0, 76);
            poseStack.popPose();
        }

        if (Tab.CONFIGURATION.isOpen()) {
            poseStack.pushPose();
            poseStack.translate(-PANEL_WIDTH, TAB_HEIGHT + SPACING * 2, 0.0F);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(Constant.TranslationKey.CONFIGURATION), 20, 7, GCGuiTheme.TEXT_PRIMARY, 0.85F, 0, 74);
            GCGuiTheme.drawOledPanel(graphics, 10, 22, PANEL_WIDTH - 20, 62, GCGuiTheme.OLED_BORDER, false);

            RenderSystem.setShaderTexture(0, InventoryMenu.BLOCK_ATLAS);
            this.drawAerospaceMachineFace(graphics, TOP_FACE_X, TOP_FACE_Y, this.menu.configuration, BlockFace.TOP);
            this.drawAerospaceMachineFace(graphics, LEFT_FACE_X, LEFT_FACE_Y, this.menu.configuration, BlockFace.LEFT);
            this.drawAerospaceMachineFace(graphics, FRONT_FACE_X, FRONT_FACE_Y, this.menu.configuration, BlockFace.FRONT);
            this.drawAerospaceMachineFace(graphics, RIGHT_FACE_X, RIGHT_FACE_Y, this.menu.configuration, BlockFace.RIGHT);
            this.drawAerospaceMachineFace(graphics, BACK_FACE_X, BACK_FACE_Y, this.menu.configuration, BlockFace.BACK);
            this.drawAerospaceMachineFace(graphics, BOTTOM_FACE_X, BOTTOM_FACE_Y, this.menu.configuration, BlockFace.BOTTOM);
            poseStack.popPose();
        }

        if (Tab.STATS.isOpen()) {
            poseStack.pushPose();
            poseStack.translate(this.imageWidth, SPACING, 0.0F);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(Constant.TranslationKey.STATISTICS), 19, 7, GCGuiTheme.TEXT_PRIMARY, 0.85F, 0, 74);
            GCGuiTheme.drawOledPanel(graphics, 8, 21, PANEL_WIDTH - 16, 65, GCGuiTheme.OLED_BORDER, false);

            UUID ownerUuid = this.menu.security.getOwner() != null ? this.menu.security.getOwner() : this.menu.player.getUUID();
            PlayerFaceRenderer.draw(graphics, this.gcOwnerSkin.getNow(DefaultPlayerSkin.get(ownerUuid)), OWNER_FACE_X, OWNER_FACE_Y, OWNER_FACE_SIZE);
            GCGuiTheme.drawOutline(graphics, OWNER_FACE_X - 1, OWNER_FACE_Y - 1, OWNER_FACE_SIZE + 2, OWNER_FACE_SIZE + 2, GCGuiTheme.CYAN);
            GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(Constant.TranslationKey.OWNER), PANEL_WIDTH / 2, 65, GCGuiTheme.TEXT_MUTED, 0.78F, 1, 78);
            GCGuiTheme.drawScaledText(graphics, this.font, this.menu.state.getStatusText(this.menu.redstoneMode), PANEL_WIDTH / 2, 74, this.getStatusLedColor(), 0.75F, 1, 78);
            poseStack.popPose();
        }

        if (Tab.SECURITY.isOpen()) {
            poseStack.pushPose();
            poseStack.translate(this.imageWidth, TAB_HEIGHT + SPACING * 2, 0.0F);
            int localMx = mouseX - this.imageWidth - this.leftPos;
            int localMy = mouseY - (TAB_HEIGHT + SPACING * 2) - this.topPos;
            boolean isOwner = this.menu.security.isOwner(this.menu.player);

            GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(Constant.TranslationKey.SECURITY), 19, 7, GCGuiTheme.TEXT_PRIMARY, 0.85F, 0, 74);

            this.drawSecurityOptionButton(graphics, SECURITY_PUBLIC_X, SECURITY_PUBLIC_Y, localMx, localMy,
                    this.menu.security.getAccessLevel() == AccessLevel.PUBLIC, !isOwner, "PUB");
            this.drawSecurityOptionButton(graphics, SECURITY_TEAM_X, SECURITY_TEAM_Y, localMx, localMy,
                    this.menu.security.getAccessLevel() == AccessLevel.TEAM, !isOwner, "TM");
            this.drawSecurityOptionButton(graphics, SECURITY_PRIVATE_X, SECURITY_PRIVATE_Y, localMx, localMy,
                    this.menu.security.getAccessLevel() == AccessLevel.PRIVATE, !isOwner, "PRV");

            GCGuiTheme.drawOledPanel(graphics, 8, 50, PANEL_WIDTH - 16, 34, GCGuiTheme.OLED_BORDER, false);
            GCGuiTheme.drawScaledText(graphics, this.font,
                    Component.translatable(Constant.TranslationKey.ACCESS_LEVEL, this.menu.security.getAccessLevel().getName()),
                    12, 58, GCGuiTheme.EMERALD, 0.78F, 0, 76);
            poseStack.popPose();
        }

        poseStack.popPose();
    }

    private void drawAerospaceTabShell(GuiGraphics graphics, int x, int y, int w, int h, boolean leftSide, boolean open, int accent) {
        graphics.fill(x, y, x + w, y + h, GCGuiTheme.CHASSIS_OUTLINE);
        int innerX = leftSide ? x + 1 : x;
        int innerW = w - 1;
        graphics.fillGradient(innerX, y + 1, innerX + innerW, y + h - 1, GCGuiTheme.CHASSIS_TOP, GCGuiTheme.CHASSIS_BOT);
        graphics.fill(innerX, y + 1, innerX + innerW, y + 2, GCGuiTheme.CHASSIS_BEVEL_LIGHT);
        graphics.fill(innerX, y + h - 2, innerX + innerW, y + h - 1, GCGuiTheme.CHASSIS_BEVEL_DARK);

        if (open) {
            graphics.fill(innerX, y + 1, innerX + innerW, y + 18, GCGuiTheme.HEADER_BG);
            graphics.fill(innerX, y + 18, innerX + innerW, y + 19, accent);
        } else {
            // Subtle accent bar on outer edge of collapsed tab
            int edgeX = leftSide ? x + 1 : x + w - 2;
            graphics.fill(edgeX, y + 4, edgeX + 1, y + h - 4, accent);
        }
    }

    private void drawRedstoneOptionButton(GuiGraphics graphics, int x, int y, int localMx, int localMy, boolean active, String code) {
        boolean hovered = mouseIn(localMx, localMy, x, y, BUTTON_WIDTH, BUTTON_HEIGHT);
        GCGuiTheme.drawAerospaceButton(graphics, x, y, BUTTON_WIDTH, BUTTON_HEIGHT, hovered, active, GCGuiTheme.CORAL);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(code), x + BUTTON_WIDTH / 2, y + 7, active ? GCGuiTheme.CORAL : GCGuiTheme.TEXT_PRIMARY, 0.75F, 1);
    }

    private void drawSecurityOptionButton(GuiGraphics graphics, int x, int y, int localMx, int localMy, boolean active, boolean locked, String code) {
        boolean hovered = !locked && mouseIn(localMx, localMy, x, y, BUTTON_WIDTH, BUTTON_HEIGHT);
        GCGuiTheme.drawAerospaceButton(graphics, x, y, BUTTON_WIDTH, BUTTON_HEIGHT, hovered, active, GCGuiTheme.EMERALD);
        int color = locked ? GCGuiTheme.TEXT_MUTED : (active ? GCGuiTheme.EMERALD : GCGuiTheme.TEXT_PRIMARY);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(code), x + BUTTON_WIDTH / 2, y + 7, color, 0.75F, 1);
    }

    private void drawAerospaceMachineFace(GuiGraphics graphics, int x, int y, IOConfig ioConfig, BlockFace face) {
        GCGuiTheme.drawOutline(graphics, x - 1, y - 1, 18, 18, GCGuiTheme.OLED_BORDER);
        if (this.gcModel != null) {
            graphics.blit(x, y, 0, 16, 16, this.gcModel.getSprite(null, face, ioConfig));
        }
    }

    /**
     * Renders the FR-4 Aerospace Upgrade PCB Motherboard drawer docked via gold PCIe edge fingers.
     */
    private void drawUpgradePcbDrawer(GuiGraphics graphics, int x, int y, int mouseX, int mouseY) {
        // Outer metallic housing
        graphics.fill(x, y, x + UPG_DRAWER_WIDTH, y + UPG_DRAWER_HEIGHT, GCGuiTheme.CHASSIS_OUTLINE);
        graphics.fillGradient(x, y + 1, x + UPG_DRAWER_WIDTH - 1, y + UPG_DRAWER_HEIGHT - 1, GCGuiTheme.CHASSIS_TOP, GCGuiTheme.CHASSIS_BOT);
        graphics.fill(x, y + 1, x + UPG_DRAWER_WIDTH - 1, y + 17, GCGuiTheme.HEADER_BG);
        graphics.fill(x, y + 17, x + UPG_DRAWER_WIDTH - 1, y + 18, GCGuiTheme.AMBER_HOT);

        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.TAB_UPGRADE, x + 5, y + 4, 10, 10);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(Translations.Ui.UPGRADE_PCB_TITLE), x + 18, y + 6, GCGuiTheme.AMBER_HOT, 0.8F, 0);

        // Recessed FR-4 green PCB motherboard plate
        int pcbX = x + 6;
        int pcbY = y + 21;
        int pcbW = UPG_DRAWER_WIDTH - 11;
        int pcbH = UPG_DRAWER_HEIGHT - 27;
        graphics.fillGradient(pcbX, pcbY, pcbX + pcbW, pcbY + pcbH, GCGuiTheme.PCB_GREEN_TOP, GCGuiTheme.PCB_GREEN_BOT);
        GCGuiTheme.drawOutline(graphics, pcbX, pcbY, pcbW, pcbH, 0xFF1E5940);

        // Gold PCIe edge connector fingers docking into main chassis on left edge
        for (int fy = pcbY + 8; fy < pcbY + pcbH - 12; fy += 5) {
            graphics.fill(x, fy, pcbX, fy + 3, GCGuiTheme.PCB_GOLD);
            graphics.fill(x, fy, x + 2, fy + 1, 0xFFFFEA99);
        }

        // Animated gold bus traces running vertically along the left bus rail
        int busX = pcbX + 5;
        graphics.fill(busX, pcbY + 5, busX + 1, pcbY + pcbH - 18, GCGuiTheme.PCB_GOLD_DIM);
        if (this.isMachineActive()) {
            int pulseY = pcbY + 6 + Math.floorMod(Math.round(this.lastAnimSeconds * 22.0F), Math.max(10, pcbH - 26));
            graphics.fill(busX, pulseY, busX + 1, pulseY + 5, GCGuiTheme.PCB_GOLD);
        }

        // 4 Physical ZIF Expansion Sockets
        for (int i = 0; i < 4; i++) {
            int sy = pcbY + 6 + i * 19;
            int sx = pcbX + 11;
            int sw = pcbW - 15;
            int sh = 16;
            boolean hovered = mouseIn(mouseX, mouseY, sx, sy, sw, sh);

            // Horizontal trace from bus rail into socket
            graphics.fill(busX, sy + 7, sx, sy + 8, hovered ? GCGuiTheme.PCB_GOLD : GCGuiTheme.PCB_GOLD_DIM);

            graphics.fill(sx, sy, sx + sw, sy + sh, GCGuiTheme.PCB_SOCKET_BG);
            GCGuiTheme.drawOutline(graphics, sx, sy, sw, sh, hovered ? UPG_SOCKET_ACCENTS[i] : 0xFF234D3A);

            // Subtle gold ZIF contact pins along socket top & bottom
            for (int px = sx + 4; px < sx + sw - 4; px += 6) {
                graphics.fill(px, sy + 1, px + 2, sy + 2, GCGuiTheme.PCB_GOLD_DIM);
                graphics.fill(px, sy + sh - 2, px + 2, sy + sh - 1, GCGuiTheme.PCB_GOLD_DIM);
            }

            // Ghost miniature card preview & bay label
            RenderSystem.enableBlend();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, hovered ? 0.45F : 0.22F);
            graphics.blit(UPG_CARD_TEXTURES[i], sx + 10, sy + 1, 0, 0, 50, 14, 50, 14);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.disableBlend();
            GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable(UPG_SOCKET_KEYS[i]), sx + sw / 2, sy + 5, hovered ? GCGuiTheme.TEXT_PRIMARY : GCGuiTheme.TEXT_MUTED, 0.72F, 1, sw - 6);
        }

        // Bottom live multiplier telemetry bar on PCB
        int barY = pcbY + pcbH - 13;
        graphics.fill(pcbX + 3, barY, pcbX + pcbW - 3, barY + 10, GCGuiTheme.OLED_BG);
        GCGuiTheme.drawOutline(graphics, pcbX + 3, barY, pcbW - 6, 10, 0xFF1F4D3A);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("1.0x SPD  1.0x EFF"), pcbX + pcbW / 2, barY + 2, GCGuiTheme.EMERALD, 0.7F, 1);
    }

    /**
     * Renders the left-rail interactive Maintenance &amp; Replaceable Components drawer.
     * Coordinates match the validated {@code GCMachineScreen_MaintenanceDrawer_3x3} layout spec 1:1.
     */
    private void drawMaintenanceDrawer(
            GuiGraphics graphics,
            int x,
            int y,
            int mouseX,
            int mouseY,
            MachineMaintenanceSnapshot snap
    ) {
        int avgIntegrity = snap.averageIntegrityPct();
        int accent = snap.efficiencyPct() <= 0 || snap.installedCount() < snap.slots().size()
                ? GCGuiTheme.CORAL
                : WearState.fromIntegrity(avgIntegrity).argbColor();

        // Outer metallic housing + header
        graphics.fill(x, y, x + MNT_DRAWER_WIDTH, y + MNT_DRAWER_HEIGHT, GCGuiTheme.CHASSIS_OUTLINE);
        graphics.fillGradient(x + 1, y + 1, x + MNT_DRAWER_WIDTH, y + MNT_DRAWER_HEIGHT - 1, GCGuiTheme.CHASSIS_TOP, GCGuiTheme.CHASSIS_BOT);
        graphics.fill(x + 1, y + 1, x + MNT_DRAWER_WIDTH, y + 17, GCGuiTheme.HEADER_BG);
        graphics.fill(x + 1, y + 17, x + MNT_DRAWER_WIDTH, y + 18, accent);

        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.TAB_MAINTENANCE, x + 5, y + 4, 10, 10);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable("ui.galacticraft.maintenance.title"), x + 18, y + 5, GCGuiTheme.TEXT_PRIMARY, 0.80F, 0, 52);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(avgIntegrity + "%"), x + MNT_DRAWER_WIDTH - 5, y + 5, accent, 0.78F, 2, 30);

        // Recessed Dark-OLED component bay
        GCGuiTheme.drawOledPanel(graphics, x + 6, y + 20, MNT_DRAWER_WIDTH - 12, 81, GCGuiTheme.OLED_BORDER, true);

        int count = snap.slots().size();
        int cols = Math.max(1, snap.gridCols());
        int rows = Math.max(1, snap.gridRows());
        int cellSize = (cols == 3 && rows == 3) ? 22 : (count == 1 ? 30 : 24);
        int gap = (cols == 3 && rows == 3) ? 4 : 5;
        int gridW = cols * cellSize + (cols - 1) * gap;
        int gridH = rows * cellSize + (rows - 1) * gap;
        int startX = x + (MNT_DRAWER_WIDTH - gridW) / 2;
        int startY = y + 20 + (81 - gridH) / 2;

        for (int i = 0; i < count; i++) {
            int col = i % cols;
            int row = i / cols;
            int cx = startX + col * (cellSize + gap);
            int cy = startY + row * (cellSize + gap);
            MachineMaintenanceSnapshot.SlotSnapshot slot = snap.slots().get(i);
            boolean hovered = mouseIn(mouseX, mouseY, cx, cy, cellSize, cellSize);

            int borderCol;
            int bgCol;
            if (!slot.installed()) {
                borderCol = hovered ? GCGuiTheme.CYAN : GCGuiTheme.CORAL;
                bgCol = hovered ? 0xFF281820 : 0xFF170E14;
            } else {
                WearState ws = slot.wearState();
                borderCol = hovered ? GCGuiTheme.CYAN : ws.argbColor();
                bgCol = hovered ? 0xFF1A2838 : 0xFF0E1622;
            }
            graphics.fill(cx, cy, cx + cellSize, cy + cellSize, bgCol);
            GCGuiTheme.drawOutline(graphics, cx, cy, cellSize, cellSize, borderCol);

            // Render item icon (full opacity if installed, dimmed ghost icon if empty)
            Item displayItem = BuiltInRegistries.ITEM.get(slot.installed() ? slot.installedItemId() : slot.expectedItemId());
            int iconX = cx + (cellSize - 16) / 2;
            int iconY = cy + (cellSize - 16) / 2 - 1;
            if (slot.installed()) {
                graphics.renderItem(new ItemStack(displayItem), iconX, iconY);
            } else {
                RenderSystem.enableBlend();
                RenderSystem.setShaderColor(0.55F, 0.55F, 0.65F, 0.42F);
                graphics.renderItem(new ItemStack(displayItem), iconX, iconY);
                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                RenderSystem.disableBlend();
            }

            // Bottom micro integrity bar inside cell
            int barX = cx + 2;
            int barY2 = cy + cellSize - 3;
            int barW = cellSize - 4;
            graphics.fill(barX, barY2, barX + barW, barY2 + 2, 0xFF090E16);
            if (slot.installed()) {
                int fillW = Math.max(1, Math.round(barW * (slot.integrityPct() / 100.0F)));
                graphics.fill(barX, barY2, barX + fillW, barY2 + 2, slot.wearState().argbColor());
            }
        }

        if (snap.wearDisabled()) {
            GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable("ui.galacticraft.maintenance.easy_mode"),
                    x + MNT_DRAWER_WIDTH / 2, y + 89, GCGuiTheme.EMERALD, 0.66F, 1, MNT_DRAWER_WIDTH - 14);
        }

        // Bottom [INSTALL / SWAP ALL] aerospace button
        int btnX = x + 8;
        int btnY = y + 104;
        int btnW = MNT_DRAWER_WIDTH - 16;
        int btnH = 16;
        boolean btnHovered = mouseIn(mouseX, mouseY, btnX, btnY, btnW, btnH);
        GCGuiTheme.drawAerospaceButton(graphics, btnX, btnY, btnW, btnH, btnHovered, false, GCGuiTheme.CYAN);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable("ui.galacticraft.maintenance.swap_all"),
                btnX + btnW / 2, btnY + 5, btnHovered ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_PRIMARY, 0.72F, 1, btnW - 6);
    }

    private void drawFloorPlanIoDrawer(
            GuiGraphics graphics,
            int x,
            int y,
            int mouseX,
            int mouseY,
            IndustrialMultiblockBlueprint blueprint
    ) {
        this.drawAerospaceTabShell(graphics, x, y, FLOORPLAN_DRAWER_WIDTH, FLOORPLAN_DRAWER_HEIGHT, false, true, GCGuiTheme.CYAN);
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.TAB_IO, x + 5, y + 5, 10, 10);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable("gui.galacticraft.io_floorplan.title"),
                x + 18, y + 6, GCGuiTheme.TEXT_PRIMARY, 0.78F, 0, FLOORPLAN_DRAWER_WIDTH - 22);

        int cellSize = computeFloorPlanCellSize(blueprint);
        int gridW = blueprint.sizeX() * cellSize;
        int gridH = blueprint.sizeZ() * cellSize;
        int oledX = x + 6;
        int oledY = y + 20;
        int oledW = FLOORPLAN_DRAWER_WIDTH - 12;
        int oledH = gridH + 8;
        GCGuiTheme.drawOledPanel(graphics, oledX, oledY, oledW, oledH, GCGuiTheme.OLED_BORDER, false);

        int offsetX = oledX + (oledW - gridW) / 2;
        int gridY = oledY + 4;

        for (int lz = 0; lz < blueprint.sizeZ(); lz++) {
            for (int lx = 0; lx < blueprint.sizeX(); lx++) {
                int cx = offsetX + lx * cellSize;
                int cy = gridY + lz * cellSize;
                boolean isCore = lx == blueprint.masterLocalPos().getX() && lz == blueprint.masterLocalPos().getZ();
                graphics.fill(cx + 1, cy + 1, cx + cellSize - 1, cy + cellSize - 1, isCore ? 0xFF28384D : 0xFF161D28);
                GCGuiTheme.drawOutline(graphics, cx, cy, cellSize, cellSize, isCore ? GCGuiTheme.CYAN : 0xFF253042);
                if (isCore) {
                    GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("M"),
                            cx + cellSize / 2, cy + (cellSize - 6) / 2, GCGuiTheme.TEXT_PRIMARY, 0.68F, 1, cellSize - 2);
                }
            }
        }

        int listY = oledY + oledH + 4;
        for (IndustrialMultiblockBlueprint.IoPortSpec port : blueprint.ioPorts()) {
            MultiblockPortMode mode = this.getMultiblockIoPortMode(port.portNumber(), port.role());
            int cx = offsetX + port.localX() * cellSize;
            int cy = gridY + port.localZ() * cellSize;
            boolean cellHovered = mouseIn(mouseX, mouseY, cx, cy, cellSize, cellSize);
            boolean rowHovered = listY + 11 <= y + FLOORPLAN_DRAWER_HEIGHT - 10
                    && mouseIn(mouseX, mouseY, x + 6, listY, FLOORPLAN_DRAWER_WIDTH - 12, 11);
            boolean hovered = cellHovered || rowHovered;
            int color = mode.badgeColor();

            graphics.fill(cx + 1, cy + 1, cx + cellSize - 1, cy + cellSize - 1, color);
            GCGuiTheme.drawOutline(graphics, cx, cy, cellSize, cellSize, hovered ? 0xFFFFFFFF : 0xFF0E141E);
            int numTextColor = mode.isEnabled() ? 0xFF0C1118 : GCGuiTheme.TEXT_PRIMARY;
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("#" + port.portNumber()),
                    cx + cellSize / 2, cy + (cellSize - 6) / 2, numTextColor, 0.66F, 1, cellSize - 2);

            if (listY + 11 <= y + FLOORPLAN_DRAWER_HEIGHT - 10) {
                int rowX = x + 6;
                int rowW = FLOORPLAN_DRAWER_WIDTH - 12;
                int rowBg = hovered ? 0xFF1A2535 : 0xFF0F1622;
                int rowBorder = hovered ? GCGuiTheme.CYAN : 0xFF253142;
                graphics.fill(rowX, listY, rowX + rowW, listY + 11, rowBg);
                GCGuiTheme.drawOutline(graphics, rowX, listY, rowW, 11, rowBorder);
                graphics.fill(rowX + 2, listY + 2, rowX + 6, listY + 9, color);

                Component modeLabel = Component.literal("#" + port.portNumber() + " ")
                        .append(Component.translatable(mode.translationKey()));
                GCGuiTheme.drawScaledText(graphics, this.font, modeLabel,
                        rowX + 9, listY + 3,
                        mode.isEnabled() ? GCGuiTheme.TEXT_PRIMARY : GCGuiTheme.TEXT_MUTED,
                        0.64F, 0, rowW - 28);
                GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(mode.shortCode()),
                        rowX + rowW - 3, listY + 3, color, 0.60F, 2, 18);
                listY += 12;
            }
        }

        GCGuiTheme.drawScaledText(graphics, this.font, Component.translatable("gui.galacticraft.io_floorplan.hint"),
                x + FLOORPLAN_DRAWER_WIDTH / 2, y + FLOORPLAN_DRAWER_HEIGHT - 9,
                GCGuiTheme.TEXT_MUTED, 0.56F, 1, FLOORPLAN_DRAWER_WIDTH - 10);
    }

    private ResourceLocation getTabIcon(Tab tab) {
        return switch (tab) {
            case REDSTONE -> GCGuiSprites.TAB_REDSTONE;
            case CONFIGURATION -> GCGuiSprites.TAB_IO;
            case STATS -> GCGuiSprites.TAB_STATS;
            case SECURITY -> GCGuiSprites.TAB_SECURITY;
        };
    }

    private int getTabAccent(Tab tab) {
        return switch (tab) {
            case REDSTONE -> GCGuiTheme.CORAL;
            case CONFIGURATION -> GCGuiTheme.CYAN;
            case STATS -> GCGuiTheme.AMBER;
            case SECURITY -> GCGuiTheme.EMERALD;
        };
    }

    @Override
    public boolean checkConfigurationPanelClick(double mouseX, double mouseY, int button) {
        int rightX = this.leftPos + this.imageWidth;
        int upgY = this.getUpgradeTabY();
        if (this.upgradeDrawerOpen) {
            if (mouseIn(mouseX, mouseY, rightX, upgY, UPG_DRAWER_WIDTH, 18)) {
                this.upgradeDrawerOpen = false;
                this.playButtonSound();
                return true;
            }
            if (mouseIn(mouseX, mouseY, rightX, upgY, UPG_DRAWER_WIDTH, UPG_DRAWER_HEIGHT)) {
                return true;
            }
        } else if (mouseIn(mouseX, mouseY, rightX, upgY, TAB_WIDTH, TAB_HEIGHT)) {
            if (Tab.STATS.isOpen()) {
                Tab.STATS.toggle();
            }
            if (Tab.SECURITY.isOpen()) {
                Tab.SECURITY.toggle();
            }
            this.upgradeDrawerOpen = true;
            this.playButtonSound();
            return true;
        }

        // Left-rail Maintenance (MNT) drawer click handling
        MachineMaintenanceSnapshot maintSnap = this.getMaintenanceSnapshot();
        if (this.showMaintenanceSideTab() && maintSnap.supported()) {
            int leftX = this.leftPos;
            int mntY = this.getMaintenanceTabY();
            if (this.maintenanceDrawerOpen) {
                int dx = leftX - MNT_DRAWER_WIDTH;
                if (mouseIn(mouseX, mouseY, dx, mntY, MNT_DRAWER_WIDTH, 18)) {
                    this.maintenanceDrawerOpen = false;
                    this.playButtonSound();
                    return true;
                }
                if (mouseIn(mouseX, mouseY, dx, mntY, MNT_DRAWER_WIDTH, MNT_DRAWER_HEIGHT)) {
                    // Check [INSTALL / SWAP ALL] button
                    if (mouseIn(mouseX, mouseY, dx + 8, mntY + 104, MNT_DRAWER_WIDTH - 16, 16)) {
                        ClientPlayNetworking.send(new SwapMachinePartPayload(this.menu.be.getBlockPos(), -1, false));
                        this.playButtonSound();
                        return true;
                    }
                    // Check individual interactive grid cells
                    int count = maintSnap.slots().size();
                    int cols = Math.max(1, maintSnap.gridCols());
                    int rows = Math.max(1, maintSnap.gridRows());
                    int cellSize = (cols == 3 && rows == 3) ? 22 : (count == 1 ? 30 : 24);
                    int gap = (cols == 3 && rows == 3) ? 4 : 5;
                    int gridW = cols * cellSize + (cols - 1) * gap;
                    int gridH = rows * cellSize + (rows - 1) * gap;
                    int startX = dx + (MNT_DRAWER_WIDTH - gridW) / 2;
                    int startY = mntY + 20 + (81 - gridH) / 2;
                    for (int i = 0; i < count; i++) {
                        int cx = startX + (i % cols) * (cellSize + gap);
                        int cy = startY + (i / cols) * (cellSize + gap);
                        if (mouseIn(mouseX, mouseY, cx, cy, cellSize, cellSize)) {
                            boolean allowExtract = hasShiftDown() || button == 1;
                            ClientPlayNetworking.send(new SwapMachinePartPayload(this.menu.be.getBlockPos(), i, allowExtract));
                            this.playButtonSound();
                            return true;
                        }
                    }
                    return true;
                }
            } else if (mouseIn(mouseX, mouseY, leftX - TAB_WIDTH, mntY, TAB_WIDTH, TAB_HEIGHT)) {
                if (Tab.REDSTONE.isOpen()) {
                    Tab.REDSTONE.toggle();
                }
                if (Tab.CONFIGURATION.isOpen()) {
                    Tab.CONFIGURATION.toggle();
                }
                this.maintenanceDrawerOpen = true;
                this.playButtonSound();
                return true;
            }
        }

        // Multiblock Retractable Floor-Plan I/O Drawer clicks (right rail, below UPG)
        IndustrialMultiblockBlueprint multiblockBp = this.getMultiblockIoBlueprint();
        if (multiblockBp != null) {
            int fpY = upgY + (this.upgradeDrawerOpen ? UPG_DRAWER_HEIGHT : TAB_HEIGHT) + SPACING;
            if (this.floorPlanIoDrawerOpen) {
                if (mouseIn(mouseX, mouseY, rightX, fpY, FLOORPLAN_DRAWER_WIDTH, 18)) {
                    this.floorPlanIoDrawerOpen = false;
                    this.playButtonSound();
                    return true;
                }
                if (mouseIn(mouseX, mouseY, rightX, fpY, FLOORPLAN_DRAWER_WIDTH, FLOORPLAN_DRAWER_HEIGHT)) {
                    int cellSize = computeFloorPlanCellSize(multiblockBp);
                    int gridW = multiblockBp.sizeX() * cellSize;
                    int gridH = multiblockBp.sizeZ() * cellSize;
                    int oledX = rightX + 6;
                    int oledY = fpY + 20;
                    int oledW = FLOORPLAN_DRAWER_WIDTH - 12;
                    int oledH = gridH + 8;
                    int offsetX = oledX + (oledW - gridW) / 2;
                    int gridY = oledY + 4;
                    int listY = oledY + oledH + 4;
                    for (var port : multiblockBp.ioPorts()) {
                        int cx = offsetX + port.localX() * cellSize;
                        int cy = gridY + port.localZ() * cellSize;
                        boolean hitCell = mouseIn(mouseX, mouseY, cx, cy, cellSize, cellSize);
                        boolean hitRow = listY + 11 <= fpY + FLOORPLAN_DRAWER_HEIGHT - 10
                                && mouseIn(mouseX, mouseY, rightX + 6, listY, FLOORPLAN_DRAWER_WIDTH - 12, 11);
                        if (hitCell || hitRow) {
                            this.onMultiblockIoPortClicked(port.portNumber(), button);
                            this.playButtonSound();
                            return true;
                        }
                        listY += 12;
                    }
                    return true;
                }
            } else if (mouseIn(mouseX, mouseY, rightX, fpY, TAB_WIDTH, TAB_HEIGHT)) {
                this.toggleMultiblockIoDrawer();
                this.playButtonSound();
                return true;
            }
        }

        boolean wasSecurityOpen = Tab.SECURITY.isOpen();
        boolean handled = super.checkConfigurationPanelClick(mouseX, mouseY, button);
        if (multiblockBp != null && Tab.CONFIGURATION.isOpen()) {
            Tab.CONFIGURATION.toggle();
        }
        if (Tab.STATS.isOpen() || Tab.SECURITY.isOpen()) {
            this.upgradeDrawerOpen = false;
            this.floorPlanIoDrawerOpen = false;
        }
        if (this.upgradeDrawerOpen) {
            this.floorPlanIoDrawerOpen = false;
        }
        if (Tab.REDSTONE.isOpen() || Tab.CONFIGURATION.isOpen()) {
            this.maintenanceDrawerOpen = false;
        }
        return handled || (!wasSecurityOpen && Tab.SECURITY.isOpen());
    }

    @Override
    protected void drawConfigurationPanelTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        super.drawConfigurationPanelTooltips(graphics, mouseX, mouseY);

        // Maintenance drawer tooltips
        MachineMaintenanceSnapshot maintSnap = this.getMaintenanceSnapshot();
        if (this.showMaintenanceSideTab() && maintSnap.supported()) {
            int leftX = this.leftPos;
            int mntY = this.getMaintenanceTabY();
            if (!this.maintenanceDrawerOpen) {
                if (mouseIn(mouseX, mouseY, leftX - TAB_WIDTH, mntY, TAB_WIDTH, TAB_HEIGHT)) {
                    this.maintenanceTooltipBuffer.clear();
                    this.maintenanceTooltipBuffer.add(Component.translatable("ui.galacticraft.maintenance.tooltip_title").withStyle(ChatFormatting.AQUA));
                    this.maintenanceTooltipBuffer.add(Component.translatable("ui.galacticraft.maintenance.tooltip_integrity", maintSnap.averageIntegrityPct()).withStyle(ChatFormatting.GRAY));
                    this.maintenanceTooltipBuffer.add(Component.translatable("ui.galacticraft.maintenance.tooltip_eff", maintSnap.efficiencyPct()).withStyle(ChatFormatting.GRAY));
                    graphics.renderComponentTooltip(this.font, this.maintenanceTooltipBuffer, mouseX, mouseY);
                    return;
                }
            } else {
                int dx = leftX - MNT_DRAWER_WIDTH;
                int count = maintSnap.slots().size();
                int cols = Math.max(1, maintSnap.gridCols());
                int rows = Math.max(1, maintSnap.gridRows());
                int cellSize = (cols == 3 && rows == 3) ? 22 : (count == 1 ? 30 : 24);
                int gap = (cols == 3 && rows == 3) ? 4 : 5;
                int gridW = cols * cellSize + (cols - 1) * gap;
                int gridH = rows * cellSize + (rows - 1) * gap;
                int startX = dx + (MNT_DRAWER_WIDTH - gridW) / 2;
                int startY = mntY + 20 + (81 - gridH) / 2;
                for (int i = 0; i < count; i++) {
                    int cx = startX + (i % cols) * (cellSize + gap);
                    int cy = startY + (i / cols) * (cellSize + gap);
                    if (mouseIn(mouseX, mouseY, cx, cy, cellSize, cellSize)) {
                        MachineMaintenanceSnapshot.SlotSnapshot slot = maintSnap.slots().get(i);
                        Item expected = BuiltInRegistries.ITEM.get(slot.expectedItemId());
                        this.maintenanceTooltipBuffer.clear();
                        this.maintenanceTooltipBuffer.add(expected.getDescription().copy().withStyle(ChatFormatting.WHITE));
                        if (!slot.installed()) {
                            this.maintenanceTooltipBuffer.add(Component.translatable("ui.galacticraft.maintenance.slot_empty").withStyle(ChatFormatting.RED));
                            this.maintenanceTooltipBuffer.add(Component.translatable("ui.galacticraft.maintenance.click_install").withStyle(ChatFormatting.DARK_GRAY));
                        } else {
                            WearState ws = slot.wearState();
                            Component stateComp = Component.translatable(ws.translationKey()).withStyle(ws.chatFormatting());
                            this.maintenanceTooltipBuffer.add(Component.translatable("tooltip.galacticraft.part_wear", slot.integrityPct(), stateComp).withStyle(ChatFormatting.GRAY));
                            if (!maintSnap.wearDisabled()) {
                                this.maintenanceTooltipBuffer.add(Component.translatable("ui.galacticraft.maintenance.click_swap").withStyle(ChatFormatting.DARK_GRAY));
                            }
                        }
                        graphics.renderComponentTooltip(this.font, this.maintenanceTooltipBuffer, mouseX, mouseY);
                        return;
                    }
                }
                if (mouseIn(mouseX, mouseY, dx + 8, mntY + 104, MNT_DRAWER_WIDTH - 16, 16)) {
                    graphics.renderTooltip(this.font, Component.translatable("ui.galacticraft.maintenance.swap_all_tip"), mouseX, mouseY);
                    return;
                }
            }
        }

        int rightX = this.leftPos + this.imageWidth;
        int upgY = this.getUpgradeTabY();

        // Multiblock Floor-Plan I/O Drawer tooltips
        IndustrialMultiblockBlueprint multiblockBp = this.getMultiblockIoBlueprint();
        if (multiblockBp != null) {
            int fpY = upgY + (this.upgradeDrawerOpen ? UPG_DRAWER_HEIGHT : TAB_HEIGHT) + SPACING;
            if (!this.floorPlanIoDrawerOpen) {
                if (mouseIn(mouseX, mouseY, rightX, fpY, TAB_WIDTH, TAB_HEIGHT)) {
                    graphics.renderTooltip(this.font, Component.translatable("gui.galacticraft.io_floorplan.title"), mouseX, mouseY);
                    return;
                }
            } else if (mouseIn(mouseX, mouseY, rightX, fpY, FLOORPLAN_DRAWER_WIDTH, FLOORPLAN_DRAWER_HEIGHT)) {
                int cellSize = computeFloorPlanCellSize(multiblockBp);
                int gridW = multiblockBp.sizeX() * cellSize;
                int gridH = multiblockBp.sizeZ() * cellSize;
                int oledX = rightX + 6;
                int oledY = fpY + 20;
                int oledW = FLOORPLAN_DRAWER_WIDTH - 12;
                int oledH = gridH + 8;
                int offsetX = oledX + (oledW - gridW) / 2;
                int gridY = oledY + 4;
                int listY = oledY + oledH + 4;
                for (var port : multiblockBp.ioPorts()) {
                    int cx = offsetX + port.localX() * cellSize;
                    int cy = gridY + port.localZ() * cellSize;
                    boolean hitCell = mouseIn(mouseX, mouseY, cx, cy, cellSize, cellSize);
                    boolean hitRow = listY + 11 <= fpY + FLOORPLAN_DRAWER_HEIGHT - 10
                            && mouseIn(mouseX, mouseY, rightX + 6, listY, FLOORPLAN_DRAWER_WIDTH - 12, 11);
                    if (hitCell || hitRow) {
                        MultiblockPortMode mode = this.getMultiblockIoPortMode(port.portNumber(), port.role());
                        this.ioPortTooltipBuffer.clear();
                        this.ioPortTooltipBuffer.add(Component.literal("#" + port.portNumber() + " - ")
                                .append(Component.translatable(mode.translationKey()))
                                .withStyle(mode.isEnabled() ? ChatFormatting.AQUA : ChatFormatting.DARK_GRAY));
                        this.ioPortTooltipBuffer.add(Component.translatable("tooltip.galacticraft.io_port.cycle_hint")
                                .withStyle(ChatFormatting.GRAY));
                        graphics.renderComponentTooltip(this.font, this.ioPortTooltipBuffer, mouseX, mouseY);
                        return;
                    }
                    listY += 12;
                }
            }
        }

        if (!this.upgradeDrawerOpen) {
            if (mouseIn(mouseX, mouseY, rightX, upgY, TAB_WIDTH, TAB_HEIGHT)) {
                graphics.renderTooltip(this.font, Component.translatable(Translations.Ui.UPGRADE_PCB_TITLE), mouseX, mouseY);
            }
            return;
        }

        int pcbX = rightX + 6;
        int pcbY = upgY + 21;
        int pcbW = UPG_DRAWER_WIDTH - 11;
        for (int i = 0; i < 4; i++) {
            int sy = pcbY + 6 + i * 19;
            int sx = pcbX + 11;
            int sw = pcbW - 15;
            if (mouseIn(mouseX, mouseY, sx, sy, sw, 16)) {
                this.upgradeTooltipBuffer.clear();
                this.upgradeTooltipBuffer.add(Component.translatable(UPG_SOCKET_KEYS[i]));
                this.upgradeTooltipBuffer.add(Component.translatable(Translations.Ui.UPGRADE_BAY_EMPTY));
                graphics.renderComponentTooltip(this.font, this.upgradeTooltipBuffer, mouseX, mouseY);
                return;
            }
        }
    }

    @Override
    public List<Rect2i> getExclusionZones() {
        List<Rect2i> areas = super.getExclusionZones();
        int rightX = this.getX() + this.getImageWidth();
        int upgY = this.getUpgradeTabY();
        areas.add(new Rect2i(
                rightX,
                upgY,
                this.upgradeDrawerOpen ? UPG_DRAWER_WIDTH : TAB_WIDTH,
                this.upgradeDrawerOpen ? UPG_DRAWER_HEIGHT : TAB_HEIGHT
        ));
        if (this.getMultiblockIoBlueprint() != null) {
            int fpY = upgY + (this.upgradeDrawerOpen ? UPG_DRAWER_HEIGHT : TAB_HEIGHT) + SPACING;
            areas.add(new Rect2i(
                    rightX,
                    fpY,
                    this.floorPlanIoDrawerOpen ? FLOORPLAN_DRAWER_WIDTH : TAB_WIDTH,
                    this.floorPlanIoDrawerOpen ? FLOORPLAN_DRAWER_HEIGHT : TAB_HEIGHT
            ));
        }
        MachineMaintenanceSnapshot maintSnap = this.getMaintenanceSnapshot();
        if (this.showMaintenanceSideTab() && maintSnap.supported()) {
            int mntY = this.getMaintenanceTabY();
            int mntW = this.maintenanceDrawerOpen ? MNT_DRAWER_WIDTH : TAB_WIDTH;
            int mntH = this.maintenanceDrawerOpen ? MNT_DRAWER_HEIGHT : TAB_HEIGHT;
            areas.add(new Rect2i(this.getX() - mntW, mntY, mntW, mntH));
        }
        return areas;
    }
}
