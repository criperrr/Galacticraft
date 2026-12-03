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
import dev.galacticraft.mod.util.Translations;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.renderer.v1.model.WrapperBakedModel;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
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
    private float smoothedEnergyRatio = -1.0F;
    protected float lastAnimSeconds = 0.0F;
    private final List<Component> energyTooltipBuffer = new ArrayList<>(4);
    private final List<Component> upgradeTooltipBuffer = new ArrayList<>(3);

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
        this.titleLabelX = 16;
        this.titleLabelY = 5;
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
    protected abstract void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds);

    @Override
    protected void renderMachineBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        float animSeconds = GCGuiAnimator.getCalmSeconds(this.minecraft != null ? this.minecraft.level : null, delta);
        this.lastAnimSeconds = animSeconds;

        // 1. Brushed titanium aerospace chassis
        GCGuiTheme.drawChassis(graphics, this.leftPos, this.topPos, this.imageWidth, this.imageHeight);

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
            GCGuiTheme.drawInventoryTray(graphics, this.leftPos + invX, this.topPos + invY);
        }

        // 3. Draw standard (non-mounted) slot wells behind hardware layer
        for (Slot slot : this.menu.slots) {
            if (slot.container == this.menu.playerInventory) {
                boolean hovered = mouseIn(mouseX, mouseY, this.leftPos + slot.x - 1, this.topPos + slot.y - 1, 18, 18);
                GCGuiTheme.drawSlotWell(graphics, this.leftPos + slot.x, this.topPos + slot.y, GCGuiTheme.SlotRole.GENERIC, hovered);
            } else if (!this.isSlotMounted(slot)) {
                boolean hovered = mouseIn(mouseX, mouseY, this.leftPos + slot.x - 1, this.topPos + slot.y - 1, 18, 18);
                GCGuiTheme.drawSlotWell(graphics, this.leftPos + slot.x, this.topPos + slot.y, this.getSlotRole(slot), hovered);
            }
        }

        // 4. Machine-specific OLEDs, sprites, pipes, and calm 0.45x animations
        this.renderAerospaceContent(graphics, mouseX, mouseY, delta, animSeconds);

        // 5. Draw hardware-mounted slot bezels ON TOP of hardware sprites so slots sit cleanly embedded
        for (Slot slot : this.menu.slots) {
            if (slot.container != this.menu.playerInventory && this.isSlotMounted(slot)) {
                boolean hovered = mouseIn(mouseX, mouseY, this.leftPos + slot.x - 1, this.topPos + slot.y - 1, 18, 18);
                GCGuiTheme.drawMountedSlotWell(graphics, this.leftPos + slot.x, this.topPos + slot.y, this.getSlotRole(slot), hovered);
            }
        }
    }

    @Override
    protected void drawTitle(@NotNull GuiGraphics graphics) {
        // Header breathing LED at top-left inside dark header bar (local coords)
        GCGuiTheme.drawStatusLed(graphics, 8, 6, this.getStatusLedColor(), this.lastAnimSeconds);
        graphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, GCGuiTheme.TEXT_PRIMARY, false);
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

        GCGuiTheme.drawCapacitor(graphics, x, y, OVERLAY_WIDTH, this.capacitorHeight, this.smoothedEnergyRatio, this.isMachineAlert(), this.isMachineActive(), this.lastAnimSeconds);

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
        }
    }

    private int getUpgradeTabY() {
        int y = this.topPos + SPACING;
        y += (Tab.STATS.isOpen() ? PANEL_HEIGHT : TAB_HEIGHT) + SPACING;
        y += (Tab.SECURITY.isOpen() ? PANEL_HEIGHT : TAB_HEIGHT) + SPACING;
        return y;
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

        // Draw 4 restyled MachineLib side tabs / drawer frames
        for (Tab tab : Tab.values()) {
            boolean open = tab.isOpen();
            int w = open ? PANEL_WIDTH : TAB_WIDTH;
            int h = open ? PANEL_HEIGHT : TAB_HEIGHT;
            int accent = this.getTabAccent(tab);
            ResourceLocation icon = this.getTabIcon(tab);

            if (tab.isLeft()) {
                int x = leftX - w;
                this.drawAerospaceTabShell(graphics, x, leftY, w, h, true, open, accent);
                graphics.blit(icon, open ? x + 6 : x + 6, leftY + 6, 0, 0, 10, 10, 10, 10);
                leftY += h + SPACING;
            } else {
                int x = rightX;
                this.drawAerospaceTabShell(graphics, x, rightY, w, h, false, open, accent);
                graphics.blit(icon, open ? x + 5 : x + 6, rightY + 6, 0, 0, 10, 10, 10, 10);
                rightY += h + SPACING;
            }
        }

        // Draw 5th Side Tab: UPG Aerospace Upgrade PCB Motherboard Drawer on Right Rail
        int upgY = this.getUpgradeTabY();
        if (this.upgradeDrawerOpen) {
            this.drawUpgradePcbDrawer(graphics, rightX, upgY, mouseX, mouseY);
        } else {
            this.drawAerospaceTabShell(graphics, rightX, upgY, TAB_WIDTH, TAB_HEIGHT, false, false, GCGuiTheme.AMBER_HOT);
            graphics.blit(GCGuiSprites.TAB_UPGRADE, rightX + 6, upgY + 6, 0, 0, 10, 10, 10, 10);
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

        graphics.blit(GCGuiSprites.TAB_UPGRADE, x + 5, y + 4, 0, 0, 10, 10, 10, 10);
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

        boolean wasSecurityOpen = Tab.SECURITY.isOpen();
        boolean handled = super.checkConfigurationPanelClick(mouseX, mouseY, button);
        if (Tab.STATS.isOpen() || Tab.SECURITY.isOpen()) {
            this.upgradeDrawerOpen = false;
        }
        return handled || (!wasSecurityOpen && Tab.SECURITY.isOpen());
    }

    @Override
    protected void drawConfigurationPanelTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        super.drawConfigurationPanelTooltips(graphics, mouseX, mouseY);

        int rightX = this.leftPos + this.imageWidth;
        int upgY = this.getUpgradeTabY();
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
        return areas;
    }
}
