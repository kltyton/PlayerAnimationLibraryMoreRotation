package com.kltyton.playeranimationlibrarymorerotation.api.capability;

import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Runtime capability query entry point for Minecraft 1.20.1 (C16).
 */
public final class PalMoreCapabilities {
    public static final String API_VERSION = "1.3.0";

    private static final Set<PalMoreCapability> SUPPORTED;
    private static final Set<String> SUPPORTED_IDS;

    static {
        EnumSet<PalMoreCapability> set = EnumSet.allOf(PalMoreCapability.class);
        set.remove(PalMoreCapability.RENDER_STATE_SNAPSHOT);
        SUPPORTED = Collections.unmodifiableSet(set);

        Set<String> ids = new HashSet<>();
        for (PalMoreCapability cap : SUPPORTED) {
            ids.add(cap.id());
            ids.add(cap.name().toLowerCase(Locale.ROOT));
        }
        SUPPORTED_IDS = Collections.unmodifiableSet(ids);
    }

    private PalMoreCapabilities() {
    }

    public static String apiVersion() {
        return API_VERSION;
    }

    public static boolean supports(PalMoreCapability capability) {
        return SUPPORTED.contains(Objects.requireNonNull(capability, "capability"));
    }

    public static boolean hasCapability(String capabilityId) {
        if (capabilityId == null || capabilityId.isBlank()) {
            return false;
        }
        return SUPPORTED_IDS.contains(capabilityId.trim().toLowerCase(Locale.ROOT));
    }

    public static Set<PalMoreCapability> supported() {
        return SUPPORTED;
    }

    public static Set<String> supportedIds() {
        Set<String> ids = new HashSet<>(SUPPORTED.size());
        for (PalMoreCapability cap : SUPPORTED) {
            ids.add(cap.id());
        }
        return Collections.unmodifiableSet(ids);
    }
}
