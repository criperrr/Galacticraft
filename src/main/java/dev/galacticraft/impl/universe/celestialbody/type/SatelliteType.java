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

package dev.galacticraft.impl.universe.celestialbody.type;

import com.mojang.serialization.Codec;
import dev.galacticraft.api.accessor.SatelliteAccessor;
import dev.galacticraft.api.gas.GasComposition;
import dev.galacticraft.api.registry.AddonRegistries;
import dev.galacticraft.api.satellite.Satellite;
import dev.galacticraft.api.satellite.SatelliteOwnershipData;
import dev.galacticraft.api.universe.celestialbody.CelestialBody;
import dev.galacticraft.api.universe.celestialbody.CelestialBodyType;
import dev.galacticraft.api.universe.celestialbody.Tiered;
import dev.galacticraft.api.universe.celestialbody.landable.teleporter.CelestialTeleporter;
import dev.galacticraft.api.universe.display.CelestialDisplay;
import dev.galacticraft.api.universe.display.ring.CelestialRingDisplay;
import dev.galacticraft.api.universe.galaxy.Galaxy;
import dev.galacticraft.api.universe.position.CelestialPosition;
import dev.galacticraft.dynamicdimensions.api.DynamicDimensionRegistry;
import dev.galacticraft.dynamicdimensions.api.PlayerRemover;
import dev.galacticraft.impl.network.s2c.AddSatellitePayload;
import dev.galacticraft.impl.network.s2c.RemoveSatellitePayload;
import dev.galacticraft.impl.universe.BuiltinObjects;
import dev.galacticraft.impl.universe.celestialbody.config.StarConfig;
import dev.galacticraft.impl.universe.display.config.IconCelestialDisplayConfig;
import dev.galacticraft.impl.universe.display.config.ring.DefaultCelestialRingDisplayConfig;
import dev.galacticraft.impl.universe.display.type.IconCelestialDisplayType;
import dev.galacticraft.impl.universe.display.type.ring.DefaultCelestialRingDisplayType;
import dev.galacticraft.impl.universe.position.config.OrbitalCelestialPositionConfig;
import dev.galacticraft.impl.universe.position.config.SatelliteConfig;
import dev.galacticraft.impl.universe.position.type.OrbitalCelestialPositionType;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.data.gen.SatelliteChunkGenerator;
import dev.galacticraft.mod.tag.GCBlockTags;
import dev.galacticraft.mod.util.Translations;
import dev.galacticraft.mod.world.biome.GCBiomes;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.progress.ChunkProgressListener;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedList;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;

public class SatelliteType extends CelestialBodyType<SatelliteConfig> implements Satellite<SatelliteConfig>, Tiered<SatelliteConfig> {
    public static final int MAX_STATIONS_PER_BODY = 5;
    public static final SatelliteType INSTANCE = new SatelliteType(SatelliteConfig.CODEC);
    public static final ChunkProgressListener EMPTY_PROGRESS_LISTENER = new ChunkProgressListener() {
        @Override
        public void updateSpawnPos(ChunkPos spawnPos) {
        }

        @Override
        public void onStatusChange(ChunkPos pos, @Nullable ChunkStatus status) {
        }

        @Override
        public void start() {
        }

        @Override
        public void stop() {
        }
    };
    private static final GasComposition EMPTY_GAS_COMPOSITION = new GasComposition.Builder()
            .temperature(-2.0)
            .pressure(0)
            .build();
    private static final Component NAME = Component.translatable(Translations.CelestialBody.SATELLITE);
    private static final Component DESCRIPTION = Component.translatable(Translations.CelestialBody.SATELLITE_DESC);

    protected SatelliteType(Codec<SatelliteConfig> codec) {
        super(codec);
    }

    public static int countStationsForParent(
            Map<ResourceLocation, CelestialBody<SatelliteConfig, SatelliteType>> satellites,
            ResourceKey<CelestialBody<?, ?>> parent
    ) {
        int count = 0;
        for (CelestialBody<SatelliteConfig, SatelliteType> sat : satellites.values()) {
            if (sat.config().getParent().filter(parent::equals).isPresent()) {
                count++;
            }
        }
        return count;
    }

    /**
     * Grants trusted access to {@code playerUuid} when running in a non-LAN singleplayer world so
     * offline/dev UUID changes never lock the sole local player out of existing stations.
     *
     * @return {@code true} if {@code ownership} was modified
     */
    public static boolean grantSingleplayerAccess(
            boolean singleplayer,
            boolean published,
            @NotNull java.util.UUID playerUuid,
            @NotNull SatelliteOwnershipData ownership
    ) {
        if (!singleplayer || published) {
            return false;
        }
        if (ownership.owner().equals(playerUuid) || ownership.trusted().contains(playerUuid)) {
            return false;
        }
        ownership.trust(playerUuid);
        return true;
    }

    /**
     * In singleplayer worlds not published to LAN, grants access and management permission to the
     * local player for any existing satellites in the save whose owner UUID differs (for example
     * across development sessions with randomized offline UUIDs or migrated singleplayer saves),
     * while leaving multiplayer and LAN server privacy rules untouched.
     */
    public static int syncSingleplayerOwnership(@NotNull MinecraftServer server, @NotNull ServerPlayer player) {
        if (!server.isSingleplayer() || server.isPublished()) {
            return 0;
        }
        int updated = 0;
        SatelliteAccessor accessor = (SatelliteAccessor) server;
        for (CelestialBody<SatelliteConfig, SatelliteType> satellite : accessor.galacticraft$getSatellites().values()) {
            if (grantSingleplayerAccess(true, false, player.getUUID(), satellite.config().getOwnershipData())) {
                accessor.galacticraft$updateSatellite(satellite);
                updated++;
            }
        }
        return updated;
    }

    public static ResourceLocation allocateSatelliteId(
            ResourceKey<CelestialBody<?, ?>> parent,
            String playerName,
            Set<ResourceLocation> existingIds
    ) {
        String sanitized = playerName.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "_");
        if (sanitized.isEmpty()) {
            sanitized = "station";
        }
        ResourceLocation base = ResourceLocation.parse(parent.location() + "_" + sanitized);
        if (!existingIds.contains(base)) {
            return base;
        }
        for (int index = 2; index <= 99; index++) {
            ResourceLocation candidate = ResourceLocation.parse(parent.location() + "_" + sanitized + "_" + index);
            if (!existingIds.contains(candidate)) {
                return candidate;
            }
        }
        return ResourceLocation.parse(parent.location() + "_" + sanitized + "_" + System.currentTimeMillis());
    }

    /**
     * Computes a well-separated orbital position around a parent celestial body for slot {@code 0..4}
     * so multiple space stations never overlap on the celestial map and stay clearly outside the
     * parent body icon.
     */
    public static CelestialPosition<?, ?> createOrbitalPosition(int slotIndex) {
        int clampedSlot = Math.floorMod(slotIndex, MAX_STATIONS_PER_BODY);
        double orbitTime = 18.0D + clampedSlot * 4.5D;
        float orbitalDistance = 12.5F + clampedSlot * 1.4F;
        float orbitalPhase = (float) (clampedSlot * (Math.PI * 2.0D / MAX_STATIONS_PER_BODY));
        return new CelestialPosition<>(
                OrbitalCelestialPositionType.INSTANCE,
                new OrbitalCelestialPositionConfig(orbitTime, orbitalDistance, orbitalPhase, false)
        );
    }

    @ApiStatus.Internal
    public static CelestialBody<SatelliteConfig, SatelliteType> registerSatellite(@NotNull MinecraftServer server, @NotNull ServerPlayer player, ResourceKey<CelestialBody<?, ?>> parent, StructureTemplate structure, Registry<CelestialBody<?, ?>> celestialBodyRegistry) {
        Map<ResourceLocation, CelestialBody<SatelliteConfig, SatelliteType>> existing = ((SatelliteAccessor) server).galacticraft$getSatellites();
        int slotIndex = countStationsForParent(existing, parent);
        int ownerCountAtParent = 0;
        for (CelestialBody<SatelliteConfig, SatelliteType> sat : existing.values()) {
            if (sat.config().getParent().filter(parent::equals).isPresent()
                    && sat.config().getOwnershipData().owner().equals(player.getUUID())) {
                ownerCountAtParent++;
            }
        }

        DynamicDimensionRegistry registry = DynamicDimensionRegistry.from(server);
        ResourceLocation id = allocateSatelliteId(parent, player.getScoreboardName(), existing.keySet());
        ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, id);
        int safety = 2;
        while ((server.getLevel(key) != null || registry.anyDimensionExists(id)) && safety <= 99) {
            id = ResourceLocation.parse(parent.location() + "_" + player.getScoreboardName().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "_") + "_" + safety++);
            key = ResourceKey.create(Registries.DIMENSION, id);
        }

        DimensionType type = new DimensionType(
                OptionalLong.empty(), // fixedTime
                true, // hasSkyLight
                false, // hasCeiling
                false, // ultraWarm
                true, // natural
                1.0, // coordinateScale
                false, // bedWorks
                false, // respawnAnchorWorks
                0, // minY
                256, // height
                256, // logicalHeight
                GCBlockTags.INFINIBURN_SATELLITE, // infiniburn
                Constant.id("satellite"), // effectsLocation
                0, // ambientLight
                new DimensionType.MonsterSettings(false, false, UniformInt.of(0, 7), 0)
        );
        SatelliteChunkGenerator chunkGenerator = new SatelliteChunkGenerator(server.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(GCBiomes.SPACE), structure);
        SatelliteOwnershipData ownershipData = SatelliteOwnershipData.create(player.getUUID(), player.getScoreboardName(), new LinkedList<>(), false);
        CelestialPosition<?, ?> position = createOrbitalPosition(slotIndex);
        CelestialDisplay<?, ?> display = new CelestialDisplay<>(IconCelestialDisplayType.INSTANCE, new IconCelestialDisplayConfig(Constant.CelestialBody.SPACE_STATION, 0, 0, 16, 16));
        CelestialRingDisplay<?, ?> ring = new CelestialRingDisplay<>(DefaultCelestialRingDisplayType.INSTANCE, new DefaultCelestialRingDisplayConfig());
        String initialName = ownerCountAtParent > 0
                ? player.getScoreboardName() + " #" + (ownerCountAtParent + 1)
                : "";
        return create(id, server, parent, position, display, ring, chunkGenerator, type, ownershipData, initialName, celestialBodyRegistry, key);
    }

    @ApiStatus.Internal
    public static CelestialBody<SatelliteConfig, SatelliteType> create(ResourceLocation id, MinecraftServer server, ResourceKey<CelestialBody<?, ?>> parentResourceKey, CelestialPosition<?, ?> position, CelestialDisplay<?, ?> display, CelestialRingDisplay<?, ?> ring,
                                                                       ChunkGenerator generator, DimensionType type, SatelliteOwnershipData ownershipData, String name, Registry<CelestialBody<?, ?>> celestialBodyRegistry, ResourceKey<Level> key) {
        Constant.LOGGER.debug("Attempting to create a world dynamically ({})", id);

        Holder<CelestialTeleporter<?, ?>> direct = server.registryAccess().registryOrThrow(AddonRegistries.CELESTIAL_TELEPORTER).getHolderOrThrow(BuiltinObjects.DIRECT_CELESTIAL_TELEPORTER);

        CelestialBody<?, ?> parent = celestialBodyRegistry.get(parentResourceKey);

        assert parent != null;
        long createdTime = server.overworld() != null ? server.overworld().getGameTime() : 0L;
        SatelliteConfig config = new SatelliteConfig(id, name, Optional.of(parentResourceKey), position, display, ring, ownershipData, ResourceKey.create(Registries.DIMENSION, id), direct, EMPTY_GAS_COMPOSITION, 0.0f, parent.type() instanceof Tiered<?> ? ((Tiered) parent.type()).accessWeight(parent.config()) : 1, new LevelStem(Holder.direct(type), generator), createdTime);
        CelestialBody<SatelliteConfig, SatelliteType> satellite = INSTANCE.configure(config);

        ((SatelliteAccessor) server).galacticraft$addSatellite(satellite, true);
        DynamicDimensionRegistry.from(server).createDynamicDimension(id, generator, type);

        server.getPlayerList().broadcastAll(ServerPlayNetworking.createS2CPacket(new AddSatellitePayload(satellite.config(), true)));
        return satellite;
    }

    /**
     * Permanently decommissions and destroys an orbital space station, safely evacuating all
     * players inside the station back to their respawn point or the Overworld spawn, removing
     * the satellite registry entry, deleting its dynamic dimension, and notifying all clients.
     *
     * @return {@code true} if the satellite existed and was removed
     */
    public static boolean destroySatellite(@NotNull MinecraftServer server, @NotNull ResourceLocation satelliteId) {
        SatelliteAccessor accessor = (SatelliteAccessor) server;
        CelestialBody<SatelliteConfig, SatelliteType> satellite = accessor.galacticraft$getSatellites().get(satelliteId);
        if (satellite == null) {
            return false;
        }

        PlayerRemover safeEvacuator = (srv, evacuated) -> {
            evacuated.stopRiding();
            evacuated.closeContainer();
            ServerLevel target = srv.overworld();
            BlockPos spawn = target.getSharedSpawnPos();
            ResourceKey<Level> respawnDim = evacuated.getRespawnDimension();
            BlockPos respawnPos = evacuated.getRespawnPosition();
            if (respawnPos != null && respawnDim != null && !respawnDim.location().equals(satelliteId)) {
                ServerLevel respawnLevel = srv.getLevel(respawnDim);
                if (respawnLevel != null) {
                    target = respawnLevel;
                    spawn = respawnPos;
                }
            }
            evacuated.teleportTo(
                    target,
                    spawn.getX() + 0.5D,
                    spawn.getY() + 1.0D,
                    spawn.getZ() + 0.5D,
                    evacuated.getYRot(),
                    evacuated.getXRot()
            );
            evacuated.resetFallDistance();
            evacuated.displayClientMessage(
                    Component.translatable("ui.galacticraft.station_controller.destroyed_evacuated")
                            .withStyle(ChatFormatting.GOLD),
                    false
            );
        };

        ServerLevel stationLevel = server.getLevel(satellite.config().getWorld());
        if (stationLevel != null) {
            for (ServerPlayer occupant : java.util.List.copyOf(stationLevel.players())) {
                safeEvacuator.removePlayer(server, occupant);
            }
        }

        accessor.galacticraft$removeSatellite(satelliteId);
        DynamicDimensionRegistry.from(server).deleteDynamicDimension(satelliteId, safeEvacuator);
        server.getPlayerList().broadcastAll(ServerPlayNetworking.createS2CPacket(new RemoveSatellitePayload(satelliteId)));
        Constant.LOGGER.info("Decommissioned and destroyed space station {}", satelliteId);
        return true;
    }

    @Override
    public @NotNull Component name(SatelliteConfig config) {
        return NAME;
    }

    @Override
    public @Nullable Optional<ResourceKey<CelestialBody<?, ?>>> parent(SatelliteConfig config) {
        return config.getParent();
    }

    @Override
    public @NotNull Optional<ResourceKey<Galaxy>> galaxy(Registry<CelestialBody<?, ?>> registry, SatelliteConfig config) {
        if (config.getParent().isPresent()) {
            CelestialBody<?, ?> body = registry.get(config.getParent().get());
            if (body != null && body.type() instanceof StarType starType) {
                return starType.galaxy(registry, (StarConfig) body.config());
            }
        }
        return Optional.empty();
    }

    @Override
    public @NotNull Component description(SatelliteConfig config) {
        return DESCRIPTION;
    }

    @Override
    public @NotNull CelestialPosition<?, ?> position(SatelliteConfig config) {
        return config.getPosition();
    }

    @Override
    public @NotNull CelestialDisplay<?, ?> display(SatelliteConfig config) {
        return config.getDisplay();
    }

    @Override
    public @NotNull CelestialRingDisplay<?, ?> ring(SatelliteConfig config) {
        return config.getRing();
    }

    @Override
    public SatelliteOwnershipData ownershipData(SatelliteConfig config) {
        return config.getOwnershipData();
    }

    @Override
    public void setCustomName(@NotNull String text, SatelliteConfig config) {
        config.setCustomName(text);
    }

    @Override
    public @NotNull String getCustomName(SatelliteConfig config) {
        return config.getCustomName();
    }

    @Override
    public @NotNull ResourceKey<Level> world(SatelliteConfig config) {
        return config.getWorld();
    }

    @Override
    public Holder<CelestialTeleporter<?, ?>> teleporter(SatelliteConfig config) {
        return config.getTeleporter();
    }

    @Override
    public @NotNull GasComposition atmosphere(SatelliteConfig config) {
        return config.getAtmosphere();
    }

    @Override
    public float gravity(SatelliteConfig config) {
        return config.getGravity();
    }

    @Override
    public int accessWeight(SatelliteConfig config) {
        return config.getAccessWeight();
    }

    @Override
    public CelestialBody<SatelliteConfig, SatelliteType> configure(SatelliteConfig config) {
        return new CelestialBody<>(this, config);
    }

    @Override
    public int temperature(RegistryAccess access, long time, SatelliteConfig config) {
        return time % 24000 < 12000 ? 121 : -157; //todo: gradual temperature change
    }
}
