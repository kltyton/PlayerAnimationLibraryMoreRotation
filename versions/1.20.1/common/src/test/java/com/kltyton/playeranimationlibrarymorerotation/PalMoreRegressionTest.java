package com.kltyton.playeranimationlibrarymorerotation;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.kltyton.playeranimationlibrarymorerotation.api.capability.PalMoreCapabilities;
import com.kltyton.playeranimationlibrarymorerotation.api.capability.PalMoreCapability;
import com.kltyton.playeranimationlibrarymorerotation.api.diagnostics.PalMoreDiagnostics;
import com.kltyton.playeranimationlibrarymorerotation.api.diagnostics.PalMoreMetricsSnapshot;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.BendSegmentPose;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerBonePose;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerBoneSocket;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerBoneSocketRegistry;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerPoseSnapshot;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.QuaternionTransform;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.SocketWorldPose;
import com.kltyton.playeranimationlibrarymorerotation.client.compat.PalMoreAnimationExtras;
import com.kltyton.playeranimationlibrarymorerotation.client.compat.PalMoreBendResources;
import com.kltyton.playeranimationlibrarymorerotation.client.compat.PalMoreBendyCuboids;
import com.kltyton.playeranimationlibrarymorerotation.client.pose.PlayerPoseCache;
import com.kltyton.playeranimationlibrarymorerotation.client.pose.PlayerPoseExtractor;
import com.kltyton.playeranimationlibrarymorerotation.compat.PalMoreBendState;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Functional and performance regression suite for PALMore 1.3.0 on Minecraft 1.20.1 (C08).
 */
class PalMoreRegressionTest {
    @AfterEach
    void cleanup() {
        PlayerBoneSocketRegistry.clear();
        PlayerPoseCache.instance().clear();
        PalMoreDiagnostics.setEnabled(false);
        PalMoreDiagnostics.reset();
    }

    @Test
    void quaternionTransformRoundTripAndShortestPathSlerp() {
        Quaternionf q = QuaternionTransform.fromEulerZYX(0.45F, -0.75F, 0.30F, new Quaternionf());
        Vector3f euler = QuaternionTransform.toEulerZYX(q, new Vector3f());
        Quaternionf q2 = QuaternionTransform.fromEulerZYX(euler.x, euler.y, euler.z, new Quaternionf());
        assertTrue(Math.abs(q.dot(q2)) > 0.9999F);

        Vector3f from = new Vector3f(0.0F, (float) Math.toRadians(170.0), 0.0F);
        Vector3f to = new Vector3f(0.0F, (float) Math.toRadians(-170.0), 0.0F);
        Vector3f mid = QuaternionTransform.slerpEulerZYX(from, to, 0.5F, new Vector3f());
        Quaternionf midQ = QuaternionTransform.fromEulerZYX(mid);
        Vector3f fwd = new Vector3f(0.0F, 0.0F, 1.0F);
        midQ.transform(fwd);
        assertTrue(fwd.z < -0.99F);

        Quaternionf expected = QuaternionTransform.fromEulerZYX(
                (float) Math.toRadians(25.0),
                (float) Math.toRadians(-45.0),
                (float) Math.toRadians(18.0),
                new Quaternionf()
        );
        Matrix4f scaledMat = new Matrix4f().translation(10.0F, 64.0F, -5.0F).rotate(expected).scale(2.0F, 3.0F, 4.0F);
        Quaternionf extracted = QuaternionTransform.extractNormalizedRotation(scaledMat, new Quaternionf());
        assertTrue(Math.abs(extracted.dot(expected)) > 0.999999F);

        Matrix4f reflectedMat = new Matrix4f().translation(10.0F, 64.0F, -5.0F).rotate(expected).scale(-2.0F, 3.0F, 4.0F);
        Quaternionf extractedReflected = QuaternionTransform.extractNormalizedRotation(reflectedMat, new Quaternionf());
        assertTrue(Math.abs(extractedReflected.dot(expected)) > 0.999999F);
    }

    @Test
    void quadNormalHandlesDegenerateEdgeAndNegativeWinding() {
        Vector3f v0 = new Vector3f(0.0F, 1.0F, 0.0F);
        Vector3f v1 = new Vector3f(1.0F, 1.0F, 0.0F);
        Vector3f v2 = new Vector3f(1.0F, 0.0F, 0.0F);
        Vector3f v3 = new Vector3f(0.0F, 0.0F, 0.0F);
        Vector3f nPos = QuaternionTransform.computeQuadNormal(v0, v1, v2, v3, false, new Vector3f());
        Vector3f nNeg = QuaternionTransform.computeQuadNormal(v0, v1, v2, v3, true, new Vector3f());
        assertEquals(1.0F, nPos.length(), 1.0E-4F);
        assertEquals(-nPos.x, nNeg.x, 1.0E-4F);
        assertEquals(-nPos.y, nNeg.y, 1.0E-4F);
        assertEquals(-nPos.z, nNeg.z, 1.0E-4F);

        Vector3f nCollapsed = QuaternionTransform.computeQuadNormal(v0, v1, v2, new Vector3f(v2), false, new Vector3f());
        assertTrue(Float.isFinite(nCollapsed.x) && Float.isFinite(nCollapsed.y) && Float.isFinite(nCollapsed.z));
        assertEquals(1.0F, nCollapsed.length(), 1.0E-4F);
    }

    @Test
    void molangDynamicExpressionsAndDynamicPivotEvaluateCorrectly() {
        String json = """
                {
                  "bones": {
                    "right_arm": {
                      "bend": {
                        "rotation": {
                          "0.0": ["math.sin(query.anim_time * 90) * 45", "15 + query.anim_time * 30", -20],
                          "1.0": [45, 45, -20]
                        },
                        "position": {
                          "0.0": [0, 0, 0],
                          "1.0": ["query.anim_time * 2", 3, -1]
                        },
                        "scale": {
                          "0.0": [1, 1, 1],
                          "1.0": [1.2, 0.8, 1.1]
                        },
                        "pivot": {
                          "0.0": [0, 2, 0],
                          "1.0": [2, -2, 1]
                        }
                      }
                    }
                  }
                }
                """;
        JsonObject animObj = JsonParser.parseString(json).getAsJsonObject();
        PalMoreAnimationExtras extras = PalMoreBendResources.parseAnimationExtrasForTest(animObj);
        assertFalse(extras.isEmpty());

        // At tick 20 (anim_time = 1.0s): sin(90)*45 deg -> pi/4 rad, posX = 2.0, pivot = (2, -2, 1)
        PalMoreBendState stateAt1s = extras.sampleBend("rightArm", 20.0F);
        assertTrue(stateAt1s.vectorOverride());
        assertTrue(stateAt1s.transformOverride());
        assertTrue(stateAt1s.pivotOverride(), "bend.pivot must be parsed and sampled (P11)");
        assertEquals((float) Math.toRadians(45.0), stateAt1s.bendX(), 1.0E-3F);
        assertEquals((float) Math.toRadians(45.0), stateAt1s.bendY(), 1.0E-3F);
        assertEquals(2.0F, stateAt1s.positionX(), 1.0E-3F);
        assertEquals(2.0F, stateAt1s.pivotX(), 1.0E-3F);
        assertEquals(-2.0F, stateAt1s.pivotY(), 1.0E-3F);

        // Verify backward-compatible 11-arg constructor (AnimCue red line)
        PalMoreBendState legacy = new PalMoreBendState(0.5F, 0.2F, -0.1F, true, 0, 0, 0, 1, 1, 1, false);
        assertEquals(0.5F, legacy.bendX(), 1.0E-6F);
        assertFalse(legacy.pivotOverride());
    }

    @Test
    void continuousBendMeshAndDynamicPivotDeformPredictably() {
        Vector3f lowerEnd = new Vector3f(0.0F, 10.0F, 0.0F);
        Vector3f defaultPivotResult = PalMoreBendyCuboids.deformPointForTest(
                lowerEnd, Direction.UP,
                0.0F, 4.0F, 0.0F, 12.0F,
                (float) Math.toRadians(120.0), (float) Math.toRadians(30.0), 0.0F,
                0.0F, 0.0F, 0.0F,
                1.0F, 1.0F, 1.0F
        );
        Vector3f shiftedPivotResult = PalMoreBendyCuboids.deformPointForTest(
                lowerEnd, Direction.UP,
                0.0F, 6.0F, 0.0F, 12.0F,
                (float) Math.toRadians(120.0), (float) Math.toRadians(30.0), 0.0F,
                0.0F, 0.0F, 0.0F,
                1.0F, 1.0F, 1.0F
        );
        assertTrue(defaultPivotResult.distance(shiftedPivotResult) > 0.5F);

        float linearHalf = 0.25F;
        float smoothExtreme = QuaternionTransform.smoothBendFactor(linearHalf, (float) Math.toRadians(120.0));
        assertTrue(smoothExtreme < linearHalf);
    }

    @Test
    void poseSnapshotSocketsSegmentsCacheAndVelocity() {
        PalMoreDiagnostics.setEnabled(true);
        UUID uuid = UUID.randomUUID();
        Map<String, PlayerBonePose> bones = new LinkedHashMap<>();
        bones.put("right_arm", new PlayerBonePose(
                "right_arm",
                0, 0, 0,
                -0.5F, 0.2F, 0.1F,
                1.0F, 1.0F, 1.0F,
                0.4F,
                0.4F, 0.3F, -0.2F,
                1.0F, 0.5F, 0.0F,
                1.0F, 1.2F, 1.0F,
                0.0F, 1.0F, 0.0F,
                true, true, true
        ));

        PlayerPoseSnapshot frame0 = PlayerPoseExtractor.buildSnapshot(
                42, uuid, 100L, 0.0F, 10.0F, true, false, false,
                10.0, 64.0, -5.0, 90.0F, 1.0F, bones, null
        );
        PlayerPoseCache.instance().put(frame0);

        Matrix4f m1 = frame0.boneWorldMatrix("right_arm").orElseThrow();
        m1.translation(999.0F, 999.0F, 999.0F);
        Matrix4f m2 = frame0.boneWorldMatrix("right_arm").orElseThrow();
        assertNotEquals(999.0F, m2.m30());

        BendSegmentPose armSeg = frame0.bendSegmentPose("right_arm_bend");
        assertNotNull(armSeg);
        assertEquals("right_arm", armSeg.parentBone());
        assertTrue(frame0.socketWorldPose("right_forearm").isPresent());

        PlayerBoneSocket bladeTip = PlayerBoneSocket.ofPixelsDegrees("blade_tip", "right_item", 0, 12, 0, 0, 0, 0);
        PlayerBoneSocketRegistry.register(bladeTip);
        Optional<SocketWorldPose> tipPose = frame0.socketWorldPose("blade_tip");
        assertTrue(tipPose.isPresent());
        assertEquals(1.0, tipPose.get().normal().length(), 1.0E-4);

        assertSame(frame0, PlayerPoseCache.instance().getIfFresh(42, 100L, 0.0F, 10.0F, false));
        PlayerPoseSnapshot frame1 = PlayerPoseExtractor.buildSnapshot(
                42, uuid, 101L, 0.0F, 11.0F, true, false, false,
                11.0, 64.0, -5.0, 90.0F, 1.0F, bones, frame0
        );
        Vec3 vel = frame1.boneWorldVelocity("right_arm");
        assertEquals(1.0, vel.x, 1.0E-3);

        PalMoreMetricsSnapshot metrics = PalMoreDiagnostics.snapshot();
        assertTrue(metrics.enabled());
        assertEquals(1L, metrics.poseCacheHits());
    }

    @Test
    void playOptionsFirstPersonMaskAndCapabilities() {
        PalMoreFirstPersonOptions fp = new PalMoreFirstPersonOptions(true, true, true, false, true, false);
        PalMorePlayOptions opts = PalMorePlayOptions.builder()
                .fadeInTicks(3.0F)
                .fadeOutTicks(5.0F)
                .mirrored(true)
                .firstPersonOptions(fp)
                .build();
        assertEquals(fp, PalMorePlayOptions.decodeFirstPersonMask(opts.encodeFirstPersonMask()));
        var payloadFalse = new com.kltyton.playeranimationlibrarymorerotation.network.payload.PlayerAnimationPayload(
                7,
                new net.minecraft.resources.ResourceLocation("test", "slash"),
                false,
                PalMoreAnimationController.DEFAULT_ID,
                2.0F,
                4.0F,
                true,
                opts.encodeFirstPersonMask(),
                false
        );
        assertFalse(payloadFalse.toPlayOptions().quaternionBlend());
        assertFalse(PalMoreCapabilities.supports(PalMoreCapability.RENDER_STATE_SNAPSHOT));
        assertTrue(PalMoreCapabilities.hasCapability("palmore:playback_fade_and_mirror"));
        assertTrue(PalMoreCapabilities.hasCapability("palmore:cross_library_pose_api"));
    }
}
