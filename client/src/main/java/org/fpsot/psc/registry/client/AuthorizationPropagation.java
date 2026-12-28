// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.client;

import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MultivaluedHashMap;
import jakarta.ws.rs.core.MultivaluedMap;

import org.eclipse.microprofile.rest.client.ext.ClientHeadersFactory;
import org.fpsot.psc.registry.api.RegistryUnavailableException;

/**
 * Sends the {@code Authorization} header of the incoming request to the registry, so that the registry in the other
 * process sees the same identity, and the same actor, as the embedded mode would (REG-025, CAP-501).
 *
 * <p>
 * A call made outside an incoming request, or by a request with no credentials, has no identity to send. The client
 * then fails with a {@link RegistryUnavailableException} and sends nothing.
 */
@ApplicationScoped
public class AuthorizationPropagation implements ClientHeadersFactory {

    /** The message of a call without credentials to send. */
    static final String NO_CREDENTIALS = "the remote registry needs the Authorization header of an incoming request,"
            + " and this call has none";

    /** Creates the factory; the REST client creates it. */
    public AuthorizationPropagation() {
    }

    @Override
    public MultivaluedMap<String, String> update(MultivaluedMap<String, String> incomingHeaders,
            MultivaluedMap<String, String> clientOutgoingHeaders) {
        List<String> authorization = incomingHeaders == null ? null : incomingHeaders.get(HttpHeaders.AUTHORIZATION);
        if (authorization == null || authorization.isEmpty() || authorization.get(0).isBlank()) {
            throw new RegistryUnavailableException(0, NO_CREDENTIALS, null);
        }
        MultivaluedMap<String, String> out = new MultivaluedHashMap<>();
        out.put(HttpHeaders.AUTHORIZATION, List.of(authorization.get(0)));
        return out;
    }
}
