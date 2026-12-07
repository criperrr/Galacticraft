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

package dev.galacticraft.mod.client.render.block.entity.machine;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.galacticraft.mod.Constant;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.Nullable;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Client resource reload listener that parses {@code assets/galacticraft/models/machine_v4_anims.json}
 * once on startup and on {@code F3+T} reload into compact, allocation-free immutable primitive structures
 * consumed at 60 FPS by {@link GCMachineAnimationRenderer}.
 */
@Environment(EnvType.CLIENT)
public final class GCMachineAnimRegistry implements SimpleSynchronousResourceReloadListener {
    public static final GCMachineAnimRegistry INSTANCE = new GCMachineAnimRegistry();
    public static final ResourceLocation RELOAD_ID = Constant.id("machine_v4_anims");
    private static final ResourceLocation MANIFEST_PATH = Constant.id("models/machine_v4_anims.json");
    private static final Gson GSON = new Gson();

    private volatile Map<String, MachineAnimSpec> specs = Map.of();

    private GCMachineAnimRegistry() {
    }

    @Override
    public ResourceLocation getFabricId() {
        return RELOAD_ID;
    }

    public @Nullable MachineAnimSpec get(String machineId) {
        return this.specs.get(machineId);
    }

    @Override
    public void onResourceManagerReload(ResourceManager resourceManager) {
        dev.galacticraft.mod.client.model.GCMachineIoFaceRegistry.reload(resourceManager);
        Optional<Resource> res = resourceManager.getResource(MANIFEST_PATH);
        if (res.isEmpty()) {
            Constant.LOGGER.warn("Missing machine animation manifest: {}", MANIFEST_PATH);
            this.specs = Map.of();
            return;
        }
        try (Reader reader = new InputStreamReader(res.get().open(), StandardCharsets.UTF_8)) {
            JsonObject root = GSON.fromJson(reader, JsonObject.class);
            if (root == null) {
                this.specs = Map.of();
                return;
            }
            Map<String, MachineAnimSpec> loaded = new HashMap<>(root.size() * 2);
            for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
                if (entry.getValue().isJsonObject()) {
                    loaded.put(entry.getKey(), parseMachine(entry.getKey(), entry.getValue().getAsJsonObject()));
                }
            }
            this.specs = Map.copyOf(loaded);
            Constant.LOGGER.info("Loaded {} GC5 v4 3D machine kinematic definitions.", loaded.size());
        } catch (Exception e) {
            Constant.LOGGER.error("Failed to parse {}", MANIFEST_PATH, e);
            this.specs = Map.of();
        }
    }

    private static MachineAnimSpec parseMachine(String id, JsonObject obj) {
        int dx = 1, dy = 1, dz = 1;
        if (obj.has("dims")) {
            JsonArray d = obj.getAsJsonArray("dims");
            dx = d.get(0).getAsInt();
            dy = d.get(1).getAsInt();
            dz = d.get(2).getAsInt();
        }
        boolean alwaysAnimate = obj.has("always_animate") && obj.get("always_animate").getAsBoolean();
        boolean fullBer = obj.has("full_ber") && obj.get("full_ber").getAsBoolean();
        boolean solarUpper = obj.has("solar_upper") && obj.get("solar_upper").getAsBoolean();
        String defaultState = obj.has("default_state") ? obj.get("default_state").getAsString() : "active";

        JsonArray arr = obj.getAsJsonArray("elements");
        AnimCuboid[] cuboids = new AnimCuboid[arr.size()];
        for (int i = 0; i < arr.size(); i++) {
            cuboids[i] = parseCuboid(arr.get(i).getAsJsonObject());
        }
        return new MachineAnimSpec(id, dx, dy, dz, alwaysAnimate, fullBer, solarUpper, defaultState, cuboids);
    }

    private static AnimCuboid parseCuboid(JsonObject o) {
        JsonArray f = o.getAsJsonArray("from");
        JsonArray t = o.getAsJsonArray("to");
        JsonArray rgb = o.getAsJsonArray("rgb");
        JsonArray tile = o.getAsJsonArray("tile");

        float fx = f.get(0).getAsFloat(), fy = f.get(1).getAsFloat(), fz = f.get(2).getAsFloat();
        float tx = t.get(0).getAsFloat(), ty = t.get(1).getAsFloat(), tz = t.get(2).getAsFloat();
        float r = rgb.get(0).getAsInt() / 255.0F;
        float g = rgb.get(1).getAsInt() / 255.0F;
        float b = rgb.get(2).getAsInt() / 255.0F;
        float alpha = o.has("alpha") ? o.get("alpha").getAsFloat() : 1.0F;
        boolean emissive = o.has("emissive") && o.get("emissive").getAsBoolean();
        int tileX = tile.get(0).getAsInt();
        int tileY = tile.get(1).getAsInt();
        String when = o.has("when") ? o.get("when").getAsString() : "always";
        int minStage = o.has("minStage") ? o.get("minStage").getAsInt() : -1;
        int maxStage = o.has("maxStage") ? o.get("maxStage").getAsInt() : 999;

        boolean hasRot = o.has("rot");
        int rotAxis = 1;
        float rotAngle = 0.0F;
        float rotOx = 0.0F, rotOy = 0.0F, rotOz = 0.0F;
        if (hasRot) {
            JsonObject ro = o.getAsJsonObject("rot");
            rotAxis = parseAxis(ro.get("axis").getAsString());
            rotAngle = ro.get("angle").getAsFloat();
            JsonArray org = ro.getAsJsonArray("origin");
            rotOx = org.get(0).getAsFloat();
            rotOy = org.get(1).getAsFloat();
            rotOz = org.get(2).getAsFloat();
        }

        AnimDef anim = o.has("anim") ? parseAnim(o.getAsJsonObject("anim")) : null;
        return new AnimCuboid(
                fx, fy, fz, tx, ty, tz,
                r, g, b, alpha, emissive, tileX, tileY,
                when, minStage, maxStage,
                hasRot, rotAxis, rotAngle, rotOx, rotOy, rotOz,
                anim
        );
    }

    private static AnimDef parseAnim(JsonObject a) {
        String typeStr = a.get("type").getAsString();
        AnimType type = AnimType.fromId(typeStr);
        int axis = a.has("axis") ? parseAxis(a.get("axis").getAsString()) : 1;
        float speed = flt(a, "speed", 0.0F);
        float freq = flt(a, "freq", 0.0F);
        float amp = flt(a, "amp", 0.0F);
        float phase = flt(a, "phase", 0.0F);
        float base = flt(a, "base", 0.0F);
        float rate = flt(a, "rate", 0.0F);
        float drop = flt(a, "drop", 0.0F);
        float dist = flt(a, "dist", 0.0F);
        float sway = flt(a, "sway", 0.0F);
        float lift = flt(a, "lift", 0.0F);
        float angle = flt(a, "angle", 0.0F);
        float trigger = flt(a, "trigger", 0.30F);
        float minFrac = flt(a, "min_frac", 0.38F);
        float spinY = flt(a, "spin_y", 0.0F);
        int idx = a.has("idx") ? a.get("idx").getAsInt() : 0;

        boolean hasOrigin = a.has("origin");
        float ox = 0.0F, oy = 0.0F, oz = 0.0F;
        if (hasOrigin) {
            JsonArray org = a.getAsJsonArray("origin");
            ox = org.get(0).getAsFloat();
            oy = org.get(1).getAsFloat();
            oz = org.get(2).getAsFloat();
        }

        float dirX = 0.0F, dirY = 1.0F, dirZ = 0.0F;
        if (a.has("dir")) {
            JsonArray d = a.getAsJsonArray("dir");
            dirX = d.get(0).getAsFloat();
            dirY = d.get(1).getAsFloat();
            dirZ = d.get(2).getAsFloat();
        }

        // Extra kinematics parameters (conveyors, press, canner, tokamak, laser, bubbles)
        float p0 = 0.0F, p1 = 0.0F, p2 = 0.0F, p3 = 0.0F, p4 = 0.0F, p5 = 0.0F, p6 = 0.0F, p7 = 0.0F, p8 = 0.0F, p9 = 0.0F;
        String strA = a.has("slot") ? a.get("slot").getAsString()
                : (a.has("anchor") ? a.get("anchor").getAsString()
                : (a.has("follow") ? a.get("follow").getAsString()
                : (a.has("mode") ? a.get("mode").getAsString()
                : (a.has("cycle") ? a.get("cycle").getAsString() : ""))));
        int colorRgb = -1;
        if (a.has("hot_color")) {
            colorRgb = parseHexRgb(a.get("hot_color").getAsString());
        } else if (a.has("off_color")) {
            colorRgb = parseHexRgb(a.get("off_color").getAsString());
        }

        switch (type) {
            case PRESS_WORKPIECE -> {
                p0 = flt(a, "x_start", 12.2F);
                p1 = flt(a, "x_mid", 8.0F);
                p2 = flt(a, "x_end", 3.8F);
                p3 = flt(a, "x_clip_min", 2.95F);
                p4 = flt(a, "x_clip_max", 13.05F);
                p5 = flt(a, "h_raw", 1.2F);
                p6 = flt(a, "h_flat", 0.4F);
                p7 = flt(a, "w_raw", 1.4F);
                p8 = flt(a, "w_flat", 2.0F);
                p9 = flt(a, "y_base", 4.5F);
            }
            case CANNER_CAN -> {
                p0 = flt(a, "x_start", 12.2F);
                p1 = flt(a, "x_mid", 8.0F);
                p2 = flt(a, "x_end", 3.8F);
                p3 = flt(a, "x_clip_min", 2.92F);
                p4 = flt(a, "x_clip_max", 13.08F);
            }
            case CANNER_PELLET -> {
                p0 = flt(a, "x_from", 8.0F);
                p1 = flt(a, "x_to", 8.0F);
                p2 = flt(a, "y_top", 10.5F);
                p3 = flt(a, "y_bot", 5.8F);
            }
            case CONVEYOR_ITEM, SMOOTH_CARGO_TRANSFER -> {
                p0 = flt(a, "start", 3.0F);
                p1 = flt(a, "end", 13.0F);
            }
            case FURNACE_CONVEYOR -> {
                p0 = flt(a, "x_start", 12.2F);
                p1 = flt(a, "x_mid", 8.0F);
                p2 = flt(a, "x_end", 3.8F);
                p3 = flt(a, "x_clip_min", 2.95F);
                p4 = flt(a, "x_clip_max", 13.05F);
            }
            case ARC_CONVEYOR_ITEM -> {
                p0 = flt(a, "y_belt", 4.5F);
                p1 = flt(a, "y_crucible", 5.2F);
            }
            case TOKAMAK_ORBIT -> {
                p0 = flt(a, "R", 10.6F);
                p1 = flt(a, "r", 2.5F);
                p2 = flt(a, "q", 3.0F);
                p3 = flt(a, "phi0", 0.0F);
            }
            case FUEL_FLOW_H -> {
                p0 = flt(a, "x_min", 2.0F);
                p1 = flt(a, "x_max", 14.0F);
            }
            case BUBBLE_RISE, FUEL_FLOW -> {
                p0 = flt(a, "y_min", 4.0F);
                p1 = flt(a, "y_max", 12.0F);
            }
            case LASER_XY -> {
                p0 = flt(a, "fx", 1.1F);
                p1 = flt(a, "ax", 2.1F);
                p2 = flt(a, "fz", 0.7F);
                p3 = flt(a, "az", 1.6F);
            }
            default -> {
            }
        }

        return new AnimDef(
                type, axis, speed, freq, amp, phase, base, rate, drop, dist, sway, lift, angle, trigger, minFrac, spinY, idx,
                hasOrigin, ox, oy, oz, dirX, dirY, dirZ,
                p0, p1, p2, p3, p4, p5, p6, p7, p8, p9,
                strA, colorRgb
        );
    }

    private static float flt(JsonObject o, String k, float def) {
        return o.has(k) ? o.get(k).getAsFloat() : def;
    }

    private static int parseAxis(String axis) {
        if ("x".equalsIgnoreCase(axis)) {
            return 0;
        }
        if ("z".equalsIgnoreCase(axis)) {
            return 2;
        }
        return 1;
    }

    private static int parseHexRgb(String hex) {
        String h = hex.startsWith("#") ? hex.substring(1) : hex;
        try {
            return Integer.parseInt(h, 16) & 0xFFFFFF;
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }

    public enum AnimType {
        NONE,
        SPIN,
        OSCILLATE_ROT,
        TRANSLATE_OSC,
        PISTON_HEAD,
        PISTON_ROD,
        PRESS_SPARK,
        PRESS_WORKPIECE,
        CANNER_CAN,
        CANNER_PELLET,
        CANNER_UV,
        CANNER_PRESS,
        CONVEYOR_ITEM,
        FURNACE_CONVEYOR,
        ARC_CONVEYOR_ITEM,
        TOKAMAK_ORBIT,
        ARC_PULLER,
        SMOOTH_CARGO_TRANSFER,
        CARGO_FLAP,
        FUEL_FLOW_H,
        FLAME,
        ARC_BOLT,
        LASER_XY,
        SCAN_SWEEP,
        BUBBLE_RISE,
        FUEL_FLOW,
        AIR_STREAM,
        BOB,
        PULSE_EMISSIVE,
        STROBE,
        OLED_BAR;

        public static AnimType fromId(String id) {
            return switch (id) {
                case "spin" -> SPIN;
                case "oscillate_rot" -> OSCILLATE_ROT;
                case "translate_osc" -> TRANSLATE_OSC;
                case "piston_head" -> PISTON_HEAD;
                case "piston_rod" -> PISTON_ROD;
                case "press_spark" -> PRESS_SPARK;
                case "press_workpiece" -> PRESS_WORKPIECE;
                case "canner_can" -> CANNER_CAN;
                case "canner_pellet" -> CANNER_PELLET;
                case "canner_uv" -> CANNER_UV;
                case "canner_press" -> CANNER_PRESS;
                case "conveyor_item" -> CONVEYOR_ITEM;
                case "furnace_conveyor" -> FURNACE_CONVEYOR;
                case "arc_conveyor_item" -> ARC_CONVEYOR_ITEM;
                case "tokamak_orbit" -> TOKAMAK_ORBIT;
                case "arc_puller" -> ARC_PULLER;
                case "smooth_cargo_transfer" -> SMOOTH_CARGO_TRANSFER;
                case "cargo_flap" -> CARGO_FLAP;
                case "fuel_flow_h" -> FUEL_FLOW_H;
                case "flame" -> FLAME;
                case "arc_bolt" -> ARC_BOLT;
                case "laser_xy" -> LASER_XY;
                case "scan_sweep" -> SCAN_SWEEP;
                case "bubble_rise", "bubble" -> BUBBLE_RISE;
                case "fuel_flow" -> FUEL_FLOW;
                case "air_stream" -> AIR_STREAM;
                case "bob" -> BOB;
                case "pulse_emissive" -> PULSE_EMISSIVE;
                case "strobe" -> STROBE;
                case "oled_bar" -> OLED_BAR;
                default -> NONE;
            };
        }
    }

    public record MachineAnimSpec(
            String id,
            int dimX,
            int dimY,
            int dimZ,
            boolean alwaysAnimate,
            boolean fullBer,
            boolean solarUpper,
            String defaultState,
            AnimCuboid[] cuboids
    ) {
        public boolean isMultiblock() {
            return this.dimX > 1 || this.dimY > 1 || this.dimZ > 1;
        }
    }

    public record AnimCuboid(
            float fx, float fy, float fz,
            float tx, float ty, float tz,
            float r, float g, float b, float alpha,
            boolean emissive,
            int tileX, int tileY,
            String when,
            int minStage, int maxStage,
            boolean hasRot, int rotAxis, float rotAngle,
            float rotOx, float rotOy, float rotOz,
            @Nullable AnimDef anim
    ) {
        public boolean isVisible(String machineState, int stage) {
            if (!"always".equals(this.when)) {
                if ("active".equals(this.when)) {
                    if ("idle".equals(machineState) || "empty".equals(machineState)) {
                        return false;
                    }
                } else if ("idle".equals(this.when)) {
                    if (!"idle".equals(machineState) && !"empty".equals(machineState)) {
                        return false;
                    }
                } else if (!this.when.equals(machineState)) {
                    return false;
                }
            }
            if (stage >= 0) {
                if (this.minStage >= 0 && stage < this.minStage) {
                    return false;
                }
                if (stage > this.maxStage) {
                    return false;
                }
            }
            return true;
        }
    }

    public record AnimDef(
            AnimType type,
            int axis,
            float speed, float freq, float amp, float phase, float base, float rate,
            float drop, float dist, float sway, float lift, float angle, float trigger, float minFrac, float spinY,
            int idx,
            boolean hasOrigin, float ox, float oy, float oz,
            float dirX, float dirY, float dirZ,
            float p0, float p1, float p2, float p3, float p4, float p5, float p6, float p7, float p8, float p9,
            String strA,
            int colorRgb
    ) {
    }
}
