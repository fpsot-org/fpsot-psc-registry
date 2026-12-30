// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.time.Instant;
import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code Examples} of the data types model, version 0.2.0.
 *
 * @param id the slot {@code id}, of LinkML type {@code Uuid7}, required
 * @param createdAt the slot {@code createdAt}, of LinkML type {@code Instant}
 * @param birthDate the slot {@code birthDate}, of LinkML type {@code CalendarDate}
 * @param appointment the slot {@code appointment}, of LinkML class {@code ZonedLocalDateTime}
 * @param openingTime the slot {@code openingTime}, of LinkML type {@code TimeOfDay}
 * @param processingTime the slot {@code processingTime}, of LinkML type {@code Duration}
 * @param fee the slot {@code fee}, of LinkML class {@code Money}
 * @param name the slot {@code name}, of LinkML class {@code MultilingualText}
 * @param validity the slot {@code validity}, of LinkML class {@code DateInterval}
 * @param status the slot {@code status}, of LinkML type {@code CodeValue}
 * @param active the slot {@code active}, of LinkML type {@code boolean}
 * @param location the slot {@code location}, of LinkML class {@code Point}
 * @param jurisdiction the slot {@code jurisdiction}, of LinkML type {@code JurisdictionCode}
 * @param actor the slot {@code actor}, of LinkML type {@code OpaqueId}
 * @param ruleVersion the slot {@code ruleVersion}, of LinkML type {@code SemanticVersion}
 * @param digest the slot {@code digest}, of LinkML type {@code Sha256Digest}
 * @param holiday the slot {@code holiday}, of LinkML type {@code MonthDay}
 * @param language the slot {@code language}, of LinkML type {@code LanguageTag}
 * @param visibility the slot {@code visibility}, of LinkML enumeration {@code VisibilityClass}
 * @param sources the slot {@code sources}, of LinkML class {@code ProfileSource}, a list that is never null
 * @param legalBasis the slot {@code legalBasis}, of LinkML class {@code LegalSource}
 * @param value the slot {@code value}, of LinkML class {@code Any}
 */
public record Examples(String id, Instant createdAt, LocalDate birthDate, ZonedLocalDateTime appointment, String openingTime,
        Period processingTime, Money fee, MultilingualText name, DateInterval validity, String status, Boolean active,
        Point location, String jurisdiction, String actor, String ruleVersion, String digest, String holiday, String language,
        VisibilityClass visibility, List<ProfileSource> sources, LegalSource legalBasis, Object value) {

    /**
     * Creates the record: a missing required value is rejected and a missing list becomes an empty list.
     */
    public Examples {
        Objects.requireNonNull(id, "id");
        sources = sources == null ? List.of() : List.copyOf(sources);
    }
}
