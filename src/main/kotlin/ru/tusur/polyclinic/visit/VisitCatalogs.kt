package ru.tusur.polyclinic.visit

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.MappedSuperclass
import jakarta.persistence.Table
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.repository.NoRepositoryBean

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

@MappedSuperclass
abstract class ClinicalCatalogEntry(
    @Column(nullable = false, length = 255)
    val name: String,
    @Column(nullable = false, length = 255)
    val description: String,
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long?,
)

@Entity
@Table(name = "analysis_types")
class AnalysisType(name: String, description: String, id: Long? = null) : ClinicalCatalogEntry(name, description, id)

@Entity
@Table(name = "procedure_types")
class ProcedureType(name: String, description: String, id: Long? = null) : ClinicalCatalogEntry(name, description, id)

@Entity
@Table(name = "medication_types")
class MedicationType(name: String, description: String, id: Long? = null) : ClinicalCatalogEntry(name, description, id)

@NoRepositoryBean
interface ClinicalCatalogRepository<T : ClinicalCatalogEntry> : JpaRepository<T, Long> {
    fun findAllByOrderByNameAsc(): List<T>
}

interface AnalysisTypeRepository : ClinicalCatalogRepository<AnalysisType>
interface ProcedureTypeRepository : ClinicalCatalogRepository<ProcedureType>
interface MedicationTypeRepository : ClinicalCatalogRepository<MedicationType>
