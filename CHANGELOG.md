# Changelog

All notable changes to this capability are listed here.
The format follows [Keep a Changelog 1.1.0](https://keepachangelog.com/en/1.1.0/),
and versions follow [Semantic Versioning 2.0.0](https://semver.org/spec/v2.0.0.html).
A breaking change carries the mark **BREAKING** (CAP-801).
A security fix is listed under a `Security` heading with the identifier of its advisory (SEC-062).

## [Unreleased]

The content of the first release, 0.1.0, on the Quarkus 3.40 stream, and the proof of concept of the capability specification.
The release turns this section into `[0.1.0]` with its date.

### Added

- `fpsot-psc-registry-model`: the data classes generated from the LinkML models of the registry specification, the party model and the data types.
- `fpsot-psc-registry-rules`: the plain-Java rules of replay, terms, deadlines, the canonical form and the chain check, with the pleasure-craft pack and the `core`, `ca-federal` and `ca-qc` profiles.
- `fpsot-psc-registry-api`: the port `FilingService`, the six provider types `PartyDirectory`, `DecisionService`, `SealAndLog`, `AuthorizationEngine`, `EventPublisher` and `Clock`, the result types, the problem types and members, and the event payloads.
- `fpsot-psc-registry-runtime`: the embedded adapter of `FilingService` with `REQUIRES_NEW` on each operation, a `@DefaultBean @Priority(1000)` default for each provider type, the REST API under `/registry/v1` with `Idempotency-Key`, the schema `registry` and its six migrations, the outbox table `registry.outbox_event`, a readiness check, meters and the configuration mapping under `fpsot.registry.`.
- `fpsot-psc-registry-deployment`: the build checks of the mode, the missing provider and the fixed clock, the remote-mode defaults of the three `active` keys, and the native registration of resources and run-time initialized classes.
- `fpsot-psc-registry-client`: the remote adapter of `FilingService` over REST, with timeouts, a circuit breaker, retries on idempotent calls only and the same exceptions as the embedded mode.
- `fpsot-psc-registry-bom`: the bill of materials of the published modules, imported after `quarkus-bom`.
- The reference assembly `fpsot-psc-registry-app`, not published, with the synthetic second capability `notice`, the outbox relay, the business records, the conformance export and the native build.
- `scripts/run-conformance.sh`, `scripts/check-native-property.sh`, `scripts/check-matrix.py`, `tools/bomcheck` and `tools/matrixgen`.
- The documentation in English and French: the README, the Antora component in `docs/`, the configuration reference, `SECURITY.md`, `publiccode.yml` and the proof-of-concept report.

### Proof-of-concept verdicts

The proof of concept ran the eight demonstrations of CAP-903 on Quarkus 3.40.2.1.
The page `proof-of-concept.adoc` of the documentation holds the observed messages and the full verdict table.

- Confirmed: CAP-105 on the build failure, CAP-200 to CAP-202, CAP-205 on order, CAP-206 and CAP-501 with `enableIfMissing`, CAP-208, CAP-400 to CAP-402, CAP-404, CAP-405, CAP-408, CAP-502 with a wrong citation, CAP-505 with the wording change of one build per mode, CAP-602 to CAP-604, CAP-902.
- Contradicted or changed: CAP-105 on the mechanism, CAP-203 on the build item, CAP-205 on alternatives in a chain, CAP-407 on a build-time root, CAP-500 on port and provider type, CAP-606 on the embedded SBOM of Mandrel 25.0.5.1, CAP-607 on the non-root user of `ubi-minimal`.
- Partly shown: CAP-410, with the outbox of the registry and one relay; CAP-507, with the runtime module present and inactive in remote mode.
- Not run: CAP-403, whose duplicate gate stays on; CAP-503, whose annotations are present on the client but whose effect no test exercised.
- Stated, with no test: CAP-506, in the README and on the requirements page.
- Open: CAP-409, CAP-500 on pool cost, CAP-508, CAP-701, CAP-704.

The release workflow produces the signatures, the Sigstore bundles, the aggregate SBOM, the provenance and the VEX document of each release.
They are not part of the proof-of-concept demonstrations.

### Deferred to v0.2

- `DocumentStore`, the seventh provider type.
- A signed checkpoint and a profile of the signed-records log specification; the seal and log stay a fixture stand-in.
- A remote assembly without the runtime module, under CAP-507, and a remote proof with two separate assemblies.
- The `servers` entry of the OpenAPI document, under API-019.
- A 503 problem type for `RegistryUnavailableException`, which answers 500 under API-032.
- The activity-key scheme of OBS-071 for the business records.
- A warning when `fpsot.registry.mode` is set at run time, where it has no effect.
- The checkpoint is published only when a client reads the log.
- The Maven profile `it` is keyed on `skipITs`, so `-DskipITs=false` skips the fixtures.
- The registry specification patch list: the `state.changed` event of a destruction fails the REG-102 check of the checker, the CloudEvents `source` of the fixture omits the base path, and the allowed payment and review transitions of REG-024.

[Unreleased]: https://github.com/fpsot-org/fpsot-psc-registry/commits/main
