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

package dev.galacticraft.mod.content.rocket.launch;

import dev.galacticraft.api.registry.AddonRegistries;
import dev.galacticraft.api.rocket.RocketPrefabs;
import dev.galacticraft.api.rocket.assembly.RocketAssemblyGraph;
import dev.galacticraft.api.universe.celestialbody.CelestialBody;
import dev.galacticraft.api.universe.celestialbody.landable.Landable;
import dev.galacticraft.mod.config.GCConfigUtil;
import dev.galacticraft.mod.content.GCEntityTypes;
import dev.galacticraft.mod.content.entity.vehicle.ModularRocketFlightEntity;
import dev.galacticraft.mod.content.rocket.cargo.SpatialRocketCargoHelper;
import dev.galacticraft.mod.network.s2c.OpenUnmannedCelestialScreenPayload;
import dev.galacticraft.mod.network.s2c.SyncActiveUnmannedRocketsPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Persists unmanned {@link ModularRocketFlightEntity} vehicles parked in stationary orbit so they
 * NEVER auto-descend when the remote operator exits control or closes the celestial selection map.
 * Orbiting rockets remain safely in orbit, appear in the Hangar Terminal {@code Remoto} tab with
 * phase {@link #ORBIT_PHASE_ORDINAL}, and can be dispatched at any time to any celestial body
 * (without ever teleporting the player).
 */
public final class UnmannedOrbitalDispatchManager {
    /**
     * Synthetic phase ordinal sent to the Hangar Terminal {@code Remoto} tab for rockets parked in orbit.
     */
    public static final int ORBIT_PHASE_ORDINAL = 6;

    private static final String DATA_NAME = "galacticraft_orbiting_unmanned_rockets";
    private static final Map<UUID, Integer> ACTIVE_OPERATOR_SELECTION = new ConcurrentHashMap<>();

    private UnmannedOrbitalDispatchManager() {
    }

    public record OrbitingUnmannedRocket(
            int orbitId,
            @Nullable UUID ownerUuid,
            String label,
            ResourceKey<Level> originDimension,
            double originX,
            double originZ,
            Direction padFacing,
            @Nullable BlockPos originTerminalPos,
            RocketAssemblyGraph graph,
            long energyGj,
            long oxygenDroplets,
            float fuelPercent,
            NonNullList<ItemStack> cargoStacks
    ) {
        public int cargoTotalSlots() {
            return SpatialRocketCargoHelper.computeCargoSlots(this.graph);
        }

        public int cargoOccupiedCells() {
            SimpleContainer tmp = new SimpleContainer(SpatialRocketCargoHelper.MAX_SLOTS);
            for (int i = 0; i < Math.min(tmp.getContainerSize(), this.cargoStacks.size()); i++) {
                tmp.setItem(i, this.cargoStacks.get(i));
            }
            return SpatialRocketCargoHelper.countOccupiedCells(tmp, this.cargoTotalSlots());
        }
    }

    private static OrbitStorage storage(@NotNull MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        return overworld.getDataStorage().computeIfAbsent(OrbitStorage.FACTORY, DATA_NAME);
    }

    /**
     * Parks an unmanned rocket in stationary orbit, preserving its assembly graph, fuel, energy,
     * oxygen, and full cargo inventory. Never triggers automatic descent.
     */
    public static int holdInOrbit(
            @NotNull ServerLevel level,
            @Nullable ServerPlayer operator,
            @NotNull ModularRocketFlightEntity rocket
    ) {
        MinecraftServer server = level.getServer();
        OrbitStorage data = storage(server);
        int orbitId = data.allocateOrbitId();
        OrbitingUnmannedRocket entry = new OrbitingUnmannedRocket(
                orbitId,
                operator != null ? operator.getUUID() : rocket.getRemoteOperatorUuid(),
                rocket.getUnmannedLabel(),
                rocket.level().dimension(),
                rocket.getX(),
                rocket.getZ(),
                rocket.getPadFacing(),
                rocket.getOriginTerminalPos(),
                rocket.getAssemblyGraph(),
                rocket.getStoredEnergyGj(),
                rocket.getStoredOxygenDroplets(),
                rocket.getTotalFuelPercent(),
                rocket.copyCargoStacks()
        );
        data.put(entry);
        if (operator != null) {
            ACTIVE_OPERATOR_SELECTION.put(operator.getUUID(), orbitId);
        }
        rocket.getCargoInventory().clearContent();
        rocket.discard();
        return orbitId;
    }

    public static boolean hasOrbitingRocket(@NotNull MinecraftServer server, int orbitId) {
        return storage(server).get(orbitId) != null;
    }

    public static boolean hasActiveSelection(@NotNull UUID operatorUuid) {
        return ACTIVE_OPERATOR_SELECTION.containsKey(operatorUuid);
    }

    public static int countOrbitingRockets(@NotNull MinecraftServer server) {
        return storage(server).all().size();
    }

    /**
     * Lists all unmanned rockets currently parked in stationary orbit for display inside the
     * Hangar Terminal {@code Remoto} tab.
     */
    public static @NotNull List<SyncActiveUnmannedRocketsPayload.Entry> listOrbitingEntries(@NotNull ServerLevel level) {
        OrbitStorage data = storage(level.getServer());
        List<SyncActiveUnmannedRocketsPayload.Entry> out = new ArrayList<>();
        for (OrbitingUnmannedRocket rocket : data.all()) {
            out.add(new SyncActiveUnmannedRocketsPayload.Entry(
                    rocket.orbitId(),
                    rocket.label(),
                    ORBIT_PHASE_ORDINAL,
                    rocket.originX(),
                    1200.0,
                    rocket.originZ(),
                    rocket.fuelPercent(),
                    rocket.cargoOccupiedCells(),
                    rocket.cargoTotalSlots(),
                    true
            ));
        }
        return out;
    }

    /**
     * Searches orbiting unmanned rockets owned by {@code ownerUuid} (or active operator selection)
     * and consumes one unit of {@code item} from their spatial cargo bay if present.
     */
    public static boolean consumeCargoItemForOwner(@NotNull MinecraftServer server, @NotNull UUID ownerUuid, @NotNull net.minecraft.world.item.Item item) {
        OrbitStorage data = storage(server);
        Integer selectedId = ACTIVE_OPERATOR_SELECTION.get(ownerUuid);
        if (selectedId != null) {
            OrbitingUnmannedRocket selected = data.get(selectedId);
            if (selected != null && consumeFromStacks(selected.cargoStacks(), item)) {
                data.setDirty();
                return true;
            }
        }
        for (OrbitingUnmannedRocket rocket : data.all()) {
            if ((rocket.ownerUuid() == null || rocket.ownerUuid().equals(ownerUuid))
                    && consumeFromStacks(rocket.cargoStacks(), item)) {
                data.setDirty();
                return true;
            }
        }
        return false;
    }

    private static boolean consumeFromStacks(NonNullList<ItemStack> stacks, net.minecraft.world.item.Item item) {
        for (int i = 0; i < stacks.size(); i++) {
            ItemStack stack = stacks.get(i);
            if (!stack.isEmpty() && stack.is(item)) {
                stack.shrink(1);
                if (stack.isEmpty()) {
                    stacks.set(i, ItemStack.EMPTY);
                }
                return true;
            }
        }
        return false;
    }

    public static void refundCargoItemForOwner(@NotNull MinecraftServer server, @NotNull UUID ownerUuid, @NotNull net.minecraft.world.item.Item item) {
        OrbitStorage data = storage(server);
        Integer selectedId = ACTIVE_OPERATOR_SELECTION.get(ownerUuid);
        if (selectedId != null) {
            OrbitingUnmannedRocket selected = data.get(selectedId);
            if (selected != null && refundToStacks(selected.cargoStacks(), item)) {
                data.setDirty();
                return;
            }
        }
        for (OrbitingUnmannedRocket rocket : data.all()) {
            if ((rocket.ownerUuid() == null || rocket.ownerUuid().equals(ownerUuid))
                    && refundToStacks(rocket.cargoStacks(), item)) {
                data.setDirty();
                return;
            }
        }
    }

    private static boolean refundToStacks(NonNullList<ItemStack> stacks, net.minecraft.world.item.Item item) {
        for (int i = 0; i < stacks.size(); i++) {
            ItemStack stack = stacks.get(i);
            if (!stack.isEmpty() && stack.is(item) && stack.getCount() < stack.getMaxStackSize()) {
                stack.grow(1);
                return true;
            }
        }
        for (int i = 0; i < stacks.size(); i++) {
            if (stacks.get(i).isEmpty()) {
                stacks.set(i, new ItemStack(item));
                return true;
            }
        }
        return false;
    }

    private static boolean canOperate(@NotNull ServerPlayer operator, @NotNull OrbitingUnmannedRocket entry) {
        return entry.ownerUuid() == null
                || entry.ownerUuid().equals(operator.getUUID())
                || operator.hasPermissions(2);
    }

    /**
     * Re-opens the unmanned orbital dispatch map for an already-orbiting rocket selected from the
     * Hangar Terminal {@code Remoto} tab.
     */
    public static boolean openOrbitalDispatchFor(@NotNull ServerPlayer operator, int orbitId) {
        MinecraftServer server = operator.getServer();
        if (server == null) {
            return false;
        }
        OrbitingUnmannedRocket entry = storage(server).get(orbitId);
        if (entry == null) {
            operator.displayClientMessage(
                    Component.literal("[ÓRBITA] Foguete orbital não encontrado ou já despachado.").withStyle(ChatFormatting.RED),
                    true
            );
            return false;
        }
        if (!canOperate(operator, entry)) {
            return false;
        }
        ACTIVE_OPERATOR_SELECTION.put(operator.getUUID(), orbitId);
        ServerLevel originLevel = server.getLevel(entry.originDimension());
        var celestialBody = originLevel != null
                ? originLevel.galacticraft$getCelestialBody()
                : operator.serverLevel().galacticraft$getCelestialBody();
        ServerPlayNetworking.send(operator, new OpenUnmannedCelestialScreenPayload(
                RocketPrefabs.TIER_1,
                celestialBody,
                GCConfigUtil.disabledCelestialScreenDestinations(server)
        ));
        return true;
    }

    /**
     * Handles the operator's orbital selection choice:
     * <ul>
     *   <li>If {@code destinationBodyId} is empty (operator pressed {@code ESC}): keeps the rocket
     *       safely parked in stationary orbit without descending.</li>
     *   <li>If {@code destinationBodyId} is present: dispatches ONLY the rocket to that celestial body
     *       in autonomous descent without teleporting the operator.</li>
     * </ul>
     */
    public static boolean dispatch(
            @NotNull MinecraftServer server,
            @NotNull ServerPlayer operator,
            @NotNull Optional<ResourceLocation> destinationBodyId
    ) {
        Integer orbitId = ACTIVE_OPERATOR_SELECTION.remove(operator.getUUID());
        if (orbitId == null) {
            return false;
        }
        OrbitStorage data = storage(server);
        OrbitingUnmannedRocket flight = data.get(orbitId);
        if (flight == null || !canOperate(operator, flight)) {
            return false;
        }

        if (destinationBodyId.isEmpty()) {
            // Keep parked safely in orbit — never auto-descend when closing the screen!
            operator.displayClientMessage(
                    Component.literal("[ÓRBITA] Foguete mantido em órbita estacionária — acesse a aba 'Remoto' no Terminal do Hangar para despachá-lo quando quiser.")
                            .withStyle(ChatFormatting.AQUA),
                    false
            );
            return true;
        }

        ResourceLocation bodyId = destinationBodyId.get();
        if (GCConfigUtil.disabledCelestialScreenDestinations(server).contains(bodyId)) {
            operator.displayClientMessage(
                    Component.literal("[ÓRBITA] Destino desabilitado — foguete mantido em órbita.").withStyle(ChatFormatting.RED),
                    false
            );
            return false;
        }

        Registry<CelestialBody<?, ?>> bodies = server.registryAccess().registryOrThrow(AddonRegistries.CELESTIAL_BODY);
        CelestialBody<?, ?> body = bodies.get(bodyId);
        if (body == null) {
            body = ((dev.galacticraft.api.accessor.SatelliteAccessor) server).galacticraft$getSatellites().get(bodyId);
        }
        if (body == null || !(body.type() instanceof Landable landable)) {
            operator.displayClientMessage(
                    Component.literal("[ÓRBITA] Corpo celeste inválido para pouso — foguete mantido em órbita.").withStyle(ChatFormatting.RED),
                    false
            );
            return false;
        }

        ResourceKey<Level> destKey = landable.world(body.config());
        ServerLevel destLevel = server.getLevel(destKey);
        if (destLevel == null || GCConfigUtil.isDimensionDisabled(server, destKey)) {
            operator.displayClientMessage(
                    Component.literal("[ÓRBITA] Dimensão de destino indisponível — foguete mantido em órbita.").withStyle(ChatFormatting.RED),
                    false
            );
            return false;
        }

        ModularRocketFlightEntity spawned = spawnDescendingRocket(destLevel, flight);
        if (spawned == null) {
            return false;
        }
        data.remove(orbitId);

        operator.displayClientMessage(
                Component.literal(String.format(
                        "[MISSÃO REMOTA] Foguete não-tripulado enviado para %s (pouso autônomo em X=%d, Z=%d) — você permaneceu na base!",
                        body.name().getString(),
                        (int) Math.floor(spawned.getX()),
                        (int) Math.floor(spawned.getZ())
                )).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
                false
        );
        return true;
    }

    private static @Nullable ModularRocketFlightEntity spawnDescendingRocket(
            @Nullable ServerLevel targetLevel,
            @NotNull OrbitingUnmannedRocket flight
    ) {
        if (targetLevel == null) {
            return null;
        }
        int bx = (int) Math.floor(flight.originX());
        int bz = (int) Math.floor(flight.originZ());
        // Force load target chunk so heightmap & spawn succeed cleanly
        targetLevel.getChunk(bx >> 4, bz >> 4);
        int surfaceY = targetLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
        if (surfaceY <= targetLevel.getMinBuildHeight() + 2) {
            surfaceY = 72;
        }
        double spawnY = Math.min(targetLevel.getMaxBuildHeight() - 16.0, surfaceY + 95.0);

        ModularRocketFlightEntity rocket = new ModularRocketFlightEntity(GCEntityTypes.MODULAR_ROCKET_FLIGHT, targetLevel);
        rocket.setPos(bx + 0.5, spawnY, bz + 0.5);
        rocket.initializeFlightState(
                flight.graph(),
                flight.energyGj(),
                flight.oxygenDroplets(),
                flight.padFacing(),
                flight.originDimension().equals(targetLevel.dimension()) ? flight.originTerminalPos() : null,
                surfaceY,
                ModularRocketFlightEntity.FlightPhase.RETRO_DESCENT,
                List.of(),
                Map.of()
        );
        rocket.loadCargoStacks(flight.cargoStacks());
        rocket.prepareAutonomousSafeDescent();
        if (!targetLevel.addFreshEntity(rocket)) {
            return null;
        }
        return rocket;
    }

    private static final class OrbitStorage extends SavedData {
        static final Factory<OrbitStorage> FACTORY = new Factory<>(OrbitStorage::new, OrbitStorage::load, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

        private int nextOrbitId = -1;
        private final Map<Integer, OrbitingUnmannedRocket> rockets = new LinkedHashMap<>();

        int allocateOrbitId() {
            int id = this.nextOrbitId--;
            if (id >= 0) {
                id = -1;
                this.nextOrbitId = -2;
            }
            while (this.rockets.containsKey(id)) {
                id = this.nextOrbitId--;
            }
            this.setDirty();
            return id;
        }

        void put(@NotNull OrbitingUnmannedRocket rocket) {
            this.rockets.put(rocket.orbitId(), rocket);
            this.setDirty();
        }

        @Nullable
        OrbitingUnmannedRocket get(int orbitId) {
            return this.rockets.get(orbitId);
        }

        void remove(int orbitId) {
            if (this.rockets.remove(orbitId) != null) {
                this.setDirty();
            }
        }

        List<OrbitingUnmannedRocket> all() {
            return List.copyOf(this.rockets.values());
        }

        @Override
        public @NotNull CompoundTag save(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
            tag.putInt("NextOrbitId", this.nextOrbitId);
            ListTag list = new ListTag();
            for (OrbitingUnmannedRocket r : this.rockets.values()) {
                CompoundTag rt = new CompoundTag();
                rt.putInt("OrbitId", r.orbitId());
                if (r.ownerUuid() != null) {
                    rt.putUUID("Owner", r.ownerUuid());
                }
                rt.putString("Label", r.label());
                rt.putString("OriginDim", r.originDimension().location().toString());
                rt.putDouble("OriginX", r.originX());
                rt.putDouble("OriginZ", r.originZ());
                rt.putString("PadFacing", r.padFacing().getSerializedName());
                if (r.originTerminalPos() != null) {
                    rt.putLong("OriginTerminalPos", r.originTerminalPos().asLong());
                }
                RocketAssemblyGraph.CODEC.encodeStart(NbtOps.INSTANCE, r.graph())
                        .result()
                        .ifPresent(encoded -> rt.put("AssemblyGraph", encoded));
                rt.putLong("EnergyGj", r.energyGj());
                rt.putLong("Oxygen", r.oxygenDroplets());
                rt.putFloat("FuelPercent", r.fuelPercent());
                CompoundTag cargoTag = new CompoundTag();
                ContainerHelper.saveAllItems(cargoTag, r.cargoStacks(), registries);
                rt.put("Cargo", cargoTag);
                list.add(rt);
            }
            tag.put("OrbitingRockets", list);
            return tag;
        }

        private static OrbitStorage load(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
            OrbitStorage data = new OrbitStorage();
            data.nextOrbitId = tag.contains("NextOrbitId") ? Math.min(-1, tag.getInt("NextOrbitId")) : -1;
            if (tag.contains("OrbitingRockets", Tag.TAG_LIST)) {
                ListTag list = tag.getList("OrbitingRockets", Tag.TAG_COMPOUND);
                for (int i = 0; i < list.size(); i++) {
                    CompoundTag rt = list.getCompound(i);
                    RocketAssemblyGraph graph = rt.contains("AssemblyGraph")
                            ? RocketAssemblyGraph.CODEC.parse(NbtOps.INSTANCE, rt.get("AssemblyGraph")).result().orElse(RocketAssemblyGraph.EMPTY)
                            : RocketAssemblyGraph.EMPTY;
                    if (graph.isEmpty()) {
                        continue;
                    }
                    int orbitId = rt.getInt("OrbitId");
                    if (orbitId >= 0) {
                        orbitId = data.allocateOrbitId();
                    }
                    UUID owner = rt.hasUUID("Owner") ? rt.getUUID("Owner") : null;
                    String label = rt.getString("Label");
                    ResourceLocation dimLoc = ResourceLocation.tryParse(rt.getString("OriginDim"));
                    ResourceKey<Level> originDim = dimLoc != null
                            ? ResourceKey.create(Registries.DIMENSION, dimLoc)
                            : Level.OVERWORLD;
                    Direction facing = Direction.byName(rt.getString("PadFacing"));
                    if (facing == null || !facing.getAxis().isHorizontal()) {
                        facing = Direction.NORTH;
                    }
                    BlockPos termPos = rt.contains("OriginTerminalPos", Tag.TAG_LONG)
                            ? BlockPos.of(rt.getLong("OriginTerminalPos"))
                            : null;
                    NonNullList<ItemStack> cargo = NonNullList.withSize(SpatialRocketCargoHelper.MAX_SLOTS, ItemStack.EMPTY);
                    if (rt.contains("Cargo", Tag.TAG_COMPOUND)) {
                        ContainerHelper.loadAllItems(rt.getCompound("Cargo"), cargo, registries);
                    }
                    data.rockets.put(orbitId, new OrbitingUnmannedRocket(
                            orbitId,
                            owner,
                            label,
                            originDim,
                            rt.getDouble("OriginX"),
                            rt.getDouble("OriginZ"),
                            facing,
                            termPos,
                            graph,
                            rt.getLong("EnergyGj"),
                            rt.getLong("Oxygen"),
                            rt.getFloat("FuelPercent"),
                            cargo
                    ));
                }
            }
            return data;
        }
    }
}
