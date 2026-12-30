// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime.rest;

import java.net.URI;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.Response;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.extensions.Extension;

import io.quarkus.arc.properties.IfBuildProperty;
import io.quarkus.security.Authenticated;

/** Serves the OpenAPI document of the capability at its base path, by a redirect (CAP-404). */
@Authenticated
@Path("/registry/v1/openapi")
@IfBuildProperty(name = "fpsot.registry.mode", stringValue = "embedded", enableIfMissing = true)
public class OpenApiRedirectResource {

    /** Creates the resource. */
    public OpenApiRedirectResource() {
    }

    /** The path of the document that SmallRye OpenAPI builds for the profile {@code registry}. */
    static final String DOCUMENT = "/q/openapi-registry";

    /**
     * Redirects to the OpenAPI document of the capability.
     *
     * @return 303 to the document
     */
    @GET
    @Operation(summary = "Read the OpenAPI document of the registry API")
    @Extension(name = "x-smallrye-profile-registry", value = "")
    public Response openapi() {
        return Response.seeOther(URI.create(DOCUMENT)).build();
    }
}
