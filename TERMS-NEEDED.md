# Terms needed

French terms that the French pages of this repository use and that the FPSOT term base (`termbase/terms.yaml` of fpsot-spec-writing) does not hold yet.
Each line gives the English term, the proposed French form, where the pages use it, and its origin.
"Sibling" means that a French page of another FPSOT specification already uses the form; "new" means that this repository introduces it.
None of these forms was checked in the Grand dictionnaire terminologique or in TERMIUM Plus.

| English | Proposed French | Where used | Origin |
|---|---|---|---|
| embedded mode | « mode intégré » | README, `workflows.adoc`, `requirements.adoc`, `terminology.adoc` | Sibling: capability specification, its TERMS-NEEDED item 8 |
| remote mode | « mode distant » | README, `workflows.adoc`, `requirements.adoc`, `terminology.adoc` | Sibling: capability specification, its TERMS-NEEDED item 8 |
| back-off, take-over (override routes) | « effacement », « prise de relais » | `override.adoc` | Sibling: capability specification, its TERMS-NEEDED item 9 |
| bill of materials (BOM) | « nomenclature » | README, `workflows.adoc`, `proof-of-concept.adoc` | Sibling: capability specification |
| proof of concept | « preuve de concept » | README, `index.adoc`, `proof-of-concept.adoc` | Sibling: capability specification |
| module matrix | « matrice des modules » | README, `other-resources.adoc` | Sibling: capability specification |
| support matrix | « matrice de soutien » | `support-matrix.adoc` | Sibling: capability specification, CAP-904 |
| Quarkus stream | « flux Quarkus » | `SECURITY.md`, `index.adoc`, `support-matrix.adoc` | Sibling: capability specification |
| build record | « compte rendu de construction » | `proof-of-concept.adoc`, `support-matrix.adoc` | Sibling: capability specification, CAP-606 |
| management interface | « interface de gestion » | `workflows.adoc`, `configuration.adoc`, `proof-of-concept.adoc` | Sibling: capability specification |
| circuit breaker | « disjoncteur » | `workflows.adoc` | Sibling: capability specification |
| log shard | « tranche » du journal | `functionalities.adoc`, `terminology.adoc`, `provider-types.adoc` | Sibling: log specification |
| row (bitemporal row of a register) | « ligne » | README, `functionalities.adoc`, `data-structures.adoc`, `proof-of-concept.adoc` | Sibling: registry specification |
| completion (of a filing) | « achèvement » | `functionalities.adoc`, `workflows.adoc` | Sibling: registry specification |
| runtime module | « module d’exécution » | README, every page that names the module | New |
| test clock | « horloge d’essai » | README, `terminology.adoc`, `testing.adoc`, `provider-types.adoc` | New; the term base entry `clock` means a deadline clock, « décompte » |
| test fixture (an endpoint of the test build) | « montage d’essai » | README, `testing.adoc`, `proof-of-concept.adoc` | New |
| fixture data (the fixture files of a specification) | « jeu d’essai » | `testing.adoc`, `proof-of-concept.adoc`, `other-resources.adoc` | New |
| fixture stand-in | « substitut d’essai » | README, `terminology.adoc`, `provider-types.adoc`, `requirements.adoc` | New |
| readiness check | « vérification de disponibilité » | `workflows.adoc`, `proof-of-concept.adoc` | New |
| business record (OBS-070) | « enregistrement d’affaires » | `requirements.adoc`, `proof-of-concept.adoc` | New; to align with the French pages of the observability specification |
| stub (decision service) | « bouchon » | README | New |
| message broker | « courtier de messages » | `provider-types.adoc` | New |
