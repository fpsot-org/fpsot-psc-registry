// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import org.fpsot.psc.registry.model.DomainPack;
import org.fpsot.psc.registry.model.FilingTypeDeclaration;
import org.fpsot.psc.registry.model.RegisterDeclaration;
import org.fpsot.psc.registry.rules.LoadedProfiles;
import org.fpsot.psc.registry.rules.PackLoader;
import org.fpsot.psc.registry.rules.ProfileLoader;

/**
 * The registers that an application keeps, with their profile declarations and their domain packs.
 *
 * <p>
 * The catalog is loaded once at startup from the locations of {@link RegistryConfig}. A register that the
 * configuration names but no profile declares fails the startup.
 */
public final class RegistryCatalog {

    /** The prefix of a location on the class path. */
    static final String CLASSPATH = "classpath:";

    private final LoadedProfiles profiles;
    private final Map<String, RegisterDeclaration> registers;
    private final Map<String, DomainPack> packs;
    private final String basePath;
    private final String logDomain;

    RegistryCatalog(LoadedProfiles profiles, Map<String, DomainPack> packs, List<String> registerCodes,
            String basePath, String logDomain) {
        this.profiles = Objects.requireNonNull(profiles, "profiles");
        Map<String, RegisterDeclaration> kept = new LinkedHashMap<>();
        for (String code : registerCodes) {
            RegisterDeclaration r = profiles.register(code).orElseThrow(() -> new IllegalStateException(
                    "register " + code + " is named by fpsot.registry.register-codes but no profile declares it"));
            if (!packs.containsKey(r.pack().code())) {
                throw new IllegalStateException("register " + code + " needs the pack " + r.pack().code()
                        + ", which is not loaded");
            }
            kept.put(code, r);
        }
        this.registers = Map.copyOf(kept);
        this.packs = Map.copyOf(packs);
        this.basePath = stripSlash(Objects.requireNonNull(basePath, "basePath"));
        this.logDomain = Objects.requireNonNull(logDomain, "logDomain");
    }

    /**
     * Loads the catalog that a configuration names.
     *
     * @param config the configuration of the capability
     * @return the catalog
     */
    static RegistryCatalog load(RegistryConfig config) {
        List<InputStream> streams = new ArrayList<>();
        try {
            for (String code : profileNames(config.profilesLocation())) {
                streams.add(open(config.profilesLocation(), code + ".yaml"));
            }
            LoadedProfiles loaded = ProfileLoader.loadAll(streams);
            Map<String, DomainPack> packs = new LinkedHashMap<>();
            for (String code : config.registerCodes()) {
                Optional<RegisterDeclaration> r = loaded.register(code);
                if (r.isPresent() && !packs.containsKey(r.get().pack().code())) {
                    try (InputStream in = open(config.packsLocation(), r.get().pack().code() + ".yaml")) {
                        packs.put(r.get().pack().code(), PackLoader.load(in));
                    }
                }
            }
            return new RegistryCatalog(loaded, packs, config.registerCodes(), config.basePath(), config.logDomain());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            for (InputStream in : streams) {
                try {
                    in.close();
                } catch (IOException ignored) {
                    // Closing a stream that was read is best effort.
                }
            }
        }
    }

    /**
     * Returns the catalog of the shipped profiles and packs, with the pleasure-craft register only.
     *
     * @return the default catalog
     */
    static RegistryCatalog defaults() {
        return new RegistryCatalog(ProfileLoader.loadDefaults(),
                Map.of("pleasure-craft", PackLoader.loadDefault("pleasure-craft")), List.of("pleasure-craft-licenses"),
                "/registry", "registry.example.org");
    }

    /**
     * Opens a file at a location, which is a class-path prefix or a directory.
     *
     * @param location the location
     * @param name the file name
     * @return the stream
     * @throws IOException when the file cannot be read
     */
    static InputStream open(String location, String name) throws IOException {
        if (location.startsWith(CLASSPATH)) {
            String path = location.substring(CLASSPATH.length());
            path = path.isEmpty() || path.endsWith("/") ? path + name : path + "/" + name;
            InputStream in = Thread.currentThread().getContextClassLoader().getResourceAsStream(path);
            if (in == null) {
                in = RegistryCatalog.class.getClassLoader().getResourceAsStream(path);
            }
            if (in == null) {
                throw new IOException("no resource " + path + " on the class path");
            }
            return in;
        }
        return Files.newInputStream(Path.of(location).resolve(name));
    }

    private static List<String> profileNames(String location) throws IOException {
        if (location.startsWith(CLASSPATH)) {
            return ProfileLoader.SHIPPED;
        }
        try (Stream<Path> files = Files.list(Path.of(location))) {
            return files.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".yaml")).sorted()
                    .map(n -> n.substring(0, n.length() - ".yaml".length())).toList();
        }
    }

    private static String stripSlash(String path) {
        return path.endsWith("/") ? path.substring(0, path.length() - 1) : path;
    }

    /**
     * Returns the loaded profiles.
     *
     * @return the profiles
     */
    public LoadedProfiles profiles() {
        return profiles;
    }

    /**
     * Returns the codes of the registers that the application keeps.
     *
     * @return the register codes
     */
    public List<String> registerCodes() {
        return List.copyOf(registers.keySet());
    }

    /**
     * Returns the declaration of a register that the application keeps.
     *
     * @param code the register code
     * @return the declaration, or empty when the application does not keep it
     */
    public Optional<RegisterDeclaration> register(String code) {
        return Optional.ofNullable(registers.get(code));
    }

    /**
     * Returns the domain pack of a register.
     *
     * @param register the declaration of the register
     * @return the pack
     */
    public DomainPack pack(RegisterDeclaration register) {
        return packs.get(register.pack().code());
    }

    /**
     * Returns the catalog entry of a filing type in the pack of a register.
     *
     * @param register the declaration of the register
     * @param filingType the code of the filing type
     * @return the entry, or empty when the pack does not know the type
     */
    public Optional<FilingTypeDeclaration> filingType(RegisterDeclaration register, String filingType) {
        return pack(register).filingTypes().stream().filter(t -> t.code().equals(filingType)).findFirst();
    }

    /**
     * Returns the time zone of a register.
     *
     * @param register the declaration of the register
     * @return the zone
     */
    public ZoneId zone(RegisterDeclaration register) {
        return ZoneId.of(register.timeZone());
    }

    /**
     * Returns the CloudEvents source of the events of the capability.
     *
     * @return the base path followed by {@code /v1/filings}
     */
    public String eventSource() {
        return basePath + "/v1/filings";
    }

    /**
     * Returns the name of the log shard of a register for the UTC year of an instant (LOG-032, LOG-035).
     *
     * @param registerCode the register code
     * @param at the instant of the log entry
     * @return the shard origin, such as {@code registry.example.org/pleasure-craft-licenses-2026}
     */
    public String shard(String registerCode, Instant at) {
        return shard(registerCode, at.atZone(ZoneOffset.UTC).getYear());
    }

    /**
     * Returns the name of the log shard of a register for a year.
     *
     * @param registerCode the register code
     * @param year the UTC year
     * @return the shard origin
     */
    public String shard(String registerCode, int year) {
        return logDomain + "/" + registerCode + "-" + year;
    }
}
