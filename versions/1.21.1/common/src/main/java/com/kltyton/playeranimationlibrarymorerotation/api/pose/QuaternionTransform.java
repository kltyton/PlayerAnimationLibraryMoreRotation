package com.kltyton.playeranimationlibrarymorerotation.api.pose;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * Pure-math quaternion and local transform utilities following the unified C04 ZYX Euler
 * and right-handed quaternion conventions (P10).
 */
public final class QuaternionTransform {
    private static final float EPSILON = 1.0E-6F;

    private QuaternionTransform() {
    }

    /** Builds a unit quaternion from PAL / Minecraft ModelPart ZYX Euler angles in radians. */
    public static Quaternionf fromEulerZYX(float rotX, float rotY, float rotZ, Quaternionf dest) {
        Quaternionf out = dest == null ? new Quaternionf() : dest;
        return out.rotationZYX(sanitize(rotZ), sanitize(rotY), sanitize(rotX)).normalize();
    }

    public static Quaternionf fromEulerZYX(Vector3fc eulerRadians) {
        if (eulerRadians == null) {
            return new Quaternionf();
        }
        return fromEulerZYX(eulerRadians.x(), eulerRadians.y(), eulerRadians.z(), new Quaternionf());
    }

    /** Extracts ZYX Euler angles (radians) matching {@code Rz(z) * Ry(y) * Rx(x)}, immune to JOML version quirks. */
    public static Vector3f toEulerZYX(Quaternionfc rotation, Vector3f dest) {
        Vector3f out = dest == null ? new Vector3f() : dest;
        if (rotation == null) {
            return out.zero();
        }
        Quaternionf q = normalizeSafe(rotation, new Quaternionf());
        double x = q.x;
        double y = q.y;
        double z = q.z;
        double w = q.w;

        double sinY = 2.0 * (w * y - x * z);
        double rotX;
        double rotY;
        double rotZ;
        if (Math.abs(sinY) >= 1.0 - 1.0E-6) {
            rotY = Math.copySign(Math.PI * 0.5, sinY);
            rotX = 0.0;
            rotZ = Math.atan2(-2.0 * (x * y - w * z), 1.0 - 2.0 * (x * x + z * z));
        } else {
            rotY = Math.asin(sinY);
            rotX = Math.atan2(2.0 * (y * z + w * x), 1.0 - 2.0 * (x * x + y * y));
            rotZ = Math.atan2(2.0 * (x * y + w * z), 1.0 - 2.0 * (y * y + z * z));
        }
        out.set(sanitize((float) rotX), sanitize((float) rotY), sanitize((float) rotZ));
        return out;
    }

    /**
     * Shortest-path spherical linear interpolation between two ZYX Euler orientations.
     * Prevents 360-degree flips and gimbal artifacts during animation fade/blending.
     */
    public static Vector3f slerpEulerZYX(Vector3fc fromEuler, Vector3fc toEuler, float alpha, Vector3f dest) {
        float t = clamp01(alpha);
        Vector3f out = dest == null ? new Vector3f() : dest;
        if (t <= EPSILON) {
            return out.set(fromEuler);
        }
        if (t >= 1.0F - EPSILON) {
            return out.set(toEuler);
        }
        Quaternionf qFrom = fromEulerZYX(fromEuler.x(), fromEuler.y(), fromEuler.z(), new Quaternionf());
        Quaternionf qTo = fromEulerZYX(toEuler.x(), toEuler.y(), toEuler.z(), new Quaternionf());
        if (qFrom.dot(qTo) < 0.0F) {
            qTo.set(-qTo.x, -qTo.y, -qTo.z, -qTo.w);
        }
        qFrom.slerp(qTo, t).normalize();
        return toEulerZYX(qFrom, out);
    }

    /** Shortest-path SLERP between two quaternions returning a normalized quaternion. */
    public static Quaternionf slerp(Quaternionfc from, Quaternionfc to, float alpha, Quaternionf dest) {
        float t = clamp01(alpha);
        Quaternionf qFrom = normalizeSafe(from, dest == null ? new Quaternionf() : dest);
        Quaternionf qTo = normalizeSafe(to, new Quaternionf());
        if (qFrom.dot(qTo) < 0.0F) {
            qTo.set(-qTo.x, -qTo.y, -qTo.z, -qTo.w);
        }
        return qFrom.slerp(qTo, t).normalize();
    }

    /**
     * Composes a local 3-axis bend rotation in PALMore's effective mesh/item order:
     * {@code Rz(bendZ) * Ry(bendY) * Rx(bendX)}.
     */
    public static Quaternionf bendQuaternion(float bendX, float bendY, float bendZ, Quaternionf dest) {
        Quaternionf out = dest == null ? new Quaternionf() : dest;
        out.identity();
        if (Math.abs(bendZ) > EPSILON) {
            out.rotateZ(bendZ);
        }
        if (Math.abs(bendY) > EPSILON) {
            out.rotateY(bendY);
        }
        if (Math.abs(bendX) > EPSILON) {
            out.rotateX(bendX);
        }
        return out.normalize();
    }

    /**
     * Extracts a normalized rotation quaternion from a 4x4 transform matrix, accurately removing
     * non-uniform column scaling, handling negative-determinant reflections by flipping local X,
     * applying Gram-Schmidt orthonormalization on sheared bases, and returning identity on
     * degenerate (zero-scale / non-finite) matrices.
     */
    public static Quaternionf extractNormalizedRotation(Matrix4fc matrix, Quaternionf dest) {
        Quaternionf out = dest == null ? new Quaternionf() : dest;
        if (matrix == null) {
            return out.identity();
        }

        float det3 = matrix.determinant3x3();
        if (!Float.isFinite(det3)) {
            return out.identity();
        }

        Vector3f c0 = new Vector3f(matrix.m00(), matrix.m01(), matrix.m02());
        Vector3f c1 = new Vector3f(matrix.m10(), matrix.m11(), matrix.m12());
        Vector3f c2 = new Vector3f(matrix.m20(), matrix.m21(), matrix.m22());

        if (det3 < 0.0F) {
            c0.negate();
        }

        float len0 = c0.length();
        float len1 = c1.length();
        float len2 = c2.length();
        if (!Float.isFinite(len0) || !Float.isFinite(len1) || !Float.isFinite(len2)
                || len0 < EPSILON || len1 < EPSILON || len2 < EPSILON) {
            return out.identity();
        }

        c0.div(len0);
        c1.div(len1);
        c2.div(len2);

        // If the upper 3x3 contains shear (non-orthogonal columns), re-orthonormalize via Gram-Schmidt.
        float d01 = c0.dot(c1);
        float d02 = c0.dot(c2);
        float d12 = c1.dot(c2);
        if (Math.abs(d01) > 1.0E-5F || Math.abs(d02) > 1.0E-5F || Math.abs(d12) > 1.0E-5F) {
            c1.fma(-d01, c0);
            float orthoLen1 = c1.length();
            if (!Float.isFinite(orthoLen1) || orthoLen1 < EPSILON) {
                return out.identity();
            }
            c1.div(orthoLen1);
            c0.cross(c1, c2);
            float orthoLen2 = c2.length();
            if (!Float.isFinite(orthoLen2) || orthoLen2 < EPSILON) {
                return out.identity();
            }
            c2.div(orthoLen2);
        }

        Matrix3f rot = new Matrix3f(
                c0.x, c0.y, c0.z,
                c1.x, c1.y, c1.z,
                c2.x, c2.y, c2.z
        );
        rot.getNormalizedRotation(out);
        return normalizeSafe(out, out);
    }

    /**
     * Computes a robust normalized quad face normal from 4 vertices using diagonal cross product
     * {@code (v2 - v0) x (v3 - v1)} with edge fallback and optional winding flip (P13).
     */
    public static Vector3f computeQuadNormal(
            Vector3fc v0,
            Vector3fc v1,
            Vector3fc v2,
            Vector3fc v3,
            boolean flipWinding,
            Vector3f dest
    ) {
        Vector3f out = dest == null ? new Vector3f() : dest;
        // Diagonal cross product (v2 - v0) x (v3 - v1) equals twice the Newell area vector for any quad,
        // remaining non-zero even when one edge collapses under extreme bending.
        float d1x = v2.x() - v0.x();
        float d1y = v2.y() - v0.y();
        float d1z = v2.z() - v0.z();
        float d2x = v3.x() - v1.x();
        float d2y = v3.y() - v1.y();
        float d2z = v3.z() - v1.z();

        // Match BendableCuboids Quad.getDirection() handedness: (v1 - v3) x (v2 - v3) = -(d1 x d2)/2
        out.set(
                d2y * d1z - d2z * d1y,
                d2z * d1x - d2x * d1z,
                d2x * d1y - d2y * d1x
        );
        float lenSq = out.lengthSquared();
        if (lenSq < 1.0E-12F || !Float.isFinite(lenSq)) {
            // Fallback to triangle (v0, v1, v2)
            float e1x = v1.x() - v0.x();
            float e1y = v1.y() - v0.y();
            float e1z = v1.z() - v0.z();
            out.set(
                    e1y * d1z - e1z * d1y,
                    e1z * d1x - e1x * d1z,
                    e1x * d1y - e1y * d1x
            );
            lenSq = out.lengthSquared();
        }
        if (lenSq < 1.0E-12F || !Float.isFinite(lenSq)) {
            return out.set(0.0F, 1.0F, 0.0F);
        }
        out.div((float) Math.sqrt(lenSq));
        if (flipWinding) {
            out.negate();
        }
        return out;
    }

    /** Smooth C1 hinge weighting curve used by continuous bend mesh deformation (P12). */
    public static float smoothBendFactor(float linearFactor, float bendMagnitudeRadians) {
        float t = clamp01(linearFactor);
        if (t <= 0.0F || t >= 1.0F) {
            return t;
        }
        // Blend gently from linear toward smoothstep as bend exceeds ~45 deg to soften extreme-angle pinch.
        float extremeWeight = clamp01((Math.abs(bendMagnitudeRadians) - 0.7853982F) / 1.3089969F);
        if (extremeWeight <= EPSILON) {
            return t;
        }
        float smooth = t * t * (3.0F - 2.0F * t);
        return t + (smooth - t) * (0.45F * extremeWeight);
    }

    public static float smoothstep01(float value) {
        float t = clamp01(value);
        return t * t * (3.0F - 2.0F * t);
    }

    public static Quaternionf normalizeSafe(Quaternionfc q, Quaternionf dest) {
        Quaternionf out = dest == null ? new Quaternionf() : dest;
        if (q == null) {
            return out.identity();
        }
        out.set(q);
        float lenSq = out.lengthSquared();
        if (!Float.isFinite(lenSq) || lenSq < 1.0E-12F) {
            return out.identity();
        }
        return out.normalize();
    }

    public static float clamp01(float value) {
        if (!Float.isFinite(value) || value <= 0.0F) {
            return 0.0F;
        }
        return Math.min(1.0F, value);
    }

    private static float sanitize(float value) {
        return Float.isFinite(value) ? value : 0.0F;
    }
}
