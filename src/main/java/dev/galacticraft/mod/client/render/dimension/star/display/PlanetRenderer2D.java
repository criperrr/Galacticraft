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

package dev.galacticraft.mod.client.render.dimension.star.display;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import dev.galacticraft.mod.client.render.dimension.star.GeographicalSolarPosition;
import dev.galacticraft.mod.client.render.dimension.star.data.CelestialBody;
import dev.galacticraft.mod.client.render.dimension.star.data.PlanetData;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Renderer for planets.
 */
public class PlanetRenderer2D implements CelestialBodyRenderer {
    private final GeographicalSolarPosition cameraRenderPosition = GeographicalSolarPosition.getInstance();
    private @Nullable VertexBuffer quadBuffer = null;

    public void close() {
        if (this.quadBuffer != null) {
            VertexBuffer toClose = this.quadBuffer;
            this.quadBuffer = null;
            if (RenderSystem.isOnRenderThread()) {
                toClose.close();
            } else {
                RenderSystem.recordRenderCall(toClose::close);
            }
        }
    }

    @Override
    public void setupBufferPositions(List<CelestialBody> bodies) {
        // This method is intentionally left empty
        // Each planet is rendered individually in the render method
    }

    @Override
    public void render(CelestialBody body, WorldRenderContext worldRenderContext) {
        if (!(body instanceof PlanetData planet)) {
            return;
        }

        // Calculate planet position relative to camera
        double x = planet.getX() - cameraRenderPosition.getX();
        double y = planet.getY() - cameraRenderPosition.getY();
        double z = planet.getZ() - cameraRenderPosition.getZ();
        double distSq = x * x + y * y + z * z;
        if (distSq < 1.0E-8) {
            return;
        }
        double invDist = 1.0 / Math.sqrt(distSq);
        double nx = x * invDist;
        double ny = y * invDist;
        double nz = z * invDist;

        // Calculate right = normalize(n x (0, 1, 0)) = normalize(-nz, 0, nx)
        double rx = -nz;
        double rz = nx;
        double rLenSq = rx * rx + rz * rz;
        if (rLenSq < 1.0E-8) {
            rx = 1.0;
            rz = 0.0;
        } else {
            double invRLen = 1.0 / Math.sqrt(rLenSq);
            rx *= invRLen;
            rz *= invRLen;
        }
        // up = right x n
        double ux = -rz * ny;
        double uy = rz * nx - rx * nz;
        double uz = rx * ny;
        double invULen = 1.0 / Math.max(1.0E-8, Math.sqrt(ux * ux + uy * uy + uz * uz));
        ux *= invULen;
        uy *= invULen;
        uz *= invULen;

        // Apply rotation
        double angle = Math.toRadians(planet.getRotation());
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);

        double rrx = (cos * rx - sin * ux) * planet.getSize();
        double rry = (-sin * uy) * planet.getSize();
        double rrz = (cos * rz - sin * uz) * planet.getSize();

        double rux = (sin * rx + cos * ux) * planet.getSize();
        double ruy = (cos * uy) * planet.getSize();
        double ruz = (sin * rz + cos * uz) * planet.getSize();

        // Create buffer for this planet
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.addVertex((float) (x - rrx - rux), (float) (y - rry - ruy), (float) (z - rrz - ruz)).setUv(0.0F, 0.0F);
        buffer.addVertex((float) (x + rrx - rux), (float) (y + rry - ruy), (float) (z + rrz - ruz)).setUv(1.0F, 0.0F);
        buffer.addVertex((float) (x + rrx + rux), (float) (y + rry + ruy), (float) (z + rrz + ruz)).setUv(1.0F, 1.0F);
        buffer.addVertex((float) (x - rrx + rux), (float) (y - rry + ruy), (float) (z - rrz + ruz)).setUv(0.0F, 1.0F);

        MeshData mesh = buffer.build();
        if (mesh == null) {
            return;
        }
        ShaderInstance shader = GameRenderer.getPositionTexShader();
        if (shader == null) {
            mesh.close();
            return;
        }

        if (this.quadBuffer == null) {
            this.quadBuffer = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
        }

        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, planet.getTexture());
        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        FogRenderer.setupNoFog();
        try {
            this.quadBuffer.bind();
            this.quadBuffer.upload(mesh);
            this.quadBuffer.drawWithShader(
                    worldRenderContext.positionMatrix(),
                    worldRenderContext.projectionMatrix(),
                    shader
            );
            VertexBuffer.unbind();
        } finally {
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
        }
    }

    @Override
    public void renderAll(List<CelestialBody> bodies, WorldRenderContext worldRenderContext) {
        // Render each planet individually with its own texture
        for (CelestialBody body : bodies) {
            if (body instanceof PlanetData) {
                render(body, worldRenderContext);
            }
        }
    }
}