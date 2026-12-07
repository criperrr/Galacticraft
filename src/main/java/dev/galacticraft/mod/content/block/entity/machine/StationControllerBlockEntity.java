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

package dev.galacticraft.mod.content.block.entity.machine;

import com.mojang.authlib.GameProfile;
import com.mojang.datafixers.util.Pair;
import dev.galacticraft.api.accessor.SatelliteAccessor;
import dev.galacticraft.api.satellite.SatelliteOwnershipData;
import dev.galacticraft.api.universe.celestialbody.CelestialBody;
import dev.galacticraft.impl.network.s2c.UpdateSatellitePayload;
import dev.galacticraft.impl.universe.celestialbody.type.SatelliteType;
import dev.galacticraft.impl.universe.position.config.SatelliteConfig;
import dev.galacticraft.machinelib.api.block.entity.MachineBlockEntity;
import dev.galacticraft.machinelib.api.filter.ResourceFilters;
import dev.galacticraft.machinelib.api.machine.MachineStatus;
import dev.galacticraft.machinelib.api.machine.MachineStatuses;
import dev.galacticraft.machinelib.api.machine.configuration.IOFace;
import dev.galacticraft.machinelib.api.menu.MachineMenu;
import dev.galacticraft.machinelib.api.storage.MachineEnergyStorage;
import dev.galacticraft.machinelib.api.storage.MachineItemStorage;
import dev.galacticraft.machinelib.api.storage.StorageSpec;
import dev.galacticraft.machinelib.api.storage.slot.ItemResourceSlot;
import dev.galacticraft.machinelib.api.transfer.ResourceFlow;
import dev.galacticraft.machinelib.api.transfer.ResourceType;
import dev.galacticraft.machinelib.api.transfer.TransferType;
import dev.galacticraft.machinelib.api.util.BlockFace;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.Galacticraft;
import dev.galacticraft.mod.content.GCBlockEntityTypes;
import dev.galacticraft.mod.content.block.entity.station.DockingPortBlockEntity;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.network.c2s.StationControllerActionPayload;
import dev.galacticraft.mod.network.s2c.StationControllerSyncPayload;
import dev.galacticraft.mod.screen.StationControllerMenu;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringUtil;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Orbital space station command terminal providing live station-wide telemetry (time in orbit,
 * energy generation/consumption, oxygen production/consumption, docking and pressurization status)
 * plus management of station name, team permissions, and public/private map visibility.
 * Requires active power to view or modify station data.
 */
public class StationControllerBlockEntity extends MachineBlockEntity {
    public static final int CHARGE_SLOT = 0;
    public static final long ENERGY_PER_TICK = 4L;
    private static final int TELEMETRY_CHUNK_RADIUS = 3;
    private static final String NBT_DEFAULT_BATTERY_INIT = "DefaultBatteryInit";

    private static final StorageSpec SPEC = StorageSpec.of(
            MachineItemStorage.spec(
                    ItemResourceSlot.builder(TransferType.TRANSFER)
                            .pos(8, 88)
                            .capacity(1)
                            .filter(ResourceFilters.CAN_EXTRACT_ENERGY)
                            .icon(Pair.of(InventoryMenu.BLOCK_ATLAS, Constant.SlotSprite.ENERGY))
            ),
            MachineEnergyStorage.spec(30_000L, 400L, 0L)
    );

    private boolean defaultBatteryInitialized = false;
    private boolean powered = false;
    private boolean telemetryInitialized = false;

    private boolean isStationDimension = false;
    private boolean stationPublic = false;
    private int orbitSeconds = 0;
    private int energyGenPerTick = 0;
    private int energyUsePerTick = 0;
    private int oxygenGenPerTick = 0;
    private int oxygenUsePerTick = 0;
    private int dockingPortCount = 0;
    private int dockedRocketCount = 0;
    private int sealedSealerCount = 0;
    private int totalSealerCount = 0;

    public StationControllerBlockEntity(BlockPos pos, BlockState state) {
        super(GCBlockEntityTypes.STATION_CONTROLLER, pos, state, SPEC);
        byte energyIn = IOFace.pack(ResourceType.ENERGY, ResourceFlow.INPUT);
        // Only large flat rear/base hull faces accept energy by default (never open top or sculpted sides)
        this.getIOConfig().get(BlockFace.BACK).readTag(net.minecraft.nbt.ByteTag.valueOf(energyIn));
        this.getIOConfig().get(BlockFace.BOTTOM).readTag(net.minecraft.nbt.ByteTag.valueOf(energyIn));
    }

    /**
     * Pre-loads a fully charged {@link GCItems#BATTERY} into the starter station controller once
     * so newly constructed space stations start with an immediately operational command terminal.
     */
    public void ensureDefaultFullBattery() {
        if (this.defaultBatteryInitialized) {
            return;
        }
        this.defaultBatteryInitialized = true;
        ItemResourceSlot slot = this.itemStorage().slot(CHARGE_SLOT);
        if (slot.isEmpty()) {
            ItemStack fullBattery = new ItemStack(GCItems.BATTERY);
            GCItems.BATTERY.setStoredEnergy(fullBattery, GCItems.BATTERY.getEnergyCapacity(fullBattery));
            slot.insert(fullBattery.getItem(), fullBattery.getComponentsPatch(), 1);
        }
        this.chargeFromSlot(CHARGE_SLOT);
        this.setChanged();
    }

    @Override
    protected void tickConstant(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        super.tickConstant(level, pos, state, profiler);
        this.chargeFromSlot(CHARGE_SLOT);
    }

    @Override
    protected @NotNull MachineStatus tick(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        if (!this.energyStorage().canExtract(ENERGY_PER_TICK)) {
            this.powered = false;
            return MachineStatuses.NOT_ENOUGH_ENERGY;
        }
        this.energyStorage().extract(ENERGY_PER_TICK);
        this.powered = true;

        if (!this.telemetryInitialized || ((level.getGameTime() + pos.hashCode()) % 20L) == 0L) {
            this.refreshStationTelemetry(level);
        }
        return MachineStatuses.ACTIVE;
    }

    @Override
    protected void tickDisabled(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        this.powered = false;
        super.tickDisabled(level, pos, state, profiler);
    }

    public void refreshStationTelemetry(@NotNull ServerLevel level) {
        this.telemetryInitialized = true;
        CelestialBody<SatelliteConfig, SatelliteType> satellite = findCurrentSatellite(level);
        this.isStationDimension = satellite != null;

        if (satellite != null) {
            SatelliteConfig cfg = satellite.config();
            this.stationPublic = cfg.getOwnershipData().open();
            long nowTicks = level.getServer().overworld() != null
                    ? level.getServer().overworld().getGameTime()
                    : level.getGameTime();
            long created = cfg.getCreatedGameTime();
            long elapsedTicks = created > 0L ? Math.max(0L, nowTicks - created) : level.getGameTime();
            this.orbitSeconds = (int) Math.min(Integer.MAX_VALUE, elapsedTicks / 20L);
        } else {
            this.stationPublic = false;
            this.orbitSeconds = 0;
        }

        long genEnergy = 0L;
        long useEnergy = 0L;
        long genOxygen = 0L;
        long useOxygen = 0L;
        int ports = 0;
        int docked = 0;
        int sealed = 0;
        int sealers = 0;

        int centerChunkX = this.worldPosition.getX() >> 4;
        int centerChunkZ = this.worldPosition.getZ() >> 4;

        for (int cx = centerChunkX - TELEMETRY_CHUNK_RADIUS; cx <= centerChunkX + TELEMETRY_CHUNK_RADIUS; cx++) {
            for (int cz = centerChunkZ - TELEMETRY_CHUNK_RADIUS; cz <= centerChunkZ + TELEMETRY_CHUNK_RADIUS; cz++) {
                if (!level.hasChunk(cx, cz)) {
                    continue;
                }
                LevelChunk chunk = level.getChunk(cx, cz);
                for (BlockPos bePos : chunk.getBlockEntitiesPos()) {
                    BlockEntity be = chunk.getBlockEntity(bePos, LevelChunk.EntityCreationType.CHECK);
                    if (be == null) {
                        continue;
                    }
                    if (be instanceof AbstractSolarPanelBlockEntity solar) {
                        genEnergy += Math.max(0L, solar.currentEnergyGeneration);
                    } else if (be instanceof GravityNormalizerBlockEntity grav) {
                        if (grav.getEnergyCostInt() > 0 && grav.energyStorage().getAmount() > 0L) {
                            useEnergy += grav.getEnergyCostInt();
                        }
                    } else if (be instanceof OxygenSealerBlockEntity sealer) {
                        sealers++;
                        if (sealer.hasEnergy()) {
                            useEnergy += Galacticraft.CONFIG.oxygenSealerEnergyConsumptionRate();
                        }
                        if (sealer.isSealed()) {
                            sealed++;
                            if (sealer.hasEnergy() && sealer.hasOxygen()) {
                                useOxygen += Galacticraft.CONFIG.oxygenSealerOxygenConsumptionRate();
                            }
                        }
                    } else if (be instanceof OxygenCollectorBlockEntity collector) {
                        if (collector.collectionAmount > 0) {
                            genOxygen += collector.collectionAmount;
                            useEnergy += Galacticraft.CONFIG.oxygenCollectorEnergyConsumptionRate();
                        }
                    } else if (be instanceof StationControllerBlockEntity ctrl) {
                        if (ctrl.isPowered()) {
                            useEnergy += ENERGY_PER_TICK;
                        }
                    } else if (be instanceof DockingPortBlockEntity port) {
                        ports++;
                        if (port.getDockedRocket(level) != null) {
                            docked++;
                        }
                    }
                }
            }
        }

        this.energyGenPerTick = (int) Math.min(Integer.MAX_VALUE, genEnergy);
        this.energyUsePerTick = (int) Math.min(Integer.MAX_VALUE, useEnergy);
        this.oxygenGenPerTick = (int) Math.min(Integer.MAX_VALUE, genOxygen);
        this.oxygenUsePerTick = (int) Math.min(Integer.MAX_VALUE, useOxygen);
        this.dockingPortCount = ports;
        this.dockedRocketCount = docked;
        this.sealedSealerCount = sealed;
        this.totalSealerCount = sealers;
    }

    public @Nullable CelestialBody<SatelliteConfig, SatelliteType> findCurrentSatellite(@NotNull ServerLevel level) {
        MinecraftServer server = level.getServer();
        if (server == null) {
            return null;
        }
        return ((SatelliteAccessor) server).galacticraft$getSatellites().get(level.dimension().location());
    }

    public StationControllerSyncPayload buildSyncPayload(@NotNull ServerLevel level, @NotNull ServerPlayer player) {
        this.refreshStationTelemetry(level);
        CelestialBody<SatelliteConfig, SatelliteType> satellite = findCurrentSatellite(level);
        if (satellite == null) {
            return new StationControllerSyncPayload(this.worldPosition, "", "", false, false, List.of());
        }
        SatelliteConfig cfg = satellite.config();
        SatelliteOwnershipData ownership = cfg.getOwnershipData();
        String stationName = cfg.getCustomName();
        if (stationName == null || stationName.isBlank()) {
            stationName = ownership.username() + "'s Station";
        }
        List<String> trustedNames = new ArrayList<>();
        MinecraftServer server = level.getServer();
        for (UUID uuid : ownership.trusted()) {
            trustedNames.add(resolvePlayerName(server, uuid));
        }
        return new StationControllerSyncPayload(
                this.worldPosition,
                stationName,
                ownership.username(),
                ownership.open(),
                ownership.canManage(player),
                trustedNames
        );
    }

    public void handleAction(@NotNull ServerLevel level, @NotNull ServerPlayer player, byte action, @NotNull String value) {
        if (!this.powered) {
            player.displayClientMessage(
                    Component.translatable("ui.galacticraft.station_controller.no_power").withStyle(ChatFormatting.RED),
                    true
            );
            return;
        }
        if (action == StationControllerActionPayload.ACTION_REQUEST_SYNC) {
            ServerPlayNetworking.send(player, this.buildSyncPayload(level, player));
            return;
        }

        CelestialBody<SatelliteConfig, SatelliteType> satellite = findCurrentSatellite(level);
        if (satellite == null) {
            player.displayClientMessage(
                    Component.translatable("ui.galacticraft.station_controller.not_in_station").withStyle(ChatFormatting.RED),
                    true
            );
            return;
        }

        SatelliteOwnershipData ownership = satellite.config().getOwnershipData();
        if (!ownership.canManage(player)) {
            player.displayClientMessage(
                    Component.translatable("ui.galacticraft.station_controller.no_permission").withStyle(ChatFormatting.RED),
                    true
            );
            return;
        }

        MinecraftServer server = level.getServer();
        boolean changed = false;
        switch (action) {
            case StationControllerActionPayload.ACTION_RENAME -> {
                String sanitized = sanitizeStationName(value);
                if (!sanitized.isEmpty()) {
                    satellite.config().setCustomName(sanitized);
                    changed = true;
                }
            }
            case StationControllerActionPayload.ACTION_TOGGLE_VISIBILITY -> {
                ownership.open(!ownership.open());
                this.stationPublic = ownership.open();
                changed = true;
            }
            case StationControllerActionPayload.ACTION_TRUST_PLAYER -> {
                String targetName = value.trim();
                if (!targetName.isEmpty()) {
                    Optional<UUID> targetUuid = resolvePlayerUuid(server, targetName);
                    if (targetUuid.isEmpty()) {
                        player.displayClientMessage(
                                Component.translatable("ui.galacticraft.station_controller.player_not_found", targetName)
                                        .withStyle(ChatFormatting.RED),
                                true
                        );
                    } else if (!targetUuid.get().equals(ownership.owner())) {
                        ownership.trust(targetUuid.get());
                        changed = true;
                    }
                }
            }
            case StationControllerActionPayload.ACTION_DISTRUST_PLAYER -> {
                String target = value.trim();
                UUID toRemove = null;
                for (UUID uuid : ownership.trusted()) {
                    if (uuid.toString().equalsIgnoreCase(target)
                            || resolvePlayerName(server, uuid).equalsIgnoreCase(target)) {
                        toRemove = uuid;
                        break;
                    }
                }
                if (toRemove != null) {
                    ownership.distrust(toRemove);
                    changed = true;
                }
            }
            case StationControllerActionPayload.ACTION_DESTROY_STATION -> {
                if (StationControllerActionPayload.CONFIRM_DESTROY_TOKEN.equals(value)) {
                    net.minecraft.resources.ResourceLocation satelliteId = satellite.config().getId();
                    player.closeContainer();
                    server.execute(() -> SatelliteType.destroySatellite(server, satelliteId));
                    return;
                }
            }
            default -> {
            }
        }

        if (changed) {
            ((SatelliteAccessor) server).galacticraft$updateSatellite(satellite);
            server.getPlayerList().broadcastAll(
                    ServerPlayNetworking.createS2CPacket(new UpdateSatellitePayload(satellite.config()))
            );
            this.setChanged();
        }
        ServerPlayNetworking.send(player, this.buildSyncPayload(level, player));
    }

    public static @NotNull String sanitizeStationName(@NotNull String raw) {
        StringBuilder sb = new StringBuilder();
        String trimmed = raw.trim();
        for (int i = 0; i < trimmed.length() && sb.length() < 32; i++) {
            char c = trimmed.charAt(i);
            if (StringUtil.isAllowedChatCharacter(c)) {
                sb.append(c);
            }
        }
        return sb.toString().trim();
    }

    private static String resolvePlayerName(MinecraftServer server, UUID uuid) {
        ServerPlayer online = server.getPlayerList().getPlayer(uuid);
        if (online != null) {
            return online.getScoreboardName();
        }
        if (server.getProfileCache() != null) {
            Optional<GameProfile> profile = server.getProfileCache().get(uuid);
            if (profile.isPresent() && profile.get().getName() != null) {
                return profile.get().getName();
            }
        }
        return uuid.toString().substring(0, 8);
    }

    private static Optional<UUID> resolvePlayerUuid(MinecraftServer server, String name) {
        ServerPlayer online = server.getPlayerList().getPlayerByName(name);
        if (online != null) {
            return Optional.of(online.getUUID());
        }
        if (server.getProfileCache() != null) {
            Optional<GameProfile> profile = server.getProfileCache().get(name);
            if (profile.isPresent()) {
                return Optional.of(profile.get().getId());
            }
        }
        try {
            return Optional.of(UUID.fromString(name));
        } catch (IllegalArgumentException ignored) {
            return Optional.empty();
        }
    }

    public boolean isPowered() {
        return this.powered;
    }

    public boolean isStationDimension() {
        return this.isStationDimension;
    }

    public boolean isStationPublic() {
        return this.stationPublic;
    }

    public int getOrbitSeconds() {
        return this.orbitSeconds;
    }

    public int getEnergyGenPerTick() {
        return this.energyGenPerTick;
    }

    public int getEnergyUsePerTick() {
        return this.energyUsePerTick;
    }

    public int getOxygenGenPerTick() {
        return this.oxygenGenPerTick;
    }

    public int getOxygenUsePerTick() {
        return this.oxygenUsePerTick;
    }

    public int getDockingPortCount() {
        return this.dockingPortCount;
    }

    public int getDockedRocketCount() {
        return this.dockedRocketCount;
    }

    public int getSealedSealerCount() {
        return this.sealedSealerCount;
    }

    public int getTotalSealerCount() {
        return this.totalSealerCount;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        tag.putBoolean(NBT_DEFAULT_BATTERY_INIT, this.defaultBatteryInitialized);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        this.defaultBatteryInitialized = tag.getBoolean(NBT_DEFAULT_BATTERY_INIT);
    }

    @Override
    public @Nullable MachineMenu<? extends MachineBlockEntity> createMenu(int syncId, Inventory inv, Player player) {
        if (this.level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer && this.powered) {
            ServerPlayNetworking.send(serverPlayer, this.buildSyncPayload(serverLevel, serverPlayer));
        }
        return new StationControllerMenu(syncId, player, this);
    }
}
