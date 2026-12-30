// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.notice.runtime;

import io.quarkus.runtime.annotations.ConfigPhase;
import io.quarkus.runtime.annotations.ConfigRoot;
import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

/** The run-time settings of the notice capability, under the prefix {@code fpsot.notice} (CAP-407). */
@ConfigMapping(prefix = "fpsot.notice")
@ConfigRoot(phase = ConfigPhase.RUN_TIME)
public interface NoticeConfig {

    /**
     * The register whose filings a period counts.
     *
     * @return the register code
     */
    @WithDefault("pleasure-craft-licenses")
    String registerCode();
}
