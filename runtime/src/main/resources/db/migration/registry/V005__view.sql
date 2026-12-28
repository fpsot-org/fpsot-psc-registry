-- SPDX-License-Identifier: Apache-2.0
-- The search records and the extracts that a register issued (REG-080 to REG-085). An extract
-- keeps the salt and the commitment of its canonical form.
SET lock_timeout = '5s';

CREATE TABLE registry.search_record (
    id uuid NOT NULL,
    register_code varchar(63) NOT NULL,
    mode varchar(63) NOT NULL,
    executed_at timestamptz NOT NULL,
    last_filing_sequence bigint NOT NULL,
    document jsonb NOT NULL,
    CONSTRAINT search_record_pk PRIMARY KEY (id)
);

CREATE TABLE registry.extract (
    id uuid NOT NULL,
    register_code varchar(63) NOT NULL,
    extract_type varchar(63) NOT NULL,
    issued_at timestamptz NOT NULL,
    salt bytea NOT NULL,
    commitment varchar(64) NOT NULL,
    document jsonb NOT NULL,
    CONSTRAINT extract_pk PRIMARY KEY (id)
);
