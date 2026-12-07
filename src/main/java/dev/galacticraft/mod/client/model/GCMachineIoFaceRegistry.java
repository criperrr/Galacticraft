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

package dev.galacticraft.mod.client.model;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.galacticraft.machinelib.api.util.BlockFace;
import dev.galacticraft.mod.Constant;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.Nullable;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Loads {@code assets/galacticraft/models/machine_v4_io_faces.json} on resource reload so
 * {@link GCMachineBakedModel} emits discreet flush IO port indicators strictly on verified
 * large flat solid hull surfaces (never floating over consoles, turbines, glass, or open tops).
 */
@Environment(EnvType.CLIENT)
public final class GCMachineIoFaceRegistry {
    private static final ResourceLocation MANIFEST_PATH = Constant.id("models/machine_v4_io_faces.json");
    private static final Gson GSON = new Gson();

    private static volatile Map<String, EnumMap<BlockFace, PortRect>> portsByMachine = Map.of();

    private GCMachineIoFaceRegistry() {
    }

    public static void reload(ResourceManager resourceManager) {
        Optional<Resource> res = resourceManager.getResource(MANIFEST_PATH);
        if (res.isEmpty()) {
            Constant.LOGGER.warn("Missing machine IO face manifest: {}", MANIFEST_PATH);
            portsByMachine = Map.of();
            return;
        }
        try (Reader reader = new InputStreamReader(res.get().open(), StandardCharsets.UTF_8)) {
            JsonObject root = GSON.fromJson(reader, JsonObject.class);
            if (root == null) {
                portsByMachine = Map.of();
                return;
            }
            Map<String, EnumMap<BlockFace, PortRect>> loaded = new HashMap<>(root.size() * 2);
            for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
                if (!entry.getValue().isJsonObject()) {
                    continue;
                }
                EnumMap<BlockFace, PortRect> faceMap = new EnumMap<>(BlockFace.class);
                JsonObject facesObj = entry.getValue().getAsJsonObject();
                for (Map.Entry<String, JsonElement> fEntry : facesObj.entrySet()) {
                    BlockFace bf = parseFace(fEntry.getKey());
                    if (bf != null && fEntry.getValue().isJsonObject()) {
                        JsonObject r = fEntry.getValue().getAsJsonObject();
                        faceMap.put(bf, new PortRect(
                                r.get("left").getAsFloat(),
                                r.get("bottom").getAsFloat(),
                                r.get("right").getAsFloat(),
                                r.get("top").getAsFloat(),
                                r.get("depth").getAsFloat()
                        ));
                    }
                }
                loaded.put(entry.getKey(), faceMap);
            }
            portsByMachine = Map.copyOf(loaded);
            Constant.LOGGER.info("Loaded {} GC5 v4 flat-hull IO face definitions.", loaded.size());
        } catch (Exception e) {
            Constant.LOGGER.error("Failed to parse {}", MANIFEST_PATH, e);
            portsByMachine = Map.of();
        }
    }

    public static @Nullable PortRect getPort(String machineId, BlockFace face) {
        EnumMap<BlockFace, PortRect> faceMap = portsByMachine.get(machineId);
        return faceMap != null ? faceMap.get(face) : null;
    }

    private static @Nullable BlockFace parseFace(String name) {
        return switch (name) {
            case "front" -> BlockFace.FRONT;
            case "back" -> BlockFace.BACK;
            case "left" -> BlockFace.LEFT;
            case "right" -> BlockFace.RIGHT;
            case "top" -> BlockFace.TOP;
            case "bottom" -> BlockFace.BOTTOM;
            default -> null;
        };
    }

    public record PortRect(float left, float bottom, float right, float top, float depth) {
    }
}
