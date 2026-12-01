package com.kltyton.playeranimationlibrarymorerotation.mixin;

import com.kltyton.playeranimationlibrarymorerotation.api.pose.QuaternionTransform;
import com.kltyton.playeranimationlibrarymorerotation.client.compat.PalMoreBendyCuboids;
import io.github.kosmx.bendylib.impl.BendableCuboid;
import io.github.kosmx.bendylib.impl.IVertex;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Replaces bendy-lib's BendableCuboid.Quad#getDirection with a robust post-deformation quad
 * normal calculation (diagonal cross product with collapsed-edge fallback and negative-scale
 * winding correction) for Minecraft 1.20.1 (P13).
 */
@Mixin(value = BendableCuboid.Quad.class, remap = false)
public class BendyCuboidQuadNormalMixin {
    @Shadow
    @Final
    public IVertex[] vertices;

    @Inject(method = "getDirection", at = @At("HEAD"), cancellable = true, remap = false)
    private void palMore$computeDeformedNormal(CallbackInfoReturnable<Vector3f> cir) {
        if (this.vertices == null || this.vertices.length < 4) {
            return;
        }
        boolean flip = PalMoreBendyCuboids.isCurrentRenderInvertedWinding();
        Vector3f normal = QuaternionTransform.computeQuadNormal(
                this.vertices[0].getPos(),
                this.vertices[1].getPos(),
                this.vertices[2].getPos(),
                this.vertices[3].getPos(),
                flip,
                new Vector3f()
        );
        cir.setReturnValue(normal);
    }
}
