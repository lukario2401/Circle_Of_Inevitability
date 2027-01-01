package net.lukario.circleofinevitability.client.spirit_forge.station;

import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The moving parts of each station of the Spirit Forge, by its block id. Without one a station is its block model and the minigame:
 *
 *   StationParts.set("spirit_anvil", (view, pose, collector) -> ...);        // once, in client setup
 */
public final class StationParts {
    private StationParts() {}

    private static final Map<String, StationPart> LOOKS = new ConcurrentHashMap<>();

    public static void set(String station, StationPart look) { LOOKS.put(station, look); }

    public static @Nullable StationPart of(String station) { return LOOKS.get(station); }
}
