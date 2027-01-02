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

package dev.galacticraft.mod.tag;

import dev.galacticraft.mod.Constant;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;

public class GCFluidTags {
    public static final TagKey<Fluid> OIL = galacticraftTag("oil");
    public static final TagKey<Fluid> OIL_COMMON = commonTag("oil");
    public static final TagKey<Fluid> FUEL = galacticraftTag("fuel");
    public static final TagKey<Fluid> FUEL_COMMON = commonTag("fuel");
    public static final TagKey<Fluid> SULFURIC_ACID = galacticraftTag("sulfuric_acid");
    public static final TagKey<Fluid> SULFURIC_ACID_COMMON = commonTag("sulfuric_acid");
    public static final TagKey<Fluid> LIQUID_OXYGEN = commonTag("oxygen");
    public static final TagKey<Fluid> LIQUID_HYDROGEN = galacticraftTag("liquid_hydrogen");
    public static final TagKey<Fluid> LIQUID_HYDROGEN_COMMON = commonTag("liquid_hydrogen");
    public static final TagKey<Fluid> LIQUID_METHANE = galacticraftTag("liquid_methane");
    public static final TagKey<Fluid> LIQUID_METHANE_COMMON = commonTag("liquid_methane");
    public static final TagKey<Fluid> MONOPROPELLANT = galacticraftTag("monopropellant");
    public static final TagKey<Fluid> MONOPROPELLANT_COMMON = commonTag("monopropellant");
    public static final TagKey<Fluid> LIQUID_XENON = galacticraftTag("liquid_xenon");
    public static final TagKey<Fluid> LIQUID_XENON_COMMON = commonTag("liquid_xenon");
    public static final TagKey<Fluid> LIQUID_N2O4 = galacticraftTag("liquid_n2o4");
    public static final TagKey<Fluid> LIQUID_N2O4_COMMON = commonTag("liquid_n2o4");
    public static final TagKey<Fluid> LIQUID_NITROGEN = galacticraftTag("liquid_nitrogen");
    public static final TagKey<Fluid> LIQUID_NITROGEN_COMMON = commonTag("liquid_nitrogen");
    public static final TagKey<Fluid> LIQUID_HELIUM = galacticraftTag("liquid_helium");
    public static final TagKey<Fluid> LIQUID_HELIUM_COMMON = commonTag("liquid_helium");
    public static final TagKey<Fluid> LIQUID_ARGON = galacticraftTag("liquid_argon");
    public static final TagKey<Fluid> LIQUID_ARGON_COMMON = commonTag("liquid_argon");
    public static final TagKey<Fluid> LIQUID_KRYPTON = galacticraftTag("liquid_krypton");
    public static final TagKey<Fluid> LIQUID_KRYPTON_COMMON = commonTag("liquid_krypton");
    public static final TagKey<Fluid> OXYGEN = galacticraftTag("oxygen");
    public static final TagKey<Fluid> NON_BREATHABLE = galacticraftTag("non_breathable");
    public static final TagKey<Fluid> FLUID_CANISTER_EXCLUSIONS = galacticraftTag("fluid_canister_exclusions");

    public static TagKey<Fluid> commonTag(String path) {
        return TagKey.create(Registries.FLUID, ResourceLocation.fromNamespaceAndPath(Constant.COMMON_NAMESPACE, path));
    }

    public static TagKey<Fluid> galacticraftTag(String path) {
        return TagKey.create(Registries.FLUID, Constant.id(path));
    }

    public static void register() {
    }
}
