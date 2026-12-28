// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.notice.runtime.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A period and the number of completed filings of a register in it, in the schema {@code notice}. */
@Entity
@Table(name = "notice_period", schema = "notice")
public class NoticePeriodEntity {

    /** Creates an empty entity, for JPA. */
    public NoticePeriodEntity() {
    }

    /** The id of the period. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    /** The register whose filings were counted. */
    @Column(name = "register_code", nullable = false)
    public String registerCode;

    /** The start of the period, included. */
    @Column(name = "period_from", nullable = false)
    public Instant from;

    /** The end of the period, excluded. */
    @Column(name = "period_to", nullable = false)
    public Instant to;

    /** The number of filings completed in the period. */
    @Column(name = "filing_count", nullable = false)
    public int filingCount;

    /** The instant of the count. */
    @Column(name = "counted_at", nullable = false)
    public Instant countedAt;
}
