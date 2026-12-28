// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime.rest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.MissingResourceException;
import java.util.ResourceBundle;
import java.util.regex.Pattern;

import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Response;

import org.fpsot.psc.registry.api.ProblemMembers;
import org.fpsot.psc.registry.api.RefusalReason;
import org.fpsot.psc.registry.rules.Canonical;
import org.fpsot.psc.registry.runtime.IdempotencyKeyInFlightException;
import org.fpsot.psc.registry.runtime.IdempotencyKeyReusedException;
import org.jboss.logging.Logger;

/**
 * Turns the problems of the registry into RFC 9457 problem details, in English or in French (API-030 to API-033).
 *
 * <p>
 * The mapper serves the resources of the capability only: it is not a JAX-RS exception mapper, so it never changes
 * how the other resources of an assembly answer. The title follows the {@code Accept-Language} of the request; English
 * is the default.
 */
public final class ProblemMapper {

    /** The media type of a problem. */
    public static final String PROBLEM_JSON = "application/problem+json";

    private static final Pattern FILING_ID = Pattern
            .compile("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$");
    private static final Logger LOG = Logger.getLogger(ProblemMapper.class);
    private static final String BUNDLE = "org.fpsot.psc.registry.runtime.rest.messages";
    private static final ResourceBundle.Control NO_FALLBACK = ResourceBundle.Control
            .getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES);

    private ProblemMapper() {
    }

    /**
     * Picks the language of the response from the languages that the client accepts.
     *
     * @param acceptable the languages, most wanted first
     * @return French or English
     */
    public static Locale language(List<Locale> acceptable) {
        for (Locale l : acceptable) {
            if ("fr".equals(l.getLanguage())) {
                return Locale.FRENCH;
            }
            if ("en".equals(l.getLanguage())) {
                return Locale.ENGLISH;
            }
        }
        return Locale.ENGLISH;
    }

    /**
     * Returns the title of a problem type in a language.
     *
     * @param problem the problem type
     * @param language the language
     * @return the title
     */
    public static String title(Problem problem, Locale language) {
        try {
            return ResourceBundle.getBundle(BUNDLE, language, ProblemMapper.class.getClassLoader(), NO_FALLBACK)
                    .getString(problem.code());
        } catch (MissingResourceException e) {
            return ResourceBundle.getBundle(BUNDLE, Locale.ENGLISH, ProblemMapper.class.getClassLoader(),
                    NO_FALLBACK).getString(problem.code());
        }
    }

    /**
     * Builds a problem response.
     *
     * @param problem the problem type
     * @param detail what went wrong this time
     * @param errors the rules that the request breaks, or an empty list
     * @param acceptable the languages that the client accepts
     * @return the response, with the media type {@code application/problem+json}
     */
    public static Response problem(Problem problem, String detail, List<String> errors, List<Locale> acceptable) {
        return problem(problem, detail, errors, Map.of(), acceptable);
    }

    /**
     * Builds a problem response with structured members, such as {@link ProblemMembers#REASON}.
     *
     * @param problem the problem type
     * @param detail what went wrong this time
     * @param errors the rules that the request breaks, or an empty list
     * @param members the extension members, by the names of {@link ProblemMembers}
     * @param acceptable the languages that the client accepts
     * @return the response, with the media type {@code application/problem+json}
     */
    public static Response problem(Problem problem, String detail, List<String> errors, Map<String, String> members,
            List<Locale> acceptable) {
        Locale language = language(acceptable);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("type", problem.type().toString());
        body.put("title", title(problem, language));
        body.put("status", problem.status());
        if (detail != null) {
            body.put("detail", detail);
        }
        if (!errors.isEmpty()) {
            body.put(ProblemMembers.ERRORS, errors);
        }
        body.putAll(members);
        return Response.status(problem.status()).type(PROBLEM_JSON).header(HttpHeaders.CONTENT_LANGUAGE,
                language.getLanguage()).entity(Canonical.bytes(body)).build();
    }

    /**
     * Returns the problem type of a refusal of the filing service.
     *
     * @param reason the reason of the refusal
     * @return the problem type
     */
    public static Problem of(RefusalReason reason) {
        return switch (reason) {
            case NOT_FOUND -> Problem.NOT_FOUND;
            case FORBIDDEN -> Problem.FORBIDDEN;
            case FINAL_STATUS, INVALID_TRANSITION -> Problem.CONFLICT;
        };
    }

    /**
     * Returns the members of a refusal.
     *
     * @param reason the reason of the refusal
     * @return the member {@link ProblemMembers#REASON}
     */
    public static Map<String, String> members(RefusalReason reason) {
        return Map.of(ProblemMembers.REASON, reason.code());
    }

    /**
     * Returns the member that names the first filing of an idempotency key, when the id is a filing id.
     *
     * @param id the id that the key first wrote: a filing id, or the code of a register for a search or an extract
     * @return the member {@link ProblemMembers#FIRST_FILING_ID}, or no member
     */
    public static Map<String, String> firstFiling(String id) {
        return id != null && FILING_ID.matcher(id).matches() ? Map.of(ProblemMembers.FIRST_FILING_ID, id) : Map.of();
    }

    /**
     * Turns an exception of a resource of the capability into a problem response.
     *
     * @param error the exception
     * @param acceptable the languages that the client accepts
     * @return the response
     */
    public static Response toResponse(Throwable error, List<Locale> acceptable) {
        return switch (error) {
            case IdempotencyKeyReusedException e -> problem(Problem.IDEMPOTENCY_KEY_REUSED, e.getMessage(), List.of(),
                    firstFiling(e.firstId()), acceptable);
            case IdempotencyKeyInFlightException e -> problem(Problem.IDEMPOTENCY_KEY_IN_USE, e.getMessage(),
                    List.of(), firstFiling(e.firstId()), acceptable);
            case IOException e -> problem(Problem.MALFORMED_REQUEST, e.getMessage(), List.of(), acceptable);
            case UncheckedIOException e -> problem(Problem.MALFORMED_REQUEST, e.getMessage(), List.of(), acceptable);
            case DateTimeParseException e -> problem(Problem.INVALID_PARAMETER, e.getMessage(), List.of(),
                    acceptable);
            case IllegalArgumentException e -> problem(Problem.VALIDATION_FAILED, e.getMessage(), List.of(),
                    acceptable);
            // Anything else, a NullPointerException included, is a fault of the server: no text of it leaves.
            default -> {
                LOG.error("the registry failed to answer a request", error);
                yield problem(Problem.INTERNAL_ERROR, null, List.of(), acceptable);
            }
        };
    }

    /**
     * Runs the body of a resource method and turns its exceptions into problems.
     *
     * @param headers the headers of the request
     * @param body the body of the method
     * @return the response of the body, or a problem
     */
    public static Response guard(HttpHeaders headers, Checked body) {
        try {
            return body.get();
        } catch (Exception e) {
            return toResponse(e, headers.getAcceptableLanguages());
        }
    }

    /** The body of a resource method, which may throw. */
    @FunctionalInterface
    public interface Checked {

        /**
         * Runs the body.
         *
         * @return the response
         * @throws Exception when the request cannot be served
         */
        Response get() throws Exception;
    }
}
