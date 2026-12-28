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
Its test fixtures, which set the clock and read the salts, exist only in a build of the `test` profile.
`scripts/run-conformance.sh` runs the checker of the registry specification on its export.
