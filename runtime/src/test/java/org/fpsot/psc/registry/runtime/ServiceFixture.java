// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.fpsot.psc.registry.api.Actor;
import org.fpsot.psc.registry.api.AuthorizationEngine;
import org.fpsot.psc.registry.api.DecisionResult;
import org.fpsot.psc.registry.api.DecisionService;
import org.fpsot.psc.registry.api.FilingRequest;
import org.fpsot.psc.registry.event.RegistryEvent;
import org.fpsot.psc.registry.model.AuthorityKind;
import org.fpsot.psc.registry.model.FilingAuthority;
import org.fpsot.psc.registry.model.FilingCategory;
import org.fpsot.psc.registry.model.FilingChanges;
import org.fpsot.psc.registry.model.FilingParty;
import org.fpsot.psc.registry.rules.Canonical;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

/** A service on in-memory stores, with the shipped profiles and pack, the fixture parties and a set clock. */
final class ServiceFixture {

    static final String REGISTER = "pleasure-craft-licenses";
    static final String ALEX = "019a1b2c-3d4e-7f01-8a01-000000000101";
    static final Instant SUBMITTED = Instant.parse("2026-06-10T14:00:00Z");
    static final Actor REGISTRAR = new Actor("acct-registrar", Set.of("registrar"));

    final InMemoryStores stores = new InMemoryStores();
    SettableClock clock = new SettableClock(SUBMITTED);
    final List<RegistryEvent> fired = new ArrayList<>();
    final SimpleMeterRegistry meters = new SimpleMeterRegistry();
    RegistryCatalog catalog = RegistryCatalog.defaults();
    DecisionService decisions = request -> new DecisionResult.Decided(UuidV7.next(), "granted");
    AuthorizationEngine authorization = (actor, action, resource) -> actor.roles().contains("registrar");
    /** The actor of the requests, as the security identity would give it; {@code null} for no identity. */
    Actor actor = REGISTRAR;

    /** A replay to use in place of the one of the rules module, or {@code null} for that one. */
    Replayer replay;

    /** Replays the filings of a register, as {@link LocalFilingService#replay} does. */
    interface Replayer {
        org.fpsot.psc.registry.rules.State replay(java.util.List<org.fpsot.psc.registry.model.Filing> held,
                java.util.List<org.fpsot.psc.registry.model.Tombstone> tombstones);
    }

    LocalFilingService service() {
        InMemoryPartyDirectory parties = InMemoryPartyDirectory.load(resource("fixtures/pleasure-craft/parties.json"));
        StandInSealAndLog seals = new StandInSealAndLog(stores, stores, catalog, clock);
        OutboxEventPublisher publisher = new OutboxEventPublisher(stores, catalog, clock);
        if (replay != null) {
            return new LocalFilingService(catalog, stores, stores, stores, stores, parties,
                    request -> decisions.decide(request), seals,
                    (a, action, resource) -> authorization.allow(a, action, resource),
                    () -> java.util.Optional.ofNullable(actor), publisher, clock, fired::add,
                    new RegistryMetrics(meters)) {
                @Override
                org.fpsot.psc.registry.rules.State replay(org.fpsot.psc.registry.model.DomainPack pack,
                        java.time.ZoneId zone, java.util.List<org.fpsot.psc.registry.model.Filing> held,
                        java.util.List<org.fpsot.psc.registry.model.Tombstone> tombstones) {
                    return replay.replay(held, tombstones);
                }
            };
        }
        return new LocalFilingService(catalog, stores, stores, stores, stores, parties, request -> decisions.decide(request),
                seals, (a, action, resource) -> authorization.allow(a, action, resource),
                () -> java.util.Optional.ofNullable(actor), publisher, clock,
                fired::add, new RegistryMetrics(meters));
    }

    /** A license issue for Alex, with an asset, an owner group and a license whose validity the register sets. */
    static FilingRequest licenseIssue() {
        String changes = """
                {"opens": {
                  "assets": [{"id": "019a1b2c-3d4e-7f02-8a02-000000000201", "assetKind": "pleasure-craft",
                    "identifiers": [{"scheme": "hull-serial-number", "value": "EXA 12354 B626",
                      "searchKey": "EXA12354B626"}],
                    "propulsion": "engine", "enginePowerKw": "67.1", "lengthMeters": "5.80"}],
                  "ownerGroups": [{"id": "019a1b2c-3d4e-7f03-8a03-000000000301",
                    "assetId": "019a1b2c-3d4e-7f02-8a02-000000000201", "tenancy": "sole",
                    "interest": {"numerator": 1, "denominator": 1},
                    "members": [{"partyId": "019a1b2c-3d4e-7f01-8a01-000000000101"}]}],
                  "entitlements": [{"id": "019a1b2c-3d4e-7f04-8a04-000000000401",
                    "entitlementClass": "pleasure-craft-license",
                    "number": {"scheme": "pleasure-craft-license-number", "value": "EX 000001",
                      "searchKey": "EX000001"},
                    "validity": {"start": "2026-06-10"}, "lifecycleState": "active",
                    "parties": [{"partyId": "019a1b2c-3d4e-7f01-8a01-000000000101", "role": "holder"}],
                    "assetIds": ["019a1b2c-3d4e-7f02-8a02-000000000201"]}]}}
                """;
        try {
            FilingChanges c = Canonical.reader().readValue(changes.getBytes(StandardCharsets.UTF_8),
                    FilingChanges.class);
            return FilingRequest.builder(REGISTER, "license-issue", FilingCategory.CHANGE,
                    Instant.parse("2026-06-10T16:00:00Z"), ALEX,
                    new FilingAuthority(AuthorityKind.OWN_BEHALF, null, null, null))
                    .parties(List.of(new FilingParty(ALEX, "applicant")))
                    .changes(c).build();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Reads the changes of a filing from JSON. */
    static FilingChanges changes(String json) {
        try {
            return Canonical.reader().readValue(json.getBytes(StandardCharsets.UTF_8), FilingChanges.class);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** A request of another type for Alex, on the base of the license issue. */
    static FilingRequest.Builder request(String filingType, FilingCategory category, Instant effectiveAt) {
        return FilingRequest.builder(REGISTER, filingType, category, effectiveAt, ALEX,
                new FilingAuthority(AuthorityKind.OWN_BEHALF, null, null, null))
                .parties(List.of(new FilingParty(ALEX, "applicant")));
    }

    static InputStream resource(String path) {
        InputStream in = ServiceFixture.class.getClassLoader().getResourceAsStream(path);
        if (in == null) {
            throw new IllegalStateException("missing test resource " + path);
        }
        return in;
    }
}
