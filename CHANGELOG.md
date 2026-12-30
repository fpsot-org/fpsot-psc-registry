# Changelog

All notable changes to this capability are listed here.
The format follows [Keep a Changelog 1.1.0](https://keepachangelog.com/en/1.1.0/),
and versions follow [Semantic Versioning 2.0.0](https://semver.org/spec/v2.0.0.html).
A breaking change carries the mark **BREAKING** (CAP-801).
A security fix is listed under a `Security` heading with the identifier of its advisory (SEC-062).

## [Unreleased]

## [0.1.0] - 2026-12-30

The first release, on the Quarkus 3.40 stream, and the proof of concept of the capability specification.

### Added

- `fpsot-psc-registry-model`: the data classes generated from the LinkML models of the registry specification, the party model and the data types.
- `fpsot-psc-registry-rules`: the plain-Java rules of replay, terms, deadlines, the canonical form and the chain check, with the pleasure-craft pack and the `core`, `ca-federal` and `ca-qc` profiles.
- `fpsot-psc-registry-api`: the port `FilingService`, the seven provider types `PartyDirectory`, `DecisionService`, `SealAndLog`, `AuthorizationEngine`, `CurrentActor`, `EventPublisher` and `Clock`, the result types, the problem types and members, and the event payloads.
- `fpsot-psc-registry-runtime`: the embedded adapter of `FilingService` with `REQUIRES_NEW` on each operation, a `@DefaultBean @Priority(1000)` default for each provider type, the REST API under `/registry/v1` with `Idempotency-Key`, the schema `registry` and its seven migrations, the outbox table `registry.outbox_event`, a readiness check, meters and the configuration mapping under `fpsot.registry.`.
- Every route under `/registry/v1` needs a security identity. Under REG-025, the actor and its roles come from it, never from a request body. The API must sit behind OIDC, mutual TLS or a gateway. The capability ships no user and no mechanism.
- Under REG-043, each completion inserts the versions that it opens and closes the versions that it replaces, with their record times. Reads replay the filings.
- A registry that cannot answer gives the problem type `unavailable` with the status 503, under API-032.
- `fpsot-psc-registry-deployment`: the build checks of the mode, the missing provider and the fixed clock, the remote-mode defaults of the three `active` keys, and the native registration of resources and run-time initialized classes.
- `fpsot-psc-registry-client`: the remote adapter of `FilingService` over REST, with timeouts, a circuit breaker, retries on idempotent calls only and the same exceptions as the embedded mode. It sends the `Authorization` header of the incoming request. A remote build without the address of the registry fails at startup.
- `fpsot-psc-registry-bom`: the bill of materials of the published modules, imported after `quarkus-bom`.
- The reference assembly `fpsot-psc-registry-app`, not published, with synthetic users in its test build only, the synthetic second capability `notice`, the outbox relay, the business records, the conformance export and the native build.
- `scripts/run-conformance.sh`, `scripts/check-native-property.sh`, `scripts/check-matrix.py`, `tools/bomcheck` and `tools/matrixgen`.
- The GitHub Actions workflows `build`, `security`, `native`, `container`, `pre-release`, `release-prepare` and `release-perform`, with `.github/project.yml` and `zizmor.yml`.
- `scripts/check-spdx.sh`, `scripts/check-gherkin.py`, `scripts/check-release-version.sh`, `scripts/release-vex.sh`, and `scripts/check-release-tag.sh` from the shared workflows.
- The system property `fpsot.test.postgres.image` of the integration tests, `postgres:18` by default, for the PostgreSQL 17 and 18 runs.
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

The release workflow produces the PGP signatures, the aggregate SBOM, the provenance attestations and the OpenVEX document of each release.
They are not part of the proof-of-concept demonstrations.

### Deferred to v0.2

- `DocumentStore`, the eighth provider type.
- A signed checkpoint and a profile of the signed-records log specification; the seal and log stay a fixture stand-in.
- A remote assembly without the runtime module, under CAP-507, and a remote proof with two separate assemblies.
- The `servers` entry of the OpenAPI document, under API-019.
- The activity-key scheme of OBS-071 for the business records.
- A warning when `fpsot.registry.mode` is set at run time, where it has no effect.
- The checkpoint is published only when a client reads the log.
- The Maven profile `it` is keyed on `skipITs`, so `-DskipITs=false` skips the fixtures.
- The Sigstore bundles of CAP-700, a SHOULD. The release signs with PGP only.
- The shared code release workflow of COD-804. The local release workflow gives SLSA Build Level 2, not 3.
- A visibility gate on the snapshot and filing reads of a closed register; v0.1 gates the extract views only, under REG-012.
- A problem body on the 401 and 403 answers of the security layer, under API-030.
- A failing `dependency:analyze-only`: it only reports, since each Quarkus extension would need a declared list and an ignore list.
- OpenSSF Scorecard, under COD-806.
- The link check of the documentation. The docs job builds Antora with warnings as failures.
- The other file checks of report §6: editorconfig-checker, yamllint, check-jsonschema and sqlfluff.
- The cap of 100 lines on each script.
- A secret scan in CI.
- A run of the test suite against the built container image. The container workflow checks its labels and user, starts it beside PostgreSQL and pushes no image.
- The aggregate SBOM in CycloneDX 1.7, under CAP-701. `cyclonedx-maven-plugin` 2.9.3 writes version 1.6.
- The registry specification patch list: the `state.changed` event of a destruction fails the REG-102 check of the checker, the CloudEvents `source` of the fixture omits the base path, and the allowed payment and review transitions of REG-024.

[Unreleased]: https://github.com/fpsot-org/fpsot-psc-registry/compare/v0.1.0...HEAD
[0.1.0]: https://github.com/fpsot-org/fpsot-psc-registry/releases/tag/v0.1.0
