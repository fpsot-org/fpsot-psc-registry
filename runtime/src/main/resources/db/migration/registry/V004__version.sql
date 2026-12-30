-- SPDX-License-Identifier: Apache-2.0
-- The version tables of the rows: a projection that the replay rebuilds in the transaction of
-- each completion (REG-041, REG-043). A version that only destroyed content supported is a
-- destroyed row, with no value (REG-095).
SET lock_timeout = '5s';

CREATE TABLE registry.asset_version (
    id bigint GENERATED ALWAYS AS IDENTITY,
    register_code varchar(63) NOT NULL,
    entity_id uuid NOT NULL,
    version_no integer NOT NULL,
    created_by_filing uuid NOT NULL,
    valid_from timestamptz NOT NULL,
    ended_by_filing uuid,
    valid_to timestamptz,
    record_from timestamptz NOT NULL,
    asset_kind varchar(63) NOT NULL,
    hull_serial varchar(255),
    propulsion varchar(63),
    engine_power_kw numeric,
    length_meters numeric,
    row_document jsonb NOT NULL,
    extensions jsonb,
    CONSTRAINT asset_version_pk PRIMARY KEY (id),
    CONSTRAINT asset_version_uq UNIQUE (register_code, entity_id, version_no)
);

CREATE TABLE registry.owner_group_version (
    id bigint GENERATED ALWAYS AS IDENTITY,
    register_code varchar(63) NOT NULL,
    entity_id uuid NOT NULL,
    version_no integer NOT NULL,
    created_by_filing uuid NOT NULL,
    valid_from timestamptz NOT NULL,
    ended_by_filing uuid,
    valid_to timestamptz,
    record_from timestamptz NOT NULL,
    asset_id uuid NOT NULL,
    tenancy varchar(63) NOT NULL,
    row_document jsonb NOT NULL,
    extensions jsonb,
    CONSTRAINT owner_group_version_pk PRIMARY KEY (id),
    CONSTRAINT owner_group_version_uq UNIQUE (register_code, entity_id, version_no)
);

CREATE TABLE registry.entitlement_version (
    id bigint GENERATED ALWAYS AS IDENTITY,
    register_code varchar(63) NOT NULL,
    entity_id uuid NOT NULL,
    version_no integer NOT NULL,
    created_by_filing uuid NOT NULL,
    valid_from timestamptz NOT NULL,
    ended_by_filing uuid,
    valid_to timestamptz,
    record_from timestamptz NOT NULL,
    entitlement_class varchar(63) NOT NULL,
    number_value varchar(255) NOT NULL,
    number_search_key varchar(255) NOT NULL,
    validity_start date NOT NULL,
    validity_end date,
    lifecycle_state varchar(63) NOT NULL,
    row_document jsonb NOT NULL,
    extensions jsonb,
    CONSTRAINT entitlement_version_pk PRIMARY KEY (id),
    CONSTRAINT entitlement_version_uq UNIQUE (register_code, entity_id, version_no)
);

CREATE INDEX entitlement_version_search_key_ix
ON registry.entitlement_version (register_code, number_search_key);

CREATE TABLE registry.encumbrance_version (
    id bigint GENERATED ALWAYS AS IDENTITY,
    register_code varchar(63) NOT NULL,
    entity_id uuid NOT NULL,
    version_no integer NOT NULL,
    created_by_filing uuid NOT NULL,
    valid_from timestamptz NOT NULL,
    ended_by_filing uuid,
    valid_to timestamptz,
    record_from timestamptz NOT NULL,
    encumbrance_type varchar(63) NOT NULL,
    asset_id uuid,
    entitlement_id uuid,
    row_document jsonb NOT NULL,
    extensions jsonb,
    CONSTRAINT encumbrance_version_pk PRIMARY KEY (id),
    CONSTRAINT encumbrance_version_uq UNIQUE (register_code, entity_id, version_no)
);

CREATE TABLE registry.destroyed_row (
    id bigint GENERATED ALWAYS AS IDENTITY,
    register_code varchar(63) NOT NULL,
    kind varchar(32) NOT NULL,
    entity_id uuid NOT NULL,
    version_no integer NOT NULL,
    created_by_filing uuid NOT NULL,
    valid_from timestamptz NOT NULL,
    ended_by_filing uuid,
    valid_to timestamptz,
    record_from timestamptz NOT NULL,
    CONSTRAINT destroyed_row_pk PRIMARY KEY (id),
    CONSTRAINT destroyed_row_uq UNIQUE (register_code, kind, entity_id, version_no)
);
