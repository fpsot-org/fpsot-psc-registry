// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Properties;

import org.junit.jupiter.api.Test;

/** The PostgreSQL image of the tests is postgres:18 unless fpsot.test.postgres.image names another (TST-014). */
class PostgresImageTest {

    @Test
    void theDefaultIsPostgres18() {
        assertEquals("postgres:18", PostgresResource.postgresImage(new Properties()));
    }

    @Test
    void thePropertyOverridesTheDefault() {
        Properties properties = new Properties();
        properties.setProperty("fpsot.test.postgres.image", "postgres:17");
        assertEquals("postgres:17", PostgresResource.postgresImage(properties));
    }

    @Test
    void aBlankPropertyKeepsTheDefault() {
        Properties properties = new Properties();
        properties.setProperty("fpsot.test.postgres.image", " ");
        assertEquals("postgres:18", PostgresResource.postgresImage(properties));
    }
}
