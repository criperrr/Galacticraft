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

package dev.galacticraft.mod.client.gui.theme;

import dev.galacticraft.mod.Constant;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.resources.ResourceLocation;

/**
 * Resource locations for all shaded pixel-art hardware sprites and aerospace UI icons
 * rendered at native 1:1 scale across Galacticraft 5 screens.
 */
@Environment(EnvType.CLIENT)
public final class GCGuiSprites {
    private static final String PREFIX = "textures/gui/aerospace/";

    public static final ResourceLocation TRANSPARENT = tex("transparent.png");

    // 10x10 shaded icon side tabs
    public static final ResourceLocation TAB_REDSTONE = tex("tab_rs.png");
    public static final ResourceLocation TAB_SECURITY = tex("tab_sc.png");
    public static final ResourceLocation TAB_IO = tex("tab_io.png");
    public static final ResourceLocation TAB_STATS = tex("tab_st.png");
    public static final ResourceLocation TAB_UPGRADE = tex("tab_upg.png");
    public static final ResourceLocation TAB_MAINTENANCE = tex("tab_mnt.png");

    // 50x14 upgrade module PCB cards
    public static final ResourceLocation UPG_SPEED = tex("upg_speed.png");
    public static final ResourceLocation UPG_EFFICIENCY = tex("upg_eff.png");
    public static final ResourceLocation UPG_CAPACITY = tex("upg_cap.png");
    public static final ResourceLocation UPG_STABILIZER = tex("upg_stab.png");

    // 1. Energy & Generation
    public static final ResourceLocation COAL_PROCESS = tex("coal_process.png");
    public static final ResourceLocation TURBINE_ROTOR = tex("turbine_rotor.png");
    public static final ResourceLocation SOLAR_WAFER_GRID = tex("solar.png");
    public static final ResourceLocation SOLAR_SUN = tex("sun.png");
    public static final ResourceLocation GEOTHERMAL = tex("geothermal.png");
    public static final ResourceLocation ENERGY_BANK = tex("energy_bank.png");
    public static final ResourceLocation FUSION = tex("fusion.png");

    // 2. Oxygen & Life Support
    public static final ResourceLocation OXYGEN_COLLECTOR = tex("o2_coll.png");
    public static final ResourceLocation OXYGEN_FAN = tex("o2_fan.png");
    public static final ResourceLocation OXYGEN_COMPRESSOR = tex("o2_compressor.png");
    public static final ResourceLocation OXYGEN_DECOMPRESSOR = tex("o2_decompressor.png");
    public static final ResourceLocation OXYGEN_STORAGE = tex("o2_storage.png");
    public static final ResourceLocation OXYGEN_SEALER = tex("o2_sealer.png");
    public static final ResourceLocation OXYGEN_DETECTOR = tex("o2_detector.png");
    public static final ResourceLocation FOOD_CANNER = tex("canner.png");
    public static final ResourceLocation TIN_CAN = tex("tin_can.png");

    // 3. Industry & Metallurgy
    public static final ResourceLocation CIRCUIT_PCB = tex("circuit_pcb_v7.png");
    public static final ResourceLocation COMPRESSOR = tex("compressor.png");
    public static final ResourceLocation ELECTRIC_COMPRESSOR = tex("electric_compressor.png");
    public static final ResourceLocation ELECTRIC_FURNACE = tex("electric_furnace.png");
    public static final ResourceLocation ELECTRIC_ARC_FURNACE = tex("electric_arc_furnace.png");
    public static final ResourceLocation INDUSTRIAL_ARC_FURNACE = tex("industrial_arc_furnace.png");
    public static final ResourceLocation VACUUM_METALLURGIC_INFUSER = tex("vacuum_metallurgic_infuser.png");
    public static final ResourceLocation INDUSTRIAL_ROLLING_PRESS = tex("industrial_rolling_press.png");
    public static final ResourceLocation INFUSER = tex("infuser.png");
    public static final ResourceLocation COMPOSITE_AUTOCLAVE = tex("composite_autoclave.png");
    public static final ResourceLocation CHEMICAL_LEACHING_PLANT = tex("chemical_leaching_plant.png");
    public static final ResourceLocation REGOLITH_THERMAL_DESORBER = tex("regolith_thermal_desorber.png");
    public static final ResourceLocation ISOTOPIC_CENTRIFUGE = tex("isotopic_centrifuge.png");
    public static final ResourceLocation AERO_REFURB = tex("aero_refurb.png");

    // 4. Chemistry & Refining
    public static final ResourceLocation REFINERY_PROCESS = tex("refinery_process.png");
    public static final ResourceLocation ELECTROLYZER = tex("electro_v7.png");
    public static final ResourceLocation CRYOGENIC_GAS_PLANT = tex("cryogenic_gas_plant.png");
    public static final ResourceLocation WATER_PURIFIER = tex("water_purifier.png");
    public static final ResourceLocation BEAM_TRANSCEIVER = tex("beam_transceiver.png");
    public static final ResourceLocation SABATIER = tex("sabatier.png");
    public static final ResourceLocation CHEMICAL_LEACHING = tex("chemical_leaching.png");
    public static final ResourceLocation REGOLITH_DESORBER = tex("regolith_desorber.png");

    // 5. Logistics, Rockets & Stations
    public static final ResourceLocation FUEL_LOADER = tex("fuel_loader.png");
    public static final ResourceLocation CARGO_LOADER = tex("cargo_loader.png");
    public static final ResourceLocation CARGO_UNLOADER = tex("cargo_unloader.png");
    public static final ResourceLocation LAUNCH_CTRL = tex("launch_ctrl.png");
    public static final ResourceLocation LANDING_PAD = tex("landing_pad.png");
    public static final ResourceLocation AIRLOCK = tex("airlock.png");
    public static final ResourceLocation GRAVITY_NORM = tex("gravity_norm.png");
    public static final ResourceLocation ASTRO_MINER = tex("astro_miner.png");
    public static final ResourceLocation PARACHEST = tex("parachest.png");
    public static final ResourceLocation STATION_MINI = tex("station.png");

    // 6. Science & Laboratories
    public static final ResourceLocation GEO_ANALYZER = tex("geo_analyzer.png");
    public static final ResourceLocation TELEMETRY_ANALYZER = tex("telemetry_analyzer.png");
    public static final ResourceLocation ENV_CHAMBER = tex("env_chamber.png");
    public static final ResourceLocation ZEROG_CHAMBER = tex("zerog_chamber.png");
    public static final ResourceLocation DATA_LINK = tex("data_link.png");
    public static final ResourceLocation OBS_TELESCOPE = tex("obs_telescope.png");

    // Celestial sprites for R&D / Station consoles
    public static final ResourceLocation EARTH = tex("earth.png");
    public static final ResourceLocation MOON = tex("moon.png");
    public static final ResourceLocation MARS = tex("mars.png");
    public static final ResourceLocation VENUS = tex("venus.png");
    public static final ResourceLocation JUPITER = tex("jupiter.png");

    private GCGuiSprites() {
    }

    private static ResourceLocation tex(String file) {
        return Constant.id(PREFIX + file);
    }
}
