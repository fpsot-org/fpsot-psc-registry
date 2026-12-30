// SPDX-License-Identifier: Apache-2.0
/**
 * The plain Java rules of the registry: profiles and packs, terms and deadlines, statuses and lifecycles, the canonical
 * form of a filing, its commitment, and the verification of the light chain.
 *
 * <p>
 * The classes hold no state and use no framework. Only {@link org.fpsot.psc.registry.rules.Canonical} and the loaders
 * use the JSON and YAML libraries.
 */
package org.fpsot.psc.registry.rules;
