// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app.fixture;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;

import javax.sql.DataSource;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import org.eclipse.microprofile.openapi.annotations.Operation;

import io.quarkus.arc.InjectableInstance;
import io.quarkus.arc.profile.IfBuildProfile;

/**
 * A test fixture of the reference assembly: it returns the salts of the filings, in the layout of the {@code salts.json}
 * of the fixtures, so the conformance export can recompute every commitment (REG-031).
 *
 * <p>
 * The registry API never shows a salt. This resource exists in a build of the {@code test} profile only (CAP-308).
 */
@Path("/registry/test/salts")
@IfBuildProfile("test")
public class SaltsFixture {

    private final InjectableInstance<DataSource> dataSource;

    @Inject
    SaltsFixture(@io.quarkus.agroal.DataSource("registry") InjectableInstance<DataSource> dataSource) {
        this.dataSource = dataSource;
    }

    /**
     * Returns the salt of each filing that keeps one, in hexadecimal, by filing id.
     *
     * @return the salts, as a JSON object
     * @throws SQLException when the database cannot answer
     */
    @GET
    @Operation(hidden = true)
    @Produces(MediaType.APPLICATION_JSON)
    public String salts() throws SQLException {
        Map<String, String> out = new TreeMap<>();
        try (Connection c = dataSource.get().getConnection();
                PreparedStatement s = c.prepareStatement("SELECT filing_id, salt FROM registry.filing_salt");
                ResultSet r = s.executeQuery()) {
            while (r.next()) {
                out.put(r.getString(1), HexFormat.of().formatHex(r.getBytes(2)));
            }
        }
        StringBuilder json = new StringBuilder("{");
        out.forEach((id, salt) -> json.append(json.length() > 1 ? "," : "").append('"').append(id).append("\":\"")
                .append(salt).append('"'));
        return json.append('}').toString();
    }

}
