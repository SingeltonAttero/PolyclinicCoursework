package ru.tusur.polyclinic.visit

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.springframework.data.jpa.repository.JpaRepository

@Entity
@Table(name = "diagnoses")
class Diagnosis(
    @Column(nullable = false, length = 255)
    val name: String,
    @Column(length = 255)
    val comment: String?,
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
)

interface DiagnosisRepository : JpaRepository<Diagnosis, Long> {
    fun findAllByOrderByNameAsc(): List<Diagnosis>
}

@Entity
@Table(name = "analysis_types")
class AnalysisType(
    @Column(nullable = false, length = 255)
    val name: String,
    @Column(nullable = false, length = 255)
    val description: String,
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
)

interface AnalysisTypeRepository : JpaRepository<AnalysisType, Long> {
    fun findAllByOrderByNameAsc(): List<AnalysisType>
}
