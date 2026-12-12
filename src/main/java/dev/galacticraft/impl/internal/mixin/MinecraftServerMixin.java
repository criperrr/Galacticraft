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

package dev.galacticraft.impl.internal.mixin;

import com.google.common.collect.ImmutableMap;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.DataResult;
import dev.galacticraft.api.accessor.SatelliteAccessor;
import dev.galacticraft.api.registry.AddonRegistries;
import dev.galacticraft.api.universe.celestialbody.CelestialBody;
import dev.galacticraft.dynamicdimensions.api.event.DynamicDimensionLoadCallback;
import dev.galacticraft.dynamicdimensions.impl.registry.RegistryUtil;
import dev.galacticraft.impl.universe.celestialbody.type.SatelliteType;
import dev.galacticraft.impl.universe.position.config.SatelliteConfig;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.config.GCConfigUtil;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.*;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.jetbrains.annotations.Unmodifiable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;

@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin implements SatelliteAccessor {
    @Unique
    private final Map<ResourceLocation, CelestialBody<SatelliteConfig, SatelliteType>> satellites = new HashMap<>();

    @Shadow
    @Final
    protected LevelStorageSource.LevelStorageAccess storageSource;

    @Shadow
    public abstract RegistryAccess.Frozen registryAccess();

    @Override
    public @Unmodifiable Map<ResourceLocation, CelestialBody<SatelliteConfig, SatelliteType>> galacticraft$getSatellites() {
        return ImmutableMap.copyOf(this.satellites);
    }

    @Override
    public void galacticraft$addSatellite(CelestialBody<SatelliteConfig, SatelliteType> satellite, boolean newlyCreated) {
        ResourceLocation id = satellite.config().getId();
        this.satellites.put(id, satellite);
        RegistryUtil.registerUnfreeze(this.registryAccess().registryOrThrow(AddonRegistries.CELESTIAL_BODY), id, satellite);
        Constant.LOGGER.info("Added satellite with id {}", id);
    }

    @Override
    public void galacticraft$removeSatellite(ResourceLocation id) {
        this.satellites.remove(id);
        RegistryUtil.unregister(this.registryAccess().registryOrThrow(AddonRegistries.CELESTIAL_BODY), id);
        Constant.LOGGER.info("Removed satellite with id {}", id);
    }

    @Override
    public void galacticraft$updateSatellite(CelestialBody<SatelliteConfig, SatelliteType> satellite) {
        ResourceLocation id = satellite.config().getId();
        this.satellites.replace(id, satellite);
        RegistryUtil.unregister(this.registryAccess().registryOrThrow(AddonRegistries.CELESTIAL_BODY), id);
        RegistryUtil.registerUnfreeze(this.registryAccess().registryOrThrow(AddonRegistries.CELESTIAL_BODY), id, satellite);
        Constant.LOGGER.info("Updated satellite with id {}", id);
    }

    @Inject(method = "saveEverything", at = @At("RETURN"))
    private void galacticraft_saveSatellites(boolean suppressLogs, boolean bl, boolean bl2, CallbackInfoReturnable<Boolean> cir) {
        Path path = this.storageSource.getLevelPath(LevelResource.ROOT);
        ListTag nbt = new ListTag();
        RegistryOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, this.registryAccess());
        for (Map.Entry<ResourceLocation, CelestialBody<SatelliteConfig, SatelliteType>> entry : this.satellites.entrySet()) {
            try {
                DataResult<Tag> encoded = SatelliteConfig.CODEC.encode(entry.getValue().config(), ops, new CompoundTag());
                if (encoded.error().isPresent() || !(encoded.result().orElse(null) instanceof CompoundTag compound)) {
                    Constant.LOGGER.error("Failed to encode satellite '{}': {}", entry.getKey(), encoded.error().map(DataResult.Error::message).orElse("non-compound"));
                    continue;
                }
                compound.putString("id", entry.getKey().toString());
                nbt.add(compound);
            } catch (Throwable ex) {
                Constant.LOGGER.error("Exception while encoding satellite '{}'", entry.getKey(), ex);
            }
        }
        CompoundTag compound = new CompoundTag();
        compound.put("satellites", nbt);
        Path target = path.resolve("satellites.dat");
        Path tmp = path.resolve("satellites.dat.tmp");
        try {
            NbtIo.writeCompressed(compound, tmp);
            try {
                Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Throwable exception) {
            Constant.LOGGER.fatal("Failed to write satellite data!", exception);
        }
    }

    @Override
    public void galacticraft$loadSatellites(
            DynamicDimensionLoadCallback.DynamicDimensionLoader dynamicDimensionLoader
    ) {
        Path worldFile = this.storageSource.getLevelPath(LevelResource.ROOT);

        if (!Files.exists(worldFile.resolve("satellites.dat"))) {
            Constant.LOGGER.info("File not found: satellites.dat");
            return;
        }

        MinecraftServer server = (MinecraftServer) (Object) this;

        try {
            ListTag nbt = NbtIo.readCompressed(worldFile.resolve("satellites.dat"), NbtAccounter.unlimitedHeap())
                    .getList("satellites", Tag.TAG_COMPOUND);

            RegistryOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, this.registryAccess());

            Registry<CelestialBody<?, ?>> celestialBodies = this.registryAccess().registryOrThrow(AddonRegistries.CELESTIAL_BODY);

            Constant.LOGGER.info("Loading {} satellites", nbt.size());

            for (Tag tag : nbt) {
                if (!(tag instanceof CompoundTag compound)) {
                    Constant.LOGGER.warn("Skipping invalid non-compound satellite data entry.");
                    continue;
                }

                ResourceLocation id;

                try {
                    id = ResourceLocation.parse(compound.getString("id"));
                } catch (Exception e) {
                    Constant.LOGGER.error("Skipping satellite with invalid id '{}'.", compound.getString("id"));
                    continue;
                }

                /*
                 * Exact station dimension blacklist.
                 */
                if (GCConfigUtil.isDimensionDisabled(server, id)) {
                    Constant.LOGGER.info("Skipping disabled satellite dimension {}.", id);
                    continue;
                }

                DataResult<Pair<SatelliteConfig, Tag>> decode = SatelliteConfig.CODEC.decode(ops, compound);

                if (decode.error().isPresent()) {
                    Constant.LOGGER.error("Skipping satellite '{}' - {}", id, decode.error().get().message());
                    continue;
                }

                SatelliteConfig config = decode.getOrThrow().getFirst();
                if (config.getParent().isPresent()
                        && config.getPosition().config() instanceof dev.galacticraft.impl.universe.position.config.OrbitalCelestialPositionConfig orbital
                        && (orbital.orbitTime() >= 500.0D || (orbital.distance() <= 10.05D && Math.abs(orbital.phaseShift()) < 1.0E-4D))) {
                    int slotIndex = SatelliteType.countStationsForParent(this.satellites, config.getParent().get());
                    config.setPosition(SatelliteType.createOrbitalPosition(slotIndex));
                }

                CelestialBody<SatelliteConfig, SatelliteType> satellite = new CelestialBody<>(SatelliteType.INSTANCE, config);

                /*
                 * A station orbiting a disabled planet should not become an orphan
                 * dimension whose return destination does not exist.
                 */
                if (GCConfigUtil.isParentBodyUnavailable(
                        server,
                        celestialBodies,
                        satellite
                )) {
                    Constant.LOGGER.info(
                            "Skipping satellite {} because its parent celestial " +
                                    "body is unavailable.",
                            id
                    );
                    continue;
                }

                try {
                    this.galacticraft$addSatellite(satellite, false);

                    LevelStem levelStem = satellite.config().getOptions();

                    dynamicDimensionLoader.loadDynamicDimension(
                            id,
                            levelStem.generator(),
                            levelStem.type().value()
                    );
                } catch (Throwable perSatEx) {
                    Constant.LOGGER.error("Failed to load satellite '{}'; skipping to protect world startup.", id, perSatEx);
                }
            }
        } catch (Throwable exception) {
            Path dataFile = worldFile.resolve("satellites.dat");
            Path backupFile = worldFile.resolve("satellites.dat.corrupt.bak");
            Constant.LOGGER.error("Failed to read satellites.dat; backing up corrupt file to {} and continuing startup.", backupFile, exception);
            try {
                if (Files.exists(dataFile)) {
                    Files.move(dataFile, backupFile, StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (Throwable moveEx) {
                Constant.LOGGER.error("Failed to move corrupt satellites.dat to backup!", moveEx);
            }
        }
    }
}
