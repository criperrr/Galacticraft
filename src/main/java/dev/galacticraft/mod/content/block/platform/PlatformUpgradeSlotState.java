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

import dev.galacticraft.api.platform.PlatformUpgradeFamily;
import dev.galacticraft.api.platform.PlatformUpgradeTier;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Persistent state of a single upgrade socket on a formed rocket platform, including
 * its installed or under-construction adaptive upgrade family, tier, and timed work progress.
 */
public final class PlatformUpgradeSlotState {
    public enum WorkState {
        EMPTY("empty"),
        INSTALLING("installing"),
        INSTALLED("installed"),
        REMOVING("removing");

        private final String serializedName;

        WorkState(String serializedName) {
            this.serializedName = serializedName;
        }

        public String serializedName() {
            return this.serializedName;
        }

        public static WorkState byName(@Nullable String name) {
            if (name != null) {
                for (WorkState value : values()) {
                    if (value.serializedName.equals(name)) {
                        return value;
                    }
                }
            }
            return EMPTY;
        }
    }

    private static final String TAG_FAMILY = "Family";
    private static final String TAG_TIER = "Tier";
    private static final String TAG_STATE = "State";
    private static final String TAG_PROGRESS = "Progress";
    private static final String TAG_TOTAL = "Total";

    private @Nullable PlatformUpgradeFamily family;
    private @Nullable PlatformUpgradeTier tier;
    private @NotNull WorkState workState = WorkState.EMPTY;
    private int workProgressTicks;
    private int workTotalTicks;

    public @Nullable PlatformUpgradeFamily family() {
        return this.family;
    }

    public @Nullable PlatformUpgradeTier tier() {
        return this.tier;
    }

    public @NotNull WorkState workState() {
        return this.workState;
    }

    public int workProgressTicks() {
        return this.workProgressTicks;
    }

    public int workTotalTicks() {
        return this.workTotalTicks;
    }

    public boolean isEmpty() {
        return this.workState == WorkState.EMPTY || this.family == null || this.tier == null;
    }

    public boolean isOperational() {
        return this.workState == WorkState.INSTALLED && this.family != null && this.tier != null;
    }

    public boolean isWorkInProgress() {
        return (this.workState == WorkState.INSTALLING || this.workState == WorkState.REMOVING)
                && this.family != null
                && this.tier != null;
    }

    public float workFraction() {
        if (this.workTotalTicks <= 0) {
            return this.workState == WorkState.INSTALLED ? 1.0F : 0.0F;
        }
        return Math.clamp((float) this.workProgressTicks / (float) this.workTotalTicks, 0.0F, 1.0F);
    }

    public void clear() {
        this.family = null;
        this.tier = null;
        this.workState = WorkState.EMPTY;
        this.workProgressTicks = 0;
        this.workTotalTicks = 0;
    }

    public void setInstalled(@NotNull PlatformUpgradeFamily family, @NotNull PlatformUpgradeTier tier) {
        this.family = family;
        this.tier = tier;
        this.workState = WorkState.INSTALLED;
        this.workProgressTicks = 0;
        this.workTotalTicks = 0;
    }

    public void beginInstall(@NotNull PlatformUpgradeFamily family, @NotNull PlatformUpgradeTier tier, int totalTicks) {
        if (totalTicks <= 0) {
            this.setInstalled(family, tier);
            return;
        }
        this.family = family;
        this.tier = tier;
        this.workState = WorkState.INSTALLING;
        this.workProgressTicks = 0;
        this.workTotalTicks = totalTicks;
    }

    public void beginRemove(int totalTicks) {
        if (this.family == null || this.tier == null) {
            this.clear();
            return;
        }
        this.workState = WorkState.REMOVING;
        this.workProgressTicks = 0;
        this.workTotalTicks = Math.max(0, totalTicks);
    }

    public void restoreInstalled() {
        if (this.family != null && this.tier != null) {
            this.workState = WorkState.INSTALLED;
            this.workProgressTicks = 0;
            this.workTotalTicks = 0;
        } else {
            this.clear();
        }
    }

    /**
     * Advances work by one tick. Returns {@code true} when work reaches completion.
     */
    public boolean tickWork() {
        if (!this.isWorkInProgress()) {
            return false;
        }
        if (this.workTotalTicks <= 0) {
            return true;
        }
        this.workProgressTicks++;
        return this.workProgressTicks >= this.workTotalTicks;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString(TAG_STATE, this.workState.serializedName());
        if (this.family != null) {
            tag.putString(TAG_FAMILY, this.family.getSerializedName());
        }
        if (this.tier != null) {
            tag.putString(TAG_TIER, this.tier.getSerializedName());
        }
        if (this.workProgressTicks > 0) {
            tag.putInt(TAG_PROGRESS, this.workProgressTicks);
        }
        if (this.workTotalTicks > 0) {
            tag.putInt(TAG_TOTAL, this.workTotalTicks);
        }
        return tag;
    }

    public void load(CompoundTag tag) {
        this.clear();
        PlatformUpgradeFamily parsedFamily = PlatformUpgradeFamily.byName(tag.getString(TAG_FAMILY));
        PlatformUpgradeTier parsedTier = PlatformUpgradeTier.byName(tag.getString(TAG_TIER));
        WorkState parsedState = WorkState.byName(tag.getString(TAG_STATE));
        if (parsedFamily == null || parsedTier == null || parsedState == WorkState.EMPTY) {
            return;
        }
        this.family = parsedFamily;
        this.tier = parsedTier;
        this.workState = parsedState;
        this.workTotalTicks = Math.max(0, tag.getInt(TAG_TOTAL));
        this.workProgressTicks = Math.clamp(tag.getInt(TAG_PROGRESS), 0, Math.max(this.workTotalTicks, 0));
    }

    public PlatformUpgradeSlotState copy() {
        PlatformUpgradeSlotState copy = new PlatformUpgradeSlotState();
        copy.family = this.family;
        copy.tier = this.tier;
        copy.workState = this.workState;
        copy.workProgressTicks = this.workProgressTicks;
        copy.workTotalTicks = this.workTotalTicks;
        return copy;
    }
}
