# fpsot-psc-registry

[Français](README.fr.md)

The registry capability of FPSOT, with the Public Sector Capability id `registry`.
It implements a public-sector registry engine as Quarkus extension modules.
The engine keeps filings, derives bitemporal rows, seals each filing and chains it in a transparency log.
The [capability specification](https://fpsot.org/capability/) defines the modules.
The [registry specification](https://fpsot.org/registry/) defines the behavior.

Version 0.1.0 is the proof of concept of the capability specification.
Its status is `experimental`.
The reference documentation is in `docs/`, in English and in French.

## Coordinates

The group id is `org.fpsot.psc.registry`, and every module shares one version.
Until 0.1.0 reaches Maven Central, build the modules from source with `./mvnw -B -T 8 install -DskipTests`.

Import the BOM of the capability after `quarkus-bom`, under CAP-302:

```xml
<dependencyManagement>
  <dependencies>
    <dependency>
      <groupId>io.quarkus.platform</groupId>
      <artifactId>quarkus-bom</artifactId>
      <version>3.40.2.1</version>
      <type>pom</type>
      <scope>import</scope>
    </dependency>
    <dependency>
      <groupId>org.fpsot.psc.registry</groupId>
      <artifactId>fpsot-psc-registry-bom</artifactId>
      <version>0.1.0</version>
      <type>pom</type>
      <scope>import</scope>
    </dependency>
  </dependencies>
</dependencyManagement>
```

## Modules

`tools/matrixgen` generates this matrix from the properties of each module POM (CAP-603, CAP-800).
`scripts/check-matrix.py` compares it with the POMs.

<!-- matrixgen:begin -->
| Kind | Artifact | Status | Native since |
|---|---|---|---|
| model | `fpsot-psc-registry-model` | experimental | 0.1.0 |
| rules | `fpsot-psc-registry-rules` | experimental | 0.1.0 |
| api | `fpsot-psc-registry-api` | experimental | 0.1.0 |
| runtime | `fpsot-psc-registry-runtime` | experimental | 0.1.0 |
| deployment | `fpsot-psc-registry-deployment` | experimental | 0.1.0 |
| client | `fpsot-psc-registry-client` | experimental | 0.1.0 |
| bom | `fpsot-psc-registry-bom` | experimental | JVM only |
<!-- matrixgen:end -->

The reference assembly `fpsot-psc-registry-app`, the test capability `notice` and the documentation module are not published.

## Getting started: embedded mode

In embedded mode the registry runs inside your Quarkus application.
Add the runtime module; Quarkus adds the deployment module on its own.

```xml
<dependency>
  <groupId>org.fpsot.psc.registry</groupId>
  <artifactId>fpsot-psc-registry-runtime</artifactId>
</dependency>
```

The application owns the datasource, the persistence unit and the migrations of the capability (CAP-401):

```properties
quarkus.datasource.registry.db-kind=postgresql
quarkus.datasource.registry.jdbc.url=${REGISTRY_DB_URL}
quarkus.datasource.registry.username=${REGISTRY_DB_USER}
quarkus.datasource.registry.password=${REGISTRY_DB_PASSWORD}
quarkus.hibernate-orm.registry.datasource=registry
quarkus.hibernate-orm.registry.packages=org.fpsot.psc.registry.runtime.entity
quarkus.hibernate-orm.registry.database.default-schema=registry
quarkus.hibernate-orm.registry.schema-management.strategy=validate
quarkus.flyway.registry.locations=db/migration/registry
quarkus.flyway.registry.schemas=registry
%dev,test.quarkus.flyway.registry.migrate-at-start=true
fpsot.registry.register-codes=pleasure-craft-licenses
```

The REST API is under `/registry/v1`, and its OpenAPI document is at `/registry/v1/openapi`.
The data lives in the schema `registry` of PostgreSQL.
The capability writes its events to its own outbox table, `registry.outbox_event`.
Your application relays them; the reference assembly shows one relay, `OutboxRelay`.

Every route under `/registry/v1` needs an authenticated caller.
Without one it answers 401, or 403 when the assembly has no authentication mechanism at all.
Put the API behind an authenticating layer that produces a Quarkus `SecurityIdentity`: OIDC, mutual TLS or a gateway.
Under REG-025, the registry takes the actor and its roles from that identity, never from a request body.
The capability ships no user and no authentication mechanism.
The test build of the reference assembly adds synthetic users from a properties file, with Basic authentication.

The `prod` profile never migrates on its own.
On the first start of a production build, set `QUARKUS_FLYWAY_REGISTRY_MIGRATE_AT_START=true`.
The reference assembly also needs `QUARKUS_FLYWAY_NOTICE_MIGRATE_AT_START=true` for its test capability.

## Getting started: remote mode

In remote mode your application calls a registry that runs in another process.
This recipe is the layout that this release proves: the runtime module stays, inactive, beside the client module.
Build with `fpsot.registry.mode=remote`:

```xml
<dependency>
  <groupId>org.fpsot.psc.registry</groupId>
  <artifactId>fpsot-psc-registry-runtime</artifactId>
</dependency>
<dependency>
  <groupId>org.fpsot.psc.registry</groupId>
  <artifactId>fpsot-psc-registry-client</artifactId>
</dependency>
```

```properties
fpsot.registry.mode=remote
quarkus.rest-client.registry.url=https://registry.example.org
quarkus.datasource.registry.db-kind=postgresql
quarkus.hibernate-orm.registry.datasource=registry
quarkus.hibernate-orm.registry.packages=org.fpsot.psc.registry.runtime.entity
```

The client module provides the port `FilingService`, so your code stays the same in both modes.
Both modes throw `RegistryProblemException` and `RegistryUnavailableException` of the API module.
The mode is a build-time key: a value set at run time changes nothing.
A remote build without `quarkus.rest-client.registry.url` fails at startup.
Each call sends the `Authorization` header of the incoming request, so the registry sees the same identity.
A call outside an incoming request fails with `RegistryUnavailableException`.

The assembly keys of CAP-401 stay mandatory in remote mode: the datasource `registry` and `quarkus.hibernate-orm.registry.packages`.
The deployment module sets three keys to `false`, so the application needs no registry database:
`quarkus.datasource.registry.active`, `quarkus.hibernate-orm.registry.active` and `quarkus.flyway.registry.active`.
Every path under `/registry/v1` answers 404 in this mode.

An assembly with the client module alone, without the runtime module, is the layout that CAP-507 intends.
This release does not prove that layout.

## Conformance

The capability claims these conformance classes:

- `core` under REG-002 of the registry specification.
- `core`, `service` and `deployable` under CAP-003 of the capability specification.

`scripts/run-conformance.sh` runs the unmodified checker of the registry specification on the REST export of the reference assembly.
It pins the checker at the commit `becbbddc84d9862863d4c7833b23acdd86f4dbbd`, the tag v0.2.0.
`FPSOT_SPEC_REGISTRY` names a local clone for an offline run.

No legal effect is claimed (REG-003).
Conformance shows that a register can produce the records that several laws ask for.
Only the body that keeps a register, with its counsel, can say what its law asks.

No profile of the signed-records log specification is claimed in v0.1.
The seal and the log of this release are a fixture stand-in: SHA-256 over salted canonical JSON and an RFC 6962 tree.
Their checkpoints are not signed.

Embedded mode means a Quarkus application (CAP-506).
The capability does not claim to run embedded in a host that is not a Quarkus application.

## The seven ports and their defaults

The API module declares seven provider types, and the runtime module gives each one a local default:
`PartyDirectory`, `DecisionService`, `SealAndLog`, `AuthorizationEngine`, `CurrentActor`, `EventPublisher` and `Clock`.
`CurrentActor` reads the actor from the Quarkus security identity of the request.
The decision service is a stub that answers `decided` or `not-applicable`.
The authorization engine denies by default and reads a test allow-list.
`DocumentStore` waits for v0.2.

The clock is the system clock.
A test or dev build may set `fpsot.registry.clock=fixed` to get a settable test clock, under TST-029.
A `prod` build with that value fails, and so does a production start.

## Reference assembly

The module `app` is the reference assembly: the target of the integration and conformance tests, never a product.
A build that runs the integration tests activates the Maven profile `it`, which builds the `test` profile of Quarkus.
That build holds test fixtures that set the clock and read the salts, open only when the run time sets `fpsot.app.fixtures=true`.
A build with `-DskipITs` is a `prod` build, without the fixtures.

```shell
./mvnw -B -T 8 -pl app -am verify -Ppodman -Dquarkus.container-image.build=true
./mvnw -B -T 8 -pl app -am verify -Dfpsot.app.mode=remote
```

The first build runs the embedded mode and builds the container image, here with Podman.
The second build runs the remote mode against that image; it fails when the image is absent or stale.
`-Dfpsot.app.allow-missing-image=true` lets the remote tests skip instead.
The integration tests run on `postgres:18`.
`-Dfpsot.test.postgres.image=postgres:17` selects another image.

The remote wiring of the tests is a proof-of-concept simplification.
The server is the embedded test image, and the remote build of the same assembly calls it.
That remote build still holds the runtime module, inactive, because one assembly proves both modes.
CAP-507 asks a remote assembly to leave the runtime module out, and this proof does not show that layout.

The native build runs `native-image` in a pinned Mandrel builder container, then the same tests against the executable.
The second command builds the native `prod` container image.

```shell
./mvnw -B -T 1 -pl app -am verify -Dnative -Ppodman -Dquarkus.container-image.build=false
./mvnw -B -T 1 -pl app -am verify -Dnative -Ppodman -Dquarkus.container-image.build=true -DskipITs
```

## Documentation

`./mvnw -B -T 8 -Pdocs -pl docs -am package -DskipTests` regenerates the configuration reference under `docs/modules/ROOT/partials/config/`.
The Antora component `fpsot-psc-registry` lives in `docs/`.

## Releasing

The workflows under `.github/workflows/` build, check and release this repository.
A release starts with a pull request that changes `release.current-version` in `.github/project.yml`.
That pull request sets every POM to the version and gives `CHANGELOG.md` its section.
The `pre-release` workflow checks it, and `release-prepare` checks `main` again after the merge.
A person then pushes a signed annotated tag `vX.Y.Z`, as VCS-106 asks.
The tag starts the workflows `release-perform`, `native` and `container`.
`container` builds the JVM and native images of `app` as a proof, starts them and pushes nothing.

`release-perform` signs and bundles the published modules, then writes `SHA256SUMS` for every file of the bundle.
It attests every file of the bundle, the aggregate SBOM, the OpenVEX document and `SHA256SUMS`.
It rebuilds from the tag, compares with `artifact:compare`, and creates the GitHub release with those files.
The release notes point to the OpenVEX document and make no claim on vulnerabilities of their own.
It never publishes `app`, the `notice` capability under `app/notice`, or `docs`.
After the release, a pull request sets the POMs to `release.next-version`.

The Maven Central step runs only when the repository variable `CENTRAL_NAMESPACE_VERIFIED` is `true`.
Until the Central Portal verifies the namespace `org.fpsot`, the workflow skips that job.
Once the variable is `true`, a person re-runs the skipped `central` job of the run of the tag.
The `central` job uploads the attested bundle through the Central Portal API and waits until it is published.
It rebuilds nothing and signs nothing, so Maven Central serves the attested files.
A re-run of the whole workflow would sign and attest the files again.
The environment `release` holds `GPG_PRIVATE_KEY` and `GPG_PASSPHRASE`, and `central` holds `CENTRAL_USERNAME` and `CENTRAL_TOKEN`.

## License

Apache-2.0. See `LICENSE` and `NOTICE`.
