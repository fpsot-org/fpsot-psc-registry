# language: en
# SPDX-License-Identifier: Apache-2.0
# The capability scenarios of the FPSOT capability specification (examples/features), adapted to
# the registry capability and its reference assembly. A scenario that the Quarkus build answers
# reads the result of the extension test of the deployment module that proves it; the others run
# against the launched assembly. Each scenario keeps the tag of its rule (CAP-901), and the French
# version holds the same tags and the same quoted values (TST-032). All data is synthetic.
Feature: Assemble the registry capability so that the Quarkus build answers every question of composition

  @CAP-201
  Scenario: Route 1, back-off: any bean of the same type replaces the default
    Given the capability "registry" at release "0.1.0" with the default "StubDecisionService" exposed as a "@DefaultBean"
    When the extension test "OverrideByDefaultBeanTest" declares a bean of the type "DecisionService"
    Then the extension test "OverrideByDefaultBeanTest" passed

  @CAP-201
  Scenario: Route 2, take-over: a selected alternative wins over two candidates
    Given the capability "registry" at release "0.1.0" with the default "StubDecisionService" exposed as a "@DefaultBean"
    When the extension test "OverrideByAlternativeTest" declares a bean of the type "DecisionService"
    Then the extension test "OverrideByAlternativeTest" passed

  @CAP-202
  Scenario: A tie fails the build instead of picking a jar
    Given the capability "registry" at release "0.1.0" with the default "StubDecisionService" exposed as a "@DefaultBean"
    When the extension test "TieFailsBuildTest" declares a bean of the type "DecisionService"
    Then the extension test "TieFailsBuildTest" passed

  @CAP-203
  Scenario: A missing required provider fails the build
    Given the capability "registry" at release "0.1.0" with the default "LocalFilingService" exposed as a "@DefaultBean"
    When the extension test "MissingProviderFailsBuildTest" builds an application with no provider of "FilingService"
    Then the extension test "MissingProviderFailsBuildTest" passed

  @CAP-401 @mode-embedded
  Scenario: Two capabilities keep two schemas on one database
    Given the capability "registry" with the datasource "registry" and the schema "registry"
    And a second synthetic capability "notice" with the datasource "notice" and the schema "notice"
    When the reference assembly starts against the database "city"
    Then Flyway writes the history table "flyway_schema_history" once in "registry" and once in "notice"

  @CAP-403 @mode-embedded
  Scenario: Two capabilities keep two path segments under one REST root
    Given the resource "FilingsResource" of "registry" with the path "/registry/v1/filings"
    And the resource "NoticeResource" of "notice" with the path "/notice/v1/periods"
    When the assembly sets "quarkus.http.root-path" to "/"
    Then the filings answer at "/registry/v1/filings" and the periods at "/notice/v1/periods"

  @CAP-501 @mode-embedded
  Scenario: Embedded mode calls the port in the same process
    Given the build property "fpsot.registry.mode" set to "embedded"
    When the application calls the port "FilingService" to count the filings from "2026-05-01T00:00:00Z" to "2026-09-01T00:00:00Z"
    Then the local adapter of "fpsot-psc-registry-runtime" answers in the same process and the same schema "registry"

  @CAP-501 @mode-remote
  Scenario: Remote mode calls the same port over the network
    Given the build property "fpsot.registry.mode" set to "remote"
    And the client configured by "quarkus.rest-client.registry.url" as the address of the registry in another process
    When the application calls the port "FilingService" to count the filings from "2026-05-01T00:00:00Z" to "2026-09-01T00:00:00Z"
    Then the remote adapter of "fpsot-psc-registry-client" answers with the count of the registry in the other process

  @CAP-507 @mode-remote
  Scenario: Remote mode holds no server side of the capability
    Given the build property "fpsot.registry.mode" set to "remote"
    When a client asks the assembly for "/registry/v1/registers/pleasure-craft-licenses/chain"
    Then the assembly answers 404, since it serves no route of the registry

  @CAP-603
  Scenario: Every module declares its native support
    Given the module "fpsot-psc-registry-runtime" with the property "fpsot.native.since" set to "0.1.0"
    And the module "fpsot-psc-registry-bom" with the property "fpsot.native" set to "jvm-only"
    When the release workflow reads the POM of every module
    Then it runs "@QuarkusIntegrationTest" natively for "fpsot-psc-registry-runtime" and not for "fpsot-psc-registry-bom"
