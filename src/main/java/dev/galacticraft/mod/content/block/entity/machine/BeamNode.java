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

package dev.galacticraft.mod.content.block.entity.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * Shared contract for Galacticraft 5 wireless optical power nodes
 * ({@link BeamReceiverBlockEntity} and {@link BeamReflectorBlockEntity}).
 */
public interface BeamNode {
    @Nullable BlockPos getTargetPos();

    void setTargetPos(@Nullable BlockPos target);

    Vec3 getApertureWorldPos();

    boolean isBeamRenderActive();

    LaserWavelength getRenderedWavelength();

    @Nullable Vec3 getBeamRenderEndPos();

    long getLastTransferredGj();

    /**
     * Receives optical power from an upstream emitter or reflector and either stores/injects it
     * (receiver) or forwards it to the next node (reflector) with cycle protection.
     *
     * @return amount of optical energy actually accepted/consumed by the chain
     */
    long receiveOpticalBeam(long incomingGj, LaserWavelength wavelength, int hopDepth, Set<BlockPos> visited);
}
