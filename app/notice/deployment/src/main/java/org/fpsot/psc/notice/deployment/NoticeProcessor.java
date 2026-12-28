// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.notice.deployment;

import io.quarkus.deployment.annotations.BuildStep;
import io.quarkus.deployment.builditem.FeatureBuildItem;

/** The build steps of the synthetic notice capability. */
public class NoticeProcessor {

    /** The feature name of the capability. */
    static final String FEATURE = "fpsot-psc-notice";

    /** Creates the processor. */
    public NoticeProcessor() {
    }

    @BuildStep
    FeatureBuildItem feature() {
        return new FeatureBuildItem(FEATURE);
    }
}
