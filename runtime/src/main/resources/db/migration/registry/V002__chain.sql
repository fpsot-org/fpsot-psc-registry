-- SPDX-License-Identifier: Apache-2.0
-- The chain of each register and the tombstones of destroyed filings (REG-030, REG-094).
SET lock_timeout = '5s';

CREATE TABLE registry.chain_entry (
    register_code varchar(63) NOT NULL,
    sequence bigint NOT NULL,
    filing_id uuid NOT NULL,
    commitment varchar(64) NOT NULL,
    CONSTRAINT chain_entry_pk PRIMARY KEY (register_code, sequence),
    CONSTRAINT chain_entry_filing_uq UNIQUE (filing_id)
);

CREATE TABLE registry.tombstone (
    filing_id uuid NOT NULL,
    register_code varchar(63) NOT NULL,
    sequence bigint NOT NULL,
    destroyed_by_filing uuid NOT NULL,
    completed_at timestamptz NOT NULL,
    document jsonb NOT NULL,
    CONSTRAINT tombstone_pk PRIMARY KEY (filing_id),
    CONSTRAINT tombstone_sequence_uq UNIQUE (register_code, sequence)
);
