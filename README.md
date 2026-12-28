# fpsot-psc-registry

The registry capability of FPSOT, with the Public Sector Capability id `registry`.
It implements a public-sector registry engine as Quarkus extension modules.
The [capability specification](https://fpsot.org/capability/) defines the modules.
The [registry specification](https://fpsot.org/registry/) defines the behavior.

## Modules

| Kind | Artifact | Status | Native since |
|---|---|---|---|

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
`scripts/run-conformance.sh` runs the checker of the registry specification on the export of `ConformanceExportIT`.

The native build runs `native-image` in a pinned Mandrel builder container, then the same tests against the executable.
The second command builds the native `prod` container image.

```shell
./mvnw -B -T 1 -pl app -am verify -Dnative -Ppodman -Dquarkus.container-image.build=false
./mvnw -B -T 1 -pl app -am verify -Dnative -Ppodman -Dquarkus.container-image.build=true -DskipITs
```
