package com.kltyton.playeranimationlibrarymorerotation.client.compat;

import com.kltyton.playeranimationlibrarymorerotation.api.diagnostics.PalMoreDiagnostics;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerBonePose;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.QuaternionTransform;
import com.kltyton.playeranimationlibrarymorerotation.compat.PalMoreBendState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.kosmx.bendylib.ModelPartAccessor;
import io.github.kosmx.bendylib.MutableCuboid;
import io.github.kosmx.bendylib.impl.BendableCuboid;
import io.github.kosmx.bendylib.impl.ICuboid;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

/**
 * Layers 3-axis bend rotation, bend-local position/scale, dynamic pivot (P11), continuous bend
 * smoothing (P12), and inverted-winding normal tracking (P13) on top of bendy-lib 4.0.0's
 * BendableCuboid while preserving native playerAnimator 2-parameter bends.
 */
public final class PalMoreBendyCuboids {
    private static final float EPSILON = 1.0E-5F;
    private static final Map<ModelPart, PalMoreBendState> LAST_VECTOR_BEND =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<BendableCuboid, Boolean> INVERTED_WINDING =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final ThreadLocal<Boolean> CURRENT_RENDER_INVERTED =
            ThreadLocal.withInitial(() -> Boolean.FALSE);

    private PalMoreBendyCuboids() {
    }

    public static void applyVectorBend(ModelPart part, PlayerBonePose pose) {
        if (part == null || pose == null) {
            return;
        }
        PalMoreBendState state = new PalMoreBendState(
                pose.hasBendVectorOverride() ? pose.bendX() : pose.nativeBendX(),
                pose.bendY(),
                pose.bendZ(),
                pose.hasBendVectorOverride() || Math.abs(pose.nativeBendX()) > EPSILON,
                pose.bendPosX(),
                pose.bendPosY(),
                pose.bendPosZ(),
                pose.bendScaleX(),
                pose.bendScaleY(),
                pose.bendScaleZ(),
                pose.hasBendTransformOverride(),
                pose.bendPivotX(),
                pose.bendPivotY(),
                pose.bendPivotZ(),
                pose.hasBendPivotOverride()
        );
        applyVectorBend(part, state);
    }

    public static void applyVectorBend(ModelPart part, PalMoreBendState state) {
        boolean hasActive = state.hasActiveBend();
        PalMoreBendState previous = LAST_VECTOR_BEND.get(part);

        if (!hasActive && previous == null) {
            return;
        }

        if (!hasActive) {
            restoreNativeBend(part);
            LAST_VECTOR_BEND.remove(part);
            return;
        }

        int cuboidCount = ModelPartAccessor.getCuboids(part).size();
        int applied = 0;
        for (int index = 0; index < cuboidCount; index++) {
            Optional<MutableCuboid> optional = ModelPartAccessor.optionalGetCuboid(part, index);
            if (optional.isEmpty()) {
                continue;
            }
            MutableCuboid mutable = optional.get();
            if (!mutable.hasMutator("bend")) {
                continue;
            }
            ICuboid activated = mutable.getAndActivateMutator("bend");
            if (activated instanceof BendableCuboid cuboid) {
                applyToCuboid(cuboid, state);
                applied++;
            }
        }

        if (applied == 0) {
            LAST_VECTOR_BEND.remove(part);
        } else {
            LAST_VECTOR_BEND.put(part, state);
            PalMoreDiagnostics.recordExtendedBendApplication();
        }
    }

    public static void clearPartState(ModelPart part) {
        PalMoreBendState previous = LAST_VECTOR_BEND.remove(part);
        if (previous == null) {
            return;
        }
        int cuboidCount = ModelPartAccessor.getCuboids(part).size();
        for (int index = 0; index < cuboidCount; index++) {
            Optional<MutableCuboid> optional = ModelPartAccessor.optionalGetCuboid(part, index);
            if (optional.isEmpty()) {
                continue;
            }
            MutableCuboid mutable = optional.get();
            ICuboid mutator = mutable.getMutator("bend");
            if (mutator instanceof BendableCuboid cuboid) {
                cuboid.applyBend(0.0F, 0.0F);
                INVERTED_WINDING.remove(cuboid);
            }
            mutable.getAndActivateMutator(null);
        }
    }

    public static void enterCuboidRender(BendableCuboid cuboid) {
        CURRENT_RENDER_INVERTED.set(Boolean.TRUE.equals(INVERTED_WINDING.get(cuboid)));
    }

    public static void exitCuboidRender() {
        CURRENT_RENDER_INVERTED.remove();
    }

    public static boolean isCurrentRenderInvertedWinding() {
        return Boolean.TRUE.equals(CURRENT_RENDER_INVERTED.get());
    }

    /**
     * Applies extended arm bend (bendX/Y/Z + bend.position + bend.scale + dynamic bend.pivot)
     * to the held-item PoseStack, replacing playerAnimator's native 2-parameter bend matrix.
     */
    public static void applyArmItemBend(
            PoseStack poseStack,
            PalMoreBendState state,
            float nativeBendAxis,
            float nativeBend
    ) {
        if (!state.hasActiveBend()) {
            return;
        }

        float nativePivotY = 0.25F;
        if (!isZero(nativeBend)) {
            poseStack.translate(0.0F, nativePivotY, 0.0F);
            float axisAngle = -nativeBendAxis;
            Vector3f axisVec = new Vector3f((float) Math.cos(axisAngle), 0.0F, (float) Math.sin(axisAngle));
            poseStack.mulPose(new Quaternionf().rotateAxis(-nativeBend, axisVec));
            poseStack.translate(0.0F, -nativePivotY, 0.0F);
        }

        boolean hasTransform = state.hasNonTrivialTransform();
        boolean hasPivot = state.hasNonTrivialPivot();
        if (hasTransform) {
            poseStack.translate(
                    state.positionX() / 16.0F,
                    -state.positionY() / 16.0F,
                    state.positionZ() / 16.0F
            );
        }

        float pivotX = hasPivot ? state.pivotX() / 16.0F : 0.0F;
        float pivotY = nativePivotY + (hasPivot ? -state.pivotY() / 16.0F : 0.0F);
        float pivotZ = hasPivot ? state.pivotZ() / 16.0F : 0.0F;

        poseStack.translate(pivotX, pivotY, pivotZ);
        if (hasTransform) {
            poseStack.scale(state.scaleX(), state.scaleY(), state.scaleZ());
        }
        if (!isZero(state.bendZ())) {
            poseStack.mulPose(Axis.ZP.rotation(state.bendZ()));
        }
        if (!isZero(state.bendY())) {
            poseStack.mulPose(Axis.YP.rotation(state.bendY()));
        }
        if (!isZero(state.bendX())) {
            poseStack.mulPose(Axis.XP.rotation(state.bendX()));
        }
        poseStack.translate(-pivotX, -pivotY, -pivotZ);
    }

    /** Pure-math helper exposed for JUnit P11/P12 deformation verification. */
    public static Vector3f deformPointForTest(
            Vector3f original,
            Direction bendDirection,
            float pivotX, float pivotY, float pivotZ,
            float height,
            float bendX, float bendY, float bendZ,
            float posX, float posY, float posZ,
            float scaleX, float scaleY, float scaleZ
    ) {
        float halfHeight = Math.max(EPSILON, height * 0.5F);
        float raw = bendDirection == Direction.DOWN
                ? (pivotY - original.y) / halfHeight
                : (original.y - pivotY) / halfHeight;
        float linearFactor = Math.max(0.0F, Math.min(1.0F, raw));
        float magnitude = (float) Math.sqrt(bendX * bendX + bendY * bendY + bendZ * bendZ);
        float factor = QuaternionTransform.smoothBendFactor(linearFactor, magnitude);

        Vector3f vector = new Vector3f(original);
        if (!isZero(bendX)) {
            float dirSign = bendDirection == Direction.DOWN ? -1.0F : 1.0F;
            rotateX(vector, pivotX, pivotY, pivotZ, bendX * factor * dirSign);
        }
        float sx = lerp(1.0F, scaleX, factor);
        float sy = lerp(1.0F, scaleY, factor);
        float sz = lerp(1.0F, scaleZ, factor);
        vector.x = pivotX + (vector.x - pivotX) * sx + posX * factor;
        vector.y = pivotY + (vector.y - pivotY) * sy - posY * factor;
        vector.z = pivotZ + (vector.z - pivotZ) * sz + posZ * factor;
        if (!isZero(bendZ)) {
            rotateZ(vector, pivotX, pivotY, pivotZ, bendZ * factor);
        }
        if (!isZero(bendY)) {
            rotateY(vector, pivotX, pivotY, pivotZ, bendY * factor);
        }
        return vector;
    }

    private static void applyToCuboid(BendableCuboid cuboid, PalMoreBendState state) {
        boolean customPivot = state.hasNonTrivialPivot();
        if (!customPivot) {
            cuboid.applyBend(0.0F, state.bendX());
        } else {
            cuboid.applyBend(0.0F, 0.0F);
        }
        if (!state.hasExtendedDeformation()) {
            INVERTED_WINDING.remove(cuboid);
            return;
        }

        float pivotX = cuboid.getBendX() + (customPivot ? state.pivotX() : 0.0F);
        float pivotY = cuboid.getBendY() + (customPivot ? -state.pivotY() : 0.0F);
        float pivotZ = cuboid.getBendZ() + (customPivot ? state.pivotZ() : 0.0F);
        float height = Math.max(EPSILON, cuboid.bendHeight());
        boolean hasTransform = state.hasNonTrivialTransform();
        float totalMag = (float) Math.sqrt(
                state.bendX() * state.bendX()
                        + state.bendY() * state.bendY()
                        + state.bendZ() * state.bendZ()
        );

        boolean negativeDet = hasTransform && (state.scaleX() * state.scaleY() * state.scaleZ() < 0.0F);
        if (negativeDet) {
            INVERTED_WINDING.put(cuboid, Boolean.TRUE);
        } else {
            INVERTED_WINDING.remove(cuboid);
        }

        cuboid.iteratePositions(pos -> {
            Vector3f original = pos.getOriginalPos();
            float linearFactor = bendSegmentFactor(cuboid, original.y, pivotY, height);
            float factor = QuaternionTransform.smoothBendFactor(linearFactor, totalMag);

            Vector3f vector = customPivot ? new Vector3f(original) : new Vector3f(pos.getPos());
            if (customPivot && !isZero(state.bendX())) {
                float dirSign = cuboid.getBendDirection() == Direction.DOWN ? -1.0F : 1.0F;
                rotateX(vector, pivotX, pivotY, pivotZ, state.bendX() * factor * dirSign);
            }
            if (hasTransform) {
                applyBendOnlyTransform(vector, factor, pivotX, pivotY, pivotZ, state);
            }
            if (!isZero(state.bendZ())) {
                rotateZ(vector, pivotX, pivotY, pivotZ, state.bendZ() * factor);
            }
            if (!isZero(state.bendY())) {
                rotateY(vector, pivotX, pivotY, pivotZ, state.bendY() * factor);
            }
            pos.setPos(vector);
        });
    }

    private static void restoreNativeBend(ModelPart part) {
        int cuboidCount = ModelPartAccessor.getCuboids(part).size();
        for (int index = 0; index < cuboidCount; index++) {
            Optional<MutableCuboid> optional = ModelPartAccessor.optionalGetCuboid(part, index);
            if (optional.isEmpty()) {
                continue;
            }
            MutableCuboid mutable = optional.get();
            ICuboid mutator = mutable.getMutator("bend");
            if (mutator instanceof BendableCuboid cuboid) {
                cuboid.applyBend(cuboid.getBendAxis(), cuboid.getBend());
                INVERTED_WINDING.remove(cuboid);
            }
        }
    }

    private static float bendSegmentFactor(BendableCuboid cuboid, float y, float hingeY, float height) {
        float halfHeight = Math.max(EPSILON, height * 0.5F);
        float raw = cuboid.getBendDirection() == Direction.DOWN
                ? (hingeY - y) / halfHeight
                : (y - hingeY) / halfHeight;
        return Math.max(0.0F, Math.min(1.0F, raw));
    }

    private static void applyBendOnlyTransform(
            Vector3f vector,
            float factor,
            float pivotX,
            float pivotY,
            float pivotZ,
            PalMoreBendState state
    ) {
        float scaleX = lerp(1.0F, state.scaleX(), factor);
        float scaleY = lerp(1.0F, state.scaleY(), factor);
        float scaleZ = lerp(1.0F, state.scaleZ(), factor);

        vector.x = pivotX + (vector.x - pivotX) * scaleX + state.positionX() * factor;
        vector.y = pivotY + (vector.y - pivotY) * scaleY - state.positionY() * factor;
        vector.z = pivotZ + (vector.z - pivotZ) * scaleZ + state.positionZ() * factor;
    }

    private static float lerp(float start, float end, float delta) {
        return start + (end - start) * delta;
    }

    private static void rotateX(Vector3f vector, float pivotX, float pivotY, float pivotZ, float angle) {
        float y = vector.y - pivotY;
        float z = vector.z - pivotZ;
        float sin = (float) Math.sin(angle);
        float cos = (float) Math.cos(angle);
        vector.y = pivotY + y * cos - z * sin;
        vector.z = pivotZ + y * sin + z * cos;
    }

    private static void rotateY(Vector3f vector, float pivotX, float pivotY, float pivotZ, float angle) {
        float x = vector.x - pivotX;
        float z = vector.z - pivotZ;
        float sin = (float) Math.sin(angle);
        float cos = (float) Math.cos(angle);
        vector.x = pivotX + x * cos + z * sin;
        vector.z = pivotZ - x * sin + z * cos;
    }

    private static void rotateZ(Vector3f vector, float pivotX, float pivotY, float pivotZ, float angle) {
        float x = vector.x - pivotX;
        float y = vector.y - pivotY;
        float sin = (float) Math.sin(angle);
        float cos = (float) Math.cos(angle);
        vector.x = pivotX + x * cos - y * sin;
        vector.y = pivotY + x * sin + y * cos;
    }

    private static boolean isZero(float value) {
        return Math.abs(value) <= EPSILON;
    }
}
