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

package dev.galacticraft.mod.client.render.astro.deepsky;

import com.google.gson.annotations.JsonAdapter;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import dev.galacticraft.mod.client.render.astro.AstroRenderUtils;
import dev.galacticraft.mod.client.render.astro.AstroSpyglassManager;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public class Skybox extends DeepskyObject {
    private static final AstroRenderUtils.BufferHelper SHARED_BUFFER = new AstroRenderUtils.BufferHelper(1.0F, 1.0F).texture();
    private static final Matrix4f SCRATCH_MAT = new Matrix4f();
    private static final Quaternionf ROT_ZN_90 = Axis.ZN.rotationDegrees(90.0F);
    private static final Quaternionf ROT_XP_90 = Axis.XP.rotationDegrees(90.0F);
    private static final Quaternionf ROT_XP_180 = Axis.XP.rotationDegrees(180.0F);
    private static final Quaternionf ROT_ZP_90 = Axis.ZP.rotationDegrees(90.0F);
    private static final Quaternionf ROT_XN_90 = Axis.XN.rotationDegrees(90.0F);

    public Textures textures;
    public Textures spyglass;

    @Override
    public double getArea() {
        return 64800.0;
    }

    @Override
    public void render(Matrix4f matrix, float scale, double bonus) {
        this.setupRender((double) scale, bonus);
        Textures textureSet = AstroSpyglassManager.isInUse() && this.spyglass != null ? this.spyglass : this.textures;
        textureSet.ensureResolved();
        Matrix4f base = this.genMatrix(matrix);

        RenderSystem.setShaderTexture(0, textureSet.resolvedPz);
        SHARED_BUFFER.draw(SCRATCH_MAT.set(base));
        RenderSystem.setShaderTexture(0, textureSet.resolvedPy);
        SHARED_BUFFER.draw(SCRATCH_MAT.set(base).rotate(ROT_ZN_90));
        RenderSystem.setShaderTexture(0, textureSet.resolvedPx);
        SHARED_BUFFER.draw(SCRATCH_MAT.set(base).rotate(ROT_XP_90));
        RenderSystem.setShaderTexture(0, textureSet.resolvedNz);
        SHARED_BUFFER.draw(SCRATCH_MAT.set(base).rotate(ROT_XP_180));
        RenderSystem.setShaderTexture(0, textureSet.resolvedNy);
        SHARED_BUFFER.draw(SCRATCH_MAT.set(base).rotate(ROT_ZP_90));
        RenderSystem.setShaderTexture(0, textureSet.resolvedNx);
        SHARED_BUFFER.draw(SCRATCH_MAT.set(base).rotate(ROT_XN_90));
    }

    public static class Textures {
        @JsonAdapter(ResourceLocation.Serializer.class)
        public ResourceLocation pz;
        @JsonAdapter(ResourceLocation.Serializer.class)
        public ResourceLocation nz;
        @JsonAdapter(ResourceLocation.Serializer.class)
        public ResourceLocation py;
        @JsonAdapter(ResourceLocation.Serializer.class)
        public ResourceLocation ny;
        @JsonAdapter(ResourceLocation.Serializer.class)
        public ResourceLocation px;
        @JsonAdapter(ResourceLocation.Serializer.class)
        public ResourceLocation nx;

        private transient ResourceLocation resolvedPz;
        private transient ResourceLocation resolvedNz;
        private transient ResourceLocation resolvedPy;
        private transient ResourceLocation resolvedNy;
        private transient ResourceLocation resolvedPx;
        private transient ResourceLocation resolvedNx;

        private void ensureResolved() {
            if (this.resolvedPz == null && this.pz != null) {
                this.resolvedPz = resolve(this.pz);
                this.resolvedNz = resolve(this.nz);
                this.resolvedPy = resolve(this.py);
                this.resolvedNy = resolve(this.ny);
                this.resolvedPx = resolve(this.px);
                this.resolvedNx = resolve(this.nx);
            }
        }

        private static ResourceLocation resolve(ResourceLocation id) {
            return id == null ? null : id.withPrefix("textures/").withSuffix(".png");
        }
    }
}
