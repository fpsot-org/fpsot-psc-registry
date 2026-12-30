-- SPDX-License-Identifier: Apache-2.0
-- The stand-in transparency log: one RFC 6962 tree per shard <domain>/<register>-<year>, with
-- unsigned checkpoints (REG-032, LOG-032, LOG-035).
SET lock_timeout = '5s';

CREATE TABLE registry.log_leaf (
    shard varchar(255) NOT NULL,
    leaf_index bigint NOT NULL,
    commitment varchar(64) NOT NULL,
    filing_id uuid NOT NULL,
    CONSTRAINT log_leaf_pk PRIMARY KEY (shard, leaf_index)
);

CREATE TABLE registry.log_checkpoint (
    shard varchar(255) NOT NULL,
    tree_size bigint NOT NULL,
    root_hash varchar(64) NOT NULL,
    CONSTRAINT log_checkpoint_pk PRIMARY KEY (shard, tree_size)
);
