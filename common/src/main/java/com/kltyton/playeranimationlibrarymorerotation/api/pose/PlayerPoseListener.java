package com.kltyton.playeranimationlibrarymorerotation.api.pose;

/**
 * Listener notified whenever PALMore extracts a fresh immutable {@link PlayerPoseSnapshot} (P21 / C12).
 */
@FunctionalInterface
public interface PlayerPoseListener {
    void onPoseExtracted(PlayerPoseSnapshot snapshot);
}
