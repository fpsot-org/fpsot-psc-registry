// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.sql.SQLException;

import org.junit.jupiter.api.Test;

import io.quarkus.test.common.TestResourceScope;
import io.quarkus.test.common.WithTestResource;
import io.quarkus.test.junit.QuarkusIntegrationTest;

/**
 * Demonstration 4: two schemas on one database. The two datasources get one JDBC URL, each capability migrates its own
 * schema, and no foreign key crosses from one schema to the other (CAP-401, CAP-402).
 */
@QuarkusIntegrationTest
@WithTestResource(value = PostgresResource.class, scope = TestResourceScope.RESTRICTED_TO_CLASS)
class TwoSchemasIT {

    /** The foreign keys whose table and referenced table are in different schemas. */
    static final String CROSS_SCHEMA_KEYS = """
            information_schema.referential_constraints rc
            JOIN information_schema.table_constraints fk
              ON fk.constraint_schema = rc.constraint_schema AND fk.constraint_name = rc.constraint_name
            JOIN information_schema.table_constraints pk
              ON pk.constraint_schema = rc.unique_constraint_schema AND pk.constraint_name = rc.unique_constraint_name
            WHERE fk.table_schema <> pk.table_schema""";

    @Test
    void bothSchemasLiveInTheOneDatabase() throws SQLException {
        assumeTrue(Modes.embedded(), "the remote build keeps no registry schema");
        assertEquals(2, PostgresResource.count("information_schema.schemata WHERE schema_name IN ('registry', 'notice')"
                + " AND catalog_name = current_database()"));
        assertTrue(PostgresResource.jdbcUrl().endsWith("/city") || PostgresResource.jdbcUrl().contains("/city?"));
    }

    @Test
    void noForeignKeyCrossesASchema() throws SQLException {
        assumeTrue(Modes.embedded(), "the remote build keeps no registry schema");
        assertTrue(
                PostgresResource.count("information_schema.referential_constraints WHERE constraint_schema = 'registry'") > 0,
                "the query sees the foreign keys of the registry");
        assertEquals(0, PostgresResource.count(CROSS_SCHEMA_KEYS));
    }
}
