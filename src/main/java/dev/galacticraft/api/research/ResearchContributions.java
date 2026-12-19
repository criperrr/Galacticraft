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

package dev.galacticraft.api.research;

import com.mojang.serialization.Codec;
import dev.galacticraft.api.APIConstants;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Extensible registration hub for custom research branches, tech-tree node contributions
 * (with automatic radial sector allocation per {@code modId}), and Aerospace Pad OS manual chapters.
 */
@ApiStatus.Experimental
public final class ResearchContributions {
    /**
     * Backward-compatible codec for branch identifiers: bare strings without a colon
     * (such as {@code "metallurgy_machines"}) resolve under {@code galacticraft:},
     * while namespaced IDs (such as {@code "mymod:propulsion"}) preserve their namespace.
     */
    public static final Codec<ResourceLocation> BRANCH_ID_CODEC = Codec.STRING.xmap(
            raw -> raw.indexOf(':') >= 0 ? ResourceLocation.parse(raw) : APIConstants.id(raw),
            id -> APIConstants.MOD_ID.equals(id.getNamespace()) ? id.getPath() : id.toString()
    );

    public record BranchDescriptor(
            @NotNull ResourceLocation id,
            @NotNull String shortLabel,
            @NotNull String displayName,
            int accentColor
    ) {
    }

    public record NodeContribution(
            @NotNull ResourceLocation id,
            @NotNull ResourceLocation branchId,
            int era,
            int spCost,
            @NotNull List<ResourceLocation> prerequisites,
            @NotNull String title,
            @NotNull String summary,
            @NotNull ResourceLocation iconItemId
    ) {
    }

    public record ManualChapterContribution(
            @NotNull ResourceLocation id,
            @NotNull String modId,
            @NotNull String titleKey,
            @NotNull String bodyKey,
            @NotNull ResourceLocation iconItemId
    ) {
    }

    private static final Map<ResourceLocation, BranchDescriptor> CUSTOM_BRANCHES = Collections.synchronizedMap(new LinkedHashMap<>());
    private static final Map<ResourceLocation, NodeContribution> CUSTOM_NODES = Collections.synchronizedMap(new LinkedHashMap<>());
    private static final Map<ResourceLocation, ManualChapterContribution> CUSTOM_CHAPTERS = Collections.synchronizedMap(new LinkedHashMap<>());

    private ResearchContributions() {
    }

    public static void registerBranch(@NotNull BranchDescriptor branch) {
        CUSTOM_BRANCHES.put(branch.id(), branch);
    }

    public static void registerNode(@NotNull NodeContribution node) {
        CUSTOM_NODES.put(node.id(), node);
    }

    public static void registerManualChapter(@NotNull ManualChapterContribution chapter) {
        CUSTOM_CHAPTERS.put(chapter.id(), chapter);
    }

    public static @NotNull Map<ResourceLocation, BranchDescriptor> customBranches() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(CUSTOM_BRANCHES));
    }

    public static @NotNull Map<ResourceLocation, NodeContribution> customNodes() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(CUSTOM_NODES));
    }

    public static @NotNull Map<ResourceLocation, ManualChapterContribution> customChapters() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(CUSTOM_CHAPTERS));
    }

    /**
     * Computes a deterministic automatic sector angle in radians for a given {@code modId}
     * so contributed branches never collide in radial layouts.
     */
    public static double automaticSectorAngle(@NotNull String modId) {
        int hash = Math.abs(modId.hashCode());
        int sector = hash % 12;
        return (sector * (Math.PI * 2.0 / 12.0));
    }
}
