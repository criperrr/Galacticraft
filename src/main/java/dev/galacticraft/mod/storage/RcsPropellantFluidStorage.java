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

package dev.galacticraft.mod.storage;

import dev.galacticraft.api.component.GCDataComponents;
import dev.galacticraft.api.fluid.FluidData;
import dev.galacticraft.api.gas.Gases;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantItemStorage;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Item-backed cold-gas propellant storage for {@code EvaRcsTankItem} (SAFER pack).
 * Accepts compressed gaseous Nitrogen ({@code N2}, 100% Isp) or Oxygen ({@code O2}, 70% emergency Isp).
 */
public class RcsPropellantFluidStorage extends SingleVariantItemStorage<FluidVariant> {
    private final long capacity;
    private final boolean allowOxygen;

    public RcsPropellantFluidStorage(ContainerItemContext context, long capacity) {
        this(context, capacity, true);
    }

    public RcsPropellantFluidStorage(ContainerItemContext context, long capacity, boolean allowOxygen) {
        super(context);
        this.capacity = capacity;
        this.allowOxygen = allowOxygen;
    }

    public static boolean isValidPropellant(@NotNull FluidVariant resource) {
        return !resource.isBlank() && (resource.isOf(Gases.NITROGEN) || resource.isOf(Gases.OXYGEN));
    }

    @Override
    protected FluidVariant getBlankResource() {
        return FluidVariant.blank();
    }

    @Override
    protected FluidVariant getResource(ItemVariant currentVariant) {
        var opt = currentVariant.getComponents().get(GCDataComponents.FLUID_DATA);
        FluidData data = opt != null ? opt.orElse(null) : null;
        return data != null && data.amount() > 0L ? data.variant() : FluidVariant.blank();
    }

    @Override
    protected long getAmount(ItemVariant currentVariant) {
        var opt = currentVariant.getComponents().get(GCDataComponents.FLUID_DATA);
        FluidData data = opt != null ? opt.orElse(null) : null;
        return data != null ? data.amount() : 0L;
    }

    @Override
    protected long getCapacity(FluidVariant variant) {
        return this.capacity;
    }

    @Override
    protected ItemVariant getUpdatedVariant(ItemVariant currentVariant, FluidVariant newResource, long newAmount) {
        ItemStack stack = currentVariant.toStack();
        if (newAmount <= 0L || newResource.isBlank()) {
            stack.remove(GCDataComponents.FLUID_DATA);
        } else {
            stack.set(GCDataComponents.FLUID_DATA, new FluidData(newResource, Math.min(newAmount, this.capacity)));
        }
        return ItemVariant.of(stack);
    }

    @Override
    protected boolean canInsert(FluidVariant resource) {
        boolean valid = !resource.isBlank() && (resource.isOf(Gases.NITROGEN) || (this.allowOxygen && resource.isOf(Gases.OXYGEN)));
        return valid && super.canInsert(resource);
    }
}
