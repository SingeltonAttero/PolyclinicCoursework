package ru.tusur.polyclinic.visit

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
import java.time.LocalDate

@Entity
@Table(name = "prescriptions")
class Prescription(
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "visit_id", nullable = false)
    val visit: Visit,
    @Column(nullable = false, length = 255)
    val instructions: String,
    @Column(name = "starts_on")
    val startsOn: LocalDate?,
    @Column(name = "ends_on")
    val endsOn: LocalDate?,
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "analysis_type_id")
    val analysisType: AnalysisType?,
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
)

interface PrescriptionRepository : JpaRepository<Prescription, Long> {
    @EntityGraph(attributePaths = ["analysisType"])
    fun findAllByVisit_IdOrderByIdAsc(visitId: Long): List<Prescription>

    @EntityGraph(attributePaths = ["analysisType"])
    fun findByIdAndVisit_Id(id: Long, visitId: Long): Prescription?

    @Transactional
    @Modifying
    @Query("delete from Prescription prescription where prescription.id = :id and prescription.visit.id = :visitId")
    fun deleteFromVisit(visitId: Long, id: Long): Int
}
