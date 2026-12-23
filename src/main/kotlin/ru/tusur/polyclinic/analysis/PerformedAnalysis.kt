package ru.tusur.polyclinic.analysis

import jakarta.persistence.Column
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
import ru.tusur.polyclinic.visit.AnalysisType
import java.time.LocalDate

@Entity
@Table(name = "performed_analyses")
class PerformedAnalysis(
    @Column(name = "patient_id", nullable = false, updatable = false)
    val patientId: Long,
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "analysis_type_id", nullable = false)
    var analysisType: AnalysisType,
    @Column(name = "performed_on", nullable = false)
    var performedOn: LocalDate,
    @Column(nullable = false, length = 255)
    var result: String,
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
)

interface PerformedAnalysisRepository : JpaRepository<PerformedAnalysis, Long> {
    @EntityGraph(attributePaths = ["analysisType"])
    fun findAllByPatientIdOrderByPerformedOnDescIdDesc(patientId: Long): List<PerformedAnalysis>

    @EntityGraph(attributePaths = ["analysisType"])
    fun findByIdAndPatientId(id: Long, patientId: Long): PerformedAnalysis?

    @Transactional
    @Modifying
    @Query("delete from PerformedAnalysis a where a.id = :id and a.patientId = :patientId")
    fun deleteForPatient(id: Long, patientId: Long): Int

    @Transactional
    @Modifying
    @Query("""
        update PerformedAnalysis a set a.analysisType = :type, a.performedOn = :performedOn, a.result = :result
        where a.id = :id and a.patientId = :patientId
    """)
    fun updateForPatient(id: Long, patientId: Long, type: AnalysisType, performedOn: LocalDate, result: String): Int
}
