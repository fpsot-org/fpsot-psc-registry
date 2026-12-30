// SPDX-License-Identifier: Apache-2.0
/**
 * The JPA entities of the registry capability, all in the schema {@code registry} (CAP-401, CAP-402).
 *
 * <p>
 * The assembly assigns this package to the persistence unit {@code registry} with
 * {@code quarkus.hibernate-orm.registry.packages}. The stores of the runtime build new entities and persist or merge
 * them; they never change a managed entity in place. A {@code jsonb} column holds the canonical JSON of a record of the
 * model.
 */
package org.fpsot.psc.registry.runtime.entity;
