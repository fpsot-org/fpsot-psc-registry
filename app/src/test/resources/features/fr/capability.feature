# language: fr
# SPDX-License-Identifier: Apache-2.0
# Les scénarios de la spécification FPSOT sur les capacités (examples/features), adaptés à la
# capacité registre et à son assemblage de référence. Un scénario auquel la construction Quarkus
# répond lit le résultat du test d’extension du module de déploiement qui le prouve ; les autres
# s’exécutent sur l’assemblage lancé. Chaque scénario garde l’étiquette de sa règle (CAP-901), et
# la version anglaise porte les mêmes étiquettes et les mêmes valeurs citées (TST-032). Toutes les
# données sont synthétiques.
Fonctionnalité: Assembler la capacité registre pour que la construction Quarkus réponde à chaque question de composition

  @CAP-201
  Scénario: Voie 1, l’effacement : tout bean du même type remplace la valeur par défaut
    Soit la capacité "registry" à la version "0.1.0" avec la valeur par défaut "StubDecisionService" exposée comme "@DefaultBean"
    Quand le test d’extension "OverrideByDefaultBeanTest" déclare un bean du type "DecisionService"
    Alors le test d’extension "OverrideByDefaultBeanTest" a réussi

  @CAP-201
  Scénario: Voie 2, la prise de relais : une alternative sélectionnée l’emporte sur deux candidats
    Soit la capacité "registry" à la version "0.1.0" avec la valeur par défaut "StubDecisionService" exposée comme "@DefaultBean"
    Quand le test d’extension "OverrideByAlternativeTest" déclare un bean du type "DecisionService"
    Alors le test d’extension "OverrideByAlternativeTest" a réussi

  @CAP-202
  Scénario: Une égalité fait échouer la construction au lieu de choisir une archive
    Soit la capacité "registry" à la version "0.1.0" avec la valeur par défaut "StubDecisionService" exposée comme "@DefaultBean"
    Quand le test d’extension "TieFailsBuildTest" déclare un bean du type "DecisionService"
    Alors le test d’extension "TieFailsBuildTest" a réussi

  @CAP-203
  Scénario: Un fournisseur requis manquant fait échouer la construction
    Soit la capacité "registry" à la version "0.1.0" avec la valeur par défaut "LocalFilingService" exposée comme "@DefaultBean"
    Quand le test d’extension "MissingProviderFailsBuildTest" construit une application sans fournisseur de "FilingService"
    Alors le test d’extension "MissingProviderFailsBuildTest" a réussi

  @CAP-401 @mode-embedded
  Scénario: Deux capacités gardent deux schémas dans une seule base de données
    Soit la capacité "registry" avec la source de données "registry" et le schéma "registry"
    Et une deuxième capacité synthétique "notice" avec la source de données "notice" et le schéma "notice"
    Quand l’assemblage de référence démarre sur la base de données "city"
    Alors Flyway écrit la table d’historique "flyway_schema_history" une fois dans "registry" et une fois dans "notice"

  @CAP-403 @mode-embedded
  Scénario: Deux capacités gardent deux segments de chemin sous une seule racine REST
    Soit la ressource "FilingsResource" de "registry" avec le chemin "/registry/v1/filings"
    Et la ressource "NoticeResource" de "notice" avec le chemin "/notice/v1/periods"
    Quand l’assemblage règle "quarkus.http.root-path" à "/"
    Alors les déclarations répondent à "/registry/v1/filings" et les périodes à "/notice/v1/periods"

  @CAP-501 @mode-embedded
  Scénario: Le mode intégré appelle le port dans le même processus
    Soit la propriété de construction "fpsot.registry.mode" réglée à "embedded"
    Quand l’application appelle le port "FilingService" pour compter les déclarations du "2026-05-01T00:00:00Z" au "2026-09-01T00:00:00Z"
    Alors l’adaptateur local de "fpsot-psc-registry-runtime" répond dans le même processus et le même schéma "registry"

  @CAP-501 @mode-remote
  Scénario: Le mode distant appelle le même port par le réseau
    Soit la propriété de construction "fpsot.registry.mode" réglée à "remote"
    Et le client configuré par "quarkus.rest-client.registry.url" à l’adresse du registre dans un autre processus
    Quand l’application appelle le port "FilingService" pour compter les déclarations du "2026-05-01T00:00:00Z" au "2026-09-01T00:00:00Z"
    Alors l’adaptateur distant de "fpsot-psc-registry-client" répond avec le compte du registre de l’autre processus

  @CAP-507 @mode-remote
  Scénario: Le mode distant ne tient aucun côté serveur de la capacité
    Soit la propriété de construction "fpsot.registry.mode" réglée à "remote"
    Quand un client demande à l’assemblage "/registry/v1/registers/pleasure-craft-licenses/chain"
    Alors l’assemblage répond 404, puisqu’il ne sert aucune route du registre

  @CAP-603
  Scénario: Chaque module déclare sa prise en charge native
    Soit le module "fpsot-psc-registry-runtime" avec la propriété "fpsot.native.since" réglée à "0.1.0"
    Et le module "fpsot-psc-registry-bom" avec la propriété "fpsot.native" réglée à "jvm-only"
    Quand le flux de travail de publication lit le POM de chaque module
    Alors il exécute "@QuarkusIntegrationTest" en natif pour "fpsot-psc-registry-runtime" et pas pour "fpsot-psc-registry-bom"
