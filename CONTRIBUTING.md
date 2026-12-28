# Contributing

This repository holds `fpsot-psc-registry`, the registry capability of FPSOT.

This repository follows the FPSOT code specification, style edition 2026.

The roles of Maintainer, Editor and Participant are those of `GOVERNANCE.md`.

## Build and test

You need JDK 25 and the Maven Wrapper of this repository.
The code compiles for Java 21.

- `./mvnw verify` builds every module and runs the tests.
- `./mvnw -Dno-format verify` fails on unformatted code.

## Formatter

The build formats the Java sources with the Quarkus formatter settings and sorts the imports.
Run `./mvnw validate` before you commit, then commit the result.

## Commits

- Commit messages follow [Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/).
- Sign every commit.
