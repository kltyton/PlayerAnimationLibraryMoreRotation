package com.kltyton.playeranimationlibrarymorerotation.api.diagnostics;

/**
 * Immutable snapshot of PALMore runtime diagnostics and performance counters (C15).
 */
public record PalMoreMetricsSnapshot(
        boolean enabled,
        long poseExtractions,
        long poseCacheHits,
        long poseCacheMisses,
        long lastExtractionNanos,
        long totalExtractionNanos,
        long extendedBendApplications,
        int cachedEntityCount,
        int activePlaybackTrackers
) {
    public double cacheHitRate() {
        long total = this.poseCacheHits + this.poseCacheMisses;
        return total == 0L ? 0.0 : (double) this.poseCacheHits / (double) total;
    }

    public double averageExtractionMicros() {
        return this.poseExtractions == 0L
                ? 0.0
                : ((double) this.totalExtractionNanos / (double) this.poseExtractions) / 1000.0;
    }
}
