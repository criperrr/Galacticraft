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

import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

/**
 * The twelve clickable physical workbenches across the four {@code vertical_11x11} Campus Labs
 * (three distinct stations per laboratory).
 */
public enum CampusLabWorkbenchType {
    NE_CHARACTERIZATION("ne_characterization", CampusLabType.ENGINEERING_ANNEX, "campus_lab.galacticraft.workbench.ne_characterization"),
    NE_TUNING("ne_tuning", CampusLabType.ENGINEERING_ANNEX, "campus_lab.galacticraft.workbench.ne_tuning"),
    NE_WEIBULL("ne_weibull", CampusLabType.ENGINEERING_ANNEX, "campus_lab.galacticraft.workbench.ne_weibull"),

    NW_OPTICAL("nw_optical", CampusLabType.CLEANROOM_PAYLOAD, "campus_lab.galacticraft.workbench.nw_optical"),
    NW_TVAC("nw_tvac", CampusLabType.CLEANROOM_PAYLOAD, "campus_lab.galacticraft.workbench.nw_tvac"),
    NW_ASTROBIOLOGY("nw_astrobiology", CampusLabType.CLEANROOM_PAYLOAD, "campus_lab.galacticraft.workbench.nw_astrobiology"),

    SE_PROPELLANT_MIXER("se_propellant_mixer", CampusLabType.PROPELLANT_BUNKER, "campus_lab.galacticraft.workbench.se_propellant_mixer"),
    SE_GCMS_STATIC_FIRE("se_gcms_static_fire", CampusLabType.PROPELLANT_BUNKER, "campus_lab.galacticraft.workbench.se_gcms_static_fire"),
    SE_SUBCOOLING("se_subcooling", CampusLabType.PROPELLANT_BUNKER, "campus_lab.galacticraft.workbench.se_subcooling"),

    SW_HOVER_RD("sw_hover_rd", CampusLabType.CRAWLER_GSE_BAY, "campus_lab.galacticraft.workbench.sw_hover_rd"),
    SW_CNC("sw_cnc", CampusLabType.CRAWLER_GSE_BAY, "campus_lab.galacticraft.workbench.sw_cnc"),
    SW_HYDRAULIC_PIT("sw_hydraulic_pit", CampusLabType.CRAWLER_GSE_BAY, "campus_lab.galacticraft.workbench.sw_hydraulic_pit");

    private final String id;
    private final CampusLabType lab;
    private final String translationKey;

    CampusLabWorkbenchType(String id, CampusLabType lab, String translationKey) {
        this.id = id;
        this.lab = lab;
        this.translationKey = translationKey;
    }

    public String id() {
        return this.id;
    }

    public CampusLabType lab() {
        return this.lab;
    }

    public String translationKey() {
        return this.translationKey;
    }

    public static @Nullable CampusLabWorkbenchType byId(@Nullable String id) {
        if (id == null || id.isEmpty()) {
            return null;
        }
        for (CampusLabWorkbenchType value : values()) {
            if (value.id.equals(id)) {
                return value;
            }
        }
        return null;
    }

    public static List<CampusLabWorkbenchType> forLab(CampusLabType lab) {
        return Arrays.stream(values()).filter(v -> v.lab == lab).toList();
    }
}
