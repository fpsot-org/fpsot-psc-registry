# fpsot-psc-registry

[English](README.md)

La capacité registre de FPSOT, dont l’identifiant de capacité du secteur public est `registry`.
Elle met en œuvre un moteur de registre public sous forme de modules d’extension Quarkus.
Le moteur tient les déclarations, en dérive des lignes bitemporelles, scelle chaque déclaration et l’enchaîne dans un journal de transparence.
La [spécification sur les capacités](https://fpsot.org/capability/) définit les modules.
La [spécification sur les registres](https://fpsot.org/registry/) définit le comportement.

La version 0.1.0 est la preuve de concept de la spécification sur les capacités.
Son état est `experimental`.
La documentation de référence se trouve dans `docs/`, en anglais et en français.

## Coordonnées

L’identifiant de groupe est `org.fpsot.psc.registry`, et tous les modules partagent une même version.
Tant que la version 0.1.0 n’est pas sur Maven Central, construisez les modules à partir des sources avec `./mvnw -B -T 8 install -DskipTests`.

Importez la nomenclature (BOM) de la capacité après `quarkus-bom`, selon CAP-302 :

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

`tools/matrixgen` produit cette matrice à partir des propriétés du POM de chaque module (CAP-603, CAP-800).
`scripts/check-matrix.py` la compare avec les POM.

<!-- matrixgen:begin -->
| Genre | Artefact | État | Natif depuis |
|---|---|---|---|
| model | `fpsot-psc-registry-model` | experimental | 0.1.0 |
| rules | `fpsot-psc-registry-rules` | experimental | 0.1.0 |
| api | `fpsot-psc-registry-api` | experimental | 0.1.0 |
| runtime | `fpsot-psc-registry-runtime` | experimental | 0.1.0 |
| deployment | `fpsot-psc-registry-deployment` | experimental | 0.1.0 |
| client | `fpsot-psc-registry-client` | experimental | 0.1.0 |
| bom | `fpsot-psc-registry-bom` | experimental | JVM seulement |
<!-- matrixgen:end -->

L’assemblage de référence `fpsot-psc-registry-app`, la capacité d’essai `notice` et le module de documentation ne sont pas publiés.

## Démarrage : mode intégré

En mode intégré, le registre tourne dans votre application Quarkus.
Ajoutez le module d’exécution ; Quarkus ajoute de lui-même le module de déploiement.

```xml
<dependency>
  <groupId>org.fpsot.psc.registry</groupId>
  <artifactId>fpsot-psc-registry-runtime</artifactId>
</dependency>
```

L’application possède la source de données, l’unité de persistance et les migrations de la capacité (CAP-401) :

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

L’API REST se trouve sous `/registry/v1`, et son document OpenAPI à `/registry/v1/openapi`.
Les données résident dans le schéma `registry` de PostgreSQL.
La capacité écrit ses événements dans sa propre table de boîte d’envoi, `registry.outbox_event`.
Votre application les relaie ; l’assemblage de référence en montre un relais, `OutboxRelay`.

Chaque route sous `/registry/v1` exige un appelant authentifié.
Sans lui, elle répond 401, ou 403 quand l’assemblage n’a aucun mécanisme d’authentification.
Placez l’API derrière une couche d’authentification qui produit une `SecurityIdentity` de Quarkus : OIDC, TLS mutuel ou passerelle.
Selon REG-025, le registre tire l’acteur et ses rôles de cette identité, jamais du corps d’une requête.
La capacité ne livre aucun utilisateur ni mécanisme d’authentification.
La construction d’essai de l’assemblage de référence ajoute des utilisateurs fictifs tirés d’un fichier de propriétés, avec l’authentification Basic.

Le profil `prod` ne fait jamais de migration de lui-même.
Au premier démarrage d’une construction de production, réglez `QUARKUS_FLYWAY_REGISTRY_MIGRATE_AT_START=true`.
L’assemblage de référence demande aussi `QUARKUS_FLYWAY_NOTICE_MIGRATE_AT_START=true` pour sa capacité d’essai.

## Démarrage : mode distant

En mode distant, votre application appelle un registre qui tourne dans un autre processus.
Cette recette est la disposition que cette version prouve : le module d’exécution reste, inactif, à côté du module client.
Construisez avec `fpsot.registry.mode=remote` :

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

Le module client fournit le port `FilingService`, donc votre code reste le même dans les deux modes.
Les deux modes lèvent `RegistryProblemException` et `RegistryUnavailableException` du module d’API.
Le mode est une clé de construction : une valeur réglée à l’exécution ne change rien.
Une construction distante sans `quarkus.rest-client.registry.url` échoue au démarrage.
Chaque appel envoie l’en-tête `Authorization` de la requête entrante, donc le registre voit la même identité.
Un appel hors d’une requête entrante échoue avec `RegistryUnavailableException`.

Les clés d’assemblage de CAP-401 restent obligatoires en mode distant : la source de données `registry` et `quarkus.hibernate-orm.registry.packages`.
Le module de déploiement règle trois clés à `false`, donc l’application n’a besoin d’aucune base de données du registre :
`quarkus.datasource.registry.active`, `quarkus.hibernate-orm.registry.active` et `quarkus.flyway.registry.active`.
Chaque chemin sous `/registry/v1` répond 404 dans ce mode.

Un assemblage avec le seul module client, sans le module d’exécution, est la disposition que vise CAP-507.
Cette version ne prouve pas cette disposition.

## Conformité

La capacité revendique ces classes de conformité :

- `core` selon REG-002 de la spécification sur les registres.
- `core`, `service` et `deployable` selon CAP-003 de la spécification sur les capacités.

`scripts/run-conformance.sh` exécute le vérificateur non modifié de la spécification sur les registres sur l’exportation REST de l’assemblage de référence.
Il fixe le vérificateur au commit `becbbddc84d9862863d4c7833b23acdd86f4dbbd`, l’étiquette v0.2.0.
`FPSOT_SPEC_REGISTRY` désigne un clone local pour une exécution hors ligne.

Aucun effet juridique n’est revendiqué (REG-003).
La conformité montre qu’un registre peut produire les enregistrements que plusieurs lois demandent.
Seul l’organisme qui tient un registre, avec ses conseillers juridiques, peut dire ce que sa loi demande.

Aucun profil de la spécification sur le journal des enregistrements signés n’est revendiqué en v0.1.
Le cachet et le journal de cette version sont un substitut d’essai : SHA-256 sur du JSON canonique salé et un arbre RFC 6962.
Leurs points de contrôle ne sont pas signés.

Le mode intégré désigne une application Quarkus (CAP-506).
La capacité ne prétend pas tourner intégrée dans un hôte qui n’est pas une application Quarkus.

## Les sept ports et leurs valeurs par défaut

Le module d’API déclare sept types fournisseurs, et le module d’exécution donne à chacun une valeur par défaut locale :
`PartyDirectory`, `DecisionService`, `SealAndLog`, `AuthorizationEngine`, `CurrentActor`, `EventPublisher` et `Clock`.
`CurrentActor` lit l’acteur dans l’identité de sécurité Quarkus de la requête.
Le service de décision est un bouchon qui répond `decided` ou `not-applicable`.
Le moteur d’autorisation refuse par défaut et lit une liste d’autorisation d’essai.
`DocumentStore` attend la v0.2.

L’horloge est l’horloge du système.
Une construction d’essai ou de développement peut régler `fpsot.registry.clock=fixed` pour obtenir une horloge d’essai réglable, selon TST-029.
Une construction `prod` avec cette valeur échoue, tout comme un démarrage de production.

## Assemblage de référence

Le module `app` est l’assemblage de référence : la cible des essais d’intégration et de conformité, jamais un produit.
Une construction qui exécute les essais d’intégration active le profil Maven `it`, qui construit le profil `test` de Quarkus.
Cette construction contient des montages d’essai qui règlent l’horloge et lisent les sels.
Ils ne s’ouvrent que si l’exécution règle `fpsot.app.fixtures=true`.
Une construction avec `-DskipITs` est une construction `prod`, sans ces montages.

```shell
./mvnw -B -T 8 -pl app -am verify -Ppodman -Dquarkus.container-image.build=true
./mvnw -B -T 8 -pl app -am verify -Dfpsot.app.mode=remote
```

La première construction exécute le mode intégré et construit l’image de conteneur, ici avec Podman.
La seconde exécute le mode distant contre cette image ; elle échoue si l’image est absente ou périmée.
`-Dfpsot.app.allow-missing-image=true` permet plutôt aux essais du mode distant de s’ignorer.
Les essais d’intégration s’exécutent sur `postgres:18`.
`-Dfpsot.test.postgres.image=postgres:17` choisit une autre image.

Le câblage distant des essais est une simplification propre à la preuve de concept.
Le serveur est l’image d’essai du mode intégré, et la construction distante du même assemblage l’appelle.
Cette construction distante contient encore le module d’exécution, inactif, car un seul assemblage prouve les deux modes.
CAP-507 demande qu’un assemblage distant laisse de côté le module d’exécution, et cette preuve ne montre pas cette disposition.

La construction native exécute `native-image` dans un conteneur de construction Mandrel fixé, puis les mêmes essais sur l’exécutable.
La seconde commande construit l’image de conteneur native `prod`.

```shell
./mvnw -B -T 1 -pl app -am verify -Dnative -Ppodman -Dquarkus.container-image.build=false
./mvnw -B -T 1 -pl app -am verify -Dnative -Ppodman -Dquarkus.container-image.build=true -DskipITs
```

## Documentation

`./mvnw -B -T 8 -Pdocs -pl docs -am package -DskipTests` produit de nouveau la référence de configuration sous `docs/modules/ROOT/partials/config/`.
Le composant Antora `fpsot-psc-registry` réside dans `docs/`.

## Publication des versions

Les flux de travail sous `.github/workflows/` construisent, vérifient et publient ce dépôt.
Une version commence par une demande de tirage qui change `release.current-version` dans `.github/project.yml`.
Cette demande règle chaque POM sur la version et donne à `CHANGELOG.md` sa section.
Le flux `pre-release` la vérifie, et `release-prepare` vérifie de nouveau `main` après la fusion.
Une personne pousse ensuite une étiquette annotée et signée `vX.Y.Z`, comme le demande VCS-106.
L’étiquette lance les flux de travail `release-perform`, `native` et `container`.
`container` construit les images JVM et native de `app` comme preuve, les démarre et ne pousse rien.

`release-perform` signe et regroupe les modules publiés, puis écrit `SHA256SUMS` pour chaque fichier du paquet.
Il atteste chaque fichier du paquet, la nomenclature agrégée, le document OpenVEX et `SHA256SUMS`.
Il reconstruit à partir de l’étiquette, compare avec `artifact:compare` et crée la version GitHub avec ces fichiers.
Les notes de version renvoient au document OpenVEX et ne font aucune affirmation propre sur les vulnérabilités.
Il ne publie jamais `app`, la capacité `notice` sous `app/notice` ni `docs`.
Après la publication, une demande de tirage règle les POM sur `release.next-version`.

L’étape Maven Central ne s’exécute que si la variable de dépôt `CENTRAL_NAMESPACE_VERIFIED` vaut `true`.
Tant que le portail Central n’a pas vérifié l’espace de noms `org.fpsot`, le flux saute cette tâche.
Quand la variable vaut `true`, une personne relance la tâche `central` ignorée de l’exécution de l’étiquette.
La tâche `central` téléverse le paquet attesté par l’API du portail Central et attend sa publication.
Elle ne reconstruit et ne signe rien, donc Maven Central sert les fichiers que nomment les attestations.
Relancer tout le flux signerait et attesterait de nouveau les fichiers.
L’environnement `release` détient `GPG_PRIVATE_KEY` et `GPG_PASSPHRASE`, et `central` détient `CENTRAL_USERNAME` et `CENTRAL_TOKEN`.

## Licence

Apache-2.0. Voir `LICENSE` et `NOTICE`.
