package ru.tusur.polyclinic.visit

import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.transaction.annotation.Transactional

@Entity
@Table(name = "visit_diagnoses")
class VisitDiagnosis(
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "visit_id", nullable = false)
    val visit: Visit,
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "diagnosis_id", nullable = false)
    val diagnosis: Diagnosis,
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
)

interface VisitDiagnosisRepository : JpaRepository<VisitDiagnosis, Long> {
    @EntityGraph(attributePaths = ["diagnosis"])
    fun findAllByVisit_IdOrderByIdAsc(visitId: Long): List<VisitDiagnosis>

    @EntityGraph(attributePaths = ["visit", "diagnosis"])
    fun findAllByVisit_IdInOrderByIdAsc(visitIds: Collection<Long>): List<VisitDiagnosis>

    fun findByIdAndVisit_Id(id: Long, visitId: Long): VisitDiagnosis?

    @Modifying
    @Query(
        value = """
            INSERT INTO visit_diagnoses (visit_id, diagnosis_id) VALUES (:visitId, :diagnosisId)
            ON CONFLICT (visit_id, diagnosis_id) DO NOTHING
        """,
        nativeQuery = true,
    )
    fun addIfAbsent(visitId: Long, diagnosisId: Long): Int

    @Transactional
    @Modifying
    @Query("delete from VisitDiagnosis item where item.id = :id and item.visit.id = :visitId")
    fun removeFromVisit(visitId: Long, id: Long): Int
}
