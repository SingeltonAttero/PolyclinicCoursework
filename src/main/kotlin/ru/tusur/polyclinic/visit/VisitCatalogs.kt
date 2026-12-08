package ru.tusur.polyclinic.visit

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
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
@Table(name = "service_types")
class ServiceType(
    @Column(nullable = false, length = 255)
    val name: String,
    @Column(nullable = false, length = 255)
    val description: String,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    val category: ServiceCategory,
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
)

enum class ServiceCategory(val label: String) {
    ANALYSIS("Анализ"),
    PROCEDURE("Медпроцедура"),
}

interface ServiceTypeRepository : JpaRepository<ServiceType, Long> {
    fun findAllByOrderByCategoryAscNameAsc(): List<ServiceType>
    fun findAllByCategoryOrderByNameAsc(category: ServiceCategory): List<ServiceType>
    fun findByIdAndCategory(id: Long, category: ServiceCategory): ServiceType?
}
