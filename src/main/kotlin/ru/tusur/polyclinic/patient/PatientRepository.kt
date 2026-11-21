package ru.tusur.polyclinic.patient

import org.springframework.data.domain.Sort
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.transaction.annotation.Transactional

internal val patientNameOrder = Sort.by(
    Sort.Order.asc("lastName").ignoreCase(),
    Sort.Order.asc("firstName").ignoreCase(),
    Sort.Order.asc("patronymic").ignoreCase(),
    Sort.Order.asc("id"),
)

interface PatientRepository : JpaRepository<Patient, Long> {
    fun findAllByLastNameStartingWithIgnoreCase(surname: String, sort: Sort): List<Patient>

    @Transactional
    @Modifying
    @Query("delete from Patient patient where patient.id = :id")
    fun deletePatient(id: Long): Int
}
