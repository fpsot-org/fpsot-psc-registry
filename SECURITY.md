# Security policy / Politique de sécurité

[English](#english) · [Français](#français)

## English

### Report a vulnerability

Report a vulnerability in private. **Do not open a public issue, pull request or discussion.**

Use the private vulnerability reporting of this repository: **Security** tab, then **Report a vulnerability**.

Please give the affected version, the steps to reproduce the flaw and its impact as you see it. You may write in English or in French.

### What happens next

- We acknowledge your report within **3 business days**.
- Within **10 business days**, we tell you whether we accept it and how severe we think it is. We score a vulnerability with **CVSS v4.0**.
- We tell you of our progress at least every **14 days**.
- We obtain a CVE identifier for each accepted vulnerability.
- We publish an advisory in the OSV format at the public release, and list the fix under a `Security` heading of `CHANGELOG.md`.
- We credit you in the advisory, under the name you choose, unless you ask us not to.

### Disclosure

FPSOT follows coordinated disclosure:

1. We fix the vulnerability in private.
2. We send a **pre-notice**, with the details and the fix, to all members of the pre-notice list at the same time. The list is free of charge. It is open to public bodies that use an FPSOT component, and to the hosting providers and integrators that run it in production for them, under the published criteria. Nobody can buy early access.
3. About **7 days** before the release, we publish a **public date notice**. It gives the date, the component and the severity, and no details. When the head start is shorter, the notice goes out with the pre-notice.
4. The **public release** comes 7 days after the pre-notice by default. That head start is never shorter than 72 hours, nor longer than 14 days, unless the 90-day limit below leaves less time.
5. Every vulnerability becomes public no later than **90 days** after we receive the report. With your agreement, we may extend this once, by at most 30 days. Without a fix by then, we publish the advisory with the known workarounds.
6. If the vulnerability is exploited, or its details leak, the FPSOT security team releases at once, with no date notice. Without a fix, that release is the advisory with the known workarounds.

If the flaw is in an outside component, we follow the embargo of its maintainers.

FPSOT publishes the criteria of the pre-notice list, the list of its members and the channel of the date notices on [fpsot.org](https://fpsot.org) before the first release of this capability.

### Supported versions

Each release names its Quarkus stream, and its support ends no later than the end of that stream.

| Version | Quarkus stream | Security fixes until |
|---|---|---|
| 0.1.x | 3.40 | 2027-09-30 |

We announce the end of support for a major version at least 6 months ahead.

### Verify a release

Each release on Maven Central comes with a PGP signature on every file and checksums. The GitHub release adds a CycloneDX SBOM, an OpenVEX document and `SHA256SUMS`. `SHA256SUMS` lists the SHA-256 of every file of the Maven Central bundle. Every file of that bundle has an SLSA provenance attestation. Maven Central receives the same bundle that the release workflow attested.

- Check a signature: `gpg --verify fpsot-psc-registry-runtime-0.1.0.jar.asc fpsot-psc-registry-runtime-0.1.0.jar`. The fingerprint of the release key is on [fpsot.org](https://fpsot.org).
- Check the provenance: `gh attestation verify fpsot-psc-registry-runtime-0.1.0.jar --repo fpsot-org/fpsot-psc-registry`.
- Check a checksum: `sha256sum fpsot-psc-registry-runtime-0.1.0.jar` must give the value of the line of that file in `SHA256SUMS`.
- Check the vulnerability status: read the OpenVEX document of the release.

## Français

### Signaler une vulnérabilité

Signalez une vulnérabilité en privé. **N’ouvrez pas de billet, de demande de tirage ni de discussion publics.**

Employez le signalement privé de vulnérabilités de ce dépôt : onglet **Security**, puis **Report a vulnerability**.

Donnez la version touchée, les étapes pour reproduire la faille et son impact selon vous. Vous pouvez écrire en français ou en anglais.

### La suite

- Nous accusons réception de votre signalement dans un délai de **3 jours ouvrables**.
- Dans un délai de **10 jours ouvrables**, nous vous disons si nous l’acceptons et quelle gravité nous lui donnons. Nous cotons une vulnérabilité avec le **CVSS v4.0**.
- Nous vous informons de nos progrès au moins tous les **14 jours**.
- Nous obtenons un identifiant CVE pour chaque vulnérabilité acceptée.
- Nous publions un avis au format OSV au moment de la publication, et inscrivons la correction sous une rubrique `Security` du `CHANGELOG.md`.
- Nous vous remercions dans l’avis, sous le nom de votre choix, sauf si vous nous demandez de ne pas le faire.

### Divulgation

FPSOT suit la divulgation coordonnée :

1. Nous corrigeons la vulnérabilité en privé.
2. Nous envoyons un **préavis**, avec les détails et la correction, à tous les membres de la liste de préavis en même temps. La liste est gratuite. Elle est ouverte aux organismes publics qui emploient un composant de FPSOT, et aux hébergeurs et intégrateurs qui l’exploitent en production pour eux, selon les critères publiés. Personne ne peut acheter un accès anticipé.
3. Environ **7 jours** avant la publication, nous publions un **avis public de date**. Il donne la date, le composant et la gravité, sans aucun détail. Quand l’avance est plus courte, l’avis part avec le préavis.
4. La **publication** a lieu 7 jours après le préavis par défaut. Cette avance n’est jamais inférieure à 72 heures, ni supérieure à 14 jours, sauf si la limite de 90 jours ci-dessous laisse moins de temps.
5. Chaque vulnérabilité devient publique au plus tard **90 jours** après la réception du signalement. Avec votre accord, nous pouvons reporter cette limite une fois, d’au plus 30 jours. Sans correction à cette date, nous publions l’avis avec les solutions de contournement connues.
6. Si la vulnérabilité est exploitée, ou si ses détails fuient, l’équipe de sécurité de FPSOT publie immédiatement, sans avis de date. Sans correction, cette publication est l’avis avec les solutions de contournement connues.

Si la faille se trouve dans un composant externe, nous suivons l’embargo de ses responsables.

FPSOT publie les critères de la liste de préavis, la liste de ses membres et le canal des avis de date sur [fpsot.org](https://fpsot.org) avant la première version de cette capacité.

### Versions prises en charge

Chaque version nomme son flux Quarkus, et sa prise en charge finit au plus tard à la fin de ce flux.

| Version | Flux Quarkus | Corrections de sécurité jusqu’au |
|---|---|---|
| 0.1.x | 3.40 | 2027-09-30 |

Nous annonçons la fin de la prise en charge d’une version majeure au moins 6 mois à l’avance.

### Vérifier une version

Chaque version sur Maven Central est accompagnée d’une signature PGP sur chaque fichier et de sommes de contrôle. La version GitHub ajoute une nomenclature logicielle CycloneDX, un document OpenVEX et `SHA256SUMS`. `SHA256SUMS` donne le SHA-256 de chaque fichier du paquet de Maven Central. Chaque fichier de ce paquet a une attestation de provenance SLSA. Maven Central reçoit le paquet même que le flux de publication a attesté.

- Vérifier une signature : `gpg --verify fpsot-psc-registry-runtime-0.1.0.jar.asc fpsot-psc-registry-runtime-0.1.0.jar`. L’empreinte de la clé de publication se trouve sur [fpsot.org](https://fpsot.org).
- Vérifier la provenance : `gh attestation verify fpsot-psc-registry-runtime-0.1.0.jar --repo fpsot-org/fpsot-psc-registry`.
- Vérifier une somme de contrôle : `sha256sum fpsot-psc-registry-runtime-0.1.0.jar` doit donner la valeur de la ligne de ce fichier dans `SHA256SUMS`.
- Vérifier l’état des vulnérabilités : lisez le document OpenVEX de la version.
