// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime.rest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicReference;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.Response;

import org.junit.jupiter.api.Test;

class IdempotencyFilterTest {

    private final IdempotencyFilter filter = new IdempotencyFilter();

    @Test
    void aWriteWithoutAKeyIsRefusedWith400() {
        AtomicReference<Response> aborted = new AtomicReference<>();

        filter.filter(request(null, aborted, Locale.ENGLISH));

        Response r = aborted.get();
        assertEquals(400, r.getStatus());
        assertEquals(ProblemMapper.PROBLEM_JSON, r.getMediaType().toString());
        String body = new String((byte[]) r.getEntity(), StandardCharsets.UTF_8);
        assertTrue(body.contains("\"type\":\"https://fpsot.org/problems/invalid-parameter\""), body);
        assertTrue(body.contains("Idempotency-Key"), body);
    }

    @Test
    void aBlankOrTooLongKeyIsRefused() {
        AtomicReference<Response> blank = new AtomicReference<>();
        AtomicReference<Response> tooLong = new AtomicReference<>();

        filter.filter(request("  ", blank, Locale.ENGLISH));
        filter.filter(request("k".repeat(256), tooLong, Locale.ENGLISH));

        assertEquals(400, blank.get().getStatus());
        assertEquals(400, tooLong.get().getStatus());
    }

    @Test
    void aWriteWithAKeyGoesThrough() {
        AtomicReference<Response> aborted = new AtomicReference<>();

        filter.filter(request("k-1", aborted, Locale.ENGLISH));

        assertNull(aborted.get());
    }

    @Test
    void theProblemFollowsTheLanguageOfTheClient() {
        AtomicReference<Response> aborted = new AtomicReference<>();

        filter.filter(request(null, aborted, Locale.CANADA_FRENCH));

        String body = new String((byte[]) aborted.get().getEntity(), StandardCharsets.UTF_8);
        assertTrue(body.contains("n’est pas valide"), body);
        assertEquals("fr", aborted.get().getHeaderString("Content-Language"));
    }

    private static ContainerRequestContext request(String key, AtomicReference<Response> aborted, Locale language) {
        return (ContainerRequestContext) Proxy.newProxyInstance(IdempotencyFilterTest.class.getClassLoader(),
                new Class<?>[] { ContainerRequestContext.class }, (proxy, method, args) -> switch (method.getName()) {
                    case "getHeaderString" -> IdempotencyFilter.HEADER.equals(args[0]) ? key : null;
                    case "getAcceptableLanguages" -> List.of(language);
                    case "abortWith" -> {
                        aborted.set((Response) args[0]);
                        yield null;
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }
}
