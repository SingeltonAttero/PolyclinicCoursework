package ru.tusur.polyclinic.patient

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDate

@Entity
@Table(name = "patients")
class Patient(
    @Column(name = "last_name", nullable = false, length = 50)
    val lastName: String,
    @Column(name = "first_name", nullable = false, length = 50)
    val firstName: String,
    @Column(length = 50)
    val patronymic: String?,
    @Column(name = "birth_date")
    val birthDate: LocalDate?,
    @Column(length = 20)
    val phone: String?,
    @Column(length = 255)
    val address: String?,
    @Column(name = "policy_number", length = 30)
    val policyNumber: String?,
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
) {
    val fullName: String
        get() = listOfNotNull(lastName, firstName, patronymic).joinToString(" ")
}
