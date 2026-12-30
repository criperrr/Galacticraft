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

package dev.galacticraft.mod.alloy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

/**
 * Data-driven canonical named alloy definition ({@code data/galacticraft/alloys/canonicals/*.json}).
 */
public record CanonicalAlloySpec(
        @NotNull String id,
        @NotNull String baseMetal,
        @NotNull List<String> dopantIds,
        @NotNull String translationKey,
        @NotNull Optional<ResourceLocation> overrideOutputIngot,
        @NotNull String tierBadge
) {
    public static final Codec<CanonicalAlloySpec> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("id").forGetter(CanonicalAlloySpec::id),
            Codec.STRING.fieldOf("base_metal").forGetter(CanonicalAlloySpec::baseMetal),
            Codec.STRING.listOf().fieldOf("dopants").forGetter(CanonicalAlloySpec::dopantIds),
            Codec.STRING.fieldOf("translation_key").forGetter(CanonicalAlloySpec::translationKey),
            ResourceLocation.CODEC.optionalFieldOf("override_output_ingot").forGetter(CanonicalAlloySpec::overrideOutputIngot),
            Codec.STRING.optionalFieldOf("tier_badge", "T1").forGetter(CanonicalAlloySpec::tierBadge)
    ).apply(instance, CanonicalAlloySpec::new));

    public boolean matches(@NotNull String baseId, @NotNull String dopantId) {
        if (!this.baseMetal.equals(baseId)) {
            return false;
        }
        return this.dopantIds.isEmpty() || this.dopantIds.contains(dopantId);
    }
}
