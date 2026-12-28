# Instructions for agents

This repository holds `fpsot-psc-registry`, the registry capability of FPSOT.
It is a Quarkus extension with plain Java modules, built as one Maven reactor.

## Build and test

- Use the Maven Wrapper: `./mvnw`. Build on JDK 25; the code compiles for Java 21.
- `./mvnw verify` builds every module and runs the tests.
- `./mvnw -Dno-format verify` fails on unformatted code.
- `scripts/check-native-property.sh` checks the native property of every POM.

## Rules

- Follow the FPSOT code specification, style edition 2026, and the capability specification.
- Never override a version that the Quarkus BOM manages.
- Plain modules (`model`, `rules`, `api`) import no `jakarta.*` or `io.quarkus.*`.
- Each module POM declares exactly one of `fpsot.native.since` or `fpsot.native=jvm-only`; the root declares neither.
- Use constructor injection; never call `CDI.current()`.
- Write the failing test first, then the code.
- Test data is synthetic: identifiers start with `EX`, addresses use `example.org`.
- Put an SPDX header on every source file: `Apache-2.0`.
- Commits follow Conventional Commits and are signed.
