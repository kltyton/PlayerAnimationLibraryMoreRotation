package com.kltyton.playeranimationlibrarymorerotation.api.capability;

import java.util.Locale;

/**
 * Cross-version runtime capabilities exposed by PlayerAnimationLibraryMoreRotation (C16).
 */
public enum PalMoreCapability {
    /** Native Minecraft RenderState attachment for extracted immutable poses (P01 / C01). */
    RENDER_STATE_SNAPSHOT,
    /** Immutable thread-safe PlayerPoseSnapshot extraction and queries (P02 / P14 / C03). */
    IMMUTABLE_POSE_SNAPSHOT,
    /** Dynamic Molang expression evaluation across 3-axis bend, position, scale, and pivot (P03 / C13). */
    MOLANG_DYNAMIC_BEND,
    /** Smooth 3-axis bend blending and multi-controller channel isolation (P04 / P05). */
    MULTI_AXIS_BEND_BLENDING,
    /** Built-in fade-in, fade-out, interruption blending, and left/right hand mirroring sync. */
    PLAYBACK_FADE_AND_MIRROR,
    /** Quaternion local transform and SLERP rotation blending (P10). */
    QUATERNION_TRANSFORM,
    /** Per-bone dynamic bend pivot track support via bend.pivot (P11). */
    DYNAMIC_BEND_PIVOT,
    /** Continuous hinge-preserving bend mesh deformation at large angles (P12). */
    CONTINUOUS_BEND_MESH,
    /** Post-deformation face normal recomputation and negative-scale winding correction (P13). */
    BEND_NORMAL_UPDATE,
    /** Bend segment local/model/world transform queries (P15). */
    BEND_SEGMENT_TRANSFORM,
    /** Standard and custom-registered 6DoF player bone and item sockets (P16 / C11). */
    BONE_SOCKET_API,
    /** First-person and third-person animation/bend/mirror coordination (P17). */
    FIRST_THIRD_PERSON_SYNC,
    /** Vanilla armor scale/bend alignment and cape/elytra torso-bend inheritance (P07 / P18). */
    EQUIPMENT_AND_WINGS_SYNC,
    /** Public custom armor renderer compatibility hooks (P19). */
    CUSTOM_ARMOR_COMPAT,
    /** Per-entity per-frame pose snapshot caching (P20). */
    POSE_FRAME_CACHE,
    /** Zero-hard-dependency cross-library pose access and listener API (P21 / C10 / C12). */
    CROSS_LIBRARY_POSE_API,
    /** Toggleable zero-overhead runtime diagnostics and performance metrics (C15). */
    DIAGNOSTICS_METRICS;

    private final String id = "palmore:" + name().toLowerCase(Locale.ROOT);

    /** Namespaced capability identifier aligned with sibling ecosystem libraries (e.g. {@code palmore:bone_socket_api}). */
    public String id() {
        return this.id;
    }
}
