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

import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Response;

import org.fpsot.psc.registry.api.ProblemMembers;
import org.fpsot.psc.registry.api.RefusalReason;
import org.fpsot.psc.registry.api.RegistryProblemException;
import org.fpsot.psc.registry.api.RegistryUnavailableException;
import org.fpsot.psc.registry.rules.Canonical;
import org.jboss.logging.Logger;

import com.fasterxml.jackson.core.JacksonException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.ValueInstantiationException;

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

    /** The detail of every body that cannot be read: no text of the JSON parser or of a class of the server leaves. */
    public static final String UNREADABLE = "The request body is not valid JSON for this operation.";

    /** The detail of a registry that cannot answer for now. */
    public static final String UNAVAILABLE = "The registry cannot answer for now. Try again later.";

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
    public static Response problem(Problem problem, String detail, List<String> errors, Map<String, ?> members,
            List<Locale> acceptable) {
        return problem(problem, problem.status(), detail, errors, members, acceptable);
    }

    private static Response problem(Problem problem, int status, String detail, List<String> errors,
            Map<String, ?> members, List<Locale> acceptable) {
        Locale language = language(acceptable);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("type", problem.type().toString());
        body.put("title", title(problem, language));
        body.put("status", status);
        if (detail != null) {
            body.put("detail", detail);
        }
        if (!errors.isEmpty()) {
            body.put(ProblemMembers.ERRORS, errors);
        }
        body.putAll(members);
        return Response.status(status).type(PROBLEM_JSON).header(HttpHeaders.CONTENT_LANGUAGE,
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
     * Renders a problem of the port from its status, type, detail, errors and members, as both modes answer it.
     *
     * @param e the problem
     * @param acceptable the languages that the client accepts
     * @return the response
     */
    static Response problem(RegistryProblemException e, List<Locale> acceptable) {
        Problem type = Problem.of(e.type()).orElse(null);
        if (type == null) {
            LOG.errorf("the registry raised a problem of an unknown type %s", e.type());
            return problem(Problem.INTERNAL_ERROR, null, List.of(), acceptable);
        }
        return problem(type, e.status(), e.detail(), e.errors(), e.members(), acceptable);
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
            case RegistryProblemException e -> problem(e, acceptable);
            case RegistryUnavailableException e -> {
                // API-032: the shared type unavailable, with no text of the cause.
                LOG.warnf("the registry cannot answer: %s", e.getMessage());
                yield problem(Problem.UNAVAILABLE, UNAVAILABLE, List.of(), acceptable);
            }
            case IOException e -> unreadable(e, acceptable);
            case UncheckedIOException e -> unreadable(e.getCause(), acceptable);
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
     * Answers a body that cannot be read: a fixed detail, the path of the member when the parser knows it, and the
     * reason of a check of the registry when one refused the value. The messages of the parser never leave, since they
     * name the classes of the server.
     */
    private static Response unreadable(IOException e, List<Locale> acceptable) {
        Map<String, Object> members = new LinkedHashMap<>();
        List<String> errors = List.of();
        if (e instanceof Bodies.BadMember m) {
            members.put(ProblemMembers.FIELD, m.field());
            errors = List.of(m.getMessage());
        } else if (e instanceof JsonMappingException m) {
            String path = path(m);
            if (!path.isEmpty()) {
                members.put(ProblemMembers.FIELD, path);
            }
            if (m instanceof ValueInstantiationException && m.getCause() instanceof IllegalArgumentException cause
                    && cause.getMessage() != null) {
                // The check of a request record of the registry, in its own words.
                errors = List.of(cause.getMessage());
            }
        } else if (!(e instanceof JacksonException) && e.getMessage() != null) {
            // An IOException of the registry itself, such as a missing body.
            errors = List.of(e.getMessage());
        }
        return problem(Problem.MALFORMED_REQUEST, UNREADABLE, errors, members, acceptable);
    }

    private static String path(JsonMappingException e) {
        StringBuilder out = new StringBuilder();
        for (JsonMappingException.Reference r : e.getPath()) {
            if (r.getFieldName() != null) {
                if (!out.isEmpty()) {
                    out.append('.');
                }
                out.append(r.getFieldName());
            } else if (r.getIndex() >= 0) {
                out.append('[').append(r.getIndex()).append(']');
            }
        }
        return out.toString();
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
