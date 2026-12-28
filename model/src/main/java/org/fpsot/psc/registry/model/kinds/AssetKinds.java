// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model.kinds;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.fpsot.psc.registry.model.Asset;
import org.fpsot.psc.registry.model.PleasureCraft;

/**
 * Maps the asset kind of a domain pack to the Java class that holds its assets.
 *
 * <p>
 * The JSON readers of the rules module and of the client read an {@link Asset} as the class of its
 * {@code assetKind}. The kind {@code pleasure-craft} is known from the start; a pack in another jar registers its own
 * kinds. The class is plain Java, so every module that reads assets shares one registry.
 */
public final class AssetKinds {

    private static final Map<String, Class<? extends Asset>> KINDS = new ConcurrentHashMap<>();

    static {
        KINDS.put("pleasure-craft", PleasureCraft.class);
    }

    private AssetKinds() {
    }

    /**
     * Registers the class of an asset kind, replacing the class that the kind had before.
     *
     * @param kind the code of the asset kind, as the pack writes it
     * @param type the record that holds an asset of that kind
     */
    public static void register(String kind, Class<? extends Asset> type) {
        KINDS.put(Objects.requireNonNull(kind, "kind"), Objects.requireNonNull(type, "type"));
    }

    /**
     * Returns the class of an asset kind, when one is registered.
     *
     * @param kind the code of the asset kind
     * @return the class, or empty when the kind is unknown
     */
    public static Optional<Class<? extends Asset>> lookup(String kind) {
        return Optional.ofNullable(kind == null ? null : KINDS.get(kind));
    }
}
