package ru.tusur.polyclinic.visit

import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.http.HttpStatus
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.time.LocalDateTime

interface VisitRepository : JpaRepository<Visit, Long> {
    @EntityGraph(attributePaths = ["doctor"])
    fun findAllByPatient_IdOrderByOccurredAtDescIdDesc(patientId: Long): List<Visit>

    @EntityGraph(attributePaths = ["patient", "doctor"])
    fun findOneById(id: Long): Visit?

    @EntityGraph(attributePaths = ["patient", "doctor"])
    @Query("""
        select visit from Visit visit
        where visit.occurredAt >= :start and visit.occurredAt < :endExclusive
        order by visit.occurredAt, visit.id
    """)
    fun findForPeriod(start: LocalDateTime, endExclusive: LocalDateTime): List<Visit>

    @Transactional
    @Modifying
    @Query("delete from Visit visit where visit.id = :id")
    fun deleteVisit(id: Long): Int
}

internal fun VisitRepository.requireVisit(id: Long): Visit = findOneById(id)
    ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)
