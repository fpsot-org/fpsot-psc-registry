// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code Person} of the party model, version 0.1.2.
 *
 * @param id the slot {@code id}, of LinkML type {@code Uuid}, required
 * @param createdAt the slot {@code createdAt}, of LinkML type {@code Instant}
 * @param updatedAt the slot {@code updatedAt}, of LinkML type {@code Instant}
 * @param extensions the slot {@code extensions}, of LinkML class {@code Extensions}
 * @param partyType the slot {@code partyType}, of LinkML enumeration {@code PartyType}, required
 * @param names the slot {@code names}, of LinkML class {@code PersonName}, a list that is never null
 * @param birthDate the slot {@code birthDate}, of LinkML type {@code CalendarDate}
 */
public record Person(String id, Instant createdAt, Instant updatedAt, Extensions extensions, PartyType partyType,
        List<PersonName> names, LocalDate birthDate) implements Party {

    /**
     * Creates the record: a value outside the narrowed enumeration is rejected, a missing required value is rejected and a
     * missing list becomes an empty list.
     */
    public Person {
        if (partyType == null) {
            partyType = PartyType.PERSON;
        } else if (partyType != PartyType.PERSON) {
            throw new IllegalArgumentException("partyType of a Person must be person, as PersonPartyType says");
        }
        Objects.requireNonNull(id, "id");
        names = names == null ? List.of() : List.copyOf(names);
    }
}
