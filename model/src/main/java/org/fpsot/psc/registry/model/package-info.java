// SPDX-License-Identifier: Apache-2.0
/**
 * The data classes of the registry, one per class and enumeration of the LinkML models under
 * {@code model/}. The file {@code model/generate.py} writes them.
 *
 * <p>
 * A class that is abstract, a mixin or the parent of another class maps to an interface; every other
 * class maps to a record. A slot that refers to an entity by its identifier holds the identifier. The
 * string types of the data types model, such as {@code Uuid}, {@code Sha256Digest}, {@code OpaqueId}
 * and {@code SemanticVersion}, map to {@link java.lang.String}; {@code Instant} maps to
 * {@link java.time.Instant} and {@code CalendarDate} to {@link java.time.LocalDate}. The class
 * {@code Any} maps to {@link java.lang.Object}.
 *
 * <p>
 * {@code Duration} maps to {@link java.time.Period}, which holds years, months and days only. The
 * LinkML type also allows time parts, such as {@code PT30M}; the serializer of the runtime module
 * rejects them.
 *
 * <p>
 * {@code ConditionTest} is the name of a LinkML enumeration, the test of a field condition; it is not
 * a unit test.
 */
package org.fpsot.psc.registry.model;
