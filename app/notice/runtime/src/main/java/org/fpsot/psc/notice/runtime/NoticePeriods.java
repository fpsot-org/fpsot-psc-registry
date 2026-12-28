// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.notice.runtime;

import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;

import org.fpsot.psc.notice.runtime.entity.NoticePeriodEntity;

import io.quarkus.hibernate.orm.PersistenceUnit;

/** The store of the periods, in the persistence unit {@code notice}. */
@ApplicationScoped
public class NoticePeriods {

    private final EntityManager em;

    @Inject
    NoticePeriods(@PersistenceUnit("notice") EntityManager em) {
        this.em = em;
    }

    /**
     * Stores a period.
     *
     * @param period the new period
     * @return the stored period, with its id
     */
    @Transactional
    public NoticePeriodEntity add(NoticePeriodEntity period) {
        em.persist(period);
        return period;
    }

    /**
     * Lists the periods in the order of their ids.
     *
     * @return the periods
     */
    @Transactional
    public List<NoticePeriodEntity> list() {
        return em.createQuery("from NoticePeriodEntity order by id", NoticePeriodEntity.class).getResultList();
    }
}
