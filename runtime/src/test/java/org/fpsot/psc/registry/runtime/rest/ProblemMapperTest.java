// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime.rest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;

import jakarta.ws.rs.core.Response;

import org.fpsot.psc.registry.api.ProblemMembers;
import org.fpsot.psc.registry.api.ProblemTypes;
import org.fpsot.psc.registry.api.RefusalReason;
import org.fpsot.psc.registry.api.RegistryProblemException;
import org.junit.jupiter.api.Test;

class ProblemMapperTest {

    @Test
    void everyProblemTypeHasATitleInEnglishAndInFrench() {
        for (Problem p : Problem.values()) {
            String en = ProblemMapper.title(p, Locale.ENGLISH);
            String fr = ProblemMapper.title(p, Locale.FRENCH);
            assertTrue(!en.isBlank() && !fr.isBlank(), p.code());
            assertTrue(!en.equals(fr), "the French title of " + p.code() + " is not translated");
        }
        assertEquals(Problem.values().length, ResourceBundle.getBundle(
                "org.fpsot.psc.registry.runtime.rest.messages", Locale.FRENCH).keySet().size());
    }

    @Test
    void theTitleFollowsAcceptLanguageWithEnglishAsDefault() {
        assertEquals("The resource does not exist", body(Problem.NOT_FOUND, List.of(Locale.GERMAN)).title);
        assertEquals("La ressource n’existe pas",
                body(Problem.NOT_FOUND, List.of(Locale.GERMAN, Locale.CANADA_FRENCH)).title);
        assertEquals("The resource does not exist", body(Problem.NOT_FOUND, List.of()).title);
    }

    @Test
    void aProblemIsRfc9457JsonWithASharedType() {
        Response r = ProblemMapper.problem(Problem.VALIDATION_FAILED, "the filing breaks 1 rule(s)",
                List.of("party x is unknown"), List.of(Locale.ENGLISH));

        assertEquals(422, r.getStatus());
        assertEquals("application/problem+json", r.getMediaType().toString());
        assertEquals("{\"detail\":\"the filing breaks 1 rule(s)\",\"errors\":[\"party x is unknown\"],"
                + "\"status\":422,\"title\":\"The request breaks a rule\","
                + "\"type\":\"https://fpsot.org/problems/validation-failed\"}", text(r));
    }

    @Test
    void aProblemOfThePortIsRenderedFromItsStatusTypeAndMembers() {
        String id = "019a1b2c-3d4e-7f05-8a05-000000000502";
        Response inUse = ProblemMapper.toResponse(new RegistryProblemException(409,
                ProblemTypes.IDEMPOTENCY_KEY_IN_USE, "still running", List.of(),
                Map.of(ProblemMembers.FIRST_FILING_ID, id)), List.of());
        assertEquals(409, inUse.getStatus());
        assertTrue(text(inUse).contains("\"type\":\"https://fpsot.org/problems/idempotency-key-in-use\""));
        assertTrue(text(inUse).contains("\"firstFilingId\":\"" + id + "\""), text(inUse));
        assertTrue(text(inUse).contains("\"detail\":\"still running\""), text(inUse));
        Response reused = ProblemMapper.toResponse(new RegistryProblemException(422,
                ProblemTypes.IDEMPOTENCY_KEY_REUSED, "another body", List.of()), List.of());
        assertEquals(422, reused.getStatus());
        Response unknown = ProblemMapper.toResponse(new RegistryProblemException(404, ProblemTypes.NOT_FOUND,
                "register x is not kept here", List.of()), List.of(Locale.ENGLISH));
        assertEquals(404, unknown.getStatus());
        assertTrue(text(unknown).contains("\"title\":\"The resource does not exist\""), text(unknown));
        assertEquals(500, ProblemMapper.toResponse(new IllegalStateException("x"), List.of()).getStatus());
    }

    @Test
    void anUnexpectedExceptionIsAn500WithNoText() {
        Response npe = ProblemMapper.toResponse(new NullPointerException("secret.field"), List.of());
        Response other = ProblemMapper.toResponse(new IllegalStateException("secret state"), List.of());

        assertEquals(500, npe.getStatus());
        assertEquals(500, other.getStatus());
        assertTrue(text(npe).contains("https://fpsot.org/problems/internal-error"), text(npe));
        assertTrue(!text(npe).contains("secret") && !text(other).contains("secret"), text(npe));
    }

    @Test
    void refusalsMapToTheirProblemTypes() {
        assertEquals(Problem.NOT_FOUND, ProblemMapper.of(RefusalReason.NOT_FOUND));
        assertEquals(Problem.FORBIDDEN, ProblemMapper.of(RefusalReason.FORBIDDEN));
        assertEquals(Problem.CONFLICT, ProblemMapper.of(RefusalReason.FINAL_STATUS));
        assertEquals(Problem.CONFLICT, ProblemMapper.of(RefusalReason.INVALID_TRANSITION));
    }

    @Test
    void aProblemCarriesItsStructuredMembers() {
        Response r = ProblemMapper.problem(Problem.CONFLICT, "filing x is already completed", List.of(),
                Map.of(ProblemMembers.REASON, RefusalReason.FINAL_STATUS.code()), List.of(Locale.ENGLISH));
        assertTrue(text(r).contains("\"reason\":\"final-status\""), text(r));
    }

    private record Body(String title) {
    }

    private static Body body(Problem p, List<Locale> languages) {
        String t = text(ProblemMapper.problem(p, null, List.of(), languages));
        int i = t.indexOf("\"title\":\"") + 9;
        return new Body(t.substring(i, t.indexOf('"', i)));
    }

    private static String text(Response r) {
        return new String((byte[]) r.getEntity(), StandardCharsets.UTF_8);
    }
}
