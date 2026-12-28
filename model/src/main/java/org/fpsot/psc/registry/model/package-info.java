// SPDX-License-Identifier: Apache-2.0
/**
 * The data classes of the registry, one per class and enumeration of the LinkML models under
 * {@code model/}.
 *
 * <p>
 * A class that is abstract, a mixin or the parent of another class maps to an interface; every other
 * class maps to a record. A slot that refers to an entity by its identifier holds the identifier. The
 * string types of the data types model, such as {@code Uuid}, {@code Sha256Digest}, {@code OpaqueId}
 * and {@code SemanticVersion}, map to {@link java.lang.String}; {@code Instant} maps to
 * {@link java.time.Instant}, {@code CalendarDate} to {@link java.time.LocalDate} and {@code Duration}
 * to {@link java.time.Period}. The class {@code Any} maps to {@link java.lang.Object}.
 */
package org.fpsot.psc.registry.model;
