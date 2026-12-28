// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

import org.fpsot.psc.registry.model.RowReference;
import org.fpsot.psc.registry.model.VisibilityClass;

/**
 * A request for an extract of a register, for a view and an access policy at two instants (REG-084).
 *
 * <p>
 * The view and the access policy decide which fields the extract shows and which it omits.
 *
 * @param registerCode the register
 * @param extractType the type of extract
 * @param subjects the rows the extract is about, at least one except for a public view
 * @param view the visibility class of the reader
 * @param accessPolicy the code of the access policy, the purpose of the read (REG-076), or {@code null} for a public
 *        view
 * @param validAt the valid instant of the state, or {@code null} for the instant of the clock port
 * @param recordedAt the record instant of the state, or {@code null} for the instant of the clock port
 */
public record ExtractRequest(String registerCode, String extractType, List<RowReference> subjects,
        VisibilityClass view, String accessPolicy, Instant validAt, Instant recordedAt) {

    /**
     * Creates the request: a missing value or an invalid code is rejected.
     *
     * <p>
     * A public view needs no subject and no access policy, since the public view of a closed register neither confirms
     * nor denies a record (REG-012). Any other view names at least one subject (REG-084) and its access policy
     * (REG-074).
     */
    public ExtractRequest {
        Codes.code(registerCode, "registerCode");
        Codes.code(extractType, "extractType");
        subjects = List.copyOf(Objects.requireNonNull(subjects, "subjects"));
        Objects.requireNonNull(view, "view");
        if (view != VisibilityClass.PUBLIC) {
            if (subjects.isEmpty()) {
                throw new IllegalArgumentException("subjects must hold at least one row");
            }
            Codes.code(accessPolicy, "accessPolicy");
        } else if (accessPolicy != null) {
            Codes.code(accessPolicy, "accessPolicy");
        }
    }
}
