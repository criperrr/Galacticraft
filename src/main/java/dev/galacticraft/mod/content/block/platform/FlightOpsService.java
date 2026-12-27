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

package dev.galacticraft.mod.content.block.platform;

import dev.galacticraft.api.component.DataPadFlightOpsData;
import dev.galacticraft.api.component.GCDataComponents;
import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.disaster.DisasterPhase;
import dev.galacticraft.api.disaster.DisasterQuery;
import dev.galacticraft.api.disaster.DisasterSnapshot;
import dev.galacticraft.api.platform.PlatformUpgradeFamily;
import dev.galacticraft.api.platform.PlatformUpgradeTier;
import dev.galacticraft.mod.content.block.entity.HangarTerminalBlockEntity;
import dev.galacticraft.mod.content.block.entity.LandingPadTerminalBlockEntity;
import dev.galacticraft.mod.content.block.entity.VehiclePadTerminalBlockEntity;
import dev.galacticraft.mod.content.item.AerospaceManualItem;
import dev.galacticraft.mod.content.item.DataPadAntennaItem;
import dev.galacticraft.mod.content.item.GCItems;
import dev.galacticraft.mod.difficulty.DifficultyProfileSavedData;
import dev.galacticraft.mod.disaster.DisasterIntensityCategory;
import dev.galacticraft.mod.disaster.PlanetaryDisasterSavedData;
import dev.galacticraft.mod.network.s2c.FlightOpsSnapshotPayload;
import dev.galacticraft.mod.research.ResearchCatalog;
import dev.galacticraft.mod.research.ResearchManager;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Authoritative server-side service for the Aerospace DataPad OS {@code Flight Ops} app:
 * endgame research unlock verification, Antenna Module slot install/eject, range-enforced
 * telemetry snapshot assembly (64-bit energy &amp; fluids, Cat I–IV disaster forecasting, zero
 * chunk force-loading), and remote rocket launch / abort execution.
 */
public final class FlightOpsService {
    /**
     * Endgame Era 5 research node required in Survival to unlock {@code Flight Ops} remote operations.
     * Creative mode always bypasses this gate for rapid building and QA.
     */
    public static final ResourceLocation REQUIRED_RESEARCH_NODE = ResearchCatalog.QUANTUM_SUPERCOMPUTING_CORES;

    private FlightOpsService() {
    }

    public static boolean isFlightOpsUnlocked(@NotNull ServerPlayer player) {
        if (player.isCreative()) {
            return true;
        }
        return ResearchManager.get(player.server).isUnlocked(REQUIRED_RESEARCH_NODE);
    }

    /**
     * Locates the player's active Aerospace DataPad stack, preferring main hand, then offhand, then inventory.
     */
    public static @NotNull ItemStack findDataPad(@NotNull ServerPlayer player) {
        ItemStack main = player.getMainHandItem();
        if (main.getItem() instanceof AerospaceManualItem) {
            return main;
        }
        ItemStack off = player.getOffhandItem();
        if (off.getItem() instanceof AerospaceManualItem) {
            return off;
        }
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.getItem() instanceof AerospaceManualItem) {
                return st;
            }
        }
        return ItemStack.EMPTY;
    }

    public static boolean installAntenna(@NotNull ServerPlayer player, int invSlot) {
        ItemStack dataPad = findDataPad(player);
        if (dataPad.isEmpty()) {
            return false;
        }
        Inventory inv = player.getInventory();
        if (invSlot < 0 || invSlot >= inv.getContainerSize()) {
            return false;
        }
        ItemStack candidate = inv.getItem(invSlot);
        if (candidate.isEmpty() || !(candidate.getItem() instanceof DataPadAntennaItem antennaItem)) {
            return false;
        }
        DataPadFlightOpsData cur = dataPad.getOrDefault(GCDataComponents.DATAPAD_FLIGHT_OPS, DataPadFlightOpsData.EMPTY);
        int oldTier = cur.antennaTier();
        int newTier = antennaItem.getTierLevel();
        if (oldTier == newTier) {
            return false;
        }

        // Consume 1 antenna module safely and refund any previously installed antenna (no duplication)
        candidate.shrink(1);
        if (oldTier >= DataPadFlightOpsData.ANTENNA_MK1 && oldTier <= DataPadFlightOpsData.ANTENNA_MK3) {
            ItemStack refund = new ItemStack(GCItems.getDataPadAntennaItem(oldTier));
            if (!inv.add(refund)) {
                player.drop(refund, false);
            }
        }
        dataPad.set(GCDataComponents.DATAPAD_FLIGHT_OPS, cur.withAntennaTier(newTier));
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7F, 1.25F);
        return true;
    }

    public static boolean removeAntenna(@NotNull ServerPlayer player) {
        ItemStack dataPad = findDataPad(player);
        if (dataPad.isEmpty()) {
            return false;
        }
        DataPadFlightOpsData cur = dataPad.getOrDefault(GCDataComponents.DATAPAD_FLIGHT_OPS, DataPadFlightOpsData.EMPTY);
        int oldTier = cur.antennaTier();
        if (oldTier < DataPadFlightOpsData.ANTENNA_MK1 || oldTier > DataPadFlightOpsData.ANTENNA_MK3) {
            return false;
        }
        dataPad.set(GCDataComponents.DATAPAD_FLIGHT_OPS, cur.withAntennaTier(DataPadFlightOpsData.ANTENNA_NONE));
        ItemStack refund = new ItemStack(GCItems.getDataPadAntennaItem(oldTier));
        if (!player.getInventory().add(refund)) {
            player.drop(refund, false);
        }
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6F, 0.78F);
        return true;
    }

    public static boolean unpairTerminal(@NotNull ServerPlayer player, @NotNull ResourceLocation dim, @NotNull BlockPos pos) {
        ItemStack dataPad = findDataPad(player);
        if (dataPad.isEmpty()) {
            return false;
        }
        DataPadFlightOpsData cur = dataPad.getOrDefault(GCDataComponents.DATAPAD_FLIGHT_OPS, DataPadFlightOpsData.EMPTY);
        if (!cur.isPaired(dim, pos)) {
            return false;
        }
        dataPad.set(GCDataComponents.DATAPAD_FLIGHT_OPS, cur.withoutPaired(dim, pos));
        return true;
    }

    public static void sendSnapshot(@NotNull ServerPlayer player) {
        ServerPlayNetworking.send(player, buildSnapshot(player));
    }

    public static @NotNull FlightOpsSnapshotPayload buildSnapshot(@NotNull ServerPlayer player) {
        boolean unlocked = isFlightOpsUnlocked(player);
        ItemStack dataPad = findDataPad(player);
        DataPadFlightOpsData data = dataPad.isEmpty()
                ? DataPadFlightOpsData.EMPTY
                : dataPad.getOrDefault(GCDataComponents.DATAPAD_FLIGHT_OPS, DataPadFlightOpsData.EMPTY);

        int antennaTier = data.antennaTier();
        ServerLevel playerLevel = player.serverLevel();
        ResourceLocation playerDim = playerLevel.dimension().location();
        BlockPos playerPos = player.blockPosition();

        int localMaxCat = Math.min(4, antennaTier > 0 ? antennaTier + 1 : 0);
        ForecastInfo localForecast = queryDimensionForecast(playerLevel, localMaxCat);

        List<FlightOpsSnapshotPayload.TerminalTelemetry> entries = new ArrayList<>(data.pairedTerminals().size());
        MinecraftServer server = player.server;

        for (DataPadFlightOpsData.PairedTerminal paired : data.pairedTerminals()) {
            entries.add(buildTerminalTelemetry(server, playerDim, playerPos, antennaTier, unlocked, paired));
        }

        return new FlightOpsSnapshotPayload(
                unlocked,
                antennaTier,
                localForecast.category(),
                localForecast.summary(),
                entries
        );
    }

    private static @NotNull FlightOpsSnapshotPayload.TerminalTelemetry buildTerminalTelemetry(
            @NotNull MinecraftServer server,
            @NotNull ResourceLocation playerDim,
            @NotNull BlockPos playerPos,
            int antennaTier,
            boolean unlocked,
            @NotNull DataPadFlightOpsData.PairedTerminal paired
    ) {
        int distBlocks = playerDim.equals(paired.dimension())
                ? (int) Math.round(Math.sqrt(playerPos.distSqr(paired.pos())))
                : -1;

        ResourceKey<Level> levelKey = ResourceKey.create(Registries.DIMENSION, paired.dimension());
        ServerLevel targetLevel = server.getLevel(levelKey);
        if (targetLevel == null) {
            return offlineEntry(paired, distBlocks, 0, antennaTier, "Dimensão indisponível", 0, "");
        }

        // Never synchronously force-load remote chunks (GC5-002)
        if (!targetLevel.isLoaded(paired.pos())) {
            int maxPossibleLink = antennaTier;
            boolean inRangeCached = unlocked && DataPadFlightOpsData.isWithinRange(
                    maxPossibleLink, playerDim, playerPos, paired.dimension(), paired.pos());
            ForecastInfo dimForecast = inRangeCached ? queryDimensionForecast(targetLevel, Math.min(4, antennaTier + 1)) : ForecastInfo.NONE;
            String status = !unlocked ? "Requer pesquisa Flight Ops"
                    : (antennaTier == 0 ? "Instale Antena no DataPad"
                    : (!inRangeCached ? "Fora de alcance (" + formatRangeNeeded(playerDim, paired.dimension(), distBlocks) + ")"
                    : "Chunk descarregado (standby)"));
            return offlineEntry(paired, distBlocks, 0, 0, status, dimForecast.category(), dimForecast.summary());
        }

        BlockEntity be = targetLevel.getBlockEntity(paired.pos());
        if (be instanceof HangarTerminalBlockEntity hangar) {
            int platTier = tierLevel(hangar.getOperationalUpgradeTier(PlatformUpgradeFamily.TELEMETRY));
            int effTier = DataPadFlightOpsData.effectiveLinkTier(antennaTier, platTier);
            boolean inRange = unlocked && DataPadFlightOpsData.isWithinRange(effTier, playerDim, playerPos, paired.dimension(), paired.pos());
            String name = !hangar.getPadName().isBlank() ? hangar.getPadName() : paired.displayName();
            int freq = hangar.getPadFrequency() > 0 ? hangar.getPadFrequency() : paired.frequency();

            if (!inRange) {
                return outOfRangeEntry(freq, paired.dimension(), paired.pos(), DataPadFlightOpsData.KIND_HANGAR, name,
                        platTier, effTier, distBlocks, unlocked, antennaTier, playerDim);
            }

            boolean formed = hangar.isFormed();
            boolean docked = hangar.isRocketDocked();
            boolean launching = hangar.isLaunchSequenceActive();
            int fuelPct = Math.round(hangar.getRocketFuelPercent());
            var ndt = hangar.computeNdtWeibullReport();
            int integrity = ndt.available() ? Math.round((float) ndt.lowestIntegrityPercent()) : 100;
            boolean canLaunch = formed && docked && !launching
                    && !hangar.isHorizontalAssemblyPad()
                    && !hangar.hasBlockingUpgradeConstruction();

            String status;
            if (!formed) {
                status = "Plataforma não formada";
            } else if (launching) {
                status = String.format(Locale.ROOT, "Contagem T-%.1fs", hangar.getLaunchCountdownTicks() / 20.0F);
            } else if (hangar.hasBlockingUpgradeConstruction()) {
                status = "Obra de upgrade bloqueando T-0";
            } else if (hangar.isHorizontalAssemblyPad()) {
                status = "Hangar Horizontal (transporte via TEL)";
            } else if (!docked) {
                status = "Sem foguete montado";
            } else {
                status = "Pronto p/ disparo remoto";
            }

            int maxForecastCat = Math.min(4, Math.max(PlatformUpgradeBonuses.maxForecastDisasterCategory(
                    hangar.getOperationalUpgradeTier(PlatformUpgradeFamily.TELEMETRY)), effTier));
            ForecastInfo fc = !hangar.getTelemetryForecastSummary().isEmpty()
                    ? new ForecastInfo(hangar.getTelemetryForecastCategory(), hangar.getTelemetryForecastSummary())
                    : queryDimensionForecast(targetLevel, maxForecastCat);

            return new FlightOpsSnapshotPayload.TerminalTelemetry(
                    freq, paired.dimension(), paired.pos(), DataPadFlightOpsData.KIND_HANGAR, name,
                    formed, true, platTier, effTier, distBlocks,
                    hangar.getPlatformEnergy(), hangar.getPlatformEnergyCapacity(),
                    fuelPct, integrity,
                    hangar.getWaterDelugeDroplets(), hangar.getWaterDelugeCapacityDroplets(),
                    docked, launching, hangar.getLaunchCountdownTicks(),
                    canLaunch, status, fc.category(), fc.summary()
            );
        }

        if (be instanceof LandingPadTerminalBlockEntity landing) {
            int platTier = tierLevel(landing.getOperationalUpgradeTier(PlatformUpgradeFamily.TELEMETRY));
            int effTier = DataPadFlightOpsData.effectiveLinkTier(antennaTier, platTier);
            boolean inRange = unlocked && DataPadFlightOpsData.isWithinRange(effTier, playerDim, playerPos, paired.dimension(), paired.pos());
            String name = !landing.getPadName().isBlank() ? landing.getPadName() : paired.displayName();
            int freq = landing.getPadFrequency() > 0 ? landing.getPadFrequency() : paired.frequency();

            if (!inRange) {
                return outOfRangeEntry(freq, paired.dimension(), paired.pos(), DataPadFlightOpsData.KIND_LANDING, name,
                        platTier, effTier, distBlocks, unlocked, antennaTier, playerDim);
            }

            boolean formed = landing.isPadFormed();
            boolean docked = landing.isRocketDocked();
            boolean launching = landing.isLaunchSequenceActive();
            int fuelPct = Math.round(landing.getRocketFuelPercent());
            boolean canLaunch = formed && docked && !launching && !landing.hasBlockingUpgradeConstruction();

            String status;
            if (!formed) {
                status = "Landing Pad não formado";
            } else if (launching) {
                status = String.format(Locale.ROOT, "Contagem T-%.1fs", landing.getLaunchCountdownTicks() / 20.0F);
            } else if (landing.hasBlockingUpgradeConstruction()) {
                status = "Obra de upgrade bloqueando T-0";
            } else if (!docked) {
                status = "Aguardando foguete no pad";
            } else {
                status = "Pronto p/ disparo remoto";
            }

            int maxForecastCat = Math.min(4, Math.max(PlatformUpgradeBonuses.maxForecastDisasterCategory(
                    landing.getOperationalUpgradeTier(PlatformUpgradeFamily.TELEMETRY)), effTier));
            ForecastInfo fc = !landing.getTelemetryForecastSummary().isEmpty()
                    ? new ForecastInfo(landing.getTelemetryForecastCategory(), landing.getTelemetryForecastSummary())
                    : queryDimensionForecast(targetLevel, maxForecastCat);

            return new FlightOpsSnapshotPayload.TerminalTelemetry(
                    freq, paired.dimension(), paired.pos(), DataPadFlightOpsData.KIND_LANDING, name,
                    formed, true, platTier, effTier, distBlocks,
                    landing.getRocketEnergy(), 0L,
                    fuelPct, 100,
                    0L, 0L,
                    docked, launching, landing.getLaunchCountdownTicks(),
                    canLaunch, status, fc.category(), fc.summary()
            );
        }

        if (be instanceof VehiclePadTerminalBlockEntity vehiclePad) {
            int platTier = vehiclePad.getTelemetryTierForFlightOps();
            int effTier = DataPadFlightOpsData.effectiveLinkTier(antennaTier, platTier);
            boolean inRange = unlocked && DataPadFlightOpsData.isWithinRange(effTier, playerDim, playerPos, paired.dimension(), paired.pos());
            String name = !vehiclePad.getPadName().isBlank() ? vehiclePad.getPadName() : paired.displayName();
            int freq = vehiclePad.getPadFrequency();

            if (!inRange) {
                return outOfRangeEntry(freq, paired.dimension(), paired.pos(), DataPadFlightOpsData.KIND_VEHICLE, name,
                        platTier, effTier, distBlocks, unlocked, antennaTier, playerDim);
            }

            boolean formed = vehiclePad.isPadFormed();
            boolean docked = vehiclePad.isVehicleDocked();
            int batPct = vehiclePad.getDockedVehicleEnergyCap() > 0L
                    ? Math.round((float) vehiclePad.getDockedVehicleEnergy() * 100.0F / (float) vehiclePad.getDockedVehicleEnergyCap())
                    : 0;
            int integrity = Math.round(vehiclePad.getDockedVehicleMinIntegrity());
            String status;
            if (!formed) {
                status = "Vehicle Pad não formado";
            } else if (docked) {
                String mode = vehiclePad.isRepairingActive() ? "Reparando"
                        : (vehiclePad.isChargingActive() ? "Carregando"
                        : (vehiclePad.isUnloadingActive() ? "Descarregando" : "Estacionado"));
                status = vehiclePad.getDockedVehicleName() + " · " + mode;
            } else {
                status = "Pad livre (" + vehiclePad.countCargoBufferItems() + " itens carga)";
            }

            ForecastInfo fc = queryDimensionForecast(targetLevel, Math.min(3, effTier));
            return new FlightOpsSnapshotPayload.TerminalTelemetry(
                    freq, paired.dimension(), paired.pos(), DataPadFlightOpsData.KIND_VEHICLE, name,
                    formed, true, platTier, effTier, distBlocks,
                    vehiclePad.getEnergyBufferGj(), vehiclePad.getEnergyCapacityGj(),
                    batPct, integrity,
                    0L, 0L,
                    docked, false, 0,
                    false, status, fc.category(), fc.summary()
            );
        }

        return offlineEntry(paired, distBlocks, 0, 0, "Terminal removido/inexistente", 0, "");
    }

    public static boolean triggerRemoteLaunch(@NotNull ServerPlayer player, @NotNull ResourceLocation dim, @NotNull BlockPos pos) {
        if (!isFlightOpsUnlocked(player)) {
            player.displayClientMessage(Component.translatable("message.galacticraft.flight_ops.locked").withStyle(ChatFormatting.RED), true);
            return false;
        }
        ItemStack dataPad = findDataPad(player);
        if (dataPad.isEmpty()) {
            return false;
        }
        DataPadFlightOpsData data = dataPad.getOrDefault(GCDataComponents.DATAPAD_FLIGHT_OPS, DataPadFlightOpsData.EMPTY);
        if (!data.isPaired(dim, pos)) {
            return false;
        }

        ServerLevel targetLevel = player.server.getLevel(ResourceKey.create(Registries.DIMENSION, dim));
        if (targetLevel == null || !targetLevel.isLoaded(pos)) {
            player.displayClientMessage(Component.translatable("message.galacticraft.flight_ops.chunk_unloaded").withStyle(ChatFormatting.YELLOW), true);
            return false;
        }

        ResourceLocation playerDim = player.serverLevel().dimension().location();
        BlockPos playerPos = player.blockPosition();
        BlockEntity be = targetLevel.getBlockEntity(pos);

        if (be instanceof HangarTerminalBlockEntity hangar) {
            int effTier = DataPadFlightOpsData.effectiveLinkTier(data.antennaTier(),
                    tierLevel(hangar.getOperationalUpgradeTier(PlatformUpgradeFamily.TELEMETRY)));
            if (!DataPadFlightOpsData.isWithinRange(effTier, playerDim, playerPos, dim, pos)) {
                player.displayClientMessage(Component.translatable("message.galacticraft.flight_ops.out_of_range").withStyle(ChatFormatting.RED), true);
                return false;
            }
            if (hangar.isHorizontalAssemblyPad() && !player.isCreative()) {
                player.displayClientMessage(Component.translatable("message.galacticraft.flight_ops.horizontal_blocked").withStyle(ChatFormatting.YELLOW), true);
                return false;
            }
            return hangar.startLaunchSequence(player);
        }

        if (be instanceof LandingPadTerminalBlockEntity landing) {
            int effTier = DataPadFlightOpsData.effectiveLinkTier(data.antennaTier(),
                    tierLevel(landing.getOperationalUpgradeTier(PlatformUpgradeFamily.TELEMETRY)));
            if (!DataPadFlightOpsData.isWithinRange(effTier, playerDim, playerPos, dim, pos)) {
                player.displayClientMessage(Component.translatable("message.galacticraft.flight_ops.out_of_range").withStyle(ChatFormatting.RED), true);
                return false;
            }
            return landing.startManualLaunchSequence(player);
        }
        return false;
    }

    public static boolean triggerRemoteAbort(@NotNull ServerPlayer player, @NotNull ResourceLocation dim, @NotNull BlockPos pos) {
        if (!isFlightOpsUnlocked(player)) {
            return false;
        }
        ItemStack dataPad = findDataPad(player);
        if (dataPad.isEmpty()) {
            return false;
        }
        DataPadFlightOpsData data = dataPad.getOrDefault(GCDataComponents.DATAPAD_FLIGHT_OPS, DataPadFlightOpsData.EMPTY);
        if (!data.isPaired(dim, pos)) {
            return false;
        }
        ServerLevel targetLevel = player.server.getLevel(ResourceKey.create(Registries.DIMENSION, dim));
        if (targetLevel == null || !targetLevel.isLoaded(pos)) {
            return false;
        }
        ResourceLocation playerDim = player.serverLevel().dimension().location();
        BlockPos playerPos = player.blockPosition();
        BlockEntity be = targetLevel.getBlockEntity(pos);

        if (be instanceof HangarTerminalBlockEntity hangar) {
            int effTier = DataPadFlightOpsData.effectiveLinkTier(data.antennaTier(),
                    tierLevel(hangar.getOperationalUpgradeTier(PlatformUpgradeFamily.TELEMETRY)));
            if (!DataPadFlightOpsData.isWithinRange(effTier, playerDim, playerPos, dim, pos)) {
                return false;
            }
            hangar.abortLaunchSequence("Abortado via Flight Ops");
            return true;
        }
        if (be instanceof LandingPadTerminalBlockEntity landing) {
            int effTier = DataPadFlightOpsData.effectiveLinkTier(data.antennaTier(),
                    tierLevel(landing.getOperationalUpgradeTier(PlatformUpgradeFamily.TELEMETRY)));
            if (!DataPadFlightOpsData.isWithinRange(effTier, playerDim, playerPos, dim, pos)) {
                return false;
            }
            return landing.abortLaunchSequence("Abortado via Flight Ops");
        }
        return false;
    }

    private record ForecastInfo(int category, @NotNull String summary) {
        static final ForecastInfo NONE = new ForecastInfo(0, "");
    }

    private static @NotNull ForecastInfo queryDimensionForecast(@NotNull ServerLevel level, int maxCat) {
        if (maxCat <= 0) {
            return ForecastInfo.NONE;
        }
        GCModDifficulty diff = DifficultyProfileSavedData.get(level).getDifficulty();
        boolean hideRawCountdown = diff == GCModDifficulty.HARDCORE;
        Optional<DisasterSnapshot> snapOpt = DisasterQuery.active(level).or(() -> DisasterQuery.forecast(level));
        if (snapOpt.isEmpty()) {
            return new ForecastInfo(0, "Clima Limpo (Cat I-" + maxCat + ")");
        }
        DisasterSnapshot snap = snapOpt.get();
        int cat = 1;
        for (var inst : PlanetaryDisasterSavedData.get(level).getInstances()) {
            if (inst.disasterId.equals(snap.disasterId())) {
                cat = DisasterIntensityCategory.fromScale(inst.intensityScale).tier();
                break;
            }
        }
        if (cat > maxCat) {
            return new ForecastInfo(cat, "Alerta > Cat " + maxCat);
        }
        String phase = snap.phase() == DisasterPhase.ACTIVE ? "ATIVO" : "PREV";
        String name = snap.disasterId().getPath().replace('_', ' ');
        if (hideRawCountdown) {
            return new ForecastInfo(cat, String.format(Locale.ROOT, "CAT %d · %s (%s)", cat, name, phase));
        }
        int remSec = Math.max(0, snap.ticksRemaining() / 20);
        return new ForecastInfo(cat, String.format(Locale.ROOT, "CAT %d · %s (%s %ds)", cat, name, phase, remSec));
    }

    private static FlightOpsSnapshotPayload.TerminalTelemetry offlineEntry(
            DataPadFlightOpsData.PairedTerminal paired, int dist, int platTier, int effTier,
            String status, int fcCat, String fcSummary
    ) {
        return new FlightOpsSnapshotPayload.TerminalTelemetry(
                paired.frequency(), paired.dimension(), paired.pos(), paired.kind(), paired.displayName(),
                false, false, platTier, effTier, dist,
                0L, 0L, 0, 100, 0L, 0L,
                false, false, 0, false, status, fcCat, fcSummary
        );
    }

    private static FlightOpsSnapshotPayload.TerminalTelemetry outOfRangeEntry(
            int freq, ResourceLocation dim, BlockPos pos, String kind, String name,
            int platTier, int effTier, int dist, boolean unlocked, int antennaTier, ResourceLocation playerDim
    ) {
        String reason;
        if (!unlocked) {
            reason = "Bloqueado (pesquisa Era 5)";
        } else if (antennaTier <= 0) {
            reason = "Sem Antena no DataPad";
        } else if (platTier <= 0) {
            reason = "Plataforma sem Telemetria Mk I+";
        } else {
            reason = "Fora de alcance · req. " + formatRangeNeeded(playerDim, dim, dist);
        }
        return new FlightOpsSnapshotPayload.TerminalTelemetry(
                freq, dim, pos, kind, name,
                true, false, platTier, effTier, dist,
                0L, 0L, 0, 100, 0L, 0L,
                false, false, 0, false, reason, 0, ""
        );
    }

    private static String formatRangeNeeded(ResourceLocation playerDim, ResourceLocation targetDim, int distBlocks) {
        if (!playerDim.equals(targetDim)) {
            return "Mk III";
        }
        return distBlocks > 512 ? "Mk II" : "Mk I";
    }

    private static int tierLevel(@Nullable PlatformUpgradeTier tier) {
        return tier != null ? tier.level() : 0;
    }
}
