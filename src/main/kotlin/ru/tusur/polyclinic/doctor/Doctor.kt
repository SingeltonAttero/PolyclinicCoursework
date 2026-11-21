package ru.tusur.polyclinic.doctor

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "doctors")
class Doctor(
    @Column(name = "last_name", nullable = false, length = 50)
    val lastName: String,
    @Column(name = "first_name", nullable = false, length = 50)
    val firstName: String,
    @Column(length = 50)
    val patronymic: String?,
    @Column(length = 20)
    val phone: String?,
    @Column(name = "specialty_id", nullable = false)
    val specialtyId: Long,
    @Column(name = "room_id", nullable = false)
    val roomId: Long,
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
) {
    val fullName: String
        get() = listOfNotNull(lastName, firstName, patronymic).joinToString(" ")
}
