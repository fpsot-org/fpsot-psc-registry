// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime.rest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Response;

import org.fpsot.psc.registry.api.FilingService;
import org.junit.jupiter.api.Test;

/** A filing id that is not a UUID names no filing: 404, before the service is asked. */
class FilingsResourceTest {

    private final FilingService untouched = (FilingService) Proxy.newProxyInstance(getClass().getClassLoader(),
            new Class<?>[] { FilingService.class }, (proxy, method, args) -> {
                throw new AssertionError("the service must not be called: " + method.getName());
            });
    private final HttpHeaders headers = (HttpHeaders) Proxy.newProxyInstance(getClass().getClassLoader(),
            new Class<?>[] { HttpHeaders.class }, (proxy, method, args) -> switch (method.getName()) {
                case "getAcceptableLanguages" -> List.of(Locale.ENGLISH);
                default -> throw new UnsupportedOperationException(method.getName());
            });
    private final FilingsResource resource = new FilingsResource(untouched);

    @Test
    void aNonUuidFilingIdIsNotFound() {
        assertNotFound(resource.filing("EX-not-a-uuid", headers));
        assertNotFound(resource.complete("EX-not-a-uuid", "k-1", "{}".getBytes(StandardCharsets.UTF_8), headers));
        assertNotFound(resource.withdraw("EX-not-a-uuid", "k-1", "{}".getBytes(StandardCharsets.UTF_8), headers));
    }

    private static void assertNotFound(Response r) {
        assertEquals(404, r.getStatus());
        String body = new String((byte[]) r.getEntity(), StandardCharsets.UTF_8);
        assertTrue(body.contains("https://fpsot.org/problems/not-found"), body);
    }
}
