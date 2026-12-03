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
 * Resource locations for the shaded pixel-art hardware sprites and aerospace UI icons
 * rendered at native 1:1 scale across Galacticraft 5 machine screens.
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

    // 50x14 upgrade module PCB cards
    public static final ResourceLocation UPG_SPEED = tex("upg_speed.png");
    public static final ResourceLocation UPG_EFFICIENCY = tex("upg_eff.png");
    public static final ResourceLocation UPG_CAPACITY = tex("upg_cap.png");
    public static final ResourceLocation UPG_STABILIZER = tex("upg_stab.png");

    // Pilot machine focal hardware sprites (1:1 native pixel scale)
    public static final ResourceLocation COAL_PROCESS = tex("coal_process.png");
    public static final ResourceLocation TURBINE_ROTOR = tex("turbine_rotor.png");
    public static final ResourceLocation SOLAR_WAFER_GRID = tex("solar.png");
    public static final ResourceLocation SOLAR_SUN = tex("sun.png");
    public static final ResourceLocation REFINERY_PROCESS = tex("refinery_process.png");
    public static final ResourceLocation CIRCUIT_PCB = tex("circuit_pcb_v7.png");
    public static final ResourceLocation OXYGEN_COLLECTOR = tex("o2_coll.png");
    public static final ResourceLocation OXYGEN_FAN = tex("o2_fan.png");

    private GCGuiSprites() {
    }

    private static ResourceLocation tex(String file) {
        return Constant.id(PREFIX + file);
    }
}
