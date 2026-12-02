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

package dev.galacticraft.mod.content.item;

import dev.galacticraft.api.vehicle.SpatialCargoItem;
import dev.galacticraft.mod.content.station.StationModuleType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Spatial cargo item representing a launchable orbital space station module.
 */
public class StationModuleItem extends Item implements SpatialCargoItem {
    private final StationModuleType moduleType;

    public StationModuleItem(StationModuleType moduleType, Properties properties) {
        super(properties.stacksTo(1));
        this.moduleType = moduleType;
    }

    public StationModuleType getModuleType() {
        return this.moduleType;
    }

    @Override
    public int getCargoWidth(@NotNull ItemStack stack) {
        return this.moduleType.cargoWidth();
    }

    @Override
    public int getCargoHeight(@NotNull ItemStack stack) {
        return this.moduleType.cargoHeight();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(
                "tooltip.galacticraft.station_module.footprint",
                this.moduleType.cargoWidth(),
                this.moduleType.cargoHeight()
        ).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable(this.moduleType.descriptionKey()).withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
